package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.Dialog

/**
 * 弹窗内容的最大高度：不写死具体 dp，而是跟随屏幕高度伸缩。
 *
 * 参考分享面板（[dev.dimension.flare.ui.component.BottomSheetSceneStrategy]）的经验——
 * 容器只提供「有界上界」，矮内容按自然高度展开、高内容顶到上界后自身滚动。
 * 这里保留 [reserved] 给标题栏、按钮区与弹窗窗口留白，避免内容把确认按钮顶出屏幕。
 *
 * 用法：内容 Column 上 `heightIn(max = couiDialogContentMaxHeight())` + `verticalScroll(...)`。
 */
@Composable
fun couiDialogContentMaxHeight(reserved: Dp = 200.dp): Dp =
    (LocalConfiguration.current.screenHeightDp.dp - reserved).coerceAtLeast(240.dp)

/**
 * COUI 确认弹窗：标题 + 正文 + 强调色胶囊确认按钮（Primary）+ 次级取消按钮，
 * 与 ColorOS 系统「确认弹窗」样式一致，带凝光材质。
 *
 * 无 COUI（安全模式 / 低版本）时回退到 Material3 AlertDialog。
 * 输入类、自定义内容槽位的弹窗请继续使用 [CouiAlertDialog]（Material 兜底）。
 */
@Composable
fun CouiConfirmDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
) {
    val couiEnabled =
        CouiRuntime.enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!couiEnabled) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(text = title) },
            text = message?.let { { Text(text = it) } },
            confirmButton = {
                TextButton(onClick = onConfirm) { Text(text = confirmText) }
            },
            dismissButton =
                dismissText?.let {
                    {
                        TextButton(onClick = { (onDismiss ?: onDismissRequest).invoke() }) {
                            Text(text = it)
                        }
                    }
                },
        )
        return
    }
    // 弹窗承载在独立窗口中：必须使用窗口级采样源（rememberCouiWindowBackdrop）才能对
    // 弹窗背后的页面内容做模糊（页面内的 LocalFlareCouiBackdrop 采样节点不在本窗口）。
    val backdrop =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            com.itos.coui.menu.rememberCouiWindowBackdrop()
        } else {
            null
        }
    val dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    Dialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        confirmAction =
            CouiDialogAction(
                text = confirmText,
                onClick = {
                    onConfirm()
                },
                enabled = confirmEnabled,
                style = CouiDialogActionStyle.Primary,
                // 确认键强调色跟随系统主题色（Material You primary），
                // 不再使用库默认蓝；弹窗整体样式不动（第 7 项）。
                colors =
                    com.itos.coui.dialog.CouiDialogDefaults.primaryActionColors(
                        androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    ),
            ),
        dark = dark,
        title = title,
        message = message,
        dismissAction =
            dismissText?.let {
                CouiDialogAction(
                    text = it,
                    onClick = {
                        (onDismiss ?: onDismissRequest).invoke()
                    },
                )
            },
        backdrop = backdrop,
        // 第 11 项：弹窗内开启凝光模糊材质（全局所有 COUI 内容弹窗/确认弹窗生效）。
        material = com.itos.coui.dialog.CouiDialogDefaults.material(dark),
        // 窗口外的正文保持旧版「清晰 + 压暗」；窗口内的 COUI 材质（半透明玻璃 + 凝光）
        // 由库 Dialog 本体提供，不再做系统级跨窗口背景模糊。
        content = {},
    )
}

/**
 * COUI 自定义内容确认弹窗：标题 + 任意正文内容（复选框、列表等）+ Primary 确认 + 次级取消，
 * 样式与 [CouiConfirmDialog] 一致（凝光材质、主题色确认键）。
 * 无 COUI 时回退到 Material3 AlertDialog。
 */
@Composable
fun CouiContentDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
) {
    val couiEnabled =
        CouiRuntime.enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!couiEnabled) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(text = title) },
            text = {
                androidx.compose.foundation.layout.Column { content() }
            },
            confirmButton = {
                TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text(text = confirmText) }
            },
            dismissButton =
                dismissText?.let {
                    {
                        TextButton(onClick = { (onDismiss ?: onDismissRequest).invoke() }) {
                            Text(text = it)
                        }
                    }
                },
        )
        return
    }
    val backdrop =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            com.itos.coui.menu.rememberCouiWindowBackdrop()
        } else {
            null
        }
    val dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    Dialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        confirmAction =
            CouiDialogAction(
                text = confirmText,
                onClick = { onConfirm() },
                enabled = confirmEnabled,
                style = CouiDialogActionStyle.Primary,
                colors =
                    com.itos.coui.dialog.CouiDialogDefaults.primaryActionColors(
                        androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    ),
            ),
        dark = dark,
        title = title,
        dismissAction =
            dismissText?.let {
                CouiDialogAction(
                    text = it,
                    onClick = { (onDismiss ?: onDismissRequest).invoke() },
                )
            },
        backdrop = backdrop,
        // 第 11 项：弹窗内开启凝光模糊材质（全局所有 COUI 内容弹窗/确认弹窗生效）。
        material = com.itos.coui.dialog.CouiDialogDefaults.material(dark),
        // 内容与窗口边缘之间留出边距（COUI Dialog 的 content 槽不带内边距，直接放内容会顶边）。
        //
        // 高度策略：COUI Dialog 内部已把 content 槽放在
        // `Column(Modifier.weight(1f, fill = false).verticalScroll(...))` 里——
        // 槽自身有界且可滚动（内容多时铺满标题/按钮之外的剩余空间，接近整屏），
        // 槽内子项被无界高度测量。这里因此不能再叠一层 heightIn 上界：
        // 任何写死的上界都会把弹窗压矮（上一版 screen-200 上界正是弹窗铺不满的原因）。
        // 需要固定高度的是槽内的 Lazy* 容器（无界测量会崩），用 couiDialogContentMaxHeight() 约束。
        content = {
            // 上下 16dp 放在「滚动视口」外侧：短内容按自然高度展开，
            // 长内容在视口内滚动，首尾始终与按钮区保持 16dp，而不是跟着内容滚走。
            androidx.compose.foundation.layout.Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
            ) {
                androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
                androidx.compose.foundation.layout.Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            // 上限必须小于 Dialog 卡片里标题/按钮之外的真实剩余高度（约 460dp）：
                            // 超出会让外层 Dialog 也变成可滚动，尾部的 16dp 留白被滚出视口，
                            // 内容看起来就贴在按钮上了。这里最多 420dp，保持短内容自然高度。
                            .heightIn(max = couiDialogContentMaxHeight(260.dp).coerceAtMost(420.dp))
                            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                ) {
                    content()
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
            }
        },
    )
}
