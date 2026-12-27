package com.example.game

import com.example.audio.SoundEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun GameEngine.pickRingSpawnPos(minDist: Float, maxDist: Float, radius: Float): Pair<Float, Float> {
    var x = playerX
    var z = playerZ
    var tries = 0
    val half = PlaygroundWorld.currentArenaHalf(wave)
    do {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val d = minDist + rng.nextFloat() * (maxDist - minDist)
        x = (playerX + cos(a) * d).coerceIn(-half + 2.5f, half - 2.5f)
        z = (playerZ + sin(a) * d).coerceIn(-half + 2.5f, half - 2.5f)
        tries++
    } while (PlaygroundWorld.hitsWall(x, z, radius, wave) && tries < 28)
    return x to z
}

private fun GameEngine.randomPowerPickupKind(): PickupKind {
    val roll = rng.nextFloat()
    return when {
        roll < 0.28f -> PickupKind.HEAL
        roll < 0.50f -> PickupKind.MAGNET
        roll < 0.68f -> PickupKind.FRENZY
        roll < 0.85f -> PickupKind.FREEZE
        else -> PickupKind.GIANT
    }
}

fun GameEngine.spawnEnemy(def: MonsterDef, forceElite: Boolean = false) {
    val (x, z) = if (def.ranged) pickRingSpawnPos(19f, 34f, 1.2f) else pickRingSpawnPos(14f, 32f, 1.2f)

    val waveIdx = (wave - 1).coerceAtLeast(0)
    var hpMul = GameCatalog.enemyHpMultiplier(wave, difficulty, currentWaveProgress(), runElapsedTime)
    var dmgMul = difficulty.hpMult * (1f + waveIdx * 0.14f)
    var spdMul = difficulty.spdMult * (1f + waveIdx * 0.048f + currentWaveProgress() * 0.05f).coerceAtMost(1.75f)

    val eliteChance = when {
        wave >= 4 -> ((wave - 2) * 0.055f).coerceAtMost(0.36f)
        wave == 3 -> if (difficulty == Difficulty.CHAOS) 0.14f else 0.09f
        wave == 2 -> if (difficulty == Difficulty.CHAOS) 0.10f else 0.06f
        else -> if (difficulty == Difficulty.CHAOS) 0.06f else 0.03f
    }
    val isElite = forceElite || rng.nextFloat() < eliteChance
    val trait = if (isElite) EliteTrait.entries.random(rng) else null
    if (isElite) {
        hpMul *= 2.15f
        dmgMul *= 1.30f
        spdMul *= 1.12f
        when (trait) {
            EliteTrait.BERSERKER -> {
                spdMul *= 1.18f
                dmgMul *= 1.14f
            }
            EliteTrait.FROSTBORN -> hpMul *= 1.10f
            EliteTrait.STORMLORD -> dmgMul *= 1.10f
            EliteTrait.IRONCLAD -> {
                hpMul *= 1.28f
                spdMul *= 0.90f
            }
            null -> Unit
        }
    }

    enemies.add(
        Enemy(
            id = allocId(),
            def = def,
            x = x,
            z = z,
            hp = def.hp * hpMul,
            maxHp = def.hp * hpMul,
            damage = def.damage * dmgMul,
            speed = def.speed * spdMul,
            isElite = isElite,
            eliteTrait = trait,
            attackCd = (0.85f + rng.nextFloat() * 1.2f) * (1f - waveIdx * 0.035f).coerceAtLeast(0.55f),
            specialCd = 2.6f + rng.nextFloat() * 1.6f,
        )
    )
}

fun GameEngine.triggerMidWaveEvent() {
    when (rng.nextInt(3)) {
        0 -> {
            val (gx, gz) = pickRingSpawnPos(12f, 20f, 1.0f)
            val hp = (110f + wave * 42f) * difficulty.hpMult
            val spd = (6.8f + (wave * 0.14f).coerceAtMost(1.8f)) * difficulty.spdMult
            val gobDef = MonsterDef(
                id = "goblin",
                name = "Golden Goblin",
                minWave = 1,
                radius = 0.88f,
                bodyHex = 0xFFFFD43B,
                hp = hp,
                speed = spd,
                damage = 6f,
                xp = 35 + wave * 6,
                gold = 45 + wave * 12,
                shape = "goblin",
            )
            enemies.add(
                Enemy(
                    id = allocId(),
                    def = gobDef,
                    x = gx,
                    z = gz,
                    hp = hp,
                    maxHp = hp,
                    damage = 6f,
                    speed = spd,
                    isGoblin = true,
                )
            )
            rings.add(ShockRing(gx, gz, 4.2f, 0xFFFFD43BL, 0.45f, 0.45f))
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
            showToast("EVENT: GOLDEN LOOT GOBLIN!")
        }

        1 -> {
            val (sx, sz) = pickRingSpawnPos(7f, 14f, 1.2f)
            crates.add(Crate(allocId(), sx, sz, 22f, isChest = true))
            val p1 = listOf(PickupKind.FRENZY, PickupKind.FREEZE, PickupKind.GIANT).random(rng)
            val p2 = listOf(PickupKind.HEAL, PickupKind.MAGNET).random(rng)
            pickups.add(WorldPickup(sx - 1.6f, sz, p1))
            pickups.add(WorldPickup(sx + 1.6f, sz, p2))
            rings.add(ShockRing(sx, sz, 5.2f, 0xFFFFB830L, 0.45f, 0.45f))
            spawnParticles(sx, 1.2f, sz, 0xFFFFB830L, 16)
            shakeMag = max(shakeMag, 0.35f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.65f)
            showToast("EVENT: METEOR SUPPLY DROP!")
        }

        else -> {
            val pack = (5 + wave).coerceAtMost(12)
            repeat(pack) {
                if (enemies.size < maxActiveEnemies() + 6) {
                    spawnEnemy(GameCatalog.pickEnemyDef(wave, rng), forceElite = it == 0)
                }
            }
            rings.add(ShockRing(playerX, playerZ, 7.5f, 0xFFFF4D6DL, 0.45f, 0.45f))
            soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.65f)
            showToast("EVENT: SWARM RUSH!")
        }
    }
}

fun GameEngine.spawnBoss() {
    val tier = (wave / 5).coerceAtLeast(1)
    val (bx, bz) = pickRingSpawnPos(20f, 30f, 1.9f)
    val hp = GameCatalog.bossHp(wave, difficulty)
    val dmg = (24f + (tier - 1) * 9f) * difficulty.hpMult
    val baseSpd = (2.5f + (tier - 1) * 0.30f).coerceAtMost(4.2f) * difficulty.spdMult

    val (id, title, bodyHex, radius, spdScale) = when ((tier - 1) % 4) {
        1 -> listOf("boss_wyrm", "INFERNO WYRM LV.$tier", 0xFFFF5722L, 1.65f, 1.18f)
        2 -> listOf("boss_titan", "FROST TITAN LV.$tier", 0xFF38BDF8L, 1.88f, 0.90f)
        3 -> listOf("boss_overlord", "CYBER OVERLORD LV.$tier", 0xFFEC4899L, 1.72f, 1.10f)
        else -> listOf("boss_blob", "KING BLOB LV.$tier", 0xFF8B5CF6L, 1.68f, 1.0f)
    }

    val bossDef = MonsterDef(
        id = id as String,
        name = title as String,
        minWave = 5,
        radius = radius as Float,
        bodyHex = bodyHex as Long,
        hp = hp,
        speed = baseSpd * (spdScale as Float),
        damage = dmg,
        xp = 85 + tier * 35,
        gold = 40 + tier * 15,
        shape = "boss",
    )
    enemies.add(
        Enemy(
            id = allocId(),
            def = bossDef,
            x = bx,
            z = bz,
            hp = hp,
            maxHp = hp,
            damage = dmg,
            speed = bossDef.speed,
            isBoss = true,
            attackCd = (2.4f - (tier - 1) * 0.14f).coerceAtLeast(1.5f),
        )
    )
    soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.8f)
    shakeMag = max(shakeMag, 0.55f)
    showToast("${bossDef.name}!")
}

