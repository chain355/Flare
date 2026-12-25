package dev.dimension.flare.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import compose.icons.fontawesomeicons.BrandsGroup

/**
 * 酷安图标：只保留 Coolapk 单线标志，不描绿底。
 *
 * 标志路径取自 Lawnicons 的 Coolapk 主题图标（Apache-2.0，lawnchairlauncher/lawnicons），
 * 按 192 画布绘制后缩放进 24dp 画布。
 */
public val BrandsGroup.Coolapk: ImageVector
    get() =
        ImageVector
            .Builder(
                name = "Coolapk",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                group(
                    scaleX = 0.11f,
                    scaleY = 0.11f,
                    translationX = 1.43f,
                    translationY = 1.46f,
                    pivotX = 0f,
                    pivotY = 0f,
                ) {
                    path(
                        fill = null,
                        stroke = SolidColor(Color.White),
                        strokeLineWidth = 18f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    ) {
                        moveTo(99.07f, 78.038f)
                        curveTo(99.07f, 78.038f, 93.952f, 74.148f, 84.639f, 68.212f)
                        curveTo(76.553f, 63.095f, 68.672f, 59.717f, 57.925f, 59.717f)
                        curveTo(31.723f, 59.717f, 22f, 78.755f, 22f, 94.926f)
                        curveTo(22f, 123.38f, 44.722f, 131.363f, 59.256f, 131.363f)
                        curveTo(96.512f, 131.363f, 125.068f, 63.402f, 129.367f, 59f)
                        lineTo(170f, 133.103f)
                        lineTo(125.785f, 99.532f)
                    }
                }
            }.build()
