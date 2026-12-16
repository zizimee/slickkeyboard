package com.don.slickkeyboard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(name = "slick_keyboard_prefs")

data class KeyboardSettings(
    val heightScale: Float = 1.0f,
    val flickThresholdDp: Float = 18f,
    val hapticStrength: Int = 2,
    val continuousVoice: Boolean = true,
    val showBeginnerGuide: Boolean = true,
    val oneHandedMode: Int = 0,
    val quickPhrases: List<String> = listOf(
        "안녕하세요, 확인 후 연락드리겠습니다.",
        "감사합니다!",
        "지금 이동 중입니다. 잠시 후 통화 가능할까요?",
        "네, 알겠습니다."
    )
)

class KeyboardSettingsRepository(private val context: Context) {
    companion object {
        private val KEY_HEIGHT_SCALE = floatPreferencesKey("height_scale")
        private val KEY_FLICK_THRESHOLD = floatPreferencesKey("flick_threshold_dp")
        private val KEY_HAPTIC_STRENGTH = intPreferencesKey("haptic_strength")
        private val KEY_CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice")
        private val KEY_SHOW_BEGINNER_GUIDE = booleanPreferencesKey("show_beginner_guide")
        private val KEY_ONE_HANDED_MODE = intPreferencesKey("one_handed_mode")
        private val KEY_QUICK_PHRASES = stringPreferencesKey("quick_phrases_joined")
        private const val DELIMITER = "|||"
    }

    val settingsFlow: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { prefs ->
        val default = KeyboardSettings()
        val rawPhrases = prefs[KEY_QUICK_PHRASES]
        val phrases = if (rawPhrases == null) {
            default.quickPhrases
        } else {
            rawPhrases.split(DELIMITER).filter { it.isNotBlank() }
        }

        KeyboardSettings(
            heightScale = prefs[KEY_HEIGHT_SCALE] ?: default.heightScale,
            flickThresholdDp = prefs[KEY_FLICK_THRESHOLD] ?: default.flickThresholdDp,
            hapticStrength = prefs[KEY_HAPTIC_STRENGTH] ?: default.hapticStrength,
            continuousVoice = prefs[KEY_CONTINUOUS_VOICE] ?: default.continuousVoice,
            showBeginnerGuide = prefs[KEY_SHOW_BEGINNER_GUIDE] ?: default.showBeginnerGuide,
            oneHandedMode = prefs[KEY_ONE_HANDED_MODE] ?: default.oneHandedMode,
            quickPhrases = phrases
        )
    }

    suspend fun updateHeightScale(value: Float) {
        context.keyboardDataStore.edit { it[KEY_HEIGHT_SCALE] = value.coerceIn(0.85f, 1.25f) }
    }

    suspend fun updateFlickThreshold(dp: Float) {
        context.keyboardDataStore.edit { it[KEY_FLICK_THRESHOLD] = dp.coerceIn(14f, 34f) }
    }

    suspend fun updateHapticStrength(strength: Int) {
        context.keyboardDataStore.edit { it[KEY_HAPTIC_STRENGTH] = strength.coerceIn(0, 3) }
    }

    suspend fun updateContinuousVoice(enabled: Boolean) {
        context.keyboardDataStore.edit { it[KEY_CONTINUOUS_VOICE] = enabled }
    }

    suspend fun updateShowBeginnerGuide(enabled: Boolean) {
        context.keyboardDataStore.edit { it[KEY_SHOW_BEGINNER_GUIDE] = enabled }
    }

    suspend fun updateOneHandedMode(modeCode: Int) {
        context.keyboardDataStore.edit { it[KEY_ONE_HANDED_MODE] = modeCode.coerceIn(0, 2) }
    }

    suspend fun addQuickPhrase(phrase: String) {
        val trimmed = phrase.trim()
        if (trimmed.isEmpty()) return
        context.keyboardDataStore.edit { prefs ->
            val current = prefs[KEY_QUICK_PHRASES]?.split(DELIMITER)?.filter { it.isNotBlank() }
                ?: KeyboardSettings().quickPhrases
            val updated = (listOf(trimmed) + current).distinct().take(12)
            prefs[KEY_QUICK_PHRASES] = updated.joinToString(DELIMITER)
        }
    }

    suspend fun removeQuickPhrase(phrase: String) {
        context.keyboardDataStore.edit { prefs ->
            val current = prefs[KEY_QUICK_PHRASES]?.split(DELIMITER)?.filter { it.isNotBlank() }
                ?: KeyboardSettings().quickPhrases
            val updated = current.filterNot { it == phrase }
            prefs[KEY_QUICK_PHRASES] = updated.joinToString(DELIMITER)
        }
    }
}
