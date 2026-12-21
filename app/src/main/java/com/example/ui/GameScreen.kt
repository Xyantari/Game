package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.AbilityType
import com.example.game.AbyssalRelic
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.TidePhase
import com.example.game.TowerBranch
import com.example.game.TowerInstance
import com.example.game.TowerType
import com.example.game.WaveGenerator
import com.example.ui.theme.AbyssBorder
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AbyssSurface
import com.example.ui.theme.AbyssTrench
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BiolumeCyan
import com.example.ui.theme.CoralPink
import com.example.ui.theme.DangerRed
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.MagmaOrange
import com.example.ui.theme.PearlGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    gameViewModel: GameViewModel,
    onExitToHub: () -> Unit
) {
    val state by gameViewModel.uiState.collectAsStateWithLifecycle()
    var showRetreatDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (state.phase == GamePhase.VICTORY || state.phase == GamePhase.DEFEAT) {
            gameViewModel.stopLoop()
            onExitToHub()
        } else {
            showRetreatDialog = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(AbyssVoid, AbyssDeep, AbyssVoid))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Tactical HUD
            GameTopHud(
                state = state,
                onBack = {
                    if (state.phase == GamePhase.VICTORY || state.phase == GamePhase.DEFEAT) {
                        gameViewModel.stopLoop()
                        onExitToHub()
                    } else {
                        showRetreatDialog = true
                    }
                },
                onTogglePause = { gameViewModel.togglePause() },
                onToggleSpeed = { gameViewModel.toggleSpeed() }
            )

            // Wave info & Tide strip
            WaveAndTideBanner(
                state = state,
                onStartWave = { gameViewModel.startNextWave() },
                onToggleAuto = { gameViewModel.toggleAutoWave() }
            )

            // Battlefield Canvas + Floating Event Banner
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                BattlefieldCanvas(
                    state = state,
                    onTapWorld = { wx, wy -> gameViewModel.onBoardTap(wx, wy) },
                    modifier = Modifier.fillMaxSize()
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = state.bannerMessage != null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    state.bannerMessage?.let { msg ->
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BiolumeCyan.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Active Commander Abilities Row
            AbilitiesRow(
                state = state,
                onTrigger = { gameViewModel.triggerAbility(it) }
            )

            // Bottom Tactical Dock: Selected Tower Inspector OR Tower Build Palette
            val selectedTower = state.towers.firstOrNull { it.id == state.selectedTowerId }
            if (selectedTower != null) {
                TowerInspectorPanel(
                    tower = selectedTower,
                    essence = state.essence,
                    upgradeLv2Cost = gameViewModel.upgradeCostFor(selectedTower),
                    branchACost = gameViewModel.branchCostFor(selectedTower, TowerBranch.BRANCH_A),
                    branchBCost = gameViewModel.branchCostFor(selectedTower, TowerBranch.BRANCH_B),
                    onUpgrade = { gameViewModel.upgradeSelectedTower() },
                    onSpecialize = { gameViewModel.specializeSelectedTower(it) },
                    onCyclePriority = { gameViewModel.cyclePriority() },
                    onSell = { gameViewModel.sellSelectedTower() },
                    onClose = { gameViewModel.selectBuildTower(TowerType.HARPOON_ANEMONE) }
                )
            } else {
                TowerBuildPalette(
                    selectedBuild = state.selectedBuildTower,
                    essence = state.essence,
                    onSelect = { gameViewModel.selectBuildTower(it) }
                )
            }
        }

        // Between-Wave Abyssal Relic Choice Modal
        if (state.phase == GamePhase.RELIC_CHOICE && state.relicOptions.isNotEmpty()) {
            RelicChoiceModal(
                options = state.relicOptions,
                rerollsLeft = state.relicRerollsLeft,
                onChoose = { gameViewModel.chooseRelic(it) },
                onReroll = { gameViewModel.rerollRelics() }
            )
        }

        // Victory or Defeat Summary Modal
        if (state.phase == GamePhase.VICTORY || state.phase == GamePhase.DEFEAT) {
            RunSummaryModal(
                state = state,
                onContinueEndless = { gameViewModel.continueEndlessMode() },
                onReturnToHub = {
                    gameViewModel.stopLoop()
                    onExitToHub()
                }
            )
        }

        // Confirm Retreat Dialog
        if (showRetreatDialog) {
            AlertDialog(
                onDismissRequest = { showRetreatDialog = false },
                containerColor = AbyssTrench,
                title = {
                    Text(
                        text = "Завершить погружение?",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                },
                text = {
                    Text(
                        text = "Весь нафармленный жемчуг (${state.pearlsFarmed} 🦪) и рекорд волны (${state.waveNumber}) будут сохранены в Лаборатории Рифа.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showRetreatDialog = false
                            gameViewModel.finishAndRetreat()
                            onExitToHub()
                        },
                        modifier = Modifier.testTag("confirm_retreat_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                    ) {
                        Text("Завершить и забрать 🦪")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showRetreatDialog = false },
                        modifier = Modifier.testTag("cancel_retreat_button")
                    ) {
                        Text("Остаться", color = BiolumeCyan)
                    }
                }
            )
        }
    }
}

