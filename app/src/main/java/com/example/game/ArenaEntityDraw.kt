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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Ink = Color(0xFF0C0F21)
private val EyeDark = Color(0xFF0A0D1C)
private val ShieldCyan = Color(0xFF38BDF8)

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

internal fun DrawScope.drawHero(
    engine: GameEngine,
    cx: Float,
    cy: Float,
    baseU: Float,
) {
    val u = if (engine.giantTimer > 0f) baseU * 1.24f else baseU
    val h = engine.hero
    val jumpOffset = engine.jumpY * baseU * 0.72f
    val bob = if (engine.jumpY <= 0.01f) sin(engine.walkPhase * 2f) * u * 0.07f else 0f
    val drawY = cy - u * 0.40f - jumpOffset + bob

    // 2.5D ground contact shadow
    val shadowScale = (1f - engine.jumpY * 0.16f).coerceIn(0.45f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.42f * shadowScale),
        topLeft = Offset(cx - u * 0.80f * shadowScale, cy - u * 0.06f),
        size = Size(u * 1.60f * shadowScale, u * 0.44f * shadowScale),
    )

    if (engine.frenzyTimer > 0f) {
        val pulse = 1.0f + sin(engine.worldTime * 12f) * 0.10f
        drawOval(
            color = Color(0xFFF59E0B).copy(alpha = 0.65f),
            topLeft = Offset(cx - u * 1.12f * pulse, cy - u * 0.24f * pulse),
            size = Size(u * 2.24f * pulse, u * 0.64f * pulse),
            style = Stroke(3.2f),
        )
    }
    if (engine.giantTimer > 0f) {
        drawCircle(
            color = Color(0xFFC084FC).copy(alpha = 0.22f),
            radius = u * 1.18f,
            center = Offset(cx, drawY - u * 0.15f),
        )
    }

    val hurting = engine.hurtTimer > 0f && engine.dashTimer <= 0f
    val flashWhite = hurting && ((engine.worldTime * 18f).toInt() % 2 == 0)

    val facingX = sin(engine.playerFacing)
    val bodyColor = if (flashWhite) Color.White else Color(h.bodyColor)
    val shadeColor = if (flashWhite) Color(0xFFE2E8F0) else Color(h.shadeColor)
    val highlightColor = if (flashWhite) Color.White else bodyColor.tint(0.38f)
    val accentColor = Color(h.accentColor)

    // Animated boots with cel-shaded soles
    val legSwing = sin(engine.walkPhase) * u * 0.24f
    drawOval(shadeColor.shade(0.75f), Offset(cx - u * 0.42f + legSwing, drawY + u * 0.34f), Size(u * 0.36f, u * 0.24f))
    drawOval(Ink, Offset(cx - u * 0.42f + legSwing, drawY + u * 0.34f), Size(u * 0.36f, u * 0.24f), style = Stroke(2.2f))
    drawOval(shadeColor.shade(0.75f), Offset(cx + u * 0.06f - legSwing, drawY + u * 0.34f), Size(u * 0.36f, u * 0.24f))
    drawOval(Ink, Offset(cx + u * 0.06f - legSwing, drawY + u * 0.34f), Size(u * 0.36f, u * 0.24f), style = Stroke(2.2f))

    // Swinging gloved hands
    val handBob = cos(engine.walkPhase) * u * 0.12f
    drawCircle(shadeColor, radius = u * 0.16f, center = Offset(cx - u * 0.70f, drawY + u * 0.10f + handBob))
    drawCircle(Ink, radius = u * 0.16f, center = Offset(cx - u * 0.70f, drawY + u * 0.10f + handBob), style = Stroke(2.2f))
    drawCircle(shadeColor, radius = u * 0.16f, center = Offset(cx + u * 0.70f, drawY + u * 0.10f - handBob))
    drawCircle(Ink, radius = u * 0.16f, center = Offset(cx + u * 0.70f, drawY + u * 0.10f - handBob), style = Stroke(2.2f))

    when (h) {
        HeroType.SPUD -> {
            val tailFlutter = sin(engine.worldTime * 11f) * u * 0.08f
            val tailDir = if (facingX >= 0f) -1f else 1f
            // Fluttering bandana tails
            val tail1 = Path().apply {
                moveTo(cx + tailDir * u * 0.56f, drawY - u * 0.34f)
                lineTo(cx + tailDir * u * 0.98f, drawY - u * 0.44f + tailFlutter)
                lineTo(cx + tailDir * u * 0.88f, drawY - u * 0.22f + tailFlutter)
                close()
            }
            drawPath(tail1, accentColor.shade(0.82f))
            drawPath(tail1, Ink, style = Stroke(2f))

            // 3D radial shaded potato torso/head
            val bodyBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.22f, drawY - u * 0.36f),
                radius = u * 0.95f,
            )
            drawOval(bodyBrush, Offset(cx - u * 0.64f, drawY - u * 0.74f), Size(u * 1.28f, u * 1.18f))
            // Potato speckles
            drawCircle(shadeColor.shade(0.75f), radius = u * 0.05f, center = Offset(cx - u * 0.38f, drawY + u * 0.14f))
            drawCircle(shadeColor.shade(0.75f), radius = u * 0.04f, center = Offset(cx + u * 0.34f, drawY + u * 0.20f))
            drawOval(Ink, Offset(cx - u * 0.64f, drawY - u * 0.74f), Size(u * 1.28f, u * 1.18f), style = Stroke(3f))

            // Bandana + knot
            drawRoundRect(accentColor, Offset(cx - u * 0.61f, drawY - u * 0.44f), Size(u * 1.22f, u * 0.23f), CornerRadius(u * 0.1f))
            drawRoundRect(Ink, Offset(cx - u * 0.61f, drawY - u * 0.44f), Size(u * 1.22f, u * 0.23f), CornerRadius(u * 0.1f), style = Stroke(2.2f))
            // Specular gleam
            drawOval(Color.White.copy(alpha = 0.28f), Offset(cx - u * 0.40f, drawY - u * 0.64f), Size(u * 0.36f, u * 0.14f))

            // Sprout stem & two-tone leaf
            drawLine(Color(0xFF15803D), Offset(cx, drawY - u * 0.72f), Offset(cx + u * 0.04f, drawY - u * 0.92f), 4f, StrokeCap.Round)
            val leafPath = Path().apply {
                moveTo(cx + u * 0.02f, drawY - u * 0.88f)
                quadraticTo(cx + u * 0.46f, drawY - u * 1.26f, cx + u * 0.16f, drawY - u * 1.34f)
                quadraticTo(cx - u * 0.18f, drawY - u * 1.16f, cx + u * 0.02f, drawY - u * 0.88f)
            }
            drawPath(leafPath, Color(0xFF4ADE80))
            drawPath(leafPath, Ink, style = Stroke(2.2f))
            drawLine(Color(0xFF166534), Offset(cx + u * 0.03f, drawY - u * 0.92f), Offset(cx + u * 0.16f, drawY - u * 1.22f), 2f)
        }

        HeroType.CALCIUM -> {
            // Ribcage chest plate under skull
            drawRoundRect(shadeColor.shade(0.75f), Offset(cx - u * 0.42f, drawY + u * 0.08f), Size(u * 0.84f, u * 0.34f), CornerRadius(u * 0.12f))
            drawLine(bodyColor, Offset(cx - u * 0.26f, drawY + u * 0.18f), Offset(cx + u * 0.26f, drawY + u * 0.18f), 3.2f, StrokeCap.Round)
            drawLine(bodyColor, Offset(cx - u * 0.22f, drawY + u * 0.29f), Offset(cx + u * 0.22f, drawY + u * 0.29f), 3.2f, StrokeCap.Round)

            // Trailing headband ribbon
            val ribbonFlutter = sin(engine.worldTime * 14f) * u * 0.09f
            val tailDir = if (facingX >= 0f) -1f else 1f
            val rib = Path().apply {
                moveTo(cx + tailDir * u * 0.56f, drawY - u * 0.42f)
                lineTo(cx + tailDir * u * 1.05f, drawY - u * 0.52f + ribbonFlutter)
                lineTo(cx + tailDir * u * 0.92f, drawY - u * 0.26f + ribbonFlutter)
                close()
            }
            drawPath(rib, accentColor)
            drawPath(rib, Ink, style = Stroke(2f))

            // 3D Skull cranium + jaw
            val skullBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.18f, drawY - u * 0.36f),
                radius = u * 0.85f,
            )
            drawRoundRect(shadeColor, Offset(cx - u * 0.34f, drawY - u * 0.02f), Size(u * 0.68f, u * 0.32f), CornerRadius(u * 0.12f))
            drawRoundRect(Ink, Offset(cx - u * 0.34f, drawY - u * 0.02f), Size(u * 0.68f, u * 0.32f), CornerRadius(u * 0.12f), style = Stroke(2.4f))
            drawCircle(skullBrush, radius = u * 0.58f, center = Offset(cx, drawY - u * 0.24f))
            drawCircle(Ink, radius = u * 0.58f, center = Offset(cx, drawY - u * 0.24f), style = Stroke(3f))

            // Teeth seams
            for (t in -1..1) {
                drawLine(Ink, Offset(cx + t * u * 0.12f, drawY + u * 0.12f), Offset(cx + t * u * 0.12f, drawY + u * 0.28f), 2f)
            }
            // Headband
            drawRoundRect(accentColor, Offset(cx - u * 0.58f, drawY - u * 0.52f), Size(u * 1.16f, u * 0.21f), CornerRadius(u * 0.08f))
            drawRoundRect(Ink, Offset(cx - u * 0.58f, drawY - u * 0.52f), Size(u * 1.16f, u * 0.21f), CornerRadius(u * 0.08f), style = Stroke(2.2f))
        }

        HeroType.MEGACHAD -> {
            // Heavy armored pauldrons
            drawRoundRect(shadeColor, Offset(cx - u * 0.86f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f))
            drawRoundRect(Ink, Offset(cx - u * 0.86f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f), style = Stroke(2.4f))
            drawRoundRect(shadeColor, Offset(cx + u * 0.52f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f))
            drawRoundRect(Ink, Offset(cx + u * 0.52f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f), style = Stroke(2.4f))

            // Chiseled 2.5D monolith body
            val chadBrush = Brush.verticalGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                startY = drawY - u * 0.84f,
                endY = drawY + u * 0.44f,
            )
            drawRoundRect(chadBrush, Offset(cx - u * 0.66f, drawY - u * 0.84f), Size(u * 1.32f, u * 1.26f), CornerRadius(u * 0.20f))
            // Chiseled chin shadow + chest reactor core
            drawRoundRect(shadeColor.shade(0.75f), Offset(cx - u * 0.52f, drawY + u * 0.06f), Size(u * 1.04f, u * 0.34f), CornerRadius(u * 0.12f))
            drawCircle(accentColor, radius = u * 0.13f, center = Offset(cx, drawY + u * 0.24f))
            drawRoundRect(Ink, Offset(cx - u * 0.66f, drawY - u * 0.84f), Size(u * 1.32f, u * 1.26f), CornerRadius(u * 0.20f), style = Stroke(3.2f))

            // Glowing cybernetic brow band
            drawRoundRect(accentColor, Offset(cx - u * 0.62f, drawY - u * 0.58f), Size(u * 1.24f, u * 0.22f), CornerRadius(u * 0.07f))
            drawRoundRect(Ink, Offset(cx - u * 0.62f, drawY - u * 0.58f), Size(u * 1.24f, u * 0.22f), CornerRadius(u * 0.07f), style = Stroke(2f))
        }

        HeroType.FOX -> {
            val tailDir = if (facingX >= 0f) -1f else 1f
            val tailWag = sin(engine.worldTime * 8f) * u * 0.10f
            // Fluffy kitsune tail with cream tip
            val tail = Path().apply {
                moveTo(cx + tailDir * u * 0.35f, drawY + u * 0.14f)
                quadraticTo(cx + tailDir * u * 1.10f, drawY - u * 0.38f + tailWag, cx + tailDir * u * 0.96f, drawY + u * 0.18f + tailWag)
                quadraticTo(cx + tailDir * u * 0.65f, drawY + u * 0.38f, cx + tailDir * u * 0.35f, drawY + u * 0.14f)
                close()
            }
            drawPath(tail, bodyColor)
            drawPath(tail, Ink, style = Stroke(2.4f))
            drawOval(accentColor, Offset(cx + tailDir * u * 0.90f - u * 0.14f, drawY - u * 0.08f + tailWag), Size(u * 0.28f, u * 0.24f))

            // Pointy ears with dark inner triangles
            val leftEar = Path().apply {
                moveTo(cx - u * 0.54f, drawY - u * 0.42f)
                lineTo(cx - u * 0.40f, drawY - u * 1.14f)
                lineTo(cx - u * 0.06f, drawY - u * 0.64f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + u * 0.54f, drawY - u * 0.42f)
                lineTo(cx + u * 0.40f, drawY - u * 1.14f)
                lineTo(cx + u * 0.06f, drawY - u * 0.64f)
                close()
            }
            drawPath(leftEar, bodyColor); drawPath(leftEar, Ink, style = Stroke(2.6f))
            drawPath(rightEar, bodyColor); drawPath(rightEar, Ink, style = Stroke(2.6f))
            drawCircle(Color(0xFF431407), radius = u * 0.10f, center = Offset(cx - u * 0.34f, drawY - u * 0.78f))
            drawCircle(Color(0xFF431407), radius = u * 0.10f, center = Offset(cx + u * 0.34f, drawY - u * 0.78f))

            // Shaded fox head + cheek tufts
            val foxBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.18f, drawY - u * 0.38f),
                radius = u * 0.85f,
            )
            drawOval(foxBrush, Offset(cx - u * 0.62f, drawY - u * 0.70f), Size(u * 1.24f, u * 1.06f))
            drawOval(Ink, Offset(cx - u * 0.62f, drawY - u * 0.70f), Size(u * 1.24f, u * 1.06f), style = Stroke(3f))

            // Cream muzzle + cute nose + ninja scarf
            val shift = facingX * u * 0.10f
            drawOval(accentColor, Offset(cx - u * 0.36f + shift, drawY - u * 0.04f), Size(u * 0.72f, u * 0.36f))
            drawCircle(Ink, radius = u * 0.08f, center = Offset(cx + shift, drawY + u * 0.06f))
            drawRoundRect(Color(0xFFEF4444), Offset(cx - u * 0.48f, drawY + u * 0.24f), Size(u * 0.96f, u * 0.16f), CornerRadius(u * 0.08f))
            drawRoundRect(Ink, Offset(cx - u * 0.48f, drawY + u * 0.24f), Size(u * 0.96f, u * 0.16f), CornerRadius(u * 0.08f), style = Stroke(2f))
        }

        HeroType.AMOG -> {
            val capeWave = sin(engine.worldTime * 7f) * u * 0.06f
            // Billowing jagged vampire cape
            val cape = Path().apply {
                moveTo(cx - u * 0.78f, drawY - u * 0.82f)
                lineTo(cx, drawY - u * 0.40f)
                lineTo(cx + u * 0.78f, drawY - u * 0.82f)
                lineTo(cx + u * 0.68f, drawY + u * 0.44f + capeWave)
                lineTo(cx + u * 0.22f, drawY + u * 0.32f - capeWave)
                lineTo(cx, drawY + u * 0.48f + capeWave)
                lineTo(cx - u * 0.22f, drawY + u * 0.32f - capeWave)
                lineTo(cx - u * 0.68f, drawY + u * 0.44f + capeWave)
                close()
            }
            drawPath(cape, shadeColor)
            drawPath(cape, accentColor, style = Stroke(2.6f, join = StrokeJoin.Round))

            // 3D Violet cowl hood
            val hoodBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.18f, drawY - u * 0.36f),
                radius = u * 0.88f,
            )
            drawRoundRect(hoodBrush, Offset(cx - u * 0.56f, drawY - u * 0.70f), Size(u * 1.12f, u * 1.08f), CornerRadius(u * 0.46f))
            drawRoundRect(Ink, Offset(cx - u * 0.56f, drawY - u * 0.70f), Size(u * 1.12f, u * 1.08f), CornerRadius(u * 0.46f), style = Stroke(3f))

            // Dark visor cowl + vampire fangs
            val visorShift = facingX * u * 0.08f
            drawRoundRect(Color(0xFF170F29), Offset(cx - u * 0.38f + visorShift, drawY - u * 0.36f), Size(u * 0.76f, u * 0.26f), CornerRadius(u * 0.12f))
            drawRoundRect(accentColor.copy(alpha = 0.75f), Offset(cx - u * 0.38f + visorShift, drawY - u * 0.36f), Size(u * 0.76f, u * 0.26f), CornerRadius(u * 0.12f), style = Stroke(1.8f))
            // Tiny white fangs
            val fangL = Path().apply {
                moveTo(cx - u * 0.14f + visorShift, drawY + u * 0.06f)
                lineTo(cx - u * 0.10f + visorShift, drawY + u * 0.20f)
                lineTo(cx - u * 0.04f + visorShift, drawY + u * 0.06f)
                close()
            }
            val fangR = Path().apply {
                moveTo(cx + u * 0.04f + visorShift, drawY + u * 0.06f)
                lineTo(cx + u * 0.10f + visorShift, drawY + u * 0.20f)
                lineTo(cx + u * 0.14f + visorShift, drawY + u * 0.06f)
                close()
            }
            drawPath(fangL, Color.White)
            drawPath(fangR, Color.White)
        }
    }

    // Expressive hero eyes & determined brows
    val eyeShift = facingX * u * 0.13f
    val eyeY = drawY - u * 0.22f
    when (h) {
        HeroType.AMOG -> {
            drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.38f), radius = u * 0.16f, center = Offset(cx - u * 0.18f + eyeShift, eyeY))
            drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.38f), radius = u * 0.16f, center = Offset(cx + u * 0.18f + eyeShift, eyeY))
            drawCircle(Color(0xFFFF4D6D), radius = u * 0.09f, center = Offset(cx - u * 0.18f + eyeShift, eyeY))
            drawCircle(Color(0xFFFF4D6D), radius = u * 0.09f, center = Offset(cx + u * 0.18f + eyeShift, eyeY))
        }
        HeroType.CALCIUM -> {
            drawCircle(EyeDark, radius = u * 0.13f, center = Offset(cx - u * 0.19f + eyeShift, eyeY))
            drawCircle(EyeDark, radius = u * 0.13f, center = Offset(cx + u * 0.19f + eyeShift, eyeY))
            drawCircle(Color(0xFFEF4444), radius = u * 0.055f, center = Offset(cx - u * 0.19f + eyeShift, eyeY))
            drawCircle(Color(0xFFEF4444), radius = u * 0.055f, center = Offset(cx + u * 0.19f + eyeShift, eyeY))
        }
        else -> {
            drawCircle(EyeDark, radius = u * 0.11f, center = Offset(cx - u * 0.19f + eyeShift, eyeY))
            drawCircle(EyeDark, radius = u * 0.11f, center = Offset(cx + u * 0.19f + eyeShift, eyeY))
            drawCircle(Color.White, radius = u * 0.045f, center = Offset(cx - u * 0.22f + eyeShift, eyeY - u * 0.03f))
            drawCircle(Color.White, radius = u * 0.045f, center = Offset(cx + u * 0.16f + eyeShift, eyeY - u * 0.03f))
        }
    }

    // Active dash afterimage ghosts & shock ring
    if (engine.dashTimer > 0f) {
        val backX = -engine.dashDirX * u * 0.85f
        val backY = -engine.dashDirZ * u * 0.60f
        drawCircle(
            color = ShieldCyan.copy(alpha = 0.22f),
            radius = u * 0.64f,
            center = Offset(cx + backX * 1.8f, drawY - u * 0.16f + backY * 1.8f),
        )
        drawCircle(
            color = ShieldCyan.copy(alpha = 0.36f),
            radius = u * 0.72f,
            center = Offset(cx + backX * 0.9f, drawY - u * 0.16f + backY * 0.9f),
        )
        drawCircle(
            color = ShieldCyan.copy(alpha = 0.72f),
            radius = u * 0.96f,
            center = Offset(cx, drawY - u * 0.16f),
            style = Stroke(width = 4.2f),
        )
    }

    // Glowing Bubble Shield
    if (engine.shield > 0) {
        val pulse = 1f + sin(engine.worldTime * 5f) * 0.06f
        val r = u * 1.02f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, ShieldCyan.copy(alpha = 0.18f), ShieldCyan.copy(alpha = 0.58f)),
                center = Offset(cx, drawY - u * 0.15f),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, drawY - u * 0.15f),
        )
        drawCircle(
            color = ShieldCyan.copy(alpha = 0.88f),
            radius = r,
            center = Offset(cx, drawY - u * 0.15f),
            style = Stroke(width = 2.8f),
        )
    }
}

