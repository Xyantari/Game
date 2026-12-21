package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.PlayerProfile
import com.example.ui.theme.BiolumeCyan
import com.example.ui.theme.CoralPink
import com.example.ui.theme.CryoIce
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.MagmaOrange
import com.example.ui.theme.PearlGold
import com.example.ui.theme.ToxicLime
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

internal data class EffectiveTowerStats(
    val damage: Float,
    val range: Float,
    val fireRate: Float,
    val critChance: Float
)

internal object TowerCombatSystem {

    fun computeStats(
        tower: TowerInstance,
        tide: TidePhase,
        relics: Set<AbyssalRelic>,
        profile: PlayerProfile,
        overchargeActive: Boolean
    ): EffectiveTowerStats {
        var dmg = tower.type.baseDamage
        var range = tower.type.baseRange
        var rate = tower.type.baseFireRate
        var crit = 0f

        // Level scaling
        if (tower.level >= 2) {
            dmg *= 1.52f
            range *= 1.12f
            rate *= 1.15f
        }
        if (tower.level >= 3) {
            dmg *= 1.48f
            range *= 1.10f
            rate *= 1.14f
            when (tower.type) {
                TowerType.HARPOON_ANEMONE -> when (tower.branch) {
                    TowerBranch.BRANCH_A -> {
                        dmg *= 1.55f
                        range += 1.45f
                        rate *= 0.78f
                        crit += 0.30f
                    }
                    TowerBranch.BRANCH_B -> {
                        dmg *= 0.85f
                        rate *= 1.25f
                    }
                    TowerBranch.NONE -> Unit
                }
                TowerType.VOLTAIC_EEL -> when (tower.branch) {
                    TowerBranch.BRANCH_A -> {
                        range += 0.55f
                        rate *= 1.15f
                    }
                    TowerBranch.BRANCH_B -> {
                        dmg *= 1.25f
                        range += 0.45f
                        rate *= 1.35f
                    }
                    TowerBranch.NONE -> Unit
                }
                TowerType.MAELSTROM_SIPHON -> when (tower.branch) {
                    TowerBranch.BRANCH_A -> {
                        range += 0.45f
                        dmg *= 1.15f
                    }
                    TowerBranch.BRANCH_B -> {
                        dmg *= 1.50f
                        range += 0.35f
                    }
                    TowerBranch.NONE -> Unit
                }
                TowerType.CRYO_JELLY -> when (tower.branch) {
                    TowerBranch.BRANCH_A -> {
                        dmg *= 1.30f
                        range += 0.35f
                    }
                    TowerBranch.BRANCH_B -> {
                        dmg *= 1.10f
                        rate *= 1.18f
                    }
                    TowerBranch.NONE -> Unit
                }
                TowerType.MORTAR_CRAB -> when (tower.branch) {
                    TowerBranch.BRANCH_A -> {
                        dmg *= 1.25f
                        range += 0.5f
                    }
                    TowerBranch.BRANCH_B -> {
                        dmg *= 1.45f
                        rate *= 0.92f
                    }
                    TowerBranch.NONE -> Unit
                }
                TowerType.PEARL_FARM -> when (tower.branch) {
                    TowerBranch.BRANCH_B -> {
                        dmg = 34f
                        range = 3.2f
                        rate = 0.55f
                    }
                    else -> Unit
                }
                TowerType.RESONANCE_CORAL -> when (tower.branch) {
                    TowerBranch.BRANCH_B -> range += 1.1f
                    TowerBranch.BRANCH_A -> range += 0.35f
                    TowerBranch.NONE -> Unit
                }
            }
        }

        // Permanent Reef Lab damage bonus
        val labDmgMult = 1f + profile.lvlTowerDamage * 0.06f
        dmg *= labDmgMult

        // Tile bonuses
        if (tower.onVent) {
            val ventBonus = 0.25f + profile.lvlRelicMastery * 0.04f +
                if (AbyssalRelic.THERMAL_RESONANCE in relics) 0.30f else 0f
            dmg *= (1f + ventBonus)
            rate *= (1f + ventBonus * 0.55f)
            if (AbyssalRelic.THERMAL_RESONANCE in relics) {
                range *= 1.18f
            }
        }
        if (tower.onTidalFlat && tide == TidePhase.HIGH_TIDE) {
            range *= 1.20f
            if (tower.type == TowerType.VOLTAIC_EEL) {
                dmg *= 1.20f
            }
        }

        // Tide bonuses
        if (tower.type == TowerType.VOLTAIC_EEL) {
            dmg *= tide.eelDamageMult
        }
        if (tide == TidePhase.HIGH_TIDE && AbyssalRelic.TIDAL_FURY in relics) {
            dmg *= 1.30f
            rate *= 1.30f
        }

        // Resonance Coral tether bonuses
        if (tower.buffedByCoral) {
            rate *= (1f + tower.coralSpeedBonus)
            range *= (1f + tower.coralRangeBonus)
            if (tower.coralSpeedBonus >= 0.38f) {
                crit += 0.20f
            }
        }

        // Active Commander Ability: Biolume Overcharge
        if (overchargeActive) {
            rate *= 1.65f
            dmg *= 1.20f
        }

        return EffectiveTowerStats(
            damage = dmg,
            range = range,
            fireRate = rate.coerceAtLeast(0.15f),
            critChance = crit.coerceAtMost(0.75f)
        )
    }

