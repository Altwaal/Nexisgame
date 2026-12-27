package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerRecords
import com.example.game.Difficulty
import com.example.game.GameCatalog
import com.example.game.HeroType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.EvoGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NexiCyanDark
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverAccent

@Composable
fun TitleScreen(
    selectedHero: HeroType,
    difficulty: Difficulty,
    records: PlayerRecords,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    onSelectHero: (HeroType) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onBuyMetaUpgrade: (String) -> Unit,
    onPlay: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    bannerPainter: Painter? = null,
    isDesktopMode: Boolean = false,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Heroes, 1=Armory, 2=Trophies

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val isWide = isDesktopMode || (maxWidth > maxHeight && maxWidth >= 640.dp)
        val isNarrow = maxWidth < 380.dp
        val isShort = maxHeight < 680.dp
        val heroAccent = Color(selectedHero.accentColor)

        // Atmospheric Backdrop (optional banner art + procedural cyber-nexus glow)
        CyberNexusBackdrop(
            heroAccent = heroAccent,
            bannerPainter = bannerPainter,
        )

        if (isWide) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1320.dp)
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp, vertical = 18.dp)
                    .align(Alignment.Center),
            ) {
                // Sleek Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = GameStrings.APP_PREFIX,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = NexiCyan,
                                    letterSpacing = 4.sp,
                                    fontSize = 18.sp,
                                ),
                            )
                            Text(
                                text = GameStrings.APP_TITLE,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    color = CreamParchment,
                                    letterSpacing = 2.4.sp,
                                    fontSize = 28.sp,
                                ),
                            )
                        }
                        Text(
                            text = GameStrings.TAGLINE,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = CreamMuted,
                                letterSpacing = 1.6.sp,
                                fontSize = 10.sp,
                            ),
                        )
                    }

                    TopStatusAndAudioRow(
                        records = records,
                        soundEnabled = soundEnabled,
                        musicEnabled = musicEnabled,
                        onToggleSound = onToggleSound,
                        onToggleMusic = onToggleMusic,
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Main Widescreen Stage: Left Showcase | Right Roster & Launch Controls
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    // Left: Hero Showcase Stage
                    HeroShowcasePanel(
                        hero = selectedHero,
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                    )

                    // Right: Tabs + Content + Launch Footer
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TitleTabsRow(
                            activeTab = activeTab,
                            trophiesCount = records.trophies.size,
                            onSelectTab = { activeTab = it },
                        )

                        GlassSurface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = GlassPanel.copy(alpha = 0.72f),
                            borderColor = GlassBorder,
                        ) {
                            TitleTabContent(
                                activeTab = activeTab,
                                selectedHero = selectedHero,
                                records = records,
                                onSelectHero = onSelectHero,
                                onBuyMetaUpgrade = onBuyMetaUpgrade,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                            )
                        }

                        // Launch Control Bar
                        GlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = GlassPanel.copy(alpha = 0.86f),
                            borderColor = GlassBorder,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DifficultyBar(
                                    difficulty = difficulty,
                                    onSelectDifficulty = onSelectDifficulty,
                                    modifier = Modifier.weight(1f),
                                )
                                ComicButton(
                                    text = GameStrings.ACTION_PLAY,
                                    onClick = onPlay,
                                    icon = Icons.Rounded.PlayArrow,
                                    keyHint = if (isDesktopMode) GameStrings.HINT_PLAY_ENTER else null,
                                    containerColor = AmberGold,
                                    shadowColor = AmberGoldDark,
                                    height = 48.dp,
                                    tag = "play_button",
                                    modifier = Modifier.widthIn(min = 180.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Portrait / Compact Mobile Layout
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = if (isNarrow) 12.dp else 16.dp, vertical = if (isShort) 8.dp else 12.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TopRecordPill(GameStrings.LABEL_SILVER, "${records.silver}", SilverAccent)
                        if (records.bestWave > 0) {
                            TopRecordPill(GameStrings.LABEL_BEST, "W${records.bestWave}", AmberGold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassIconButton(
                            icon = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = GameStrings.LABEL_MUSIC,
                            tint = if (musicEnabled) NexiCyan else CreamMuted,
                            onClick = onToggleMusic,
                            tag = "title_music_toggle",
                            sizeDp = 36.dp,
                        )
                        GlassIconButton(
                            icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = GameStrings.LABEL_SOUND,
                            tint = if (soundEnabled) AmberGold else CreamMuted,
                            onClick = onToggleSound,
                            tag = "title_sound_toggle",
                            sizeDp = 36.dp,
                        )
                    }
                }

                Spacer(Modifier.height(if (isShort) 6.dp else 10.dp))

                Text(
                    text = GameStrings.APP_PREFIX,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = NexiCyan,
                        letterSpacing = 5.sp,
                        fontSize = 12.sp,
                    ),
                )
                Text(
                    text = GameStrings.APP_TITLE,
                    style = MaterialTheme.typography.displaySmall.copy(
                        color = CreamParchment,
                        letterSpacing = 2.sp,
                        fontSize = if (isShort) 26.sp else 32.sp,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = GameStrings.TAGLINE,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = CreamMuted,
                        letterSpacing = 1.sp,
                        fontSize = 9.5.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(8.dp))

                // Compact Selected Hero Banner
                MobileHeroBanner(hero = selectedHero)

                Spacer(Modifier.height(8.dp))

                TitleTabsRow(
                    activeTab = activeTab,
                    trophiesCount = records.trophies.size,
                    onSelectTab = { activeTab = it },
                )

                Spacer(Modifier.height(6.dp))

                GlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = GlassPanel.copy(alpha = 0.72f),
                    borderColor = GlassBorder,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    TitleTabContent(
                        activeTab = activeTab,
                        selectedHero = selectedHero,
                        records = records,
                        onSelectHero = onSelectHero,
                        onBuyMetaUpgrade = onBuyMetaUpgrade,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                    )
                }

                Spacer(Modifier.height(8.dp))

                DifficultyBar(
                    difficulty = difficulty,
                    onSelectDifficulty = onSelectDifficulty,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                ComicButton(
                    text = GameStrings.ACTION_ENTER,
                    onClick = onPlay,
                    icon = Icons.Rounded.PlayArrow,
                    containerColor = AmberGold,
                    shadowColor = AmberGoldDark,
                    height = if (isShort) 48.dp else 52.dp,
                    tag = "play_button",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun CyberNexusBackdrop(
    heroAccent: Color,
    bannerPainter: Painter?,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (bannerPainter != null) {
            Image(
                painter = bannerPainter,
                contentDescription = GameStrings.APP_NAME,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Procedural glowing cyber-nexus ambient stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Hero accent ambient radial pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        heroAccent.copy(alpha = 0.20f),
                        NexiCyan.copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.26f, h * 0.48f),
                    radius = maxOf(w, h) * 0.48f,
                ),
                center = Offset(w * 0.26f, h * 0.48f),
                radius = maxOf(w, h) * 0.48f,
            )

            // Secondary violet/indigo horizon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4F46E5).copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.82f, h * 0.20f),
                    radius = maxOf(w, h) * 0.42f,
                ),
                center = Offset(w * 0.82f, h * 0.20f),
                radius = maxOf(w, h) * 0.42f,
            )

            // Subtle architectural grid lines
            val step = 54.dp.toPx()
            val gridColor = Color.White.copy(alpha = 0.025f)
            var x = 0f
            while (x < w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Concentric portal rings on left showcase axis
            val ringCenter = Offset(w * 0.24f, h * 0.42f)
            val baseR = minOf(w, h) * 0.20f
            drawCircle(
                color = heroAccent.copy(alpha = 0.10f),
                radius = baseR,
                center = ringCenter,
                style = Stroke(width = 1.2f),
            )
            drawCircle(
                color = NexiCyan.copy(alpha = 0.06f),
                radius = baseR * 1.45f,
                center = ringCenter,
                style = Stroke(width = 1f),
            )
        }

        // Deep obsidian vignette scrim for razor-sharp UI contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianVoid.copy(alpha = 0.72f),
                            0.35f to ObsidianVoid.copy(alpha = 0.45f),
                            0.78f to ObsidianVoid.copy(alpha = 0.78f),
                            1.0f to ObsidianVoid.copy(alpha = 0.94f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun HeroShowcasePanel(
    hero: HeroType,
    modifier: Modifier = Modifier,
) {
    val accent = Color(hero.accentColor)
    val weapon = hero.startingWeapon
    val evo = GameCatalog.evolutionFor(weapon)
    val pairedPassive = evo?.let { GameCatalog.passiveDef(it.passiveId) }
    val stats = hero.bonusStats

    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        backgroundColor = GlassPanel.copy(alpha = 0.78f),
        borderColor = accent.copy(alpha = 0.35f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top badge row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RarityPill(hero.title.uppercase(), accent)
                if (stats.maxShield > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = NexiCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = "+${stats.maxShield} SHIELD",
                            color = NexiCyan,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        )
                    }
                }
            }

            // Center Pedestal & Hero Avatar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(136.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.32f), Color.Transparent),
                                center = Offset(size.width / 2f, size.height * 0.80f),
                                radius = size.width * 0.44f,
                            ),
                            topLeft = Offset(size.width * 0.14f, size.height * 0.68f),
                            size = androidx.compose.ui.geometry.Size(size.width * 0.72f, size.height * 0.22f),
                        )
                    }
                    HeroAvatarCanvas(hero = hero, modifier = Modifier.size(120.dp), showPedestalGlow = true)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = hero.displayName.uppercase(),
                    color = CreamParchment,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, letterSpacing = 2.sp),
                )
                Text(
                    text = hero.perkSummary,
                    color = CreamMuted,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Hero Base Stat Bars
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassDeep.copy(alpha = 0.65f))
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                StatMeterBar(
                    label = "MAX HP",
                    ratio = (stats.maxHp / 130f).coerceIn(0f, 1f),
                    color = ChiliRed,
                    valueText = "${stats.maxHp.toInt()}",
                )
                StatMeterBar(
                    label = "SPEED",
                    ratio = (stats.speed / 9.6f).coerceIn(0f, 1f),
                    color = NexiCyan,
                    valueText = "${"%.1f".format(stats.speed)}",
                )
                StatMeterBar(
                    label = "DAMAGE",
                    ratio = (stats.dmgMult / 1.35f).coerceIn(0f, 1f),
                    color = AmberGold,
                    valueText = "${(stats.dmgMult * 100).toInt()}%",
                )
                StatMeterBar(
                    label = "CRIT / LUCK",
                    ratio = ((stats.critChance + stats.luck) / 0.45f).coerceIn(0f, 1f),
                    color = LimeXp,
                    valueText = "${(stats.critChance * 100).toInt()}% • +${(stats.luck * 100).toInt()}%",
                )
            }

            Spacer(Modifier.height(10.dp))

            // Signature Ability + Evolution Preview
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassDeep.copy(alpha = 0.72f))
                        .border(1.dp, Color(hero.abilityColorHex).copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(hero.abilityColorHex).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = upgradeIcon(hero.abilityIconKey),
                            contentDescription = hero.abilityName,
                            tint = Color(hero.abilityColorHex),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${GameStrings.LABEL_SIGNATURE}: ${hero.abilityName}",
                            color = Color(hero.abilityColorHex),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            maxLines = 1,
                        )
                        Text(
                            text = hero.abilityDesc,
                            color = CreamMuted,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (evo != null && pairedPassive != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EvoGold.copy(alpha = 0.08f))
                            .border(1.dp, EvoGold.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WeaponGlyphBadge(
                            type = weapon,
                            borderColor = EvoGold.copy(alpha = 0.7f),
                            modifier = Modifier.size(30.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, null, tint = EvoGold, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "${GameStrings.LABEL_EVOLUTION} → ${evo.evolvedName}",
                                    color = EvoGold,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${weapon.displayName} Lv5 + ${pairedPassive.name}",
                                color = CreamMuted,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileHeroBanner(hero: HeroType) {
    val accent = Color(hero.accentColor)
    val evo = GameCatalog.evolutionFor(hero.startingWeapon)
    val pairedPassive = evo?.let { GameCatalog.passiveDef(it.passiveId) }

    GlassSurface(
        shape = RoundedCornerShape(14.dp),
        backgroundColor = GlassPanel.copy(alpha = 0.80f),
        borderColor = accent.copy(alpha = 0.36f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeroAvatarCanvas(hero = hero, modifier = Modifier.size(56.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = hero.displayName,
                        color = CreamParchment,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    RarityPill(hero.title, accent)
                }
                Text(
                    text = hero.perkSummary,
                    color = CreamMuted,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (evo != null && pairedPassive != null) {
                    Text(
                        text = "★ ${hero.startingWeapon.displayName} + ${pairedPassive.shortName} → ${evo.evolvedName}",
                        color = EvoGold,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopStatusAndAudioRow(
    records: PlayerRecords,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopRecordPill(GameStrings.LABEL_SILVER, "${records.silver}", SilverAccent)
        if (records.bestWave > 0) {
            TopRecordPill(GameStrings.LABEL_BEST, "W${records.bestWave}", AmberGold)
        }
        Spacer(Modifier.width(4.dp))
        GlassIconButton(
            icon = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
            contentDescription = GameStrings.LABEL_MUSIC,
            tint = if (musicEnabled) NexiCyan else CreamMuted,
            onClick = onToggleMusic,
            tag = "title_music_toggle",
        )
        GlassIconButton(
            icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = GameStrings.LABEL_SOUND,
            tint = if (soundEnabled) AmberGold else CreamMuted,
            onClick = onToggleSound,
            tag = "title_sound_toggle",
        )
    }
}

@Composable
private fun TopRecordPill(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GlassDeep.copy(alpha = 0.80f))
            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = accent, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            color = CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.7.sp),
        )
        Text(
            text = value,
            color = accent,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun DifficultyBar(
    difficulty: Difficulty,
    onSelectDifficulty: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(GlassDeep.copy(alpha = 0.86f))
            .border(1.dp, GlassBorder, RoundedCornerShape(11.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Difficulty.entries.forEach { diff ->
            val selected = diff == difficulty
            val activeAccent = when (diff) {
                Difficulty.CHILL -> LimeXp
                Difficulty.NORMAL -> NexiCyan
                Difficulty.CHAOS -> ChiliRed
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("diff_${diff.id}")
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) activeAccent.copy(alpha = 0.22f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) activeAccent.copy(alpha = 0.7f) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable { onSelectDifficulty(diff) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = diff.label,
                    color = if (selected) activeAccent else CreamMuted,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TitleTabsRow(
    activeTab: Int,
    trophiesCount: Int,
    onSelectTab: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GlassDeep.copy(alpha = 0.78f))
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TabSegment(
            label = GameStrings.TAB_HEROES,
            selected = activeTab == 0,
            onClick = { onSelectTab(0) },
            tag = "tab_heroes",
            modifier = Modifier.weight(1f),
        )
        TabSegment(
            label = GameStrings.TAB_ARMORY,
            selected = activeTab == 1,
            onClick = { onSelectTab(1) },
            tag = "tab_upgrades",
            modifier = Modifier.weight(1f),
        )
        TabSegment(
            label = "${GameStrings.TAB_TROPHIES} $trophiesCount/${GameCatalog.trophies.size}",
            selected = activeTab == 2,
            onClick = { onSelectTab(2) },
            tag = "tab_trophies",
            modifier = Modifier.weight(1.25f),
        )
    }
}

@Composable
private fun TabSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) GlassPanelElevated else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) NexiCyan.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) NexiCyan else CreamMuted,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TitleTabContent(
    activeTab: Int,
    selectedHero: HeroType,
    records: PlayerRecords,
    onSelectHero: (HeroType) -> Unit,
    onBuyMetaUpgrade: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (activeTab) {
            0 -> {
                HeroType.entries.forEach { hero ->
                    HeroRowCard(
                        hero = hero,
                        selected = hero == selectedHero,
                        onClick = { onSelectHero(hero) },
                    )
                }
            }

            1 -> {
                GameCatalog.metaUpgrades.forEach { upg ->
                    val lvl = when (upg.id) {
                        "hp" -> records.metaHp
                        "dmg" -> records.metaDmg
                        "spd" -> records.metaSpd
                        else -> records.metaGold
                    }
                    val maxed = lvl >= upg.maxLevel
                    val cost = upg.baseCost * (lvl + 1)
                    val affordable = !maxed && records.silver >= cost
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassDeep.copy(alpha = 0.72f))
                            .border(
                                1.dp,
                                if (affordable) NexiCyan.copy(alpha = 0.48f) else GlassBorder,
                                RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NexiCyan.copy(alpha = 0.12f))
                                    .border(1.dp, NexiCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Upgrade, null, tint = NexiCyan, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = upg.name,
                                        color = CreamParchment,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    )
                                    LevelPips(level = lvl, maxLevel = upg.maxLevel, activeColor = NexiCyan, pipSize = 5.dp)
                                }
                                Text(
                                    text = upg.desc,
                                    color = CreamMuted,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        ComicButton(
                            text = if (maxed) GameStrings.ACTION_MAX else "$cost",
                            onClick = { onBuyMetaUpgrade(upg.id) },
                            enabled = affordable,
                            containerColor = NexiCyan,
                            shadowColor = NexiCyanDark,
                            height = 40.dp,
                            tag = "buy_meta_${upg.id}",
                            modifier = Modifier.width(82.dp),
                        )
                    }
                }
            }

            else -> {
                GameCatalog.trophies.forEach { t ->
                    val unlocked = t.id in records.trophies
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (unlocked) AmberGold.copy(alpha = 0.08f)
                                else GlassDeep.copy(alpha = 0.56f),
                            )
                            .border(
                                1.dp,
                                if (unlocked) AmberGold.copy(alpha = 0.48f) else GlassBorder,
                                RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (unlocked) AmberGold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = t.name,
                                tint = if (unlocked) AmberGold else CreamMuted.copy(alpha = 0.45f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t.name,
                                color = if (unlocked) CreamParchment else CreamMuted,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                            )
                            Text(
                                text = t.desc,
                                color = CreamMuted.copy(alpha = if (unlocked) 0.9f else 0.7f),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                            )
                        }
                        RarityPill(
                            label = if (unlocked) GameStrings.ACTION_EARNED else "+${t.rewardSilver}",
                            color = if (unlocked) LimeXp else AmberGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroRowCard(
    hero: HeroType,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = Color(hero.accentColor)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_card_${hero.name.lowercase()}")
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) accent.copy(alpha = 0.12f)
                else GlassDeep.copy(alpha = 0.65f),
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent.copy(alpha = 0.85f) else GlassBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeroAvatarCanvas(hero = hero, modifier = Modifier.size(46.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = hero.displayName,
                    color = CreamParchment,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                )
                RarityPill(hero.title, accent)
            }
            Text(
                text = hero.perkSummary,
                color = CreamMuted,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        WeaponGlyphBadge(
            type = hero.startingWeapon,
            borderColor = accent.copy(alpha = if (selected) 0.85f else 0.35f),
            modifier = Modifier.size(34.dp),
        )
    }
}
