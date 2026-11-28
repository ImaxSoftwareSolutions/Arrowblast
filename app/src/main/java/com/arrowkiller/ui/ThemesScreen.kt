package com.arrowkiller.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.ui.theme.AppThemes
import com.arrowkiller.ui.theme.ArrowColors
import com.arrowkiller.ui.theme.ClassicArrowColors
import com.arrowkiller.ui.theme.LocalAppThemeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(
    currentTheme: String,
    arrowStyle: String,
    currentLevel: Int,
    onThemeSelected: (String) -> Unit,
    onArrowStyleSelected: (String) -> Unit,
    onBack: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    val context = LocalContext.current

    val themes = listOf(
        Triple("Eye Comfort", "Warm soothing paper", 1),
        Triple("Night Ink", "Dark immersive mode", 1),
        Triple("Sage Mint", "Calming botanical tones", 1),
        Triple("Sky Paper", "Crisp airy blue", 1),
        Triple("Blush Rose", "Soft warm rose", 1),
        Triple("Golden Sunset", "Unlocks at Level 10", 10),
        Triple("Deep Ocean", "Unlocks at Level 25", 25)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Themes 🎨", fontWeight = FontWeight.Bold, color = themeColors.onBackground) },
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
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Arrow Colors", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = themeColors.subtitleColor)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ArrowStyleOption(
                        label = "Colorful",
                        colors = ArrowColors.take(3),
                        selected = arrowStyle == "Colorful",
                        modifier = Modifier.weight(1f),
                        onClick = { onArrowStyleSelected("Colorful") }
                    )
                    ArrowStyleOption(
                        label = "Classic",
                        colors = ClassicArrowColors.take(3),
                        selected = arrowStyle == "Classic",
                        modifier = Modifier.weight(1f),
                        onClick = { onArrowStyleSelected("Classic") }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(themes.size) { index ->
                val (name, desc, reqLevel) = themes[index]
                val isUnlocked = currentLevel >= reqLevel
                val isSelected = currentTheme == name
                val preview = AppThemes.byName(name)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = themeColors.cardBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (isSelected) Modifier.border(2.dp, themeColors.primary, RoundedCornerShape(16.dp))
                            else Modifier
                        )
                        .clickable {
                            if (isUnlocked) {
                                onThemeSelected(name)
                            } else {
                                Toast.makeText(context, "Reach Level $reqLevel to unlock $name!", Toast.LENGTH_SHORT).show()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(preview.background)
                                    .border(2.dp, preview.primary, CircleShape)
                            )
                            Column {
                                Text(name, fontWeight = FontWeight.Bold, color = themeColors.onBackground, fontSize = 16.sp)
                                Text(desc, fontSize = 12.sp, color = themeColors.subtitleColor)
                            }
                        }
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = themeColors.primary)
                        } else if (!isUnlocked) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = themeColors.subtitleColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArrowStyleOption(
    label: String,
    colors: List<Color>,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = themeColors.cardBg,
        shadowElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (selected) Modifier.border(2.dp, themeColors.primary, RoundedCornerShape(14.dp))
                else Modifier.border(1.dp, themeColors.divider, RoundedCornerShape(14.dp))
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                colors.forEach { c ->
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c))
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = themeColors.onBackground)
        }
    }
}
