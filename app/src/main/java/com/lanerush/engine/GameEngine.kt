package com.lanerush.engine

import android.annotation.SuppressLint
import com.lanerush.domain.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.math.pow
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/**
 * Throttle / brake physics:
 * • Finger held down  → throttle ON  → speed climbs toward maxSpeed
 * • Finger released   → throttle OFF → speed falls toward minSpeed (coasting/braking)
 * • Lane changes (swipe or tap) work independently of throttle state but apply a slight speed penalty.
 * • Slipstream behind rivals temporarily increases max speed and acceleration (when enabled).
 *
 * FIX — delta-time: instead of the previous `fpsScale = 60f / currentTargetFps` (which was
 * integer-rounded and doubled every physics value at 30 fps), we now record the wall-clock time
 * of each tick and compute a true delta-time ratio:
 *     dt = elapsed_ms / TARGET_MS   (TARGET_MS = 1000 / 60 ≈ 16.67 ms)
 * Physics that previously multiplied by `fpsScale` now multiply by `dt`, so speed, distance,
 * and spawn probabilities are frame-rate independent.
 */
class GameEngine(private val scope: CoroutineScope) {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    @Volatile private var throttleOn: Boolean = false
    private var gameJob: Job? = null
    private var currentTargetFps: Int = 60
    private var slipstreamEnabled: Boolean = true
    private var drsEnabled: Boolean = true
    private var healthEnabled: Boolean = true
    private var boostPadsEnabled: Boolean = true
    private var nearMissEnabled: Boolean = true
    private val nearMissCreditedIds = mutableSetOf<Int>()

    // FIX: track the wall-clock time of the previous tick for true delta-time
    private var lastTickTimeMs: Long = 0L
    private val targetTickMs: Float = 1000f / 60f   // reference frame at 60 fps
    private var totalRaceDt: Float = 0f

    fun startGame(
        level: Int = 1,
        difficulty: Difficulty = Difficulty.MEDIUM,
        targetFps: Int = 60,
        slipstreamEnabled: Boolean = true,
        drsEnabled: Boolean = true,
        healthEnabled: Boolean = true,
        boostPadsEnabled: Boolean = true,
        nearMissEnabled: Boolean = true
    ) {
        val cfg = Levels.get(level)
        throttleOn             = false
        currentTargetFps       = targetFps
        this.slipstreamEnabled = slipstreamEnabled
        this.drsEnabled        = drsEnabled
        this.healthEnabled     = healthEnabled
        this.boostPadsEnabled  = boostPadsEnabled
        this.nearMissEnabled   = nearMissEnabled
        nearMissCreditedIds.clear()
        totalRaceDt = 0f
        val tickIntervalMs = 1000L / targetFps

        val initialRivals = spawnRivals()
        _gameState.value = GameState(
            rivals            = initialRivals,
            obstacles         = spawnInitialObstacles(cfg),
            level             = level,
            difficulty        = difficulty,
            currentSpeed      = GameConstants.INITIAL_SPEED,
            distanceTravelled = 0f,
            peakSpeed         = 0f,
            avgSpeed          = 0f,
            rank              = initialRivals.count { it.y > 0f } + 1,
            throttleOn        = false,
            isStarting        = true,
            actualFps         = targetFps,
            startLights       = 0
        )
        gameJob?.cancel()
        gameJob = scope.launch {
            val lastTime = System.currentTimeMillis()
            var lastFpsUpdate = lastTime
            var frames = 0
            
            lastTickTimeMs = lastTime
            
            while (isActive && !_gameState.value.isGameOver) {
                val now = System.currentTimeMillis()
                
                if (!_gameState.value.isPaused) {
                    updateGame()
                    frames++
                }

                // Update FPS counter every second
                if (now - lastFpsUpdate >= 1000) {
                    val fps = frames
                    _gameState.update { it.copy(actualFps = fps) }
                    frames = 0
                    lastFpsUpdate = now
                }

                val elapsed = System.currentTimeMillis() - now
                val sleepTime = tickIntervalMs - elapsed
                if (sleepTime > 0) {
                    delay(sleepTime.milliseconds)
                } else {
                    yield() // Don't block if we're falling behind
                }
            }
        }
    }

