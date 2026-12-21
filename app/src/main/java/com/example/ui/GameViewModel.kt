package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DifficultyTier
import com.example.data.PlayerProfile
import com.example.data.ReefMapId
import com.example.game.AbilityType
import com.example.game.AbyssalRelic
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.TowerBranch
import com.example.game.TowerInstance
import com.example.game.TowerType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameViewModel : ViewModel() {

    private var engine: GameEngine? = null
    private var loopJob: Job? = null
    private var persistedForCurrentRun = false
    private var onRunFinishedCallback: (suspend (GameUiState) -> Unit)? = null

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun startNewExpedition(
        mapId: ReefMapId,
        difficulty: DifficultyTier,
        profile: PlayerProfile,
        onPersistRun: suspend (GameUiState) -> Unit
    ) {
        stopLoop()
        persistedForCurrentRun = false
        onRunFinishedCallback = onPersistRun
        val newEngine = GameEngine(mapId, difficulty, profile)
        engine = newEngine
        _uiState.value = newEngine.toUiState()
        startLoop()
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val now = System.nanoTime()
                val dt = ((now - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastTimeNs = now

                val eng = engine ?: break
                eng.step(dt)
                val snapshot = eng.toUiState()
                _uiState.value = snapshot

                if (!persistedForCurrentRun && (snapshot.phase == GamePhase.VICTORY || snapshot.phase == GamePhase.DEFEAT)) {
                    persistedForCurrentRun = true
                    persistSnapshot(snapshot)
                }
            }
        }
    }

    private fun persistSnapshot(snapshot: GameUiState) {
        val cb = onRunFinishedCallback ?: return
        viewModelScope.launch {
            cb(snapshot)
            engine?.markRewardSaved()
            engine?.let { _uiState.value = it.toUiState() }
        }
    }

    fun finishAndRetreat() {
        val snapshot = engine?.toUiState()
        if (snapshot != null && !persistedForCurrentRun && (snapshot.pearlsFarmed > 0 || snapshot.monstersKilled > 0)) {
            persistedForCurrentRun = true
            persistSnapshot(snapshot)
        }
        stopLoop()
    }

    fun continueEndlessMode() {
        val eng = engine ?: return
        // Allow saving final endless progress later when defeated/exiting
        persistedForCurrentRun = false
        eng.continueEndless()
        _uiState.value = eng.toUiState()
    }

    fun onBoardTap(worldX: Float, worldY: Float) {
        engine?.let {
            it.handleBoardTap(worldX, worldY)
            _uiState.value = it.toUiState()
        }
    }

    fun selectBuildTower(type: TowerType?) {
        engine?.let {
            it.selectBuildTower(type)
            _uiState.value = it.toUiState()
        }
    }

    fun upgradeSelectedTower() {
        engine?.let {
            it.upgradeSelectedTowerToLv2()
            _uiState.value = it.toUiState()
        }
    }

    fun specializeSelectedTower(branch: TowerBranch) {
        engine?.let {
            it.specializeSelectedTower(branch)
            _uiState.value = it.toUiState()
        }
    }

    fun cyclePriority() {
        engine?.let {
            it.cycleSelectedTowerPriority()
            _uiState.value = it.toUiState()
        }
    }

    fun sellSelectedTower() {
        engine?.let {
            it.sellSelectedTower()
            _uiState.value = it.toUiState()
        }
    }

    fun startNextWave() {
        engine?.let {
            it.startNextWave()
            _uiState.value = it.toUiState()
        }
    }

    fun triggerAbility(ability: AbilityType) {
        engine?.let {
            it.triggerAbility(ability)
            _uiState.value = it.toUiState()
        }
    }

    fun chooseRelic(relic: AbyssalRelic) {
        engine?.let {
            it.chooseRelic(relic)
            _uiState.value = it.toUiState()
        }
    }

    fun rerollRelics() {
        engine?.let {
            it.rerollRelics()
            _uiState.value = it.toUiState()
        }
    }

    fun togglePause() {
        engine?.let {
            it.togglePause()
            _uiState.value = it.toUiState()
        }
    }

    fun toggleSpeed() {
        engine?.let {
            it.toggleSpeed()
            _uiState.value = it.toUiState()
        }
    }

    fun toggleAutoWave() {
        engine?.let {
            it.toggleAutoWave()
            _uiState.value = it.toUiState()
        }
    }

    fun upgradeCostFor(tower: TowerInstance): Int =
        engine?.getUpgradeToLv2Cost(tower) ?: tower.type.upgradeToLv2Cost()

    fun branchCostFor(tower: TowerInstance, branch: TowerBranch): Int =
        engine?.getBranchCost(tower, branch)
            ?: if (branch == TowerBranch.BRANCH_A) tower.type.branchA.cost else tower.type.branchB.cost

    fun stopLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopLoop()
    }
}