fun GameEngine.updateWeapons(dt: Float) {
    val count = weapons.size
    if (count == 0) return
    val aoe = effectiveAoe()
    val atkSpd = effectiveAtkSpd()
    val cdEnvMult = effectiveCdMult()

    for (i in 0 until count) {
        val w = weapons[i]
        w.swingProgress = (w.swingProgress - dt * 4.5f).coerceAtLeast(0f)
        w.timer -= dt
        val spec = GameCatalog.weaponLevelSpec(w.type, w.level)
        val range = spec.range * aoe
        val nearest = enemies.filter { !it.dead }.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
        w.aimAngle = when {
            aimOverrideActive && w.type != WeaponType.AURA && w.type != WeaponType.SAW && w.type != WeaponType.LIGHTNING ->
                atan2(aimDirX, aimDirZ)
            nearest != null && hypot(nearest.x - playerX, nearest.z - playerZ) <= range + 2.2f ->
                atan2(nearest.x - playerX, nearest.z - playerZ)
            else -> playerFacing
        }
        if (w.timer <= 0f) {
            val rawCd = (spec.cooldown * cdEnvMult) / atkSpd
            val minFloor = max(0.14f, spec.cooldown * GameCatalog.MIN_COOLDOWN_MULT)
            w.timer = rawCd.coerceAtLeast(minFloor)
            fireWeapon(w, spec)
            w.swingProgress = 1f
        }
    }
}

private fun GameEngine.fireWeapon(w: WeaponInstance, spec: WeaponLevelSpec) {
    val def = w.type
    val isEvo = w.isEvolved
    val dmg = spec.damage * effectiveDmgMult()
    val kb = spec.knockback * effectiveKnockback()
    val range = spec.range * effectiveAoe()
    val aim = w.aimAngle
    val evoColor = 0xFFFF4D6DL

    when (def) {
        WeaponType.BAT -> {
            var hit = false
            val arcHalf = 1.18f * spec.areaScale.coerceAtMost(1.45f)
            val rearEcho = !isEvo && spec.projectiles >= 2
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                val diff = abs(normAngle(ang - aim))
                when {
                    isEvo || diff < arcHalf -> {
                        hitEnemy(e, dmg, kb, ang, def)
                        if (isEvo) {
                            e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 0.14f else 0.42f)
                        }
                        hit = true
                    }
                    rearEcho && abs(normAngle(ang - (aim + PI.toFloat()))) < 1.05f -> {
                        hitEnemy(e, dmg * 0.60f, kb * 0.8f, ang, def)
                        hit = true
                    }
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg)
                    hit = true
                }
            }
            if (hit) {
                playerAttackTimer = 0.92f
                playerAttackAngle = aim
                soundEngine.play(SoundEngine.Sfx.BONK, 0.55f)
                shakeMag = max(shakeMag, if (isEvo) 0.22f else 0.12f)
            }
            if (isEvo) {
                rings.add(ShockRing(playerX, playerZ, range, evoColor, 0.30f, 0.30f))
            } else {
                rings.add(ShockRing(playerX + sin(aim) * 1.4f, playerZ + cos(aim) * 1.4f, range * 0.58f, def.accentHex, 0.20f, 0.20f))
                if (rearEcho) {
                    rings.add(ShockRing(playerX - sin(aim) * 1.3f, playerZ - cos(aim) * 1.3f, range * 0.48f, def.accentHex, 0.18f, 0.18f))
                }
            }
        }

        WeaponType.SLINGSHOT -> {
            val count = spec.projectiles.coerceAtLeast(1)
            val step = if (isEvo) 0.10f else 0.11f
            for (i in 0 until count) {
                val off = (i - (count - 1) * 0.5f) * step
                val a = aim + off
                projectiles.add(
                    Projectile(
                        playerX, playerZ, sin(a) * spec.speed, cos(a) * spec.speed,
                        dmg, kb, false, if (isEvo) 0xFF38BDF8L else def.accentHex, range,
                        pierceLeft = spec.pierce, sourceWeapon = def, isRail = isEvo,
                    )
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.62f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.34f)
        }

        WeaponType.AURA -> {
            rings.add(ShockRing(playerX, playerZ, range, if (isEvo) evoColor else def.accentHex, 0.32f, 0.32f))
            var hitAny = false
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ), def)
                    if (isEvo) e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 0.20f else 0.55f)
                    hitAny = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg)
                    hitAny = true
                }
            }
            if (hitAny) {
                playerAttackTimer = max(playerAttackTimer, 0.52f)
                playerAttackAngle = aim
            }
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.34f)
        }

        WeaponType.BOOMERANG -> {
            val count = spec.projectiles.coerceAtLeast(1)
            val step = if (isEvo) 0.30f else 0.26f
            for (i in 0 until count) {
                val off = (i - (count - 1) * 0.5f) * step
                val a = aim + off
                projectiles.add(
                    Projectile(
                        playerX, playerZ, sin(a) * spec.speed, cos(a) * spec.speed,
                        dmg, kb, false, if (isEvo) evoColor else def.accentHex, range, life = 3.2f,
                        isBoomerang = true, pierceLeft = 99, sourceWeapon = def,
                    )
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.76f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.36f)
        }

        WeaponType.SHOTGUN -> {
            val count = spec.projectiles.coerceAtLeast(1)
            val step = if (isEvo) 0.115f else 0.155f
            for (i in 0 until count) {
                val off = (i - (count - 1) * 0.5f) * step
                val a = aim + off
                projectiles.add(
                    Projectile(
                        playerX, playerZ, sin(a) * spec.speed, cos(a) * spec.speed,
                        dmg, kb, false, if (isEvo) evoColor else def.accentHex, range,
                        pierceLeft = spec.pierce, sourceWeapon = def, ignites = isEvo,
                    )
                )
            }
            playerAttackTimer = 0.92f
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.44f)
            shakeMag = max(shakeMag, 0.14f)
        }

        WeaponType.LIGHTNING -> {
            val chainCap = spec.projectiles.coerceAtLeast(1)
            val targets = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < range + it.def.radius }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(chainCap)
            if (targets.isNotEmpty()) {
                playerAttackTimer = max(playerAttackTimer, 0.72f)
                playerAttackAngle = atan2(targets.first().x - playerX, targets.first().z - playerZ)
                var prevX = playerX
                var prevZ = playerZ
                for ((idx, t) in targets.withIndex()) {
                    hitEnemy(t, dmg, kb, atan2(t.x - playerX, t.z - playerZ), def)
                    bolts.add(LightningBolt(prevX, prevZ, t.x, t.z, if (isEvo) evoColor else 0xFF7DD3FCL))
                    if (isEvo && idx == 0) {
                        val shockR = 2.4f * effectiveAoe()
                        rings.add(ShockRing(t.x, t.z, shockR, 0xFF7DD3FCL, 0.28f, 0.28f))
                        for (other in enemies.toList()) {
                            if (!other.dead && other !== t && hypot(other.x - t.x, other.z - t.z) <= shockR) {
                                hitEnemy(other, dmg * 0.45f, 3f, atan2(other.x - t.x, other.z - t.z), def)
                            }
                        }
                    }
                    prevX = t.x
                    prevZ = t.z
                }
                soundEngine.play(SoundEngine.Sfx.ZAP, 0.46f)
            }
        }

        WeaponType.FIREWAND -> {
            val count = spec.projectiles.coerceAtLeast(1)
            val step = if (isEvo) 0.19f else 0.16f
            val splash = spec.areaScale * effectiveAoe()
            for (i in 0 until count) {
                val off = (i - (count - 1) * 0.5f) * step
                val a = aim + off
                projectiles.add(
                    Projectile(
                        playerX, playerZ, sin(a) * spec.speed, cos(a) * spec.speed,
                        dmg, kb, false, if (isEvo) evoColor else def.accentHex, range,
                        isFireball = true, splashRadius = splash, sourceWeapon = def, ignites = isEvo,
                    )
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.85f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.44f)
        }

        WeaponType.SAW -> {
            var hitAny = false
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ), def)
                    hitAny = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg)
                    hitAny = true
                }
            }
            if (isEvo) {
                for (k in 0 until 4) {
                    val a = worldTime * 2.5f + k * (PI.toFloat() / 2f)
                    projectiles.add(
                        Projectile(
                            playerX, playerZ, sin(a) * 14f, cos(a) * 14f,
                            dmg * 0.65f, kb * 0.7f, false, evoColor, 7.8f, life = 0.60f,
                            pierceLeft = 3, sourceWeapon = def,
                        )
                    )
                }
                hitAny = true
            }
            if (hitAny) {
                playerAttackTimer = max(playerAttackTimer, 0.48f)
                playerAttackAngle = aim
            }
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.24f)
        }
    }
}

