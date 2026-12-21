package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.game.DriftPearl
import com.example.game.GameUiState
import com.example.game.MonsterInstance
import com.example.game.MonsterType
import com.example.game.ReefMaps
import com.example.game.TidePhase
import com.example.game.TileType
import com.example.game.TowerBranch
import com.example.game.TowerInstance
import com.example.game.TowerType
import com.example.ui.theme.BiolumeCyan
import com.example.ui.theme.CoralPink
import com.example.ui.theme.CryoIce
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.MagmaOrange
import com.example.ui.theme.PearlGold
import com.example.ui.theme.ToxicLime
import com.example.ui.theme.VioletAbyss
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun BattlefieldCanvas(
    state: GameUiState,
    onTapWorld: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapDef = remember(state.mapId) { ReefMaps.byId(state.mapId) }
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardRatio = mapDef.cols.toFloat() / mapDef.rows.toFloat()
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(boardRatio, matchHeightConstraintsFirst = maxWidth / maxHeight > boardRatio)
                .testTag("battlefield_canvas")
                .pointerInput(mapDef.id) {
                    detectTapGestures { offset ->
                        val cell = min(size.width / mapDef.cols.toFloat(), size.height / mapDef.rows.toFloat())
                        if (cell > 0f) {
                            onTapWorld(offset.x / cell, offset.y / cell)
                        }
                    }
                }
        ) {
            val cell = min(size.width / mapDef.cols, size.height / mapDef.rows)
            val boardW = cell * mapDef.cols
            val boardH = cell * mapDef.rows

            // 1. Deep-sea atmospheric backdrop tuned to current TidePhase
            val topBg = when (state.tidePhase) {
                TidePhase.LOW_TIDE -> Color(0xFF0A2438)
                TidePhase.SLACK_WATER -> Color(0xFF06172B)
                TidePhase.HIGH_TIDE -> Color(0xFF05132E)
            }
            val botBg = when (state.tidePhase) {
                TidePhase.LOW_TIDE -> Color(0xFF061624)
                TidePhase.SLACK_WATER -> Color(0xFF030B16)
                TidePhase.HIGH_TIDE -> Color(0xFF071B3E)
            }
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topBg, botBg)),
                size = Size(boardW, boardH),
                cornerRadius = CornerRadius(cell * 0.35f)
            )

            // Subtle animated underwater caustic bands
            for (k in 0..4) {
                val yWave = ((state.timeSec * 0.25f + k * 0.22f) % 1.2f - 0.1f) * boardH
                drawLine(
                    color = BiolumeCyan.copy(alpha = 0.045f),
                    start = Offset(0f, yWave),
                    end = Offset(boardW, yWave + cell * 0.8f),
                    strokeWidth = cell * 0.35f
                )
            }

            // 2. Draw Grid Tiles
            for (r in 0 until mapDef.rows) {
                for (c in 0 until mapDef.cols) {
                    val tile = mapDef.tileAt(c, r)
                    val left = c * cell
                    val top = r * cell
                    val pad = cell * 0.06f

                    when (tile) {
                        TileType.REEF -> {
                            drawRoundRect(
                                color = Color(0xFF0F2740),
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(cell - pad * 2, cell - pad * 2),
                                cornerRadius = CornerRadius(cell * 0.16f)
                            )
                            drawRoundRect(
                                color = Color(0xFF1F476E).copy(alpha = 0.45f),
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(cell - pad * 2, cell - pad * 2),
                                cornerRadius = CornerRadius(cell * 0.16f),
                                style = Stroke(width = 1.2f)
                            )
                        }
                        TileType.VENT -> {
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(MagmaOrange.copy(alpha = 0.45f), Color(0xFF1C2338)),
                                    center = Offset(left + cell * 0.5f, top + cell * 0.5f),
                                    radius = cell * 0.6f
                                ),
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(cell - pad * 2, cell - pad * 2),
                                cornerRadius = CornerRadius(cell * 0.18f)
                            )
                            val pulse = 0.22f + 0.12f * sin(state.timeSec * 3.5f + c + r).toFloat()
                            drawCircle(
                                color = MagmaOrange.copy(alpha = 0.7f),
                                radius = cell * pulse,
                                center = Offset(left + cell * 0.5f, top + cell * 0.5f),
                                style = Stroke(width = 2.2f)
                            )
                            drawCircle(
                                color = PearlGold.copy(alpha = 0.55f),
                                radius = cell * 0.11f,
                                center = Offset(left + cell * 0.5f, top + cell * 0.5f)
                            )
                        }
                        TileType.TIDAL_FLAT -> {
                            val isExposed = state.tidePhase == TidePhase.LOW_TIDE
                            val flatColor = if (isExposed) Color(0xFF1B434F) else Color(0xFF0C2D4A)
                            val borderColor = if (isExposed) KelpEmerald.copy(alpha = 0.75f) else BiolumeCyan.copy(alpha = 0.45f)
                            drawRoundRect(
                                color = flatColor,
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(cell - pad * 2, cell - pad * 2),
                                cornerRadius = CornerRadius(cell * 0.18f)
                            )
                            drawRoundRect(
                                color = borderColor,
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(cell - pad * 2, cell - pad * 2),
                                cornerRadius = CornerRadius(cell * 0.18f),
                                style = Stroke(width = if (isExposed) 2.2f else 1.4f)
                            )
                            // Wave ripple icon on empty tidal flat
                            drawArc(
                                color = borderColor.copy(alpha = 0.55f),
                                startAngle = 200f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(left + cell * 0.25f, top + cell * 0.36f),
                                size = Size(cell * 0.5f, cell * 0.28f),
                                style = Stroke(width = 2f, cap = StrokeCap.Round)
                            )
                        }
                        TileType.PATH, TileType.SPAWN, TileType.CORE -> {
                            val trenchColor = if (state.tidePhase == TidePhase.HIGH_TIDE) {
                                Color(0xFF052442)
                            } else {
                                Color(0xFF05182C)
                            }
                            drawRect(
                                color = trenchColor,
                                topLeft = Offset(left, top),
                                size = Size(cell + 0.5f, cell + 0.5f)
                            )
                        }
                    }
                }
            }

            // 3. Draw Glowing Ocean Current Ribbon along every Path
            mapDef.paths.forEach { pathPts ->
                val ribbon = Path()
                pathPts.forEachIndexed { idx, pt ->
                    val cx = (pt.col + 0.5f) * cell
                    val cy = (pt.row + 0.5f) * cell
                    if (idx == 0) ribbon.moveTo(cx, cy) else ribbon.lineTo(cx, cy)
                }
                val streamColor = when (state.tidePhase) {
                    TidePhase.HIGH_TIDE -> BiolumeCyan.copy(alpha = 0.34f)
                    TidePhase.SLACK_WATER -> BiolumeCyan.copy(alpha = 0.18f)
                    TidePhase.LOW_TIDE -> Color(0xFF38BDF8).copy(alpha = 0.14f)
                }
                drawPath(ribbon, color = streamColor, style = Stroke(width = cell * 0.42f, cap = StrokeCap.Round))
                drawPath(ribbon, color = BiolumeCyan.copy(alpha = 0.18f), style = Stroke(width = cell * 0.08f, cap = StrokeCap.Round))

                // Flowing current particles moving along path
                val flowSpeed = when (state.tidePhase) {
                    TidePhase.HIGH_TIDE -> 2.8f
                    TidePhase.SLACK_WATER -> 1.5f
                    TidePhase.LOW_TIDE -> 0.9f
                }
                val segCount = pathPts.size - 1
                for (pIdx in 0 until segCount step 2) {
                    val t = ((state.timeSec * flowSpeed + pIdx * 0.7f) % segCount)
                    val seg = t.toInt().coerceIn(0, segCount - 1)
                    val frac = t - seg
                    val a = pathPts[seg]
                    val b = pathPts[seg + 1]
                    val px = (a.col + 0.5f + (b.col - a.col) * frac) * cell
                    val py = (a.row + 0.5f + (b.row - a.row) * frac) * cell
                    drawCircle(
                        color = BiolumeCyan.copy(alpha = 0.55f),
                        radius = cell * 0.07f,
                        center = Offset(px, py)
                    )
                }

                // Draw Spawn Rift Portal
                val spawn = pathPts.first()
                drawSpawnPortal((spawn.col + 0.5f) * cell, (spawn.row + 0.5f) * cell, cell, state.timeSec)
            }

            // Draw Reef Pearl Core (at end of first path — shared or primary core)
            val corePt = mapDef.paths.first().last()
            drawReefCore(
                cx = (corePt.col + 0.5f) * cell,
                cy = (corePt.row + 0.5f) * cell,
                cell = cell,
                hpRatio = (state.coreHp.toFloat() / state.maxCoreHp.coerceAtLeast(1)).coerceIn(0f, 1f),
                timeSec = state.timeSec
            )

            // 4. Persistent Hazard Zones (Lava & Acid Brine)
            state.hazards.forEach { hz ->
                val alpha = (hz.remainingSec / hz.maxSec).coerceIn(0.2f, 1f) * 0.45f
                val color = if (hz.isLava) MagmaOrange else ToxicLime
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                        center = Offset(hz.x * cell, hz.y * cell),
                        radius = hz.radius * cell
                    ),
                    radius = hz.radius * cell,
                    center = Offset(hz.x * cell, hz.y * cell)
                )
            }

            // 5. Synergy Coral Tether Beams
            state.synergyBeams.forEach { beam ->
                drawLine(
                    color = beam.color.copy(alpha = 0.45f),
                    start = Offset(beam.fromX * cell, beam.fromY * cell),
                    end = Offset(beam.toX * cell, beam.toY * cell),
                    strokeWidth = cell * 0.09f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(beam.fromX * cell, beam.fromY * cell),
                    end = Offset(beam.toX * cell, beam.toY * cell),
                    strokeWidth = cell * 0.025f
                )
            }

            // 6. Selected Tower Range Circle
            val selectedTower = state.towers.firstOrNull { it.id == state.selectedTowerId }
            if (selectedTower != null) {
                val tx = (selectedTower.col + 0.5f) * cell
                val ty = (selectedTower.row + 0.5f) * cell
                val rangeCells = selectedTower.type.baseRange *
                    (if (selectedTower.level >= 2) 1.12f else 1f) *
                    (if (selectedTower.level >= 3) 1.12f else 1f) *
                    (1f + selectedTower.coralRangeBonus)
                drawCircle(
                    color = selectedTower.type.accentColor.copy(alpha = 0.14f),
                    radius = rangeCells * cell,
                    center = Offset(tx, ty)
                )
                drawCircle(
                    color = selectedTower.type.accentColor.copy(alpha = 0.72f),
                    radius = rangeCells * cell,
                    center = Offset(tx, ty),
                    style = Stroke(width = 2.5f)
                )
            }

            // 7. Draw Towers
            state.towers.forEach { tower ->
                drawTower(
                    tower = tower,
                    cell = cell,
                    timeSec = state.timeSec,
                    isSelected = tower.id == state.selectedTowerId,
                    overcharged = state.overchargeTimer > 0f
                )
            }

            // 8. Draw Expanding Vortex / Splash Pulses
            state.vortexPulses.forEach { pulse ->
                val frac = 1f - (pulse.remainingSec / pulse.maxSec).coerceIn(0f, 1f)
                val r = pulse.maxRadius * cell * (0.25f + 0.75f * frac)
                drawCircle(
                    color = pulse.color.copy(alpha = (1f - frac) * 0.65f),
                    radius = r,
                    center = Offset(pulse.x * cell, pulse.y * cell),
                    style = Stroke(width = cell * 0.11f * (1f - frac * 0.5f))
                )
            }

            // 9. Draw Monsters
            state.monsters.forEach { monster ->
                drawMonster(monster, cell, state.timeSec)
            }

            // 10. Draw Projectiles
            state.projectiles.forEach { p ->
                val px = p.x * cell
                val py = p.y * cell
                val radius = when (p.towerType) {
                    TowerType.MORTAR_CRAB -> cell * 0.17f
                    TowerType.CRYO_JELLY -> cell * 0.14f
                    else -> cell * 0.10f
                }
                drawCircle(color = p.color.copy(alpha = 0.35f), radius = radius * 1.9f, center = Offset(px, py))
                drawCircle(color = p.color, radius = radius, center = Offset(px, py))
                drawCircle(color = Color.White, radius = radius * 0.45f, center = Offset(px, py))
            }

            // 11. Draw Crackling Chain Lightning Arcs
            state.lightningArcs.forEach { arc ->
                val alpha = (arc.remainingSec / arc.maxSec).coerceIn(0f, 1f)
                for (i in 0 until arc.points.size - 1) {
                    val (ax, ay) = arc.points[i]
                    val (bx, by) = arc.points[i + 1]
                    val p1 = Offset(ax * cell, ay * cell)
                    val p2 = Offset(bx * cell, by * cell)
                    val mid = Offset(
                        (p1.x + p2.x) * 0.5f + sin(state.timeSec * 40f + i).toFloat() * cell * 0.16f,
                        (p1.y + p2.y) * 0.5f + cos(state.timeSec * 36f + i).toFloat() * cell * 0.16f
                    )
                    drawLine(arc.color.copy(alpha = alpha * 0.9f), p1, mid, strokeWidth = cell * 0.12f, cap = StrokeCap.Round)
                    drawLine(arc.color.copy(alpha = alpha * 0.9f), mid, p2, strokeWidth = cell * 0.12f, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = alpha), p1, mid, strokeWidth = cell * 0.04f)
                    drawLine(Color.White.copy(alpha = alpha), mid, p2, strokeWidth = cell * 0.04f)
                }
            }

            // 12. Draw Tappable Glowing Drift Pearls!
            state.driftPearls.forEach { dp ->
                drawDriftPearl(dp, cell, state.timeSec)
            }

            // 13. Draw Floating Combat / Farm Popups
            state.floatingTexts.forEach { ft ->
                val alpha = (ft.remainingSec / ft.maxSec).coerceIn(0f, 1f)
                textPaint.textSize = cell * 0.33f
                textPaint.color = ft.color.copy(alpha = alpha).toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    ft.text,
                    ft.x * cell,
                    ft.y * cell,
                    textPaint
                )
            }
        }
    }
}

