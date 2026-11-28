package com.schoolhelp.app.feature.about.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.schoolhelp.app.core.designsystem.EndfieldTopBar

/**
 * 开源许可证页——内容由 AboutLibraries 插件在编译时扫描全部依赖自动生成，
 * 不需要手动维护清单，加新依赖时这里会自动包含进去。
 *
 * 眉标展示完整来源路径（面包屑："ABOUT > OPEN SOURCE LICENSES"），让用户清楚
 * 这个页面是从关于页点进来的，不是突然跳出来的陌生页面。
 */
@Composable
fun OpenSourceLicensesScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        EndfieldTopBar(
            titleCn = "开源许可证",
            eyebrowEn = "ABOUT > OPEN SOURCE LICENSES",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        LibrariesContainer(modifier = Modifier.weight(1f))
    }
}
