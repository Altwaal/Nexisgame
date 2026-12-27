package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val MobInk = Color(0xFF0C0F21)
private val MobEyeDark = Color(0xFF0A0D1C)

private fun Color.shade(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

private fun Color.tint(amount: Float): Color = Color(
    red = (red + (1f - red) * amount).coerceIn(0f, 1f),
    green = (green + (1f - green) * amount).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
    alpha = alpha,
)

internal fun DrawScope.drawDetailedMobBody(
    e: Enemy,
    sx: Float,
    sy: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
) {
    val strideAmp = 0.08f + 0.22f * e.moveRatio.coerceAtMost(1.2f)
    val stride = sin(e.walkPhase) * r * strideAmp
    val facingSign = if (sin(e.facing) >= 0f) 1f else -1f
    val atk = e.attackAnim.coerceIn(0f, 1f)
    val windup = e.windupAnim.coerceIn(0f, 1f)

    if (e.isBoss) {
        drawDetailedBoss(e, sx, y, r, base, dark, light, stride, worldTime)
        return
    }

    if (e.isGoblin) {
        drawGoldenGoblin(e, sx, sy, y, r, base, dark, light, stride, facingSign, worldTime)
        return
    }

    when (e.def.id) {
        "toxic_shroom" -> drawToxicShroom(sx, y, r, base, dark, light, stride, worldTime, e.id)
        "rattle_box" -> drawMimicChest(sx, y, r, base, dark, light, stride, worldTime, e.id, atk)
        "lava_slime" -> drawLavaSlime(sx, y, r, base, dark, light, worldTime, e.id)
        "moss_crab" -> drawMossCrab(sx, y, r, base, dark, light, stride, worldTime, e.id)
        "sand_wyrm" -> drawSandWyrm(sx, y, r, base, dark, light, worldTime, e.id, facingSign)
        "magma_hound", "dire_wolf" -> drawHoundBeast(e, sx, y, r, base, dark, light, stride, facingSign, worldTime)
        "storm_caller" -> drawStormCaller(sx, y, r, base, dark, light, worldTime, e.id, windup, atk)
        "thunder_drone" -> drawThunderDrone(sx, y, r, base, dark, light, worldTime, e.id, windup, atk)
        "ice_knight" -> drawArmoredKnight(sx, y, r, base, dark, light, stride, facingSign, isMage = false, windup = windup, atk = atk)
        "bone_mage" -> drawArmoredKnight(sx, y, r, base, dark, light, stride, facingSign, isMage = true, windup = windup, atk = atk)
        "frost_imp", "violet_imp", "shadow_bat", "blood_bat" ->
            drawWingedFiend(e, sx, y, r, base, dark, light, stride, worldTime)
        "ember_mite", "spark_bug", "crystal_spider" ->
            drawArachnidBug(e, sx, y, r, base, dark, light, worldTime)
        "stone_golem", "frost_giant", "verdant_treant" ->
            drawElementalTitan(e, sx, y, r, base, dark, light, stride, worldTime)
        "brute", "obsidian_brute" ->
            drawBerserkerBrute(e, sx, y, r, base, dark, light, stride, facingSign)
        "phantom", "ghost_wisp" ->
            drawSpectralWraith(e, sx, y, r, base, dark, light, worldTime)
        "neon_wisp", "plasma_orb" ->
            drawArcaneCore(e, sx, y, r, base, dark, light, worldTime)
        "bomber" ->
            drawSapperBomber(e, sx, y, r, base, dark, light, stride, worldTime)
        "dasher" ->
            drawRazorPredator(sx, y, r, base, dark, light, stride, facingSign)
        "spitter" ->
            drawVenomSpitter(sx, y, r, base, dark, light, stride, worldTime, e.id, windup)
        else ->
            drawGelatinousSlime(sx, y, r, base, dark, light, worldTime, e.id)
    }
}

private fun DrawScope.drawLegs(sx: Float, y: Float, r: Float, stride: Float, footColor: Color) {
    val liftL = (-stride).coerceAtLeast(0f) * 0.45f
    val liftR = stride.coerceAtLeast(0f) * 0.45f
    drawOval(footColor, Offset(sx - r * 0.56f + stride, y + r * 0.56f - liftL), Size(r * 0.44f, r * 0.28f))
    drawOval(MobInk, Offset(sx - r * 0.56f + stride, y + r * 0.56f - liftL), Size(r * 0.44f, r * 0.28f), style = Stroke(2.2f))
    drawOval(footColor, Offset(sx + r * 0.12f - stride, y + r * 0.56f - liftR), Size(r * 0.44f, r * 0.28f))
    drawOval(MobInk, Offset(sx + r * 0.12f - stride, y + r * 0.56f - liftR), Size(r * 0.44f, r * 0.28f), style = Stroke(2.2f))
}

private fun DrawScope.drawGelatinousSlime(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
    id: Int,
) {
    val squash = sin(worldTime * 7f + id) * 0.08f
    val rx = r * (1.08f + squash)
    val ry = r * (0.92f - squash)

    // Puddle skirt at bottom
    drawOval(dark.copy(alpha = 0.72f), Offset(sx - rx * 1.15f, y + ry * 0.42f), Size(rx * 2.3f, ry * 0.55f))
    // Main dome silhouette with side drips
    val dome = Path().apply {
        moveTo(sx - rx, y + ry * 0.62f)
        cubicTo(sx - rx * 1.05f, y - ry * 0.75f, sx - rx * 0.35f, y - ry * 1.10f, sx, y - ry * 1.02f)
        cubicTo(sx + rx * 0.45f, y - ry * 1.12f, sx + rx * 1.05f, y - ry * 0.72f, sx + rx, y + ry * 0.62f)
        quadraticTo(sx + rx * 0.45f, y + ry * 0.88f, sx, y + ry * 0.76f)
        quadraticTo(sx - rx * 0.45f, y + ry * 0.88f, sx - rx, y + ry * 0.62f)
        close()
    }
    drawPath(dome, Brush.radialGradient(listOf(light, base, dark), Offset(sx - rx * 0.25f, y - ry * 0.35f), r * 1.35f))
    // Inner floating nucleus & bubbles
    drawCircle(dark.shade(0.75f).copy(alpha = 0.55f), radius = r * 0.26f, center = Offset(sx + r * 0.14f, y + r * 0.05f))
    drawCircle(light.copy(alpha = 0.65f), radius = r * 0.12f, center = Offset(sx - r * 0.42f, y - r * 0.18f))
    drawCircle(light.copy(alpha = 0.55f), radius = r * 0.09f, center = Offset(sx + r * 0.48f, y - r * 0.24f))
    drawOval(Color.White.copy(alpha = 0.36f), Offset(sx - rx * 0.52f, y - ry * 0.76f), Size(rx * 0.56f, ry * 0.26f))
    drawPath(dome, MobInk, style = Stroke(2.6f, join = StrokeJoin.Round))

    // Cheeky fanged grin
    val grin = Path().apply {
        moveTo(sx - r * 0.34f, y + r * 0.16f)
        quadraticTo(sx, y + r * 0.38f, sx + r * 0.34f, y + r * 0.16f)
    }
    drawPath(grin, MobInk, style = Stroke(2.6f, cap = StrokeCap.Round))
    drawFaceEyes(sx, y - r * 0.18f, r, Color(0xFF0A0D1C), angry = true)
}

private fun DrawScope.drawLavaSlime(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
    id: Int,
) {
    val pulse = sin(worldTime * 8f + id) * 0.07f
    val rx = r * (1.06f + pulse)
    val ry = r * (0.94f - pulse)
    drawOval(Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0xFFFF6B35), dark), Offset(sx, y), r * 1.15f), Offset(sx - rx, y - ry * 0.85f), Size(rx * 2f, ry * 1.7f))
    drawOval(MobInk, Offset(sx - rx, y - ry * 0.85f), Size(rx * 2f, ry * 1.7f), style = Stroke(2.8f))
    // Basalt floating rock crust plates
    drawRoundRect(Color(0xFF334155), Offset(sx - rx * 0.86f, y - ry * 0.55f), Size(r * 0.68f, r * 0.44f), CornerRadius(6f))
    drawRoundRect(Color(0xFF334155), Offset(sx + rx * 0.18f, y - ry * 0.50f), Size(r * 0.66f, r * 0.42f), CornerRadius(6f))
    drawRoundRect(Color(0xFF1E293B), Offset(sx - r * 0.45f, y + r * 0.22f), Size(r * 0.90f, r * 0.36f), CornerRadius(6f))
    // Ember spark above
    val sparkY = y - ry * 1.18f - abs(sin(worldTime * 5f + id)) * r * 0.25f
    drawCircle(Color(0xFFFDE047), radius = r * 0.14f, center = Offset(sx - r * 0.2f, sparkY))
    drawFaceEyes(sx, y - r * 0.12f, r, Color(0xFFFEF08A), angry = true)
}

