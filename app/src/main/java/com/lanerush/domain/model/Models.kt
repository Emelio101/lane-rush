package com.lanerush.domain.model

data class User(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val highScore: Int = 0,
    val topSpeed: Float = 0f,
    val avgSpeed: Float = 0f,
    val totalDistance: Float = 0f,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class Score(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val score: Int = 0,
    val topSpeedReached: Float = 0f,
    val avgSpeedDuringRace: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)

enum class LeaderboardCategory {
    DISTANCE, TOP_SPEED, AVG_SPEED
}

enum class AppTheme { SYSTEM, LIGHT, DARK }
enum class SpeedUnit { KMH, MPH }

enum class CarColor(val label: String) {
    CYAN("Apex Cyan"),
    CRIMSON("Inferno Red"),
    GOLD("Solar Gold"),
    EMERALD("Neon Green"),
    VIOLET("Hyper Violet"),
    ORANGE("Papaya Orange"),
    ARCTIC("Arctic White")
}

enum class RaceTimeOfDay(val label: String) {
    DAY("Day"),
    SUNSET("Sunset"),
    NIGHT("Night"),
    DYNAMIC("Dynamic")
}

data class UserSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val isSoundEnabled: Boolean = true,
    val soundVolume: Float = 0.7f,
    val swipeSensitivity: Float = 0.5f,
    val isSlipstreamEnabled: Boolean = true,
    val isDrsEnabled: Boolean = true,
    val isHealthEnabled: Boolean = true,
    val isBoostPadsEnabled: Boolean = true,
    val isNearMissEnabled: Boolean = true,
    val targetFps: Int = 60,
    val showFps: Boolean = false,
    val maxUnlockedLevel: Int = 1,
    val carColor: CarColor = CarColor.CYAN,
    val raceTimeOfDay: RaceTimeOfDay = RaceTimeOfDay.DAY
)

data class GameEntity(
    val id: Int,
    val lane: Int,
    val y: Float,
    val type: EntityType,
    val visualLane: Float? = null
)

enum class EntityType {
    PLAYER, AI, OBSTACLE, BOOST_PAD, REPAIR_KIT
}
