package dev.dimension.flare.ui.component

/**
 * COUI 视效运行时开关。
 *
 * 冷启动阶段（首帧组合）如果连续崩溃，说明当前设备/系统版本上的 COUI 凝光管线
 * （backdrop 采样 + RuntimeShader 渲染器）无法安全初始化。此时本开关会被置为 false，
 * 全部 COUI 组件降级为 Material 外观，保证应用至少能启动，同时崩溃已由 BootLog 落盘。
 */
object CouiRuntime {
    @Volatile
    var enabled: Boolean = true

    /** 降级原因（用于在界面上提示"安全模式"）。 */
    @Volatile
    var safeModeReason: String? = null

    /** 当前是否处于降级安全模式。 */
    val safeMode: Boolean get() = !enabled
}
