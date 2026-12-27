package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.TierAwakened
import com.example.ui.theme.TierCommon
import com.example.ui.theme.TierEpic
import com.example.ui.theme.TierRare
import com.example.ui.theme.TierUncommon

enum class GameScreen {
    TITLE,
    PLAYING,
    PAUSED,
    LEVEL_UP,
    SHRINE_BLESSING,
    SHOP,
    GAME_OVER,
    VICTORY,
}

enum class Difficulty(
    val id: String,
    val label: String,
    val hpMult: Float,
    val spdMult: Float,
    val spawnMult: Float,
    val silverMult: Float,
) {
    CHILL("chill", "Chill", 0.72f, 0.88f, 0.80f, 0.80f),
    NORMAL("normal", "Normal", 1.0f, 1.0f, 1.0f, 1.0f),
    CHAOS("chaos", "Chaos (+50%)", 1.38f, 1.15f, 1.25f, 1.50f),
    ;

    companion object {
        fun fromId(id: String): Difficulty = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class HeroType(
    val displayName: String,
    val title: String,
    val perkSummary: String,
    val abilityName: String,
    val abilityDesc: String,
    val abilityCd: Float,
    val abilityIconKey: String,
    val abilityColorHex: Long,
    val bodyColor: Long,
    val shadeColor: Long,
    val accentColor: Long,
    val startingWeapon: WeaponType,
    val bonusStats: PlayerStats,
) {
    SPUD(
        displayName = "Spud",
        title = "Bonk Bat",
        perkSummary = "+10% Max HP • +8% XP",
        abilityName = "BONK SLAM",
        abilityDesc = "Shockwave + 5 chain bolts",
        abilityCd = 5.0f,
        abilityIconKey = "bolt",
        abilityColorHex = 0xFFFFB830,
        bodyColor = 0xFFF5B064,
        shadeColor = 0xFFC27932,
        accentColor = 0xFFEB3D47,
        startingWeapon = WeaponType.BAT,
        bonusStats = PlayerStats(maxHp = 110f, speed = 7.3f, xpMult = 1.08f),
    ),
    CALCIUM(
        displayName = "Calcium",
        title = "Slingshot",
        perkSummary = "+15% Speed • +6% Crit",
        abilityName = "BONE NOVA",
        abilityDesc = "12-bone ring + speed surge",
        abilityCd = 4.4f,
        abilityIconKey = "star",
        abilityColorHex = 0xFFE2E8F0,
        bodyColor = 0xFFE2E8F0,
        shadeColor = 0xFF94A3B8,
        accentColor = 0xFFEF4444,
        startingWeapon = WeaponType.SLINGSHOT,
        bonusStats = PlayerStats(maxHp = 88f, speed = 8.4f, critChance = 0.12f),
    ),
    MEGACHAD(
        displayName = "Megachad",
        title = "Aura Ring",
        perkSummary = "1 Shield • +10% Area • +0.8 Regen",
        abilityName = "AEGIS ROAR",
        abilityDesc = "+1 Shield, heal & knockback",
        abilityCd = 7.2f,
        abilityIconKey = "shield",
        abilityColorHex = 0xFF38BDF8,
        bodyColor = 0xFF94A3B8,
        shadeColor = 0xFF475569,
        accentColor = 0xFF38BDF8,
        startingWeapon = WeaponType.AURA,
        bonusStats = PlayerStats(maxHp = 116f, speed = 6.7f, aoe = 1.10f, hpRegen = 0.8f, maxShield = 1),
    ),
    FOX(
        displayName = "Fox",
        title = "Boomerang",
        perkSummary = "+16% Luck • +12% Crit DMG • +1 Reroll",
        abilityName = "FLURRY",
        abilityDesc = "4 returning blades",
        abilityCd = 4.8f,
        abilityIconKey = "boomerang",
        abilityColorHex = 0xFFFB923C,
        bodyColor = 0xFFFB923C,
        shadeColor = 0xFFC2410C,
        accentColor = 0xFFFEF3C7,
        startingWeapon = WeaponType.BOOMERANG,
        bonusStats = PlayerStats(maxHp = 95f, speed = 7.9f, luck = 0.16f, critDmg = 1.72f),
    ),
    AMOG(
        displayName = "Amog",
        title = "Blaster",
        perkSummary = "+3% Lifesteal • +6% DMG",
        abilityName = "BLOOD DRAIN",
        abilityDesc = "Siphon HP from nearby foes",
        abilityCd = 5.8f,
        abilityIconKey = "heart",
        abilityColorHex = 0xFFFF4D6D,
        bodyColor = 0xFFC084FC,
        shadeColor = 0xFF581C87,
        accentColor = 0xFFBE123C,
        startingWeapon = WeaponType.SHOTGUN,
        bonusStats = PlayerStats(maxHp = 98f, speed = 7.2f, lifeSteal = 0.03f, dmgMult = 1.06f),
    ),
}

enum class WeaponType(
    val displayName: String,
    val tag: String,
    val dmg: Float,
    val cd: Float,
    val range: Float,
    val speed: Float,
    val knockback: Float,
    val basePrice: Int,
    val accentHex: Long,
    val desc: String,
) {
    BAT("Bonk Bat", "MELEE", 11f, 0.98f, 3.5f, 0f, 10f, 22, 0xFFD97706, "Heavy knockback arc"),
    SLINGSHOT("Slingshot", "RANGED", 8f, 0.62f, 10.5f, 18.5f, 3.5f, 20, 0xFFFDE047, "Fast piercing bolts"),
    AURA("Aura Ring", "PULSE", 6.5f, 0.65f, 3.4f, 0f, 4.8f, 24, 0xFF38BDF8, "Shockwaves all around"),
    BOOMERANG("Boomerang", "RETURN", 8.5f, 1.20f, 9.8f, 15f, 4.2f, 26, 0xFF34D399, "Piercing return blade"),
    SHOTGUN("Blaster", "SPREAD", 3.6f, 1.35f, 8.6f, 16.5f, 6.2f, 28, 0xFFFB923C, "4-pellet spread burst"),
    LIGHTNING("Zap Rod", "CHAIN", 12f, 1.22f, 9.8f, 0f, 2.5f, 30, 0xFF7DD3FC, "2-target chain zap"),
    FIREWAND("Fire Wand", "BOOM", 15f, 1.48f, 10.6f, 12.5f, 6.5f, 32, 0xFFFF5722, "Explosive fireballs"),
    SAW("Saw Blade", "ORBIT", 6.0f, 0.50f, 2.35f, 0f, 4.2f, 28, 0xFFE2E8F0, "Rapid close shredder"),
}

enum class Rarity(
    val tier: Int,
    val label: String,
    val damageMult: Float,
    val cooldownMult: Float,
    val priceMult: Float,
    val color: Color,
) {
    COMMON(1, "T1", 1.0f, 1.0f, 1.0f, TierCommon),
    UNCOMMON(2, "T2", 1.22f, 0.95f, 1.55f, TierUncommon),
    RARE(3, "T3", 1.48f, 0.90f, 2.25f, TierRare),
    EPIC(4, "T4", 1.82f, 0.85f, 3.10f, TierEpic),
    AWAKENED(5, "EVO", 2.40f, 0.75f, 4.50f, TierAwakened),
    ;

    fun next(): Rarity? = entries.getOrNull(ordinal + 1)

    companion object {
        fun forWeaponLevel(level: Int, isEvolved: Boolean = false): Rarity = when {
            isEvolved || level >= 6 -> AWAKENED
            level == 5 -> EPIC
            level == 4 -> EPIC
            level == 3 -> RARE
            level == 2 -> UNCOMMON
            else -> COMMON
        }
    }
}

data class WeaponLevelSpec(
    val level: Int,
    val damage: Float,
    val cooldown: Float,
    val range: Float,
    val speed: Float = 0f,
    val knockback: Float,
    val projectiles: Int = 1,
    val pierce: Int = 1,
    val areaScale: Float = 1.0f,
    val upgradeNote: String,
)

data class PassiveDef(
    val id: String,
    val name: String,
    val shortName: String,
    val descPerLevel: String,
    val maxLevel: Int = 5,
    val iconKey: String,
    val colorHex: Long,
    val pairedWeapon: WeaponType,
    val evoWeaponName: String,
)

data class WeaponEvolutionDef(
    val weaponType: WeaponType,
    val evolvedName: String,
    val evolvedTag: String,
    val passiveId: String,
    val altRelicId: String?,
    val summary: String,
)

data class EvolutionHint(
    val weaponType: WeaponType,
    val weaponName: String,
    val weaponLevel: Int,
    val evolvedName: String,
    val passiveId: String,
    val passiveName: String,
    val passiveLevel: Int,
    val isReady: Boolean,
    val isEvolved: Boolean,
    val altRelicOwned: Boolean = false,
)

data class WeaponDamageEntry(
    val weaponType: WeaponType,
    val displayName: String,
    val isEvolved: Boolean,
    val damageDealt: Float,
    val dps: Float,
    val shareRatio: Float,
    val accentHex: Long,
)

enum class DraftCardKind {
    EVOLUTION,
    WEAPON_UPGRADE,
    NEW_WEAPON,
    PASSIVE_NEW,
    PASSIVE_UPGRADE,
    STAT_BOON,
    SHRINE_BOON,
}

data class WeaponInstance(
    val id: Int,
    val type: WeaponType,
    val rarity: Rarity,
    var timer: Float = 0f,
    var aimAngle: Float = 0f,
    var swingProgress: Float = 0f,
    val level: Int = rarity.tier.coerceIn(1, 5),
    val isEvolved: Boolean = rarity == Rarity.AWAKENED,
) {
    val displayName: String
        get() = if (isEvolved) {
            GameCatalog.evolutionFor(type)?.evolvedName ?: type.displayName
        } else {
            type.displayName
        }

    val maxLevel: Int
        get() = if (isEvolved) 6 else 5

    val sellValue: Int
        get() = (type.basePrice * 0.45f * level.coerceAtLeast(1)).toInt().coerceAtLeast(8)
}

data class PlayerStats(
    val maxHp: Float = 100f,
    val speed: Float = 7.3f,
    val dmgMult: Float = 1.0f,
    val atkSpd: Float = 1.0f,
    val critChance: Float = 0.06f,
    val critDmg: Float = 1.6f,
    val knockbackMult: Float = 1.0f,
    val aoe: Float = 1.0f,
    val hpRegen: Float = 0f,
    val lifeSteal: Float = 0f,
    val armor: Float = 0f,
    val magnet: Float = 4.2f,
    val luck: Float = 0f,
    val xpMult: Float = 1.0f,
    val goldMult: Float = 1.0f,
    val slamCdMult: Float = 1.0f,
    val dashCdMult: Float = 1.0f,
    val maxShield: Int = 0,
)

data class MetaUpgradeDef(
    val id: String,
    val name: String,
    val baseCost: Int,
    val maxLevel: Int,
    val desc: String,
)

data class TrophyDef(
    val id: String,
    val name: String,
    val desc: String,
    val rewardSilver: Int = 10,
)

data class UpgradeCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val rarity: Rarity,
    val iconKey: String,
    val apply: (PlayerStats, Int) -> Pair<PlayerStats, Int>, // legacy stat apply + shield gain
    val kind: DraftCardKind = DraftCardKind.STAT_BOON,
    val fromLevel: Int = 0,
    val toLevel: Int = 0,
    val weaponType: WeaponType? = null,
    val passiveId: String? = null,
    val synergyHint: String? = null,
    val statDelta: String = "",
    val applyEngine: ((GameEngine) -> Unit)? = null,
)

data class ShopItemDef(
    val id: String,
    val name: String,
    val desc: String,
    val rarity: Rarity,
    val price: Int,
    val iconKey: String,
    val apply: (PlayerStats, Int) -> Pair<PlayerStats, Int>,
)

data class RelicDef(
    val id: String,
    val name: String,
    val desc: String,
    val rarity: Rarity,
    val price: Int,
    val iconKey: String,
    val colorHex: Long,
)

sealed interface ShopOffer {
    val id: Int
    val price: Int
    val rarity: Rarity
    val purchased: Boolean

    data class WeaponOffer(
        override val id: Int,
        val weaponType: WeaponType,
        override val rarity: Rarity,
        override val price: Int,
        override val purchased: Boolean = false,
        val canMerge: Boolean = false,
        val purchaseCount: Int = 0,
        val currentLevel: Int = 0,
        val nextLevel: Int = 1,
        val isEvolutionOffer: Boolean = false,
        val evoName: String? = null,
    ) : ShopOffer

    data class ItemOffer(
        override val id: Int,
        val item: ShopItemDef,
        override val price: Int,
        override val rarity: Rarity,
        override val purchased: Boolean = false,
        val purchaseCount: Int = 0,
    ) : ShopOffer

    data class RelicOffer(
        override val id: Int,
        val relic: RelicDef,
        override val price: Int,
        override val rarity: Rarity,
        override val purchased: Boolean = false,
    ) : ShopOffer
}

data class MonsterDef(
    val id: String,
    val name: String,
    val minWave: Int,
    val radius: Float,
    val bodyHex: Long,
    val hp: Float,
    val speed: Float,
    val damage: Float,
    val xp: Int,
    val gold: Int,
    val shape: String, // blob, dasher, spitter, brute, phantom, bomber, flyer, bug, shell, golem, knight, drone, wisp, box, wyrm
    val armored: Boolean = false,
    val ranged: Boolean = false,
    val explodes: Boolean = false,
)

enum class EliteTrait(
    val title: String,
    val colorHex: Long,
) {
    BERSERKER("FRENZIED", 0xFFFF4D6DL),
    FROSTBORN("FROSTBORN", 0xFF38BDF8L),
    STORMLORD("STORMLORD", 0xFFFACC15L),
    IRONCLAD("IRONCLAD", 0xFFA855F7L),
}

class Enemy(
    val id: Int,
    val def: MonsterDef,
    var x: Float,
    var z: Float,
    var hp: Float,
    val maxHp: Float,
    val damage: Float,
    val speed: Float,
    val isBoss: Boolean = false,
    val isElite: Boolean = false,
    val eliteTrait: EliteTrait? = null,
    val isGoblin: Boolean = false,
    var vx: Float = 0f,
    var vz: Float = 0f,
    var flash: Float = 0f,
    var attackCd: Float = 1.6f,
    var meleeAnimCd: Float = 0f,
    var specialCd: Float = 3.2f,
    var freezeTimer: Float = 0f,
    var burnTimer: Float = 0f,
    var facing: Float = 0f,
    var walkPhase: Float = 0f,
    var moveRatio: Float = 0f,
    var attackAnim: Float = 0f,
    var windupAnim: Float = 0f,
    var dead: Boolean = false,
    var igniteTimer: Float = 0f,
    var igniteDps: Float = 0f,
    var igniteSource: WeaponType? = null,
)

class Projectile(
    var x: Float,
    var z: Float,
    var vx: Float,
    var vz: Float,
    val damage: Float,
    val knockback: Float,
    val isEnemy: Boolean,
    val colorHex: Long,
    val range: Float,
    var distTraveled: Float = 0f,
    var life: Float = 2.6f,
    val isBoomerang: Boolean = false,
    var returning: Boolean = false,
    val isFireball: Boolean = false,
    val hitIds: MutableSet<Int> = HashSet(),
    var spin: Float = 0f,
    var pierceLeft: Int = 1,
    val splashRadius: Float = 0f,
    val sourceWeapon: WeaponType? = null,
    val ignites: Boolean = false,
    val isRail: Boolean = false,
)

enum class GemKind { XP, GOLD }

enum class GemTier(val colorHex: Long, val sizeScale: Float) {
    SMALL(0xFF4ADE80L, 0.90f),   // Green small XP
    MEDIUM(0xFF22D3EEL, 1.10f),  // Cyan medium XP
    LARGE(0xFFC084FCL, 1.32f),   // Violet large XP
    BOSS(0xFFFACC15L, 1.55f),    // Gold elite/boss XP
}

fun defaultGemTier(kind: GemKind, value: Int): GemTier = when {
    kind == GemKind.GOLD -> GemTier.BOSS
    value >= 45 -> GemTier.BOSS
    value >= 18 -> GemTier.LARGE
    value >= 9 -> GemTier.MEDIUM
    else -> GemTier.SMALL
}

class Gem(
    var x: Float,
    var z: Float,
    val kind: GemKind,
    val value: Int,
    var life: Float = 26f,
    var bobPhase: Float = 0f,
    val tier: GemTier = defaultGemTier(kind, value),
)

enum class PickupKind { HEAL, MAGNET, FRENZY, FREEZE, GIANT, RELIC }

class WorldPickup(
    var x: Float,
    var z: Float,
    val kind: PickupKind,
    var life: Float = 28f,
    var bobPhase: Float = 0f,
)

class DangerZone(
    val x: Float,
    val z: Float,
    val radius: Float,
    val damage: Float,
    val colorHex: Long,
    var life: Float,
    val maxLife: Float,
)

class Crate(
    val id: Int,
    val x: Float,
    val z: Float,
    var hp: Float,
    val isChest: Boolean,
    var hitFlash: Float = 0f,
)

class Shrine(
    val x: Float,
    val z: Float,
    val r: Float = 2.5f,
    var progress: Float = 0f,
    var done: Boolean = false,
)

class ShockRing(
    val x: Float,
    val z: Float,
    val maxR: Float,
    val colorHex: Long,
    var life: Float,
    val maxLife: Float,
)

class LightningBolt(
    val x1: Float,
    val z1: Float,
    val x2: Float,
    val z2: Float,
    val colorHex: Long,
    var life: Float = 0.2f,
    val maxLife: Float = 0.2f,
)

class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val colorHex: Long,
    var life: Float,
    val maxLife: Float,
)

