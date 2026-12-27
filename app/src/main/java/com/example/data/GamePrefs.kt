package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.spudDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexi_playground_prefs")

data class PlayerRecords(
    val bestWave: Int = 0,
    val bestKills: Int = 0,
    val bestCombo: Int = 0,
    val silver: Int = 0,
    val cratesBroken: Int = 0,
    val metaHp: Int = 0,
    val metaDmg: Int = 0,
    val metaSpd: Int = 0,
    val metaGold: Int = 0,
    val trophies: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val difficultyId: String = "normal",
)

class GamePrefsRepository(private val context: Context) {
    private object Keys {
        val BEST_WAVE = intPreferencesKey("best_wave")
        val BEST_KILLS = intPreferencesKey("best_kills")
        val BEST_COMBO = intPreferencesKey("best_combo")
        val SILVER = intPreferencesKey("silver")
        val CRATES_BROKEN = intPreferencesKey("crates_broken")
        val META_HP = intPreferencesKey("meta_hp")
        val META_DMG = intPreferencesKey("meta_dmg")
        val META_SPD = intPreferencesKey("meta_spd")
        val META_GOLD = intPreferencesKey("meta_gold")
        val TROPHIES = stringSetPreferencesKey("trophies")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val DIFFICULTY = stringPreferencesKey("difficulty")
    }

    val records: Flow<PlayerRecords> = context.spudDataStore.data.map { prefs ->
        PlayerRecords(
            bestWave = prefs[Keys.BEST_WAVE] ?: 0,
            bestKills = prefs[Keys.BEST_KILLS] ?: 0,
            bestCombo = prefs[Keys.BEST_COMBO] ?: 0,
            silver = prefs[Keys.SILVER] ?: 0,
            cratesBroken = prefs[Keys.CRATES_BROKEN] ?: 0,
            metaHp = prefs[Keys.META_HP] ?: 0,
            metaDmg = prefs[Keys.META_DMG] ?: 0,
            metaSpd = prefs[Keys.META_SPD] ?: 0,
            metaGold = prefs[Keys.META_GOLD] ?: 0,
            trophies = prefs[Keys.TROPHIES] ?: emptySet(),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            difficultyId = prefs[Keys.DIFFICULTY] ?: "normal",
        )
    }

    suspend fun recordRun(wave: Int, kills: Int, maxCombo: Int, silverEarned: Int) {
        context.spudDataStore.edit { prefs ->
            if (wave > (prefs[Keys.BEST_WAVE] ?: 0)) prefs[Keys.BEST_WAVE] = wave
            if (kills > (prefs[Keys.BEST_KILLS] ?: 0)) prefs[Keys.BEST_KILLS] = kills
            if (maxCombo > (prefs[Keys.BEST_COMBO] ?: 0)) prefs[Keys.BEST_COMBO] = maxCombo
            prefs[Keys.SILVER] = (prefs[Keys.SILVER] ?: 0) + silverEarned
        }
    }

    suspend fun incrementCrates(newTotal: Int) {
        context.spudDataStore.edit { prefs ->
            prefs[Keys.CRATES_BROKEN] = maxOf(prefs[Keys.CRATES_BROKEN] ?: 0, newTotal)
        }
    }

    suspend fun unlockTrophy(id: String, rewardSilver: Int) {
        context.spudDataStore.edit { prefs ->
            val current = prefs[Keys.TROPHIES] ?: emptySet()
            if (id !in current) {
                prefs[Keys.TROPHIES] = current + id
                prefs[Keys.SILVER] = (prefs[Keys.SILVER] ?: 0) + rewardSilver
            }
        }
    }

    suspend fun buyMetaUpgrade(id: String, cost: Int): Boolean {
        var bought = false
        context.spudDataStore.edit { prefs ->
            val silver = prefs[Keys.SILVER] ?: 0
            val key = when (id) {
                "hp" -> Keys.META_HP
                "dmg" -> Keys.META_DMG
                "spd" -> Keys.META_SPD
                "gold" -> Keys.META_GOLD
                else -> return@edit
            }
            val lvl = prefs[key] ?: 0
            if (silver >= cost && lvl < 5) {
                prefs[Keys.SILVER] = silver - cost
                prefs[key] = lvl + 1
                bought = true
            }
        }
        return bought
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.spudDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.spudDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setDifficulty(diffId: String) {
        context.spudDataStore.edit { it[Keys.DIFFICULTY] = diffId }
    }
}
