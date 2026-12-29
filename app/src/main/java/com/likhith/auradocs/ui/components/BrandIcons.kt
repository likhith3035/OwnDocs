package com.likhith.auradocs.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Crisp monochrome vector brand marks for Developer & Portfolio links (GitHub, LinkedIn, Instagram).
 */
object BrandIcons {

    val GitHub: ImageVector by lazy {
        ImageVector.Builder(
            name = "BrandGitHub",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.White), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 2f)
                curveTo(6.477f, 2f, 2f, 6.484f, 2f, 12.017f)
                curveTo(2f, 16.442f, 4.865f, 20.197f, 8.839f, 21.522f)
                curveTo(9.339f, 21.612f, 9.521f, 21.304f, 9.521f, 21.038f)
                curveTo(9.521f, 20.801f, 9.512f, 20.171f, 9.508f, 19.336f)
                curveTo(6.726f, 19.941f, 6.139f, 17.994f, 6.139f, 17.994f)
                curveTo(5.685f, 16.837f, 5.029f, 16.529f, 5.029f, 16.529f)
                curveTo(4.121f, 15.908f, 5.098f, 15.921f, 5.098f, 15.921f)
                curveTo(6.101f, 15.991f, 6.629f, 16.953f, 6.629f, 16.953f)
                curveTo(7.521f, 18.483f, 8.97f, 18.041f, 9.541f, 17.784f)
                curveTo(9.631f, 17.137f, 9.889f, 16.696f, 10.175f, 16.446f)
                curveTo(7.954f, 16.193f, 5.62f, 15.334f, 5.62f, 11.497f)
                curveTo(5.62f, 10.404f, 6.01f, 9.51f, 6.649f, 8.809f)
                curveTo(6.546f, 8.556f, 6.203f, 7.537f, 6.747f, 6.158f)
                curveTo(6.747f, 6.158f, 7.586f, 5.889f, 9.497f, 7.185f)
                curveTo(10.295f, 6.963f, 11.15f, 6.852f, 12f, 6.848f)
                curveTo(12.85f, 6.852f, 13.705f, 6.963f, 14.505f, 7.185f)
                curveTo(16.414f, 5.889f, 17.251f, 6.158f, 17.251f, 6.158f)
                curveTo(17.797f, 7.537f, 17.454f, 8.556f, 17.351f, 8.809f)
                curveTo(17.991f, 9.51f, 18.379f, 10.404f, 18.379f, 11.497f)
                curveTo(18.379f, 15.344f, 16.041f, 16.19f, 13.813f, 16.438f)
                curveTo(14.172f, 16.748f, 14.491f, 17.359f, 14.491f, 18.295f)
                curveTo(14.491f, 19.636f, 14.479f, 20.718f, 14.479f, 21.038f)
                curveTo(14.479f, 21.307f, 14.659f, 21.617f, 15.166f, 21.521f)
                curveTo(19.138f, 20.194f, 22f, 16.441f, 22f, 12.017f)
                curveTo(22f, 6.484f, 17.522f, 2f, 12f, 2f)
                close()
            }
        }.build()
    }

    val LinkedIn: ImageVector by lazy {
        ImageVector.Builder(
            name = "BrandLinkedIn",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(20.447f, 20.452f)
                horizontalLineTo(16.893f)
                verticalLineTo(14.883f)
                curveTo(16.893f, 13.555f, 16.866f, 11.846f, 15.041f, 11.846f)
                curveTo(13.188f, 11.846f, 12.905f, 13.291f, 12.905f, 14.785f)
                verticalLineTo(20.452f)
                horizontalLineTo(9.351f)
                verticalLineTo(9f)
                horizontalLineTo(12.765f)
                verticalLineTo(10.561f)
                horizontalLineTo(12.811f)
                curveTo(13.288f, 9.661f, 14.448f, 8.711f, 16.181f, 8.711f)
                curveTo(19.782f, 8.711f, 20.448f, 11.081f, 20.448f, 14.166f)
                verticalLineTo(20.452f)
                close()
                moveTo(5.337f, 7.433f)
                curveTo(4.193f, 7.433f, 3.274f, 6.507f, 3.274f, 5.368f)
                curveTo(3.274f, 4.23f, 4.194f, 3.305f, 5.337f, 3.305f)
                curveTo(6.477f, 3.305f, 7.401f, 4.23f, 7.401f, 5.368f)
                curveTo(7.401f, 6.507f, 6.476f, 7.433f, 5.337f, 7.433f)
                close()
                moveTo(7.119f, 20.452f)
                horizontalLineTo(3.555f)
                verticalLineTo(9f)
                horizontalLineTo(7.119f)
                verticalLineTo(20.452f)
                close()
                moveTo(22.225f, 0f)
                horizontalLineTo(1.771f)
                curveTo(0.792f, 0f, 0f, 0.774f, 0f, 1.729f)
                verticalLineTo(22.271f)
                curveTo(0f, 23.227f, 0.792f, 24f, 1.771f, 24f)
                horizontalLineTo(22.222f)
                curveTo(23.2f, 24f, 24f, 23.227f, 24f, 22.271f)
                verticalLineTo(1.729f)
                curveTo(24f, 0.774f, 23.2f, 0f, 22.222f, 0f)
                horizontalLineTo(22.225f)
                close()
            }
        }.build()
    }

    val Instagram: ImageVector by lazy {
        ImageVector.Builder(
            name = "BrandInstagram",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2.163f)
                curveTo(15.204f, 2.163f, 15.584f, 2.175f, 16.85f, 2.233f)
                curveTo(18.02f, 2.286f, 18.655f, 2.482f, 19.078f, 2.646f)
                curveTo(19.638f, 2.864f, 20.038f, 3.124f, 20.457f, 3.543f)
                curveTo(20.876f, 3.962f, 21.136f, 4.362f, 21.354f, 4.922f)
                curveTo(21.518f, 5.345f, 21.714f, 5.98f, 21.767f, 7.15f)
                curveTo(21.825f, 8.416f, 21.837f, 8.796f, 21.837f, 12f)
                curveTo(21.837f, 15.204f, 21.825f, 15.584f, 21.767f, 16.85f)
                curveTo(21.714f, 18.02f, 21.518f, 18.655f, 21.354f, 19.078f)
                curveTo(21.136f, 19.638f, 20.876f, 20.038f, 20.457f, 20.457f)
                curveTo(20.038f, 20.876f, 19.638f, 21.136f, 19.078f, 21.354f)
                curveTo(18.655f, 21.518f, 18.02f, 21.714f, 16.85f, 21.767f)
                curveTo(15.584f, 21.825f, 15.204f, 21.837f, 12f, 21.837f)
                curveTo(8.796f, 21.837f, 8.416f, 21.825f, 7.15f, 21.767f)
                curveTo(5.98f, 21.714f, 5.345f, 21.518f, 4.922f, 21.354f)
                curveTo(4.362f, 21.136f, 3.962f, 20.876f, 3.543f, 20.457f)
                curveTo(3.124f, 20.038f, 2.864f, 19.638f, 2.646f, 19.078f)
                curveTo(2.482f, 18.655f, 2.286f, 18.02f, 2.233f, 16.85f)
                curveTo(2.175f, 15.584f, 2.163f, 15.204f, 2.163f, 12f)
                curveTo(2.163f, 8.796f, 2.175f, 8.416f, 2.233f, 7.15f)
                curveTo(2.286f, 5.98f, 2.482f, 5.345f, 2.646f, 4.922f)
                curveTo(2.864f, 4.362f, 3.124f, 3.962f, 3.543f, 3.543f)
                curveTo(3.962f, 3.124f, 4.362f, 2.864f, 4.922f, 2.646f)
                curveTo(5.345f, 2.482f, 5.98f, 2.286f, 7.15f, 2.233f)
                curveTo(8.416f, 2.175f, 8.796f, 2.163f, 12f, 2.163f)
                close()
                moveTo(12f, 0f)
                curveTo(8.741f, 0f, 8.333f, 0.014f, 7.053f, 0.072f)
                curveTo(5.775f, 0.131f, 4.902f, 0.333f, 4.14f, 0.63f)
                curveTo(3.351f, 0.936f, 2.681f, 1.347f, 2.014f, 2.014f)
                curveTo(1.347f, 2.681f, 0.936f, 3.351f, 0.63f, 4.14f)
                curveTo(0.333f, 4.902f, 0.131f, 5.775f, 0.072f, 7.053f)
                curveTo(0.014f, 8.333f, 0f, 8.741f, 0f, 12f)
                curveTo(0f, 15.259f, 0.014f, 15.667f, 0.072f, 16.947f)
                curveTo(0.131f, 18.225f, 0.333f, 19.098f, 0.63f, 19.86f)
                curveTo(0.936f, 20.649f, 1.347f, 21.319f, 2.014f, 21.986f)
                curveTo(2.681f, 22.653f, 3.351f, 23.064f, 4.14f, 23.37f)
                curveTo(4.902f, 23.667f, 5.775f, 23.869f, 7.053f, 23.928f)
                curveTo(8.333f, 23.986f, 8.741f, 24f, 12f, 24f)
                curveTo(15.259f, 24f, 15.667f, 23.986f, 16.947f, 23.928f)
                curveTo(18.225f, 23.869f, 19.098f, 23.667f, 19.86f, 23.37f)
                curveTo(20.649f, 23.064f, 21.319f, 22.653f, 21.986f, 21.986f)
                curveTo(22.653f, 21.319f, 23.064f, 20.649f, 23.37f, 19.86f)
                curveTo(23.667f, 19.098f, 23.869f, 18.225f, 23.928f, 16.947f)
                curveTo(23.986f, 15.667f, 24f, 15.259f, 24f, 12f)
                curveTo(24f, 8.741f, 23.986f, 8.333f, 23.928f, 7.053f)
                curveTo(23.869f, 5.775f, 23.667f, 4.902f, 23.37f, 4.14f)
                curveTo(23.064f, 3.351f, 22.653f, 2.681f, 21.986f, 2.014f)
                curveTo(21.319f, 1.347f, 20.649f, 0.936f, 19.86f, 0.63f)
                curveTo(19.098f, 0.333f, 18.225f, 0.131f, 16.947f, 0.072f)
                curveTo(15.667f, 0.014f, 15.259f, 0f, 12f, 0f)
                close()
                moveTo(12f, 5.838f)
                curveTo(8.597f, 5.838f, 5.838f, 8.597f, 5.838f, 12f)
                curveTo(5.838f, 15.403f, 8.597f, 18.162f, 12f, 18.162f)
                curveTo(15.403f, 18.162f, 18.162f, 15.403f, 18.162f, 12f)
                curveTo(18.162f, 8.597f, 15.403f, 5.838f, 12f, 5.838f)
                close()
                moveTo(12f, 16f)
                curveTo(9.791f, 16f, 8f, 14.209f, 8f, 12f)
                curveTo(8f, 9.791f, 9.791f, 8f, 12f, 8f)
                curveTo(14.209f, 8f, 16f, 9.791f, 16f, 12f)
                curveTo(16f, 14.209f, 14.209f, 16f, 12f, 16f)
                close()
                moveTo(19.846f, 5.595f)
                curveTo(19.846f, 6.39f, 19.201f, 7.035f, 18.406f, 7.035f)
                curveTo(17.611f, 7.035f, 16.966f, 6.39f, 16.966f, 5.595f)
                curveTo(16.966f, 4.8f, 17.611f, 4.155f, 18.406f, 4.155f)
                curveTo(19.201f, 4.155f, 19.846f, 4.8f, 19.846f, 5.595f)
                close()
            }
        }.build()
    }
}
