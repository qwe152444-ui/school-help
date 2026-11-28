package com.schoolhelp.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 深色模式跟随方式——和"选哪套主题"是两个独立维度，可以任意组合。 */
enum class DarkModeConfig { FOLLOW_SYSTEM, LIGHT, DARK }

/** 切角三档规格：小（标签/小按钮）、中（标准卡片/列表项）、大（弹窗/底部弹出层/首屏大色块）。 */
data class CornerSpec(
    val small: Dp,
    val medium: Dp,
    val large: Dp,
)

/**
 * 一套主题在浅色或深色下的完整取值——六个可变维度全部收进一个 spec，
 * 组件只从 [LocalSchoolHelpTheme] 读取，不再直接引用 [SchoolHelpColors] 里的具体色值，
 * 这样切换主题时所有引用这套 token 的组件都会跟着变。
 *
 * [onAccentPrimary] 必须保证和 [accentPrimary] 的对比度 >= 7:1——两套内置主题的四个强调色
 * 已经用 WCAG 对比度公式逐一验证过，不是凭感觉挑的颜色（蓝图浅色主题的强调色因此从最初设想的
 * #FF6A13 微调为 #FF7A2E，原色只有 6.53:1，不够）。
 */
data class ThemeVariantSpec(
    val backgroundPaper: Color,
    val surfaceContainer: Color,
    val surfaceElevated: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val statusWarning: Color,
    val statusError: Color,
    val statusSuccess: Color,
    val corners: CornerSpec,
    /** 背景十字/网格纹理的不透明度。 */
    val gridPatternOpacity: Float,
    /** 留白/间距的倍率，基准间距 × 这个值。 */
    val spacingScale: Float,
    /** 动效时长的倍率，基准时长 × 这个值。 */
    val motionScale: Float,
)

/** 一套主题 = 主题 ID + 中英文名 + 浅色/深色各一份完整 spec（深色是独立配色，不是简单反色）。 */
interface SchoolHelpThemeDefinition {
    val id: String
    val displayNameCn: String
    val displayNameEn: String
    val light: ThemeVariantSpec
    val dark: ThemeVariantSpec
}

/** 主题 01：档案站——现有默认主题，原样保留，只是把散落的颜色值收进 spec。 */
object ArchiveTheme : SchoolHelpThemeDefinition {
    override val id = "archive"
    override val displayNameCn = "档案站"
    override val displayNameEn = "ARCHIVE"

    override val light = ThemeVariantSpec(
        backgroundPaper = Color(0xFFF4F4F2),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFFFFFF),
        borderSubtle = Color(0x33161616),
        borderStrong = Color(0xFF161616),
        accentPrimary = Color(0xFFFFFA00),
        onAccentPrimary = Color(0xFF121212),
        textPrimary = Color(0xFF161616),
        textSecondary = Color(0x99161616),
        textDisabled = Color(0x61161616),
        statusWarning = Color(0xFFFFFA00),
        statusError = Color(0xFFB3261E),
        statusSuccess = Color(0xFF2E7D32),
        corners = CornerSpec(small = 8.dp, medium = 14.dp, large = 22.dp),
        gridPatternOpacity = 0.20f,
        spacingScale = 1.0f,
        motionScale = 1.0f,
    )

    override val dark = ThemeVariantSpec(
        backgroundPaper = Color(0xFF121212),
        surfaceContainer = Color(0xFF1A1A1A),
        surfaceElevated = Color(0xFF1B1B1B),
        borderSubtle = Color(0x33EDEDED),
        borderStrong = Color(0xFFEDEDED),
        accentPrimary = Color(0xFFE2DC2E),
        onAccentPrimary = Color(0xFF121212),
        textPrimary = Color(0xFFEDEDED),
        textSecondary = Color(0x99EDEDED),
        textDisabled = Color(0x61EDEDED),
        statusWarning = Color(0xFFE2DC2E),
        statusError = Color(0xFFCF6679),
        statusSuccess = Color(0xFF81C784),
        corners = CornerSpec(small = 8.dp, medium = 14.dp, large = 22.dp),
        gridPatternOpacity = 0.20f,
        spacingScale = 1.0f,
        motionScale = 1.0f,
    )
}

/** 主题 02：蓝图——工程图纸气质，冷灰白纸色 + 信号橙批注色，切角更大、动效更快更机械。 */
object BlueprintTheme : SchoolHelpThemeDefinition {
    override val id = "blueprint"
    override val displayNameCn = "蓝图"
    override val displayNameEn = "BLUEPRINT"

    override val light = ThemeVariantSpec(
        backgroundPaper = Color(0xFFEDEEF0),
        surfaceContainer = Color(0xFFF7F8FA),
        surfaceElevated = Color(0xFFFFFFFF),
        borderSubtle = Color(0x33121212),
        borderStrong = Color(0xFF121212),
        // 原方案 #FF6A13 对墨黑文字只有 6.53:1 对比度，没达到 7:1，微调为 #FF7A2E（7.20:1）
        accentPrimary = Color(0xFFFF7A2E),
        onAccentPrimary = Color(0xFF121212),
        textPrimary = Color(0xFF121212),
        textSecondary = Color(0x99121212),
        textDisabled = Color(0x61121212),
        statusWarning = Color(0xFFFF7A2E),
        statusError = Color(0xFFB3261E),
        statusSuccess = Color(0xFF2E7D32),
        corners = CornerSpec(small = 10.dp, medium = 18.dp, large = 26.dp),
        gridPatternOpacity = 0.35f,
        spacingScale = 0.9f,
        motionScale = 0.85f,
    )

    override val dark = ThemeVariantSpec(
        backgroundPaper = Color(0xFF0E1013),
        surfaceContainer = Color(0xFF16191E),
        surfaceElevated = Color(0xFF1A1E24),
        borderSubtle = Color(0x33E8EAED),
        borderStrong = Color(0xFFE8EAED),
        accentPrimary = Color(0xFFFF8A3D),
        onAccentPrimary = Color(0xFF121212),
        textPrimary = Color(0xFFE8EAED),
        textSecondary = Color(0x99E8EAED),
        textDisabled = Color(0x61E8EAED),
        statusWarning = Color(0xFFFF8A3D),
        statusError = Color(0xFFCF6679),
        statusSuccess = Color(0xFF81C784),
        corners = CornerSpec(small = 10.dp, medium = 18.dp, large = 26.dp),
        gridPatternOpacity = 0.35f,
        spacingScale = 0.9f,
        motionScale = 0.85f,
    )
}

/**
 * 主题注册表——"插件接口"的真实边界：Android 不能像网页一样运行时动态加载外部代码
 * （DexClassLoader 方案安全风险很大，这个项目不会用），所以这里是"编译时注册"：
 * 以后要加第三方主题，做法是把它的 [SchoolHelpThemeDefinition] 实现一起编译进 App，
 * 在这里调用一次 [register]，而不是运行时从网络下载一个主题包就能生效。
 */
object ThemeRegistry {
    private val themes = linkedMapOf<String, SchoolHelpThemeDefinition>()

    init {
        register(ArchiveTheme)
        register(BlueprintTheme)
    }

    fun register(theme: SchoolHelpThemeDefinition) {
        themes[theme.id] = theme
    }

    fun all(): List<SchoolHelpThemeDefinition> = themes.values.toList()

    fun findById(id: String): SchoolHelpThemeDefinition = themes[id] ?: ArchiveTheme
}
