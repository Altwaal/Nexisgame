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

        val u = 9.5.dp.toPx().coerceIn(22f, 32f)
        val uz = u * Z_SCALE
        val halfW = size.width / 2f
        val halfH = size.height / 2f

        val shakeX = if (engine.shakeMag > 0f) (sin(engine.worldTime * 90f) * engine.shakeMag * u * 0.45f) else 0f
        val shakeZ = if (engine.shakeMag > 0f) (cos(engine.worldTime * 110f) * engine.shakeMag * uz * 0.45f) else 0f

        val camOffX = halfW - engine.camX * u + shakeX
        val camOffY = halfH - engine.camZ * uz + shakeZ

        fun sx(wx: Float) = camOffX + wx * u
        fun sy(wz: Float) = camOffY + wz * uz

        // Deep cosmic sky / outer diorama void
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF090C1C), Color(0xFF101530), Color(0xFF070916)),
            ),
        )

        val arenaW = PlaygroundWorld.ARENA_HALF * 2f * u
        val arenaH = PlaygroundWorld.ARENA_HALF * 2f * uz
        val arenaLeft = sx(-PlaygroundWorld.ARENA_HALF)
        val arenaTop = sy(-PlaygroundWorld.ARENA_HALF)
        val borderWallH = WALL_HEIGHT_U * 1.15f * u

        // Outer North extruded diorama wall (behind the arena floor)
        drawRect(
            color = Color(0xFF28305C),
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
                color = Color(0xFF1B2142),
                start = Offset(sx(nx), arenaTop - borderWallH + 2f),
                end = Offset(sx(nx), arenaTop),
                strokeWidth = 3f,
            )
            nx += 4f
        }

        // Courtyard 2.5D tilted base floor
        drawRect(
            color = Color(0xFF1A2040),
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
                        color = Color(0xFF222A54),
                        topLeft = Offset(sx(tx), sy(tz)),
                        size = Size(tileStep * u, tileStep * uz),
                    )
                }
                tz += tileStep
            }
            tx += tileStep
        }

        // All 8 Biome Pads (foreshortened floor slabs + beveled trims)
        for (b in PlaygroundWorld.biomePads) {
            val bl = sx(b.x - b.w / 2f)
            val bt = sy(b.z - b.d / 2f)
            val bw = b.w * u
            val bd = b.d * uz
            drawRoundRect(
                color = Color(b.floorHex),
                topLeft = Offset(bl, bt),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(u * 0.7f, uz * 0.7f),
            )
            drawRoundRect(
                color = Color(b.borderHex).copy(alpha = 0.75f),
                topLeft = Offset(bl, bt),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(u * 0.7f, uz * 0.7f),
                style = Stroke(width = 4f),
            )
            drawBiomeLandmarks25D(b, sx(b.x), sy(b.z), u, uz, engine.worldTime)
        }

        // Center Courtyard Nexus Hub (foreshortened 2.5D ellipses)
        val hubX = sx(0f)
        val hubY = sy(0f)
        drawOval(Color(0xFF2CE8F5).copy(alpha = 0.09f), Offset(hubX - 7.2f * u, hubY - 7.2f * uz), Size(14.4f * u, 14.4f * uz))
        drawOval(Color(0xFF2CE8F5).copy(alpha = 0.36f), Offset(hubX - 6.8f * u, hubY - 6.8f * uz), Size(13.6f * u, 13.6f * uz), style = Stroke(3.2f))
        drawOval(Color(0xFFFFB830).copy(alpha = 0.48f), Offset(hubX - 3.2f * u, hubY - 3.2f * uz), Size(6.4f * u, 6.4f * uz), style = Stroke(2.6f))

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

        // 2 Linked Teleporters (foreshortened swirling vortex pads)
        for (tp in PlaygroundWorld.teleporters) {
            val px = sx(tp.fromX)
            val py = sy(tp.fromZ)
            val c = Color(tp.colorHex)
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

        // Campfire & Shrine ground aura rings
        for (cf in PlaygroundWorld.campfires) {
            val px = sx(cf.x)
            val py = sy(cf.z)
            val pulse = 0.94f + sin(engine.worldTime * 6f) * 0.06f
            drawOval(Color(0xFF4ADE80).copy(alpha = 0.14f), Offset(px - cf.r * u * pulse, py - cf.r * uz * pulse), Size(cf.r * 2f * u * pulse, cf.r * 2f * uz * pulse))
            drawOval(Color(0xFF4ADE80).copy(alpha = 0.55f), Offset(px - cf.r * u, py - cf.r * uz), Size(cf.r * 2f * u, cf.r * 2f * uz), style = Stroke(3f))
        }
        engine.shrine?.let { sh ->
            val px = sx(sh.x)
            val py = sy(sh.z)
            val ringColor = if (sh.done) Color(0xFF4ADE80) else Color(0xFF38BDF8)
            drawOval(ringColor.copy(alpha = 0.16f), Offset(px - sh.r * u, py - sh.r * uz), Size(sh.r * 2f * u, sh.r * 2f * uz))
            drawOval(ringColor.copy(alpha = 0.55f), Offset(px - sh.r * u, py - sh.r * uz), Size(sh.r * 2f * u, sh.r * 2f * uz), style = Stroke(3.5f))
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

        // Subtle 2.5D horizon atmospheric haze + bottom grounding vignette
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A0F28).copy(alpha = 0.28f),
                    0.22f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to Color(0xFF060814).copy(alpha = 0.32f),
                ),
            ),
        )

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

        if (engine.screen == GameScreen.PLAYING) {
            drawPlaygroundMinimap(engine)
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
    if (pk.kind == PickupKind.HEAL) {
        drawCircle(Color(0xFF4ADE80).copy(alpha = 0.26f), radius = u * 0.56f, center = Offset(px, gy))
        drawRoundRect(Color(0xFF4ADE80), Offset(px - 10f, gy - 4f), Size(20f, 8f), CornerRadius(3f))
        drawRoundRect(Color(0xFF4ADE80), Offset(px - 4f, gy - 10f), Size(8f, 20f), CornerRadius(3f))
    } else {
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
}

private fun DrawScope.drawProjectile25D(p: Projectile, px: Float, py: Float, u: Float) {
    // Ground shadow
    drawOval(Color.Black.copy(alpha = 0.22f), Offset(px - 5f, py + 2f), Size(10f, 4f))
    val gy = py - u * 0.42f
    val c = Color(p.colorHex)
    when {
        p.isBoomerang -> {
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
            drawCircle(c.copy(alpha = 0.42f), radius = 15f, center = Offset(px, gy))
            drawCircle(c, radius = 10f, center = Offset(px, gy))
            drawCircle(Color(0xFFFDE047), radius = 5f, center = Offset(px, gy))
        }
        p.isEnemy -> {
            drawCircle(Color(0xFFFF4D6D), radius = 8f, center = Offset(px, gy))
            drawCircle(Color.White, radius = 3.2f, center = Offset(px, gy))
        }
        else -> {
            drawCircle(c, radius = 6.5f, center = Offset(px, gy))
            drawCircle(Color.White, radius = 2.6f, center = Offset(px, gy))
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
    when (b.name) {
        "Lava Foundry" -> {
            val pulse = 0.94f + sin(worldTime * 3.5f) * 0.06f
            drawOval(Color(0xFFFF6B35).copy(alpha = 0.46f), Offset(cx - 5f * u, cy - 3.5f * uz), Size(10f * u * pulse, 7f * uz * pulse))
            drawOval(Color(0xFFFDE047).copy(alpha = 0.36f), Offset(cx - 2.8f * u, cy - 1.8f * uz), Size(5.6f * u, 3.6f * uz))
        }
        "Frost Garden" -> {
            drawOval(Color(0xFF38BDF8).copy(alpha = 0.32f), Offset(cx - 5.5f * u, cy - 4f * uz), Size(11f * u, 8f * uz))
            drawOval(Color(0xFFE0F2FE).copy(alpha = 0.34f), Offset(cx - 4.2f * u, cy - 2.5f * uz), Size(4.4f * u, 4.4f * uz))
        }
        "Neon Arcade" -> {
            drawRect(Color(0xFFC084FC).copy(alpha = 0.28f), Offset(cx - 5f * u, cy - 5f * uz), Size(10f * u, 10f * uz), style = Stroke(3f))
            drawRect(Color(0xFF2CE8F5).copy(alpha = 0.28f), Offset(cx - 2.5f * u, cy - 2.5f * uz), Size(5f * u, 5f * uz), style = Stroke(3f))
        }
        "Desert Oasis" -> {
            drawOval(Color(0xFF0EA5E9).copy(alpha = 0.44f), Offset(cx - 4.2f * u, cy - 3f * uz), Size(8.4f * u, 6f * uz))
        }
        "Crystal Cavern" -> {
            drawOval(Color(0xFFEB59D9).copy(alpha = 0.24f), Offset(cx - 4.6f * u, cy - 4.6f * uz), Size(9.2f * u, 9.2f * uz))
        }
        "North Citadel" -> {
            drawOval(Color(0xFFFAD152).copy(alpha = 0.18f), Offset(cx - 5.5f * u, cy - 5.5f * uz), Size(11f * u, 11f * uz), style = Stroke(4f))
        }
        else -> {
            drawOval(Color(b.borderHex).copy(alpha = 0.16f), Offset(cx - 4f * u, cy - 4f * uz), Size(8f * u, 8f * uz))
        }
    }
}

private fun DrawScope.drawPlaygroundMinimap(engine: GameEngine) {
    val isLandscape = size.width > size.height
    val mapSize = if (isLandscape) 76.dp.toPx() else 86.dp.toPx()
    val mx = if (isLandscape) size.width - mapSize - 14.dp.toPx() else 14.dp.toPx()
    val my = if (isLandscape) 66.dp.toPx() else 140.dp.toPx()
    val worldSpan = PlaygroundWorld.ARENA_HALF * 2f
    val s = mapSize / worldSpan

    fun mapX(wx: Float) = mx + (wx + PlaygroundWorld.ARENA_HALF) * s
    fun mapY(wz: Float) = my + (wz + PlaygroundWorld.ARENA_HALF) * s

    drawRoundRect(
        color = Color(0xFF0C0F21).copy(alpha = 0.78f),
        topLeft = Offset(mx - 3f, my - 3f),
        size = Size(mapSize + 6f, mapSize + 6f),
        cornerRadius = CornerRadius(10f),
    )

    for (b in PlaygroundWorld.biomePads) {
        drawRect(
            color = Color(b.floorHex).copy(alpha = 0.9f),
            topLeft = Offset(mapX(b.x - b.w / 2f), mapY(b.z - b.d / 2f)),
            size = Size(b.w * s, b.d * s),
        )
    }

    for (w in PlaygroundWorld.roomWalls) {
        drawRect(
            color = Color(0xFF64748B),
            topLeft = Offset(mapX(w.x - w.w / 2f), mapY(w.z - w.d / 2f)),
            size = Size((w.w * s).coerceAtLeast(1.5f), (w.d * s).coerceAtLeast(1.5f)),
        )
    }

    for (cf in PlaygroundWorld.campfires) {
        drawCircle(Color(0xFF4ADE80), radius = 2.6f, center = Offset(mapX(cf.x), mapY(cf.z)))
    }
    for (tp in PlaygroundWorld.teleporters) {
        drawCircle(Color(tp.colorHex), radius = 2.6f, center = Offset(mapX(tp.fromX), mapY(tp.fromZ)))
    }
    engine.shrine?.let { sh ->
        if (!sh.done) {
            drawCircle(Color(0xFFFDE047), radius = 3.2f, center = Offset(mapX(sh.x), mapY(sh.z)))
        }
    }
    engine.enemies.firstOrNull { it.isBoss && !it.dead }?.let { boss ->
        drawCircle(Color(0xFFFF4D6D), radius = 4f, center = Offset(mapX(boss.x), mapY(boss.z)))
    }

    drawCircle(Color(0xFF2CE8F5), radius = 3.6f, center = Offset(mapX(engine.playerX), mapY(engine.playerZ)))
    drawCircle(Color.White, radius = 1.6f, center = Offset(mapX(engine.playerX), mapY(engine.playerZ)))

    drawRoundRect(
        color = Color(0xFF2CE8F5).copy(alpha = 0.55f),
        topLeft = Offset(mx - 3f, my - 3f),
        size = Size(mapSize + 6f, mapSize + 6f),
        cornerRadius = CornerRadius(10f),
        style = Stroke(1.8f),
    )
}
