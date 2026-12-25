package com.example.audio

import android.app.NotificationManager
import android.content.Context
import android.database.ContentObserver
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.example.model.AudioOutputType
import com.example.model.AudioSettings
import com.example.model.AudioStreamType
import com.example.model.EngineDiagnostics
import com.example.model.EqBandState
import com.example.model.RingerState
import com.example.model.StreamVolumeState
import com.example.model.defaultEqBands
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Core Android audio engine managing:
 * - Global session 0 audio effects (LoudnessEnhancer, Equalizer, BassBoost, Virtualizer)
 * - Real hardware AudioManager stream volumes (Media, Ring, Alarm, Notification, Call)
 * - Active output device routing detection (Speaker, Wired, Bluetooth, USB)
 * - Live ContentObserver sync with physical hardware volume buttons
 * - Dedicated AudioTrack test tone player for instant audible verification
 */
@Suppress("DEPRECATION") // Virtualizer remains standard for pre-Spatializer stereo devices (API 24-37)
class AudioBoostEngine private constructor(private val appContext: Context) {

    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    val testTonePlayer = TestTonePlayer(appContext)

    private val _streams = MutableStateFlow<List<StreamVolumeState>>(emptyList())
    val streams: StateFlow<List<StreamVolumeState>> = _streams.asStateFlow()

    private val _eqBands = MutableStateFlow<List<EqBandState>>(defaultEqBands())
    val eqBands: StateFlow<List<EqBandState>> = _eqBands.asStateFlow()

    private val _outputType = MutableStateFlow(AudioOutputType.SPEAKER)
    val outputType: StateFlow<AudioOutputType> = _outputType.asStateFlow()

    private val _outputDeviceName = MutableStateFlow("")
    val outputDeviceName: StateFlow<String> = _outputDeviceName.asStateFlow()

    private val _ringerState = MutableStateFlow(RingerState.NORMAL)
    val ringerState: StateFlow<RingerState> = _ringerState.asStateFlow()

    private val _diagnostics = MutableStateFlow(EngineDiagnostics())
    val diagnostics: StateFlow<EngineDiagnostics> = _diagnostics.asStateFlow()

    private val previousNonZeroLevels = mutableMapOf<AudioStreamType, Int>()
    private var savedSnapshot: Map<AudioStreamType, Int>? = null
    private var currentSettings: AudioSettings = AudioSettings()
    private var lastWasHeadphone = false
    private var onHeadphoneConnectedListener: (() -> Unit)? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private var loudnessRetryAttempted = false

