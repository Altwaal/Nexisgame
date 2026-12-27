package com.example.game

import com.example.audio.SoundEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private fun GameEngine.pickRingSpawnPos(minDist: Float, maxDist: Float, radius: Float): Pair<Float, Float> {
    var x = playerX
    var z = playerZ
    var tries = 0
    do {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val d = minDist + rng.nextFloat() * (maxDist - minDist)
        x = (playerX + cos(a) * d).coerceIn(-PlaygroundWorld.ARENA_HALF + 2.5f, PlaygroundWorld.ARENA_HALF - 2.5f)
        z = (playerZ + sin(a) * d).coerceIn(-PlaygroundWorld.ARENA_HALF + 2.5f, PlaygroundWorld.ARENA_HALF - 2.5f)
        tries++
    } while (PlaygroundWorld.hitsWall(x, z, radius) && tries < 24)
    return x to z
}

private fun GameEngine.randomPowerPickupKind(): PickupKind {
    val roll = rng.nextFloat()
    return when {
        roll < 0.25f -> PickupKind.HEAL
        roll < 0.45f -> PickupKind.MAGNET
        roll < 0.65f -> PickupKind.FRENZY
        roll < 0.83f -> PickupKind.FREEZE
        else -> PickupKind.GIANT
    }
}

fun GameEngine.spawnEnemy(def: MonsterDef, forceElite: Boolean = false) {
    val (x, z) = pickRingSpawnPos(15f, 38f, 1.2f)

    val waveIdx = (wave - 1).coerceAtLeast(0)
    val timeScale = 1f + (runElapsedTime / 120f) * 0.28f
    val intraWave = 1f + currentWaveProgress() * 0.18f

    var hpMul = difficulty.hpMult * (1f + waveIdx * 0.24f) * (1.06f.pow(waveIdx)) * timeScale * intraWave
    var dmgMul = difficulty.hpMult * (1f + waveIdx * 0.14f + (runElapsedTime / 150f) * 0.20f)
    var spdMul = difficulty.spdMult * (1f + waveIdx * 0.055f + currentWaveProgress() * 0.06f).coerceAtMost(1.85f)

    val eliteChance = when {
        wave >= 3 -> ((wave - 2) * 0.07f).coerceAtMost(0.45f)
        difficulty == Difficulty.CHAOS && wave >= 2 -> 0.12f
        else -> 0f
    }
    val isElite = forceElite || rng.nextFloat() < eliteChance
    if (isElite) {
        hpMul *= 1.9f
        dmgMul *= 1.35f
        spdMul *= 1.18f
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
            attackCd = (0.7f + rng.nextFloat() * 1.2f) * (1f - waveIdx * 0.04f).coerceAtLeast(0.5f),
        )
    )
}

