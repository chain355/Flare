package dev.dimension.flare.ui.screen.settings

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 三方应用通过 ACTION_VIEW 打开 .fpp 时暂存的待导入文件。 */
internal object PluginFileImport {
    private val _pending = MutableStateFlow<Uri?>(null)
    val pending: StateFlow<Uri?> = _pending.asStateFlow()

    fun request(uri: Uri) {
        _pending.value = uri
    }

    fun consume(uri: Uri) {
        if (_pending.value == uri) _pending.value = null
    }

    fun pluginUriOrNull(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        val mime = intent.type?.lowercase().orEmpty()
        val scheme = uri.scheme?.lowercase().orEmpty()
        // MainActivity 的 ACTION_VIEW 过滤器只注册了 .fpp/插件 MIME；部分文件管理器会把
        // content:// 包装成其他 MIME（如 application/x-fpp）且不带扩展名，这里统一接收。
        if (scheme == "content" || scheme == "file") return uri
        if (mime == "application/x-flare-plugin" || mime == "application/vnd.flare.plugin") return uri
        return null
    }
}