private fun DrawScope.drawRazorPredator(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    facingSign: Float,
) {
    drawLegs(sx, y, r, stride * 1.35f, dark.shade(0.75f))
    // Tail & dorsal spines
    val tail = Path().apply {
        moveTo(sx - facingSign * r * 0.55f, y + r * 0.15f)
        lineTo(sx - facingSign * r * 1.35f, y - r * 0.22f)
        lineTo(sx - facingSign * r * 0.95f, y + r * 0.36f)
        close()
    }
    drawPath(tail, dark); drawPath(tail, MobInk, style = Stroke(2f))

    // Curved devil horns
    val hornL = Path().apply {
        moveTo(sx - r * 0.38f, y - r * 0.48f)
        quadraticTo(sx - r * 0.95f, y - r * 1.05f, sx - r * 0.52f, y - r * 1.32f)
        lineTo(sx - r * 0.15f, y - r * 0.70f)
        close()
    }
    val hornR = Path().apply {
        moveTo(sx + r * 0.38f, y - r * 0.48f)
        quadraticTo(sx + r * 0.95f, y - r * 1.05f, sx + r * 0.52f, y - r * 1.32f)
        lineTo(sx + r * 0.15f, y - r * 0.70f)
        close()
    }
    drawPath(hornL, Color(0xFFE2E8F0)); drawPath(hornL, MobInk, style = Stroke(2f))
    drawPath(hornR, Color(0xFFE2E8F0)); drawPath(hornR, MobInk, style = Stroke(2f))

    // Muscular crouched torso + chest stripe
    drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y - r * 0.25f), r * 1.15f), Offset(sx - r * 0.84f, y - r * 0.76f), Size(r * 1.68f, r * 1.48f))
    drawOval(MobInk, Offset(sx - r * 0.84f, y - r * 0.76f), Size(r * 1.68f, r * 1.48f), style = Stroke(2.6f))
    // Razor claws
    for (side in listOf(-1f, 1f)) {
        val cx = sx + side * r * 0.82f
        val cy = y + r * 0.14f + side * stride * 0.5f
        drawCircle(base, radius = r * 0.20f, center = Offset(cx, cy))
        drawLine(Color.White, Offset(cx, cy), Offset(cx + side * r * 0.22f, cy + r * 0.22f), 2.6f, StrokeCap.Round)
        drawCircle(MobInk, radius = r * 0.20f, center = Offset(cx, cy), style = Stroke(2f))
    }
    drawFaceEyes(sx, y - r * 0.18f, r, Color(0xFFFDE047), angry = true)
}

private fun DrawScope.drawVenomSpitter(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
    id: Int,
    windup: Float,
) {
    val sacPulse = 1f + sin(worldTime * 7f + id) * 0.12f + windup * 0.28f
    // Squat toad hind legs
    drawOval(dark, Offset(sx - r * 1.06f, y + r * 0.12f + stride * 0.4f), Size(r * 0.54f, r * 0.66f))
    drawOval(MobInk, Offset(sx - r * 1.06f, y + r * 0.12f + stride * 0.4f), Size(r * 0.54f, r * 0.66f), style = Stroke(2.2f))
    drawOval(dark, Offset(sx + r * 0.52f, y + r * 0.12f - stride * 0.4f), Size(r * 0.54f, r * 0.66f))
    drawOval(MobInk, Offset(sx + r * 0.52f, y + r * 0.12f - stride * 0.4f), Size(r * 0.54f, r * 0.66f), style = Stroke(2.2f))

    // Toad body + bulging toxic throat sac
    drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx, y - r * 0.3f), r * 1.2f), Offset(sx - r * 0.92f, y - r * 0.72f), Size(r * 1.84f, r * 1.48f))
    drawOval(MobInk, Offset(sx - r * 0.92f, y - r * 0.72f), Size(r * 1.84f, r * 1.48f), style = Stroke(2.6f))
    drawOval(Color(0xFFA3E635), Offset(sx - r * 0.54f * sacPulse, y + r * 0.04f), Size(r * 1.08f * sacPulse, r * 0.58f * sacPulse))
    drawOval(MobInk, Offset(sx - r * 0.54f * sacPulse, y + r * 0.04f), Size(r * 1.08f * sacPulse, r * 0.58f * sacPulse), style = Stroke(2f))
    // Raised frog eye ridges
    drawCircle(base, radius = r * 0.32f, center = Offset(sx - r * 0.44f, y - r * 0.58f))
    drawCircle(MobInk, radius = r * 0.32f, center = Offset(sx - r * 0.44f, y - r * 0.58f), style = Stroke(2.2f))
    drawCircle(base, radius = r * 0.32f, center = Offset(sx + r * 0.44f, y - r * 0.58f))
    drawCircle(MobInk, radius = r * 0.32f, center = Offset(sx + r * 0.44f, y - r * 0.58f), style = Stroke(2.2f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.16f, center = Offset(sx - r * 0.44f, y - r * 0.58f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.16f, center = Offset(sx + r * 0.44f, y - r * 0.58f))
}

private fun DrawScope.drawToxicShroom(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
    id: Int,
) {
    val sway = sin(worldTime * 8f + id) * r * 0.06f
    drawLegs(sx, y, r, stride, Color(0xFFD6D3D1))
    // Cream mushroom stem
    drawRoundRect(Color(0xFFF1F5F9), Offset(sx - r * 0.48f, y - r * 0.25f), Size(r * 0.96f, r * 0.92f), CornerRadius(r * 0.24f))
    drawRoundRect(MobInk, Offset(sx - r * 0.48f, y - r * 0.25f), Size(r * 0.96f, r * 0.92f), CornerRadius(r * 0.24f), style = Stroke(2.4f))
    // Overhanging spotted fungal cap
    val cap = Path().apply {
        moveTo(sx - r * 1.15f + sway, y - r * 0.14f)
        cubicTo(sx - r * 1.18f + sway, y - r * 1.18f, sx + r * 1.18f + sway, y - r * 1.18f, sx + r * 1.15f + sway, y - r * 0.14f)
        quadraticTo(sx, y + r * 0.05f, sx - r * 1.15f + sway, y - r * 0.14f)
        close()
    }
    drawPath(cap, Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y - r * 0.7f), r * 1.25f))
    drawCircle(Color(0xFFECFCCB), radius = r * 0.22f, center = Offset(sx - r * 0.46f + sway, y - r * 0.60f))
    drawCircle(Color(0xFFECFCCB), radius = r * 0.16f, center = Offset(sx + r * 0.44f + sway, y - r * 0.48f))
    drawCircle(Color(0xFFECFCCB), radius = r * 0.14f, center = Offset(sx + r * 0.05f + sway, y - r * 0.84f))
    drawPath(cap, MobInk, style = Stroke(2.6f, join = StrokeJoin.Round))
    drawFaceEyes(sx, y + r * 0.16f, r * 0.78f, MobEyeDark, angry = true)
}

