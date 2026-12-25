package dev.dimension.flare.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * COUI-Kit 库原版选择箭头（CouiIcons.Filled.Popup / coui_pop_up_next）：
 * 上下两条折线箭头（^ 与 v），无中间竖线、无菱形外框，用于设置选择行与子菜单。
 *
 * 几何直接取自 COUI-Kit `coui/src/main/res/drawable/coui_pop_up_next.xml`，
 * 以 ImageVector 内联（commonMain 不依赖 Android 资源），颜色由宿主 Icon 的 tint 提供。
 */
public val CouiSelectArrowIcon: ImageVector =
    ImageVector
        .Builder(
            name = "CouiSelectArrow",
            defaultWidth = 14.dp,
            defaultHeight = 24.dp,
            viewportWidth = 14f,
            viewportHeight = 24f,
        ).apply {
            // 上箭头 ^
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.199f, 10f)
                lineTo(8.328f, 5.413f)
                lineTo(9.071f, 5.413f)
                lineTo(13.199f, 10f)
            }
            // 下箭头 v
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(13.199f, 14f)
                lineTo(9.071f, 18.587f)
                lineTo(8.328f, 18.587f)
                lineTo(4.199f, 14f)
            }
        }.build()
