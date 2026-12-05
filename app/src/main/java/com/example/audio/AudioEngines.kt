package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.net.Uri
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes as Media3AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.example.data.local.AssetDataLoader
import com.example.data.local.WordTimingSegment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.math.tanh

enum class AudioRepeatMode(val labelArabic: String) {
    NONE("بدون تكرار"),
    REPEAT_AYAH("تكرار الآية"),
    REPEAT_SURAH("تكرار السورة"),
    CUSTOM_HIFZ("تكرار الحفظ")
}

data class QueuedAyahDescriptor(
    val surahNumber: Int,
    val ayahNumber: Int,
    val ayahText: String,
    val preTimings: List<WordTimingSegment>? = null,
    val audioFile: File? = null
)

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val reciterId: String = "husary",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatAyah: Boolean = false,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.NONE,
    val hifzRepeatTarget: Int = 3,
    val hifzCurrentPass: Int = 1,
    val currentWordIndex: Int = -1,
    val wordTimings: List<WordTimingSegment> = emptyList(),
    val errorMessage: String? = null,
    val clarityBoostEnabled: Boolean = false,
    val interAyahPauseMs: Int = 0,
    val shadowingGapEnabled: Boolean = false,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepTimerMinutesSelected: Int = 0,
    val stopAfterCurrentSurah: Boolean = false
)

/**
 * Pure PCM audio conditioner for Sheikh Mahmoud Khalil Al-Husary's offline recitations:
 * 1. Gentle low-pass smoothing & subtle low-mid warmth (or vocal clarity presence boost when enabled).
 * 2. Smooth adaptive RMS loudness leveler + soft-knee peak limiter.
 * 3. 6ms micro fade-in on start/seek to prevent AudioTrack boundary clicks.
 */
