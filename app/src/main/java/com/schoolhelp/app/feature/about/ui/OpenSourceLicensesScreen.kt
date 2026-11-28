package com.schoolhelp.app.feature.about.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer

/**
 * 开源许可证页——内容由 AboutLibraries 插件在编译时扫描全部依赖自动生成，
 * 不需要手动维护清单，加新依赖时这里会自动包含进去。
 */
@Composable
fun OpenSourceLicensesScreen(modifier: Modifier = Modifier) {
    LibrariesContainer(modifier = modifier.fillMaxSize())
}
