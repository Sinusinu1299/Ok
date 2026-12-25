package com.example.ui.strings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.model.AudioLanguage
import com.example.model.AudioOutputType
import com.example.model.AudioStreamType
import com.example.model.PresetId
import com.example.model.RingerState
import com.example.model.SnackbarKind

@Immutable
data class LocalizedCopy(
    val language: AudioLanguage
) {
    private val isHi: Boolean get() = language == AudioLanguage.HINDI

    @Composable
    @ReadOnlyComposable
    private fun pick(hiRes: Int, enRes: Int): String = stringResource(if (isHi) hiRes else enRes)

    val appName: String @Composable @ReadOnlyComposable get() = pick(R.string.app_name, R.string.app_name_en)
    val navBoost: String @Composable @ReadOnlyComposable get() = pick(R.string.nav_boost, R.string.nav_boost_en)
    val navEq: String @Composable @ReadOnlyComposable get() = pick(R.string.nav_eq, R.string.nav_eq_en)
    val navMixer: String @Composable @ReadOnlyComposable get() = pick(R.string.nav_mixer, R.string.nav_mixer_en)

    @Composable @ReadOnlyComposable
    fun outputLabel(type: AudioOutputType): String = when (type) {
        AudioOutputType.SPEAKER -> pick(R.string.output_speaker, R.string.output_speaker_en)
        AudioOutputType.WIRED_HEADPHONES -> pick(R.string.output_wired, R.string.output_wired_en)
        AudioOutputType.BLUETOOTH -> pick(R.string.output_bluetooth, R.string.output_bluetooth_en)
        AudioOutputType.USB -> pick(R.string.output_usb, R.string.output_usb_en)
        AudioOutputType.EARPIECE -> pick(R.string.output_earpiece, R.string.output_earpiece_en)
    }

    val statusBoostActive: String @Composable @ReadOnlyComposable get() = pick(R.string.status_boost_active, R.string.status_boost_active_en)
    val statusBoostOff: String @Composable @ReadOnlyComposable get() = pick(R.string.status_boost_off, R.string.status_boost_off_en)
    val statusEngineGlobal: String @Composable @ReadOnlyComposable get() = pick(R.string.status_engine_global, R.string.status_engine_global_en)
    val statusEngineSystem: String @Composable @ReadOnlyComposable get() = pick(R.string.status_engine_system, R.string.status_engine_system_en)
    val statusCautionZone: String @Composable @ReadOnlyComposable get() = pick(R.string.status_caution_zone, R.string.status_caution_zone_en)
    val statusPeakZone: String @Composable @ReadOnlyComposable get() = pick(R.string.status_peak_zone, R.string.status_peak_zone_en)
    val statusSafeZone: String @Composable @ReadOnlyComposable get() = pick(R.string.status_safe_zone, R.string.status_safe_zone_en)

    val dialHint: String @Composable @ReadOnlyComposable get() = pick(R.string.dial_hint, R.string.dial_hint_en)
    val extraBoostLabel: String @Composable @ReadOnlyComposable get() = pick(R.string.extra_boost_label, R.string.extra_boost_label_en)
    val gainLabel: String @Composable @ReadOnlyComposable get() = pick(R.string.gain_label, R.string.gain_label_en)
    @Composable @ReadOnlyComposable
    fun safetyCapBadge(cap: Int): String = stringResource(if (isHi) R.string.safety_cap_badge else R.string.safety_cap_badge_en, cap)
    val stepOff: String @Composable @ReadOnlyComposable get() = pick(R.string.step_off, R.string.step_off_en)
    val stepMax: String @Composable @ReadOnlyComposable get() = pick(R.string.step_max, R.string.step_max_en)
    val mediaVolumeLabel: String @Composable @ReadOnlyComposable get() = pick(R.string.media_volume_label, R.string.media_volume_label_en)
    val mediaLowHint: String @Composable @ReadOnlyComposable get() = pick(R.string.media_low_hint, R.string.media_low_hint_en)
    val mediaMaxBtn: String @Composable @ReadOnlyComposable get() = pick(R.string.media_max_btn, R.string.media_max_btn_en)
    val testTonePlay: String @Composable @ReadOnlyComposable get() = pick(R.string.test_tone_play, R.string.test_tone_play_en)
    val testToneStop: String @Composable @ReadOnlyComposable get() = pick(R.string.test_tone_stop, R.string.test_tone_stop_en)
    val testToneSubtitle: String @Composable @ReadOnlyComposable get() = pick(R.string.test_tone_subtitle, R.string.test_tone_subtitle_en)
    val presetsTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.presets_title, R.string.presets_title_en)
    val powerOnCd: String @Composable @ReadOnlyComposable get() = pick(R.string.power_on_cd, R.string.power_on_cd_en)
    val settingsCd: String @Composable @ReadOnlyComposable get() = pick(R.string.settings_cd, R.string.settings_cd_en)
    val muteCd: String @Composable @ReadOnlyComposable get() = pick(R.string.mute_cd, R.string.mute_cd_en)
    val closeCd: String @Composable @ReadOnlyComposable get() = pick(R.string.close_cd, R.string.close_cd_en)

    @Composable @ReadOnlyComposable
    fun presetLabel(id: PresetId): String = when (id) {
        PresetId.NORMAL -> pick(R.string.preset_normal, R.string.preset_normal_en)
        PresetId.MUSIC -> pick(R.string.preset_music, R.string.preset_music_en)
        PresetId.MOVIE -> pick(R.string.preset_movie, R.string.preset_movie_en)
        PresetId.VOICE -> pick(R.string.preset_voice, R.string.preset_voice_en)
        PresetId.BASS -> pick(R.string.preset_bass, R.string.preset_bass_en)
        PresetId.MAX -> pick(R.string.preset_max, R.string.preset_max_en)
        PresetId.CUSTOM -> pick(R.string.preset_custom, R.string.preset_custom_en)
    }

    val eqTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.eq_title, R.string.eq_title_en)
    val bassBoostTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.bass_boost_title, R.string.bass_boost_title_en)
    val bassBoostSub: String @Composable @ReadOnlyComposable get() = pick(R.string.bass_boost_sub, R.string.bass_boost_sub_en)
    val virtualizerTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.virtualizer_title, R.string.virtualizer_title_en)
    val virtualizerSub: String @Composable @ReadOnlyComposable get() = pick(R.string.virtualizer_sub, R.string.virtualizer_sub_en)
    val eqBandsTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.eq_bands_title, R.string.eq_bands_title_en)
    val eqReset: String @Composable @ReadOnlyComposable get() = pick(R.string.eq_reset, R.string.eq_reset_en)

    val mixerTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.mixer_title, R.string.mixer_title_en)
    @Composable @ReadOnlyComposable
    fun streamLabel(type: AudioStreamType): String = when (type) {
        AudioStreamType.MEDIA -> pick(R.string.stream_media, R.string.stream_media_en)
        AudioStreamType.RING -> pick(R.string.stream_ring, R.string.stream_ring_en)
        AudioStreamType.ALARM -> pick(R.string.stream_alarm, R.string.stream_alarm_en)
        AudioStreamType.NOTIFICATION -> pick(R.string.stream_notification, R.string.stream_notification_en)
        AudioStreamType.CALL -> pick(R.string.stream_call, R.string.stream_call_en)
    }

    val ringerModeTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.ringer_mode_title, R.string.ringer_mode_title_en)
    @Composable @ReadOnlyComposable
    fun ringerLabel(state: RingerState): String = when (state) {
        RingerState.NORMAL -> pick(R.string.ringer_normal, R.string.ringer_normal_en)
        RingerState.VIBRATE -> pick(R.string.ringer_vibrate, R.string.ringer_vibrate_en)
        RingerState.SILENT -> pick(R.string.ringer_silent, R.string.ringer_silent_en)
    }

    val maxAllBtn: String @Composable @ReadOnlyComposable get() = pick(R.string.max_all_btn, R.string.max_all_btn_en)
    val restoreBtn: String @Composable @ReadOnlyComposable get() = pick(R.string.restore_btn, R.string.restore_btn_en)
    val dndCardTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.dnd_card_title, R.string.dnd_card_title_en)
    val dndCardDesc: String @Composable @ReadOnlyComposable get() = pick(R.string.dnd_card_desc, R.string.dnd_card_desc_en)
    val dndCardBtn: String @Composable @ReadOnlyComposable get() = pick(R.string.dnd_card_btn, R.string.dnd_card_btn_en)

    val warningTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.warning_title, R.string.warning_title_en)
    @Composable @ReadOnlyComposable
    fun warningBody(totalPercent: Int): String = stringResource(if (isHi) R.string.warning_body else R.string.warning_body_en, totalPercent)
    val warningConfirm: String @Composable @ReadOnlyComposable get() = pick(R.string.warning_confirm, R.string.warning_confirm_en)
    val warningCancel: String @Composable @ReadOnlyComposable get() = pick(R.string.warning_cancel, R.string.warning_cancel_en)

    val settingsTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.settings_title, R.string.settings_title_en)
    val settingMaxCap: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_max_cap, R.string.setting_max_cap_en)
    val settingMaxCapSub: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_max_cap_sub, R.string.setting_max_cap_sub_en)
    val settingAutoSafe: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_auto_safe, R.string.setting_auto_safe_en)
    val settingAutoSafeSub: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_auto_safe_sub, R.string.setting_auto_safe_sub_en)
    val settingBgService: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_bg_service, R.string.setting_bg_service_en)
    val settingBgServiceSub: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_bg_service_sub, R.string.setting_bg_service_sub_en)
    val settingLanguage: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_language, R.string.setting_language_en)
    val settingLangHi: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_lang_hi, R.string.setting_lang_hi)
    val settingLangEn: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_lang_en, R.string.setting_lang_en)
    val settingTheme: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_theme, R.string.setting_theme_en)
    val settingThemeDark: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_theme_dark, R.string.setting_theme_dark_en)
    val settingThemeLight: String @Composable @ReadOnlyComposable get() = pick(R.string.setting_theme_light, R.string.setting_theme_light_en)

    val diagnosticsTitle: String @Composable @ReadOnlyComposable get() = pick(R.string.diagnostics_title, R.string.diagnostics_title_en)
    val diagLoudness: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_loudness, R.string.diag_loudness_en)
    val diagEq: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_eq, R.string.diag_eq_en)
    val diagBass: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_bass, R.string.diag_bass_en)
    val diagVirt: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_virt, R.string.diag_virt_en)
    val diagSupported: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_supported, R.string.diag_supported_en)
    val diagFallback: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_fallback, R.string.diag_fallback_en)
    val diagSampleRate: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_sample_rate, R.string.diag_sample_rate_en)
    val diagRefresh: String @Composable @ReadOnlyComposable get() = pick(R.string.diag_refresh, R.string.diag_refresh_en)

    fun snackbarRes(kind: SnackbarKind): Int = when (kind) {
        SnackbarKind.DND_PERMISSION_NEEDED -> if (isHi) R.string.snack_dnd else R.string.snack_dnd_en
        SnackbarKind.HEADPHONES_AUTO_SAFE -> if (isHi) R.string.snack_headphone_safe else R.string.snack_headphone_safe_en
        SnackbarKind.MAX_ALL_APPLIED -> if (isHi) R.string.snack_max_all else R.string.snack_max_all_en
        SnackbarKind.VOLUMES_RESTORED -> if (isHi) R.string.snack_restored else R.string.snack_restored_en
        SnackbarKind.BOOST_RESET -> if (isHi) R.string.snack_boost_reset else R.string.snack_boost_reset_en
        SnackbarKind.EQ_RESET -> if (isHi) R.string.snack_eq_reset else R.string.snack_eq_reset_en
        SnackbarKind.SERVICE_STARTED -> if (isHi) R.string.snack_service_on else R.string.snack_service_on_en
        SnackbarKind.SERVICE_STOPPED -> if (isHi) R.string.snack_service_off else R.string.snack_service_off_en
        SnackbarKind.NOTIFICATION_DENIED -> if (isHi) R.string.snack_notif_denied else R.string.snack_notif_denied_en
        SnackbarKind.VOLUME_CALL_PROTECTED -> if (isHi) R.string.snack_call_protected else R.string.snack_call_protected_en
    }
}