fun GameEngine.hitEnemy(
    e: Enemy,
    dmg: Float,
    kb: Float,
    ang: Float,
    sourceWeapon: WeaponType? = null,
) {
    if (e.dead) return
    val isCrit = rng.nextFloat() < effectiveCritChance()
    var finalDmg = if (isCrit) dmg * stats.critDmg.coerceAtMost(GameCatalog.MAX_CRIT_DMG) else dmg
    if (e.def.armored) finalDmg *= 0.74f
    if (e.eliteTrait == EliteTrait.IRONCLAD) finalDmg *= 0.82f
    if (e.isElite && hasRelic("blood_fang")) finalDmg *= 1.10f

    val appliedDmg = finalDmg.coerceAtLeast(1f)
    e.hp -= appliedDmg
    e.flash = 0.13f
    recordWeaponDamage(sourceWeapon, appliedDmg)

    val kbScale = when {
        e.isBoss -> 0.24f
        e.eliteTrait == EliteTrait.IRONCLAD -> 0.52f
        e.isElite -> 0.72f
        else -> 1f
    }
    e.vx += sin(ang) * kb * kbScale
    e.vz += cos(ang) * kb * kbScale

    // Lifesteal capped at MAX_LIFESTEAL and per-second healing budget (8% Max HP / s)
    if (stats.lifeSteal > 0f && lifeStealHealBudget > 0f) {
        val rawHeal = appliedDmg * stats.lifeSteal.coerceAtMost(GameCatalog.MAX_LIFESTEAL)
        val healAmt = rawHeal.coerceAtMost(lifeStealHealBudget)
        if (healAmt > 0f) {
            playerHp = min(stats.maxHp, playerHp + healAmt)
            lifeStealHealBudget -= healAmt
        }
    }

    if (e.isGoblin && e.hp > 0f) {
        gems.add(Gem(e.x + rng.nextFloat() - 0.5f, e.z + rng.nextFloat() - 0.5f, GemKind.GOLD, 4 + wave, bobPhase = rng.nextFloat() * 6.28f))
    }

    addText(
        e.x, e.def.radius * 2.1f, e.z,
        "${appliedDmg.toInt()}" + if (isCrit) "!" else "",
        if (isCrit) 0xFFFFE066L else 0xFFFFFFFFL,
        if (isCrit) 18f else 13f,
    )
    combo++
    if (combo > maxCombo) maxCombo = combo
    comboTimer = 2.8f
    if (combo >= 25) tryUnlockTrophy("combo25")
    if (isCrit) {
        hitstopTimer = max(hitstopTimer, 0.015f)
        soundEngine.play(SoundEngine.Sfx.BONK, 0.45f)
    }
    if (e.hp <= 0f) killEnemy(e)

    // Mirror Prism relic: 10% chance on hit to chain zap (throttled 0.85s CD, 40% dmg)
    if (hasRelic("mirror_prism") && prismRelicCd <= 0f && rng.nextFloat() < 0.10f) {
        val chainTarget = enemies.firstOrNull {
            !it.dead && it !== e && hypot(it.x - e.x, it.z - e.z) <= 7.5f
        }
        if (chainTarget != null) {
            prismRelicCd = 0.85f
            bolts.add(LightningBolt(e.x, e.z, chainTarget.x, chainTarget.z, 0xFFE879F9L, 0.24f, 0.24f))
            hitEnemy(chainTarget, dmg * 0.40f, 3f, atan2(chainTarget.x - e.x, chainTarget.z - e.z))
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.32f)
        }
    }
}

