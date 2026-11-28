package com.arrowkiller.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arrowkiller.ui.theme.LocalAppThemeColors

@Composable
fun ArrowBlastLogo(size: Dp = 76.dp) {
    val themeColors = LocalAppThemeColors.current
    val bodyColor = if (themeColors.isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    val headColor = Color(0xFF1D84E6)

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.135f

        val sPath = Path().apply {
            moveTo(w * 0.18f, h * 0.82f)
            lineTo(w * 0.78f, h * 0.82f)
            lineTo(w * 0.78f, h * 0.50f)
            lineTo(w * 0.22f, h * 0.50f)
            lineTo(w * 0.22f, h * 0.20f)
            lineTo(w * 0.74f, h * 0.20f)
        }

        drawPath(
            path = sPath,
            color = bodyColor,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Bright blue arrowhead pointing right at top-right exit
        val hx = w * 0.85f
        val hy = h * 0.20f
        val headSize = stroke * 1.45f
        val headPath = Path().apply {
            moveTo(hx + headSize * 0.45f, hy)
            lineTo(hx - headSize * 0.85f, hy - headSize * 0.80f)
            lineTo(hx - headSize * 0.85f, hy + headSize * 0.80f)
            close()
        }
        drawPath(path = headPath, color = headColor)

        // Subtle highlight dot
        drawCircle(
            color = headColor.copy(alpha = 0.22f),
            radius = headSize * 0.9f,
            center = Offset(hx - headSize * 0.2f, hy)
        )
    }
}