private fun DrawScope.drawMimicChest(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
    id: Int,
    atk: Float,
) {
    val chomp = (abs(sin(worldTime * 7.5f + id)) * 0.32f + atk * 0.42f) * r
    drawLegs(sx, y, r, stride, Color(0xFF78350F))
    // Lower chest box
    drawRoundRect(dark, Offset(sx - r * 0.92f, y - r * 0.12f), Size(r * 1.84f, r * 0.82f), CornerRadius(r * 0.16f))
    drawRoundRect(MobInk, Offset(sx - r * 0.92f, y - r * 0.12f), Size(r * 1.84f, r * 0.82f), CornerRadius(r * 0.16f), style = Stroke(2.6f))
    // Gold lock clasp
    drawRoundRect(Color(0xFFFDE047), Offset(sx - r * 0.18f, y + r * 0.08f), Size(r * 0.36f, r * 0.34f), CornerRadius(4f))

    // Gaping mouth & sharp teeth
    drawRect(Color(0xFF450A0A), Offset(sx - r * 0.80f, y - r * 0.24f - chomp * 0.7f), Size(r * 1.60f, r * 0.26f + chomp))
    // Lolling tongue
    drawOval(Color(0xFFFF4D6D), Offset(sx - r * 0.24f, y - r * 0.08f), Size(r * 0.48f, r * 0.42f))
    // Teeth triangles
    for (t in -2..2) {
        val tx = sx + t * r * 0.30f
        val ty = y - r * 0.12f
        val tooth = Path().apply { moveTo(tx - r * 0.10f, ty); lineTo(tx, ty - r * 0.18f); lineTo(tx + r * 0.10f, ty); close() }
        drawPath(tooth, Color.White)
    }

    // Hinged upper lid bouncing with chomp
    val lidTop = y - r * 0.84f - chomp
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), lidTop, lidTop + r * 0.65f), Offset(sx - r * 0.95f, lidTop), Size(r * 1.90f, r * 0.64f), CornerRadius(r * 0.22f))
    drawRect(Color(0xFFFBBF24), Offset(sx - r * 0.68f, lidTop), Size(r * 0.18f, r * 0.64f))
    drawRect(Color(0xFFFBBF24), Offset(sx + r * 0.50f, lidTop), Size(r * 0.18f, r * 0.64f))
    drawRoundRect(MobInk, Offset(sx - r * 0.95f, lidTop), Size(r * 1.90f, r * 0.64f), CornerRadius(r * 0.22f), style = Stroke(2.6f))
    drawFaceEyes(sx, lidTop + r * 0.36f, r * 0.9f, Color(0xFFFDE047), angry = true)
}

private fun DrawScope.drawMossCrab(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
    id: Int,
) {
    // 6 scuttling crab legs
    for (side in listOf(-1f, 1f)) {
        for (j in -1..1) {
            val legMove = sin(worldTime * 16f + id + j * 1.2f) * r * 0.14f
            val lx = sx + side * r * 0.72f
            val ly = y + j * r * 0.22f + r * 0.16f
            drawLine(dark.shade(0.75f), Offset(lx, ly), Offset(lx + side * r * 0.52f, ly + r * 0.24f + legMove), 4.2f, StrokeCap.Round)
            drawLine(MobInk, Offset(lx, ly), Offset(lx + side * r * 0.52f, ly + r * 0.24f + legMove), 1.8f, StrokeCap.Round)
        }
    }
    // Snapping pincers
    val snap = abs(sin(worldTime * 6f + id)) * r * 0.18f
    for (side in listOf(-1f, 1f)) {
        val px = sx + side * r * 0.98f
        val py = y - r * 0.26f - stride * 0.4f * side
        drawCircle(base.tint(0.15f), radius = r * 0.34f, center = Offset(px, py))
        drawCircle(MobInk, radius = r * 0.34f, center = Offset(px, py), style = Stroke(2.2f))
        drawLine(MobInk, Offset(px, py), Offset(px + side * r * 0.24f, py - r * 0.26f - snap), 3f, StrokeCap.Round)
    }
    // Domed mossy shell + leaf crest
    drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y - r * 0.3f), r * 1.15f), Offset(sx - r * 0.96f, y - r * 0.70f), Size(r * 1.92f, r * 1.38f))
    drawOval(MobInk, Offset(sx - r * 0.96f, y - r * 0.70f), Size(r * 1.92f, r * 1.38f), style = Stroke(2.6f))
    drawCircle(Color(0xFF15803D), radius = r * 0.26f, center = Offset(sx - r * 0.25f, y - r * 0.52f))
    drawCircle(Color(0xFF86EFAC), radius = r * 0.14f, center = Offset(sx + r * 0.22f, y - r * 0.58f))
    // Stalked crab eyes
    drawLine(MobInk, Offset(sx - r * 0.28f, y - r * 0.26f), Offset(sx - r * 0.36f, y - r * 0.68f), 3f)
    drawLine(MobInk, Offset(sx + r * 0.28f, y - r * 0.26f), Offset(sx + r * 0.36f, y - r * 0.68f), 3f)
    drawCircle(Color(0xFFFDE047), radius = r * 0.15f, center = Offset(sx - r * 0.36f, y - r * 0.72f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.15f, center = Offset(sx + r * 0.36f, y - r * 0.72f))
}

