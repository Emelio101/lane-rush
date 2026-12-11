package com.lanerush.ui.screens.game

import android.annotation.SuppressLint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lanerush.domain.model.Difficulty
import com.lanerush.domain.model.GameConstants
import com.lanerush.domain.model.GameState
import com.lanerush.domain.model.Levels
import com.lanerush.domain.model.RaceResult
import com.lanerush.domain.model.SpeedUnit
import com.lanerush.domain.model.UserSettings
import com.lanerush.domain.model.damageSpeedMultiplier
import com.lanerush.domain.model.label
import com.lanerush.domain.model.toDisplaySpeed
import com.lanerush.ui.theme.LaneRushTheme

// ═══════════════════════════════════════════════════════════════════════════
//  TOP MOTORSPORT TELEMETRY HUD
// ═══════════════════════════════════════════════════════════════════════════
@Composable
fun HUDOverlay(
    state: GameState,
    settings: UserSettings,
    dynamicFps: Int,
    onTogglePause: () -> Unit
) {
    val maxDist = Levels.get(state.level).maxDistance
    val progress = (state.distanceTravelled / maxDist).coerceIn(0f, 1f)
    val diffColor = when (state.difficulty) {
        Difficulty.EASY   -> GameColors.green
        Difficulty.MEDIUM -> GameColors.yellow
        Difficulty.HARD   -> GameColors.red
    }
    val rankColor = when (state.rank) {
        1    -> GameColors.yellow
        2    -> Color(0xFFE0E6ED)
        3    -> Color(0xFFFF9E5E)
        else -> GameColors.laneGlow
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures { } },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left cluster: Position Badge + Live Gap Pills
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = GameColors.hudBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, rankColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "P${state.rank}",
                            color = rankColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                        Spacer(Modifier.width(3.dp))
                        val totalRacers = (state.rivals.size + 1).coerceAtLeast(state.rank)
                        Text(
                            text = "/$totalRacers",
                            color = GameColors.white.copy(alpha = 0.45f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                if (!state.isGameOver && !state.isPaused && !state.isStarting) {
                    state.gapAhead?.let { GapBadge(it, isAhead = true) }
                    state.gapBehind?.let { GapBadge(it, isAhead = false) }
                }
            }

            // Center cluster: Track Progress & Level/Difficulty Telemetry
            Surface(
                color = GameColors.hudBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GameColors.white.copy(alpha = 0.12f)),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "LVL ${state.level}",
                                color = GameColors.white,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(diffColor.copy(alpha = 0.18f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = state.difficulty.label.uppercase(),
                                    color = diffColor,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                        Text(
                            text = "${state.distanceTravelled.toInt()} / ${maxDist.toInt()}m",
                            color = GameColors.white.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Track Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(GameColors.white.copy(alpha = 0.1f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(GameColors.laneGlow, GameColors.green)
                                    ),
                                    RoundedCornerShape(3.dp)
                                )
                        )
                    }

                    // Chassis Integrity Bar (100% -> 65% -> 30% -> 0% DNF)
                    if (settings.isHealthEnabled) {
                        val integrity = state.carIntegrity.coerceIn(0, 100)
                        val integrityColor = when {
                            integrity >= GameConstants.INTEGRITY_FULL  -> GameColors.green
                            integrity >= GameConstants.INTEGRITY_LIGHT -> GameColors.yellow
                            integrity >= GameConstants.INTEGRITY_HEAVY -> Color(0xFFFF9100)
                            else                                       -> GameColors.red
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (integrity < 100) "HEALTH ${integrity}% (SPD ${(damageSpeedMultiplier(integrity) * 100).toInt()}%)" else "HEALTH 100%",
                                color = integrityColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(GameColors.white.copy(alpha = 0.1f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(integrity / 100f)
                                    .background(integrityColor, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }

            // Right cluster: Pause Button + Optional FPS
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = GameColors.hudBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GameColors.hudBorder.copy(alpha = 0.35f)),
                    modifier = Modifier.size(46.dp)
                ) {
                    IconButton(onClick = onTogglePause, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (state.isPaused) "Resume" else "Pause",
                            tint = GameColors.white,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (settings.showFps) {
                    Text(
                        text = "$dynamicFps FPS",
                        color = GameColors.green,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Slipstream / DRS Active Telemetry Pill
        if (state.isDrafting && settings.isSlipstreamEnabled) {
            Spacer(Modifier.height(10.dp))
            SlipstreamBanner(
                isDrsActive = state.isDrsActive,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        // Near-Miss / Boost Pad / Repair Kit Callout Pill
        val calloutAge = state.ticks - state.calloutTick
        val calloutText = state.calloutText
        if (calloutText != null && calloutAge in 0L..90L && !state.isGameOver && !state.isStarting) {
            val calloutColor = when {
                calloutText.startsWith("REPAIRED") -> GameColors.green
                calloutText.startsWith("NEAR")     -> GameColors.yellow
                else                               -> GameColors.laneGlow
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                color = GameColors.hudBg,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, calloutColor.copy(alpha = 0.7f)),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = calloutText,
                    color = calloutColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun GapBadge(gap: String, isAhead: Boolean) {
    val accent = if (isAhead) GameColors.red else GameColors.green
    Surface(
        color = GameColors.hudBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isAhead) "▲" else "▼",
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = gap,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun SlipstreamBanner(
    isDrsActive: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "slipstream")
    val pulse by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "slipPulse"
    )
    val accent = if (isDrsActive) GameColors.green else GameColors.laneGlow
    Surface(
        color = accent.copy(alpha = 0.16f * pulse),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f * pulse)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Bolt, null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isDrsActive) "DRS ACTIVE • SLIPSTREAM" else "SLIPSTREAM READY",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  BOTTOM DIGITAL-ARC SPEEDOMETER & THROTTLE CLUSTER
// ═══════════════════════════════════════════════════════════════════════════
@Composable
internal fun SpeedometerCluster(
    currentSpeed: Float,
    speedFraction: Float,
    throttleOn: Boolean,
    isDrafting: Boolean,
    isDrsActive: Boolean = false,
    unit: SpeedUnit,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    val displaySpeed = currentSpeed.toDisplaySpeed(unit)
    val animatedFill by animateFloatAsState(
        targetValue = speedFraction.coerceIn(0f, 1f),
        animationSpec = tween(75),
        label = "rpmFill"
    )
    val throttleColor by animateColorAsState(
        targetValue = when {
            isDrsActive              -> GameColors.laneGlow
            isDrafting && throttleOn -> GameColors.laneGlow
            throttleOn               -> GameColors.throttleOn
            else                     -> GameColors.throttleOff
        },
        animationSpec = tween(120),
        label = "throttleCol"
    )

    Surface(
        color = GameColors.hudBg,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, throttleColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(196.dp)
                .height(82.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            // Segmented RPM / Boost Arc across top
            Canvas(modifier = Modifier.fillMaxSize()) {
                val segments = 18
                val startAngle = 195f
                val totalSweep = 150f
                val gapDeg = 2.5f
                val segSweep = (totalSweep - gapDeg * (segments - 1)) / segments
                val arcSize = Size(size.width * 0.92f, size.height * 1.45f)
                val topLeft = Offset((size.width - arcSize.width) / 2f, 2.dp.toPx())
                val activeSegments = (animatedFill * segments).toInt()

                for (i in 0 until segments) {
                    val segAngle = startAngle + i * (segSweep + gapDeg)
                    val ratio = i / (segments - 1f)
                    val activeCol = when {
                        ratio > 0.80f -> GameColors.red
                        ratio > 0.55f -> GameColors.yellow
                        else          -> GameColors.laneGlow
                    }
                    val isActive = i < activeSegments
                    drawArc(
                        color = if (isActive) activeCol else Color.White.copy(alpha = 0.12f),
                        startAngle = segAngle,
                        sweepAngle = segSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
            }

            // Digital Speed Readout + Throttle Status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$displaySpeed",
                        color = GameColors.white,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = unit.label(),
                        color = GameColors.white.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Text(
                    text = when {
                        isDrsActive              -> "⚡ DRS ACTIVE"
                        isDrafting && throttleOn -> "⚡ DRAFTING"
                        throttleOn               -> "▲ THROTTLE"
                        else                     -> "▼ COAST / BRAKE"
                    },
                    color = throttleColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  RIGHT-EDGE LIVE POSITION LADDER
// ═══════════════════════════════════════════════════════════════════════════
@Composable
internal fun PositionLadder(
    rank: Int,
    totalRacers: Int = 6,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    val count = totalRacers.coerceAtLeast(rank).coerceAtLeast(1)
    Surface(
        color = GameColors.hudBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GameColors.white.copy(alpha = 0.1f)),
        modifier = modifier.pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (pos in 1..count) {
                val isCurrent = pos == rank
                val isAhead = pos < rank
                val col = when {
                    isCurrent -> GameColors.yellow
                    isAhead   -> GameColors.red.copy(alpha = 0.78f)
                    else      -> GameColors.green.copy(alpha = 0.68f)
                }
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 20.dp else 14.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) col.copy(alpha = 0.22f) else Color.Transparent)
                        .drawBehind {
                            if (isCurrent) {
                                drawCircle(col, style = Stroke(1.5f.dp.toPx()))
                            } else {
                                drawCircle(col, radius = size.minDimension * 0.28f)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isCurrent) {
                        Text(
                            text = "$pos",
                            color = col,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  F1 STARTING GANTRY OVERLAY
// ═══════════════════════════════════════════════════════════════════════════
@Composable
internal fun StartLightsOverlay(lights: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "RACE START",
                color = GameColors.white.copy(alpha = 0.75f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(14.dp))

            // Carbon Gantry Housing
            Surface(
                color = Color(0xFF0A0D14),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { i ->
                        val isOn = i < lights
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isOn) Color(0xFFFF1744) else Color(0xFF1F070B))
                                .drawBehind {
                                    if (isOn) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(Color(0xFFFF8A80), Color(0xFFFF1744), Color.Transparent)
                                            ),
                                            radius = size.minDimension * 0.95f
                                        )
                                    }
                                    drawCircle(
                                        color = Color.White.copy(alpha = if (isOn) 0.45f else 0.12f),
                                        style = Stroke(2.dp.toPx())
                                    )
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = if (lights == 5) "HOLD THROTTLE — GET READY" else "STANDBY...",
                color = if (lights == 5) Color(0xFFFF5252) else GameColors.white.copy(alpha = 0.6f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  PAUSED OVERLAY
// ═══════════════════════════════════════════════════════════════════════════
@Composable
internal fun PausedOverlay(
    onResume: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "ring")
    val ringScale by inf.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rs"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC04060B))
            .pointerInput(Unit) { detectTapGestures { onResume() } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size((96 * ringScale).dp)
                    .drawBehind {
                        drawCircle(GameColors.laneGlow.copy(alpha = 0.14f))
                        drawCircle(GameColors.laneGlow, style = Stroke(2.dp.toPx()))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, "Resume", tint = GameColors.white, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "PAUSED",
                color = GameColors.white,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 8.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap anywhere to resume",
                color = GameColors.white.copy(alpha = 0.48f),
                fontSize = 13.sp,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(28.dp))
            OutlinedButton(
                onClick = onNavigateBack,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GameColors.white.copy(alpha = 0.22f)),
                modifier = Modifier
                    .width(200.dp)
                    .height(46.dp)
            ) {
                Text(
                    text = "QUIT TO MENU",
                    color = GameColors.white.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  POST-RACE TELEMETRY & PODIUM OVERLAY
// ═══════════════════════════════════════════════════════════════════════════
@Composable
fun GameOverUI(
    gameState: GameState,
    speedUnit: SpeedUnit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val result = when {
        gameState.raceResult != RaceResult.NONE -> gameState.raceResult
        gameState.isVictory                   -> RaceResult.P1_VICTORY
        else                                  -> RaceResult.DNF_CHASSIS
    }
    val isP1         = result == RaceResult.P1_VICTORY
    val isPodium     = result == RaceResult.P1_VICTORY || result == RaceResult.PODIUM
    val hasNextLevel = isP1 && gameState.level < Levels.all.size
    val accent = when (result) {
        RaceResult.P1_VICTORY              -> GameColors.green
        RaceResult.PODIUM                  -> if (gameState.rank == 2) Color(0xFFE0E6ED) else Color(0xFFFF9E5E)
        RaceResult.FINISHED_OUTSIDE_PODIUM -> GameColors.yellow
        RaceResult.DNF_HIGH_SPEED,
        RaceResult.DNF_CHASSIS,
        RaceResult.NONE                    -> GameColors.red
    }
    val titleText = when (result) {
        RaceResult.P1_VICTORY              -> "VICTORY! P1"
        RaceResult.PODIUM                  -> "PODIUM! P${gameState.rank}"
        RaceResult.FINISHED_OUTSIDE_PODIUM -> "FINISHED P${gameState.rank}"
        RaceResult.DNF_HIGH_SPEED          -> "DNF — CRASHED!"
        RaceResult.DNF_CHASSIS,
        RaceResult.NONE                    -> "DNF — WRECKED!"
    }
    val subtitleText = when (result) {
        RaceResult.P1_VICTORY ->
            if (hasNextLevel) "P1 Victory — Level ${gameState.level + 1} unlocked!"
            else "Checkered flag — Grand Champion!"
        RaceResult.PODIUM ->
            if (gameState.level < Levels.all.size) "Podium finish — finish P1 to unlock Level ${gameState.level + 1}"
            else "Podium finish — finish P1 to claim the crown"
        RaceResult.FINISHED_OUTSIDE_PODIUM ->
            if (gameState.level < Levels.all.size) "Outside the podium — finish P1 to unlock Level ${gameState.level + 1}"
            else "Outside the podium — push harder!"
        RaceResult.DNF_HIGH_SPEED -> {
            val dnfThreshold = (GameConstants.HIGH_SPEED_DNF_KMH / GameConstants.KMH_SCALE).toDisplaySpeed(speedUnit)
            "High-speed impact (≥ $dnfThreshold ${speedUnit.label().lowercase()}) — instant DNF"
        }
        RaceResult.DNF_CHASSIS,
        RaceResult.NONE ->
            "Health 0% — back to the pits"
    }
    val diffCol = when (gameState.difficulty) {
        Difficulty.EASY   -> GameColors.green
        Difficulty.MEDIUM -> GameColors.yellow
        Difficulty.HARD   -> GameColors.red
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GameColors.overlayDark),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width / 2f, size.height / 2f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E1424), Color(0xFF080B14))))
                .drawBehind {
                    drawRoundRect(
                        color = accent.copy(alpha = 0.55f),
                        cornerRadius = CornerRadius(28.dp.toPx()),
                        style = Stroke(1.5f.dp.toPx())
                    )
                }
                .padding(24.dp)
        ) {
            if (isPodium) {
                PodiumSteps(playerRank = gameState.rank)
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (result == RaceResult.FINISHED_OUTSIDE_PODIUM) Icons.Default.Flag else Icons.Default.Warning,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = titleText,
                color = accent,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LEVEL ${gameState.level}",
                    color = GameColors.white.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(diffCol.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = gameState.difficulty.label.uppercase(),
                        color = diffCol,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitleText,
                color = GameColors.white.copy(alpha = 0.55f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            // 2x2 Telemetry Stat Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryStatTile(
                    icon = Icons.Default.Route,
                    label = "DISTANCE",
                    value = "${gameState.distanceTravelled.toInt()} m",
                    accent = GameColors.yellow,
                    modifier = Modifier.weight(1f)
                )
                TelemetryStatTile(
                    icon = Icons.Default.Speed,
                    label = "TOP SPEED",
                    value = "${gameState.peakSpeed.toDisplaySpeed(speedUnit)} ${speedUnit.label()}",
                    accent = GameColors.blue,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryStatTile(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = "AVG SPEED",
                    value = "${gameState.avgSpeed.toDisplaySpeed(speedUnit)} ${speedUnit.label()}",
                    accent = GameColors.laneGlow,
                    modifier = Modifier.weight(1f)
                )
                TelemetryStatTile(
                    icon = Icons.Default.Flag,
                    label = "FINISH RANK",
                    value = "P${gameState.rank} / ${(gameState.rivals.size + 1).coerceAtLeast(gameState.rank)}",
                    accent = GameColors.green,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(26.dp))

            if (hasNextLevel) {
                Button(
                    onClick = onNextLevel,
                    colors = ButtonDefaults.buttonColors(containerColor = GameColors.laneGlow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "NEXT LEVEL",
                        color = Color.Black,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 2.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GameColors.white.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "RETRY",
                        color = GameColors.white.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }
            } else {
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "RETRY",
                        color = Color.Black,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 2.sp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onNavigateBack,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GameColors.white.copy(alpha = 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "MAIN MENU",
                    color = GameColors.white.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
}

@Composable
private fun PodiumSteps(playerRank: Int) {
    val steps = listOf(
        Triple(2, 42.dp, Color(0xFFE0E6ED)),
        Triple(1, 58.dp, GameColors.yellow),
        Triple(3, 32.dp, Color(0xFFFF9E5E))
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.padding(top = 4.dp)
    ) {
        steps.forEach { (rank, height, col) ->
            val isPlayer = rank == playerRank
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isPlayer) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = col,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(height)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(if (isPlayer) col.copy(alpha = 0.28f) else GameColors.white.copy(alpha = 0.06f))
                        .drawBehind {
                            drawRoundRect(
                                color = if (isPlayer) col else GameColors.white.copy(alpha = 0.14f),
                                cornerRadius = CornerRadius(8.dp.toPx()),
                                style = Stroke(if (isPlayer) 1.5f.dp.toPx() else 1.dp.toPx())
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPlayer) "YOU\nP$rank" else "P$rank",
                        color = if (isPlayer) col else GameColors.white.copy(alpha = 0.45f),
                        fontSize = if (isPlayer) 10.sp else 11.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GameColors.white.copy(alpha = 0.05f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = label,
                    color = GameColors.white.copy(alpha = 0.5f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
            Text(
                text = value,
                color = GameColors.white,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  PREVIEWS
// ═══════════════════════════════════════════════════════════════════════════
@Preview(showBackground = true, backgroundColor = 0xFF060911)
@Composable
fun HUDOverlayPreview() {
    LaneRushTheme {
        HUDOverlay(
            state = GameState(
                distanceTravelled = 1350f,
                currentSpeed = 1.45f,
                rank = 2,
                level = 4,
                difficulty = Difficulty.MEDIUM,
                isDrafting = true,
                gapAhead = "+0.412",
                gapBehind = "-1.105"
            ),
            settings = UserSettings(showFps = true),
            dynamicFps = 60,
            onTogglePause = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060911)
@Composable
fun SpeedometerClusterPreview() {
    LaneRushTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            SpeedometerCluster(
                currentSpeed = 1.65f,
                speedFraction = 0.82f,
                throttleOn = true,
                isDrafting = true,
                unit = SpeedUnit.KMH
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060911)
@Composable
fun PositionLadderPreview() {
    LaneRushTheme {
        Box(modifier = Modifier.padding(12.dp)) {
            PositionLadder(rank = 3)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060911)
@Composable
fun StartLightsOverlayPreview() {
    LaneRushTheme {
        StartLightsOverlay(lights = 5)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060911)
@Composable
fun PausedOverlayPreview() {
    LaneRushTheme {
        PausedOverlay(onResume = {}, onNavigateBack = {})
    }
}

@Preview(showBackground = true)
@Composable
fun GameOverVictoryPreview() {
    LaneRushTheme {
        GameOverUI(
            gameState = GameState(
                distanceTravelled = 2500f,
                peakSpeed = 1.98f,
                avgSpeed = 1.52f,
                rank = 1,
                level = 4,
                difficulty = Difficulty.MEDIUM,
                isGameOver = true,
                isVictory = true,
                raceResult = RaceResult.P1_VICTORY
            ),
            speedUnit = SpeedUnit.KMH,
            onRestart = {},
            onNextLevel = {},
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GameOverPodiumPreview() {
    LaneRushTheme {
        GameOverUI(
            gameState = GameState(
                distanceTravelled = 2500f,
                peakSpeed = 1.85f,
                avgSpeed = 1.44f,
                rank = 2,
                level = 4,
                difficulty = Difficulty.MEDIUM,
                isGameOver = true,
                isVictory = false,
                raceResult = RaceResult.PODIUM
            ),
            speedUnit = SpeedUnit.KMH,
            onRestart = {},
            onNextLevel = {},
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GameOverCrashPreview() {
    LaneRushTheme {
        GameOverUI(
            gameState = GameState(
                distanceTravelled = 1120f,
                peakSpeed = 2.15f,
                avgSpeed = 1.40f,
                rank = 4,
                level = 6,
                difficulty = Difficulty.HARD,
                isGameOver = true,
                isVictory = false,
                carIntegrity = 0,
                raceResult = RaceResult.DNF_HIGH_SPEED
            ),
            speedUnit = SpeedUnit.MPH,
            onRestart = {},
            onNextLevel = {},
            onNavigateBack = {}
        )
    }
}
