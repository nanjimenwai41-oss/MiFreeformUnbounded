package com.freeform.unbounded

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode

class SettingsBackupCodecTest {
    @Test
    fun exportedSettingsRoundTripAcrossPackageNames() {
        val appearance = AppSettings(
            darkMode = DarkMode.AMOLED,
            monetEnabled = true,
            seedColor = 0xff4285f4.toInt(),
            paletteStyle = ThemePaletteStyle.Cmf,
            colorSpec = ThemeColorSpec.Spec2021,
            enableBlur = false,
            floatingBottomBar = true,
            navigationBarStyle = NavigationBarStyle.LIQUID_GLASS,
            navigationBadge = true,
            predictiveBack = true,
            maxPredictiveBackProgress = 0.46f,
            fineAdjustmentEnabled = false,
            swipeDismiss = false,
            pagerGestureMode = PagerInterceptionMode.Native,
            pageScale = 1.08f,
        )
        val module = AppConfig(
            securityMarginPx = 512,
            freeformBoundaryEnabled = true,
            aodGlassEnabled = true,
            aodDynamicWallpaperEnabled = true,
            wallpaperZoomEnabled = true,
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
            superWallpaperDepthEnabled = true,
        )
        val json = SettingsBackupCodec.encode(
            SettingsBackupPayload(appearance, module),
            sourcePackage = "com.freeform.unbounded",
        )

        val imported = SettingsBackupCodec.decode(
            json,
            defaults = SettingsBackupPayload(AppSettings(), AppConfig()),
        )

        assertEquals(appearance, imported.appearance)
        assertEquals(module, imported.module)
        assertTrue(json.contains("\"sourcePackage\": \"com.freeform.unbounded\""))
    }

    @Test
    fun omittedOptionalFieldsKeepTheCurrentSettingsAndNormalizeLegacyMargin() {
        val defaults = SettingsBackupPayload(
            appearance = AppSettings(),
            module = AppConfig(
                aodDynamicWallpaperEnabled = true,
                wallpaperZoomEnabled = true,
                aodNotificationAnimationsEnabled = false,
                aodAlwaysWhileChargingEnabled = true,
                aodAllowPowerSaveEnabled = true,
                aodTemporaryDurationMs = 8_000,
                aodSmartDurationMs = 5_000,
                wallpaperVideoMuted = true,
                wallpaperVideoLoopEnabled = true,
                wallpaperVideoScaleMode = 3,
                wallpaperColorExtractionDisabled = true,
                wallpaperParallaxDisabled = true,
                wallpaperDimDisabled = true,
            ),
        )
        val json = """{"format":"mifreeform-settings","version":1,"appearance":{"darkMode":"LIGHT"},"module":{"securityMarginPx":48,"freeformBoundaryEnabled":true}}"""

        val imported = SettingsBackupCodec.decode(json, defaults)

        assertEquals(DarkMode.LIGHT, imported.appearance.darkMode)
        assertEquals(true, imported.module.aodDynamicWallpaperEnabled)
        assertEquals(true, imported.module.wallpaperZoomEnabled)
        assertEquals(false, imported.module.aodNotificationAnimationsEnabled)
        assertEquals(true, imported.module.aodAlwaysWhileChargingEnabled)
        assertEquals(true, imported.module.aodAllowPowerSaveEnabled)
        assertEquals(8_000, imported.module.aodTemporaryDurationMs)
        assertEquals(5_000, imported.module.aodSmartDurationMs)
        assertEquals(true, imported.module.wallpaperVideoMuted)
        assertEquals(true, imported.module.wallpaperVideoLoopEnabled)
        assertEquals(3, imported.module.wallpaperVideoScaleMode)
        assertEquals(true, imported.module.wallpaperColorExtractionDisabled)
        assertEquals(true, imported.module.wallpaperParallaxDisabled)
        assertEquals(true, imported.module.wallpaperDimDisabled)
        assertEquals(ModuleConfigKeys.DEFAULT_MARGIN, imported.module.securityMarginPx)
    }

    @Test
    fun importsLegacyNavigationStyleWhenTheNewFieldIsMissing() {
        val defaults = SettingsBackupPayload(AppSettings(), AppConfig())
        val json = """{"format":"mifreeform-settings","version":1,"appearance":{"floatingBottomBarBlur":true},"module":{}}"""

        val imported = SettingsBackupCodec.decode(json, defaults)

        assertEquals(NavigationBarStyle.LIQUID_GLASS, imported.appearance.navigationBarStyle)
    }

    @Test
    fun rejectsUnknownVersionsInvalidRangesTypesAndDuplicateKeys() {
        val defaults = SettingsBackupPayload(AppSettings(), AppConfig())
        val invalidBackups = listOf(
            """{"format":"mifreeform-settings","version":2,"appearance":{},"module":{}}""",
            """{"format":"mifreeform-settings","version":1,"appearance":{"pageScale":1.2},"module":{}}""",
            """{"format":"mifreeform-settings","version":1,"appearance":{"monetEnabled":"true"},"module":{}}""",
            """{"format":"mifreeform-settings","version":1,"version":1,"appearance":{},"module":{}}""",
            """{"format":"mifreeform-settings","version":1,"appearance":{},"module":{"securityMarginPx":7}}""",
            """{"format":"mifreeform-settings","version":1,"appearance":{},"module":{"aodTemporaryDurationMs":9000}}""",
            """{"format":"mifreeform-settings","version":1,"appearance":{},"module":{"aodSmartDurationMs":4000}}""",
            """{"format":"mifreeform-settings","version":1,"appearance":{},"module":{"wallpaperVideoScaleMode":4}}""",
            """{"format":"mifreeform-settings","version":1,"appearance":{},"module":{"wallpaperVideoScaleMode":-1}}""",
        )

        invalidBackups.forEach { json ->
            assertThrows(InvalidSettingsBackupException::class.java) {
                SettingsBackupCodec.decode(json, defaults)
            }
        }
    }

    @Test
    fun rejectsOversizedAndInvalidUtf8Backups() {
        val defaults = SettingsBackupPayload(AppSettings(), AppConfig())
        val oversized = " ".repeat(SettingsBackupCodec.MAX_BACKUP_BYTES + 1)

        assertThrows(SettingsBackupTooLargeException::class.java) {
            SettingsBackupCodec.decode(oversized, defaults)
        }
        assertThrows(InvalidSettingsBackupException::class.java) {
            decodeUtf8Backup(byteArrayOf(0xc3.toByte(), 0x28))
        }
    }
}
