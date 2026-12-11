package com.lanerush.ui.screens.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.lanerush.domain.model.CarColor
import com.lanerush.domain.model.EntityType
import com.lanerush.domain.model.GameConstants
import com.lanerush.domain.model.GameEntity
import com.lanerush.domain.model.GameState
import com.lanerush.domain.model.Levels
import com.lanerush.domain.model.RaceTimeOfDay
import com.lanerush.domain.model.UserSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal object GameColors {
    val roadBase      = Color(0xFF060911)
    val roadSurface   = Color(0xFF0D121E)
    val roadAsphalt   = Color(0xFF121827)
    val tireGroove    = Color(0xFF070A12)
    val laneGlow      = Color(0xFF00D4FF)
    val laneMark      = Color(0xFFFFFFFF)
    val carbonDark    = Color(0xFF141822)
    val carbonLight   = Color(0xFF232A3B)

    val playerBody    = Color(0xFF00E5FF)
    val playerAccent  = Color(0xFF006B8F)
    val playerSpec    = Color(0xFFB8F8FF)
    val playerLight   = Color(0xFFE6FCFF)
    val playerGlow    = Color(0x6600E5FF)

    val obstacleBody  = Color(0xFF1B202C)
    val obstacleAmber = Color(0xFFFF9100)
    val obstacleGlow  = Color(0x66FF9100)

    val hudBg         = Color(0xCC080C16)
    val hudSurface    = Color(0xE60D1322)
    val hudBorder     = Color(0xFF00D4FF)
    val green         = Color(0xFF00E676)
    val yellow        = Color(0xFFFFD600)
    val blue          = Color(0xFF40C4FF)
    val red           = Color(0xFFFF2D55)
    val white         = Color.White
    val overlayDark   = Color(0xEE04060B)

    val kerbRed       = Color(0xFFD91E36)
    val kerbWhite     = Color(0xFFE4E8F0)
    val throttleOn    = Color(0xFF00E676)
    val throttleOff   = Color(0xFFFF2D55)
}

internal data class ScenePalette(
    val skyTop: Color,
    val skyBottom: Color,
    val horizonGlowColor: Color,
    val horizonGlowAlpha: Float,
    val roadTop: Color,
    val roadMid: Color,
    val roadBottom: Color,
    val tireGrooveColor: Color,
    val tireGrooveAlpha: Float,
    val seamAlpha: Float,
    val laneMarkAlpha: Float,
    val railCoreColor: Color,
    val railCoreAlpha: Float,
    val railGlowAlpha: Float,
    val speedLineColor: Color,
    val headlightBeamAlpha: Float,
    val underglowAlpha: Float,
    val carShadowAlpha: Float,
    val barrierGlowAlpha: Float
)

internal object ScenePalettes {
    val Day = ScenePalette(
        skyTop             = Color(0xFF2E86DE),
        skyBottom          = Color(0xFF8FD3F4),
        horizonGlowColor   = Color(0xFFFFF3B0),
        horizonGlowAlpha   = 0.28f,
        roadTop            = Color(0xFF3B4252),
        roadMid            = Color(0xFF434C5E),
        roadBottom         = Color(0xFF4C566A),
        tireGrooveColor    = Color(0xFF2A303C),
        tireGrooveAlpha    = 0.38f,
        seamAlpha          = 0.06f,
        laneMarkAlpha      = 0.68f,
        railCoreColor      = Color(0xFFE2E8F0),
        railCoreAlpha      = 0.85f,
        railGlowAlpha      = 0.00f,
        speedLineColor     = Color(0xFFE0F7FA),
        headlightBeamAlpha = 0.00f,
        underglowAlpha     = 0.10f,
        carShadowAlpha     = 0.42f,
        barrierGlowAlpha   = 0.18f
    )

    val Sunset = ScenePalette(
        skyTop             = Color(0xFF2B194D),
        skyBottom          = Color(0xFFFF6E40),
        horizonGlowColor   = Color(0xFFFFAB40),
        horizonGlowAlpha   = 0.34f,
        roadTop            = Color(0xFF262335),
        roadMid            = Color(0xFF2E2A40),
        roadBottom         = Color(0xFF38324C),
        tireGrooveColor    = Color(0xFF1B1826),
        tireGrooveAlpha    = 0.45f,
        seamAlpha          = 0.045f,
        laneMarkAlpha      = 0.48f,
        railCoreColor      = Color(0xFFFFB74D),
        railCoreAlpha      = 0.80f,
        railGlowAlpha      = 0.07f,
        speedLineColor     = Color(0xFFFFCC80),
        headlightBeamAlpha = 0.08f,
        underglowAlpha     = 0.35f,
        carShadowAlpha     = 0.52f,
        barrierGlowAlpha   = 0.38f
    )

    val Night = ScenePalette(
        skyTop             = Color(0xFF03060E),
        skyBottom          = Color(0xFF070C18),
        horizonGlowColor   = GameColors.laneGlow,
        horizonGlowAlpha   = 0.09f,
        roadTop            = Color(0xFF0B0F19),
        roadMid            = GameColors.roadSurface,
        roadBottom         = GameColors.roadAsphalt,
        tireGrooveColor    = GameColors.tireGroove,
        tireGrooveAlpha    = 0.55f,
        seamAlpha          = 0.035f,
        laneMarkAlpha      = 0.28f,
        railCoreColor      = GameColors.laneGlow,
        railCoreAlpha      = 0.80f,
        railGlowAlpha      = 0.14f,
        speedLineColor     = GameColors.laneGlow,
        headlightBeamAlpha = 0.16f,
        underglowAlpha     = 0.65f,
        carShadowAlpha     = 0.62f,
        barrierGlowAlpha   = 0.55f
    )
}

