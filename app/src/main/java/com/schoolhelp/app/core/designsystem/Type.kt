package com.schoolhelp.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 字体规范：
 * - 中文标题用系统无衬线黑体的粗体，不用楷体/宋体/手写体；
 * - 英文眉标/按钮/编号用全大写 + 拉宽字距模拟宽体几何字体
 *   （系统没有内置可变宽度字体时的降级方案，先保证可读）；
 * - 数字统一走等宽特性，Compose Material3 的默认字体已带 tabular 特性，
 *   这里主要控制字重和字号。
 */
object SchoolHelpType {

    /** 中文大标题：粗体黑体 */
    val titleCn = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    )

    /** 中文小标题（卡片/区块标题） */
    val headingCn = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    )

    /** 正文：黑体常规字重 */
    val bodyCn = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    /** 英文眉标 "// LABEL" ——全大写、拉宽字距 */
    val headerLabelEn = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 2.2.sp,
    )

    /** 大数字看板（电费余额等） */
    val bigNumber = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        letterSpacing = 0.sp,
    )

    val material3 = Typography(
        headlineLarge = titleCn,
        headlineSmall = headingCn,
        bodyLarge = bodyCn,
        labelSmall = headerLabelEn,
    )
}
