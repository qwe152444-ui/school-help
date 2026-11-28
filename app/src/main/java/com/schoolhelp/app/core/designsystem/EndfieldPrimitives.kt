package com.schoolhelp.app.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

/**
 * 三个统一 UI 基础组件——防止各功能模块各写一套相似但不一致的卡片/标题/背景样式。
 * 全部从 [LocalSchoolHelpTheme] 取值，不写死颜色，这样切换主题时会自动跟着变。
 */

/** 顶部标题条：英文全大写眉标 + 中文粗体标题 + 底部 1dp 分隔线。 */
@Composable
fun EndfieldTopBar(
    titleCn: String,
    eyebrowEn: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val theme = LocalSchoolHelpTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.spacing()),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(eyebrowEn.uppercase(), style = SchoolHelpType.headerLabelEn, color = theme.accentPrimary)
                Text(titleCn, style = SchoolHelpType.headingCn, color = theme.textPrimary)
            }
            Row(content = actions)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(theme.borderStrong))
    }
}

/**
 * 面板容器：切角画框 + 右上角模块编号 HUD 标签。
 * 切角用 Compose 内置的 [CutCornerShape]（按 topStart+bottomEnd 做不对称工业切角），
 * 不复用 core/designsystem/Shape.kt 里那套手写的 GenericShape 实现——内置版本按 Dp
 * 直接计算，不需要像那套手写版本一样显式传 Density，是更干净的写法。
 *
 * 可点击时用缩放反馈（0.97f，机械感缓动曲线），不对切角的 Dp 值做动画——
 * 切角形状做动画会导致每一帧重新计算路径，这是明确要避免的性能坑。
 */
@Composable
fun EndfieldPanel(
    moduleCode: String,
    modifier: Modifier = Modifier,
    cornerSize: Dp = LocalSchoolHelpTheme.current.corners.medium,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = LocalSchoolHelpTheme.current
    val shape = CutCornerShape(topStart = cornerSize, bottomEnd = cornerSize)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(
            durationMillis = rememberScaledDuration(120),
            easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
        ),
        label = "panelPressScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                if (onClick != null) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .clip(shape)
            .background(theme.surfaceContainer)
            .border(
                BorderStroke(1.dp, if (isHighlighted) theme.accentPrimary else theme.borderSubtle),
                shape,
            )
            .let { if (onClick != null) it.clickable(interactionSource = interactionSource, indication = null, onClick = onClick) else it },
    ) {
        Column(modifier = Modifier.padding(16.spacing())) {
            content()
        }
        ModuleCodeTag(moduleCode, theme = theme, modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 10.dp))
    }
}

@Composable
private fun BoxScope.ModuleCodeTag(
    moduleCode: String,
    theme: ThemeVariantSpec,
    modifier: Modifier = Modifier,
) {
    Text(
        text = moduleCode.uppercase(),
        style = SchoolHelpType.headerLabelEn,
        color = theme.textSecondary,
        modifier = modifier,
    )
}

/**
 * 背景装饰网格：淡淡的十字准线 + 坐标网格线，只做背景，不承载信息。
 * 用 [ThemeVariantSpec.gridPatternOpacity] 控制密度，蓝图主题会比档案站主题密一些。
 */
@Composable
fun EndfieldBackgroundGrid(modifier: Modifier = Modifier, cellSizeDp: Float = 24f) {
    val theme = LocalSchoolHelpTheme.current
    val lineColor = theme.borderSubtle.copy(alpha = theme.gridPatternOpacity)

    Box(
        modifier = modifier.drawBehind {
            val cellPx = cellSizeDp * density
            val cols = ceil(size.width / cellPx).toInt()
            val rows = ceil(size.height / cellPx).toInt()
            val strokeWidth = 1f

            for (c in 0..cols) {
                val x = c * cellPx
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth)
            }
            for (r in 0..rows) {
                val y = r * cellPx
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth)
            }

            // 十字准线：在网格交点上叠一个小十字，比单纯的网格线更有"工程图纸"质感
            val crossArm = cellPx * 0.18f
            for (c in 0..cols) {
                for (r in 0..rows) {
                    val cx = c * cellPx
                    val cy = r * cellPx
                    drawLine(lineColor, Offset(cx - crossArm, cy), Offset(cx + crossArm, cy), strokeWidth)
                    drawLine(lineColor, Offset(cx, cy - crossArm), Offset(cx, cy + crossArm), strokeWidth)
                }
            }
        },
    )
}

/**
 * 底部导航栏——不用 Material3 原生 NavigationBar 那套大圆角胶囊指示器，和终末地的硬朗
 * 切角风格冲突。改成：顶部 1dp 细线分割，每个 Tab 选中时顶部有一条 2dp 高的强调色矩形
 * 指示条 + 强调色图标/文字 + 极低透明度的矩形高亮底色；未选中态只有图标+文字（灰度）。
 * 文字统一单行不换行，保持精密仪器感。
 */
@Composable
fun EndfieldBottomBar(
    items: List<EndfieldBottomBarItem>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalSchoolHelpTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(theme.borderStrong))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.surfaceContainer)
                .navigationBarsPadding(),
        ) {
            items.forEach { item ->
                val selected = item.route == selectedRoute
                val tint = if (selected) theme.accentPrimary else theme.textSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = { onSelect(item.route) })
                        .background(if (selected) theme.accentPrimary.copy(alpha = 0.08f) else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(top = 2.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .background(if (selected) theme.accentPrimary else androidx.compose.ui.graphics.Color.Transparent),
                    )
                    Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.padding(top = 4.dp))
                    Text(
                        item.label,
                        style = SchoolHelpType.headerLabelEn.let { it.copy(fontSize = 11.sp, letterSpacing = 0.sp) },
                        color = tint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

data class EndfieldBottomBarItem(val route: String, val label: String, val icon: ImageVector)