internal fun resolveScenePalette(timeOfDay: RaceTimeOfDay, progress: Float): ScenePalette {
    val p = progress.coerceIn(0f, 1f)
    return when (timeOfDay) {
        RaceTimeOfDay.DAY     -> ScenePalettes.Day
        RaceTimeOfDay.SUNSET  -> ScenePalettes.Sunset
        RaceTimeOfDay.NIGHT   -> ScenePalettes.Night
        RaceTimeOfDay.DYNAMIC -> when {
            p <= 0.15f -> ScenePalettes.Day
            p <= 0.50f -> lerpScenePalette(ScenePalettes.Day, ScenePalettes.Sunset, (p - 0.15f) / 0.35f)
            p <= 0.85f -> lerpScenePalette(ScenePalettes.Sunset, ScenePalettes.Night, (p - 0.50f) / 0.35f)
            else       -> ScenePalettes.Night
        }
    }
}

private fun lerpScenePalette(a: ScenePalette, b: ScenePalette, t: Float): ScenePalette {
    val f = t.coerceIn(0f, 1f)
    return ScenePalette(
        skyTop             = lerpColor(a.skyTop, b.skyTop, f),
        skyBottom          = lerpColor(a.skyBottom, b.skyBottom, f),
        horizonGlowColor   = lerpColor(a.horizonGlowColor, b.horizonGlowColor, f),
        horizonGlowAlpha   = lerp(a.horizonGlowAlpha, b.horizonGlowAlpha, f),
        roadTop            = lerpColor(a.roadTop, b.roadTop, f),
        roadMid            = lerpColor(a.roadMid, b.roadMid, f),
        roadBottom         = lerpColor(a.roadBottom, b.roadBottom, f),
        tireGrooveColor    = lerpColor(a.tireGrooveColor, b.tireGrooveColor, f),
        tireGrooveAlpha    = lerp(a.tireGrooveAlpha, b.tireGrooveAlpha, f),
        seamAlpha          = lerp(a.seamAlpha, b.seamAlpha, f),
        laneMarkAlpha      = lerp(a.laneMarkAlpha, b.laneMarkAlpha, f),
        railCoreColor      = lerpColor(a.railCoreColor, b.railCoreColor, f),
        railCoreAlpha      = lerp(a.railCoreAlpha, b.railCoreAlpha, f),
        railGlowAlpha      = lerp(a.railGlowAlpha, b.railGlowAlpha, f),
        speedLineColor     = lerpColor(a.speedLineColor, b.speedLineColor, f),
        headlightBeamAlpha = lerp(a.headlightBeamAlpha, b.headlightBeamAlpha, f),
        underglowAlpha     = lerp(a.underglowAlpha, b.underglowAlpha, f),
        carShadowAlpha     = lerp(a.carShadowAlpha, b.carShadowAlpha, f),
        barrierGlowAlpha   = lerp(a.barrierGlowAlpha, b.barrierGlowAlpha, f)
    )
}

private data class CarLivery(
    val primary: Color,
    val secondary: Color,
    val specular: Color,
    val glow: Color,
    val headlight: Color,
    val rim: Color
)

private val playerLivery = CarLivery(
    primary   = GameColors.playerBody,
    secondary = GameColors.playerAccent,
    specular  = GameColors.playerSpec,
    glow      = GameColors.playerGlow,
    headlight = GameColors.playerLight,
    rim       = GameColors.laneGlow
)

private fun liveryFor(carColor: CarColor): CarLivery = when (carColor) {
    CarColor.CYAN    -> playerLivery
    CarColor.CRIMSON -> CarLivery(Color(0xFFFF2D55), Color(0xFF88001D), Color(0xFFFF9EB0), Color(0x66FF2D55), Color(0xFFFFC2CE), Color(0xFFFF5C7C))
    CarColor.GOLD    -> CarLivery(Color(0xFFFFD600), Color(0xFF8A6800), Color(0xFFFFF59D), Color(0x66FFD600), Color(0xFFFFF9C4), Color(0xFFFFEA00))
    CarColor.EMERALD -> CarLivery(Color(0xFF00E676), Color(0xFF006B35), Color(0xFFB9F6CA), Color(0x6600E676), Color(0xFFCCFF90), Color(0xFF00E676))
    CarColor.VIOLET  -> CarLivery(Color(0xFFAA00FF), Color(0xFF4E007A), Color(0xFFE6B3FF), Color(0x66AA00FF), Color(0xFFEA80FC), Color(0xFFD500F9))
    CarColor.ORANGE  -> CarLivery(Color(0xFFFF7A00), Color(0xFF8F3800), Color(0xFFFFCC99), Color(0x66FF7A00), Color(0xFFFFE0B2), Color(0xFFFF9100))
    CarColor.ARCTIC  -> CarLivery(Color(0xFFEAF2FF), Color(0xFF6B7C93), Color(0xFFFFFFFF), Color(0x66B8D8FF), Color(0xFFFFFFFF), Color(0xFF80D8FF))
}

