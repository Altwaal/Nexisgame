package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameCatalog
import com.example.game.HudSnapshot
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.EvoGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.ObsidianVoid

@Composable
fun GameHud(
    hud: HudSnapshot,
    joyOrigin: Offset?,
    joyKnob: Offset?,
    minimapContent: @Composable (Modifier) -> Unit,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onNextTrack: () -> Unit,
    onDash: () -> Unit,
    onSlam: () -> Unit,
    isDesktopMode: Boolean = false,
    showMinimap: Boolean = true,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isNarrow = maxWidth < 380.dp
        val isShort = maxHeight < 680.dp
        val hpRatio = (hud.hp / hud.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val xpRatio = (hud.xp / hud.xpToNext.coerceAtLeast(1f)).coerceIn(0f, 1f)

        val secsLeft = hud.waveTimeRemaining.toInt().coerceAtLeast(0)
        val mins = secsLeft / 60
        val secs = secsLeft % 60
        val clockText = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
        val waveDur = GameCatalog.waveDuration(hud.wave).coerceAtLeast(1f)
        val waveProg = (1f - hud.waveTimeRemaining / waveDur).coerceIn(0f, 1f)

        // Subtle low-HP danger vignette
        if (hpRatio < 0.30f) {
            val dangerAlpha = ((0.30f - hpRatio) / 0.30f * 0.38f).coerceIn(0f, 0.38f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                ChiliRed.copy(alpha = dangerAlpha),
                            ),
                        ),
                    ),
            )
        }

        // Mobile floating virtual thumbstick
        if (!isDesktopMode && joyOrigin != null && joyKnob != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = ObsidianVoid.copy(alpha = 0.25f),
                    radius = 56.dp.toPx(),
                    center = joyOrigin,
                )
                drawCircle(
                    color = NexiCyan.copy(alpha = 0.48f),
                    radius = 56.dp.toPx(),
                    center = joyOrigin,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = CreamParchment.copy(alpha = 0.80f),
                    radius = 22.dp.toPx(),
                    center = joyKnob,
                )
            }
        }

        // Full-width razor-clean Top XP Bar (iconic Vampire Survivors edge bar)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            TopXpBar(level = hud.level, ratio = xpRatio)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isNarrow) 10.dp else 14.dp, vertical = 8.dp),
            ) {
                // TOP-LEFT: Compact HP Bar + Shield pips + Sleek 2-row Loadout Strip + Active Buffs
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .widthIn(max = if (isNarrow) 186.dp else 248.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    HpMeterBar(
                        hp = hud.hp,
                        maxHp = hud.maxHp,
                        ratio = hpRatio,
                        shield = hud.shield,
                        maxShield = hud.maxShield,
                    )

                    // Row 1: Weapons with Lv pips / EVO glow
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        hud.weapons.forEach { w ->
                            WeaponGlyphBadge(
                                type = w.type,
                                borderColor = w.rarity.color,
                                level = w.level,
                                isEvolved = w.isEvolved,
                                modifier = Modifier.size(if (isNarrow) 28.dp else 32.dp),
                            )
                        }
                    }

                    // Row 2: Compact Passives + Relics strip (zero giant text walls)
                    if (hud.passiveLevels.isNotEmpty() || hud.relics.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            hud.passiveLevels.forEach { (id, lvl) ->
                                val def = GameCatalog.passiveDef(id)
                                if (def != null) {
                                    PassiveMiniSlot(
                                        iconKey = def.iconKey,
                                        color = Color(def.colorHex),
                                        level = lvl,
                                    )
                                }
                            }
                            hud.relics.forEach { relic ->
                                RelicBadge(
                                    relic = relic,
                                    modifier = Modifier.size(22.dp),
                                    iconSize = 13.dp,
                                )
                            }
                        }
                    }

                    // Active temporary buffs only when live
                    if (hud.frenzyTimer > 0f || hud.giantTimer > 0f || hud.freezeTimer > 0f) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hud.frenzyTimer > 0f) {
                                CompactBuffChip(
                                    label = "FRENZY ${hud.frenzyTimer.toInt() + 1}s",
                                    accent = AmberGold,
                                    icon = Icons.Rounded.Bolt,
                                )
                            }
                            if (hud.giantTimer > 0f) {
                                CompactBuffChip(
                                    label = "GIANT ${hud.giantTimer.toInt() + 1}s",
                                    accent = Color(0xFFC084FC),
                                )
                            }
                            if (hud.freezeTimer > 0f) {
                                CompactBuffChip(
                                    label = "FREEZE ${hud.freezeTimer.toInt() + 1}s",
                                    accent = NexiCyan,
                                )
                            }
                        }
                    }

                    // Combo chip only at meaningful streaks
                    if (hud.combo >= 5) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(GlassDeep.copy(alpha = 0.72f))
                                .border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "×${hud.combo}",
                                color = AmberGold,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                }

                // TOP-CENTER: Clean Wave Clock + Boss HP Bar (only when active) + Auto-fading Event Toast
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = if (isNarrow) 0.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WaveTimerPill(
                        wave = hud.wave,
                        clockText = clockText,
                        secsLeft = secsLeft,
                        waveProg = waveProg,
                        isEndless = hud.isEndless,
                    )

                    if (hud.bossName != null) {
                        BossHealthBar(
                            name = hud.bossName,
                            ratio = hud.bossHpRatio,
                            modifier = Modifier.widthIn(min = 200.dp, max = 380.dp).fillMaxWidth(0.50f),
                        )
                    }

                    AnimatedVisibility(
                        visible = hud.toastMessage != null,
                        enter = fadeIn() + slideInVertically { -it / 2 },
                        exit = fadeOut() + slideOutVertically { -it / 2 },
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassDeep.copy(alpha = 0.88f))
                                .border(1.dp, AmberGold.copy(alpha = 0.55f), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = hud.toastMessage.orEmpty(),
                                color = AmberGold,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // TOP-RIGHT: Gold & Kill Counters + Minimal Icon Buttons + Toggleable Minimap
                Column(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!isNarrow) {
                            HudCounterChip(
                                icon = Icons.Rounded.MonetizationOn,
                                value = "${hud.gold}",
                                tint = AmberGold,
                            )
                            HudCounterChip(
                                icon = Icons.Rounded.Whatshot,
                                value = "${hud.kills}",
                                tint = CreamParchment,
                            )
                        }

                        if (hud.musicEnabled) {
                            GlassIconButton(
                                icon = Icons.Rounded.SkipNext,
                                contentDescription = GameStrings.LABEL_NEXT_TRACK,
                                tint = NexiCyan,
                                onClick = onNextTrack,
                                tag = "hud_next_track_button",
                                sizeDp = 32.dp,
                                iconSizeDp = 16.dp,
                            )
                        }
                        GlassIconButton(
                            icon = if (hud.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = GameStrings.LABEL_MUSIC,
                            tint = if (hud.musicEnabled) NexiCyan else CreamMuted,
                            onClick = onToggleMusic,
                            tag = "hud_music_button",
                            sizeDp = 32.dp,
                            iconSizeDp = 16.dp,
                        )
                        GlassIconButton(
                            icon = if (hud.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = GameStrings.LABEL_SOUND,
                            tint = if (hud.soundEnabled) AmberGold else CreamMuted,
                            onClick = onToggleSound,
                            tag = "hud_sound_button",
                            sizeDp = 32.dp,
                            iconSizeDp = 16.dp,
                        )
                        GlassIconButton(
                            icon = Icons.Rounded.Pause,
                            contentDescription = GameStrings.LABEL_PAUSE,
                            tint = CreamParchment,
                            onClick = onPause,
                            tag = "pause_button",
                            sizeDp = 32.dp,
                            iconSizeDp = 16.dp,
                        )
                    }

                    if (isNarrow) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            HudCounterChip(
                                icon = Icons.Rounded.MonetizationOn,
                                value = "${hud.gold}",
                                tint = AmberGold,
                            )
                            HudCounterChip(
                                icon = Icons.Rounded.Whatshot,
                                value = "${hud.kills}",
                                tint = CreamParchment,
                            )
                        }
                    }

                    if (showMinimap) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp)),
                        ) {
                            minimapContent(Modifier.size(if (isNarrow || isShort) 66.dp else 82.dp))
                        }
                    }
                }

                // BOTTOM CONTROLS: Adaptive Desktop Action Dock vs Mobile Touch Buttons
                if (isDesktopMode) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassDeep.copy(alpha = 0.78f))
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DesktopAbilitySlot(
                                keyLabel = "SPACE",
                                name = GameStrings.ACTION_DASH,
                                icon = Icons.Rounded.DirectionsRun,
                                cooldownRatio = hud.dashCooldownRatio,
                                accent = NexiCyan,
                                onClick = onDash,
                                tag = "dash_button",
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(32.dp)
                                    .background(GlassBorder),
                            )
                            DesktopAbilitySlot(
                                keyLabel = "E",
                                name = hud.hero.abilityName,
                                icon = upgradeIcon(hud.hero.abilityIconKey),
                                cooldownRatio = hud.slamCooldownRatio,
                                accent = Color(hud.hero.abilityColorHex),
                                onClick = onSlam,
                                tag = "slam_button",
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassDeep.copy(alpha = 0.72f))
                                .border(0.8.dp, GlassBorder, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = GameStrings.HINT_HUD_KEYS,
                                color = CreamParchment.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.9.sp,
                                ),
                            )
                        }
                    }
                } else {
                    val dashSize = if (isNarrow || isShort) 56 else 62
                    val slamSize = if (isNarrow || isShort) 68 else 76
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AbilityCircleButton(
                            label = GameStrings.ACTION_DASH,
                            icon = Icons.Rounded.DirectionsRun,
                            cooldownRatio = hud.dashCooldownRatio,
                            accent = NexiCyan,
                            sizeDp = dashSize,
                            onClick = onDash,
                            tag = "dash_button",
                        )
                        AbilityCircleButton(
                            label = hud.hero.abilityName,
                            icon = upgradeIcon(hud.hero.abilityIconKey),
                            cooldownRatio = hud.slamCooldownRatio,
                            accent = Color(hud.hero.abilityColorHex),
                            sizeDp = slamSize,
                            onClick = onSlam,
                            tag = "slam_button",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopXpBar(level: Int, ratio: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .background(ObsidianVoid.copy(alpha = 0.90f)),
    ) {
        // Slim bottom luminous track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .align(Alignment.BottomCenter)
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(NexiCyan, LimeXp),
                        ),
                    ),
            )
        }
        // Bottom hairline divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.45f)),
        )
        // Left LV pill
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "LV $level",
                color = LimeXp,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
            Text(
                text = "${(ratio * 100).toInt()}%",
                color = CreamMuted.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

@Composable
private fun HpMeterBar(
    hp: Float,
    maxHp: Float,
    ratio: Float,
    shield: Int,
    maxShield: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(GlassDeep.copy(alpha = 0.85f))
                .border(1.dp, GlassBorder, RoundedCornerShape(6.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFD92E55), ChiliRed),
                        ),
                    ),
            )
            Text(
                text = "${hp.toInt().coerceAtLeast(0)} / ${maxHp.toInt()}",
                color = CreamParchment,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 7.dp),
            )
        }
        if (maxShield > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(Icons.Rounded.Shield, null, tint = NexiCyan, modifier = Modifier.size(12.dp))
                for (i in 1..maxShield.coerceAtMost(4)) {
                    Box(
                        modifier = Modifier
                            .size(width = 7.dp, height = 10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (i <= shield) NexiCyan else Color.White.copy(alpha = 0.14f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun PassiveMiniSlot(
    iconKey: String,
    color: Color,
    level: Int,
) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(0.9.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = upgradeIcon(iconKey),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(12.dp),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(ObsidianVoid.copy(alpha = 0.9f))
                .padding(horizontal = 2.dp),
        ) {
            Text(
                text = "$level",
                color = CreamParchment,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, lineHeight = 8.sp),
            )
        }
    }
}

@Composable
private fun WaveTimerPill(
    wave: Int,
    clockText: String,
    secsLeft: Int,
    waveProg: Float,
    isEndless: Boolean,
) {
    val urgent = secsLeft <= 10
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GlassDeep.copy(alpha = 0.78f))
            .border(
                1.dp,
                if (urgent) ChiliRed.copy(alpha = 0.65f) else GlassBorder,
                RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 14.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (isEndless) "WAVE $wave ∞" else "WAVE $wave",
                color = if (isEndless) EvoGold else AmberGold,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp, letterSpacing = 1.sp),
            )
            Text(
                text = "•",
                color = CreamMuted.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = clockText,
                color = if (urgent) ChiliRed else CreamParchment,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(104.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(waveProg)
                    .fillMaxHeight()
                    .background(if (urgent) ChiliRed else AmberGold),
            )
        }
    }
}