    fun togglePause() = _gameState.update { it.copy(isPaused = !it.isPaused) }

    fun pause() {
        if (!_gameState.value.isPaused) {
            _gameState.update { it.copy(isPaused = true) }
        }
    }

    fun setThrottle(on: Boolean) {
        throttleOn = on
        _gameState.update { it.copy(throttleOn = on) }
    }

    fun onSwipe(direction: SwipeDirection) {
        val state = _gameState.value
        if (state.isGameOver || state.isPaused) return
        val lane    = state.player.lane
        val newLane = when (direction) {
            SwipeDirection.LEFT  -> (lane - 1).coerceAtLeast(0)
            SwipeDirection.RIGHT -> (lane + 1).coerceAtMost(GameConstants.LANES - 1)
        }
        switchLane(state, newLane)
    }

    fun onTap(lane: Int) {
        val state = _gameState.value
        if (state.isGameOver || state.isPaused) return
        if (lane in 0 until GameConstants.LANES) {
            switchLane(state, lane)
        }
    }

    private fun switchLane(state: GameState, targetLane: Int) {
        if (targetLane == state.player.lane) return
        val isBlocked = state.rivals.any {
            it.lane == targetLane && kotlin.math.abs(it.y - state.player.y) < CAR_LANE_CLEARANCE
        }
        if (isBlocked) return
        val minSpd        = state.difficulty.minSpeed
        val scrubbedSpeed = (state.currentSpeed * 0.99f).coerceAtLeast(minSpd)
        _gameState.update { it.copy(player = it.player.copy(lane = targetLane), currentSpeed = scrubbedSpeed) }
    }

