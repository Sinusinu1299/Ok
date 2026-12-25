package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.AudioPresets
import com.example.model.AudioSettings
import com.example.model.PresetId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioAppDebugTest {

    @Test
    fun `all format strings format safely without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val warningHi = context.getString(R.string.warning_body, 150)
        assertTrue(warningHi.contains("140%") && warningHi.contains("150%"))

        val warningEn = context.getString(R.string.warning_body_en, 150)
        assertTrue(warningEn.contains("140%") && warningEn.contains("150%"))

        val capHi = context.getString(R.string.safety_cap_badge, 160)
        assertTrue(capHi.contains("160%"))

        val capEn = context.getString(R.string.safety_cap_badge_en, 160)
        assertTrue(capEn.contains("160%"))

        val notifTitleHi = context.getString(R.string.notif_title, 135)
        assertTrue(notifTitleHi.contains("135%"))

        val notifTitleEn = context.getString(R.string.notif_title_en, 135)
        assertTrue(notifTitleEn.contains("135%"))

        val notifBodyHi = context.getString(R.string.notif_text_active, 5.25f)
        assertTrue(notifBodyHi.contains("5.3") || notifBodyHi.contains("5.2"))

        val notifBodyEn = context.getString(R.string.notif_text_active_en, 5.25f)
        assertTrue(notifBodyEn.contains("5.3") || notifBodyEn.contains("5.2"))
    }

    @Test
    fun `audio settings clamp boost within safety cap and compute gain accurately`() {
        val settings = AudioSettings(
            boostEnabled = true,
            boostPercent = 90,
            safetyCapTotalPercent = 160
        )
        assertEquals(60, settings.maxAllowedBoostPercent)
        assertEquals(60, settings.effectiveBoostPercent)
        assertEquals(160, settings.totalVolumePercent)
        assertEquals(900, settings.gainMb)
        assertEquals(9.0f, settings.gainDb, 0.01f)

        val disabled = settings.copy(boostEnabled = false)
        assertEquals(0, disabled.effectiveBoostPercent)
        assertEquals(100, disabled.totalVolumePercent)
        assertEquals(0, disabled.gainMb)
    }

    @Test
    fun `all presets have valid audio parameter bounds`() {
        assertTrue(AudioPresets.all.isNotEmpty())
        assertEquals(PresetId.NORMAL, AudioPresets.all.first().id)
        AudioPresets.all.forEach { preset ->
            assertTrue("boost out of bounds for ${preset.id}", preset.boostPercent in 0..100)
            assertTrue("bass out of bounds for ${preset.id}", preset.bassPercent in 0..100)
            assertTrue("virtualizer out of bounds for ${preset.id}", preset.virtualizerPercent in 0..100)
            assertEquals("EQ band count must be 5 for ${preset.id}", 5, preset.eqNormalized.size)
            preset.eqNormalized.forEach { band ->
                assertTrue("EQ band out of range for ${preset.id}", band in -1f..1f)
            }
        }
    }
}