@Composable
private fun GameTopHud(
    state: GameUiState,
    onBack: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSpeed: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("game_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        // Core HP, Essence, Pearls
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HudPill(
                label = "${state.coreHp}/${state.maxCoreHp}",
                color = if (state.coreHp <= 5) DangerRed else CoralPink,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = if (state.coreHp <= 5) DangerRed else CoralPink,
                        modifier = Modifier.size(14.dp)
                    )
                }
            )
            HudPill(
                label = "${state.essence} 💧",
                color = BiolumeCyan
            )
            HudPill(
                label = "${state.pearlsFarmed} 🦪",
                color = PearlGold
            )
        }

        // Speed & Pause controls
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleSpeed,
                modifier = Modifier.testTag("speed_toggle_button")
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (state.speedMultiplier > 1) BiolumeCyan.copy(alpha = 0.25f) else AbyssSurface)
                        .border(1.dp, if (state.speedMultiplier > 1) BiolumeCyan else AbyssBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${state.speedMultiplier}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.speedMultiplier > 1) BiolumeCyan else TextPrimary
                    )
                }
            }
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier.testTag("pause_toggle_button")
            ) {
                Icon(
                    imageVector = if (state.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = stringResource(if (state.paused) R.string.cd_play else R.string.cd_pause),
                    tint = if (state.paused) PearlGold else TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HudPill(
    label: String,
    color: Color,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        color = AbyssTrench,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            icon?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WaveAndTideBanner(
    state: GameUiState,
    onStartWave: () -> Unit,
    onToggleAuto: () -> Unit
) {
    val tideColor = when (state.tidePhase) {
        TidePhase.LOW_TIDE -> KelpEmerald
        TidePhase.SLACK_WATER -> BiolumeCyan
        TidePhase.HIGH_TIDE -> PearlGold
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AbyssTrench.copy(alpha = 0.85f))
            .border(1.dp, tideColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val waveTag = if (state.endlessMode) {
                    "БЕЗДНА ${state.waveNumber}"
                } else {
                    "ВОЛНА ${state.waveNumber}/${WaveGenerator.CAMPAIGN_WAVES}"
                }
                Text(
                    text = waveTag,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isNextWaveBoss) CoralPink else TextPrimary
                )
                Surface(
                    color = tideColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = state.tidePhase.shortTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = tideColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (state.activeRelics.isNotEmpty()) {
                    Text(
                        text = "✦${state.activeRelics.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PearlGold
                    )
                }
            }
            Text(
                text = state.nextWaveHint,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(6.dp))

        if (state.phase == GamePhase.PREPARING) {
            Button(
                onClick = onStartWave,
                modifier = Modifier.testTag("start_wave_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isNextWaveBoss) CoralPink else BiolumeCyan,
                    contentColor = AbyssVoid
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = if (state.isNextWaveBoss) "БОСС!" else "ВОЛНА",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        } else {
            OutlinedButton(
                onClick = onToggleAuto,
                modifier = Modifier.testTag("auto_wave_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, if (state.autoWave) KelpEmerald else AbyssBorder)
            ) {
                Icon(
                    imageVector = Icons.Filled.FastForward,
                    contentDescription = null,
                    tint = if (state.autoWave) KelpEmerald else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (state.autoWave) "АВТО" else "БОЙ",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.autoWave) KelpEmerald else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun AbilitiesRow(
    state: GameUiState,
    onTrigger: (AbilityType) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AbilityType.entries.forEach { ability ->
            val cd = state.abilityCooldowns[ability] ?: 0f
            val ready = cd <= 0.05f
            val icon = when (ability) {
                AbilityType.TIDAL_UNDERTOW -> Icons.Filled.Water
                AbilityType.BIOLUME_OVERCHARGE -> Icons.Filled.Bolt
                AbilityType.TIDE_SHIFT -> Icons.Filled.AutoAwesome
            }
            Surface(
                onClick = { if (ready) onTrigger(ability) },
                enabled = ready,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ability_${ability.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color = if (ready) ability.accentColor.copy(alpha = 0.18f) else AbyssTrench,
                border = BorderStroke(1.dp, if (ready) ability.accentColor else AbyssBorder.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = ability.title,
                        tint = if (ready) ability.accentColor else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (ready) ability.shortTitle else "${ceil(cd).toInt()}с",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ready) TextPrimary else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TowerBuildPalette(
    selectedBuild: TowerType?,
    essence: Int,
    onSelect: (TowerType) -> Unit
) {
    Surface(
        color = AbyssDeep,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, AbyssBorder.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp)) {
            if (selectedBuild != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedBuild.title} · ${selectedBuild.roleTag}",
                        style = MaterialTheme.typography.titleSmall,
                        color = selectedBuild.accentColor
                    )
                    Text(
                        text = "Тап по рифу для постройки",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TowerType.entries) { towerType ->
                    val isSelected = selectedBuild == towerType
                    val canAfford = essence >= towerType.cost
                    Surface(
                        onClick = { onSelect(towerType) },
                        modifier = Modifier.testTag("build_tower_${towerType.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) towerType.accentColor.copy(alpha = 0.22f) else AbyssTrench,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = when {
                                isSelected -> towerType.accentColor
                                canAfford -> AbyssBorder
                                else -> AbyssBorder.copy(alpha = 0.35f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(towerType.accentColor.copy(alpha = if (canAfford) 0.9f else 0.35f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = towerType.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (canAfford) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${towerType.cost}💧",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (canAfford) BiolumeCyan else DangerRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TowerInspectorPanel(
    tower: TowerInstance,
    essence: Int,
    upgradeLv2Cost: Int,
    branchACost: Int,
    branchBCost: Int,
    onUpgrade: () -> Unit,
    onSpecialize: (TowerBranch) -> Unit,
    onCyclePriority: () -> Unit,
    onSell: () -> Unit,
    onClose: () -> Unit
) {
    val sellValue = (tower.totalInvested * 0.72f).roundToInt()
    val specName = when (tower.branch) {
        TowerBranch.BRANCH_A -> tower.type.branchA.title
        TowerBranch.BRANCH_B -> tower.type.branchB.title
        TowerBranch.NONE -> tower.type.title
    }

    Surface(
        color = AbyssDeep,
        border = BorderStroke(1.dp, tower.type.accentColor.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$specName · Ур.${tower.level}",
                            style = MaterialTheme.typography.titleMedium,
                            color = tower.type.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tower.onVent) {
                            Text("🔥+25%", style = MaterialTheme.typography.labelSmall, color = MagmaOrange)
                        }
                        if (tower.buffedByCoral) {
                            Text("✦Полип", style = MaterialTheme.typography.labelSmall, color = KelpEmerald)
                        }
                    }
                    val statLine = if (tower.type == TowerType.PEARL_FARM) {
                        "Добыто: ${tower.totalEssenceFarmed}💧 · ${tower.totalPearlsFarmed}🦪"
                    } else {
                        "Урон за бой: ${tower.totalDamageDealt.roundToInt()} · Цель: ${tower.priority.label}"
                    }
                    Text(statLine, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tower.type != TowerType.PEARL_FARM && tower.type != TowerType.RESONANCE_CORAL) {
                        IconButton(
                            onClick = onCyclePriority,
                            modifier = Modifier.testTag("tower_priority_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrackChanges,
                                contentDescription = "Приоритет цели",
                                tint = BiolumeCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onSell,
                        modifier = Modifier.testTag("tower_sell_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Продать за $sellValue",
                            tint = DangerRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("tower_inspector_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Закрыть инспектор",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            when (tower.level) {
                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onUpgrade,
                            enabled = essence >= upgradeLv2Cost,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("upgrade_tower_lv2_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BiolumeCyan,
                                contentColor = AbyssVoid
                            )
                        ) {
                            Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Улучшить до Ур.2 · $upgradeLv2Cost💧", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onSell,
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f))
                        ) {
                            Text("+$sellValue💧", color = DangerRed, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                2 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BranchUpgradeCard(
                            title = tower.type.branchA.title,
                            subtitle = tower.type.branchA.subtitle,
                            cost = branchACost,
                            canAfford = essence >= branchACost,
                            accent = BiolumeCyan,
                            testTag = "branch_a_button",
                            onClick = { onSpecialize(TowerBranch.BRANCH_A) },
                            modifier = Modifier.weight(1f)
                        )
                        BranchUpgradeCard(
                            title = tower.type.branchB.title,
                            subtitle = tower.type.branchB.subtitle,
                            cost = branchBCost,
                            canAfford = essence >= branchBCost,
                            accent = PearlGold,
                            testTag = "branch_b_button",
                            onClick = { onSpecialize(TowerBranch.BRANCH_B) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "★ Максимальная специализация активна",
                            style = MaterialTheme.typography.labelMedium,
                            color = PearlGold
                        )
                        Text(
                            text = "Продажа: +$sellValue💧",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchUpgradeCard(
    title: String,
    subtitle: String,
    cost: Int,
    canAfford: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = canAfford,
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (canAfford) accent.copy(alpha = 0.16f) else AbyssTrench,
        border = BorderStroke(1.dp, if (canAfford) accent else AbyssBorder.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canAfford) accent else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$cost💧",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canAfford) PearlGold else DangerRed
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RelicChoiceModal(
    options: List<AbyssalRelic>,
    rerollsLeft: Int,
    onChoose: (AbyssalRelic) -> Unit,
    onReroll: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.86f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = AbyssDeep),
            border = BorderStroke(1.5.dp, PearlGold.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "✦ ДАР БЕЗДНЫ",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PearlGold
                )
                Text(
                    text = "Выберите 1 артефакт для усиления билда в этом забеге:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                options.forEach { relic ->
                    Surface(
                        onClick = { onChoose(relic) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("relic_choice_${relic.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = AbyssTrench,
                        border = BorderStroke(1.2.dp, relic.accentColor.copy(alpha = 0.7f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = relic.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = relic.accentColor
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = relic.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (rerollsLeft > 0) {
                    OutlinedButton(
                        onClick = onReroll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("relic_reroll_button"),
                        border = BorderStroke(1.dp, BiolumeCyan)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = BiolumeCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Перебросить выбор (осталось $rerollsLeft)", color = BiolumeCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun RunSummaryModal(
    state: GameUiState,
    onContinueEndless: () -> Unit,
    onReturnToHub: () -> Unit
) {
    val isVictory = state.phase == GamePhase.VICTORY
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.88f))
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = AbyssDeep),
            border = BorderStroke(1.5.dp, if (isVictory) PearlGold else CoralPink),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isVictory) "ПОБЕДА НАД БЕЗДНОЙ!" else "СЕРДЦЕ РИФА ПАЛО",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isVictory) PearlGold else CoralPink
                )
                Text(
                    text = "${state.mapId.title} · ${state.difficulty.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )

                Surface(
                    color = AbyssTrench,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatRow("Достигнутая волна", "${state.waveNumber}", BiolumeCyan)
                        SummaryStatRow("Уничтожено монстров", "${state.monstersKilled}", TextPrimary)
                        SummaryStatRow("Собрано реликвий", "${state.activeRelics.size}", KelpEmerald)
                        SummaryStatRow("Тактический счёт", "${state.score}", TextPrimary)
                        SummaryStatRow("Нафармлено Жемчуга", "+${state.pearlsFarmed} 🦪", PearlGold)
                    }
                }

                Text(
                    text = if (state.rewardSaved) "✓ Жемчуг и рекорд сохранены в облаке" else "Синхронизация с Лабораторией Рифа...",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.rewardSaved) KelpEmerald else TextSecondary
                )

                if (isVictory) {
                    Button(
                        onClick = onContinueEndless,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("continue_endless_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = PearlGold, contentColor = AbyssVoid)
                    ) {
                        Text("В Бесконечную Бездну (Жемчуг x1.5!)", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Button(
                    onClick = onReturnToHub,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_return_hub_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVictory) AbyssSurface else BiolumeCyan,
                        contentColor = if (isVictory) TextPrimary else AbyssVoid
                    )
                ) {
                    Text("В Лабораторию Рифа", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SummaryStatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.Bold)
    }
}
