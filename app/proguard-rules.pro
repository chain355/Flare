# Media3 / ExoPlayer 播放链路。
# release 开启 R8 后，视频解码、Surface 输出与 MediaCodec 适配层会被重命名/裁剪优化；
# 部分路径依赖运行时回调与反射，过度裁剪可能表现为进度正常但画面黑屏。
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.ui.** { *; }
-keep class androidx.media3.decoder.** { *; }
-keep class androidx.media3.common.** { *; }
-dontwarn androidx.media3.**
