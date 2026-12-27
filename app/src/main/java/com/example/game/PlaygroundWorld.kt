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
 * Exact 100x100 multi-room, multi-biome layout for Nexi's Playground.
 */
object PlaygroundWorld {
    const val ARENA_HALF = 50f
    const val UNIT = 26f // Render scale: 1 world unit -> 26 canvas px

    val roomWalls = listOf(
        RoomWall(-14f, -16f, 18f, 1.6f),
        RoomWall(14f, -16f, 18f, 1.6f),
        RoomWall(-14f, 16f, 18f, 1.6f),
        RoomWall(14f, 16f, 18f, 1.6f),
        RoomWall(-16f, -11f, 1.6f, 11f),
        RoomWall(-16f, 11f, 1.6f, 11f),
        RoomWall(16f, -11f, 1.6f, 11f),
        RoomWall(16f, 11f, 1.6f, 11f),
        RoomWall(-18f, -33f, 1.6f, 16f),
        RoomWall(18f, -33f, 1.6f, 16f),
        RoomWall(-18f, 33f, 1.6f, 16f),
        RoomWall(18f, 33f, 1.6f, 16f),
        RoomWall(-34f, -18f, 16f, 1.6f),
        RoomWall(-34f, 18f, 16f, 1.6f),
        RoomWall(34f, -18f, 16f, 1.6f),
        RoomWall(34f, 18f, 16f, 1.6f),
    )

    val biomePads = listOf(
        BiomePad("Lava Foundry", -34f, -34f, 28f, 28f, 0xFF4B1D1D, 0xFFFF6B35),
        BiomePad("Frost Garden", 34f, -34f, 28f, 28f, 0xFF163349, 0xFF38BDF8),
        BiomePad("Neon Arcade", -34f, 34f, 28f, 28f, 0xFF2E1A47, 0xFFC084FC),
        BiomePad("Mossy Ruins", 34f, 34f, 28f, 28f, 0xFF16382B, 0xFF2ED573),
        BiomePad("Crystal Cavern", -34f, 0f, 28f, 32f, 0xFF241C42, 0xFFEB59D9),
        BiomePad("Desert Oasis", 34f, 0f, 28f, 32f, 0xFF5C4526, 0xFFFAC740),
        BiomePad("North Citadel", 0f, -34f, 32f, 28f, 0xFF2E364D, 0xFFFAD152),
        BiomePad("Campfire Vault", 0f, 34f, 32f, 28f, 0xFF332921, 0xFFF59438),
    )

    val roomCenters = listOf(
        RoomCenter(-34f, -34f), RoomCenter(34f, -34f),
        RoomCenter(-34f, 34f), RoomCenter(34f, 34f),
        RoomCenter(-34f, 0f), RoomCenter(34f, 0f),
        RoomCenter(0f, -34f), RoomCenter(0f, 34f),
    )

    val jumpPads = listOf(
        JumpPad(0f, -16f), JumpPad(0f, 16f),
        JumpPad(-16f, 0f), JumpPad(16f, 0f),
        JumpPad(-18f, -34f), JumpPad(18f, -34f),
        JumpPad(-18f, 34f), JumpPad(18f, 34f),
    )

    val campfires = listOf(
        Campfire(0f, 34f, 3.5f),
        Campfire(34f, 0f, 3.5f),
    )

    val teleporters = listOf(
        Teleporter(-42f, 0f, 42f, 0f, 0xFFF259E6),
        Teleporter(42f, 0f, -42f, 0f, 0xFF40EBE0),
    )

    fun currentBiomeName(x: Float, z: Float): String {
        for (b in biomePads) {
            if (abs(x - b.x) < b.w / 2f && abs(z - b.z) < b.d / 2f) return b.name
        }
        return when {
            z < -10f -> "North Hall"
            z > 10f -> "Campfire Vault"
            else -> "Center Courtyard"
        }
    }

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
