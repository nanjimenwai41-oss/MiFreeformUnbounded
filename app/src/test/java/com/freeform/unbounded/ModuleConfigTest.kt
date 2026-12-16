package com.freeform.unbounded

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleConfigTest {
    @Test
    fun wallpaperFeaturesDefaultOffAndPersistIndependently() {
        val values = mutableMapOf<String, Any>()
        val preferences = preferencesBackedBy(values)

        val defaults = preferences.readConfig()
        assertFalse(defaults.aodDynamicWallpaperEnabled)
        assertFalse(defaults.wallpaperZoomEnabled)

        defaults.copy(
            aodDynamicWallpaperEnabled = true,
            wallpaperZoomEnabled = false,
        ).writeTo(editorBackedBy(values)).commit()
        assertTrue(preferences.readConfig().aodDynamicWallpaperEnabled)
        assertFalse(preferences.readConfig().wallpaperZoomEnabled)

        preferences.readConfig().copy(
            aodDynamicWallpaperEnabled = false,
            wallpaperZoomEnabled = true,
        ).writeTo(editorBackedBy(values)).commit()
        assertFalse(preferences.readConfig().aodDynamicWallpaperEnabled)
        assertTrue(preferences.readConfig().wallpaperZoomEnabled)
    }

    @Test
    fun advancedAodAndWallpaperSettingsDefaultToStockAndPersistIndependently() {
        val values = mutableMapOf<String, Any>()
        val preferences = preferencesBackedBy(values)

        val defaults = preferences.readConfig()
        assertTrue(defaults.aodNotificationAnimationsEnabled)
        assertFalse(defaults.aodAlwaysWhileChargingEnabled)
        assertFalse(defaults.aodAllowPowerSaveEnabled)
        assertEquals(0, defaults.aodTemporaryDurationMs)
        assertEquals(0, defaults.aodSmartDurationMs)
        assertFalse(defaults.wallpaperVideoMuted)
        assertFalse(defaults.wallpaperVideoLoopEnabled)
        assertEquals(0, defaults.wallpaperVideoScaleMode)
        assertFalse(defaults.wallpaperColorExtractionDisabled)
        assertFalse(defaults.wallpaperParallaxDisabled)
        assertFalse(defaults.wallpaperDimDisabled)

        defaults.copy(
            aodNotificationAnimationsEnabled = false,
            aodAlwaysWhileChargingEnabled = true,
            aodAllowPowerSaveEnabled = true,
            aodTemporaryDurationMs = 15_000,
            aodSmartDurationMs = 10_000,
            wallpaperVideoMuted = true,
            wallpaperVideoLoopEnabled = true,
            wallpaperVideoScaleMode = 2,
            wallpaperColorExtractionDisabled = true,
            wallpaperParallaxDisabled = true,
            wallpaperDimDisabled = true,
        ).writeTo(editorBackedBy(values)).commit()

        val restored = preferences.readConfig()
        assertFalse(restored.aodNotificationAnimationsEnabled)
        assertTrue(restored.aodAlwaysWhileChargingEnabled)
        assertTrue(restored.aodAllowPowerSaveEnabled)
        assertEquals(15_000, restored.aodTemporaryDurationMs)
        assertEquals(10_000, restored.aodSmartDurationMs)
        assertTrue(restored.wallpaperVideoMuted)
        assertTrue(restored.wallpaperVideoLoopEnabled)
        assertEquals(2, restored.wallpaperVideoScaleMode)
        assertTrue(restored.wallpaperColorExtractionDisabled)
        assertTrue(restored.wallpaperParallaxDisabled)
        assertTrue(restored.wallpaperDimDisabled)
    }

    @Test
    fun advancedSettingsNormalizeDurationsAndScaleMode() {
        assertEquals(8_000, normalizeAodDuration(9_000, AodDurationKind.TEMPORARY))
        assertEquals(15_000, normalizeAodDuration(17_000, AodDurationKind.SMART))
        assertEquals(0, normalizeAodDuration(0, AodDurationKind.TEMPORARY))
        assertEquals(0, normalizeWallpaperScaleMode(-1))
        assertEquals(3, normalizeWallpaperScaleMode(9))
    }

    private fun preferencesBackedBy(values: MutableMap<String, Any>): SharedPreferences =
        Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java),
        ) { _, method, arguments ->
            when (method.name) {
                "getBoolean" -> values[arguments[0] as String] as? Boolean ?: arguments[1] as Boolean
                "getInt" -> values[arguments[0] as String] as? Int ?: arguments[1] as Int
                else -> null
            }
        } as SharedPreferences

    private fun editorBackedBy(values: MutableMap<String, Any>): SharedPreferences.Editor =
        Proxy.newProxyInstance(
            SharedPreferences.Editor::class.java.classLoader,
            arrayOf(SharedPreferences.Editor::class.java),
        ) { proxy, method, arguments ->
            when (method.name) {
                "putBoolean", "putInt" -> {
                    values[arguments[0] as String] = arguments[1] as Any
                    proxy
                }
                "remove" -> {
                    values.remove(arguments[0] as String)
                    proxy
                }
                "commit" -> true
                "apply" -> null
                else -> null
            }
        } as SharedPreferences.Editor
}
