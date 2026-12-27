package com.example.game

import com.example.audio.SoundEngine
import com.example.data.PlayerRecords
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core world simulation for Nexi's Playground:
 * Vampire Survivors-style weapon leveling (Lv 1..5) + paired passive evolutions (EVO / Lv 6),
 * tight stat caps, smooth XP pacing, 8 biomes, room walls, jump pads, campfires, teleporters,
 * shrines, dual Dash/Ability controls, 31 monsters, bosses, trophies, silver meta & PC input.
 */
class GameEngine(
    internal val soundEngine: SoundEngine,
    private val onRunEnded: (wave: Int, kills: Int, maxCombo: Int, silverEarned: Int) -> Unit,
    private val onCrateBroken: (newTotal: Int) -> Unit,
    private val onTrophyUnlocked: (id: String, rewardSilver: Int) -> Unit,
) {
    val rng = Random(System.currentTimeMillis())

    var screen: GameScreen = GameScreen.TITLE
    var hero: HeroType = HeroType.SPUD
    var difficulty: Difficulty = Difficulty.NORMAL
    var records: PlayerRecords = PlayerRecords()
    var stats: PlayerStats = hero.bonusStats

    // Player physics state (world units)
    var playerX = 0f
    var playerZ = 0f
    var playerVx = 0f
    var playerVz = 0f
    var playerFacing = 0f // atan2(vx, vz)
    val playerR = 0.72f
    var playerHp = 110f
    var shield = 0
    var shieldTimer = 0f
    var hurtTimer = 0f
    var jumpTimer = 0f
    val jumpDur = 0.44f
    var jumpY = 0f
    var jumpPadCd = 0f
    var tpCd = 0f
    var walkPhase = 0f
    var playerMoveBlend = 0f
    var playerAttackTimer = 0f
    var playerAttackAngle = 0f
    var playerSlamAnim = 0f
    private var stepDustTimer = 0f

    // Per-second lifesteal heal budget (prevents infinite facetanking in huge packs)
    var lifeStealHealBudget = 0f

    // Dual abilities: Hero Signature Ability & DASH
    var slamCd = 0f
    var dashCd = 0f
    val dashBaseCd = 2.35f
    var dashTimer = 0f
    val dashDur = 0.17f
    var dashDirX = 0f
    var dashDirZ = 1f
    var speedBoostTimer = 0f

    // Camera & juice
    var camX = 0f
    var camZ = 0f
    var shakeMag = 0f
    var hitstopTimer = 0f
    var worldTime = 0f

    // Input vector from virtual joystick or PC keyboard (-1..1)
    var moveInputX = 0f
    var moveInputZ = 0f

    // Optional PC mouse aim override
    var aimOverrideActive = false
    var aimDirX = 0f
    var aimDirZ = 1f

    // Wave & progression
    var wave = 1
    var waveTime = 60f
    var runElapsedTime = 0f
    var spawnTimer = 0.25f
    var bossSpawned = false
    var eliteWaveSpawned = false
    var midEventTriggered = false
    var fireHealTick = 0f
    var magnetDropCd = 0f
    var victoryAchieved = false
    var isEndless = false

    // Temporary world power-up timers
    var frenzyTimer = 0f
    var giantTimer = 0f
    var globalFreezeTimer = 0f

    // Passive Tomes (max 6 slots, Lv 1..5 each) & Telemetry
    val ownedPassives = mutableMapOf<String, Int>()
    val weaponDamageDealt = mutableMapOf<WeaponType, Float>()
    var rerollsLeft = GameCatalog.BASE_REROLLS_PER_RUN

    // Relic passive/active runtime state
    val ownedRelics = ArrayList<RelicDef>()
    var phoenixUsed = false
    var stormRelicTimer = 3.0f
    var meteorRelicTimer = 4.5f
    var gravityRelicTimer = 5.5f
    var venomRelicCd = 0f
    var prismRelicCd = 0f
    var chaliceKillCounter = 0

    // Animated gate-drop visuals
    data class DroppingGate(
        val wall: BarrierWall,
        var life: Float,
        val maxLife: Float = 1.65f,
    )
    val droppingGates = ArrayList<DroppingGate>()
    var gateFlashTimer = 0f
    var gateFlashColorHex = 0xFFFDE047L

    fun hasRelic(id: String): Boolean = ownedRelics.any { it.id == id }

    fun recordWeaponDamage(source: WeaponType?, amount: Float) {
        if (source == null || amount <= 0f || !amount.isFinite()) return
        weaponDamageDealt[source] = (weaponDamageDealt[source] ?: 0f) + amount
    }

    fun grantRelic(relic: RelicDef): Boolean {
        if (hasRelic(relic.id)) return false
        ownedRelics.add(relic)
        stats = GameCatalog.clampStats(
            when (relic.id) {
                "clover" -> stats.copy(luck = stats.luck + 0.14f)
                "chalice" -> stats.copy(lifeSteal = stats.lifeSteal + 0.02f)
                "overclock" -> stats.copy(slamCdMult = stats.slamCdMult * 0.90f, dashCdMult = stats.dashCdMult * 0.90f)
                "blood_fang" -> stats.copy(critDmg = stats.critDmg + 0.18f)
                "wind_anklet" -> stats.copy(dashCdMult = stats.dashCdMult * 0.88f)
                "aegis_core" -> stats.copy(maxShield = stats.maxShield + 1)
                "medkit" -> stats.copy(maxHp = stats.maxHp + 22f, hpRegen = stats.hpRegen + 1.0f)
                "golden_dice" -> stats.copy(luck = stats.luck + 0.20f)
                "sun_dial" -> stats.copy(slamCdMult = stats.slamCdMult * 0.92f)
                else -> stats
            }
        )
        when (relic.id) {
            "aegis_core" -> shield = (shield + 1).coerceAtMost(stats.maxShield)
            "medkit" -> playerHp = min(stats.maxHp, playerHp + 22f)
            "golden_dice" -> rerollsLeft += 1
        }
        if (ownedRelics.size >= 4) tryUnlockTrophy("relics")
        soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
        rings.add(ShockRing(playerX, playerZ, 4.4f, relic.colorHex, 0.38f, 0.38f))
        spawnParticles(playerX, 1.2f, playerZ, relic.colorHex, 14)
        showToast("RELIC: ${relic.name}!")
        pushHudSnapshot()
        return true
    }

    fun upgradeOrAddWeapon(type: WeaponType): Boolean {
        val idx = weapons.indexOfFirst { it.type == type }
        return if (idx >= 0) {
            val cur = weapons[idx]
            if (cur.isEvolved || cur.level >= GameCatalog.MAX_BASE_WEAPON_LEVEL) return false
            val nextLv = cur.level + 1
            weapons[idx] = cur.copy(
                level = nextLv,
                rarity = Rarity.forWeaponLevel(nextLv, isEvolved = false),
            )
            addText(playerX, 2.5f, playerZ, "${type.displayName} Lv $nextLv!", type.accentHex, 18f)
            showToast("${type.displayName} Lv $nextLv")
            true
        } else {
            if (weapons.size >= GameCatalog.MAX_WEAPONS) return false
            weapons.add(WeaponInstance(allocId(), type, Rarity.COMMON, level = 1, isEvolved = false))
            weaponDamageDealt.putIfAbsent(type, 0f)
            addText(playerX, 2.5f, playerZ, "NEW: ${type.displayName}!", type.accentHex, 18f)
            showToast("NEW WEAPON: ${type.displayName}")
            true
        }
    }

    fun evolveWeapon(type: WeaponType): Boolean {
        val idx = weapons.indexOfFirst { it.type == type && !it.isEvolved }
        if (idx < 0) return false
        val cur = weapons[idx]
        val evo = GameCatalog.evolutionFor(type) ?: return false
        weapons[idx] = cur.copy(
            level = GameCatalog.EVOLVED_WEAPON_LEVEL,
            isEvolved = true,
            rarity = Rarity.AWAKENED,
        )
        tryUnlockTrophy("evolve")
        rings.add(ShockRing(playerX, playerZ, 6.2f, 0xFFFF4D6DL, 0.55f, 0.55f))
        spawnParticles(playerX, 1.4f, playerZ, 0xFFFFD43BL, 22)
        shakeMag = max(shakeMag, 0.42f)
        soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.78f)
        addText(playerX, 2.8f, playerZ, "EVO: ${evo.evolvedName}!", 0xFFFFD43BL, 21f)
        showToast("★ EVOLVED: ${evo.evolvedName}!")
        pushHudSnapshot()
        return true
    }

    fun upgradeOrAddPassive(id: String): Boolean {
        val def = GameCatalog.passiveDef(id) ?: return false
        val curLv = ownedPassives[id] ?: 0
        if (curLv == 0 && ownedPassives.size >= GameCatalog.MAX_PASSIVES) return false
        if (curLv >= def.maxLevel) return false
        val prevMax = stats.maxHp
        ownedPassives[id] = curLv + 1
        stats = GameCatalog.applyPassiveLevelUp(id, stats)
        val hpGain = (stats.maxHp - prevMax).coerceAtLeast(0f)
        if (hpGain > 0f) playerHp = min(stats.maxHp, playerHp + hpGain)
        addText(playerX, 2.4f, playerZ, "${def.name} Lv ${curLv + 1}", def.colorHex, 17f)
        showToast("${def.name} Lv ${curLv + 1}")
        return true
    }

    fun buildEvolutionHints(): List<EvolutionHint> {
        val relicIds = ownedRelics.map { it.id }.toSet()
        return weapons.mapNotNull { w ->
            val evo = GameCatalog.evolutionFor(w.type) ?: return@mapNotNull null
            val pDef = GameCatalog.passiveDef(evo.passiveId) ?: return@mapNotNull null
            val pLv = ownedPassives[pDef.id] ?: 0
            val altOwned = evo.altRelicId != null && evo.altRelicId in relicIds
            EvolutionHint(
                weaponType = w.type,
                weaponName = w.displayName,
                weaponLevel = w.level,
                evolvedName = evo.evolvedName,
                passiveId = pDef.id,
                passiveName = pDef.name,
                passiveLevel = pLv,
                isReady = GameCatalog.canEvolve(w, ownedPassives, relicIds),
                isEvolved = w.isEvolved,
                altRelicOwned = altOwned,
            )
        }
    }

    fun currentWaveProgress(): Float {
        val dur = GameCatalog.waveDuration(wave).coerceAtLeast(1f)
        return (1f - (waveTime / dur)).coerceIn(0f, 1f)
    }

    fun currentThreatMultiplier(): Float =
        GameCatalog.enemyHpMultiplier(wave, difficulty, currentWaveProgress(), runElapsedTime)

    fun maxActiveEnemies(): Int = (65 + wave * 11).coerceAtMost(165)

    fun currentBiomeName(): String = PlaygroundWorld.currentBiomeName(playerX, playerZ)

    fun effectiveDmgMult(): Float {
        var m = stats.dmgMult
        when (currentBiomeName()) {
            "Lava Foundry" -> m += 0.10f
            "Void Rift" -> m += 0.12f
        }
        if (hasRelic("titan_knuckle")) m += 0.08f
        if (giantTimer > 0f) m += 0.20f
        return m.coerceAtMost(GameCatalog.MAX_DMG_MULT + 0.35f)
    }

    fun effectiveAtkSpd(): Float {
        var a = stats.atkSpd
        if (currentBiomeName() == "Neon Arcade") a += 0.10f
        if (hasRelic("overclock")) a += 0.06f
        if (hasRelic("war_drum")) a += 0.05f
        if (frenzyTimer > 0f) a *= 1.30f
        return a.coerceIn(0.6f, GameCatalog.MAX_ATK_SPD)
    }

    fun effectiveMoveSpeed(): Float {
        var s = stats.speed
        when (currentBiomeName()) {
            "Campfire Vault" -> s *= 1.08f
            "Solar Dunes" -> s *= 1.08f
        }
        if (hasRelic("wind_anklet")) s *= 1.09f
        if (frenzyTimer > 0f) s *= 1.12f
        return s.coerceIn(4.5f, GameCatalog.MAX_MOVE_SPEED)
    }

    fun effectiveCritChance(): Float {
        var c = stats.critChance
        when (currentBiomeName()) {
            "Crystal Cavern" -> c += 0.08f
            "Void Rift" -> c += 0.06f
        }
        if (hasRelic("clover")) c += 0.05f
        return c.coerceIn(0f, GameCatalog.MAX_CRIT_CHANCE)
    }

    fun effectiveAoe(): Float {
        var a = stats.aoe
        if (hasRelic("titan_knuckle")) a *= 1.08f
        if (giantTimer > 0f) a *= 1.18f
        return a.coerceIn(0.75f, GameCatalog.MAX_AOE)
    }

    fun effectiveKnockback(): Float {
        var k = stats.knockbackMult
        if (currentBiomeName() == "North Citadel") k += 0.12f
        if (hasRelic("titan_knuckle")) k *= 1.15f
        if (giantTimer > 0f) k *= 1.20f
        return k.coerceIn(0.5f, GameCatalog.MAX_KNOCKBACK)
    }

    fun effectiveArmor(): Float {
        var a = stats.armor
        when (currentBiomeName()) {
            "North Citadel" -> a += 0.08f
            "Emerald Sanctum" -> a += 0.06f
        }
        if (hasRelic("thorns")) a += 0.04f
        return a.coerceIn(0f, GameCatalog.MAX_ARMOR)
    }

    fun effectiveMagnet(): Float {
        var m = stats.magnet
        if (currentBiomeName() == "Campfire Vault") m *= 1.10f
        if (hasRelic("idol")) m *= 1.35f
        if (hasRelic("scholar_tome")) m *= 1.10f
        return m.coerceIn(2.5f, GameCatalog.MAX_MAGNET)
    }

    fun effectiveXpMult(): Float =
        (stats.xpMult +
            (when (currentBiomeName()) {
                "Desert Oasis" -> 0.15f
                "Starlight Spire" -> 0.20f
                else -> 0f
            }) +
            (if (hasRelic("golden_crown")) 0.18f else 0f) +
            (if (hasRelic("scholar_tome")) 0.16f else 0f))
            .coerceIn(0.5f, 2.5f)

    fun effectiveGoldMult(): Float =
        (stats.goldMult +
            (when (currentBiomeName()) {
                "Desert Oasis" -> 0.15f
                "Solar Dunes" -> 0.20f
                else -> 0f
            }) +
            (if (hasRelic("idol")) 0.12f else 0f) +
            (if (hasRelic("golden_crown")) 0.18f else 0f))
            .coerceIn(0.5f, 2.75f)

    fun effectiveCdMult(): Float = when (currentBiomeName()) {
        "Neon Arcade" -> 0.92f
        "Starlight Spire" -> 0.90f
        else -> 1f
    }.coerceAtLeast(GameCatalog.MIN_COOLDOWN_MULT)

    fun effectiveSlamCd(): Float =
        hero.abilityCd * (stats.slamCdMult * effectiveCdMult()).coerceAtLeast(GameCatalog.MIN_COOLDOWN_MULT)

    fun effectiveDashCd(): Float =
        dashBaseCd * (stats.dashCdMult * effectiveCdMult()).coerceAtLeast(GameCatalog.MIN_COOLDOWN_MULT)

    var xp = 0f
    var xpToNext = GameCatalog.xpRequiredForLevel(1)
    var level = 1
    var pendingLevels = 0
    var pendingShrine = false
    var gold = 0
    var kills = 0
    var wavePendingSpawns = 0
    var unlockedTier = 0
    var combo = 0
    var maxCombo = 0
    var comboTimer = 0f
    var rerollCost = 5
    var silverEarnedLastRun = 0
    private var silverAwardedSoFar = 0
    var newRecord = false
    var runRecorded = false

    // Toast notification
    var toastMessage: String? = null
    var toastTimer = 0f

    // Entities
    val weapons = ArrayList<WeaponInstance>()
    val enemies = ArrayList<Enemy>()
    val projectiles = ArrayList<Projectile>()
    val gems = ArrayList<Gem>()
    val pickups = ArrayList<WorldPickup>()
    val crates = ArrayList<Crate>()
    val rings = ArrayList<ShockRing>()
    val dangerZones = ArrayList<DangerZone>()
    val bolts = ArrayList<LightningBolt>()
    val particles = ArrayList<Particle>()
    val texts = ArrayList<FloatingText>()
    var shrine: Shrine? = null

    var draftTitle = "LEVEL UP!"
    var draftSubtitle = "Choose 1 upgrade"
    var draftChoices: List<UpgradeCard> = emptyList()
    var shopOffers: List<ShopOffer> = emptyList()
    val shopItemPurchases = mutableMapOf<String, Int>()
    val weaponPurchases = mutableMapOf<WeaponType, Int>()

    private var nextId = 1
    private var hudSyncTimer = 0f
    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    fun allocId(): Int = nextId++

    fun applyRecords(rec: PlayerRecords) {
        records = rec
        difficulty = Difficulty.fromId(rec.difficultyId)
        soundEngine.enabled = rec.soundEnabled
        soundEngine.musicEnabled = rec.musicEnabled
        pushHudSnapshot()
    }

    fun selectHero(h: HeroType) {
        hero = h
        soundEngine.play(SoundEngine.Sfx.PICKUP, 0.45f)
        pushHudSnapshot()
    }

    fun selectDifficulty(diff: Difficulty) {
        difficulty = diff
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.45f)
        pushHudSnapshot()
    }

    fun setMoveInput(x: Float, z: Float) {
        if (!x.isFinite() || !z.isFinite()) {
            moveInputX = 0f
            moveInputZ = 0f
            return
        }
        val mag = hypot(x, z)
        if (mag > 1f) {
            moveInputX = x / mag
            moveInputZ = z / mag
        } else {
            moveInputX = x
            moveInputZ = z
        }
    }

    fun setAimDirection(dx: Float, dz: Float) {
        if (!dx.isFinite() || !dz.isFinite()) return
        val mag = hypot(dx, dz)
        if (mag < 0.05f) return
        aimDirX = dx / mag
        aimDirZ = dz / mag
        aimOverrideActive = true
    }

    fun clearAimOverride() {
        aimOverrideActive = false
    }

    fun togglePause() {
        when (screen) {
            GameScreen.PLAYING -> pauseGame()
            GameScreen.PAUSED -> resumeGame()
            else -> Unit
        }
    }

    fun triggerAbility() = triggerSlam()

    fun chooseDraftCard(index: Int) {
        val card = draftChoices.getOrNull(index) ?: return
        selectDraftCard(card)
    }

    fun rerollDraft() {
        if (screen != GameScreen.LEVEL_UP || rerollsLeft <= 0) return
        rerollsLeft--
        val prevIds = draftChoices.map { it.id }.toSet()
        draftChoices = GameCatalog.buildLevelUpDraft(
            weapons = weapons,
            ownedPassives = ownedPassives,
            ownedRelicIds = ownedRelics.map { it.id }.toSet(),
            rng = rng,
            excludeIds = prevIds,
        )
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.55f)
        showToast("Rerolled! ($rerollsLeft left)")
        pushHudSnapshot()
    }

    fun buyShopOfferByIndex(index: Int) {
        val offer = shopOffers.getOrNull(index) ?: return
        buyShopOffer(offer.id)
    }

    fun nextWaveFromShop() = startNextWaveFromShop()

    fun continueEndless() {
        if (screen != GameScreen.VICTORY) return
        isEndless = true
        runRecorded = false
        startWave(wave + 1)
    }

    fun toggleSound(): Boolean {
        val next = !soundEngine.enabled
        soundEngine.enabled = next
        if (next) soundEngine.play(SoundEngine.Sfx.CLICK, 0.45f)
        pushHudSnapshot()
        return next
    }

    fun toggleMusic(): Boolean {
        val next = !soundEngine.musicEnabled
        soundEngine.musicEnabled = next
        pushHudSnapshot()
        return next
    }

    fun skipMusicTrack() {
        if (!soundEngine.musicEnabled) return
        val name = soundEngine.skipToNextTrack()
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.4f)
        showToast("♫ $name")
    }

    fun showToast(msg: String) {
        toastMessage = msg
        toastTimer = 2.0f
        pushHudSnapshot()
    }

    fun tryUnlockTrophy(id: String) {
        if (id in records.trophies) return
        val def = GameCatalog.trophies.firstOrNull { it.id == id } ?: return
        records = records.copy(
            trophies = records.trophies + id,
            silver = records.silver + def.rewardSilver,
        )
        onTrophyUnlocked(id, def.rewardSilver)
        soundEngine.play(SoundEngine.Sfx.SHRINE, 0.65f)
        showToast("TROPHY: ${def.name}! +${def.rewardSilver} Silver")
    }

    fun startNewRun(selectedHero: HeroType = hero) {
        hero = selectedHero
        val base = hero.bonusStats
        stats = GameCatalog.clampStats(
            base.copy(
                maxHp = base.maxHp * (1f + records.metaHp * 0.08f),
                speed = base.speed * (1f + records.metaSpd * 0.04f),
                dmgMult = base.dmgMult + records.metaDmg * 0.05f,
                goldMult = base.goldMult + records.metaGold * 0.08f,
            )
        )
        playerHp = stats.maxHp
        shield = stats.maxShield
        shieldTimer = 0f
        lifeStealHealBudget = stats.maxHp * GameCatalog.MAX_LIFESTEAL_HEAL_PER_SEC_RATIO
        playerX = 0f
        playerZ = 0f
        playerVx = 0f
        playerVz = 0f
        camX = 0f
        camZ = 0f
        hurtTimer = 0.8f
        jumpTimer = 0f
        jumpY = 0f
        jumpPadCd = 0f
        tpCd = 0f
        slamCd = 0f
        dashCd = 0f
        dashTimer = 0f
        speedBoostTimer = 0f
        playerMoveBlend = 0f
        playerAttackTimer = 0f
        playerSlamAnim = 0f
        stepDustTimer = 0f
        frenzyTimer = 0f
        giantTimer = 0f
        globalFreezeTimer = 0f
        magnetDropCd = 0f
        shakeMag = 0f
        hitstopTimer = 0f
        wave = 1
        runElapsedTime = 0f
        xp = 0f
        xpToNext = GameCatalog.xpRequiredForLevel(1)
        level = 1
        pendingLevels = 0
        pendingShrine = false
        gold = 0
        kills = 0
        combo = 0
        maxCombo = 0
        comboTimer = 0f
        rerollCost = 5
        rerollsLeft = GameCatalog.BASE_REROLLS_PER_RUN +
            (if (hero.bonusStats.luck >= 0.15f) 1 else 0) +
            (if (records.metaGold >= 3) 1 else 0)
        silverEarnedLastRun = 0
        silverAwardedSoFar = 0
        newRecord = false
        runRecorded = false
        victoryAchieved = false
        isEndless = false
        moveInputX = 0f
        moveInputZ = 0f
        aimOverrideActive = false
        draftChoices = emptyList()
        shopOffers = emptyList()
        shopItemPurchases.clear()
        weaponPurchases.clear()
        ownedPassives.clear()
        weaponDamageDealt.clear()

        weapons.clear()
        weapons.add(WeaponInstance(allocId(), hero.startingWeapon, Rarity.COMMON, level = 1, isEvolved = false))
        weaponDamageDealt[hero.startingWeapon] = 0f
        ownedRelics.clear()
        phoenixUsed = false
        stormRelicTimer = 3.0f
        meteorRelicTimer = 4.5f
        gravityRelicTimer = 5.5f
        venomRelicCd = 0f
        prismRelicCd = 0f
        chaliceKillCounter = 0
        droppingGates.clear()
        gateFlashTimer = 0f
        unlockedTier = 0
        startWave(1)
    }

    private fun startWave(waveNum: Int, carryOver: Boolean = false) {
        wave = waveNum
        waveTime = GameCatalog.waveDuration(waveNum)
        val newQuota = GameCatalog.waveSpawnCount(waveNum)
        spawnTimer = 0.28f
        bossSpawned = false
        eliteWaveSpawned = false
        midEventTriggered = false
        soundEngine.onWaveStarted(waveNum)
        soundEngine.isPlayingMusic = true

        if (carryOver) {
            wavePendingSpawns += newQuota
            if (crates.size < 12) spawnAdditionalCrates(8)
        } else {
            wavePendingSpawns = newQuota
            enemies.clear()
            projectiles.clear()
            gems.clear()
            pickups.clear()
            rings.clear()
            dangerZones.clear()
            bolts.clear()
            particles.clear()
            texts.clear()
            spawnWaveCrates()
            spawnShrine()
        }

        val alive = enemies.count { !it.dead }
        val roomLeft = (maxActiveEnemies() - alive).coerceAtLeast(0)
        val initialPack = (8 + (waveNum - 1).coerceAtMost(8)).coerceAtMost(wavePendingSpawns).coerceAtMost(roomLeft)
        repeat(initialPack) {
            spawnEnemy(GameCatalog.pickEnemyDef(waveNum, rng))
            wavePendingSpawns--
        }

        val newTier = PlaygroundWorld.expansionTier(waveNum)
        val expandedTier = newTier > unlockedTier
        if (expandedTier) {
            val prevTier = unlockedTier
            val prevHalf = if (prevTier <= 1) PlaygroundWorld.BASE_HALF else PlaygroundWorld.BASE_HALF + (prevTier - 1) * PlaygroundWorld.RING_STEP
            val ringCol = PlaygroundWorld.gateColorForTier(newTier)
            if (newTier == 1) {
                PlaygroundWorld.sealedBarriers.forEach { g ->
                    droppingGates.add(DroppingGate(g, 1.65f, 1.65f))
                }
            } else {
                val prevWave = if (prevTier <= 1) {
                    PlaygroundWorld.CORNER_UNLOCK_WAVE
                } else {
                    PlaygroundWorld.CORNER_UNLOCK_WAVE + (prevTier - 1) * 5
                }
                PlaygroundWorld.outerFrontierGates(prevWave).forEach { g ->
                    droppingGates.add(DroppingGate(g, 1.80f, 1.80f))
                }
                listOf(
                    0f to -prevHalf,
                    0f to prevHalf,
                    -prevHalf to 0f,
                    prevHalf to 0f,
                ).forEach { (gx, gz) ->
                    rings.add(ShockRing(gx, gz, 12f, ringCol, 0.72f, 0.72f))
                    spawnParticles(gx, 1.6f, gz, 0xFFFFFFFFL, 12)
                }
            }
            unlockedTier = newTier
            gateFlashTimer = 1.40f
            gateFlashColorHex = ringCol
            if (newTier == 1) {
                PlaygroundWorld.biomePads
                    .filter { it.unlockWave == PlaygroundWorld.CORNER_UNLOCK_WAVE }
                    .forEach { b ->
                        crates.add(Crate(allocId(), b.x, b.z, 26f, isChest = true))
                        rings.add(ShockRing(b.x, b.z, 9.5f, b.borderHex, 0.7f, 0.7f))
                        spawnParticles(b.x, 1.4f, b.z, b.borderHex, 18)
                    }
            } else {
                val chestDist = prevHalf + PlaygroundWorld.RING_STEP * 0.5f
                listOf(
                    0f to -chestDist,
                    0f to chestDist,
                    -chestDist to 0f,
                    chestDist to 0f,
                ).forEach { (cx, cz) ->
                    crates.add(Crate(allocId(), cx, cz, 26f + newTier * 2f, isChest = true))
                    rings.add(ShockRing(cx, cz, 10.5f, ringCol, 0.75f, 0.75f))
                    spawnParticles(cx, 1.4f, cz, ringCol, 16)
                }
            }
            while (crates.size > 60) {
                val idx = crates.indexOfFirst { !it.isChest }
                if (idx >= 0) crates.removeAt(idx) else break
            }
            rings.add(ShockRing(playerX, playerZ, 12f, ringCol, 0.65f, 0.65f))
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.85f)
            shakeMag = max(shakeMag, 0.58f)
        }

        if (hasRelic("war_drum")) {
            frenzyTimer = max(frenzyTimer, 1.5f)
            rings.add(ShockRing(playerX, playerZ, 5.2f, 0xFFF59E0BL, 0.35f, 0.35f))
        }

        screen = GameScreen.PLAYING
        soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.50f)
        when {
            expandedTier && newTier >= PlaygroundWorld.MAX_TIER -> showToast("WAVE $wave! FULL WORLD UNLOCKED!")
            expandedTier && newTier == 1 && carryOver -> showToast("WAVE $wave OVERFLOW • 4 CORNERS UNLOCKED!")
            expandedTier && newTier == 1 -> showToast("GATES DROPPED! 4 NEW BIOMES UNLOCKED!")
            expandedTier -> showToast("GATES DROPPED! RING ${newTier - 1} OPEN!")
            carryOver && wave % 5 == 0 -> showToast("TIME UP! BOSS WAVE $wave (+$newQuota)!")
            carryOver -> showToast("TIME UP! WAVE $wave OVERFLOW (+$newQuota)!")
            wave % 5 == 0 -> showToast("BOSS WAVE $wave! ($newQuota FOES)")
            isEndless -> showToast("ENDLESS WAVE $wave!")
            else -> showToast("WAVE $wave — $newQuota FOES!")
        }
        pushHudSnapshot()
    }

    private fun spawnAdditionalCrates(count: Int) {
        val centers = PlaygroundWorld.unlockedRoomCenters(wave)
        for (i in 0 until count) {
            if (crates.size >= 60) break
            val isChest = i == 0
            val rc = centers.random(rng)
            val cx = rc.x + rng.nextFloat() * 24f - 12f
            val cz = rc.z + rng.nextFloat() * 24f - 12f
            if (!PlaygroundWorld.hitsWall(cx, cz, 1.0f, wave)) {
                crates.add(Crate(allocId(), cx, cz, if (isChest) 28f else 16f, isChest))
            }
        }
    }

    private fun spawnShrine() {
        val rc = PlaygroundWorld.unlockedRoomCenters(wave).random(rng)
        shrine = Shrine(rc.x + rng.nextFloat() * 10f - 5f, rc.z + rng.nextFloat() * 10f - 5f)
    }

    private fun spawnWaveCrates() {
        crates.clear()
        val centers = PlaygroundWorld.unlockedRoomCenters(wave)
        for (i in 0 until 24) {
            val isChest = i == 0 || i == 8
            val rc = centers[i % centers.size]
            val cx = rc.x + rng.nextFloat() * 24f - 12f
            val cz = rc.z + rng.nextFloat() * 24f - 12f
            if (!PlaygroundWorld.hitsWall(cx, cz, 1.0f, wave)) {
                crates.add(Crate(allocId(), cx, cz, if (isChest) 28f else 16f, isChest))
            }
        }
    }

    fun triggerDash() {
        if (screen != GameScreen.PLAYING || dashCd > 0f) return
        val mag = hypot(moveInputX, moveInputZ)
        if (mag > 0.1f) {
            dashDirX = moveInputX / mag
            dashDirZ = moveInputZ / mag
        } else {
            dashDirX = sin(playerFacing)
            dashDirZ = cos(playerFacing)
        }
        dashTimer = dashDur
        dashCd = effectiveDashCd()
        hurtTimer = max(hurtTimer, 0.24f)
        soundEngine.play(SoundEngine.Sfx.DASH, 0.6f)
        spawnParticles(playerX, 0.8f, playerZ, 0xFF38BDF8L, 8)
        if (hasRelic("hourglass")) {
            val r = 5.4f * effectiveAoe()
            rings.add(ShockRing(playerX, playerZ, r, 0xFFA78BFAL, 0.34f, 0.34f))
            enemies.forEach { e ->
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= r + e.def.radius) {
                    e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 0.7f else 1.5f)
                }
            }
        }
        if (hasRelic("ember_boots")) {
            val r = 3.8f * effectiveAoe()
            val dmg = (14f + wave * 3f) * effectiveDmgMult()
            rings.add(ShockRing(playerX, playerZ, r, 0xFFF97316L, 0.36f, 0.36f))
            spawnParticles(playerX, 0.7f, playerZ, 0xFFFB923CL, 14)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.45f)
            enemies.toList().forEach { e ->
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= r + e.def.radius) {
                    hitEnemy(e, dmg, 7f, atan2(e.x - playerX, e.z - playerZ))
                }
            }
        }
    }

    fun triggerSlam() {
        if (screen != GameScreen.PLAYING || slamCd > 0f) return
        slamCd = effectiveSlamCd()
        playerAttackTimer = 1f
        playerSlamAnim = 1f
        playerAttackAngle = if (aimOverrideActive) atan2(aimDirX, aimDirZ) else playerFacing
        val aoe = effectiveAoe()
        val dmgMult = effectiveDmgMult()
        val kbMult = effectiveKnockback()
        when (hero) {
            HeroType.SPUD -> {
                val range = 4.3f * aoe
                val dmg = 26f * dmgMult
                val kb = 16f * kbMult
                rings.add(ShockRing(playerX, playerZ, range, hero.abilityColorHex, 0.38f, 0.38f))
                spawnParticles(playerX, 0.7f, playerZ, hero.abilityColorHex, 16)
                shakeMag = max(shakeMag, 0.40f)
                hitstopTimer = max(hitstopTimer, 0.022f)
                soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.78f)
                var linked = 0
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    if (hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                        hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ), hero.startingWeapon)
                        if (linked < 5) {
                            bolts.add(LightningBolt(playerX, playerZ, e.x, e.z, 0xFF38BDF8L))
                            linked++
                        }
                    }
                }
                for (c in crates.toList()) {
                    if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
                }
                addText(playerX, 2.3f, playerZ, if (linked >= 2) "BONK x$linked!" else "BONK SLAM!", 0xFFFFE066L, 19f)
            }

            HeroType.CALCIUM -> {
                val dmg = 14f * dmgMult
                val kb = 5.5f * kbMult
                val count = 12
                for (i in 0 until count) {
                    val a = (i.toFloat() / count) * (2f * PI.toFloat()) + playerAttackAngle
                    projectiles.add(
                        Projectile(
                            playerX, playerZ, sin(a) * 18.5f, cos(a) * 18.5f,
                            dmg, kb, false, 0xFFE2E8F0L, 11.5f * aoe, life = 1.0f,
                            sourceWeapon = hero.startingWeapon,
                        )
                    )
                }
                speedBoostTimer = 1.4f
                rings.add(ShockRing(playerX, playerZ, 3.0f, 0xFFE2E8F0L, 0.28f, 0.28f))
                spawnParticles(playerX, 0.9f, playerZ, 0xFFE2E8F0L, 12)
                soundEngine.play(SoundEngine.Sfx.SHOTGUN, 0.65f)
                shakeMag = max(shakeMag, 0.20f)
                addText(playerX, 2.3f, playerZ, "BONE NOVA!", 0xFFE2E8F0L, 18f)
            }

            HeroType.MEGACHAD -> {
                val range = 4.9f * aoe
                val dmg = 16f * dmgMult
                val kb = 20f * kbMult
                shield = min(stats.maxShield + 1, shield + 1)
                val healAmt = stats.maxHp * 0.07f
                playerHp = min(stats.maxHp, playerHp + healAmt)
                hurtTimer = max(hurtTimer, 0.50f)
                rings.add(ShockRing(playerX, playerZ, range, 0xFF38BDF8L, 0.45f, 0.45f))
                spawnParticles(playerX, 0.9f, playerZ, 0xFF38BDF8L, 18)
                shakeMag = max(shakeMag, 0.32f)
                soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
                for (e in enemies.toList()) {
                    if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                        hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ), hero.startingWeapon)
                    }
                }
                for (c in crates.toList()) {
                    if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
                }
                addText(playerX, 2.3f, playerZ, "AEGIS +${healAmt.toInt()} HP!", 0xFF38BDF8L, 18f)
            }

            HeroType.FOX -> {
                val dmg = 17f * dmgMult
                val kb = 7f * kbMult
                val nearest = enemies.filter { !it.dead }
                    .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                    .take(4)
                val baseAng = if (nearest.isNotEmpty()) {
                    atan2(nearest.first().x - playerX, nearest.first().z - playerZ)
                } else playerAttackAngle
                for (i in 0 until 4) {
                    val a = if (i < nearest.size) {
                        atan2(nearest[i].x - playerX, nearest[i].z - playerZ)
                    } else {
                        baseAng + (i * (PI.toFloat() / 2f))
                    }
                    projectiles.add(
                        Projectile(
                            playerX, playerZ, sin(a) * 16.5f, cos(a) * 16.5f,
                            dmg, kb, false, 0xFFFB923CL, 11.0f * aoe, life = 2.8f,
                            isBoomerang = true, pierceLeft = 99, sourceWeapon = hero.startingWeapon,
                        )
                    )
                }
                hurtTimer = max(hurtTimer, 0.28f)
                rings.add(ShockRing(playerX, playerZ, 2.6f, 0xFFFB923CL, 0.25f, 0.25f))
                spawnParticles(playerX, 0.8f, playerZ, 0xFFFB923CL, 12)
                soundEngine.play(SoundEngine.Sfx.DASH, 0.65f)
                addText(playerX, 2.3f, playerZ, "FLURRY x4!", 0xFFFB923CL, 18f)
            }

            HeroType.AMOG -> {
                val range = 4.6f * aoe
                val dmg = 21f * dmgMult
                val kb = 9f * kbMult
                rings.add(ShockRing(playerX, playerZ, range, 0xFFFF4D6DL, 0.42f, 0.42f))
                spawnParticles(playerX, 0.8f, playerZ, 0xFFFF4D6DL, 16)
                soundEngine.play(SoundEngine.Sfx.FIRE, 0.72f)
                shakeMag = max(shakeMag, 0.28f)
                var drained = 0
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    if (hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                        hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ), hero.startingWeapon)
                        bolts.add(LightningBolt(e.x, e.z, playerX, playerZ, 0xFFFF4D6DL, 0.28f, 0.28f))
                        drained++
                    }
                }
                for (c in crates.toList()) {
                    if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
                }
                val healAmt = (drained * 2.5f).coerceAtMost(stats.maxHp * 0.14f)
                if (healAmt > 0f) playerHp = min(stats.maxHp, playerHp + healAmt)
                addText(
                    playerX, 2.3f, playerZ,
                    if (healAmt > 0f) "SIPHON +${healAmt.toInt()} HP!" else "BLOOD NOVA!",
                    0xFFFF4D6DL, 18f,
                )
            }
        }
        if (hasRelic("sun_dial")) {
            val sunRange = 4.8f * aoe
            val sunDmg = (14f + wave * 4f) * dmgMult
            rings.add(ShockRing(playerX, playerZ, sunRange, 0xFFFBBF24L, 0.44f, 0.44f))
            spawnParticles(playerX, 1.0f, playerZ, 0xFFFDE047L, 12)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= sunRange + e.def.radius) {
                    hitEnemy(e, sunDmg, 9f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                }
            }
        }
    }

    fun pauseGame() {
        if (screen == GameScreen.PLAYING) {
            moveInputX = 0f
            moveInputZ = 0f
            soundEngine.isPlayingMusic = false
            screen = GameScreen.PAUSED
            pushHudSnapshot()
        }
    }

    fun resumeGame() {
        if (screen == GameScreen.PAUSED) {
            soundEngine.isPlayingMusic = true
            screen = GameScreen.PLAYING
            pushHudSnapshot()
        }
    }

    fun returnToTitle() {
        moveInputX = 0f
        moveInputZ = 0f
        aimOverrideActive = false
        soundEngine.isPlayingMusic = false
        screen = GameScreen.TITLE
        pushHudSnapshot()
    }

    fun selectDraftCard(card: UpgradeCard) {
        if (screen != GameScreen.LEVEL_UP && screen != GameScreen.SHRINE_BLESSING) return
        val wasShrine = screen == GameScreen.SHRINE_BLESSING
        if (card.applyEngine != null) {
            card.applyEngine.invoke(this)
        } else {
            val prevMax = stats.maxHp
            val (newStats, newShield) = card.apply(stats, shield)
            stats = GameCatalog.clampStats(newStats)
            shield = newShield.coerceAtMost(stats.maxShield)
            val hpGain = (stats.maxHp - prevMax).coerceAtLeast(0f)
            playerHp = if (card.id == "s_aegis") stats.maxHp else min(stats.maxHp, playerHp + hpGain)
        }
        if (wasShrine) pendingShrine = false else pendingLevels = (pendingLevels - 1).coerceAtLeast(0)
        soundEngine.play(if (wasShrine) SoundEngine.Sfx.SHRINE else SoundEngine.Sfx.BUY, 0.65f)
        when {
            pendingLevels > 0 -> openLevelUp()
            pendingShrine -> openShrineBlessing()
            else -> {
                draftChoices = emptyList()
                soundEngine.isPlayingMusic = true
                screen = GameScreen.PLAYING
                pushHudSnapshot()
            }
        }
    }

    internal fun openLevelUp() {
        moveInputX = 0f
        moveInputZ = 0f
        draftTitle = "LEVEL UP!"
        draftSubtitle = "Level $level — choose 1 upgrade"
        draftChoices = GameCatalog.buildLevelUpDraft(
            weapons = weapons,
            ownedPassives = ownedPassives,
            ownedRelicIds = ownedRelics.map { it.id }.toSet(),
            rng = rng,
        )
        screen = GameScreen.LEVEL_UP
        pushHudSnapshot()
    }

    internal fun openShrineBlessing() {
        moveInputX = 0f
        moveInputZ = 0f
        draftTitle = "SHRINE BLESSING!"
        draftSubtitle = "Choose 1 room blessing"
        draftChoices = GameCatalog.shrineBoons.shuffled(rng).take(3)
        screen = GameScreen.SHRINE_BLESSING
        pushHudSnapshot()
    }

    private fun openShop() {
        moveInputX = 0f
        moveInputZ = 0f
        if (wave >= GameCatalog.VICTORY_WAVE && !victoryAchieved && !isEndless) {
            victoryAchieved = true
            tryUnlockTrophy("wave10")
            recordRunStats()
            screen = GameScreen.VICTORY
            soundEngine.isPlayingMusic = false
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.85f)
            pushHudSnapshot()
            return
        }
        soundEngine.isShopMode = true
        soundEngine.isPlayingMusic = true
        if (wave >= GameCatalog.VICTORY_WAVE) tryUnlockTrophy("wave10")
        rerollCost = 5 + wave * 2
        shopOffers = GameCatalog.generateShopOffers(
            weapons = weapons,
            ownedRelicIds = ownedRelics.map { it.id }.toSet(),
            ownedPassives = ownedPassives,
            itemPurchaseCounts = shopItemPurchases,
            weaponPurchaseCounts = weaponPurchases,
            wave = wave,
            nextOfferId = ::allocId,
            rng = rng,
        )
        screen = GameScreen.SHOP
        soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.55f)
        pushHudSnapshot()
    }

    fun buyShopOffer(offerId: Int) {
        if (screen != GameScreen.SHOP) return
        val idx = shopOffers.indexOfFirst { it.id == offerId && !it.purchased }
        if (idx == -1) return
        val offer = shopOffers[idx]
        if (gold < offer.price) return

        val relicIds = ownedRelics.map { it.id }.toSet()
        when (offer) {
            is ShopOffer.WeaponOffer -> {
                val existingIdx = weapons.indexOfFirst { it.type == offer.weaponType }
                if (existingIdx != -1) {
                    val cur = weapons[existingIdx]
                    if (offer.isEvolutionOffer && GameCatalog.canEvolve(cur, ownedPassives, relicIds)) {
                        gold -= offer.price
                        weaponPurchases[offer.weaponType] = (weaponPurchases[offer.weaponType] ?: 0) + 1
                        evolveWeapon(offer.weaponType)
                    } else if (!cur.isEvolved && cur.level < GameCatalog.MAX_BASE_WEAPON_LEVEL) {
                        gold -= offer.price
                        weaponPurchases[offer.weaponType] = (weaponPurchases[offer.weaponType] ?: 0) + 1
                        upgradeOrAddWeapon(offer.weaponType)
                    } else return
                } else if (weapons.size < GameCatalog.MAX_WEAPONS) {
                    gold -= offer.price
                    weaponPurchases[offer.weaponType] = (weaponPurchases[offer.weaponType] ?: 0) + 1
                    upgradeOrAddWeapon(offer.weaponType)
                } else return
            }
            is ShopOffer.ItemOffer -> {
                val prevMax = stats.maxHp
                val (newStats, newShield) = offer.item.apply(stats, shield)
                stats = GameCatalog.clampStats(newStats)
                shield = newShield.coerceAtMost(stats.maxShield)
                playerHp = min(stats.maxHp, playerHp + (stats.maxHp - prevMax).coerceAtLeast(0f))
                gold -= offer.price
                shopItemPurchases[offer.item.id] = (shopItemPurchases[offer.item.id] ?: 0) + 1
            }
            is ShopOffer.RelicOffer -> {
                if (grantRelic(offer.relic)) {
                    gold -= offer.price
                } else return
            }
        }
        soundEngine.play(SoundEngine.Sfx.BUY, 0.6f)
        val updatedRelicIds = ownedRelics.map { it.id }.toSet()
        shopOffers = shopOffers.mapIndexed { i, o ->
            when {
                i == idx && o is ShopOffer.WeaponOffer -> o.copy(purchased = true)
                i == idx && o is ShopOffer.ItemOffer -> o.copy(purchased = true)
                i == idx && o is ShopOffer.RelicOffer -> o.copy(purchased = true)
                o is ShopOffer.WeaponOffer && !o.purchased -> {
                    val newCount = weaponPurchases[o.weaponType] ?: 0
                    val existing = weapons.firstOrNull { it.type == o.weaponType }
                    val canEvo = existing != null && GameCatalog.canEvolve(existing, ownedPassives, updatedRelicIds)
                    val nextLv = when {
                        canEvo -> GameCatalog.EVOLVED_WEAPON_LEVEL
                        existing != null && !existing.isEvolved && existing.level < GameCatalog.MAX_BASE_WEAPON_LEVEL -> existing.level + 1
                        else -> 1
                    }
                    o.copy(
                        canMerge = existing != null,
                        currentLevel = existing?.level ?: 0,
                        nextLevel = nextLv,
                        isEvolutionOffer = canEvo,
                        evoName = if (canEvo) GameCatalog.evolutionFor(o.weaponType)?.evolvedName else null,
                        purchaseCount = newCount,
                        price = GameCatalog.scaledWeaponPrice(o.weaponType, nextLv, newCount),
                    )
                }
                o is ShopOffer.ItemOffer && !o.purchased -> {
                    val newCount = shopItemPurchases[o.item.id] ?: 0
                    o.copy(
                        purchaseCount = newCount,
                        price = GameCatalog.scaledItemPrice(o.item, newCount),
                    )
                }
                else -> o
            }
        }
        pushHudSnapshot()
    }

    fun rerollShop() {
        if (screen != GameScreen.SHOP || gold < rerollCost) return
        gold -= rerollCost
        rerollCost += 3
        shopOffers = GameCatalog.generateShopOffers(
            weapons = weapons,
            ownedRelicIds = ownedRelics.map { it.id }.toSet(),
            ownedPassives = ownedPassives,
            itemPurchaseCounts = shopItemPurchases,
            weaponPurchaseCounts = weaponPurchases,
            wave = wave,
            nextOfferId = ::allocId,
            rng = rng,
        )
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.5f)
        pushHudSnapshot()
    }

    fun sellWeapon(weaponId: Int) {
        if (screen != GameScreen.SHOP || weapons.size <= 1) return
        val w = weapons.firstOrNull { it.id == weaponId } ?: return
        weapons.remove(w)
        gold += w.sellValue
        soundEngine.play(SoundEngine.Sfx.PICKUP, 0.55f)
        pushHudSnapshot()
    }

    fun startNextWaveFromShop() {
        if (screen != GameScreen.SHOP) return
        startWave(wave + 1)
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        worldTime += dt

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) {
                toastMessage = null
                pushHudSnapshot()
            }
        }

        if (screen != GameScreen.PLAYING) return
        runElapsedTime += dt

        // Refill per-second lifesteal healing budget smoothly
        val budgetCap = stats.maxHp * GameCatalog.MAX_LIFESTEAL_HEAL_PER_SEC_RATIO
        lifeStealHealBudget = (lifeStealHealBudget + budgetCap * dt).coerceAtMost(budgetCap)

        shakeMag = (shakeMag - dt * 2.6f).coerceAtLeast(0f)
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            return
        }

        if (frenzyTimer > 0f) frenzyTimer = (frenzyTimer - dt).coerceAtLeast(0f)
        if (giantTimer > 0f) giantTimer = (giantTimer - dt).coerceAtLeast(0f)
        if (globalFreezeTimer > 0f) globalFreezeTimer = (globalFreezeTimer - dt).coerceAtLeast(0f)
        if (magnetDropCd > 0f) magnetDropCd = (magnetDropCd - dt).coerceAtLeast(0f)

        if (wave % 5 == 0 && !bossSpawned && waveTime < GameCatalog.waveDuration(wave) - 4.0f) {
            bossSpawned = true
            spawnBoss()
        }

        // Guaranteed Elite champion ~16s into every wave
        if (!eliteWaveSpawned && waveTime <= 44f) {
            eliteWaveSpawned = true
            val eliteDef = GameCatalog.pickEnemyDef(wave, rng)
            spawnEnemy(eliteDef, forceElite = true)
            if (wavePendingSpawns > 0) wavePendingSpawns--
            showToast("ELITE ${eliteDef.name.uppercase()} APPROACHING!")
        }

        // Mid-wave surprise event at 30s mark
        if (!midEventTriggered && waveTime <= 30f) {
            midEventTriggered = true
            triggerMidWaveEvent()
        }

        updatePlayer(dt)
        updateWeapons(dt)
        updateRelics(dt)
        updateEnemies(dt)
        updateDangerZones(dt)
        updateProjectiles(dt)
        updateGemsAndPickups(dt)
        updateShrine(dt)
        updateEffects(dt)

        // Progressive wave-quota monster spawning
        val aliveCount = enemies.count { !it.dead }
        if (wavePendingSpawns > 0) {
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                val waveProg = currentWaveProgress()
                val quotaScale = (GameCatalog.waveSpawnCount(wave) / 42f).coerceAtLeast(1f)
                val intensity = (1f + (wave - 1) * 0.13f + waveProg * 0.30f) * difficulty.spawnMult
                val baseRate = (0.82f / (intensity * 0.65f + quotaScale * 0.35f)).coerceAtLeast(0.20f)
                spawnTimer = baseRate * (0.82f + rng.nextFloat() * 0.34f)

                val maxEnemies = maxActiveEnemies()
                val roomLeft = (maxEnemies - aliveCount).coerceAtLeast(0)
                val packCount = (2 + (wave / 3) + if (wavePendingSpawns > 38) 1 else 0)
                    .coerceAtMost(7)
                    .coerceAtMost(wavePendingSpawns)
                    .coerceAtMost(roomLeft)
                repeat(packCount) {
                    spawnEnemy(GameCatalog.pickEnemyDef(wave, rng))
                    wavePendingSpawns--
                }
            }
        }

        val remainingAlive = enemies.count { !it.dead }
        val waitingForBoss = wave % 5 == 0 && !bossSpawned
        if (wavePendingSpawns <= 0 && remainingAlive == 0 && !waitingForBoss) {
            openShop()
            return
        }
        if (waveTime > 0f) waveTime -= dt
        if (waveTime <= 0f) {
            startWave(wave + 1, carryOver = true)
            return
        }

        if (pendingLevels > 0) {
            openLevelUp()
            return
        }
        if (pendingShrine) {
            openShrineBlessing()
            return
        }

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }

        camX += (playerX - camX) * (dt * 6.5f).coerceAtMost(1f)
        camZ += (playerZ - camZ) * (dt * 6.5f).coerceAtMost(1f)

        hudSyncTimer += dt
        if (hudSyncTimer >= 0.05f) {
            hudSyncTimer = 0f
            pushHudSnapshot()
        }
    }

    private fun updatePlayer(dt: Float) {
        if (playerAttackTimer > 0f) playerAttackTimer = (playerAttackTimer - dt * 3.8f).coerceAtLeast(0f)
        if (playerSlamAnim > 0f) playerSlamAnim = (playerSlamAnim - dt * 2.6f).coerceAtLeast(0f)

        if (dashTimer > 0f) {
            dashTimer -= dt
            playerVx = dashDirX * 23f
            playerVz = dashDirZ * 23f
            playerMoveBlend = 1f
            walkPhase += dt * 18f
        } else {
            if (speedBoostTimer > 0f) speedBoostTimer -= dt
            val boostMult = if (speedBoostTimer > 0f) 1.35f else 1f
            val mag = hypot(moveInputX, moveInputZ)
            if (mag > 0.08f) {
                val ux = moveInputX / mag
                val uz = moveInputZ / mag
                val clampedMag = mag.coerceAtMost(1f)
                val sp = effectiveMoveSpeed() * boostMult * clampedMag
                playerVx = ux * sp
                playerVz = uz * sp
                playerFacing = atan2(ux, uz)
                walkPhase += dt * 13.5f * clampedMag * boostMult
                playerMoveBlend = (playerMoveBlend + dt * 9f).coerceAtMost(clampedMag)
                stepDustTimer -= dt
                if (stepDustTimer <= 0f && jumpTimer <= 0f) {
                    stepDustTimer = if (boostMult > 1f) 0.13f else 0.19f
                    particles.add(
                        Particle(
                            playerX - ux * 0.35f + (rng.nextFloat() - 0.5f) * 0.35f,
                            0.12f,
                            playerZ - uz * 0.35f + (rng.nextFloat() - 0.5f) * 0.35f,
                            -ux * 1.4f,
                            1.2f + rng.nextFloat() * 1.2f,
                            -uz * 1.4f,
                            0xFFCBD5E1L,
                            0.24f,
                            0.24f,
                        )
                    )
                }
            } else {
                playerVx *= 0.78f
                playerVz *= 0.78f
                playerMoveBlend = (playerMoveBlend - dt * 8f).coerceAtLeast(0f)
            }
        }

        val resolved = PlaygroundWorld.resolveWalls(playerX + playerVx * dt, playerZ + playerVz * dt, playerR, wave)
        playerX = resolved.first
        playerZ = resolved.second

        if (jumpTimer > 0f) {
            jumpTimer -= dt
            val t = 1f - (jumpTimer.coerceAtLeast(0f) / jumpDur)
            jumpY = sin(t * PI.toFloat()) * 2.6f
        } else {
            jumpY = 0f
            jumpPadCd -= dt
            for (jp in PlaygroundWorld.jumpPads) {
                if (hypot(playerX - jp.x, playerZ - jp.z) < 1.55f && jumpPadCd <= 0f) {
                    jumpTimer = jumpDur
                    jumpPadCd = 0.65f
                    hurtTimer = max(hurtTimer, 0.45f)
                    soundEngine.play(SoundEngine.Sfx.BOING, 0.65f)
                    rings.add(ShockRing(jp.x, jp.z, 2.8f, 0xFF22D3EEL, 0.35f, 0.35f))
                }
            }
        }

        // Healing Campfires (tuned so standing by a fire assists without negating waves)
        for (cf in PlaygroundWorld.campfires) {
            if (wave < cf.unlockWave) continue
            if (hypot(playerX - cf.x, playerZ - cf.z) < cf.r) {
                playerHp = min(stats.maxHp, playerHp + 3.5f * dt)
                fireHealTick += dt
                if (fireHealTick > 0.55f) {
                    fireHealTick = 0f
                    spawnParticles(playerX, 1.0f, playerZ, 0xFF4ADE80L, 3)
                }
            }
        }

        if (tpCd > 0f) tpCd -= dt
        for (tp in PlaygroundWorld.teleporters) {
            if (hypot(playerX - tp.fromX, playerZ - tp.fromZ) < 1.65f && tpCd <= 0f) {
                spawnParticles(playerX, 1.1f, playerZ, tp.colorHex, 12)
                playerX = tp.toX
                playerZ = tp.toZ
                camX = playerX
                camZ = playerZ
                spawnParticles(playerX, 1.1f, playerZ, tp.colorHex, 12)
                tpCd = 0.95f
                soundEngine.play(SoundEngine.Sfx.ZAP, 0.65f)
                showToast("WARPED!")
            }
        }

        if (slamCd > 0f) slamCd -= dt
        if (dashCd > 0f) dashCd -= dt
        if (hurtTimer > 0f) hurtTimer -= dt
        val biomeRegen = when (currentBiomeName()) {
            "Mossy Ruins" -> 1.0f
            "Emerald Sanctum" -> 1.4f
            else -> 0f
        }
        if (stats.hpRegen + biomeRegen > 0f) {
            playerHp = min(stats.maxHp, playerHp + (stats.hpRegen + biomeRegen) * dt)
        }

        if (stats.maxShield > 0 && shield < stats.maxShield) {
            shieldTimer += dt
            val rechargeDelay = if (hasRelic("aegis_core")) 11f else 15f
            if (shieldTimer >= rechargeDelay) {
                shieldTimer = 0f
                shield++
                addText(playerX, 2.2f, playerZ, "SHIELD UP!", 0xFF38BDF8L, 16f)
            }
        }
    }

    private fun updateShrine(dt: Float) {
        val sh = shrine ?: return
        if (sh.done) return
        if (hypot(sh.x - playerX, sh.z - playerZ) < sh.r) {
            sh.progress += dt * 0.36f
            if (sh.progress >= 1f) {
                sh.progress = 1f
                sh.done = true
                pendingShrine = true
                soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
                rings.add(ShockRing(sh.x, sh.z, 4.8f, 0xFF38BDF8L, 0.5f, 0.5f))
                tryUnlockTrophy("shrine")
            }
        } else {
            sh.progress = (sh.progress - dt * 0.16f).coerceAtLeast(0f)
        }
    }

    internal fun notifyCrateBroken() {
        val nextTotal = records.cratesBroken + 1
        records = records.copy(cratesBroken = nextTotal)
        onCrateBroken(nextTotal)
        if (nextTotal >= 10) tryUnlockTrophy("crates")
    }

    private fun recordRunStats() {
        val totalSilver = ((wave * 4 + kills / 3 + level * 2) * difficulty.silverMult).toInt()
        val deltaSilver = (totalSilver - silverAwardedSoFar).coerceAtLeast(0)
        silverAwardedSoFar += deltaSilver
        silverEarnedLastRun = totalSilver
        if (wave > records.bestWave || kills > records.bestKills) newRecord = true
        records = records.copy(
            bestWave = max(records.bestWave, wave),
            bestKills = max(records.bestKills, kills),
            silver = records.silver + deltaSilver,
        )
        onRunEnded(wave, kills, maxCombo, deltaSilver)
    }

    fun endRun() {
        if (runRecorded) return
        runRecorded = true
        soundEngine.isPlayingMusic = false
        recordRunStats()
        screen = GameScreen.GAME_OVER
        moveInputX = 0f
        moveInputZ = 0f
        aimOverrideActive = false
        soundEngine.play(SoundEngine.Sfx.GAME_OVER, 0.75f)
        pushHudSnapshot()
    }

    fun buildWeaponDamageBreakdown(): List<WeaponDamageEntry> {
        val elapsed = runElapsedTime.coerceAtLeast(1f)
        val keys = (weapons.map { it.type } + weaponDamageDealt.keys).distinct()
        val total = weaponDamageDealt.values.sum().coerceAtLeast(0f)
        return keys.map { wt ->
            val inst = weapons.firstOrNull { it.type == wt }
            val dmg = weaponDamageDealt[wt] ?: 0f
            WeaponDamageEntry(
                weaponType = wt,
                displayName = inst?.displayName ?: wt.displayName,
                isEvolved = inst?.isEvolved == true,
                damageDealt = dmg,
                dps = dmg / elapsed,
                shareRatio = if (total > 0f) (dmg / total).coerceIn(0f, 1f) else 0f,
                accentHex = if (inst?.isEvolved == true) 0xFFFF4D6DL else wt.accentHex,
            )
        }.sortedByDescending { it.damageDealt }
    }

    fun pushHudSnapshot() {
        val boss = enemies.firstOrNull { it.isBoss && !it.dead }
        val maxSlamCd = effectiveSlamCd().coerceAtLeast(0.1f)
        val maxDashCd = effectiveDashCd().coerceAtLeast(0.1f)
        _hudState.value = HudSnapshot(
            screen = screen,
            hero = hero,
            difficulty = difficulty,
            wave = wave,
            waveTimeRemaining = waveTime.coerceAtLeast(0f),
            threatMult = currentThreatMultiplier(),
            biomeName = currentBiomeName(),
            biomePerk = run {
                val base = PlaygroundWorld.currentBiomePerk(playerX, playerZ)
                val nextW = PlaygroundWorld.nextGateWave(wave)
                if (nextW != null) "$base • Gate W$nextW" else "$base • Max Map"
            },
            frenzyTimer = frenzyTimer,
            giantTimer = giantTimer,
            freezeTimer = globalFreezeTimer,
            hp = playerHp.coerceAtLeast(0f),
            maxHp = stats.maxHp,
            shield = shield,
            maxShield = stats.maxShield,
            xp = xp,
            xpToNext = xpToNext,
            level = level,
            gold = gold,
            kills = kills,
            enemiesLeft = wavePendingSpawns + enemies.count { !it.dead },
            combo = combo,
            maxCombo = maxCombo,
            comboTimerRatio = (comboTimer / 2.8f).coerceIn(0f, 1f),
            slamCooldownRatio = (slamCd / maxSlamCd).coerceIn(0f, 1f),
            dashCooldownRatio = (dashCd / maxDashCd).coerceIn(0f, 1f),
            bossName = boss?.def?.name,
            bossHpRatio = if (boss != null) (boss.hp / boss.maxHp).coerceIn(0f, 1f) else 0f,
            weapons = weapons.toList(),
            relics = ownedRelics.toList(),
            stats = stats,
            draftTitle = draftTitle,
            draftSubtitle = draftSubtitle,
            draftChoices = draftChoices,
            shopOffers = shopOffers,
            rerollCost = rerollCost,
            soundEnabled = soundEngine.enabled,
            musicEnabled = soundEngine.musicEnabled,
            toastMessage = toastMessage,
            silverEarnedLastRun = silverEarnedLastRun,
            newRecord = newRecord,
            isEndless = isEndless,
            victoryAchieved = victoryAchieved,
            runElapsedTime = runElapsedTime,
            rerollsLeft = rerollsLeft,
            maxWeapons = GameCatalog.MAX_WEAPONS,
            maxPassives = GameCatalog.MAX_PASSIVES,
            passiveLevels = ownedPassives.toMap(),
            evolutionHints = buildEvolutionHints(),
            weaponDamageDealt = weaponDamageDealt.toMap(),
            weaponDamageBreakdown = buildWeaponDamageBreakdown(),
            aimOverrideActive = aimOverrideActive,
            aimDirX = aimDirX,
            aimDirZ = aimDirZ,
        )
    }
}