private fun GameEngine.killEnemy(e: Enemy) {
    if (e.dead) return
    e.dead = true
    kills++
    soundEngine.play(SoundEngine.Sfx.BONK, 0.50f)
    val burstColor = when {
        e.isGoblin -> 0xFFFFD43BL
        e.isElite -> e.eliteTrait?.colorHex ?: 0xFFFF4D6DL
        else -> e.def.bodyHex
    }
    spawnParticles(e.x, e.def.radius, e.z, burstColor, if (e.isBoss) 24 else if (e.isElite || e.isGoblin) 14 else 7)
    if (e.isElite && !e.isBoss) {
        rings.add(ShockRing(e.x, e.z, e.def.radius * 3.0f, burstColor, 0.34f, 0.34f))
    }

    val rewardScale = if (e.isElite) 2.2f else 1f
    val xpVal = (e.def.xp * rewardScale).toInt().coerceAtLeast(1)
    gems.add(Gem(e.x, e.z, GemKind.XP, xpVal, bobPhase = rng.nextFloat() * 6.28f))

    if (e.isGoblin || e.isElite || rng.nextFloat() < 0.36f + stats.luck * 0.38f) {
        gems.add(Gem(e.x + rng.nextFloat() - 0.5f, e.z + rng.nextFloat() - 0.5f, GemKind.GOLD, (e.def.gold * rewardScale).toInt(), bobPhase = rng.nextFloat() * 6.28f))
    }

    // Rare Vacuum Magnet gem drop for satisfying XP sweeps
    if (!e.isBoss && magnetDropCd <= 0f) {
        val chance = if (e.isElite) 0.06f else 0.004f
        if (rng.nextFloat() < chance) {
            magnetDropCd = 25f
            pickups.add(WorldPickup(e.x, e.z, PickupKind.MAGNET))
        }
    }

    if (e.isGoblin) {
        tryUnlockTrophy("goblin")
        repeat(4) {
            gems.add(Gem(e.x + rng.nextFloat() * 2.2f - 1.1f, e.z + rng.nextFloat() * 2.2f - 1.1f, GemKind.GOLD, 6 + wave))
        }
        pickups.add(WorldPickup(e.x, e.z, listOf(PickupKind.FRENZY, PickupKind.FREEZE, PickupKind.GIANT).random(rng)))
        showToast("GOBLIN JACKPOT!")
    } else if (e.isElite && !e.isBoss) {
        // Elites drop Relic/Evolution chest reliably (35%, +bonus with Golden Crown)
        val dropChance = if (hasRelic("golden_crown")) 0.45f else 0.32f
        if (rng.nextFloat() < dropChance) {
            pickups.add(WorldPickup(e.x + 0.6f, e.z, PickupKind.RELIC))
        } else if (rng.nextFloat() < 0.14f) {
            pickups.add(WorldPickup(e.x, e.z, randomPowerPickupKind()))
        }
    }

    if (e.isBoss) {
        tryUnlockTrophy("wave5")
        pickups.add(WorldPickup(e.x, e.z, PickupKind.HEAL))
        pickups.add(WorldPickup(e.x + 1.4f, e.z, PickupKind.RELIC))
        repeat(5) {
            gems.add(Gem(e.x + rng.nextFloat() * 2.4f - 1.2f, e.z + rng.nextFloat() * 2.4f - 1.2f, GemKind.GOLD, 10))
        }
        shakeMag = 0.6f
        showToast("${e.def.name} defeated!")
    }

    if (hasRelic("chalice")) {
        chaliceKillCounter++
        if (chaliceKillCounter >= 15) {
            chaliceKillCounter = 0
            val heal = stats.maxHp * 0.035f
            playerHp = min(stats.maxHp, playerHp + heal)
            addText(playerX, 2.2f, playerZ, "+${heal.toInt()} HP", 0xFFFF4D6DL, 14f)
        }
    }
    if (hasRelic("venom_vial") && venomRelicCd <= 0f) {
        venomRelicCd = 1.1f
        val vr = 2.9f * effectiveAoe()
        val vdmg = (7f + wave * 2.2f) * effectiveDmgMult()
        rings.add(ShockRing(e.x, e.z, vr, 0xFF84CC16L, 0.38f, 0.38f))
        spawnParticles(e.x, 0.6f, e.z, 0xFF84CC16L, 6)
        for (other in enemies.toList()) {
            if (!other.dead && other !== e && hypot(other.x - e.x, other.z - e.z) <= vr + other.def.radius) {
                hitEnemy(other, vdmg, 2.5f, atan2(other.x - e.x, other.z - e.z))
            }
        }
    }
    if (kills == 1) tryUnlockTrophy("first")
    if (gold >= 120) tryUnlockTrophy("rich")
}

fun GameEngine.updateRelics(dt: Float) {
    if (venomRelicCd > 0f) venomRelicCd -= dt
    if (prismRelicCd > 0f) prismRelicCd -= dt
    if (hasRelic("storm_heart")) {
        stormRelicTimer -= dt
        if (stormRelicTimer <= 0f) {
            stormRelicTimer = 8.5f
            val targets = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < 14f }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(3)
            if (targets.isNotEmpty()) {
                val dmg = (11f + wave * 3.2f) * effectiveDmgMult()
                var prevX = playerX
                var prevZ = playerZ
                for (t in targets) {
                    hitEnemy(t, dmg, 4f, atan2(t.x - playerX, t.z - playerZ))
                    bolts.add(LightningBolt(prevX, prevZ, t.x, t.z, 0xFF38BDF8L, 0.26f, 0.26f))
                    prevX = t.x
                    prevZ = t.z
                }
                soundEngine.play(SoundEngine.Sfx.ZAP, 0.42f)
            }
        }
    }
    if (hasRelic("meteor_totem")) {
        meteorRelicTimer -= dt
        if (meteorRelicTimer <= 0f) {
            meteorRelicTimer = 11.0f
            val target = enemies.filter { !it.dead }.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
            if (target != null && hypot(target.x - playerX, target.z - playerZ) < 20f) {
                val mx = target.x
                val mz = target.z
                val rad = 3.8f * effectiveAoe()
                val dmg = (22f + wave * 6.5f) * effectiveDmgMult()
                rings.add(ShockRing(mx, mz, rad, 0xFFFB923CL, 0.42f, 0.42f))
                spawnParticles(mx, 1.4f, mz, 0xFFFF6B35L, 14)
                shakeMag = max(shakeMag, 0.26f)
                soundEngine.play(SoundEngine.Sfx.FIRE, 0.54f)
                for (e in enemies.toList()) {
                    if (!e.dead && hypot(e.x - mx, e.z - mz) <= rad + e.def.radius) {
                        hitEnemy(e, dmg, 9f, atan2(e.x - mx, e.z - mz))
                    }
                }
            }
        }
    }
    if (hasRelic("gravity_well")) {
        gravityRelicTimer -= dt
        if (gravityRelicTimer <= 0f) {
            gravityRelicTimer = 12.0f
            val anchor = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < 16f }
                .minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
            if (anchor != null) {
                val gx = anchor.x
                val gz = anchor.z
                val rad = 5.0f * effectiveAoe()
                val dmg = (15f + wave * 4.5f) * effectiveDmgMult()
                rings.add(ShockRing(gx, gz, rad, 0xFF8B5CF6L, 0.50f, 0.50f))
                spawnParticles(gx, 1.0f, gz, 0xFFA78BFAL, 14)
                shakeMag = max(shakeMag, 0.24f)
                soundEngine.play(SoundEngine.Sfx.SHRINE, 0.50f)
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    val dist = hypot(e.x - gx, e.z - gz)
                    if (dist <= rad + e.def.radius) {
                        val pullAng = atan2(gx - e.x, gz - e.z)
                        val pullScale = if (e.isBoss) 0.16f else 0.48f
                        val pulled = PlaygroundWorld.resolveWalls(
                            e.x + sin(pullAng) * dist * pullScale,
                            e.z + cos(pullAng) * dist * pullScale,
                            e.def.radius,
                            wave,
                        )
                        e.x = pulled.first
                        e.z = pulled.second
                        hitEnemy(e, dmg, 0f, pullAng)
                    }
                }
            }
        }
    }
}