    private val volumeObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val key = uri?.lastPathSegment.orEmpty()
            if (uri == null || key.isEmpty() || key.contains("volume") || key.contains("ringer") || key.contains("zen_mode")) {
                refreshHardwareState()
            }
        }
    }

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val prevHeadphone = lastWasHeadphone
            refreshOutputDevice()
            if (!prevHeadphone && lastWasHeadphone) {
                onHeadphoneConnectedListener?.invoke()
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshOutputDevice()
        }
    }

    init {
        initGlobalEffects()
        refreshHardwareState()
        registerObservers()
    }

    fun setOnHeadphoneConnectedListener(listener: (() -> Unit)?) {
        onHeadphoneConnectedListener = listener
    }

    private fun registerObservers() {
        runCatching {
            appContext.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                volumeObserver
            )
        }
        runCatching {
            audioManager.registerAudioDeviceCallback(deviceCallback, mainHandler)
        }
    }

    private fun initGlobalEffects() {
        var loudnessOk = false
        var eqOk = false
        var bassOk = false
        var virtOk = false
        var errMsg: String? = null

        try {
            loudnessEnhancer?.release()
            loudnessEnhancer = LoudnessEnhancer(0)
            loudnessOk = true
        } catch (t: Throwable) {
            loudnessEnhancer = null
            errMsg = t.message
        }

        try {
            equalizer?.release()
            equalizer = Equalizer(0, 0)
            eqOk = true
            readEqualizerBands()
        } catch (t: Throwable) {
            equalizer = null
            if (errMsg == null) errMsg = t.message
        }

        try {
            bassBoost?.release()
            bassBoost = BassBoost(0, 0)
            bassOk = true
        } catch (_: Throwable) {
            bassBoost = null
        }

        try {
            virtualizer?.release()
            virtualizer = Virtualizer(0, 0)
            virtOk = true
        } catch (_: Throwable) {
            virtualizer = null
        }

        val sampleRate = runCatching {
            audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
        }.getOrNull() ?: 48000

        _diagnostics.value = EngineDiagnostics(
            loudnessGlobalSupported = loudnessOk,
            eqGlobalSupported = eqOk,
            bassGlobalSupported = bassOk,
            virtualizerGlobalSupported = virtOk,
            sampleRateHz = sampleRate,
            dndAccessGranted = notificationManager.isNotificationPolicyAccessGranted,
            lastError = errMsg
        )
    }

    private fun readEqualizerBands() {
        val eq = equalizer ?: return
        try {
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val count = eq.numberOfBands.toInt().coerceAtMost(8)
            val bands = mutableListOf<EqBandState>()
            for (i in 0 until count) {
                val centerMilliHz = eq.getCenterFreq(i.toShort())
                val centerHz = (centerMilliHz / 1000).coerceAtLeast(1)
                bands.add(
                    EqBandState(
                        index = i.toShort(),
                        centerFreqHz = centerHz,
                        label = formatFreqLabel(centerHz),
                        minMb = minMb,
                        maxMb = maxMb,
                        levelMb = eq.getBandLevel(i.toShort()).toInt()
                    )
                )
            }
            if (bands.isNotEmpty()) {
                _eqBands.value = bands
            }
        } catch (_: Throwable) {
            _eqBands.value = defaultEqBands()
        }
    }

    private fun formatFreqLabel(hz: Int): String {
        return if (hz >= 1000) {
            val k = hz / 1000f
            if (k == k.toInt().toFloat()) "${k.toInt()} kHz" else "%.1f kHz".format(java.util.Locale.US, k)
        } else {
            "$hz Hz"
        }
    }

    fun applySettings(settings: AudioSettings) {
        currentSettings = settings
        val gainMb = settings.gainMb
        val shouldEnableBoost = settings.boostEnabled && gainMb > 0

        if (loudnessEnhancer == null && shouldEnableBoost && !loudnessRetryAttempted) {
            loudnessRetryAttempted = true
            loudnessEnhancer = runCatching { LoudnessEnhancer(0) }.getOrNull()
            if (loudnessEnhancer != null) {
                _diagnostics.value = _diagnostics.value.copy(loudnessGlobalSupported = true)
            }
        }

        try {
            loudnessEnhancer?.apply {
                setTargetGain(gainMb)
                enabled = shouldEnableBoost
            }
        } catch (_: Throwable) {
            // Attempt one safe recovery if OEM invalidated global session 0 handle
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = runCatching {
                LoudnessEnhancer(0).apply {
                    setTargetGain(gainMb)
                    enabled = shouldEnableBoost
                }
            }.getOrNull()
            _diagnostics.value = _diagnostics.value.copy(loudnessGlobalSupported = loudnessEnhancer != null)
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

        val currentBands = _eqBands.value
        val updatedBands = currentBands.mapIndexed { idx, band ->
            val norm = settings.eqNormalized.getOrElse(idx) { 0f }.coerceIn(-1f, 1f)
            val targetMb = (band.minMb + ((norm + 1f) * 0.5f) * (band.maxMb - band.minMb))
                .toInt()
                .coerceIn(band.minMb, band.maxMb)
            band.copy(levelMb = targetMb)
        }
        _eqBands.value = updatedBands

        try {
            equalizer?.let { eq ->
                var anyNonZero = false
                updatedBands.forEach { band ->
                    if (abs(band.normalizedLevel) > 0.01f) anyNonZero = true
                    eq.setBandLevel(band.index, band.levelMb.toShort())
                }
                // Only enable Equalizer when a band is actually adjusted to avoid OEM flat-EQ attenuation
                eq.enabled = anyNonZero
            }
        } catch (_: Throwable) {
        }

        testTonePlayer.applySettings(settings)
    }

    fun refreshHardwareState() {
        val list = AudioStreamType.entries.map { type ->
            val androidStream = type.toAndroidStream()
            val max = runCatching { audioManager.getStreamMaxVolume(androidStream) }.getOrDefault(15).coerceAtLeast(1)
            val cur = runCatching { audioManager.getStreamVolume(androidStream) }.getOrDefault(0).coerceIn(0, max)
            if (cur > 0) {
                previousNonZeroLevels[type] = cur
            }
            val prev = previousNonZeroLevels[type] ?: (max / 2).coerceAtLeast(1)
            StreamVolumeState(
                type = type,
                current = cur,
                max = max,
                muted = cur == 0,
                previousNonZero = prev
            )
        }
        _streams.value = list

        val ringer = when (runCatching { audioManager.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)) {
            AudioManager.RINGER_MODE_VIBRATE -> RingerState.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> RingerState.SILENT
            else -> RingerState.NORMAL
        }
        _ringerState.value = ringer

        _diagnostics.value = _diagnostics.value.copy(
            dndAccessGranted = notificationManager.isNotificationPolicyAccessGranted
        )

        refreshOutputDevice()
    }

    private fun refreshOutputDevice() {
        val outputs = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
        var chosenType = AudioOutputType.SPEAKER
        var chosenName = ""

        val bt = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }
        val usb = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET)
        }
        val wired = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        }

        when {
            bt != null -> {
                chosenType = AudioOutputType.BLUETOOTH
                chosenName = bt.productName?.toString().orEmpty()
            }
            usb != null -> {
                chosenType = AudioOutputType.USB
                chosenName = usb.productName?.toString().orEmpty()
            }
            wired != null -> {
                chosenType = AudioOutputType.WIRED_HEADPHONES
                chosenName = wired.productName?.toString().orEmpty()
            }
            else -> {
                chosenType = AudioOutputType.SPEAKER
                chosenName = ""
            }
        }

        lastWasHeadphone = chosenType == AudioOutputType.BLUETOOTH ||
            chosenType == AudioOutputType.WIRED_HEADPHONES ||
            chosenType == AudioOutputType.USB

        _outputType.value = chosenType
        _outputDeviceName.value = chosenName
    }

    /**
     * Returns true if volume change succeeded, false if blocked by DND or system policy.
     */
    fun setStreamVolume(type: AudioStreamType, level: Int): Boolean {
        val androidStream = type.toAndroidStream()
        val max = runCatching { audioManager.getStreamMaxVolume(androidStream) }.getOrDefault(15)
        val clamped = level.coerceIn(0, max)
        return try {
            if (clamped > 0) previousNonZeroLevels[type] = clamped
            audioManager.setStreamVolume(androidStream, clamped, 0)
            refreshHardwareState()
            true
        } catch (_: SecurityException) {
            refreshHardwareState()
            false
        } catch (_: Throwable) {
            refreshHardwareState()
            false
        }
    }

    fun toggleMute(type: AudioStreamType): Boolean {
        val current = _streams.value.firstOrNull { it.type == type } ?: return false
        return if (current.current > 0) {
            previousNonZeroLevels[type] = current.current
            setStreamVolume(type, 0)
        } else {
            val restore = (previousNonZeroLevels[type] ?: (current.max / 2)).coerceIn(1, current.max)
            setStreamVolume(type, restore)
        }
    }

    fun setRingerMode(state: RingerState): Boolean {
        val mode = when (state) {
            RingerState.NORMAL -> AudioManager.RINGER_MODE_NORMAL
            RingerState.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            RingerState.SILENT -> AudioManager.RINGER_MODE_SILENT
        }
        return try {
            audioManager.ringerMode = mode
            refreshHardwareState()
            true
        } catch (_: SecurityException) {
            refreshHardwareState()
            false
        }
    }

    fun maxAllStreams(): Boolean {
        savedSnapshot = _streams.value.associate { it.type to it.current }
        var allOk = true
        for (stream in _streams.value) {
            if (stream.type == AudioStreamType.CALL) {
                continue
            }
            val ok = try {
                previousNonZeroLevels[stream.type] = stream.max
                audioManager.setStreamVolume(stream.type.toAndroidStream(), stream.max, 0)
                true
            } catch (_: Throwable) {
                false
            }
            if (!ok) allOk = false
        }
        refreshHardwareState()
        return allOk
    }

    fun canRestoreVolumes(): Boolean = savedSnapshot != null

    fun restoreSavedStreams() {
        val snap = savedSnapshot ?: return
        snap.forEach { (type, level) ->
            runCatching {
                val max = audioManager.getStreamMaxVolume(type.toAndroidStream())
                val clamped = level.coerceIn(0, max)
                if (clamped > 0) previousNonZeroLevels[type] = clamped
                audioManager.setStreamVolume(type.toAndroidStream(), clamped, 0)
            }
        }
        savedSnapshot = null
        refreshHardwareState()
    }

    fun toggleTestTone(settings: AudioSettings) {
        testTonePlayer.toggle(settings)
    }

    fun stopTestTone() {
        testTonePlayer.stop()
    }

    fun isHeadphoneConnected(): Boolean = lastWasHeadphone

    fun reinitializeEffects() {
        loudnessRetryAttempted = false
        initGlobalEffects()
        applySettings(currentSettings)
        refreshHardwareState()
    }

    private fun AudioStreamType.toAndroidStream(): Int = when (this) {
        AudioStreamType.MEDIA -> AudioManager.STREAM_MUSIC
        AudioStreamType.RING -> AudioManager.STREAM_RING
        AudioStreamType.ALARM -> AudioManager.STREAM_ALARM
        AudioStreamType.NOTIFICATION -> AudioManager.STREAM_NOTIFICATION
        AudioStreamType.CALL -> AudioManager.STREAM_VOICE_CALL
    }

    companion object {
        @Volatile
        private var INSTANCE: AudioBoostEngine? = null

        fun getInstance(context: Context): AudioBoostEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AudioBoostEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
