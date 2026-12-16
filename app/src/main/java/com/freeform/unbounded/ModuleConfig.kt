package com.freeform.unbounded

import android.content.SharedPreferences

internal data class AppConfig(
    val securityMarginPx: Int = ModuleConfigKeys.DEFAULT_MARGIN,
    val freeformBoundaryEnabled: Boolean = false,
    val aodGlassEnabled: Boolean = false,
    val aodDynamicWallpaperEnabled: Boolean = false,
    val wallpaperZoomEnabled: Boolean = false,
    val superWallpaperDepthEnabled: Boolean = false,
    val aodNotificationAnimationsEnabled: Boolean = true,
    val aodAlwaysWhileChargingEnabled: Boolean = false,
    val aodAllowPowerSaveEnabled: Boolean = false,
    val aodTemporaryDurationMs: Int = 0,
    val aodSmartDurationMs: Int = 0,
    val wallpaperVideoMuted: Boolean = false,
    val wallpaperVideoLoopEnabled: Boolean = false,
    val wallpaperVideoScaleMode: Int = 0,
    val wallpaperColorExtractionDisabled: Boolean = false,
    val wallpaperParallaxDisabled: Boolean = false,
    val wallpaperDimDisabled: Boolean = false,
)

internal object ModuleConfigKeys {
    const val GROUP = "freeform_unbounded"
    const val LOCAL_FILE = "freeform_unbounded_local"
    const val SECURITY_MARGIN = "security_boundary_margin_px"
    const val FREEFORM_BOUNDARY_ENABLED = "freeform_boundary_enabled"
    const val AOD_GLASS_ENABLED = "aod_glass_enabled"
    const val AOD_DYNAMIC_WALLPAPER_ENABLED = "aod_dynamic_wallpaper_enabled"
    const val WALLPAPER_ZOOM_ENABLED = "wallpaper_zoom_enabled"
    const val SUPER_WALLPAPER_DEPTH_ENABLED = "super_wallpaper_depth_enabled"
    const val AOD_NOTIFICATION_ANIMATIONS_ENABLED = "aod_notification_animations_enabled"
    const val AOD_ALWAYS_WHILE_CHARGING_ENABLED = "aod_always_while_charging_enabled"
    const val AOD_ALLOW_POWER_SAVE_ENABLED = "aod_allow_power_save_enabled"
    const val AOD_TEMPORARY_DURATION_MS = "aod_temporary_duration_ms"
    const val AOD_SMART_DURATION_MS = "aod_smart_duration_ms"
    const val WALLPAPER_VIDEO_MUTED = "wallpaper_video_muted"
    const val WALLPAPER_VIDEO_LOOP_ENABLED = "wallpaper_video_loop_enabled"
    const val WALLPAPER_VIDEO_SCALE_MODE = "wallpaper_video_scale_mode"
    const val WALLPAPER_COLOR_EXTRACTION_DISABLED = "wallpaper_color_extraction_disabled"
    const val WALLPAPER_PARALLAX_DISABLED = "wallpaper_parallax_disabled"
    const val WALLPAPER_DIM_DISABLED = "wallpaper_dim_disabled"

    const val DEFAULT_MARGIN = 196
    const val LEGACY_DEFAULT_MARGIN = 48
    const val MIN_MARGIN = 8
    const val MAX_MARGIN = 2000

    val LEGACY_KEYS = arrayOf(
        "security_boundary_enabled",
        "app_list_enabled",
        "app_list_mode",
        "app_list_packages",
    )
}

internal fun AppConfig.writeTo(
    editor: SharedPreferences.Editor,
): SharedPreferences.Editor {
    editor.putInt(ModuleConfigKeys.SECURITY_MARGIN, securityMarginPx)
    editor.putBoolean(ModuleConfigKeys.FREEFORM_BOUNDARY_ENABLED, freeformBoundaryEnabled)
    editor.putBoolean(ModuleConfigKeys.AOD_GLASS_ENABLED, aodGlassEnabled)
    editor.putBoolean(
        ModuleConfigKeys.AOD_DYNAMIC_WALLPAPER_ENABLED,
        aodDynamicWallpaperEnabled,
    )
    editor.putBoolean(ModuleConfigKeys.WALLPAPER_ZOOM_ENABLED, wallpaperZoomEnabled)
    editor.putBoolean(
        ModuleConfigKeys.SUPER_WALLPAPER_DEPTH_ENABLED,
        superWallpaperDepthEnabled,
    )
    editor.putBoolean(
        ModuleConfigKeys.AOD_NOTIFICATION_ANIMATIONS_ENABLED,
        aodNotificationAnimationsEnabled,
    )
    editor.putBoolean(
        ModuleConfigKeys.AOD_ALWAYS_WHILE_CHARGING_ENABLED,
        aodAlwaysWhileChargingEnabled,
    )
    editor.putBoolean(ModuleConfigKeys.AOD_ALLOW_POWER_SAVE_ENABLED, aodAllowPowerSaveEnabled)
    editor.putInt(
        ModuleConfigKeys.AOD_TEMPORARY_DURATION_MS,
        normalizeAodDuration(aodTemporaryDurationMs, AodDurationKind.TEMPORARY),
    )
    editor.putInt(
        ModuleConfigKeys.AOD_SMART_DURATION_MS,
        normalizeAodDuration(aodSmartDurationMs, AodDurationKind.SMART),
    )
    editor.putBoolean(ModuleConfigKeys.WALLPAPER_VIDEO_MUTED, wallpaperVideoMuted)
    editor.putBoolean(ModuleConfigKeys.WALLPAPER_VIDEO_LOOP_ENABLED, wallpaperVideoLoopEnabled)
    editor.putInt(ModuleConfigKeys.WALLPAPER_VIDEO_SCALE_MODE, normalizeWallpaperScaleMode(wallpaperVideoScaleMode))
    editor.putBoolean(
        ModuleConfigKeys.WALLPAPER_COLOR_EXTRACTION_DISABLED,
        wallpaperColorExtractionDisabled,
    )
    editor.putBoolean(ModuleConfigKeys.WALLPAPER_PARALLAX_DISABLED, wallpaperParallaxDisabled)
    editor.putBoolean(ModuleConfigKeys.WALLPAPER_DIM_DISABLED, wallpaperDimDisabled)
    ModuleConfigKeys.LEGACY_KEYS.forEach(editor::remove)
    return editor
}

