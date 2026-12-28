package dev.dimension.flare.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.dimension.flare.ui.model.UiText
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.itos.coui.theme.CouiColor

@Composable
internal fun PillTab(
    title: UiText,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val contentColor = LocalContentColor.current
    Tab(
        modifier = Modifier.clip(CircleShape),
        selected = selected,
        onClick = onClick,
        selectedContentColor = contentColor,
        unselectedContentColor = contentColor,
    ) {
        Text(text = title, modifier = Modifier.padding(8.dp))
    }
}

/**
 * COUI 风格凝光胶囊 Tab 指示器：选中项以全圆角胶囊高亮，取代 Material 下划线。
 * 在胶囊内叠加 COUI 强调色的顶部高光与半透明玻璃底，形成「凝光」质感。
 * matchContentSize = false 让胶囊贴合 tab 槽位宽度，视觉更饱满。
 */
@Composable
internal fun TabIndicatorScope.TabRowIndicator(
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    selectedColor: Color = Color.Unspecified,
) {
    val isDark = isSystemInDarkTheme()
    val accent = if (isDark) CouiColor.Night.BLUE else CouiColor.Day.BLUE
    val glassBase =
        if (isDark) {
            Color(0xFF2A2D31)
        } else {
            Color(0xFFE8ECF2)
        }
    val target = if (selectedColor != Color.Unspecified) selectedColor else glassBase
    val animatedColor by animateColorAsState(targetValue = target, label = "tabIndicatorColor")
    val highlight =
        Brush.verticalGradient(
            colors =
                listOf(
                    accent.copy(alpha = 0.28f),
                    accent.copy(alpha = 0.06f),
                    Color.Transparent,
                ),
        )
    Box(
        modifier
            .tabIndicatorOffset(selectedIndex, matchContentSize = false)
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(color = animatedColor)
            .drawBehind {
                // 顶部凝光高光：模拟 COUI 玻璃胶囊受光面。
                drawRect(
                    brush = highlight,
                    topLeft = Offset(0f, 0f),
                    size = size.copy(height = size.height * 0.75f),
                )
            }
            .zIndex(-1f),
    )
}
