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
 * Core 100x100 world-unit simulation for Nexi's Playground:
 * 8 biomes, room walls, jump pads, campfires, teleporters, shrines,
 * dual Dash/Slam abilities, shield charges, 31 monsters, bosses, trophies & silver meta.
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

    // Player physics state (world units -50..50)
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

    // Dual abilities: Hero Signature Ability & DASH
    var slamCd = 0f
    var dashCd = 0f
    val dashBaseCd = 2.2f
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

    // Input vector from virtual joystick (-1..1)
    var moveInputX = 0f
    var moveInputZ = 0f

    // Wave & progression
    var wave = 1
    var waveTime = 60f
    var runElapsedTime = 0f
    var spawnTimer = 0.25f
    var bossSpawned = false
    var eliteWaveSpawned = false
    var midEventTriggered = false
    var fireHealTick = 0f

    // Temporary world power-up timers
    var frenzyTimer = 0f
    var giantTimer = 0f
    var globalFreezeTimer = 0f

    // Relic passive/active runtime state
    val ownedRelics = ArrayList<RelicDef>()
    var phoenixUsed = false
    var stormRelicTimer = 2.0f
    var meteorRelicTimer = 3.0f
    var chaliceKillCounter = 0

    fun hasRelic(id: String): Boolean = ownedRelics.any { it.id == id }

    fun grantRelic(relic: RelicDef): Boolean {
        if (hasRelic(relic.id)) return false
        ownedRelics.add(relic)
        when (relic.id) {
            "clover" -> stats = stats.copy(luck = stats.luck + 0.30f)
            "chalice" -> stats = stats.copy(lifeSteal = (stats.lifeSteal + 0.05f).coerceAtMost(0.40f))
            "overclock" -> stats = stats.copy(slamCdMult = stats.slamCdMult * 0.80f, dashCdMult = stats.dashCdMult * 0.80f)
            else -> Unit
        }
        if (ownedRelics.size >= 4) tryUnlockTrophy("relics")
        soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
        rings.add(ShockRing(playerX, playerZ, 4.4f, relic.colorHex, 0.38f, 0.38f))
        spawnParticles(playerX, 1.2f, playerZ, relic.colorHex, 14)
        showToast("RELIC: ${relic.name}!")
        pushHudSnapshot()
        return true
    }

    fun currentWaveProgress(): Float {
        val dur = GameCatalog.waveDuration(wave).coerceAtLeast(1f)
        return (1f - (waveTime / dur)).coerceIn(0f, 1f)
    }

    fun currentThreatMultiplier(): Float {
        val waveIdx = (wave - 1).coerceAtLeast(0)
        return 1f + waveIdx * 0.25f + (runElapsedTime / 90f) * 0.25f + currentWaveProgress() * 0.20f
    }

    fun maxActiveEnemies(): Int = (32 + wave * 7).coerceAtMost(115)

    fun currentBiomeName(): String = PlaygroundWorld.currentBiomeName(playerX, playerZ)

    fun effectiveDmgMult(): Float {
        var m = stats.dmgMult
        if (currentBiomeName() == "Lava Foundry") m += 0.22f
        if (hasRelic("titan_knuckle")) m += 0.18f
        if (giantTimer > 0f) m += 0.45f
        return m
    }

    fun effectiveAtkSpd(): Float {
        var a = stats.atkSpd
        if (currentBiomeName() == "Neon Arcade") a += 0.22f
        if (hasRelic("overclock")) a += 0.14f
        if (frenzyTimer > 0f) a *= 1.85f
        return a
    }

    fun effectiveMoveSpeed(): Float {
        var s = stats.speed
        if (currentBiomeName() == "Campfire Vault") s *= 1.16f
        if (frenzyTimer > 0f) s *= 1.24f
        return s
    }

    fun effectiveCritChance(): Float {
        var c = stats.critChance
        if (currentBiomeName() == "Crystal Cavern") c += 0.20f
        if (hasRelic("clover")) c += 0.12f
        return c.coerceAtMost(0.95f)
    }

    fun effectiveAoe(): Float {
        var a = stats.aoe
        if (hasRelic("titan_knuckle")) a *= 1.20f
        if (giantTimer > 0f) a *= 1.45f
        return a
    }

    fun effectiveKnockback(): Float {
        var k = stats.knockbackMult
        if (currentBiomeName() == "North Citadel") k += 0.20f
        if (hasRelic("titan_knuckle")) k *= 1.35f
        if (giantTimer > 0f) k *= 1.60f
        return k
    }

    fun effectiveArmor(): Float {
        var a = stats.armor
        if (currentBiomeName() == "North Citadel") a += 0.20f
        if (hasRelic("thorns")) a += 0.08f
        return a.coerceAtMost(0.80f)
    }

    fun effectiveMagnet(): Float {
        var m = stats.magnet
        if (currentBiomeName() == "Campfire Vault") m *= 1.15f
        if (hasRelic("idol")) m *= 2.0f
        return m
    }

    fun effectiveXpMult(): Float =
        stats.xpMult +
            (if (currentBiomeName() == "Desert Oasis") 0.35f else 0f) +
            (if (hasRelic("golden_crown")) 0.45f else 0f)

    fun effectiveGoldMult(): Float =
        stats.goldMult +
            (if (currentBiomeName() == "Desert Oasis") 0.35f else 0f) +
            (if (hasRelic("idol")) 0.25f else 0f) +
            (if (hasRelic("golden_crown")) 0.45f else 0f)

    fun effectiveCdMult(): Float =
        if (currentBiomeName() == "Neon Arcade") 0.85f else 1f

    var xp = 0f
    var xpToNext = 32f
    var level = 1
    var pendingLevels = 0
    var pendingShrine = false
    var gold = 0
    var kills = 0
    var combo = 0
    var maxCombo = 0
    var comboTimer = 0f
    var rerollCost = 5
    var silverEarnedLastRun = 0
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
        stats = base.copy(
            maxHp = base.maxHp * (1f + records.metaHp * 0.08f),
            speed = base.speed * (1f + records.metaSpd * 0.05f),
            dmgMult = base.dmgMult + records.metaDmg * 0.06f,
            goldMult = base.goldMult + records.metaGold * 0.10f,
        )
        playerHp = stats.maxHp
        shield = stats.maxShield
        shieldTimer = 0f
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
        shakeMag = 0f
        hitstopTimer = 0f
        wave = 1
        runElapsedTime = 0f
        xp = 0f
        xpToNext = 32f
        level = 1
        pendingLevels = 0
        pendingShrine = false
        gold = 0
        kills = 0
        combo = 0
        maxCombo = 0
        comboTimer = 0f
        rerollCost = 5
        silverEarnedLastRun = 0
        newRecord = false
        runRecorded = false
        moveInputX = 0f
        moveInputZ = 0f
        draftChoices = emptyList()
        shopOffers = emptyList()
        shopItemPurchases.clear()
        weaponPurchases.clear()

        weapons.clear()
        weapons.add(WeaponInstance(allocId(), hero.startingWeapon, Rarity.COMMON))
        ownedRelics.clear()
        phoenixUsed = false
        stormRelicTimer = 2.5f
        meteorRelicTimer = 3.5f
        chaliceKillCounter = 0
        startWave(1)
    }

    private fun startWave(waveNum: Int) {
        wave = waveNum
        waveTime = GameCatalog.waveDuration(waveNum)
        spawnTimer = 0.25f
        bossSpawned = false
        eliteWaveSpawned = false
        midEventTriggered = false
        soundEngine.isBossWave = waveNum % 5 == 0
        soundEngine.isPlayingMusic = true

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

        // Immediate opening swarm so combat begins right away in the larger arena
        val initialPack = (4 + waveNum).coerceAtMost(14)
        repeat(initialPack) {
            spawnEnemy(GameCatalog.pickEnemyDef(waveNum, rng))
        }

        screen = GameScreen.PLAYING
        soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.45f)
        if (wave % 5 == 0) showToast("BOSS WAVE $wave!")
        pushHudSnapshot()
    }

    private fun spawnShrine() {
        val rc = PlaygroundWorld.roomCenters.random(rng)
        shrine = Shrine(rc.x + rng.nextFloat() * 10f - 5f, rc.z + rng.nextFloat() * 10f - 5f)
    }

    private fun spawnWaveCrates() {
        crates.clear()
        for (i in 0 until 24) {
            val isChest = i == 0 || i == 8
            val rc = PlaygroundWorld.roomCenters[i % PlaygroundWorld.roomCenters.size]
            val cx = rc.x + rng.nextFloat() * 24f - 12f
            val cz = rc.z + rng.nextFloat() * 24f - 12f
            if (!PlaygroundWorld.hitsWall(cx, cz, 1.0f)) {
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
        dashCd = dashBaseCd * stats.dashCdMult * effectiveCdMult()
        hurtTimer = max(hurtTimer, 0.24f)
        soundEngine.play(SoundEngine.Sfx.DASH, 0.6f)
        spawnParticles(playerX, 0.8f, playerZ, 0xFF38BDF8L, 8)
        if (hasRelic("hourglass")) {
            val r = 6.2f * effectiveAoe()
            rings.add(ShockRing(playerX, playerZ, r, 0xFFA78BFAL, 0.34f, 0.34f))
            enemies.forEach { e ->
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= r + e.def.radius) {
                    e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 1.0f else 2.1f)
                }
            }
        }
    }

    fun triggerSlam() {
        if (screen != GameScreen.PLAYING || slamCd > 0f) return
        slamCd = hero.abilityCd * stats.slamCdMult * effectiveCdMult()
        playerAttackTimer = 1f
        playerSlamAnim = 1f
        playerAttackAngle = playerFacing
        val aoe = effectiveAoe()
        val dmgMult = effectiveDmgMult()
        val kbMult = effectiveKnockback()
        when (hero) {
            HeroType.SPUD -> {
                // BONK SLAM: heavy shockwave + 5 chain lightning bolts
                val range = 4.8f * aoe
                val dmg = 44f * dmgMult
                val kb = 20f * kbMult
                rings.add(ShockRing(playerX, playerZ, range, hero.abilityColorHex, 0.38f, 0.38f))
                spawnParticles(playerX, 0.7f, playerZ, hero.abilityColorHex, 16)
                shakeMag = max(shakeMag, 0.45f)
                hitstopTimer = max(hitstopTimer, 0.025f)
                soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.78f)
                var linked = 0
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    if (hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                        hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                        if (linked < 5) {
                            bolts.add(LightningBolt(playerX, playerZ, e.x, e.z, 0xFF38BDF8L))
                            linked++
                        }
                    }
                }
                for (c in crates.toList()) {
                    if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
                }
                addText(playerX, 2.3f, playerZ, if (linked >= 2) "BONK x$linked!" else "BONK SLAM!", 0xFFFFE066L, 20f)
            }

            HeroType.CALCIUM -> {
                // BONE NOVA: 12-bone piercing ring + 1.8s speed surge
                val dmg = 26f * dmgMult
                val kb = 7f * kbMult
                val count = 12
                for (i in 0 until count) {
                    val a = (i.toFloat() / count) * (2f * PI.toFloat()) + playerFacing
                    projectiles.add(
                        Projectile(
                            playerX, playerZ, sin(a) * 18.5f, cos(a) * 18.5f,
                            dmg, kb, false, 0xFFE2E8F0L, 12.5f * aoe, life = 1.1f
                        )
                    )
                }
                speedBoostTimer = 1.8f
                rings.add(ShockRing(playerX, playerZ, 3.2f, 0xFFE2E8F0L, 0.28f, 0.28f))
                spawnParticles(playerX, 0.9f, playerZ, 0xFFE2E8F0L, 12)
                soundEngine.play(SoundEngine.Sfx.SHOTGUN, 0.65f)
                shakeMag = max(shakeMag, 0.22f)
                addText(playerX, 2.3f, playerZ, "BONE NOVA!", 0xFFE2E8F0L, 19f)
            }

            HeroType.MEGACHAD -> {
                // AEGIS ROAR: +1 Shield (over-shield allowed), 14% heal, huge knockback & brief invuln
                val range = 5.6f * aoe
                val dmg = 28f * dmgMult
                val kb = 28f * kbMult
                shield = min(stats.maxShield + 1, shield + 1)
                val healAmt = stats.maxHp * 0.14f
                playerHp = min(stats.maxHp, playerHp + healAmt)
                hurtTimer = max(hurtTimer, 0.9f)
                rings.add(ShockRing(playerX, playerZ, range, 0xFF38BDF8L, 0.45f, 0.45f))
                spawnParticles(playerX, 0.9f, playerZ, 0xFF38BDF8L, 18)
                shakeMag = max(shakeMag, 0.35f)
                soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
                for (e in enemies.toList()) {
                    if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                        hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    }
                }
                for (c in crates.toList()) {
                    if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
                }
                addText(playerX, 2.3f, playerZ, "AEGIS +${healAmt.toInt()} HP!", 0xFF38BDF8L, 19f)
            }

            HeroType.FOX -> {
                // FLURRY: 4 giant returning boomerangs fanned toward nearest enemies + short lunge
                val dmg = 34f * dmgMult
                val kb = 9f * kbMult
                val nearest = enemies.filter { !it.dead }
                    .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                    .take(4)
                val baseAng = if (nearest.isNotEmpty()) {
                    atan2(nearest.first().x - playerX, nearest.first().z - playerZ)
                } else playerFacing
                for (i in 0 until 4) {
                    val a = if (i < nearest.size) {
                        atan2(nearest[i].x - playerX, nearest[i].z - playerZ)
                    } else {
                        baseAng + (i * (PI.toFloat() / 2f))
                    }
                    projectiles.add(
                        Projectile(
                            playerX, playerZ, sin(a) * 16.5f, cos(a) * 16.5f,
                            dmg, kb, false, 0xFFFB923CL, 12f * aoe, life = 3.2f, isBoomerang = true
                        )
                    )
                }
                hurtTimer = max(hurtTimer, 0.4f)
                rings.add(ShockRing(playerX, playerZ, 2.6f, 0xFFFB923CL, 0.25f, 0.25f))
                spawnParticles(playerX, 0.8f, playerZ, 0xFFFB923CL, 12)
                soundEngine.play(SoundEngine.Sfx.DASH, 0.65f)
                addText(playerX, 2.3f, playerZ, "FLURRY x4!", 0xFFFB923CL, 19f)
            }

            HeroType.AMOG -> {
                // BLOOD DRAIN: crimson siphon tendrils hitting all nearby foes & healing per hit
                val range = 5.4f * aoe
                val dmg = 40f * dmgMult
                val kb = 11f * kbMult
                rings.add(ShockRing(playerX, playerZ, range, 0xFFFF4D6DL, 0.42f, 0.42f))
                spawnParticles(playerX, 0.8f, playerZ, 0xFFFF4D6DL, 16)
                soundEngine.play(SoundEngine.Sfx.FIRE, 0.72f)
                shakeMag = max(shakeMag, 0.3f)
                var drained = 0
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    if (hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                        hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                        bolts.add(LightningBolt(e.x, e.z, playerX, playerZ, 0xFFFF4D6DL, 0.28f, 0.28f))
                        drained++
                    }
                }
                for (c in crates.toList()) {
                    if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
                }
                val healAmt = (drained * 6f).coerceAtMost(stats.maxHp * 0.35f)
                if (healAmt > 0f) playerHp = min(stats.maxHp, playerHp + healAmt)
                addText(
                    playerX, 2.3f, playerZ,
                    if (healAmt > 0f) "SIPHON +${healAmt.toInt()} HP!" else "BLOOD NOVA!",
                    0xFFFF4D6DL, 19f,
                )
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
        soundEngine.isPlayingMusic = false
        screen = GameScreen.TITLE
        pushHudSnapshot()
    }

    fun selectDraftCard(card: UpgradeCard) {
        if (screen != GameScreen.LEVEL_UP && screen != GameScreen.SHRINE_BLESSING) return
        val wasShrine = screen == GameScreen.SHRINE_BLESSING
        val prevMax = stats.maxHp
        val (newStats, newShield) = card.apply(stats, shield)
        stats = newStats
        shield = newShield.coerceAtMost(stats.maxShield)
        val hpGain = (stats.maxHp - prevMax).coerceAtLeast(0f)
        playerHp = if (card.id == "s_aegis") stats.maxHp else min(stats.maxHp, playerHp + hpGain)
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
        draftSubtitle = "Level $level — choose 1 tome upgrade"
        draftChoices = GameCatalog.levelUpgrades.shuffled(rng).take(3)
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
        soundEngine.isPlayingMusic = false
        if (wave >= 10) tryUnlockTrophy("wave10")
        rerollCost = 5 + wave * 2
        shopOffers = GameCatalog.generateShopOffers(
            weapons = weapons,
            ownedRelicIds = ownedRelics.map { it.id }.toSet(),
            itemPurchaseCounts = shopItemPurchases,
            weaponPurchaseCounts = weaponPurchases,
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

        when (offer) {
            is ShopOffer.WeaponOffer -> {
                val mergeIdx = weapons.indexOfFirst {
                    it.type == offer.weaponType && it.rarity == offer.rarity && it.rarity.next() != null
                }
                if (mergeIdx != -1) {
                    val evolvedRarity = weapons[mergeIdx].rarity.next()!!
                    weapons[mergeIdx] = WeaponInstance(allocId(), offer.weaponType, evolvedRarity)
                    gold -= offer.price
                    weaponPurchases[offer.weaponType] = (weaponPurchases[offer.weaponType] ?: 0) + 1
                    if (evolvedRarity == Rarity.AWAKENED) {
                        tryUnlockTrophy("evolve")
                        showToast("EVOLVED: ${offer.weaponType.displayName}!")
                    }
                } else if (weapons.size < GameCatalog.MAX_WEAPONS) {
                    weapons.add(WeaponInstance(allocId(), offer.weaponType, offer.rarity))
                    gold -= offer.price
                    weaponPurchases[offer.weaponType] = (weaponPurchases[offer.weaponType] ?: 0) + 1
                } else return
            }
            is ShopOffer.ItemOffer -> {
                val prevMax = stats.maxHp
                val (newStats, newShield) = offer.item.apply(stats, shield)
                stats = newStats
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
        shopOffers = shopOffers.mapIndexed { i, o ->
            when {
                i == idx && o is ShopOffer.WeaponOffer -> o.copy(purchased = true)
                i == idx && o is ShopOffer.ItemOffer -> o.copy(purchased = true)
                i == idx && o is ShopOffer.RelicOffer -> o.copy(purchased = true)
                o is ShopOffer.WeaponOffer && !o.purchased -> {
                    val newCount = weaponPurchases[o.weaponType] ?: 0
                    val canMergeNow = weapons.any { it.type == o.weaponType && it.rarity == o.rarity && it.rarity.next() != null }
                    o.copy(
                        canMerge = canMergeNow,
                        purchaseCount = newCount,
                        price = GameCatalog.scaledWeaponPrice(o.weaponType, o.rarity, newCount),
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
            itemPurchaseCounts = shopItemPurchases,
            weaponPurchaseCounts = weaponPurchases,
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

        shakeMag = (shakeMag - dt * 2.6f).coerceAtLeast(0f)
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            return
        }

        if (frenzyTimer > 0f) frenzyTimer = (frenzyTimer - dt).coerceAtLeast(0f)
        if (giantTimer > 0f) giantTimer = (giantTimer - dt).coerceAtLeast(0f)
        if (globalFreezeTimer > 0f) globalFreezeTimer = (globalFreezeTimer - dt).coerceAtLeast(0f)

        if (wave % 5 == 0 && !bossSpawned && waveTime < GameCatalog.waveDuration(wave) - 4.0f) {
            bossSpawned = true
            spawnBoss()
        }

        // Guaranteed Elite champion appearance ~16s into every wave (including Wave 1)
        if (!eliteWaveSpawned && waveTime <= 44f) {
            eliteWaveSpawned = true
            val eliteDef = GameCatalog.pickEnemyDef(wave, rng)
            spawnEnemy(eliteDef, forceElite = true)
            showToast("ELITE ${eliteDef.name.uppercase()} APPROACHING!")
        }

        // Mid-wave surprise event at 30s mark of each 1-minute wave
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

        // Progressive high-intensity monster spawning
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            val waveProg = currentWaveProgress()
            val intensity = (1f + (wave - 1) * 0.18f + waveProg * 0.45f) * difficulty.spawnMult
            val baseRate = (0.85f / intensity).coerceAtLeast(0.20f)
            spawnTimer = baseRate * (0.75f + rng.nextFloat() * 0.45f)

            val maxEnemies = maxActiveEnemies()
            val packCount = (1 + (wave / 3) + if (waveProg > 0.65f) 1 else 0).coerceAtMost(5)
            repeat(packCount) {
                if (enemies.size < maxEnemies) {
                    spawnEnemy(GameCatalog.pickEnemyDef(wave, rng))
                }
            }
        }

        // Wave timer
        if (waveTime > 0f) waveTime -= dt
        if (waveTime <= 0f && enemies.none { it.isBoss && !it.dead }) {
            openShop()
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

        // Combo decay
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }

        // Smooth camera follow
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
            playerVx = dashDirX * 24f
            playerVz = dashDirZ * 24f
            playerMoveBlend = 1f
            walkPhase += dt * 18f
        } else {
            if (speedBoostTimer > 0f) speedBoostTimer -= dt
            val boostMult = if (speedBoostTimer > 0f) 1.42f else 1f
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

        val resolved = PlaygroundWorld.resolveWalls(playerX + playerVx * dt, playerZ + playerVz * dt, playerR)
        playerX = resolved.first
        playerZ = resolved.second

        // Jump Pads!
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

        // Healing Campfires!
        for (cf in PlaygroundWorld.campfires) {
            if (hypot(playerX - cf.x, playerZ - cf.z) < cf.r) {
                playerHp = min(stats.maxHp, playerHp + 9f * dt)
                fireHealTick += dt
                if (fireHealTick > 0.45f) {
                    fireHealTick = 0f
                    spawnParticles(playerX, 1.0f, playerZ, 0xFF4ADE80L, 3)
                }
            }
        }

        // Linked Teleporters!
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
        val biomeRegen = if (currentBiomeName() == "Mossy Ruins") 2.2f else 0f
        if (stats.hpRegen + biomeRegen > 0f) {
            playerHp = min(stats.maxHp, playerHp + (stats.hpRegen + biomeRegen) * dt)
        }

        // Bubble shield recharge every 9s
        if (stats.maxShield > 0 && shield < stats.maxShield) {
            shieldTimer += dt
            if (shieldTimer >= 9f) {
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

    fun endRun() {
        if (runRecorded) return
        runRecorded = true
        soundEngine.isPlayingMusic = false
        silverEarnedLastRun = ((wave * 4 + kills / 3 + level * 2) * difficulty.silverMult).toInt()
        if (wave > records.bestWave || kills > records.bestKills) newRecord = true
        records = records.copy(
            bestWave = max(records.bestWave, wave),
            bestKills = max(records.bestKills, kills),
            silver = records.silver + silverEarnedLastRun,
        )
        onRunEnded(wave, kills, maxCombo, silverEarnedLastRun)
        screen = GameScreen.GAME_OVER
        moveInputX = 0f
        moveInputZ = 0f
        soundEngine.play(SoundEngine.Sfx.GAME_OVER, 0.75f)
        pushHudSnapshot()
    }

    fun pushHudSnapshot() {
        val boss = enemies.firstOrNull { it.isBoss && !it.dead }
        _hudState.value = HudSnapshot(
            screen = screen,
            hero = hero,
            difficulty = difficulty,
            wave = wave,
            waveTimeRemaining = waveTime.coerceAtLeast(0f),
            threatMult = currentThreatMultiplier(),
            biomeName = currentBiomeName(),
            biomePerk = PlaygroundWorld.currentBiomePerk(playerX, playerZ),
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
            combo = combo,
            maxCombo = maxCombo,
            comboTimerRatio = (comboTimer / 2.8f).coerceIn(0f, 1f),
            slamCooldownRatio = (slamCd / (hero.abilityCd * stats.slamCdMult)).coerceIn(0f, 1f),
            dashCooldownRatio = (dashCd / (dashBaseCd * stats.dashCdMult)).coerceIn(0f, 1f),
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
        )
    }
}
