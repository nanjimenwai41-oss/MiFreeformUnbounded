package com.freeform.unbounded

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.StringReader
import java.math.BigDecimal
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

internal data class SettingsBackupPayload(
    val appearance: AppSettings,
    val module: AppConfig,
)

internal class InvalidSettingsBackupException(message: String) : IllegalArgumentException(message)

internal class SettingsBackupTooLargeException : IllegalArgumentException("Backup exceeds the size limit")

/** A versioned, package-independent representation of the settings repositories. */
internal object SettingsBackupCodec {
    const val MAX_BACKUP_BYTES = 256 * 1024
    private const val FORMAT = "mifreeform-settings"
    private const val VERSION = 1
    private const val MAX_JSON_DEPTH = 32

    private val gson = GsonBuilder()
        .disableHtmlEscaping()
        .setPrettyPrinting()
        .create()

    fun encode(payload: SettingsBackupPayload, sourcePackage: String): String {
        val appearance = payload.appearance
        val module = payload.module
        val root = JsonObject().apply {
            addProperty("format", FORMAT)
            addProperty("version", VERSION)
            addProperty("sourcePackage", sourcePackage)
            add("appearance", JsonObject().apply {
                addProperty("darkMode", appearance.darkMode.name)
                addProperty("monetEnabled", appearance.monetEnabled)
                addProperty("seedColor", appearance.seedColor)
                addProperty("paletteStyle", appearance.paletteStyle.name)
                addProperty("colorSpec", appearance.colorSpec.name)
                addProperty("enableBlur", appearance.enableBlur)
                addProperty("floatingBottomBar", appearance.floatingBottomBar)
                addProperty("navigationBarStyle", appearance.navigationBarStyle.key)
                addProperty("navigationBadge", appearance.navigationBadge)
                addProperty("predictiveBack", appearance.predictiveBack)
                addProperty("maxPredictiveBackProgress", appearance.maxPredictiveBackProgress)
                addProperty("fineAdjustmentEnabled", appearance.fineAdjustmentEnabled)
                addProperty("swipeDismiss", appearance.swipeDismiss)
                addProperty("pagerGestureMode", appearance.pagerGestureMode.name)
                addProperty("pageScale", appearance.pageScale)
            })
            add("module", JsonObject().apply {
                addProperty("securityMarginPx", module.securityMarginPx)
                addProperty("freeformBoundaryEnabled", module.freeformBoundaryEnabled)
                addProperty("aodGlassEnabled", module.aodGlassEnabled)
                addProperty("aodDynamicWallpaperEnabled", module.aodDynamicWallpaperEnabled)
                addProperty("wallpaperZoomEnabled", module.wallpaperZoomEnabled)
                addProperty("superWallpaperDepthEnabled", module.superWallpaperDepthEnabled)
                addProperty("aodNotificationAnimationsEnabled", module.aodNotificationAnimationsEnabled)
                addProperty("aodAlwaysWhileChargingEnabled", module.aodAlwaysWhileChargingEnabled)
                addProperty("aodAllowPowerSaveEnabled", module.aodAllowPowerSaveEnabled)
                addProperty("aodTemporaryDurationMs", module.aodTemporaryDurationMs)
                addProperty("aodSmartDurationMs", module.aodSmartDurationMs)
                addProperty("wallpaperVideoMuted", module.wallpaperVideoMuted)
                addProperty("wallpaperVideoLoopEnabled", module.wallpaperVideoLoopEnabled)
                addProperty("wallpaperVideoScaleMode", module.wallpaperVideoScaleMode)
                addProperty("wallpaperColorExtractionDisabled", module.wallpaperColorExtractionDisabled)
                addProperty("wallpaperParallaxDisabled", module.wallpaperParallaxDisabled)
                addProperty("wallpaperDimDisabled", module.wallpaperDimDisabled)
            })
        }
        return gson.toJson(root)
    }

