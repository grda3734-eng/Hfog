package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.AngleUnit
import com.example.engine.NumberFormatStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calculator_settings")

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val englishLabel: String,
    val isRtl: Boolean,
) {
    FA("fa", "فارسی", "Persian", true),
    EN("en", "English", "English", false),
    AR("ar", "العربية", "Arabic", true),
    DE("de", "Deutsch", "German", false),
    FR("fr", "Français", "French", false),
    ES("es", "Español", "Spanish", false),
    ZH("zh", "中文", "Chinese", false),
    JA("ja", "日本語", "Japanese", false),
}

enum class ThemePreference {
    SYSTEM,
    DARK,
    LIGHT,
}

enum class NavigationLayoutMode {
    ADAPTIVE,
    DRAWER,
    BOTTOM_BAR,
}

enum class KeypadLayoutStyle {
    STANDARD,
    COMPACT,
    WORKSTATION,
}

enum class OperatorHandedness {
    RIGHT,
    LEFT,
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.FA,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val navigationLayout: NavigationLayoutMode = NavigationLayoutMode.ADAPTIVE,
    val keypadLayout: KeypadLayoutStyle = KeypadLayoutStyle.STANDARD,
    val handedness: OperatorHandedness = OperatorHandedness.RIGHT,
    val numberFormat: NumberFormatStyle = NumberFormatStyle.INTERNATIONAL,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val precision: Int = 10,
    val useGrouping: Boolean = true,
    val hapticEnabled: Boolean = true,
    val memoryValue: Double = 0.0,
    val hasMemory: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val NAV_LAYOUT = stringPreferencesKey("nav_layout")
        val KEYPAD_LAYOUT = stringPreferencesKey("keypad_layout")
        val HANDEDNESS = stringPreferencesKey("handedness")
        val NUMBER_FORMAT = stringPreferencesKey("number_format")
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val PRECISION = intPreferencesKey("precision")
        val USE_GROUPING = booleanPreferencesKey("use_grouping")
        val HAPTIC = booleanPreferencesKey("haptic")
        val MEMORY_VAL = doublePreferencesKey("memory_val")
        val HAS_MEMORY = booleanPreferencesKey("has_memory")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            language = prefs[Keys.LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.FA,
            themePreference = prefs[Keys.THEME]?.let { name ->
                runCatching { ThemePreference.valueOf(name) }.getOrNull()
            } ?: ThemePreference.DARK,
            navigationLayout = prefs[Keys.NAV_LAYOUT]?.let { name ->
                runCatching { NavigationLayoutMode.valueOf(name) }.getOrNull()
            } ?: NavigationLayoutMode.ADAPTIVE,
            keypadLayout = prefs[Keys.KEYPAD_LAYOUT]?.let { name ->
                runCatching { KeypadLayoutStyle.valueOf(name) }.getOrNull()
            } ?: KeypadLayoutStyle.STANDARD,
            handedness = prefs[Keys.HANDEDNESS]?.let { name ->
                runCatching { OperatorHandedness.valueOf(name) }.getOrNull()
            } ?: OperatorHandedness.RIGHT,
            numberFormat = prefs[Keys.NUMBER_FORMAT]?.let { name ->
                runCatching { NumberFormatStyle.valueOf(name) }.getOrNull()
            } ?: NumberFormatStyle.INTERNATIONAL,
            angleUnit = prefs[Keys.ANGLE_UNIT]?.let { name ->
                runCatching { AngleUnit.valueOf(name) }.getOrNull()
            } ?: AngleUnit.DEG,
            precision = (prefs[Keys.PRECISION] ?: 10).coerceIn(2, 14),
            useGrouping = prefs[Keys.USE_GROUPING] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC] ?: true,
            memoryValue = prefs[Keys.MEMORY_VAL] ?: 0.0,
            hasMemory = prefs[Keys.HAS_MEMORY] ?: false,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setNavigationLayout(mode: NavigationLayoutMode) {
        context.dataStore.edit { it[Keys.NAV_LAYOUT] = mode.name }
    }

    suspend fun setKeypadLayout(style: KeypadLayoutStyle) {
        context.dataStore.edit { it[Keys.KEYPAD_LAYOUT] = style.name }
    }

    suspend fun setHandedness(handedness: OperatorHandedness) {
        context.dataStore.edit { it[Keys.HANDEDNESS] = handedness.name }
    }

    suspend fun setNumberFormat(style: NumberFormatStyle) {
        context.dataStore.edit { it[Keys.NUMBER_FORMAT] = style.name }
    }

    suspend fun setAngleUnit(unit: AngleUnit) {
        context.dataStore.edit { it[Keys.ANGLE_UNIT] = unit.name }
    }

    suspend fun setPrecision(precision: Int) {
        context.dataStore.edit { it[Keys.PRECISION] = precision.coerceIn(2, 14) }
    }

    suspend fun setUseGrouping(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_GROUPING] = enabled }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC] = enabled }
    }

    suspend fun setMemory(value: Double, hasMemory: Boolean) {
        context.dataStore.edit {
            it[Keys.MEMORY_VAL] = value
            it[Keys.HAS_MEMORY] = hasMemory
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }
}
