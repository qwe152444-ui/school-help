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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn

/**
 * 这批组件之前大多直接写死引用 [SchoolHelpColors] 的浅色主题色值（InkBlack/BoardWhite/
 * HairlineLight），深色模式切换和新主题切换都不会真正影响它们的文字/背景颜色——这是一个
 * 之前没被注意到的真实缺陷。现在全部改用 [LocalSchoolHelpTheme] 当前值，切换主题/深浅模式
 * 时这些组件会真正跟着变。
 */

/** 三色条——只出现在屏幕/页面开头，和详情标题下方，不在别处复用。 */
@Composable
fun ThreeColorBar(modifier: Modifier = Modifier, accent: Color = MaterialTheme.colorScheme.primary) {
    val theme = LocalSchoolHelpTheme.current
    Row(modifier = modifier.fillMaxWidth().height(3.dp)) {
        Box(Modifier.weight(5f).fillMaxWidth().background(theme.borderStrong))
        Box(Modifier.weight(1f).fillMaxWidth().background(accent))
        Box(Modifier.weight(2f).fillMaxWidth().background(theme.borderStrong))
    }
}

/** 英文眉标 + 中文粗体标题的对标题写法："// ELECTRICITY" 压在"电费"上方。 */
@Composable
fun SectionHeader(
    enLabel: String,
    cnTitle: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Column(modifier = modifier) {
        Text(
            text = "// $enLabel",
            style = SchoolHelpType.headerLabelEn,
            color = accent,
        )
        Text(
            text = cnTitle,
            style = SchoolHelpType.headingCn,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** 编号标签：墨底白字，右下角切角。 */
@Composable
fun NumberTag(text: String, modifier: Modifier = Modifier) {
    val theme = LocalSchoolHelpTheme.current
    val density = LocalDensity.current
    Box(
        modifier = modifier
            .clip(SchoolHelpShapes.cutSmall.asShape(density))
            .background(theme.borderStrong)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = text, style = SchoolHelpType.headerLabelEn, color = theme.backgroundPaper)
    }
}

enum class RecordStatus { ACTIVE, BACKGROUND, ATTENTION }

/** 状态标记：实线框=生效，虚线框=后台，强调色块=需要留意。红色只给删除动作，这里不用红色。 */
@Composable
fun StatusMark(
    label: String,
    status: RecordStatus,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    val theme = LocalSchoolHelpTheme.current
    when (status) {
        RecordStatus.ACTIVE -> Box(
            modifier = modifier.border(BorderStroke(1.dp, theme.borderStrong)).padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(label, style = SchoolHelpType.headerLabelEn, color = theme.textPrimary)
        }

        RecordStatus.BACKGROUND -> Box(
            modifier = modifier
                .dashedBorder(theme.textSecondary)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(label, style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
        }

        RecordStatus.ATTENTION -> Box(
            modifier = modifier.background(accent).padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(label, style = SchoolHelpType.headerLabelEn, color = theme.onAccentPrimary)
        }
    }
}

/** 真正的虚线描边——用于 StatusMark 的"后台"状态，不是实线的伪装。 */
private fun Modifier.dashedBorder(color: Color, strokeWidthDp: Dp = 1.dp): Modifier = this.then(
    Modifier.drawBehind {
        val strokePx = strokeWidthDp.toPx()
        drawRect(
            color = color,
            style = DrawStroke(
                width = strokePx,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
            ),
        )
    },
)

/** 记录行：编号/日期/名称/计数，细线分隔，不用投影。 */
@Composable
fun RecordRow(
    index: String,
    date: String,
    name: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val theme = LocalSchoolHelpTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                Text(index, style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
                Box(Modifier.size(width = 10.dp, height = 1.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(name, style = SchoolHelpType.bodyCn, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(date, style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
                }
            }
            // 右侧的 value（例如教师名）限制最大宽度，避免长教师名（多位教师逗号拼接）
            // 挤压左侧课程标题/教室信息，超长时省略号截断而不是把左边挤成竖排。
            Text(
                value,
                style = SchoolHelpType.headingCn,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 88.dp).padding(start = 8.dp),
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(theme.borderSubtle))
    }
}

/** 大数字看板：宽体粗数字配小标签，用于电费余额/校园卡余额等核心数值。等宽数字特性，对齐美观。 */
@Composable
fun BigNumberDisplay(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    val theme = LocalSchoolHelpTheme.current
    Column(modifier = modifier) {
        Text(label, style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = SchoolHelpType.bigNumber, color = theme.textPrimary)
            Text(
                " $unit",
                style = SchoolHelpType.headingCn,
                color = theme.textSecondary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }
}

/**
 * 切角按钮：静止墨底，触屏上主按钮静止即强调色底。
 * 内部直接调用 [EndfieldButton]——全站按钮统一走同一套三重物理反馈实现，
 * 不是两套平行的按钮逻辑，这里只是保留旧名字避免大面积改动调用点。
 */
@Composable
fun SchoolHelpButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    EndfieldButton(text = text, onClick = onClick, modifier = modifier, primary = primary, accent = accent)
}

/**
 * 统一的全局按钮组件——三重物理反馈：
 * 1. 机械按压缩放：按下时 scaleX/Y = 0.96f 无回弹微缩，松开瞬间回弹。
 * 2. 边框高亮反馈：按下态边框换成强调色。
 * 3. 触觉微震反馈：按下时触发一次轻微震动。
 * 时长遵循 [rememberScaledDuration]，系统开启"减少动态效果"时会被强制归零。
 */
@Composable
fun EndfieldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    val theme = LocalSchoolHelpTheme.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = rememberScaledDuration(100), easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
        label = "endfieldButtonPressScale",
    )
    val bg = if (primary) accent else theme.borderStrong
    val fg = if (primary) theme.onAccentPrimary else theme.backgroundPaper
    val borderColor = if (pressed) accent else Color.Transparent
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(SchoolHelpShapes.cutMedium.asShape(density, allCorners = true))
            .background(bg)
            .border(BorderStroke(1.5.dp, borderColor), SchoolHelpShapes.cutMedium.asShape(density, allCorners = true))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text = text,
            style = SchoolHelpType.headerLabelEn,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 白板 + 顶边粗墨页签的看板容器。 */
@Composable
fun ArchivePanel(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScopeAlias.() -> Unit,
) {
    val theme = LocalSchoolHelpTheme.current
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .background(theme.borderStrong)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(title, style = SchoolHelpType.headerLabelEn, color = theme.backgroundPaper)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.surfaceContainer)
                .border(BorderStroke(1.dp, theme.borderSubtle))
                .padding(16.dp),
        ) {
            content()
        }
    }
}

/** 仅用于给 ArchivePanel 的 content lambda 一个明确的接收者类型别名，避免直接暴露 ColumnScope 细节。 */
typealias ColumnScopeAlias = androidx.compose.foundation.layout.ColumnScope