internal fun DrawScope.drawWeaponTether(
    hx: Float,
    hy: Float,
    wx: Float,
    wy: Float,
    colorHex: Long,
) {
    drawLine(
        color = Color(colorHex).copy(alpha = 0.30f),
        start = Offset(hx, hy),
        end = Offset(wx, wy),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round,
    )
}

internal fun DrawScope.drawWeaponIconWorld(
    w: WeaponInstance,
    wx: Float,
    wy: Float,
    u: Float,
    worldTime: Float,
) {
    val deg = (w.aimAngle * 180f / PI.toFloat()) - 90f
    val accent = Color(w.type.accentHex)
    val swingBoost = if (w.swingProgress > 0f) sin(w.swingProgress * PI.toFloat()) * 46f else 0f

    // Subtle rarity aura behind T2/T3/T4/EVO weapons
    if (w.rarity != Rarity.COMMON) {
        val glowAlpha = 0.18f + w.rarity.tier * 0.07f
        drawCircle(w.rarity.color.copy(alpha = glowAlpha), radius = u * 0.65f, center = Offset(wx, wy))
        if (w.rarity == Rarity.AWAKENED) {
            drawCircle(w.rarity.color.copy(alpha = 0.75f), radius = u * 0.74f, center = Offset(wx, wy), style = Stroke(2.4f))
        }
    }
    if (w.swingProgress > 0.35f) {
        drawCircle(accent.copy(alpha = w.swingProgress * 0.25f), radius = u * 0.75f, center = Offset(wx, wy), style = Stroke(3f))
    }

    when (w.type) {
        WeaponType.BAT -> {
            withTransform({ rotate(deg + swingBoost, Offset(wx, wy)) }) {
                val batBrush = Brush.horizontalGradient(
                    colors = listOf(accent.tint(0.35f), accent, accent.shade(0.65f)),
                    startX = wx - u * 0.16f,
                    endX = wx + u * 0.16f,
                )
                drawRoundRect(batBrush, Offset(wx - u * 0.16f, wy - u * 0.78f), Size(u * 0.32f, u * 1.18f), CornerRadius(u * 0.15f))
                drawRoundRect(Ink, Offset(wx - u * 0.16f, wy - u * 0.78f), Size(u * 0.32f, u * 1.18f), CornerRadius(u * 0.15f), style = Stroke(2.2f))
                // Metallic spikes/band near barrel top & taped grip
                drawRect(Color(0xFFE2E8F0), Offset(wx - u * 0.16f, wy - u * 0.48f), Size(u * 0.32f, u * 0.12f))
                drawRoundRect(Color(0xFF78350F), Offset(wx - u * 0.09f, wy + u * 0.12f), Size(u * 0.18f, u * 0.36f), CornerRadius(u * 0.06f))
            }
        }

        WeaponType.SLINGSHOT -> {
            withTransform({ rotate(deg, Offset(wx, wy)) }) {
                drawLine(Color(0xFF78350F), Offset(wx, wy + u * 0.30f), Offset(wx, wy - u * 0.06f), 6f, StrokeCap.Round)
                drawLine(Color(0xFF92400E), Offset(wx, wy - u * 0.06f), Offset(wx - u * 0.28f, wy - u * 0.40f), 4.5f, StrokeCap.Round)
                drawLine(Color(0xFF92400E), Offset(wx, wy - u * 0.06f), Offset(wx + u * 0.28f, wy - u * 0.40f), 4.5f, StrokeCap.Round)
                drawLine(accent, Offset(wx - u * 0.28f, wy - u * 0.38f), Offset(wx, wy - u * 0.22f), 2.8f)
                drawLine(accent, Offset(wx + u * 0.28f, wy - u * 0.38f), Offset(wx, wy - u * 0.22f), 2.8f)
                drawCircle(Color(0xFFFEF08A), radius = u * 0.10f, center = Offset(wx, wy - u * 0.22f))
            }
        }

        WeaponType.AURA -> {
            val pulse = 0.88f + sin(worldTime * 8f) * 0.12f
            drawCircle(accent.copy(alpha = 0.25f), radius = u * 0.48f * pulse, center = Offset(wx, wy))
            withTransform({ rotate(worldTime * 120f, Offset(wx, wy)) }) {
                drawCircle(accent, radius = u * 0.34f * pulse, center = Offset(wx, wy), style = Stroke(3f))
                for (k in 0 until 4) {
                    val a = k * (PI.toFloat() / 2f)
                    drawCircle(Color.White, radius = u * 0.07f, center = Offset(wx + cos(a) * u * 0.34f * pulse, wy + sin(a) * u * 0.34f * pulse))
                }
            }
        }

        WeaponType.BOOMERANG -> {
            withTransform({ rotate(worldTime * 420f, Offset(wx, wy)) }) {
                val p = Path().apply {
                    moveTo(wx - u * 0.40f, wy + u * 0.16f)
                    quadraticTo(wx, wy - u * 0.40f, wx + u * 0.42f, wy + u * 0.16f)
                    quadraticTo(wx, wy - u * 0.10f, wx - u * 0.40f, wy + u * 0.16f)
                    close()
                }
                drawPath(p, accent)
                drawPath(p, Ink, style = Stroke(2.2f))
                drawCircle(Color.White, radius = u * 0.07f, center = Offset(wx, wy - u * 0.18f))
            }
        }

        WeaponType.SHOTGUN -> {
            withTransform({ rotate(deg, Offset(wx, wy)) }) {
                drawRoundRect(Color(0xFF334155), Offset(wx - u * 0.15f, wy - u * 0.62f), Size(u * 0.30f, u * 0.94f), CornerRadius(u * 0.06f))
                drawLine(Color(0xFF94A3B8), Offset(wx - u * 0.05f, wy - u * 0.58f), Offset(wx - u * 0.05f, wy - u * 0.10f), 2.5f)
                drawRoundRect(accent, Offset(wx - u * 0.17f, wy - u * 0.08f), Size(u * 0.34f, u * 0.24f), CornerRadius(u * 0.04f))
                drawRoundRect(Color(0xFF78350F), Offset(wx - u * 0.11f, wy + u * 0.14f), Size(u * 0.22f, u * 0.26f), CornerRadius(u * 0.05f))
                drawRoundRect(Ink, Offset(wx - u * 0.15f, wy - u * 0.62f), Size(u * 0.30f, u * 0.94f), CornerRadius(u * 0.06f), style = Stroke(2.2f))
            }
        }

        WeaponType.LIGHTNING -> {
            withTransform({ rotate(deg, Offset(wx, wy)) }) {
                drawLine(Color(0xFF334155), Offset(wx, wy + u * 0.40f), Offset(wx, wy - u * 0.34f), 5f, StrokeCap.Round)
                drawCircle(Color(0xFFF59E0B), radius = u * 0.16f, center = Offset(wx, wy - u * 0.22f))
                drawCircle(accent.copy(alpha = 0.45f), radius = u * 0.28f, center = Offset(wx, wy - u * 0.44f))
                drawCircle(accent, radius = u * 0.19f, center = Offset(wx, wy - u * 0.44f))
                drawCircle(Color.White, radius = u * 0.09f, center = Offset(wx, wy - u * 0.44f))
            }
        }

        WeaponType.FIREWAND -> {
            withTransform({ rotate(deg, Offset(wx, wy)) }) {
                drawLine(Color(0xFF78350F), Offset(wx, wy + u * 0.40f), Offset(wx, wy - u * 0.30f), 5f, StrokeCap.Round)
                drawCircle(accent.copy(alpha = 0.42f), radius = u * 0.30f, center = Offset(wx, wy - u * 0.40f))
                drawCircle(accent, radius = u * 0.21f, center = Offset(wx, wy - u * 0.40f))
                drawCircle(Color(0xFFFDE047), radius = u * 0.11f, center = Offset(wx, wy - u * 0.40f))
            }
        }

        WeaponType.SAW -> {
            withTransform({ rotate(worldTime * 560f, Offset(wx, wy)) }) {
                val r = u * 0.38f
                for (t in 0 until 8) {
                    val a = t * (PI.toFloat() / 4f)
                    drawLine(
                        Color(0xFFCBD5E1),
                        Offset(wx + cos(a) * r * 0.72f, wy + sin(a) * r * 0.72f),
                        Offset(wx + cos(a) * r * 1.32f, wy + sin(a) * r * 1.32f),
                        4.5f,
                    )
                }
                drawCircle(accent, radius = r, center = Offset(wx, wy))
                drawCircle(Color(0xFFEF4444), radius = r * 0.38f, center = Offset(wx, wy))
                drawCircle(Color(0xFF1E293B), radius = r * 0.16f, center = Offset(wx, wy))
                drawCircle(Ink, radius = r, center = Offset(wx, wy), style = Stroke(2.2f))
            }
        }
    }

    if (w.rarity != Rarity.COMMON) {
        drawCircle(w.rarity.color, radius = 4f, center = Offset(wx, wy + u * 0.52f))
        drawCircle(Ink, radius = 4f, center = Offset(wx, wy + u * 0.52f), style = Stroke(1.2f))
    }
}

