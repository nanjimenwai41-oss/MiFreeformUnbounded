package com.freeform.unbounded

import android.content.Context
import android.os.Handler
import android.os.Looper
import io.github.libxposed.service.XposedService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object ConfigRepository {
    private val _config = MutableStateFlow(AppConfig())
    val config: StateFlow<AppConfig> = _config.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var localPrefs: android.content.SharedPreferences? = null

    fun init(context: Context) {
        if (localPrefs != null) return
        localPrefs = context.applicationContext.getSharedPreferences(
            ModuleConfigKeys.LOCAL_FILE,
            Context.MODE_PRIVATE,
        )
        _config.value = localPrefs?.readConfig() ?: AppConfig()
        XposedServiceBridge.init()
        XposedServiceBridge.addListener { service ->
            mainHandler.post { loadFrom(service) }
        }
    }

    fun snapshot(): AppConfig = _config.value

    fun restore(value: AppConfig): ConfigRestoreResult {
        val prefs = localPrefs ?: return ConfigRestoreResult.FAILED
        val imported = value.normalizedForPersistence()
        val previous = _config.value
        val pendingBefore = prefs.getBoolean(CONFIG_SYNC_PENDING, false)
        val savedLocally = runCatching {
            imported.writeTo(prefs.edit())
                .putBoolean(CONFIG_SYNC_PENDING, true)
                .commit()
        }.getOrDefault(false)
        if (!savedLocally) {
            val rolledBack = runCatching {
                val rollback = previous.writeTo(prefs.edit())
                if (pendingBefore) rollback.putBoolean(CONFIG_SYNC_PENDING, true)
                else rollback.remove(CONFIG_SYNC_PENDING)
                rollback.commit()
            }.getOrDefault(false)
            if (!rolledBack) {
                runCatching { prefs.readConfig() }.getOrNull()?.let { _config.value = it }
                return ConfigRestoreResult.FAILED_PARTIAL
            }
            return ConfigRestoreResult.FAILED
        }

        _config.value = imported
        val service = XposedServiceBridge.service ?: return ConfigRestoreResult.SYNC_PENDING
        return if (syncPendingConfiguration(service)) {
            ConfigRestoreResult.SAVED
        } else {
            ConfigRestoreResult.SYNC_PENDING
        }
    }

    fun setSecurityMargin(px: Int) = update {
        it.copy(
            securityMarginPx = px.coerceIn(
                ModuleConfigKeys.MIN_MARGIN,
                ModuleConfigKeys.MAX_MARGIN,
            ),
        )
    }

    fun setFreeformBoundaryEnabled(enabled: Boolean) = update {
        it.copy(freeformBoundaryEnabled = enabled)
    }

    fun setAodGlassEnabled(enabled: Boolean) = update {
        it.copy(aodGlassEnabled = enabled)
    }

    fun setAodDynamicWallpaperEnabled(enabled: Boolean) = update {
        it.copy(aodDynamicWallpaperEnabled = enabled)
    }

    fun setWallpaperZoomEnabled(enabled: Boolean) = update {
        it.copy(wallpaperZoomEnabled = enabled)
    }

    fun setAodNotificationAnimationsEnabled(enabled: Boolean) = update {
        it.copy(aodNotificationAnimationsEnabled = enabled)
    }

    fun setAodAlwaysWhileChargingEnabled(enabled: Boolean) = update {
        it.copy(aodAlwaysWhileChargingEnabled = enabled)
    }

    fun setAodAllowPowerSaveEnabled(enabled: Boolean) = update {
        it.copy(aodAllowPowerSaveEnabled = enabled)
    }

    fun setAodTemporaryDurationMs(durationMs: Int) = update {
        it.copy(aodTemporaryDurationMs = normalizeAodDuration(durationMs, AodDurationKind.TEMPORARY))
    }

    fun setAodSmartDurationMs(durationMs: Int) = update {
        it.copy(aodSmartDurationMs = normalizeAodDuration(durationMs, AodDurationKind.SMART))
    }

    fun setWallpaperVideoMuted(enabled: Boolean) = update {
        it.copy(wallpaperVideoMuted = enabled)
    }

    fun setWallpaperVideoLoopEnabled(enabled: Boolean) = update {
        it.copy(wallpaperVideoLoopEnabled = enabled)
    }

    fun setWallpaperVideoScaleMode(scaleMode: Int) = update {
        it.copy(wallpaperVideoScaleMode = normalizeWallpaperScaleMode(scaleMode))
    }

    fun setWallpaperColorExtractionDisabled(disabled: Boolean) = update {
        it.copy(wallpaperColorExtractionDisabled = disabled)
    }

    fun setWallpaperParallaxDisabled(disabled: Boolean) = update {
        it.copy(wallpaperParallaxDisabled = disabled)
    }

    fun setWallpaperDimDisabled(disabled: Boolean) = update {
        it.copy(wallpaperDimDisabled = disabled)
    }

    fun setSuperWallpaperDepthEnabled(enabled: Boolean) = update {
        it.copy(superWallpaperDepthEnabled = enabled)
    }

    fun reset() {
        update { AppConfig() }
    }

    private fun update(transform: (AppConfig) -> AppConfig) {
        val updated = transform(_config.value)
        persist(updated)
        _config.value = updated
    }

    private fun persist(config: AppConfig) {
        val service = XposedServiceBridge.service
        val synced = service != null && syncConfiguration(service, config)
        localPrefs?.edit()?.let { editor ->
            config.writeTo(editor).putBoolean(CONFIG_SYNC_PENDING, !synced).apply()
        }
    }

    private fun loadFrom(service: XposedService?) {
        if (service != null && localPrefs?.getBoolean(CONFIG_SYNC_PENDING, false) == true) {
            syncPendingConfiguration(service)
            return
        }
        if (service != null) {
            val remote = runCatching {
                service.getRemotePreferences(ModuleConfigKeys.GROUP)
            }.getOrNull()
            if (remote != null) {
                val remoteConfig = runCatching { remote.readConfig() }.getOrNull()
                if (remoteConfig != null) {
                    localPrefs?.edit()?.let { remoteConfig.writeTo(it).apply() }
                    _config.value = remoteConfig
                    return
                }
            }
        }
        _config.value = localPrefs?.readConfig() ?: AppConfig()
    }

    private fun syncConfiguration(service: XposedService, config: AppConfig): Boolean =
        runCatching {
            config.writeTo(service.getRemotePreferences(ModuleConfigKeys.GROUP).edit()).commit()
        }.getOrDefault(false)

    private fun syncPendingConfiguration(service: XposedService): Boolean {
        val prefs = localPrefs ?: return false
        if (!syncConfiguration(service, prefs.readConfig())) return false
        val pendingCleared = runCatching {
            prefs.edit().remove(CONFIG_SYNC_PENDING).commit()
        }.getOrDefault(false)
        return pendingCleared
    }

    private fun AppConfig.normalizedForPersistence() = copy(
        securityMarginPx = normalizeSecurityMargin(securityMarginPx),
        aodTemporaryDurationMs = normalizeAodDuration(aodTemporaryDurationMs, AodDurationKind.TEMPORARY),
        aodSmartDurationMs = normalizeAodDuration(aodSmartDurationMs, AodDurationKind.SMART),
        wallpaperVideoScaleMode = normalizeWallpaperScaleMode(wallpaperVideoScaleMode),
    )

    private const val CONFIG_SYNC_PENDING = "settings_backup_sync_pending"
}

internal enum class ConfigRestoreResult {
    SAVED,
    SYNC_PENDING,
    FAILED,
    FAILED_PARTIAL,
}
