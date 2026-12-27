package com.example.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.DraftCardKind
import com.example.game.GameCatalog
import com.example.game.GameScreen
import com.example.game.HudSnapshot
import com.example.game.ShopOffer
import com.example.game.UpgradeCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.EvoGold
import com.example.ui.theme.EvoMagenta
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.LimeXp
import com.example.ui.theme.LimeXpDark
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NexiCyanDark
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverAccent

@Composable
fun DraftOverlay(
    title: String,
    subtitle: String,
    choices: List<UpgradeCard>,
    accent: Color,
    onPick: (UpgradeCard) -> Unit,
    rerollsLeft: Int = 0,
    onReroll: (() -> Unit)? = null,
    isDesktopMode: Boolean = false,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isWide = isDesktopMode || maxWidth > maxHeight
        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 860.dp else 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title.uppercase(),
                    color = accent,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp, letterSpacing = 2.4.sp),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    color = CreamMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }

            // 3-Card Iconic Presentation
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    choices.forEachIndexed { idx, card ->
                        DraftCardVertical(
                            card = card,
                            keyIndex = if (isDesktopMode) idx + 1 else null,
                            onPick = { onPick(card) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    choices.forEachIndexed { idx, card ->
                        DraftCardHorizontal(
                            card = card,
                            keyIndex = if (isDesktopMode) idx + 1 else null,
                            onPick = { onPick(card) },
                        )
                    }
                }
            }

            // Reroll Button
            if (onReroll != null) {
                ComicButton(
                    text = "${GameStrings.ACTION_REROLL} ($rerollsLeft)",
                    onClick = onReroll,
                    enabled = rerollsLeft > 0,
                    icon = Icons.Rounded.Refresh,
                    keyHint = if (isDesktopMode) GameStrings.HINT_REROLL_KEY else null,
                    containerColor = NexiCyan,
                    shadowColor = NexiCyanDark,
                    height = 42.dp,
                    tag = "draft_reroll_button",
                    modifier = Modifier.widthIn(min = 176.dp),
                )
            }
        }
    }
}

@Composable
private fun draftRibbonMeta(card: UpgradeCard): Triple<String, Color, Boolean> = when (card.kind) {
    DraftCardKind.EVOLUTION -> Triple("★ EVOLUTION ★", EvoGold, true)
    DraftCardKind.NEW_WEAPON -> Triple("NEW WEAPON", LimeXp, false)
    DraftCardKind.WEAPON_UPGRADE -> Triple("LV ${card.fromLevel} → ${card.toLevel}", NexiCyan, false)
    DraftCardKind.PASSIVE_NEW -> Triple("NEW PASSIVE", Color(0xFF86EFAC), false)
    DraftCardKind.PASSIVE_UPGRADE -> Triple("LV ${card.fromLevel} → ${card.toLevel}", Color(0xFFA78BFA), false)
    DraftCardKind.SHRINE_BOON -> Triple("SHRINE BOON", NexiCyan, false)
    DraftCardKind.STAT_BOON -> Triple(card.rarity.label, card.rarity.color, false)
}

