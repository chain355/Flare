package dev.dimension.flare

import android.app.Application
import android.content.Context
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.allowPartialImage
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import coil3.video.VideoFrameDecoder
import dev.dimension.flare.common.AnimatedPngDecoder
import dev.dimension.flare.common.AnimatedWebPDecoder
import dev.dimension.flare.common.CorruptImageRetryInterceptor
import dev.dimension.flare.common.StaticFirstFrameBypassDecoderFactory
import dev.dimension.flare.common.StaticFirstFrameDecoderFactory
import dev.dimension.flare.data.database.CacheDatabaseMaintenance
import dev.dimension.flare.di.AndroidKoinApplication
import dev.dimension.flare.di.koinGet
import dev.dimension.flare.feature.plugin.PluginSubsystemV1
import dev.dimension.flare.ui.component.proxyImageFetcherFactory
import com.itos.coui.theme.Coui
import com.itos.coui.material3.CouiMaterial3Style
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import dev.dimension.flare.ui.screen.settings.StorageLimitEnforcer
import org.koin.android.ext.koin.androidContext
import org.koin.plugin.module.dsl.startKoin

class App :
    Application(),
    SingletonImageLoader.Factory {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // 最早期启动日志：此时 Compose / Koin / 主题都还没初始化，
        // 冷启动闪退也能在磁盘上留下痕迹（应用专属外部目录，无需任何权限）。
        runCatching {
            BootLog.install(base)
            installCrashLogging()
        }
    }

    override fun onCreate() {
        super.onCreate()
        BootLog.line("boot", "Application.onCreate")
        // 上一次启动若在首帧前后崩溃，本次先降级为 Material 外观，避免崩溃循环。
        if (BootLog.isRetryAfterCrash(this)) {
            dev.dimension.flare.ui.component.CouiRuntime.enabled = false
            dev.dimension.flare.ui.component.CouiRuntime.safeModeReason = "检测到上次启动异常，已降级为安全模式"
            BootLog.line("boot", "safe mode ON (previous startup crashed)")
        }
        runCatching {
            // COUI（ColorOS 17 凝光视效）进程级初始化：让 COUI 组件默认值随宿主 MaterialTheme 适配
            Coui.initialize(defaultStyle = CouiMaterial3Style())
        }.onFailure {
            BootLog.line("boot", "Coui.initialize failed: ${it.stackTraceToString()}")
            throw it
        }
        BootLog.line("boot", "Coui.initialize done")
        startKoin<AndroidKoinApplication> {
            androidContext(this@App)
        }
        BootLog.line("boot", "Koin started")
        // 应用内日志同步外发到文件：应用日志页进不去时，磁盘上仍有完整上下文。
        dev.dimension.flare.data.repository.DebugLog.sink = { line ->
            runCatching {
                line.lineSequence().forEach { BootLog.line("app", it) }
            }
        }
        BootLog.line("boot", "Application.onCreate done")
        koinGet<CacheDatabaseMaintenance>().scheduleIdleOptimize()
        // 存储上限自动清理：进程存活期间周期性检查，达到上限后按
        // 图片缓存 ＞ 帖子缓存 ＞ 浏览记录 的顺序清理到上限以下。
        koinGet<CoroutineScope>().launch(Dispatchers.IO) {
            delay(5_000)
            while (isActive) {
                runCatching { StorageLimitEnforcer.enforceIfNeeded(this@App) }
                delay(30_000)
            }
        }
    }

    /** 我们自己的记录器实例：用于识别处理链是否被第三方替换。 */
    @Volatile
    private var ownHandler: Thread.UncaughtExceptionHandler? = null

    /** 全局崩溃捕获：未捕获异常写入应用日志，随后交还系统默认处理。 */
    private fun installCrashLogging() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        val handler =
            Thread.UncaughtExceptionHandler { thread, throwable ->
                // 先同步落盘：进程随时会被系统杀掉，异步任务来不及执行。
                runCatching {
                    BootLog.crash(this, thread.name, throwable)
                }
                runCatching {
                    dev.dimension.flare.data.repository.DebugLog.crash(thread.name, throwable)
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
        ownHandler = handler
        Thread.setDefaultUncaughtExceptionHandler(handler)
    }

    /**
     * 自愈：确保崩溃记录器始终位于未捕获异常处理链的最前面。
     * 若第三方（如崩溃上报 SDK）在启动后替换了默认处理器且没有把我们串上，
     * 崩溃日志会静默失效——这里检查链头，不是自己的记录器就重新包一层。
     * 在 Activity onCreate/onResume 调用，成本可忽略。
     */
    fun ensureCrashLoggingChain() {
        val current = Thread.getDefaultUncaughtExceptionHandler() ?: return
        if (current === ownHandler) return
        val previous = current
        val wrapped =
            Thread.UncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    BootLog.crash(this, thread.name, throwable)
                }
                previous.uncaughtException(thread, throwable)
            }
        ownHandler = wrapped
        Thread.setDefaultUncaughtExceptionHandler(wrapped)
        BootLog.line("boot", "crash logging chain re-asserted (was replaced by third-party handler)")
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Android 13 and earlier can still report foreground memory pressure.
        @Suppress("DEPRECATION")
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            koinGet<CoroutineScope>().launch {
                koinGet<PluginSubsystemV1>().onMemoryPressure()
            }
        }
        @Suppress("DEPRECATION")
        when {
            level >= TRIM_MEMORY_UI_HIDDEN -> {
                koinGet<CoroutineScope>().launch {
                    val maintenance = koinGet<CacheDatabaseMaintenance>()
                    maintenance.checkpointPassive()
                    maintenance.shrinkMemory()
                }
            }

            level >= TRIM_MEMORY_RUNNING_LOW -> {
                koinGet<CoroutineScope>().launch {
                    koinGet<CacheDatabaseMaintenance>().shrinkMemory()
                }
            }
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        lateinit var imageLoader: ImageLoader
        imageLoader =
            ImageLoader
                .Builder(context)
                .components {
                    add(CorruptImageRetryInterceptor { imageLoader.diskCache })
                    if (Build.VERSION.SDK_INT >= 28) {
                        add(factory = StaticFirstFrameBypassDecoderFactory(AnimatedImageDecoder.Factory()))
                    } else {
                        add(StaticFirstFrameBypassDecoderFactory(GifDecoder.Factory()))
                    }
                    add(AnimatedPngDecoder.Factory())
                    add(SvgDecoder.Factory())
                    add(AnimatedWebPDecoder.Factory())
                    add(StaticFirstFrameDecoderFactory())
                    add(VideoFrameDecoder.Factory())
                    add(
                        proxyImageFetcherFactory(),
                    )
                }.allowPartialImage(false)
                .crossfade(true)
                .build()
        return imageLoader
    }
}
