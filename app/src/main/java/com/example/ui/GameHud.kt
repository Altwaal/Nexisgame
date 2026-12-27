package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameCatalog
import com.example.game.HudSnapshot
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.SurfacePlum

@Composable
fun GameHud(
    hud: HudSnapshot,
    joyOrigin: Offset?,
    joyKnob: Offset?,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onDash: () -> Unit,
    onSlam: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Low-HP crimson danger vignette
        val hpRatio = (hud.hp / hud.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        if (hpRatio < 0.32f) {
            val dangerAlpha = ((0.32f - hpRatio) / 0.32f * 0.42f).coerceIn(0f, 0.42f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Transparent, ChiliRed.copy(alpha = dangerAlpha)),
                        ),
                    ),
            )
        }

        // Floating virtual thumbstick indicator
        if (joyOrigin != null && joyKnob != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f),
                    radius = 58.dp.toPx(),
                    center = joyOrigin,
                )
                drawCircle(
                    color = NexiCyan.copy(alpha = 0.55f),
                    radius = 58.dp.toPx(),
                    center = joyOrigin,
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 25.dp.toPx(),
                    center = joyKnob,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // Top HUD Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Left: HP + XP + Gold/Kills + Shield pill
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.widthIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                    HudMeter(
                        ratio = (hud.hp / hud.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
                        color = ChiliRed,
                        label = "${hud.hp.toInt()}/${hud.maxHp.toInt()}",
                        heightDp = 20,
                    )
                    HudMeter(
                        ratio = (hud.xp / hud.xpToNext.coerceAtLeast(1f)).coerceIn(0f, 1f),
                        color = LimeXp,
                        label = "LV ${hud.level}",
                        heightDp = 14,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatBadge(icon = Icons.Rounded.MonetizationOn, value = "${hud.gold}", tint = AmberGold)
                        StatBadge(value = "KO ${hud.kills}", tint = CreamParchment)
                        if (hud.maxShield > 0) {
                            StatBadge(icon = Icons.Rounded.Shield, value = "${hud.shield}/${hud.maxShield}", tint = NexiCyan)
                        }
                    }
                    }
                }

                // Center: Wave + 1:00 Countdown + Progress Strip + Biome & Threat tags
                val secsLeft = hud.waveTimeRemaining.toInt().coerceAtLeast(0)
                val mins = secsLeft / 60
                val secs = secsLeft % 60
                val clockText = "$mins:${secs.toString().padStart(2, '0')}"
                val waveDur = GameCatalog.waveDuration(hud.wave).coerceAtLeast(1f)
                val waveProg = (1f - hud.waveTimeRemaining / waveDur).coerceIn(0f, 1f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF282047), SurfacePlum.copy(alpha = 0.94f)),
                                ),
                            )
                            .border(2.dp, AmberGold, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "WAVE ${hud.wave}",
                                color = AmberGold,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                ),
                            )
                            Text(
                                text = clockText,
                                color = if (secsLeft <= 10) ChiliRed else CreamParchment,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(InkDark),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(waveProg)
                                        .height(4.dp)
                                        .background(AmberGold),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF0C0F21).copy(alpha = 0.86f))
                                .border(1.dp, NexiCyan.copy(alpha = 0.6f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Explore, null, tint = NexiCyan, modifier = Modifier.size(11.dp))
                            Text(
                                text = hud.biomeName,
                                color = NexiCyan,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            )
                        }
                        val threatColor = when {
                            hud.threatMult >= 2.5f -> ChiliRed
                            hud.threatMult >= 1.6f -> AmberGold
                            else -> NexiCyan
                        }
                        Row(
                            modifier = Modifier
                                .testTag("hud_threat_pill")
                                .clip(CircleShape)
                                .background(Color(0xFF0C0F21).copy(alpha = 0.88f))
                                .border(1.dp, threatColor.copy(alpha = 0.75f), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Whatshot, null, tint = threatColor, modifier = Modifier.size(11.dp))
                            Text(
                                text = "x${"%.1f".format(hud.threatMult)}",
                                color = threatColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                    if (hud.biomePerk.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = hud.biomePerk,
                            color = CreamParchment.copy(alpha = 0.86f),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        )
                    }
                    if (hud.frenzyTimer > 0f || hud.giantTimer > 0f || hud.freezeTimer > 0f) {
                        Spacer(Modifier.height(3.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hud.frenzyTimer > 0f) {
                                StatBadge(icon = Icons.Rounded.Bolt, value = "FRENZY ${hud.frenzyTimer.toInt() + 1}s", tint = AmberGold)
                            }
                            if (hud.giantTimer > 0f) {
                                StatBadge(value = "GIANT ${hud.giantTimer.toInt() + 1}s", tint = Color(0xFFC084FC))
                            }
                            if (hud.freezeTimer > 0f) {
                                StatBadge(value = "FREEZE ${hud.freezeTimer.toInt() + 1}s", tint = NexiCyan)
                            }
                        }
                    }
                }

                // Right: Music + Sound + Pause icon buttons (48dp touch targets)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier
                            .testTag("hud_music_button")
                            .clip(CircleShape)
                            .background(SurfacePlum.copy(alpha = 0.86f))
                            .border(1.5.dp, InkDark, CircleShape),
                    ) {
                        Icon(
                            imageVector = if (hud.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = stringResource(R.string.label_music),
                            tint = if (hud.musicEnabled) NexiCyan else CreamMuted,
                        )
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .testTag("hud_sound_button")
                            .clip(CircleShape)
                            .background(SurfacePlum.copy(alpha = 0.86f))
                            .border(1.5.dp, InkDark, CircleShape),
                    ) {
                        Icon(
                            imageVector = if (hud.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.label_sound),
                            tint = if (hud.soundEnabled) AmberGold else CreamMuted,
                        )
                    }
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .testTag("pause_button")
                            .clip(CircleShape)
                            .background(SurfacePlum.copy(alpha = 0.86f))
                            .border(1.5.dp, InkDark, CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.label_pause),
                            tint = CreamParchment,
                        )
                    }
                }
            }

            // Boss health bar (Wave 5, 10, ...)
            if (hud.bossName != null) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = hud.bossName,
                        color = AmberGold,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    )
                    HudMeter(
                        ratio = hud.bossHpRatio,
                        color = Color(0xFFFF4D6D),
                        label = "${(hud.bossHpRatio * 100).toInt()}%",
                        heightDp = 16,
                        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(0.55f),
                    )
                }
            }

            // Combo banner (left aligned below HP/Gold so top-right minimap stays clear)
            if (hud.combo >= 3) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.Start)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfacePlum.copy(alpha = 0.9f))
                        .border(2.dp, AmberGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "x${hud.combo} BONK!",
                        color = AmberGold,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    )
                }
            }

            // Live Toast banner (Warped, Trophy, Boss Wave)
            AnimatedVisibility(
                visible = hud.toastMessage != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(InkDark.copy(alpha = 0.92f))
                        .border(2.dp, AmberGold, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = hud.toastMessage.orEmpty(),
                        color = AmberGold,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom Row: Mini equipped weapon strip + Dual Ability Buttons (DASH + SLAM)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // Equipped Weapons mini strip
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    hud.weapons.forEach { w ->
                        WeaponGlyphBadge(
                            type = w.type,
                            borderColor = w.rarity.color,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }

                // Dual circular ability buttons: DASH (cyan) + SLAM (amber)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AbilityCircleButton(
                        label = stringResource(R.string.action_dash),
                        icon = Icons.Rounded.DirectionsRun,
                        cooldownRatio = hud.dashCooldownRatio,
                        accent = NexiCyan,
                        sizeDp = 64,
                        onClick = onDash,
                        tag = "dash_button",
                    )
                    AbilityCircleButton(
                        label = hud.hero.abilityName,
                        icon = upgradeIcon(hud.hero.abilityIconKey),
                        cooldownRatio = hud.slamCooldownRatio,
                        accent = Color(hud.hero.abilityColorHex),
                        sizeDp = 80,
                        onClick = onSlam,
                        tag = "slam_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun HudMeter(
    ratio: Float,
    color: Color,
    label: String,
    heightDp: Int,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val lighter = Color(
        red = (color.red + (1f - color.red) * 0.28f).coerceIn(0f, 1f),
        green = (color.green + (1f - color.green) * 0.28f).coerceIn(0f, 1f),
        blue = (color.blue + (1f - color.blue) * 0.28f).coerceIn(0f, 1f),
    )
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(InkDark.copy(alpha = 0.88f))
            .border(1.8.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.CenterStart),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(heightDp.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(lighter, color),
                        ),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((heightDp * 0.35f).dp)
                        .background(Color.White.copy(alpha = 0.20f)),
                )
            }
        }
        Text(
            text = label,
            color = CreamParchment,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun StatBadge(
    value: String,
    tint: Color,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(SurfacePlum.copy(alpha = 0.88f))
            .border(1.5.dp, InkDark, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(text = value, color = tint, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp))
    }
}

@Composable
private fun AbilityCircleButton(
    label: String,
    icon: ImageVector,
    cooldownRatio: Float,
    accent: Color,
    sizeDp: Int,
    onClick: () -> Unit,
    tag: String,
) {
    val ready = cooldownRatio <= 0.01f
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag(tag)
            .clip(CircleShape)
            .background(
                if (ready) {
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.42f), InkDark.copy(alpha = 0.82f)),
                    )
                } else {
                    Brush.radialGradient(
                        colors = listOf(InkDark.copy(alpha = 0.82f), InkDark.copy(alpha = 0.92f)),
                    )
                },
            )
            .border(3.dp, if (ready) accent else Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Cooldown sweep arc
        if (!ready) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                drawArc(
                    color = accent.copy(alpha = 0.7f),
                    startAngle = -90f,
                    sweepAngle = (1f - cooldownRatio) * 360f,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (ready) CreamParchment else CreamMuted,
                modifier = Modifier.size((sizeDp * 0.36f).dp),
            )
            Text(
                text = label,
                color = if (ready) accent else CreamMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
