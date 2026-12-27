package com.example.game

import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object GameCatalog {
    const val MAX_WEAPONS = 6
    const val MAX_PASSIVES = 6
    const val MAX_BASE_WEAPON_LEVEL = 5
    const val EVOLVED_WEAPON_LEVEL = 6
    const val MAX_PASSIVE_LEVEL = 5
    const val BASE_REROLLS_PER_RUN = 2
    const val VICTORY_WAVE = 10

    // Tight balance hard/soft caps (enforced in both clampStats() and effective*() getters)
    const val MAX_ARMOR = 0.40f
    const val MAX_LIFESTEAL = 0.10f
    const val MAX_LIFESTEAL_HEAL_PER_SEC_RATIO = 0.08f
    const val MAX_CRIT_CHANCE = 0.50f
    const val MAX_CRIT_DMG = 2.75f
    const val MIN_COOLDOWN_MULT = 0.45f
    const val MAX_ATK_SPD = 2.15f
    const val MAX_AOE = 1.65f
    const val MAX_KNOCKBACK = 1.85f
    const val MAX_MOVE_SPEED = 11.8f
    const val MAX_REGEN = 6.0f
    const val MAX_DMG_MULT = 3.20f
    const val MAX_MAGNET = 11.0f
    const val MAX_SHIELD = 4

    fun clampStats(s: PlayerStats): PlayerStats = s.copy(
        maxHp = s.maxHp.coerceIn(40f, 500f),
        speed = s.speed.coerceIn(4.5f, MAX_MOVE_SPEED),
        dmgMult = s.dmgMult.coerceIn(0.5f, MAX_DMG_MULT),
        atkSpd = s.atkSpd.coerceIn(0.6f, MAX_ATK_SPD),
        critChance = s.critChance.coerceIn(0f, MAX_CRIT_CHANCE),
        critDmg = s.critDmg.coerceIn(1.25f, MAX_CRIT_DMG),
        knockbackMult = s.knockbackMult.coerceIn(0.5f, MAX_KNOCKBACK),
        aoe = s.aoe.coerceIn(0.75f, MAX_AOE),
        hpRegen = s.hpRegen.coerceIn(0f, MAX_REGEN),
        lifeSteal = s.lifeSteal.coerceIn(0f, MAX_LIFESTEAL),
        armor = s.armor.coerceIn(0f, MAX_ARMOR),
        magnet = s.magnet.coerceIn(2.5f, MAX_MAGNET),
        luck = s.luck.coerceIn(0f, 1.5f),
        xpMult = s.xpMult.coerceIn(0.5f, 2.5f),
        goldMult = s.goldMult.coerceIn(0.5f, 2.75f),
        slamCdMult = s.slamCdMult.coerceIn(MIN_COOLDOWN_MULT, 1.5f),
        dashCdMult = s.dashCdMult.coerceIn(MIN_COOLDOWN_MULT, 1.5f),
        maxShield = s.maxShield.coerceIn(0, MAX_SHIELD),
    )

    /**
     * Smooth Vampire Survivors XP curve:
     * Lv 1 -> 2 = 28 XP (~15-20s in Wave 1), then smooth polynomial-exponential ramp.
     */
    fun xpRequiredForLevel(level: Int): Float {
        val l = (level - 1).coerceAtLeast(0).toDouble()
        return (28.0 + l * 18.0 + l.pow(1.55) * 6.5).roundToInt().toFloat()
    }

    val metaUpgrades = listOf(
        MetaUpgradeDef("hp", "Vitality", 15, 5, "+8% Max HP per level"),
        MetaUpgradeDef("dmg", "Brute Force", 20, 5, "+5% Damage per level"),
        MetaUpgradeDef("spd", "Quick Feet", 18, 5, "+4% Move Speed per level"),
        MetaUpgradeDef("gold", "Golden Touch", 15, 5, "+8% Gold Gain per level"),
    )

    val trophies = listOf(
        TrophyDef("first", "First Bonk", "Defeat your first enemy"),
        TrophyDef("crates", "Crate Smasher", "Smash 10 crates or chests"),
        TrophyDef("shrine", "Shrine Master", "Charge a room shrine"),
        TrophyDef("combo25", "Combo King", "Reach a x25 bonk combo"),
        TrophyDef("wave5", "Boss Slayer", "Defeat a Wave 5+ Boss"),
        TrophyDef("rich", "Gold Hoarder", "Hold 120+ gold in a run"),
        TrophyDef("goblin", "Goblin Hunter", "Catch a Golden Loot Goblin", 15),
        TrophyDef("evolve", "Awakened Arsenal", "Evolve any weapon to EVO", 20),
        TrophyDef("frenzy", "Overdrive", "Grab a Frenzy or Giant orb", 12),
        TrophyDef("wave10", "Apex Legend", "Clear Wave 10", 25),
        TrophyDef("relics", "Relic Collector", "Hold 4+ Relics in a run", 20),
    )

    // 8 Passive Tomes (max 6 slots, Lv 1..5 each), paired 1-to-1 with the 8 weapons
    val allPassives = listOf(
        PassiveDef("might", "Titan Glove", "Might", "+7% Damage / lv", 5, "hammer", 0xFFEF4444, WeaponType.BAT, "Titan Smasher"),
        PassiveDef("haste", "Turbo Coil", "Haste", "+8% Attack Speed / lv", 5, "speed", 0xFFFACC15, WeaponType.SLINGSHOT, "Rail Repeater"),
        PassiveDef("area", "Aura Prism", "Area", "+7% Area • +10 Max HP / lv", 5, "target", 0xFF38BDF8, WeaponType.AURA, "Supernova Halo"),
        PassiveDef("agility", "Wind Charm", "Agility", "+6% Move Spd • +6% Luck / lv", 5, "boot", 0xFF34D399, WeaponType.BOOMERANG, "Cyclone Chakram"),
        PassiveDef("crit", "Eagle Lens", "Crit", "+6% Crit • +10% Crit DMG / lv", 5, "star", 0xFFFB923C, WeaponType.SHOTGUN, "Hellfire Scatter"),
        PassiveDef("cooldown", "Chrono Core", "CD", "-7% Cooldowns • +0.7m Magnet / lv", 5, "bolt", 0xFF7DD3FC, WeaponType.LIGHTNING, "Storm Sovereign"),
        PassiveDef("blaze", "Ember Heart", "Blaze", "+5% DMG • +5% Area • +0.5 HP/s", 5, "fire", 0xFFFF5722, WeaponType.FIREWAND, "Inferno Meteor"),
        PassiveDef("armor", "Iron Plating", "Armor", "+6% Armor • +4% Speed / lv", 5, "shield", 0xFF94A3B8, WeaponType.SAW, "Buzzsaw Orbit"),
    )

    private val passiveById = allPassives.associateBy { it.id }

    fun passiveDef(id: String): PassiveDef? = passiveById[id]

    fun applyPassiveLevelUp(id: String, stats: PlayerStats): PlayerStats {
        val next = when (id) {
            "might" -> stats.copy(dmgMult = stats.dmgMult + 0.07f)
            "haste" -> stats.copy(atkSpd = stats.atkSpd + 0.08f)
            "area" -> stats.copy(aoe = stats.aoe + 0.07f, maxHp = stats.maxHp + 10f)
            "agility" -> stats.copy(speed = stats.speed + 0.42f, luck = stats.luck + 0.06f)
            "crit" -> stats.copy(critChance = stats.critChance + 0.06f, critDmg = stats.critDmg + 0.10f)
            "cooldown" -> stats.copy(
                slamCdMult = stats.slamCdMult * 0.93f,
                dashCdMult = stats.dashCdMult * 0.93f,
                atkSpd = stats.atkSpd + 0.04f,
                magnet = stats.magnet + 0.7f,
            )
            "blaze" -> stats.copy(
                dmgMult = stats.dmgMult + 0.05f,
                aoe = stats.aoe + 0.05f,
                hpRegen = stats.hpRegen + 0.5f,
            )
            "armor" -> stats.copy(armor = stats.armor + 0.06f, speed = stats.speed + 0.28f)
            else -> stats
        }
        return clampStats(next)
    }

    val weaponEvolutions = listOf(
        WeaponEvolutionDef(
            WeaponType.BAT, "Titan Smasher", "SLAM EVO", "might", "titan_knuckle",
            "360° seismic slam + brief stun & massive knockback",
        ),
        WeaponEvolutionDef(
            WeaponType.SLINGSHOT, "Rail Repeater", "RAIL EVO", "haste", "overclock",
            "Blazing 3-bolt rail volley with 5x pierce",
        ),
        WeaponEvolutionDef(
            WeaponType.AURA, "Supernova Halo", "NOVA EVO", "area", "aegis_core",
            "Huge pulsing halo that chills & slows enemies",
        ),
        WeaponEvolutionDef(
            WeaponType.BOOMERANG, "Cyclone Chakram", "STORM EVO", "agility", "clover",
            "4 wide piercing chakrams whipping back & forth",
        ),
        WeaponEvolutionDef(
            WeaponType.SHOTGUN, "Hellfire Scatter", "BLAZE EVO", "crit", "blood_fang",
            "8-pellet piercing hellfire burst that ignites foes",
        ),
        WeaponEvolutionDef(
            WeaponType.LIGHTNING, "Storm Sovereign", "BOLT EVO", "cooldown", "storm_heart",
            "8-target chain lightning with shockwave bursts",
        ),
        WeaponEvolutionDef(
            WeaponType.FIREWAND, "Inferno Meteor", "METEOR EVO", "blaze", "meteor_totem",
            "Triple heavy meteors with wide scorch blasts",
        ),
        WeaponEvolutionDef(
            WeaponType.SAW, "Buzzsaw Orbit", "SHRED EVO", "armor", "thorns",
            "Rapid 4-blade shredder firing radial saw shards",
        ),
    )

    private val evolutionByWeapon = weaponEvolutions.associateBy { it.weaponType }

    fun evolutionFor(type: WeaponType): WeaponEvolutionDef? = evolutionByWeapon[type]

    fun canEvolve(
        w: WeaponInstance,
        ownedPassives: Map<String, Int>,
        ownedRelicIds: Set<String>,
    ): Boolean {
        if (w.isEvolved || w.level < MAX_BASE_WEAPON_LEVEL) return false
        val evo = evolutionFor(w.type) ?: return false
        return (ownedPassives[evo.passiveId] ?: 0) >= 1 || (evo.altRelicId != null && evo.altRelicId in ownedRelicIds)
    }

    // Complete Lv 1..5 + EVO (Lv 6) progression curves for all 8 weapons
    private val weaponTables: Map<WeaponType, List<WeaponLevelSpec>> = mapOf(
        WeaponType.BAT to listOf(
            WeaponLevelSpec(1, 11f, 0.98f, 3.5f, 0f, 10f, 1, 99, 1.00f, "Heavy front knockback arc"),
            WeaponLevelSpec(2, 14f, 0.92f, 3.8f, 0f, 11f, 1, 99, 1.08f, "+3 DMG • -0.06s CD • +0.3m Range"),
            WeaponLevelSpec(3, 18f, 0.86f, 4.1f, 0f, 12f, 1, 99, 1.16f, "+4 DMG • -0.06s CD • +0.3m Range"),
            WeaponLevelSpec(4, 22f, 0.80f, 4.4f, 0f, 13f, 2, 99, 1.24f, "+4 DMG • Adds rear echo swing"),
            WeaponLevelSpec(5, 27f, 0.74f, 4.7f, 0f, 14f, 2, 99, 1.32f, "+5 DMG • -0.06s CD • +0.3m Range"),
            WeaponLevelSpec(6, 38f, 0.64f, 5.3f, 0f, 17f, 2, 99, 1.45f, "EVO: 360° stun shockwave"),
        ),
        WeaponType.SLINGSHOT to listOf(
            WeaponLevelSpec(1, 8f, 0.62f, 10.5f, 18.5f, 3.5f, 1, 1, 1.00f, "Fast single bolt"),
            WeaponLevelSpec(2, 10f, 0.56f, 11.0f, 19.5f, 3.8f, 1, 2, 1.00f, "+2 DMG • +1 Pierce • -0.06s CD"),
            WeaponLevelSpec(3, 10f, 0.52f, 11.5f, 20.5f, 4.0f, 2, 2, 1.00f, "+1 Bolt (Twin Shot) • Faster"),
            WeaponLevelSpec(4, 11f, 0.49f, 12.0f, 21.5f, 4.2f, 2, 3, 1.00f, "+1 DMG • +1 Pierce • +0.5m Range"),
            WeaponLevelSpec(5, 11.5f, 0.46f, 12.5f, 22.5f, 4.5f, 3, 3, 1.00f, "+1 Bolt (Triple Fan) • -0.03s CD"),
            WeaponLevelSpec(6, 12.5f, 0.35f, 14.0f, 25.5f, 5.5f, 3, 5, 1.08f, "EVO: Piercing triple rail beam"),
        ),
        WeaponType.AURA to listOf(
            WeaponLevelSpec(1, 6.5f, 0.65f, 3.4f, 0f, 4.8f, 1, 99, 1.00f, "360° close pulse"),
            WeaponLevelSpec(2, 8.5f, 0.61f, 3.75f, 0f, 5.2f, 1, 99, 1.08f, "+2 DMG • +0.35m Radius • -0.04s CD"),
            WeaponLevelSpec(3, 11f, 0.57f, 4.1f, 0f, 5.6f, 1, 99, 1.16f, "+2.5 DMG • +0.35m Radius • -0.04s CD"),
            WeaponLevelSpec(4, 14f, 0.53f, 4.45f, 0f, 6.0f, 1, 99, 1.24f, "+3 DMG • +0.35m Radius • -0.04s CD"),
            WeaponLevelSpec(5, 17.5f, 0.50f, 4.8f, 0f, 6.4f, 1, 99, 1.32f, "+3.5 DMG • +0.35m Radius • -0.03s CD"),
            WeaponLevelSpec(6, 25f, 0.44f, 5.4f, 0f, 7.2f, 1, 99, 1.45f, "EVO: Supernova chill pulse"),
        ),
        WeaponType.BOOMERANG to listOf(
            WeaponLevelSpec(1, 8.5f, 1.20f, 9.8f, 15.0f, 4.2f, 1, 99, 1.00f, "Returning piercing blade"),
            WeaponLevelSpec(2, 11f, 1.12f, 10.4f, 15.6f, 4.6f, 1, 99, 1.06f, "+2.5 DMG • -0.08s CD • +0.6m Range"),
            WeaponLevelSpec(3, 11f, 1.05f, 10.9f, 16.2f, 4.8f, 2, 99, 1.12f, "+1 Blade (Twin Throw) • -0.07s CD"),
            WeaponLevelSpec(4, 12.5f, 0.98f, 11.4f, 16.8f, 5.1f, 2, 99, 1.18f, "+1.5 DMG • -0.07s CD • +0.5m Range"),
            WeaponLevelSpec(5, 14f, 0.92f, 12.0f, 17.5f, 5.4f, 3, 99, 1.24f, "+1 Blade (Triple Arc) • +1.5 DMG"),
            WeaponLevelSpec(6, 18.5f, 0.78f, 13.0f, 19.0f, 6.2f, 4, 99, 1.32f, "EVO: 4-blade cyclone storm"),
        ),
        WeaponType.SHOTGUN to listOf(
            WeaponLevelSpec(1, 3.6f, 1.35f, 8.6f, 16.5f, 6.2f, 4, 1, 1.00f, "4-pellet close blast"),
            WeaponLevelSpec(2, 4.3f, 1.26f, 9.0f, 17.0f, 6.6f, 5, 1, 1.00f, "+1 Pellet • +0.7 DMG • -0.09s CD"),
            WeaponLevelSpec(3, 5.0f, 1.18f, 9.4f, 17.5f, 7.0f, 5, 2, 1.04f, "+0.7 DMG • +1 Pierce • -0.08s CD"),
            WeaponLevelSpec(4, 5.7f, 1.10f, 9.8f, 18.0f, 7.4f, 6, 2, 1.08f, "+1 Pellet • +0.7 DMG • -0.08s CD"),
            WeaponLevelSpec(5, 6.4f, 1.04f, 10.2f, 18.5f, 7.8f, 6, 2, 1.12f, "+0.7 DMG • -0.06s CD • +0.4m Range"),
            WeaponLevelSpec(6, 7.4f, 0.88f, 11.2f, 19.8f, 8.8f, 8, 3, 1.20f, "EVO: 8-pellet piercing hellfire"),
        ),
        WeaponType.LIGHTNING to listOf(
            WeaponLevelSpec(1, 12f, 1.22f, 9.8f, 0f, 2.5f, 2, 99, 1.00f, "2-target chain lightning"),
            WeaponLevelSpec(2, 15f, 1.15f, 10.4f, 0f, 2.8f, 3, 99, 1.00f, "+1 Chain • +3 DMG • -0.07s CD"),
            WeaponLevelSpec(3, 19f, 1.07f, 11.0f, 0f, 3.0f, 4, 99, 1.00f, "+1 Chain • +4 DMG • -0.08s CD"),
            WeaponLevelSpec(4, 24f, 0.99f, 11.6f, 0f, 3.2f, 5, 99, 1.00f, "+1 Chain • +5 DMG • -0.08s CD"),
            WeaponLevelSpec(5, 30f, 0.92f, 12.2f, 0f, 3.5f, 6, 99, 1.00f, "+1 Chain • +6 DMG • -0.07s CD"),
            WeaponLevelSpec(6, 43f, 0.76f, 13.5f, 0f, 4.2f, 8, 99, 1.15f, "EVO: 8-target storm surge + shock"),
        ),
        WeaponType.FIREWAND to listOf(
            WeaponLevelSpec(1, 15f, 1.48f, 10.6f, 12.5f, 6.5f, 1, 1, 2.4f, "Explosive fireball (2.4m blast)"),
            WeaponLevelSpec(2, 19f, 1.38f, 11.0f, 13.0f, 7.0f, 1, 1, 2.7f, "+4 DMG • +0.3m Blast • -0.10s CD"),
            WeaponLevelSpec(3, 23f, 1.28f, 11.5f, 13.5f, 7.5f, 1, 1, 3.0f, "+4 DMG • +0.3m Blast • -0.10s CD"),
            WeaponLevelSpec(4, 22f, 1.20f, 11.8f, 14.0f, 7.8f, 2, 1, 3.0f, "+1 Fireball (Twin) • -0.08s CD"),
            WeaponLevelSpec(5, 24f, 1.12f, 12.2f, 14.5f, 8.2f, 2, 1, 3.3f, "+2 DMG • +0.3m Blast • -0.08s CD"),
            WeaponLevelSpec(6, 28f, 0.96f, 13.2f, 15.6f, 9.0f, 3, 1, 3.8f, "EVO: Triple inferno meteors + burn"),
        ),
        WeaponType.SAW to listOf(
            WeaponLevelSpec(1, 6.0f, 0.50f, 2.35f, 0f, 4.2f, 1, 99, 1.00f, "Close shredder orbit"),
            WeaponLevelSpec(2, 8.0f, 0.47f, 2.55f, 0f, 4.5f, 2, 99, 1.08f, "+1 Blade • +2 DMG • +0.2m Orbit"),
            WeaponLevelSpec(3, 10.0f, 0.44f, 2.75f, 0f, 4.8f, 2, 99, 1.16f, "+2 DMG • -0.03s CD • +0.2m Orbit"),
            WeaponLevelSpec(4, 12.2f, 0.41f, 2.95f, 0f, 5.1f, 3, 99, 1.24f, "+1 Blade • +2.2 DMG • +0.2m Orbit"),
            WeaponLevelSpec(5, 14.5f, 0.39f, 3.15f, 0f, 5.4f, 3, 99, 1.32f, "+2.3 DMG • -0.02s CD • +0.2m Orbit"),
            WeaponLevelSpec(6, 20.0f, 0.34f, 3.50f, 0f, 6.2f, 4, 99, 1.45f, "EVO: 4 blades + radial saw shards"),
        ),
    )

    fun weaponLevelSpec(type: WeaponType, level: Int): WeaponLevelSpec {
        val list = weaponTables.getValue(type)
        val idx = (level - 1).coerceIn(0, list.lastIndex)
        return list[idx]
    }

    /** Theoretical primary single-target DPS (ignoring crit/player multipliers) for balance checks. */
    fun weaponBaseDps(type: WeaponType, level: Int): Float {
        val spec = weaponLevelSpec(type, level)
        val effectiveHits = when (type) {
            WeaponType.SHOTGUN -> spec.projectiles.toFloat()
            WeaponType.BOOMERANG -> 2f // out + return
            WeaponType.FIREWAND -> spec.projectiles.coerceAtMost(2).toFloat() // 2 overlapping meteors w/ splash
            else -> 1f
        }
        return (spec.damage * effectiveHits) / spec.cooldown.coerceAtLeast(0.14f)
    }

    // 31-monster roster with smoothly rescaled XP drops for authentic Vampire Survivors pacing
    val allMonsters = listOf(
        MonsterDef("blob", "Blob", 1, 0.70f, 0xFF84CC16, 22f, 3.1f, 8f, 6, 4, "blob"),
        MonsterDef("dasher", "Dasher", 1, 0.60f, 0xFFF97316, 17f, 5.0f, 10f, 6, 4, "dasher"),
        MonsterDef("spitter", "Spitter", 1, 0.65f, 0xFFA855F7, 23f, 2.8f, 9f, 7, 5, "spitter", ranged = true),
        MonsterDef("brute", "Brute", 2, 0.95f, 0xFFEF4444, 64f, 2.3f, 15f, 14, 8, "brute", armored = true),
        MonsterDef("phantom", "Phantom", 3, 0.80f, 0xFF38BDF8, 42f, 3.8f, 12f, 12, 7, "phantom"),
        MonsterDef("bomber", "Bomber", 2, 0.70f, 0xFF64748B, 26f, 3.4f, 18f, 10, 6, "bomber", explodes = true),
        MonsterDef("frost_imp", "Frost Imp", 1, 0.54f, 0xFF7DD3FC, 18f, 3.8f, 7f, 5, 3, "flyer", ranged = true),
        MonsterDef("ember_mite", "Ember Mite", 1, 0.44f, 0xFFFB923C, 14f, 4.3f, 6f, 4, 2, "bug"),
        MonsterDef("moss_crab", "Moss Crab", 1, 0.68f, 0xFF4ADE80, 32f, 2.4f, 9f, 6, 4, "shell", armored = true),
        MonsterDef("spark_bug", "Spark Bug", 1, 0.46f, 0xFFFACC15, 16f, 4.0f, 7f, 4, 3, "bug", ranged = true),
        MonsterDef("toxic_shroom", "Toxic Shroom", 1, 0.62f, 0xFFA3E635, 25f, 2.3f, 8f, 6, 4, "box", ranged = true),
        MonsterDef("stone_golem", "Stone Golem", 2, 0.90f, 0xFF94A3B8, 72f, 2.0f, 16f, 16, 9, "golem", armored = true),
        MonsterDef("shadow_bat", "Shadow Bat", 2, 0.48f, 0xFF6366F1, 18f, 4.9f, 8f, 7, 4, "flyer"),
        MonsterDef("crystal_spider", "Crystal Spider", 2, 0.62f, 0xFF22D3EE, 36f, 3.3f, 10f, 9, 5, "bug", armored = true),
        MonsterDef("lava_slime", "Lava Slime", 2, 0.78f, 0xFFF43F5E, 46f, 2.5f, 12f, 10, 6, "box"),
        MonsterDef("neon_wisp", "Neon Wisp", 2, 0.42f, 0xFFE879F9, 18f, 4.3f, 8f, 7, 4, "wisp", ranged = true),
        MonsterDef("rattle_box", "Rattle Box", 2, 0.60f, 0xFFD97706, 42f, 2.3f, 11f, 10, 7, "box", armored = true),
        MonsterDef("ice_knight", "Ice Knight", 3, 0.85f, 0xFFBAE6FD, 64f, 2.7f, 14f, 15, 8, "knight", armored = true),
        MonsterDef("bone_mage", "Bone Mage", 3, 0.72f, 0xFFF1F5F9, 38f, 2.7f, 12f, 12, 7, "knight", ranged = true),
        MonsterDef("magma_hound", "Magma Hound", 3, 0.60f, 0xFFFB7185, 40f, 4.5f, 13f, 11, 6, "wyrm"),
        MonsterDef("thunder_drone", "Thunder Drone", 3, 0.52f, 0xFF7DD3FC, 30f, 4.0f, 10f, 11, 6, "drone", ranged = true),
        MonsterDef("ghost_wisp", "Ghost Wisp", 3, 0.48f, 0xFFC4B5FD, 24f, 4.2f, 9f, 9, 6, "wisp", ranged = true),
        MonsterDef("plasma_orb", "Plasma Orb", 3, 0.50f, 0xFFF0ABFC, 28f, 3.3f, 11f, 11, 7, "wisp", ranged = true),
        MonsterDef("frost_giant", "Frost Giant", 4, 1.0f, 0xFF60A5FA, 105f, 1.9f, 20f, 20, 12, "golem", armored = true),
        MonsterDef("sand_wyrm", "Sand Wyrm", 4, 0.78f, 0xFFFBBF24, 70f, 3.0f, 15f, 16, 9, "wyrm"),
        MonsterDef("violet_imp", "Violet Imp", 4, 0.58f, 0xFFA78BFA, 42f, 4.2f, 12f, 12, 8, "flyer", ranged = true),
        MonsterDef("obsidian_brute", "Obsidian Brute", 4, 1.0f, 0xFF475569, 116f, 2.1f, 22f, 22, 13, "golem", armored = true),
        MonsterDef("blood_bat", "Blood Bat", 4, 0.50f, 0xFFEF4444, 34f, 5.0f, 12f, 11, 7, "flyer"),
        MonsterDef("dire_wolf", "Dire Wolf", 4, 0.72f, 0xFFCBD5E1, 56f, 4.6f, 15f, 15, 9, "wyrm"),
        MonsterDef("verdant_treant", "Verdant Treant", 5, 1.05f, 0xFF22C55E, 136f, 1.8f, 24f, 26, 15, "golem", armored = true),
        MonsterDef("storm_caller", "Storm Caller", 5, 0.78f, 0xFF818CF8, 68f, 2.5f, 16f, 20, 12, "wisp", ranged = true),
    )

    // Fallback stat boons (used when all weapon & passive slots are maxed out!)
    val levelUpgrades = listOf(
        UpgradeCard("dmg", "Bonk Power", "+6% Damage", Rarity.COMMON, "hammer", { s, sh ->
            clampStats(s.copy(dmgMult = s.dmgMult + 0.06f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+6% DMG"),
        UpgradeCard("atk", "Turbo Arms", "+6% Attack Speed", Rarity.COMMON, "speed", { s, sh ->
            clampStats(s.copy(atkSpd = s.atkSpd + 0.06f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+6% ATK SPD"),
        UpgradeCard("hp", "Chunky HP", "+16 Max HP & Heal", Rarity.COMMON, "heart", { s, sh ->
            clampStats(s.copy(maxHp = s.maxHp + 16f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+16 HP"),
        UpgradeCard("spd", "Zoomies", "+5% Move Speed", Rarity.COMMON, "boot", { s, sh ->
            clampStats(s.copy(speed = s.speed + 0.36f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+5% SPD"),
        UpgradeCard("crit", "Lucky Bonk", "+4% Crit Chance", Rarity.UNCOMMON, "star", { s, sh ->
            clampStats(s.copy(critChance = s.critChance + 0.04f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+4% CRIT"),
        UpgradeCard("mag", "XP Magnet", "+0.9m Pickup Range", Rarity.COMMON, "magnet", { s, sh ->
            clampStats(s.copy(magnet = s.magnet + 0.9f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+0.9m MAG"),
        UpgradeCard("regen", "Cozy Regen", "+0.6 HP/sec", Rarity.UNCOMMON, "heal", { s, sh ->
            clampStats(s.copy(hpRegen = s.hpRegen + 0.6f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+0.6 HP/s"),
        UpgradeCard("luck", "Four-Leaf", "+8% Luck", Rarity.UNCOMMON, "star", { s, sh ->
            clampStats(s.copy(luck = s.luck + 0.08f)) to sh
        }, kind = DraftCardKind.STAT_BOON, statDelta = "+8% LUCK"),
    )

    val shrineBoons = listOf(
        UpgradeCard("s_might", "Shrine of Might", "+10% DMG & +8% KB", Rarity.EPIC, "hammer", { s, sh ->
            clampStats(s.copy(dmgMult = s.dmgMult + 0.10f, knockbackMult = s.knockbackMult + 0.08f)) to sh
        }, kind = DraftCardKind.SHRINE_BOON, statDelta = "+10% DMG • +8% KB"),
        UpgradeCard("s_haste", "Shrine of Haste", "+8% Atk Spd • -8% CD", Rarity.EPIC, "bolt", { s, sh ->
            clampStats(s.copy(atkSpd = s.atkSpd + 0.08f, slamCdMult = s.slamCdMult * 0.92f, dashCdMult = s.dashCdMult * 0.92f)) to sh
        }, kind = DraftCardKind.SHRINE_BOON, statDelta = "+8% ASPD • -8% CD"),
        UpgradeCard("s_aegis", "Shrine of Aegis", "+1 Max Shield & Full Heal", Rarity.EPIC, "shield", { s, sh ->
            clampStats(s.copy(maxShield = s.maxShield + 1)) to (sh + 1).coerceAtMost(MAX_SHIELD)
        }, kind = DraftCardKind.SHRINE_BOON, statDelta = "+1 SHIELD • HEAL"),
        UpgradeCard("s_greed", "Shrine of Greed", "+16% Gold & XP Gain", Rarity.EPIC, "star", { s, sh ->
            clampStats(s.copy(goldMult = s.goldMult + 0.16f, xpMult = s.xpMult + 0.16f)) to sh
        }, kind = DraftCardKind.SHRINE_BOON, statDelta = "+16% GOLD & XP"),
        UpgradeCard("s_crit", "Shrine of Crit", "+6% Crit • +14% Crit DMG", Rarity.EPIC, "target", { s, sh ->
            clampStats(s.copy(critChance = s.critChance + 0.06f, critDmg = s.critDmg + 0.14f)) to sh
        }, kind = DraftCardKind.SHRINE_BOON, statDelta = "+6% CRIT • +14% CDMG"),
    )

    val shopItems = listOf(
        ShopItemDef("protein", "Bonk Shake", "+6% DMG • +10 Max HP", Rarity.COMMON, 22, "heart") { s, sh ->
            clampStats(s.copy(dmgMult = s.dmgMult + 0.06f, maxHp = s.maxHp + 10f)) to sh
        },
        ShopItemDef("boots", "Spring Boots", "+6% Speed • -6% CD", Rarity.UNCOMMON, 21, "boot") { s, sh ->
            clampStats(s.copy(speed = s.speed + 0.42f, slamCdMult = s.slamCdMult * 0.94f, dashCdMult = s.dashCdMult * 0.94f)) to sh
        },
        ShopItemDef("armor", "Spud Helmet", "+5% Armor • +12 Max HP", Rarity.COMMON, 24, "shield") { s, sh ->
            clampStats(s.copy(armor = s.armor + 0.05f, maxHp = s.maxHp + 12f)) to sh
        },
        ShopItemDef("cheese", "Moldy Cheese", "+2% Lifesteal • +7% Luck", Rarity.UNCOMMON, 26, "heal") { s, sh ->
            clampStats(s.copy(lifeSteal = s.lifeSteal + 0.02f, luck = s.luck + 0.07f)) to sh
        },
        ShopItemDef("gloves", "Boxing Gloves", "+12% KB • +4% Crit", Rarity.UNCOMMON, 23, "hammer") { s, sh ->
            clampStats(s.copy(knockbackMult = s.knockbackMult + 0.12f, critChance = s.critChance + 0.04f)) to sh
        },
        ShopItemDef("coil", "Turbo Coil", "+7% Atk Spd • +5% Area", Rarity.RARE, 28, "speed") { s, sh ->
            clampStats(s.copy(atkSpd = s.atkSpd + 0.07f, aoe = s.aoe + 0.05f)) to sh
        },
        ShopItemDef("shield_orb", "Aegis Orb", "+1 Max Shield Charge", Rarity.RARE, 36, "shield") { s, sh ->
            val ns = clampStats(s.copy(maxShield = s.maxShield + 1))
            ns to (sh + 1).coerceAtMost(ns.maxShield)
        },
        ShopItemDef("crown", "Greed Crown", "+12% Gold & XP Gain", Rarity.EPIC, 28, "star") { s, sh ->
            clampStats(s.copy(goldMult = s.goldMult + 0.12f, xpMult = s.xpMult + 0.12f)) to sh
        },
        ShopItemDef("vial", "Berserk Vial", "+8% DMG • +5% Atk Spd", Rarity.RARE, 31, "fire") { s, sh ->
            clampStats(s.copy(dmgMult = s.dmgMult + 0.08f, atkSpd = s.atkSpd + 0.05f)) to sh
        },
        ShopItemDef("lens", "Eagle Lens", "+5% Crit • +12% Crit DMG", Rarity.RARE, 28, "target") { s, sh ->
            clampStats(s.copy(critChance = s.critChance + 0.05f, critDmg = s.critDmg + 0.12f)) to sh
        },
        ShopItemDef("charm", "Lucky Charm", "+12% Luck • +8% Gold", Rarity.UNCOMMON, 22, "star") { s, sh ->
            clampStats(s.copy(luck = s.luck + 0.12f, goldMult = s.goldMult + 0.08f)) to sh
        },
        ShopItemDef("belt", "Titan Belt", "+20 Max HP • +0.8 HP/s", Rarity.UNCOMMON, 25, "heal") { s, sh ->
            clampStats(s.copy(maxHp = s.maxHp + 20f, hpRegen = s.hpRegen + 0.8f)) to sh
        },
    )

    // Rebalanced 24 Relics — passive auto-kill procs tuned so kiting & weapon builds stay king
    val allRelics = listOf(
        RelicDef("phoenix", "Phoenix Feather", "Revive once at 30% HP + fire blast", Rarity.EPIC, 50, "phoenix", 0xFFFF6B35),
        RelicDef("storm_heart", "Storm Heart", "Auto-zaps 3 foes every 8.5s", Rarity.RARE, 40, "bolt", 0xFF38BDF8),
        RelicDef("frost_ring", "Frost Nova Ring", "Chills nearby foes when hit", Rarity.RARE, 38, "snowflake", 0xFF7DD3FC),
        RelicDef("thorns", "Thorns Carapace", "Reflects 60% DMG • +4% Armor", Rarity.UNCOMMON, 34, "shield", 0xFF4ADE80),
        RelicDef("chalice", "Vampiric Chalice", "Heal 3.5% HP per 15 KOs • +2% Steal", Rarity.RARE, 40, "heart", 0xFFFF4D6D),
        RelicDef("idol", "Coin Magnet Idol", "1.35x Magnet Range • +12% Gold", Rarity.UNCOMMON, 32, "magnet", 0xFFFDE047),
        RelicDef("overclock", "Overclock Gear", "-10% Cooldowns • +6% Atk Spd", Rarity.RARE, 42, "speed", 0xFF22D3EE),
        RelicDef("meteor_totem", "Meteor Totem", "Drops explosive meteor every 11s", Rarity.EPIC, 48, "fire", 0xFFFB923C),
        RelicDef("titan_knuckle", "Titan Knuckle", "+15% KB • +8% Area • +8% DMG", Rarity.UNCOMMON, 38, "hammer", 0xFFC084FC),
        RelicDef("clover", "Lucky Clover", "+14% Luck • +5% Crit Chance", Rarity.UNCOMMON, 34, "star", 0xFF84CC16),
        RelicDef("hourglass", "Chrono Hourglass", "Dash briefly chills nearby foes", Rarity.EPIC, 44, "hourglass", 0xFFA78BFA),
        RelicDef("golden_crown", "Golden Crown", "+18% XP & Gold • Bonus Elite loot", Rarity.EPIC, 50, "crown", 0xFFFBBF24),
        RelicDef("blood_fang", "Crimson Fang", "+18% Crit DMG • +10% vs Elites", Rarity.UNCOMMON, 36, "fang", 0xFFEF4444),
        RelicDef("wind_anklet", "Gale Anklet", "+9% Move Spd • -12% Dash CD", Rarity.UNCOMMON, 34, "run", 0xFF34D399),
        RelicDef("venom_vial", "Venom Vial", "Small toxic cloud on KO (1.1s CD)", Rarity.RARE, 38, "poison", 0xFF84CC16),
        RelicDef("mirror_prism", "Mirror Prism", "10% chance hits spark chain zap", Rarity.RARE, 42, "prism", 0xFFE879F9),
        RelicDef("war_drum", "War Drum", "1.5s Frenzy per wave • +5% Atk Spd", Rarity.RARE, 38, "drum", 0xFFF59E0B),
        RelicDef("aegis_core", "Aegis Core", "+1 Max Shield • Faster recharge", Rarity.EPIC, 48, "aegis", 0xFF60A5FA),
        RelicDef("ember_boots", "Ember Boots", "Dash leaves modest fire blast", Rarity.UNCOMMON, 36, "ember", 0xFFF97316),
        RelicDef("gravity_well", "Gravity Well", "Pulls & crushes foes every 12s", Rarity.EPIC, 46, "gravity", 0xFF8B5CF6),
        RelicDef("scholar_tome", "Scholar's Tome", "+16% XP Gain • +10% Magnet", Rarity.RARE, 38, "book", 0xFF38BDF8),
        RelicDef("medkit", "Field Medkit", "+22 Max HP • +1.0 HP/s Regen", Rarity.UNCOMMON, 36, "medkit", 0xFF2DD4BF),
        RelicDef("golden_dice", "Loaded Dice", "+20% Luck • +1 Reroll • Crate gold", Rarity.RARE, 40, "dice", 0xFFFACC15),
        RelicDef("sun_dial", "Solar Sundial", "Solar wave on Ability • -8% CD", Rarity.EPIC, 48, "sun", 0xFFFBBF24),
    )

    fun pickEnemyDef(wave: Int, rng: Random): MonsterDef {
        val pool = allMonsters.filter { it.minWave <= wave }
        val weighted = ArrayList<MonsterDef>(pool.size * 4)
        for (e in pool) {
            val tierBoost = if (wave >= 3) (e.minWave * 2).coerceAtMost(8) else 1
            val earlyFade = ((wave - e.minWave) / 2).coerceAtLeast(0)
            val w = (4 + tierBoost - earlyFade).coerceAtLeast(1)
            repeat(w) { weighted.add(e) }
        }
        return weighted[rng.nextInt(weighted.size)]
    }

    fun buildLevelUpDraft(
        weapons: List<WeaponInstance>,
        ownedPassives: Map<String, Int>,
        ownedRelicIds: Set<String>,
        rng: Random,
        excludeIds: Set<String> = emptySet(),
    ): List<UpgradeCard> {
        val result = ArrayList<UpgradeCard>(3)
        val usedIds = HashSet<String>()

        fun addCard(c: UpgradeCard): Boolean {
            if (c.id in usedIds || result.size >= 3) return false
            usedIds.add(c.id)
            result.add(c)
            return true
        }

        // 1) Priority EVOLUTION cards (any Lv 5 weapon with paired passive or alt relic!)
        val readyEvos = weapons.filter { canEvolve(it, ownedPassives, ownedRelicIds) }
        if (readyEvos.isNotEmpty()) {
            val w = readyEvos.random(rng)
            val evo = evolutionFor(w.type)!!
            val evoSpec = weaponLevelSpec(w.type, EVOLVED_WEAPON_LEVEL)
            val pName = passiveDef(evo.passiveId)?.name ?: evo.passiveId
            addCard(
                UpgradeCard(
                    id = "evo_${w.type.name}",
                    title = evo.evolvedName,
                    subtitle = "${w.type.displayName} Lv 5 → EVO",
                    rarity = Rarity.AWAKENED,
                    iconKey = weaponIconKey(w.type),
                    apply = { s, sh -> s to sh },
                    kind = DraftCardKind.EVOLUTION,
                    fromLevel = w.level,
                    toLevel = EVOLVED_WEAPON_LEVEL,
                    weaponType = w.type,
                    passiveId = evo.passiveId,
                    synergyHint = "Paired with $pName",
                    statDelta = evoSpec.upgradeNote,
                    applyEngine = { eng -> eng.evolveWeapon(w.type) },
                )
            )
        }

        // 2) Build candidate pools
        val weaponUpgrades = weapons
            .filter { !it.isEvolved && it.level < MAX_BASE_WEAPON_LEVEL }
            .map { w ->
                val nextLv = w.level + 1
                val nextSpec = weaponLevelSpec(w.type, nextLv)
                val evo = evolutionFor(w.type)
                val pDef = evo?.let { passiveDef(it.passiveId) }
                val hasPair = pDef != null && (ownedPassives[pDef.id] ?: 0) >= 1
                val hint = if (pDef != null) {
                    if (hasPair) "✓ ${pDef.shortName} → ${evo.evolvedName}"
                    else "Pair: ${pDef.name} → ${evo.evolvedName}"
                } else null
                UpgradeCard(
                    id = "wup_${w.type.name}_$nextLv",
                    title = w.type.displayName,
                    subtitle = "Lv ${w.level} → Lv $nextLv",
                    rarity = Rarity.forWeaponLevel(nextLv, false),
                    iconKey = weaponIconKey(w.type),
                    apply = { s, sh -> s to sh },
                    kind = DraftCardKind.WEAPON_UPGRADE,
                    fromLevel = w.level,
                    toLevel = nextLv,
                    weaponType = w.type,
                    passiveId = pDef?.id,
                    synergyHint = hint,
                    statDelta = nextSpec.upgradeNote,
                    applyEngine = { eng -> eng.upgradeOrAddWeapon(w.type) },
                )
            }

        val ownedTypes = weapons.map { it.type }.toSet()
        val newWeapons = if (weapons.size < MAX_WEAPONS) {
            WeaponType.entries.filter { it !in ownedTypes }.map { wt ->
                val lv1 = weaponLevelSpec(wt, 1)
                val evo = evolutionFor(wt)
                val pDef = evo?.let { passiveDef(it.passiveId) }
                UpgradeCard(
                    id = "wnew_${wt.name}",
                    title = wt.displayName,
                    subtitle = "NEW Weapon • ${wt.tag}",
                    rarity = Rarity.UNCOMMON,
                    iconKey = weaponIconKey(wt),
                    apply = { s, sh -> s to sh },
                    kind = DraftCardKind.NEW_WEAPON,
                    fromLevel = 0,
                    toLevel = 1,
                    weaponType = wt,
                    passiveId = pDef?.id,
                    synergyHint = pDef?.let { "Evo with ${it.name}" },
                    statDelta = "${lv1.damage} DMG • ${lv1.cooldown}s CD",
                    applyEngine = { eng -> eng.upgradeOrAddWeapon(wt) },
                )
            }
        } else emptyList()

        val passiveUpgrades = allPassives.mapNotNull { p ->
            val curLv = ownedPassives[p.id] ?: 0
            when {
                curLv in 1 until p.maxLevel -> {
                    val nextLv = curLv + 1
                    val ownsPair = p.pairedWeapon in ownedTypes
                    UpgradeCard(
                        id = "pup_${p.id}_$nextLv",
                        title = p.name,
                        subtitle = "Lv $curLv → Lv $nextLv",
                        rarity = Rarity.forWeaponLevel(nextLv, false),
                        iconKey = p.iconKey,
                        apply = { s, sh -> applyPassiveLevelUp(p.id, s) to sh },
                        kind = DraftCardKind.PASSIVE_UPGRADE,
                        fromLevel = curLv,
                        toLevel = nextLv,
                        weaponType = p.pairedWeapon,
                        passiveId = p.id,
                        synergyHint = if (ownsPair) "★ Evolves ${p.pairedWeapon.displayName}" else "Pairs: ${p.pairedWeapon.displayName}",
                        statDelta = p.descPerLevel,
                        applyEngine = { eng -> eng.upgradeOrAddPassive(p.id) },
                    )
                }
                curLv == 0 && ownedPassives.size < MAX_PASSIVES -> {
                    val ownsPair = p.pairedWeapon in ownedTypes
                    UpgradeCard(
                        id = "pnew_${p.id}",
                        title = p.name,
                        subtitle = "NEW Passive • Lv 1",
                        rarity = if (ownsPair) Rarity.RARE else Rarity.COMMON,
                        iconKey = p.iconKey,
                        apply = { s, sh -> applyPassiveLevelUp(p.id, s) to sh },
                        kind = DraftCardKind.PASSIVE_NEW,
                        fromLevel = 0,
                        toLevel = 1,
                        weaponType = p.pairedWeapon,
                        passiveId = p.id,
                        synergyHint = if (ownsPair) "★ Evolves ${p.pairedWeapon.displayName}" else "Pairs: ${p.pairedWeapon.displayName}",
                        statDelta = p.descPerLevel,
                        applyEngine = { eng -> eng.upgradeOrAddPassive(p.id) },
                    )
                }
                else -> null
            }
        }

        // Build weighted combined pool (favoring weapon upgrades & paired passives like VS!)
        val weighted = ArrayList<UpgradeCard>()
        weaponUpgrades.forEach { c ->
            val bonusWeight = if (excludeIds.isNotEmpty() && c.id in excludeIds) 1 else 3
            repeat(bonusWeight) { weighted.add(c) }
        }
        newWeapons.forEach { c ->
            val w = if (excludeIds.isNotEmpty() && c.id in excludeIds) 1 else 2
            repeat(w) { weighted.add(c) }
        }
        passiveUpgrades.forEach { c ->
            val ownsPair = c.weaponType != null && c.weaponType in ownedTypes
            val baseW = if (ownsPair) 3 else 2
            val w = if (excludeIds.isNotEmpty() && c.id in excludeIds) 1 else baseW
            repeat(w) { weighted.add(c) }
        }

        // Guarantee at least 1 weapon option and 1 passive option when available for snappy variety
        val shuffledW = (weaponUpgrades + newWeapons).filter { it.id !in excludeIds }.ifEmpty { weaponUpgrades + newWeapons }.shuffled(rng)
        val shuffledP = passiveUpgrades.filter { it.id !in excludeIds }.ifEmpty { passiveUpgrades }.shuffled(rng)
        if (result.isEmpty() && shuffledW.isNotEmpty()) addCard(shuffledW.first())
        if (result.size < 3 && shuffledP.isNotEmpty()) addCard(shuffledP.first())

        var guard = 0
        while (result.size < 3 && weighted.isNotEmpty() && guard < 40) {
            guard++
            addCard(weighted[rng.nextInt(weighted.size)])
        }

        // Fallback to stat boons if everything is maxed out
        val fallbacks = levelUpgrades.filter { it.id !in excludeIds }.ifEmpty { levelUpgrades }.shuffled(rng)
        for (fb in fallbacks) {
            if (result.size >= 3) break
            addCard(fb)
        }
        return result
    }

    fun weaponIconKey(wt: WeaponType): String = when (wt) {
        WeaponType.BAT -> "hammer"
        WeaponType.SLINGSHOT -> "speed"
        WeaponType.AURA -> "target"
        WeaponType.BOOMERANG -> "boomerang"
        WeaponType.SHOTGUN -> "fire"
        WeaponType.LIGHTNING -> "bolt"
        WeaponType.FIREWAND -> "fire"
        WeaponType.SAW -> "prism"
    }

    fun scaledItemPrice(item: ShopItemDef, timesBought: Int): Int {
        val count = timesBought.coerceAtLeast(0)
        return (item.price * (1f + count * 0.45f)).toInt()
    }

    fun scaledWeaponPrice(wt: WeaponType, nextLevel: Int, timesBought: Int): Int {
        val count = timesBought.coerceAtLeast(0)
        val lvMult = when {
            nextLevel >= EVOLVED_WEAPON_LEVEL -> 3.4f
            nextLevel == 5 -> 2.3f
            nextLevel == 4 -> 1.85f
            nextLevel == 3 -> 1.45f
            nextLevel == 2 -> 1.15f
            else -> 1.0f
        }
        return (wt.basePrice * lvMult * (1f + count * 0.18f)).toInt()
    }

    fun scaledWeaponPrice(wt: WeaponType, rarity: Rarity, timesBought: Int): Int =
        scaledWeaponPrice(wt, rarity.tier, timesBought)

    fun generateShopOffers(
        weapons: List<WeaponInstance>,
        ownedRelicIds: Set<String>,
        ownedPassives: Map<String, Int> = emptyMap(),
        itemPurchaseCounts: Map<String, Int>,
        weaponPurchaseCounts: Map<WeaponType, Int>,
        wave: Int,
        nextOfferId: () -> Int,
        rng: Random,
    ): List<ShopOffer> {
        val offers = mutableListOf<ShopOffer>()
        val wPool = WeaponType.entries.shuffled(rng)
        val pickedTypes = mutableListOf<WeaponType>()
        // Prioritize offering a ready Evolution or an upgrade to an owned weapon
        val readyEvo = weapons.firstOrNull { canEvolve(it, ownedPassives, ownedRelicIds) }
        if (readyEvo != null) {
            pickedTypes.add(readyEvo.type)
        } else if (weapons.isNotEmpty() && rng.nextFloat() < 0.55f) {
            val upgradable = weapons.filter { !it.isEvolved && it.level < MAX_BASE_WEAPON_LEVEL }
            if (upgradable.isNotEmpty()) pickedTypes.add(upgradable.random(rng).type)
        }
        for (wt in wPool) {
            if (pickedTypes.size >= 2) break
            if (wt !in pickedTypes) pickedTypes.add(wt)
        }
        for (wt in pickedTypes) {
            val existing = weapons.firstOrNull { it.type == wt }
            val boughtCount = weaponPurchaseCounts[wt] ?: 0
            if (existing != null && canEvolve(existing, ownedPassives, ownedRelicIds)) {
                val evo = evolutionFor(wt)!!
                val price = scaledWeaponPrice(wt, EVOLVED_WEAPON_LEVEL, boughtCount)
                offers.add(
                    ShopOffer.WeaponOffer(
                        id = nextOfferId(),
                        weaponType = wt,
                        rarity = Rarity.AWAKENED,
                        price = price,
                        purchased = false,
                        canMerge = true,
                        purchaseCount = boughtCount,
                        currentLevel = existing.level,
                        nextLevel = EVOLVED_WEAPON_LEVEL,
                        isEvolutionOffer = true,
                        evoName = evo.evolvedName,
                    )
                )
            } else if (existing != null && !existing.isEvolved && existing.level < MAX_BASE_WEAPON_LEVEL) {
                val nextLv = existing.level + 1
                val price = scaledWeaponPrice(wt, nextLv, boughtCount)
                offers.add(
                    ShopOffer.WeaponOffer(
                        id = nextOfferId(),
                        weaponType = wt,
                        rarity = Rarity.forWeaponLevel(nextLv),
                        price = price,
                        purchased = false,
                        canMerge = true,
                        purchaseCount = boughtCount,
                        currentLevel = existing.level,
                        nextLevel = nextLv,
                    )
                )
            } else if (existing == null) {
                val price = scaledWeaponPrice(wt, 1, boughtCount)
                offers.add(
                    ShopOffer.WeaponOffer(
                        id = nextOfferId(),
                        weaponType = wt,
                        rarity = Rarity.COMMON,
                        price = price,
                        purchased = false,
                        canMerge = false,
                        purchaseCount = boughtCount,
                        currentLevel = 0,
                        nextLevel = 1,
                    )
                )
            }
        }
        // 1 unowned Relic per shop roll (chance for a 2nd starting at Wave 5)
        val availableRelics = allRelics.filter { it.id !in ownedRelicIds }.shuffled(rng)
        val relicSlots = if (wave >= 5 && availableRelics.size >= 2 && rng.nextFloat() < 0.30f) 2 else 1
        availableRelics.take(relicSlots).forEach { r ->
            offers.add(ShopOffer.RelicOffer(nextOfferId(), r, r.price, r.rarity, false))
        }
        // Fill remaining slots with stat items up to 6 total shop cards
        val itemCount = (6 - offers.size).coerceAtLeast(2)
        shopItems.shuffled(rng).take(itemCount).forEach { item ->
            val boughtCount = itemPurchaseCounts[item.id] ?: 0
            val price = scaledItemPrice(item, boughtCount)
            offers.add(ShopOffer.ItemOffer(nextOfferId(), item, price, item.rarity, false, boughtCount))
        }
        return offers
    }

    /** Wave spawn quotas tuned for escalating tension across Waves 1-10 (and Endless 11+). */
    fun waveSpawnCount(wave: Int): Int {
        val idx = (wave - 1).coerceAtLeast(0)
        return 42 + idx * 14
    }

    fun waveDuration(wave: Int): Float = 60f

    /** Enemy HP scaling helper shared between GameCombat and BalanceSimulationTest. */
    fun enemyHpMultiplier(wave: Int, difficulty: Difficulty = Difficulty.NORMAL, intraWaveProgress: Float = 0f, elapsedSec: Float = 0f): Float {
        val waveIdx = (wave - 1).coerceAtLeast(0)
        val overflowScale = 1f + ((elapsedSec - wave * 65f).coerceAtLeast(0f) / 180f) * 0.16f
        val intra = 1f + intraWaveProgress.coerceIn(0f, 1f) * 0.14f
        return difficulty.hpMult * (1f + waveIdx * 0.22f) * (1.13f.pow(waveIdx)) * overflowScale * intra
    }

    /** Boss HP formula shared between GameCombat and BalanceSimulationTest. */
    fun bossHp(wave: Int, difficulty: Difficulty = Difficulty.NORMAL): Float {
        val tier = (wave / 5).coerceAtLeast(1)
        val base = when (tier) {
            1 -> 520f
            2 -> 1850f
            else -> 1850f * (1.65f.pow(tier - 2))
        }
        return base * difficulty.hpMult
    }
}
