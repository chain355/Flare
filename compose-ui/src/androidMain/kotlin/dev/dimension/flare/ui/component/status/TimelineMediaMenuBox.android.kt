package dev.dimension.flare.ui.component.status

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal actual fun TimelineMediaMenuBox(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
    menu: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier.combinedClickable(
                onClick = onClick,
                onLongClick = {
                    onExpandedChange(true)
                },
            ),
    ) {
        // 第 4 项：图片/视频自身必须裁剪到圆角内，但菜单不能被同一层 clipToBounds 裁掉。
        // 内容单独包一层裁剪，菜单放在上层并按 zIndex 抬到媒体之上绘制。
        Box(modifier = Modifier.clipToBounds()) {
            content()
        }
        Box(modifier = Modifier.zIndex(4f)) {
            menu()
        }
    }
}
