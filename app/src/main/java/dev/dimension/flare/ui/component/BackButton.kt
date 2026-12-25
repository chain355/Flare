package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType.Companion.NonZero
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap.Companion.Butt
import androidx.compose.ui.graphics.StrokeJoin.Companion.Miter
import androidx.compose.ui.graphics.vector.ImageVector.Builder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiColor
import compose.icons.FontAwesomeIcons
import dev.dimension.flare.R

/**
 * 左上角返回按钮：Android 14+ 使用 COUI 圆形凝光按钮视觉（主题强调色 + 圆形胶囊 + 悬浮投影），
 * 低版本回退到 Material 图标按钮，保证兼容。
 */
@Composable
fun BackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = LocalFlareCouiBackdrop.current
    if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        // COUI 凝光返回按钮：TopAppBarButton 必须位于「顶栏效果作用域」（LocalCouiToolbarBackdrop 非空）内，
        // 否则抛 IllegalStateException「顶栏按钮必须位于顶栏效果作用域内」——这正是设置页/通知页/
        // 个人主页/详情页评论区闪退的根因：这些页面用的是自绘大标题顶栏，没有 COUI TopAppBar 宿主。
        // 统一用 TopAppBarSurface（透明背景）显式建立作用域，与 CouiGlowIconButton 同款做法，
        // 使官方凝光按钮在真顶栏和自绘顶栏下都能安全渲染。背景 Alpha=0 不叠加任何底材。
        com.itos.coui.topappbar.TopAppBarSurface(
            backdrop = backdrop,
            backgroundAlpha = 0f,
        ) {
            com.itos.coui.topappbar.TopAppBarButton(
                onClick = onBack,
                modifier = modifier,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = FontAwesomeIcons.BackArrow,
                    contentDescription = stringResource(id = R.string.navigate_back),
                    // 图标固定黑白，不随主题强调色。
                    tint = if (com.itos.coui.theme.CouiTheme.isDark) Color.White else Color.Black,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val isDark = androidx.compose.foundation.isSystemInDarkTheme()
        val couiTint = if (isDark) Color.White else Color.Black
        Box(
            modifier =
                modifier
                    .padding(horizontal = 16.dp)
                    .size(40.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        color =
                            if (isDark) {
                                Color(0xFF1E1E1E)
                            } else {
                                Color.White
                            },
                    ).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                imageVector = FontAwesomeIcons.BackArrow,
                contentDescription = stringResource(id = R.string.navigate_back),
                tint = couiTint,
                modifier = Modifier.size(20.dp),
            )
        }
    } else {
        FilledTonalIconButton(
            onClick = onBack,
            modifier = modifier.padding(horizontal = 16.dp),
            colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
        ) {
            FAIcon(
                imageVector = FontAwesomeIcons.BackArrow,
                contentDescription = stringResource(id = R.string.navigate_back),
            )
        }
    }
}

val FontAwesomeIcons.BackArrow by lazy {
    Builder(
        name = "Arrow",
        defaultWidth = 448.0.dp,
        defaultHeight = 512.0.dp,
        viewportWidth = 448.0f,
        viewportHeight = 512.0f,
        autoMirror = true,
    ).apply {
        path(
            fill = SolidColor(Color(0xFF000000)),
            stroke = null,
            strokeLineWidth = 0.0f,
            strokeLineCap = Butt,
            strokeLineJoin = Miter,
            strokeLineMiter = 4.0f,
            pathFillType = NonZero,
        ) {
            moveTo(9.4f, 233.4f)
            curveToRelative(-12.5f, 12.5f, -12.5f, 32.8f, 0.0f, 45.3f)
            lineToRelative(160.0f, 160.0f)
            curveToRelative(12.5f, 12.5f, 32.8f, 12.5f, 45.3f, 0.0f)
            reflectiveCurveToRelative(12.5f, -32.8f, 0.0f, -45.3f)
            lineTo(109.2f, 288.0f)
            lineTo(416.0f, 288.0f)
            curveToRelative(17.7f, 0.0f, 32.0f, -14.3f, 32.0f, -32.0f)
            reflectiveCurveToRelative(-14.3f, -32.0f, -32.0f, -32.0f)
            lineToRelative(-306.7f, 0.0f)
            lineTo(214.6f, 118.6f)
            curveToRelative(12.5f, -12.5f, 12.5f, -32.8f, 0.0f, -45.3f)
            reflectiveCurveToRelative(-32.8f, -12.5f, -45.3f, 0.0f)
            lineToRelative(-160.0f, 160.0f)
            close()
        }
    }.build()
}
