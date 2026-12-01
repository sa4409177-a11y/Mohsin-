package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "islamic_hidayat_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val arabicFontSize: Int = 26,
    val urduFontSize: Int = 18,
    val useNastaliqUrdu: Boolean = false,
    val arabicScriptEdition: String = "ara-quranuthmanienc",
    val ayahsPerBookPage: Int = 3,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ARABIC_FONT_SIZE = intPreferencesKey("arabic_font_size")
        val URDU_FONT_SIZE = intPreferencesKey("urdu_font_size")
        val USE_NASTALIQ_URDU = booleanPreferencesKey("use_nastaliq_urdu")
        val ARABIC_SCRIPT_EDITION = stringPreferencesKey("arabic_script_edition")
        val AYAHS_PER_BOOK_PAGE = intPreferencesKey("ayahs_per_book_page")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        UserPreferences(
            themeMode = theme,
            arabicFontSize = (prefs[Keys.ARABIC_FONT_SIZE] ?: 26).coerceIn(18, 42),
            urduFontSize = (prefs[Keys.URDU_FONT_SIZE] ?: 18).coerceIn(14, 30),
            useNastaliqUrdu = prefs[Keys.USE_NASTALIQ_URDU] ?: false,
            arabicScriptEdition = prefs[Keys.ARABIC_SCRIPT_EDITION] ?: "ara-quranuthmanienc",
            ayahsPerBookPage = (prefs[Keys.AYAHS_PER_BOOK_PAGE] ?: 3).coerceIn(1, 6),
            lastReadSurah = (prefs[Keys.LAST_READ_SURAH] ?: 1).coerceIn(1, 114),
            lastReadAyah = (prefs[Keys.LAST_READ_AYAH] ?: 1).coerceAtLeast(1)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setArabicFontSize(size: Int) {
        context.dataStore.edit { it[Keys.ARABIC_FONT_SIZE] = size.coerceIn(18, 42) }
    }

    suspend fun setUrduFontSize(size: Int) {
        context.dataStore.edit { it[Keys.URDU_FONT_SIZE] = size.coerceIn(14, 30) }
    }

    suspend fun setUseNastaliqUrdu(useNastaliq: Boolean) {
        context.dataStore.edit { it[Keys.USE_NASTALIQ_URDU] = useNastaliq }
    }

    suspend fun setArabicScriptEdition(edition: String) {
        context.dataStore.edit { it[Keys.ARABIC_SCRIPT_EDITION] = edition }
    }

    suspend fun setAyahsPerBookPage(count: Int) {
        context.dataStore.edit { it[Keys.AYAHS_PER_BOOK_PAGE] = count.coerceIn(1, 6) }
    }

    suspend fun setLastRead(surah: Int, ayah: Int) {
        context.dataStore.edit {
            it[Keys.LAST_READ_SURAH] = surah.coerceIn(1, 114)
            it[Keys.LAST_READ_AYAH] = ayah.coerceAtLeast(1)
        }
    }
}