@Composable
private fun DraftCardVertical(
    card: UpgradeCard,
    keyIndex: Int?,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (ribbonLabel, ribbonColor, isEvo) = draftRibbonMeta(card)
    val cardAccent = if (isEvo) EvoGold else ribbonColor
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .testTag("draft_card_${card.id}")
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (isEvo) {
                        listOf(Color(0xFF33182E).copy(alpha = 0.96f), GlassDeep.copy(alpha = 0.96f))
                    } else {
                        listOf(GlassPanelElevated.copy(alpha = 0.94f), GlassPanel.copy(alpha = 0.94f))
                    },
                ),
            )
            .border(if (isEvo) 1.8.dp else 1.1.dp, cardAccent.copy(alpha = if (isEvo) 0.9f else 0.55f), shape)
            .clickable(onClick = onPick)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Top Keycap + Ribbon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (keyIndex != null) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (keyIndex != null) {
                KeycapBadge(key = "$keyIndex", accent = cardAccent)
            }
            RarityPill(label = ribbonLabel, color = ribbonColor)
            if (keyIndex != null) {
                Spacer(Modifier.width(18.dp))
            }
        }

        // Hero Icon Tile
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(cardAccent.copy(alpha = 0.28f), GlassDeep.copy(alpha = 0.85f)),
                    ),
                )
                .border(1.2.dp, cardAccent.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (card.weaponType != null && (card.kind == DraftCardKind.WEAPON_UPGRADE || card.kind == DraftCardKind.NEW_WEAPON || isEvo)) {
                Icon(
                    imageVector = weaponIcon(card.weaponType),
                    contentDescription = card.title,
                    tint = cardAccent,
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Icon(
                    imageVector = upgradeIcon(card.iconKey),
                    contentDescription = card.title,
                    tint = cardAccent,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Text(
            text = card.title,
            color = CreamParchment,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        // Stat delta / upgrade note
        Text(
            text = card.statDelta.ifBlank { card.subtitle },
            color = if (isEvo) EvoGold else LimeXp,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
            ),
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        if (!card.synergyHint.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianVoid.copy(alpha = 0.55f))
                    .border(0.8.dp, if (isEvo) EvoMagenta.copy(alpha = 0.45f) else GlassBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = card.synergyHint,
                    color = if (isEvo) EvoGold else NexiCyan.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DraftCardHorizontal(
    card: UpgradeCard,
    keyIndex: Int?,
    onPick: () -> Unit,
) {
    val (ribbonLabel, ribbonColor, isEvo) = draftRibbonMeta(card)
    val cardAccent = if (isEvo) EvoGold else ribbonColor
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("draft_card_${card.id}")
            .clip(shape)
            .background(
                if (isEvo) Color(0xFF33182E).copy(alpha = 0.96f) else GlassPanelElevated.copy(alpha = 0.94f),
            )
            .border(if (isEvo) 1.6.dp else 1.dp, cardAccent.copy(alpha = if (isEvo) 0.9f else 0.55f), shape)
            .clickable(onClick = onPick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cardAccent.copy(alpha = 0.18f))
                .border(1.dp, cardAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (card.weaponType != null) weaponIcon(card.weaponType) else upgradeIcon(card.iconKey),
                contentDescription = card.title,
                tint = cardAccent,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (keyIndex != null) KeycapBadge(key = "$keyIndex", accent = cardAccent)
                Text(
                    text = card.title,
                    color = CreamParchment,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                RarityPill(ribbonLabel, ribbonColor)
            }
            Text(
                text = card.statDelta.ifBlank { card.subtitle },
                color = if (isEvo) EvoGold else LimeXp,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!card.synergyHint.isNullOrBlank()) {
                Text(
                    text = card.synergyHint,
                    color = NexiCyan.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ShopScreen(
    hud: HudSnapshot,
    onBuy: (Int) -> Unit,
    onReroll: () -> Unit,
    onSellWeapon: (Int) -> Unit,
    onNextWave: () -> Unit,
    isDesktopMode: Boolean = false,
) {
    val weaponOffers = hud.shopOffers.filterIsInstance<ShopOffer.WeaponOffer>()
    val relicOffers = hud.shopOffers.filterIsInstance<ShopOffer.RelicOffer>()
    val itemOffers = hud.shopOffers.filterIsInstance<ShopOffer.ItemOffer>()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        val isWide = isDesktopMode || (maxWidth > maxHeight && maxWidth >= 680.dp)

        if (isWide) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1320.dp)
                    .fillMaxSize()
                    .align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left Pane: Categorized Shop Offers
                Column(
                    modifier = Modifier
                        .weight(0.64f)
                        .fillMaxHeight(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = GameStrings.LABEL_WAVE_SHOP,
                                color = CreamParchment,
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            RarityPill("WAVE ${hud.wave} CLEARED", LimeXp)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(GlassPanel)
                                .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${hud.gold}",
                                color = AmberGold,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (weaponOffers.isNotEmpty()) {
                            ShopCategorySection(
                                title = GameStrings.SHOP_WEAPONS,
                                offers = weaponOffers,
                                hud = hud,
                                onBuy = onBuy,
                            )
                        }
                        if (relicOffers.isNotEmpty()) {
                            ShopCategorySection(
                                title = GameStrings.SHOP_RELICS,
                                offers = relicOffers,
                                hud = hud,
                                onBuy = onBuy,
                            )
                        }
                        if (itemOffers.isNotEmpty()) {
                            ShopCategorySection(
                                title = GameStrings.SHOP_ITEMS,
                                offers = itemOffers,
                                hud = hud,
                                onBuy = onBuy,
                            )
                        }
                    }
                }

                // Right Sidebar: Live Stats, Weapons (Sell), Passives, Evolution Tracker, Actions
                GlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = GlassPanel.copy(alpha = 0.88f),
                    borderColor = GlassBorder,
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Live stat summary grid
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlassDeep.copy(alpha = 0.72f))
                                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                            ) {
                                MiniStat("HP", "${hud.stats.maxHp.toInt()}")
                                MiniStat("DMG", "${(hud.stats.dmgMult * 100).toInt()}%")
                                MiniStat("SPD", "${"%.1f".format(hud.stats.speed)}")
                                MiniStat("CRIT", "${(hud.stats.critChance * 100).toInt()}%")
                                MiniStat("SHD", "${hud.stats.maxShield}")
                            }

                            // Equipped Weapons (click to sell)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${GameStrings.LABEL_WEAPONS} (${hud.weapons.size}/${hud.maxWeapons}) • Click to sell",
                                    color = CreamMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    hud.weapons.forEach { w ->
                                        Column(
                                            modifier = Modifier
                                                .testTag("sell_weapon_${w.id}")
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(GlassDeep.copy(alpha = 0.7f))
                                                .border(
                                                    1.dp,
                                                    if (w.isEvolved) EvoGold else w.rarity.color.copy(alpha = 0.55f),
                                                    RoundedCornerShape(10.dp),
                                                )
                                                .clickable(enabled = hud.weapons.size > 1) { onSellWeapon(w.id) }
                                                .padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            WeaponGlyphBadge(
                                                type = w.type,
                                                borderColor = w.rarity.color,
                                                level = w.level,
                                                isEvolved = w.isEvolved,
                                                modifier = Modifier.size(34.dp),
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (w.isEvolved) "EVO" else "LV ${w.level}",
                                                color = if (w.isEvolved) EvoGold else CreamParchment,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            )
                                            if (hud.weapons.size > 1) {
                                                Text(
                                                    text = "+${w.sellValue}",
                                                    color = AmberGold,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Evolution hints tracker
                            if (hud.evolutionHints.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = "${GameStrings.LABEL_EVOLUTION} SYNERGIES",
                                        color = EvoGold,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    )
                                    hud.evolutionHints.take(4).forEach { hint ->
                                        val tint = when {
                                            hint.isEvolved -> EvoGold
                                            hint.isReady -> LimeXp
                                            else -> CreamMuted
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(GlassDeep.copy(alpha = 0.65f))
                                                .border(
                                                    0.8.dp,
                                                    if (hint.isReady || hint.isEvolved) tint.copy(alpha = 0.5f) else GlassBorder,
                                                    RoundedCornerShape(8.dp),
                                                )
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${hint.weaponName} + ${hint.passiveName}",
                                                color = CreamParchment,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = when {
                                                    hint.isEvolved -> "EVO"
                                                    hint.isReady -> "READY"
                                                    else -> "L${hint.weaponLevel}/5 • P${hint.passiveLevel}"
                                                },
                                                color = tint,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Relics
                            if (hud.relics.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = "${GameStrings.LABEL_RELICS} (${hud.relics.size})",
                                        color = AmberGold,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        hud.relics.forEach { r ->
                                            RelicBadge(relic = r, modifier = Modifier.size(28.dp), iconSize = 16.dp)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ComicButton(
                                text = "${GameStrings.ACTION_REROLL} (${hud.rerollCost})",
                                onClick = onReroll,
                                enabled = hud.gold >= hud.rerollCost,
                                icon = Icons.Rounded.Refresh,
                                keyHint = if (isDesktopMode) GameStrings.HINT_REROLL_KEY else null,
                                containerColor = NexiCyan,
                                shadowColor = NexiCyanDark,
                                height = 44.dp,
                                tag = "reroll_button",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ComicButton(
                                text = GameStrings.ACTION_NEXT_WAVE,
                                onClick = onNextWave,
                                icon = Icons.Rounded.PlayArrow,
                                keyHint = if (isDesktopMode) GameStrings.HINT_PLAY_ENTER else null,
                                containerColor = LimeXp,
                                shadowColor = LimeXpDark,
                                height = 48.dp,
                                tag = "next_wave_button",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        } else {
            // Mobile Portrait Shop
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .align(Alignment.Center),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(GameStrings.LABEL_WAVE_SHOP, color = CreamParchment, style = MaterialTheme.typography.headlineMedium)
                        Text("Wave ${hud.wave} Cleared", color = LimeXp, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassPanel)
                            .border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = AmberGold, modifier = Modifier.size(16.dp))
                        Text("${hud.gold}", color = AmberGold, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (weaponOffers.isNotEmpty()) {
                        ShopCategorySectionPortrait(GameStrings.SHOP_WEAPONS, weaponOffers, hud, onBuy)
                    }
                    if (relicOffers.isNotEmpty()) {
                        ShopCategorySectionPortrait(GameStrings.SHOP_RELICS, relicOffers, hud, onBuy)
                    }
                    if (itemOffers.isNotEmpty()) {
                        ShopCategorySectionPortrait(GameStrings.SHOP_ITEMS, itemOffers, hud, onBuy)
                    }
                    if (hud.weapons.isNotEmpty()) {
                        Text(
                            text = "${GameStrings.LABEL_WEAPONS} (${hud.weapons.size}/${hud.maxWeapons}) • Tap to sell",
                            color = CreamMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            hud.weapons.forEach { w ->
                                Column(
                                    modifier = Modifier
                                        .testTag("sell_weapon_${w.id}")
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GlassPanel.copy(alpha = 0.85f))
                                        .border(
                                            1.dp,
                                            if (w.isEvolved) EvoGold else w.rarity.color.copy(alpha = 0.55f),
                                            RoundedCornerShape(10.dp),
                                        )
                                        .clickable(enabled = hud.weapons.size > 1) { onSellWeapon(w.id) }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    WeaponGlyphBadge(
                                        type = w.type,
                                        borderColor = w.rarity.color,
                                        level = w.level,
                                        isEvolved = w.isEvolved,
                                        modifier = Modifier.size(34.dp),
                                    )
                                    if (hud.weapons.size > 1) {
                                        Text(
                                            text = "+${w.sellValue}",
                                            color = AmberGold,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ComicButton(
                        text = "${GameStrings.ACTION_REROLL} (${hud.rerollCost})",
                        onClick = onReroll,
                        enabled = hud.gold >= hud.rerollCost,
                        icon = Icons.Rounded.Refresh,
                        containerColor = NexiCyan,
                        shadowColor = NexiCyanDark,
                        tag = "reroll_button",
                        modifier = Modifier.weight(1f),
                    )
                    ComicButton(
                        text = GameStrings.ACTION_NEXT_WAVE,
                        onClick = onNextWave,
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = LimeXp,
                        shadowColor = LimeXpDark,
                        tag = "next_wave_button",
                        modifier = Modifier.weight(1.25f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopCategorySectionPortrait(
    title: String,
    offers: List<ShopOffer>,
    hud: HudSnapshot,
    onBuy: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
        )
        offers.forEach { offer ->
            ShopOfferCard(offer = offer, hud = hud, onBuy = onBuy, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ShopCategorySection(
    title: String,
    offers: List<ShopOffer>,
    hud: HudSnapshot,
    onBuy: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 1.4.sp),
        )
        offers.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { offer ->
                    ShopOfferCard(
                        offer = offer,
                        hud = hud,
                        onBuy = onBuy,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ShopOfferCard(
    offer: ShopOffer,
    hud: HudSnapshot,
    onBuy: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canAfford = !offer.purchased && hud.gold >= offer.price
    val isWeapon = offer is ShopOffer.WeaponOffer
    val canMerge = offer is ShopOffer.WeaponOffer && offer.canMerge
    val isEvo = offer is ShopOffer.WeaponOffer && offer.isEvolutionOffer
    val slotFull = offer is ShopOffer.WeaponOffer && !offer.canMerge && hud.weapons.size >= hud.maxWeapons
    val enabled = canAfford && !slotFull

    val borderColor = when {
        offer.purchased -> GlassBorder
        isEvo -> EvoGold
        canMerge -> LimeXp.copy(alpha = 0.72f)
        offer is ShopOffer.RelicOffer -> Color(offer.relic.colorHex).copy(alpha = 0.65f)
        else -> offer.rarity.color.copy(alpha = 0.45f)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (offer.purchased) GlassDeep.copy(alpha = 0.35f) else GlassPanel.copy(alpha = 0.9f))
            .border(if (isEvo && !offer.purchased) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (offer) {
            is ShopOffer.WeaponOffer -> {
                WeaponGlyphBadge(
                    type = offer.weaponType,
                    borderColor = if (isEvo) EvoGold else offer.rarity.color,
                    level = offer.currentLevel,
                    isEvolved = isEvo,
                    modifier = Modifier.size(38.dp),
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = if (isEvo && offer.evoName != null) offer.evoName else offer.weaponType.displayName,
                            color = if (isEvo) EvoGold else CreamParchment,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val pillLabel = when {
                            isEvo && !offer.purchased -> "EVO!"
                            canMerge && !offer.purchased -> "LV ${offer.currentLevel}→${offer.nextLevel}"
                            else -> "LV ${offer.nextLevel}"
                        }
                        RarityPill(pillLabel, if (isEvo) EvoGold else if (canMerge) LimeXp else offer.rarity.color)
                    }
                    Text(
                        text = when {
                            isEvo -> GameCatalog.evolutionFor(offer.weaponType)?.summary ?: offer.weaponType.desc
                            canMerge -> GameCatalog.weaponLevelSpec(offer.weaponType, offer.nextLevel).upgradeNote
                            else -> offer.weaponType.desc
                        },
                        color = if (isEvo) EvoGold.copy(alpha = 0.92f) else if (canMerge) LimeXp else CreamMuted,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        maxLines = if (isEvo) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            is ShopOffer.ItemOffer -> {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(offer.rarity.color.copy(alpha = 0.14f))
                        .border(1.dp, offer.rarity.color.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(upgradeIcon(offer.item.iconKey), offer.item.name, tint = offer.rarity.color, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = offer.item.name,
                        color = CreamParchment,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = offer.item.desc,
                        color = LimeXp,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            is ShopOffer.RelicOffer -> {
                val relicColor = Color(offer.relic.colorHex)
                RelicBadge(relic = offer.relic, modifier = Modifier.size(38.dp), iconSize = 20.dp)
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = offer.relic.name,
                            color = CreamParchment,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        RarityPill("RELIC", relicColor)
                    }
                    Text(
                        text = offer.relic.desc,
                        color = AmberGold,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        ComicButton(
            text = when {
                offer.purchased -> GameStrings.ACTION_OWNED
                slotFull -> GameStrings.ACTION_FULL
                isEvo -> "EVO ${offer.price}"
                isWeapon && canMerge -> "UP ${offer.price}"
                else -> "${offer.price}"
            },
            onClick = { onBuy(offer.id) },
            enabled = enabled,
            containerColor = if (isEvo) EvoGold else if (canMerge) LimeXp else AmberGold,
            shadowColor = if (isEvo) AmberGoldDark else if (canMerge) LimeXpDark else AmberGoldDark,
            height = 38.dp,
            tag = "shop_offer_${offer.id}",
            modifier = Modifier.width(84.dp),
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.6.sp),
        )
        Text(
            text = value,
            color = CreamParchment,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
fun PauseOverlay(
    hud: HudSnapshot,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onToggleSound: (() -> Unit)? = null,
    onToggleMusic: (() -> Unit)? = null,
    onNextTrack: (() -> Unit)? = null,
    isDesktopMode: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            shape = RoundedCornerShape(20.dp),
            backgroundColor = GlassPanel.copy(alpha = 0.94f),
            borderColor = NexiCyan.copy(alpha = 0.45f),
            modifier = Modifier
                .widthIn(max = if (isDesktopMode) 560.dp else 460.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = GameStrings.LABEL_PAUSED,
                            color = NexiCyan,
                            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp),
                        )
                        Text(
                            text = "${hud.hero.displayName} • ${hud.biomeName}",
                            color = CreamMuted,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        )
                    }
                    if (onToggleSound != null || onToggleMusic != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (onNextTrack != null && hud.musicEnabled) {
                                GlassIconButton(
                                    icon = Icons.Rounded.SkipNext,
                                    contentDescription = GameStrings.LABEL_NEXT_TRACK,
                                    tint = NexiCyan,
                                    onClick = onNextTrack,
                                    sizeDp = 34.dp,
                                )
                            }
                            if (onToggleMusic != null) {
                                GlassIconButton(
                                    icon = if (hud.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                    contentDescription = GameStrings.LABEL_MUSIC,
                                    tint = if (hud.musicEnabled) NexiCyan else CreamMuted,
                                    onClick = onToggleMusic,
                                    sizeDp = 34.dp,
                                )
                            }
                            if (onToggleSound != null) {
                                GlassIconButton(
                                    icon = if (hud.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = GameStrings.LABEL_SOUND,
                                    tint = if (hud.soundEnabled) AmberGold else CreamMuted,
                                    onClick = onToggleSound,
                                    sizeDp = 34.dp,
                                )
                            }
                        }
                    }
                }

                // Live Stats summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassDeep.copy(alpha = 0.72f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    MiniStat("WAVE", "${hud.wave}")
                    MiniStat("LEVEL", "${hud.level}")
                    MiniStat("KOs", "${hud.kills}")
                    MiniStat("TIME", formatElapsed(hud.runElapsedTime))
                    MiniStat("GOLD", "${hud.gold}")
                }

                // Build icons (Weapons + Passives + Relics)
                if (hud.weapons.isNotEmpty() || hud.passiveLevels.isNotEmpty() || hud.relics.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        hud.weapons.forEach { w ->
                            WeaponGlyphBadge(
                                type = w.type,
                                borderColor = w.rarity.color,
                                level = w.level,
                                isEvolved = w.isEvolved,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        hud.passiveLevels.forEach { (id, lvl) ->
                            val def = GameCatalog.passiveDef(id)
                            if (def != null) {
                                CompactPassiveChip(def.iconKey, Color(def.colorHex), lvl)
                            }
                        }
                        hud.relics.forEach { r ->
                            RelicBadge(relic = r, modifier = Modifier.size(28.dp), iconSize = 15.dp)
                        }
                    }
                }

                // PC Controls cheat-sheet when on desktop
                if (isDesktopMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassDeep.copy(alpha = 0.72f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = GameStrings.LABEL_CONTROLS,
                            color = CreamMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ControlHint("WASD / Arrows", "Move")
                            ControlHint("Space / Shift", "Dash")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ControlHint("E / Q / RMB", "Ability")
                            ControlHint("1 / 2 / 3", "Pick Card")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ControlHint("R", "Reroll")
                            ControlHint("Tab / Esc", "Map / Pause")
                        }
                    }
                }

                ComicButton(
                    text = GameStrings.ACTION_RESUME,
                    onClick = onResume,
                    icon = Icons.Rounded.PlayArrow,
                    keyHint = if (isDesktopMode) "ESC" else null,
                    containerColor = LimeXp,
                    shadowColor = LimeXpDark,
                    height = 46.dp,
                    tag = "resume_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ComicButton(
                        text = GameStrings.ACTION_RETRY,
                        onClick = onRestart,
                        icon = Icons.Rounded.Replay,
                        containerColor = AmberGold,
                        shadowColor = AmberGoldDark,
                        height = 44.dp,
                        tag = "restart_button",
                        modifier = Modifier.weight(1f),
                    )
                    ComicButton(
                        text = GameStrings.ACTION_HOME,
                        onClick = onHome,
                        icon = Icons.Rounded.Close,
                        containerColor = GlassPanelElevated,
                        shadowColor = GlassDeep,
                        contentColor = CreamParchment,
                        height = 44.dp,
                        tag = "home_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlHint(key: String, action: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeycapBadge(key = key, accent = NexiCyan)
        Text(
            text = action,
            color = CreamParchment.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
        )
    }
}

@Composable
fun EndRunOverlay(
    hud: HudSnapshot,
    onRetry: () -> Unit,
    onHome: () -> Unit,
    onEndless: (() -> Unit)? = null,
    isDesktopMode: Boolean = false,
) {
    val isVictory = hud.screen == GameScreen.VICTORY
    val accent = if (isVictory) EvoGold else ChiliRed
    val breakdown = hud.weaponDamageBreakdown

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.86f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            shape = RoundedCornerShape(22.dp),
            backgroundColor = GlassPanel.copy(alpha = 0.96f),
            borderColor = accent.copy(alpha = 0.6f),
            modifier = Modifier
                .widthIn(max = if (isDesktopMode) 620.dp else 500.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isVictory) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = EvoGold, modifier = Modifier.size(30.dp))
                    }
                    Text(
                        text = if (isVictory) GameStrings.LABEL_VICTORY else GameStrings.LABEL_GAME_OVER,
                        color = accent,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp, letterSpacing = 2.sp),
                    )
                    if (hud.newRecord) RarityPill(GameStrings.LABEL_NEW_RECORD, AmberGold)
                }

                // Run Stats Summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassDeep.copy(alpha = 0.78f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    MiniStat("WAVE", "${hud.wave}")
                    MiniStat("LEVEL", "${hud.level}")
                    MiniStat("KOs", "${hud.kills}")
                    MiniStat("TIME", formatElapsed(hud.runElapsedTime))
                    MiniStat("COMBO", "×${hud.maxCombo}")
                }

                // Vampire Survivors-style Weapon Damage Breakdown horizontal bar chart
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassDeep.copy(alpha = 0.72f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = GameStrings.LABEL_DMG_BREAKDOWN,
                        color = CreamMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
                    )
                    if (breakdown.isEmpty()) {
                        Text(
                            text = GameStrings.LABEL_NO_DAMAGE_DATA,
                            color = CreamMuted.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        breakdown.forEach { entry ->
                            val barColor = if (entry.isEvolved) EvoGold else Color(entry.accentHex)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = weaponIcon(entry.weaponType),
                                            contentDescription = null,
                                            tint = barColor,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = entry.displayName,
                                            color = if (entry.isEvolved) EvoGold else CreamParchment,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                                        )
                                        if (entry.isEvolved) {
                                            RarityPill("EVO", EvoGold)
                                        }
                                    }
                                    Text(
                                        text = "${formatCompact(entry.damageDealt)} • ${entry.dps.toInt()}/s • ${(entry.shareRatio * 100).toInt()}%",
                                        color = CreamMuted,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(entry.shareRatio.coerceIn(0.02f, 1f))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(barColor.copy(alpha = 0.72f), lighten(barColor, 0.2f)),
                                                ),
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                // Final Build Icons Strip
                if (hud.weapons.isNotEmpty() || hud.passiveLevels.isNotEmpty() || hud.relics.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        hud.weapons.forEach { w ->
                            WeaponGlyphBadge(
                                type = w.type,
                                borderColor = w.rarity.color,
                                level = w.level,
                                isEvolved = w.isEvolved,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        hud.passiveLevels.forEach { (id, lvl) ->
                            val def = GameCatalog.passiveDef(id)
                            if (def != null) {
                                CompactPassiveChip(def.iconKey, Color(def.colorHex), lvl)
                            }
                        }
                        hud.relics.forEach { r ->
                            RelicBadge(relic = r, modifier = Modifier.size(28.dp), iconSize = 15.dp)
                        }
                    }
                }

                // Silver Earned Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SilverAccent.copy(alpha = 0.10f))
                        .border(1.dp, SilverAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = SilverAccent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "+${hud.silverEarnedLastRun} ${GameStrings.LABEL_SILVER}",
                        color = CreamParchment,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    )
                }

                // Actions
                if (isVictory && onEndless != null) {
                    ComicButton(
                        text = GameStrings.ACTION_ENDLESS,
                        onClick = onEndless,
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = EvoGold,
                        shadowColor = AmberGoldDark,
                        height = 46.dp,
                        tag = "endless_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ComicButton(
                        text = GameStrings.ACTION_RETRY,
                        onClick = onRetry,
                        icon = Icons.Rounded.Replay,
                        containerColor = AmberGold,
                        shadowColor = AmberGoldDark,
                        height = 46.dp,
                        tag = "retry_button",
                        modifier = Modifier.weight(1.2f),
                    )
                    ComicButton(
                        text = GameStrings.ACTION_HOME,
                        onClick = onHome,
                        icon = Icons.Rounded.Close,
                        containerColor = GlassPanelElevated,
                        shadowColor = GlassDeep,
                        contentColor = CreamParchment,
                        height = 46.dp,
                        tag = "gameover_home_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPassiveChip(
    iconKey: String,
    color: Color,
    level: Int,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = upgradeIcon(iconKey),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp),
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
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 8.5.sp),
            )
        }
    }
}

private fun formatElapsed(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

private fun formatCompact(value: Float): String = when {
    value >= 1_000_000f -> "${"%.1f".format(value / 1_000_000f)}M"
    value >= 10_000f -> "${"%.1f".format(value / 1_000f)}K"
    else -> "${value.toInt()}"
}
