package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import com.example.model.AudioSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates a warm, pleasant harmonic test chord using AudioTrack and attaches
 * real LoudnessEnhancer, Equalizer, BassBoost, and Virtualizer directly to
 * the track's audioSessionId so users can immediately hear every boost & EQ
 * adjustment on all Android devices and emulators.
 *
 * All track and audio effect mutations/releases are guarded by [stateLock] to
 * prevent concurrent stop/release races while AudioTrack is writing frames.
 */
@Suppress("DEPRECATION") // Virtualizer remains standard for pre-Spatializer stereo devices (API 24-37)
class TestTonePlayer(context: Context? = null) {

    private val audioManager: AudioManager? =
        context?.applicationContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val stateLock = Any()
    private var playJob: Job? = null

    private var audioTrack: AudioTrack? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    @Volatile
    private var latestSettings: AudioSettings = AudioSettings()

    @Volatile
    private var sessionToken: Long = 0L

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _spectrum = MutableStateFlow(List(16) { 0f })
    val spectrum: StateFlow<List<Float>> = _spectrum.asStateFlow()

    fun toggle(settings: AudioSettings) {
        if (_isPlaying.value) {
            stop()
        } else {
            start(settings)
        }
    }

    fun start(settings: AudioSettings) {
        val myToken: Long
        val track: AudioTrack

        synchronized(stateLock) {
            latestSettings = settings
            releaseLocked()
            playJob?.cancel()
            playJob = null

            val sampleRate = 44100
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val built = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                _isPlaying.value = false
                return
            }

            if (built.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { built.release() }
                _isPlaying.value = false
                return
            }

            sessionToken += 1L
            myToken = sessionToken
            track = built
            audioTrack = built
            requestFocusLocked()
            attachEffectsLocked(built.audioSessionId)
            applySettingsLocked(latestSettings)
            _isPlaying.value = true
        }

