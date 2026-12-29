package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nvcDataStore: DataStore<Preferences> by preferencesDataStore(name = "nvc_prefs")

class ThemePreferences(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_mode")

  val themeMode: Flow<AppThemeMode> = context.nvcDataStore.data.map { prefs ->
    val raw = prefs[themeKey] ?: AppThemeMode.LIGHT.name
    AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.LIGHT
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.nvcDataStore.edit { prefs ->
      prefs[themeKey] = mode.name
    }
  }
}
