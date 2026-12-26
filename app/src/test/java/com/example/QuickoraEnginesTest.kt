package com.example

import com.example.data.catalog.ToolCatalog
import com.example.domain.model.ToolCategoryId
import com.example.engine.CalculatorMath
import com.example.engine.NativeFileEngine
import com.example.engine.NativePdfEngine
import com.example.engine.NativeUtilityEngine
import com.example.engine.UnitCategory
import com.example.ui.navigation.ToolAvailability
import com.example.ui.navigation.ToolDestination
import com.example.ui.navigation.ToolRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.util.zip.Deflater

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickoraEnginesTest {

    @Test
    fun `tool router maps valid catalog ids and honest statuses`() {
        val allCatalogIds = ToolCatalog.allTools.map { it.id }.toSet()
        ToolRouter.allReadyIds.forEach { readyId ->
            assertTrue("Ready tool ID '$readyId' missing from ToolCatalog", readyId in allCatalogIds)
        }

        // All 15 calculators route to Calculator suite
        val calcTools = ToolCatalog.getToolsForCategory(ToolCategoryId.CALCULATORS)
        assertEquals(15, calcTools.size)
        calcTools.forEach { tool ->
            assertTrue(
                "${tool.id} should route to Calculator",
                ToolRouter.destinationFor(tool.id) is ToolDestination.Calculator,
            )
            assertEquals(ToolAvailability.READY, ToolRouter.availabilityOf(tool.id))
        }

        // Core requested PDF tools route to Pdf suite
        assertTrue(ToolRouter.destinationFor("pdf_merger") is ToolDestination.Pdf)
        assertTrue(ToolRouter.destinationFor("pdf_splitter") is ToolDestination.Pdf)
        assertTrue(ToolRouter.destinationFor("pdf_text_extractor") is ToolDestination.Pdf)

        // AI tools remain honestly marked as requiring AI setup
        assertEquals(ToolAvailability.AI_SETUP_REQUIRED, ToolRouter.availabilityOf("ai_text_summarizer"))
        assertTrue(ToolRouter.destinationFor("ai_text_summarizer") is ToolDestination.Detail)

        // Expected total ready native tools across suites
        assertTrue(ToolRouter.totalReadyCount() >= 70)
    }

    @Test
    fun `calculator math evaluates expressions gst emi and dates`() {
        assertEquals(14.0, CalculatorMath.evaluateBasicOrScientific("2+3*4"), 0.0001)
        assertEquals(0.5, CalculatorMath.evaluateBasicOrScientific("sin(30)", useDegrees = true), 0.0001)

        val gstExcl = CalculatorMath.calculateGst(BigDecimal("1000"), BigDecimal("18"), inclusive = false)
        assertEquals(BigDecimal("180.00"), gstExcl.gstAmount)
        assertEquals(BigDecimal("90.00"), gstExcl.cgstAmount)
        assertEquals(BigDecimal("90.00"), gstExcl.sgstAmount)
        assertEquals(BigDecimal("1180.00"), gstExcl.totalAmount)

        val gstIncl = CalculatorMath.calculateGst(BigDecimal("1180"), BigDecimal("18"), inclusive = true)
        assertEquals(BigDecimal("1000.00"), gstIncl.taxableValue)
        assertEquals(BigDecimal("180.00"), gstIncl.gstAmount)

        val emi = CalculatorMath.calculateEmi(BigDecimal("100000"), BigDecimal("12"), 12)
        assertEquals(12, emi.schedule.size)
        assertTrue(emi.monthlyEmi > BigDecimal("8800"))
        assertTrue(emi.totalInterest > BigDecimal.ZERO)

        val days = CalculatorMath.calculateDateDiffDays(2025, 1, 1, 2025, 1, 11)
        assertEquals(10L, days)
    }

    @Test
    fun `native pdf engine parses page ranges and extracts uncompressed and flate text`() {
        val pages = NativePdfEngine.parsePageRangeInput("1-3, 5, 99", maxPages = 6)
        assertEquals(listOf(0, 1, 2, 4), pages)

        val plainPdf = "%PDF-1.4\n1 0 obj\n<< /Length 40 >>\nstream\nBT /F1 12 Tf (Hello Quickora) Tj ET\nendstream\nendobj\n".toByteArray(Charsets.ISO_8859_1)
        val extractedPlain = NativePdfEngine.extractTextFromPdfBytes(plainPdf)
        assertTrue("Expected 'Hello Quickora', got: $extractedPlain", extractedPlain.contains("Hello Quickora"))

        val content = "BT /F1 12 Tf [(Flate ) -20 (Stream)] TJ ET".toByteArray(Charsets.ISO_8859_1)
        val deflater = Deflater()
        deflater.setInput(content)
        deflater.finish()
        val buf = ByteArray(256)
        val compressedLen = deflater.deflate(buf)
        val compressed = buf.copyOf(compressedLen)
        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n1 0 obj\n<< /Filter /FlateDecode /Length ${compressed.size} >>\nstream\n".toByteArray(Charsets.ISO_8859_1))
        out.write(compressed)
        out.write("\nendstream\nendobj\n".toByteArray(Charsets.ISO_8859_1))
        val extractedFlate = NativePdfEngine.extractTextFromPdfBytes(out.toByteArray())
        assertTrue("Expected Flate Stream text, got: $extractedFlate", extractedFlate.contains("Flate"))
        assertTrue("Expected Stream text, got: $extractedFlate", extractedFlate.contains("Stream"))
    }

    @Test
    fun `native file engine handles json xml base64 csv and line endings`() {
        val json = NativeFileEngine.formatJson("""{"app":"Quickora","ready":true}""").getOrThrow()
        assertTrue(json.contains("\n"))
        assertTrue(json.contains("Quickora"))

        val encoded = NativeFileEngine.encodeBase64("Quickora!")
        assertEquals("Quickora!", NativeFileEngine.decodeBase64(encoded).getOrThrow())

        val rows = NativeFileEngine.parseCsv("name,role\n\"Quickora, App\",Utilities")
        assertEquals(2, rows.size)
        assertEquals("Quickora, App", rows[1][0])

        assertEquals("a\r\nb", NativeFileEngine.convertLineEndings("a\nb", toCrlf = true))
        assertEquals("a\nb", NativeFileEngine.convertLineEndings("a\r\nb", toCrlf = false))
    }

    @Test
    fun `native utility engine generates passwords converts units and counts text`() {
        val (password, entropy) = NativeUtilityEngine.generatePassword(16, true, true, true, true)
        assertEquals(16, password.length)
        assertTrue(entropy > 80.0)

        val uniqueNums = NativeUtilityEngine.generateRandomNumbers(1, 10, 5, unique = true)
        assertEquals(5, uniqueNums.toSet().size)

        val fahrenheit = NativeUtilityEngine.convertUnit(100.0, UnitCategory.TEMPERATURE, "°C", "°F")
        assertEquals(212.0, fahrenheit, 0.001)

        val stats = NativeUtilityEngine.analyzeText("Quickora makes PDFs easy. Really easy!")
        assertEquals(6, stats.words)
        assertEquals(2, stats.sentences)
    }
}
