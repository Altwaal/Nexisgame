package com.example

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.PcmAudioSink
import com.example.audio.PcmAudioSinkFactory
import com.example.audio.SoundEngine
import com.example.game.ArenaCanvas
import com.example.game.GameScreen
import com.example.game.GameViewModel
import com.example.game.PlaygroundMinimap
import com.example.ui.DraftOverlay
import com.example.ui.EndRunOverlay
import com.example.ui.GameHud
import com.example.ui.PauseOverlay
import com.example.ui.ShopScreen
import com.example.ui.TitleScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NightPlum
import kotlin.math.hypot

/**
 * Android AudioTrack-backed PCM sink injected into the platform-agnostic SoundEngine.
 */
private class AndroidPcmAudioSink(private val track: AudioTrack?) : PcmAudioSink {
    override fun setVolume(volume: Float) {
        runCatching { track?.setVolume(volume.coerceIn(0f, 1f)) }
    }

    override fun play() {
        runCatching { track?.play() }
    }

    override fun pause() {
        runCatching { track?.pause() }
    }

    override fun flush() {
        runCatching { track?.flush() }
    }

    override fun write(samples: ShortArray): Int {
        val t = track ?: return -1
        return runCatching { t.write(samples, 0, samples.size) }.getOrDefault(-1)
    }

    override fun release() {
        runCatching {
            track?.stop()
            track?.release()
        }
    }
}

private fun createAndroidAudioSinkFactory(): PcmAudioSinkFactory = object : PcmAudioSinkFactory {
    override fun createMusicSink(sampleRate: Int): PcmAudioSink? {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return null
        return AndroidPcmAudioSink(track)
    }

    override fun createSfxSink(sampleRate: Int, sampleCount: Int): PcmAudioSink? {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes((sampleCount * 2).coerceAtLeast(minBuf))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return null
        return AndroidPcmAudioSink(track)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SoundEngine.defaultSinkFactory = createAndroidAudioSinkFactory()
        enableEdgeToEdge()
        setContent {
            val displayFont = remember {
                FontFamily(
                    Font(R.font.chakra_petch, FontWeight.Normal),
                    Font(R.font.chakra_petch, FontWeight.Medium),
                    Font(R.font.chakra_petch, FontWeight.SemiBold),
                    Font(R.font.chakra_petch, FontWeight.Bold),
                )
            }
            val bodyFont = remember {
                FontFamily(
                    Font(R.font.nunito, FontWeight.Normal),
                    Font(R.font.nunito, FontWeight.Medium),
                    Font(R.font.nunito, FontWeight.SemiBold),
                    Font(R.font.nunito, FontWeight.Bold),
                    Font(R.font.nunito, FontWeight.ExtraBold),
                )
            }
            MyApplicationTheme(
                displayFont = displayFont,
                bodyFont = bodyFont,
            ) {
                NexisPlaygroundApp()
            }
        }
    }
}