fun GameEngine.damageCrate(c: Crate, dmg: Float) {
    c.hp -= dmg
    c.hitFlash = 1f
    if (c.hp <= 0f) {
        crates.remove(c)
        soundEngine.play(SoundEngine.Sfx.CRATE, 0.55f)
        spawnParticles(c.x, 0.5f, c.z, if (c.isChest) 0xFFFBBF24L else 0xFFA16207L, 7)
        notifyCrateBroken()
        val drops = if (c.isChest) 3 else 1
        repeat(drops) {
            gems.add(Gem(c.x + rng.nextFloat() * 1.2f - 0.6f, c.z + rng.nextFloat() * 1.2f - 0.6f, GemKind.GOLD, if (c.isChest) 8 else 5))
        }
        if (c.isChest) {
            val relicIds = ownedRelics.map { it.id }.toSet()
            val hasReadyEvo = weapons.any { GameCatalog.canEvolve(it, ownedPassives, relicIds) }
            val kind = if (hasReadyEvo || rng.nextFloat() < 0.25f) PickupKind.RELIC else randomPowerPickupKind()
            pickups.add(WorldPickup(c.x, c.z, kind))
        }
        if (hasRelic("golden_dice")) {
            gems.add(Gem(c.x + rng.nextFloat() * 0.8f - 0.4f, c.z + rng.nextFloat() * 0.8f - 0.4f, GemKind.GOLD, 6 + wave))
        }
    }
}

private fun GameEngine.damagePlayer(dmg: Float) {
    if (hurtTimer > 0f || screen != GameScreen.PLAYING) return
    if (shield > 0) {
        shield--
        shieldTimer = 0f
        hurtTimer = 0.65f
        soundEngine.play(SoundEngine.Sfx.HURT, 0.55f)
        rings.add(ShockRing(playerX, playerZ, 2.5f, 0xFF38BDF8L, 0.3f, 0.3f))
        spawnParticles(playerX, 1.2f, playerZ, 0xFF38BDF8L, 8)
        return
    }
    val actual = (dmg * (1f - effectiveArmor())).coerceAtLeast(1f)
    playerHp -= actual
    hurtTimer = 0.72f
    shakeMag = max(shakeMag, 0.34f)
    combo = 0
    comboTimer = 0f
    soundEngine.play(SoundEngine.Sfx.HURT, 0.7f)
    addText(playerX, 2.3f, playerZ, "-${actual.toInt()}", 0xFFFF5E7EL, 17f)
    spawnParticles(playerX, 1.2f, playerZ, 0xFFFF5E7EL, 7)

    if (hasRelic("frost_ring")) {
        val fr = 5.4f * effectiveAoe()
        rings.add(ShockRing(playerX, playerZ, fr, 0xFF7DD3FCL, 0.38f, 0.38f))
        enemies.forEach { e ->
            if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= fr + e.def.radius) {
                e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 0.7f else 1.6f)
            }
        }
    }
    if (hasRelic("thorns")) {
        val refl = (dmg * 0.60f).coerceAtLeast(8f)
        enemies.toList().forEach { e ->
            if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= 3.6f + e.def.radius) {
                hitEnemy(e, refl, 7f, atan2(e.x - playerX, e.z - playerZ))
            }
        }
    }

    if (playerHp <= 0f) {
        if (hasRelic("phoenix") && !phoenixUsed) {
            phoenixUsed = true
            playerHp = stats.maxHp * 0.30f
            hurtTimer = 1.5f
            rings.add(ShockRing(playerX, playerZ, 5.5f, 0xFFFF6B35L, 0.55f, 0.55f))
            spawnParticles(playerX, 1.2f, playerZ, 0xFFFFD43BL, 22)
            shakeMag = 0.60f
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.8f)
            enemies.toList().forEach { e ->
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= 5.5f + e.def.radius) {
                    hitEnemy(e, (25f + wave * 6f) * effectiveDmgMult(), 15f, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            showToast("PHOENIX REVIVE!")
        } else {
            playerHp = 0f
            endRun()
        }
    }
}

fun GameEngine.updateDangerZones(dt: Float) {
    val it = dangerZones.iterator()
    while (it.hasNext()) {
        val dz = it.next()
        dz.life -= dt
        if (dz.life <= 0f) {
            rings.add(ShockRing(dz.x, dz.z, dz.radius, dz.colorHex, 0.38f, 0.38f))
            spawnParticles(dz.x, 1.1f, dz.z, dz.colorHex, 14)
            shakeMag = max(shakeMag, 0.35f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.65f)
            if (jumpTimer <= 0f && hypot(playerX - dz.x, playerZ - dz.z) <= dz.radius + playerR * 0.45f) {
                damagePlayer(dz.damage)
            }
            it.remove()
        }
    }
}