@Composable
private fun BossHealthBar(
    name: String,
    ratio: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GlassDeep.copy(alpha = 0.86f))
            .border(1.dp, ChiliRed.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name.uppercase(),
                color = AmberGold,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp, letterSpacing = 1.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${(ratio.coerceIn(0f, 1f) * 100).toInt()}%",
                color = CreamParchment,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFB81D40), ChiliRed, Color(0xFFFF8FA3)),
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun HudCounterChip(
    icon: ImageVector,
    value: String,
    tint: Color,
) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(GlassDeep.copy(alpha = 0.78f))
            .border(1.dp, GlassBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = value,
            color = CreamParchment,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun CompactBuffChip(
    label: String,
    accent: Color,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(0.8.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(10.dp))
        }
        Text(
            text = label,
            color = lighten(accent, 0.25f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun DesktopAbilitySlot(
    keyLabel: String,
    name: String,
    icon: ImageVector,
    cooldownRatio: Float,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    val ready = cooldownRatio <= 0.01f
    Row(
        modifier = Modifier
            .testTag(tag)
            .clip(RoundedCornerShape(10.dp))
            .background(if (ready) accent.copy(alpha = 0.14f) else ObsidianVoid.copy(alpha = 0.65f))
            .border(1.dp, if (ready) accent.copy(alpha = 0.65f) else GlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (ready) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.05f)),
            contentAlignment = Alignment.Center,
        ) {
            if (!ready) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    drawArc(
                        color = accent.copy(alpha = 0.78f),
                        startAngle = -90f,
                        sweepAngle = (1f - cooldownRatio.coerceIn(0f, 1f)) * 360f,
                        useCenter = false,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            Icon(
                imageVector = icon,
                contentDescription = name,
                tint = if (ready) CreamParchment else CreamMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(15.dp),
            )
        }
        Column {
            KeycapBadge(key = keyLabel, accent = if (ready) accent else CreamMuted)
            Text(
                text = name,
                color = if (ready) CreamParchment else CreamMuted.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                maxLines = 1,
            )
        }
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
                        colors = listOf(accent.copy(alpha = 0.30f), GlassDeep.copy(alpha = 0.80f)),
                    )
                } else {
                    Brush.radialGradient(
                        colors = listOf(GlassDeep.copy(alpha = 0.78f), ObsidianVoid.copy(alpha = 0.86f)),
                    )
                },
            )
            .border(1.5.dp, if (ready) accent.copy(alpha = 0.82f) else GlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!ready) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                drawArc(
                    color = accent.copy(alpha = 0.72f),
                    startAngle = -90f,
                    sweepAngle = (1f - cooldownRatio.coerceIn(0f, 1f)) * 360f,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (ready) CreamParchment else CreamMuted.copy(alpha = 0.55f),
                modifier = Modifier.size((sizeDp * 0.34f).dp),
            )
            Text(
                text = label,
                color = if (ready) lighten(accent, 0.2f) else CreamMuted.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