@OptIn(UnstableApi::class)
class RecitationAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var clarityBoostEnabled: Boolean = false

    @Volatile
    var volumeMultiplier: Float = 1.0f

    private var lpAlpha = 0.40f
    private var warmthAlpha = 0.04f
    private var presenceAlpha = 0.25f
    private var prevLp: FloatArray = FloatArray(0)
    private var prevLowShelf: FloatArray = FloatArray(0)
    private var prevPresenceHp: FloatArray = FloatArray(0)

    private var rmsEstimate = 0.08f
    private var currentGain = 1.0f
    private var fadeSamplesTotal = 288
    private var fadeSamplePos = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8000).toFloat()
        // Gentle roll-off above ~5.8 kHz to preserve natural consonant clarity while smoothing quantization hiss
        lpAlpha = (1f - exp((-2.0 * PI * 5800.0) / sr).toFloat()).coerceIn(0.25f, 0.96f)
        // Subtle 240 Hz warmth band
        warmthAlpha = (1f - exp((-2.0 * PI * 240.0) / sr).toFloat()).coerceIn(0.01f, 0.25f)
        // Vocal clarity presence band (~2.1 kHz)
        presenceAlpha = (1f - exp((-2.0 * PI * 2100.0) / sr).toFloat()).coerceIn(0.10f, 0.85f)
        fadeSamplesTotal = ((sr * 0.006f).toInt()).coerceIn(48, 960)
        val ch = inputAudioFormat.channelCount.coerceAtLeast(1)
        prevLp = FloatArray(ch)
        prevLowShelf = FloatArray(ch)
        prevPresenceHp = FloatArray(ch)
        return inputAudioFormat
    }

    @Deprecated("Deprecated in Java")
    override fun onFlush() {
        prevLp.fill(0f)
        prevLowShelf.fill(0f)
        prevPresenceHp.fill(0f)
        fadeSamplePos = 0
    }

    override fun onReset() {
        prevLp = FloatArray(0)
        prevLowShelf = FloatArray(0)
        prevPresenceHp = FloatArray(0)
        rmsEstimate = 0.08f
        currentGain = 1.0f
        fadeSamplePos = 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val ch = inputAudioFormat.channelCount.coerceAtLeast(1)
        val frameSize = ch * 2
        val frameCount = remaining / frameSize
        if (frameCount <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val out = replaceOutputBuffer(frameCount * frameSize)
        out.order(ByteOrder.LITTLE_ENDIAN)

        // Ensure input reads cleanly in little-endian PCM16
        val inOrder = inputBuffer.order()
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        // Compute frame-block RMS for steady adaptive loudness leveling across ayahs
        var sumSq = 0.0
        val startPos = inputBuffer.position()
        val totalSamples = frameCount * ch
        for (i in 0 until totalSamples) {
            val s = inputBuffer.getShort(startPos + i * 2) / 32768f
            sumSq += (s * s)
        }
        val blockRms = sqrt(sumSq / totalSamples.coerceAtLeast(1)).toFloat()
        rmsEstimate = rmsEstimate * 0.88f + blockRms * 0.12f

        val targetGain = if (blockRms < 0.0025f && rmsEstimate < 0.004f) {
            // Near-silence / breath pause: relax smoothly toward unity instead of boosting floor hiss
            1.0f
        } else {
            (0.16f / rmsEstimate.coerceAtLeast(0.03f)).coerceIn(0.85f, 2.55f)
        }
        // Smooth gain slew across buffers (fast reduction, gentle boost)
        val slew = if (targetGain < currentGain) 0.30f else 0.08f
        val startGain = currentGain
        currentGain = currentGain + (targetGain - currentGain) * slew

        for (f in 0 until frameCount) {
            val t = f.toFloat() / frameCount.coerceAtLeast(1).toFloat()
            var g = startGain + (currentGain - startGain) * t
            if (fadeSamplePos < fadeSamplesTotal) {
                g *= (fadeSamplePos.toFloat() / fadeSamplesTotal.toFloat())
                fadeSamplePos++
            }
            for (c in 0 until ch) {
                val raw = inputBuffer.short / 32768f
                // De-harsh LP + subtle Haram low-mid warmth (+1.6 dB below 240 Hz)
                val lp = prevLp[c] + lpAlpha * (raw - prevLp[c])
                prevLp[c] = lp
                val low = prevLowShelf[c] + warmthAlpha * (lp - prevLowShelf[c])
                prevLowShelf[c] = low
                val presenceBase = prevPresenceHp[c] + presenceAlpha * (lp - prevPresenceHp[c])
                prevPresenceHp[c] = presenceBase
                val presenceDetail = lp - presenceBase
                val warmed = if (clarityBoostEnabled) {
                    lp + 0.08f * low + 0.28f * presenceDetail
                } else {
                    lp + 0.16f * low
                }

                // Soft-knee limiter at 0.90 full scale + gentle sleep fade multiplier
                val scaled = warmed * g * volumeMultiplier.coerceIn(0f, 1.0f)
                val limited = if (abs(scaled) > 0.72f) {
                    val excess = abs(scaled) - 0.72f
                    val shaped = 0.72f + 0.20f * tanh(excess / 0.25f)
                    if (scaled >= 0f) shaped else -shaped
                } else {
                    scaled
                }
                val pcmOut = (limited * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                out.putShort(pcmOut)
            }
        }

        inputBuffer.order(inOrder)
        out.flip()
    }
}

/**
 * Gapless Jetpack Media3 ExoPlayer audio engine playing extracted Sheikh Mahmoud Khalil Al-Husary
 * Ogg/Opus files via native FileDataSource (with codec self-healing + native MediaPlayer backup).
 * Zero internet, zero TTS, and zero synthetic voices.
 */
@OptIn(UnstableApi::class)
class QuranAudioPlayerManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val archiveManager: QuranAudioArchiveManager,
    private val nextAyahProvider: (suspend (surah: Int, ayah: Int, repeatSurah: Boolean) -> QueuedAyahDescriptor?)? = null,
    private val onActiveAyahChanged: ((surah: Int, ayah: Int) -> Unit)? = null,
    private val onAyahCompleted: (surah: Int, ayah: Int) -> Unit
) {
    private var exoPlayer: ExoPlayer? = null
    private var backupMediaPlayer: MediaPlayer? = null
    private var usingBackupPlayer: Boolean = false
    private var currentActiveFile: File? = null
    private var lastRequestedDescriptor: QueuedAyahDescriptor? = null

    private val queuedItems = mutableListOf<QueuedAyahDescriptor>()
    private val audioProcessor = RecitationAudioProcessor()
    private var progressJob: Job? = null
    private var playJob: Job? = null
    private var preloadJob: Job? = null
    private var pauseGapJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var preloadGeneration: Long = -1L
    private var activeAyahText: String = ""
    private var retriedCurrentError = false

    @Volatile
    private var playGeneration: Long = 0L

    private val precomputedTimings by lazy { AssetDataLoader.loadWordTimings(context) }

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (usingBackupPlayer) return
            val player = exoPlayer ?: return
            when (playbackState) {
                Player.STATE_READY -> {
                    retriedCurrentError = false
                    val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                    val current = queuedItems.getOrNull(player.currentMediaItemIndex)
                    val timings = if (dur > 0L && current != null) {
                        AssetDataLoader.computeTimingsForAyah(current.ayahText, dur, current.preTimings)
                    } else {
                        _state.value.wordTimings
                    }
                    _state.value = _state.value.copy(
                        isPreparing = false,
                        isPlaying = player.playWhenReady,
                        durationMs = if (dur > 0L) dur else _state.value.durationMs,
                        wordTimings = timings,
                        errorMessage = null
                    )
                    if (player.isPlaying || player.playWhenReady) {
                        startTicker()
                    }
                }
                Player.STATE_ENDED -> {
                    progressJob?.cancel()
                    handleQueueEnded()
                }
                Player.STATE_BUFFERING,
                Player.STATE_IDLE -> Unit
                else -> Unit
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (usingBackupPlayer) return
            _state.value = _state.value.copy(
                isPlaying = isPlaying,
                isPreparing = if (isPlaying) false else _state.value.isPreparing
            )
            if (isPlaying) startTicker() else progressJob?.cancel()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (usingBackupPlayer) return
            val player = exoPlayer ?: return
            val idx = player.currentMediaItemIndex
            val item = queuedItems.getOrNull(idx) ?: return
            val prevSurah = _state.value.surahNumber
            if (_state.value.stopAfterCurrentSurah && item.surahNumber != prevSurah) {
                stop()
                return
            }
            retriedCurrentError = false
            activeAyahText = item.ayahText
            lastRequestedDescriptor = item
            if (item.audioFile != null) {
                currentActiveFile = item.audioFile
            }

            val key = "${item.surahNumber}:${item.ayahNumber}"
            val pre = item.preTimings ?: precomputedTimings[key]
            val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
            val timings = AssetDataLoader.computeTimingsForAyah(item.ayahText, dur, pre)
            _state.value = _state.value.copy(
                isPreparing = false,
                isPlaying = player.playWhenReady,
                surahNumber = item.surahNumber,
                ayahNumber = item.ayahNumber,
                positionMs = 0L,
                durationMs = dur,
                currentWordIndex = 0,
                wordTimings = timings,
                errorMessage = null
            )
            onActiveAyahChanged?.invoke(item.surahNumber, item.ayahNumber)

            // Trim already-played history beyond 4 ayahs back so continuous/repeat playback never leaks memory
            if (idx > 14 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                val dropCount = idx - 4
                if (dropCount > 0 && dropCount < queuedItems.size) {
                    runCatching {
                        player.removeMediaItems(0, dropCount)
                        queuedItems.subList(0, dropCount).clear()
                    }
                }
            }

            val mode = _state.value.repeatMode
            val needsPauseGap = _state.value.shadowingGapEnabled || _state.value.interAyahPauseMs > 0
            if (!needsPauseGap && (mode == AudioRepeatMode.NONE || mode == AudioRepeatMode.REPEAT_SURAH)) {
                enqueueUpcomingAyahs(playGeneration)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.w("QuranAudio", "ExoPlayer error (${error.errorCodeName})", error)
            progressJob?.cancel()
            val currentDesc = exoPlayer?.currentMediaItemIndex?.let { queuedItems.getOrNull(it) }
                ?: queuedItems.firstOrNull()
                ?: lastRequestedDescriptor
            val file = currentDesc?.audioFile ?: currentActiveFile

            // Self-heal transient MediaCodec Opus decoder glitches by rebuilding ExoPlayer once before backup
            if (!retriedCurrentError && file != null && file.exists() && currentDesc != null) {
                retriedCurrentError = true
                val gen = playGeneration
                releaseExoPlayerOnly()
                playBatchWithExoPlayer(listOf(currentDesc.copy(audioFile = file)), gen)
                return
            }

            if (file != null && file.exists() && currentDesc != null) {
                startBackupMediaPlayer(file, currentDesc, playGeneration)
            } else {
                _state.value = _state.value.copy(
                    isPreparing = false,
                    isPlaying = false,
                    currentWordIndex = -1,
                    errorMessage = "تعذّر تشغيل التلاوة الصوتية."
                )
            }
        }
    }

    private fun buildMediaItemForFile(file: File, surahNumber: Int, ayahNumber: Int): MediaItem {
        return MediaItem.Builder()
            .setUri(Uri.fromFile(file))
            .setMimeType(MimeTypes.AUDIO_OGG)
            .setMediaId("$surahNumber:$ayahNumber")
            .build()
    }

    private fun getOrCreatePlayer(): ExoPlayer {
        exoPlayer?.let { return it }
        val appCtx = context.applicationContext
        val attrs = Media3AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(20_000, 60_000, 600, 1_200)
            .build()
        val renderersFactory = object : DefaultRenderersFactory(appCtx) {
            @Suppress("DEPRECATION")
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(audioProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }.setEnableDecoderFallback(true)

        return ExoPlayer.Builder(appCtx, renderersFactory)
            .setLooper(Looper.getMainLooper())
            .setAudioAttributes(attrs, /* handleAudioFocus = */ true)
            .setLoadControl(loadControl)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { player ->
                player.addListener(playerListener)
                exoPlayer = player
            }
    }

    private fun releaseExoPlayerOnly() {
        try {
            exoPlayer?.removeListener(playerListener)
            exoPlayer?.release()
        } catch (_: Exception) {
        }
        exoPlayer = null
    }

    private fun releaseBackupPlayer() {
        usingBackupPlayer = false
        try {
            backupMediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            backupMediaPlayer?.release()
        } catch (_: Exception) {
        }
        backupMediaPlayer = null
    }

    private fun startBackupMediaPlayer(file: File, descriptor: QueuedAyahDescriptor, gen: Long) {
        releaseBackupPlayer()
        releaseExoPlayerOnly()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                FileInputStream(file).use { setDataSource(it.fd) }
                prepare()
            }
            if (gen != playGeneration) {
                runCatching { mp.release() }
                return
            }
            usingBackupPlayer = true
            backupMediaPlayer = mp
            currentActiveFile = file
            val dur = mp.duration.toLong().coerceAtLeast(0L)
            val pre = descriptor.preTimings ?: precomputedTimings["${descriptor.surahNumber}:${descriptor.ayahNumber}"]
            val timings = AssetDataLoader.computeTimingsForAyah(descriptor.ayahText, dur, pre)
            mp.setOnErrorListener { _, _, _ ->
                if (gen == playGeneration) {
                    progressJob?.cancel()
                    releaseBackupPlayer()
                    _state.value = _state.value.copy(
                        isPreparing = false,
                        isPlaying = false,
                        currentWordIndex = -1,
                        errorMessage = "تعذّر تشغيل التلاوة الصوتية."
                    )
                }
                true
            }
            mp.setOnCompletionListener {
                if (gen == playGeneration) {
                    progressJob?.cancel()
                    usingBackupPlayer = false
                    handleQueueEnded()
                }
            }
            mp.start()
            runCatching {
                val speed = _state.value.playbackSpeed
                if (speed != 1.0f && speed > 0f) {
                    mp.playbackParams = PlaybackParams().setSpeed(speed)
                }
            }
            _state.value = _state.value.copy(
                isPreparing = false,
                isPlaying = true,
                surahNumber = descriptor.surahNumber,
                ayahNumber = descriptor.ayahNumber,
                positionMs = 0L,
                durationMs = dur,
                currentWordIndex = 0,
                wordTimings = timings,
                errorMessage = null
            )
            startTicker()
        } catch (e: Exception) {
            Log.e("QuranAudio", "Backup MediaPlayer failed for ${descriptor.surahNumber}:${descriptor.ayahNumber}", e)
            usingBackupPlayer = false
            _state.value = _state.value.copy(
                isPreparing = false,
                isPlaying = false,
                currentWordIndex = -1,
                errorMessage = "تعذّر تشغيل التلاوة الصوتية."
            )
        }
    }

    fun playAyah(
        surahNumber: Int,
        ayahNumber: Int,
        ayahText: String,
        reciterId: String = "husary"
    ) {
        val key = "$surahNumber:$ayahNumber"
        val pre = precomputedTimings[key]
        val gen = ++playGeneration
        activeAyahText = ayahText
        retriedCurrentError = false
        if (_state.value.sleepTimerRemainingMs <= 0L) {
            audioProcessor.volumeMultiplier = 1.0f
            exoPlayer?.volume = 1.0f
            runCatching { backupMediaPlayer?.setVolume(1.0f, 1.0f) }
        }

        playJob?.cancel()
        preloadJob?.cancel()
        preloadGeneration = -1L

        val rootDescriptor = QueuedAyahDescriptor(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            ayahText = ayahText,
            preTimings = pre
        )
        lastRequestedDescriptor = rootDescriptor

        _state.value = _state.value.copy(
            isPreparing = true,
            isPlaying = false,
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            reciterId = "husary",
            positionMs = 0L,
            durationMs = 0L,
            currentWordIndex = 0,
            wordTimings = AssetDataLoader.computeTimingsForAyah(ayahText, 0L, pre),
            hifzCurrentPass = 1,
            errorMessage = null
        )

        playJob = scope.launch {
            val file = archiveManager.resolveOfflineAudioFile("husary", surahNumber, ayahNumber)
            if (gen != playGeneration) return@launch
            if (file == null || !file.exists()) {
                _state.value = _state.value.copy(
                    isPreparing = false,
                    isPlaying = false,
                    currentWordIndex = -1,
                    errorMessage = "تعذّر العثور على تلاوة الآية الصوتية."
                )
                return@launch
            }

            val initialBatch = mutableListOf(rootDescriptor.copy(audioFile = file))
            val mode = _state.value.repeatMode
            val stopAfterSurah = _state.value.stopAfterCurrentSurah
            val needsPauseGap = _state.value.shadowingGapEnabled || _state.value.interAyahPauseMs > 0
            val provider = nextAyahProvider
            if (!needsPauseGap && provider != null && (mode == AudioRepeatMode.NONE || mode == AudioRepeatMode.REPEAT_SURAH)) {
                var tail = initialBatch.last()
                for (step in 0 until 2) {
                    if (gen != playGeneration) return@launch
                    val nextDesc = provider(
                        tail.surahNumber,
                        tail.ayahNumber,
                        mode == AudioRepeatMode.REPEAT_SURAH
                    ) ?: break
                    if (stopAfterSurah && nextDesc.surahNumber != tail.surahNumber) break
                    val nextFile = archiveManager.resolveOfflineAudioFile("husary", nextDesc.surahNumber, nextDesc.ayahNumber)
                        ?: break
                    val duplicate = nextDesc.surahNumber == tail.surahNumber && nextDesc.ayahNumber == tail.ayahNumber &&
                        !(mode == AudioRepeatMode.REPEAT_SURAH && initialBatch.size == 1)
                    if (!duplicate) {
                        val hydrated = nextDesc.copy(
                            preTimings = precomputedTimings["${nextDesc.surahNumber}:${nextDesc.ayahNumber}"],
                            audioFile = nextFile
                        )
                        initialBatch.add(hydrated)
                        tail = hydrated
                    }
                }
            }

            if (gen != playGeneration) return@launch
            withContext(Dispatchers.Main) {
                playBatchWithExoPlayer(initialBatch, gen)
            }
        }
    }

    fun retryLastAyah() {
        val desc = lastRequestedDescriptor
        if (desc != null) {
            playAyah(desc.surahNumber, desc.ayahNumber, desc.ayahText, "husary")
        }
    }

    private fun playBatchWithExoPlayer(
        batch: List<QueuedAyahDescriptor>,
        gen: Long
    ) {
        if (gen != playGeneration || batch.isEmpty()) return
        val first = batch.first()
        val firstFile = first.audioFile ?: return
        releaseBackupPlayer()
        currentActiveFile = firstFile
        try {
            val player = getOrCreatePlayer()
            queuedItems.clear()
            queuedItems.addAll(batch)

            val mediaItems = batch.mapNotNull { item ->
                item.audioFile?.let { buildMediaItemForFile(it, item.surahNumber, item.ayahNumber) }
            }
            if (mediaItems.isEmpty()) return

            player.repeatMode = if (_state.value.repeatMode == AudioRepeatMode.REPEAT_AYAH) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
            player.setPlaybackSpeed(_state.value.playbackSpeed)
            player.setMediaItems(mediaItems, /* startIndex = */ 0, /* startPositionMs = */ 0L)
            player.prepare()
            player.play()

            val mode = _state.value.repeatMode
            val needsPauseGap = _state.value.shadowingGapEnabled || _state.value.interAyahPauseMs > 0
            if (!needsPauseGap && (mode == AudioRepeatMode.NONE || mode == AudioRepeatMode.REPEAT_SURAH)) {
                enqueueUpcomingAyahs(gen)
            }
        } catch (e: Exception) {
            Log.w("QuranAudio", "ExoPlayer prepare threw, falling back to MediaPlayer", e)
            queuedItems.clear()
            queuedItems.add(first)
            startBackupMediaPlayer(firstFile, first, gen)
        }
    }

    private fun enqueueUpcomingAyahs(gen: Long) {
        val provider = nextAyahProvider ?: return
        // Avoid cancelling an active preload for the same generation (prevents PLAYLIST_CHANGED race!)
        if (preloadGeneration == gen && preloadJob?.isActive == true) return
        preloadJob?.cancel()
        preloadGeneration = gen
        preloadJob = scope.launch {
            while (isActive && gen == playGeneration) {
                val stCur = _state.value
                val mode = stCur.repeatMode
                if (stCur.shadowingGapEnabled || stCur.interAyahPauseMs > 0 ||
                    mode == AudioRepeatMode.REPEAT_AYAH || mode == AudioRepeatMode.CUSTOM_HIFZ
                ) return@launch

                val (currentLast, alreadyAhead) = withContext(Dispatchers.Main) {
                    val idx = exoPlayer?.currentMediaItemIndex ?: 0
                    val ahead = (queuedItems.size - 1) - idx
                    queuedItems.lastOrNull() to ahead
                }
                if (currentLast == null || alreadyAhead >= 8) break

                val nextDesc = provider(
                    currentLast.surahNumber,
                    currentLast.ayahNumber,
                    mode == AudioRepeatMode.REPEAT_SURAH
                ) ?: break
                if (_state.value.stopAfterCurrentSurah && nextDesc.surahNumber != _state.value.surahNumber) break

                val nextFile = archiveManager.resolveOfflineAudioFile("husary", nextDesc.surahNumber, nextDesc.ayahNumber)
                    ?: break
                val pre = precomputedTimings["${nextDesc.surahNumber}:${nextDesc.ayahNumber}"]
                val hydrated = nextDesc.copy(preTimings = pre, audioFile = nextFile)
                val added = withContext(Dispatchers.Main) {
                    if (gen != playGeneration) return@withContext false
                    val player = exoPlayer ?: return@withContext false
                    val duplicate = queuedItems.lastOrNull()?.let {
                        it.surahNumber == hydrated.surahNumber && it.ayahNumber == hydrated.ayahNumber
                    } == true && !(mode == AudioRepeatMode.REPEAT_SURAH && queuedItems.size == 1)
                    if (!duplicate) {
                        queuedItems.add(hydrated)
                        player.addMediaItem(buildMediaItemForFile(nextFile, hydrated.surahNumber, hydrated.ayahNumber))
                    }
                    true
                }
                if (!added) break
            }
        }
    }

    private fun handleQueueEnded() {
        val st = _state.value
        when (st.repeatMode) {
            AudioRepeatMode.REPEAT_AYAH -> {
                if (usingBackupPlayer || backupMediaPlayer != null) {
                    playAyah(st.surahNumber, st.ayahNumber, activeAyahText, "husary")
                } else {
                    exoPlayer?.let {
                        it.seekTo(0L)
                        it.play()
                    }
                }
            }
            AudioRepeatMode.CUSTOM_HIFZ -> {
                if (st.hifzCurrentPass < st.hifzRepeatTarget) {
                    _state.value = st.copy(
                        hifzCurrentPass = st.hifzCurrentPass + 1,
                        positionMs = 0L,
                        isPlaying = true
                    )
                    val player = exoPlayer
                    if (!usingBackupPlayer && player != null) {
                        player.seekTo(0L)
                        player.play()
                        startTicker()
                    } else {
                        playAyah(st.surahNumber, st.ayahNumber, activeAyahText, "husary")
                    }
                } else {
                    _state.value = st.copy(isPlaying = false, currentWordIndex = -1, hifzCurrentPass = 1)
                    onAyahCompleted(st.surahNumber, st.ayahNumber)
                }
            }
            AudioRepeatMode.REPEAT_SURAH,
            AudioRepeatMode.NONE -> {
                _state.value = st.copy(isPlaying = false, currentWordIndex = -1)
                val gapMs = when {
                    st.shadowingGapEnabled -> st.durationMs.coerceIn(2200L, 10_000L)
                    st.interAyahPauseMs > 0 -> st.interAyahPauseMs.toLong()
                    else -> 0L
                }
                if (gapMs > 0L) {
                    pauseGapJob?.cancel()
                    val genAtEnd = playGeneration
                    pauseGapJob = scope.launch {
                        delay(gapMs)
                        if (isActive && genAtEnd == playGeneration) {
                            onAyahCompleted(st.surahNumber, st.ayahNumber)
                        }
                    }
                } else {
                    onAyahCompleted(st.surahNumber, st.ayahNumber)
                }
            }
        }
    }

    fun togglePlayPause() {
        if (usingBackupPlayer) {
            val mp = backupMediaPlayer ?: run {
                retryLastAyah()
                return
            }
            val toggled = runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    progressJob?.cancel()
                    _state.value = _state.value.copy(isPlaying = false)
                } else {
                    mp.start()
                    _state.value = _state.value.copy(isPlaying = true)
                    startTicker()
                }
            }
            if (toggled.isFailure) {
                retryLastAyah()
            }
            return
        }
        val player = exoPlayer ?: run {
            retryLastAyah()
            return
        }
        if (player.isPlaying || player.playWhenReady) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE) {
                if (player.mediaItemCount == 0) {
                    retryLastAyah()
                    return
                }
                player.seekTo(0L)
                player.prepare()
            }
            player.play()
        }
    }

    fun stop() {
        playGeneration++
        preloadGeneration = -1L
        retriedCurrentError = false
        playJob?.cancel()
        preloadJob?.cancel()
        pauseGapJob?.cancel()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        audioProcessor.volumeMultiplier = 1.0f
        queuedItems.clear()
        currentActiveFile = null
        releaseBackupPlayer()
        exoPlayer?.let { player ->
            try {
                player.volume = 1.0f
                player.stop()
                player.clearMediaItems()
            } catch (_: Exception) {
            }
        }
        _state.value = _state.value.copy(
            isPlaying = false,
            isPreparing = false,
            positionMs = 0L,
            durationMs = 0L,
            currentWordIndex = -1,
            errorMessage = null,
            sleepTimerRemainingMs = 0L,
            sleepTimerMinutesSelected = 0,
            stopAfterCurrentSurah = false
        )
    }

    fun release() {
        stop()
        releaseBackupPlayer()
        releaseExoPlayerOnly()
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        if (usingBackupPlayer) {
            runCatching { backupMediaPlayer?.seekTo(clamped.toInt()) }
            updatePositionAndWord(clamped)
            return
        }
        exoPlayer?.let { player ->
            player.seekTo(clamped)
            updatePositionAndWord(clamped)
        }
    }

    fun seekRelative(deltaMs: Long) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun cycleSpeed() {
        val nextSpeed = when (_state.value.playbackSpeed) {
            0.5f -> 0.75f
            0.75f -> 1.0f
            1.0f -> 1.25f
            1.25f -> 1.5f
            1.5f -> 2.0f
            else -> 0.5f
        }
        _state.value = _state.value.copy(playbackSpeed = nextSpeed)
        exoPlayer?.setPlaybackSpeed(nextSpeed)
        if (usingBackupPlayer) {
            runCatching {
                backupMediaPlayer?.let { mp ->
                    mp.playbackParams = PlaybackParams().setSpeed(nextSpeed)
                }
            }
        }
    }

    fun toggleRepeatAyah() {
        val nextMode = when (_state.value.repeatMode) {
            AudioRepeatMode.NONE -> AudioRepeatMode.REPEAT_AYAH
            AudioRepeatMode.REPEAT_AYAH -> AudioRepeatMode.REPEAT_SURAH
            AudioRepeatMode.REPEAT_SURAH -> AudioRepeatMode.CUSTOM_HIFZ
            AudioRepeatMode.CUSTOM_HIFZ -> AudioRepeatMode.NONE
        }
        _state.value = _state.value.copy(
            repeatMode = nextMode,
            repeatAyah = nextMode == AudioRepeatMode.REPEAT_AYAH || nextMode == AudioRepeatMode.CUSTOM_HIFZ,
            hifzCurrentPass = 1
        )
        syncPlayerRepeatMode(nextMode)
    }

    fun cycleHifzRepeatTarget() {
        val nextTarget = when (_state.value.hifzRepeatTarget) {
            3 -> 5
            5 -> 7
            7 -> 10
            10 -> 15
            15 -> 20
            else -> 3
        }
        setHifzRepeatConfig(repeatCount = nextTarget, continuousSingleAyah = false)
    }

    fun setHifzRepeatConfig(repeatCount: Int?, continuousSingleAyah: Boolean = false) {
        val nextMode = when {
            continuousSingleAyah -> AudioRepeatMode.REPEAT_AYAH
            repeatCount == null || repeatCount <= 1 -> AudioRepeatMode.NONE
            else -> AudioRepeatMode.CUSTOM_HIFZ
        }
        val target = (repeatCount ?: _state.value.hifzRepeatTarget).coerceIn(1, 50)
        _state.value = _state.value.copy(
            repeatMode = nextMode,
            repeatAyah = nextMode == AudioRepeatMode.REPEAT_AYAH || nextMode == AudioRepeatMode.CUSTOM_HIFZ,
            hifzRepeatTarget = target,
            hifzCurrentPass = 1
        )
        syncPlayerRepeatMode(nextMode)
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        _state.value = _state.value.copy(playbackSpeed = safeSpeed)
        exoPlayer?.setPlaybackSpeed(safeSpeed)
        if (usingBackupPlayer) {
            runCatching {
                backupMediaPlayer?.let { mp ->
                    mp.playbackParams = PlaybackParams().setSpeed(safeSpeed)
                }
            }
        }
    }

    private fun syncPlayerRepeatMode(mode: AudioRepeatMode) {
        val player = exoPlayer ?: return
        player.repeatMode = if (mode == AudioRepeatMode.REPEAT_AYAH) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
        if ((mode == AudioRepeatMode.NONE || mode == AudioRepeatMode.REPEAT_SURAH) && player.isPlaying) {
            enqueueUpcomingAyahs(playGeneration)
        }
    }

    fun selectReciter(reciterId: String) {
        _state.value = _state.value.copy(reciterId = "husary")
    }

    fun setClarityBoost(enabled: Boolean) {
        audioProcessor.clarityBoostEnabled = enabled
        _state.value = _state.value.copy(clarityBoostEnabled = enabled)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        audioProcessor.volumeMultiplier = 1.0f
        exoPlayer?.volume = 1.0f
        runCatching { backupMediaPlayer?.setVolume(1.0f, 1.0f) }

        if (minutes <= 0) {
            _state.value = _state.value.copy(
                sleepTimerRemainingMs = 0L,
                sleepTimerMinutesSelected = 0
            )
            return
        }

        val totalMs = minutes.coerceIn(1, 180) * 60_000L
        _state.value = _state.value.copy(
            sleepTimerRemainingMs = totalMs,
            sleepTimerMinutesSelected = minutes,
            stopAfterCurrentSurah = false
        )
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (isActive && remaining > 0L) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                if (remaining in 1L..8000L) {
                    val fade = (remaining / 8000f).coerceIn(0.05f, 1.0f)
                    audioProcessor.volumeMultiplier = fade
                    exoPlayer?.volume = fade
                    runCatching { backupMediaPlayer?.setVolume(fade, fade) }
                }
                _state.value = _state.value.copy(sleepTimerRemainingMs = remaining)
            }
            if (isActive) {
                stop()
            }
        }
    }

    fun setSleepAfterCurrentSurah(enabled: Boolean) {
        if (enabled) {
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            audioProcessor.volumeMultiplier = 1.0f
            exoPlayer?.volume = 1.0f
            runCatching { backupMediaPlayer?.setVolume(1.0f, 1.0f) }
            _state.value = _state.value.copy(
                stopAfterCurrentSurah = true,
                sleepTimerRemainingMs = 0L,
                sleepTimerMinutesSelected = 0
            )
            // Trim already queued ayahs belonging to the next surah
            val curSurah = _state.value.surahNumber
            val player = exoPlayer
            if (player != null) {
                val curIdx = player.currentMediaItemIndex.coerceAtLeast(0)
                val firstNextSurahIdx = (curIdx + 1 until queuedItems.size).firstOrNull {
                    queuedItems[it].surahNumber != curSurah
                }
                if (firstNextSurahIdx != null) {
                    runCatching {
                        player.removeMediaItems(firstNextSurahIdx, queuedItems.size)
                        queuedItems.subList(firstNextSurahIdx, queuedItems.size).clear()
                    }
                }
            }
        } else {
            _state.value = _state.value.copy(stopAfterCurrentSurah = false)
            if (exoPlayer?.isPlaying == true) {
                enqueueUpcomingAyahs(playGeneration)
            }
        }
    }

    fun setInterAyahPauseMs(ms: Int) {
        val safe = ms.coerceIn(0, 5000)
        _state.value = _state.value.copy(interAyahPauseMs = safe)
        syncPlayerQueuePauseMode()
    }

    fun setShadowingGapEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(shadowingGapEnabled = enabled)
        syncPlayerQueuePauseMode()
    }

    private fun syncPlayerQueuePauseMode() {
        val st = _state.value
        val needsGapAfterAyah = st.shadowingGapEnabled || st.interAyahPauseMs > 0
        if (needsGapAfterAyah) {
            preloadJob?.cancel()
            val player = exoPlayer ?: return
            val curIdx = player.currentMediaItemIndex
            if (curIdx in 0 until queuedItems.lastIndex) {
                runCatching {
                    player.removeMediaItems(curIdx + 1, queuedItems.size)
                    queuedItems.subList(curIdx + 1, queuedItems.size).clear()
                }
            }
        }
    }

    private fun startTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                if (usingBackupPlayer) {
                    val mp = backupMediaPlayer
                    if (mp != null && mp.isPlaying) {
                        val pos = mp.currentPosition.toLong().coerceAtLeast(0L)
                        val dur = mp.duration.toLong().coerceAtLeast(0L)
                        updatePositionAndWord(pos, dur)
                    }
                } else {
                    val player = exoPlayer
                    if (player != null && player.isPlaying) {
                        val pos = player.currentPosition.coerceAtLeast(0L)
                        val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                        updatePositionAndWord(pos, dur)
                    }
                }
                delay(100L)
            }
        }
    }

    private fun updatePositionAndWord(posMs: Long, resolvedDurationMs: Long = 0L) {
        val cur = _state.value
        val newDuration = if (resolvedDurationMs > 0L && cur.durationMs != resolvedDurationMs) {
            resolvedDurationMs
        } else {
            cur.durationMs
        }
        val newTimings = if (newDuration != cur.durationMs && activeAyahText.isNotBlank()) {
            val pre = precomputedTimings["${cur.surahNumber}:${cur.ayahNumber}"]
            AssetDataLoader.computeTimingsForAyah(activeAyahText, newDuration, pre)
        } else {
            cur.wordTimings
        }
        val activeWord = when {
            newTimings.isEmpty() -> -1
            else -> {
                val matched = newTimings.indexOfFirst { posMs >= it.startMs && posMs < it.endMs }
                when {
                    matched >= 0 -> matched
                    posMs < newTimings.first().startMs -> 0
                    else -> newTimings.lastIndex
                }
            }
        }
        if (activeWord != cur.currentWordIndex || newDuration != cur.durationMs || abs(posMs - cur.positionMs) >= 100L) {
            _state.value = cur.copy(
                positionMs = posMs,
                durationMs = newDuration,
                wordTimings = newTimings,
                currentWordIndex = activeWord
            )
        }
    }
}