        val sampleRate = 44100
        playJob = scope.launch {
            try {
                synchronized(stateLock) {
                    if (sessionToken != myToken || audioTrack !== track) return@launch
                    track.play()
                }
                val framesPerChunk = 1024
                val buffer = ShortArray(framesPerChunk * 2)
                var sampleIndex = 0L

                val chords = arrayOf(
                    doubleArrayOf(130.81, 196.00, 261.63, 329.63, 392.00), // Cmaj
                    doubleArrayOf(146.83, 220.00, 293.66, 349.23, 440.00), // Dm
                    doubleArrayOf(164.81, 246.94, 329.63, 392.00, 493.88), // Em
                    doubleArrayOf(130.81, 196.00, 261.63, 329.63, 523.25)  // C high
                )

                val chordDurationSamples = sampleRate * 2
                val totalBars = 16

                while (isActive && _isPlaying.value && sessionToken == myToken) {
                    val settingsSnap = latestSettings
                    val chordIdx = ((sampleIndex / chordDurationSamples) % chords.size).toInt()
                    val freqs = chords[chordIdx]
                    val currentBoostFactor = 1f + (settingsSnap.effectiveBoostPercent / 100f) * 0.65f
                    val bassFactor = settingsSnap.bassPercent / 100f

                    var sumSq = 0.0
                    val barEnergies = FloatArray(totalBars)

                    for (frame in 0 until framesPerChunk) {
                        val t = (sampleIndex + frame).toDouble() / sampleRate.toDouble()
                        val chordPos = ((sampleIndex + frame) % chordDurationSamples).toDouble() / chordDurationSamples.toDouble()
                        val pulse = 0.62 + 0.38 * abs(sin(chordPos * PI * 4.0))
                        val fadeInOut = when {
                            chordPos < 0.06 -> chordPos / 0.06
                            chordPos > 0.92 -> (1.0 - chordPos) / 0.08
                            else -> 1.0
                        }
                        val env = pulse * fadeInOut

                        var left = 0.0
                        var right = 0.0
                        for (i in freqs.indices) {
                            val freq = freqs[i]
                            val weight = if (i == 0) 0.36 + bassFactor * 0.14 else 0.16
                            val s = sin(2.0 * PI * freq * t) * weight
                            val pan = i.toDouble() / (freqs.size - 1).coerceAtLeast(1)
                            left += s * (1.0 - pan * 0.35)
                            right += s * (0.65 + pan * 0.35)
                        }

                        val shimmer = sin(2.0 * PI * freqs.last() * 2.0 * t) * 0.05
                        left = (left + shimmer) * env * 0.42
                        right = (right + shimmer) * env * 0.42

                        buffer[frame * 2] = (left * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        buffer[frame * 2 + 1] = (right * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

                        val mono = (abs(left) + abs(right)) * 0.5
                        sumSq += mono * mono
                    }

                    sampleIndex += framesPerChunk
                    val rms = sqrt(sumSq / framesPerChunk).toFloat()
                    val displayAmp = (rms * 3.1f * currentBoostFactor).coerceIn(0f, 1f)

                    val eq = settingsSnap.eqNormalized
                    for (b in 0 until totalBars) {
                        val pos = b.toFloat() / (totalBars - 1)
                        val eqIdx = (pos * (eq.size - 1)).toInt().coerceIn(0, eq.lastIndex.coerceAtLeast(0))
                        val eqBoost = if (eq.isNotEmpty()) (eq[eqIdx] * 0.35f) else 0f
                        val bassLift = if (b < 4) bassFactor * 0.32f * (1f - b / 4f) else 0f
                        val waveRipple = abs(sin((sampleIndex.toDouble() / 7000.0) + b * 0.55)).toFloat()
                        barEnergies[b] = (displayAmp * (0.45f + 0.55f * waveRipple) + eqBoost * displayAmp + bassLift * displayAmp)
                            .coerceIn(0.06f, 1f)
                    }

                    if (sessionToken != myToken || !isActive) break
                    _amplitude.value = displayAmp
                    _spectrum.value = barEnergies.toList()

                    val written = synchronized(stateLock) {
                        if (sessionToken != myToken || audioTrack !== track) {
                            -1
                        } else {
                            try {
                                track.write(buffer, 0, buffer.size, AudioTrack.WRITE_NON_BLOCKING)
                            } catch (_: Throwable) {
                                -1
                            }
                        }
                    }
                    if (written < 0) break
                    if (written == 0) {
                        kotlinx.coroutines.delay(12L)
                    }
                }
            } catch (_: Throwable) {
                // Gracefully exit playback loop if interrupted or audio route drops
            } finally {
                synchronized(stateLock) {
                    if (sessionToken == myToken) {
                        _isPlaying.value = false
                        _amplitude.value = 0f
                        _spectrum.value = List(16) { 0f }
                        releaseLocked()
                    }
                }
            }
        }
    }

    fun applySettings(settings: AudioSettings) {
        synchronized(stateLock) {
            latestSettings = settings
            applySettingsLocked(settings)
        }
    }

    private fun applySettingsLocked(settings: AudioSettings) {
        try {
            loudnessEnhancer?.apply {
                val gain = if (settings.boostEnabled) settings.gainMb else 0
                setTargetGain(gain)
                enabled = settings.boostEnabled && gain > 0
            }
        } catch (_: Throwable) {
        }

        try {
            bassBoost?.apply {
                val strength = ((settings.bassPercent / 100f) * 1000f).toInt().coerceIn(0, 1000).toShort()
                if (strengthSupported) setStrength(strength)
                enabled = settings.bassPercent > 0
            }
        } catch (_: Throwable) {
        }

        try {
            virtualizer?.apply {
                val strength = ((settings.virtualizerPercent / 100f) * 1000f).toInt().coerceIn(0, 1000).toShort()
                if (strengthSupported) setStrength(strength)
                enabled = settings.virtualizerPercent > 0
            }
        } catch (_: Throwable) {
        }

        try {
            equalizer?.let { eq ->
                val range = eq.bandLevelRange
                val min = range[0].toInt()
                val max = range[1].toInt()
                val bands = eq.numberOfBands.toInt()
                var anyNonZero = false
                for (i in 0 until bands) {
                    val norm = settings.eqNormalized.getOrElse(i) { 0f }.coerceIn(-1f, 1f)
                    if (abs(norm) > 0.01f) anyNonZero = true
                    val targetMb = (min + ((norm + 1f) * 0.5f) * (max - min)).toInt().coerceIn(min, max).toShort()
                    eq.setBandLevel(i.toShort(), targetMb)
                }
                eq.enabled = anyNonZero || settings.boostEnabled
            }
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        val jobToCancel: Job?
        synchronized(stateLock) {
            sessionToken += 1L
            _isPlaying.value = false
            jobToCancel = playJob
            playJob = null
            releaseLocked()
            _amplitude.value = 0f
            _spectrum.value = List(16) { 0f }
        }
        jobToCancel?.cancel()
    }

    private fun requestFocusLocked() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonFocusLocked() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun attachEffectsLocked(sessionId: Int) {
        loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
    }

    private fun releaseLocked() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { virtualizer?.release() }
        virtualizer = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
        abandonFocusLocked()
    }
}
