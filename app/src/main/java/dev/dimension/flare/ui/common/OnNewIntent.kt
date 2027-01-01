package dev.dimension.flare.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.util.Consumer

private fun Context.getActivity(): Activity {
    if (this is Activity) return this
    return if (this is ContextWrapper) baseContext.getActivity() else getActivity()
}

@Composable
fun OnNewIntent(
    withOnCreateIntent: Boolean = false,
    onNewIntent: (Intent) -> Unit,
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = (context.getActivity() as ComponentActivity)
        fun consume(intent: Intent) {
            onNewIntent(intent)
            // 插件包/外链 intent 只处理一次；避免 Activity 因全屏旋转等重建时重放安装弹窗。
            if (intent.action == Intent.ACTION_VIEW) {
                intent.data = null
                intent.type = null
            }
        }
        val listener = Consumer<Intent> { consume(it) }
        activity.addOnNewIntentListener(listener)
        if (withOnCreateIntent) {
            consume(activity.intent)
        }
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
}
