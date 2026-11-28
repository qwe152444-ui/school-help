package com.schoolhelp.app.feature.about.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.EndfieldPanel
import com.schoolhelp.app.core.designsystem.EndfieldTopBar
import com.schoolhelp.app.core.designsystem.LocalSchoolHelpTheme

/**
 * 内置法律文档阅读页——用切角面板 + 等宽排版展示静态文本，不跳转外部网页。
 * 用户使用协议和隐私政策共用这个组件，只是传入的标题和正文不同。
 *
 * 眉标展示完整来源路径（面包屑："ABOUT > TERMS OF SERVICE" 或 "ABOUT > PRIVACY POLICY"）。
 */
@Composable
fun LegalDocumentScreen(titleCn: String, eyebrowEn: String, body: String, modifier: Modifier = Modifier) {
    val theme = LocalSchoolHelpTheme.current
    Column(modifier = modifier.fillMaxSize()) {
        EndfieldTopBar(
            titleCn = titleCn,
            eyebrowEn = eyebrowEn,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            EndfieldPanel(moduleCode = "DOC // 05") {
                Text(body, color = theme.textSecondary)
            }
        }
    }
}
