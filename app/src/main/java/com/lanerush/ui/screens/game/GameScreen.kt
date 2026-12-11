package com.lanerush.ui.screens.game

import android.app.Activity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lanerush.domain.model.Difficulty
import com.lanerush.domain.model.GameConstants
import com.lanerush.domain.model.GameState
import com.lanerush.domain.model.Levels
import com.lanerush.domain.model.UserSettings
import com.lanerush.engine.GameEngine
import com.lanerush.engine.SoundManager
import com.lanerush.ui.theme.LaneRushTheme
import kotlin.math.abs

// ═══════════════════════════════════════════════════════════════════════════
//  ENTRY
// ═══════════════════════════════════════════════════════════════════════════
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    settings: UserSettings = UserSettings(),
    soundManager: SoundManager,
    isAppInForeground: Boolean = true,
    onNavigateBack: () -> Unit
) {
    val gameState by viewModel.gameState.collectAsState()
    val context   = LocalContext.current

    // Cap the display refresh rate to the user's chosen targetFps
    LaunchedEffect(settings.targetFps) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val attrs = activity.window.attributes
        attrs.preferredRefreshRate = settings.targetFps.toFloat()
        activity.window.attributes = attrs
    }

    LaunchedEffect(Unit) {
        viewModel.startGame()
    }

    LaunchedEffect(settings.isSoundEnabled, settings.soundVolume) {
        soundManager.updateSettings(settings.isSoundEnabled, settings.soundVolume)
    }

    val dynamicFps = gameState.actualFps

    LaunchedEffect(Unit) {
        viewModel.soundEvents.collect { event ->
            when (event) {
                GameViewModel.SoundEvent.THROTTLE -> { /* intentionally silent */ }
                GameViewModel.SoundEvent.CRASH    -> soundManager.playCrash()
                GameViewModel.SoundEvent.VICTORY  -> soundManager.playVictory()
            }
        }
    }

    LaunchedEffect(isAppInForeground) {
        if (!isAppInForeground && !gameState.isPaused && !gameState.isGameOver) {
            viewModel.pauseGame()
        }
    }

    GameContent(
        gameState      = gameState,
        settings       = settings,
        dynamicFps     = dynamicFps,
        onThrottleOn   = { viewModel.throttleOn() },
        onThrottleOff  = { viewModel.throttleOff() },
        onSwipe        = { viewModel.onSwipe(it) },
        onTap          = { viewModel.onTap(it) },
        onTogglePause  = {
            soundManager.playClick()
            viewModel.togglePause()
        },
        onRestart      = {
            soundManager.playClick()
            viewModel.startGame()
        },
        onNextLevel    = {
            soundManager.playClick()
            viewModel.nextLevel()
        },
        onNavigateBack = {
            soundManager.playClick()
            onNavigateBack()
        }
    )
}