fun GameEngine.updateEnemies(dt: Float) {
    val it = enemies.iterator()
    val spawnedAdds = mutableListOf<MonsterDef>()
    val waveIdx = (wave - 1).coerceAtLeast(0)
    val rangedCdScale = (1f - waveIdx * 0.038f).coerceAtLeast(0.54f)
    val projSpd = 8.6f * (1f + waveIdx * 0.048f).coerceAtMost(1.62f)
    val bossTier = (wave / 5).coerceAtLeast(1)

    while (it.hasNext()) {
        val e = it.next()
        if (e.dead) {
            it.remove()
            continue
        }
        if (e.flash > 0f) e.flash -= dt
        if (e.attackAnim > 0f) e.attackAnim = (e.attackAnim - dt * 3.8f).coerceAtLeast(0f)
        if (e.meleeAnimCd > 0f) e.meleeAnimCd = (e.meleeAnimCd - dt).coerceAtLeast(0f)

        // Weapon ignite DoT (from evolved Hellfire Scatter / Inferno Meteor)
        if (e.igniteTimer > 0f) {
            e.igniteTimer -= dt
            e.burnTimer += dt
            if (e.burnTimer >= 0.40f) {
                e.burnTimer = 0f
                val tickDmg = (e.igniteDps * 0.40f).coerceAtLeast(2f)
                e.hp -= tickDmg
                recordWeaponDamage(e.igniteSource, tickDmg)
                spawnParticles(e.x, 0.7f, e.z, 0xFFFF5722L, 2)
                if (e.hp <= 0f) {
                    killEnemy(e)
                    it.remove()
                    continue
                }
            }
        }

        // Biome hazard burn (Lava Foundry)
        val enemyBiome = PlaygroundWorld.currentBiomeName(e.x, e.z)
        if (!e.isBoss && enemyBiome == "Lava Foundry" && e.igniteTimer <= 0f) {
            e.burnTimer += dt
            if (e.burnTimer >= 0.90f) {
                e.burnTimer = 0f
                val burnDmg = 3.5f + wave * 1.1f
                e.hp -= burnDmg
                addText(e.x, e.def.radius * 1.8f, e.z, "${burnDmg.toInt()}", 0xFFFF6B35L, 11f)
                spawnParticles(e.x, 0.6f, e.z, 0xFFFF6B35L, 2)
                if (e.hp <= 0f) {
                    killEnemy(e)
                    it.remove()
                    continue
                }
            }
        }

        if (e.freezeTimer > 0f) {
            e.freezeTimer -= dt
            e.windupAnim = 0f
            e.moveRatio = 0f
            e.vx *= 0.84f
            e.vz *= 0.84f
            val res = PlaygroundWorld.resolveWalls(e.x + e.vx * dt, e.z + e.vz * dt, e.def.radius, wave)
            e.x = res.first
            e.z = res.second
            continue
        }

        var d = hypot(playerX - e.x, playerZ - e.z).coerceAtLeast(0.001f)
        if (!e.isBoss && !e.isGoblin && d > 58f) {
            val (rx, rz) = pickRingSpawnPos(20f, 34f, e.def.radius + 0.4f)
            e.x = rx
            e.z = rz
            e.vx = 0f
            e.vz = 0f
            d = hypot(playerX - e.x, playerZ - e.z).coerceAtLeast(0.001f)
        }
        val ang = atan2(playerX - e.x, playerZ - e.z)
        e.facing = ang
        val chillMult = if (enemyBiome == "Frost Garden") 0.74f else 1f
        val effSpeed = e.speed * chillMult
        var nextWindup = 0f

        when {
            e.isGoblin -> {
                val fleeAng = ang + PI.toFloat() + sin(worldTime * 3.5f + e.id) * 0.45f
                e.vx += sin(fleeAng) * effSpeed * dt * 3.2f
                e.vz += cos(fleeAng) * effSpeed * dt * 3.2f
                e.facing = fleeAng
            }

            e.isBoss -> {
                if (d > 3.5f) {
                    e.vx += sin(ang) * effSpeed * dt * 2.4f
                    e.vz += cos(ang) * effSpeed * dt * 2.4f
                }
                e.attackCd -= dt
                if (e.attackCd in 0f..0.48f) {
                    nextWindup = (1f - e.attackCd / 0.48f).coerceIn(0f, 1f)
                }
                if (e.attackCd <= 0f) {
                    e.attackCd = (2.8f - (bossTier - 1) * 0.22f).coerceAtLeast(1.70f)
                    e.attackAnim = 1f
                    nextWindup = 0f
                    if (d < 9.5f) {
                        dangerZones.add(
                            DangerZone(
                                x = e.x,
                                z = e.z,
                                radius = 6.2f,
                                damage = e.damage * 0.80f,
                                colorHex = e.def.bodyHex,
                                life = 1.08f,
                                maxLife = 1.08f,
                            )
                        )
                        addText(e.x, e.def.radius * 2.3f, e.z, "DANGER!", 0xFFFF4D6DL, 16f)
                    }
                    when (e.def.id) {
                        "boss_wyrm" -> {
                            val boltsCount = (6 + bossTier * 2).coerceAtMost(12)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + worldTime
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd, cos(ba) * projSpd, e.damage * 0.58f, 0f, true, 0xFFFF5722L, 28f, life = 2.8f, isFireball = true)
                                )
                            }
                        }
                        "boss_titan" -> {
                            val shards = (8 + bossTier * 2).coerceAtMost(14)
                            for (b in 0 until shards) {
                                val ba = (b.toFloat() / shards) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd * 0.92f, cos(ba) * projSpd * 0.92f, e.damage * 0.55f, 0f, true, 0xFF38BDF8L, 28f, life = 2.8f)
                                )
                            }
                        }
                        "boss_overlord" -> {
                            dangerZones.add(DangerZone(playerX, playerZ, 3.6f, e.damage * 0.65f, 0xFFEC4899L, 1.15f, 1.15f))
                            val boltsCount = (6 + bossTier * 2).coerceAtMost(12)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd * 1.08f, cos(ba) * projSpd * 1.08f, e.damage * 0.58f, 0f, true, 0xFFEC4899L, 28f, life = 2.6f)
                                )
                            }
                        }
                        else -> if (bossTier >= 2) {
                            val boltsCount = (6 + bossTier * 2).coerceAtMost(14)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd, cos(ba) * projSpd, e.damage * 0.58f, 0f, true, 0xFFEF4444L, 28f, life = 2.8f)
                                )
                            }
                        }
                    }
                    val addCap = maxActiveEnemies()
                    if (enemies.size < addCap) {
                        val addCount = (1 + bossTier / 2).coerceAtMost(3)
                        repeat(addCount) {
                            if (rng.nextFloat() < 0.70f) {
                                spawnedAdds.add(GameCatalog.pickEnemyDef(wave, rng))
                            }
                        }
                    }
                }
            }

            e.def.ranged -> {
                if (d < 10.5f) {
                    e.vx -= sin(ang) * effSpeed * dt * 2.5f
                    e.vz -= cos(ang) * effSpeed * dt * 2.5f
                } else if (d > 17.5f) {
                    e.vx += sin(ang) * effSpeed * dt * 2.4f
                    e.vz += cos(ang) * effSpeed * dt * 2.4f
                } else {
                    val strafeSide = if ((e.id and 1) == 0) 1f else -1f
                    val strafeAng = ang + (PI.toFloat() / 2f) * strafeSide
                    e.vx += sin(strafeAng) * effSpeed * 0.72f * dt * 2.2f
                    e.vz += cos(strafeAng) * effSpeed * 0.72f * dt * 2.2f
                }
                e.attackCd -= dt
                if (d < 25f && e.attackCd in 0f..0.34f) {
                    nextWindup = (1f - e.attackCd / 0.34f).coerceIn(0f, 1f)
                }
                if (e.attackCd <= 0f && d < 25f) {
                    e.attackCd = (1.70f + rng.nextFloat() * 0.75f) * rangedCdScale
                    e.attackAnim = 1f
                    nextWindup = 0f
                    val shotSpd = projSpd * 1.10f
                    val travelT = (d / shotSpd).coerceAtMost(0.60f) * 0.40f
                    val aimX = playerX + playerVx * travelT
                    val aimZ = playerZ + playerVz * travelT
                    val shotAng = atan2(aimX - e.x, aimZ - e.z)
                    val boltColor = when (e.def.id) {
                        "frost_imp" -> 0xFF38BDF8L
                        "spark_bug", "thunder_drone" -> 0xFFFDE047L
                        "toxic_shroom" -> 0xFFA3E635L
                        "storm_caller" -> 0xFF818CF8L
                        else -> 0xFFE879F9L
                    }
                    projectiles.add(
                        Projectile(e.x, e.z, sin(shotAng) * shotSpd, cos(shotAng) * shotSpd, e.damage * 0.78f, 0f, true, boltColor, 32f, life = 3.2f)
                    )
                    soundEngine.play(SoundEngine.Sfx.SHOOT, 0.22f)
                }
            }

            else -> {
                e.vx += sin(ang) * effSpeed * dt * 3.2f
                e.vz += cos(ang) * effSpeed * dt * 3.2f
                if (d < e.def.radius + playerR + 1.45f && e.meleeAnimCd <= 0f) {
                    e.attackAnim = 1f
                    e.meleeAnimCd = if (e.eliteTrait == EliteTrait.BERSERKER) 0.58f else 0.90f
                    e.vx += sin(ang) * 4.2f
                    e.vz += cos(ang) * 4.2f
                } else if (d < e.def.radius + playerR + 2.4f && e.meleeAnimCd in 0f..0.24f) {
                    nextWindup = (1f - e.meleeAnimCd / 0.24f).coerceIn(0f, 1f)
                }
            }
        }

        if (e.isElite && !e.isBoss && e.eliteTrait != null) {
            e.specialCd -= dt
            if (d < 22f && e.specialCd in 0f..0.44f) {
                nextWindup = max(nextWindup, (1f - e.specialCd / 0.44f).coerceIn(0f, 1f))
            }
            if (e.specialCd <= 0f && d < 22f) {
                e.attackAnim = 1f
                when (e.eliteTrait) {
                    EliteTrait.BERSERKER -> {
                        e.specialCd = 3.4f
                        e.vx += sin(ang) * 13f
                        e.vz += cos(ang) * 13f
                        rings.add(ShockRing(e.x, e.z, 2.4f, EliteTrait.BERSERKER.colorHex, 0.26f, 0.26f))
                        spawnParticles(e.x, 0.6f, e.z, EliteTrait.BERSERKER.colorHex, 6)
                    }
                    EliteTrait.FROSTBORN -> {
                        e.specialCd = 3.9f
                        for (k in 0 until 4) {
                            val ba = ang + k * (PI.toFloat() / 2f)
                            projectiles.add(
                                Projectile(e.x, e.z, sin(ba) * projSpd * 0.88f, cos(ba) * projSpd * 0.88f, e.damage * 0.65f, 0f, true, EliteTrait.FROSTBORN.colorHex, 24f, life = 2.6f)
                            )
                        }
                        rings.add(ShockRing(e.x, e.z, 2.6f, EliteTrait.FROSTBORN.colorHex, 0.28f, 0.28f))
                    }
                    EliteTrait.STORMLORD -> {
                        e.specialCd = 3.6f
                        for (off in listOf(-0.24f, 0f, 0.24f)) {
                            val ba = ang + off
                            projectiles.add(
                                Projectile(e.x, e.z, sin(ba) * projSpd * 1.05f, cos(ba) * projSpd * 1.05f, e.damage * 0.70f, 0f, true, EliteTrait.STORMLORD.colorHex, 28f, life = 2.8f)
                            )
                        }
                    }
                    EliteTrait.IRONCLAD -> {
                        e.specialCd = 4.4f
                        if (d < 8.5f) {
                            dangerZones.add(DangerZone(e.x, e.z, 3.2f, e.damage * 0.82f, EliteTrait.IRONCLAD.colorHex, 0.98f, 0.98f))
                        }
                    }
                }
            }
        }
        e.windupAnim = nextWindup

        val maxV = effSpeed * if (e.isBoss) 1.48f else 1.80f
        val vm = hypot(e.vx, e.vz)
        if (vm > maxV) {
            e.vx = e.vx / vm * maxV
            e.vz = e.vz / vm * maxV
        }
        e.vx *= 0.88f
        e.vz *= 0.88f
        val res = PlaygroundWorld.resolveWalls(e.x + e.vx * dt, e.z + e.vz * dt, e.def.radius, wave)
        e.x = res.first
        e.z = res.second
        val actualSpeed = hypot(e.vx, e.vz)
        e.moveRatio = (actualSpeed / effSpeed.coerceAtLeast(0.5f)).coerceIn(0f, 1.3f)
        e.walkPhase += dt * (2.6f + actualSpeed * 1.65f)

        if (!e.isGoblin && d < e.def.radius + playerR + 0.12f && hurtTimer <= 0f && jumpTimer <= 0f) {
            e.attackAnim = 1f
            damagePlayer(e.damage)
            if (e.def.explodes) {
                rings.add(ShockRing(e.x, e.z, 3.4f, 0xFFFF6B35L, 0.36f, 0.36f))
                spawnParticles(e.x, 1.0f, e.z, 0xFFFF6B35L, 14)
                shakeMag = max(shakeMag, 0.3f)
                soundEngine.play(SoundEngine.Sfx.FIRE, 0.65f)
                for (o in enemies.toList()) {
                    if (o !== e && !o.dead && hypot(o.x - e.x, o.z - e.z) < 3.4f) {
                        hitEnemy(o, 18f, 8f, atan2(o.x - e.x, o.z - e.z))
                    }
                }
                e.dead = true
            }
        }
    }
    spawnedAdds.forEach { spawnEnemy(it) }
}