private fun DrawScope.drawSpawnPortal(cx: Float, cy: Float, cell: Float, timeSec: Float) {
    val pulse = 0.34f + 0.06f * sin(timeSec * 4f).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(VioletAbyss.copy(alpha = 0.85f), CoralPink.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(cx, cy),
            radius = cell * 0.52f
        ),
        radius = cell * 0.52f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = VioletAbyss,
        radius = cell * pulse,
        center = Offset(cx, cy),
        style = Stroke(width = 3f)
    )
}

private fun DrawScope.drawReefCore(cx: Float, cy: Float, cell: Float, hpRatio: Float, timeSec: Float) {
    val glow = 0.44f + 0.06f * sin(timeSec * 3f).toFloat()
    val coreColor = if (hpRatio > 0.35f) PearlGold else CoralPink
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coreColor.copy(alpha = 0.85f), BiolumeCyan.copy(alpha = 0.25f), Color.Transparent),
            center = Offset(cx, cy),
            radius = cell * 0.62f
        ),
        radius = cell * 0.62f,
        center = Offset(cx, cy)
    )
    // HP Arc Ring around the Reef Core
    drawArc(
        color = coreColor,
        startAngle = -90f,
        sweepAngle = 360f * hpRatio,
        useCenter = false,
        topLeft = Offset(cx - cell * 0.42f, cy - cell * 0.42f),
        size = Size(cell * 0.84f, cell * 0.84f),
        style = Stroke(width = cell * 0.1f, cap = StrokeCap.Round)
    )
    drawCircle(color = Color.White, radius = cell * glow * 0.42f, center = Offset(cx, cy))
}

