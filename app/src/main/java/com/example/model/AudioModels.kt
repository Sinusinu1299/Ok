package com.example.model

enum class AppTab {
    BOOST,
    EQUALIZER,
    MIXER
}

enum class AudioLanguage(val code: String) {
    HINDI("hi"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AudioLanguage =
            entries.firstOrNull { it.code == code } ?: HINDI
    }
}

enum class ThemeMode(val key: String) {
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class AudioOutputType {
    SPEAKER,
    WIRED_HEADPHONES,
    BLUETOOTH,
    USB,
    EARPIECE
}

enum class RingerState {
    NORMAL,
    VIBRATE,
    SILENT
}

enum class AudioStreamType {
    MEDIA,
    RING,
    ALARM,
    NOTIFICATION,
    CALL
}

data class StreamVolumeState(
    val type: AudioStreamType,
    val current: Int,
    val max: Int,
    val muted: Boolean = current == 0,
    val previousNonZero: Int = if (current > 0) current else (max / 2).coerceAtLeast(1)
) {
    val fraction: Float
        get() = if (max > 0) current.toFloat() / max.toFloat() else 0f

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)
}

data class EqBandState(
    val index: Short,
    val centerFreqHz: Int,
    val label: String,
    val minMb: Int,
    val maxMb: Int,
    val levelMb: Int
) {
    val normalizedLevel: Float
        get() {
            val range = (maxMb - minMb).toFloat()
            if (range <= 0f) return 0f
            return (((levelMb - minMb).toFloat() / range) * 2f - 1f).coerceIn(-1f, 1f)
        }

    val levelDb: Float
        get() = levelMb / 100f
}

enum class PresetId(val key: String) {
    NORMAL("normal"),
    MUSIC("music"),
    MOVIE("movie"),
    VOICE("voice"),
    BASS("bass"),
    MAX("max"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): PresetId =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

data class AudioPreset(
    val id: PresetId,
    val boostPercent: Int,
    val bassPercent: Int,
    val virtualizerPercent: Int,
    /** 5 normalized band values in -1f..1f */
    val eqNormalized: List<Float>
)

object AudioPresets {
    val all: List<AudioPreset> = listOf(
        AudioPreset(
            id = PresetId.NORMAL,
            boostPercent = 0,
            bassPercent = 0,
            virtualizerPercent = 0,
            eqNormalized = listOf(0f, 0f, 0f, 0f, 0f)
        ),
        AudioPreset(
            id = PresetId.MUSIC,
            boostPercent = 25,
            bassPercent = 45,
            virtualizerPercent = 30,
            eqNormalized = listOf(0.45f, 0.15f, -0.05f, 0.25f, 0.40f)
        ),
        AudioPreset(
            id = PresetId.MOVIE,
            boostPercent = 35,
            bassPercent = 55,
            virtualizerPercent = 65,
            eqNormalized = listOf(0.50f, 0.10f, 0.25f, 0.35f, 0.30f)
        ),
        AudioPreset(
            id = PresetId.VOICE,
            boostPercent = 40,
            bassPercent = 10,
            virtualizerPercent = 15,
            eqNormalized = listOf(-0.30f, 0.20f, 0.65f, 0.55f, 0.10f)
        ),
        AudioPreset(
            id = PresetId.BASS,
            boostPercent = 30,
            bassPercent = 90,
            virtualizerPercent = 35,
            eqNormalized = listOf(0.85f, 0.55f, 0.05f, -0.10f, 0.15f)
        ),
        AudioPreset(
            id = PresetId.MAX,
            boostPercent = 100,
            bassPercent = 50,
            virtualizerPercent = 40,
            eqNormalized = listOf(0.40f, 0.30f, 0.45f, 0.40f, 0.35f)
        )
    )