fun GameEngine.triggerMidWaveEvent() {
    when (rng.nextInt(3)) {
        0 -> {
            // Golden Loot Goblin
            val (gx, gz) = pickRingSpawnPos(12f, 20f, 1.0f)
            val hp = (115f + wave * 42f) * difficulty.hpMult
            val spd = (7.2f + (wave * 0.16f).coerceAtMost(2.0f)) * difficulty.spdMult
            val gobDef = MonsterDef(
                id = "goblin",
                name = "Golden Goblin",
                minWave = 1,
                radius = 0.88f,
                bodyHex = 0xFFFFD43B,
                hp = hp,
                speed = spd,
                damage = 6f,
                xp = 65 + wave * 12,
                gold = 55 + wave * 14,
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
            // Meteor Supply Drop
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
            // Swarm Rush
            val pack = (6 + wave).coerceAtMost(14)
            repeat(pack) {
                if (enemies.size < maxActiveEnemies() + 8) {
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
    val hp = (320f + (tier - 1) * 240f) * (1.15f.pow((tier - 1).coerceAtLeast(0))) * difficulty.hpMult
    val dmg = (26f + (tier - 1) * 9f) * difficulty.hpMult
    val baseSpd = (2.6f + (tier - 1) * 0.35f).coerceAtMost(4.5f) * difficulty.spdMult

    val (id, title, bodyHex, radius, spdScale) = when ((tier - 1) % 4) {
        1 -> listOf("boss_wyrm", "INFERNO WYRM LV.$tier", 0xFFFF5722L, 1.65f, 1.22f)
        2 -> listOf("boss_titan", "FROST TITAN LV.$tier", 0xFF38BDF8L, 1.88f, 0.92f)
        3 -> listOf("boss_overlord", "CYBER OVERLORD LV.$tier", 0xFFEC4899L, 1.72f, 1.12f)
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
        xp = 120 + tier * 40,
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
            attackCd = (2.3f - (tier - 1) * 0.15f).coerceAtLeast(1.4f),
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
    for (i in 0 until count) {
        val w = weapons[i]
        w.swingProgress = (w.swingProgress - dt * 4.5f).coerceAtLeast(0f)
        w.timer -= dt
        val range = w.type.range * aoe
        val nearest = enemies.filter { !it.dead }.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
        w.aimAngle = if (nearest != null && hypot(nearest.x - playerX, nearest.z - playerZ) <= range + 2f) {
            atan2(nearest.x - playerX, nearest.z - playerZ)
        } else {
            playerFacing
        }
        if (w.timer <= 0f) {
            w.timer = (w.type.cd * w.rarity.cooldownMult / atkSpd).coerceAtLeast(0.07f)
            fireWeapon(w)
            w.swingProgress = 1f
        }
    }
}

private fun GameEngine.fireWeapon(w: WeaponInstance) {
    val def = w.type
    val isEvo = w.rarity == Rarity.AWAKENED
    val dmg = def.dmg * effectiveDmgMult() * w.rarity.damageMult
    val kb = def.knockback * effectiveKnockback()
    val range = def.range * effectiveAoe() * if (isEvo) 1.18f else 1f
    val aim = w.aimAngle

    when (def) {
        WeaponType.BAT -> {
            var hit = false
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                if (isEvo || abs(normAngle(ang - aim)) < 1.25f) {
                    hitEnemy(e, dmg, kb, ang)
                    hit = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            if (hit) {
                soundEngine.play(SoundEngine.Sfx.BONK, 0.55f)
                shakeMag = max(shakeMag, 0.14f)
            }
            if (isEvo) {
                rings.add(ShockRing(playerX, playerZ, range, 0xFFFF4D6DL, 0.28f, 0.28f))
            } else {
                rings.add(ShockRing(playerX + sin(aim) * 1.4f, playerZ + cos(aim) * 1.4f, range * 0.58f, def.accentHex, 0.2f, 0.2f))
            }
        }

        WeaponType.SLINGSHOT -> {
            val offsets = if (isEvo) listOf(-0.14f, 0f, 0.14f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range)
                )
            }
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.34f)
        }

        WeaponType.AURA -> {
            rings.add(ShockRing(playerX, playerZ, range, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.32f, 0.32f))
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    if (isEvo) e.freezeTimer = max(e.freezeTimer, 0.45f)
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.36f)
        }

        WeaponType.BOOMERANG -> {
            val offsets = if (isEvo) listOf(-0.24f, 0.24f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(
                        playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed,
                        dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, life = 3.2f, isBoomerang = true
                    )
                )
            }
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.38f)
        }

        WeaponType.SHOTGUN -> {
            val halfSpan = if (isEvo) 4 else 2
            val step = if (isEvo) 0.14f else 0.19f
            for (i in -halfSpan..halfSpan) {
                val a = aim + i * step
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range)
                )
            }
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.45f)
            shakeMag = max(shakeMag, 0.16f)
        }

        WeaponType.LIGHTNING -> {
            val chainCap = if (isEvo) 8 else 3 + (w.rarity.tier - 1)
            val targets = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < range + it.def.radius }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(chainCap)
            if (targets.isNotEmpty()) {
                var prevX = playerX
                var prevZ = playerZ
                for (t in targets) {
                    hitEnemy(t, dmg, kb, atan2(t.x - playerX, t.z - playerZ))
                    bolts.add(LightningBolt(prevX, prevZ, t.x, t.z, if (isEvo) 0xFFFF4D6DL else 0xFF7DD3FCL))
                    prevX = t.x
                    prevZ = t.z
                }
                soundEngine.play(SoundEngine.Sfx.ZAP, 0.46f)
            }
        }

        WeaponType.FIREWAND -> {
            val offsets = if (isEvo) listOf(-0.22f, 0f, 0.22f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, isFireball = true)
                )
            }
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.44f)
        }

        WeaponType.SAW -> {
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            if (isEvo) {
                for (k in 0 until 4) {
                    val a = worldTime * 2.5f + k * (PI.toFloat() / 2f)
                    projectiles.add(
                        Projectile(playerX, playerZ, sin(a) * 14f, cos(a) * 14f, dmg * 0.85f, kb, false, 0xFFFF4D6DL, 8.5f, life = 0.65f)
                    )
                }
            }
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.25f)
        }
    }
}

