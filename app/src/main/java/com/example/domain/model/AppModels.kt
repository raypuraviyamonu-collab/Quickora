package com.example.domain.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    SPANISH("es", "Spanish", "Español"),
    FRENCH("fr", "French", "Français"),
    GERMAN("de", "German", "Deutsch"),
    PORTUGUESE("pt", "Portuguese", "Português"),
    ARABIC("ar", "Arabic", "العربية");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ToolCategoryId(val routeKey: String) {
    PDF_DOCUMENT("pdf_document"),
    IMAGE_PHOTO("image_photo"),
    CALCULATORS("calculators"),
    FILE_CONVERSION("file_conversion"),
    STORAGE_UTILITIES("storage_utilities"),
    AI_PRODUCTIVITY("ai_productivity"),
    ADVANCED_AI("advanced_ai");

    companion object {
        fun fromKey(key: String?): ToolCategoryId? =
            entries.firstOrNull { it.routeKey == key }
    }
}

enum class ExecutionMode(val badgeLabel: String) {
    OFFLINE_LOCAL("Offline"),
    INTERNET_SERVICE("Internet"),
    AI_CLOUD("AI Cloud"),
}

enum class ImplementationPhase(val number: Int, val title: String) {
    PHASE_2(2, "Phase 2 • Core Offline Tools"),
    PHASE_3(3, "Phase 3 • PDF & Document"),
    PHASE_4(4, "Phase 4 • Image Tools"),
    PHASE_5(5, "Phase 5 • File & Daily Utilities"),
    PHASE_6(6, "Phase 6 • AI Features"),
    ;

    val shortBadge: String get() = "Phase $number"
}

data class ToolCategory(
    val id: ToolCategoryId,
    val title: String,
    val shortTitle: String,
    val description: String,
    val icon: ImageVector,
    val accentColor: Color,
    val phaseLabel: String,
    val isOptionalAdvanced: Boolean = false,
)

data class ToolItem(
    val id: String,
    val title: String,
    val shortDescription: String,
    val fullDescription: String,
    val categoryId: ToolCategoryId,
    val icon: ImageVector,
    val keywords: List<String>,
    val phase: ImplementationPhase,
    val executionMode: ExecutionMode = ExecutionMode.OFFLINE_LOCAL,
    val isProEnhanced: Boolean = false,
    val usesAiCredits: Boolean = false,
    val isFrequentlyUsed: Boolean = false,
    val isFileTool: Boolean = false,
    val plannedCapabilities: List<String>,
    val privacyNote: String,
)

data class HistoryEntry(
    val id: String,
    val toolId: String,
    val toolTitle: String,
    val categoryId: ToolCategoryId,
    val status: String,
    val timestampMillis: Long,
    val isFileActivity: Boolean,
)

data class QuickoraUiState(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = true,
    val favoriteToolIds: Set<String> = emptySet(),
    val historyEntries: List<HistoryEntry> = emptyList(),
    val searchQuery: String = "",
    val selectedSearchCategory: ToolCategoryId? = null,
)
