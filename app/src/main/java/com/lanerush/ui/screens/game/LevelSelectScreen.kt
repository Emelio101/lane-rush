package com.lanerush.ui.screens.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lanerush.domain.model.CarColor
import com.lanerush.domain.model.Difficulty
import com.lanerush.domain.model.GameConstants
import com.lanerush.domain.model.Levels
import com.lanerush.domain.model.RaceTimeOfDay
import com.lanerush.domain.model.SpeedUnit
import com.lanerush.domain.model.UserSettings
import com.lanerush.ui.theme.LaneRushTheme
import com.lanerush.ui.theme.RacingCyan
import com.lanerush.ui.theme.RacingGold
import com.lanerush.ui.theme.RacingGreen
import com.lanerush.ui.theme.RacingOrange
import com.lanerush.ui.theme.RacingRed

private fun Difficulty.accentColor(): Color = when (this) {
    Difficulty.EASY   -> RacingGreen
    Difficulty.MEDIUM -> RacingGold
    Difficulty.HARD   -> RacingRed
}

private fun Difficulty.icon(): ImageVector = when (this) {
    Difficulty.EASY   -> Icons.Default.Speed
    Difficulty.MEDIUM -> Icons.Default.Bolt
    Difficulty.HARD   -> Icons.Default.Warning
}

private fun Difficulty.description(): String = when (this) {
    Difficulty.EASY   -> "Relaxed traffic, gentle pace"
    Difficulty.MEDIUM -> "Balanced grid & rivals"
    Difficulty.HARD   -> "Dense hazards, fierce rivals"
}

private fun CarColor.swatchColor(): Color = when (this) {
    CarColor.CYAN    -> RacingCyan
    CarColor.CRIMSON -> RacingRed
    CarColor.GOLD    -> RacingGold
    CarColor.EMERALD -> RacingGreen
    CarColor.VIOLET  -> Color(0xFFAA00FF)
    CarColor.ORANGE  -> RacingOrange
    CarColor.ARCTIC  -> Color(0xFFEAF2FF)
}

private fun RaceTimeOfDay.accentColor(): Color = when (this) {
    RaceTimeOfDay.DAY     -> Color(0xFF38BDF8)
    RaceTimeOfDay.SUNSET  -> RacingOrange
    RaceTimeOfDay.NIGHT   -> RacingCyan
    RaceTimeOfDay.DYNAMIC -> Color(0xFFAA00FF)
}

private fun RaceTimeOfDay.icon(): ImageVector = when (this) {
    RaceTimeOfDay.DAY     -> Icons.Default.WbSunny
    RaceTimeOfDay.SUNSET  -> Icons.Default.WbTwilight
    RaceTimeOfDay.NIGHT   -> Icons.Default.NightsStay
    RaceTimeOfDay.DYNAMIC -> Icons.Default.Autorenew
}