fun GameEngine.updateProjectiles(dt: Float) {
    val it = projectiles.iterator()
    while (it.hasNext()) {
        val pr = it.next()
        var dead = false
        pr.life -= dt
        if (pr.isBoomerang) {
            pr.spin += dt * 16f
            if (!pr.returning) {
                pr.distTraveled += hypot(pr.vx, pr.vz) * dt
                if (pr.distTraveled > pr.range * 0.72f) {
                    pr.returning = true
                    pr.hitIds.clear() // Allow return pass to hit enemies again!
                }
            } else {
                val ang = atan2(playerX - pr.x, playerZ - pr.z)
                val sp = hypot(pr.vx, pr.vz)
                pr.vx = sin(ang) * sp
                pr.vz = cos(ang) * sp
                if (hypot(pr.x - playerX, pr.z - playerZ) < 1.15f) dead = true
            }
        }
        pr.x += pr.vx * dt
        pr.z += pr.vz * dt

        if (!pr.isBoomerang) {
            pr.distTraveled += hypot(pr.vx, pr.vz) * dt
            if (pr.life <= 0f || pr.distTraveled > pr.range || PlaygroundWorld.hitsWall(pr.x, pr.z, 0.32f, wave)) dead = true
        }

        if (pr.isEnemy) {
            if (!dead && jumpTimer <= 0f && hypot(pr.x - playerX, pr.z - playerZ) < playerR + 0.35f) {
                damagePlayer(pr.damage)
                dead = true
            }
        } else if (!dead) {
            for (e in enemies.toList()) {
                if (e.dead || e.id in pr.hitIds) continue
                if (hypot(pr.x - e.x, pr.z - e.z) < e.def.radius + 0.42f) {
                    pr.hitIds.add(e.id)
                    hitEnemy(e, pr.damage, pr.knockback, atan2(pr.vx, pr.vz), pr.sourceWeapon)
                    if (pr.ignites && !e.dead) {
                        e.igniteTimer = max(e.igniteTimer, 2.2f)
                        e.igniteDps = max(e.igniteDps, (pr.damage * 0.45f).coerceAtLeast(6f))
                        e.igniteSource = pr.sourceWeapon
                    }
                    if (pr.isFireball) {
                        val blastR = if (pr.splashRadius > 0f) pr.splashRadius else 2.8f
                        rings.add(ShockRing(pr.x, pr.z, blastR, pr.colorHex, 0.3f, 0.3f))
                        spawnParticles(pr.x, 1.0f, pr.z, 0xFFFF5722L, 9)
                        for (o in enemies.toList()) {
                            if (!o.dead && o !== e && hypot(o.x - pr.x, o.z - pr.z) < blastR) {
                                hitEnemy(o, pr.damage * 0.58f, pr.knockback * 0.55f, atan2(o.x - pr.x, o.z - pr.z), pr.sourceWeapon)
                                if (pr.ignites && !o.dead) {
                                    o.igniteTimer = max(o.igniteTimer, 2.0f)
                                    o.igniteDps = max(o.igniteDps, (pr.damage * 0.35f).coerceAtLeast(5f))
                                    o.igniteSource = pr.sourceWeapon
                                }
                            }
                        }
                        dead = true
                        break
                    } else if (!pr.isBoomerang) {
                        pr.pierceLeft--
                        if (pr.pierceLeft <= 0) {
                            dead = true
                            break
                        }
                    }
                }
            }
            if (!dead) {
                for (c in crates.toList()) {
                    if (hypot(pr.x - c.x, pr.z - c.z) < 1.05f) {
                        damageCrate(c, pr.damage)
                        if (!pr.isBoomerang) {
                            pr.pierceLeft--
                            if (pr.pierceLeft <= 0) dead = true
                        }
                        break
                    }
                }
            }
        }
        if (dead) it.remove()
    }
}

