package dev.dimension.flare

import android.content.Context
import android.os.Build
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.io.Writer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 启动期文件日志（不依赖 Compose / Koin / 应用内日志页）。
 *
 * 存在的意义：冷启动闪退时进程在首帧前后就被杀掉，应用内导出日志根本进不去。
 * 本对象在 [android.app.Application.attachBaseContext] 的第一行就被初始化，
 * 之后所有关键阶段（初始化、首帧、崩溃）都以「同步写 + 立即 flush」的方式落盘，
 * 因此即使进程随后被系统杀掉，日志也已完整存在于磁盘上。
 *
 * 落盘位置（按优先级，全部无需运行时权限）：
 * 1. `/sdcard/Android/data/<包名>/files/logs/` —— 应用专属外部目录（用户可直接取走）
 * 2. `/data/data/<包名>/files/logs/` —— 私有内部目录兜底
 * 3. `/sdcard/000/Cache/Flare 日志/` —— 用户指定目录（需「所有文件访问」，尽力而为）
 */
internal object BootLog {
    /** 应用专属外部目录下的子目录名。 */
    const val EXTERNAL_SUBDIR = "logs"

    /** 用户指定的外部目录（相对外部存储根）。 */
    const val USER_DIR = "000/Cache/Flare 日志"

    private const val MAX_FILE_BYTES = 2L * 1024 * 1024
    private const val RING_SIZE = 800

    private const val PREF_KEY = "flare_boot_guard"
    private const val KEY_ATTEMPTS = "attempts"
    private const val KEY_VERSION = "guard_version"

    /** 连续「冷启动首帧前崩溃」达到该次数才降级安全模式。 */
    private const val SAFE_MODE_THRESHOLD = 3

