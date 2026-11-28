package com.arrowkiller.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.ui.theme.LocalAppThemeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    userLevel: Int,
    onBack: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    val rivals = listOf(
        Triple("PixelFinch3", "1", 81),
        Triple("MintSage", "2", 74),
        Triple("SwiftWanderer399", "3", 69),
        Triple("ZenKite", "4", 69),
        Triple("CalmSage324", "5", 64),
        Triple("LuckyComet", "6", 55),
        Triple("MintComet_X", "7", 49),
        Triple("You (You)", "${(52 - userLevel).coerceAtLeast(1)}", userLevel)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Leaderboard 🏆", fontWeight = FontWeight.Bold, color = themeColors.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = themeColors.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = themeColors.background)
            )
        },
        containerColor = themeColors.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Weekly Rankings", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = themeColors.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Rivals are simulated challengers",
                    fontSize = 12.sp,
                    color = themeColors.subtitleColor
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            items(rivals.size) { index ->
                val rival = rivals[index]
                val isUser = rival.first.contains("You")

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isUser) themeColors.primary.copy(alpha = 0.16f) else themeColors.cardBg,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("#${rival.second}", fontWeight = FontWeight.Bold, color = themeColors.primary, fontSize = 15.sp)
                            Text(rival.first, fontWeight = FontWeight.SemiBold, color = themeColors.onBackground, fontSize = 15.sp)
                        }
                        Text("Lv ${rival.third}", fontWeight = FontWeight.Bold, color = themeColors.onBackground, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}