class FloatingText(
    var x: Float,
    var y: Float,
    var z: Float,
    val text: String,
    val colorHex: Long,
    val sizePx: Float,
    var life: Float = 0.58f,
    val maxLife: Float = 0.58f,
)

data class HudSnapshot(
    val screen: GameScreen = GameScreen.TITLE,
    val hero: HeroType = HeroType.SPUD,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val wave: Int = 1,
    val waveTimeRemaining: Float = 60f,
    val threatMult: Float = 1.0f,
    val biomeName: String = "Center Courtyard",
    val biomePerk: String = "Open Hub",
    val frenzyTimer: Float = 0f,
    val giantTimer: Float = 0f,
    val freezeTimer: Float = 0f,
    val hp: Float = 110f,
    val maxHp: Float = 110f,
    val shield: Int = 0,
    val maxShield: Int = 0,
    val xp: Float = 0f,
    val xpToNext: Float = 28f,
    val level: Int = 1,
    val gold: Int = 0,
    val kills: Int = 0,
    val enemiesLeft: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val comboTimerRatio: Float = 0f,
    val slamCooldownRatio: Float = 0f,
    val dashCooldownRatio: Float = 0f,
    val bossName: String? = null,
    val bossHpRatio: Float = 0f,
    val weapons: List<WeaponInstance> = emptyList(),
    val relics: List<RelicDef> = emptyList(),
    val stats: PlayerStats = PlayerStats(),
    val draftTitle: String = "LEVEL UP!",
    val draftSubtitle: String = "Choose 1 upgrade",
    val draftChoices: List<UpgradeCard> = emptyList(),
    val shopOffers: List<ShopOffer> = emptyList(),
    val rerollCost: Int = 5,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val toastMessage: String? = null,
    val silverEarnedLastRun: Int = 0,
    val newRecord: Boolean = false,
    // Vampire Survivors progression, telemetry & PC input additions
    val isEndless: Boolean = false,
    val victoryAchieved: Boolean = false,
    val runElapsedTime: Float = 0f,
    val rerollsLeft: Int = 2,
    val maxWeapons: Int = 6,
    val maxPassives: Int = 6,
    val passiveLevels: Map<String, Int> = emptyMap(),
    val evolutionHints: List<EvolutionHint> = emptyList(),
    val weaponDamageDealt: Map<WeaponType, Float> = emptyMap(),
    val weaponDamageBreakdown: List<WeaponDamageEntry> = emptyList(),
    val aimOverrideActive: Boolean = false,
    val aimDirX: Float = 0f,
    val aimDirZ: Float = 0f,
)