fun GameEngine.hitEnemy(e: Enemy, dmg: Float, kb: Float, ang: Float) {
    if (e.dead) return
    val isCrit = rng.nextFloat() < effectiveCritChance()
    var finalDmg = if (isCrit) dmg * stats.critDmg else dmg
    if (e.def.armored) finalDmg *= 0.72f
    e.hp -= finalDmg
    e.flash = 0.13f

    val kbScale = if (e.isBoss) 0.28f else 1f
    e.vx += sin(ang) * kb * kbScale
    e.vz += cos(ang) * kb * kbScale

    if (stats.lifeSteal > 0f) {
        playerHp = min(stats.maxHp, playerHp + finalDmg * stats.lifeSteal)
    }

    if (e.isGoblin && e.hp > 0f) {
        gems.add(Gem(e.x + rng.nextFloat() - 0.5f, e.z + rng.nextFloat() - 0.5f, GemKind.GOLD, 4 + wave, bobPhase = rng.nextFloat() * 6.28f))
    }

    addText(e.x, e.def.radius * 2.1f, e.z, "${finalDmg.toInt()}" + if (isCrit) "!" else "", if (isCrit) 0xFFFFE066L else 0xFFFFFFFFL, if (isCrit) 20f else 15f)
    combo++
    if (combo > maxCombo) maxCombo = combo
    comboTimer = 2.8f
    if (combo >= 25) tryUnlockTrophy("combo25")
    if (isCrit) {
        hitstopTimer = max(hitstopTimer, 0.018f)
        soundEngine.play(SoundEngine.Sfx.BONK, 0.48f)
    }
    if (e.hp <= 0f) killEnemy(e)
}

