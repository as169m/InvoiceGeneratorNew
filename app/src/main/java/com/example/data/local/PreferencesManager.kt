package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentPreset
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "invoice_studio_prefs")

data class UserAppPreferences(
    val activeCompanyId: Long? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.ROYAL_BLUE,
    val reminderTemplate: String = "Dear {customer}, this is a polite reminder regarding Invoice {invoice_number} for {outstanding} due on {due_date}. You may pay directly via UPI ({upi_id}). Thank you — {company}."
)

class PreferencesManager(private val context: Context) {

    private val KEY_ACTIVE_COMPANY = longPreferencesKey("active_company_id")
    private val KEY_THEME = stringPreferencesKey("theme_preference")
    private val KEY_ACCENT = stringPreferencesKey("accent_preset")
    private val KEY_REMINDER_TEMPLATE = stringPreferencesKey("reminder_template")

    val preferencesFlow: Flow<UserAppPreferences> = context.dataStore.data.map { prefs ->
        UserAppPreferences(
            activeCompanyId = prefs[KEY_ACTIVE_COMPANY],
            themePreference = prefs[KEY_THEME]?.let { name ->
                ThemePreference.entries.firstOrNull { it.name == name }
            } ?: ThemePreference.SYSTEM,
            accentPreset = prefs[KEY_ACCENT]?.let { AccentPreset.fromName(it) }
                ?: AccentPreset.ROYAL_BLUE,
            reminderTemplate = prefs[KEY_REMINDER_TEMPLATE]
                ?: "Dear {customer}, this is a polite reminder regarding Invoice {invoice_number} for {outstanding} due on {due_date}. You may pay directly via UPI ({upi_id}). Thank you — {company}."
        )
    }

    suspend fun setActiveCompanyId(companyId: Long) {
        context.dataStore.edit { it[KEY_ACTIVE_COMPANY] = companyId }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[KEY_THEME] = theme.name }
    }

    suspend fun setAccentPreset(accent: AccentPreset) {
        context.dataStore.edit { it[KEY_ACCENT] = accent.name }
    }

    suspend fun setReminderTemplate(template: String) {
        context.dataStore.edit { it[KEY_REMINDER_TEMPLATE] = template }
    }
}
