package com.example.ui.navigation

import com.example.data.catalog.ToolCatalog
import com.example.domain.model.ExecutionMode
import com.example.domain.model.ToolCategoryId
import com.example.engine.ImageOutputFormat

enum class ToolAvailability {
    READY,
    AI_SETUP_REQUIRED,
    EXTERNAL_REQUIRED,
}

sealed interface ToolDestination {
    data class Pdf(val toolId: String) : ToolDestination
    data class Image(val toolId: String) : ToolDestination
    data class Calculator(val toolId: String) : ToolDestination
    data class FileTool(val toolId: String) : ToolDestination
    data class DailyUtility(val toolId: String) : ToolDestination
    data class Detail(val toolId: String) : ToolDestination
}

object ToolRouter {

    val pdfReadyIds: Set<String> = setOf(
        "pdf_merger",
        "pdf_splitter",
        "pdf_text_extractor",
        "pdf_compressor",
        "image_to_pdf",
        "pdf_to_image",
        "pdf_page_reorder",
        "pdf_page_rotator",
        "pdf_page_deletion",
        "pdf_watermark",
        "pdf_metadata_viewer",
        "pdf_reader",
        "batch_pdf_processing",
        "pdf_converter_file",
    )

    val imageReadyIds: Set<String> = setOf(
        "image_compressor",
        "image_resizer",
        "jpg_to_png",
        "png_to_jpg",
        "webp_converter",
        "image_cropper",
        "image_rotator",
        "image_watermark",
        "batch_image_converter",
        "image_resolution_checker",
        "passport_photo_resizer",
        "background_generator_img",
        "image_format_converter_file",
    )

    val calculatorReadyIds: Set<String> = setOf(
        "basic_calculator",
        "scientific_calculator",
        "age_calculator",
        "date_difference",
        "percentage_calculator",
        "emi_calculator",
        "gst_calculator",
        "discount_calculator",
        "loan_calculator",
        "simple_interest",
        "compound_interest",
        "profit_loss_calculator",
        "salary_calculator",
        "tip_calculator",
        "split_bill_calculator",
    )

    val fileReadyIds: Set<String> = setOf(
        "file_format_inspector",
        "file_size_converter",
        "text_file_converter",
        "csv_viewer",
        "txt_to_pdf",
        "json_formatter",
        "xml_formatter",
        "base64_tool",
        "zip_creator",
        "zip_extractor",
        "file_sharing_helper",
    )

    val dailyUtilityReadyIds: Set<String> = setOf(
        "storage_usage_viewer",
        "cache_cleanup_assistant",
        "password_generator",
        "stopwatch",
        "countdown_timer",
        "world_clock",
        "unit_converter",
        "length_converter",
        "weight_converter",
        "temperature_converter",
        "area_converter",
        "volume_converter",
        "speed_converter",
        "timezone_converter",
        "notepad",
        "text_counter",
        "word_counter",
        "random_number_generator",
    )

    val allReadyIds: Set<String> =
        pdfReadyIds + imageReadyIds + calculatorReadyIds + fileReadyIds + dailyUtilityReadyIds

    fun destinationFor(toolId: String): ToolDestination = when (toolId) {
        in pdfReadyIds -> ToolDestination.Pdf(toolId)
        in imageReadyIds -> ToolDestination.Image(toolId)
        in calculatorReadyIds -> ToolDestination.Calculator(toolId)
        in fileReadyIds -> ToolDestination.FileTool(toolId)
        in dailyUtilityReadyIds -> ToolDestination.DailyUtility(toolId)
        else -> ToolDestination.Detail(toolId)
    }

    fun routeFor(toolId: String): String = when (val dest = destinationFor(toolId)) {
        is ToolDestination.Pdf -> QuickoraRoutes.pdfUtilitiesRoute(dest.toolId)
        is ToolDestination.Image -> QuickoraRoutes.imageToolsRoute(dest.toolId)
        is ToolDestination.Calculator -> QuickoraRoutes.calculatorsRoute(dest.toolId)
        is ToolDestination.FileTool -> QuickoraRoutes.fileToolsRoute(dest.toolId)
        is ToolDestination.DailyUtility -> QuickoraRoutes.dailyUtilitiesRoute(dest.toolId)
        is ToolDestination.Detail -> QuickoraRoutes.toolRoute(dest.toolId)
    }