private fun DrawScope.drawBerserkerBrute(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    facingSign: Float,
) {
    val isObsidian = e.def.id == "obsidian_brute"
    drawLegs(sx, y, r, stride, dark.shade(0.7f))

    // Swinging giant war axe (slashes down dramatically on attack!)
    val axeSwing = sin(e.attackAnim * PI.toFloat())
    val axeX = sx + facingSign * r * (1.15f + axeSwing * 0.32f)
    val axeY = y - r * 0.10f + stride * 0.6f + axeSwing * r * 0.55f
    drawLine(Color(0xFF78350F), Offset(sx + facingSign * r * 0.65f, y + r * 0.28f), Offset(axeX, axeY - r * 0.55f), 5f, StrokeCap.Round)
    drawOval(Color(0xFFCBD5E1), Offset(axeX - r * 0.28f, axeY - r * 0.72f), Size(r * 0.56f, r * 0.44f))
    drawOval(MobInk, Offset(axeX - r * 0.28f, axeY - r * 0.72f), Size(r * 0.56f, r * 0.44f), style = Stroke(2.2f))

    // Heavy armored torso + spiked pauldrons
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), y - r, y + r * 0.7f), Offset(sx - r * 0.88f, y - r * 0.82f), Size(r * 1.76f, r * 1.48f), CornerRadius(r * 0.26f))
    drawRoundRect(dark.shade(0.78f), Offset(sx - r * 1.10f, y - r * 0.74f), Size(r * 0.42f, r * 0.64f), CornerRadius(r * 0.14f))
    drawRoundRect(dark.shade(0.78f), Offset(sx + r * 0.68f, y - r * 0.74f), Size(r * 0.42f, r * 0.64f), CornerRadius(r * 0.14f))
    drawRoundRect(MobInk, Offset(sx - r * 0.88f, y - r * 0.82f), Size(r * 1.76f, r * 1.48f), CornerRadius(r * 0.26f), style = Stroke(3f))

    if (isObsidian) {
        drawCircle(Color(0xFFFF6B35), radius = r * 0.24f, center = Offset(sx, y + r * 0.12f))
        drawCircle(Color(0xFFFDE047), radius = r * 0.12f, center = Offset(sx, y + r * 0.12f))
    } else {
        // Iron belt buckle
        drawRect(Color(0xFF475569), Offset(sx - r * 0.86f, y + r * 0.22f), Size(r * 1.72f, r * 0.22f))
        drawCircle(Color(0xFFFBBF24), radius = r * 0.14f, center = Offset(sx, y + r * 0.33f))
    }

    // Minotaur horns
    val hl = Path().apply { moveTo(sx - r * 0.56f, y - r * 0.72f); lineTo(sx - r * 0.96f, y - r * 1.24f); lineTo(sx - r * 0.28f, y - r * 0.84f); close() }
    val hr = Path().apply { moveTo(sx + r * 0.56f, y - r * 0.72f); lineTo(sx + r * 0.96f, y - r * 1.24f); lineTo(sx + r * 0.28f, y - r * 0.84f); close() }
    drawPath(hl, Color(0xFFE2E8F0)); drawPath(hl, MobInk, style = Stroke(2.2f))
    drawPath(hr, Color(0xFFE2E8F0)); drawPath(hr, MobInk, style = Stroke(2.2f))
    drawFaceEyes(sx, y - r * 0.32f, r, if (isObsidian) Color(0xFFFF6B35) else Color(0xFFFDE047), angry = true)
}

private fun DrawScope.drawElementalTitan(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
) {
    val hover = sin(worldTime * 4.5f + e.id) * r * 0.08f
    val fistPunch = sin(e.attackAnim * PI.toFloat()) * r * 0.42f
    drawLegs(sx, y, r, stride * 0.8f, dark.shade(0.72f))

    // Floating giant elemental fists (punch outward on attack)
    for (side in listOf(-1f, 1f)) {
        val fx = sx + side * r * (1.18f + fistPunch * 0.45f)
        val fy = y + r * 0.05f + hover + side * stride * 0.7f + fistPunch * 0.35f
        drawRoundRect(dark, Offset(fx - r * 0.28f, fy - r * 0.28f), Size(r * 0.56f, r * 0.56f), CornerRadius(r * 0.14f))
        drawRoundRect(MobInk, Offset(fx - r * 0.28f, fy - r * 0.28f), Size(r * 0.56f, r * 0.56f), CornerRadius(r * 0.14f), style = Stroke(2.4f))
    }

    // Craggy monolith body
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), y - r, y + r * 0.6f), Offset(sx - r * 0.90f, y - r * 0.92f + hover), Size(r * 1.80f, r * 1.54f), CornerRadius(r * 0.24f))
    drawRoundRect(MobInk, Offset(sx - r * 0.90f, y - r * 0.92f + hover), Size(r * 1.80f, r * 1.54f), CornerRadius(r * 0.24f), style = Stroke(2.8f))

    when (e.def.id) {
        "verdant_treant" -> {
            // Leafy canopy crown & bark cracks
            drawCircle(Color(0xFF15803D), radius = r * 0.55f, center = Offset(sx - r * 0.42f, y - r * 0.96f + hover))
            drawCircle(Color(0xFF4ADE80), radius = r * 0.52f, center = Offset(sx + r * 0.36f, y - r * 0.98f + hover))
            drawCircle(Color(0xFF22C55E), radius = r * 0.58f, center = Offset(sx, y - r * 1.12f + hover))
            drawCircle(Color(0xFF86EFAC), radius = r * 0.18f, center = Offset(sx, y + r * 0.08f + hover))
        }
        "frost_giant" -> {
            // Ice crest spikes + frost core
            val crown = Path().apply {
                moveTo(sx - r * 0.65f, y - r * 0.88f + hover)
                lineTo(sx - r * 0.40f, y - r * 1.38f + hover)
                lineTo(sx, y - r * 1.00f + hover)
                lineTo(sx + r * 0.40f, y - r * 1.38f + hover)
                lineTo(sx + r * 0.65f, y - r * 0.88f + hover)
                close()
            }
            drawPath(crown, Color(0xFFE0F2FE)); drawPath(crown, MobInk, style = Stroke(2.2f))
            drawCircle(Color(0xFF38BDF8), radius = r * 0.22f, center = Offset(sx, y + r * 0.10f + hover))
        }
        else -> {
            // Stone golem glowing chest rune
            drawCircle(Color(0xFFF59E0B), radius = r * 0.20f, center = Offset(sx, y + r * 0.08f + hover))
            drawCircle(Color(0xFFFDE047), radius = r * 0.10f, center = Offset(sx, y + r * 0.08f + hover))
        }
    }
    drawFaceEyes(sx, y - r * 0.36f + hover, r, Color(0xFF38BDF8), angry = true)
}

private fun DrawScope.drawWingedFiend(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
) {
    val flap = sin(worldTime * 19f + e.id) * r * 0.45f
    val isImp = e.def.id == "frost_imp" || e.def.id == "violet_imp"
    // Scalloped bat/demon wings with membrane ribs
    for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(sx + side * r * 0.35f, y - r * 0.10f)
            lineTo(sx + side * r * 1.65f, y - r * 0.68f + flap)
            lineTo(sx + side * r * 1.32f, y + r * 0.25f + flap * 0.4f)
            lineTo(sx + side * r * 0.92f, y + r * 0.10f)
            lineTo(sx + side * r * 0.56f, y + r * 0.34f)
            close()
        }
        drawPath(wing, dark.shade(0.82f))
        drawPath(wing, MobInk, style = Stroke(2f, join = StrokeJoin.Round))
    }
    // Dangling legs
    drawLine(MobInk, Offset(sx - r * 0.22f, y + r * 0.54f), Offset(sx - r * 0.30f + stride * 0.4f, y + r * 0.92f), 3f, StrokeCap.Round)
    drawLine(MobInk, Offset(sx + r * 0.22f, y + r * 0.54f), Offset(sx + r * 0.30f - stride * 0.4f, y + r * 0.92f), 3f, StrokeCap.Round)

    // Ears or Imp horns
    val earL = Path().apply { moveTo(sx - r * 0.48f, y - r * 0.32f); lineTo(sx - r * 0.78f, y - r * 1.12f); lineTo(sx - r * 0.12f, y - r * 0.64f); close() }
    val earR = Path().apply { moveTo(sx + r * 0.48f, y - r * 0.32f); lineTo(sx + r * 0.78f, y - r * 1.12f); lineTo(sx + r * 0.12f, y - r * 0.64f); close() }
    drawPath(earL, if (isImp) Color(0xFFE2E8F0) else dark); drawPath(earL, MobInk, style = Stroke(2f))
    drawPath(earR, if (isImp) Color(0xFFE2E8F0) else dark); drawPath(earR, MobInk, style = Stroke(2f))

    drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y - r * 0.2f), r), Offset(sx - r * 0.74f, y - r * 0.72f), Size(r * 1.48f, r * 1.36f))
    drawOval(MobInk, Offset(sx - r * 0.74f, y - r * 0.72f), Size(r * 1.48f, r * 1.36f), style = Stroke(2.4f))
    // Tiny white fangs
    drawCircle(Color.White, radius = r * 0.08f, center = Offset(sx - r * 0.20f, y + r * 0.22f))
    drawCircle(Color.White, radius = r * 0.08f, center = Offset(sx + r * 0.20f, y + r * 0.22f))
    drawFaceEyes(sx, y - r * 0.16f, r * 0.9f, Color(0xFFFDE047), angry = true)
}

