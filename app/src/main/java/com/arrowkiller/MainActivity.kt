package com.arrowkiller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.arrowkiller.ads.AdConfig
import com.arrowkiller.ads.AdMobManager
import com.arrowkiller.audio.SoundManager
import com.arrowkiller.data.GamePreferences
import com.arrowkiller.ui.*
import com.arrowkiller.ui.theme.ArrowKillerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var gamePreferences: GamePreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        gamePreferences = GamePreferences(applicationContext)
        AdMobManager.initialize(applicationContext)

        setContent {
            val currentLevel by gamePreferences.currentLevel.collectAsStateWithLifecycle(initialValue = 1)
            val hintsCount by gamePreferences.hints.collectAsStateWithLifecycle(initialValue = AdConfig.FREE_HINTS)
            val iqScore by gamePreferences.iqScore.collectAsStateWithLifecycle(initialValue = 100)
            val totalStars by gamePreferences.totalStars.collectAsStateWithLifecycle(initialValue = 0)
            val currentTheme by gamePreferences.currentTheme.collectAsStateWithLifecycle(initialValue = "Sky Paper")
            val arrowStyle by gamePreferences.arrowStyle.collectAsStateWithLifecycle(initialValue = "Colorful")
            val soundEnabled by gamePreferences.soundEnabled.collectAsStateWithLifecycle(initialValue = true)
            val hapticEnabled by gamePreferences.hapticEnabled.collectAsStateWithLifecycle(initialValue = true)
            val is3DMode by gamePreferences.is3DMode.collectAsStateWithLifecycle(initialValue = true)
            val dailyDay by gamePreferences.dailyDay.collectAsStateWithLifecycle(initialValue = 0)
            val lastDailyTs by gamePreferences.lastDailyTimestamp.collectAsStateWithLifecycle(initialValue = 0L)

            LaunchedEffect(soundEnabled) {
                SoundManager.setSoundEnabled(soundEnabled)
            }

            val dailyClaimable = remember(lastDailyTs) {
                val now = System.currentTimeMillis()
                (now - lastDailyTs) >= 20L * 60L * 60L * 1000L
            }

            ArrowKillerTheme(themeName = currentTheme) {
                val navController = rememberNavController()

                NavHost(navController = navController, startDestination = "splash") {
                    composable("splash") {
                        SplashScreen(
                            onSplashFinished = {
                                navController.navigate("home") {
                                    popUpTo("splash") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("home") {
                        HomeScreen(
                            currentLevel = currentLevel,
                            iqScore = iqScore,
                            hintsCount = hintsCount,
                            starsCount = totalStars,
                            is3DOn = is3DMode,
                            dailyClaimable = dailyClaimable,
                            dailyDay = dailyDay,
                            onClaimDaily = { bonusHints ->
                                lifecycleScope.launch {
                                    gamePreferences.claimDailyReward((dailyDay % 7) + 1, bonusHints)
                                }
                            },
                            onToggle3D = {
                                lifecycleScope.launch {
                                    gamePreferences.save3DMode(!is3DMode)
                                }
                            },
                            onPlayClick = {
                                navController.navigate("game/$currentLevel")
                            },
                            onLevelsClick = {
                                navController.navigate("levels")
                            },
                            onLeaderboardClick = {
                                navController.navigate("leaderboard")
                            },
                            onThemesClick = {
                                navController.navigate("themes")
                            },
                            onSettingsClick = {
                                navController.navigate("settings")
                            }
                        )
                    }
                    composable("levels") {
                        LevelsScreen(
                            currentUnlockedLevel = currentLevel,
                            totalStars = totalStars,
                            onLevelSelected = { lvl ->
                                navController.navigate("game/$lvl")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("leaderboard") {
                        LeaderboardScreen(
                            userLevel = currentLevel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("themes") {
                        ThemesScreen(
                            currentTheme = currentTheme,
                            arrowStyle = arrowStyle,
                            currentLevel = currentLevel,
                            onThemeSelected = { theme ->
                                lifecycleScope.launch { gamePreferences.saveTheme(theme) }
                            },
                            onArrowStyleSelected = { style ->
                                lifecycleScope.launch { gamePreferences.saveArrowStyle(style) }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = "game/{levelId}",
                        arguments = listOf(navArgument("levelId") { type = NavType.IntType })
                    ) { backStackEntry ->
                        val lvlId = backStackEntry.arguments?.getInt("levelId") ?: currentLevel
                        GameScreen(
                            levelNumber = lvlId,
                            hintsCount = hintsCount,
                            iqScore = iqScore,
                            is3DEnabled = is3DMode,
                            arrowStyle = arrowStyle,
                            hapticEnabled = hapticEnabled,
                            onHintUsed = {
                                if (hintsCount > 0) {
                                    lifecycleScope.launch { gamePreferences.saveHints(hintsCount - 1) }
                                }
                            },
                            onLevelCompleted = { starsEarned, iqDelta ->
                                lifecycleScope.launch {
                                    if (lvlId >= currentLevel) {
                                        gamePreferences.saveLevel(lvlId + 1)
                                    }
                                    gamePreferences.saveIq(iqScore + iqDelta)
                                    gamePreferences.addStars(starsEarned)
                                }
                                navController.navigate("game/${lvlId + 1}") {
                                    popUpTo("game/{levelId}") { inclusive = true }
                                }
                            },
                            onOpenThemes = {
                                navController.navigate("themes")
                            },
                            onOpenSettings = {
                                navController.navigate("settings")
                            },
                            onHome = {
                                navController.navigate("home") {
                                    popUpTo("home") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            soundEnabled = soundEnabled,
                            hapticEnabled = hapticEnabled,
                            is3DEnabled = is3DMode,
                            onSoundChanged = { enabled ->
                                lifecycleScope.launch { gamePreferences.saveSound(enabled) }
                            },
                            onHapticChanged = { enabled ->
                                lifecycleScope.launch { gamePreferences.saveHaptic(enabled) }
                            },
                            on3DChanged = { enabled ->
                                lifecycleScope.launch { gamePreferences.save3DMode(enabled) }
                            },
                            onOpenThemes = {
                                navController.navigate("themes")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
