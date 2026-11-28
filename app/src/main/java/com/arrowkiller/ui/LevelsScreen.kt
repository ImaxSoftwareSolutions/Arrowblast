package com.arrowkiller.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.ui.theme.LocalAppThemeColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelsScreen(
    currentUnlockedLevel: Int,
    totalStars: Int,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val totalDisplayLevels = (currentUnlockedLevel + 120).coerceAtLeast(200)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Levels", fontWeight = FontWeight.Bold, color = themeColors.onBackground)
                        Text("1000+ Levels, endless puzzles", fontSize = 12.sp, color = themeColors.subtitleColor)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = themeColors.onBackground)
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = themeColors.cardBg,
                        shadowElevation = 1.dp,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                            Text("$totalStars", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = themeColors.onBackground)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = themeColors.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    scope.launch {
                        gridState.animateScrollToItem((currentUnlockedLevel - 1).coerceAtLeast(0))
                    }
                },
                containerColor = themeColors.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Jump to Current Level")
            }
        },
        containerColor = themeColors.background
    ) { padding ->
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(totalDisplayLevels) { index ->
                val levelNum = index + 1
                val isCompleted = levelNum < currentUnlockedLevel
                val isCurrent = levelNum == currentUnlockedLevel
                val isUnlocked = levelNum <= currentUnlockedLevel
                val isBoss = levelNum % 25 == 0

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isCurrent -> themeColors.primary.copy(alpha = 0.14f)
                        isUnlocked -> themeColors.cardBg
                        else -> themeColors.cardBg.copy(alpha = 0.55f)
                    },
                    shadowElevation = if (isUnlocked) 2.dp else 0.dp,
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (isCurrent) Modifier.border(2.dp, themeColors.primary, RoundedCornerShape(16.dp))
                            else Modifier
                        )
                        .clickable(enabled = isUnlocked) {
                            onLevelSelected(levelNum)
                        }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isBoss) {
                            Text("BOSS", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFEF4444))
                        }
                        Text(
                            text = "$levelNum",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) themeColors.onBackground else themeColors.subtitleColor.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        when {
                            isCompleted -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(3) { s ->
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (s < 3) Color(0xFFFACC15) else themeColors.divider,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            !isUnlocked -> {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = themeColors.subtitleColor.copy(alpha = 0.5f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
