package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val Z_SCALE = 0.72f       // Oblique 2.5D camera tilt foreshortening
private const val WALL_HEIGHT_U = 1.6f  // Extruded vertical wall height in world units
private const val CRATE_HEIGHT_U = 0.85f

private sealed class RenderItem(val sortZ: Float) {
    class Wall(val wall: RoomWall) : RenderItem(wall.z + wall.d / 2f)
    class CrateItem(val crate: Crate) : RenderItem(crate.z + 0.45f)
    class CampfireItem(val cf: Campfire) : RenderItem(cf.z)
    class ShrineItem(val shrine: Shrine) : RenderItem(shrine.z + 0.35f)
    class GemItem(val gem: Gem) : RenderItem(gem.z)
    class PickupItem(val pk: WorldPickup) : RenderItem(pk.z)
    class EnemyItem(val enemy: Enemy) : RenderItem(enemy.z)
    class HeroItem(val z: Float) : RenderItem(z)
    class WeaponItem(val w: WeaponInstance, val wx: Float, val wy: Float, z: Float) : RenderItem(z)
    class ProjectileItem(val p: Projectile) : RenderItem(p.z)
}

@Composable
fun ArenaCanvas(
    engine: GameEngine,
    frameTick: Long,
    modifier: Modifier = Modifier,
) {
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION") frameTick

        val minU = 10.dp.toPx()
        val maxU = 16.dp.toPx()
        val u = (size.minDimension / 24.5f).coerceIn(minU, maxU)
        val uz = u * Z_SCALE
        val halfW = size.width / 2f
        val halfH = size.height / 2f

        val shakeX = if (engine.shakeMag > 0f) (sin(engine.worldTime * 90f) * engine.shakeMag * u * 0.45f) else 0f
        val shakeZ = if (engine.shakeMag > 0f) (cos(engine.worldTime * 110f) * engine.shakeMag * uz * 0.45f) else 0f

        val camOffX = halfW - engine.camX * u + shakeX
        val camOffY = halfH - engine.camZ * uz + shakeZ

        fun sx(wx: Float) = camOffX + wx * u
        fun sy(wz: Float) = camOffY + wz * uz

        // Deep cosmic sky / outer diorama void + subtle stars
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF070917), Color(0xFF12183A), Color(0xFF060814)),
            ),
        )
        for (s in 0 until 22) {
            val fx = ((s * 173 + 41) % 97) / 97f
            val fy = ((s * 251 + 19) % 89) / 89f
            val twinkle = 0.25f + 0.55f * (0.5f + 0.5f * sin(engine.worldTime * (1.8f + (s % 4) * 0.6f) + s))
            drawCircle(
                color = if (s % 3 == 0) Color(0xFF38BDF8).copy(alpha = twinkle) else Color.White.copy(alpha = twinkle * 0.8f),
                radius = if (s % 5 == 0) 2.6f else 1.6f,
                center = Offset(fx * size.width, fy * size.height),
            )
        }

        val arenaW = PlaygroundWorld.ARENA_HALF * 2f * u
        val arenaH = PlaygroundWorld.ARENA_HALF * 2f * uz
        val arenaLeft = sx(-PlaygroundWorld.ARENA_HALF)
        val arenaTop = sy(-PlaygroundWorld.ARENA_HALF)
        val borderWallH = WALL_HEIGHT_U * 1.15f * u

        // Outer North extruded diorama wall (behind the arena floor)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF343E75), Color(0xFF1E2548)),
                startY = arenaTop - borderWallH,
                endY = arenaTop,
            ),
            topLeft = Offset(arenaLeft - 14f, arenaTop - borderWallH),
            size = Size(arenaW + 28f, borderWallH),
        )
        drawRect(
            color = Color(0xFFFFB830),
            topLeft = Offset(arenaLeft - 14f, arenaTop - borderWallH - 8f),
            size = Size(arenaW + 28f, 10f),
        )
        // North wall panel stripes for depth
        var nx = -PlaygroundWorld.ARENA_HALF + 4f
        while (nx < PlaygroundWorld.ARENA_HALF) {
            drawLine(
                color = Color(0xFF141833),
                start = Offset(sx(nx), arenaTop - borderWallH + 2f),
                end = Offset(sx(nx), arenaTop),
                strokeWidth = 3f,
            )
            nx += 4f
        }

        // Courtyard 2.5D tilted base floor
        drawRect(
            color = Color(0xFF161B38),
            topLeft = Offset(arenaLeft, arenaTop),
            size = Size(arenaW, arenaH),
        )

        // Subtle checkered deck grid inside visible camera frustum
        val tileStep = 4f
        val startTX = ((engine.camX - halfW / u) / tileStep).toInt() * tileStep - tileStep
        val endTX = ((engine.camX + halfW / u) / tileStep).toInt() * tileStep + tileStep
        val startTZ = ((engine.camZ - halfH / uz) / tileStep).toInt() * tileStep - tileStep
        val endTZ = ((engine.camZ + halfH / uz) / tileStep).toInt() * tileStep + tileStep
        var tx = startTX.coerceAtLeast(-PlaygroundWorld.ARENA_HALF)
        while (tx < endTX.coerceAtMost(PlaygroundWorld.ARENA_HALF)) {
            var tz = startTZ.coerceAtLeast(-PlaygroundWorld.ARENA_HALF)
            while (tz < endTZ.coerceAtMost(PlaygroundWorld.ARENA_HALF)) {
                val even = (((tx / tileStep).toInt() + (tz / tileStep).toInt()) and 1) == 0
                if (even) {
                    drawRect(
                        color = Color(0xFF1F264D),
                        topLeft = Offset(sx(tx), sy(tz)),
                        size = Size(tileStep * u, tileStep * uz),
                    )
                }
                tz += tileStep
            }
            tx += tileStep
        }

        // Cardinal energy walkways leading from Center Hub to the 4 outer teleporters
        val roadGlow = Color(0xFF2CE8F5).copy(alpha = 0.08f)
        val roadLine = Color(0xFF2CE8F5).copy(alpha = 0.24f)
        drawRect(roadGlow, Offset(sx(-2.6f), sy(-76f)), Size(5.2f * u, 152f * uz))
        drawRect(roadGlow, Offset(sx(-76f), sy(-2.6f)), Size(152f * u, 5.2f * uz))
        drawLine(roadLine, Offset(sx(0f), sy(-76f)), Offset(sx(0f), sy(76f)), strokeWidth = 2.4f)
        drawLine(roadLine, Offset(sx(-76f), sy(0f)), Offset(sx(76f), sy(0f)), strokeWidth = 2.4f)

        // All 8 Biome Pads (radial gradient floor slabs + double beveled neon trims)
        for (b in PlaygroundWorld.biomePads) {
            val bl = sx(b.x - b.w / 2f)
            val bt = sy(b.z - b.d / 2f)
            val bw = b.w * u
            val bd = b.d * uz
            val bcx = sx(b.x)
            val bcy = sy(b.z)
            val borderCol = Color(b.borderHex)
            val floorCol = Color(b.floorHex)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        borderCol.copy(alpha = 0.22f),
                        floorCol,
                        Color(
                            red = floorCol.red * 0.72f,
                            green = floorCol.green * 0.72f,
                            blue = floorCol.blue * 0.72f,
                            alpha = 1f,
                        ),
                    ),
                    center = Offset(bcx, bcy),
                    radius = (bw.coerceAtLeast(bd) * 0.62f).coerceAtLeast(10f),
                ),
                topLeft = Offset(bl, bt),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(u * 0.9f, uz * 0.9f),
            )
            drawRoundRect(
                color = borderCol.copy(alpha = 0.20f),
                topLeft = Offset(bl + 8f, bt + 8f),
                size = Size((bw - 16f).coerceAtLeast(1f), (bd - 16f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(u * 0.7f, uz * 0.7f),
                style = Stroke(width = 2f),
            )
            drawRoundRect(
                color = borderCol.copy(alpha = 0.82f),
                topLeft = Offset(bl, bt),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(u * 0.9f, uz * 0.9f),
                style = Stroke(width = 4.2f),
            )
            drawBiomeLandmarks25D(b, bcx, bcy, u, uz, engine.worldTime)
        }

        // Center Courtyard Nexus Hub (rotating foreshortened 2.5D glyph rings)
        val hubX = sx(0f)
        val hubY = sy(0f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2CE8F5).copy(alpha = 0.22f), Color.Transparent),
                center = Offset(hubX, hubY),
                radius = 11f * u,
            ),
            topLeft = Offset(hubX - 10.6f * u, hubY - 10.6f * uz),
            size = Size(21.2f * u, 21.2f * uz),
        )
        drawOval(Color(0xFF2CE8F5).copy(alpha = 0.42f), Offset(hubX - 9.6f * u, hubY - 9.6f * uz), Size(19.2f * u, 19.2f * uz), style = Stroke(3.6f))
        withTransform({
            scale(1f, Z_SCALE, Offset(hubX, hubY))
            rotate(engine.worldTime * 22f, Offset(hubX, hubY))
        }) {
            for (k in 0 until 4) {
                drawArc(
                    color = Color(0xFFFFB830).copy(alpha = 0.72f),
                    startAngle = k * 90f + 12f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = Offset(hubX - 6.8f * u, hubY - 6.8f * u),
                    size = Size(13.6f * u, 13.6f * u),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round),
                )
            }
        }
        drawOval(Color(0xFFFFB830).copy(alpha = 0.52f), Offset(hubX - 3.8f * u, hubY - 3.8f * uz), Size(7.6f * u, 7.6f * uz), style = Stroke(2.8f))

        // Side & South outer barrier borders
        drawRect(Color(0xFF28305C), Offset(arenaLeft - 14f, arenaTop), Size(14f, arenaH + 14f))
        drawRect(Color(0xFF28305C), Offset(arenaLeft + arenaW, arenaTop), Size(14f, arenaH + 14f))
        drawRect(Color(0xFF1F254A), Offset(arenaLeft - 14f, arenaTop + arenaH), Size(arenaW + 28f, 18f))
        drawRect(Color(0xFFFFB830), Offset(arenaLeft - 14f, arenaTop + arenaH - 2f), Size(arenaW + 28f, 5f))

        // 8 Jump Pads (2.5D glowing bounce discs)
        for (jp in PlaygroundWorld.jumpPads) {
            val px = sx(jp.x)
            val py = sy(jp.z)
            val pulse = 0.9f + sin(engine.worldTime * 5f + jp.x) * 0.1f
            // Extruded base rim
            drawOval(Color(0xFF0A4F63), Offset(px - 1.48f * u, py - 1.48f * uz + 5f), Size(2.96f * u, 2.96f * uz))
            // Glowing top pad
            drawOval(Color(0xFF0E7490), Offset(px - 1.45f * u, py - 1.45f * uz), Size(2.9f * u, 2.9f * uz))
            drawOval(Color(0xFF22D3EE), Offset(px - 1.15f * u * pulse, py - 1.15f * uz * pulse), Size(2.3f * u * pulse, 2.3f * uz * pulse), style = Stroke(4f))
            val chev = Path().apply {
                moveTo(px - u * 0.45f, py + uz * 0.22f)
                lineTo(px, py - uz * 0.38f)
                lineTo(px + u * 0.45f, py + uz * 0.22f)
            }
            drawPath(chev, Color(0xFFE0F2FE), style = Stroke(3.8f, cap = StrokeCap.Round))
        }

        // Linked Teleporters (foreshortened swirling vortex pads + vertical light beam)
        for (tp in PlaygroundWorld.teleporters) {
            val px = sx(tp.fromX)
            val py = sy(tp.fromZ)
            val c = Color(tp.colorHex)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, c.copy(alpha = 0.22f)),
                    startY = py - u * 4.2f,
                    endY = py,
                ),
                topLeft = Offset(px - u * 1.1f, py - u * 4.2f),
                size = Size(u * 2.2f, u * 4.2f),
            )
            drawOval(c.copy(alpha = 0.26f), Offset(px - 1.75f * u, py - 1.75f * uz), Size(3.5f * u, 3.5f * uz))
            withTransform({
                scale(1f, Z_SCALE, Offset(px, py))
                rotate(engine.worldTime * 165f, Offset(px, py))
            }) {
                drawArc(
                    color = c,
                    startAngle = 0f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(px - 1.35f * u, py - 1.35f * u),
                    size = Size(2.7f * u, 2.7f * u),
                    style = Stroke(7f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.85f),
                    startAngle = 180f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(px - 1.35f * u, py - 1.35f * u),
                    size = Size(2.7f * u, 2.7f * u),
                    style = Stroke(6f, cap = StrokeCap.Round),
                )
            }
        }

        // Campfire & Shrine ground aura rings + light pools
        for (cf in PlaygroundWorld.campfires) {
            val px = sx(cf.x)
            val py = sy(cf.z)
            val pulse = 0.94f + sin(engine.worldTime * 6f) * 0.06f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFB830).copy(alpha = 0.24f), Color(0xFF4ADE80).copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(px, py),
                    radius = cf.r * u * 1.15f,
                ),
                topLeft = Offset(px - cf.r * u * pulse, py - cf.r * uz * pulse),
                size = Size(cf.r * 2f * u * pulse, cf.r * 2f * uz * pulse),
            )
            drawOval(Color(0xFF4ADE80).copy(alpha = 0.62f), Offset(px - cf.r * u, py - cf.r * uz), Size(cf.r * 2f * u, cf.r * 2f * uz), style = Stroke(3.2f))
        }
        engine.shrine?.let { sh ->
            val px = sx(sh.x)
            val py = sy(sh.z)
            val ringColor = if (sh.done) Color(0xFF4ADE80) else Color(0xFF38BDF8)
            if (!sh.done) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ringColor.copy(alpha = 0.22f)),
                        startY = py - u * 5.2f,
                        endY = py,
                    ),
                    topLeft = Offset(px - u * 0.9f, py - u * 5.2f),
                    size = Size(u * 1.8f, u * 5.2f),
                )
            }
            drawOval(ringColor.copy(alpha = 0.18f), Offset(px - sh.r * u, py - sh.r * uz), Size(sh.r * 2f * u, sh.r * 2f * uz))
            drawOval(ringColor.copy(alpha = 0.65f), Offset(px - sh.r * u, py - sh.r * uz), Size(sh.r * 2f * u, sh.r * 2f * uz), style = Stroke(3.5f))
            if (!sh.done && sh.progress > 0f) {
                withTransform({ scale(1f, Z_SCALE, Offset(px, py)) }) {
                    drawArc(
                        color = Color(0xFFFDE047),
                        startAngle = -90f,
                        sweepAngle = sh.progress * 360f,
                        useCenter = false,
                        topLeft = Offset(px - sh.r * u, py - sh.r * u),
                        size = Size(sh.r * 2f * u, sh.r * 2f * u),
                        style = Stroke(9f, cap = StrokeCap.Round),
                    )
                }
            }
        }

        // Ground Shock Rings (foreshortened)
        for (rg in engine.rings) {
            val ratio = (1f - rg.life / rg.maxLife).coerceIn(0f, 1f)
            val rx = rg.maxR * u * (0.25f + ratio * 0.75f)
            val ry = rx * Z_SCALE
            drawOval(
                color = Color(rg.colorHex).copy(alpha = (1f - ratio) * 0.85f),
                topLeft = Offset(sx(rg.x) - rx, sy(rg.z) - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = (1f - ratio) * 9f + 2f),
            )
        }

        // Telegraphed Boss Danger Zones (foreshortened warning ring + filling inner circle)
        for (dz in engine.dangerZones) {
            val prog = (1f - (dz.life / dz.maxLife).coerceAtLeast(0f)).coerceIn(0f, 1f)
            val rx = dz.radius * u
            val ry = dz.radius * uz
            val cx = sx(dz.x)
            val cy = sy(dz.z)
            val zCol = Color(dz.colorHex)
            drawOval(
                color = zCol.copy(alpha = 0.14f + prog * 0.18f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
            )
            drawOval(
                color = zCol.copy(alpha = 0.24f + prog * 0.26f),
                topLeft = Offset(cx - rx * prog, cy - ry * prog),
                size = Size(rx * 2f * prog, ry * 2f * prog),
            )
            drawOval(
                color = Color(0xFFFF4D6D).copy(alpha = 0.88f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 3.5f),
            )
        }

        // Wall floor shadows cast to bottom-right before upright geometry
        for (w in PlaygroundWorld.roomWalls) {
            val wl = sx(w.x - w.w / 2f)
            val wt = sy(w.z - w.d / 2f)
            drawRect(
                color = Color.Black.copy(alpha = 0.34f),
                topLeft = Offset(wl + 10f, wt + 12f),
                size = Size(w.w * u, w.d * uz),
            )
        }

        // Weapon nexus tethers drawn just behind hero/weapon depth
        val hx = sx(engine.playerX)
        val hy = sy(engine.playerZ)
        val heroDrawY = hy - engine.jumpY * u * 0.72f
        val weaponCount = engine.weapons.size.coerceAtLeast(1)
        val weaponPositions = engine.weapons.mapIndexed { i, w ->
            val orbAngle = (i.toFloat() / weaponCount) * (PI * 2.0).toFloat() + engine.worldTime * 0.55f
            val ox = cos(orbAngle) * 1.48f
            val oz = sin(orbAngle) * 1.48f
            val wx = sx(engine.playerX + ox)
            val wy = heroDrawY + oz * uz - u * 0.16f
            Triple(w, wx to wy, engine.playerZ + oz)
        }
        weaponPositions.forEach { (w, pos, _) ->
            drawWeaponTether(hx, heroDrawY - u * 0.2f, pos.first, pos.second, w.type.accentHex)
        }

        // ---- Unified 2.5D Painter's Algorithm Depth Sort ----
        val renderQueue = ArrayList<RenderItem>(
            PlaygroundWorld.roomWalls.size + engine.crates.size + engine.enemies.size +
                engine.gems.size + engine.pickups.size + engine.projectiles.size + 12
        )
        PlaygroundWorld.roomWalls.forEach { renderQueue.add(RenderItem.Wall(it)) }
        engine.crates.forEach { renderQueue.add(RenderItem.CrateItem(it)) }
        PlaygroundWorld.campfires.forEach { renderQueue.add(RenderItem.CampfireItem(it)) }
        engine.shrine?.let { renderQueue.add(RenderItem.ShrineItem(it)) }
        engine.gems.forEach { renderQueue.add(RenderItem.GemItem(it)) }
        engine.pickups.forEach { renderQueue.add(RenderItem.PickupItem(it)) }
        engine.enemies.forEach { if (!it.dead) renderQueue.add(RenderItem.EnemyItem(it)) }
        renderQueue.add(RenderItem.HeroItem(engine.playerZ))
        weaponPositions.forEach { (w, pos, wz) ->
            renderQueue.add(RenderItem.WeaponItem(w, pos.first, pos.second, wz))
        }
        engine.projectiles.forEach { renderQueue.add(RenderItem.ProjectileItem(it)) }

        renderQueue.sortBy { it.sortZ }

        for (item in renderQueue) {
            when (item) {
                is RenderItem.Wall -> drawExtrudedWall25D(item.wall, sx(item.wall.x - item.wall.w / 2f), sy(item.wall.z - item.wall.d / 2f), u, uz)
                is RenderItem.CrateItem -> drawExtrudedCrate25D(item.crate, sx(item.crate.x), sy(item.crate.z), u, uz)
                is RenderItem.CampfireItem -> drawCampfire25D(sx(item.cf.x), sy(item.cf.z), u, engine.worldTime)
                is RenderItem.ShrineItem -> drawShrine25D(item.shrine, sx(item.shrine.x), sy(item.shrine.z), u, engine.worldTime)
                is RenderItem.GemItem -> drawGem25D(item.gem, sx(item.gem.x), sy(item.gem.z), engine.worldTime)
                is RenderItem.PickupItem -> drawPickup25D(item.pk, sx(item.pk.x), sy(item.pk.z), u, engine.worldTime)
                is RenderItem.EnemyItem -> drawEnemyEntity(item.enemy, sx(item.enemy.x), sy(item.enemy.z), u, engine.worldTime)
                is RenderItem.HeroItem -> drawHero(engine, hx, hy, u)
                is RenderItem.WeaponItem -> drawWeaponIconWorld(item.w, item.wx, item.wy, u, engine.worldTime)
                is RenderItem.ProjectileItem -> drawProjectile25D(item.p, sx(item.p.x), sy(item.p.z), u)
            }
        }

        // Jagged Lightning Bolts (drawn crisp above entities)
        for (b in engine.bolts) {
            val alpha = (b.life / b.maxLife).coerceIn(0f, 1f)
            val x1 = sx(b.x1)
            val y1 = sy(b.z1) - u * 0.45f
            val x2 = sx(b.x2)
            val y2 = sy(b.z2) - u * 0.45f
            val mx1 = x1 + (x2 - x1) * 0.33f + sin(engine.worldTime * 80f + b.x1) * 14f
            val my1 = y1 + (y2 - y1) * 0.33f + cos(engine.worldTime * 80f + b.z1) * 14f
            val mx2 = x1 + (x2 - x1) * 0.66f - sin(engine.worldTime * 70f + b.x2) * 14f
            val my2 = y1 + (y2 - y1) * 0.66f - cos(engine.worldTime * 70f + b.z2) * 14f
            val bp = Path().apply {
                moveTo(x1, y1)
                lineTo(mx1, my1)
                lineTo(mx2, my2)
                lineTo(x2, y2)
            }
            drawPath(bp, Color(b.colorHex).copy(alpha = alpha), style = Stroke(width = 5f, cap = StrokeCap.Round))
            drawPath(bp, Color.White.copy(alpha = alpha), style = Stroke(width = 2f, cap = StrokeCap.Round))
        }

        // Elevated 2.5D Particles
        for (pt in engine.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = Color(pt.colorHex).copy(alpha = alpha),
                radius = 4.6f * alpha + 1.4f,
                center = Offset(sx(pt.x), sy(pt.z) - pt.y * u * 0.7f),
            )
        }

        // Ambient drifting atmosphere motes + subtle vignette
        for (m in 0 until 14) {
            val mx = ((m * 137f + engine.worldTime * (14f + (m % 3) * 8f) - engine.camX * u * 0.15f) % size.width + size.width) % size.width
            val my = ((m * 211f - engine.worldTime * (10f + (m % 4) * 5f) - engine.camZ * uz * 0.15f) % size.height + size.height) % size.height
            val a = 0.14f + 0.16f * (0.5f + 0.5f * sin(engine.worldTime * 2.5f + m))
            drawCircle(
                color = if (m % 2 == 0) Color(0xFF38BDF8).copy(alpha = a) else Color(0xFFFDE047).copy(alpha = a),
                radius = if (m % 3 == 0) 3.0f else 2.0f,
                center = Offset(mx, my),
            )
        }

        // Subtle 2.5D horizon atmospheric haze + bottom grounding vignette
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A0F28).copy(alpha = 0.34f),
                    0.20f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to Color(0xFF060814).copy(alpha = 0.38f),
                ),
            ),
        )

        // Elite Champion Nameplates
        for (e in engine.enemies) {
            if (e.dead || !e.isElite || e.isBoss) continue
            val trait = e.eliteTrait ?: continue
            val ex = sx(e.x)
            val r = e.def.radius * u * 1.24f
            val ey = sy(e.z) - r * 1.65f - 28f
            val label = "★ ${trait.title}"
            textPaint.textSize = (u * 0.44f).coerceIn(11f, 15f)
            textPaint.color = android.graphics.Color.argb(230, 10, 13, 28)
            drawContext.canvas.nativeCanvas.drawText(label, ex + 1.5f, ey + 1.5f, textPaint)
            val c = Color(trait.colorHex)
            textPaint.color = android.graphics.Color.argb(
                255,
                (c.red * 255).toInt(),
                (c.green * 255).toInt(),
                (c.blue * 255).toInt(),
            )
            drawContext.canvas.nativeCanvas.drawText(label, ex, ey, textPaint)
        }

        // Floating Damage & Ability Callouts
        for (ft in engine.texts) {
            val alpha = ((ft.life / ft.maxLife) * 255).toInt().coerceIn(0, 255)
            textPaint.textSize = ft.sizePx
            val txPos = sx(ft.x)
            val tyPos = sy(ft.z) - ft.y * u * 0.75f
            textPaint.color = android.graphics.Color.argb(alpha, 10, 13, 28)
            drawContext.canvas.nativeCanvas.drawText(ft.text, txPos + 2f, tyPos + 2f, textPaint)
            val c = Color(ft.colorHex)
            textPaint.color = android.graphics.Color.argb(
                alpha,
                (c.red * 255).toInt(),
                (c.green * 255).toInt(),
                (c.blue * 255).toInt(),
            )
            drawContext.canvas.nativeCanvas.drawText(ft.text, txPos, tyPos, textPaint)
        }
    }
}