private fun DrawScope.drawArachnidBug(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
) {
    val legWiggle = sin(worldTime * 22f + e.id) * r * 0.18f
    for (side in listOf(-1f, 1f)) {
        for (j in -1..1) {
            val ly = y + j * r * 0.28f
            val kneeX = sx + side * r * 1.02f
            val kneeY = ly - r * 0.18f + legWiggle * j
            val footX = sx + side * r * 1.36f
            val footY = ly + r * 0.26f - legWiggle * j
            drawLine(MobInk, Offset(sx + side * r * 0.56f, ly), Offset(kneeX, kneeY), 3.2f, StrokeCap.Round)
            drawLine(MobInk, Offset(kneeX, kneeY), Offset(footX, footY), 2.8f, StrokeCap.Round)
        }
    }
    // Segmented abdomen + thorax + pincers
    drawOval(dark, Offset(sx - r * 0.72f, y - r * 0.92f), Size(r * 1.44f, r * 0.96f))
    drawOval(MobInk, Offset(sx - r * 0.72f, y - r * 0.92f), Size(r * 1.44f, r * 0.96f), style = Stroke(2.2f))
    drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y), r), Offset(sx - r * 0.84f, y - r * 0.48f), Size(r * 1.68f, r * 1.12f))
    drawOval(MobInk, Offset(sx - r * 0.84f, y - r * 0.48f), Size(r * 1.68f, r * 1.12f), style = Stroke(2.4f))
    // Mandibles
    drawLine(Color(0xFFE2E8F0), Offset(sx - r * 0.26f, y + r * 0.56f), Offset(sx - r * 0.12f, y + r * 0.86f), 3.2f, StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), Offset(sx + r * 0.26f, y + r * 0.56f), Offset(sx + r * 0.12f, y + r * 0.86f), 3.2f, StrokeCap.Round)

    if (e.def.id == "crystal_spider") {
        val shard = Path().apply { moveTo(sx, y - r * 1.16f); lineTo(sx + r * 0.24f, y - r * 0.52f); lineTo(sx - r * 0.24f, y - r * 0.52f); close() }
        drawPath(shard, Color(0xFFA5F3FC)); drawPath(shard, MobInk, style = Stroke(1.8f))
    } else if (e.def.id == "spark_bug") {
        drawCircle(Color(0xFFFEF08A), radius = r * 0.16f, center = Offset(sx - r * 0.42f, y - r * 0.92f))
        drawCircle(Color(0xFFFEF08A), radius = r * 0.16f, center = Offset(sx + r * 0.42f, y - r * 0.92f))
    }
    drawFaceEyes(sx, y + r * 0.04f, r * 0.85f, Color(0xFFFF4D6D), angry = true)
}

private fun DrawScope.drawSpectralWraith(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
) {
    val floatY = sin(worldTime * 5f + e.id) * r * 0.14f
    val wave = sin(worldTime * 9f + e.id) * r * 0.18f
    val wy = y + floatY
    // Tattered cloak & 4 ectoplasm tails
    val cloak = Path().apply {
        moveTo(sx - r * 0.96f, wy + r * 0.08f)
        cubicTo(sx - r * 1.02f, wy - r * 1.18f, sx + r * 1.02f, wy - r * 1.18f, sx + r * 0.96f, wy + r * 0.08f)
        lineTo(sx + r * 0.78f, wy + r * 0.98f + wave)
        lineTo(sx + r * 0.28f, wy + r * 0.62f - wave)
        lineTo(sx, wy + r * 1.04f + wave)
        lineTo(sx - r * 0.28f, wy + r * 0.62f - wave)
        lineTo(sx - r * 0.78f, wy + r * 0.98f + wave)
        close()
    }
    drawPath(cloak, dark.copy(alpha = 0.88f))
    drawPath(cloak, MobInk, style = Stroke(2.4f))
    // Inner skull cowl + rib lines
    drawCircle(base.copy(alpha = 0.92f), radius = r * 0.56f, center = Offset(sx, wy - r * 0.28f))
    drawLine(light, Offset(sx - r * 0.30f, wy + r * 0.18f), Offset(sx + r * 0.30f, wy + r * 0.18f), 2.8f, StrokeCap.Round)
    drawLine(light, Offset(sx - r * 0.22f, wy + r * 0.36f), Offset(sx + r * 0.22f, wy + r * 0.36f), 2.8f, StrokeCap.Round)
    drawFaceEyes(sx, wy - r * 0.28f, r * 0.85f, Color(0xFF7DD3FC), angry = true)
}

private fun DrawScope.drawArcaneCore(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
) {
    val floatY = sin(worldTime * 6f + e.id) * r * 0.12f
    val cy = y + floatY
    withTransform({ rotate(worldTime * 110f, Offset(sx, cy)) }) {
        drawRoundRect(Color.Transparent, Offset(sx - r * 0.86f, cy - r * 0.86f), Size(r * 1.72f, r * 1.72f), CornerRadius(r * 0.24f))
        drawRoundRect(light.copy(alpha = 0.78f), Offset(sx - r * 0.86f, cy - r * 0.86f), Size(r * 1.72f, r * 1.72f), CornerRadius(r * 0.24f), style = Stroke(2.6f))
    }
    withTransform({ rotate(-worldTime * 90f, Offset(sx, cy)) }) {
        drawCircle(base.copy(alpha = 0.45f), radius = r * 0.96f, center = Offset(sx, cy), style = Stroke(2.4f))
    }
    drawCircle(Brush.radialGradient(listOf(Color.White, light, base, dark), Offset(sx - r * 0.2f, cy - r * 0.2f), r), radius = r * 0.62f, center = Offset(sx, cy))
    drawCircle(MobInk, radius = r * 0.62f, center = Offset(sx, cy), style = Stroke(2.4f))
    drawFaceEyes(sx, cy - r * 0.04f, r * 0.72f, MobEyeDark, angry = true)
}

private fun DrawScope.drawStormCaller(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
    id: Int,
    windup: Float,
    atk: Float,
) {
    val floatY = sin(worldTime * 5f + id) * r * 0.12f - atk * r * 0.18f
    val cy = y + floatY
    // Wizard cloak robe
    val robe = Path().apply {
        moveTo(sx, cy - r * 1.15f)
        lineTo(sx + r * 0.86f, cy + r * 0.78f)
        lineTo(sx - r * 0.86f, cy + r * 0.78f)
        close()
    }
    drawPath(robe, Brush.verticalGradient(listOf(light, base, dark), cy - r, cy + r))
    drawPath(robe, MobInk, style = Stroke(2.6f, join = StrokeJoin.Round))
    // Pointed wizard hat brim
    drawOval(dark.shade(0.75f), Offset(sx - r * 0.88f, cy - r * 0.62f), Size(r * 1.76f, r * 0.34f))
    drawOval(MobInk, Offset(sx - r * 0.88f, cy - r * 0.62f), Size(r * 1.76f, r * 0.34f), style = Stroke(2f))
    // Floating lightning staff on side (lifts & flares when casting)
    val staffLift = (windup * 0.24f + atk * 0.32f) * r
    drawLine(Color(0xFFE2E8F0), Offset(sx + r * 0.92f, cy + r * 0.65f - staffLift), Offset(sx + r * 0.92f, cy - r * 0.82f - staffLift), 4f, StrokeCap.Round)
    drawCircle(Color(0xFF7DD3FC), radius = r * (0.24f + windup * 0.16f + atk * 0.18f), center = Offset(sx + r * 0.92f, cy - r * 0.88f - staffLift))
    drawFaceEyes(sx, cy - r * 0.18f, r * 0.8f, Color(0xFF7DD3FC), angry = true)
}