@Composable
fun LevelSelectScreen(
    viewModel: GameViewModel,
    settings: UserSettings = UserSettings(),
    onStartGame: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val selectedLevel      by viewModel.selectedLevel.collectAsState()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsState()

    LevelSelectContent(
        selectedLevel      = selectedLevel,
        selectedDifficulty = selectedDifficulty,
        maxUnlockedLevel   = settings.maxUnlockedLevel,
        selectedCarColor   = settings.carColor,
        selectedTimeOfDay  = settings.raceTimeOfDay,
        onLevelSelect      = { viewModel.setLevel(it) },
        onDifficultySelect = { viewModel.setDifficulty(it) },
        onCarColorSelect   = { viewModel.updateCarColor(it) },
        onTimeOfDaySelect  = { viewModel.updateRaceTimeOfDay(it) },
        onStartGame        = {
            viewModel.startGame()  // reads targetFps + slipstreamEnabled from settings internally
            onStartGame()          // then navigate
        },
        onNavigateBack     = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelSelectContent(
    selectedLevel: Int,
    selectedDifficulty: Difficulty,
    maxUnlockedLevel: Int,
    selectedCarColor: CarColor = CarColor.CYAN,
    selectedTimeOfDay: RaceTimeOfDay = RaceTimeOfDay.DAY,
    onLevelSelect: (Int) -> Unit,
    onDifficultySelect: (Difficulty) -> Unit,
    onCarColorSelect: (CarColor) -> Unit = {},
    onTimeOfDaySelect: (RaceTimeOfDay) -> Unit = {},
    onStartGame: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "RACE SETUP",
                            fontWeight    = FontWeight.Black,
                            fontStyle     = FontStyle.Italic,
                            fontSize      = 18.sp,
                            letterSpacing = 3.sp,
                            color         = colorScheme.onBackground
                        )
                        Text(
                            "Configure grid & track",
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorScheme.surfaceVariant)
                                .drawBehind {
                                    drawRoundRect(
                                        RacingCyan.copy(alpha = 0.25f),
                                        cornerRadius = CornerRadius(10.dp.toPx()),
                                        style = Stroke(1.dp.toPx())
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack, "Back",
                                tint = colorScheme.onSurface, modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor             = colorScheme.background,
                    titleContentColor          = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colorScheme.background, colorScheme.surfaceVariant)))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // ── DIFFICULTY ────────────────────────────────────────────────
            SectionHeader("DIFFICULTY CLASS")
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Difficulty.entries.forEach { diff ->
                    val selected = diff == selectedDifficulty
                    DifficultyCard(
                        icon       = diff.icon(),
                        label      = diff.label.uppercase(),
                        desc       = diff.description(),
                        accent     = diff.accentColor(),
                        selected   = selected,
                        modifier   = Modifier.weight(1f),
                        onClick    = { onDifficultySelect(diff) }
                    )
                }
            }

            // ── VEHICLE LIVERY ────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("VEHICLE LIVERY")
                Text(
                    text = selectedCarColor.label.uppercase(),
                    color = selectedCarColor.swatchColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.sp
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CarColor.entries.forEach { carColor ->
                    val swatch = carColor.swatchColor()
                    val isSelected = carColor == selectedCarColor
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(swatch.copy(alpha = if (isSelected) 0.25f else 0.10f))
                            .drawBehind {
                                drawCircle(
                                    color = if (isSelected) swatch else colorScheme.onSurface.copy(alpha = 0.14f),
                                    style = Stroke(if (isSelected) 2.dp.toPx() else 1.dp.toPx())
                                )
                            }
                            .clickable { onCarColorSelect(carColor) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                    }
                }
            }

            // ── TIME OF DAY ───────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("TIME OF DAY")
                Text(
                    text = if (selectedTimeOfDay == RaceTimeOfDay.DYNAMIC) "DAY → NIGHT" else selectedTimeOfDay.label.uppercase(),
                    color = selectedTimeOfDay.accentColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.sp
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RaceTimeOfDay.entries.forEach { timeOfDay ->
                    TimeOfDayCard(
                        icon = timeOfDay.icon(),
                        label = timeOfDay.label.uppercase(),
                        accent = timeOfDay.accentColor(),
                        selected = timeOfDay == selectedTimeOfDay,
                        modifier = Modifier.weight(1f),
                        onClick = { onTimeOfDaySelect(timeOfDay) }
                    )
                }
            }

            // ── LEVEL ─────────────────────────────────────────────────────
            SectionHeader("TRACK SELECTION  •  P1 TO UNLOCK NEXT")
            val levels = Levels.all
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                levels.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { lvl ->
                            val isLocked = lvl.level > maxUnlockedLevel
                            LevelCard(
                                level       = lvl.level,
                                trackName   = lvl.description,
                                distance    = "${lvl.maxDistance.toInt()}m",
                                selected    = lvl.level == selectedLevel,
                                isLocked    = isLocked,
                                modifier    = Modifier.weight(1f),
                                onClick     = { if (!isLocked) onLevelSelect(lvl.level) }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // ── START ─────────────────────────────────────────────────────
            Button(
                onClick = onStartGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .drawBehind {
                        drawRoundRect(
                            RacingCyan.copy(alpha = 0.3f),
                            cornerRadius = CornerRadius(16.dp.toPx()),
                            style = Stroke(6.dp.toPx())
                        )
                    },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RacingCyan)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "START RACE",
                    color         = Color.Black,
                    fontWeight    = FontWeight.Black,
                    fontStyle     = FontStyle.Italic,
                    fontSize      = 16.sp,
                    letterSpacing = 2.sp
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    val colorScheme = MaterialTheme.colorScheme
    Text(
        text,
        color         = colorScheme.onSurfaceVariant,
        fontSize      = 11.sp,
        fontWeight    = FontWeight.ExtraBold,
        letterSpacing = 1.5.sp,
        modifier      = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun DifficultyCard(
    icon: ImageVector,
    label: String,
    desc: String,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        if (selected) accent.copy(alpha = 0.14f) else colorScheme.surface,
        tween(250), label = "bg"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .drawBehind {
                drawRoundRect(
                    if (selected) accent else colorScheme.onSurface.copy(alpha = 0.08f),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(if (selected) 1.5.dp.toPx() else 1.dp.toPx())
                )
            },
        color = bgColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                color = if (selected) accent else colorScheme.onSurface,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                desc,
                color = if (selected) colorScheme.onSurface.copy(alpha = 0.78f) else colorScheme.onSurfaceVariant,
                fontSize = 8.sp,
                lineHeight = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LevelCard(
    level: Int,
    trackName: String,
    distance: String,
    selected: Boolean,
    isLocked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = if (isLocked) colorScheme.onSurfaceVariant.copy(alpha = 0.45f) else levelAccent(level)
    val bgColor by animateColorAsState(
        if (selected) accent.copy(alpha = 0.14f) else colorScheme.surface,
        tween(200), label = "bg"
    )

    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isLocked) colorScheme.surface.copy(alpha = 0.45f) else bgColor)
            .drawBehind {
                drawRoundRect(
                    if (selected) accent else colorScheme.onSurface.copy(alpha = 0.08f),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(if (selected) 1.5.dp.toPx() else 1.dp.toPx())
                )
            }
            .clickable(enabled = !isLocked) { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            isLocked -> colorScheme.onSurface.copy(alpha = 0.08f)
                            selected -> accent
                            else     -> accent.copy(alpha = 0.16f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isLocked) {
                    Icon(Icons.Default.Lock, null, tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(13.dp))
                } else {
                    Text(
                        level.toString(),
                        color      = if (selected) Color.Black else accent,
                        fontSize   = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle  = FontStyle.Italic
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "LVL $level",
                    color      = if (isLocked) colorScheme.onSurfaceVariant.copy(alpha = 0.55f) else colorScheme.onSurface,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle  = FontStyle.Italic,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = if (isLocked) "Locked" else trackName,
                    color = colorScheme.onSurfaceVariant.copy(alpha = if (isLocked) 0.5f else 0.8f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!isLocked) {
            Text(
                distance,
                color      = if (selected) accent else colorScheme.onSurfaceVariant,
                fontSize   = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TimeOfDayCard(
    icon: ImageVector,
    label: String,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        if (selected) accent.copy(alpha = 0.14f) else colorScheme.surface,
        tween(220), label = "todBg"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                drawRoundRect(
                    if (selected) accent else colorScheme.onSurface.copy(alpha = 0.08f),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(if (selected) 1.5.dp.toPx() else 1.dp.toPx())
                )
            },
        color = bgColor,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                color = if (selected) accent else colorScheme.onSurface,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Returns a color that grades from green (level 1) through yellow to red (level 10). */
private fun levelAccent(level: Int): Color = when {
    level <= 2  -> RacingGreen
    level <= 4  -> Color(0xFF69F0AE)
    level <= 6  -> RacingGold
    level <= 8  -> RacingOrange
    else        -> RacingRed
}

// ═══════════════════════════════════════════════════════════════════════════
//  PREVIEW
// ═══════════════════════════════════════════════════════════════════════════
@Preview(showBackground = true)
@Composable
fun LevelSelectPreview() {
    LaneRushTheme {
        LevelSelectContent(
            selectedLevel      = 3,
            selectedDifficulty = Difficulty.MEDIUM,
            maxUnlockedLevel   = 4,
            onLevelSelect      = {},
            onDifficultySelect = {},
            onStartGame        = {},
            onNavigateBack     = {}
        )
    }
}