package com.schoolhelp.app.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * 终末地工业风配色——浅色主题：纸白底 + 墨黑字，强调色只做"点"不做"面"。
 * 深色主题是独立的一套配色，不是浅色的简单反色。
 */
object SchoolHelpColors {

    // ---- 浅色主题 ----
    val PaperWhite = Color(0xFFF4F4F2)      // 默认纸白背景
    val BoardWhite = Color(0xFFFFFFFF)      // 卡片/看板白
    val InkBlack = Color(0xFF161616)        // 正文/标题墨黑
    val InkBlack60 = Color(0x99161616)      // 次要文字
    val HairlineLight = Color(0x33161616)   // 浅色主题下的细线分区
    val Accent = Color(0xFFFFFA00)          // 强调色：酸黄，仅用于当前位置/可点击/提醒

    // ---- 深色主题（独立配色，不是浅色反色） ----
    val DarkBackground = Color(0xFF121212)
    val DarkSurface = Color(0xFF1B1B1B)
    val DarkOnSurface = Color(0xFFEDEDED)
    val DarkOnSurface60 = Color(0x99EDEDED)
    val HairlineDark = Color(0x33EDEDED)
    val AccentDark = Color(0xFFE2DC2E)       // 深色下略降饱和度，避免刺眼

    // ---- 唯一的语义色外例外：删除动作 ----
    val DangerRed = Color(0xFFB3261E)
}
