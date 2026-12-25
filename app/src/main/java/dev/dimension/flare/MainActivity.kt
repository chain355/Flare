package dev.dimension.flare

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.ComposeRuntimeFlags
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ExperimentalComposeApi
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.dimension.flare.common.AndroidDownloadManager
import dev.dimension.flare.common.ProvideAndroidMediaSavePicker
import dev.dimension.flare.feature.plugin.management.PluginRuntimeLifecycleFacadeV1
import dev.dimension.flare.ui.AppContainer
import dev.dimension.flare.ui.component.platform.LocalWifiState
import dev.dimension.flare.ui.component.status.ProvideAndroidTimelineMediaActions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private var keepSplashOnScreen = true
    private val downloadManager by inject<AndroidDownloadManager>()
    private val wifiStateFlow by lazy {
        observeWifiStateAsFlow()
    }

    @OptIn(ExperimentalComposeUiApi::class, ExperimentalComposeApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { keepSplashOnScreen }
        enableEdgeToEdge()
        ComposeUiFlags.isMediaQueryIntegrationEnabled = true
        ComposeRuntimeFlags.isLinkBufferComposerEnabled = true
        super.onCreate(savedInstanceState)
        BootLog.line("boot", "MainActivity.onCreate super done")
        // 链路自愈：若第三方在上一次会话后替换了默认崩溃处理器，重新把记录器串回链头。
        (application as? App)?.ensureCrashLoggingChain()
        try {
            setContent {
                BootLog.line("boot", "first composition")
                val wifiState by wifiStateFlow.collectAsState(false)
                CompositionLocalProvider(
                    LocalWifiState provides wifiState,
                ) {
                    ProvideAndroidMediaSavePicker {
                        ProvideAndroidTimelineMediaActions {
                            AppContainer(
                                afterInit = {
                                    BootLog.line("boot", "AppContainer ready")
                                    // 首帧组合与业务容器都成功，视为健康启动：清零崩溃计数。
                                    BootLog.markHealthy(this@MainActivity)
                                    keepSplashOnScreen = false
                                    if (dev.dimension.flare.ui.component.CouiRuntime.safeMode) {
                                        android.widget.Toast
                                            .makeText(
                                                this@MainActivity,
                                                "COUI 视效已降级为安全模式（上次启动异常），日志见 ${BootLog.logDirPath}",
                                                android.widget.Toast.LENGTH_LONG,
                                            ).show()
                                    }
                                },
                            )
                        }
                    }
                }
            }
            BootLog.line("boot", "setContent returned")
        } catch (throwable: Throwable) {
            // 首帧组合期异常：先落盘，再用一个不含任何 COUI / 主题依赖的极简界面兜底，
            // 避免「冷启动直接闪退、什么都看不到、日志也导不出」。
            BootLog.crash(this, Thread.currentThread().name, throwable)
            keepSplashOnScreen = false
            runCatching {
                setContent {
                    StartupFailureScreen(throwable)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        setIntent(intent)
        super.onNewIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        downloadManager.onResume()
        PluginRuntimeLifecycleFacadeV1().setForeground(true)
    }

    override fun onPause() {
        super.onPause()
        downloadManager.onPause()
        PluginRuntimeLifecycleFacadeV1().setForeground(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        // 正常退出（用户返回键结束 / 系统正常回收）时写入优雅退出标记；
        // 下次启动若发现上一会话日志没有该标记，即可判定为原生崩溃 / OOM / 进程硬杀。
        if (isFinishing) {
            BootLog.markSessionEnd()
        }
    }
}

private fun Context.observeWifiStateAsFlow() =
    callbackFlow {
        val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkRequest =
            NetworkRequest
                .Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
        val networkCallback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    trySend(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
                }
            }
        connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
        val currentNetwork = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(currentNetwork)
        trySend(caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true)
        awaitClose {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

/**
 * 启动失败兜底界面：刻意不使用 COUI / 应用主题 / 依赖注入，
 * 只保证「能显示、能滚动、能看到异常摘要与日志路径」，方便直接截图取证。
 */
@Composable
private fun StartupFailureScreen(throwable: Throwable) {
    val detail =
        remember(throwable) {
            buildString {
                appendLine("启动失败：${throwable::class.qualifiedName}")
                appendLine(throwable.message.orEmpty())
                appendLine()
                throwable.stackTrace.take(12).forEach { appendLine("at $it") }
                appendLine()
                appendLine("日志目录：")
                appendLine(BootLog.logDirPath)
            }
        }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color(0xFF101114))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
    ) {
        Text(
            text = "Flare 启动异常",
            color = Color(0xFFFF6B6B),
            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = detail,
            color = Color(0xFFE6E6E6),
            style = TextStyle(fontSize = 12.sp),
        )
    }
}
