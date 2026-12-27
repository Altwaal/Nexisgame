package com.example.game

import kotlin.random.Random

object GameCatalog {
    const val MAX_WEAPONS = 5

    val metaUpgrades = listOf(
        MetaUpgradeDef("hp", "Vitality", 15, 5, "+8% Max HP per level"),
        MetaUpgradeDef("dmg", "Brute Force", 20, 5, "+6% Damage per level"),
        MetaUpgradeDef("spd", "Quick Feet", 18, 5, "+5% Move Speed per level"),
        MetaUpgradeDef("gold", "Golden Touch", 15, 5, "+10% Gold Gain per level"),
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

    // Exact 31-monster roster from Nexi's Playground spec (6 originals + 25 biome monsters)
    val allMonsters = listOf(
        MonsterDef("blob", "Blob", 1, 0.70f, 0xFF84CC16, 22f, 3.2f, 8f, 14, 4, "blob"),
        MonsterDef("dasher", "Dasher", 1, 0.60f, 0xFFF97316, 16f, 5.4f, 10f, 15, 4, "dasher"),
        MonsterDef("spitter", "Spitter", 1, 0.65f, 0xFFA855F7, 22f, 2.9f, 9f, 18, 5, "spitter", ranged = true),
        MonsterDef("brute", "Brute", 2, 0.95f, 0xFFEF4444, 68f, 2.4f, 15f, 30, 8, "brute", armored = true),
        MonsterDef("phantom", "Phantom", 3, 0.80f, 0xFF38BDF8, 42f, 4.0f, 12f, 26, 7, "phantom"),
        MonsterDef("bomber", "Bomber", 2, 0.70f, 0xFF64748B, 26f, 3.6f, 18f, 22, 6, "bomber", explodes = true),
        MonsterDef("frost_imp", "Frost Imp", 1, 0.54f, 0xFF7DD3FC, 18f, 4.0f, 7f, 12, 3, "flyer", ranged = true),
        MonsterDef("ember_mite", "Ember Mite", 1, 0.44f, 0xFFFB923C, 12f, 4.6f, 6f, 9, 2, "bug"),
        MonsterDef("moss_crab", "Moss Crab", 1, 0.68f, 0xFF4ADE80, 34f, 2.5f, 9f, 14, 4, "shell", armored = true),
        MonsterDef("spark_bug", "Spark Bug", 1, 0.46f, 0xFFFACC15, 14f, 4.2f, 7f, 10, 3, "bug", ranged = true),
        MonsterDef("toxic_shroom", "Toxic Shroom", 1, 0.62f, 0xFFA3E635, 26f, 2.4f, 8f, 13, 4, "box", ranged = true),
        MonsterDef("stone_golem", "Stone Golem", 2, 0.90f, 0xFF94A3B8, 75f, 2.0f, 16f, 34, 9, "golem", armored = true),
        MonsterDef("shadow_bat", "Shadow Bat", 2, 0.48f, 0xFF6366F1, 18f, 5.2f, 8f, 14, 4, "flyer"),
        MonsterDef("crystal_spider", "Crystal Spider", 2, 0.62f, 0xFF22D3EE, 36f, 3.4f, 10f, 18, 5, "bug", armored = true),
        MonsterDef("lava_slime", "Lava Slime", 2, 0.78f, 0xFFF43F5E, 46f, 2.6f, 12f, 20, 6, "box"),
        MonsterDef("neon_wisp", "Neon Wisp", 2, 0.42f, 0xFFE879F9, 18f, 4.6f, 8f, 13, 4, "wisp", ranged = true),
        MonsterDef("rattle_box", "Rattle Box", 2, 0.60f, 0xFFD97706, 44f, 2.4f, 11f, 22, 7, "box", armored = true),
        MonsterDef("ice_knight", "Ice Knight", 3, 0.85f, 0xFFBAE6FD, 66f, 2.8f, 14f, 30, 8, "knight", armored = true),
        MonsterDef("bone_mage", "Bone Mage", 3, 0.72f, 0xFFF1F5F9, 38f, 2.8f, 12f, 26, 7, "knight", ranged = true),
        MonsterDef("magma_hound", "Magma Hound", 3, 0.60f, 0xFFFB7185, 40f, 4.8f, 13f, 24, 6, "wyrm"),
        MonsterDef("thunder_drone", "Thunder Drone", 3, 0.52f, 0xFF7DD3FC, 30f, 4.2f, 10f, 22, 6, "drone", ranged = true),
        MonsterDef("ghost_wisp", "Ghost Wisp", 3, 0.48f, 0xFFC4B5FD, 24f, 4.4f, 9f, 20, 6, "wisp", ranged = true),
        MonsterDef("plasma_orb", "Plasma Orb", 3, 0.50f, 0xFFF0ABFC, 28f, 3.4f, 11f, 24, 7, "wisp", ranged = true),
        MonsterDef("frost_giant", "Frost Giant", 4, 1.0f, 0xFF60A5FA, 110f, 1.9f, 20f, 44, 12, "golem", armored = true),
        MonsterDef("sand_wyrm", "Sand Wyrm", 4, 0.78f, 0xFFFBBF24, 72f, 3.2f, 15f, 34, 9, "wyrm"),
        MonsterDef("violet_imp", "Violet Imp", 4, 0.58f, 0xFFA78BFA, 42f, 4.5f, 12f, 26, 8, "flyer", ranged = true),
        MonsterDef("obsidian_brute", "Obsidian Brute", 4, 1.0f, 0xFF475569, 120f, 2.2f, 22f, 48, 13, "golem", armored = true),
        MonsterDef("blood_bat", "Blood Bat", 4, 0.50f, 0xFFEF4444, 34f, 5.4f, 12f, 24, 7, "flyer"),
        MonsterDef("dire_wolf", "Dire Wolf", 4, 0.72f, 0xFFCBD5E1, 58f, 5.0f, 15f, 32, 9, "wyrm"),
        MonsterDef("verdant_treant", "Verdant Treant", 5, 1.05f, 0xFF22C55E, 140f, 1.8f, 24f, 55, 15, "golem", armored = true),
        MonsterDef("storm_caller", "Storm Caller", 5, 0.78f, 0xFF818CF8, 70f, 2.6f, 16f, 44, 12, "wisp", ranged = true),
    )

    val levelUpgrades = listOf(
        UpgradeCard("dmg", "Bonk Power", "+14% Damage", Rarity.COMMON, "hammer") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.14f) to sh
        },
        UpgradeCard("atk", "Turbo Arms", "+12% Attack Speed", Rarity.COMMON, "speed") { s, sh ->
            s.copy(atkSpd = s.atkSpd + 0.12f) to sh
        },
        UpgradeCard("hp", "Chunky HP", "+20 Max HP & Heal", Rarity.COMMON, "heart") { s, sh ->
            s.copy(maxHp = s.maxHp + 20f) to sh
        },
        UpgradeCard("spd", "Zoomies", "+10% Move Speed", Rarity.COMMON, "boot") { s, sh ->
            s.copy(speed = s.speed + 0.72f) to sh
        },
        UpgradeCard("crit", "Lucky Bonk", "+8% Crit Chance", Rarity.UNCOMMON, "star") { s, sh ->
            s.copy(critChance = (s.critChance + 0.08f).coerceAtMost(0.75f)) to sh
        },
        UpgradeCard("kb", "Mega Knock", "+22% Knockback", Rarity.COMMON, "wave") { s, sh ->
            s.copy(knockbackMult = s.knockbackMult + 0.22f) to sh
        },
        UpgradeCard("aoe", "Big Hitbox", "+14% Size & Range", Rarity.UNCOMMON, "target") { s, sh ->
            s.copy(aoe = s.aoe + 0.14f) to sh
        },
        UpgradeCard("regen", "Cozy Regen", "+1.5 HP/sec", Rarity.UNCOMMON, "heal") { s, sh ->
            s.copy(hpRegen = s.hpRegen + 1.5f) to sh
        },
        UpgradeCard("life", "Vampire Bite", "+4% Life Steal", Rarity.RARE, "heart") { s, sh ->
            s.copy(lifeSteal = (s.lifeSteal + 0.04f).coerceAtMost(0.32f)) to sh
        },
        UpgradeCard("mag", "XP Magnet", "+40% Pickup Range", Rarity.COMMON, "magnet") { s, sh ->
            s.copy(magnet = s.magnet + 1.5f) to sh
        },
        UpgradeCard("shield", "Bubble Shield", "+1 Max Shield Charge", Rarity.RARE, "shield") { s, sh ->
            s.copy(maxShield = s.maxShield + 1) to (sh + 1)
        },
        UpgradeCard("luck", "Four-Leaf", "+15% Luck", Rarity.UNCOMMON, "star") { s, sh ->
            s.copy(luck = s.luck + 0.15f) to sh
        },
    )

    val shrineBoons = listOf(
        UpgradeCard("s_might", "Shrine of Might", "+22% DMG & +15% KB", Rarity.EPIC, "hammer") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.22f, knockbackMult = s.knockbackMult + 0.15f) to sh
        },
        UpgradeCard("s_haste", "Shrine of Haste", "+18% Atk Spd • -15% CD", Rarity.EPIC, "bolt") { s, sh ->
            s.copy(atkSpd = s.atkSpd + 0.18f, slamCdMult = s.slamCdMult * 0.85f, dashCdMult = s.dashCdMult * 0.85f) to sh
        },
        UpgradeCard("s_aegis", "Shrine of Aegis", "+1 Max Shield & Full Heal", Rarity.EPIC, "shield") { s, sh ->
            s.copy(maxShield = s.maxShield + 1) to (s.maxShield + 1)
        },
        UpgradeCard("s_greed", "Shrine of Greed", "+35% Gold & XP Gain", Rarity.EPIC, "star") { s, sh ->
            s.copy(goldMult = s.goldMult + 0.35f, xpMult = s.xpMult + 0.35f) to sh
        },
        UpgradeCard("s_crit", "Shrine of Crit", "+12% Crit • +30% Crit DMG", Rarity.EPIC, "target") { s, sh ->
            s.copy(critChance = (s.critChance + 0.12f).coerceAtMost(0.8f), critDmg = s.critDmg + 0.3f) to sh
        },
    )

    val shopItems = listOf(
        ShopItemDef("protein", "Bonk Shake", "+12% DMG • +10 Max HP", Rarity.COMMON, 16, "heart") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.12f, maxHp = s.maxHp + 10f) to sh
        },
        ShopItemDef("boots", "Spring Boots", "+12% Speed • -12% CD", Rarity.UNCOMMON, 15, "boot") { s, sh ->
            s.copy(speed = s.speed + 0.78f, slamCdMult = s.slamCdMult * 0.88f, dashCdMult = s.dashCdMult * 0.88f) to sh
        },
        ShopItemDef("armor", "Spud Helmet", "+10% Armor • +15 Max HP", Rarity.COMMON, 18, "shield") { s, sh ->
            s.copy(armor = (s.armor + 0.1f).coerceAtMost(0.65f), maxHp = s.maxHp + 15f) to sh
        },
        ShopItemDef("cheese", "Moldy Cheese", "+6% Lifesteal • +12% Luck", Rarity.UNCOMMON, 20, "heal") { s, sh ->
            s.copy(lifeSteal = (s.lifeSteal + 0.06f).coerceAtMost(0.32f), luck = s.luck + 0.12f) to sh
        },
        ShopItemDef("gloves", "Boxing Gloves", "+30% KB • +8% Crit", Rarity.UNCOMMON, 17, "hammer") { s, sh ->
            s.copy(knockbackMult = s.knockbackMult + 0.3f, critChance = (s.critChance + 0.08f).coerceAtMost(0.75f)) to sh
        },
        ShopItemDef("coil", "Turbo Coil", "+16% Atk Spd • +12% Size", Rarity.RARE, 22, "speed") { s, sh ->
            s.copy(atkSpd = s.atkSpd + 0.16f, aoe = s.aoe + 0.12f) to sh
        },
        ShopItemDef("shield_orb", "Aegis Orb", "+1 Max Shield Charge", Rarity.RARE, 25, "shield") { s, sh ->
            s.copy(maxShield = s.maxShield + 1) to (s.maxShield + 1)
        },
        ShopItemDef("crown", "Greed Crown", "+25% Gold & XP Gain", Rarity.EPIC, 19, "star") { s, sh ->
            s.copy(goldMult = s.goldMult + 0.25f, xpMult = s.xpMult + 0.25f) to sh
        },
        ShopItemDef("vial", "Berserk Vial", "+18% DMG • +10% Atk Spd", Rarity.RARE, 24, "fire") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.18f, atkSpd = s.atkSpd + 0.10f) to sh
        },
        ShopItemDef("lens", "Eagle Lens", "+10% Crit • +25% Crit DMG", Rarity.RARE, 21, "target") { s, sh ->
            s.copy(critChance = (s.critChance + 0.10f).coerceAtMost(0.82f), critDmg = s.critDmg + 0.25f) to sh
        },
        ShopItemDef("charm", "Lucky Charm", "+22% Luck • +15% Gold", Rarity.UNCOMMON, 16, "star") { s, sh ->
            s.copy(luck = s.luck + 0.22f, goldMult = s.goldMult + 0.15f) to sh
        },
        ShopItemDef("belt", "Titan Belt", "+30 Max HP • +2 HP/sec", Rarity.UNCOMMON, 19, "heal") { s, sh ->
            s.copy(maxHp = s.maxHp + 30f, hpRegen = s.hpRegen + 2.0f) to sh
        },
    )

    val allRelics = listOf(
        RelicDef("phoenix", "Phoenix Feather", "Revive once at 50% HP + fire blast", Rarity.EPIC, 34, "phoenix", 0xFFFF6B35),
        RelicDef("storm_heart", "Storm Heart", "Auto-zaps 3 foes every 5s", Rarity.RARE, 28, "bolt", 0xFF38BDF8),
        RelicDef("frost_ring", "Frost Nova Ring", "Freezes nearby foes when hit", Rarity.RARE, 26, "snowflake", 0xFF7DD3FC),
        RelicDef("thorns", "Thorns Carapace", "Reflects 160% DMG • +8% Armor", Rarity.UNCOMMON, 22, "shield", 0xFF4ADE80),
        RelicDef("chalice", "Vampiric Chalice", "Heal 6% HP per 10 KOs • +5% Steal", Rarity.RARE, 27, "heart", 0xFFFF4D6D),
        RelicDef("idol", "Coin Magnet Idol", "2x Magnet Range • +25% Gold", Rarity.UNCOMMON, 22, "magnet", 0xFFFDE047),
        RelicDef("overclock", "Overclock Gear", "-20% Cooldowns • +14% Atk Spd", Rarity.RARE, 28, "speed", 0xFF22D3EE),
        RelicDef("meteor_totem", "Meteor Totem", "Drops explosive meteor every 6s", Rarity.EPIC, 32, "fire", 0xFFFB923C),
        RelicDef("titan_knuckle", "Titan Knuckle", "+35% KB • +20% Size • +18% DMG", Rarity.UNCOMMON, 25, "hammer", 0xFFC084FC),
        RelicDef("clover", "Lucky Clover", "+30% Luck • +12% Crit Chance", Rarity.UNCOMMON, 23, "star", 0xFF84CC16),
        RelicDef("hourglass", "Chrono Hourglass", "Dash freezes nearby foes briefly", Rarity.EPIC, 30, "hourglass", 0xFFA78BFA),
        RelicDef("golden_crown", "Golden Crown", "+45% XP & Gold • Bonus Elite loot", Rarity.EPIC, 34, "crown", 0xFFFBBF24),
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

    fun scaledItemPrice(item: ShopItemDef, timesBought: Int): Int {
        val count = timesBought.coerceAtLeast(0)
        return (item.price * (1f + count * 0.50f)).toInt()
    }

    fun scaledWeaponPrice(wt: WeaponType, rarity: Rarity, timesBought: Int): Int {
        val count = timesBought.coerceAtLeast(0)
        return (wt.basePrice * rarity.priceMult * (1f + count * 0.25f)).toInt()
    }

    fun generateShopOffers(
        weapons: List<WeaponInstance>,
        ownedRelicIds: Set<String>,
        itemPurchaseCounts: Map<String, Int>,
        weaponPurchaseCounts: Map<WeaponType, Int>,
        nextOfferId: () -> Int,
        rng: Random,
    ): List<ShopOffer> {
        val offers = mutableListOf<ShopOffer>()
        // 2 weapons (include chance to match owned weapon for T1->T2->T3->T4->EVO merging!)
        val wPool = WeaponType.entries.shuffled(rng)
        val pickedTypes = mutableListOf<WeaponType>()
        if (weapons.isNotEmpty() && rng.nextFloat() < 0.6f) {
            pickedTypes.add(weapons.random(rng).type)
        }
        for (wt in wPool) {
            if (pickedTypes.size >= 2) break
            if (wt !in pickedTypes) pickedTypes.add(wt)
        }
        for (wt in pickedTypes) {
            val match = weapons.firstOrNull { it.type == wt && it.rarity.next() != null }
            val canMerge = match != null
            val rarity = if (canMerge && match != null) match.rarity else Rarity.COMMON
            val boughtCount = weaponPurchaseCounts[wt] ?: 0
            val price = scaledWeaponPrice(wt, rarity, boughtCount)
            offers.add(ShopOffer.WeaponOffer(nextOfferId(), wt, rarity, price, false, canMerge, boughtCount))
        }
        // 1–2 unique unowned Relics per shop roll
        val availableRelics = allRelics.filter { it.id !in ownedRelicIds }.shuffled(rng)
        val relicSlots = if (availableRelics.size >= 2 && rng.nextFloat() < 0.55f) 2 else 1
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

    fun waveDuration(wave: Int): Float = 60f
}