@Composable
private fun NexisPlaygroundApp(vm: GameViewModel = viewModel()) {
    val engine = vm.engine
    val hud by vm.hudState.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val maxStickPx = with(density) { 54.dp.toPx() }
    val bannerPainter = painterResource(R.drawable.img_nexi_banner)

    var frameTick by remember { mutableLongStateOf(0L) }
    var joyOrigin by remember { mutableStateOf<Offset?>(null) }
    var joyKnob by remember { mutableStateOf<Offset?>(null) }
    var showMinimap by remember { mutableStateOf(true) }
    val pressedMoveKeys = remember { mutableSetOf<Key>() }
    val heldActionKeys = remember { mutableSetOf<Key>() }
    val focusRequester = remember { FocusRequester() }

    fun pushKeyboardMove() {
        var mx = 0f
        var mz = 0f
        if (Key.W in pressedMoveKeys || Key.DirectionUp in pressedMoveKeys) mz -= 1f
        if (Key.S in pressedMoveKeys || Key.DirectionDown in pressedMoveKeys) mz += 1f
        if (Key.A in pressedMoveKeys || Key.DirectionLeft in pressedMoveKeys) mx -= 1f
        if (Key.D in pressedMoveKeys || Key.DirectionRight in pressedMoveKeys) mx += 1f
        val len = hypot(mx, mz)
        if (len > 1f) {
            mx /= len
            mz /= len
        }
        engine.setMoveInput(mx, mz)
    }

    fun clearKeys() {
        pressedMoveKeys.clear()
        heldActionKeys.clear()
        engine.setMoveInput(0f, 0f)
    }

    // Request focus so hardware keyboards (tablets, Chromebooks, Bluetooth) work right away
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    // Pause automatically when app moves to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                clearKeys()
                engine.pauseGame()
                engine.soundEngine.isPlayingMusic = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back button behavior per screen
    BackHandler(enabled = hud.screen != GameScreen.TITLE) {
        when (hud.screen) {
            GameScreen.PLAYING -> engine.pauseGame()
            GameScreen.PAUSED -> engine.resumeGame()
            else -> engine.returnToTitle()
        }
    }

    // Fixed-step frame loop
    LaunchedEffect(engine) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                engine.update(dt)
                frameTick++
            }
        }
    }

    // Clear joystick and held movement keys when leaving active play
    LaunchedEffect(hud.screen) {
        if (hud.screen != GameScreen.PLAYING) {
            joyOrigin = null
            joyKnob = null
            pressedMoveKeys.clear()
            engine.setMoveInput(0f, 0f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val key = event.key
                when (event.type) {
                    KeyEventType.KeyDown -> {
                        val isMoveKey = key == Key.W || key == Key.A || key == Key.S || key == Key.D ||
                            key == Key.DirectionUp || key == Key.DirectionDown ||
                            key == Key.DirectionLeft || key == Key.DirectionRight
                        if (isMoveKey) {
                            if (hud.screen == GameScreen.PLAYING) {
                                if (pressedMoveKeys.add(key)) pushKeyboardMove()
                                return@onPreviewKeyEvent true
                            }
                            return@onPreviewKeyEvent false
                        }
                        if (!heldActionKeys.add(key)) return@onPreviewKeyEvent false
                        when (key) {
                            Key.Spacebar, Key.ShiftLeft -> {
                                if (hud.screen == GameScreen.PLAYING) {
                                    engine.triggerDash()
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.E, Key.Q -> {
                                if (hud.screen == GameScreen.PLAYING) {
                                    engine.triggerAbility()
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.One, Key.NumPad1 -> {
                                if (hud.screen == GameScreen.LEVEL_UP || hud.screen == GameScreen.SHRINE_BLESSING) {
                                    engine.chooseDraftCard(0)
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.Two, Key.NumPad2 -> {
                                if (hud.screen == GameScreen.LEVEL_UP || hud.screen == GameScreen.SHRINE_BLESSING) {
                                    engine.chooseDraftCard(1)
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.Three, Key.NumPad3 -> {
                                if (hud.screen == GameScreen.LEVEL_UP || hud.screen == GameScreen.SHRINE_BLESSING) {
                                    engine.chooseDraftCard(2)
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.R -> {
                                when (hud.screen) {
                                    GameScreen.LEVEL_UP, GameScreen.SHRINE_BLESSING -> {
                                        engine.rerollDraft()
                                        return@onPreviewKeyEvent true
                                    }
                                    GameScreen.SHOP -> {
                                        engine.rerollShop()
                                        return@onPreviewKeyEvent true
                                    }
                                    else -> Unit
                                }
                            }
                            Key.Enter, Key.NumPadEnter -> {
                                when (hud.screen) {
                                    GameScreen.TITLE -> {
                                        engine.startNewRun(hud.hero)
                                        return@onPreviewKeyEvent true
                                    }
                                    GameScreen.SHOP -> {
                                        engine.nextWaveFromShop()
                                        return@onPreviewKeyEvent true
                                    }
                                    else -> Unit
                                }
                            }
                            Key.Tab -> {
                                if (hud.screen == GameScreen.PLAYING) {
                                    showMinimap = !showMinimap
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.Escape, Key.P -> {
                                if (hud.screen == GameScreen.PLAYING || hud.screen == GameScreen.PAUSED) {
                                    engine.togglePause()
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.M -> {
                                vm.toggleMusic()
                                return@onPreviewKeyEvent true
                            }
                            Key.N -> {
                                engine.skipMusicTrack()
                                return@onPreviewKeyEvent true
                            }
                            else -> Unit
                        }
                        false
                    }

                    KeyEventType.KeyUp -> {
                        heldActionKeys.remove(key)
                        if (pressedMoveKeys.remove(key)) {
                            pushKeyboardMove()
                            true
                        } else {
                            false
                        }
                    }

                    else -> false
                }
            },
    ) {
        if (hud.screen != GameScreen.TITLE) {
            // World Canvas + floating virtual thumbstick layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(hud.screen) {
                        if (hud.screen != GameScreen.PLAYING) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // Reserve bottom-right corner for Dash / Signature Ability buttons
                            val isButtonZone = down.position.x > size.width - 190.dp.toPx() &&
                                down.position.y > size.height - 155.dp.toPx()
                            if (isButtonZone) return@awaitEachGesture

                            val origin = down.position
                            joyOrigin = origin
                            joyKnob = origin
                            engine.setMoveInput(0f, 0f)

                            try {
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change != null && change.pressed) {
                                        val dx = change.position.x - origin.x
                                        val dz = change.position.y - origin.y
                                        val dist = hypot(dx, dz)
                                        val clamped = dist.coerceAtMost(maxStickPx)
                                        if (dist > 0.5f) {
                                            val ux = dx / dist
                                            val uz = dz / dist
                                            joyKnob = Offset(origin.x + ux * clamped, origin.y + uz * clamped)
                                            val norm = clamped / maxStickPx
                                            engine.setMoveInput(ux * norm, uz * norm)
                                        }
                                        change.consume()
                                    } else {
                                        break
                                    }
                                } while (true)
                            } finally {
                                joyOrigin = null
                                joyKnob = null
                                engine.setMoveInput(0f, 0f)
                            }
                        }
                    },
            ) {
                ArenaCanvas(engine = engine, frameTick = frameTick)
            }

            GameHud(
                hud = hud,
                joyOrigin = joyOrigin,
                joyKnob = joyKnob,
                minimapContent = { mod -> PlaygroundMinimap(engine = engine, frameTick = frameTick, modifier = mod) },
                onPause = { engine.pauseGame() },
                onToggleSound = { vm.toggleSound() },
                onToggleMusic = { vm.toggleMusic() },
                onNextTrack = { engine.skipMusicTrack() },
                onDash = { engine.triggerDash() },
                onSlam = { engine.triggerAbility() },
                isDesktopMode = false,
                showMinimap = showMinimap,
            )
        }

        when (hud.screen) {
            GameScreen.TITLE -> {
                TitleScreen(
                    selectedHero = hud.hero,
                    difficulty = hud.difficulty,
                    records = records,
                    soundEnabled = hud.soundEnabled,
                    musicEnabled = hud.musicEnabled,
                    onSelectHero = { engine.selectHero(it) },
                    onSelectDifficulty = { vm.selectDifficulty(it) },
                    onBuyMetaUpgrade = { vm.buyMetaUpgrade(it) },
                    onPlay = { engine.startNewRun(hud.hero) },
                    onToggleSound = { vm.toggleSound() },
                    onToggleMusic = { vm.toggleMusic() },
                    bannerPainter = bannerPainter,
                    isDesktopMode = false,
                )
            }

            GameScreen.LEVEL_UP -> {
                DraftOverlay(
                    title = hud.draftTitle,
                    subtitle = hud.draftSubtitle,
                    choices = hud.draftChoices,
                    accent = AmberGold,
                    onPick = { engine.selectDraftCard(it) },
                    rerollsLeft = hud.rerollsLeft,
                    onReroll = { engine.rerollDraft() },
                    isDesktopMode = false,
                )
            }

            GameScreen.SHRINE_BLESSING -> {
                DraftOverlay(
                    title = hud.draftTitle,
                    subtitle = hud.draftSubtitle,
                    choices = hud.draftChoices,
                    accent = NexiCyan,
                    onPick = { engine.selectDraftCard(it) },
                    rerollsLeft = hud.rerollsLeft,
                    onReroll = { engine.rerollDraft() },
                    isDesktopMode = false,
                )
            }

            GameScreen.SHOP -> {
                ShopScreen(
                    hud = hud,
                    onBuy = { engine.buyShopOffer(it) },
                    onReroll = { engine.rerollShop() },
                    onSellWeapon = { engine.sellWeapon(it) },
                    onNextWave = { engine.nextWaveFromShop() },
                    isDesktopMode = false,
                )
            }

            GameScreen.PAUSED -> {
                PauseOverlay(
                    hud = hud,
                    onResume = { engine.resumeGame() },
                    onRestart = { engine.startNewRun(hud.hero) },
                    onHome = { engine.returnToTitle() },
                    onToggleSound = { vm.toggleSound() },
                    onToggleMusic = { vm.toggleMusic() },
                    onNextTrack = { engine.skipMusicTrack() },
                    isDesktopMode = false,
                )
            }

            GameScreen.GAME_OVER, GameScreen.VICTORY -> {
                EndRunOverlay(
                    hud = hud,
                    onRetry = { engine.startNewRun(hud.hero) },
                    onHome = { engine.returnToTitle() },
                    onEndless = if (hud.screen == GameScreen.VICTORY) ({ engine.continueEndless() }) else null,
                    isDesktopMode = false,
                )
            }

            GameScreen.PLAYING -> Unit
        }
    }
}