private fun DrawScope.drawThunderDrone(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
    id: Int,
    windup: Float,
    atk: Float,
) {
    val hover = sin(worldTime * 8f + id) * r * 0.12f
    val cy = y + hover
    // Spinning top rotor blades
    val bladeW = cos(worldTime * 28f) * r * 1.25f
    drawLine(Color(0xFFCBD5E1), Offset(sx - bladeW, cy - r * 0.92f), Offset(sx + bladeW, cy - r * 0.92f), 4f, StrokeCap.Round)
    drawLine(MobInk, Offset(sx, cy - r * 0.62f), Offset(sx, cy - r * 0.92f), 4f)
    // Dual under-mounted blaster pods (flare when charging/firing)
    val podCol = if (windup > 0.2f || atk > 0.2f) Color(0xFFFDE047) else Color(0xFF334155)
    drawRoundRect(podCol, Offset(sx - r * 1.12f, cy - r * 0.16f), Size(r * 0.34f, r * 0.54f), CornerRadius(6f))
    drawRoundRect(podCol, Offset(sx + r * 0.78f, cy - r * 0.16f), Size(r * 0.34f, r * 0.54f), CornerRadius(6f))
    // Armored saucer chassis + cyclops scanner eye
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), cy - r * 0.7f, cy + r * 0.6f), Offset(sx - r * 0.92f, cy - r * 0.62f), Size(r * 1.84f, r * 1.18f), CornerRadius(r * 0.45f))
    drawRoundRect(MobInk, Offset(sx - r * 0.92f, cy - r * 0.62f), Size(r * 1.84f, r * 1.18f), CornerRadius(r * 0.45f), style = Stroke(2.6f))
    drawRoundRect(Color(0xFF0F172A), Offset(sx - r * 0.56f, cy - r * 0.24f), Size(r * 1.12f, r * 0.42f), CornerRadius(8f))
    drawCircle(Color(0xFFFF4D6D), radius = r * (0.18f + atk * 0.08f), center = Offset(sx + sin(worldTime * 4f) * r * 0.22f, cy - r * 0.03f))
}

private fun DrawScope.drawArmoredKnight(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    facingSign: Float,
    isMage: Boolean,
    windup: Float,
    atk: Float,
) {
    drawLegs(sx, y, r, stride, dark.shade(0.7f))
    // Weapon/Shield
    if (isMage) {
        // Bone staff with glowing skull orb (thrusts up on cast)
        val lift = (windup * 0.20f + atk * 0.28f) * r
        val stX = sx + facingSign * r * 0.96f
        drawLine(Color(0xFFCBD5E1), Offset(stX, y + r * 0.55f - lift), Offset(stX, y - r * 0.95f - lift), 4f, StrokeCap.Round)
        drawCircle(Color(0xFF38BDF8), radius = r * (0.24f + windup * 0.14f + atk * 0.16f), center = Offset(stX, y - r * 1.02f - lift))
    } else {
        // Kite Shield + Ice Sword (slashes forward on attack)
        val slash = sin(atk * PI.toFloat()) * r * 0.62f
        drawRoundRect(Color(0xFF0284C7), Offset(sx - facingSign * r * 1.06f, y - r * 0.20f), Size(r * 0.44f, r * 0.72f), CornerRadius(8f))
        drawRoundRect(MobInk, Offset(sx - facingSign * r * 1.06f, y - r * 0.20f), Size(r * 0.44f, r * 0.72f), CornerRadius(8f), style = Stroke(2.2f))
        drawLine(Color(0xFFE0F2FE), Offset(sx + facingSign * r * 0.88f, y + r * 0.20f), Offset(sx + facingSign * r * (1.10f + slash * 0.2f), y - r * 0.82f + slash), 5f, StrokeCap.Round)
    }
    // Armored body + helmet
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), y - r, y + r * 0.6f), Offset(sx - r * 0.76f, y - r * 0.78f), Size(r * 1.52f, r * 1.38f), CornerRadius(r * 0.28f))
    drawRoundRect(MobInk, Offset(sx - r * 0.76f, y - r * 0.78f), Size(r * 1.52f, r * 1.38f), CornerRadius(r * 0.28f), style = Stroke(2.6f))
    // Helmet plume or mage hood
    if (!isMage) {
        val plume = Path().apply { moveTo(sx, y - r * 0.76f); quadraticTo(sx - facingSign * r * 0.5f, y - r * 1.42f, sx - facingSign * r * 0.1f, y - r * 1.25f); close() }
        drawPath(plume, Color(0xFF38BDF8)); drawPath(plume, MobInk, style = Stroke(1.8f))
        drawRoundRect(Color(0xFF0F172A), Offset(sx - r * 0.48f, y - r * 0.34f), Size(r * 0.96f, r * 0.22f), CornerRadius(4f))
    } else {
        drawRoundRect(Color(0xFF475569), Offset(sx - r * 0.72f, y - r * 0.88f), Size(r * 1.44f, r * 0.52f), CornerRadius(r * 0.26f))
    }
    drawFaceEyes(sx, y - r * 0.22f, r * 0.86f, Color(0xFF38BDF8), angry = true)
}

private fun DrawScope.drawSapperBomber(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
) {
    val flashDanger = sin(worldTime * 16f) > 0f && e.flash <= 0f
    drawLegs(sx, y, r, stride * 1.2f, Color(0xFF475569))
    // Banded wooden powder barrel
    val kegColor = if (flashDanger) Color(0xFFEF4444) else base
    drawRoundRect(Brush.horizontalGradient(listOf(kegColor.shade(0.75f), kegColor, kegColor.tint(0.3f)), sx - r, sx + r), Offset(sx - r * 0.88f, y - r * 0.78f), Size(r * 1.76f, r * 1.42f), CornerRadius(r * 0.36f))
    drawRect(Color(0xFF1E293B), Offset(sx - r * 0.88f, y - r * 0.46f), Size(r * 1.76f, r * 0.16f))
    drawRect(Color(0xFF1E293B), Offset(sx - r * 0.88f, y + r * 0.24f), Size(r * 1.76f, r * 0.16f))
    drawRoundRect(MobInk, Offset(sx - r * 0.88f, y - r * 0.78f), Size(r * 1.76f, r * 1.42f), CornerRadius(r * 0.36f), style = Stroke(2.6f))
    // Sizzling fuse
    drawLine(Color(0xFF78350F), Offset(sx, y - r * 0.78f), Offset(sx + r * 0.26f, y - r * 1.12f), 4f, StrokeCap.Round)
    drawCircle(Color(0xFFF97316), radius = r * 0.26f, center = Offset(sx + r * 0.28f, y - r * 1.16f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.14f, center = Offset(sx + r * 0.28f, y - r * 1.16f))
    drawFaceEyes(sx, y - r * 0.10f, r * 0.88f, Color(0xFFFDE047), angry = true)
}

private fun DrawScope.drawSandWyrm(
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
    id: Int,
    facingSign: Float,
) {
    // Segmented armored wyrm coils trailing behind
    for (seg in 3 downTo 1) {
        val wiggle = sin(worldTime * 11f + id + seg * 1.1f) * r * 0.28f
        val segR = r * (0.90f - seg * 0.14f)
        val cx = sx - facingSign * seg * r * 0.48f + wiggle
        val cy = y - seg * r * 0.12f
        drawCircle(dark.shade(1f - seg * 0.1f), radius = segR, center = Offset(cx, cy))
        drawCircle(MobInk, radius = segR, center = Offset(cx, cy), style = Stroke(2.2f))
    }
    // Armored head + ringed toothed maw
    drawCircle(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y - r * 0.2f), r), radius = r * 0.96f, center = Offset(sx, y))
    drawCircle(MobInk, radius = r * 0.96f, center = Offset(sx, y), style = Stroke(2.6f))
    drawCircle(Color(0xFF450A0A), radius = r * 0.46f, center = Offset(sx, y + r * 0.18f))
    for (t in 0 until 6) {
        val a = t * (PI.toFloat() / 3f)
        drawCircle(Color.White, radius = r * 0.10f, center = Offset(sx + cos(a) * r * 0.40f, y + r * 0.18f + sin(a) * r * 0.40f))
    }
    drawFaceEyes(sx, y - r * 0.34f, r * 0.9f, Color(0xFFFF4D6D), angry = true)
}

