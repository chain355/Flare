package dev.dimension.flare.ui.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 平台无关的 COUI 原生菜单条目。Android 侧映射到 CouiMenuItem，
 * 由 COUI Menu 负责玻璃材质、按压胶囊、选中高亮和跟手弹出。
 */
public data class CouiMenuEntry<T>(
    val value: T,
    val text: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val selected: Boolean = false,
    val checked: Boolean? = null,
    val dividerBefore: Boolean = false,
    val iconTint: Color? = null,
)

@Composable
public expect fun <T> CouiChoiceMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<CouiMenuEntry<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    headerText: String? = null,
    anchor: CouiMenuTouchAnchor? = null,
)