private val rivalLiveries = listOf(
    CarLivery(Color(0xFFFF2D55), Color(0xFF88001D), Color(0xFFFF9EB0), Color(0x55FF2D55), Color(0xFFFFB3C1), Color(0xFFFF5C7C)),
    CarLivery(Color(0xFFFFB300), Color(0xFF8A5600), Color(0xFFFFE599), Color(0x55FFB300), Color(0xFFFFE082), Color(0xFFFFCA28)),
    CarLivery(Color(0xFF00E676), Color(0xFF006935), Color(0xFFA7FFCE), Color(0x5500E676), Color(0xFFB9F6CA), Color(0xFF00E676)),
    CarLivery(Color(0xFFAA00FF), Color(0xFF4E007A), Color(0xFFE6B3FF), Color(0x55AA00FF), Color(0xFFEA80FC), Color(0xFFD500F9)),
    CarLivery(Color(0xFFFF6D00), Color(0xFF8C3600), Color(0xFFFFC199), Color(0x55FF6D00), Color(0xFFFFCC80), Color(0xFFFF9100))
)

internal fun DrawScope.drawRaceScene(
    state: GameState,
    tick: Float,
    glowPulse: Float,
    speedFraction: Float,
    animatedPlayerLane: Float,
    playerTiltAngle: Float,
    settings: UserSettings
) {
    val laneW         = size.width / GameConstants.LANES
    val viewH         = size.height
    val baseYScale    = 26.dp.toPx()
    val minYScale     = 4.dp.toPx()
    val yScale        = baseYScale - (speedFraction * (baseYScale - minYScale))
    val verticalZoom  = (yScale / baseYScale).coerceIn(0.82f, 1f)
    val playerScreenY = viewH - 195.dp.toPx()
    val horizonY      = viewH * 0.055f
    val scrollPx      = state.distanceTravelled * yScale
    val maxDist       = Levels.get(state.level).maxDistance
    val raceProgress  = (state.distanceTravelled / maxDist).coerceIn(0f, 1f)
    val palette       = resolveScenePalette(settings.raceTimeOfDay, raceProgress)

    // 1. Sky / Stadium Horizon & Asphalt Base
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.skyTop, palette.skyBottom, palette.roadBottom),
            startY = 0f,
            endY = viewH
        )
    )

    // Atmospheric horizon glow (sun / dusk / floodlights)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.horizonGlowColor.copy(alpha = palette.horizonGlowAlpha * glowPulse), Color.Transparent),
            startY = 0f,
            endY = horizonY + 140f
        ),
        size = size
    )

    // Main asphalt roadbed
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.roadTop, palette.roadMid, palette.roadBottom),
            startY = horizonY,
            endY = viewH
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, viewH - horizonY)
    )

    // Subtle rubbered-in racing grooves in each lane + center lane sheen
    for (lane in 0 until GameConstants.LANES) {
        val laneCenterX = lane * laneW + laneW / 2f
        val trackOffset = laneW * 0.19f
        val grooveW = laneW * 0.13f
        drawRect(
            color = palette.tireGrooveColor.copy(alpha = palette.tireGrooveAlpha),
            topLeft = Offset(laneCenterX - trackOffset - grooveW / 2f, horizonY),
            size = Size(grooveW, viewH - horizonY)
        )
        drawRect(
            color = palette.tireGrooveColor.copy(alpha = palette.tireGrooveAlpha),
            topLeft = Offset(laneCenterX + trackOffset - grooveW / 2f, horizonY),
            size = Size(grooveW, viewH - horizonY)
        )
    }

    // Transverse asphalt expansion seams for crisp motion perception
    val seamSpacing = 140.dp.toPx()
    val seamScroll = scrollPx % seamSpacing
    var seamY = horizonY + seamScroll
    while (seamY < viewH) {
        drawLine(
            color = Color.White.copy(alpha = palette.seamAlpha),
            start = Offset(0f, seamY),
            end = Offset(size.width, seamY),
            strokeWidth = 1.5f.dp.toPx()
        )
        seamY += seamSpacing
    }

    // 2. 3D-Beveled FIA Curbs (Rumble Strips) + Neon Guardrails
    val kerbW      = 15.dp.toPx()
    val guardrailW = 5.dp.toPx()
    val kerbH      = 38.dp.toPx()
    val kerbPeriod = kerbH * 2f
    val kerbScroll = scrollPx % kerbPeriod

    var ky = horizonY - kerbPeriod + kerbScroll
    var kerbIdx = 0
    while (ky < viewH) {
        val yTop = ky.coerceAtLeast(horizonY)
        val yBot = (ky + kerbH).coerceAtMost(viewH)
        if (yBot > yTop) {
            val isRed = kerbIdx % 2 == 0
            val col = if (isRed) GameColors.kerbRed else GameColors.kerbWhite
            // Left kerb
            drawRect(col.copy(alpha = 0.88f), Offset(guardrailW, yTop), Size(kerbW - guardrailW, yBot - yTop))
            // Right kerb
            drawRect(col.copy(alpha = 0.88f), Offset(size.width - kerbW, yTop), Size(kerbW - guardrailW, yBot - yTop))
        }
        ky += kerbH
        kerbIdx++
    }

    // Guardrail metallic shoulder & inner shadow
    drawRect(GameColors.carbonDark, Offset(0f, horizonY), Size(guardrailW, viewH - horizonY))
    drawRect(GameColors.carbonDark, Offset(size.width - guardrailW, horizonY), Size(guardrailW, viewH - horizonY))
    drawRect(Color.Black.copy(alpha = 0.35f), Offset(kerbW, horizonY), Size(6.dp.toPx(), viewH - horizonY))
    drawRect(Color.Black.copy(alpha = 0.35f), Offset(size.width - kerbW - 6.dp.toPx(), horizonY), Size(6.dp.toPx(), viewH - horizonY))

    // Track boundary strips (painted in Day, glowing LED in Dusk/Night)
    val leftRailX  = kerbW
    val rightRailX = size.width - kerbW
    if (palette.railGlowAlpha > 0.005f) {
        drawLine(palette.railCoreColor.copy(alpha = palette.railGlowAlpha * glowPulse), Offset(leftRailX, horizonY), Offset(leftRailX, viewH), 14.dp.toPx())
        drawLine(palette.railCoreColor.copy(alpha = palette.railGlowAlpha * glowPulse), Offset(rightRailX, horizonY), Offset(rightRailX, viewH), 14.dp.toPx())
    }
    drawLine(palette.railCoreColor.copy(alpha = palette.railCoreAlpha), Offset(leftRailX, horizonY), Offset(leftRailX, viewH), 2.dp.toPx())
    drawLine(palette.railCoreColor.copy(alpha = palette.railCoreAlpha), Offset(rightRailX, horizonY), Offset(rightRailX, viewH), 2.dp.toPx())

    // 3. Modern Dashed Lane Dividers
    val dashLen    = 34.dp.toPx()
    val gapLen     = 30.dp.toPx()
    val dashPeriod = dashLen + gapLen
    val dashScroll = scrollPx % dashPeriod
    for (i in 1 until GameConstants.LANES) {
        val x = i * laneW
        var y = horizonY - dashPeriod + dashScroll
        while (y < viewH) {
            val yStart = y.coerceAtLeast(horizonY)
            val yEnd   = (y + dashLen).coerceAtMost(viewH)
            if (yEnd > yStart) {
                drawLine(
                    color = GameColors.laneMark.copy(alpha = palette.laneMarkAlpha),
                    start = Offset(x, yStart),
                    end   = Offset(x, yEnd),
                    strokeWidth = 2.5f.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            y += dashPeriod
        }
    }

    // 4. Checkered Finish Line (scrolls into view near level completion)
    val finishScreenY = playerScreenY - (maxDist - state.player.y) * yScale
    if (finishScreenY in (horizonY - 60f)..(viewH + 60f)) {
        drawCheckeredFinishLine(finishScreenY, kerbW, size.width - kerbW * 2f)
    }

    // 5. Peripheral Speed-Rush Lines at High Velocity
    if (speedFraction > 0.25f) {
        val intensity = ((speedFraction - 0.25f) / 0.75f).coerceIn(0f, 1f)
        val rng = kotlin.random.Random(42)
        repeat(16) { idx ->
            val isLeft = idx % 2 == 0
            val edgeBand = size.width * 0.16f
            val sx = if (isLeft) {
                kerbW + rng.nextFloat() * edgeBand
            } else {
                size.width - kerbW - rng.nextFloat() * edgeBand
            }
            val travelSpan = viewH - horizonY
            val sy = ((rng.nextFloat() * travelSpan + tick * travelSpan * (0.6f + speedFraction * 0.8f)) % travelSpan) + horizonY
            val len = (35f + rng.nextFloat() * 75f) * intensity
            val lineAlpha = intensity * (0.22f + rng.nextFloat() * 0.35f)
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, palette.speedLineColor.copy(alpha = lineAlpha), Color.Transparent),
                    startY = sy - len / 2f,
                    endY   = sy + len / 2f
                ),
                start = Offset(sx, sy - len / 2f),
                end   = Offset(sx, sy + len / 2f),
                strokeWidth = 1.5f.dp.toPx()
            )
        }
    }

    // 6. Obstacles & Track Pickups (Modern Chicane Barriers, Boost Pads, Repair Kits)
    state.obstacles.forEach { obs ->
        val screenY = playerScreenY - (obs.y - state.player.y) * yScale
        if (screenY in (horizonY - 12f)..(viewH + 220f)) {
            val center = Offset(obs.lane * laneW + laneW / 2f, screenY)
            when (obs.type) {
                EntityType.BOOST_PAD  -> drawBoostPad(center, laneW, verticalZoom, glowPulse, tick)
                EntityType.REPAIR_KIT -> drawRepairKit(center, laneW, verticalZoom, glowPulse)
                else                  -> drawModernBarrier(center, laneW, verticalZoom, glowPulse, tick, palette.barrierGlowAlpha)
            }
        }
    }

    // 7. Rival Cars
    state.rivals.forEach { rival ->
        val livery = rivalLiveries[abs(rival.id) % rivalLiveries.size]
        drawModernCar(
            entity        = rival,
            playerY       = state.player.y,
            laneW         = laneW,
            playerScreenY = playerScreenY,
            yScale        = yScale,
            isPlayer      = false,
            livery        = livery,
            glowPulse     = glowPulse,
            visualLane    = rival.visualLane ?: rival.lane.toFloat(),
            tiltAngle     = 0f,
            throttleOn    = true,
            isBraking     = false,
            speedFraction = 0.5f,
            verticalZoom  = verticalZoom,
            isDrafting    = false,
            tick          = tick,
            palette       = palette
        )
    }

    // 8. Slipstream / DRS Aero-Ribbons (smooth animated vortex streams when drafting)
    val playerCenterX = animatedPlayerLane * laneW + laneW / 2f
    if ((state.isDrafting && settings.isSlipstreamEnabled) || state.isDrsActive) {
        drawSlipstreamRibbons(
            playerCenterX = playerCenterX,
            playerScreenY = playerScreenY,
            laneW         = laneW,
            tick          = tick,
            glowPulse     = glowPulse
        )
    }

    // 9. Player Hypercar
    val isBraking = !state.throttleOn && state.currentSpeed > state.difficulty.minSpeed + 0.05f
    drawModernCar(
        entity        = state.player,
        playerY       = state.player.y,
        laneW         = laneW,
        playerScreenY = playerScreenY,
        yScale        = yScale,
        isPlayer      = true,
        livery        = liveryFor(settings.carColor),
        glowPulse     = glowPulse,
        visualLane    = animatedPlayerLane,
        tiltAngle     = playerTiltAngle,
        throttleOn    = state.throttleOn,
        isBraking     = isBraking,
        speedFraction = speedFraction,
        verticalZoom  = verticalZoom,
        isDrafting    = state.isDrsActive || (state.isDrafting && settings.isSlipstreamEnabled),
        tick          = tick,
        palette       = palette
    )
}

