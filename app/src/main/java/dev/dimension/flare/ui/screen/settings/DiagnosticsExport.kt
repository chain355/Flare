package dev.dimension.flare.ui.screen.settings

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import dev.dimension.flare.BuildConfig
import dev.dimension.flare.R
import dev.dimension.flare.common.AndroidDownloadManager
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.DevModePresenter
import java.io.File
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.tlaster.precompose.molecule.producePresenter
import org.koin.compose.koinInject

/** 日志导出的目标目录（相对外部存储根）：用户指定的 `/sdcard/000/Cache/Flare 日志/`。 */
private const val DIAGNOSTICS_DIR = "000/Cache/Flare 日志"

/**
 * 日志导出动作：生成诊断包（设备/系统/版本/内存等环境信息 + 完整日志）。
 *
 * 优先直接写入 `/sdcard/000/Cache/Flare 日志/`；若缺少「所有文件访问」权限，
 * 引导用户到系统授权页，并在授权缺失时回退到下载目录，避免导出彻底失败。
 * 由「长按设置页标题栏」触发（应用日志页保留清空等管理功能）。
 */
@Composable
internal fun rememberDiagnosticsExportAction(): () -> Unit {
    val state by producePresenter("diagnostics_export") {
        DevModePresenter().invoke()
    }
    val context = LocalContext.current
    val downloadManager = koinInject<AndroidDownloadManager>()
    val scope = rememberCoroutineScope()
    return {
        scope.launch {
            val content = buildDiagnosticsExport(state, context)
            val fileName = "flare-log-${Clock.System.now().toEpochMilliseconds()}.txt"
            val file = withContext(Dispatchers.IO) { writeToDiagnosticsDir(context, content, fileName) }
            when {
                file != null -> {
                    Toast
                        .makeText(
                            context,
                            "已导出：${file.absolutePath}",
                            Toast.LENGTH_LONG,
                        ).show()
                }

                !hasAllFilesAccess() -> {
                    Toast
                        .makeText(
                            context,
                            "请授予「所有文件访问」权限后重新导出",
                            Toast.LENGTH_LONG,
                        ).show()
                    requestAllFilesAccess(context)
                }

                else -> {
                    // 兜底：写入系统下载目录，至少保证日志可取出。
                    val success =
                        downloadManager.saveByteArray(
                            byteArray = content.encodeToByteArray(),
                            fileName = fileName.substringBeforeLast('.'),
                            mimeType = "text/plain",
                        )
                    Toast
                        .makeText(
                            context,
                            if (success) R.string.media_save_success else R.string.media_save_fail,
                            Toast.LENGTH_SHORT,
                        ).show()
                }
            }
        }
    }
}

