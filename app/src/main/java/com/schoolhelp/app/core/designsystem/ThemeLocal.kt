package com.schoolhelp.app.core.designsystem

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 当前生效的主题 spec——组件从这里读取颜色/切角/纹理/留白/动效数值，
 * 不再直接引用 [SchoolHelpColors] 的具体色值，这样切换主题时才能真正生效。
 */
val LocalSchoolHelpTheme = staticCompositionLocalOf<ThemeVariantSpec> {
    error("No ThemeVariantSpec provided — must be wrapped in SchoolHelpTheme")
}

/** 按当前主题的留白倍率换算间距——所有 padding/margin 都应该用这个，而不是写死的 dp 值。 */
@Composable
fun Int.spacing(): Dp = (this * LocalSchoolHelpTheme.current.spacingScale).dp

/**
 * 按当前主题的动效倍率换算动画时长，并且在系统开启"减少动态效果"时强制归零
 * （对应 Settings.Global.ANIMATOR_DURATION_SCALE == 0f）——
 * 这是"终末地工业风"设计规则里"系统关闭动效后界面仍需完整可用"的硬性要求，
 * Compose 的动画 API 不会自动响应这个系统设置，必须显式读取。
 */
@Composable
fun rememberScaledDuration(baseMs: Int): Int {
    val scale = LocalSchoolHelpTheme.current.motionScale
    val reduceMotion = isSystemReduceMotionEnabled()
    return if (reduceMotion) 0 else (baseMs * scale).toInt()
}

@Composable
fun isSystemReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    return scale == 0f
}