/**
 * Real PCM/WAV Audio Recorder + Waveform Amplitude Extractor for Voice Comparison.
 */
class VoiceRecitationRecorder(private val context: Context) {
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var recordedPcmBytes: ByteArray = ByteArray(0)
    private var outputFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _waveformSamples = MutableStateFlow<List<Float>>(emptyList())
    val waveformSamples: StateFlow<List<Float>> = _waveformSamples.asStateFlow()

    private val _lastWavFile = MutableStateFlow<File?>(null)
    val lastWavFile: StateFlow<File?> = _lastWavFile.asStateFlow()

    private val sampleRate = 16000

    fun startRecording(scope: CoroutineScope) {
        if (_isRecording.value) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        val minBuf = try {
            AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
        } catch (_: Exception) {
            return
        }

        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
        } catch (_: Exception) {
            return
        }
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return
        }

        audioRecord = record
        _waveformSamples.value = emptyList()
        _isRecording.value = true
        try {
            record.startRecording()
        } catch (_: Exception) {
            _isRecording.value = false
            record.release()
            audioRecord = null
            return
        }

        recordingJob = scope.launch(Dispatchers.IO) {
            val pcmOut = ByteArrayOutputStream()
            val shortBuf = ShortArray(minBuf / 2)
            val byteBuf = ByteArray(shortBuf.size * 2)
            val amps = mutableListOf<Float>()
            while (isActive && _isRecording.value) {
                val read = try {
                    record.read(shortBuf, 0, shortBuf.size)
                } catch (_: Exception) {
                    -1
                }
                if (read < 0) break
                if (read > 0) {
                    var peak = 0
                    for (i in 0 until read) {
                        val s = shortBuf[i]
                        val absVal = abs(s.toInt())
                        if (absVal > peak) peak = absVal
                        byteBuf[i * 2] = (s.toInt() and 0xFF).toByte()
                        byteBuf[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
                    }
                    pcmOut.write(byteBuf, 0, read * 2)
                    val norm = (peak / 32767f).coerceIn(0.05f, 1f)
                    amps.add(norm)
                    if (amps.size > 60) amps.removeAt(0)
                    _waveformSamples.value = amps.toList()
                }
            }
            recordedPcmBytes = pcmOut.toByteArray()
            try {
                val file = File(context.cacheDir, "user_recitation.wav")
                writeWavFile(file, recordedPcmBytes, sampleRate)
                outputFile = file
                _lastWavFile.value = file
            } catch (e: Exception) {
                Log.w("VoiceRecitationRecorder", "Failed writing recorded WAV", e)
            }
        }
    }

    suspend fun stopRecording(): File? {
        _isRecording.value = false
        val record = audioRecord
        try {
            record?.stop()
        } catch (_: Exception) {
        }
        val job = recordingJob
        recordingJob = null
        try {
            job?.join()
        } catch (_: Exception) {
        }
        try {
            record?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
        return outputFile
    }

    fun releaseImmediately() {
        _isRecording.value = false
        recordingJob?.cancel()
        recordingJob = null
        val record = audioRecord
        audioRecord = null
        try {
            record?.stop()
        } catch (_: Exception) {
        }
        try {
            record?.release()
        } catch (_: Exception) {
        }
    }

    fun getLastWavBytes(): ByteArray? {
        val f = outputFile ?: return null
        return if (f.exists()) f.readBytes() else null
    }

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int) {
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(totalDataLen)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(pcmData.size)
        }.array()
        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmData)
        }
    }
}

