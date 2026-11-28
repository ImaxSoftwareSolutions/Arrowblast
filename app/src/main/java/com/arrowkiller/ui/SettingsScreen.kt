package com.arrowkiller.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowkiller.ui.theme.LocalAppThemeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    soundEnabled: Boolean,
    hapticEnabled: Boolean,
    is3DEnabled: Boolean,
    onSoundChanged: (Boolean) -> Unit,
    onHapticChanged: (Boolean) -> Unit,
    on3DChanged: (Boolean) -> Unit,
    onOpenThemes: () -> Unit,
    onBack: () -> Unit
) {
    val themeColors = LocalAppThemeColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold, color = themeColors.onBackground) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingToggleCard(
                title = "3D Mode",
                subtitle = "Glossy raised arrows with tilt depth",
                checked = is3DEnabled,
                onCheckedChange = on3DChanged
            )
            SettingToggleCard(
                title = "Sound Effects",
                subtitle = "Whoosh, pops, chimes, and feedback",
                checked = soundEnabled,
                onCheckedChange = onSoundChanged
            )
            SettingToggleCard(
                title = "Haptic Feedback",
                subtitle = "Subtle taps on slide and block",
                checked = hapticEnabled,
                onCheckedChange = onHapticChanged
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenThemes,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Customize Board Themes & Colors", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SettingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val themeColors = LocalAppThemeColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = themeColors.cardBg,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, color = themeColors.onBackground, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 12.sp, color = themeColors.subtitleColor)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