private fun hasAllFilesAccess(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

private fun requestAllFilesAccess(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

/**
 * 写入 `${外部存储}/000/Cache/Flare 日志/`。目录不存在时逐级创建；
 * 返回写入成功的文件，失败（含无权限）返回 null。
 */
private fun writeToDiagnosticsDir(
    context: Context,
    content: String,
    fileName: String,
): File? {
    // 首选用户指定目录；无「所有文件访问」权限时退回应用专属外部目录（无需任何权限、同样可直接取出）。
    val userDir =
        runCatching {
            Environment.getExternalStorageDirectory()?.let { File(it, DIAGNOSTICS_DIR) }
        }.getOrNull()
    val target = userDir ?: context.getExternalFilesDir(dev.dimension.flare.BootLog.EXTERNAL_SUBDIR)
    return target?.let { writeInto(context, it, content, fileName) }
}

private fun writeInto(
    context: Context,
    dir: File,
    content: String,
    fileName: String,
): File? =
    runCatching {
        if (!dir.exists() && !dir.mkdirs() && !dir.isDirectory) return null
        val file = File(dir, fileName)
        file.writeText(content)
        // 让文件管理器 / 相册索引立即可见。
        runCatching {
            MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                arrayOf("text/plain"),
                null,
            )
        }
        file.takeIf { it.length() > 0 }
    }.getOrNull()

/**
 * 导出诊断包：设备/系统/版本/内存等环境信息 + 完整日志（含时间戳、级别与崩溃记录），
 * 便于脱离设备复现与排查 UI/网络问题。
 */
internal fun buildDiagnosticsExport(
    state: DevModePresenter.State,
    context: android.content.Context,
): String =
    buildString {
        val now = Clock.System.now().toEpochMilliseconds()
        val runtime = android.os.SystemClock.elapsedRealtime()
        val memory = Runtime.getRuntime()
        appendLine("===== Flare COUI Diagnostics =====")
        appendLine("ExportedAt: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(java.util.Date(now))}")
        appendLine("AppVersion: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Package: ${context.packageName} build=${BuildConfig.BUILD_TYPE}")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
        appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) build=${Build.VERSION.INCREMENTAL}")
        appendLine("Board/Hardware: ${Build.BOARD} / ${Build.HARDWARE}")
        appendLine("Screen: ${context.resources.displayMetrics.widthPixels}x${context.resources.displayMetrics.heightPixels} @${context.resources.displayMetrics.densityDpi}dpi")
        appendLine("Locale: ${Locale.getDefault()} timezone=${TimeZone.getDefault().id}")
        appendLine("Memory: maxHeap=${memory.maxMemory() / 1024 / 1024}MB totalHeap=${memory.totalMemory() / 1024 / 1024}MB freeHeap=${memory.freeMemory() / 1024 / 1024}MB")
        appendLine("Uptime: ${runtime / 1000}s (elapsedRealtime)")
        appendLine("DetailedLogging: ${state.enabled}")
        appendLine("LogEntries: ${state.messages.size}")
        appendLine("BootLogDir: ${dev.dimension.flare.BootLog.logDirPath}")
        appendLine("BootLogFile: ${dev.dimension.flare.BootLog.logFilePath}")
        appendLine("==================================")
        appendLine()
        appendLine("===== Boot Log (进程早期日志) =====")
        dev.dimension.flare.BootLog.tail(400).forEach { appendLine(it) }
        appendLine()
        val prevNote = dev.dimension.flare.BootLog.prevSessionNote
        if (prevNote.isNotEmpty()) {
            appendLine("===== Previous Session Note (上一会话异常退出提示) =====")
            appendLine(prevNote)
            appendLine()
            appendLine("===== Previous Session Log Tail (上一会话日志尾部) =====")
            dev.dimension.flare.BootLog.previousSessionTail().forEach { appendLine(it) }
            appendLine()
        }
        appendLine("===== Recent Crash Logs (最近崩溃记录，含历史) =====")
        recentCrashLogs(context, maxFiles = 3, maxLinesPerFile = 260).forEach { crashContent ->
            crashContent.forEach { appendLine(it) }
            appendLine()
        }
        appendLine("===== System Exit Reasons (系统级退出原因，含 native 崩溃) =====")
        val exitReasons = collectExitReasons(context)
        if (exitReasons.isEmpty()) {
            appendLine("(无记录或系统不支持)")
        } else {
            exitReasons.forEach { appendLine(it) }
        }
        appendLine()
        appendLine("===== Logs =====")
        append(state.printMessageToString())
        appendLine()
        appendLine("===== End of Diagnostics =====")
    }

/**
 * 读取崩溃报告：覆盖所有候选目录（应用专属外部目录 / 内部目录 / 用户目录），
 * 按文件修改时间从新到旧取 [maxFiles] 份，每份截取前 [maxLinesPerFile] 行。
 * 旧实现只读第一个目录的「文件名最大」的一份——写盘失败或跨目录时会漏掉最新崩溃。
 * 崩溃文件会同时写入多个候选目录（任何一条通路成功即可取证），同一文件名只收录一次，
 * 否则导出会出现三段完全相同的内容挤占配额。
 */
private fun recentCrashLogs(
    context: android.content.Context,
    maxFiles: Int,
    maxLinesPerFile: Int,
): List<List<String>> {
    val crashes =
        dev.dimension.flare.BootLog
            .candidateDirs(context)
            .flatMap { dir ->
                dir
                    .listFiles { f -> f.name.startsWith("crash-") }
                    .orEmpty()
                    .toList()
            }
            .distinctBy { it.name }
            .sortedByDescending { it.lastModified() }
            .take(maxFiles)
    return crashes.map { file -> runCatching { file.readLines().take(maxLinesPerFile) }.getOrDefault(emptyList()) }
}

/**
 * 读取系统记录的历史退出原因（ActivityManager.getHistoricalProcessExitReasons，API 30+）。
 *
 * 「打开页面即闪退但日志系统毫无记录」的根因是那些闪退发生在 native 层（SIGSEGV/SIGABRT/OOM kill），
 * 完全不经过 Java 的 UncaughtExceptionHandler；只有系统的 ApplicationExitInfo 留有
 * 原因码、描述与 trace 文件路径。诊断导出附带它，才能定位这类进程级崩溃。
 */
private fun collectExitReasons(context: android.content.Context): List<String> {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return emptyList()
    return runCatching {
        val am = context.getSystemService(android.app.ActivityManager::class.java) ?: return emptyList()
        val reasons =
            am.getHistoricalProcessExitReasons(context.packageName, 0, 6).orEmpty()
        reasons.map { info ->
            buildString {
                appendLine("----- ExitInfo -----")
                appendLine("Timestamp: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", java.util.Locale.US).format(java.util.Date(info.timestamp))}")
                appendLine("Reason: ${info.reason}")
                appendLine("Description: ${info.description}")
                val trace = runCatching { info.traceInputStream }.getOrNull()
                if (trace != null) {
                    appendLine("Trace (前 120 行):")
                    runCatching {
                        trace.bufferedReader().readLines().take(120).forEach { appendLine(it) }
                    }
                }
            }
        }
    }.getOrDefault(emptyList())
}