private fun DrawScope.drawExtrudedWall25D(
    w: RoomWall,
    left: Float,
    top: Float,
    u: Float,
    uz: Float,
) {
    val ww = w.w * u
    val wd = w.d * uz
    val wallH = WALL_HEIGHT_U * u

    // Front extruded vertical facade (shaded navy-slate)
    drawRect(
        color = Color(0xFF232A52),
        topLeft = Offset(left, top + wd - wallH),
        size = Size(ww, wallH),
    )
    // Brick/panel seam accents along front wall
    val segW = u * 2.4f
    var px = left + segW
    while (px < left + ww - 4f) {
        drawLine(
            color = Color(0xFF171C3A),
            start = Offset(px, top + wd - wallH),
            end = Offset(px, top + wd),
            strokeWidth = 2f,
        )
        px += segW
    }
    // Lower base trim
    drawRect(
        color = Color(0xFF151933),
        topLeft = Offset(left, top + wd - 6f),
        size = Size(ww, 6f),
    )
    // Sunlit top roof cap
    drawRect(
        color = Color(0xFF42508F),
        topLeft = Offset(left, top - wallH),
        size = Size(ww, wd),
    )
    // Crisp dark cel-outline + glowing amber energy bevel
    drawRect(
        color = Color(0xFF0C0F21),
        topLeft = Offset(left, top - wallH),
        size = Size(ww, wd + wallH),
        style = Stroke(width = 2.4f),
    )
    drawRect(
        color = Color(0xFFFFB830).copy(alpha = 0.65f),
        topLeft = Offset(left + 1.5f, top - wallH + 1.5f),
        size = Size(ww - 3f, wd - 3f),
        style = Stroke(width = 2f),
    )
}