fun GameEngine.updateGemsAndPickups(dt: Float) {
    val magnetRange = effectiveMagnet()
    val xpMul = effectiveXpMult()
    val goldMul = effectiveGoldMult()

    val git = gems.iterator()
    while (git.hasNext()) {
        val g = git.next()
        g.life -= dt
        g.bobPhase += dt * 4f
        val d = hypot(playerX - g.x, playerZ - g.z).coerceAtLeast(0.01f)
        if (d < magnetRange) {
            val pull = 15.0f * dt
            g.x += (playerX - g.x) / d * pull
            g.z += (playerZ - g.z) / d * pull
        }
        if (d < 1.0f) {
            if (g.kind == GemKind.XP) {
                xp += g.value * xpMul
                while (xp >= xpToNext) {
                    xp -= xpToNext
                    level++
                    xpToNext = GameCatalog.xpRequiredForLevel(level)
                    pendingLevels++
                    soundEngine.play(SoundEngine.Sfx.LEVEL_UP, 0.7f)
                }
            } else {
                val gv = (g.value * goldMul).toInt().coerceAtLeast(1)
                gold += gv
                addText(playerX, 2.0f, playerZ, "+$gv", 0xFFFFBE2EL, 13f)
                if (gold >= 120) tryUnlockTrophy("rich")
            }
            soundEngine.play(SoundEngine.Sfx.PICKUP, 0.28f)
            git.remove()
        } else if (g.life <= 0f) {
            git.remove()
        }
    }

    val pit = pickups.iterator()
    while (pit.hasNext()) {
        val pk = pit.next()
        pk.life -= dt
        pk.bobPhase += dt * 3f
        if (hypot(pk.x - playerX, pk.z - playerZ) < 1.25f) {
            when (pk.kind) {
                PickupKind.HEAL -> {
                    playerHp = min(stats.maxHp, playerHp + stats.maxHp * 0.22f)
                    addText(playerX, 2.3f, playerZ, "+HP", 0xFF2ED573L, 18f)
                    soundEngine.play(SoundEngine.Sfx.HEAL, 0.58f)
                }
                PickupKind.MAGNET -> {
                    gems.forEach { gm -> gm.x = playerX; gm.z = playerZ }
                    addText(playerX, 2.3f, playerZ, "VACUUM!", 0xFF38BDF8L, 18f)
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.58f)
                }
                PickupKind.FRENZY -> {
                    frenzyTimer = 4.0f
                    tryUnlockTrophy("frenzy")
                    rings.add(ShockRing(playerX, playerZ, 4.2f, 0xFFF59E0BL, 0.38f, 0.38f))
                    addText(playerX, 2.3f, playerZ, "FRENZY!", 0xFFF59E0BL, 19f)
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.65f)
                }
                PickupKind.FREEZE -> {
                    globalFreezeTimer = 2.2f
                    enemies.forEach { e ->
                        if (!e.dead) e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 1.0f else 2.2f)
                    }
                    rings.add(ShockRing(playerX, playerZ, 10f, 0xFF38BDF8L, 0.50f, 0.50f))
                    addText(playerX, 2.3f, playerZ, "FREEZE ALL!", 0xFF38BDF8L, 19f)
                    soundEngine.play(SoundEngine.Sfx.ZAP, 0.7f)
                }
                PickupKind.GIANT -> {
                    giantTimer = 4.0f
                    tryUnlockTrophy("frenzy")
                    rings.add(ShockRing(playerX, playerZ, 4.6f, 0xFFC084FCL, 0.38f, 0.38f))
                    addText(playerX, 2.3f, playerZ, "GIANT MODE!", 0xFFC084FCL, 19f)
                    soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.7f)
                }
                PickupKind.RELIC -> {
                    val relicIds = ownedRelics.map { it.id }.toSet()
                    val evoTarget = weapons.firstOrNull { GameCatalog.canEvolve(it, ownedPassives, relicIds) }
                    if (evoTarget != null) {
                        evolveWeapon(evoTarget.type)
                        gold += 15
                        playerHp = min(stats.maxHp, playerHp + stats.maxHp * 0.15f)
                    } else {
                        val pool = GameCatalog.allRelics.filter { !hasRelic(it.id) }
                        if (pool.isNotEmpty()) {
                            grantRelic(pool.random(rng))
                        } else {
                            gold += 25
                            playerHp = min(stats.maxHp, playerHp + stats.maxHp * 0.22f)
                            addText(playerX, 2.3f, playerZ, "+25 GOLD & HP!", 0xFFFDE047L, 18f)
                            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.65f)
                        }
                    }
                }
            }
            pit.remove()
        } else if (pk.life <= 0f) {
            pit.remove()
        }
    }
}

fun GameEngine.updateEffects(dt: Float) {
    crates.forEach { if (it.hitFlash > 0f) it.hitFlash = (it.hitFlash - dt * 6f).coerceAtLeast(0f) }
    if (gateFlashTimer > 0f) gateFlashTimer = (gateFlashTimer - dt).coerceAtLeast(0f)
    val git = droppingGates.iterator()
    while (git.hasNext()) {
        val dg = git.next()
        dg.life -= dt
        if (dg.life <= 0f) git.remove()
    }
    val rit = rings.iterator()
    while (rit.hasNext()) {
        val r = rit.next()
        r.life -= dt
        if (r.life <= 0f) rit.remove()
    }
    val bit = bolts.iterator()
    while (bit.hasNext()) {
        val b = bit.next()
        b.life -= dt
        if (b.life <= 0f) bit.remove()
    }
    val ptit = particles.iterator()
    while (ptit.hasNext()) {
        val p = ptit.next()
        p.life -= dt
        p.vy -= 18f * dt
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.z += p.vz * dt
        if (p.life <= 0f) ptit.remove()
    }
    val tit = texts.iterator()
    while (tit.hasNext()) {
        val t = tit.next()
        t.life -= dt
        t.y += dt * 1.7f
        if (t.life <= 0f) tit.remove()
    }
}

fun GameEngine.spawnParticles(x: Float, y: Float, z: Float, colorHex: Long, count: Int) {
    if (particles.size > 140) return
    repeat(count) {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val sp = 2.5f + rng.nextFloat() * 4.5f
        val life = 0.28f + rng.nextFloat() * 0.22f
        particles.add(Particle(x, y, z, cos(a) * sp, 2f + rng.nextFloat() * 5f, sin(a) * sp, colorHex, life, life))
    }
}

fun GameEngine.addText(x: Float, y: Float, z: Float, text: String, colorHex: Long, sizePx: Float) {
    if (texts.size > 22) texts.removeAt(0)
    texts.add(FloatingText(x, y, z, text, colorHex, sizePx))
}

private fun normAngle(a: Float): Float {
    var r = a
    while (r > PI) r -= (2 * PI).toFloat()
    while (r < -PI) r += (2 * PI).toFloat()
    return r
}