private fun DrawScope.drawTower(
    tower: TowerInstance,
    cell: Float,
    timeSec: Float,
    isSelected: Boolean,
    overcharged: Boolean
) {
    val cx = (tower.col + 0.5f) * cell
    val cy = (tower.row + 0.5f) * cell
    val accent = tower.type.accentColor

    if (isSelected) {
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = cell * 0.48f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )
    }

    if (overcharged) {
        drawCircle(
            color = PearlGold.copy(alpha = 0.35f),
            radius = cell * 0.47f,
            center = Offset(cx, cy)
        )
    }

    // Pedestal base
    drawCircle(
        color = Color(0xFF0A1D33),
        radius = cell * 0.39f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = if (tower.branch != TowerBranch.NONE) PearlGold else accent.copy(alpha = 0.85f),
        radius = cell * 0.39f,
        center = Offset(cx, cy),
        style = Stroke(width = if (tower.level >= 3) 3.2f else 2f)
    )

    // Distinct Aquatic Silhouette per Tower Type
    when (tower.type) {
        TowerType.HARPOON_ANEMONE -> {
            val barrelLen = cell * 0.38f
            val bx = cx + cos(tower.angleRad) * barrelLen
            val by = cy + sin(tower.angleRad) * barrelLen
            drawCircle(color = accent.copy(alpha = 0.4f), radius = cell * 0.24f, center = Offset(cx, cy))
            drawLine(color = accent, start = Offset(cx, cy), end = Offset(bx, by), strokeWidth = cell * 0.13f, cap = StrokeCap.Round)
            drawCircle(color = Color.White, radius = cell * 0.08f, center = Offset(bx, by))
        }
        TowerType.VOLTAIC_EEL -> {
            val spin = timeSec * 4.2f
            for (k in 0..2) {
                val a = spin + k * (2f * PI.toFloat() / 3f)
                drawCircle(
                    color = BiolumeCyan,
                    radius = cell * 0.08f,
                    center = Offset(cx + cos(a) * cell * 0.22f, cy + sin(a) * cell * 0.22f)
                )
            }
            drawCircle(color = accent, radius = cell * 0.16f, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = cell * 0.07f, center = Offset(cx, cy))
        }
        TowerType.MAELSTROM_SIPHON -> {
            val spinDeg = (timeSec * 140f) % 360f
            drawArc(
                color = accent,
                startAngle = spinDeg,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(cx - cell * 0.28f, cy - cell * 0.28f),
                size = Size(cell * 0.56f, cell * 0.56f),
                style = Stroke(width = cell * 0.09f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.8f),
                startAngle = spinDeg + 180f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - cell * 0.16f, cy - cell * 0.16f),
                size = Size(cell * 0.32f, cell * 0.32f),
                style = Stroke(width = cell * 0.06f, cap = StrokeCap.Round)
            )
        }
        TowerType.PEARL_FARM -> {
            // Giant Clam Shell cradling a gleaming Pearl!
            val glow = 0.15f + 0.04f * sin(timeSec * 3.5f).toFloat()
            drawArc(
                color = Color(0xFFD99B38),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - cell * 0.29f, cy - cell * 0.22f),
                size = Size(cell * 0.58f, cell * 0.44f)
            )
            drawCircle(color = PearlGold, radius = cell * glow, center = Offset(cx, cy + cell * 0.04f))
            drawCircle(color = Color.White, radius = cell * 0.06f, center = Offset(cx - cell * 0.04f, cy))
        }
        TowerType.CRYO_JELLY -> {
            val bob = sin(timeSec * 4.5f + tower.id).toFloat() * cell * 0.04f
            drawArc(
                color = CryoIce,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - cell * 0.25f, cy - cell * 0.24f + bob),
                size = Size(cell * 0.50f, cell * 0.34f)
            )
            for (t in -1..1) {
                drawLine(
                    color = CryoIce.copy(alpha = 0.75f),
                    start = Offset(cx + t * cell * 0.11f, cy - cell * 0.05f + bob),
                    end = Offset(cx + t * cell * 0.13f, cy + cell * 0.23f),
                    strokeWidth = cell * 0.055f,
                    cap = StrokeCap.Round
                )
            }
        }
        TowerType.MORTAR_CRAB -> {
            drawCircle(color = MagmaOrange.copy(alpha = 0.9f), radius = cell * 0.26f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF2B1206), radius = cell * 0.14f, center = Offset(cx, cy))
            drawCircle(color = PearlGold, radius = cell * 0.07f, center = Offset(cx, cy))
        }
        TowerType.RESONANCE_CORAL -> {
            val pulse = 0.22f + 0.06f * sin(timeSec * 5f).toFloat()
            for (k in 0..4) {
                val a = k * (2f * PI.toFloat() / 5f) - PI.toFloat() / 2f
                drawLine(
                    color = KelpEmerald,
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a) * cell * 0.28f, cy + sin(a) * cell * 0.28f),
                    strokeWidth = cell * 0.08f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = Color.White, radius = cell * pulse * 0.45f, center = Offset(cx, cy))
        }
    }

    // Level indicator dots at bottom edge of tower
    val dotY = cy + cell * 0.34f
    for (lvl in 0 until tower.level) {
        val offsetX = (lvl - (tower.level - 1) * 0.5f) * cell * 0.15f
        drawCircle(
            color = if (tower.level == 3) PearlGold else Color.White,
            radius = cell * 0.055f,
            center = Offset(cx + offsetX, dotY)
        )
    }
}

