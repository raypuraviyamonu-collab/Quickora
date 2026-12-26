package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.HistoryEntry
import com.example.domain.model.ThemeMode
import com.example.domain.model.ToolCategoryId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

private val Context.quickoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "quickora_preferences"
)

data class PersistedPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = true,
    val favoriteToolIds: Set<String> = emptySet(),
    val historyEntries: List<HistoryEntry> = emptyList(),
)

class QuickoraPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FAVORITE_TOOL_IDS = stringSetPreferencesKey("favorite_tool_ids")
        val HISTORY_JSON = stringPreferencesKey("history_entries_json")
    }

    val preferencesFlow: Flow<PersistedPreferences> = context.quickoraDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            PersistedPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                selectedLanguage = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE]),
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                favoriteToolIds = prefs[Keys.FAVORITE_TOOL_IDS] ?: emptySet(),
                historyEntries = decodeHistory(prefs[Keys.HISTORY_JSON]),
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.quickoraDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.quickoraDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.quickoraDataStore.edit { it[Keys.LANGUAGE_CODE] = language.code }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.quickoraDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun toggleFavorite(toolId: String) {
        context.quickoraDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_TOOL_IDS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(toolId)) {
                current.remove(toolId)
            }
            prefs[Keys.FAVORITE_TOOL_IDS] = current
        }
    }

    suspend fun recordHistoryEntry(entry: HistoryEntry) {
        context.quickoraDataStore.edit { prefs ->
            val existing = decodeHistory(prefs[Keys.HISTORY_JSON])
                .filterNot { it.toolId == entry.toolId && it.status == entry.status }
            val updated = (listOf(entry) + existing).take(MAX_HISTORY_ITEMS)
            prefs[Keys.HISTORY_JSON] = encodeHistory(updated)
        }
    }

    suspend fun deleteHistoryEntry(entryId: String) {
        context.quickoraDataStore.edit { prefs ->
            val updated = decodeHistory(prefs[Keys.HISTORY_JSON]).filterNot { it.id == entryId }
            prefs[Keys.HISTORY_JSON] = encodeHistory(updated)
        }
    }

    suspend fun clearHistory() {
        context.quickoraDataStore.edit { prefs ->
            prefs.remove(Keys.HISTORY_JSON)
        }
    }

    suspend fun clearAppCache(): Long = withContext(Dispatchers.IO) {
        val cacheDir = context.cacheDir ?: return@withContext 0L
        var clearedBytes = 0L
        cacheDir.listFiles()?.forEach { child ->
            clearedBytes += directorySize(child)
            child.deleteRecursively()
        }
        clearedBytes
    }

    private fun directorySize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }

    private fun encodeHistory(entries: List<HistoryEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("toolId", entry.toolId)
                put("toolTitle", entry.toolTitle)
                put("categoryId", entry.categoryId.routeKey)
                put("status", entry.status)
                put("timestampMillis", entry.timestampMillis)
                put("isFileActivity", entry.isFileActivity)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeHistory(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val categoryId = ToolCategoryId.fromKey(obj.optString("categoryId")) ?: continue
                    val id = obj.optString("id")
                    val toolId = obj.optString("toolId")
                    val toolTitle = obj.optString("toolTitle")
                    if (id.isBlank() || toolId.isBlank() || toolTitle.isBlank()) continue
                    add(
                        HistoryEntry(
                            id = id,
                            toolId = toolId,
                            toolTitle = toolTitle,
                            categoryId = categoryId,
                            status = obj.optString("status", "Previewed"),
                            timestampMillis = obj.optLong("timestampMillis", 0L),
                            isFileActivity = obj.optBoolean("isFileActivity", false),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val MAX_HISTORY_ITEMS = 50
    }
}