    fun selectTarget(
        tower: TowerInstance,
        range: Float,
        monsters: List<MonsterInstance>,
        canHitCloaked: Boolean
    ): MonsterInstance? {
        val tx = tower.col + 0.5f
        val ty = tower.row + 0.5f
        val candidates = monsters.filter { m ->
            if (m.hp <= 0f || m.isSubmerged) return@filter false
            if (!canHitCloaked && !m.isVisibleToNormalTowers) return@filter false
            hypot(m.x - tx, m.y - ty) <= range
        }
        if (candidates.isEmpty()) return null
        return when (tower.priority) {
            TargetPriority.FIRST -> candidates.maxByOrNull { it.distance }
            TargetPriority.STRONG -> candidates.maxByOrNull { it.hp + it.shield }
            TargetPriority.CLOSE -> candidates.minByOrNull { hypot(it.x - tx, it.y - ty) }
            TargetPriority.WEAK -> candidates.minByOrNull { it.hp + it.shield }
        }
    }

    fun updateSynergiesAndDetection(
        towers: MutableList<TowerInstance>,
        monsters: MutableList<MonsterInstance>,
        relics: Set<AbyssalRelic>
    ): List<SynergyBeam> {
        val beams = mutableListOf<SynergyBeam>()
        // Reset coral buff flags
        for (i in towers.indices) {
            towers[i] = towers[i].copy(
                buffedByCoral = false,
                coralSpeedBonus = 0f,
                coralRangeBonus = 0f
            )
        }

        val overlink = AbyssalRelic.CORAL_OVERLINK in relics
        val corals = towers.filter { it.type == TowerType.RESONANCE_CORAL }
        for (coral in corals) {
            val cx = coral.col + 0.5f
            val cy = coral.row + 0.5f
            val baseLinkRange = coral.type.baseRange +
                (if (coral.level >= 2) 0.35f else 0f) +
                (if (coral.branch == TowerBranch.BRANCH_B) 1.15f else 0f) +
                (if (overlink) 0.6f else 0f)

            val speedBonus = (when {
                coral.branch == TowerBranch.BRANCH_A -> 0.40f
                coral.level >= 2 -> 0.28f
                else -> 0.22f
            }) + (if (overlink) 0.20f else 0f)

            val rangeBonus = if (coral.level >= 2) 0.20f else 0.15f

            for (i in towers.indices) {
                val other = towers[i]
                if (other.id == coral.id || other.type == TowerType.RESONANCE_CORAL) continue
                val dist = hypot((other.col - coral.col).toFloat(), (other.row - coral.row).toFloat())
                if (dist <= baseLinkRange) {
                    towers[i] = other.copy(
                        buffedByCoral = true,
                        coralSpeedBonus = maxOf(other.coralSpeedBonus, speedBonus),
                        coralRangeBonus = maxOf(other.coralRangeBonus, rangeBonus)
                    )
                    beams += SynergyBeam(
                        fromX = cx,
                        fromY = cy,
                        toX = other.col + 0.5f,
                        toY = other.row + 0.5f,
                        color = if (coral.branch == TowerBranch.BRANCH_A) PearlGold else KelpEmerald
                    )
                }
            }

            // Reveal cloaked monsters in detection radius
            val detectRange = baseLinkRange + 0.45f
            for (mi in monsters.indices) {
                val m = monsters[mi]
                if (m.type.isCloaked && hypot(m.x - cx, m.y - cy) <= detectRange) {
                    monsters[mi] = m.copy(revealedTimer = maxOf(m.revealedTimer, 2.2f))
                }
            }
        }
        return beams
    }