private fun DrawScope.drawHoundBeast(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    facingSign: Float,
    worldTime: Float,
) {
    val wag = sin(worldTime * 14f + e.id) * r * 0.24f
    // Bushy tail
    val tail = Path().apply {
        moveTo(sx - facingSign * r * 0.56f, y)
        quadraticTo(sx - facingSign * r * 1.25f, y - r * 0.42f + wag, sx - facingSign * r * 1.08f, y + r * 0.20f + wag)
        close()
    }
    drawPath(tail, if (e.def.id == "magma_hound") Color(0xFFFF6B35) else light)
    drawPath(tail, MobInk, style = Stroke(2f))
    drawLegs(sx, y, r, stride * 1.3f, dark)
    // Wolf/hound head + snout + pointy ears
    val earL = Path().apply { moveTo(sx - r * 0.56f, y - r * 0.38f); lineTo(sx - r * 0.66f, y - r * 1.10f); lineTo(sx - r * 0.16f, y - r * 0.64f); close() }
    val earR = Path().apply { moveTo(sx + r * 0.56f, y - r * 0.38f); lineTo(sx + r * 0.66f, y - r * 1.10f); lineTo(sx + r * 0.16f, y - r * 0.64f); close() }
    drawPath(earL, dark); drawPath(earL, MobInk, style = Stroke(2f))
    drawPath(earR, dark); drawPath(earR, MobInk, style = Stroke(2f))
    drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx, y - r * 0.2f), r * 1.1f), Offset(sx - r * 0.88f, y - r * 0.72f), Size(r * 1.76f, r * 1.36f))
    drawOval(MobInk, Offset(sx - r * 0.88f, y - r * 0.72f), Size(r * 1.76f, r * 1.36f), style = Stroke(2.5f))
    // Snout & nose
    drawOval(light, Offset(sx - r * 0.36f, y + r * 0.04f), Size(r * 0.72f, r * 0.42f))
    drawCircle(MobInk, radius = r * 0.12f, center = Offset(sx, y + r * 0.16f))
    drawFaceEyes(sx, y - r * 0.22f, r * 0.9f, if (e.def.id == "magma_hound") Color(0xFFFDE047) else Color(0xFFEF4444), angry = true)
}

