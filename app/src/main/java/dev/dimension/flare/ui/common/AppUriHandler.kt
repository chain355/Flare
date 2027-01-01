package dev.dimension.flare.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.platform.UriHandler
import androidx.core.net.toUri

internal class AppUriHandler(
    private val context: Context,
    private val fallback: UriHandler,
    private val inAppBrowser: Boolean,
    private val onFailure: () -> Unit,
) : UriHandler {
    override fun openUri(uri: String) {
        val target = uri.trim().toUri().normalizeScheme()
        val isWebLink = target.scheme == "http" || target.scheme == "https"
        if (target.scheme.isNullOrEmpty() || (isWebLink && target.host.isNullOrEmpty())) {
            onFailure()
            return
        }
        // 酷安原帖优先交给官方 App 打开，未安装时再走浏览器/应用内浏览器。
        if (isWebLink && target.host?.endsWith("coolapk.com", ignoreCase = true) == true) {
            if (openWithCoolapk(target.toString())) {
                return
            }
        }
        if (inAppBrowser && isWebLink && tryOpen { CustomTabsIntent.Builder().build().launchUrl(context, target) }) {
            return
        }
        if (!tryOpen { fallback.openUri(target.toString()) }) {
            onFailure()
        }
    }


    private fun openWithCoolapk(url: String): Boolean {
        val uri = url.toUri()
        val feedId =
            uri.pathSegments
                .let { segments ->
                    val index = segments.indexOf("feed")
                    if (index >= 0) segments.getOrNull(index + 1)?.takeIf { it.isNotBlank() } else null
                }
        val candidates =
            buildList {
                if (feedId != null) {
                    // 旧版酷安对 https 应用链接支持不完整，优先尝试其自有 scheme。
                    add("coolmarket://com.coolapk.market/feed/$feedId")
                    add("coolapk://feed/$feedId")
                }
                add(url)
                if (uri.scheme == "https") add(url.replaceFirst("https://", "http://"))
            }
        for (candidate in candidates) {
            val intent =
                Intent(Intent.ACTION_VIEW, candidate.toUri()).apply {
                    setPackage("com.coolapk.market")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            val resolved = runCatching { context.packageManager.resolveActivity(intent, 0) }.getOrNull()
            if (resolved != null && tryOpen { context.startActivity(intent) }) {
                return true
            }
        }
        return false
    }

    private inline fun tryOpen(block: () -> Unit): Boolean =
        try {
            block()
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: IllegalArgumentException) {
            // Compose wraps ActivityNotFoundException in IllegalArgumentException.
            false
        } catch (_: SecurityException) {
            false
        }
}
