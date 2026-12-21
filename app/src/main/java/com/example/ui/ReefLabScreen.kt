package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DifficultyTier
import com.example.data.PlayerProfile
import com.example.data.ReefMapId
import com.example.data.ReefUpgradeType
import com.example.data.RunRecord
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
fun ReefLabScreen(
    profile: PlayerProfile,
    runs: List<RunRecord>,
    isBusy: Boolean,
    onPurchaseUpgrade: (ReefUpgradeType) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Reef Lab Header Artwork Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_reef_lab_banner_1797866613492),
                    contentDescription = stringResource(R.string.cd_lab_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(AbyssVoid.copy(alpha = 0.25f), AbyssVoid.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, tint = BiolumeCyan, modifier = Modifier.size(20.dp))
                        Text(
                            text = "ЛАБОРАТОРИЯ РИФА",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Постоянные улучшения действуют в каждом забеге. Всего добыто: ${profile.totalPearlsEarned} 🦪",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Permanent Upgrades List
        items(ReefUpgradeType.entries) { upgrade ->
            val currentLvl = profile.levelOf(upgrade)
            val isMax = currentLvl >= upgrade.maxLevel
            val cost = upgrade.costForNextLevel(currentLvl)
            val canAfford = !isMax && profile.pearls >= cost && !isBusy

            Surface(
                color = AbyssTrench,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (canAfford) PearlGold.copy(alpha = 0.5f) else AbyssBorder.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = upgrade.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = upgrade.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onPurchaseUpgrade(upgrade) },
                            enabled = canAfford,
                            modifier = Modifier.testTag("lab_upgrade_${upgrade.name.lowercase()}"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PearlGold,
                                contentColor = AbyssVoid,
                                disabledContainerColor = AbyssSurface,
                                disabledContentColor = TextSecondary
                            )
                        ) {
                            if (isMax) {
                                Text("МАКС", style = MaterialTheme.typography.labelMedium)
                            } else {
                                Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("$cost 🦪", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ур. $currentLvl / ${upgrade.maxLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BiolumeCyan
                        )
                        Text(
                            text = if (currentLvl == 0) "Не изучено" else upgrade.effectFormat(currentLvl),
                            style = MaterialTheme.typography.labelSmall,
                            color = KelpEmerald
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { currentLvl.toFloat() / upgrade.maxLevel.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = PearlGold,
                        trackColor = AbyssDeep
                    )
                }
            }
        }

        // Expedition History Log
        item {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PearlGold, modifier = Modifier.size(20.dp))
                Text(
                    text = "ЖУРНАЛ ПОГРУЖЕНИЙ",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        if (runs.isEmpty()) {
            item {
                Surface(
                    color = AbyssTrench.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AbyssBorder.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Здесь появится история ваших экспедиций, рекорды волн и добытый жемчуг. Начните первое погружение во вкладке «Экспедиция»!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(runs, key = { it.id }) { run ->
                val map = ReefMapId.fromId(run.mapId)
                val diff = DifficultyTier.fromName(run.difficulty)
                Surface(
                    color = AbyssTrench,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (run.victory) KelpEmerald.copy(alpha = 0.5f) else AbyssBorder.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${map.title} · ${diff.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Волна ${run.waveReached} · ${run.monstersKilled} врагов · Счёт ${run.score}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${run.pearlsEarned} 🦪",
                                style = MaterialTheme.typography.labelLarge,
                                color = PearlGold
                            )
                            Text(
                                text = if (run.victory) "ПОБЕДА" else "ОБОРОНА",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (run.victory) KelpEmerald else CoralPink
                            )
                        }
                    }
                }
            }
        }
    }
}
