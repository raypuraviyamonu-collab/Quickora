package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.ToolCatalog
import com.example.data.preferences.QuickoraPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.HistoryEntry
import com.example.domain.model.ThemeMode
import com.example.domain.model.ToolCategoryId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickoraPhase1Test {

    @Test
    fun `app identity string matches Quickora`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Quickora", context.getString(R.string.app_name))
        assertEquals("Everyday Tools. One Quick App.", context.getString(R.string.app_tagline))
    }

    @Test
    fun `tool catalog contains all categories and unique tool ids`() {
        assertEquals(7, ToolCatalog.categories.size)
        assertEquals(20, ToolCatalog.countForCategory(ToolCategoryId.PDF_DOCUMENT))
        assertEquals(16, ToolCatalog.countForCategory(ToolCategoryId.IMAGE_PHOTO))
        assertEquals(15, ToolCatalog.countForCategory(ToolCategoryId.CALCULATORS))
        assertEquals(16, ToolCatalog.countForCategory(ToolCategoryId.FILE_CONVERSION))
        assertEquals(25, ToolCatalog.countForCategory(ToolCategoryId.STORAGE_UTILITIES))
        assertEquals(15, ToolCatalog.countForCategory(ToolCategoryId.AI_PRODUCTIVITY))
        assertEquals(7, ToolCatalog.countForCategory(ToolCategoryId.ADVANCED_AI))
        assertEquals(114, ToolCatalog.allTools.size)

        val uniqueIds = ToolCatalog.allTools.map { it.id }.toSet()
        assertEquals(
            "Every tool ID in ToolCatalog must be unique",
            ToolCatalog.allTools.size,
            uniqueIds.size,
        )
    }

    @Test
    fun `search filters by keyword and category accurately`() {
        val gstResults = ToolCatalog.searchTools("gst")
        assertTrue(gstResults.any { it.id == "gst_calculator" })

        val pdfCompress = ToolCatalog.searchTools("compress", ToolCategoryId.PDF_DOCUMENT)
        assertEquals(listOf("pdf_compressor"), pdfCompress.map { it.id })

        val empty = ToolCatalog.searchTools("zzznonexistenttoolxyz")
        assertTrue(empty.isEmpty())
    }

    @Test
    fun `preferences repository persists settings favorites history and clears cache`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuickoraPreferencesRepository(context)

        repo.setOnboardingCompleted(true)
        repo.setThemeMode(ThemeMode.DARK)
        repo.setLanguage(AppLanguage.HINDI)
        repo.setNotificationsEnabled(false)
        repo.toggleFavorite("gst_calculator")
        repo.toggleFavorite("pdf_merger")

        val entry = HistoryEntry(
            id = "h1",
            toolId = "gst_calculator",
            toolTitle = "GST Calculator",
            categoryId = ToolCategoryId.CALCULATORS,
            status = "Previewed (Phase 2)",
            timestampMillis = 123456789L,
            isFileActivity = false,
        )
        repo.recordHistoryEntry(entry)

        val saved = repo.preferencesFlow.first()
        assertTrue(saved.onboardingCompleted)
        assertEquals(ThemeMode.DARK, saved.themeMode)
        assertEquals(AppLanguage.HINDI, saved.selectedLanguage)
        assertFalse(saved.notificationsEnabled)
        assertTrue("gst_calculator" in saved.favoriteToolIds)
        assertTrue("pdf_merger" in saved.favoriteToolIds)
        assertEquals(1, saved.historyEntries.size)

        repo.toggleFavorite("pdf_merger")
        repo.deleteHistoryEntry("h1")
        val updated = repo.preferencesFlow.first()
        assertFalse("pdf_merger" in updated.favoriteToolIds)
        assertTrue(updated.historyEntries.isEmpty())

        val tempFile = File(context.cacheDir, "quickora_temp_test.tmp")
        tempFile.writeText("hello cache")
        val cleared = repo.clearAppCache()
        assertTrue(cleared > 0L)
        assertFalse(tempFile.exists())
    }
}
