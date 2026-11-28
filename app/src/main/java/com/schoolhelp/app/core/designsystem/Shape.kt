package com.schoolhelp.app.core.designsystem

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 工业风的"切角"——用缺角代替圆角传达可点击性/画框质感。
 *
 * GenericShape 的 builder 签名是 Path.(size: Size, layoutDirection: LayoutDirection) -> Unit，
 * 第二个参数是 LayoutDirection，不是 Density——dp 换算成 px 需要 Density，
 * 所以这里把 Density 作为显式参数传入，由调用处（@Composable 函数）用 LocalDensity.current 提供。
 */
class CutCornerDp(val size: Dp) {

    /**
     * @param density 换算 dp -> px 用的密度，调用处传 LocalDensity.current。
     * @param allCorners false（默认）只切右上+左下两角，贴合档案站画框的斜切习惯；
     *                   true 四角都切，给按钮等强调可点击的部件用。
     */
    fun asShape(density: Density, allCorners: Boolean = false): Shape = GenericShape { s, _ ->
        val cut = with(density) { size.toPx() }
        if (allCorners) {
            moveTo(cut, 0f)
            lineTo(s.width - cut, 0f)
            lineTo(s.width, cut)
            lineTo(s.width, s.height - cut)
            lineTo(s.width - cut, s.height)
            lineTo(cut, s.height)
            lineTo(0f, s.height - cut)
            lineTo(0f, cut)
            close()
        } else {
            moveTo(0f, 0f)
            lineTo(s.width - cut, 0f)
            lineTo(s.width, cut)
            lineTo(s.width, s.height)
            lineTo(cut, s.height)
            lineTo(0f, s.height - cut)
            close()
        }
    }
}

/** 项目内复用的切角规格——留白要随切角变大一起变大，避免切掉文字。 */
object SchoolHelpShapes {
    val cutSmall = CutCornerDp(8.dp)    // 标签、小按钮
    val cutMedium = CutCornerDp(14.dp)  // 卡片、看板
    val cutLarge = CutCornerDp(22.dp)   // 首屏大色块、入场画框
}
