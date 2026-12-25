package com.example.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioBoostEngine
import com.example.audio.AudioBoostService
import com.example.data.AudioPreferencesRepository
import com.example.model.AppTab
import com.example.model.AudioLanguage
import com.example.model.AudioPreset
import com.example.model.AudioPresets
import com.example.model.AudioSettings
import com.example.model.AudioStreamType
import com.example.model.AudioUiState
import com.example.model.PresetId
import com.example.model.RingerState
import com.example.model.SnackbarKind
import com.example.model.SnackbarMessage
import com.example.model.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val engine = AudioBoostEngine.getInstance(appContext)
    private val repository = AudioPreferencesRepository(appContext)

    private val _uiState = MutableStateFlow(
        AudioUiState(
            streams = engine.streams.value,
            eqBands = engine.eqBands.value,
            outputType = engine.outputType.value,
            outputDeviceName = engine.outputDeviceName.value,
            ringerState = engine.ringerState.value,
            diagnostics = engine.diagnostics.value
        )
    )
    val uiState: StateFlow<AudioUiState> = _uiState.asStateFlow()

    private var snackCounter = 0L
    private var saveJob: Job? = null
    private var serviceUpdateJob: Job? = null
    private var pendingHighBoostPresetId: PresetId? = null

    init {
        engine.setOnHeadphoneConnectedListener {
            viewModelScope.launch {
                val current = _uiState.value.settings
                if (current.autoSafeHeadphones && current.effectiveBoostPercent > 20) {
                    val lowered = current.copy(boostPercent = 20, activePresetId = PresetId.CUSTOM)
                    applyAndPersist(lowered)
                    emitSnackbar(SnackbarKind.HEADPHONES_AUTO_SAFE)
                }
            }
        }

        viewModelScope.launch {
            val saved = repository.settingsFlow.first()
            engine.applySettings(saved)
            _uiState.update { it.copy(settings = saved) }
            if (saved.backgroundServiceEnabled) {
                AudioBoostService.startOrUpdate(appContext, saved)
            }
        }

        viewModelScope.launch {
            engine.streams.collect { streams ->
                _uiState.update { it.copy(streams = streams) }
            }
        }
        viewModelScope.launch {
            engine.eqBands.collect { bands ->
                _uiState.update { it.copy(eqBands = bands) }
            }
        }
        viewModelScope.launch {
            engine.outputType.collect { outType ->
                _uiState.update { it.copy(outputType = outType) }
            }
        }
        viewModelScope.launch {
            engine.outputDeviceName.collect { name ->
                _uiState.update { it.copy(outputDeviceName = name) }
            }
        }
        viewModelScope.launch {
            engine.ringerState.collect { ringer ->
                _uiState.update { it.copy(ringerState = ringer) }
            }
        }
        viewModelScope.launch {
            engine.diagnostics.collect { diag ->
                _uiState.update { it.copy(diagnostics = diag) }
            }
        }
        viewModelScope.launch {
            engine.testTonePlayer.isPlaying.collect { playing ->
                _uiState.update { it.copy(isTestTonePlaying = playing) }
            }
        }
        viewModelScope.launch {
            engine.testTonePlayer.amplitude.collect { amp ->
                _uiState.update { it.copy(testToneAmplitude = amp) }
            }
        }
        viewModelScope.launch {
            engine.testTonePlayer.spectrum.collect { spec ->
                _uiState.update { it.copy(testToneSpectrum = spec) }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleSettingsSheet(show: Boolean) {
        if (show) {
            engine.refreshHardwareState()
        }
        _uiState.update { it.copy(showSettingsSheet = show) }
    }

    fun toggleBoostPower() {
        val current = _uiState.value.settings
        val next = current.copy(boostEnabled = !current.boostEnabled)
        applyAndPersist(next)
    }

    fun setBoostPercent(extraPercent: Int, bypassWarningCheck: Boolean = false) {
        if (_uiState.value.pendingHighBoostPercent != null && !bypassWarningCheck) {
            return
        }
        val current = _uiState.value.settings
        val clamped = extraPercent.coerceIn(0, current.maxAllowedBoostPercent)
        val total = 100 + clamped

        if (
            !bypassWarningCheck &&
            !current.highBoostWarningAccepted &&
            total > AudioSettings.HIGH_BOOST_WARNING_TOTAL_PERCENT &&
            current.totalVolumePercent <= AudioSettings.HIGH_BOOST_WARNING_TOTAL_PERCENT
        ) {
            pendingHighBoostPresetId = null
            _uiState.update { it.copy(pendingHighBoostPercent = clamped) }
            return
        }

        val next = current.copy(
            boostEnabled = clamped > 0 || current.boostEnabled,
            boostPercent = clamped,
            activePresetId = PresetId.CUSTOM
        )
        applyAndPersist(next)
    }

    fun confirmHighBoostWarning() {
        val pending = _uiState.value.pendingHighBoostPercent ?: return
        val presetId = pendingHighBoostPresetId ?: PresetId.CUSTOM
        pendingHighBoostPresetId = null
        val current = _uiState.value.settings
        val next = current.copy(
            highBoostWarningAccepted = true,
            boostEnabled = true,
            boostPercent = pending.coerceIn(0, current.maxAllowedBoostPercent),
            activePresetId = presetId
        )
        _uiState.update { it.copy(pendingHighBoostPercent = null) }
        applyAndPersist(next, immediateServiceUpdate = true, immediatePersist = true)
    }

    fun dismissHighBoostWarning() {
        pendingHighBoostPresetId = null
        val current = _uiState.value.settings
        val safeBoost = (AudioSettings.HIGH_BOOST_WARNING_TOTAL_PERCENT - 100)
            .coerceIn(0, current.maxAllowedBoostPercent)
        val next = if (current.boostPercent > safeBoost) current.copy(boostPercent = safeBoost) else current
        _uiState.update { it.copy(pendingHighBoostPercent = null) }
        applyAndPersist(next, immediateServiceUpdate = true, immediatePersist = true)
    }

    fun resetBoost() {
        val current = _uiState.value.settings
        val next = current.copy(boostPercent = 0, boostEnabled = false, activePresetId = PresetId.NORMAL)
        applyAndPersist(next)
        emitSnackbar(SnackbarKind.BOOST_RESET)
    }

    fun setBassPercent(percent: Int) {
        val current = _uiState.value.settings
        val next = current.copy(
            bassPercent = percent.coerceIn(0, 100),
            activePresetId = PresetId.CUSTOM
        )
        applyAndPersist(next)
    }

    fun setVirtualizerPercent(percent: Int) {
        val current = _uiState.value.settings
        val next = current.copy(
            virtualizerPercent = percent.coerceIn(0, 100),
            activePresetId = PresetId.CUSTOM
        )
        applyAndPersist(next)
    }

    fun setEqBandNormalized(bandIndex: Int, normalized: Float) {
        val current = _uiState.value.settings
        val size = _uiState.value.eqBands.size.coerceAtLeast(5)
        val mutable = current.eqNormalized.toMutableList()
        while (mutable.size < size) mutable.add(0f)
        if (bandIndex in mutable.indices) {
            mutable[bandIndex] = normalized.coerceIn(-1f, 1f)
        }
        val next = current.copy(
            eqNormalized = mutable,
            activePresetId = PresetId.CUSTOM
        )
        applyAndPersist(next)
    }

    fun resetEqualizerFlat() {
        val current = _uiState.value.settings
        val bandCount = _uiState.value.eqBands.size.coerceAtLeast(5)
        val next = current.copy(
            eqNormalized = List(bandCount) { 0f },
            bassPercent = 0,
            virtualizerPercent = 0,
            activePresetId = PresetId.CUSTOM
        )
        applyAndPersist(next)
        emitSnackbar(SnackbarKind.EQ_RESET)
    }

    fun applyPreset(preset: AudioPreset) {
        val current = _uiState.value.settings
        val desiredBoost = preset.boostPercent.coerceIn(0, current.maxAllowedBoostPercent)
        val total = 100 + desiredBoost
        val bandCount = _uiState.value.eqBands.size.coerceAtLeast(5)
        val eqList = List(bandCount) { idx ->
            preset.eqNormalized.getOrElse(idx) { 0f }
        }
        val next = current.copy(
            boostEnabled = preset.id != PresetId.NORMAL,
            boostPercent = desiredBoost,
            bassPercent = preset.bassPercent,
            virtualizerPercent = preset.virtualizerPercent,
            eqNormalized = eqList,
            activePresetId = preset.id
        )

        if (!current.highBoostWarningAccepted && total > AudioSettings.HIGH_BOOST_WARNING_TOTAL_PERCENT) {
            // Apply EQ/bass/virtualizer immediately, confirm high boost separately while preserving presetId
            pendingHighBoostPresetId = preset.id
            applyAndPersist(
                next.copy(boostPercent = (AudioSettings.HIGH_BOOST_WARNING_TOTAL_PERCENT - 100)),
                immediateServiceUpdate = true,
                immediatePersist = true
            )
            _uiState.update { it.copy(pendingHighBoostPercent = desiredBoost) }
        } else {
            pendingHighBoostPresetId = null
            applyAndPersist(next, immediateServiceUpdate = true, immediatePersist = true)
        }
    }

    fun applyPresetById(id: PresetId) {
        AudioPresets.byId(id)?.let { applyPreset(it) }
    }

    fun setStreamVolume(type: AudioStreamType, level: Int) {
        val ok = engine.setStreamVolume(type, level)
        if (!ok && (type == AudioStreamType.RING || type == AudioStreamType.NOTIFICATION)) {
            emitSnackbar(SnackbarKind.DND_PERMISSION_NEEDED)
        }
    }

    fun toggleStreamMute(type: AudioStreamType) {
        val ok = engine.toggleMute(type)
        if (!ok && (type == AudioStreamType.RING || type == AudioStreamType.NOTIFICATION)) {
            emitSnackbar(SnackbarKind.DND_PERMISSION_NEEDED)
        }
    }

    fun setRingerMode(state: RingerState) {
        val ok = engine.setRingerMode(state)
        if (!ok) {
            emitSnackbar(SnackbarKind.DND_PERMISSION_NEEDED)
        }
    }

    fun maxAllStreams() {
        val ok = engine.maxAllStreams()
        if (ok) {
            emitSnackbar(SnackbarKind.MAX_ALL_APPLIED)
        } else {
            emitSnackbar(SnackbarKind.DND_PERMISSION_NEEDED)
        }
    }

    fun restoreSavedStreams() {
        engine.restoreSavedStreams()
        emitSnackbar(SnackbarKind.VOLUMES_RESTORED)
    }

    fun canRestoreVolumes(): Boolean = engine.canRestoreVolumes()

    fun openDndSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }

    fun toggleTestTone() {
        engine.toggleTestTone(_uiState.value.settings)
    }

    fun setSafetyCapTotalPercent(totalPercent: Int) {
        val current = _uiState.value.settings
        val cap = totalPercent.coerceIn(120, 200)
        val clampedBoost = current.boostPercent.coerceIn(0, cap - 100)
        val next = current.copy(
            safetyCapTotalPercent = cap,
            boostPercent = clampedBoost
        )
        applyAndPersist(next)
    }

    fun setAutoSafeHeadphones(enabled: Boolean) {
        val next = _uiState.value.settings.copy(autoSafeHeadphones = enabled)
        applyAndPersist(next)
    }

    fun setBackgroundServiceEnabled(enabled: Boolean) {
        serviceUpdateJob?.cancel()
        serviceUpdateJob = null
        val next = _uiState.value.settings.copy(backgroundServiceEnabled = enabled)
        applyAndPersist(
            settings = next,
            immediateServiceUpdate = enabled,
            immediatePersist = true
        )
        if (enabled) {
            emitSnackbar(SnackbarKind.SERVICE_STARTED)
        } else {
            AudioBoostService.stop(appContext)
            emitSnackbar(SnackbarKind.SERVICE_STOPPED)
        }
    }

    fun notifyNotificationPermissionDenied() {
        emitSnackbar(SnackbarKind.NOTIFICATION_DENIED)
    }

    fun setLanguage(language: AudioLanguage) {
        val next = _uiState.value.settings.copy(language = language)
        applyAndPersist(next, immediateServiceUpdate = true, immediatePersist = true)
    }

    fun setThemeMode(mode: ThemeMode) {
        val next = _uiState.value.settings.copy(themeMode = mode)
        applyAndPersist(next, immediatePersist = true)
    }

    fun recheckAudioEngine() {
        engine.reinitializeEffects()
    }

    fun refreshOnResume() {
        engine.refreshHardwareState()
    }

    fun flushPendingSave() {
        if (saveJob?.isActive == true) {
            saveJob?.cancel()
            val snapshot = _uiState.value.settings
            viewModelScope.launch {
                repository.saveSettings(snapshot)
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarEvent = null) }
    }

    private fun applyAndPersist(
        settings: AudioSettings,
        immediateServiceUpdate: Boolean = false,
        immediatePersist: Boolean = false
    ) {
        engine.applySettings(settings)
        _uiState.update { it.copy(settings = settings) }

        if (settings.backgroundServiceEnabled) {
            serviceUpdateJob?.cancel()
            if (immediateServiceUpdate) {
                AudioBoostService.startOrUpdate(appContext, settings)
            } else {
                serviceUpdateJob = viewModelScope.launch {
                    delay(180L)
                    AudioBoostService.startOrUpdate(appContext, _uiState.value.settings)
                }
            }
        }

        saveJob?.cancel()
        if (immediatePersist) {
            viewModelScope.launch {
                repository.saveSettings(settings)
            }
        } else {
            saveJob = viewModelScope.launch {
                delay(160L)
                repository.saveSettings(_uiState.value.settings)
            }
        }
    }

    private fun emitSnackbar(kind: SnackbarKind) {
        snackCounter += 1L
        _uiState.update { it.copy(snackbarEvent = SnackbarMessage(snackCounter, kind)) }
    }

    override fun onCleared() {
        engine.stopTestTone()
        super.onCleared()
    }
}
