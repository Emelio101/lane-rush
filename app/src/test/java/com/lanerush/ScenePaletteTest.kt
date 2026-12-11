package com.lanerush

import com.lanerush.domain.model.RaceTimeOfDay
import com.lanerush.ui.screens.game.ScenePalettes
import com.lanerush.ui.screens.game.resolveScenePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenePaletteTest {

    @Test
    fun staticModesIgnoreProgress() {
        assertEquals(ScenePalettes.Day, resolveScenePalette(RaceTimeOfDay.DAY, 0f))
        assertEquals(ScenePalettes.Day, resolveScenePalette(RaceTimeOfDay.DAY, 0.9f))

        assertEquals(ScenePalettes.Sunset, resolveScenePalette(RaceTimeOfDay.SUNSET, 0f))
        assertEquals(ScenePalettes.Sunset, resolveScenePalette(RaceTimeOfDay.SUNSET, 0.8f))

        assertEquals(ScenePalettes.Night, resolveScenePalette(RaceTimeOfDay.NIGHT, 0f))
        assertEquals(ScenePalettes.Night, resolveScenePalette(RaceTimeOfDay.NIGHT, 0.5f))
    }

    @Test
    fun dynamicModeTransitionsDayToSunsetToNight() {
        assertEquals(ScenePalettes.Day, resolveScenePalette(RaceTimeOfDay.DYNAMIC, 0.0f))
        assertEquals(ScenePalettes.Day, resolveScenePalette(RaceTimeOfDay.DYNAMIC, 0.15f))
        assertEquals(ScenePalettes.Sunset, resolveScenePalette(RaceTimeOfDay.DYNAMIC, 0.50f))
        assertEquals(ScenePalettes.Night, resolveScenePalette(RaceTimeOfDay.DYNAMIC, 0.85f))
        assertEquals(ScenePalettes.Night, resolveScenePalette(RaceTimeOfDay.DYNAMIC, 1.0f))
    }

    @Test
    fun dynamicModeClampsOutOfRangeProgressAndKeepsAlphasBounded() {
        assertEquals(ScenePalettes.Day, resolveScenePalette(RaceTimeOfDay.DYNAMIC, -0.5f))
        assertEquals(ScenePalettes.Night, resolveScenePalette(RaceTimeOfDay.DYNAMIC, 1.5f))

        val midMorning = resolveScenePalette(RaceTimeOfDay.DYNAMIC, 0.325f)
        assertTrue(midMorning.headlightBeamAlpha in 0f..1f)
        assertTrue(midMorning.underglowAlpha in 0f..1f)
        assertTrue(midMorning.headlightBeamAlpha > ScenePalettes.Day.headlightBeamAlpha)
        assertTrue(midMorning.headlightBeamAlpha < ScenePalettes.Sunset.headlightBeamAlpha)
    }
}
