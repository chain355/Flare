package dev.dimension.flare

import android.content.Context

/**
 * 兼容入口：崩溃落盘统一交给 [BootLog]。
 *
 * 目录优先级：应用专属外部目录 `/sdcard/Android/data/<包名>/files/logs/`、
 * 私有内部目录、用户指定的 `/sdcard/000/Cache/Flare 日志/`（需授权）。
 */
internal object CrashLogWriter {
    fun write(
        context: Context,
        threadName: String?,
        throwable: Throwable,
    ) {
        BootLog.crash(context, threadName, throwable)
    }
}