    private val lock = Any()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val fileFormat = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)

    private val ring = ArrayDeque<String>()
    private var writer: Writer? = null
    private var file: File? = null
    private var dir: File? = null
    private var installed = false
    private var bootAt = 0L

    /** 优雅退出标记：MainActivity 正常 finish 时写入。缺失则视为异常退出（原生崩溃/OOM/系统回收）。 */
    private const val GRACEFUL_EXIT_MARKER = "session end (graceful)"

    /** 上一会话（异常退出）日志的尾部；启动时捕获，供诊断导出附带。 */
    private var prevSessionTail: List<String> = emptyList()

    /** 上一会话是否异常退出（启动时判定，供诊断导出展示）。 */
    private var prevSessionAbnormal = false

    /** 上一会话异常退出时的提示（导出诊断时展示）。 */
    val prevSessionNote: String
        get() =
            synchronized(lock) {
                if (prevSessionAbnormal) {
                    "上一会话未正常退出（可能是原生崩溃 / OOM / 进程被系统回收，未留下 Java 堆栈）"
                } else {
                    ""
                }
            }

    /** 上一会话日志尾部（导出诊断时附带）。 */
    fun previousSessionTail(): List<String> = synchronized(lock) { prevSessionTail }

    /** 首帧组合与业务容器是否已就绪。未就绪时的崩溃才算「冷启动失败」。 */
    @Volatile
    private var healthy = false

    /** 当前日志目录（用于在 UI 上展示给用户）。 */
    val logDirPath: String
        get() = synchronized(lock) { dir?.absolutePath }.orEmpty()

    /** 当前会话日志文件（用于崩溃报告附带路径）。 */
    val logFilePath: String
        get() = synchronized(lock) { file?.absolutePath }.orEmpty()

    /**
     * 初始化并开始记录。必须在 Application 的最早期调用；重复调用安全。
     */
    fun install(
        context: Context,
        tag: String = "boot",
    ) {
        synchronized(lock) {
            if (installed) return
            installed = true
            bootAt = System.currentTimeMillis()
            dir = pickDir(context)
            openNewFileLocked()
        }
        line(tag, "===== session start =====")
        line(tag, "version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) pkg=${context.packageName}")
        line(tag, "device=${Build.MANUFACTURER} ${Build.MODEL} android=${Build.VERSION.RELEASE} sdk=${Build.VERSION.SDK_INT}")
        line(tag, "logDir=${logDirPath}")
        // 版本升级 / 安装覆盖后，旧版本遗留的失败计数不再沿用：给新版本一次干净启动机会。
        // 这正是 1.9.2 装上去仍进安全模式的原因——历史 attempts=6 被继承了下来。
        reconcileVersion(context)
        val attempts = currentAttempts(context)
        line(tag, "bootAttempt=$attempts")
        // 上一次会话若是异常退出，这里能看到遗留的 crash-*.txt，便于串联。
        line(tag, "prevCrashes=${listCrashFiles().size}")
        // 上一会话是否有优雅退出标记：缺失意味着进程被硬杀（原生崩溃 / OOM / 系统回收），
        // 这类退出不会留下 Java 堆栈——正是「闪退但日志里什么都没有」的场景。
        analyzePreviousSession()
    }

    /**
     * 检查上一会话日志是否以优雅退出标记收尾；异常退出时告警并保存其日志尾部，
     * 让本次诊断导出能带上「最后停留的页面 + 最后的日志上下文」。
     */
    private fun analyzePreviousSession() {
        synchronized(lock) {
            runCatching {
                val current = file?.name
                val prev =
                    dir
                        ?.listFiles { f -> f.name.startsWith("boot-") && f.name != current }
                        ?.maxByOrNull { it.name }
                        ?: return
                val lines = prev.readLines()
                val graceful = lines.any { it.contains(GRACEFUL_EXIT_MARKER) }
                if (graceful) {
                    prevSessionAbnormal = false
                    prevSessionTail = emptyList()
                    line("boot", "previous session ended gracefully (${prev.name})")
                } else {
                    prevSessionAbnormal = true
                    prevSessionTail = lines.takeLast(80)
                    line("boot", "WARNING: previous session (${prev.name}) ended WITHOUT graceful exit marker")
                    line("boot", "WARNING: process was likely killed by a native crash, OOM or system reclaim")
                    line("prev", "----- tail of previous session (${prev.name}) -----")
                    prevSessionTail.forEach { line("prev", it) }
                    line("prev", "----- end of previous session tail -----")
                }
            }
        }
    }

    /** 正常退出时调用：写入优雅退出标记，供下次启动判定会话是否异常终止。 */
    fun markSessionEnd() {
        line("boot", GRACEFUL_EXIT_MARKER)
        flush()
    }

    /** 版本变化时清零失败计数，避免旧版本的崩溃历史把新版本拖进安全模式。 */
    private fun reconcileVersion(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREF_KEY, Context.MODE_PRIVATE)
            val saved = prefs.getInt(KEY_VERSION, -1)
            if (saved != BuildConfig.VERSION_CODE) {
                prefs
                    .edit()
                    .putInt(KEY_VERSION, BuildConfig.VERSION_CODE)
                    .putInt(KEY_ATTEMPTS, 0)
                    .apply()
                line("boot", "boot guard counter reset on version change ($saved -> ${BuildConfig.VERSION_CODE})")
            }
        }
    }

    /** 读取当前连续失败次数（不累加）。 */
    private fun currentAttempts(context: Context): Int =
        runCatching {
            context.getSharedPreferences(PREF_KEY, Context.MODE_PRIVATE).getInt(KEY_ATTEMPTS, 0)
        }.getOrDefault(0)

    /**
     * 首帧组合与业务容器就绪 = 本次冷启动成功。立即清零失败计数并标记健康。
     *
     * 关键：清零不再延迟。只要能进入正常界面，就说明 COUI 凝光管线已安全初始化，
     * 之后会话内点击详情页/个人主页等发生的崩溃属于业务 bug，绝不能累积成「启动失败」，
     * 否则会把后续每一次启动都拖进安全模式（这正是 1.9.2 COUI 全变 Material 的根因）。
     */
    fun markHealthy(context: Context) {
        healthy = true
        runCatching {
            context
                .getSharedPreferences(PREF_KEY, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_ATTEMPTS, 0)
                .apply()
        }
        line("boot", "healthy (attempts reset immediately, COUI safe-mode released)")
    }

    /**
     * 本次启动是否为连续「冷启动失败」后的重试。
     *
     * 只有首帧就绪前的崩溃才会计入 attempts（见 [crash]），因此会话内 bug 不会触发降级。
     * 阈值由 [SAFE_MODE_THRESHOLD] 控制，且版本升级会清零。
     */
    fun isRetryAfterCrash(context: Context): Boolean =
        runCatching {
            context.getSharedPreferences(PREF_KEY, Context.MODE_PRIVATE).getInt(KEY_ATTEMPTS, 0) >= SAFE_MODE_THRESHOLD
        }.getOrDefault(false)

    /** 记录一行日志。永远不抛异常，写盘失败只影响日志本身。 */
    fun line(
        tag: String,
        message: String,
    ) {
        val stamped = "${timeFormat.format(Date())} [$tag] $message"
        synchronized(lock) {
            ring.addLast(stamped)
            while (ring.size > RING_SIZE) ring.removeFirst()
            writeLocked(stamped)
        }
    }

    /** 记录崩溃：写入独立 crash 文件（含内存日志尾部），并同步 flush。OOM 兜底：完整记录失败时退化为最小记录。 */
    fun crash(
        context: Context,
        threadName: String?,
        throwable: Throwable,
    ) {
        try {
            crashInternal(context, threadName, throwable, full = true)
        } catch (t: Throwable) {
            // OOM 等场景下构建大字符串本身会再次抛错；退化为最小记录，至少留下「谁在哪个版本崩了」。
            runCatching { crashInternal(context, threadName, throwable, full = false) }
        }
        flush()
    }

    private fun crashInternal(
        context: Context,
        threadName: String?,
        throwable: Throwable,
        full: Boolean,
    ) {
        // 只统计「冷启动首帧前」的崩溃；会话内的页面 bug 不累积为启动失败，
        // 避免一次详情页闪退导致此后每次启动都进安全模式、COUI 全降级。
        if (!healthy) {
            runCatching {
                val prefs = context.getSharedPreferences(PREF_KEY, Context.MODE_PRIVATE)
                val attempts = prefs.getInt(KEY_ATTEMPTS, 0) + 1
                prefs.edit().putInt(KEY_ATTEMPTS, attempts).apply()
                line("boot", "cold-start crash counted: attempts=$attempts (healthy=$healthy)")
            }
        }
        val now = System.currentTimeMillis()
        val header =
            if (full) {
                buildString {
                    appendLine("===== Flare COUI Crash =====")
                    appendLine("Time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date(now))}")
                    appendLine("AppVersion: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Package: ${context.packageName}")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
                    appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                    appendLine("Thread: ${threadName ?: "-"}")
                    appendLine("SinceBootMs: ${now - bootAt}")
                    appendLine("LogFile: $logFilePath")
                    appendLine("============================")
                    appendLine()
                    appendLine(throwable.stackTraceToString())
                    appendLine()
                    appendLine("===== Recent log =====")
                    synchronized(lock) { ring.toList() }.forEach { appendLine(it) }
                    appendLine("===== End =====")
                }
            } else {
                // 最小记录：不构建堆栈字符串与日志尾部，尽量避开 OOM 再次失败。
                buildString {
                    appendLine("===== Flare COUI Crash (minimal, likely OOM) =====")
                    appendLine("Time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date(now))}")
                    appendLine("AppVersion: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Thread: ${threadName ?: "-"}")
                    appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message ?: "-"}")
                    appendLine("First frame: ${throwable.stackTrace.firstOrNull()?.toString() ?: "-"}")
                    appendLine("============================")
                }
            }
        line("fatal", "${throwable::class.simpleName}: ${throwable.message}")
        val fileName = "crash-${fileFormat.format(Date(now))}.txt"
        // 三个目录都写一份，任何一条通路成功即可取证。
        for (target in candidateDirs(context)) {
            val ok =
                runCatching {
                    if (!target.isDirectory) target.mkdirs()
                    File(target, fileName).writeText(header)
                }.isSuccess
            if (ok) {
                line("fatal", "crash written: ${File(target, fileName).absolutePath}")
            }
        }
    }

    /** 取最近 [maxLines] 行内存缓冲（导出诊断时附带）。 */
    fun tail(maxLines: Int = 400): List<String> = synchronized(lock) { ring.toList().takeLast(maxLines) }

    fun flush() {
        synchronized(lock) { runCatching { writer?.flush() } }
    }

    /** 当前会话日志的绝对路径集合（供外部展示/复制）。 */
    fun candidateDirs(context: Context): List<File> =
        buildList {
            runCatching { context.getExternalFilesDir(EXTERNAL_SUBDIR)?.let { add(it) } }
            add(File(context.filesDir, EXTERNAL_SUBDIR))
            runCatching {
                Environment.getExternalStorageDirectory()?.let { add(File(it, USER_DIR)) }
            }
        }

    private fun listCrashFiles(): List<File> = runCatching { dir?.listFiles { f -> f.name.startsWith("crash-") }?.toList() }.getOrNull().orEmpty()

    private fun pickDir(context: Context): File {
        val external = runCatching { context.getExternalFilesDir(EXTERNAL_SUBDIR) }.getOrNull()
        if (external != null && (external.isDirectory || external.mkdirs())) return external
        val internal = File(context.filesDir, EXTERNAL_SUBDIR)
        runCatching { internal.mkdirs() }
        return internal
    }

    private fun openNewFileLocked() {
        val target = dir ?: return
        runCatching {
            if (!target.isDirectory) target.mkdirs()
            val name = "boot-${fileFormat.format(Date(System.currentTimeMillis()))}.log"
            val f = File(target, name)
            file = f
            writer =
                OutputStreamWriter(
                    FileOutputStream(f, true),
                    Charsets.UTF_8,
                )
        }
    }

    private fun writeLocked(text: String) {
        val w = writer ?: return
        runCatching {
            val current = file
            if (current != null && current.length() > MAX_FILE_BYTES) {
                runCatching { w.close() }
                runCatching { current.renameTo(File(current.parentFile, current.name + ".old")) }
                openNewFileLocked()
            }
            val active = writer ?: return
            active.write(text)
            active.write("\n")
            active.flush()
        }
    }
}
