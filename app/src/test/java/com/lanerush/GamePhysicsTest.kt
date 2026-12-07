package com.lanerush

import com.lanerush.domain.model.Difficulty
import com.lanerush.domain.model.GameConstants
import com.lanerush.domain.model.RaceResult
import com.lanerush.domain.model.damageSpeedMultiplier
import com.lanerush.domain.model.nextDamageIntegrity
import com.lanerush.domain.model.previousDamageIntegrity
import com.lanerush.engine.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamePhysicsTest {

    @Test
    fun highSpeedImpact_atOrAbove250Kmh_causesInstantDnf() {
        val speed250Kmh = GameConstants.HIGH_SPEED_DNF_KMH / GameConstants.KMH_SCALE
        val outcome = GameEngine.resolveCollision(
            currentIntegrity = GameConstants.INTEGRITY_FULL,
            impactSpeed = speed250Kmh
        )

        assertEquals(0, outcome.newIntegrity)
        assertEquals(RaceResult.DNF_HIGH_SPEED, outcome.dnfResult)
    }

    @Test
    fun lowSpeedImpact_stepsIntegrity_100_65_30_0_Dnf() {
        val lowSpeed = 180f / GameConstants.KMH_SCALE

        val firstHit = GameEngine.resolveCollision(GameConstants.INTEGRITY_FULL, lowSpeed)
        assertEquals(65, firstHit.newIntegrity)
        assertNull(firstHit.dnfResult)

        val secondHit = GameEngine.resolveCollision(firstHit.newIntegrity, lowSpeed)
        assertEquals(30, secondHit.newIntegrity)
        assertNull(secondHit.dnfResult)

        val thirdHit = GameEngine.resolveCollision(secondHit.newIntegrity, lowSpeed)
        assertEquals(0, thirdHit.newIntegrity)
        assertEquals(RaceResult.DNF_CHASSIS, thirdHit.dnfResult)

        // Direct helper check
        assertEquals(65, nextDamageIntegrity(100))
        assertEquals(30, nextDamageIntegrity(65))
        assertEquals(0, nextDamageIntegrity(30))
    }

    @Test
    fun moreDamage_reducesEffectiveMaxSpeed() {
        val fullSpeed = GameEngine.computeEffectiveMaxSpeed(Difficulty.MEDIUM, 100, isDrsActive = false)
        val lightDamageSpeed = GameEngine.computeEffectiveMaxSpeed(Difficulty.MEDIUM, 65, isDrsActive = false)
        val heavyDamageSpeed = GameEngine.computeEffectiveMaxSpeed(Difficulty.MEDIUM, 30, isDrsActive = false)
        val wreckedSpeed = GameEngine.computeEffectiveMaxSpeed(Difficulty.MEDIUM, 0, isDrsActive = false)

        assertTrue(fullSpeed > lightDamageSpeed)
        assertTrue(lightDamageSpeed > heavyDamageSpeed)
        assertEquals(0f, wreckedSpeed)
        assertEquals(1.00f, damageSpeedMultiplier(100))
        assertEquals(0.82f, damageSpeedMultiplier(65))
        assertEquals(0.62f, damageSpeedMultiplier(30))
    }

    @Test
    fun allDifficulties_share500KmhBaseMaxSpeed() {
        val easyMax = GameEngine.computeEffectiveMaxSpeed(Difficulty.EASY, 100, isDrsActive = false)
        val medMax  = GameEngine.computeEffectiveMaxSpeed(Difficulty.MEDIUM, 100, isDrsActive = false)
        val hardMax = GameEngine.computeEffectiveMaxSpeed(Difficulty.HARD, 100, isDrsActive = false)

        assertEquals(500f / GameConstants.KMH_SCALE, easyMax, 0.0001f)
        assertEquals(easyMax, medMax, 0.0001f)
        assertEquals(medMax, hardMax, 0.0001f)
    }

    @Test
    fun repairKit_restoresOneDamageTier() {
        assertEquals(65, previousDamageIntegrity(30))
        assertEquals(100, previousDamageIntegrity(65))
        assertEquals(100, previousDamageIntegrity(100))
    }

    @Test
    fun drsBoost_adds50KmhFromBaseSpeedWhenDrsIsActive() {
        val baseMax = GameEngine.computeEffectiveMaxSpeed(Difficulty.MEDIUM, 100, isDrsActive = false)
        val drsMax  = GameEngine.computeEffectiveMaxSpeed(Difficulty.MEDIUM, 100, isDrsActive = true)

        assertEquals(500f / GameConstants.KMH_SCALE, baseMax, 0.0001f)
        assertEquals(550f / GameConstants.KMH_SCALE, drsMax, 0.0001f)
    }

    @Test
    fun podiumResults_onlyP1IsVictory() {
        assertEquals(RaceResult.P1_VICTORY, GameEngine.resolveFinishResult(1))
        assertEquals(RaceResult.PODIUM, GameEngine.resolveFinishResult(2))
        assertEquals(RaceResult.PODIUM, GameEngine.resolveFinishResult(3))
        assertEquals(RaceResult.FINISHED_OUTSIDE_PODIUM, GameEngine.resolveFinishResult(4))
        assertEquals(RaceResult.FINISHED_OUTSIDE_PODIUM, GameEngine.resolveFinishResult(6))
    }
}