// ═══════════════════════════════════════════════════════════════════════════
//  GAME CONTENT
// ═══════════════════════════════════════════════════════════════════════════
@Composable
fun GameContent(
    gameState: GameState,
    settings: UserSettings,
    dynamicFps: Int,
    onThrottleOn: () -> Unit,
    onThrottleOff: () -> Unit,
    onSwipe: (GameEngine.SwipeDirection) -> Unit,
    onTap: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var dragStartX by remember { mutableFloatStateOf(0f) }
    val density    = LocalDensity.current
    val haptic     = LocalHapticFeedback.current

    val inf = rememberInfiniteTransition(label = "anim")
    val animTick by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "tick"
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )

    val animatedPlayerLane by animateFloatAsState(
        targetValue   = gameState.player.lane.toFloat(),
        animationSpec = tween(durationMillis = 120, easing = LinearOutSlowInEasing),
        label         = "playerLaneAnim"
    )
    val laneDiff        = gameState.player.lane.toFloat() - animatedPlayerLane
    val playerTiltAngle = laneDiff * 24f
    val speedFraction   = (gameState.currentSpeed / GameConstants.BASE_MAX_SPEED).coerceIn(0f, 1f)
    val maxDist         = Levels.get(gameState.level).maxDistance
    val raceProgress    = (gameState.distanceTravelled / maxDist).coerceIn(0f, 1f)
    val rootBgColor     = resolveScenePalette(settings.raceTimeOfDay, raceProgress).roadBottom

    LaunchedEffect(gameState.carIntegrity) {
        if (gameState.carIntegrity < GameConstants.INTEGRITY_FULL) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBgColor)
    ) {
        // Track, Cars, Barriers, Lighting & Aero Effects
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(gameState.isGameOver, gameState.isPaused, settings.swipeSensitivity) {
                    if (gameState.isGameOver || gameState.isPaused) return@pointerInput
                    val tapSlopPx = with(density) { 6.dp.toPx() }
                    val inv = 1f - settings.swipeSensitivity.coerceIn(0f, 1f)
                    val swipeThreshold = with(density) { (12f + inv * inv * 148f).dp.toPx() }
                    awaitPointerEventScope {
                        while (true) {
                            val down  = awaitPointerEvent()
                            val press = down.changes.firstOrNull() ?: continue
                            if (!press.pressed || press.isConsumed) continue
                            dragStartX = press.position.x
                            onThrottleOn()
                            var totalX = 0f
                            var totalY = 0f
                            var moved  = false
                            while (true) {
                                val move   = awaitPointerEvent()
                                val change = move.changes.firstOrNull() ?: break
                                if (change.isConsumed) break
                                if (!change.pressed) {
                                    onThrottleOff()
                                    if (!moved) {
                                        val lw   = size.width / GameConstants.LANES.toFloat()
                                        val lane = (dragStartX / lw).toInt().coerceIn(0, GameConstants.LANES - 1)
                                        onTap(lane)
                                    }
                                    break
                                }
                                val d = change.position - change.previousPosition
                                totalX += d.x
                                totalY = totalY * 0.8f + d.y
                                if (abs(totalX) > tapSlopPx || abs(totalY) > tapSlopPx) moved = true
                                if (abs(totalX) > swipeThreshold && abs(totalX) > abs(totalY) * 1.25f) {
                                    if (totalX > 0) onSwipe(GameEngine.SwipeDirection.RIGHT)
                                    else            onSwipe(GameEngine.SwipeDirection.LEFT)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    totalX = 0f
                                    totalY = 0f
                                }
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            drawRaceScene(
                state              = gameState,
                tick               = animTick,
                glowPulse          = glowPulse,
                speedFraction      = speedFraction,
                animatedPlayerLane = animatedPlayerLane,
                playerTiltAngle    = playerTiltAngle,
                settings           = settings
            )
        }

        // Dynamic High-Speed Peripheral Vignette
        if (speedFraction > 0.3f) {
            Canvas(Modifier.fillMaxSize()) {
                val vigAlpha = ((speedFraction - 0.3f) / 0.7f) * 0.48f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, GameColors.roadBase.copy(alpha = vigAlpha)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.9f
                    )
                )
            }
        }

        // Impact Damage Flash
        val impactAge = gameState.ticks - gameState.lastImpactTick
        if (impactAge in 0L..16L && !gameState.isGameOver) {
            val flashAlpha = ((16L - impactAge) / 16f) * 0.36f
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, GameColors.red.copy(alpha = flashAlpha)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.85f
                    )
                )
            }
        }

        // Top Telemetry Bar
        HUDOverlay(
            state         = gameState,
            settings      = settings,
            dynamicFps    = dynamicFps,
            onTogglePause = onTogglePause
        )

        // Right-Edge Live Position Ladder
        if (!gameState.isGameOver && !gameState.isStarting) {
            PositionLadder(
                rank = gameState.rank,
                totalRacers = (gameState.rivals.size + 1).coerceAtLeast(gameState.rank),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp, top = 80.dp)
            )
        }

        // Bottom Digital-Arc Speedometer & Throttle Cluster
        if (!gameState.isGameOver && !gameState.isPaused && !gameState.isStarting) {
            SpeedometerCluster(
                currentSpeed  = gameState.currentSpeed,
                speedFraction = speedFraction,
                throttleOn    = gameState.throttleOn,
                isDrafting    = gameState.isDrafting && settings.isSlipstreamEnabled,
                isDrsActive   = gameState.isDrsActive,
                unit          = settings.speedUnit,
                modifier      = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }

        if (gameState.isStarting) {
            StartLightsOverlay(gameState.startLights)
        }

        if (gameState.isPaused && !gameState.isGameOver) {
            PausedOverlay(
                onResume = onTogglePause,
                onNavigateBack = onNavigateBack
            )
        }

        if (gameState.isGameOver) {
            GameOverUI(
                gameState      = gameState,
                speedUnit      = settings.speedUnit,
                onRestart      = onRestart,
                onNextLevel    = onNextLevel,
                onNavigateBack = onNavigateBack
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  PREVIEW
// ═══════════════════════════════════════════════════════════════════════════
@Preview(showBackground = true)
@Composable
fun GamePreview() {
    LaneRushTheme {
        GameContent(
            gameState = GameState(
                distanceTravelled = 1200f,
                currentSpeed = 1.2f,
                rank = 3,
                level = 5,
                difficulty = Difficulty.HARD,
                throttleOn = true
            ),
            settings       = UserSettings(),
            dynamicFps     = 60,
            onThrottleOn   = {},
            onThrottleOff  = {},
            onSwipe        = {},
            onTap          = {},
            onTogglePause  = {},
            onRestart      = {},
            onNextLevel    = {},
            onNavigateBack = {}
        )
    }
}