private fun DrawScope.drawExtrudedCrate25D(
    c: Crate,
    cx: Float,
    cy: Float,
    u: Float,
    uz: Float,
) {
    val szW = if (c.isChest) u * 1.18f else u * 0.96f
    val szD = if (c.isChest) uz * 1.05f else uz * 0.88f
    val h = if (c.isChest) CRATE_HEIGHT_U * 1.05f * u else CRATE_HEIGHT_U * u

    val topColor = when {
        c.hitFlash > 0f -> Color.White
        c.isChest -> Color(0xFFFFC947)
        else -> Color(0xFFB87039)
    }
    val frontColor = when {
        c.hitFlash > 0f -> Color(0xFFE2E8F0)
        c.isChest -> Color(0xFFD98A16)
        else -> Color(0xFF834820)
    }

    // Ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.34f),
        topLeft = Offset(cx - szW * 0.56f + 4f, cy - szD * 0.3f + 4f),
        size = Size(szW * 1.12f, szD * 0.85f),
    )
    // Front extruded face
    drawRect(frontColor, Offset(cx - szW / 2f, cy - h), Size(szW, h))
    // Top roof lid
    drawRect(topColor, Offset(cx - szW / 2f, cy - h - szD * 0.72f), Size(szW, szD * 0.72f))
    // Ink outlines
    drawRect(Color(0xFF0C0F21), Offset(cx - szW / 2f, cy - h - szD * 0.72f), Size(szW, h + szD * 0.72f), style = Stroke(2.4f))
    drawLine(Color(0xFF0C0F21), Offset(cx - szW / 2f, cy - h), Offset(cx + szW / 2f, cy - h), 2f)

    if (c.isChest) {
        drawRect(Color(0xFF92400E), Offset(cx - szW / 2f + 2f, cy - h * 0.58f), Size(szW - 4f, 6f))
        drawCircle(Color(0xFFFDE047), radius = 5.5f, center = Offset(cx, cy - h * 0.52f))
    } else {
        drawLine(Color(0xFF5C3216), Offset(cx - szW * 0.38f, cy - h * 0.86f), Offset(cx + szW * 0.38f, cy - h * 0.14f), 3f)
        drawLine(Color(0xFF5C3216), Offset(cx + szW * 0.38f, cy - h * 0.86f), Offset(cx - szW * 0.38f, cy - h * 0.14f), 3f)
    }
}

