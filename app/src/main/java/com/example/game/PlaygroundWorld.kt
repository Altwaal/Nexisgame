package com.example.game

import kotlin.math.abs
import kotlin.math.sqrt

data class RoomWall(val x: Float, val z: Float, val w: Float, val d: Float)

data class BiomePad(
    val name: String,
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val floorHex: Long,
    val borderHex: Long,
    val perkDesc: String,
)

data class RoomCenter(val x: Float, val z: Float)
data class JumpPad(val x: Float, val z: Float)
data class Campfire(val x: Float, val z: Float, val r: Float = 3.5f)
data class Teleporter(
    val fromX: Float,
    val fromZ: Float,
    val toX: Float,
    val toZ: Float,
    val colorHex: Long,
)

/**
 * Spacious 180x180 multi-room, multi-biome layout for Nexi's Playground.
 */
object PlaygroundWorld {
    const val ARENA_HALF = 90f
    const val UNIT = 26f // Render scale: 1 world unit -> 26 canvas px

    val roomWalls = listOf(
        // Inner Courtyard walls (±24) with wide N/S/E/W gateways
        RoomWall(-20f, -24f, 24f, 1.8f),
        RoomWall(20f, -24f, 24f, 1.8f),
        RoomWall(-20f, 24f, 24f, 1.8f),
        RoomWall(20f, 24f, 24f, 1.8f),
        RoomWall(-24f, -16f, 1.8f, 14f),
        RoomWall(-24f, 16f, 1.8f, 14f),
        RoomWall(24f, -16f, 1.8f, 14f),
        RoomWall(24f, 16f, 1.8f, 14f),
        // Outer Biome divider walls (±30)
        RoomWall(-30f, -58f, 1.8f, 32f),
        RoomWall(30f, -58f, 1.8f, 32f),
        RoomWall(-30f, 58f, 1.8f, 32f),
        RoomWall(30f, 58f, 1.8f, 32f),
        RoomWall(-58f, -30f, 32f, 1.8f),
        RoomWall(-58f, 30f, 32f, 1.8f),
        RoomWall(58f, -30f, 32f, 1.8f),
        RoomWall(58f, 30f, 32f, 1.8f),
    )

    val biomePads = listOf(
        BiomePad("Lava Foundry", -58f, -58f, 52f, 52f, 0xFF4B1D1D, 0xFFFF6B35, "+22% DMG • Burns Foes"),
        BiomePad("Frost Garden", 58f, -58f, 52f, 52f, 0xFF163349, 0xFF38BDF8, "Chills Foes -28% SPD"),
        BiomePad("Neon Arcade", -58f, 58f, 52f, 52f, 0xFF2E1A47, 0xFFC084FC, "+22% ATK SPD • Fast CD"),
        BiomePad("Mossy Ruins", 58f, 58f, 52f, 52f, 0xFF16382B, 0xFF2ED573, "+2.2 HP/s Regen"),
        BiomePad("Crystal Cavern", -58f, 0f, 52f, 56f, 0xFF241C42, 0xFFEB59D9, "+20% Crit Chance"),
        BiomePad("Desert Oasis", 58f, 0f, 52f, 56f, 0xFF5C4526, 0xFFFAC740, "+35% Gold & XP"),
        BiomePad("North Citadel", 0f, -58f, 56f, 52f, 0xFF2E364D, 0xFFFAD152, "+20% Armor & KB"),
        BiomePad("Campfire Vault", 0f, 58f, 56f, 52f, 0xFF332921, 0xFFF59438, "+16% Speed & Magnet"),
    )

    val roomCenters = listOf(
        RoomCenter(-58f, -58f), RoomCenter(58f, -58f),
        RoomCenter(-58f, 58f), RoomCenter(58f, 58f),
        RoomCenter(-58f, 0f), RoomCenter(58f, 0f),
        RoomCenter(0f, -58f), RoomCenter(0f, 58f),
    )

    val jumpPads = listOf(
        JumpPad(0f, -24f), JumpPad(0f, 24f),
        JumpPad(-24f, 0f), JumpPad(24f, 0f),
        JumpPad(-30f, -58f), JumpPad(30f, -58f),
        JumpPad(-30f, 58f), JumpPad(30f, 58f),
        JumpPad(-58f, -30f), JumpPad(58f, -30f),
        JumpPad(-58f, 30f), JumpPad(58f, 30f),
    )

    val campfires = listOf(
        Campfire(0f, 58f, 4.2f),
        Campfire(58f, 0f, 4.2f),
        Campfire(58f, 58f, 3.8f),
    )

    val teleporters = listOf(
        Teleporter(-76f, 0f, 76f, 0f, 0xFFF259E6),
        Teleporter(76f, 0f, -76f, 0f, 0xFF40EBE0),
        Teleporter(0f, -76f, 0f, 76f, 0xFFFACC15),
        Teleporter(0f, 76f, 0f, -76f, 0xFF34D399),
    )

    fun currentBiomePad(x: Float, z: Float): BiomePad? {
        for (b in biomePads) {
            if (abs(x - b.x) < b.w / 2f && abs(z - b.z) < b.d / 2f) return b
        }
        return null
    }

    fun currentBiomeName(x: Float, z: Float): String {
        currentBiomePad(x, z)?.let { return it.name }
        return when {
            z < -18f -> "North Hall"
            z > 18f -> "South Plaza"
            else -> "Center Courtyard"
        }
    }

    fun currentBiomePerk(x: Float, z: Float): String =
        currentBiomePad(x, z)?.perkDesc ?: "Open Hub"

    fun resolveWalls(x: Float, z: Float, r: Float): Pair<Float, Float> {
        var nx = x.coerceIn(-ARENA_HALF + r, ARENA_HALF - r)
        var nz = z.coerceIn(-ARENA_HALF + r, ARENA_HALF - r)
        for (w in roomWalls) {
            val hw = w.w / 2f
            val hd = w.d / 2f
            val cx = nx.coerceIn(w.x - hw, w.x + hw)
            val cz = nz.coerceIn(w.z - hd, w.z + hd)
            val dx = nx - cx
            val dz = nz - cz
            val dSq = dx * dx + dz * dz
            if (dSq < r * r) {
                val d = sqrt(dSq)
                if (d > 0.0001f) {
                    val push = r - d
                    nx += (dx / d) * push
                    nz += (dz / d) * push
                } else {
                    val px = hw + r - abs(nx - w.x)
                    val pz = hd + r - abs(nz - w.z)
                    if (px < pz) nx += if (nx < w.x) -px else px
                    else nz += if (nz < w.z) -pz else pz
                }
            }
        }
        return nx to nz
    }

    fun hitsWall(x: Float, z: Float, r: Float): Boolean {
        if (abs(x) > ARENA_HALF - r || abs(z) > ARENA_HALF - r) return true
        for (w in roomWalls) {
            val hw = w.w / 2f
            val hd = w.d / 2f
            val cx = x.coerceIn(w.x - hw, w.x + hw)
            val cz = z.coerceIn(w.z - hd, w.z + hd)
            val dx = x - cx
            val dz = z - cz
            if (dx * dx + dz * dz < r * r) return true
        }
        return false
    }
}
