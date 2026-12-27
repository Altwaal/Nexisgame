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

fun GameEngine.spawnEnemy(def: MonsterDef) {
    var x = 0f
    var z = 0f
    var tries = 0
    do {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val d = 14f + rng.nextFloat() * 26f
        x = (playerX + cos(a) * d).coerceIn(-PlaygroundWorld.ARENA_HALF + 2f, PlaygroundWorld.ARENA_HALF - 2f)
        z = (playerZ + sin(a) * d).coerceIn(-PlaygroundWorld.ARENA_HALF + 2f, PlaygroundWorld.ARENA_HALF - 2f)
        tries++
    } while (PlaygroundWorld.hitsWall(x, z, 1.2f) && tries < 24)

    val hpMul = difficulty.hpMult * (1f + (wave - 1) * 0.12f)
    enemies.add(
        Enemy(
            id = allocId(),
            def = def,
            x = x,
            z = z,
            hp = def.hp * hpMul,
            maxHp = def.hp * hpMul,
            damage = def.damage * difficulty.hpMult,
            speed = def.speed * difficulty.spdMult,
            attackCd = 0.8f + rng.nextFloat() * 1.4f,
        )
    )
}

fun GameEngine.spawnBoss() {
    val tier = (wave / 5).coerceAtLeast(1)
    val hp = (260f + (tier - 1) * 130f) * difficulty.hpMult
    val bossDef = MonsterDef(
        id = "boss", name = "KING BLOB LV.$tier", minWave = 5, radius = 1.65f,
        bodyHex = 0xFF8B5CF6, hp = hp, speed = 2.4f, damage = 26f, xp = 120 + tier * 30, gold = 40 + tier * 10, shape = "boss"
    )
    enemies.add(
        Enemy(
            id = allocId(),
            def = bossDef,
            x = 0f,
            z = -30f,
            hp = hp,
            maxHp = hp,
            damage = 26f * difficulty.hpMult,
            speed = 2.4f * difficulty.spdMult,
            isBoss = true,
            attackCd = 2.2f,
        )
    )
    soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.8f)
    shakeMag = max(shakeMag, 0.55f)
    showToast("KING BLOB LV.$tier!")
}

fun GameEngine.updateWeapons(dt: Float) {
    val count = weapons.size
    if (count == 0) return
    for (i in 0 until count) {
        val w = weapons[i]
        w.swingProgress = (w.swingProgress - dt * 4.5f).coerceAtLeast(0f)
        w.timer -= dt
        val orbitAng = (i.toFloat() / count) * (2f * PI.toFloat()) + worldTime * 0.65f
        val range = w.type.range * stats.aoe
        val nearest = enemies.filter { !it.dead }.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
        w.aimAngle = if (nearest != null && hypot(nearest.x - playerX, nearest.z - playerZ) <= range + 2f) {
            atan2(nearest.x - playerX, nearest.z - playerZ)
        } else {
            playerFacing
        }
        if (w.timer <= 0f) {
            w.timer = (w.type.cd / stats.atkSpd).coerceAtLeast(0.08f)
            fireWeapon(w)
            w.swingProgress = 1f
        }
        @Suppress("UNUSED_VARIABLE")
        val unused = orbitAng
    }
}

private fun GameEngine.fireWeapon(w: WeaponInstance) {
    val def = w.type
    val dmg = def.dmg * stats.dmgMult * (1f + (w.rarity.tier - 1) * 0.35f)
    val kb = def.knockback * stats.knockbackMult
    val range = def.range * stats.aoe
    val aim = w.aimAngle

    when (def) {
        WeaponType.BAT -> {
            var hit = false
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                if (abs(normAngle(ang - aim)) < 1.25f) {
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
            rings.add(ShockRing(playerX + sin(aim) * 1.4f, playerZ + cos(aim) * 1.4f, range * 0.58f, def.accentHex, 0.2f, 0.2f))
        }
        WeaponType.SLINGSHOT -> {
            projectiles.add(
                Projectile(playerX, playerZ, sin(aim) * def.speed, cos(aim) * def.speed, dmg, kb, false, def.accentHex, range)
            )
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.34f)
        }
        WeaponType.AURA -> {
            rings.add(ShockRing(playerX, playerZ, range, def.accentHex, 0.32f, 0.32f))
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.36f)
        }
        WeaponType.BOOMERANG -> {
            projectiles.add(
                Projectile(
                    playerX, playerZ, sin(aim) * def.speed, cos(aim) * def.speed,
                    dmg, kb, false, def.accentHex, range, life = 3.2f, isBoomerang = true
                )
            )
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.38f)
        }
        WeaponType.SHOTGUN -> {
            for (i in 0 until 5) {
                val a = aim + (i - 2) * 0.19f
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, def.accentHex, range)
                )
            }
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.45f)
            shakeMag = max(shakeMag, 0.16f)
        }
        WeaponType.LIGHTNING -> {
            val targets = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < range + it.def.radius }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(3 + (w.rarity.tier - 1))
            if (targets.isNotEmpty()) {
                var prevX = playerX
                var prevZ = playerZ
                for (t in targets) {
                    hitEnemy(t, dmg, kb, atan2(t.x - playerX, t.z - playerZ))
                    bolts.add(LightningBolt(prevX, prevZ, t.x, t.z, 0xFF7DD3FCL))
                    prevX = t.x
                    prevZ = t.z
                }
                soundEngine.play(SoundEngine.Sfx.ZAP, 0.46f)
            }
        }
        WeaponType.FIREWAND -> {
            projectiles.add(
                Projectile(playerX, playerZ, sin(aim) * def.speed, cos(aim) * def.speed, dmg, kb, false, def.accentHex, range, isFireball = true)
            )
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
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.25f)
        }
    }
}

