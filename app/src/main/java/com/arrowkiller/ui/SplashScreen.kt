package com.arrowkiller.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.ui.theme.ArrowColors
import com.arrowkiller.ui.theme.LocalAppThemeColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    val themeColors = LocalAppThemeColors.current
    var progress by remember { mutableFloatStateOf(0f) }
    val logoScale = remember { Animatable(0.6f) }
    val logoAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(500))
        logoScale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )
    }

    LaunchedEffect(Unit) {
        val startTime = System.currentTimeMillis()
        while (progress < 1f) {
            val elapsed = System.currentTimeMillis() - startTime
            progress = (elapsed / 2200f).coerceIn(0f, 1f)
            delay(16)
        }
        delay(200)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 120f
            val count = 8
            for (i in 0 until count) {
                val angle = (i * 2.0 * Math.PI / count) + (progress * 1.6)
                val outerDist = (1f - progress * 0.85f) * (size.minDimension * 0.42f)
                val innerDist = (1f - progress) * (size.minDimension * 0.16f)
                val sx = cx + (cos(angle) * outerDist).toFloat()
                val sy = cy + (sin(angle) * outerDist).toFloat()
                val ex = cx + (cos(angle) * innerDist).toFloat()
                val ey = cy + (sin(angle) * innerDist).toFloat()

                drawLine(
                    color = ArrowColors[i % ArrowColors.size].copy(alpha = (1f - progress * 0.4f).coerceIn(0f, 1f)),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            ) {
                ArrowBlastLogo(size = 88.dp)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "ARROW MAX",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = themeColors.onBackground,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "1000+ Levels, endless puzzles",
                fontSize = 14.sp,
                color = themeColors.subtitleColor
            )
            Spacer(modifier = Modifier.height(40.dp))
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(themeColors.onBackground.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(themeColors.primary, shape = RoundedCornerShape(3.dp))
                )
            }
        }
    }
}
