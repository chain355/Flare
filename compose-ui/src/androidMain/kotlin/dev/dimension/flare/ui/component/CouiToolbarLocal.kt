package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itos.coui.topappbar.TopAppBarButton

/**
 * 标记当前处于 COUI 顶栏的效果作用域内。由 FlareTopAppBar 的 COUI 分支提供，
 * 顶栏按钮（含 PlatformIconButton 的 Android 实现）据此决定使用凝光 TopAppBarButton
 * 还是 Material 按钮，避免非顶栏场景误用崩溃。
 */
public val LocalFlareCouiToolbarScope: androidx.compose.runtime.ProvidableCompositionLocal<Boolean> =
    androidx.compose.runtime.staticCompositionLocalOf<Boolean> { false }

/**
 * 顶栏凝光按钮的采样 backdrop：由 app 顶栏在提供 [LocalFlareCouiToolbarScope] 时一并注入。
 *
 * 关键点：COUI 的 [TopAppBarButton] 必须处于「顶栏效果作用域」（LocalCouiToolbarBackdrop 非空）内，
 * 否则抛「顶栏按钮必须位于顶栏效果作用域内」。自绘大标题顶栏没有 COUI TopAppBar 宿主，
 * 因此通过本 CompositionLocal 传入 backdrop，并用 TopAppBarSurface（透明背景）显式建立作用域。
 */
/** 正文/页面级 COUI 采样源：供 compose-ui 内的凝光玻璃控件（如关注按钮）做背景模糊。 */
public val LocalFlareBackdrop: androidx.compose.runtime.ProvidableCompositionLocal<com.itos.coui.backdrop.CouiBackdrop?> =
    androidx.compose.runtime.staticCompositionLocalOf<com.itos.coui.backdrop.CouiBackdrop?> { null }

public val LocalFlareToolbarBackdrop: androidx.compose.runtime.ProvidableCompositionLocal<com.itos.coui.backdrop.CouiBackdrop?> =
    androidx.compose.runtime.staticCompositionLocalOf<com.itos.coui.backdrop.CouiBackdrop?> { null }

/**
 * 顶栏凝光按钮宿主：在 COUI 顶栏作用域内（API 34+）渲染 TopAppBarButton（圆形玻璃底 + 凝光轮廓光），
 * 其余场景渲染 Material IconButton。供 commonMain 组件（如 ProfileMenu 的「…」触发钮）
 * 通过 expect/actual 在 Android 上获得与返回键一致的顶栏按钮样式。
 */
@Composable
public actual fun ToolbarGlowButtonHost(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalFlareToolbarBackdrop.current
    if (backdrop != null && LocalFlareCouiToolbarScope.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        // 显式建立顶栏效果作用域，兼容自绘大标题顶栏与真 COUI 顶栏。
        com.itos.coui.topappbar.TopAppBarSurface(backdrop = backdrop, backgroundAlpha = 0f) {
            TopAppBarButton(
                onClick = onClick,
                enabled = enabled,
                // 库内默认是 widthIn(60.dp)+height(40.dp)，会被拉成椭圆；
                // requiredSize 强制 40x40 正方形，与左侧圆形按钮一致。
                modifier = modifier.then(Modifier.requiredSize(40.dp)),
            ) {
                Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    content()
                }
            }
        }
    } else {
        IconButton(onClick = onClick, enabled = enabled, modifier = modifier) {
            content()
        }
    }
}
