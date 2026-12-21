package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.DifficultyTier
import com.example.data.ReefMapId

data class TowerInstance(
    val id: Int,
    val type: TowerType,
    val col: Int,
    val row: Int,
    val level: Int = 1,
    val branch: TowerBranch = TowerBranch.NONE,
    val priority: TargetPriority = TargetPriority.FIRST,
    val cooldown: Float = 0f,
    val angleRad: Float = 0f,
    val totalInvested: Int = type.cost,
    val totalDamageDealt: Float = 0f,
    val totalEssenceFarmed: Int = 0,
    val totalPearlsFarmed: Int = 0,
    val shotCounter: Int = 0,
    val lockedTargetId: Int? = null,
    val beamRampStacks: Float = 0f,
    val buffedByCoral: Boolean = false,
    val coralSpeedBonus: Float = 0f,
    val coralRangeBonus: Float = 0f,
    val onVent: Boolean = false,
    val onTidalFlat: Boolean = false
)

data class MonsterInstance(
    val id: Int,
    val type: MonsterType,
    val pathIndex: Int,
    val distance: Float,
    val x: Float,
    val y: Float,
    val hp: Float,
    val maxHp: Float,
    val shield: Float,
    val maxShield: Float,
    val toxinStacks: Float = 0f,
    val toxinTimer: Float = 0f,
    val chillTimer: Float = 0f,
    val brittleTimer: Float = 0f,
    val freezeTimer: Float = 0f,
    val boilTimer: Float = 0f,
    val armorShredTimer: Float = 0f,
    val revealedTimer: Float = 0f,
    val diveTimer: Float = 0f,
    val diveCooldown: Float = 5.5f,
    val bossAbilityCooldown: Float = 6.5f,
    val speedAuraTimer: Float = 0f
) {
    val isSubmerged: Boolean get() = diveTimer > 0f
    val isVisibleToNormalTowers: Boolean get() = !isSubmerged && (!type.isCloaked || revealedTimer > 0f)
}

data class ProjectileInstance(
    val id: Int,
    val startX: Float,
    val startY: Float,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val targetId: Int?,
    val progress: Float,
    val speed: Float,
    val damage: Float,
    val sourceTowerId: Int,
    val towerType: TowerType,
    val branch: TowerBranch,
    val splashRadius: Float = 0f,
    val isCrit: Boolean = false,
    val isFreezeShot: Boolean = false,
    val color: Color
)

data class HazardZone(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float,
    val remainingSec: Float,
    val maxSec: Float,
    val dps: Float,
    val percentHpDps: Float,
    val isLava: Boolean,
    val sourceTowerId: Int
)

data class DriftPearl(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val lifeSec: Float,
    val maxLifeSec: Float,
    val essenceValue: Int,
    val pearlValue: Int
)

data class LightningArc(
    val points: List<Pair<Float, Float>>,
    val color: Color,
    val remainingSec: Float,
    val maxSec: Float = 0.22f
)

data class VortexPulse(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val remainingSec: Float,
    val maxSec: Float = 0.45f,
    val color: Color
)

data class FloatingText(
    val id: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val remainingSec: Float,
    val maxSec: Float = 1.0f
)

data class SynergyBeam(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val color: Color
)

enum class GamePhase {
    PREPARING,
    WAVE_ACTIVE,
    RELIC_CHOICE,
    VICTORY,
    DEFEAT
}

data class GameUiState(
    val mapId: ReefMapId = ReefMapId.CANYON,
    val difficulty: DifficultyTier = DifficultyTier.STANDARD,
    val phase: GamePhase = GamePhase.PREPARING,
    val endlessMode: Boolean = false,
    val waveNumber: Int = 1,
    val nextWaveTitle: String = "",
    val nextWaveHint: String = "",
    val isNextWaveBoss: Boolean = false,
    val tidePhase: TidePhase = TidePhase.SLACK_WATER,
    val essence: Int = 220,
    val pearlsFarmed: Int = 0,
    val coreHp: Int = 20,
    val maxCoreHp: Int = 20,
    val monstersKilled: Int = 0,
    val score: Int = 0,
    val speedMultiplier: Int = 1,
    val paused: Boolean = false,
    val autoWave: Boolean = false,
    val timeSec: Float = 0f,
    val overchargeTimer: Float = 0f,
    val abilityCooldowns: Map<AbilityType, Float> = AbilityType.entries.associateWith { 0f },
    val activeRelics: List<AbyssalRelic> = emptyList(),
    val relicOptions: List<AbyssalRelic> = emptyList(),
    val relicRerollsLeft: Int = 1,
    val selectedBuildTower: TowerType? = TowerType.HARPOON_ANEMONE,
    val selectedTowerId: Int? = null,
    val selectedTile: GridPoint? = null,
    val towers: List<TowerInstance> = emptyList(),
    val monsters: List<MonsterInstance> = emptyList(),
    val projectiles: List<ProjectileInstance> = emptyList(),
    val hazards: List<HazardZone> = emptyList(),
    val driftPearls: List<DriftPearl> = emptyList(),
    val lightningArcs: List<LightningArc> = emptyList(),
    val vortexPulses: List<VortexPulse> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val synergyBeams: List<SynergyBeam> = emptyList(),
    val bannerMessage: String? = null,
    val rewardSaved: Boolean = false
)