private fun DrawScope.drawCampfire25D(cx: Float, cy: Float, u: Float, worldTime: Float) {
    val pulse = 0.92f + sin(worldTime * 8f) * 0.08f
    // Stone ring base
    drawOval(Color(0xFF475569), Offset(cx - u * 0.72f, cy - u * 0.34f), Size(u * 1.44f, u * 0.68f))
    drawLine(Color(0xFF78350F), Offset(cx - u * 0.48f, cy - u * 0.12f), Offset(cx + u * 0.48f, cy + u * 0.12f), 8f, StrokeCap.Round)
    drawLine(Color(0xFF78350F), Offset(cx + u * 0.48f, cy - u * 0.12f), Offset(cx - u * 0.48f, cy + u * 0.12f), 8f, StrokeCap.Round)
    // Tall flickering flame rising vertically
    val outer = Path().apply {
        moveTo(cx - u * 0.34f, cy - u * 0.06f)
        quadraticTo(cx - u * 0.4f, cy - u * 0.65f * pulse, cx, cy - u * 1.15f * pulse)
        quadraticTo(cx + u * 0.4f, cy - u * 0.65f * pulse, cx + u * 0.34f, cy - u * 0.06f)
        close()
    }
    drawPath(outer, Color(0xFFFF6B35))
    drawCircle(Color(0xFFFDE047), radius = u * 0.22f * pulse, center = Offset(cx, cy - u * 0.36f))
}

