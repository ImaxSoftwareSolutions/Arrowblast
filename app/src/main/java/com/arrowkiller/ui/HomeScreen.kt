package com.arrowkiller.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.ui.theme.LocalAppThemeColors
import com.arrowkiller.ui.theme.WaterBlue

@Composable
fun HomeScreen(
    currentLevel: Int,
    iqScore: Int,
    hintsCount: Int,
    starsCount: Int,
    is3DOn: Boolean,
    dailyClaimable: Boolean,
    dailyDay: Int,
    onClaimDaily: (Int) -> Unit,
    onToggle3D: () -> Unit,
    onPlayClick: () -> Unit,
    onLevelsClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    onThemesClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    var showDailyDialog by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "homeIdle")
    val playPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "playPulse"
    )
    val bgSlide by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bgSlide"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Gentle idle background floating arrows
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arrowColor = themeColors.primary.copy(alpha = 0.08f)
            val y1 = size.height * 0.14f
            val x1 = size.width * ((bgSlide * 1.2f) % 1.2f - 0.1f)
            drawSmallBgArrow(Offset(x1, y1), 22f, arrowColor, pointingRight = true)

            val y2 = size.height * 0.86f
            val x2 = size.width * (1.1f - (bgSlide * 1.2f) % 1.2f)
            drawSmallBgArrow(Offset(x2, y2), 22f, arrowColor, pointingRight = false)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp)
        ) {
            ArrowBlastLogo(size = 82.dp)

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "ARROW MAX",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = themeColors.onBackground,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "1000+ Levels, endless puzzles",
                fontSize = 14.sp,
                color = themeColors.subtitleColor
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Stats badge pill (IQ, Hints, Stars)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = themeColors.cardBg,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💡 IQ $iqScore", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = themeColors.onBackground)
                    Text("💧 $hintsCount", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WaterBlue)
                    Text("⭐ $starsCount", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Primary PLAY button
            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(containerColor = themeColors.primary),
                shape = RoundedCornerShape(30.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .scale(playPulse)
                    .testTag("play_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (currentLevel > 1) "CONTINUE • Level $currentLevel" else "PLAY • Level 1",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 2x3 action tiles matching video
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HomeActionTile(
                        icon = Icons.Default.Redeem,
                        iconTint = Color(0xFFF59E0B),
                        label = "Daily",
                        showBadge = dailyClaimable,
                        modifier = Modifier.weight(1f).testTag("daily_button"),
                        onClick = { showDailyDialog = true }
                    )
                    HomeActionTile(
                        icon = Icons.Default.GridView,
                        iconTint = themeColors.primary,
                        label = "Levels",
                        modifier = Modifier.weight(1f).testTag("levels_button"),
                        onClick = onLevelsClick
                    )
                    HomeActionTile(
                        icon = Icons.Default.EmojiEvents,
                        iconTint = Color(0xFFEAB308),
                        label = "Leaderboard",
                        modifier = Modifier.weight(1f).testTag("leaderboard_button"),
                        onClick = onLeaderboardClick
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HomeActionTile(
                        icon = Icons.Default.ViewInAr,
                        iconTint = if (is3DOn) themeColors.primary else themeColors.subtitleColor,
                        label = if (is3DOn) "3D On" else "3D Off",
                        isActive = is3DOn,
                        modifier = Modifier.weight(1f).testTag("toggle_3d_button"),
                        onClick = onToggle3D
                    )
                    HomeActionTile(
                        icon = Icons.Default.Palette,
                        iconTint = Color(0xFF10B981),
                        label = "Themes",
                        modifier = Modifier.weight(1f).testTag("themes_button"),
                        onClick = onThemesClick
                    )
                    HomeActionTile(
                        icon = Icons.Default.Hexagon,
                        iconTint = themeColors.subtitleColor,
                        label = "Settings",
                        modifier = Modifier.weight(1f).testTag("settings_button"),
                        onClick = onSettingsClick
                    )
                }
            }
        }
    }

    if (showDailyDialog) {
        val nextDay = (dailyDay % 7) + 1
        val rewardHints = when (nextDay) {
            1 -> 1
            2 -> 1
            3, 4 -> 2
            5 -> 2
            6 -> 3
            else -> 5
        }
        AlertDialog(
            onDismissRequest = { showDailyDialog = false },
            containerColor = themeColors.cardBg,
            title = {
                Text("Daily Reward 🎁", fontWeight = FontWeight.Bold, color = themeColors.onBackground)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Come back every day for free hints & unlocks!",
                        fontSize = 14.sp,
                        color = themeColors.subtitleColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (d in 1..4) {
                            DailyDayChip(
                                day = d,
                                rewardText = if (d <= 2) "+1 Hint" else "+2 Hints",
                                claimed = d <= dailyDay,
                                isCurrent = dailyClaimable && d == nextDay,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DailyDayChip(5, "Theme", 5 <= dailyDay, dailyClaimable && nextDay == 5, Modifier.weight(1f))
                        DailyDayChip(6, "+3 Hints", 6 <= dailyDay, dailyClaimable && nextDay == 6, Modifier.weight(1f))
                        DailyDayChip(7, "+5 Hints", 7 <= dailyDay, dailyClaimable && nextDay == 7, Modifier.weight(1.2f))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = dailyClaimable,
                    onClick = {
                        onClaimDaily(rewardHints)
                        showDailyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.primary)
                ) {
                    Text(if (dailyClaimable) "Claim Day $nextDay (+$rewardHints Hints)" else "Claimed Today ✓")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDailyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun DailyDayChip(
    day: Int,
    rewardText: String,
    claimed: Boolean,
    isCurrent: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalAppThemeColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isCurrent -> themeColors.primary.copy(alpha = 0.16f)
            claimed -> Color(0xFF22C55E).copy(alpha = 0.14f)
            else -> themeColors.background
        },
        modifier = modifier.border(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) themeColors.primary else themeColors.divider,
            shape = RoundedCornerShape(10.dp)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text("Day $day", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.onBackground)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (claimed) "✓" else rewardText,
                fontSize = 10.sp,
                color = if (claimed) Color(0xFF16A34A) else themeColors.subtitleColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun HomeActionTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    showBadge: Boolean = false,
    isActive: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) themeColors.primary.copy(alpha = 0.10f) else themeColors.cardBg,
        shadowElevation = 2.dp,
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (isActive) Modifier.border(1.5.dp, themeColors.primary, RoundedCornerShape(16.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColors.onBackground,
                    maxLines = 1
                )
            }
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmallBgArrow(
    center: Offset,
    size: Float,
    color: Color,
    pointingRight: Boolean
) {
    val dir = if (pointingRight) 1f else -1f
    val path = Path().apply {
        moveTo(center.x + dir * size, center.y)
        lineTo(center.x - dir * size * 0.6f, center.y - size * 0.55f)
        lineTo(center.x - dir * size * 0.3f, center.y)
        lineTo(center.x - dir * size * 0.6f, center.y + size * 0.55f)
        close()
    }
    drawPath(path, color)
}
