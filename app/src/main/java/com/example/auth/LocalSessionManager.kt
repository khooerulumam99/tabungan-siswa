package com.example.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "tabungan_session")

data class LocalUserSession(
    val userId: String,
    val displayName: String,
    val schoolName: String = ""
)

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val session: LocalUserSession) : SessionState
}

class LocalSessionManager(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("active_user_id")
        val DISPLAY_NAME = stringPreferencesKey("active_display_name")
        val SCHOOL_NAME = stringPreferencesKey("active_school_name")
    }

    val sessionState: Flow<SessionState> = context.sessionDataStore.data.map { prefs ->
        val uid = prefs[Keys.USER_ID].orEmpty().trim()
        val name = prefs[Keys.DISPLAY_NAME].orEmpty().trim()
        val school = prefs[Keys.SCHOOL_NAME].orEmpty().trim()
        if (uid.isNotEmpty() && name.isNotEmpty()) {
            SessionState.Authenticated(
                LocalUserSession(
                    userId = uid,
                    displayName = name,
                    schoolName = school
                )
            )
        } else {
            SessionState.Unauthenticated
        }
    }

    suspend fun signInWithName(
        displayName: String,
        schoolName: String = "",
        existingUserId: String? = null
    ): LocalUserSession {
        val cleanName = displayName.trim().take(100)
        require(cleanName.isNotEmpty()) { "Masukkan nama Anda terlebih dahulu." }
        val cleanSchool = schoolName.trim().take(120)
        val userId = existingUserId?.trim()?.takeIf { it.isNotEmpty() }
            ?: buildUserIdFromName(cleanName)

        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.DISPLAY_NAME] = cleanName
            prefs[Keys.SCHOOL_NAME] = cleanSchool
        }

        return LocalUserSession(
            userId = userId,
            displayName = cleanName,
            schoolName = cleanSchool
        )
    }

    suspend fun updateSessionName(displayName: String, schoolName: String) {
        val cleanName = displayName.trim().take(100)
        val cleanSchool = schoolName.trim().take(120)
        if (cleanName.isEmpty()) return
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = cleanName
            prefs[Keys.SCHOOL_NAME] = cleanSchool
        }
    }

    suspend fun signOut() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.SCHOOL_NAME)
        }
    }
}

internal fun buildUserIdFromName(name: String): String {
    val slug = name.trim()
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(48)
    return if (slug.isNotEmpty()) "user_$slug" else "user_petugas"
}