private fun DrawScope.drawShrine25D(sh: Shrine, cx: Float, cy: Float, u: Float, worldTime: Float) {
    val bob = sin(worldTime * 4f) * u * 0.14f
    val crystal = if (sh.done) Color(0xFF4ADE80) else Color(0xFF38BDF8)
    // Pedestal shadow
    drawOval(Color.Black.copy(alpha = 0.34f), Offset(cx - u * 0.72f, cy - u * 0.18f), Size(u * 1.44f, u * 0.52f))
    // Extruded stone pedestal
    drawRect(Color(0xFF334155), Offset(cx - u * 0.55f, cy - u * 0.9f), Size(u * 1.1f, u * 0.9f))
    drawRect(Color(0xFF64748B), Offset(cx - u * 0.62f, cy - u * 1.12f), Size(u * 1.24f, u * 0.28f))
    drawRect(Color(0xFF0C0F21), Offset(cx - u * 0.55f, cy - u * 0.9f), Size(u * 1.1f, u * 0.9f), style = Stroke(2.4f))
    // Floating tall crystal spire
    val orb = Path().apply {
        moveTo(cx, cy - u * 2.45f + bob)
        lineTo(cx + u * 0.42f, cy - u * 1.82f + bob)
        lineTo(cx, cy - u * 1.22f + bob)
        lineTo(cx - u * 0.42f, cy - u * 1.82f + bob)
        close()
    }
    drawPath(orb, crystal)
    drawPath(orb, Color.White, style = Stroke(2.2f))
}