internal fun DrawScope.drawEnemyEntity(
    e: Enemy,
    sx: Float,
    sy: Float,
    u: Float,
    worldTime: Float,
) {
    val scaleMul = if (e.isElite) 1.18f else 1f
    val r = e.def.radius * u * scaleMul
    val bob = sin(e.walkPhase) * u * 0.08f
    val y = sy - r * 0.58f + bob
    val base = if (e.flash > 0f) Color.White else Color(e.def.bodyHex)
    val dark = if (e.flash > 0f) Color(0xFFE2E8F0) else base.shade(0.62f)
    val light = if (e.flash > 0f) Color.White else base.tint(0.35f)

    // Elite danger aura ring on ground
    if (e.isElite && !e.isBoss) {
        val pulse = 1.0f + sin(worldTime * 7f + e.id) * 0.08f
        drawOval(
            color = Color(0xFFFF4D6D).copy(alpha = 0.78f),
            topLeft = Offset(sx - r * 1.16f * pulse, sy - r * 0.30f * pulse),
            size = Size(r * 2.32f * pulse, r * 0.62f * pulse),
            style = Stroke(width = 3.2f),
        )
    }

    // Foreshortened 2.5D ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.36f),
        topLeft = Offset(sx - r * 0.94f, sy - r * 0.15f),
        size = Size(r * 1.88f, r * 0.46f),
    )

    if (e.isBoss) {
        val pulse = 1f + sin(worldTime * 4f) * 0.04f
        val br = r * pulse
        val bossBrush = Brush.radialGradient(
            colors = listOf(light, base, dark),
            center = Offset(sx - br * 0.28f, y - br * 0.30f),
            radius = br * 1.25f,
        )
        when (e.def.id) {
            "boss_wyrm" -> {
                // Inferno Wyrm: horned dragon skull + flame crest + glowing magma wings
                val wingFlap = sin(worldTime * 8f) * br * 0.22f
                val lw = Path().apply {
                    moveTo(sx - br * 0.6f, y - br * 0.2f)
                    lineTo(sx - br * 1.55f, y - br * 0.75f + wingFlap)
                    lineTo(sx - br * 1.15f, y + br * 0.35f)
                    close()
                }
                val rw = Path().apply {
                    moveTo(sx + br * 0.6f, y - br * 0.2f)
                    lineTo(sx + br * 1.55f, y - br * 0.75f + wingFlap)
                    lineTo(sx + br * 1.15f, y + br * 0.35f)
                    close()
                }
                drawPath(lw, Color(0xFFEA580C)); drawPath(lw, Ink, style = Stroke(3f))
                drawPath(rw, Color(0xFFEA580C)); drawPath(rw, Ink, style = Stroke(3f))
                drawOval(bossBrush, Offset(sx - br * 1.0f, y - br * 0.94f), Size(br * 2.0f, br * 1.84f))
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.55f), radius = br * 0.38f, center = Offset(sx, y + br * 0.14f))
                drawOval(Ink, Offset(sx - br * 1.0f, y - br * 0.94f), Size(br * 2.0f, br * 1.84f), style = Stroke(4f))
                val hornL = Path().apply { moveTo(sx - br * 0.45f, y - br * 0.7f); lineTo(sx - br * 0.95f, y - br * 1.55f); lineTo(sx - br * 0.12f, y - br * 0.85f); close() }
                val hornR = Path().apply { moveTo(sx + br * 0.45f, y - br * 0.7f); lineTo(sx + br * 0.95f, y - br * 1.55f); lineTo(sx + br * 0.12f, y - br * 0.85f); close() }
                drawPath(hornL, Color(0xFFFDE047)); drawPath(hornL, Ink, style = Stroke(3f))
                drawPath(hornR, Color(0xFFFDE047)); drawPath(hornR, Ink, style = Stroke(3f))
            }
            "boss_titan" -> {
                // Frost Titan: monolithic glacial golem + ice crown spikes
                drawRoundRect(bossBrush, Offset(sx - br * 1.04f, y - br * 0.98f), Size(br * 2.08f, br * 1.92f), CornerRadius(br * 0.30f))
                drawRoundRect(Color(0xFFE0F2FE).copy(alpha = 0.35f), Offset(sx - br * 0.8f, y - br * 0.8f), Size(br * 1.6f, br * 0.45f), CornerRadius(br * 0.15f))
                drawRoundRect(Ink, Offset(sx - br * 1.04f, y - br * 0.98f), Size(br * 2.08f, br * 1.92f), CornerRadius(br * 0.30f), style = Stroke(4f))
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
                drawPath(spire, Color(0xFFBAE6FD)); drawPath(spire, Ink, style = Stroke(3f))
            }
            "boss_overlord" -> {
                // Cyber Overlord: neon chassis + glowing visor + dual plasma antennae
                drawLine(Color(0xFF2CE8F5), Offset(sx - br * 0.5f, y - br * 0.85f), Offset(sx - br * 0.72f, y - br * 1.48f), 5f, StrokeCap.Round)
                drawLine(Color(0xFF2CE8F5), Offset(sx + br * 0.5f, y - br * 0.85f), Offset(sx + br * 0.72f, y - br * 1.48f), 5f, StrokeCap.Round)
                drawCircle(Color(0xFF2CE8F5), radius = br * 0.12f, center = Offset(sx - br * 0.72f, y - br * 1.48f))
                drawCircle(Color(0xFF2CE8F5), radius = br * 0.12f, center = Offset(sx + br * 0.72f, y - br * 1.48f))
                drawOval(bossBrush, Offset(sx - br * 1.04f, y - br * 0.92f), Size(br * 2.08f, br * 1.84f))
                drawOval(Ink, Offset(sx - br * 1.04f, y - br * 0.92f), Size(br * 2.08f, br * 1.84f), style = Stroke(4f))
                drawRoundRect(Color(0xFF0F172A), Offset(sx - br * 0.66f, y - br * 0.36f), Size(br * 1.32f, br * 0.34f), CornerRadius(10f))
                drawRoundRect(Color(0xFF2CE8F5), Offset(sx - br * 0.66f, y - br * 0.36f), Size(br * 1.32f, br * 0.34f), CornerRadius(10f), style = Stroke(2.5f))
            }
            else -> {
                // King Blob: 3D shaded royal slime + glowing magma core + jeweled crown
                drawOval(bossBrush, Offset(sx - br * 1.06f, y - br * 0.92f), Size(br * 2.12f, br * 1.84f))
                drawCircle(Color(0xFFFF6B35).copy(alpha = 0.55f), radius = br * 0.46f, center = Offset(sx, y + br * 0.08f))
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.45f), radius = br * 0.22f, center = Offset(sx - br * 0.12f, y))
                drawOval(Ink, Offset(sx - br * 1.06f, y - br * 0.92f), Size(br * 2.12f, br * 1.84f), style = Stroke(4f))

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
                drawPath(crown, Ink, style = Stroke(3.2f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFFF4D6D), radius = br * 0.09f, center = Offset(sx, y - br * 1.04f))
                drawCircle(Color(0xFF38BDF8), radius = br * 0.07f, center = Offset(sx - br * 0.36f, y - br * 0.94f))
                drawCircle(Color(0xFF38BDF8), radius = br * 0.07f, center = Offset(sx + br * 0.36f, y - br * 0.94f))
            }
        }
    } else if (e.isGoblin) {
        // Golden Loot Goblin: gleaming treasure sack + pointy ears + gold sparkle ring
        val pulse = 1.0f + sin(worldTime * 10f) * 0.08f
        drawOval(
            color = Color(0xFFFFD43B).copy(alpha = 0.85f),
            topLeft = Offset(sx - r * 1.25f * pulse, sy - r * 0.32f * pulse),
            size = Size(r * 2.5f * pulse, r * 0.64f * pulse),
            style = Stroke(3.2f),
        )
        // Treasure sack behind goblin
        drawCircle(Color(0xFFD97706), radius = r * 0.72f, center = Offset(sx + r * 0.45f, y - r * 0.20f))
        drawCircle(Ink, radius = r * 0.72f, center = Offset(sx + r * 0.45f, y - r * 0.20f), style = Stroke(2.4f))
        // Pointy ears
        val earL = Path().apply { moveTo(sx - r * 0.6f, y - r * 0.25f); lineTo(sx - r * 1.22f, y - r * 0.68f); lineTo(sx - r * 0.38f, y - r * 0.56f); close() }
        val earR = Path().apply { moveTo(sx + r * 0.6f, y - r * 0.25f); lineTo(sx + r * 1.22f, y - r * 0.68f); lineTo(sx + r * 0.38f, y - r * 0.56f); close() }
        drawPath(earL, base); drawPath(earL, Ink, style = Stroke(2.2f))
        drawPath(earR, base); drawPath(earR, Ink, style = Stroke(2.2f))
        // Golden body
        drawOval(Brush.radialGradient(listOf(Color(0xFFFEF08A), base, dark), Offset(sx - r * 0.2f, y - r * 0.25f), r * 1.1f), Offset(sx - r * 0.88f, y - r * 0.82f), Size(r * 1.76f, r * 1.62f))
        drawOval(Ink, Offset(sx - r * 0.88f, y - r * 0.82f), Size(r * 1.76f, r * 1.62f), style = Stroke(2.8f))
    } else {
        when (e.def.shape) {
            "dasher", "wyrm" -> {
                // Horned fast predator
                val hornL = Path().apply {
                    moveTo(sx - r * 0.45f, y - r * 0.36f)
                    lineTo(sx - r * 0.78f, y - r * 1.08f)
                    lineTo(sx - r * 0.14f, y - r * 0.66f)
                    close()
                }
                val hornR = Path().apply {
                    moveTo(sx + r * 0.45f, y - r * 0.36f)
                    lineTo(sx + r * 0.78f, y - r * 1.08f)
                    lineTo(sx + r * 0.14f, y - r * 0.66f)
                    close()
                }
                drawPath(hornL, dark); drawPath(hornL, Ink, style = Stroke(2f))
                drawPath(hornR, dark); drawPath(hornR, Ink, style = Stroke(2f))
                val p = Path().apply {
                    moveTo(sx, y - r * 1.04f)
                    lineTo(sx + r * 0.96f, y + r * 0.28f)
                    lineTo(sx, y + r * 0.90f)
                    lineTo(sx - r * 0.96f, y + r * 0.28f)
                    close()
                }
                drawPath(p, Brush.verticalGradient(listOf(light, base, dark), y - r, y + r))
                drawPath(p, Ink, style = Stroke(2.5f))
            }

            "brute", "golem", "box" -> {
                // Heavy armored juggernaut / crate-mimic with shoulder plates & rivets
                val bBrush = Brush.verticalGradient(listOf(light, base, dark), y - r, y + r)
                drawRoundRect(bBrush, Offset(sx - r * 0.95f, y - r * 0.95f), Size(r * 1.90f, r * 1.84f), CornerRadius(r * 0.26f))
                // Shoulder armor rims
                drawRoundRect(dark, Offset(sx - r * 1.05f, y - r * 0.76f), Size(r * 0.36f, r * 0.70f), CornerRadius(r * 0.12f))
                drawRoundRect(dark, Offset(sx + r * 0.69f, y - r * 0.76f), Size(r * 0.36f, r * 0.70f), CornerRadius(r * 0.12f))
                // Lower jaw / iron band
                drawRoundRect(dark.shade(0.8f), Offset(sx - r * 0.95f, y + r * 0.22f), Size(r * 1.90f, r * 0.64f), CornerRadius(r * 0.22f))
                drawRoundRect(Ink, Offset(sx - r * 0.95f, y - r * 0.95f), Size(r * 1.90f, r * 1.84f), CornerRadius(r * 0.26f), style = Stroke(2.8f))
                if (e.def.shape == "brute" || e.def.shape == "golem") {
                    // Twin horns
                    drawCircle(Color(0xFFE2E8F0), radius = r * 0.16f, center = Offset(sx - r * 0.62f, y - r * 0.96f))
                    drawCircle(Color(0xFFE2E8F0), radius = r * 0.16f, center = Offset(sx + r * 0.62f, y - r * 0.96f))
                }
            }

            "flyer" -> {
                val wing = sin(worldTime * 18f + e.id) * r * 0.48f
                val lw = Path().apply {
                    moveTo(sx, y)
                    lineTo(sx - r * 1.55f, y - r * 0.55f + wing)
                    lineTo(sx - r * 1.15f, y + r * 0.35f)
                    lineTo(sx - r * 0.75f, y + r * 0.15f)
                    close()
                }
                val rw = Path().apply {
                    moveTo(sx, y)
                    lineTo(sx + r * 1.55f, y - r * 0.55f + wing)
                    lineTo(sx + r * 1.15f, y + r * 0.35f)
                    lineTo(sx + r * 0.75f, y + r * 0.15f)
                    close()
                }
                drawPath(lw, dark); drawPath(lw, Ink, style = Stroke(1.8f))
                drawPath(rw, dark); drawPath(rw, Ink, style = Stroke(1.8f))
                drawCircle(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y - r * 0.2f), r), radius = r * 0.78f, center = Offset(sx, y))
                drawCircle(Ink, radius = r * 0.78f, center = Offset(sx, y), style = Stroke(2.4f))
            }

            "phantom", "wisp" -> {
                val wave = sin(worldTime * 9f + e.id) * r * 0.16f
                val ghost = Path().apply {
                    moveTo(sx - r * 0.88f, y)
                    cubicTo(sx - r * 0.92f, y - r * 1.12f, sx + r * 0.92f, y - r * 1.12f, sx + r * 0.88f, y)
                    lineTo(sx + r * 0.72f, y + r * 0.86f + wave)
                    lineTo(sx + r * 0.22f, y + r * 0.56f - wave)
                    lineTo(sx - r * 0.22f, y + r * 0.86f + wave)
                    lineTo(sx - r * 0.72f, y + r * 0.56f - wave)
                    close()
                }
                drawPath(ghost, base.copy(alpha = 0.86f))
                drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.38f, center = Offset(sx, y - r * 0.20f))
                drawPath(ghost, Ink.copy(alpha = 0.65f), style = Stroke(2f))
            }

            "bomber" -> {
                val glow = sin(worldTime * 14f) > 0f
                val bombColor = if (glow && e.flash <= 0f) Color(0xFFFF4D6D) else base
                drawCircle(Brush.radialGradient(listOf(bombColor.tint(0.35f), bombColor, bombColor.shade(0.55f)), Offset(sx - r * 0.25f, y - r * 0.25f), r * 1.15f), radius = r, center = Offset(sx, y))
                drawCircle(Ink, radius = r, center = Offset(sx, y), style = Stroke(2.8f))
                // Top fuse cap & flickering spark
                drawRect(Color(0xFF334155), Offset(sx - r * 0.24f, y - r * 1.15f), Size(r * 0.48f, r * 0.24f))
                drawCircle(Color(0xFFF97316), radius = r * 0.30f, center = Offset(sx, y - r * 1.24f))
                drawCircle(Color(0xFFFDE047), radius = r * 0.16f, center = Offset(sx, y - r * 1.24f))
            }

            "shell", "knight", "drone" -> {
                drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.25f, y - r * 0.25f), r * 1.2f), Offset(sx - r * 1.05f, y - r * 0.78f), Size(r * 2.1f, r * 1.56f))
                drawOval(Ink, Offset(sx - r * 1.05f, y - r * 0.78f), Size(r * 2.1f, r * 1.56f), style = Stroke(2.6f))
                when (e.def.shape) {
                    "knight" -> {
                        drawRoundRect(Color(0xFF0F172A), Offset(sx - r * 0.56f, y - r * 0.28f), Size(r * 1.12f, r * 0.28f), CornerRadius(6f))
                        drawLine(Color(0xFFFDE047), Offset(sx, y - r * 0.85f), Offset(sx, y + r * 0.52f), 3.2f)
                    }
                    "drone" -> {
                        drawOval(Color(0xFF38BDF8).copy(alpha = 0.65f), Offset(sx - r * 1.25f, y - r * 0.22f), Size(r * 2.5f, r * 0.44f), style = Stroke(2.5f))
                    }
                    else -> {
                        drawArc(dark.shade(0.75f), 200f, 140f, false, Offset(sx - r * 0.75f, y - r * 0.55f), Size(r * 1.5f, r * 1.1f), style = Stroke(3f))
                    }
                }
            }

            "bug" -> {
                val legWiggle = sin(worldTime * 22f + e.id) * r * 0.14f
                for (side in listOf(-1f, 1f)) {
                    for (j in -1..1) {
                        val ly = y + j * r * 0.30f
                        drawLine(Ink, Offset(sx + side * r * 0.7f, ly), Offset(sx + side * r * 1.22f, ly + legWiggle * j), 3f, StrokeCap.Round)
                    }
                }
                drawOval(Brush.radialGradient(listOf(light, base, dark), Offset(sx - r * 0.2f, y - r * 0.2f), r), Offset(sx - r * 0.92f, y - r * 0.68f), Size(r * 1.84f, r * 1.36f))
                drawOval(Ink, Offset(sx - r * 0.92f, y - r * 0.68f), Size(r * 1.84f, r * 1.36f), style = Stroke(2.2f))
                drawOval(Color.White.copy(alpha = 0.28f), Offset(sx - r * 0.45f, y - r * 0.52f), Size(r * 0.50f, r * 0.22f))
            }

            else -> {
                // Glossy 3D slime / spitter
                val blobBrush = Brush.radialGradient(
                    colors = listOf(light, base, dark),
                    center = Offset(sx - r * 0.25f, y - r * 0.28f),
                    radius = r * 1.18f,
                )
                drawOval(blobBrush, Offset(sx - r, y - r * 0.88f), Size(r * 2f, r * 1.76f))
                drawOval(Color.White.copy(alpha = 0.32f), Offset(sx - r * 0.52f, y - r * 0.66f), Size(r * 0.52f, r * 0.24f))
                drawOval(Ink, Offset(sx - r, y - r * 0.88f), Size(r * 2f, r * 1.76f), style = Stroke(2.5f))
                if (e.def.shape == "spitter") {
                    drawCircle(Color(0xFFFDE047), radius = r * 0.16f, center = Offset(sx, y + r * 0.26f))
                }
            }
        }
    }

    // Angry brows + eyes
    val eyeY = y - r * 0.14f
    val eyeColor = if (e.def.ranged) Color(0xFFFDE047) else Color(0xFF0A0D1C)
    val er = (r * 0.15f).coerceAtLeast(2.4f)
    drawCircle(eyeColor, radius = er, center = Offset(sx - r * 0.30f, eyeY))
    drawCircle(eyeColor, radius = er, center = Offset(sx + r * 0.30f, eyeY))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = er * 0.35f, center = Offset(sx - r * 0.33f, eyeY - er * 0.25f))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = er * 0.35f, center = Offset(sx + r * 0.27f, eyeY - er * 0.25f))
    // Furrowed brow lines
    drawLine(Ink, Offset(sx - r * 0.48f, eyeY - r * 0.24f), Offset(sx - r * 0.14f, eyeY - r * 0.10f), (r * 0.10f).coerceAtLeast(2f), StrokeCap.Round)
    drawLine(Ink, Offset(sx + r * 0.48f, eyeY - r * 0.24f), Offset(sx + r * 0.14f, eyeY - r * 0.10f), (r * 0.10f).coerceAtLeast(2f), StrokeCap.Round)

    // Ice block tint when monster is frozen
    if (e.freezeTimer > 0f) {
        drawRoundRect(
            color = Color(0xFF38BDF8).copy(alpha = 0.42f),
            topLeft = Offset(sx - r * 1.02f, y - r * 0.98f),
            size = Size(r * 2.04f, r * 1.92f),
            cornerRadius = CornerRadius(r * 0.28f),
        )
        drawRoundRect(
            color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
            topLeft = Offset(sx - r * 1.02f, y - r * 0.98f),
            size = Size(r * 2.04f, r * 1.92f),
            cornerRadius = CornerRadius(r * 0.28f),
            style = Stroke(width = 2.4f),
        )
    }

    if (!e.isBoss && ((e.hp < e.maxHp && e.maxHp >= 35f) || e.isElite || e.isGoblin)) {
        val bw = r * 1.9f
        val bh = if (e.isElite || e.isGoblin) 6.5f else 5.2f
        val bx = sx - bw / 2f
        val by = y - r - 12f
        val ratio = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawRoundRect(Color(0xFF0A0D1C).copy(alpha = 0.85f), Offset(bx - 1.5f, by - 1.5f), Size(bw + 3f, bh + 3f), CornerRadius(4f))
        val barColor = when {
            e.isGoblin -> Color(0xFFFFD43B)
            e.isElite -> Color(0xFFFFB830)
            else -> Color(0xFFFF4D6D)
        }
        drawRoundRect(barColor, Offset(bx, by), Size(bw * ratio, bh), CornerRadius(3f))
    }
}