    fun imageOutputFormatFor(toolId: String): ImageOutputFormat = when (toolId) {
        "jpg_to_png" -> ImageOutputFormat.PNG
        "webp_converter" -> ImageOutputFormat.WEBP
        else -> ImageOutputFormat.JPEG
    }

    fun availabilityOf(toolId: String): ToolAvailability {
        if (toolId in allReadyIds) return ToolAvailability.READY
        val tool = ToolCatalog.getTool(toolId) ?: return ToolAvailability.EXTERNAL_REQUIRED
        return if (tool.executionMode == ExecutionMode.AI_CLOUD) {
            ToolAvailability.AI_SETUP_REQUIRED
        } else {
            ToolAvailability.EXTERNAL_REQUIRED
        }
    }

    fun isReady(toolId: String): Boolean = availabilityOf(toolId) == ToolAvailability.READY

    fun readyCountForCategory(categoryId: ToolCategoryId): Int =
        ToolCatalog.getToolsForCategory(categoryId).count { isReady(it.id) }

    fun totalReadyCount(): Int = ToolCatalog.allTools.count { isReady(it.id) }

    fun shortBadgeFor(toolId: String): String = when (availabilityOf(toolId)) {
        ToolAvailability.READY -> "Ready"
        ToolAvailability.AI_SETUP_REQUIRED -> "AI Setup"
        ToolAvailability.EXTERNAL_REQUIRED -> when (toolId) {
            "document_scanner", "qr_scanner", "barcode_scanner" -> "Camera"
            "pdf_ocr", "image_to_text_ocr" -> "OCR Lib"
            "qr_generator" -> "QR Lib"
            "pdf_password_protect", "pdf_password_unlock" -> "Crypto PDF"
            "pdf_to_word", "word_to_pdf", "document_format_converter" -> "DOCX Engine"
            "currency_converter", "internet_speed_test" -> "Live API"
            "file_renamer", "file_organizer", "duplicate_file_finder",
            "downloads_organizer", "empty_folder_finder",
            -> "Folder SAF"
            else -> "Setup Req"
        }
    }

    fun requirementNoteFor(toolId: String): String = when (availabilityOf(toolId)) {
        ToolAvailability.READY -> "Runs natively offline on your device. Original files are never overwritten."
        ToolAvailability.AI_SETUP_REQUIRED ->
            "This AI tool requires Firebase AI Logic (Gemini) to be enabled in this project before it can generate real responses. Quickora never shows simulated or fake AI outputs."
        ToolAvailability.EXTERNAL_REQUIRED -> when (toolId) {
            "document_scanner", "qr_scanner", "barcode_scanner" ->
                "Requires CameraX hardware access and an on-device vision/barcode library (e.g., ML Kit) that is not yet configured in this build."
            "pdf_ocr", "image_to_text_ocr" ->
                "Requires an on-device OCR recognition engine (e.g., ML Kit Text Recognition). Native text-layer PDF extraction is already live inside PDF Utilities."
            "qr_generator" ->
                "Requires a dedicated QR matrix encoding library (e.g., ZXing Core) to generate standards-compliant scannable codes."
            "pdf_password_protect", "pdf_password_unlock" ->
                "Requires an AES-256 PDF encryption/decryption engine (e.g., PDFBox-Android). Android's native PdfRenderer/PdfDocument cannot read or write encrypted PDFs."
            "pdf_to_word", "word_to_pdf", "document_format_converter" ->
                "Requires a dedicated DOCX/RTF layout conversion engine. TXT to PDF and PDF text extraction are already available natively."
            "currency_converter" ->
                "Requires a live foreign-exchange API endpoint so rates are never stale or fabricated."
            "internet_speed_test" ->
                "Requires a dedicated speed-test server endpoint to measure real download/upload throughput and latency."
            "file_renamer", "file_organizer", "duplicate_file_finder",
            "downloads_organizer", "empty_folder_finder",
            -> "Requires interactive Storage Access Framework (SAF) directory-tree grants for safe, user-approved bulk folder operations."
            else -> "Requires an additional native engine or cloud integration before this action can run."
        }
    }
}