private fun DrawScope.drawGem25D(g: Gem, px: Float, py: Float, worldTime: Float) {
    val bob = sin(worldTime * 5f + g.bobPhase) * 4f
    // Ground shadow
    drawOval(Color.Black.copy(alpha = 0.26f), Offset(px - 6f, py + 2f), Size(12f, 5f))
    val gy = py - 8f + bob
    if (g.kind == GemKind.XP) {
        val p = Path().apply {
            moveTo(px, gy - 9f)
            lineTo(px + 6.5f, gy)
            lineTo(px, gy + 9f)
            lineTo(px - 6.5f, gy)
            close()
        }
        drawPath(p, Color(0xFF5EF28E))
        drawPath(p, Color(0xFF0C0F21), style = Stroke(1.6f))
    } else {
        drawCircle(Color(0xFFFFB830), radius = 7.4f, center = Offset(px, gy))
        drawCircle(Color(0xFFFDE047), radius = 3.5f, center = Offset(px - 1.5f, gy - 1.5f))
        drawCircle(Color(0xFF0C0F21), radius = 7.4f, center = Offset(px, gy), style = Stroke(1.6f))
    }
}

private fun DrawScope.drawPickup25D(pk: WorldPickup, px: Float, py: Float, u: Float, worldTime: Float) {
    val bob = sin(worldTime * 4f + pk.bobPhase) * 5f
    drawOval(Color.Black.copy(alpha = 0.28f), Offset(px - 10f, py + 2f), Size(20f, 8f))
    val gy = py - 12f + bob
    when (pk.kind) {
        PickupKind.HEAL -> {
            drawCircle(Color(0xFF4ADE80).copy(alpha = 0.26f), radius = u * 0.56f, center = Offset(px, gy))
            drawRoundRect(Color(0xFF4ADE80), Offset(px - 10f, gy - 4f), Size(20f, 8f), CornerRadius(3f))
            drawRoundRect(Color(0xFF4ADE80), Offset(px - 4f, gy - 10f), Size(8f, 20f), CornerRadius(3f))
        }
        PickupKind.MAGNET -> {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.28f), radius = u * 0.56f, center = Offset(px, gy))
            drawArc(
                Color(0xFF38BDF8),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(px - 9f, gy - 9f),
                size = Size(18f, 18f),
                style = Stroke(5f, cap = StrokeCap.Round),
            )
        }
        PickupKind.FRENZY -> {
            drawCircle(Color(0xFFF59E0B).copy(alpha = 0.30f), radius = u * 0.60f, center = Offset(px, gy))
            val bolt = Path().apply {
                moveTo(px + 2f, gy - 11f)
                lineTo(px - 7f, gy + 1f)
                lineTo(px - 1f, gy + 1f)
                lineTo(px - 3f, gy + 11f)
                lineTo(px + 7f, gy - 1f)
                lineTo(px + 1f, gy - 1f)
                close()
            }
            drawPath(bolt, Color(0xFFFDE047))
            drawPath(bolt, Color(0xFF0C0F21), style = Stroke(1.8f))
        }
        PickupKind.FREEZE -> {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.32f), radius = u * 0.60f, center = Offset(px, gy))
            val crystal = Path().apply {
                moveTo(px, gy - 11f)
                lineTo(px + 9f, gy)
                lineTo(px, gy + 11f)
                lineTo(px - 9f, gy)
                close()
            }
            drawPath(crystal, Color(0xFF7DD3FC))
            drawPath(crystal, Color.White, style = Stroke(2f))
        }
        PickupKind.GIANT -> {
            drawCircle(Color(0xFFC084FC).copy(alpha = 0.32f), radius = u * 0.62f, center = Offset(px, gy))
            drawCircle(Color(0xFFC084FC), radius = 9.5f, center = Offset(px, gy))
            drawCircle(Color(0xFFFDE047), radius = 4.8f, center = Offset(px, gy))
            drawCircle(Color(0xFF0C0F21), radius = 9.5f, center = Offset(px, gy), style = Stroke(2f))
        }
        PickupKind.RELIC -> {
            val haloR = u * 0.92f
            drawCircle(Color(0xFFFBBF24).copy(alpha = 0.24f), radius = haloR, center = Offset(px, gy))
            drawCircle(Color(0xFFFDE047).copy(alpha = 0.45f), radius = haloR * 0.68f, center = Offset(px, gy))
            drawCircle(
                Color(0xFFFDE047).copy(alpha = 0.85f),
                radius = haloR * 0.82f,
                center = Offset(px, gy),
                style = Stroke(2f),
            )
            // Radiant diamond-star relic core
            val outer = Path().apply {
                moveTo(px, gy - 14f)
                lineTo(px + 10.5f, gy)
                lineTo(px, gy + 14f)
                lineTo(px - 10.5f, gy)
                close()
            }
            drawPath(outer, Color(0xFFF59E0B))
            drawPath(outer, Color(0xFF0C0F21), style = Stroke(2.2f))
            val inner = Path().apply {
                moveTo(px, gy - 8.5f)
                lineTo(px + 6f, gy)
                lineTo(px, gy + 8.5f)
                lineTo(px - 6f, gy)
                close()
            }
            drawPath(inner, Color(0xFFFEF08A))
            drawCircle(Color.White, radius = 2.8f, center = Offset(px - 1.5f, gy - 2.5f))
        }
    }
}

