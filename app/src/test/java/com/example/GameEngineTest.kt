package com.example

import com.example.data.DifficultyTier
import com.example.data.PlayerProfile
import com.example.data.ReefMapId
import com.example.game.AbilityType
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.TowerBranch
import com.example.game.TowerType
import com.example.game.WaveGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun `wave 1 can be cleared with starting harpoon and eel towers and awards pearls`() {
        val profile = PlayerProfile(userId = "test_uid", pearls = 15L)
        val engine = GameEngine(ReefMapId.CANYON, DifficultyTier.STANDARD, profile)

        // Build Harpoon Anemone on a vent tile (4,3) and a Pearl Farm on (4,6)
        engine.selectBuildTower(TowerType.HARPOON_ANEMONE)
        engine.handleBoardTap(4.5f, 3.5f)
        engine.selectBuildTower(TowerType.PEARL_FARM)
        engine.handleBoardTap(4.5f, 6.5f)

        val stateAfterBuild = engine.toUiState()
        assertEquals(2, stateAfterBuild.towers.size)
        assertTrue(stateAfterBuild.towers.all { it.onVent })

        engine.startNextWave()
        assertEquals(GamePhase.WAVE_ACTIVE, engine.toUiState().phase)

        // Simulate up to 60 seconds of combat
        var ticks = 0
        while (engine.toUiState().phase == GamePhase.WAVE_ACTIVE && ticks < 3600) {
            engine.step(0.03f)
            ticks++
        }

        val finalState = engine.toUiState()
        assertEquals(GamePhase.PREPARING, finalState.phase)
        assertEquals(2, finalState.waveNumber)
        assertTrue("Expected farmed pearls > 0", finalState.pearlsFarmed > 0)
        assertTrue("Expected kills >= 9", finalState.monstersKilled >= 9)
        assertTrue("Expected core HP intact", finalState.coreHp > 0)
    }

    @Test
    fun `tower upgrade and branch specialization work with abilities`() {
        val profile = PlayerProfile(userId = "test_uid", lvlStartEssence = 10L)
        val engine = GameEngine(ReefMapId.TWIN, DifficultyTier.HARD, profile)

        engine.selectBuildTower(TowerType.VOLTAIC_EEL)
        engine.handleBoardTap(4.5f, 2.5f)
        engine.upgradeSelectedTowerToLv2()
        engine.specializeSelectedTower(TowerBranch.BRANCH_A)

        val tower = engine.toUiState().towers.single()
        assertEquals(3, tower.level)
        assertEquals(TowerBranch.BRANCH_A, tower.branch)

        val prevTide = engine.toUiState().tidePhase
        engine.triggerAbility(AbilityType.TIDE_SHIFT)
        assertEquals(prevTide.next(), engine.toUiState().tidePhase)
        assertEquals(2, engine.toUiState().driftPearls.size)
    }

    @Test
    fun `wave generator scales smoothly into endless mode`() {
        for (w in 1..22) {
            val plan = WaveGenerator.generateWave(w, pathCount = 2)
            assertTrue("Wave $w should have spawns", plan.entries.isNotEmpty())
            assertEquals(w % 5 == 0, plan.isBossWave)
        }
    }
}
