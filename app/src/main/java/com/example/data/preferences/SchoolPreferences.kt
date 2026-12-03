package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.schoolDataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_school_prefs")

data class SchoolSettingsState(
    val schoolName: String = "المدرسة الذكية النموذجية",
    val schoolLogoPath: String? = null,
    val academicYear: String = "2026-2027",
    val currentSemester: String = "الفصل الأول",
    val isDarkTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val loggedInUserId: Long? = null
)

class SchoolPreferences(private val context: Context) {
    private object Keys {
        val SCHOOL_NAME = stringPreferencesKey("school_name")
        val SCHOOL_LOGO_PATH = stringPreferencesKey("school_logo_path")
        val ACADEMIC_YEAR = stringPreferencesKey("academic_year")
        val CURRENT_SEMESTER = stringPreferencesKey("current_semester")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
    }

    val settingsFlow: Flow<SchoolSettingsState> = context.schoolDataStore.data.map { prefs ->
        SchoolSettingsState(
            schoolName = prefs[Keys.SCHOOL_NAME] ?: "المدرسة الذكية النموذجية",
            schoolLogoPath = prefs[Keys.SCHOOL_LOGO_PATH]?.takeIf { it.isNotBlank() },
            academicYear = prefs[Keys.ACADEMIC_YEAR] ?: "2026-2027",
            currentSemester = prefs[Keys.CURRENT_SEMESTER] ?: "الفصل الأول",
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            loggedInUserId = prefs[Keys.LOGGED_IN_USER_ID]?.takeIf { it > 0L }
        )
    }

    suspend fun setLoggedInUserId(userId: Long?) {
        context.schoolDataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(Keys.LOGGED_IN_USER_ID)
            } else {
                prefs[Keys.LOGGED_IN_USER_ID] = userId
            }
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.schoolDataStore.edit { it[Keys.IS_DARK_THEME] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.schoolDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updateSchoolBranding(schoolName: String, logoPath: String?) {
        context.schoolDataStore.edit { prefs ->
            prefs[Keys.SCHOOL_NAME] = schoolName.trim().ifEmpty { "المدرسة الذكية النموذجية" }
            if (logoPath.isNullOrBlank()) {
                prefs.remove(Keys.SCHOOL_LOGO_PATH)
            } else {
                prefs[Keys.SCHOOL_LOGO_PATH] = logoPath
            }
        }
    }

    suspend fun updateAcademicPeriod(academicYear: String, semester: String) {
        context.schoolDataStore.edit { prefs ->
            prefs[Keys.ACADEMIC_YEAR] = academicYear.trim().ifEmpty { "2026-2027" }
            prefs[Keys.CURRENT_SEMESTER] = semester.trim().ifEmpty { "الفصل الأول" }
        }
    }
}
