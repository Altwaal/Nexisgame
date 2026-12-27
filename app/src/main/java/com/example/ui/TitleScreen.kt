package com.example.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerRecords
import com.example.game.Difficulty
import com.example.game.GameCatalog
import com.example.game.HeroType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NexiCyanDark
import com.example.ui.theme.NightPlum
import com.example.ui.theme.SurfacePlum
import com.example.ui.theme.SurfacePlumElevated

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
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Heroes, 1=Perm Upgrades, 2=Trophies

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum),
    ) {
        val isLandscape = maxWidth > maxHeight
        val isNarrow = maxWidth < 380.dp
        val isShort = maxHeight < 700.dp

        AsyncImage(
            model = R.drawable.img_nexi_banner,
            contentDescription = "Nexi's Playground arena key art",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.42f,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to NightPlum.copy(alpha = 0.62f),
                            0.35f to NightPlum.copy(alpha = 0.42f),
                            0.72f to NightPlum.copy(alpha = 0.88f),
                            1.0f to NightPlum.copy(alpha = 0.98f),
                        ),
                    ),
                ),
        )

        if (isLandscape) {
            // Side-by-side Landscape Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left Pane: Brand, Records/Audio, Difficulty, Play CTA
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TopStatusAndAudioRow(
                        records = records,
                        soundEnabled = soundEnabled,
                        musicEnabled = musicEnabled,
                        onToggleSound = onToggleSound,
                        onToggleMusic = onToggleMusic,
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NEXI'S",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = NexiCyan,
                                letterSpacing = 5.sp,
                                fontSize = 15.sp,
                            ),
                        )
                        Text(
                            text = "PLAYGROUND",
                            style = MaterialTheme.typography.displaySmall.copy(
                                color = AmberGold,
                                letterSpacing = 2.sp,
                                fontSize = 30.sp,
                            ),
                        )
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = CreamParchment.copy(alpha = 0.85f),
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                        )
                    }

                    DifficultyBar(difficulty = difficulty, onSelectDifficulty = onSelectDifficulty)

                    ComicButton(
                        text = stringResource(R.string.action_play),
                        onClick = onPlay,
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = AmberGold,
                        shadowColor = AmberGoldDark,
                        height = 52.dp,
                        tag = "play_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Right Pane: Tabs + Scrollable Roster / Upgrades / Trophies
                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight(),
                ) {
                    TitleTabsRow(
                        activeTab = activeTab,
                        trophiesCount = records.trophies.size,
                        onSelectTab = { activeTab = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    TitleTabContent(
                        activeTab = activeTab,
                        selectedHero = selectedHero,
                        records = records,
                        onSelectHero = onSelectHero,
                        onBuyMetaUpgrade = onBuyMetaUpgrade,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        } else {
            // Mobile Portrait Layout (adapts cleanly to compact 360x640 phones and tall modern phones)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = if (isNarrow) 12.dp else 16.dp, vertical = if (isShort) 6.dp else 10.dp)
                    .widthIn(max = 560.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopStatusAndAudioRow(
                    records = records,
                    soundEnabled = soundEnabled,
                    musicEnabled = musicEnabled,
                    onToggleSound = onToggleSound,
                    onToggleMusic = onToggleMusic,
                )
                Spacer(Modifier.height(if (isShort) 4.dp else 10.dp))
                Text(
                    text = "NEXI'S",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = NexiCyan,
                        letterSpacing = if (isNarrow) 4.sp else 6.sp,
                        fontSize = if (isShort) 14.sp else 18.sp,
                    ),
                )
                Text(
                    text = "PLAYGROUND",
                    style = MaterialTheme.typography.displaySmall.copy(
                        color = AmberGold,
                        letterSpacing = if (isNarrow) 1.5.sp else 2.5.sp,
                        fontSize = when {
                            isShort -> 28.sp
                            isNarrow -> 31.sp
                            else -> 36.sp
                        },
                    ),
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = CreamParchment.copy(alpha = 0.85f),
                        letterSpacing = 0.6.sp,
                        fontSize = if (isNarrow) 9.5.sp else 11.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(if (isShort) 6.dp else 12.dp))
                DifficultyBar(difficulty = difficulty, onSelectDifficulty = onSelectDifficulty)
                Spacer(Modifier.height(if (isShort) 6.dp else 10.dp))
                TitleTabsRow(
                    activeTab = activeTab,
                    trophiesCount = records.trophies.size,
                    onSelectTab = { activeTab = it },
                )
                Spacer(Modifier.height(if (isShort) 6.dp else 8.dp))
                TitleTabContent(
                    activeTab = activeTab,
                    selectedHero = selectedHero,
                    records = records,
                    onSelectHero = onSelectHero,
                    onBuyMetaUpgrade = onBuyMetaUpgrade,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                Spacer(Modifier.height(if (isShort) 6.dp else 10.dp))
                ComicButton(
                    text = stringResource(R.string.action_play),
                    onClick = onPlay,
                    icon = Icons.Rounded.PlayArrow,
                    containerColor = AmberGold,
                    shadowColor = AmberGoldDark,
                    height = if (isShort) 50.dp else 56.dp,
                    tag = "play_button",
                    modifier = Modifier.fillMaxWidth(),
                )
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TopPill(label = "SILVER", value = "${records.silver}", accent = Color(0xFFE2E8F0))
            if (records.bestWave > 0) {
                TopPill(label = "BEST", value = "W${records.bestWave}", accent = AmberGold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
                onClick = onToggleMusic,
                modifier = Modifier
                    .testTag("title_music_toggle")
                    .clip(CircleShape)
                    .background(SurfacePlum.copy(alpha = 0.9f))
                    .border(2.dp, InkDark, CircleShape),
            ) {
                Icon(
                    imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                    contentDescription = stringResource(R.string.label_music),
                    tint = if (musicEnabled) NexiCyan else CreamMuted,
                )
            }
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .testTag("title_sound_toggle")
                    .clip(CircleShape)
                    .background(SurfacePlum.copy(alpha = 0.9f))
                    .border(2.dp, InkDark, CircleShape),
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = stringResource(R.string.label_sound),
                    tint = if (soundEnabled) AmberGold else CreamMuted,
                )
            }
        }
    }
}

@Composable
private fun DifficultyBar(
    difficulty: Difficulty,
    onSelectDifficulty: (Difficulty) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfacePlum.copy(alpha = 0.9f))
            .border(2.dp, InkDark, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Difficulty.entries.forEach { diff ->
            val selected = diff == difficulty
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("diff_${diff.id}")
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) AmberGold else Color.Transparent)
                    .clickable { onSelectDifficulty(diff) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = diff.label,
                    color = if (selected) InkDark else CreamMuted,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TabChip(
            label = "Heroes",
            selected = activeTab == 0,
            onClick = { onSelectTab(0) },
            tag = "tab_heroes",
            modifier = Modifier.weight(1f),
        )
        TabChip(
            label = "Upgrades",
            selected = activeTab == 1,
            onClick = { onSelectTab(1) },
            tag = "tab_upgrades",
            modifier = Modifier.weight(1f),
        )
        TabChip(
            label = "Trophies ($trophiesCount/${GameCatalog.trophies.size})",
            selected = activeTab == 2,
            onClick = { onSelectTab(2) },
            tag = "tab_trophies",
            modifier = Modifier.weight(1.2f),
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfacePlum.copy(alpha = 0.94f))
                            .border(2.dp, if (affordable) NexiCyan else InkDark, RoundedCornerShape(14.dp))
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfacePlumElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Upgrade, null, tint = NexiCyan)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${upg.name}  Lv $lvl/${upg.maxLevel}",
                                    color = CreamParchment,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                )
                                Text(
                                    text = upg.desc,
                                    color = CreamMuted,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                )
                            }
                        }
                        ComicButton(
                            text = if (maxed) "MAX" else "$cost",
                            onClick = { onBuyMetaUpgrade(upg.id) },
                            enabled = affordable,
                            containerColor = NexiCyan,
                            shadowColor = NexiCyanDark,
                            height = 48.dp,
                            tag = "buy_meta_${upg.id}",
                            modifier = Modifier.width(86.dp),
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (unlocked) SurfacePlumElevated.copy(alpha = 0.95f)
                                else SurfacePlum.copy(alpha = 0.72f)
                            )
                            .border(2.dp, if (unlocked) AmberGold else InkDark, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = t.name,
                            tint = if (unlocked) AmberGold else CreamMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t.name,
                                color = if (unlocked) CreamParchment else CreamMuted,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            )
                            Text(
                                text = t.desc,
                                color = CreamMuted,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            )
                        }
                        Text(
                            text = if (unlocked) "EARNED" else "+${t.rewardSilver}",
                            color = if (unlocked) LimeXp else AmberGold,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPill(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfacePlum.copy(alpha = 0.92f))
            .border(2.dp, InkDark, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = accent, modifier = Modifier.size(14.dp))
        Text(text = "$label $value", color = accent, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
    }
}

@Composable
private fun TabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SurfacePlumElevated else SurfacePlum.copy(alpha = 0.8f))
            .border(2.dp, if (selected) NexiCyan else InkDark, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) NexiCyan else CreamMuted,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroRowCard(
    hero: HeroType,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val border = if (selected) Color(hero.accentColor) else InkDark
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_card_${hero.name.lowercase()}")
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SurfacePlumElevated.copy(alpha = 0.96f) else SurfacePlum.copy(alpha = 0.9f))
            .border(if (selected) 2.5.dp else 2.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeroAvatarCanvas(hero = hero, modifier = Modifier.size(48.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = hero.displayName,
                    color = CreamParchment,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
                RarityPill(hero.title, Color(hero.accentColor))
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = hero.perkSummary,
                color = CreamMuted,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = upgradeIcon(hero.abilityIconKey),
                    contentDescription = hero.abilityName,
                    tint = Color(hero.abilityColorHex),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "${hero.abilityName}: ${hero.abilityDesc}",
                    color = Color(hero.abilityColorHex),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hero.bonusStats.maxShield > 0) {
            Icon(Icons.Rounded.Shield, "Starts with shield", tint = NexiCyan, modifier = Modifier.size(18.dp))
        }
    }
}
