package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.biblioDataStore: DataStore<Preferences> by preferencesDataStore(name = "bibliofile_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("design_theme")

    val selectedTheme: Flow<BiblioDesignTheme> = context.biblioDataStore.data.map { prefs ->
        BiblioDesignTheme.fromRaw(prefs[themeKey])
    }

    suspend fun saveTheme(theme: BiblioDesignTheme) {
        context.biblioDataStore.edit { prefs ->
            prefs[themeKey] = theme.name
        }
    }
}