    fun applyDamageToMonster(
        monster: MonsterInstance,
        rawDamage: Float,
        ignoreArmor: Boolean,
        shieldMultiplier: Float,
        relics: Set<AbyssalRelic>,
        isBossBonusRelic: Boolean
    ): Pair<MonsterInstance, Float> {
        var dmg = rawDamage
        if (isBossBonusRelic && (monster.type.isBoss || monster.type == MonsterType.TRENCH_JUGGERNAUT)) {
            dmg *= 1.40f
        }
        if (monster.brittleTimer > 0f) {
            val brittleMult = if (AbyssalRelic.CRYO_SHATTER in relics) 1.55f else 1.30f
            dmg *= brittleMult
        }
        val effectiveArmor = if (ignoreArmor) {
            0f
        } else {
            val shred = if (monster.armorShredTimer > 0f) 0.35f else 0f
            (monster.type.armor - shred).coerceIn(0f, 0.75f)
        }
        dmg *= (1f - effectiveArmor)

        var remainingShield = monster.shield
        var remainingHp = monster.hp
        var totalDealt = 0f

        if (remainingShield > 0f) {
            val shieldDmg = dmg * shieldMultiplier
            if (shieldDmg >= remainingShield) {
                val overflow = (shieldDmg - remainingShield) / shieldMultiplier
                totalDealt += remainingShield
                remainingShield = 0f
                val hpHit = overflow.coerceAtMost(remainingHp)
                remainingHp -= hpHit
                totalDealt += hpHit
            } else {
                remainingShield -= shieldDmg
                totalDealt += shieldDmg
            }
        } else {
            val hpHit = dmg.coerceAtMost(remainingHp)
            remainingHp -= hpHit
            totalDealt += hpHit
        }

        return monster.copy(hp = remainingHp.coerceAtLeast(0f), shield = remainingShield.coerceAtLeast(0f)) to totalDealt
    }

    fun angleBetween(fromX: Float, fromY: Float, toX: Float, toY: Float): Float =
        atan2(toY - fromY, toX - fromX)

    fun rollCrit(critChance: Float): Boolean =
        critChance > 0f && Random.nextFloat() < critChance

    fun colorForTowerAttack(type: TowerType, branch: TowerBranch): Color = when (type) {
        TowerType.HARPOON_ANEMONE -> if (branch == TowerBranch.BRANCH_A) PearlGold else CoralPink
        TowerType.VOLTAIC_EEL -> if (branch == TowerBranch.BRANCH_B) Color(0xFFFF6EC7) else BiolumeCyan
        TowerType.MAELSTROM_SIPHON -> Color(0xFF38BDF8)
        TowerType.PEARL_FARM -> PearlGold
        TowerType.CRYO_JELLY -> if (branch == TowerBranch.BRANCH_B) ToxicLime else CryoIce
        TowerType.MORTAR_CRAB -> MagmaOrange
        TowerType.RESONANCE_CORAL -> KelpEmerald
    }
}