private fun GameEngine.killEnemy(e: Enemy) {
    if (e.dead) return
    e.dead = true
    kills++
    soundEngine.play(SoundEngine.Sfx.BONK, 0.52f)
    val burstColor = when {
        e.isGoblin -> 0xFFFFD43BL
        e.isElite -> 0xFFFF4D6DL
        else -> e.def.bodyHex
    }
    spawnParticles(e.x, e.def.radius, e.z, burstColor, if (e.isBoss) 26 else if (e.isElite || e.isGoblin) 16 else 8)
    val rewardScale = if (e.isElite) 2 else 1
    gems.add(Gem(e.x, e.z, GemKind.XP, e.def.xp * rewardScale, bobPhase = rng.nextFloat() * 6.28f))
    if (e.isGoblin || e.isElite || rng.nextFloat() < 0.52f + stats.luck) {
        gems.add(Gem(e.x + rng.nextFloat() - 0.5f, e.z + rng.nextFloat() - 0.5f, GemKind.GOLD, e.def.gold * rewardScale, bobPhase = rng.nextFloat() * 6.28f))
    }
    if (e.isGoblin) {
        tryUnlockTrophy("goblin")
        repeat(5) {
            gems.add(Gem(e.x + rng.nextFloat() * 2.2f - 1.1f, e.z + rng.nextFloat() * 2.2f - 1.1f, GemKind.GOLD, 8 + wave))
        }
        pickups.add(WorldPickup(e.x, e.z, listOf(PickupKind.FRENZY, PickupKind.FREEZE, PickupKind.GIANT).random(rng)))
        showToast("GOBLIN JACKPOT!")
    } else if (e.isElite && rng.nextFloat() < 0.28f) {
        pickups.add(WorldPickup(e.x, e.z, randomPowerPickupKind()))
    }
    if (e.isBoss) {
        tryUnlockTrophy("wave5")
        pickups.add(WorldPickup(e.x, e.z, PickupKind.HEAL))
        pickups.add(WorldPickup(e.x + 1.4f, e.z, randomPowerPickupKind()))
        repeat(5) {
            gems.add(Gem(e.x + rng.nextFloat() * 2.4f - 1.2f, e.z + rng.nextFloat() * 2.4f - 1.2f, GemKind.GOLD, 12))
        }
        shakeMag = 0.6f
        showToast("${e.def.name} defeated!")
    }
    if (kills == 1) tryUnlockTrophy("first")
    if (gold >= 120) tryUnlockTrophy("rich")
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
            pickups.add(WorldPickup(c.x, c.z, randomPowerPickupKind()))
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
    addText(playerX, 2.3f, playerZ, "-${actual.toInt()}", 0xFFFF5E7EL, 19f)
    spawnParticles(playerX, 1.2f, playerZ, 0xFFFF5E7EL, 7)
    if (playerHp <= 0f) {
        playerHp = 0f
        endRun()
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
    val rangedCdScale = (1f - waveIdx * 0.045f).coerceAtLeast(0.48f)
    val projSpd = 9.5f * (1f + waveIdx * 0.055f).coerceAtMost(1.75f)
    val bossTier = (wave / 5).coerceAtLeast(1)

    while (it.hasNext()) {
        val e = it.next()
        if (e.dead) {
            it.remove()
            continue
        }
        if (e.flash > 0f) e.flash -= dt

        // Biome hazard interactions
        val enemyBiome = PlaygroundWorld.currentBiomeName(e.x, e.z)
        if (!e.isBoss && enemyBiome == "Lava Foundry") {
            e.burnTimer += dt
            if (e.burnTimer >= 0.85f) {
                e.burnTimer = 0f
                val burnDmg = 4.5f + wave * 1.4f
                e.hp -= burnDmg
                addText(e.x, e.def.radius * 1.8f, e.z, "${burnDmg.toInt()}", 0xFFFF6B35L, 12f)
                spawnParticles(e.x, 0.6f, e.z, 0xFFFF6B35L, 3)
                if (e.hp <= 0f) {
                    killEnemy(e)
                    it.remove()
                    continue
                }
            }
        }

        // Frozen monsters pause AI & attacks
        if (e.freezeTimer > 0f) {
            e.freezeTimer -= dt
            e.vx *= 0.84f
            e.vz *= 0.84f
            val res = PlaygroundWorld.resolveWalls(e.x + e.vx * dt, e.z + e.vz * dt, e.def.radius)
            e.x = res.first
            e.z = res.second
            continue
        }

        var d = hypot(playerX - e.x, playerZ - e.z).coerceAtLeast(0.001f)
        // In the expanded 180x180 arena, bring stray non-boss monsters back near the action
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
        val chillMult = if (enemyBiome == "Frost Garden") 0.72f else 1f
        val effSpeed = e.speed * chillMult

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
                if (e.attackCd <= 0f) {
                    e.attackCd = (2.8f - (bossTier - 1) * 0.25f).coerceAtLeast(1.65f)
                    if (d < 9.5f) {
                        dangerZones.add(
                            DangerZone(
                                x = e.x,
                                z = e.z,
                                radius = 6.6f,
                                damage = e.damage * 0.80f,
                                colorHex = e.def.bodyHex,
                                life = 1.05f,
                                maxLife = 1.05f,
                            )
                        )
                        addText(e.x, e.def.radius * 2.3f, e.z, "DANGER!", 0xFFFF4D6DL, 17f)
                    }
                    when (e.def.id) {
                        "boss_wyrm" -> {
                            val boltsCount = (6 + bossTier * 2).coerceAtMost(12)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + worldTime
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd, cos(ba) * projSpd, e.damage * 0.60f, 0f, true, 0xFFFF5722L, 28f, life = 2.8f, isFireball = true)
                                )
                            }
                        }
                        "boss_titan" -> {
                            val shards = (8 + bossTier * 2).coerceAtMost(14)
                            for (b in 0 until shards) {
                                val ba = (b.toFloat() / shards) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd * 0.92f, cos(ba) * projSpd * 0.92f, e.damage * 0.58f, 0f, true, 0xFF38BDF8L, 28f, life = 2.8f)
                                )
                            }
                        }
                        "boss_overlord" -> {
                            dangerZones.add(DangerZone(playerX, playerZ, 3.8f, e.damage * 0.68f, 0xFFEC4899L, 1.15f, 1.15f))
                            val boltsCount = (6 + bossTier * 2).coerceAtMost(12)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd * 1.1f, cos(ba) * projSpd * 1.1f, e.damage * 0.60f, 0f, true, 0xFFEC4899L, 28f, life = 2.6f)
                                )
                            }
                        }
                        else -> if (bossTier >= 2) {
                            val boltsCount = (6 + bossTier * 2).coerceAtMost(14)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd, cos(ba) * projSpd, e.damage * 0.62f, 0f, true, 0xFFEF4444L, 28f, life = 2.8f)
                                )
                            }
                        }
                    }
                    val addCap = maxActiveEnemies()
                    if (enemies.size < addCap) {
                        val addCount = (1 + bossTier / 2).coerceAtMost(3)
                        repeat(addCount) {
                            if (rng.nextFloat() < 0.75f) {
                                spawnedAdds.add(GameCatalog.pickEnemyDef(wave, rng))
                            }
                        }
                    }
                }
            }

            e.def.ranged -> {
                val moveDir = when {
                    d < 6f -> -1f
                    d > 9.5f -> 1f
                    else -> 0f
                }
                e.vx += sin(ang) * effSpeed * moveDir * dt * 2.4f
                e.vz += cos(ang) * effSpeed * moveDir * dt * 2.4f
                e.attackCd -= dt
                if (e.attackCd <= 0f && d < 16f) {
                    e.attackCd = (1.6f + rng.nextFloat() * 0.8f) * rangedCdScale
                    projectiles.add(
                        Projectile(e.x, e.z, sin(ang) * projSpd, cos(ang) * projSpd, e.damage * 0.8f, 0f, true, 0xFFE879F9L, 28f, life = 2.6f)
                    )
                    soundEngine.play(SoundEngine.Sfx.SHOOT, 0.25f)
                }
            }

            else -> {
                e.vx += sin(ang) * effSpeed * dt * 3.2f
                e.vz += cos(ang) * effSpeed * dt * 3.2f
            }
        }

        val maxV = effSpeed * if (e.isBoss) 1.5f else 1.75f
        val vm = hypot(e.vx, e.vz)
        if (vm > maxV) {
            e.vx = e.vx / vm * maxV
            e.vz = e.vz / vm * maxV
        }
        e.vx *= 0.88f
        e.vz *= 0.88f
        val res = PlaygroundWorld.resolveWalls(e.x + e.vx * dt, e.z + e.vz * dt, e.def.radius)
        e.x = res.first
        e.z = res.second
        e.walkPhase += dt * (effSpeed + 4f)

        if (!e.isGoblin && d < e.def.radius + playerR + 0.12f && hurtTimer <= 0f && jumpTimer <= 0f) {
            damagePlayer(e.damage)
            if (e.def.explodes) {
                rings.add(ShockRing(e.x, e.z, 3.6f, 0xFFFF6B35L, 0.36f, 0.36f))
                spawnParticles(e.x, 1.0f, e.z, 0xFFFF6B35L, 14)
                shakeMag = max(shakeMag, 0.3f)
                soundEngine.play(SoundEngine.Sfx.FIRE, 0.65f)
                for (o in enemies.toList()) {
                    if (o !== e && !o.dead && hypot(o.x - e.x, o.z - e.z) < 3.6f) {
                        hitEnemy(o, 22f, 9f, atan2(o.x - e.x, o.z - e.z))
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
                if (pr.distTraveled > pr.range * 0.72f) pr.returning = true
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
            if (pr.life <= 0f || pr.distTraveled > pr.range || PlaygroundWorld.hitsWall(pr.x, pr.z, 0.32f)) dead = true
        }

        if (pr.isEnemy) {
            if (!dead && jumpTimer <= 0f && hypot(pr.x - playerX, pr.z - playerZ) < playerR + 0.35f) {
                damagePlayer(pr.damage)
                dead = true
            }
        } else if (!dead) {
            for (e in enemies.toList()) {
                if (e.dead || e.id in pr.hitIds) continue
                if (hypot(pr.x - e.x, pr.z - e.z) < e.def.radius + 0.4f) {
                    pr.hitIds.add(e.id)
                    hitEnemy(e, pr.damage, pr.knockback, atan2(pr.vx, pr.vz))
                    if (pr.isFireball) {
                        rings.add(ShockRing(pr.x, pr.z, 3.4f, 0xFFFF5722L, 0.3f, 0.3f))
                        spawnParticles(pr.x, 1.0f, pr.z, 0xFFFF5722L, 10)
                        for (o in enemies.toList()) {
                            if (!o.dead && o !== e && hypot(o.x - pr.x, o.z - pr.z) < 3.4f) {
                                hitEnemy(o, pr.damage * 0.6f, pr.knockback * 0.6f, atan2(o.x - pr.x, o.z - pr.z))
                            }
                        }
                        dead = true
                    } else if (!pr.isBoomerang) {
                        dead = true
                    }
                    break
                }
            }
            if (!dead) {
                for (c in crates.toList()) {
                    if (hypot(pr.x - c.x, pr.z - c.z) < 1.05f) {
                        damageCrate(c, pr.damage)
                        if (!pr.isBoomerang) dead = true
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
            val pull = 14.5f * dt
            g.x += (playerX - g.x) / d * pull
            g.z += (playerZ - g.z) / d * pull
        }
        if (d < 1.0f) {
            if (g.kind == GemKind.XP) {
                xp += g.value * xpMul
                while (xp >= xpToNext) {
                    xp -= xpToNext
                    level++
                    xpToNext = xpToNext * 1.32f + 8f
                    pendingLevels++
                    soundEngine.play(SoundEngine.Sfx.LEVEL_UP, 0.7f)
                }
            } else {
                val gv = (g.value * goldMul).toInt().coerceAtLeast(1)
                gold += gv
                addText(playerX, 2.0f, playerZ, "+$gv", 0xFFFFBE2EL, 14f)
                if (gold >= 120) tryUnlockTrophy("rich")
            }
            soundEngine.play(SoundEngine.Sfx.PICKUP, 0.3f)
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
                    playerHp = min(stats.maxHp, playerHp + stats.maxHp * 0.3f)
                    addText(playerX, 2.3f, playerZ, "+HP", 0xFF2ED573L, 19f)
                    soundEngine.play(SoundEngine.Sfx.HEAL, 0.58f)
                }
                PickupKind.MAGNET -> {
                    gems.forEach { gm -> gm.x = playerX; gm.z = playerZ }
                    addText(playerX, 2.3f, playerZ, "MAGNET!", 0xFF38BDF8L, 19f)
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.58f)
                }
                PickupKind.FRENZY -> {
                    frenzyTimer = 8.0f
                    tryUnlockTrophy("frenzy")
                    rings.add(ShockRing(playerX, playerZ, 4.5f, 0xFFF59E0BL, 0.4f, 0.4f))
                    addText(playerX, 2.3f, playerZ, "FRENZY!", 0xFFF59E0BL, 20f)
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.65f)
                }
                PickupKind.FREEZE -> {
                    globalFreezeTimer = 4.5f
                    enemies.forEach { e ->
                        if (!e.dead) e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 2.2f else 4.5f)
                    }
                    rings.add(ShockRing(playerX, playerZ, 12f, 0xFF38BDF8L, 0.55f, 0.55f))
                    addText(playerX, 2.3f, playerZ, "FREEZE ALL!", 0xFF38BDF8L, 20f)
                    soundEngine.play(SoundEngine.Sfx.ZAP, 0.7f)
                }
                PickupKind.GIANT -> {
                    giantTimer = 8.0f
                    tryUnlockTrophy("frenzy")
                    rings.add(ShockRing(playerX, playerZ, 5.0f, 0xFFC084FCL, 0.4f, 0.4f))
                    addText(playerX, 2.3f, playerZ, "GIANT MODE!", 0xFFC084FCL, 20f)
                    soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.7f)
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
    if (texts.size > 26) texts.removeAt(0)
    texts.add(FloatingText(x, y, z, text, colorHex, sizePx))
}

private fun normAngle(a: Float): Float {
    var r = a
    while (r > PI) r -= (2 * PI).toFloat()
    while (r < -PI) r += (2 * PI).toFloat()
    return r
}