fun GameEngine.hitEnemy(e: Enemy, dmg: Float, kb: Float, ang: Float) {
    if (e.dead) return
    val isCrit = rng.nextFloat() < stats.critChance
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
    spawnParticles(e.x, e.def.radius, e.z, e.def.bodyHex, if (e.isBoss) 26 else 8)
    gems.add(Gem(e.x, e.z, GemKind.XP, e.def.xp, bobPhase = rng.nextFloat() * 6.28f))
    if (rng.nextFloat() < 0.52f + stats.luck) {
        gems.add(Gem(e.x + rng.nextFloat() - 0.5f, e.z + rng.nextFloat() - 0.5f, GemKind.GOLD, e.def.gold, bobPhase = rng.nextFloat() * 6.28f))
    }
    if (e.isBoss) {
        tryUnlockTrophy("wave5")
        pickups.add(WorldPickup(e.x, e.z, PickupKind.HEAL))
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
            pickups.add(WorldPickup(c.x, c.z, if (rng.nextFloat() < 0.5f) PickupKind.HEAL else PickupKind.MAGNET))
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
    val actual = (dmg * (1f - stats.armor)).coerceAtLeast(1f)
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

fun GameEngine.updateEnemies(dt: Float) {
    val it = enemies.iterator()
    val spawnedAdds = mutableListOf<MonsterDef>()
    while (it.hasNext()) {
        val e = it.next()
        if (e.dead) {
            it.remove()
            continue
        }
        if (e.flash > 0f) e.flash -= dt
        val d = hypot(playerX - e.x, playerZ - e.z).coerceAtLeast(0.001f)
        val ang = atan2(playerX - e.x, playerZ - e.z)
        e.facing = ang

        when {
            e.isBoss -> {
                if (d > 3.5f) {
                    e.vx += sin(ang) * e.speed * dt * 2.4f
                    e.vz += cos(ang) * e.speed * dt * 2.4f
                }
                e.attackCd -= dt
                if (e.attackCd <= 0f) {
                    e.attackCd = 2.9f
                    if (d < 7.8f) {
                        rings.add(ShockRing(e.x, e.z, 6.5f, 0xFFEF4444L, 0.42f, 0.42f))
                        spawnParticles(e.x, 1.2f, e.z, 0xFFEF4444L, 14)
                        shakeMag = max(shakeMag, 0.35f)
                        soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.65f)
                        if (d < 6.2f) damagePlayer(e.damage * 0.72f)
                    }
                    if (rng.nextFloat() < 0.5f && enemies.size < 28) {
                        spawnedAdds.add(GameCatalog.pickEnemyDef(wave, rng))
                    }
                }
            }
            e.def.ranged -> {
                val moveDir = when {
                    d < 6f -> -1f
                    d > 9.5f -> 1f
                    else -> 0f
                }
                e.vx += sin(ang) * e.speed * moveDir * dt * 2.4f
                e.vz += cos(ang) * e.speed * moveDir * dt * 2.4f
                e.attackCd -= dt
                if (e.attackCd <= 0f && d < 14f) {
                    e.attackCd = 1.6f + rng.nextFloat() * 0.8f
                    projectiles.add(
                        Projectile(e.x, e.z, sin(ang) * 9.5f, cos(ang) * 9.5f, e.damage * 0.8f, 0f, true, 0xFFE879F9L, 26f, life = 2.6f)
                    )
                    soundEngine.play(SoundEngine.Sfx.SHOOT, 0.25f)
                }
            }
            else -> {
                e.vx += sin(ang) * e.speed * dt * 3.2f
                e.vz += cos(ang) * e.speed * dt * 3.2f
            }
        }

        val maxV = e.speed * if (e.isBoss) 1.5f else 1.75f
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
        e.walkPhase += dt * (e.speed + 4f)

        if (d < e.def.radius + playerR + 0.12f && hurtTimer <= 0f && jumpTimer <= 0f) {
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
    val git = gems.iterator()
    while (git.hasNext()) {
        val g = git.next()
        g.life -= dt
        g.bobPhase += dt * 4f
        val d = hypot(playerX - g.x, playerZ - g.z).coerceAtLeast(0.01f)
        if (d < stats.magnet) {
            val pull = 13.5f * dt
            g.x += (playerX - g.x) / d * pull
            g.z += (playerZ - g.z) / d * pull
        }
        if (d < 1.0f) {
            if (g.kind == GemKind.XP) {
                xp += g.value * stats.xpMult
                while (xp >= xpToNext) {
                    xp -= xpToNext
                    level++
                    xpToNext = xpToNext * 1.32f + 8f
                    pendingLevels++
                    soundEngine.play(SoundEngine.Sfx.LEVEL_UP, 0.7f)
                }
            } else {
                val gv = (g.value * stats.goldMult).toInt().coerceAtLeast(1)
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
