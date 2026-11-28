package com.schoolhelp.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * 应用全局主题——按 [themeId] 从 [ThemeRegistry] 取出对应的主题定义，
 * 再按 [darkTheme] 选它的浅色或深色 [ThemeVariantSpec]，通过 [LocalSchoolHelpTheme]
 * 提供给全部子组件，同时把同一份数值接到 Material3 的 [MaterialTheme.colorScheme]，
 * 这样项目里用到的 Material3 内置组件（Switch、OutlinedTextField、AlertDialog 等）
 * 也会跟着主题切换变化，不是只有自定义组件在变。
 */
@Composable
fun SchoolHelpTheme(
    themeId: String = ArchiveTheme.id,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val definition = ThemeRegistry.findById(themeId)
    val spec = if (darkTheme) definition.dark else definition.light
    ProvideThemeSpec(spec = spec, isDark = darkTheme, content = content)
}

/**
 * 给设置页"主题选择"做隔离预览用——渲染一张"如果切到这套主题会是什么样"的卡片，
 * 不影响、不读取应用当前实际生效的主题状态，纯粹是局部包裹。
 */
@Composable
fun SchoolHelpThemeOverride(
    theme: SchoolHelpThemeDefinition,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val spec = if (darkTheme) theme.dark else theme.light
    ProvideThemeSpec(spec = spec, isDark = darkTheme, content = content)
}

@Composable
private fun ProvideThemeSpec(spec: ThemeVariantSpec, isDark: Boolean, content: @Composable () -> Unit) {
    val colorScheme = if (isDark) {
        darkColorScheme(
            background = spec.backgroundPaper,
            surface = spec.surfaceContainer,
            surfaceVariant = spec.surfaceElevated,
            onSurface = spec.textPrimary,
            onBackground = spec.textPrimary,
            onSurfaceVariant = spec.textSecondary,
            primary = spec.accentPrimary,
            onPrimary = spec.onAccentPrimary,
            outline = spec.borderSubtle,
            error = spec.statusError,
        )
    } else {
        lightColorScheme(
            background = spec.backgroundPaper,
            surface = spec.surfaceContainer,
            surfaceVariant = spec.surfaceElevated,
            onSurface = spec.textPrimary,
            onBackground = spec.textPrimary,
            onSurfaceVariant = spec.textSecondary,
            primary = spec.accentPrimary,
            onPrimary = spec.onAccentPrimary,
            outline = spec.borderSubtle,
            error = spec.statusError,
        )
    }

    CompositionLocalProvider(LocalSchoolHelpTheme provides spec) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SchoolHelpType.material3,
            content = content,
        )
    }
}