/**
 * Plays user's local WAV recording & Sheikh Mahmoud Khalil Al-Husary's offline Ogg/Opus recitation in sync.
 * Uses Media3 ExoPlayer for Ogg/Opus so playback works cleanly on all Android API levels (API 24+).
 */
@OptIn(UnstableApi::class)
class SynchronizedComparisonPlayer(private val context: Context) {
    private var userPlayer: MediaPlayer? = null
    private var sheikhPlayer: ExoPlayer? = null

    @Volatile
    private var playGeneration: Long = 0L

    suspend fun playBothSynchronized(
        userWavFile: File,
        sheikhLocalFile: File?,
        playUser: Boolean,
        playSheikh: Boolean,
        onError: (String) -> Unit,
        onFinished: () -> Unit
    ) {
        val gen = withContext(Dispatchers.Main) {
            stopAll()
            ++playGeneration
        }
        try {
            val preparedUser = if (playUser && userWavFile.exists() && userWavFile.length() > 44L) {
                withContext(Dispatchers.IO) {
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        FileInputStream(userWavFile).use { setDataSource(it.fd) }
                        prepare()
                    }
                }
            } else null

            if (gen != playGeneration) {
                runCatching { preparedUser?.release() }
                return
            }

            if (playSheikh && (sheikhLocalFile == null || !sheikhLocalFile.exists())) {
                runCatching { preparedUser?.release() }
                withContext(Dispatchers.Main) {
                    if (gen == playGeneration) {
                        onError("تعذّر تجهيز تلاوة الشيخ للمقارنة.")
                        onFinished()
                    }
                }
                return
            }

            withContext(Dispatchers.Main) {
                if (gen != playGeneration) {
                    runCatching { preparedUser?.release() }
                    return@withContext
                }
                userPlayer = preparedUser
                if (playSheikh && sheikhLocalFile != null) {
                    val appCtx = context.applicationContext
                    val attrs = Media3AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build()
                    val loadControl = DefaultLoadControl.Builder()
                        .setBufferDurationsMs(15_000, 45_000, 600, 1_200)
                        .build()
                    val renderersFactory = object : DefaultRenderersFactory(appCtx) {
                        @Suppress("DEPRECATION")
                        override fun buildAudioSink(
                            context: Context,
                            enableFloatOutput: Boolean,
                            enableAudioTrackPlaybackParams: Boolean
                        ): AudioSink {
                            return DefaultAudioSink.Builder(context)
                                .setAudioProcessors(arrayOf(RecitationAudioProcessor()))
                                .setEnableFloatOutput(enableFloatOutput)
                                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                                .build()
                        }
                    }.setEnableDecoderFallback(true)
                    val player = ExoPlayer.Builder(appCtx, renderersFactory)
                        .setLooper(Looper.getMainLooper())
                        .setAudioAttributes(attrs, /* handleAudioFocus = */ false)
                        .setLoadControl(loadControl)
                        .build()
                    sheikhPlayer = player
                    var userDone = preparedUser == null
                    var sheikhDone = false
                    fun checkAllDone() {
                        if (userDone && sheikhDone && gen == playGeneration) onFinished()
                    }
                    preparedUser?.setOnErrorListener { _, _, _ ->
                        if (gen == playGeneration) {
                            stopAll()
                            onError("تعذّر تشغيل تسجيلك الصوتي.")
                            onFinished()
                        }
                        true
                    }
                    preparedUser?.setOnCompletionListener {
                        userDone = true
                        checkAllDone()
                    }
                    player.addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_ENDED) {
                                sheikhDone = true
                                checkAllDone()
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            if (gen == playGeneration) {
                                stopAll()
                                onError("تعذّر تشغيل تلاوة الشيخ للمقارنة.")
                                onFinished()
                            }
                        }
                    })
                    val item = MediaItem.Builder()
                        .setUri(Uri.fromFile(sheikhLocalFile))
                        .setMimeType(MimeTypes.AUDIO_OGG)
                        .build()
                    player.setMediaItem(item)
                    player.prepare()
                    preparedUser?.start()
                    player.play()
                } else if (preparedUser != null) {
                    preparedUser.setOnErrorListener { _, _, _ ->
                        if (gen == playGeneration) {
                            stopAll()
                            onError("تعذّر تشغيل تسجيلك الصوتي.")
                            onFinished()
                        }
                        true
                    }
                    preparedUser.setOnCompletionListener {
                        if (gen == playGeneration) onFinished()
                    }
                    preparedUser.start()
                } else {
                    onFinished()
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                val stillCurrent = gen == playGeneration
                stopAll()
                if (stillCurrent) {
                    onError(e.localizedMessage ?: "تعذّر تشغيل المقارنة")
                    onFinished()
                }
            }
        }
    }

    fun stopAll() {
        playGeneration++
        try {
            userPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            userPlayer?.release()
        } catch (_: Exception) {
        }
        userPlayer = null

        try {
            sheikhPlayer?.stop()
            sheikhPlayer?.release()
        } catch (_: Exception) {
        }
        sheikhPlayer = null
    }
}
