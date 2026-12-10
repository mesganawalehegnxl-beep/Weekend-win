package com.example.i18n

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String, val shortLabel: String, val nativeName: String) {
  EN("en", "EN", "English"),
  AM("am", "አማ", "አማርኛ"),
  ;

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: EN
  }
}

private val Context.languageDataStore by preferencesDataStore(name = "weekend_win_prefs")

class LanguageStore(private val context: Context) {
  private val keyLanguage = stringPreferencesKey("preferred_language")

  val languageFlow: Flow<AppLanguage> =
    context.languageDataStore.data.map { prefs ->
      AppLanguage.fromCode(prefs[keyLanguage])
    }

  suspend fun setLanguage(language: AppLanguage) {
    context.languageDataStore.edit { prefs ->
      prefs[keyLanguage] = language.code
    }
  }
}
