package dev.dimension.flare.data.repository

import dev.dimension.flare.common.PlatformDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.native.HiddenFromObjC
import kotlin.time.Clock

public object DebugRepository {
    // 导出诊断需要足够长的历史：默认也保留最近 500 条，开启详细模式后保留 5000 条。
    // 很多问题只能靠崩溃前的普通日志定位，因此 INFO 日志不再依赖「详细日志」开关。
    private const val MAX_MESSAGES = 500
    private const val DEBUG_MAX_MESSAGES = 5000
    private val _messages = MutableStateFlow<List<String>>(emptyList())
    private val _enabled = MutableStateFlow(false)
    private val scope = CoroutineScope(PlatformDispatchers.IO)

    public val enabled: kotlinx.coroutines.flow.SharedFlow<Boolean> get() = _enabled.asSharedFlow()
    public val messages: kotlinx.coroutines.flow.SharedFlow<List<String>> get() = _messages.asSharedFlow()
    internal val isEnabled: Boolean
        get() = _enabled.value

    internal fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
        if (!enabled) {
            _messages.value = _messages.value.takeLast(MAX_MESSAGES)
        }
    }

    private val messageLimit: Int
        get() = if (_enabled.value) DEBUG_MAX_MESSAGES else MAX_MESSAGES

    private fun timestamp(): String {
        val millis = Clock.System.now().toEpochMilliseconds()
        val seconds = millis / 1000
        val day = seconds / 86400
        val timeOfDay = seconds % 86400
        val hour = timeOfDay / 3600
        val minute = (timeOfDay % 3600) / 60
        val second = timeOfDay % 60
        val ms = millis % 1000
        return buildString {
            append(hour.toString().padStart(2, '0'))
            append(':')
            append(minute.toString().padStart(2, '0'))
            append(':')
            append(second.toString().padStart(2, '0'))
            append('.')
            append(ms.toString().padStart(3, '0'))
        }
    }

    public fun log(message: String) {
        val line = "[${timestamp()}] INFO: " + LogSanitizer.sanitize(message)
        scope.launch {
            _messages.value = (_messages.value + line).takeLast(messageLimit)
        }
        DebugLog.sink?.invoke(line)
    }

    public fun error(exception: Throwable) {
        if (exception is CancellationException) {
            // Ignore cancellation exceptions
            return
        }
        val message =
            buildString {
                appendLine("[${timestamp()}] ERROR: ${exception::class.simpleName}: ${exception.message}")
                appendLine("Stacktrace:")
                append(exception.stackTraceToString())
            }
        scope.launch {
            _messages.value = (_messages.value + LogSanitizer.sanitize(message)).takeLast(messageLimit)
        }
        DebugLog.sink?.invoke(message)
    }

    /** 捕获进程级崩溃（未捕获异常），崩溃信息同步入库（不受开关限制），进程随即终止。 */
    public fun crash(threadName: String?, throwable: Throwable) {
        val message =
            buildString {
                appendLine("[${timestamp()}] CRASH: uncaught exception on thread ${threadName ?: "unknown"}")
                appendLine("Exception: ${throwable::class.simpleName}: ${throwable.message}")
                append("Stacktrace:")
                append(throwable.stackTraceToString())
            }
        // 同步写入：崩溃后进程会立即退出，异步协程不会被执行。
        _messages.value = (_messages.value + LogSanitizer.sanitize(message)).takeLast(DEBUG_MAX_MESSAGES)
    }

    internal fun clear() {
        scope.launch {
            _messages.value = emptyList()
        }
    }

    internal fun printToString(): String = LogSanitizer.sanitize(_messages.value.joinToString(separator = "\n"))
}

/**
 * 应用层日志门面：供 Android/iOS 壳工程捕获崩溃与关键事件。
 * DebugRepository 是模块内部实现，跨模块通过该门面访问。
 */
@HiddenFromObjC
public object DebugLog {
    /**
     * 日志外发通道：Android 壳注入后，每条日志都会被同步写入文件。
     *
     * 冷启动闪退时应用内日志页无法进入，必须有一条不依赖 UI 的落盘通路。
     */
    @HiddenFromObjC
    public var sink: ((String) -> Unit)? = null

    public fun error(exception: Throwable) {
        DebugRepository.error(exception)
    }

    public fun crash(threadName: String?, throwable: Throwable) {
        DebugRepository.crash(threadName, throwable)
    }

    public fun message(message: String) {
        DebugRepository.log(message)
    }
}

/**
 * Executes the given [block] function and returns its encapsulated result as [Result].
 *
 * If the [block] executes successfully, the result is wrapped in [Result.success].
 * If an exception is thrown during execution:
 * - The exception is logged to [DebugRepository] with its message and stack trace
 * - The exception is wrapped in [Result.failure] and returned
 *
 * @param R The return type of the block function
 * @param block The function to execute
 * @return A [Result] object containing either the successful result or the failure exception
 */
@HiddenFromObjC
public inline fun <R> tryRun(block: () -> R): Result<R> =
    try {
        Result.success(block())
    } catch (e: Throwable) {
        DebugRepository.error(e)
        Result.failure(e)
    }
