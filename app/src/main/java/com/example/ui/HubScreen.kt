package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DifficultyTier
import com.example.data.PlayerProfile
import com.example.data.ReefMapId
import com.example.ui.theme.AbyssBorder
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AbyssSurface
import com.example.ui.theme.AbyssTrench
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BiolumeCyan
import com.example.ui.theme.CoralPink
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.PearlGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HubScreen(
    reefViewModel: ReefViewModel,
    onLaunchExpedition: (ReefMapId, DifficultyTier, PlayerProfile) -> Unit,
    onSignOut: () -> Unit
) {
    val profileUi by reefViewModel.profileState.collectAsStateWithLifecycle()
    val runs by reefViewModel.runsState.collectAsStateWithLifecycle()
    val actionMessage by reefViewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by reefViewModel.isBusy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedMap by remember { mutableStateOf(ReefMapId.CANYON) }
    var selectedDifficulty by remember { mutableStateOf(DifficultyTier.STANDARD) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            reefViewModel.clearMessage()
        }
    }

    val navLabels = listOf(
        stringResource(R.string.tab_expedition),
        stringResource(R.string.tab_lab),
        stringResource(R.string.tab_codex)
    )
    val navIcons = listOf(
        Icons.Filled.Explore,
        Icons.Filled.Science,
        Icons.AutoMirrored.Filled.MenuBook
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = AbyssVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = AbyssDeep,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navLabels.forEachIndexed { idx, label ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                modifier = Modifier.testTag("hub_tab_$idx"),
                                icon = { Icon(navIcons[idx], contentDescription = label) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BiolumeCyan,
                                    selectedTextColor = BiolumeCyan,
                                    indicatorColor = BiolumeCyan.copy(alpha = 0.18f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = AbyssDeep,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        navLabels.forEachIndexed { idx, label ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                modifier = Modifier.testTag("hub_rail_tab_$idx"),
                                icon = { Icon(navIcons[idx], contentDescription = label) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BiolumeCyan,
                                    selectedTextColor = BiolumeCyan,
                                    indicatorColor = BiolumeCyan.copy(alpha = 0.18f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    // Persistent Commander Header Bar
                    val profile = (profileUi as? UiState.Success)?.data
                    HubHeaderBar(
                        profile = profile,
                        onSignOut = onSignOut
                    )

                    when (val state = profileUi) {
                        UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = BiolumeCyan)
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "Загрузка Лаборатории Рифа...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = CoralPink
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = { reefViewModel.ensureProfile() },
                                        modifier = Modifier.testTag("retry_profile_button")
                                    ) {
                                        Text(stringResource(R.string.btn_retry))
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 680.dp)
                                ) {
                                    when (selectedTab) {
                                        0 -> ExpeditionTab(
                                            profile = state.data,
                                            selectedMap = selectedMap,
                                            selectedDifficulty = selectedDifficulty,
                                            isBusy = isBusy,
                                            onSelectMap = { selectedMap = it },
                                            onUnlockMap = { reefViewModel.unlockMap(it) },
                                            onSelectDifficulty = { selectedDifficulty = it },
                                            onStartGame = {
                                                onLaunchExpedition(selectedMap, selectedDifficulty, state.data)
                                            }
                                        )
                                        1 -> ReefLabScreen(
                                            profile = state.data,
                                            runs = runs,
                                            isBusy = isBusy,
                                            onPurchaseUpgrade = { reefViewModel.purchaseUpgrade(it) }
                                        )
                                        else -> CodexScreen()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubHeaderBar(
    profile: PlayerProfile?,
    onSignOut: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AbyssDeep)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = profile?.displayName ?: "Синхронизация...",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (profile != null) {
                Surface(
                    color = AbyssTrench,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PearlGold.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "${profile.pearls} 🦪",
                        style = MaterialTheme.typography.titleMedium,
                        color = PearlGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = stringResource(R.string.cd_sign_out),
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpeditionTab(
    profile: PlayerProfile,
    selectedMap: ReefMapId,
    selectedDifficulty: DifficultyTier,
    isBusy: Boolean,
    onSelectMap: (ReefMapId) -> Unit,
    onUnlockMap: (ReefMapId) -> Unit,
    onSelectDifficulty: (DifficultyTier) -> Unit,
    onStartGame: () -> Unit
) {
    val activeMapUnlocked = profile.isMapUnlocked(selectedMap)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner + Quick Stats
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_abyssal_hero_1797865698921),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(AbyssVoid.copy(alpha = 0.2f), AbyssVoid.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "ТАКТИЧЕСКАЯ ЭКСПЕДИЦИЯ",
                        style = MaterialTheme.typography.labelSmall,
                        color = BiolumeCyan
                    )
                    Text(
                        text = "Защити Сердце Рифа",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Забегов: ${profile.totalRuns}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("Убито: ${profile.totalKills}", style = MaterialTheme.typography.labelSmall, color = KelpEmerald)
                        Text("Рекорд: ${profile.bestScore}", style = MaterialTheme.typography.labelSmall, color = PearlGold)
                    }
                }
            }
        }

        // Map Selection
        item {
            Text("ВЫБОР ЛОКАЦИИ", style = MaterialTheme.typography.titleMedium, color = BiolumeCyan)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ReefMapId.entries.forEach { map ->
                    val unlocked = profile.isMapUnlocked(map)
                    val isSelected = selectedMap == map
                    val bestWave = profile.bestWaveFor(map)

                    Surface(
                        onClick = { onSelectMap(map) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_card_${map.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) AbyssSurface else AbyssTrench,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = when {
                                isSelected && unlocked -> BiolumeCyan
                                isSelected -> PearlGold
                                else -> AbyssBorder.copy(alpha = 0.45f)
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!unlocked) {
                                        Icon(Icons.Filled.Lock, contentDescription = "Закрыто", tint = PearlGold, modifier = Modifier.size(16.dp))
                                    }
                                    Text(map.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    repeat(map.difficultyRating) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = PearlGold, modifier = Modifier.size(14.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "x${map.pearlMultiplier} 🦪",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PearlGold
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(map.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (unlocked) {
                                        if (bestWave > 0) "Рекорд: Волна $bestWave" else "Ещё не пройдено"
                                    } else {
                                        "Откройте за ${map.unlockCost} 🦪 или победой на пред. карте"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) KelpEmerald else PearlGold
                                )
                                if (!unlocked) {
                                    Button(
                                        onClick = { onUnlockMap(map) },
                                        enabled = profile.pearls >= map.unlockCost && !isBusy,
                                        modifier = Modifier.testTag("unlock_map_${map.id}"),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PearlGold, contentColor = AbyssVoid)
                                    ) {
                                        Text("${map.unlockCost} 🦪", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Difficulty Selector
        item {
            Text("СЛОЖНОСТЬ ПОГРУЖЕНИЯ", style = MaterialTheme.typography.titleMedium, color = CoralPink)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DifficultyTier.entries.forEach { tier ->
                    val selected = selectedDifficulty == tier
                    val accent = when (tier) {
                        DifficultyTier.STANDARD -> KelpEmerald
                        DifficultyTier.HARD -> PearlGold
                        DifficultyTier.NIGHTMARE -> CoralPink
                    }
                    Surface(
                        onClick = { onSelectDifficulty(tier) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("difficulty_${tier.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.2f) else AbyssTrench,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else AbyssBorder.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(tier.title, style = MaterialTheme.typography.titleSmall, color = if (selected) accent else TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "x${tier.pearlRewardMultiplier} 🦪",
                                style = MaterialTheme.typography.labelSmall,
                                color = PearlGold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = selectedDifficulty.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        // Launch Expedition Primary CTA
        item {
            Button(
                onClick = onStartGame,
                enabled = activeMapUnlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("start_expedition_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BiolumeCyan,
                    contentColor = AbyssVoid,
                    disabledContainerColor = AbyssSurface,
                    disabledContentColor = TextSecondary
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (activeMapUnlocked) {
                        "${stringResource(R.string.btn_start_expedition)}: ${selectedMap.title}"
                    } else {
                        "Сначала откройте локацию (${selectedMap.unlockCost} 🦪)"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
