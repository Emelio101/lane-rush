package com.lanerush.domain.model

import kotlin.math.roundToInt

// ── Difficulty ────────────────────────────────────────────────────────────
enum class Difficulty {
    EASY, MEDIUM, HARD;

    val label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }

    // Speed the car gains per tick (60fps) when throttle is held
    val accelerationRate: Float get() = when (this) {
        EASY   -> 0.00110f  // smooth & responsive
        MEDIUM -> 0.00130f  // balanced
        HARD   -> 0.00155f  // punchy
    }

    // Speed lost per tick when throttle is released (coasting / braking)
    val brakeRate: Float get() = when (this) {
        EASY   -> 0.00045f  // forgiving coast
        MEDIUM -> 0.00095f  // satisfying brake
        HARD   -> 0.00150f  // aggressive — must hold throttle to maintain speed
    }

    // Floor: car never stops completely even when braking
    val minSpeed: Float get() = when (this) {
        EASY   -> 0.10f
        MEDIUM -> 0.06f
        HARD   -> 0.02f
    }

    // Ceiling: unified 1000 km/h base across all difficulties (+50 km/h with DRS)
    val maxSpeed: Float get() = GameConstants.BASE_MAX_SPEED

    // Obstacle spawn probability per tick
    val obstacleDensity: Float get() = when (this) {
        EASY   -> 0.009f
        MEDIUM -> 0.015f
        HARD   -> 0.024f
    }

    // Rival speed multiplier (Easy: 121-185 km/h, Medium: 161-247 km/h, Hard: 209-321 km/h)
    val rivalSpeedMultiplier: Float get() = when (this) {
        EASY   -> 0.75f
        MEDIUM -> 1.00f
        HARD   -> 1.30f
    }
}

// ── Per-level configuration ───────────────────────────────────────────────
data class LevelConfig(
    val level: Int,
    val maxDistance: Float,
    val extraObstacles: Int,
    val description: String
)

object Levels {
    val all: List<LevelConfig> = listOf(
        LevelConfig(1,  1000f, 0, "Short sprint"),
        LevelConfig(2,  1500f, 0, "City streets"),
        LevelConfig(3,  2000f, 1, "Night circuit"),
        LevelConfig(4,  2500f, 1, "Desert highway"),
        LevelConfig(5,  3000f, 2, "Mountain pass"),
        LevelConfig(6,  3500f, 2, "Storm corridor"),
        LevelConfig(7,  4000f, 3, "Neon avenue"),
        LevelConfig(8,  4500f, 3, "Ice crossing"),
        LevelConfig(9,  4800f, 4, "Death valley"),
        LevelConfig(10, 5000f, 5, "Grand finale")
    )
    fun get(level: Int): LevelConfig = all.getOrElse(level - 1) { all.last() }
}

// ── Constants ─────────────────────────────────────────────────────────────
object GameConstants {
    const val LANES               = 3
    const val TICK_RATE_MS        = 16L
    const val INITIAL_SPEED       = 0.0f   // always starts at rest
    const val KMH_SCALE           = 240f
    const val KMH_TO_MPH          = 0.6213712f // 1 / 1.609344
    const val MPH_SCALE           = KMH_SCALE * KMH_TO_MPH
    const val BASE_MAX_SPEED      = 1000f / KMH_SCALE  // 1000 km/h base cap across all difficulties
    const val DRS_SPEED_BOOST     = 50f / KMH_SCALE    // +50 km/h DRS + slipstream boost (1050 km/h max)
    const val HIGH_SPEED_DNF_KMH  = 250f
    const val INTEGRITY_FULL      = 100
    const val INTEGRITY_LIGHT     = 65
    const val INTEGRITY_HEAVY     = 30
    const val INTEGRITY_DNF       = 0
}

// ── Race Outcome & Damage Helpers ─────────────────────────────────────────
enum class RaceResult {
    NONE,
    P1_VICTORY,
    PODIUM,
    FINISHED_OUTSIDE_PODIUM,
    DNF_HIGH_SPEED,
    DNF_CHASSIS
}

/**
 * Steps car integrity down on low-speed (< 250 km/h) impact:
 * 100% -> 65% -> 30% -> 0% (DNF).
 */
fun nextDamageIntegrity(currentIntegrity: Int): Int = when {
    currentIntegrity > GameConstants.INTEGRITY_LIGHT -> GameConstants.INTEGRITY_LIGHT
    currentIntegrity > GameConstants.INTEGRITY_HEAVY -> GameConstants.INTEGRITY_HEAVY
    else                                             -> GameConstants.INTEGRITY_DNF
}

/**
 * Restores one damage tier on repair kit pickup:
 * 30% -> 65% -> 100%.
 */
fun previousDamageIntegrity(currentIntegrity: Int): Int = when {
    currentIntegrity < GameConstants.INTEGRITY_LIGHT -> GameConstants.INTEGRITY_LIGHT
    else                                             -> GameConstants.INTEGRITY_FULL
}

/**
 * Maximum speed multiplier allowed for the current car integrity tier.
 */
fun damageSpeedMultiplier(integrity: Int): Float = when {
    integrity >= GameConstants.INTEGRITY_FULL  -> 1.00f
    integrity >= GameConstants.INTEGRITY_LIGHT -> 0.82f
    integrity >= GameConstants.INTEGRITY_HEAVY -> 0.62f
    else                                       -> 0.00f
}

// ── State ─────────────────────────────────────────────────────────────────
data class GameState(
    val player: GameEntity          = GameEntity(0, 1, 0f, EntityType.PLAYER),
    val rivals: List<GameEntity>    = emptyList(),
    val obstacles: List<GameEntity> = emptyList(),
    val currentSpeed: Float         = GameConstants.INITIAL_SPEED,
    val peakSpeed: Float            = 0f,
    val avgSpeed: Float             = 0f,
    val distanceTravelled: Float    = 0f,
    val rank: Int                   = 1,
    val ticks: Long                 = 0,
    val actualFps: Int              = 60,
    val isGameOver: Boolean         = false,
    val isPaused: Boolean           = false,
    val isVictory: Boolean          = false,
    val isDrafting: Boolean         = false,
    val isDrsActive: Boolean        = false,
    val carIntegrity: Int           = GameConstants.INTEGRITY_FULL,
    val raceResult: RaceResult      = RaceResult.NONE,
    val lastImpactTick: Long        = -100L,
    val calloutText: String?        = null,
    val calloutTick: Long           = -100L,
    val gapAhead: String?           = null, // e.g. "+0.450"
    val gapBehind: String?          = null, // e.g. "-1.200"
    val startLights: Int            = -1,   // 0 to 5 (red lights), -1 (race on/hidden)
    val isStarting: Boolean         = false,
    val message: String             = "",
    val level: Int                  = 1,
    val difficulty: Difficulty      = Difficulty.MEDIUM,
    // Whether the player's finger is currently held down (throttle)
    val throttleOn: Boolean         = false
)

/**
 * Converts an internal engine speed (where 1.0f == [GameConstants.KMH_SCALE] km/h)
 * to a rounded display value in [unit].
 */
fun Float.toDisplaySpeed(unit: SpeedUnit): Int {
    val kmh = this * GameConstants.KMH_SCALE
    return when (unit) {
        SpeedUnit.KMH -> kmh.roundToInt()
        SpeedUnit.MPH -> (kmh * GameConstants.KMH_TO_MPH).roundToInt()
    }
}

fun SpeedUnit.label(): String = when (this) {
    SpeedUnit.KMH -> "KM/H"
    SpeedUnit.MPH -> "MPH"
}