    fun decode(input: InputStream, defaults: SettingsBackupPayload): SettingsBackupPayload {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (output.size() + count > MAX_BACKUP_BYTES) throw SettingsBackupTooLargeException()
            output.write(buffer, 0, count)
        }
        return decode(decodeUtf8Backup(output.toByteArray()), defaults)
    }

    fun decode(json: String, defaults: SettingsBackupPayload): SettingsBackupPayload {
        if (json.toByteArray(StandardCharsets.UTF_8).size > MAX_BACKUP_BYTES) {
            throw SettingsBackupTooLargeException()
        }
        val root = parseStrictJson(json).requireObject("root")
        if (root.requiredString("format") != FORMAT) invalid("Unrecognized settings backup")
        if (root.requiredInt("version") != VERSION) invalid("Unsupported settings backup version")

        val appearanceObject = root["appearance"]
            ?.requireObject("appearance") ?: invalid("Missing appearance settings")
        val moduleObject = root["module"]
            ?.requireObject("module") ?: invalid("Missing module settings")

        return SettingsBackupPayload(
            appearance = appearanceObject.readAppearance(defaults.appearance),
            module = moduleObject.readModule(defaults.module),
        )
    }

    private fun parseStrictJson(json: String): JsonElement {
        try {
            val reader = JsonReader(StringReader(json))
            val value = reader.readValue(0)
            if (reader.peek() != JsonToken.END_DOCUMENT) invalid("Unexpected data after JSON value")
            return value
        } catch (error: InvalidSettingsBackupException) {
            throw error
        } catch (error: Exception) {
            throw InvalidSettingsBackupException("Malformed settings backup")
        }
    }

    private fun JsonReader.readValue(depth: Int): JsonElement {
        if (depth > MAX_JSON_DEPTH) invalid("Settings backup is nested too deeply")
        return when (peek()) {
            JsonToken.BEGIN_OBJECT -> {
                beginObject()
                val result = JsonObject()
                val names = HashSet<String>()
                while (hasNext()) {
                    val name = nextName()
                    if (!names.add(name)) invalid("Duplicate JSON field")
                    result.add(name, readValue(depth + 1))
                }
                endObject()
                result
            }
            JsonToken.BEGIN_ARRAY -> {
                beginArray()
                val result = JsonArray()
                while (hasNext()) result.add(readValue(depth + 1))
                endArray()
                result
            }
            JsonToken.STRING -> JsonPrimitive(nextString())
            JsonToken.NUMBER -> JsonPrimitive(BigDecimal(nextString()))
            JsonToken.BOOLEAN -> JsonPrimitive(nextBoolean())
            JsonToken.NULL -> {
                nextNull()
                com.google.gson.JsonNull.INSTANCE
            }
            else -> invalid("Unexpected JSON token")
        }
    }

    private fun JsonObject.readAppearance(defaults: AppSettings): AppSettings = AppSettings(
        darkMode = enumOrDefault("darkMode", defaults.darkMode),
        monetEnabled = booleanOrDefault("monetEnabled", defaults.monetEnabled),
        seedColor = intOrDefault("seedColor", defaults.seedColor),
        paletteStyle = enumOrDefault("paletteStyle", defaults.paletteStyle),
        colorSpec = enumOrDefault("colorSpec", defaults.colorSpec),
        enableBlur = booleanOrDefault("enableBlur", defaults.enableBlur),
        floatingBottomBar = booleanOrDefault("floatingBottomBar", defaults.floatingBottomBar),
        navigationBarStyle = navigationStyleOrDefault(defaults.navigationBarStyle),
        navigationBadge = booleanOrDefault("navigationBadge", defaults.navigationBadge),
        predictiveBack = booleanOrDefault("predictiveBack", defaults.predictiveBack),
        maxPredictiveBackProgress = boundedFloat(
            "maxPredictiveBackProgress",
            defaults.maxPredictiveBackProgress,
            MIN_MAX_PREDICTIVE_BACK_PROGRESS,
            MAX_MAX_PREDICTIVE_BACK_PROGRESS,
        ),
        fineAdjustmentEnabled = booleanOrDefault("fineAdjustmentEnabled", defaults.fineAdjustmentEnabled),
        swipeDismiss = booleanOrDefault("swipeDismiss", defaults.swipeDismiss),
        pagerGestureMode = enumOrDefault("pagerGestureMode", defaults.pagerGestureMode),
        pageScale = boundedFloat("pageScale", defaults.pageScale, MIN_PAGE_SCALE, MAX_PAGE_SCALE),
    )

    private fun JsonObject.readModule(defaults: AppConfig): AppConfig = AppConfig(
        securityMarginPx = intOrDefault("securityMarginPx", defaults.securityMarginPx)
            .let(::validateSecurityMargin),
        freeformBoundaryEnabled = booleanOrDefault(
            "freeformBoundaryEnabled",
            defaults.freeformBoundaryEnabled,
        ),
        aodGlassEnabled = booleanOrDefault("aodGlassEnabled", defaults.aodGlassEnabled),
        aodDynamicWallpaperEnabled = booleanOrDefault(
            "aodDynamicWallpaperEnabled",
            defaults.aodDynamicWallpaperEnabled,
        ),
        wallpaperZoomEnabled = booleanOrDefault("wallpaperZoomEnabled", defaults.wallpaperZoomEnabled),
        aodNotificationAnimationsEnabled = booleanOrDefault(
            "aodNotificationAnimationsEnabled",
            defaults.aodNotificationAnimationsEnabled,
        ),
        aodAlwaysWhileChargingEnabled = booleanOrDefault(
            "aodAlwaysWhileChargingEnabled",
            defaults.aodAlwaysWhileChargingEnabled,
        ),
        aodAllowPowerSaveEnabled = booleanOrDefault(
            "aodAllowPowerSaveEnabled",
            defaults.aodAllowPowerSaveEnabled,
        ),
        aodTemporaryDurationMs = durationOrDefault(
            "aodTemporaryDurationMs",
            defaults.aodTemporaryDurationMs,
            AodDurationKind.TEMPORARY,
        ),
        aodSmartDurationMs = durationOrDefault(
            "aodSmartDurationMs",
            defaults.aodSmartDurationMs,
            AodDurationKind.SMART,
        ),
        wallpaperVideoMuted = booleanOrDefault("wallpaperVideoMuted", defaults.wallpaperVideoMuted),
        wallpaperVideoLoopEnabled = booleanOrDefault(
            "wallpaperVideoLoopEnabled",
            defaults.wallpaperVideoLoopEnabled,
        ),
        wallpaperVideoScaleMode = wallpaperScaleModeOrDefault(defaults.wallpaperVideoScaleMode),
        wallpaperColorExtractionDisabled = booleanOrDefault(
            "wallpaperColorExtractionDisabled",
            defaults.wallpaperColorExtractionDisabled,
        ),
        wallpaperParallaxDisabled = booleanOrDefault(
            "wallpaperParallaxDisabled",
            defaults.wallpaperParallaxDisabled,
        ),
        wallpaperDimDisabled = booleanOrDefault("wallpaperDimDisabled", defaults.wallpaperDimDisabled),
        superWallpaperDepthEnabled = booleanOrDefault(
            "superWallpaperDepthEnabled",
            defaults.superWallpaperDepthEnabled,
        ),
    )

    private fun JsonObject.durationOrDefault(
        key: String,
        default: Int,
        kind: AodDurationKind,
    ): Int {
        val value = intOrDefault(key, default)
        val validValues = when (kind) {
            AodDurationKind.TEMPORARY -> TEMPORARY_AOD_DURATIONS
            AodDurationKind.SMART -> SMART_AOD_DURATIONS
        }
        if (value != 0 && value !in validValues) invalid("Invalid $key value")
        return value
    }

    private fun JsonObject.wallpaperScaleModeOrDefault(default: Int): Int {
        val value = intOrDefault("wallpaperVideoScaleMode", default)
        if (value !in 0..3) invalid("Invalid wallpaperVideoScaleMode value")
        return value
    }

    private fun JsonObject.navigationStyleOrDefault(default: NavigationBarStyle): NavigationBarStyle {
        val value = get("navigationBarStyle") ?: return legacyNavigationStyle(default)
        if (!value.isJsonPrimitive || !value.asJsonPrimitive.isString) invalid("Invalid navigation bar style")
        return NavigationBarStyle.entries.firstOrNull { it.key == value.asString }
            ?: invalid("Invalid navigation bar style")
    }

    private fun JsonObject.legacyNavigationStyle(default: NavigationBarStyle): NavigationBarStyle {
        val legacyGlass = get("floatingBottomBarBlur") ?: return default
        if (!legacyGlass.isJsonPrimitive || !legacyGlass.asJsonPrimitive.isBoolean) {
            invalid("Invalid legacy navigation bar style")
        }
        return if (legacyGlass.asBoolean) NavigationBarStyle.LIQUID_GLASS else NavigationBarStyle.OS4
    }

    private inline fun <reified T : Enum<T>> JsonObject.enumOrDefault(
        key: String,
        default: T,
    ): T {
        val value = get(key) ?: return default
        if (!value.isJsonPrimitive || !value.asJsonPrimitive.isString) invalid("Invalid $key value")
        return enumValues<T>().firstOrNull { it.name == value.asString }
            ?: invalid("Invalid $key value")
    }

    private fun JsonObject.booleanOrDefault(key: String, default: Boolean): Boolean {
        val value = get(key) ?: return default
        if (!value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) invalid("Invalid $key value")
        return value.asBoolean
    }

    private fun JsonObject.requiredString(key: String): String {
        val value = get(key)
        if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString) invalid("Invalid $key value")
        return value.asString
    }

    private fun JsonObject.requiredInt(key: String): Int = intOrDefault(key, 0)

    private fun JsonObject.intOrDefault(key: String, default: Int): Int {
        val value = get(key) ?: return default
        if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) invalid("Invalid $key value")
        return value.asBigDecimal.toIntExactOrInvalid(key)
    }

    private fun JsonObject.boundedFloat(
        key: String,
        default: Float,
        minimum: Float,
        maximum: Float,
    ): Float {
        val value = get(key) ?: return default
        if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) invalid("Invalid $key value")
        val number = value.asBigDecimal.toFloat()
        if (!number.isFinite() || number < minimum || number > maximum) invalid("Invalid $key range")
        return number
    }

    private fun JsonElement.requireObject(name: String): JsonObject {
        if (!isJsonObject) invalid("Invalid $name object")
        return asJsonObject
    }

    private fun BigDecimal.toIntExactOrInvalid(name: String): Int = try {
        intValueExact()
    } catch (error: ArithmeticException) {
        invalid("Invalid $name integer")
    }

    private fun validateSecurityMargin(value: Int): Int {
        if (value !in ModuleConfigKeys.MIN_MARGIN..ModuleConfigKeys.MAX_MARGIN) {
            invalid("Invalid security margin")
        }
        return normalizeSecurityMargin(value)
    }

    private fun invalid(message: String): Nothing = throw InvalidSettingsBackupException(message)
}

internal fun decodeUtf8Backup(bytes: ByteArray): String {
    if (bytes.size > SettingsBackupCodec.MAX_BACKUP_BYTES) throw SettingsBackupTooLargeException()
    return try {
        StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (error: Exception) {
        throw InvalidSettingsBackupException("Settings backup is not valid UTF-8")
    }
}
