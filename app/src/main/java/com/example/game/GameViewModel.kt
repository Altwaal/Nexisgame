package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GamePrefsRepository
import com.example.data.PlayerRecords
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = GamePrefsRepository(application)
    val soundEngine = SoundEngine()

    private val _records = MutableStateFlow(PlayerRecords())
    val records: StateFlow<PlayerRecords> = _records.asStateFlow()

    val engine: GameEngine = GameEngine(
        soundEngine = soundEngine,
        onRunEnded = { wave, kills, maxCombo, silverEarned ->
            viewModelScope.launch {
                prefs.recordRun(wave, kills, maxCombo, silverEarned)
            }
        },
        onCrateBroken = { newTotal ->
            viewModelScope.launch {
                prefs.incrementCrates(newTotal)
            }
        },
        onTrophyUnlocked = { id, rewardSilver ->
            viewModelScope.launch {
                prefs.unlockTrophy(id, rewardSilver)
            }
        },
    )

    val hudState: StateFlow<HudSnapshot> = engine.hudState

    init {
        viewModelScope.launch {
            prefs.records.collect { rec ->
                _records.value = rec
                engine.applyRecords(rec)
            }
        }
    }

    fun toggleSound() {
        val next = engine.toggleSound()
        viewModelScope.launch { prefs.setSoundEnabled(next) }
    }

    fun toggleMusic() {
        val next = engine.toggleMusic()
        viewModelScope.launch { prefs.setMusicEnabled(next) }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        engine.selectDifficulty(difficulty)
        viewModelScope.launch { prefs.setDifficulty(difficulty.id) }
    }

    fun buyMetaUpgrade(id: String) {
        val def = GameCatalog.metaUpgrades.firstOrNull { it.id == id } ?: return
        val rec = _records.value
        val level = when (id) {
            "hp" -> rec.metaHp
            "dmg" -> rec.metaDmg
            "spd" -> rec.metaSpd
            "gold" -> rec.metaGold
            else -> return
        }
        if (level >= def.maxLevel) return
        val cost = def.baseCost * (level + 1)
        if (rec.silver < cost) return

        viewModelScope.launch {
            val bought = prefs.buyMetaUpgrade(id, cost)
            if (bought) {
                soundEngine.play(SoundEngine.Sfx.BUY, 0.65f)
                engine.showToast("${def.name} Lv ${level + 1}!")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
