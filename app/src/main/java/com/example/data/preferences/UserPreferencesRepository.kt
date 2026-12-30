package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.PersianFontChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hafezDataStore: DataStore<Preferences> by preferencesDataStore(name = "hafez_prefs")

data class UserPreferences(
    val darkTheme: Boolean = true,
    val fontChoice: PersianFontChoice = PersianFontChoice.AMIRI,
    val textScale: Float = 1.0f,
    val animationIntensity: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val musicEnabled: Boolean = false,
    val musicVolume: Float = 0.45f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.7f,
    val voiceSpeed: Float = 0.82f,
    val voiceVolume: Float = 1.0f,
    val lastDrawnPoemId: String = ""
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val ANIM_INTENSITY = floatPreferencesKey("anim_intensity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val LAST_DRAWN_POEM_ID = stringPreferencesKey("last_drawn_poem_id")
    }

    val preferences: Flow<UserPreferences> = context.hafezDataStore.data.map { prefs ->
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            fontChoice = PersianFontChoice.fromKey(prefs[Keys.FONT_CHOICE] ?: PersianFontChoice.AMIRI.key),
            textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.3f),
            animationIntensity = (prefs[Keys.ANIM_INTENSITY] ?: 1.0f).coerceIn(0.3f, 1.2f),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.45f).coerceIn(0f, 1f),
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.7f).coerceIn(0f, 1f),
            voiceSpeed = (prefs[Keys.VOICE_SPEED] ?: 0.82f).coerceIn(0.55f, 1.25f),
            voiceVolume = (prefs[Keys.VOICE_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            lastDrawnPoemId = prefs[Keys.LAST_DRAWN_POEM_ID] ?: ""
        )
    }

    suspend fun setLastDrawnPoemId(poemId: String) {
        context.hafezDataStore.edit { it[Keys.LAST_DRAWN_POEM_ID] = poemId }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.hafezDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setFontChoice(choice: PersianFontChoice) {
        context.hafezDataStore.edit { it[Keys.FONT_CHOICE] = choice.key }
    }

    suspend fun setTextScale(scale: Float) {
        context.hafezDataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.3f) }
    }

    suspend fun setAnimationIntensity(intensity: Float) {
        context.hafezDataStore.edit { it[Keys.ANIM_INTENSITY] = intensity.coerceIn(0.3f, 1.2f) }
    }

    suspend fun setReducedMotion(reduced: Boolean) {
        context.hafezDataStore.edit { it[Keys.REDUCED_MOTION] = reduced }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.hafezDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.hafezDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.hafezDataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.hafezDataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.hafezDataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.55f, 1.25f) }
    }

    suspend fun setVoiceVolume(volume: Float) {
        context.hafezDataStore.edit { it[Keys.VOICE_VOLUME] = volume.coerceIn(0f, 1f) }
    }
}
