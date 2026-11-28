package com.arrowkiller.render

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.game.Arrow
import com.arrowkiller.game.Direction
import com.arrowkiller.game.LevelData
import com.arrowkiller.game.Point
import com.arrowkiller.game.PuzzleSolver
import com.arrowkiller.ui.theme.ArrowColors
import com.arrowkiller.ui.theme.ClassicArrowColors
import com.arrowkiller.ui.theme.LocalAppThemeColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

data class SlidingArrowEffect(
    val arrow: Arrow,
    val startTimeMs: Long,
    val totalTravelCells: Float,
    val durationMs: Long = 380L
)

data class BlockedBumpEffect(
    val arrow: Arrow,
    val blockerPoint: Point,
    val blockerArrowHead: Point?,
    val startTimeMs: Long,
    val durationMs: Long = 700L
)

@Composable
fun BoardCanvas(
    levelData: LevelData,
    activeArrows: List<Arrow>,
    slidingEffects: List<SlidingArrowEffect>,
    bumpEffect: BlockedBumpEffect?,
    showGrid: Boolean,
    is3DEnabled: Boolean,
    arrowStyle: String,
    hintArrowId: Int?,
    guidanceArrowId: Int?,
    onArrowClick: (Arrow) -> Unit,
    onArrowLongClick: (Arrow) -> Unit,
    onClearGuidance: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    val density = LocalDensity.current

    var scale by remember(levelData.levelNumber) { mutableFloatStateOf(1f) }
    var offsetX by remember(levelData.levelNumber) { mutableFloatStateOf(0f) }
    var offsetY by remember(levelData.levelNumber) { mutableFloatStateOf(0f) }

    // Drive smooth 60fps frame ticks whenever any animation or hint/guidance pulse is active
    var frameTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasActiveAnim = slidingEffects.isNotEmpty() || bumpEffect != null || hintArrowId != null || guidanceArrowId != null

    LaunchedEffect(hasActiveAnim) {
        if (hasActiveAnim) {
            while (true) {
                withFrameNanos {
                    frameTickMs = System.currentTimeMillis()
                }
            }
        }
    }

    val palette = if (arrowStyle == "Classic") ClassicArrowColors else ArrowColors

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_board_canvas")
                .pointerInput(levelData.levelNumber) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(0.75f, 5f)
                        scale = newScale
                        offsetX += pan.x
                        offsetY += pan.y
                    }
                }
                .pointerInput(levelData, activeArrows, scale, offsetX, offsetY) {
                    val minTapTolerancePx = with(density) { 24.dp.toPx() }
                    detectTapGestures(
                        onDoubleTap = {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        onTap = { tapOffset ->
                            onClearGuidance()
                            val gridSize = levelData.width.coerceAtLeast(levelData.height)
                            val minDim = minOf(size.width, size.height).toFloat()
                            val cellSize = (minDim / (gridSize + 2)) * scale
                            val startX = (size.width - levelData.width * cellSize) / 2f + offsetX
                            val startY = (size.height - levelData.height * cellSize) / 2f + offsetY

                            val hit = findNearestArrowAtPoint(
                                tapX = tapOffset.x,
                                tapY = tapOffset.y,
                                activeArrows = activeArrows,
                                startX = startX,
                                startY = startY,
                                cellSize = cellSize,
                                minTolerancePx = minTapTolerancePx
                            )
                            if (hit != null) {
                                onArrowClick(hit)
                            }
                        },
                        onLongPress = { tapOffset ->
                            val gridSize = levelData.width.coerceAtLeast(levelData.height)
                            val minDim = minOf(size.width, size.height).toFloat()
                            val cellSize = (minDim / (gridSize + 2)) * scale
                            val startX = (size.width - levelData.width * cellSize) / 2f + offsetX
                            val startY = (size.height - levelData.height * cellSize) / 2f + offsetY

                            val hit = findNearestArrowAtPoint(
                                tapX = tapOffset.x,
                                tapY = tapOffset.y,
                                activeArrows = activeArrows,
                                startX = startX,
                                startY = startY,
                                cellSize = cellSize,
                                minTolerancePx = minTapTolerancePx
                            )
                            if (hit != null) {
                                onArrowLongClick(hit)
                            }
                        }
                    )
                }
        ) {
            val gridSize = levelData.width.coerceAtLeast(levelData.height)
            val cellSize = (size.minDimension / (gridSize + 2)) * scale

            // Compute board shake from active bump effect
            var shakeX = 0f
            if (bumpEffect != null) {
                val elapsed = (frameTickMs - bumpEffect.startTimeMs).coerceAtLeast(0L)
                if (elapsed < 280L) {
                    val t = elapsed / 280f
                    shakeX = sin(t * PI * 4).toFloat() * (1f - t) * (cellSize * 0.22f)
                }
            }

            val startX = (size.width - levelData.width * cellSize) / 2f + offsetX + shakeX
            val startY = (size.height - levelData.height * cellSize) / 2f + offsetY
            val strokeWidth = (cellSize * 0.20f).coerceAtLeast(1.6.dp.toPx())

            // Draw subtle mask cell dots (stronger when showGrid is ON, faint guides when OFF)
            val dotAlpha = if (showGrid) 0.35f else 0.12f
            val dotRadius = if (showGrid) (cellSize * 0.075f).coerceAtLeast(1.8f) else (cellSize * 0.045f).coerceAtLeast(1.2f)
            for (pt in levelData.mask) {
                val cx = startX + pt.x * cellSize + cellSize / 2f
                val cy = startY + pt.y * cellSize + cellSize / 2f
                drawCircle(
                    color = themeColors.onBackground.copy(alpha = dotAlpha),
                    radius = dotRadius,
                    center = Offset(cx, cy)
                )
            }
            if (showGrid) {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
                for (pt in levelData.mask) {
                    val x = startX + pt.x * cellSize
                    val y = startY + pt.y * cellSize
                    drawRect(
                        color = themeColors.onBackground.copy(alpha = 0.12f),
                        topLeft = Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(cellSize, cellSize),
                        style = Stroke(width = 1f, pathEffect = dashEffect)
                    )
                }
            }

            // Draw active stationary / bumping arrows
            for (arrow in activeArrows) {
                if (arrow.isRemoved) continue
                val color = palette[arrow.colorIndex % palette.size]

                var bumpSlide = 0f
                if (bumpEffect != null && bumpEffect.arrow.id == arrow.id) {
                    val elapsed = (frameTickMs - bumpEffect.startTimeMs).coerceAtLeast(0L)
                    if (elapsed < 260L) {
                        val t = elapsed / 260f
                        // Smooth out-and-back lunge
                        bumpSlide = sin(t * PI).toFloat() * 0.38f
                    }
                }

                val points = if (bumpSlide > 0.001f) {
                    computeSnakePointsAtOffset(arrow, bumpSlide, levelData.width + 4)
                } else {
                    arrow.cells.map { Offset(it.x + 0.5f, it.y + 0.5f) }
                }

                drawSnakeArrow(
                    gridPoints = points,
                    headDirection = arrow.headDirection,
                    startX = startX,
                    startY = startY,
                    cellSize = cellSize,
                    strokeWidth = strokeWidth,
                    color = color,
                    alpha = 1f,
                    is3DEnabled = is3DEnabled
                )

                // Pulsing hint halo on the hinted free arrow
                if (arrow.id == hintArrowId && arrow.cells.isNotEmpty()) {
                    val pulsePhase = ((frameTickMs % 900L) / 900f)
                    val pulseScale = 1f + 0.55f * sin(pulsePhase * PI).toFloat()
                    val headPt = points.last()
                    val hx = startX + headPt.x * cellSize
                    val hy = startY + headPt.y * cellSize

                    drawCircle(
                        color = Color(0xFFFFD700).copy(alpha = 0.35f),
                        radius = strokeWidth * 2.6f * pulseScale,
                        center = Offset(hx, hy)
                    )
                    drawCircle(
                        color = Color(0xFFF59E0B),
                        radius = strokeWidth * 2.0f * pulseScale,
                        center = Offset(hx, hy),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                // Long-press guidance ray
                if (arrow.id == guidanceArrowId && arrow.cells.isNotEmpty()) {
                    val blocker = PuzzleSolver.findFirstBlocker(arrow, activeArrows, levelData.width, levelData.height)
                    val head = arrow.cells.last()
                    val hx = startX + (head.x + 0.5f) * cellSize
                    val hy = startY + (head.y + 0.5f) * cellSize

                    val endCell = blocker?.hitCell ?: run {
                        var c = head
                        while (c.x in 0 until levelData.width && c.y in 0 until levelData.height) {
                            c = c + arrow.headDirection
                        }
                        c
                    }
                    val ex = startX + (endCell.x + 0.5f) * cellSize
                    val ey = startY + (endCell.y + 0.5f) * cellSize

                    drawLine(
                        color = color.copy(alpha = 0.75f),
                        start = Offset(hx, hy),
                        end = Offset(ex, ey),
                        strokeWidth = strokeWidth * 0.45f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                    drawCircle(
                        color = if (blocker != null) Color(0xFFEF4444) else Color(0xFF22C55E),
                        radius = strokeWidth * 1.4f,
                        center = Offset(ex, ey),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }

            // Draw sliding-out animated arrows (snake-follow movement off the board!)
            for (effect in slidingEffects) {
                val elapsed = (frameTickMs - effect.startTimeMs).coerceAtLeast(0L)
                val progress = (elapsed.toFloat() / effect.durationMs).coerceIn(0f, 1f)
                // Accelerate out smoothly
                val eased = progress * progress * (1.2f - 0.2f * progress)
                val slideCells = eased * effect.totalTravelCells
                val alpha = if (progress > 0.65f) {
                    (1f - (progress - 0.65f) / 0.35f).coerceIn(0f, 1f)
                } else {
                    1f
                }

                val color = palette[effect.arrow.colorIndex % palette.size]
                val points = computeSnakePointsAtOffset(
                    arrow = effect.arrow,
                    offsetCells = slideCells,
                    extraRayCells = effect.totalTravelCells.toInt() + effect.arrow.cells.size + 4
                )
                drawSnakeArrow(
                    gridPoints = points,
                    headDirection = effect.arrow.headDirection,
                    startX = startX,
                    startY = startY,
                    cellSize = cellSize,
                    strokeWidth = strokeWidth,
                    color = color,
                    alpha = alpha,
                    is3DEnabled = is3DEnabled
                )
            }

            // Draw red glow ring + X marker on blocking arrow head when wrong tap occurs
            if (bumpEffect != null) {
                val elapsed = (frameTickMs - bumpEffect.startTimeMs).coerceAtLeast(0L)
                if (elapsed < bumpEffect.durationMs) {
                    val alpha = (1f - elapsed.toFloat() / bumpEffect.durationMs).coerceIn(0f, 1f)
                    val targetPt = bumpEffect.blockerArrowHead ?: bumpEffect.blockerPoint
                    val bx = startX + (targetPt.x + 0.5f) * cellSize
                    val by = startY + (targetPt.y + 0.5f) * cellSize
                    val r = strokeWidth * 2.1f

                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = alpha * 0.28f),
                        radius = r * 1.45f,
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = alpha),
                        radius = r,
                        center = Offset(bx, by),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    val xHalf = r * 0.45f
                    drawLine(
                        color = Color(0xFFEF4444).copy(alpha = alpha),
                        start = Offset(bx - xHalf, by - xHalf),
                        end = Offset(bx + xHalf, by + xHalf),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFEF4444).copy(alpha = alpha),
                        start = Offset(bx + xHalf, by - xHalf),
                        end = Offset(bx - xHalf, by + xHalf),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Zoom badge pill when zoomed
        AnimatedVisibility(
            visible = kotlin.math.abs(scale - 1f) > 0.08f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = themeColors.cardBg.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier.clickable {
                    scale = 1f
                    offsetX = 0f
                    offsetY = 0f
                }
            ) {
                Text(
                    text = String.format("%.1f× Reset", scale),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColors.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private fun computeSnakePointsAtOffset(
    arrow: Arrow,
    offsetCells: Float,
    extraRayCells: Int
): List<Offset> {
    if (arrow.cells.isEmpty()) return emptyList()
    val track = ArrayList<Offset>(arrow.cells.size + extraRayCells)
    for (pt in arrow.cells) {
        track.add(Offset(pt.x + 0.5f, pt.y + 0.5f))
    }
    var curr = arrow.head
    for (i in 1..extraRayCells) {
        curr = curr + arrow.headDirection
        track.add(Offset(curr.x + 0.5f, curr.y + 0.5f))
    }

    val snakeLength = (arrow.cells.size - 1).coerceAtLeast(1).toFloat()
    val sStart = offsetCells.coerceIn(0f, (track.size - 2).toFloat())
    val sEnd = (offsetCells + snakeLength).coerceIn(sStart + 0.1f, (track.size - 1).toFloat())

    val result = ArrayList<Offset>(arrow.cells.size + 2)
    val startIdx = floor(sStart).toInt().coerceIn(0, track.size - 2)
    val startFrac = sStart - startIdx
    result.add(lerpOffset(track[startIdx], track[startIdx + 1], startFrac))

    val firstInt = ceil(sStart).toInt()
    val lastInt = floor(sEnd).toInt()
    for (k in firstInt..lastInt) {
        if (k in track.indices && k > startIdx) {
            result.add(track[k])
        }
    }

    val endIdx = floor(sEnd).toInt().coerceIn(0, track.size - 2)
    val endFrac = sEnd - endIdx
    val endPt = lerpOffset(track[endIdx], track[endIdx + 1], endFrac)
    if (result.last() != endPt) {
        result.add(endPt)
    }
    return result
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset {
    return Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}

private fun DrawScope.drawSnakeArrow(
    gridPoints: List<Offset>,
    headDirection: Direction,
    startX: Float,
    startY: Float,
    cellSize: Float,
    strokeWidth: Float,
    color: Color,
    alpha: Float,
    is3DEnabled: Boolean
) {
    if (gridPoints.isEmpty()) return

    val buildPath = { dx: Float, dy: Float ->
        Path().apply {
            val first = gridPoints.first()
            moveTo(startX + first.x * cellSize + dx, startY + first.y * cellSize + dy)
            for (i in 1 until gridPoints.size) {
                val pt = gridPoints[i]
                lineTo(startX + pt.x * cellSize + dx, startY + pt.y * cellSize + dy)
            }
        }
    }

    val head = gridPoints.last()
    val hx = startX + head.x * cellSize
    val hy = startY + head.y * cellSize
    val headSize = strokeWidth * 1.48f

    if (is3DEnabled) {
        val shadowOffset = strokeWidth * 0.42f
        val shadowColor = Color.Black.copy(alpha = 0.16f * alpha)
        drawPath(
            path = buildPath(shadowOffset * 0.6f, shadowOffset),
            color = shadowColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawArrowhead(
            x = hx + shadowOffset * 0.6f,
            y = hy + shadowOffset,
            dir = headDirection,
            size = headSize,
            color = shadowColor
        )
    }

    drawPath(
        path = buildPath(0f, 0f),
        color = color.copy(alpha = alpha),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    drawArrowhead(
        x = hx,
        y = hy,
        dir = headDirection,
        size = headSize,
        color = color.copy(alpha = alpha)
    )
}

private fun DrawScope.drawArrowhead(x: Float, y: Float, dir: Direction, size: Float, color: Color) {
    val path = Path()
    when (dir) {
        Direction.UP -> {
            path.moveTo(x, y - size * 1.05f)
            path.lineTo(x - size * 0.72f, y + size * 0.45f)
            path.lineTo(x + size * 0.72f, y + size * 0.45f)
        }
        Direction.DOWN -> {
            path.moveTo(x, y + size * 1.05f)
            path.lineTo(x - size * 0.72f, y - size * 0.45f)
            path.lineTo(x + size * 0.72f, y - size * 0.45f)
        }
        Direction.LEFT -> {
            path.moveTo(x - size * 1.05f, y)
            path.lineTo(x + size * 0.45f, y - size * 0.72f)
            path.lineTo(x + size * 0.45f, y + size * 0.72f)
        }
        Direction.RIGHT -> {
            path.moveTo(x + size * 1.05f, y)
            path.lineTo(x - size * 0.45f, y - size * 0.72f)
            path.lineTo(x - size * 0.45f, y + size * 0.72f)
        }
    }
    path.close()
    drawPath(path, color)
}

fun findNearestArrowAtPoint(
    tapX: Float,
    tapY: Float,
    activeArrows: List<Arrow>,
    startX: Float,
    startY: Float,
    cellSize: Float,
    minTolerancePx: Float
): Arrow? {
    var closestArrow: Arrow? = null
    var minDistance = Float.MAX_VALUE
    val tolerance = maxOf(cellSize * 0.75f, minTolerancePx)

    for (arrow in activeArrows) {
        if (arrow.isRemoved || arrow.cells.isEmpty()) continue
        if (arrow.cells.size == 1) {
            val pt = arrow.cells.first()
            val cx = startX + (pt.x + 0.5f) * cellSize
            val cy = startY + (pt.y + 0.5f) * cellSize
            val dist = hypot((tapX - cx).toDouble(), (tapY - cy).toDouble()).toFloat()
            if (dist < minDistance && dist <= tolerance) {
                minDistance = dist
                closestArrow = arrow
            }
        } else {
            for (i in 0 until arrow.cells.size - 1) {
                val a = arrow.cells[i]
                val b = arrow.cells[i + 1]
                val ax = startX + (a.x + 0.5f) * cellSize
                val ay = startY + (a.y + 0.5f) * cellSize
                val bx = startX + (b.x + 0.5f) * cellSize
                val by = startY + (b.y + 0.5f) * cellSize
                val dist = distanceToSegment(tapX, tapY, ax, ay, bx, by)
                if (dist < minDistance && dist <= tolerance) {
                    minDistance = dist
                    closestArrow = arrow
                }
            }
        }
    }
    return closestArrow
}

private fun distanceToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax
    val dy = by - ay
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 0.0001f) {
        return hypot((px - ax).toDouble(), (py - ay).toDouble()).toFloat()
    }
    val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = ax + t * dx
    val projY = ay + t * dy
    return hypot((px - projX).toDouble(), (py - projY).toDouble()).toFloat()
}