private fun DrawScope.drawCheckeredFinishLine(
    centerY: Float,
    startX: Float,
    trackWidth: Float
) {
    val rows = 2
    val cols = 18
    val cellW = trackWidth / cols
    val cellH = 12.dp.toPx()
    val top = centerY - (rows * cellH) / 2f

    // Subtle glow strip behind finish line
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, GameColors.laneGlow.copy(alpha = 0.25f), Color.Transparent),
            startY = top - 16f,
            endY = top + rows * cellH + 16f
        ),
        topLeft = Offset(startX, top - 16f),
        size = Size(trackWidth, rows * cellH + 32f)
    )

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val isWhite = (r + c) % 2 == 0
            drawRect(
                color = if (isWhite) Color.White.copy(alpha = 0.92f) else Color(0xFF0A0D14),
                topLeft = Offset(startX + c * cellW, top + r * cellH),
                size = Size(cellW + 0.5f, cellH + 0.5f)
            )
        }
    }
}

private fun DrawScope.drawSlipstreamRibbons(
    playerCenterX: Float,
    playerScreenY: Float,
    laneW: Float,
    tick: Float,
    glowPulse: Float
) {
    val carH = 178f
    val carTop = playerScreenY - carH / 2f
    val streamCount = 6

    for (i in 0 until streamCount) {
        val side = if (i % 2 == 0) -1f else 1f
        val tier = (i / 2)
        val spread = laneW * (0.16f + tier * 0.13f)
        val phase = (tick * 2.4f + tier * 0.33f) % 1f
        val startY = carTop - 260f + phase * 180f
        val endY = startY + 210f
        val wave = sin(tick * 2f * PI.toFloat() + i) * 8f

        val path = Path().apply {
            moveTo(playerCenterX + side * (spread * 0.55f), startY)
            cubicTo(
                playerCenterX + side * spread + wave, startY + 70f,
                playerCenterX + side * (spread * 1.15f) - wave, startY + 140f,
                playerCenterX + side * (spread * 0.95f), endY
            )
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, GameColors.laneGlow.copy(alpha = 0.7f * glowPulse), Color.Transparent),
                startY = startY,
                endY = endY
            ),
            style = Stroke(width = (3f - tier * 0.6f).dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawModernCar(
    entity: GameEntity,
    playerY: Float,
    laneW: Float,
    playerScreenY: Float,
    yScale: Float,
    isPlayer: Boolean,
    livery: CarLivery,
    glowPulse: Float,
    visualLane: Float,
    tiltAngle: Float,
    throttleOn: Boolean,
    isBraking: Boolean,
    speedFraction: Float,
    verticalZoom: Float,
    isDrafting: Boolean,
    tick: Float,
    palette: ScenePalette
) {
    val relY    = (entity.y - playerY) * yScale
    val screenY = if (isPlayer) playerScreenY else playerScreenY - relY
    if (screenY !in -420f..size.height + 420f) return

    val carW = ((laneW * 0.58f).coerceAtMost(124f)) * verticalZoom
    val carH = 178f * verticalZoom
    val cx   = visualLane * laneW + laneW / 2f
    val left = cx - carW / 2f
    val top  = screenY - carH / 2f

    rotate(degrees = tiltAngle, pivot = Offset(cx, screenY)) {
        // 1. Volumetric Headlight Cones projecting forward onto asphalt (fades out in Daylight)
        val beamAlpha = palette.headlightBeamAlpha * (if (isPlayer) 1f else 0.56f)
        if (beamAlpha > 0.005f) {
            val beamLen = if (isPlayer) 210f else 145f
            listOf(left + carW * 0.23f, left + carW * 0.77f).forEach { hx ->
                val beamPath = Path().apply {
                    moveTo(hx - 6f, top + 4f)
                    lineTo(hx + 6f, top + 4f)
                    lineTo(hx + 34f, top - beamLen)
                    lineTo(hx - 34f, top - beamLen)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, livery.headlight.copy(alpha = beamAlpha)),
                        startY = top - beamLen,
                        endY = top + 4f
                    )
                )
            }
        }

        // 2. Underglow & Ground Shadow
        val glowAlpha = palette.underglowAlpha * (if (isPlayer) 1f else 0.7f)
        if (glowAlpha > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(livery.glow.copy(alpha = glowPulse * glowAlpha), Color.Transparent),
                    center = Offset(cx, screenY),
                    radius = carW * 1.55f
                ),
                topLeft = Offset(cx - carW * 1.55f, top - 30f),
                size = Size(carW * 3.1f, carH + 60f)
            )
        }
        // Soft chassis shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = palette.carShadowAlpha),
            topLeft = Offset(left - 3f, top + 10f),
            size = Size(carW + 6f, carH - 4f),
            cornerRadius = CornerRadius(24f, 24f)
        )

        // 3. Exhaust / Afterburner Flames (player when accelerating)
        if (isPlayer && throttleOn && speedFraction > 0.05f) {
            val flicker = 0.75f + 0.25f * sin(tick * 24f * PI.toFloat())
            val flameLen = (26f + speedFraction * 52f + (if (isDrafting) 26f else 0f)) * flicker
            val flameCore = if (isDrafting) Color.White else Color(0xFFB8F8FF)
            val flameOuter = if (isDrafting) Color(0xFF00FFFF) else GameColors.laneGlow

            listOf(cx - carW * 0.16f, cx + carW * 0.16f).forEach { ex ->
                val tailY = top + carH - 2f
                val flamePath = Path().apply {
                    moveTo(ex - 7f, tailY)
                    lineTo(ex + 7f, tailY)
                    lineTo(ex, tailY + flameLen)
                    close()
                }
                drawPath(
                    path = flamePath,
                    brush = Brush.verticalGradient(
                        listOf(flameOuter.copy(alpha = 0.85f), Color.Transparent),
                        startY = tailY,
                        endY = tailY + flameLen
                    )
                )
                val innerPath = Path().apply {
                    moveTo(ex - 3.5f, tailY)
                    lineTo(ex + 3.5f, tailY)
                    lineTo(ex, tailY + flameLen * 0.55f)
                    close()
                }
                drawPath(
                    path = innerPath,
                    brush = Brush.verticalGradient(
                        listOf(flameCore.copy(alpha = 0.95f), Color.Transparent),
                        startY = tailY,
                        endY = tailY + flameLen * 0.55f
                    )
                )
            }
        }

        // 4. Wide Performance Tires & Brake Caliper Glow
        val wW = carW * 0.21f
        val wH = carH * 0.19f
        listOf(
            Offset(left - wW * 0.25f, top + carH * 0.14f),
            Offset(left + carW - wW * 0.75f, top + carH * 0.14f),
            Offset(left - wW * 0.25f, top + carH * 0.65f),
            Offset(left + carW - wW * 0.75f, top + carH * 0.65f)
        ).forEach { wp ->
            drawRoundRect(Color(0xFF0E1016), wp, Size(wW, wH), CornerRadius(6f))
            drawRoundRect(Color(0xFF282E3D), Offset(wp.x + 2f, wp.y + 2f), Size(wW - 4f, wH - 4f), CornerRadius(4f), style = Stroke(1.5f))
            if (isBraking) {
                drawCircle(Color(0xFFFF3D00).copy(alpha = 0.65f), wW * 0.28f, Offset(wp.x + wW * 0.5f, wp.y + wH * 0.5f))
            }
        }

        // 5. Carbon-Fiber Front Splitter & Canards
        val splitterPath = Path().apply {
            moveTo(left + carW * 0.06f, top + carH * 0.08f)
            lineTo(left + carW * 0.22f, top - 2f)
            lineTo(left + carW * 0.78f, top - 2f)
            lineTo(left + carW * 0.94f, top + carH * 0.08f)
            lineTo(left + carW * 0.90f, top + carH * 0.15f)
            lineTo(left + carW * 0.10f, top + carH * 0.15f)
            close()
        }
        drawPath(splitterPath, GameColors.carbonDark)
        drawPath(splitterPath, livery.primary.copy(alpha = 0.6f), style = Stroke(1.5f))

        // 6. Sculpted Hypercar Chassis with Sidepods
        val chassisPath = Path().apply {
            // Tapered nose
            moveTo(cx - carW * 0.28f, top + 3f)
            lineTo(cx + carW * 0.28f, top + 3f)
            // Front fenders
            quadraticTo(left + carW * 0.92f, top + carH * 0.08f, left + carW * 0.94f, top + carH * 0.24f)
            // Sculpted sidepod waist & rear haunches
            cubicTo(
                left + carW * 0.88f, top + carH * 0.42f,
                left + carW * 1.02f, top + carH * 0.60f,
                left + carW * 0.96f, top + carH * 0.86f
            )
            // Rear deck
            quadraticTo(left + carW * 0.94f, top + carH * 0.96f, left + carW * 0.78f, top + carH * 0.97f)
            lineTo(left + carW * 0.22f, top + carH * 0.97f)
            quadraticTo(left + carW * 0.06f, top + carH * 0.96f, left + carW * 0.04f, top + carH * 0.86f)
            cubicTo(
                left - carW * 0.02f, top + carH * 0.60f,
                left + carW * 0.12f, top + carH * 0.42f,
                left + carW * 0.06f, top + carH * 0.24f
            )
            quadraticTo(left + carW * 0.08f, top + carH * 0.08f, cx - carW * 0.28f, top + 3f)
            close()
        }

        // Metallic 3-stop body gradient
        drawPath(
            path = chassisPath,
            brush = Brush.verticalGradient(
                colors = listOf(livery.specular, livery.primary, livery.secondary),
                startY = top,
                endY = top + carH
            )
        )
        // Subtle rim-light contour
        drawPath(chassisPath, livery.specular.copy(alpha = 0.45f), style = Stroke(1.5f))

        // Racing center stripe & hood NACA duct
        drawRect(
            color = GameColors.carbonDark.copy(alpha = 0.55f),
            topLeft = Offset(cx - 5f, top + carH * 0.04f),
            size = Size(10f, carH * 0.90f)
        )
        drawRect(
            color = Color.White.copy(alpha = if (isPlayer) 0.38f else 0.20f),
            topLeft = Offset(cx - 1.5f, top + carH * 0.04f),
            size = Size(3f, carH * 0.90f)
        )

        // Sidepod air intakes (dark carbon vents)
        drawRoundRect(
            color = GameColors.carbonDark,
            topLeft = Offset(left + carW * 0.12f, top + carH * 0.42f),
            size = Size(carW * 0.12f, carH * 0.18f),
            cornerRadius = CornerRadius(4f)
        )
        drawRoundRect(
            color = GameColors.carbonDark,
            topLeft = Offset(left + carW * 0.76f, top + carH * 0.42f),
            size = Size(carW * 0.12f, carH * 0.18f),
            cornerRadius = CornerRadius(4f)
        )

        // 7. Panoramic Tinted Canopy & Driver Helmet
        val cT = top + carH * 0.22f
        val cB = top + carH * 0.62f
        val canopyPath = Path().apply {
            moveTo(cx - carW * 0.20f, cT + 8f)
            quadraticTo(cx, cT - 4f, cx + carW * 0.20f, cT + 8f)
            lineTo(cx + carW * 0.24f, cB - 10f)
            quadraticTo(cx, cB + 4f, cx - carW * 0.24f, cB - 10f)
            close()
        }
        drawPath(canopyPath, Color(0xFF070B14))
        // Specular windshield reflection
        clipPath(canopyPath) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                    start = Offset(cx - carW * 0.22f, cT),
                    end = Offset(cx + carW * 0.12f, cT + (cB - cT) * 0.55f)
                ),
                topLeft = Offset(cx - carW * 0.26f, cT - 4f),
                size = Size(carW * 0.52f, (cB - cT) * 0.65f)
            )
        }
        drawPath(canopyPath, livery.specular.copy(alpha = 0.35f), style = Stroke(1.2f))

        // Driver helmet silhouette inside cockpit
        drawCircle(
            color = livery.primary.copy(alpha = 0.85f),
            radius = carW * 0.085f,
            center = Offset(cx, cT + (cB - cT) * 0.48f)
        )
        drawArc(
            color = Color(0xFF070B14),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - carW * 0.07f, cT + (cB - cT) * 0.40f),
            size = Size(carW * 0.14f, carW * 0.09f),
            style = Stroke(width = 3f)
        )

        // 8. Multi-Element Carbon GT Rear Wing + Endplates
        val wingY = top + carH * 0.86f
        drawRoundRect(
            color = GameColors.carbonDark,
            topLeft = Offset(left - 6f, wingY),
            size = Size(carW + 12f, 13f),
            cornerRadius = CornerRadius(3f)
        )
        drawLine(
            color = livery.primary.copy(alpha = 0.85f),
            start = Offset(left - 5f, wingY + 3f),
            end = Offset(left + carW + 5f, wingY + 3f),
            strokeWidth = 2.2f
        )
        // Wing endplates
        drawRoundRect(GameColors.carbonLight, Offset(left - 8f, wingY - 5f), Size(7f, 22f), CornerRadius(2f))
        drawRoundRect(GameColors.carbonLight, Offset(left + carW + 1f, wingY - 5f), Size(7f, 22f), CornerRadius(2f))

        // 9. Sleek LED Headlights & Dynamic Brake / Tail Lights
        val hlY = top + carH * 0.06f
        listOf(-1f, 1f).forEach { dir ->
            val hx = cx + dir * carW * 0.25f
            drawLine(
                color = livery.headlight,
                start = Offset(hx - dir * 8f, hlY + 4f),
                end   = Offset(hx + dir * 7f, hlY),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            drawCircle(livery.headlight.copy(alpha = 0.35f * glowPulse), 12f, Offset(hx, hlY + 2f))
        }

        val tlY = top + carH * 0.945f
        val tailColor = if (isBraking) Color(0xFFFF1744) else Color(0xFFD50000)
        val tailAlpha = if (isBraking) 1f else 0.78f
        val tailGlowR = if (isBraking) 20f else 11f
        listOf(cx - carW * 0.25f, cx + carW * 0.25f).forEach { tx ->
            drawRoundRect(
                color = tailColor.copy(alpha = tailAlpha),
                topLeft = Offset(tx - 10f, tlY - 2.5f),
                size = Size(20f, 5f),
                cornerRadius = CornerRadius(2.5f)
            )
            drawCircle(tailColor.copy(alpha = if (isBraking) 0.55f else 0.25f), tailGlowR, Offset(tx, tlY))
        }
    }
}

