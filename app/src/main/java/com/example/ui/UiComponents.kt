package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.HeroType
import com.example.game.RelicDef
import com.example.game.WeaponType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.InkDark

@Composable
fun ComicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AmberGold,
    shadowColor: Color = AmberGoldDark,
    contentColor: Color = InkDark,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 54.dp,
    tag: String = "comic_button",
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "btn_scale",
    )
    val shape = RoundedCornerShape(16.dp)
    val bg = if (enabled) containerColor else Color(0xFF474E6B)
    val sh = if (enabled) shadowColor else Color(0xFF2B3046)
    val fg = if (enabled) contentColor else Color(0xFF9EA6C2)

    Box(
        modifier = modifier
            .testTag(tag)
            .scale(scale)
            .defaultMinSize(minHeight = 48.dp)
            .height(height),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 4.dp)
                .clip(shape)
                .background(sh)
                .border(2.5.dp, InkDark, shape),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = if (pressed && enabled) 2.dp else 0.dp)
                .clip(shape)
                .background(bg)
                .border(2.5.dp, InkDark, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                    onClick = onClick,
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = fg,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

@Composable
fun HeroAvatarCanvas(
    hero: HeroType,
    modifier: Modifier = Modifier.size(48.dp),
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f + size.minDimension * 0.04f
        val r = size.minDimension * 0.34f
        val body = Color(hero.bodyColor)
        val shade = Color(hero.shadeColor)
        val highlight = Color(
            red = (body.red + (1f - body.red) * 0.38f).coerceIn(0f, 1f),
            green = (body.green + (1f - body.green) * 0.38f).coerceIn(0f, 1f),
            blue = (body.blue + (1f - body.blue) * 0.38f).coerceIn(0f, 1f),
        )
        val accent = Color(hero.accentColor)

        drawCircle(color = body.copy(alpha = 0.22f), radius = r * 1.38f, center = Offset(cx, cy))

        val bodyBrush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = listOf(highlight, body, shade),
            center = Offset(cx - r * 0.28f, cy - r * 0.35f),
            radius = r * 1.55f,
        )

        when (hero) {
            HeroType.SPUD -> {
                drawOval(bodyBrush, Offset(cx - r, cy - r * 0.85f), Size(r * 2f, r * 1.72f))
                drawOval(InkDark, Offset(cx - r, cy - r * 0.85f), Size(r * 2f, r * 1.72f), style = Stroke(2.8f))
                drawRoundRect(accent, Offset(cx - r * 0.96f, cy - r * 0.42f), Size(r * 1.92f, r * 0.34f), CornerRadius(6f))
                drawRoundRect(InkDark, Offset(cx - r * 0.96f, cy - r * 0.42f), Size(r * 1.92f, r * 0.34f), CornerRadius(6f), style = Stroke(1.8f))
                val leaf = Path().apply {
                    moveTo(cx, cy - r * 0.82f)
                    quadraticTo(cx + r * 0.65f, cy - r * 1.48f, cx + r * 0.25f, cy - r * 1.55f)
                    quadraticTo(cx - r * 0.22f, cy - r * 1.22f, cx, cy - r * 0.82f)
                }
                drawPath(leaf, Color(0xFF4ADE80))
                drawPath(leaf, InkDark, style = Stroke(1.8f))
            }

            HeroType.CALCIUM -> {
                drawRoundRect(shade, Offset(cx - r * 0.56f, cy + r * 0.40f), Size(r * 1.12f, r * 0.48f), CornerRadius(6f))
                drawRoundRect(InkDark, Offset(cx - r * 0.56f, cy + r * 0.40f), Size(r * 1.12f, r * 0.48f), CornerRadius(6f), style = Stroke(2f))
                drawCircle(bodyBrush, radius = r * 0.94f, center = Offset(cx, cy - r * 0.1f))
                drawCircle(InkDark, radius = r * 0.94f, center = Offset(cx, cy - r * 0.1f), style = Stroke(2.8f))
                drawRoundRect(accent, Offset(cx - r * 0.9f, cy - r * 0.54f), Size(r * 1.8f, r * 0.32f), CornerRadius(5f))
                drawRoundRect(InkDark, Offset(cx - r * 0.9f, cy - r * 0.54f), Size(r * 1.8f, r * 0.32f), CornerRadius(5f), style = Stroke(1.8f))
            }

            HeroType.MEGACHAD -> {
                drawRoundRect(bodyBrush, Offset(cx - r, cy - r * 0.96f), Size(r * 2f, r * 1.92f), CornerRadius(r * 0.3f))
                drawRoundRect(shade, Offset(cx - r * 0.85f, cy + r * 0.26f), Size(r * 1.7f, r * 0.68f), CornerRadius(r * 0.2f))
                drawRoundRect(InkDark, Offset(cx - r, cy - r * 0.96f), Size(r * 2f, r * 1.92f), CornerRadius(r * 0.3f), style = Stroke(2.8f))
                drawRoundRect(accent, Offset(cx - r * 0.94f, cy - r * 0.66f), Size(r * 1.88f, r * 0.3f), CornerRadius(4f))
                drawCircle(accent, radius = r * 0.18f, center = Offset(cx, cy + r * 0.60f))
            }

            HeroType.FOX -> {
                val lEar = Path().apply {
                    moveTo(cx - r * 0.85f, cy - r * 0.45f)
                    lineTo(cx - r * 0.6f, cy - r * 1.48f)
                    lineTo(cx - r * 0.1f, cy - r * 0.8f)
                    close()
                }
                val rEar = Path().apply {
                    moveTo(cx + r * 0.85f, cy - r * 0.45f)
                    lineTo(cx + r * 0.6f, cy - r * 1.48f)
                    lineTo(cx + r * 0.1f, cy - r * 0.8f)
                    close()
                }
                drawPath(lEar, body); drawPath(lEar, InkDark, style = Stroke(2.4f))
                drawPath(rEar, body); drawPath(rEar, InkDark, style = Stroke(2.4f))
                drawOval(bodyBrush, Offset(cx - r * 0.95f, cy - r * 0.82f), Size(r * 1.9f, r * 1.65f))
                drawOval(InkDark, Offset(cx - r * 0.95f, cy - r * 0.82f), Size(r * 1.9f, r * 1.65f), style = Stroke(2.8f))
                drawOval(accent, Offset(cx - r * 0.56f, cy + r * 0.08f), Size(r * 1.12f, r * 0.56f))
                drawCircle(InkDark, radius = r * 0.12f, center = Offset(cx, cy + r * 0.22f))
            }

            HeroType.AMOG -> {
                val cape = Path().apply {
                    moveTo(cx - r * 1.18f, cy - r * 0.96f)
                    lineTo(cx, cy - r * 0.4f)
                    lineTo(cx + r * 1.18f, cy - r * 0.96f)
                    lineTo(cx + r * 0.95f, cy + r * 0.92f)
                    lineTo(cx - r * 0.95f, cy + r * 0.92f)
                    close()
                }
                drawPath(cape, shade)
                drawPath(cape, accent, style = Stroke(2.2f))
                drawRoundRect(bodyBrush, Offset(cx - r * 0.86f, cy - r * 0.82f), Size(r * 1.72f, r * 1.66f), CornerRadius(r * 0.72f))
                drawRoundRect(InkDark, Offset(cx - r * 0.86f, cy - r * 0.82f), Size(r * 1.72f, r * 1.66f), CornerRadius(r * 0.72f), style = Stroke(2.8f))
                drawRoundRect(Color(0xFF1F1635), Offset(cx - r * 0.62f, cy - r * 0.36f), Size(r * 1.24f, r * 0.44f), CornerRadius(8f))
            }
        }

        val eyeColor = if (hero == HeroType.AMOG) Color(0xFFFF4D6D) else Color(0xFF0A0D1C)
        drawCircle(eyeColor, radius = r * 0.17f, center = Offset(cx - r * 0.3f, cy - r * 0.06f))
        drawCircle(eyeColor, radius = r * 0.17f, center = Offset(cx + r * 0.3f, cy - r * 0.06f))
        if (hero != HeroType.AMOG) {
            drawCircle(Color.White, radius = r * 0.065f, center = Offset(cx - r * 0.34f, cy - r * 0.11f))
            drawCircle(Color.White, radius = r * 0.065f, center = Offset(cx + r * 0.26f, cy - r * 0.11f))
        }
    }
}