    @SuppressLint("DefaultLocale")
    private fun updateGame() {
        val state = _gameState.value
        if (state.isGameOver) return

        // FIX: compute true delta-time so physics are frame-rate independent
        val nowMs = System.currentTimeMillis()
        val dt    = ((nowMs - lastTickTimeMs) / targetTickMs).coerceIn(0.5f, 3f)
        lastTickTimeMs = nowMs

        // ── F1 Starting Sequence ─────────────────────────────────────────
        if (state.isStarting) {
            val startTicks     = state.ticks + 1
            val currentLights  = state.startLights
            val interval       = (currentTargetFps * 0.25f).toLong().coerceAtLeast(1L)
            val newLights      = if (currentLights in 0..4) {
                if (startTicks % interval == 0L) currentLights + 1 else currentLights
            } else currentLights

            if (newLights == 5) {
                val goTick = 5 * interval + (currentTargetFps * 0.4f).toLong()
                if (startTicks >= goTick) {
                    _gameState.update { it.copy(isStarting = false, startLights = -1, ticks = 0) }
                    lastTickTimeMs = System.currentTimeMillis() // reset clock so first race tick is clean
                    return
                }
            }
            _gameState.update { it.copy(startLights = newLights, ticks = startTicks) }
            return
        }

        val diff     = state.difficulty
        val cfg      = Levels.get(state.level)
        val throttle = throttleOn

        // 1. Slipstream (Drafting) & DRS Check
        val isDrafting = state.rivals.any {
            it.lane == state.player.lane && it.y > state.player.y && (it.y - state.player.y) < 12f
        }
        val slipstreamActive = isDrafting && slipstreamEnabled && state.rivals.isNotEmpty() && throttle
        val isDrsActive      = isDrafting && drsEnabled && state.rivals.isNotEmpty() && throttle

        val currentMaxSpeed = computeEffectiveMaxSpeed(
            difficulty = diff,
            carIntegrity = state.carIntegrity,
            isDrsActive = isDrsActive
        )

        val speedRatio = (state.currentSpeed / currentMaxSpeed.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
        var newSpeed = if (throttle) {
            if (state.currentSpeed > currentMaxSpeed) {
                (state.currentSpeed - diff.brakeRate * (1f + speedRatio * 1.5f) * dt).coerceAtLeast(currentMaxSpeed)
            } else {
                // Realistic aero drag: punchy launch up to ~200 km/h, steepening resistance
                // through 300-400+ km/h so high speeds must be earned.
                val dragFactor   = (1f - speedRatio).pow(4.0f).coerceAtLeast(0.012f)
                // FIX: multiply accel/brake by dt instead of the old fpsScale
                val dynamicAccel = diff.accelerationRate * dragFactor * dt
                val finalAccel   = when {
                    isDrsActive      -> dynamicAccel * 1.3f
                    slipstreamActive -> dynamicAccel * 1.15f
                    else             -> dynamicAccel
                }
                (state.currentSpeed + finalAccel).coerceAtMost(currentMaxSpeed)
            }
        } else {
            val aeroBrake = diff.brakeRate * (1f + speedRatio * 1.5f)
            (state.currentSpeed - aeroBrake * dt).coerceAtLeast(diff.minSpeed)
        }

        // ── Rival Blocking Logic ─────────────────────────────────────────
        val launchRamp = ((state.ticks + 1) / 150f).coerceIn(0.35f, 1f)
        val rivalInFront = state.rivals.firstOrNull {
            it.lane == state.player.lane && it.y > state.player.y && (it.y - state.player.y) < MIN_CAR_FOLLOW_GAP
        }
        if (rivalInFront != null) {
            val rivalPace = rivalBasePace(rivalInFront.id, diff) * launchRamp
            if (newSpeed > rivalPace) newSpeed = rivalPace
        }

        val newTicks    = state.ticks + 1
        // FIX: distance and avgSpeed both scaled by dt so avgSpeed is frame-rate independent
        totalRaceDt += dt
        val rawDistance = state.distanceTravelled + newSpeed * dt
        val newDistance = if (rivalInFront != null) {
            rawDistance.coerceAtMost(maxOf(state.distanceTravelled, rivalInFront.y - MIN_CAR_FOLLOW_GAP))
        } else {
            rawDistance
        }
        val preCrashSpeed = newSpeed
        val newAvg      = if (totalRaceDt > 0f) newDistance / totalRaceDt else 0f

        val filteredObstacles = state.obstacles.filter { it.y > newDistance - 10f }
        val hazardObstaclesBeforeSpawn = filteredObstacles.filter { it.type == EntityType.OBSTACLE }
        // Spawn obstacles (and occasional track pickups) further ahead at high speed,
        // enforcing a true longitudinal gap across ALL lanes so obstacles never cluster
        val spawnY = newDistance + 90f + newSpeed * 55f + Random.nextFloat() * 25f
        val minObstacleGap = 40f + newSpeed * 42f
        val hasNearbyObstacle = hazardObstaclesBeforeSpawn.any {
            kotlin.math.abs(it.y - spawnY) < minObstacleGap
        }
        val blockedLanesNearY = filteredObstacles
            .filter { kotlin.math.abs(it.y - spawnY) < 18f }
            .map { it.lane }
            .toSet()
        val availableLanes = (0 until GameConstants.LANES).filter { it !in blockedLanesNearY }
        val spawnCandidate = when {
            !hasNearbyObstacle && Random.nextFloat() < diff.obstacleDensity * dt && availableLanes.size > 1 -> {
                listOf(GameEntity(Random.nextInt(), availableLanes.random(), spawnY, EntityType.OBSTACLE))
            }
            Random.nextFloat() < 0.0045f * dt && availableLanes.isNotEmpty() -> {
                val canRepair = healthEnabled && state.carIntegrity < GameConstants.INTEGRITY_FULL
                val pickupType = when {
                    canRepair && (!boostPadsEnabled || Random.nextFloat() < 0.40f) -> EntityType.REPAIR_KIT
                    boostPadsEnabled -> EntityType.BOOST_PAD
                    else -> null
                }
                if (pickupType != null) {
                    listOf(GameEntity(Random.nextInt(), availableLanes.random(), spawnY, pickupType))
                } else emptyList()
            }
            else -> emptyList()
        }
        val updatedObstacles = filteredObstacles + spawnCandidate
        val hazardObstacles  = updatedObstacles.filter { it.type == EntityType.OBSTACLE }

        val player  = state.player.copy(y = newDistance)
        val dangerY = RIVAL_DANGER_Y
        val survivors = mutableListOf<GameEntity>()

        val sortedInitialRivals = state.rivals.sortedByDescending { it.y }
        for ((index, rival) in sortedInitialRivals.withIndex()) {
            // FIX: rival pace also scaled by dt and competitive launch ramp
            val basePace  = rivalBasePace(rival.id, diff) * launchRamp * dt
            val otherCars = listOf(player) + survivors + sortedInitialRivals.subList(index + 1, sortedInitialRivals.size)

            val needsSteer = (hazardObstacles + otherCars).any {
                it.lane == rival.lane && it.y > rival.y && (it.y - rival.y) < dangerY
            }
            val newLane = if (needsSteer) {
                chooseRivalLane(rival, hazardObstacles, otherCars, dangerY)
            } else {
                rival.lane
            }

            val finalPace = if (newLane == rival.lane && needsSteer) {
                minOf(basePace, 0.15f * diff.rivalSpeedMultiplier * dt)
            } else basePace

            val blockingCarAhead = (listOf(player) + survivors)
                .filter { it.lane == newLane && it.y > rival.y }
                .minByOrNull { it.y }
            val rawRivalY = rival.y + finalPace
            val clampedRivalY = if (blockingCarAhead != null) {
                rawRivalY.coerceAtMost(maxOf(rival.y, blockingCarAhead.y - MIN_CAR_FOLLOW_GAP))
            } else {
                rawRivalY
            }

            val movedRival = rival.copy(
                lane       = newLane,
                visualLane = (rival.visualLane ?: rival.lane.toFloat()) +
                        (newLane - (rival.visualLane ?: rival.lane.toFloat())) * 0.1f,
                y          = clampedRivalY
            )

            val aiCrashed = hazardObstacles.any { checkCollision(movedRival, it) }
            if (!aiCrashed) survivors.add(movedRival)
        }

        // ── Real-time Interval Gaps ──────────────────────────────────────
        val sortedRivals  = survivors.sortedByDescending { it.y }
        val closestAhead  = sortedRivals.lastOrNull  { it.y > player.y }
        val closestBehind = sortedRivals.firstOrNull { it.y < player.y }

        val gapAhead = closestAhead?.let {
            val dist = it.y - player.y
            val time = if (state.currentSpeed > 0) dist / state.currentSpeed else 0f
            "+${String.format("%.3f", time)}"
        }
        val gapBehind = closestBehind?.let {
            val dist = player.y - it.y
            val time = if (state.currentSpeed > 0) dist / state.currentSpeed else 0f
            "-${String.format("%.3f", time)}"
        }

        val hitObstacle = hazardObstacles.firstOrNull { checkCollision(player, it) }
        var newIntegrity = state.carIntegrity
        var newLastImpactTick = state.lastImpactTick
        var remainingObstacles = updatedObstacles
        var crashResult: RaceResult? = null
        var newCalloutText = state.calloutText
        var newCalloutTick = state.calloutTick

        if (hitObstacle != null) {
            if (healthEnabled) {
                val outcome = resolveCollision(state.carIntegrity, newSpeed)
                newIntegrity = outcome.newIntegrity
                crashResult = outcome.dnfResult
                if (crashResult != null) {
                    newSpeed = 0f
                } else {
                    // Consume hit obstacle so it cannot re-trigger on subsequent ticks
                    remainingObstacles = remainingObstacles.filterNot { it.id == hitObstacle.id }
                    newSpeed = (newSpeed * 0.50f).coerceAtLeast(diff.minSpeed)
                    newLastImpactTick = newTicks
                }
            } else {
                // Health disabled: scrub speed on impact without taking chassis damage or DNF
                remainingObstacles = remainingObstacles.filterNot { it.id == hitObstacle.id }
                newSpeed = (newSpeed * 0.50f).coerceAtLeast(diff.minSpeed)
                newLastImpactTick = newTicks
            }
        }

        if (crashResult == null) {
            val hitBoost = remainingObstacles.firstOrNull {
                it.type == EntityType.BOOST_PAD && checkCollision(player, it)
            }
            if (hitBoost != null) {
                remainingObstacles = remainingObstacles.filterNot { it.id == hitBoost.id }
                val boostRatio = (newSpeed / currentMaxSpeed.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val boostGain  = 0.18f * (1f - boostRatio).pow(1.5f).coerceAtLeast(0.15f)
                newSpeed = (newSpeed + boostGain).coerceAtMost(currentMaxSpeed)
                newCalloutText = "BOOST PAD! +SPEED"
                newCalloutTick = newTicks
            }

            val hitRepair = remainingObstacles.firstOrNull {
                it.type == EntityType.REPAIR_KIT && checkCollision(player, it)
            }
            if (hitRepair != null) {
                remainingObstacles = remainingObstacles.filterNot { it.id == hitRepair.id }
                if (newIntegrity < GameConstants.INTEGRITY_FULL) {
                    newIntegrity = previousDamageIntegrity(newIntegrity)
                    newCalloutText = "REPAIRED! $newIntegrity%"
                } else {
                    newCalloutText = "CHASSIS 100%"
                }
                newCalloutTick = newTicks
            }

            // Near-miss surge when passing close to an obstacle at high speed
            if (nearMissEnabled && newSpeed > 0.70f) {
                val nearMissObs = remainingObstacles.firstOrNull { obs ->
                    obs.type == EntityType.OBSTACLE &&
                        obs.id !in nearMissCreditedIds &&
                        kotlin.math.abs(obs.lane - player.lane) == 1 &&
                        kotlin.math.abs(obs.y - player.y) < 2.4f
                }
                if (nearMissObs != null) {
                    nearMissCreditedIds.add(nearMissObs.id)
                    val missRatio = (newSpeed / currentMaxSpeed.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                    val missGain  = 0.05f * (1f - missRatio).pow(1.2f).coerceAtLeast(0.20f)
                    newSpeed = (newSpeed + missGain).coerceAtMost(currentMaxSpeed)
                    newCalloutText = "NEAR MISS! +SPEED"
                    newCalloutTick = newTicks
                }
            }
        }

        val newPeak    = if (crashResult == null) {
            maxOf(state.peakSpeed, newSpeed)
        } else {
            maxOf(state.peakSpeed, preCrashSpeed)
        }
        val rank       = survivors.count { it.y > player.y } + 1
        val finished   = crashResult == null && newDistance >= cfg.maxDistance
        val raceResult = when {
            crashResult != null -> crashResult
            finished            -> resolveFinishResult(rank)
            else                -> RaceResult.NONE
        }
        val isVictory  = raceResult == RaceResult.P1_VICTORY
        val gameOver   = crashResult != null || finished

        _gameState.update {
            it.copy(
                player            = player,
                rivals            = survivors,
                obstacles         = remainingObstacles,
                distanceTravelled = newDistance,
                currentSpeed      = newSpeed,
                peakSpeed         = newPeak,
                avgSpeed          = newAvg,
                rank              = rank,
                ticks             = newTicks,
                throttleOn        = throttle,
                isGameOver        = gameOver,
                isVictory         = isVictory,
                isDrafting        = slipstreamActive,
                isDrsActive       = isDrsActive && !gameOver,
                carIntegrity      = newIntegrity,
                raceResult        = raceResult,
                lastImpactTick    = newLastImpactTick,
                calloutText       = newCalloutText,
                calloutTick       = newCalloutTick,
                gapAhead          = gapAhead,
                gapBehind         = gapBehind,
                message           = when (raceResult) {
                    RaceResult.DNF_HIGH_SPEED          -> "DNF - High-Speed Impact!"
                    RaceResult.DNF_CHASSIS             -> "DNF - Health Depleted!"
                    RaceResult.P1_VICTORY              -> "Victory! Rank 1!"
                    RaceResult.PODIUM                  -> "Podium! Rank $rank!"
                    RaceResult.FINISHED_OUTSIDE_PODIUM -> "Finished Rank $rank"
                    RaceResult.NONE                    -> ""
                }
            )
        }
    }

    internal data class CollisionOutcome(
        val newIntegrity: Int,
        val dnfResult: RaceResult?
    )

    internal companion object {
        const val CAR_LANE_CLEARANCE = 1.8f
        const val MIN_CAR_FOLLOW_GAP = 2.8f
        const val RIVAL_DANGER_Y = 3.5f

        /**
         * Chooses an adjacent lane for a rival avoiding an obstacle or car ahead.
         * Enforces [CAR_LANE_CLEARANCE] behind/beside and [dangerY] ahead so rivals
         * cannot steer onto the player or another car, or jump across an occupied lane.
         */
        fun chooseRivalLane(
            rival: GameEntity,
            hazardObstacles: List<GameEntity>,
            otherCars: List<GameEntity>,
            dangerY: Float = RIVAL_DANGER_Y
        ): Int {
            val obstacles = hazardObstacles + otherCars
            val adjCandidates = (0 until GameConstants.LANES).filter { cl ->
                kotlin.math.abs(cl - rival.lane) == 1 &&
                    obstacles.none { other ->
                        other.lane == cl &&
                            other.y > rival.y - CAR_LANE_CLEARANCE &&
                            (other.y - rival.y) < dangerY
                    }
            }
            return if (adjCandidates.isNotEmpty()) adjCandidates.random() else rival.lane
        }

        fun computeEffectiveMaxSpeed(
            difficulty: Difficulty,
            carIntegrity: Int,
            isDrsActive: Boolean
        ): Float {
            val mult = damageSpeedMultiplier(carIntegrity)
            val damagedMax = GameConstants.BASE_MAX_SPEED * mult
            return if (isDrsActive && carIntegrity > 0) {
                damagedMax + GameConstants.DRS_SPEED_BOOST * mult
            } else {
                damagedMax
            }
        }

        fun resolveCollision(currentIntegrity: Int, impactSpeed: Float): CollisionOutcome {
            val impactKmh = impactSpeed * GameConstants.KMH_SCALE
            if (impactKmh >= GameConstants.HIGH_SPEED_DNF_KMH - 0.001f) {
                return CollisionOutcome(
                    newIntegrity = GameConstants.INTEGRITY_DNF,
                    dnfResult = RaceResult.DNF_HIGH_SPEED
                )
            }
            val nextIntegrity = nextDamageIntegrity(currentIntegrity)
            val dnf = if (nextIntegrity <= GameConstants.INTEGRITY_DNF) RaceResult.DNF_CHASSIS else null
            return CollisionOutcome(newIntegrity = nextIntegrity, dnfResult = dnf)
        }

        fun resolveFinishResult(rank: Int): RaceResult = when (rank) {
            1 -> RaceResult.P1_VICTORY
            in 2..3 -> RaceResult.PODIUM
            else -> RaceResult.FINISHED_OUTSIDE_PODIUM
        }
    }

    private fun rivalBasePace(rivalId: Int, difficulty: Difficulty): Float =
        (0.67f + (rivalId - 1) * 0.09f) * difficulty.rivalSpeedMultiplier

    private fun checkCollision(a: GameEntity, b: GameEntity) =
        a.lane == b.lane && kotlin.math.abs(a.y - b.y) < 1.5f

    private fun spawnRivals() = listOf(
        GameEntity(1, 0, 14f, EntityType.AI),
        GameEntity(2, 2, 14f, EntityType.AI),
        GameEntity(3, 1,  7f, EntityType.AI),
        GameEntity(4, 0,  0f, EntityType.AI),
        GameEntity(5, 2,  0f, EntityType.AI)
    )

    private fun spawnInitialObstacles(cfg: LevelConfig) = List(3 + cfg.extraObstacles) { i ->
        GameEntity(Random.nextInt(), i % GameConstants.LANES, 100f + i * 45f, EntityType.OBSTACLE)
    }

    enum class SwipeDirection { LEFT, RIGHT }
}