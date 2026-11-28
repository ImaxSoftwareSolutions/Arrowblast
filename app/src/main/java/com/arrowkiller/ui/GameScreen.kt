package com.arrowkiller.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.ads.AdConfig
import com.arrowkiller.ads.AdMobManager
import com.arrowkiller.audio.SoundManager
import com.arrowkiller.game.*
import com.arrowkiller.render.BlockedBumpEffect
import com.arrowkiller.render.BoardCanvas
import com.arrowkiller.render.SlidingArrowEffect
import com.arrowkiller.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    levelNumber: Int,
    hintsCount: Int,
    iqScore: Int,
    is3DEnabled: Boolean,
    arrowStyle: String,
    hapticEnabled: Boolean,
    onHintUsed: () -> Unit,
    onLevelCompleted: (starsEarned: Int, iqDelta: Int) -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    onHome: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val themeColors = LocalAppThemeColors.current

    val levelData = remember(levelNumber) { LevelGenerator.generateLevel(levelNumber) }
    var activeArrows by remember(levelNumber) { mutableStateOf(levelData.arrows) }
    var lives by remember(levelNumber) { mutableIntStateOf(3) }
    var revivesUsed by remember(levelNumber) { mutableIntStateOf(0) }
    var hintsUsedThisLevel by remember(levelNumber) { mutableIntStateOf(0) }
    var showGrid by remember { mutableStateOf(false) }
    var hintArrowId by remember(levelNumber) { mutableStateOf<Int?>(null) }
    var guidanceArrowId by remember(levelNumber) { mutableStateOf<Int?>(null) }
    var gameStatus by remember(levelNumber) { mutableStateOf(GameStatus.PLAYING) }

    var slidingEffects by remember(levelNumber) { mutableStateOf<List<SlidingArrowEffect>>(emptyList()) }
    var bumpEffect by remember(levelNumber) { mutableStateOf<BlockedBumpEffect?>(null) }

    var showPauseDialog by remember { mutableStateOf(false) }
    var showGameOverDialog by remember { mutableStateOf(false) }
    var showWinDialog by remember { mutableStateOf(false) }
    var isLoadingAd by remember { mutableStateOf(false) }

    // Preload rewarded ad as soon as player enters a level
    LaunchedEffect(levelNumber) {
        AdMobManager.loadRewarded(context)
    }

    BackHandler {
        if (gameStatus == GameStatus.PLAYING) {
            showPauseDialog = true
        }
    }

    // Detect level win cleanly after last sliding animation finishes
    LaunchedEffect(activeArrows) {
        if (activeArrows.isNotEmpty() && activeArrows.all { it.isRemoved } && gameStatus == GameStatus.PLAYING) {
            gameStatus = GameStatus.WON
            delay(360)
            SoundManager.playWin()
            showWinDialog = true
        }
    }

    val remainingCount = remember(activeArrows) { activeArrows.count { !it.isRemoved } }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(themeColors.background)) {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Level $levelNumber",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = themeColors.primary
                            )
                            if (levelData.isBossLevel) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFEF4444)
                                ) {
                                    Text(
                                        text = "BOSS",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { showPauseDialog = true },
                            modifier = Modifier.testTag("game_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Pause / Back",
                                tint = themeColors.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenThemes,
                            modifier = Modifier.testTag("game_themes_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Themes",
                                tint = themeColors.onBackground
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("game_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hexagon,
                                contentDescription = "Settings",
                                tint = themeColors.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = themeColors.background)
                )
                HorizontalDivider(color = themeColors.divider, thickness = 1.dp)
            }
        },
        containerColor = themeColors.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Lives + Shape + Remaining Arrows bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..3) {
                            val isFilled = i <= lives
                            val dropScale by animateFloatAsState(
                                targetValue = if (isFilled) 1f else 0.85f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "lifeDrop$i"
                            )
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = if (isFilled) "Life active" else "Life lost",
                                tint = if (isFilled) WaterBlue else themeColors.divider,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(dropScale)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = themeColors.cardBg,
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                text = "${levelData.shapeName} • $remainingCount left",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.subtitleColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = themeColors.cardBg,
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                text = "IQ $iqScore",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColors.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Puzzle board area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    BoardCanvas(
                        levelData = levelData,
                        activeArrows = activeArrows,
                        slidingEffects = slidingEffects,
                        bumpEffect = bumpEffect,
                        showGrid = showGrid,
                        is3DEnabled = is3DEnabled,
                        arrowStyle = arrowStyle,
                        hintArrowId = hintArrowId,
                        guidanceArrowId = guidanceArrowId,
                        onArrowClick = { arrow ->
                            if (gameStatus != GameStatus.PLAYING) return@BoardCanvas
                            guidanceArrowId = null

                            val blocker = PuzzleSolver.findFirstBlocker(arrow, activeArrows, levelData.width, levelData.height)
                            if (blocker == null) {
                                // FREE! Remove logically and launch snake-follow slide-out animation
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch { SoundManager.playWhoosh() }

                                val rayLen = PuzzleSolver.computeExitRay(arrow, levelData.width, levelData.height).size
                                val travel = (arrow.cells.size + rayLen + 3).toFloat()
                                val effect = SlidingArrowEffect(
                                    arrow = arrow,
                                    startTimeMs = System.currentTimeMillis(),
                                    totalTravelCells = travel,
                                    durationMs = 380L
                                )
                                slidingEffects = slidingEffects + effect
                                activeArrows = activeArrows.map {
                                    if (it.id == arrow.id) it.copy(isRemoved = true) else it
                                }
                                if (hintArrowId == arrow.id) {
                                    hintArrowId = null
                                }

                                scope.launch {
                                    delay(420)
                                    slidingEffects = slidingEffects.filterNot { it.startTimeMs == effect.startTimeMs && it.arrow.id == effect.arrow.id }
                                }
                            } else {
                                // BLOCKED! Bump animation + shake + red glow/X on blocker + lose 1 life
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                scope.launch { SoundManager.playError() }

                                val bump = BlockedBumpEffect(
                                    arrow = arrow,
                                    blockerPoint = blocker.hitCell,
                                    blockerArrowHead = blocker.blockingArrow.head,
                                    startTimeMs = System.currentTimeMillis(),
                                    durationMs = 700L
                                )
                                bumpEffect = bump
                                scope.launch {
                                    delay(720)
                                    if (bumpEffect == bump) bumpEffect = null
                                }

                                lives = (lives - 1).coerceAtLeast(0)
                                if (lives <= 0) {
                                    gameStatus = GameStatus.LOST
                                    showGameOverDialog = true
                                }
                            }
                        },
                        onArrowLongClick = { arrow ->
                            if (gameStatus == GameStatus.PLAYING) {
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                guidanceArrowId = arrow.id
                            }
                        },
                        onClearGuidance = {
                            guidanceArrowId = null
                        }
                    )
                }

                // Bottom controls: Grid Toggle + Hint Bulb (with count / AD badge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Grid toggle button
                    Surface(
                        onClick = { showGrid = !showGrid },
                        shape = CircleShape,
                        color = if (showGrid) themeColors.primary else themeColors.cardBg,
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("grid_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                                contentDescription = "Toggle Grid",
                                tint = if (showGrid) Color.White else themeColors.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(24.dp))

                    // Hint button with badge
                    Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            onClick = {
                                if (gameStatus != GameStatus.PLAYING) return@Surface
                                if (hintsCount > 0) {
                                    val bestHint = PuzzleSolver.pickBestHintArrow(activeArrows, levelData.width, levelData.height)
                                    if (bestHint != null) {
                                        hintArrowId = bestHint.id
                                        hintsUsedThisLevel++
                                        onHintUsed()
                                        scope.launch { SoundManager.playClick() }
                                    }
                                } else if (activity != null) {
                                    AdMobManager.showRewarded(
                                        activity = activity,
                                        onLoadingChanged = { isLoadingAd = it },
                                        onReward = {
                                            scope.launch { SoundManager.playLevelUp() }
                                            val bestHint = PuzzleSolver.pickBestHintArrow(activeArrows, levelData.width, levelData.height)
                                            if (bestHint != null) {
                                                hintArrowId = bestHint.id
                                                hintsUsedThisLevel++
                                            }
                                        },
                                        onFailed = { reason ->
                                            Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = themeColors.cardBg,
                            shadowElevation = 5.dp,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("hint_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = "Hint",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Badge: remaining count or AD
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFEF4444),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(1.dp)
                        ) {
                            if (hintsCount > 0) {
                                Text(
                                    text = "$hintsCount",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            } else {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "AD",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPauseDialog) {
        AlertDialog(
            onDismissRequest = { showPauseDialog = false },
            containerColor = themeColors.cardBg,
            title = { Text("Level $levelNumber Paused", fontWeight = FontWeight.Bold, color = themeColors.onBackground) },
            text = { Text("Take a breath or restart this puzzle.", color = themeColors.subtitleColor) },
            confirmButton = {
                Button(
                    onClick = { showPauseDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.primary)
                ) {
                    Text("Resume")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showPauseDialog = false
                        activeArrows = levelData.arrows
                        lives = 3
                        revivesUsed = 0
                        hintsUsedThisLevel = 0
                        hintArrowId = null
                        guidanceArrowId = null
                        slidingEffects = emptyList()
                        bumpEffect = null
                        gameStatus = GameStatus.PLAYING
                    }) {
                        Text("Restart")
                    }
                    TextButton(onClick = {
                        showPauseDialog = false
                        onHome()
                    }) {
                        Text("Home")
                    }
                }
            }
        )
    }

    if (showGameOverDialog) {
        val canRevive = revivesUsed < AdConfig.MAX_REVIVES_PER_LEVEL
        AlertDialog(
            onDismissRequest = {},
            containerColor = themeColors.cardBg,
            title = {
                Text(
                    text = "Out of Lives 💧",
                    fontWeight = FontWeight.ExtraBold,
                    color = themeColors.onBackground
                )
            },
            text = {
                Text(
                    text = if (canRevive) {
                        "Every board has a clean path out. Watch a rewarded ad to refill all 3 lives and continue right here!"
                    } else {
                        "Maximum revives used for this level. Restart fresh with 3 lives!"
                    },
                    color = themeColors.subtitleColor
                )
            },
            confirmButton = {
                if (canRevive) {
                    Button(
                        onClick = {
                            if (activity != null) {
                                AdMobManager.showRewarded(
                                    activity = activity,
                                    onLoadingChanged = { isLoadingAd = it },
                                    onReward = {
                                        lives = 3
                                        revivesUsed++
                                        gameStatus = GameStatus.PLAYING
                                        showGameOverDialog = false
                                    },
                                    onFailed = { reason ->
                                        Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = themeColors.primary),
                        modifier = Modifier.testTag("revive_watch_ad_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CONTINUE (Watch Ad)", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        lives = 3
                        revivesUsed = 0
                        hintsUsedThisLevel = 0
                        activeArrows = levelData.arrows
                        hintArrowId = null
                        guidanceArrowId = null
                        slidingEffects = emptyList()
                        bumpEffect = null
                        gameStatus = GameStatus.PLAYING
                        showGameOverDialog = false
                    },
                    modifier = Modifier.testTag("restart_level_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restart Level")
                }
            }
        )
    }

    if (showWinDialog) {
        val starsEarned = when {
            lives == 3 && hintsUsedThisLevel == 0 -> 3
            lives >= 2 || hintsUsedThisLevel == 1 -> 2
            else -> 1
        }
        val iqDelta = 1 + lives + (if (hintsUsedThisLevel == 0) 1 else 0)

        AlertDialog(
            onDismissRequest = {},
            containerColor = themeColors.cardBg,
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (s <= starsEarned) Color(0xFFFACC15) else themeColors.divider,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (levelData.isBossLevel) "BOSS CLEARED! 👑" else "Level $levelNumber Complete!",
                        fontWeight = FontWeight.ExtraBold,
                        color = themeColors.onBackground,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeColors.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "💡 IQ $iqScore → ${iqScore + iqDelta}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = themeColors.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sharp focus! Ready for the next puzzle?",
                        fontSize = 14.sp,
                        color = themeColors.subtitleColor,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWinDialog = false
                        if (activity != null) {
                            // Play Rewarded Ad (ca-app-pub-3940256099942544/5224354917) after completing every level
                            AdMobManager.showRewarded(
                                activity = activity,
                                onLoadingChanged = { isLoadingAd = it },
                                onReward = {
                                    onLevelCompleted(starsEarned, iqDelta)
                                },
                                onFailed = {
                                    onLevelCompleted(starsEarned, iqDelta)
                                }
                            )
                        } else {
                            onLevelCompleted(starsEarned, iqDelta)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColors.primary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("next_level_button")
                ) {
                    Text("NEXT LEVEL ▶", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (isLoadingAd) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = themeColors.cardBg,
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        color = themeColors.primary,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                    Text(
                        text = "Loading Ad...",
                        color = themeColors.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            },
            confirmButton = {}
        )
    }
}