@Composable
fun WeaponGlyphBadge(
    type: WeaponType,
    borderColor: Color,
    modifier: Modifier = Modifier.size(44.dp),
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(type.accentHex).copy(alpha = 0.2f))
            .border(2.dp, borderColor, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = weaponIcon(type),
            contentDescription = type.displayName,
            tint = Color(type.accentHex),
            modifier = Modifier.size(24.dp),
        )
    }
}

fun weaponIcon(type: WeaponType): ImageVector = when (type) {
    WeaponType.BAT -> Icons.Rounded.Hardware
    WeaponType.SLINGSHOT -> Icons.Rounded.SportsBaseball
    WeaponType.AURA -> Icons.Rounded.Waves
    WeaponType.BOOMERANG -> Icons.Rounded.Loop
    WeaponType.SHOTGUN -> Icons.Rounded.MyLocation
    WeaponType.LIGHTNING -> Icons.Rounded.Bolt
    WeaponType.FIREWAND -> Icons.Rounded.LocalFireDepartment
    WeaponType.SAW -> Icons.Rounded.Settings
}

fun upgradeIcon(key: String): ImageVector = when (key) {
    "heart", "heal" -> Icons.Rounded.Favorite
    "hammer" -> Icons.Rounded.Hardware
    "bolt" -> Icons.Rounded.Bolt
    "speed", "boot" -> Icons.Rounded.Speed
    "star" -> Icons.Rounded.Star
    "shield" -> Icons.Rounded.Shield
    "wave" -> Icons.Rounded.Waves
    "target" -> Icons.Rounded.MyLocation
    "magnet" -> Icons.Rounded.AutoAwesome
    "boomerang" -> Icons.Rounded.Loop
    "snowflake" -> Icons.Rounded.AcUnit
    "hourglass" -> Icons.Rounded.HourglassBottom
    "crown" -> Icons.Rounded.WorkspacePremium
    "phoenix", "ember" -> Icons.Rounded.Whatshot
    "fire" -> Icons.Rounded.LocalFireDepartment
    "fang" -> Icons.Rounded.Bolt
    "run" -> Icons.Rounded.DirectionsRun
    "poison" -> Icons.Rounded.Science
    "prism" -> Icons.Rounded.Diamond
    "drum" -> Icons.Rounded.MusicNote
    "aegis" -> Icons.Rounded.Security
    "gravity" -> Icons.Rounded.BlurOn
    "book" -> Icons.Rounded.MenuBook
    "medkit" -> Icons.Rounded.MedicalServices
    "dice" -> Icons.Rounded.Casino
    "sun" -> Icons.Rounded.WbSunny
    else -> Icons.Rounded.LocalFireDepartment
}

@Composable
fun RelicBadge(
    relic: RelicDef,
    modifier: Modifier = Modifier.size(30.dp),
    iconSize: Dp = 18.dp,
) {
    val accent = Color(relic.colorHex)
    Box(
        modifier = modifier
            .testTag("relic_badge_${relic.id}")
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.22f))
            .border(1.8.dp, accent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = upgradeIcon(relic.iconKey),
            contentDescription = "${relic.name}: ${relic.desc}",
            tint = accent,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun RarityPill(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, InkDark, CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            color = InkDark,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
