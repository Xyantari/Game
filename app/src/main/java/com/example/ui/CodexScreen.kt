package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.AbyssalRelic
import com.example.game.MonsterType
import com.example.game.TidePhase
import com.example.game.TowerType
import com.example.ui.theme.AbyssBorder
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AbyssSurface
import com.example.ui.theme.AbyssTrench
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BiolumeCyan
import com.example.ui.theme.CoralPink
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.MagmaOrange
import com.example.ui.theme.PearlGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun CodexScreen() {
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf("Башни (7)", "Бестиарий (9)", "Приливы и Реликвии")

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sections.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedSection == idx,
                    onClick = { selectedSection = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("codex_tab_$idx"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BiolumeCyan.copy(alpha = 0.22f),
                        selectedLabelColor = BiolumeCyan,
                        containerColor = AbyssTrench,
                        labelColor = TextSecondary
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (selectedSection == idx) BiolumeCyan else AbyssBorder
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedSection) {
                0 -> {
                    items(TowerType.entries) { tower ->
                        Surface(
                            color = AbyssTrench,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, tower.accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(tower.accentColor.copy(alpha = 0.85f))
                                                .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                        )
                                        Column {
                                            Text(tower.title, style = MaterialTheme.typography.titleMedium, color = tower.accentColor)
                                            Text(tower.roleTag, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                    Text("${tower.cost} 💧", style = MaterialTheme.typography.labelLarge, color = BiolumeCyan)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(tower.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CodexBranchPill(
                                        title = "A: ${tower.branchA.title}",
                                        desc = tower.branchA.subtitle,
                                        color = BiolumeCyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CodexBranchPill(
                                        title = "B: ${tower.branchB.title}",
                                        desc = tower.branchB.subtitle,
                                        color = PearlGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    items(MonsterType.entries.filter { it != MonsterType.JELLY_SPAWN }) { m ->
                        Surface(
                            color = AbyssTrench,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, m.accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(m.accentColor)
                                        )
                                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = m.accentColor)
                                    }
                                    Text(
                                        text = if (m.isBoss) "БОСС · -${m.coreDamage}HP" else "+${m.essenceReward}💧",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (m.isBoss) CoralPink else BiolumeCyan
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("HP: ${m.baseHp.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = KelpEmerald)
                                    if (m.armor > 0f) {
                                        Text("Броня: ${(m.armor * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MagmaOrange)
                                    }
                                    if (m.shieldRatio > 0f) {
                                        Text("Щит: ${(m.shieldRatio * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = BiolumeCyan)
                                    }
                                    if (m.isCloaked) {
                                        Text("НЕВИДИМ", style = MaterialTheme.typography.labelSmall, color = CoralPink)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(m.traitDescription, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Text("ФАЗЫ ПРИЛИВА", style = MaterialTheme.typography.titleMedium, color = BiolumeCyan)
                    }
                    items(TidePhase.entries) { tide ->
                        Surface(
                            color = AbyssTrench,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AbyssBorder.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(tide.title, style = MaterialTheme.typography.titleSmall, color = PearlGold)
                                Spacer(Modifier.height(4.dp))
                                Text(tide.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("АРТЕФАКТЫ БЕЗДНЫ (РЕЛИКВИИ)", style = MaterialTheme.typography.titleMedium, color = PearlGold)
                    }
                    items(AbyssalRelic.entries) { relic ->
                        Surface(
                            color = AbyssTrench,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, relic.accentColor.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("✦ ${relic.title}", style = MaterialTheme.typography.titleSmall, color = relic.accentColor)
                                Spacer(Modifier.height(3.dp))
                                Text(relic.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodexBranchPill(
    title: String,
    desc: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AbyssDeep,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = color)
            Spacer(Modifier.height(2.dp))
            Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