private fun DrawScope.drawModernBarrier(
    center: Offset,
    laneW: Float,
    verticalZoom: Float,
    glowPulse: Float,
    tick: Float,
    barrierGlowAlpha: Float
) {
    val w = (laneW * 0.76f).coerceAtMost(152f)
    val h = 44f * verticalZoom
    val l = center.x - w / 2f
    val t = center.y - h / 2f

    // Amber hazard ground glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(GameColors.obstacleGlow.copy(alpha = barrierGlowAlpha * glowPulse), Color.Transparent),
            center = Offset(center.x, center.y),
            radius = w * 0.85f
        ),
        topLeft = Offset(l - 20f, t - 16f),
        size = Size(w + 40f, h + 32f)
    )

    // Drop shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(l + 2f, t + 6f),
        size = Size(w, h),
        cornerRadius = CornerRadius(8f)
    )

    // Main beveled barrier body
    val bodyPath = Path().apply {
        addRoundRect(RoundRect(l, t, l + w, t + h, CornerRadius(8f)))
    }
    drawPath(bodyPath, GameColors.obstacleBody)

    // Diagonal hazard chevrons
    clipRect(l + 6f, t + 4f, l + w - 6f, t + h - 4f) {
        val stripeW = 24f
        val animOffset = (tick * stripeW * 0.8f) % stripeW
        val count = (w / stripeW).toInt() + 4
        for (k in -2..count) {
            val sx = l + k * stripeW + animOffset
            val chevron = Path().apply {
                moveTo(sx, t + h)
                lineTo(sx + stripeW * 0.45f, t + h)
                lineTo(sx + stripeW * 0.45f + 18f, t)
                lineTo(sx + 18f, t)
                close()
            }
            drawPath(chevron, GameColors.obstacleAmber)
        }
    }

    // Metallic top highlight & frame border
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(l + 8f, t + 2f),
        end = Offset(l + w - 8f, t + 2f),
        strokeWidth = 2f
    )
    drawPath(bodyPath, Color.White.copy(alpha = 0.25f), style = Stroke(1.5f.dp.toPx()))

    // Metallic end-caps + pulsing LED warning beacons
    val strobeOn = sin(tick * 6f * PI.toFloat()) > 0f
    val beaconCol = if (strobeOn) Color(0xFFFF3D00) else GameColors.obstacleAmber
    listOf(l + 10f, l + w - 10f).forEach { bx ->
        drawCircle(beaconCol.copy(alpha = 0.45f * glowPulse), 12f, Offset(bx, center.y))
        drawCircle(beaconCol, 4.5f, Offset(bx, center.y))
    }
}

