package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.InterfaceMode
import com.example.data.model.SortDirection
import com.example.data.model.SortField
import com.example.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.tvPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "oebox_tv_prefs")

data class TvSettingsState(
    val languageCode: String = "ar",
    val viewMode: ViewMode = ViewMode.GRID,
    val sortField: SortField = SortField.DATE,
    val sortDirection: SortDirection = SortDirection.DESC,
    val subtitleIso: String = "ar",
    val recentHidden: Boolean = false,
    val defaultPlaybackSpeed: Float = 1.0f,
    val hasVaultPin: Boolean = false,
    val interfaceMode: InterfaceMode = InterfaceMode.AUTO
)

class TvPreferencesStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_FIELD = stringPreferencesKey("sort_field")
        val SORT_DIR = stringPreferencesKey("sort_direction")
        val SUBTITLE_ISO = stringPreferencesKey("subtitle_iso")
        val RECENT_HIDDEN = booleanPreferencesKey("recent_hidden")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val INTERFACE_MODE = stringPreferencesKey("interface_mode")
    }

    val settingsFlow: Flow<TvSettingsState> = context.tvPrefsDataStore.data.map { prefs ->
        TvSettingsState(
            languageCode = prefs[Keys.LANGUAGE] ?: "ar",
            viewMode = enumValues<ViewMode>().firstOrNull { it.name == prefs[Keys.VIEW_MODE] } ?: ViewMode.GRID,
            sortField = enumValues<SortField>().firstOrNull { it.name == prefs[Keys.SORT_FIELD] } ?: SortField.DATE,
            sortDirection = enumValues<SortDirection>().firstOrNull { it.name == prefs[Keys.SORT_DIR] } ?: SortDirection.DESC,
            subtitleIso = prefs[Keys.SUBTITLE_ISO] ?: "ar",
            recentHidden = prefs[Keys.RECENT_HIDDEN] ?: false,
            defaultPlaybackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            hasVaultPin = !prefs[Keys.VAULT_PIN_HASH].isNullOrBlank(),
            interfaceMode = enumValues<InterfaceMode>().firstOrNull { it.name == prefs[Keys.INTERFACE_MODE] } ?: InterfaceMode.AUTO
        )
    }

    suspend fun setLanguage(code: String) {
        context.tvPrefsDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.tvPrefsDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setSort(field: SortField, direction: SortDirection) {
        context.tvPrefsDataStore.edit {
            it[Keys.SORT_FIELD] = field.name
            it[Keys.SORT_DIR] = direction.name
        }
    }

    suspend fun setSubtitleIso(iso: String) {
        context.tvPrefsDataStore.edit { it[Keys.SUBTITLE_ISO] = iso }
    }

    suspend fun setRecentHidden(hidden: Boolean) {
        context.tvPrefsDataStore.edit { it[Keys.RECENT_HIDDEN] = hidden }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.tvPrefsDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }

    suspend fun setInterfaceMode(mode: InterfaceMode) {
        context.tvPrefsDataStore.edit { it[Keys.INTERFACE_MODE] = mode.name }
    }

    suspend fun setVaultPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = hashPin(pin, salt)
        context.tvPrefsDataStore.edit {
            it[Keys.VAULT_PIN_SALT] = salt
            it[Keys.VAULT_PIN_HASH] = hash
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        var matched = false
        context.tvPrefsDataStore.edit { prefs ->
            val salt = prefs[Keys.VAULT_PIN_SALT].orEmpty()
            val expectedHash = prefs[Keys.VAULT_PIN_HASH].orEmpty()
            matched = expectedHash.isNotEmpty() && hashPin(pin, salt) == expectedHash
        }
        return matched
    }

    suspend fun clearVaultPin() {
        context.tvPrefsDataStore.edit {
            it.remove(Keys.VAULT_PIN_SALT)
            it.remove(Keys.VAULT_PIN_HASH)
        }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