private fun DrawScope.drawProjectile25D(p: Projectile, px: Float, py: Float, u: Float) {
    // Ground shadow
    drawOval(Color.Black.copy(alpha = 0.22f), Offset(px - 5f, py + 2f), Size(10f, 4f))
    val gy = py - u * 0.42f
    val c = Color(p.colorHex)
    val sp = hypot(p.vx, p.vz).coerceAtLeast(0.01f)
    val tx = px - (p.vx / sp) * 22f
    val ty = gy - (p.vz / sp) * 22f * Z_SCALE

    when {
        p.isBoomerang -> {
            drawCircle(c.copy(alpha = 0.20f), radius = 15f, center = Offset(px, gy))
            withTransform({ rotate(p.spin * 180f / PI.toFloat(), Offset(px, gy)) }) {
                val bPath = Path().apply {
                    moveTo(px - 12f, gy + 6f)
                    quadraticTo(px, gy - 14f, px + 13f, gy + 6f)
                    quadraticTo(px, gy - 3f, px - 12f, gy + 6f)
                    close()
                }
                drawPath(bPath, c)
                drawPath(bPath, Color(0xFF0C0F21), style = Stroke(2f))
            }
        }
        p.isFireball -> {
            drawLine(c.copy(alpha = 0.45f), Offset(tx, ty), Offset(px, gy), strokeWidth = 10f, cap = StrokeCap.Round)
            drawCircle(c.copy(alpha = 0.42f), radius = 16f, center = Offset(px, gy))
            drawCircle(c, radius = 10.5f, center = Offset(px, gy))
            drawCircle(Color(0xFFFDE047), radius = 5.5f, center = Offset(px, gy))
        }
        p.isEnemy -> {
            drawLine(Color(0xFFFF4D6D).copy(alpha = 0.45f), Offset(tx, ty), Offset(px, gy), strokeWidth = 6f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.30f), radius = 12f, center = Offset(px, gy))
            drawCircle(Color(0xFFFF4D6D), radius = 8f, center = Offset(px, gy))
            drawCircle(Color.White, radius = 3.2f, center = Offset(px, gy))
        }
        else -> {
            drawLine(c.copy(alpha = 0.42f), Offset(tx, ty), Offset(px, gy), strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawCircle(c.copy(alpha = 0.25f), radius = 11f, center = Offset(px, gy))
            drawCircle(c, radius = 6.5f, center = Offset(px, gy))
            drawCircle(Color.White, radius = 2.8f, center = Offset(px, gy))
        }
    }
}

