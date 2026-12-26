package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.ToolCatalog
import com.example.data.preferences.QuickoraPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.HistoryEntry
import com.example.domain.model.QuickoraUiState
import com.example.domain.model.ThemeMode
import com.example.domain.model.ToolCategoryId
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class QuickoraViewModel(
    private val preferencesRepository: QuickoraPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickoraUiState())
    val uiState: StateFlow<QuickoraUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        isLoaded = true,
                        onboardingCompleted = prefs.onboardingCompleted,
                        themeMode = prefs.themeMode,
                        selectedLanguage = prefs.selectedLanguage,
                        notificationsEnabled = prefs.notificationsEnabled,
                        favoriteToolIds = prefs.favoriteToolIds,
                        historyEntries = prefs.historyEntries,
                    )
                }
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            _messages.tryEmit("Language preference saved: ${language.displayName}")
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
        }
    }

    fun toggleFavorite(toolId: String) {
        val tool = ToolCatalog.getTool(toolId) ?: return
        val willBeFavorite = toolId !in _uiState.value.favoriteToolIds
        viewModelScope.launch {
            preferencesRepository.toggleFavorite(toolId)
            val msg = if (willBeFavorite) {
                "Added ${tool.title} to Favorites"
            } else {
                "Removed ${tool.title} from Favorites"
            }
            _messages.tryEmit(msg)
        }
    }

    fun recordToolOpened(toolId: String) {
        val status = if (com.example.ui.navigation.ToolRouter.isReady(toolId)) {
            "Opened tool"
        } else {
            "Viewed (${com.example.ui.navigation.ToolRouter.shortBadgeFor(toolId)})"
        }
        recordToolActivity(toolId, status)
    }

    fun recordToolActivity(toolId: String, status: String) {
        val tool = ToolCatalog.getTool(toolId) ?: return
        viewModelScope.launch {
            val entry = HistoryEntry(
                id = UUID.randomUUID().toString(),
                toolId = tool.id,
                toolTitle = tool.title,
                categoryId = tool.categoryId,
                status = status,
                timestampMillis = System.currentTimeMillis(),
                isFileActivity = tool.isFileTool,
            )
            preferencesRepository.recordHistoryEntry(entry)
        }
    }

    fun deleteHistoryEntry(entryId: String) {
        viewModelScope.launch {
            preferencesRepository.deleteHistoryEntry(entryId)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            preferencesRepository.clearHistory()
            _messages.tryEmit("Recent history cleared")
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val clearedBytes = preferencesRepository.clearAppCache()
            val label = when {
                clearedBytes <= 0L -> "Quickora cache is already clean"
                clearedBytes < 1024L -> "Cleared $clearedBytes B of temp cache"
                clearedBytes < 1024L * 1024L -> "Cleared ${clearedBytes / 1024L} KB of temp cache"
                else -> "Cleared %.1f MB of temp cache".format(clearedBytes / (1024f * 1024f))
            }
            _messages.tryEmit(label)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateSearchCategory(categoryId: ToolCategoryId?) {
        _uiState.update { it.copy(selectedSearchCategory = categoryId) }
    }

    fun showMessage(message: String) {
        _messages.tryEmit(message)
    }

    class Factory(
        private val preferencesRepository: QuickoraPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(QuickoraViewModel::class.java)) {
                return QuickoraViewModel(preferencesRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