internal fun SharedPreferences.readConfig(): AppConfig = AppConfig(
    securityMarginPx = normalizeSecurityMargin(getInt(
        ModuleConfigKeys.SECURITY_MARGIN,
        ModuleConfigKeys.DEFAULT_MARGIN,
    )),
    freeformBoundaryEnabled = getBoolean(ModuleConfigKeys.FREEFORM_BOUNDARY_ENABLED, false),
    aodGlassEnabled = getBoolean(ModuleConfigKeys.AOD_GLASS_ENABLED, false),
    aodDynamicWallpaperEnabled = getBoolean(
        ModuleConfigKeys.AOD_DYNAMIC_WALLPAPER_ENABLED,
        false,
    ),
    wallpaperZoomEnabled = getBoolean(ModuleConfigKeys.WALLPAPER_ZOOM_ENABLED, false),
    superWallpaperDepthEnabled = getBoolean(
        ModuleConfigKeys.SUPER_WALLPAPER_DEPTH_ENABLED,
        false,
    ),
    aodNotificationAnimationsEnabled = getBoolean(
        ModuleConfigKeys.AOD_NOTIFICATION_ANIMATIONS_ENABLED,
        true,
    ),
    aodAlwaysWhileChargingEnabled = getBoolean(
        ModuleConfigKeys.AOD_ALWAYS_WHILE_CHARGING_ENABLED,
        false,
    ),
    aodAllowPowerSaveEnabled = getBoolean(ModuleConfigKeys.AOD_ALLOW_POWER_SAVE_ENABLED, false),
    aodTemporaryDurationMs = normalizeAodDuration(
        getInt(ModuleConfigKeys.AOD_TEMPORARY_DURATION_MS, 0),
        AodDurationKind.TEMPORARY,
    ),
    aodSmartDurationMs = normalizeAodDuration(
        getInt(ModuleConfigKeys.AOD_SMART_DURATION_MS, 0),
        AodDurationKind.SMART,
    ),
    wallpaperVideoMuted = getBoolean(ModuleConfigKeys.WALLPAPER_VIDEO_MUTED, false),
    wallpaperVideoLoopEnabled = getBoolean(ModuleConfigKeys.WALLPAPER_VIDEO_LOOP_ENABLED, false),
    wallpaperVideoScaleMode = normalizeWallpaperScaleMode(
        getInt(ModuleConfigKeys.WALLPAPER_VIDEO_SCALE_MODE, 0),
    ),
    wallpaperColorExtractionDisabled = getBoolean(
        ModuleConfigKeys.WALLPAPER_COLOR_EXTRACTION_DISABLED,
        false,
    ),
    wallpaperParallaxDisabled = getBoolean(ModuleConfigKeys.WALLPAPER_PARALLAX_DISABLED, false),
    wallpaperDimDisabled = getBoolean(ModuleConfigKeys.WALLPAPER_DIM_DISABLED, false),
)

internal fun normalizeSecurityMargin(value: Int): Int =
    (if (value == ModuleConfigKeys.LEGACY_DEFAULT_MARGIN) ModuleConfigKeys.DEFAULT_MARGIN else value)
        .coerceIn(ModuleConfigKeys.MIN_MARGIN, ModuleConfigKeys.MAX_MARGIN)

internal enum class AodDurationKind {
    TEMPORARY,
    SMART,
}

internal fun normalizeAodDuration(value: Int, kind: AodDurationKind): Int {
    if (value == 0) return 0
    val allowed = when (kind) {
        AodDurationKind.TEMPORARY -> TEMPORARY_AOD_DURATIONS
        AodDurationKind.SMART -> SMART_AOD_DURATIONS
    }
    return allowed.minBy { kotlin.math.abs(it - value) }
}

internal fun normalizeWallpaperScaleMode(value: Int): Int = value.coerceIn(0, 3)

internal val TEMPORARY_AOD_DURATIONS = listOf(5_000, 8_000, 10_000, 15_000, 20_000)
internal val SMART_AOD_DURATIONS = listOf(3_000, 5_000, 7_000, 10_000, 15_000)
