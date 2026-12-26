package com.example.data.catalog

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RocketLaunch
import com.example.domain.model.ToolCategory
import com.example.domain.model.ToolCategoryId
import com.example.domain.model.ToolItem
import com.example.ui.theme.CategoryAdvancedAi
import com.example.ui.theme.CategoryAi
import com.example.ui.theme.CategoryCalculator
import com.example.ui.theme.CategoryFile
import com.example.ui.theme.CategoryImage
import com.example.ui.theme.CategoryPdf
import com.example.ui.theme.CategoryUtility

object ToolCatalog {

    val categories: List<ToolCategory> = listOf(
        ToolCategory(
            id = ToolCategoryId.PDF_DOCUMENT,
            title = "PDF & Document",
            shortTitle = "PDF & Docs",
            description = "Merge, split, compress, scan, OCR, rotate & inspect documents locally.",
            icon = Icons.Rounded.PictureAsPdf,
            accentColor = CategoryPdf,
            phaseLabel = "Phase 3",
        ),
        ToolCategory(
            id = ToolCategoryId.IMAGE_PHOTO,
            title = "Image & Photo",
            shortTitle = "Images",
            description = "Compress, resize, convert, crop, passport photos, watermark & OCR.",
            icon = Icons.Rounded.Image,
            accentColor = CategoryImage,
            phaseLabel = "Phase 4",
        ),
        ToolCategory(
            id = ToolCategoryId.CALCULATORS,
            title = "Calculators",
            shortTitle = "Calculators",
            description = "Basic, scientific, GST, EMI, loan, age, discount & business math.",
            icon = Icons.Rounded.Calculate,
            accentColor = CategoryCalculator,
            phaseLabel = "Phase 2",
        ),
        ToolCategory(
            id = ToolCategoryId.FILE_CONVERSION,
            title = "File & Conversion",
            shortTitle = "File Tools",
            description = "Inspector, ZIP tools, JSON/XML, Base64, CSV viewer & safe organizers.",
            icon = Icons.Rounded.FolderCopy,
            accentColor = CategoryFile,
            phaseLabel = "Phase 5",
        ),
        ToolCategory(
            id = ToolCategoryId.STORAGE_UTILITIES,
            title = "Storage & Daily Utilities",
            shortTitle = "Daily Utils",
            description = "QR & barcode tools, passwords, timers, converters, notepad & storage.",
            icon = Icons.Rounded.Build,
            accentColor = CategoryUtility,
            phaseLabel = "Phase 2 & 5",
        ),
        ToolCategory(
            id = ToolCategoryId.AI_PRODUCTIVITY,
            title = "AI Productivity",
            shortTitle = "AI Tools",
            description = "Summarize, translate, write, study & brainstorm via Firebase AI Logic.",
            icon = Icons.Rounded.AutoAwesome,
            accentColor = CategoryAi,
            phaseLabel = "Phase 6",
        ),
        ToolCategory(
            id = ToolCategoryId.ADVANCED_AI,
            title = "Advanced AI Studio",
            shortTitle = "Advanced AI",
            description = "Optional cloud AI image, logo, vision & document Q&A modules.",
            icon = Icons.Rounded.RocketLaunch,
            accentColor = CategoryAdvancedAi,
            phaseLabel = "Phase 6 • Optional",
            isOptionalAdvanced = true,
        ),
    )

    val allTools: List<ToolItem> = coreTools + utilityAndAiTools

    val frequentlyUsedTools: List<ToolItem> = allTools.filter { it.isFrequentlyUsed }

    fun getCategory(id: ToolCategoryId): ToolCategory =
        categories.first { it.id == id }

    fun getTool(id: String): ToolItem? =
        allTools.firstOrNull { it.id == id }

    fun getToolsForCategory(categoryId: ToolCategoryId): List<ToolItem> =
        allTools.filter { it.categoryId == categoryId }

    fun countForCategory(categoryId: ToolCategoryId): Int =
        allTools.count { it.categoryId == categoryId }

    fun searchTools(query: String, categoryFilter: ToolCategoryId? = null): List<ToolItem> {
        val base = if (categoryFilter != null) {
            allTools.filter { it.categoryId == categoryFilter }
        } else {
            allTools
        }
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return base
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return base.filter { tool ->
            val categoryTitle = getCategory(tool.categoryId).title.lowercase()
            val searchable = buildString {
                append(tool.title.lowercase())
                append(' ')
                append(tool.shortDescription.lowercase())
                append(' ')
                append(categoryTitle)
                append(' ')
                append(tool.keywords.joinToString(" ").lowercase())
                append(' ')
                append(tool.phase.shortBadge.lowercase())
            }
            tokens.all { token -> searchable.contains(token) }
        }
    }
}
