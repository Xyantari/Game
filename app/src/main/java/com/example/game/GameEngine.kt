package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.DifficultyTier
import com.example.data.PlayerProfile
import com.example.data.ReefMapId
import com.example.ui.theme.BiolumeCyan
import com.example.ui.theme.CoralPink
import com.example.ui.theme.CryoIce
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.MagmaOrange
import com.example.ui.theme.PearlGold
import com.example.ui.theme.ToxicLime
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

class GameEngine(
    val mapId: ReefMapId,
    val difficulty: DifficultyTier,
    val profile: PlayerProfile
) {
    val mapDef: ReefMapDefinition = ReefMaps.byId(mapId)

    private var nextEntityId = 1
    private var phase = GamePhase.PREPARING
    private var endlessMode = false
    private var waveNumber = 1
    private var currentWavePlan = WaveGenerator.generateWave(1, mapDef.paths.size)
    private var tidePhase = currentWavePlan.tidePhase

    private val maxCoreHp = 20 + profile.lvlCoreHp.toInt() * 3
    private var coreHp = maxCoreHp
    private var essence = ((225 + profile.lvlStartEssence.toInt() * 30) * difficulty.essenceMultiplier).roundToInt()
    private var pearlsFarmed = 0
    private var monstersKilled = 0
    private var score = 0
    private var speedMultiplier = 1
    private var paused = false
    private var autoWave = false
    private var timeSec = 0f
    private var overchargeTimer = 0f
    private var bannerMessage: String? = null
    private var bannerTimer = 0f
    private var rewardSaved = false

    private val abilityCooldowns = AbilityType.entries.associateWith { 0f }.toMutableMap()
    private val activeRelics = mutableListOf<AbyssalRelic>()
    private var relicOptions = emptyList<AbyssalRelic>()
    private var relicRerollsLeft = 1 + profile.lvlRelicMastery.toInt() / 2

    private var selectedBuildTower: TowerType? = TowerType.HARPOON_ANEMONE
    private var selectedTowerId: Int? = null
    private var selectedTile: GridPoint? = null

    private val spawnQueue = ArrayDeque<SpawnEntry>()
    private var spawnTimer = 0f
    private var driftPearlSpawnTimer = 5.5f
    private var autoWaveDelay = 0f

    private val towers = mutableListOf<TowerInstance>()
    private val monsters = mutableListOf<MonsterInstance>()
    private val projectiles = mutableListOf<ProjectileInstance>()
    private val hazards = mutableListOf<HazardZone>()
    private val driftPearls = mutableListOf<DriftPearl>()
    private val lightningArcs = mutableListOf<LightningArc>()
    private val vortexPulses = mutableListOf<VortexPulse>()
    private val floatingTexts = mutableListOf<FloatingText>()
    private var synergyBeams = emptyList<SynergyBeam>()

    fun markRewardSaved() {
        rewardSaved = true
    }

    fun getBuildCost(type: TowerType, col: Int, row: Int): Int {
        val tile = mapDef.tileAt(col, row)
        val discount = if (tile == TileType.TIDAL_FLAT) tidePhase.buildDiscountOnFlats else 0f
        return (type.cost * (1f - discount)).roundToInt()
    }

    fun getUpgradeToLv2Cost(tower: TowerInstance): Int {
        val labDiscount = (profile.lvlUpgradeDiscount.toInt() * 0.03f).coerceAtMost(0.35f)
        return (tower.type.upgradeToLv2Cost() * (1f - labDiscount)).roundToInt()
    }

    fun getBranchCost(tower: TowerInstance, branch: TowerBranch): Int {
        val base = if (branch == TowerBranch.BRANCH_A) tower.type.branchA.cost else tower.type.branchB.cost
        val labDiscount = (profile.lvlUpgradeDiscount.toInt() * 0.03f).coerceAtMost(0.35f)
        return (base * (1f - labDiscount)).roundToInt()
    }

    fun selectBuildTower(type: TowerType?) {
        selectedBuildTower = type
        if (type != null) {
            selectedTowerId = null
        }
    }

    fun togglePause() {
        paused = !paused
    }

    fun toggleSpeed() {
        speedMultiplier = if (speedMultiplier == 1) 2 else 1
    }

    fun toggleAutoWave() {
        autoWave = !autoWave
    }

    fun handleBoardTap(worldX: Float, worldY: Float) {
        if (phase == GamePhase.VICTORY || phase == GamePhase.DEFEAT || phase == GamePhase.RELIC_CHOICE) return

        // 1. Check if player tapped a glowing Drift Pearl first (generous tap radius!)
        val hitPearlIdx = driftPearls.indexOfFirst { hypot(it.x - worldX, it.y - worldY) <= 0.95f }
        if (hitPearlIdx >= 0) {
            val dp = driftPearls.removeAt(hitPearlIdx)
            essence += dp.essenceValue
            pearlsFarmed += dp.pearlValue
            score += 120
            addFloatingText(dp.x, dp.y - 0.2f, "+${dp.essenceValue}💧 +${dp.pearlValue}🦪", PearlGold)
            return
        }

        val col = floor(worldX).toInt()
        val row = floor(worldY).toInt()
        if (col !in 0 until mapDef.cols || row !in 0 until mapDef.rows) return

        // 2. Existing tower selection
        val existingTower = towers.firstOrNull { it.col == col && it.row == row }
        if (existingTower != null) {
            selectedTowerId = existingTower.id
            selectedTile = GridPoint(col, row)
            selectedBuildTower = null
            return
        }

        // 3. Build on buildable tile
        val tile = mapDef.tileAt(col, row)
        if (tile == TileType.REEF || tile == TileType.VENT || tile == TileType.TIDAL_FLAT) {
            val buildType = selectedBuildTower
            if (buildType != null) {
                val cost = getBuildCost(buildType, col, row)
                if (essence >= cost) {
                    essence -= cost
                    val newTower = TowerInstance(
                        id = nextEntityId++,
                        type = buildType,
                        col = col,
                        row = row,
                        totalInvested = cost,
                        onVent = tile == TileType.VENT,
                        onTidalFlat = tile == TileType.TIDAL_FLAT
                    )
                    towers += newTower
                    selectedTowerId = newTower.id
                    selectedTile = GridPoint(col, row)
                    synergyBeams = TowerCombatSystem.updateSynergiesAndDetection(towers, monsters, activeRelics.toSet())
                    val tileTag = when (tile) {
                        TileType.VENT -> " · ИСТОЧНИК!"
                        TileType.TIDAL_FLAT -> if (tidePhase == TidePhase.LOW_TIDE) " · -20%" else ""
                        else -> ""
                    }
                    addFloatingText(col + 0.5f, row + 0.2f, "-${cost}💧$tileTag", BiolumeCyan)
                } else {
                    showBanner("Не хватает Эссенции: нужно $cost💧")
                }
            } else {
                selectedTowerId = null
                selectedTile = GridPoint(col, row)
            }
        } else {
            selectedTowerId = null
            selectedTile = null
        }
    }

    fun upgradeSelectedTowerToLv2() {
        val idx = towers.indexOfFirst { it.id == selectedTowerId }
        if (idx < 0) return
        val tower = towers[idx]
        if (tower.level != 1) return
        val cost = getUpgradeToLv2Cost(tower)
        if (essence < cost) {
            showBanner("Нужно $cost💧 для улучшения")
            return
        }
        essence -= cost
        towers[idx] = tower.copy(level = 2, totalInvested = tower.totalInvested + cost)
        synergyBeams = TowerCombatSystem.updateSynergiesAndDetection(towers, monsters, activeRelics.toSet())
        addFloatingText(tower.col + 0.5f, tower.row + 0.1f, "УР. 2 ▲", PearlGold)
    }

    fun specializeSelectedTower(branch: TowerBranch) {
        val idx = towers.indexOfFirst { it.id == selectedTowerId }
        if (idx < 0) return
        val tower = towers[idx]
        if (tower.level != 2 || branch == TowerBranch.NONE) return
        val cost = getBranchCost(tower, branch)
        if (essence < cost) {
            showBanner("Нужно $cost💧 для специализации")
            return
        }
        essence -= cost
        towers[idx] = tower.copy(
            level = 3,
            branch = branch,
            totalInvested = tower.totalInvested + cost
        )
        synergyBeams = TowerCombatSystem.updateSynergiesAndDetection(towers, monsters, activeRelics.toSet())
        val label = if (branch == TowerBranch.BRANCH_A) tower.type.branchA.title else tower.type.branchB.title
        addFloatingText(tower.col + 0.5f, tower.row + 0.1f, "★ $label", PearlGold)
    }

    fun cycleSelectedTowerPriority() {
        val idx = towers.indexOfFirst { it.id == selectedTowerId }
        if (idx < 0) return
        val tower = towers[idx]
        towers[idx] = tower.copy(priority = tower.priority.next())
    }

    fun sellSelectedTower() {
        val idx = towers.indexOfFirst { it.id == selectedTowerId }
        if (idx < 0) return
        val tower = towers.removeAt(idx)
        val refund = (tower.totalInvested * 0.72f).roundToInt()
        essence += refund
        selectedTowerId = null
        synergyBeams = TowerCombatSystem.updateSynergiesAndDetection(towers, monsters, activeRelics.toSet())
        addFloatingText(tower.col + 0.5f, tower.row + 0.3f, "+${refund}💧", KelpEmerald)
    }

    fun startNextWave() {
        if (phase != GamePhase.PREPARING) return
        currentWavePlan = WaveGenerator.generateWave(waveNumber, mapDef.paths.size)
        tidePhase = currentWavePlan.tidePhase
        spawnQueue.clear()
        spawnQueue.addAll(currentWavePlan.entries)
        spawnTimer = 0.25f
        phase = GamePhase.WAVE_ACTIVE
        showBanner("Волна $waveNumber: ${currentWavePlan.title}")
    }

    fun chooseRelic(relic: AbyssalRelic) {
        if (phase != GamePhase.RELIC_CHOICE) return
        activeRelics += relic
        relicOptions = emptyList()
        if (relic == AbyssalRelic.EMERGENCY_SHELL) {
            coreHp = (coreHp + 5).coerceAtMost(maxCoreHp + 5)
            essence += 120
            addFloatingText(4.5f, 5.5f, "+5 HP  +120💧", KelpEmerald)
        }
        synergyBeams = TowerCombatSystem.updateSynergiesAndDetection(towers, monsters, activeRelics.toSet())
        phase = GamePhase.PREPARING
        showBanner("Реликвия: ${relic.title}")
    }

    fun rerollRelics() {
        if (phase != GamePhase.RELIC_CHOICE || relicRerollsLeft <= 0) return
        relicRerollsLeft--
        val pool = AbyssalRelic.entries.filter { it !in activeRelics }.shuffled()
        relicOptions = pool.take(3)
    }

    fun continueEndless() {
        if (phase != GamePhase.VICTORY) return
        endlessMode = true
        waveNumber++
        currentWavePlan = WaveGenerator.generateWave(waveNumber, mapDef.paths.size)
        tidePhase = currentWavePlan.tidePhase
        phase = GamePhase.PREPARING
        showBanner("Бесконечная Бездна открыта! Жемчуг x1.5!")
    }

    fun triggerAbility(ability: AbilityType) {
        if (phase != GamePhase.WAVE_ACTIVE && phase != GamePhase.PREPARING) return
        val remaining = abilityCooldowns[ability] ?: 0f
        if (remaining > 0f) return

        val cdReduction = (profile.lvlAbilityPower.toInt() * 0.05f).coerceAtMost(0.45f)
        val powerScale = 1f + profile.lvlAbilityPower.toInt() * 0.12f
        abilityCooldowns[ability] = ability.baseCooldownSec * (1f - cdReduction)

        when (ability) {
            AbilityType.TIDAL_UNDERTOW -> {
                vortexPulses += VortexPulse(4.5f, 6.0f, 6.5f, 0.6f, 0.6f, BiolumeCyan)
                val relicsSet = activeRelics.toSet()
                for (i in monsters.indices) {
                    val m = monsters[i]
                    if (m.hp <= 0f) continue
                    val pushBack = if (m.type.knockbackImmune) 0.35f else 2.2f * powerScale
                    val newDist = (m.distance - pushBack).coerceAtLeast(0f)
                    val (nx, ny) = positionOnPath(m.pathIndex, newDist)
                    val (damaged, _) = TowerCombatSystem.applyDamageToMonster(
                        m.copy(distance = newDist, x = nx, y = ny, freezeTimer = maxOf(m.freezeTimer, 2.2f)),
                        rawDamage = (42f + waveNumber * 12f) * powerScale,
                        ignoreArmor = true,
                        shieldMultiplier = 1.4f,
                        relics = relicsSet,
                        isBossBonusRelic = false
                    )
                    monsters[i] = damaged
                }
                processDeadMonsters()
                showBanner("Цунами-Откат отбросил орду!")
            }
            AbilityType.BIOLUME_OVERCHARGE -> {
                overchargeTimer = 6.0f * powerScale
                showBanner("Био-Перегрузка: +65% скорости атаки!")
            }
            AbilityType.TIDE_SHIFT -> {
                tidePhase = tidePhase.next()
                repeat(2) { spawnDriftPearl() }
                showBanner("Прилив изменён: ${tidePhase.title}! +2 жемчужины в течении")
            }
        }
    }

    fun step(rawDt: Float) {
        if (paused || phase == GamePhase.VICTORY || phase == GamePhase.DEFEAT || phase == GamePhase.RELIC_CHOICE) {
            return
        }
        val dt = (rawDt * speedMultiplier).coerceAtMost(0.06f)
        timeSec += dt

        if (bannerTimer > 0f) {
            bannerTimer -= rawDt
            if (bannerTimer <= 0f) bannerMessage = null
        }

        if (overchargeTimer > 0f) {
            overchargeTimer = (overchargeTimer - dt).coerceAtLeast(0f)
        }

        AbilityType.entries.forEach { ab ->
            val cd = abilityCooldowns[ab] ?: 0f
            if (cd > 0f) abilityCooldowns[ab] = (cd - dt).coerceAtLeast(0f)
        }

        updateVisualEffects(dt)

        if (phase == GamePhase.PREPARING) {
            if (autoWave && waveNumber > 1) {
                autoWaveDelay -= dt
                if (autoWaveDelay <= 0f) {
                    startNextWave()
                }
            }
            return
        }

        // WAVE_ACTIVE simulation
        val relicsSet = activeRelics.toSet()

        // 1. Spawn queued monsters
        if (spawnQueue.isNotEmpty()) {
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                val entry = spawnQueue.removeFirst()
                spawnMonster(entry.monsterType, entry.pathIndex, entry.hpScale)
                spawnTimer = spawnQueue.firstOrNull()?.delaySec ?: 0f
            }
        }

        // 2. Spawn tappable Drift Pearls periodically (faster in High Tide / Pearl Magnet!)
        driftPearlSpawnTimer -= dt
        if (driftPearlSpawnTimer <= 0f) {
            spawnDriftPearl()
            val baseInterval = if (tidePhase == TidePhase.HIGH_TIDE) 5.5f else 9.0f
            driftPearlSpawnTimer = if (AbyssalRelic.PEARL_MAGNET in relicsSet) baseInterval * 0.55f else baseInterval
        }
        updateDriftPearls(dt)

        // 3. Update Synergy Coral tethers & stealth detection
        synergyBeams = TowerCombatSystem.updateSynergiesAndDetection(towers, monsters, relicsSet)

        // 4. Update Hazards (Lava & Acid Brine)
        updateHazards(dt, relicsSet)

        // 5. Update Monsters (movement, statuses, dive, regen, boss summons)
        updateMonsters(dt, relicsSet)

        // 6. Update Towers (attacks & farming ticks)
        updateTowers(dt, relicsSet)

        // 7. Update Projectiles
        updateProjectiles(dt, relicsSet)

        // 8. Clean up dead monsters (splits, toxin explosions, essence/pearl drops)
        processDeadMonsters()

        // 9. Check Defeat or Wave Clear
        if (coreHp <= 0) {
            coreHp = 0
            phase = GamePhase.DEFEAT
            return
        }

        if (spawnQueue.isEmpty() && monsters.isEmpty()) {
            onWaveCleared(relicsSet)
        }
    }

    private fun spawnMonster(type: MonsterType, pathIdx: Int, hpScale: Float, startDistance: Float = 0f) {
        val safePathIdx = pathIdx.coerceIn(0, mapDef.paths.lastIndex)
        val (x, y) = positionOnPath(safePathIdx, startDistance)
        val maxHp = type.baseHp * hpScale * difficulty.hpMultiplier
        val maxShield = maxHp * type.shieldRatio
        monsters += MonsterInstance(
            id = nextEntityId++,
            type = type,
            pathIndex = safePathIdx,
            distance = startDistance,
            x = x,
            y = y,
            hp = maxHp,
            maxHp = maxHp,
            shield = maxShield,
            maxShield = maxShield
        )
    }

    private fun spawnDriftPearl() {
        val path = mapDef.paths.random()
        val pt = path[(path.size / 3).coerceAtLeast(1)]
        val magnet = AbyssalRelic.PEARL_MAGNET in activeRelics
        val yieldMult = 1f + profile.lvlPearlYield.toInt() * 0.12f
        val essenceVal = ((14 + waveNumber * 2) * (if (magnet) 2f else 1f)).roundToInt()
        val pearlVal = ((1 * yieldMult * mapId.pearlMultiplier) * (if (magnet) 2f else 1f)).roundToInt().coerceAtLeast(1)
        driftPearls += DriftPearl(
            id = nextEntityId++,
            x = pt.col + 0.2f + Random.nextFloat() * 0.6f,
            y = pt.row + 0.2f + Random.nextFloat() * 0.6f,
            vx = (Random.nextFloat() - 0.5f) * 0.28f,
            vy = 0.22f + Random.nextFloat() * 0.18f,
            lifeSec = 7.5f,
            maxLifeSec = 7.5f,
            essenceValue = essenceVal,
            pearlValue = pearlVal
        )
    }

    private fun updateDriftPearls(dt: Float) {
        val iter = driftPearls.listIterator()
        while (iter.hasNext()) {
            val dp = iter.next()
            val nl = dp.lifeSec - dt
            if (nl <= 0f) {
                iter.remove()
            } else {
                iter.set(
                    dp.copy(
                        x = (dp.x + dp.vx * dt).coerceIn(0.6f, mapDef.cols - 0.6f),
                        y = (dp.y + dp.vy * dt).coerceIn(0.6f, mapDef.rows - 0.6f),
                        lifeSec = nl
                    )
                )
            }
        }
    }

    private fun updateHazards(dt: Float, relics: Set<AbyssalRelic>) {
        val iter = hazards.listIterator()
        while (iter.hasNext()) {
            val h = iter.next()
            val rem = h.remainingSec - dt
            if (rem <= 0f) {
                iter.remove()
                continue
            }
            iter.set(h.copy(remainingSec = rem))
            for (mi in monsters.indices) {
                val m = monsters[mi]
                if (m.hp <= 0f || m.isSubmerged) continue
                if (hypot(m.x - h.x, m.y - h.y) <= h.radius) {
                    val raw = (h.dps + m.maxHp * h.percentHpDps) * dt
                    val (damaged, dealt) = TowerCombatSystem.applyDamageToMonster(
                        m, raw, ignoreArmor = true, shieldMultiplier = 1f, relics = relics, isBossBonusRelic = false
                    )
                    monsters[mi] = damaged.copy(
                        boilTimer = if (h.isLava) maxOf(damaged.boilTimer, 2.5f) else damaged.boilTimer,
                        brittleTimer = if (!h.isLava) maxOf(damaged.brittleTimer, 2.0f) else damaged.brittleTimer,
                        revealedTimer = if (h.isLava) maxOf(damaged.revealedTimer, 2.0f) else damaged.revealedTimer
                    )
                    creditTowerDamage(h.sourceTowerId, dealt)
                }
            }
        }
    }

    private fun updateMonsters(dt: Float, relics: Set<AbyssalRelic>) {
        val newSummons = mutableListOf<Triple<MonsterType, Int, Float>>()

        // Shield Manta speed aura check
        val mantas = monsters.filter { it.hp > 0f && it.type == MonsterType.SHIELD_MANTA }

        for (i in monsters.indices) {
            var m = monsters[i]
            if (m.hp <= 0f) continue

            // Tick status timers
            val newToxinTimer = (m.toxinTimer - dt).coerceAtLeast(0f)
            val newToxinStacks = if (newToxinTimer <= 0f) 0f else m.toxinStacks
            val newChill = (m.chillTimer - dt).coerceAtLeast(0f)
            val newBrittle = (m.brittleTimer - dt).coerceAtLeast(0f)
            val newFreeze = (m.freezeTimer - dt).coerceAtLeast(0f)
            val newBoil = (m.boilTimer - dt).coerceAtLeast(0f)
            val newShred = (m.armorShredTimer - dt).coerceAtLeast(0f)
            val newReveal = (m.revealedTimer - dt).coerceAtLeast(0f)
            var newDive = (m.diveTimer - dt).coerceAtLeast(0f)
            var newDiveCd = (m.diveCooldown - dt).coerceAtLeast(0f)
            var newBossCd = (m.bossAbilityCooldown - dt).coerceAtLeast(0f)

            if (m.type.canDive && newDive <= 0f && newDiveCd <= 0f && newFreeze <= 0f) {
                newDive = 1.35f
                newDiveCd = 6.2f
            }

            // Boss special ability: summon escort & recharge small bio-shield
            var curShield = m.shield
            if (m.type.isBoss && newBossCd <= 0f) {
                newBossCd = 7.2f
                curShield = (curShield + m.maxShield * 0.25f).coerceAtMost(m.maxShield)
                newSummons += Triple(MonsterType.PIRANHA, m.pathIndex, (m.distance - 0.4f).coerceAtLeast(0f))
                newSummons += Triple(MonsterType.PIRANHA, m.pathIndex, (m.distance + 0.3f).coerceAtLeast(0f))
                addFloatingText(m.x, m.y - 0.5f, "ПРИЗЫВ СТАИ!", CoralPink)
            }

            // DoT (Toxin + Boil)
            var curHp = m.hp
            if (newToxinStacks > 0f) {
                curHp -= (newToxinStacks * 6.5f) * dt
            }
            if (newBoil > 0f) {
                curHp -= (14f + m.maxHp * 0.018f) * dt
            }

            // Regeneration (blocked by Boil, halved by Toxin)
            if (m.type.regenPerSec > 0f && newBoil <= 0f && curHp > 0f && curHp < m.maxHp) {
                val regenMult = if (newToxinStacks > 0f) 0.4f else 1f
                curHp = (curHp + m.maxHp * m.type.regenPerSec * regenMult * dt).coerceAtMost(m.maxHp)
            }

            // Speed calculation
            var speed = m.type.baseSpeed * difficulty.speedMultiplier * tidePhase.enemySpeedMult
            if (newFreeze > 0f) {
                speed = 0f
            } else {
                if (newChill > 0f) speed *= 0.58f
                if (newDive > 0f) speed *= 1.35f
                if (mantas.any { it.id != m.id && hypot(it.x - m.x, it.y - m.y) <= 1.8f }) {
                    speed *= 1.22f
                }
            }

            val pathLen = (mapDef.paths[m.pathIndex].size - 1).toFloat()
            val newDist = m.distance + speed * dt
            if (newDist >= pathLen) {
                // Reached Reef Core!
                coreHp = (coreHp - m.type.coreDamage).coerceAtLeast(0)
                addFloatingText(m.x, m.y - 0.3f, "-${m.type.coreDamage} HP!", Color(0xFFFF5252))
                monsters[i] = m.copy(hp = 0f, shield = 0f, distance = pathLen + 1f)
            } else {
                val (nx, ny) = positionOnPath(m.pathIndex, newDist)
                monsters[i] = m.copy(
                    distance = newDist,
                    x = nx,
                    y = ny,
                    hp = curHp.coerceAtLeast(0f),
                    shield = curShield,
                    toxinStacks = newToxinStacks,
                    toxinTimer = newToxinTimer,
                    chillTimer = newChill,
                    brittleTimer = newBrittle,
                    freezeTimer = newFreeze,
                    boilTimer = newBoil,
                    armorShredTimer = newShred,
                    revealedTimer = newReveal,
                    diveTimer = newDive,
                    diveCooldown = newDiveCd,
                    bossAbilityCooldown = newBossCd
                )
            }
        }

        newSummons.forEach { (type, pIdx, dist) ->
            val scale = 0.7f + waveNumber * 0.16f
            spawnMonster(type, pIdx, scale, dist)
        }
    }

    private fun updateTowers(dt: Float, relics: Set<AbyssalRelic>) {
        val overchargeActive = overchargeTimer > 0f
        for (i in towers.indices) {
            var t = towers[i]
            val stats = TowerCombatSystem.computeStats(t, tidePhase, relics, profile, overchargeActive)
            var cd = (t.cooldown - dt).coerceAtLeast(0f)

            if (t.type == TowerType.RESONANCE_CORAL) {
                towers[i] = t.copy(cooldown = 0f)
                continue
            }

            // Pearl Farm periodic essence generation (and Branch B Krill drone attack!)
            if (t.type == TowerType.PEARL_FARM) {
                if (cd <= 0f) {
                    val ventBonus = if (t.onVent) 1.50f else 1.0f
                    val coralBonus = if (t.buffedByCoral) 1.50f else 1.0f
                    val tideBonus = if (tidePhase == TidePhase.SLACK_WATER) 1.20f else 1.0f
                    val greedBonus = if (AbyssalRelic.OYSTER_GREED in relics) 1.35f else 1.0f
                    val baseTick = when {
                        t.branch == TowerBranch.BRANCH_A -> 26f
                        t.level >= 2 -> 16f
                        else -> 10f
                    }
                    val gained = (baseTick * ventBonus * coralBonus * tideBonus * greedBonus).roundToInt()
                    essence += gained
                    t = t.copy(totalEssenceFarmed = t.totalEssenceFarmed + gained)
                    addFloatingText(t.col + 0.5f, t.row + 0.1f, "+${gained}💧", PearlGold)

                    // Branch B Incubator also launches a seeking Krill Drone!
                    if (t.branch == TowerBranch.BRANCH_B) {
                        val target = TowerCombatSystem.selectTarget(t, stats.range, monsters, canHitCloaked = true)
                        if (target != null) {
                            projectiles += ProjectileInstance(
                                id = nextEntityId++,
                                startX = t.col + 0.5f,
                                startY = t.row + 0.5f,
                                x = t.col + 0.5f,
                                y = t.row + 0.5f,
                                targetX = target.x,
                                targetY = target.y,
                                targetId = target.id,
                                progress = 0f,
                                speed = 6.2f,
                                damage = stats.damage * 1.4f,
                                sourceTowerId = t.id,
                                towerType = TowerType.PEARL_FARM,
                                branch = TowerBranch.BRANCH_B,
                                splashRadius = 0.7f,
                                color = PearlGold
                            )
                        }
                    }
                    cd = 3.8f / (if (overchargeActive) 1.4f else 1f)
                }
                towers[i] = t.copy(cooldown = cd)
                continue
            }

            if (cd > 0f) {
                towers[i] = t.copy(cooldown = cd)
                continue
            }

            val tx = t.col + 0.5f
            val ty = t.row + 0.5f
            val canSeeStealth = t.type == TowerType.MAELSTROM_SIPHON || t.type == TowerType.MORTAR_CRAB
            val target = TowerCombatSystem.selectTarget(t, stats.range, monsters, canSeeStealth)
            if (target == null) {
                towers[i] = t.copy(lockedTargetId = null, beamRampStacks = 0f)
                continue
            }

            val angle = TowerCombatSystem.angleBetween(tx, ty, target.x, target.y)
            val nextShotCount = t.shotCounter + 1
            val isCrit = TowerCombatSystem.rollCrit(stats.critChance)
            val critMult = if (isCrit) 2.2f else 1f

            when (t.type) {
                TowerType.HARPOON_ANEMONE -> {
                    val volleyCount = if (t.branch == TowerBranch.BRANCH_B) 3 else 1
                    val targets = monsters
                        .filter { it.hp > 0f && it.isVisibleToNormalTowers && hypot(it.x - tx, it.y - ty) <= stats.range }
                        .sortedByDescending { it.distance }
                        .take(volleyCount)
                        .ifEmpty { listOf(target) }
                    targets.forEach { tgt ->
                        projectiles += ProjectileInstance(
                            id = nextEntityId++,
                            startX = tx, startY = ty, x = tx, y = ty,
                            targetX = tgt.x, targetY = tgt.y, targetId = tgt.id,
                            progress = 0f, speed = 11.5f,
                            damage = stats.damage * critMult,
                            sourceTowerId = t.id, towerType = t.type, branch = t.branch,
                            isCrit = isCrit,
                            color = TowerCombatSystem.colorForTowerAttack(t.type, t.branch)
                        )
                    }
                }
                TowerType.VOLTAIC_EEL -> {
                    if (t.branch == TowerBranch.BRANCH_B) {
                        // Focused ramping Plasma Beam
                        val ramp = if (t.lockedTargetId == target.id) (t.beamRampStacks + 0.35f).coerceAtMost(2.2f) else 0f
                        val beamDmg = stats.damage * (1f + ramp) * critMult
                        val mIdx = monsters.indexOfFirst { it.id == target.id }
                        if (mIdx >= 0) {
                            val (damaged, dealt) = TowerCombatSystem.applyDamageToMonster(
                                monsters[mIdx], beamDmg, ignoreArmor = true, shieldMultiplier = 1.35f,
                                relics = relics, isBossBonusRelic = false
                            )
                            monsters[mIdx] = damaged
                            t = t.copy(totalDamageDealt = t.totalDamageDealt + dealt, lockedTargetId = target.id, beamRampStacks = ramp)
                            lightningArcs += LightningArc(listOf(tx to ty, target.x to target.y), Color(0xFFFF6EC7), 0.18f)
                        }
                    } else {
                        // Chain Lightning
                        val maxJumps = (if (t.branch == TowerBranch.BRANCH_A) 6 else if (t.level >= 2) 4 else 3) +
                            (if (AbyssalRelic.SUPERCONDUCTOR in relics) 2 else 0)
                        val arcPoints = mutableListOf(tx to ty)
                        val hitIds = mutableSetOf<Int>()
                        var currentTarget: MonsterInstance? = target
                        var curDmg = stats.damage * critMult
                        var totalDealt = 0f

                        repeat(maxJumps) {
                            val tgt = currentTarget ?: return@repeat
                            hitIds += tgt.id
                            arcPoints += tgt.x to tgt.y
                            val mIdx = monsters.indexOfFirst { it.id == tgt.id }
                            if (mIdx >= 0) {
                                var m = monsters[mIdx]
                                val brittleBoost = if (m.brittleTimer > 0f && AbyssalRelic.SUPERCONDUCTOR in relics) 1.35f else 1f
                                val (damaged, dealt) = TowerCombatSystem.applyDamageToMonster(
                                    m, curDmg * brittleBoost, ignoreArmor = true, shieldMultiplier = 1.25f,
                                    relics = relics, isBossBonusRelic = false
                                )
                                m = damaged
                                if (t.branch == TowerBranch.BRANCH_A && !m.type.isBoss) {
                                    m = m.copy(freezeTimer = maxOf(m.freezeTimer, 0.32f))
                                }
                                monsters[mIdx] = m
                                totalDealt += dealt
                            }
                            curDmg *= 0.86f
                            currentTarget = monsters
                                .filter { it.hp > 0f && it.id !in hitIds && it.isVisibleToNormalTowers && hypot(it.x - tgt.x, it.y - tgt.y) <= 2.2f }
                                .minByOrNull { hypot(it.x - tgt.x, it.y - tgt.y) }
                        }
                        t = t.copy(totalDamageDealt = t.totalDamageDealt + totalDealt)
                        lightningArcs += LightningArc(arcPoints, BiolumeCyan, 0.22f)
                    }
                }
                TowerType.MAELSTROM_SIPHON -> {
                    val pushStrength = when {
                        t.branch == TowerBranch.BRANCH_B -> 1.35f
                        t.level >= 2 -> 0.72f
                        else -> 0.50f
                    }
                    val bossBonus = AbyssalRelic.DEPTH_CHARGE in relics
                    var totalDealt = 0f
                    for (mi in monsters.indices) {
                        var m = monsters[mi]
                        if (m.hp <= 0f || m.isSubmerged) continue
                        if (hypot(m.x - tx, m.y - ty) <= stats.range) {
                            val (damaged, dealt) = TowerCombatSystem.applyDamageToMonster(
                                m, stats.damage * critMult, ignoreArmor = true, shieldMultiplier = 1.0f,
                                relics = relics, isBossBonusRelic = bossBonus
                            )
                            m = damaged.copy(
                                chillTimer = maxOf(damaged.chillTimer, 2.2f),
                                revealedTimer = maxOf(damaged.revealedTimer, 2.5f),
                                armorShredTimer = if (t.branch == TowerBranch.BRANCH_A || t.level >= 2) maxOf(damaged.armorShredTimer, 3.2f) else damaged.armorShredTimer
                            )
                            if (!m.type.knockbackImmune) {
                                val newDist = (m.distance - pushStrength).coerceAtLeast(0f)
                                val (nx, ny) = positionOnPath(m.pathIndex, newDist)
                                m = m.copy(distance = newDist, x = nx, y = ny)
                            }
                            monsters[mi] = m
                            totalDealt += dealt
                        }
                    }
                    t = t.copy(totalDamageDealt = t.totalDamageDealt + totalDealt)
                    vortexPulses += VortexPulse(tx, ty, stats.range, 0.42f, 0.42f, Color(0xFF38BDF8))
                }
                TowerType.CRYO_JELLY -> {
                    val isDeepFreeze = t.branch == TowerBranch.BRANCH_A && nextShotCount % 3 == 0
                    projectiles += ProjectileInstance(
                        id = nextEntityId++,
                        startX = tx, startY = ty, x = tx, y = ty,
                        targetX = target.x, targetY = target.y, targetId = target.id,
                        progress = 0f, speed = 6.8f,
                        damage = stats.damage * critMult,
                        sourceTowerId = t.id, towerType = t.type, branch = t.branch,
                        splashRadius = if (t.level >= 2) 1.35f else 1.15f,
                        isCrit = isCrit, isFreezeShot = isDeepFreeze,
                        color = TowerCombatSystem.colorForTowerAttack(t.type, t.branch)
                    )
                }
                TowerType.MORTAR_CRAB -> {
                    projectiles += ProjectileInstance(
                        id = nextEntityId++,
                        startX = tx, startY = ty, x = tx, y = ty,
                        targetX = target.x, targetY = target.y, targetId = null,
                        progress = 0f, speed = 4.9f,
                        damage = stats.damage * critMult,
                        sourceTowerId = t.id, towerType = t.type, branch = t.branch,
                        splashRadius = if (t.branch == TowerBranch.BRANCH_B) 1.95f else 1.45f,
                        isCrit = isCrit,
                        color = MagmaOrange
                    )
                }
                TowerType.PEARL_FARM, TowerType.RESONANCE_CORAL -> Unit
            }

            towers[i] = t.copy(
                cooldown = 1f / stats.fireRate,
                angleRad = angle,
                shotCounter = nextShotCount
            )
        }
    }

    private fun updateProjectiles(dt: Float, relics: Set<AbyssalRelic>) {
        val iter = projectiles.listIterator()
        while (iter.hasNext()) {
            val p = iter.next()
            val liveTarget = p.targetId?.let { id -> monsters.firstOrNull { it.id == id && it.hp > 0f } }
            val destX = liveTarget?.x ?: p.targetX
            val destY = liveTarget?.y ?: p.targetY
            val totalDist = hypot(destX - p.startX, destY - p.startY).coerceAtLeast(0.25f)
            val newProgress = p.progress + (p.speed * dt) / totalDist

            if (newProgress >= 1f) {
                resolveProjectileImpact(p, destX, destY, relics)
                iter.remove()
            } else {
                val nx = p.startX + (destX - p.startX) * newProgress
                val ny = p.startY + (destY - p.startY) * newProgress
                iter.set(p.copy(x = nx, y = ny, targetX = destX, targetY = destY, progress = newProgress))
            }
        }
    }

    private fun resolveProjectileImpact(p: ProjectileInstance, ix: Float, iy: Float, relics: Set<AbyssalRelic>) {
        val depthCharge = AbyssalRelic.DEPTH_CHARGE in relics && p.towerType == TowerType.MORTAR_CRAB
        if (p.splashRadius > 0f) {
            vortexPulses += VortexPulse(ix, iy, p.splashRadius, 0.28f, 0.28f, p.color)
            for (mi in monsters.indices) {
                var m = monsters[mi]
                if (m.hp <= 0f || m.isSubmerged) continue
                if (hypot(m.x - ix, m.y - iy) <= p.splashRadius) {
                    val shieldMult = if (p.towerType == TowerType.MORTAR_CRAB && p.branch == TowerBranch.BRANCH_B) 2.1f else 1f
                    val (damaged, dealt) = TowerCombatSystem.applyDamageToMonster(
                        m, p.damage, ignoreArmor = p.towerType == TowerType.CRYO_JELLY,
                        shieldMultiplier = shieldMult, relics = relics, isBossBonusRelic = depthCharge
                    )
                    m = damaged
                    when (p.towerType) {
                        TowerType.CRYO_JELLY -> {
                            m = m.copy(
                                chillTimer = maxOf(m.chillTimer, 3.0f),
                                brittleTimer = maxOf(m.brittleTimer, 3.5f),
                                freezeTimer = if (p.isFreezeShot) maxOf(m.freezeTimer, if (m.type.isBoss) 0.55f else 1.5f) else m.freezeTimer
                            )
                        }
                        TowerType.MORTAR_CRAB -> {
                            m = m.copy(
                                boilTimer = maxOf(m.boilTimer, 4.0f),
                                revealedTimer = maxOf(m.revealedTimer, 3.5f),
                                freezeTimer = if (p.branch == TowerBranch.BRANCH_B && !m.type.isBoss) maxOf(m.freezeTimer, 0.9f) else m.freezeTimer
                            )
                        }
                        else -> Unit
                    }
                    monsters[mi] = m
                    creditTowerDamage(p.sourceTowerId, dealt)
                }
            }
            // Persistent hazard zones for Tier-3 branches!
            if (p.towerType == TowerType.MORTAR_CRAB && p.branch == TowerBranch.BRANCH_A) {
                hazards += HazardZone(nextEntityId++, ix, iy, 1.35f, 4.5f, 4.5f, 26f, 0.015f, isLava = true, p.sourceTowerId)
            } else if (p.towerType == TowerType.CRYO_JELLY && p.branch == TowerBranch.BRANCH_B) {
                hazards += HazardZone(nextEntityId++, ix, iy, 1.30f, 4.2f, 4.2f, 12f, 0.032f, isLava = false, p.sourceTowerId)
            }
        } else {
            // Single target projectile (Harpoon Anemone)
            val mIdx = p.targetId?.let { id -> monsters.indexOfFirst { it.id == id && it.hp > 0f } } ?: -1
            if (mIdx >= 0) {
                var m = monsters[mIdx]
                val execBonus = if (AbyssalRelic.EXECUTION_HARPOON in relics && m.type.isBoss) 1.30f else 1f
                val ignoreArmor = p.branch == TowerBranch.BRANCH_A
                val (damaged, dealt) = TowerCombatSystem.applyDamageToMonster(
                    m, p.damage * execBonus, ignoreArmor = ignoreArmor,
                    shieldMultiplier = 1.0f, relics = relics, isBossBonusRelic = false
                )
                m = damaged.copy(
                    toxinStacks = (damaged.toxinStacks + if (p.branch == TowerBranch.BRANCH_A) 2.5f else 1.5f).coerceAtMost(14f),
                    toxinTimer = 4.2f
                )
                // Execution Harpoon instant execute below 16% HP
                if (AbyssalRelic.EXECUTION_HARPOON in relics && !m.type.isBoss && m.hp > 0f && m.hp / m.maxHp < 0.16f) {
                    m = m.copy(hp = 0f, shield = 0f)
                    addFloatingText(m.x, m.y - 0.3f, "КАЗНЬ!", CoralPink)
                } else if (p.isCrit) {
                    addFloatingText(m.x, m.y - 0.25f, "КРИТ!", PearlGold)
                }
                monsters[mIdx] = m
                creditTowerDamage(p.sourceTowerId, dealt)
            }
        }
    }

    private fun processDeadMonsters() {
        val relicsSet = activeRelics.toSet()
        val spawnsToAdd = mutableListOf<Triple<MonsterType, Int, Float>>()
        val iter = monsters.listIterator()
        while (iter.hasNext()) {
            val m = iter.next()
            if (m.hp <= 0f) {
                iter.remove()
                val pathLen = (mapDef.paths[m.pathIndex].size - 1).toFloat()
                if (m.distance <= pathLen + 0.5f) {
                    // Actually killed by player!
                    monstersKilled++
                    val reward = (m.type.essenceReward * difficulty.essenceMultiplier).roundToInt().coerceAtLeast(3)
                    essence += reward
                    score += if (m.type.isBoss) 1200 else 55 + waveNumber * 4

                    // Pearl drop check
                    val yieldMult = (1f + profile.lvlPearlYield.toInt() * 0.12f) *
                        mapId.pearlMultiplier * difficulty.pearlRewardMultiplier *
                        (if (AbyssalRelic.ABYSSAL_HARVEST in relicsSet) 1.45f else 1f) *
                        (if (endlessMode) 1.45f else 1f)
                    if (m.type.isBoss) {
                        val bossPearls = (6 * yieldMult).roundToInt().coerceAtLeast(4)
                        pearlsFarmed += bossPearls
                        addFloatingText(m.x, m.y - 0.35f, "+${reward}💧 +${bossPearls}🦪!", PearlGold)
                    } else if (Random.nextFloat() < m.type.pearlChance) {
                        val pDrop = (1f * yieldMult).roundToInt().coerceAtLeast(1)
                        pearlsFarmed += pDrop
                        addFloatingText(m.x, m.y - 0.25f, "+${pDrop}🦪", PearlGold)
                    }

                    // Toxic Plankton Relic explosion!
                    if (AbyssalRelic.TOXIC_PLANKTON in relicsSet && m.toxinStacks > 0f) {
                        vortexPulses += VortexPulse(m.x, m.y, 1.4f, 0.3f, 0.3f, ToxicLime)
                        val blast = m.maxHp * 0.22f
                        for (oi in monsters.indices) {
                            val o = monsters[oi]
                            if (o.hp > 0f && hypot(o.x - m.x, o.y - m.y) <= 1.4f) {
                                monsters[oi] = o.copy(hp = (o.hp - blast).coerceAtLeast(0f))
                            }
                        }
                    }

                    // Brood Jelly split!
                    if (m.type.splitsOnDeath) {
                        repeat(3) { k ->
                            spawnsToAdd += Triple(MonsterType.JELLY_SPAWN, m.pathIndex, (m.distance - 0.25f + k * 0.22f).coerceAtLeast(0f))
                        }
                    }
                }
            }
        }
        spawnsToAdd.forEach { (type, pIdx, dist) ->
            val scale = 1f + (waveNumber - 1) * 0.18f
            spawnMonster(type, pIdx, scale, dist)
        }
    }

    private fun onWaveCleared(relics: Set<AbyssalRelic>) {
        // 1. Wave clear bonus + Reef Interest!
        val clearBonus = 26 + waveNumber * 5
        val interestRate = 0.08f + profile.lvlInterestRate.toInt() * 0.01f
        val farmInterestBonus = towers.count { it.type == TowerType.PEARL_FARM && it.branch == TowerBranch.BRANCH_A } * 0.04f
        val interestCap = 80 + (if (AbyssalRelic.OYSTER_GREED in relics) 70 else 0) + profile.lvlInterestRate.toInt() * 12
        val interest = ((essence * (interestRate + farmInterestBonus)).roundToInt()).coerceAtMost(interestCap)
        essence += clearBonus + interest
        score += 350 + waveNumber * 90

        // 2. Pearl Farm end-of-wave Pearl Harvest!
        val yieldMult = (1f + profile.lvlPearlYield.toInt() * 0.12f) *
            mapId.pearlMultiplier * difficulty.pearlRewardMultiplier *
            (if (AbyssalRelic.ABYSSAL_HARVEST in relics) 1.45f else 1f) *
            (if (endlessMode) 1.45f else 1f)

        var wavePearls = (1 * yieldMult).roundToInt().coerceAtLeast(1)
        for (i in towers.indices) {
            val t = towers[i]
            if (t.type == TowerType.PEARL_FARM) {
                var baseP = when {
                    t.branch == TowerBranch.BRANCH_B -> 3.0f
                    t.level >= 2 -> 1.8f
                    else -> 1.1f
                }
                if (t.onVent) baseP *= 1.5f
                if (t.buffedByCoral) baseP *= 1.5f
                val harvested = (baseP * yieldMult).roundToInt().coerceAtLeast(1)
                wavePearls += harvested
                towers[i] = t.copy(totalPearlsFarmed = t.totalPearlsFarmed + harvested)
                addFloatingText(t.col + 0.5f, t.row + 0.1f, "+${harvested}🦪", PearlGold)
            }
        }
        pearlsFarmed += wavePearls
        showBanner("Волна $waveNumber пройдена! +${clearBonus}💧 (+${interest}💧 %) · +${wavePearls}🦪")

        // 3. Campaign Victory check at Wave 15!
        if (!endlessMode && waveNumber == WaveGenerator.CAMPAIGN_WAVES) {
            val victoryBonus = (14 * yieldMult).roundToInt()
            pearlsFarmed += victoryBonus
            score += 5000 + coreHp * 150
            phase = GamePhase.VICTORY
            return
        }

        // 4. Relic Draft after waves 4, 8, 12, 16, 20...
        val shouldDraftRelic = waveNumber % 4 == 0
        waveNumber++
        currentWavePlan = WaveGenerator.generateWave(waveNumber, mapDef.paths.size)
        tidePhase = currentWavePlan.tidePhase

        if (shouldDraftRelic) {
            val pool = AbyssalRelic.entries.filter { it !in activeRelics }.shuffled()
            if (pool.isNotEmpty()) {
                relicOptions = pool.take(3)
                phase = GamePhase.RELIC_CHOICE
                return
            }
        }
        phase = GamePhase.PREPARING
        autoWaveDelay = 2.6f
    }

    private fun creditTowerDamage(towerId: Int, dmg: Float) {
        if (dmg <= 0f) return
        val idx = towers.indexOfFirst { it.id == towerId }
        if (idx >= 0) {
            towers[idx] = towers[idx].copy(totalDamageDealt = towers[idx].totalDamageDealt + dmg)
        }
    }

    private fun updateVisualEffects(dt: Float) {
        lightningArcs.replaceAll { it.copy(remainingSec = it.remainingSec - dt) }
        lightningArcs.removeAll { it.remainingSec <= 0f }

        vortexPulses.replaceAll { it.copy(remainingSec = it.remainingSec - dt) }
        vortexPulses.removeAll { it.remainingSec <= 0f }

        floatingTexts.replaceAll { it.copy(y = it.y - dt * 0.55f, remainingSec = it.remainingSec - dt) }
        floatingTexts.removeAll { it.remainingSec <= 0f }
    }

    private fun addFloatingText(x: Float, y: Float, text: String, color: Color) {
        if (floatingTexts.size > 24) floatingTexts.removeAt(0)
        floatingTexts += FloatingText(nextEntityId++, x, y, text, color, 1.05f, 1.05f)
    }

    private fun showBanner(msg: String) {
        bannerMessage = msg
        bannerTimer = 3.2f
    }

    private fun positionOnPath(pathIdx: Int, distance: Float): Pair<Float, Float> {
        val path = mapDef.paths[pathIdx.coerceIn(0, mapDef.paths.lastIndex)]
        val clamped = distance.coerceIn(0f, (path.size - 1).toFloat())
        val seg = floor(clamped).toInt().coerceIn(0, path.size - 2)
        val frac = clamped - seg
        val a = path[seg]
        val b = path[seg + 1]
        val x = a.col + 0.5f + (b.col - a.col) * frac
        val y = a.row + 0.5f + (b.row - a.row) * frac
        return x to y
    }

    fun toUiState(): GameUiState = GameUiState(
        mapId = mapId,
        difficulty = difficulty,
        phase = phase,
        endlessMode = endlessMode,
        waveNumber = waveNumber,
        nextWaveTitle = currentWavePlan.title,
        nextWaveHint = currentWavePlan.warningHint,
        isNextWaveBoss = currentWavePlan.isBossWave,
        tidePhase = tidePhase,
        essence = essence,
        pearlsFarmed = pearlsFarmed,
        coreHp = coreHp,
        maxCoreHp = maxCoreHp,
        monstersKilled = monstersKilled,
        score = score,
        speedMultiplier = speedMultiplier,
        paused = paused,
        autoWave = autoWave,
        timeSec = timeSec,
        overchargeTimer = overchargeTimer,
        abilityCooldowns = abilityCooldowns.toMap(),
        activeRelics = activeRelics.toList(),
        relicOptions = relicOptions,
        relicRerollsLeft = relicRerollsLeft,
        selectedBuildTower = selectedBuildTower,
        selectedTowerId = selectedTowerId,
        selectedTile = selectedTile,
        towers = towers.toList(),
        monsters = monsters.toList(),
        projectiles = projectiles.toList(),
        hazards = hazards.toList(),
        driftPearls = driftPearls.toList(),
        lightningArcs = lightningArcs.toList(),
        vortexPulses = vortexPulses.toList(),
        floatingTexts = floatingTexts.toList(),
        synergyBeams = synergyBeams,
        bannerMessage = bannerMessage,
        rewardSaved = rewardSaved
    )
}
