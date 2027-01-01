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
            val intent = Intent(Intent.ACTION_VIEW, target).apply {
                setPackage("com.coolapk.market")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryOpen { context.startActivity(intent) }) {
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