private fun DrawScope.drawMonster(m: MonsterInstance, cell: Float, timeSec: Float) {
    val cx = m.x * cell
    val cy = m.y * cell
    val alpha = when {
        m.isSubmerged -> 0.25f
        m.type.isCloaked && m.revealedTimer <= 0f -> 0.38f
        else -> 1f
    }
    val baseRadius = when {
        m.type.isBoss -> cell * 0.42f
        m.type == MonsterType.TRENCH_JUGGERNAUT -> cell * 0.34f
        m.type == MonsterType.JELLY_SPAWN || m.type == MonsterType.PIRANHA -> cell * 0.20f
        else -> cell * 0.26f
    }

    // Freeze / Brittle / Boil / Toxin visual aura
    if (m.freezeTimer > 0f) {
        drawCircle(color = CryoIce.copy(alpha = 0.55f), radius = baseRadius * 1.45f, center = Offset(cx, cy))
    } else if (m.brittleTimer > 0f) {
        drawCircle(color = CryoIce.copy(alpha = 0.38f), radius = baseRadius * 1.28f, center = Offset(cx, cy), style = Stroke(2.2f))
    }
    if (m.boilTimer > 0f) {
        drawCircle(color = MagmaOrange.copy(alpha = 0.65f), radius = baseRadius * 1.25f, center = Offset(cx, cy), style = Stroke(2.2f))
    }
    if (m.toxinStacks > 0f) {
        drawCircle(color = ToxicLime.copy(alpha = 0.65f), radius = baseRadius * 1.15f, center = Offset(cx, cy), style = Stroke(1.8f))
    }

    // Body silhouette
    val bodyColor = m.type.accentColor.copy(alpha = alpha)
    if (m.type.isBoss) {
        val pulse = 1f + 0.08f * sin(timeSec * 6f).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(bodyColor, Color(0xFF4C0519)),
                center = Offset(cx, cy),
                radius = baseRadius * pulse
            ),
            radius = baseRadius * pulse,
            center = Offset(cx, cy)
        )
        drawCircle(color = PearlGold, radius = baseRadius * 1.05f, center = Offset(cx, cy), style = Stroke(3f))
    } else if (m.type == MonsterType.BASALT_CRAB || m.type == MonsterType.TRENCH_JUGGERNAUT) {
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(cx - baseRadius, cy - baseRadius * 0.8f),
            size = Size(baseRadius * 2f, baseRadius * 1.6f),
            cornerRadius = CornerRadius(baseRadius * 0.45f)
        )
    } else {
        drawCircle(color = bodyColor, radius = baseRadius, center = Offset(cx, cy))
    }

    // Glowing eyes
    if (!m.isSubmerged) {
        drawCircle(color = Color.White.copy(alpha = alpha), radius = baseRadius * 0.22f, center = Offset(cx - baseRadius * 0.28f, cy - baseRadius * 0.12f))
        drawCircle(color = Color.White.copy(alpha = alpha), radius = baseRadius * 0.22f, center = Offset(cx + baseRadius * 0.28f, cy - baseRadius * 0.12f))
    }

    // Bio-Shield ring
    if (m.shield > 0f) {
        drawCircle(
            color = BiolumeCyan.copy(alpha = 0.85f),
            radius = baseRadius * 1.22f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.6f)
        )
    }

    // HP & Shield bar above monster
    val barW = baseRadius * 2.3f
    val barH = cell * 0.085f
    val barX = cx - barW * 0.5f
    val barY = cy - baseRadius - cell * 0.17f
    val hpFrac = (m.hp / m.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    drawRect(color = Color(0xCC040B14), topLeft = Offset(barX, barY), size = Size(barW, barH))
    drawRect(
        color = if (m.type.isBoss) CoralPink else KelpEmerald,
        topLeft = Offset(barX, barY),
        size = Size(barW * hpFrac, barH)
    )
    if (m.maxShield > 0f && m.shield > 0f) {
        val shFrac = (m.shield / m.maxShield).coerceIn(0f, 1f)
        drawRect(
            color = BiolumeCyan,
            topLeft = Offset(barX, barY - barH * 0.85f),
            size = Size(barW * shFrac, barH * 0.7f)
        )
    }
}

private fun DrawScope.drawDriftPearl(dp: DriftPearl, cell: Float, timeSec: Float) {
    val cx = dp.x * cell
    val cy = dp.y * cell
    val pulse = 0.26f + 0.08f * sin(timeSec * 7f + dp.id).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(PearlGold.copy(alpha = 0.85f), BiolumeCyan.copy(alpha = 0.25f), Color.Transparent),
            center = Offset(cx, cy),
            radius = cell * 0.52f
        ),
        radius = cell * 0.52f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = PearlGold,
        radius = cell * pulse,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4f)
    )
    drawCircle(color = PearlGold, radius = cell * 0.17f, center = Offset(cx, cy))
    drawCircle(color = Color.White, radius = cell * 0.07f, center = Offset(cx - cell * 0.05f, cy - cell * 0.05f))
}