    fun byId(id: PresetId): AudioPreset? = all.firstOrNull { it.id == id }
}

data class EngineDiagnostics(
    val loudnessGlobalSupported: Boolean = false,
    val eqGlobalSupported: Boolean = false,
    val bassGlobalSupported: Boolean = false,
    val virtualizerGlobalSupported: Boolean = false,
    val sampleRateHz: Int = 48000,
    val dndAccessGranted: Boolean = true,
    val lastError: String? = null
) {
    val hasAnyGlobalEffect: Boolean
        get() = loudnessGlobalSupported || eqGlobalSupported || bassGlobalSupported || virtualizerGlobalSupported
}

data class AudioSettings(
    val boostEnabled: Boolean = true,
    /** Extra boost over 100% phone volume: 0..100 maps to total display 100%..200% */
    val boostPercent: Int = 0,
    val bassPercent: Int = 0,
    val virtualizerPercent: Int = 0,
    val eqNormalized: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val activePresetId: PresetId = PresetId.NORMAL,
    /** Safety limit expressed as total volume % (120..200) */
    val safetyCapTotalPercent: Int = 160,
    val highBoostWarningAccepted: Boolean = false,
    val autoSafeHeadphones: Boolean = true,
    val backgroundServiceEnabled: Boolean = false,
    val language: AudioLanguage = AudioLanguage.HINDI,
    val themeMode: ThemeMode = ThemeMode.DARK
) {
    val maxAllowedBoostPercent: Int
        get() = (safetyCapTotalPercent - 100).coerceIn(20, 100)

    val effectiveBoostPercent: Int
        get() = if (boostEnabled) boostPercent.coerceIn(0, maxAllowedBoostPercent) else 0

    val totalVolumePercent: Int
        get() = 100 + effectiveBoostPercent

    /** Max gain of +15.0 dB (1500 mB) at 100% extra boost (200% total) */
    val gainMb: Int
        get() = ((effectiveBoostPercent / 100f) * MAX_GAIN_MB).toInt()

    val gainDb: Float
        get() = gainMb / 100f

    companion object {
        const val MAX_GAIN_MB = 1500
        const val HIGH_BOOST_WARNING_TOTAL_PERCENT = 140
    }
}

data class AudioUiState(
    val settings: AudioSettings = AudioSettings(),
    val streams: List<StreamVolumeState> = emptyList(),
    val eqBands: List<EqBandState> = defaultEqBands(),
    val outputType: AudioOutputType = AudioOutputType.SPEAKER,
    val outputDeviceName: String = "",
    val ringerState: RingerState = RingerState.NORMAL,
    val diagnostics: EngineDiagnostics = EngineDiagnostics(),
    val isTestTonePlaying: Boolean = false,
    val testToneAmplitude: Float = 0f,
    val testToneSpectrum: List<Float> = List(16) { 0f },
    val activeTab: AppTab = AppTab.BOOST,
    val showSettingsSheet: Boolean = false,
    val pendingHighBoostPercent: Int? = null,
    val snackbarEvent: SnackbarMessage? = null
) {
    val mediaStream: StreamVolumeState
        get() = streams.firstOrNull { it.type == AudioStreamType.MEDIA }
            ?: StreamVolumeState(AudioStreamType.MEDIA, current = 8, max = 15)
}

data class SnackbarMessage(
    val id: Long,
    val kind: SnackbarKind
)

enum class SnackbarKind {
    DND_PERMISSION_NEEDED,
    HEADPHONES_AUTO_SAFE,
    MAX_ALL_APPLIED,
    VOLUMES_RESTORED,
    BOOST_RESET,
    EQ_RESET,
    SERVICE_STARTED,
    SERVICE_STOPPED,
    NOTIFICATION_DENIED,
    VOLUME_CALL_PROTECTED
}

fun defaultEqBands(): List<EqBandState> = listOf(
    EqBandState(0, 60, "60 Hz", -1500, 1500, 0),
    EqBandState(1, 230, "230 Hz", -1500, 1500, 0),
    EqBandState(2, 910, "910 Hz", -1500, 1500, 0),
    EqBandState(3, 3600, "3.6 kHz", -1500, 1500, 0),
    EqBandState(4, 14000, "14 kHz", -1500, 1500, 0)
)