private fun DrawScope.drawBiomeLandmarks25D(
    b: BiomePad,
    cx: Float,
    cy: Float,
    u: Float,
    uz: Float,
    worldTime: Float,
) {
    val border = Color(b.borderHex)
    when (b.name) {
        "Lava Foundry" -> {
            val pulse = 0.94f + sin(worldTime * 3.5f) * 0.06f
            drawOval(Color(0xFFFF6B35).copy(alpha = 0.48f), Offset(cx - 9f * u, cy - 6.5f * uz), Size(18f * u * pulse, 13f * uz * pulse))
            drawOval(Color(0xFFFDE047).copy(alpha = 0.38f), Offset(cx - 4.8f * u, cy - 3.2f * uz), Size(9.6f * u, 6.4f * uz))
            // Magma fissure spokes
            for (k in 0 until 6) {
                val a = k * (PI.toFloat() / 3f) + 0.3f
                drawLine(
                    Color(0xFFFF6B35).copy(alpha = 0.42f),
                    Offset(cx + cos(a) * 5f * u, cy + sin(a) * 5f * uz),
                    Offset(cx + cos(a) * 18f * u, cy + sin(a) * 18f * uz),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round,
                )
            }
        }
        "Frost Garden" -> {
            drawOval(Color(0xFF38BDF8).copy(alpha = 0.30f), Offset(cx - 9.5f * u, cy - 7f * uz), Size(19f * u, 14f * uz))
            drawOval(Color(0xFFE0F2FE).copy(alpha = 0.32f), Offset(cx - 4.2f * u, cy - 4.2f * uz), Size(8.4f * u, 8.4f * uz))
            // 6-pointed snowflake crystal lines
            for (k in 0 until 6) {
                val a = k * (PI.toFloat() / 3f)
                drawLine(
                    Color(0xFFBAE6FD).copy(alpha = 0.38f),
                    Offset(cx, cy),
                    Offset(cx + cos(a) * 16f * u, cy + sin(a) * 16f * uz),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
        }
        "Neon Arcade" -> {
            drawRect(Color(0xFFC084FC).copy(alpha = 0.32f), Offset(cx - 11f * u, cy - 11f * uz), Size(22f * u, 22f * uz), style = Stroke(3.5f))
            drawRect(Color(0xFF2CE8F5).copy(alpha = 0.32f), Offset(cx - 6f * u, cy - 6f * uz), Size(12f * u, 12f * uz), style = Stroke(3.5f))
            // Neon diagonal circuit grid
            drawLine(Color(0xFFC084FC).copy(alpha = 0.24f), Offset(cx - 18f * u, cy - 18f * uz), Offset(cx + 18f * u, cy + 18f * uz), 2.5f)
            drawLine(Color(0xFF2CE8F5).copy(alpha = 0.24f), Offset(cx + 18f * u, cy - 18f * uz), Offset(cx - 18f * u, cy + 18f * uz), 2.5f)
        }
        "Mossy Ruins" -> {
            drawOval(Color(0xFF2ED573).copy(alpha = 0.20f), Offset(cx - 11f * u, cy - 11f * uz), Size(22f * u, 22f * uz), style = Stroke(4f))
            drawOval(Color(0xFF4ADE80).copy(alpha = 0.16f), Offset(cx - 6f * u, cy - 6f * uz), Size(12f * u, 12f * uz))
            for (k in 0 until 4) {
                val a = k * (PI.toFloat() / 2f) + 0.78f
                drawCircle(Color(0xFF2ED573).copy(alpha = 0.36f), radius = 1.6f * u, center = Offset(cx + cos(a) * 14f * u, cy + sin(a) * 14f * uz))
            }
        }
        "Desert Oasis" -> {
            drawOval(Color(0xFF0EA5E9).copy(alpha = 0.46f), Offset(cx - 8f * u, cy - 5.8f * uz), Size(16f * u, 11.6f * uz))
            drawOval(Color(0xFF7DD3FC).copy(alpha = 0.35f), Offset(cx - 8.6f * u, cy - 6.3f * uz), Size(17.2f * u, 12.6f * uz), style = Stroke(2.5f))
            drawOval(Color(0xFFFAC740).copy(alpha = 0.24f), Offset(cx - 14f * u, cy - 11f * uz), Size(28f * u, 22f * uz), style = Stroke(3f))
        }
        "Crystal Cavern" -> {
            drawOval(Color(0xFFEB59D9).copy(alpha = 0.26f), Offset(cx - 9f * u, cy - 9f * uz), Size(18f * u, 18f * uz))
            for (k in 0 until 4) {
                val a = k * (PI.toFloat() / 2f)
                val sxp = cx + cos(a) * 14f * u
                val syp = cy + sin(a) * 14f * uz
                val gem = Path().apply {
                    moveTo(sxp, syp - 2.2f * u)
                    lineTo(sxp + 1.4f * u, syp)
                    lineTo(sxp, syp + 2.2f * u)
                    lineTo(sxp - 1.4f * u, syp)
                    close()
                }
                drawPath(gem, Color(0xFFF0ABFC).copy(alpha = 0.42f))
            }
        }
        "North Citadel" -> {
            drawOval(Color(0xFFFAD152).copy(alpha = 0.24f), Offset(cx - 11f * u, cy - 11f * uz), Size(22f * u, 22f * uz), style = Stroke(4.5f))
            drawOval(Color(0xFFFAD152).copy(alpha = 0.14f), Offset(cx - 6f * u, cy - 6f * uz), Size(12f * u, 12f * uz))
            drawLine(Color(0xFFFAD152).copy(alpha = 0.26f), Offset(cx - 16f * u, cy), Offset(cx + 16f * u, cy), 3f)
            drawLine(Color(0xFFFAD152).copy(alpha = 0.26f), Offset(cx, cy - 16f * uz), Offset(cx, cy + 16f * uz), 3f)
        }
        else -> {
            drawOval(border.copy(alpha = 0.20f), Offset(cx - 9f * u, cy - 9f * uz), Size(18f * u, 18f * uz), style = Stroke(3.5f))
            drawOval(border.copy(alpha = 0.14f), Offset(cx - 5f * u, cy - 5f * uz), Size(10f * u, 10f * uz))
        }
    }
}

@Composable
fun PlaygroundMinimap(
    engine: GameEngine,
    frameTick: Long,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        @Suppress("UNUSED_EXPRESSION") frameTick
        val mapSize = size.minDimension
        val worldSpan = PlaygroundWorld.ARENA_HALF * 2f
        val s = mapSize / worldSpan

        fun mapX(wx: Float) = (wx + PlaygroundWorld.ARENA_HALF) * s
        fun mapY(wz: Float) = (wz + PlaygroundWorld.ARENA_HALF) * s

        drawRoundRect(
            color = Color(0xFF0A0D1E).copy(alpha = 0.86f),
            topLeft = Offset.Zero,
            size = Size(mapSize, mapSize),
            cornerRadius = CornerRadius(12f),
        )

        for (b in PlaygroundWorld.biomePads) {
            drawRect(
                color = Color(b.floorHex).copy(alpha = 0.92f),
                topLeft = Offset(mapX(b.x - b.w / 2f), mapY(b.z - b.d / 2f)),
                size = Size(b.w * s, b.d * s),
            )
            drawRect(
                color = Color(b.borderHex).copy(alpha = 0.35f),
                topLeft = Offset(mapX(b.x - b.w / 2f), mapY(b.z - b.d / 2f)),
                size = Size(b.w * s, b.d * s),
                style = Stroke(1f),
            )
        }

        for (w in PlaygroundWorld.roomWalls) {
            drawRect(
                color = Color(0xFF94A3B8).copy(alpha = 0.85f),
                topLeft = Offset(mapX(w.x - w.w / 2f), mapY(w.z - w.d / 2f)),
                size = Size((w.w * s).coerceAtLeast(1.5f), (w.d * s).coerceAtLeast(1.5f)),
            )
        }

        for (cf in PlaygroundWorld.campfires) {
            drawCircle(Color(0xFF4ADE80), radius = 2.4f, center = Offset(mapX(cf.x), mapY(cf.z)))
        }
        for (tp in PlaygroundWorld.teleporters) {
            drawCircle(Color(tp.colorHex), radius = 2.4f, center = Offset(mapX(tp.fromX), mapY(tp.fromZ)))
        }
        engine.shrine?.let { sh ->
            if (!sh.done) {
                drawCircle(Color(0xFFFDE047), radius = 3.2f, center = Offset(mapX(sh.x), mapY(sh.z)))
            }
        }
        for (pk in engine.pickups) {
            if (pk.kind == PickupKind.RELIC) {
                val rx = mapX(pk.x)
                val ry = mapY(pk.z)
                drawCircle(Color(0xFFFBBF24).copy(alpha = 0.48f), radius = 4.8f, center = Offset(rx, ry))
                drawCircle(Color(0xFFFEF08A), radius = 2.6f, center = Offset(rx, ry))
            }
        }

        for (e in engine.enemies) {
            if (e.dead) continue
            when {
                e.isBoss -> drawCircle(Color(0xFFFF4D6D), radius = 4.2f, center = Offset(mapX(e.x), mapY(e.z)))
                e.isGoblin -> {
                    drawCircle(Color(0xFFFFD43B), radius = 3.2f, center = Offset(mapX(e.x), mapY(e.z)))
                    drawCircle(Color.White, radius = 1.3f, center = Offset(mapX(e.x), mapY(e.z)))
                }
                e.isElite -> drawCircle(Color(0xFFFFB830), radius = 2.2f, center = Offset(mapX(e.x), mapY(e.z)))
                else -> drawCircle(Color(0xFFEF4444).copy(alpha = 0.72f), radius = 1.3f, center = Offset(mapX(e.x), mapY(e.z)))
            }
        }

        val px = mapX(engine.playerX)
        val py = mapY(engine.playerZ)
        drawCircle(Color(0xFF2CE8F5).copy(alpha = 0.35f), radius = 5.8f, center = Offset(px, py))
        drawCircle(Color(0xFF2CE8F5), radius = 3.2f, center = Offset(px, py))
        drawCircle(Color.White, radius = 1.4f, center = Offset(px, py))

        drawRoundRect(
            color = Color(0xFF2CE8F5).copy(alpha = 0.74f),
            topLeft = Offset.Zero,
            size = Size(mapSize, mapSize),
            cornerRadius = CornerRadius(12f),
            style = Stroke(2f),
        )
    }
}
