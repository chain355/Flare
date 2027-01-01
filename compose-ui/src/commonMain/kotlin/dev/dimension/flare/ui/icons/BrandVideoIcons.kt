package dev.dimension.flare.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import compose.icons.fontawesomeicons.BrandsGroup

public val BrandsGroup.Douyin: ImageVector
    get() =
        ImageVector
            .Builder(
                name = "Douyin",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                    moveTo(12.525f, 0.02f)
                    curveTo(13.835f, 0f, 15.135f, 0.01f, 16.435f, 0f)
                    curveTo(16.515f, 1.53f, 17.065f, 3.09f, 18.185f, 4.17f)
                    curveTo(19.305f, 5.28f, 20.885f, 5.79f, 22.425f, 5.96f)
                    verticalLineTo(9.99f)
                    curveTo(20.985f, 9.94f, 19.535f, 9.64f, 18.225f, 9.02f)
                    curveTo(17.655f, 8.76f, 17.125f, 8.43f, 16.605f, 8.09f)
                    curveTo(16.595f, 11.01f, 16.615f, 13.93f, 16.585f, 16.84f)
                    curveTo(16.505f, 18.24f, 16.045f, 19.63f, 15.235f, 20.78f)
                    curveTo(13.925f, 22.7f, 11.655f, 23.95f, 9.325f, 23.99f)
                    curveTo(7.895f, 24.07f, 6.465f, 23.68f, 5.245f, 22.96f)
                    curveTo(3.225f, 21.77f, 1.805f, 19.59f, 1.595f, 17.25f)
                    curveTo(1.575f, 16.75f, 1.565f, 16.25f, 1.585f, 15.76f)
                    curveTo(1.765f, 13.86f, 2.705f, 12.04f, 4.165f, 10.8f)
                    curveTo(5.825f, 9.36f, 8.145f, 8.67f, 10.315f, 9.08f)
                    curveTo(10.335f, 10.56f, 10.275f, 12.04f, 10.275f, 13.52f)
                    curveTo(9.285f, 13.2f, 8.125f, 13.29f, 7.255f, 13.89f)
                    curveTo(6.625f, 14.3f, 6.145f, 14.93f, 5.895f, 15.64f)
                    curveTo(5.685f, 16.15f, 5.745f, 16.71f, 5.755f, 17.25f)
                    curveTo(5.995f, 18.89f, 7.575f, 20.27f, 9.255f, 20.12f)
                    curveTo(10.375f, 20.11f, 11.445f, 19.46f, 12.025f, 18.51f)
                    curveTo(12.215f, 18.18f, 12.425f, 17.84f, 12.435f, 17.45f)
                    curveTo(12.535f, 15.66f, 12.495f, 13.88f, 12.505f, 12.09f)
                    curveTo(12.515f, 8.06f, 12.495f, 4.04f, 12.525f, 0.02f)
                    close()
                }
            }.build()

public val BrandsGroup.Kuaishou: ImageVector
    get() =
        ImageVector
            .Builder(
                name = "Kuaishou",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2.0f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    // 顶部两个胶片轮
                    moveTo(9.0f, 2.6f)
                    arcToRelative(4.0f, 4.0f, 0f, true, true, -0.01f, 0f)
                    close()
                    moveTo(17.7f, 5.2f)
                    arcToRelative(2.8f, 2.8f, 0f, true, true, -0.01f, 0f)
                    close()
                    // 下方摄像机机身
                    moveTo(8.2f, 14.3f)
                    lineTo(17.0f, 14.3f)
                    lineTo(20.0f, 14.3f)
                    lineTo(20.0f, 21.7f)
                    lineTo(5.2f, 21.7f)
                    lineTo(5.2f, 14.3f)
                    lineTo(8.2f, 14.3f)
                    close()
                    // 左侧取景三角
                    moveTo(2.2f, 15.8f)
                    lineTo(5.2f, 17.4f)
                    lineTo(5.2f, 18.7f)
                    lineTo(2.2f, 20.3f)
                    close()
                }
            }.build()
