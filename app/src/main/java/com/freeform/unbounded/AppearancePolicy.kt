package com.freeform.unbounded

internal const val MIN_PAGE_SCALE = 0.8f
internal const val MAX_PAGE_SCALE = 1.1f

internal fun normalizePageScale(value: Float): Float =
    if (value.isFinite()) value.coerceIn(MIN_PAGE_SCALE, MAX_PAGE_SCALE) else 1f

internal enum class NavigationBarStyle(val key: String, val label: String) {
    OS3("os3", "OS3"),
    OS4("os4", "OS4"),
    LIQUID_GLASS("liquid_glass", "液态玻璃"),
}

internal fun migrateNavigationBarStyle(
    savedStyleKey: String?,
    legacyLiquidGlassEnabled: Boolean?,
): NavigationBarStyle =
    NavigationBarStyle.entries.firstOrNull { it.key == savedStyleKey }
        ?: if (legacyLiquidGlassEnabled == true) NavigationBarStyle.LIQUID_GLASS
        else NavigationBarStyle.OS4

internal fun NavigationBarStyle.runtimeSafe(sdkInt: Int, shaderSupported: Boolean): NavigationBarStyle =
    if (this == NavigationBarStyle.LIQUID_GLASS && (sdkInt < 33 || !shaderSupported)) {
        NavigationBarStyle.OS3
    } else {
        this
    }

internal fun showModuleStatusBadge(enabled: Boolean, status: ModuleStatus): Boolean =
    enabled && !status.checking && !status.active