private fun DrawScope.drawBoostPad(
    center: Offset,
    laneW: Float,
    verticalZoom: Float,
    glowPulse: Float,
    tick: Float
) {
    val w = (laneW * 0.56f).coerceAtMost(112f)
    val h = 76f * verticalZoom
    val l = center.x - w / 2f
    val t = center.y - h / 2f

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(GameColors.laneGlow.copy(alpha = 0.45f * glowPulse), Color.Transparent),
            center = center,
            radius = w * 0.85f
        ),
        topLeft = Offset(l - 16f, t - 16f),
        size = Size(w + 32f, h + 32f)
    )

    drawRoundRect(
        color = Color(0xAA081526),
        topLeft = Offset(l, t),
        size = Size(w, h),
        cornerRadius = CornerRadius(10f)
    )
    drawRoundRect(
        color = GameColors.laneGlow.copy(alpha = 0.7f),
        topLeft = Offset(l, t),
        size = Size(w, h),
        cornerRadius = CornerRadius(10f),
        style = Stroke(1.5f.dp.toPx())
    )

    // 3 forward-pointing animated speed chevrons
    val phase = (tick * 3f) % 1f
    for (i in 0..2) {
        val cy = t + h * 0.76f - i * (h * 0.24f) - phase * (h * 0.12f)
        val alpha = (0.45f + 0.55f * ((i + 1) / 3f)).coerceIn(0f, 1f)
        val chevron = Path().apply {
            moveTo(center.x - w * 0.30f, cy + 8f)
            lineTo(center.x, cy - 8f)
            lineTo(center.x + w * 0.30f, cy + 8f)
        }
        drawPath(
            path = chevron,
            color = GameColors.laneGlow.copy(alpha = alpha),
            style = Stroke(width = 4f.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawRepairKit(
    center: Offset,
    laneW: Float,
    verticalZoom: Float,
    glowPulse: Float
) {
    val r = ((laneW * 0.22f).coerceIn(22f, 34f)) * verticalZoom.coerceAtLeast(0.65f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GameColors.green.copy(alpha = 0.5f * glowPulse), Color.Transparent),
            center = center,
            radius = r * 2.1f
        ),
        radius = r * 2.1f,
        center = center
    )
    drawCircle(color = Color(0xCC061A12), radius = r, center = center)
    drawCircle(color = GameColors.green, radius = r, center = center, style = Stroke(2.dp.toPx()))

    // Crisp repair cross
    val arm = r * 0.48f
    val thickness = r * 0.28f
    drawRoundRect(
        color = GameColors.green,
        topLeft = Offset(center.x - thickness / 2f, center.y - arm),
        size = Size(thickness, arm * 2f),
        cornerRadius = CornerRadius(3f)
    )
    drawRoundRect(
        color = GameColors.green,
        topLeft = Offset(center.x - arm, center.y - thickness / 2f),
        size = Size(arm * 2f, thickness),
        cornerRadius = CornerRadius(3f)
    )
}