private fun DrawScope.drawGoldenGoblin(
    e: Enemy,
    sx: Float,
    sy: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    facingSign: Float,
    worldTime: Float,
) {
    val pulse = 1.0f + sin(worldTime * 10f) * 0.08f
    drawOval(
        color = Color(0xFFFFD43B).copy(alpha = 0.88f),
        topLeft = Offset(sx - r * 1.28f * pulse, sy - r * 0.34f * pulse),
        size = Size(r * 2.56f * pulse, r * 0.68f * pulse),
        style = Stroke(3.2f),
    )
    drawLegs(sx, y, r, stride * 1.35f, Color(0xFF15803D))
    // Bulging golden treasure sack on back
    drawCircle(Color(0xFFD97706), radius = r * 0.74f, center = Offset(sx - facingSign * r * 0.48f, y - r * 0.18f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.24f, center = Offset(sx - facingSign * r * 0.54f, y - r * 0.42f))
    drawCircle(MobInk, radius = r * 0.74f, center = Offset(sx - facingSign * r * 0.48f, y - r * 0.18f), style = Stroke(2.4f))

    // Long pointed goblin ears
    val earL = Path().apply { moveTo(sx - r * 0.56f, y - r * 0.26f); lineTo(sx - r * 1.26f, y - r * 0.70f); lineTo(sx - r * 0.32f, y - r * 0.56f); close() }
    val earR = Path().apply { moveTo(sx + r * 0.56f, y - r * 0.26f); lineTo(sx + r * 1.26f, y - r * 0.70f); lineTo(sx + r * 0.32f, y - r * 0.56f); close() }
    drawPath(earL, Color(0xFF4ADE80)); drawPath(earL, MobInk, style = Stroke(2.2f))
    drawPath(earR, Color(0xFF4ADE80)); drawPath(earR, MobInk, style = Stroke(2.2f))
    // Tunic & golden goblin head
    drawOval(Brush.radialGradient(listOf(Color(0xFFFEF08A), base, dark), Offset(sx - r * 0.2f, y - r * 0.25f), r * 1.1f), Offset(sx - r * 0.84f, y - r * 0.80f), Size(r * 1.68f, r * 1.50f))
    drawOval(MobInk, Offset(sx - r * 0.84f, y - r * 0.80f), Size(r * 1.68f, r * 1.50f), style = Stroke(2.6f))
    drawFaceEyes(sx, y - r * 0.18f, r * 0.9f, Color(0xFF0A0D1C), angry = true)
}

private fun DrawScope.drawDetailedBoss(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    stride: Float,
    worldTime: Float,
) {
    val pulse = 1f + sin(worldTime * 4f) * 0.04f
    val br = r * pulse
    val bossBrush = Brush.radialGradient(
        colors = listOf(light, base, dark),
        center = Offset(sx - br * 0.28f, y - br * 0.30f),
        radius = br * 1.25f,
    )
    drawLegs(sx, y + br * 0.10f, br, stride * 0.65f, dark.shade(0.72f))

    when (e.def.id) {
        "boss_wyrm" -> {
            val wingFlap = sin(worldTime * 8f) * br * 0.24f
            for (side in listOf(-1f, 1f)) {
                val wing = Path().apply {
                    moveTo(sx + side * br * 0.55f, y - br * 0.22f)
                    lineTo(sx + side * br * 1.65f, y - br * 0.88f + wingFlap)
                    lineTo(sx + side * br * 1.25f, y + br * 0.38f)
                    lineTo(sx + side * br * 0.72f, y + br * 0.16f)
                    close()
                }
                drawPath(wing, Color(0xFFEA580C)); drawPath(wing, MobInk, style = Stroke(3f))
            }
            drawOval(bossBrush, Offset(sx - br * 1.0f, y - br * 0.94f), Size(br * 2.0f, br * 1.84f))
            drawCircle(Color(0xFFFDE047).copy(alpha = 0.55f), radius = br * 0.42f, center = Offset(sx, y + br * 0.14f))
            drawOval(MobInk, Offset(sx - br * 1.0f, y - br * 0.94f), Size(br * 2.0f, br * 1.84f), style = Stroke(4f))
            val hornL = Path().apply { moveTo(sx - br * 0.45f, y - br * 0.7f); lineTo(sx - br * 0.98f, y - br * 1.58f); lineTo(sx - br * 0.12f, y - br * 0.85f); close() }
            val hornR = Path().apply { moveTo(sx + br * 0.45f, y - br * 0.7f); lineTo(sx + br * 0.98f, y - br * 1.58f); lineTo(sx + br * 0.12f, y - br * 0.85f); close() }
            drawPath(hornL, Color(0xFFFDE047)); drawPath(hornL, MobInk, style = Stroke(3f))
            drawPath(hornR, Color(0xFFFDE047)); drawPath(hornR, MobInk, style = Stroke(3f))
        }

        "boss_titan" -> {
            // Floating giant glacier fists
            for (side in listOf(-1f, 1f)) {
                drawRoundRect(Color(0xFF0284C7), Offset(sx + side * br * 1.24f - br * 0.28f, y - br * 0.10f + side * stride * 0.5f), Size(br * 0.56f, br * 0.62f), CornerRadius(br * 0.16f))
                drawRoundRect(MobInk, Offset(sx + side * br * 1.24f - br * 0.28f, y - br * 0.10f + side * stride * 0.5f), Size(br * 0.56f, br * 0.62f), CornerRadius(br * 0.16f), style = Stroke(3f))
            }
            drawRoundRect(bossBrush, Offset(sx - br * 1.04f, y - br * 0.98f), Size(br * 2.08f, br * 1.92f), CornerRadius(br * 0.30f))
            drawRoundRect(Color(0xFFE0F2FE).copy(alpha = 0.4f), Offset(sx - br * 0.8f, y - br * 0.8f), Size(br * 1.6f, br * 0.45f), CornerRadius(br * 0.15f))
            drawRoundRect(MobInk, Offset(sx - br * 1.04f, y - br * 0.98f), Size(br * 2.08f, br * 1.92f), CornerRadius(br * 0.30f), style = Stroke(4f))
            val spire = Path().apply {
                moveTo(sx - br * 0.65f, y - br * 0.95f)
                lineTo(sx - br * 0.45f, y - br * 1.48f)
                lineTo(sx - br * 0.15f, y - br * 1.02f)
                lineTo(sx, y - br * 1.62f)
                lineTo(sx + br * 0.15f, y - br * 1.02f)
                lineTo(sx + br * 0.45f, y - br * 1.48f)
                lineTo(sx + br * 0.65f, y - br * 0.95f)
                close()
            }
            drawPath(spire, Color(0xFFBAE6FD)); drawPath(spire, MobInk, style = Stroke(3f))
        }

        "boss_overlord" -> {
            drawLine(Color(0xFF2CE8F5), Offset(sx - br * 0.5f, y - br * 0.85f), Offset(sx - br * 0.72f, y - br * 1.52f), 5f, StrokeCap.Round)
            drawLine(Color(0xFF2CE8F5), Offset(sx + br * 0.5f, y - br * 0.85f), Offset(sx + br * 0.72f, y - br * 1.52f), 5f, StrokeCap.Round)
            drawCircle(Color(0xFF2CE8F5), radius = br * 0.14f, center = Offset(sx - br * 0.72f, y - br * 1.52f))
            drawCircle(Color(0xFF2CE8F5), radius = br * 0.14f, center = Offset(sx + br * 0.72f, y - br * 1.52f))
            drawOval(bossBrush, Offset(sx - br * 1.04f, y - br * 0.92f), Size(br * 2.08f, br * 1.84f))
            drawOval(MobInk, Offset(sx - br * 1.04f, y - br * 0.92f), Size(br * 2.08f, br * 1.84f), style = Stroke(4f))
            drawRoundRect(Color(0xFF0F172A), Offset(sx - br * 0.68f, y - br * 0.36f), Size(br * 1.36f, br * 0.36f), CornerRadius(10f))
            drawRoundRect(Color(0xFF2CE8F5), Offset(sx - br * 0.68f, y - br * 0.36f), Size(br * 1.36f, br * 0.36f), CornerRadius(10f), style = Stroke(2.5f))
        }

        else -> {
            drawOval(bossBrush, Offset(sx - br * 1.06f, y - br * 0.92f), Size(br * 2.12f, br * 1.84f))
            drawCircle(Color(0xFFFF6B35).copy(alpha = 0.55f), radius = br * 0.46f, center = Offset(sx, y + br * 0.08f))
            drawCircle(Color(0xFFFDE047).copy(alpha = 0.45f), radius = br * 0.22f, center = Offset(sx - br * 0.12f, y))
            drawOval(MobInk, Offset(sx - br * 1.06f, y - br * 0.92f), Size(br * 2.12f, br * 1.84f), style = Stroke(4f))

            val crown = Path().apply {
                moveTo(sx - br * 0.56f, y - br * 0.72f)
                lineTo(sx - br * 0.66f, y - br * 1.38f)
                lineTo(sx - br * 0.24f, y - br * 1.00f)
                lineTo(sx, y - br * 1.52f)
                lineTo(sx + br * 0.24f, y - br * 1.00f)
                lineTo(sx + br * 0.66f, y - br * 1.38f)
                lineTo(sx + br * 0.56f, y - br * 0.72f)
                close()
            }
            drawPath(crown, Color(0xFFFFD43B))
            drawPath(crown, MobInk, style = Stroke(3.2f, join = StrokeJoin.Round))
            drawCircle(Color(0xFFFF4D6D), radius = br * 0.09f, center = Offset(sx, y - br * 1.04f))
            drawCircle(Color(0xFF38BDF8), radius = br * 0.07f, center = Offset(sx - br * 0.36f, y - br * 0.94f))
            drawCircle(Color(0xFF38BDF8), radius = br * 0.07f, center = Offset(sx + br * 0.36f, y - br * 0.94f))
        }
    }
    drawFaceEyes(sx, y - br * 0.16f, br, if (e.def.id == "boss_overlord") Color(0xFF2CE8F5) else Color(0xFFFDE047), angry = true)
}

private fun DrawScope.drawFaceEyes(
    sx: Float,
    eyeY: Float,
    r: Float,
    eyeColor: Color,
    angry: Boolean,
) {
    val er = (r * 0.15f).coerceAtLeast(2.4f)
    drawCircle(eyeColor, radius = er, center = Offset(sx - r * 0.28f, eyeY))
    drawCircle(eyeColor, radius = er, center = Offset(sx + r * 0.28f, eyeY))
    drawCircle(Color.White.copy(alpha = 0.75f), radius = er * 0.36f, center = Offset(sx - r * 0.31f, eyeY - er * 0.25f))
    drawCircle(Color.White.copy(alpha = 0.75f), radius = er * 0.36f, center = Offset(sx + r * 0.25f, eyeY - er * 0.25f))
    if (angry) {
        val browW = (r * 0.10f).coerceAtLeast(2f)
        drawLine(MobInk, Offset(sx - r * 0.46f, eyeY - r * 0.22f), Offset(sx - r * 0.12f, eyeY - r * 0.08f), browW, StrokeCap.Round)
        drawLine(MobInk, Offset(sx + r * 0.46f, eyeY - r * 0.22f), Offset(sx + r * 0.12f, eyeY - r * 0.08f), browW, StrokeCap.Round)
    }
}
