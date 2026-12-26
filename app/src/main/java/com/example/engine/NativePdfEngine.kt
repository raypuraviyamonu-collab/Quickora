package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.InflaterInputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PdfMetadataInfo(
    val displayName: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val firstPageWidthPt: Int,
    val firstPageHeightPt: Int,
    val pdfVersion: String,
    val title: String?,
    val author: String?,
    val creator: String?,
    val producer: String?,
    val isEncrypted: Boolean,
)

data class PdfExportResult(
    val file: File,
    val pageCount: Int,
    val outputSizeBytes: Long,
    val message: String,
)

data class PdfPageThumbnail(
    val pageIndex: Int,
    val bitmap: Bitmap,
    val widthPt: Int,
    val heightPt: Int,
)

object NativePdfEngine {

    private fun openPdfDescriptor(context: Context, uri: Uri): ParcelFileDescriptor? {
        return context.contentResolver.openFileDescriptor(uri, "r")
    }

    suspend fun getPageCount(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            openPdfDescriptor(context, uri)?.use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            } ?: 0
        } catch (e: SecurityException) {
            throw IllegalStateException("Password-protected PDFs are not supported by Android's native PDF engine.", e)
        }
    }

    suspend fun renderPageBitmap(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        maxDimensionPx: Int = 1080,
        rotationDegrees: Float = 0f,
    ): Bitmap? = withContext(Dispatchers.IO) {
        openPdfDescriptor(context, uri)?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                renderer.openPage(pageIndex).use { page ->
                    val scale = maxDimensionPx.toFloat() / max(page.width, page.height).toFloat()
                    val targetW = max(1, (page.width * scale).roundToInt())
                    val targetH = max(1, (page.height * scale).roundToInt())
                    val bitmap = createBitmap(targetW, targetH)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    if (rotationDegrees % 360f != 0f) {
                        val matrix = Matrix().apply { postRotate(rotationDegrees) }
                        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                        if (rotated != bitmap) bitmap.recycle()
                        rotated
                    } else {
                        bitmap
                    }
                }
            }
        }
    }

    suspend fun renderThumbnails(
        context: Context,
        uri: Uri,
        maxPages: Int = 30,
        maxThumbPx: Int = 260,
    ): List<PdfPageThumbnail> = withContext(Dispatchers.IO) {
        val result = mutableListOf<PdfPageThumbnail>()
        openPdfDescriptor(context, uri)?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = min(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val scale = maxThumbPx.toFloat() / max(page.width, page.height).toFloat()
                        val w = max(1, (page.width * scale).roundToInt())
                        val h = max(1, (page.height * scale).roundToInt())
                        val bmp = createBitmap(w, h)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(PdfPageThumbnail(i, bmp, page.width, page.height))
                    }
                }
            }
        }
        result
    }

    suspend fun mergePdfs(
        context: Context,
        uris: List<Uri>,
        outputFileName: String = "quickora_merged_${System.currentTimeMillis()}.pdf",
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): PdfExportResult = withContext(Dispatchers.IO) {
        require(uris.size >= 2) { "Select at least 2 PDF files to merge." }
        val outputFile = ExportHelper.newExportFile(context, outputFileName)
        val outDoc = PdfDocument()
        var totalPages = 0

        try {
            // Pre-count pages for accurate progress
            val counts = uris.map { getPageCount(context, it) }
            val grandTotal = counts.sum().coerceAtLeast(1)

            uris.forEach { uri ->
                openPdfDescriptor(context, uri)?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val maxSide = 1400f
                                val renderScale = min(2f, maxSide / max(page.width, page.height).toFloat()).coerceAtLeast(1f)
                                val bmpW = max(1, (page.width * renderScale).roundToInt())
                                val bmpH = max(1, (page.height * renderScale).roundToInt())
                                val bmp = createBitmap(bmpW, bmpH)
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                totalPages++
                                val pageInfo = PdfDocument.PageInfo.Builder(page.width, page.height, totalPages).create()
                                val outPage = outDoc.startPage(pageInfo)
                                outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, page.width, page.height), null)
                                outDoc.finishPage(outPage)
                                bmp.recycle()
                                onProgress(totalPages, grandTotal)
                            }
                        }
                    }
                }
            }

            require(totalPages > 0) { "Selected PDFs contained no readable pages." }
            FileOutputStream(outputFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
        }

        PdfExportResult(
            file = outputFile,
            pageCount = totalPages,
            outputSizeBytes = outputFile.length(),
            message = "Merged ${uris.size} PDFs ($totalPages pages) into ${outputFile.name}",
        )
    }

    suspend fun exportSelectedPages(
        context: Context,
        uri: Uri,
        pageOrder: List<Int>,
        rotations: Map<Int, Float> = emptyMap(),
        watermarkText: String? = null,
        watermarkOpacity: Float = 0.22f,
        compressionScale: Float = 1.0f,
        jpegQuality: Int? = null,
        outputFileName: String = "quickora_pdf_${System.currentTimeMillis()}.pdf",
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): PdfExportResult = withContext(Dispatchers.IO) {
        require(pageOrder.isNotEmpty()) { "Select at least one page to export." }
        val outputFile = ExportHelper.newExportFile(context, outputFileName)
        val outDoc = PdfDocument()
        var writtenPages = 0

        try {
            openPdfDescriptor(context, uri)?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageOrder.forEachIndexed { idx, pageIndex ->
                        if (pageIndex !in 0 until renderer.pageCount) return@forEachIndexed
                        renderer.openPage(pageIndex).use { page ->
                            val rotation = rotations[pageIndex] ?: 0f
                            val isSideways = (rotation.roundToInt() % 180) != 0
                            val targetPageW = if (isSideways) page.height else page.width
                            val targetPageH = if (isSideways) page.width else page.height

                            val renderScale = (1.6f * compressionScale).coerceIn(0.6f, 2.0f)
                            val bmpW = max(1, (page.width * renderScale).roundToInt())
                            val bmpH = max(1, (page.height * renderScale).roundToInt())
                            val rawBmp = createBitmap(bmpW, bmpH)
                            rawBmp.eraseColor(Color.WHITE)
                            page.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val orientedBmp = if (rotation % 360f != 0f) {
                                val m = Matrix().apply { postRotate(rotation) }
                                val rot = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
                                if (rot != rawBmp) rawBmp.recycle()
                                rot
                            } else {
                                rawBmp
                            }

                            val finalBmp = if (jpegQuality != null) {
                                val baos = ByteArrayOutputStream()
                                orientedBmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(15, 95), baos)
                                val bytes = baos.toByteArray()
                                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                orientedBmp.recycle()
                                decoded ?: createBitmap(1, 1, Bitmap.Config.RGB_565)
                            } else {
                                orientedBmp
                            }

                            writtenPages++
                            val pageInfo = PdfDocument.PageInfo.Builder(targetPageW, targetPageH, writtenPages).create()
                            val outPage = outDoc.startPage(pageInfo)
                            val canvas = outPage.canvas
                            canvas.drawBitmap(finalBmp, null, Rect(0, 0, targetPageW, targetPageH), null)
                            finalBmp.recycle()

                            if (!watermarkText.isNullOrBlank()) {
                                drawDiagonalWatermark(canvas, targetPageW.toFloat(), targetPageH.toFloat(), watermarkText, watermarkOpacity)
                            }

                            outDoc.finishPage(outPage)
                            onProgress(idx + 1, pageOrder.size)
                        }
                    }
                }
            }
            require(writtenPages > 0) { "No valid pages were exported." }
            FileOutputStream(outputFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
        }

        PdfExportResult(
            file = outputFile,
            pageCount = writtenPages,
            outputSizeBytes = outputFile.length(),
            message = "Exported $writtenPages page${if (writtenPages == 1) "" else "s"}",
        )
    }

    private fun drawDiagonalWatermark(
        canvas: Canvas,
        width: Float,
        height: Float,
        text: String,
        opacity: Float,
    ) {
        val alpha = (opacity.coerceIn(0.05f, 0.85f) * 255).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 37, 99, 235)
            textSize = min(width, height) * 0.085f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.withRotation(-35f, width / 2f, height / 2f) {
            drawText(text, width / 2f, height / 2f, paint)
        }
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        pageSizePreset: String = "A4",
        marginPt: Int = 24,
        outputFileName: String = "quickora_images_${System.currentTimeMillis()}.pdf",
    ): PdfExportResult = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "Select at least one image." }
        val outputFile = ExportHelper.newExportFile(context, outputFileName)
        val outDoc = PdfDocument()
        var pageNum = 0

        try {
            imageUris.forEach { uri ->
                val bmp = NativeImageEngine.decodeSampledBitmap(context, uri, maxDimensionPx = 1600)
                    ?: return@forEach
                val (pageW, pageH) = when (pageSizePreset) {
                    "Letter" -> 612 to 792
                    "Fit Image" -> bmp.width.coerceAtMost(1200) to bmp.height.coerceAtMost(1600)
                    else -> 595 to 842 // A4
                }
                pageNum++
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
                val page = outDoc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val availW = (pageW - marginPt * 2).coerceAtLeast(1)
                val availH = (pageH - marginPt * 2).coerceAtLeast(1)
                val ratio = min(availW.toFloat() / bmp.width, availH.toFloat() / bmp.height)
                val drawW = (bmp.width * ratio).roundToInt()
                val drawH = (bmp.height * ratio).roundToInt()
                val left = (pageW - drawW) / 2
                val top = (pageH - drawH) / 2

                canvas.drawBitmap(bmp, null, Rect(left, top, left + drawW, top + drawH), null)
                bmp.recycle()
                outDoc.finishPage(page)
            }
            require(pageNum > 0) { "Could not decode selected images." }
            FileOutputStream(outputFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
        }

        PdfExportResult(
            file = outputFile,
            pageCount = pageNum,
            outputSizeBytes = outputFile.length(),
            message = "Created PDF with $pageNum page${if (pageNum == 1) "" else "s"}",
        )
    }

    suspend fun textToPdf(
        context: Context,
        text: String,
        title: String = "Quickora Document",
        fontSizePt: Float = 12f,
        outputFileName: String = "quickora_text_${System.currentTimeMillis()}.pdf",
    ): PdfExportResult = withContext(Dispatchers.IO) {
        require(text.isNotBlank()) { "Enter or load some text first." }
        val outputFile = ExportHelper.newExportFile(context, outputFileName)
        val outDoc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val margin = 44
        val contentWidth = pageW - margin * 2
        val contentHeight = pageH - margin * 2

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = fontSizePt.coerceIn(9f, 22f)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(37, 99, 235)
            textSize = fontSizePt.coerceIn(9f, 22f) + 5f
            isFakeBoldText = true
        }

        val fullLayout = StaticLayout.Builder.obtain(text, 0, text.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()

        var lineIdx = 0
        var pageNum = 0
        try {
            while (lineIdx < fullLayout.lineCount) {
                pageNum++
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
                val page = outDoc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                var startY = margin.toFloat()
                if (pageNum == 1 && title.isNotBlank()) {
                    canvas.drawText(title, margin.toFloat(), startY + titlePaint.textSize, titlePaint)
                    startY += titlePaint.textSize + 18f
                }

                val availableH = (pageH - margin) - startY
                val firstLineTop = fullLayout.getLineTop(lineIdx)
                var endLine = lineIdx
                while (endLine < fullLayout.lineCount) {
                    val lineBottom = fullLayout.getLineBottom(endLine) - firstLineTop
                    if (lineBottom > availableH && endLine > lineIdx) break
                    endLine++
                }

                val startChar = fullLayout.getLineStart(lineIdx)
                val endChar = fullLayout.getLineEnd((endLine - 1).coerceAtLeast(lineIdx))
                val sliceText = text.substring(startChar, endChar)
                val sliceLayout = StaticLayout.Builder.obtain(sliceText, 0, sliceText.length, bodyPaint, contentWidth)
                    .setLineSpacing(4f, 1.15f)
                    .build()

                canvas.withTranslation(margin.toFloat(), startY) {
                    sliceLayout.draw(this)
                }

                outDoc.finishPage(page)
                lineIdx = endLine
            }
            FileOutputStream(outputFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
        }

        PdfExportResult(
            file = outputFile,
            pageCount = pageNum,
            outputSizeBytes = outputFile.length(),
            message = "Generated $pageNum-page PDF from text",
        )
    }

    suspend fun pdfToImages(
        context: Context,
        uri: Uri,
        selectedPages: List<Int>,
        format: String = "PNG",
    ): List<File> = withContext(Dispatchers.IO) {
        val outputs = mutableListOf<File>()
        openPdfDescriptor(context, uri)?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                selectedPages.forEach { pageIndex ->
                    if (pageIndex !in 0 until renderer.pageCount) return@forEach
                    renderer.openPage(pageIndex).use { page ->
                        val scale = 2.0f
                        val bmp = createBitmap(
                            max(1, (page.width * scale).roundToInt()),
                            max(1, (page.height * scale).roundToInt()),
                        )
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                        val isPng = format.equals("PNG", ignoreCase = true)
                        val ext = if (isPng) "png" else "jpg"
                        val file = ExportHelper.newExportFile(context, "quickora_page_${pageIndex + 1}_${System.currentTimeMillis()}.$ext")
                        FileOutputStream(file).use { out ->
                            val compressFormat = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                            bmp.compress(compressFormat, 92, out)
                        }
                        bmp.recycle()
                        outputs.add(file)
                    }
                }
            }
        }
        outputs
    }

    suspend fun readMetadata(context: Context, uri: Uri): PdfMetadataInfo = withContext(Dispatchers.IO) {
        val name = ExportHelper.getFileDisplayName(context, uri)
        val size = ExportHelper.getFileSizeBytes(context, uri)
        var pageCount = 0
        var widthPt = 0
        var heightPt = 0

        try {
            openPdfDescriptor(context, uri)?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            widthPt = page.width
                            heightPt = page.height
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Encrypted or malformed PDF
        }

        val rawBytes = readBytesCapped(context, uri, 2 * 1024 * 1024)
        val rawLatin = String(rawBytes, Charsets.ISO_8859_1)
        val versionMatch = Regex("%PDF-(\\d\\.\\d)").find(rawLatin)
        val isEncrypted = rawLatin.contains("/Encrypt")

        PdfMetadataInfo(
            displayName = name,
            fileSizeBytes = if (size >= 0L) size else rawBytes.size.toLong(),
            pageCount = pageCount,
            firstPageWidthPt = widthPt,
            firstPageHeightPt = heightPt,
            pdfVersion = versionMatch?.groupValues?.get(1) ?: "Unknown",
            title = extractInfoField(rawLatin, "Title"),
            author = extractInfoField(rawLatin, "Author"),
            creator = extractInfoField(rawLatin, "Creator"),
            producer = extractInfoField(rawLatin, "Producer"),
            isEncrypted = isEncrypted,
        )
    }

    private fun extractInfoField(rawLatin: String, field: String): String? {
        val literalRegex = Regex("/$field\\s*\\(([^)]{0,300})\\)")
        literalRegex.find(rawLatin)?.let { return decodePdfLiteral(it.groupValues[1]).takeIf { s -> s.isNotBlank() } }
        val hexRegex = Regex("/$field\\s*<([0-9A-Fa-f]{2,600})>")
        hexRegex.find(rawLatin)?.let { return decodePdfHex(it.groupValues[1]).takeIf { s -> s.isNotBlank() } }
        return null
    }

    /**
     * Native pure-Kotlin PDF text extractor supporting uncompressed & FlateDecode streams,
     * BT..ET blocks, Tj / TJ / ' / " text operators, literal and hex strings.
     */
    suspend fun extractTextFromPdf(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val rawBytes = readBytesCapped(context, uri, 12 * 1024 * 1024)
        extractTextFromPdfBytes(rawBytes)
    }

    internal fun extractTextFromPdfBytes(rawBytes: ByteArray): String {
        val content = String(rawBytes, Charsets.ISO_8859_1)
        val output = StringBuilder()

        var searchFrom = 0
        val streamMarker = "stream"
        val endStreamMarker = "endstream"

        while (true) {
            val streamIdx = content.indexOf(streamMarker, searchFrom)
            if (streamIdx < 0) break
            val headerStart = (streamIdx - 320).coerceAtLeast(0)
            val dictHeader = content.substring(headerStart, streamIdx)

            var dataStart = streamIdx + streamMarker.length
            if (dataStart < rawBytes.size && rawBytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < rawBytes.size && rawBytes[dataStart] == '\n'.code.toByte()) dataStart++

            val endIdx = content.indexOf(endStreamMarker, dataStart)
            if (endIdx < 0) break
            var dataEnd = endIdx
            while (dataEnd > dataStart && (rawBytes[dataEnd - 1] == '\n'.code.toByte() || rawBytes[dataEnd - 1] == '\r'.code.toByte())) {
                dataEnd--
            }

            if (dataEnd > dataStart) {
                val streamSlice = rawBytes.copyOfRange(dataStart, dataEnd)
                val decodedStream = if (dictHeader.contains("FlateDecode")) {
                    inflateStream(streamSlice)
                } else {
                    streamSlice
                }

                if (decodedStream != null) {
                    val streamText = String(decodedStream, Charsets.ISO_8859_1)
                    if (streamText.contains("BT") && streamText.contains("ET")) {
                        val extracted = parseTextOperators(streamText)
                        if (extracted.isNotBlank()) {
                            if (output.isNotEmpty()) output.append("\n\n")
                            output.append(extracted)
                        }
                    }
                }
            }
            searchFrom = endIdx + endStreamMarker.length
        }

        // Fallback: scan directly if a minimal PDF embeds BT..ET without standard stream framing
        if (output.isBlank() && content.contains("BT") && content.contains("ET")) {
            output.append(parseTextOperators(content))
        }

        return output.toString()
            .replace(Regex("[ \\t]+\\n"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun inflateStream(compressed: ByteArray): ByteArray? {
        return try {
            InflaterInputStream(compressed.inputStream()).use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseTextOperators(stream: String): String {
        val sb = StringBuilder()
        var idx = 0
        while (idx < stream.length) {
            val bt = stream.indexOf("BT", idx)
            if (bt < 0) break
            val et = stream.indexOf("ET", bt + 2)
            if (et < 0) break
            val block = stream.substring(bt + 2, et)
            var p = 0
            while (p < block.length) {
                when (block[p]) {
                    '(' -> {
                        val (lit, nextPos) = readBalancedLiteral(block, p)
                        val after = block.substring(nextPos).trimStart()
                        if (after.startsWith("Tj") || after.startsWith("'") || after.startsWith("\"")) {
                            sb.append(decodePdfLiteral(lit))
                            if (after.startsWith("'") || after.startsWith("\"")) sb.append('\n')
                        }
                        p = nextPos
                    }
                    '<' -> {
                        if (p + 1 < block.length && block[p + 1] != '<') {
                            val endHex = block.indexOf('>', p + 1)
                            if (endHex > p) {
                                val hex = block.substring(p + 1, endHex)
                                val after = block.substring(endHex + 1).trimStart()
                                if (after.startsWith("Tj") || after.startsWith("'")) {
                                    sb.append(decodePdfHex(hex))
                                    if (after.startsWith("'")) sb.append('\n')
                                }
                                p = endHex + 1
                            } else {
                                p++
                            }
                        } else {
                            p += 2
                        }
                    }
                    '[' -> {
                        val arrayEnd = findMatchingBracket(block, p)
                        if (arrayEnd > p) {
                            val after = block.substring(arrayEnd + 1).trimStart()
                            if (after.startsWith("TJ")) {
                                parseTjArray(block.substring(p + 1, arrayEnd), sb)
                            }
                            p = arrayEnd + 1
                        } else {
                            p++
                        }
                    }
                    'T' -> {
                        val next = block.getOrNull(p + 1)
                        if (next == 'd' || next == 'D' || next == '*') {
                            if (sb.isNotEmpty() && !sb.endsWith('\n')) sb.append('\n')
                            p += 2
                        } else {
                            p++
                        }
                    }
                    else -> p++
                }
            }
            if (sb.isNotEmpty() && !sb.endsWith('\n')) sb.append('\n')
            idx = et + 2
        }
        return sb.toString()
    }

    private fun parseTjArray(arr: String, out: StringBuilder) {
        var i = 0
        while (i < arr.length) {
            when (arr[i]) {
                '(' -> {
                    val (lit, next) = readBalancedLiteral(arr, i)
                    out.append(decodePdfLiteral(lit))
                    i = next
                }
                '<' -> {
                    val end = arr.indexOf('>', i + 1)
                    if (end > i) {
                        out.append(decodePdfHex(arr.substring(i + 1, end)))
                        i = end + 1
                    } else {
                        i++
                    }
                }
                '-' -> {
                    val numStart = i + 1
                    var numEnd = numStart
                    while (numEnd < arr.length && (arr[numEnd].isDigit() || arr[numEnd] == '.')) numEnd++
                    val shift = arr.substring(numStart, numEnd).toFloatOrNull() ?: 0f
                    if (shift >= 120f && out.isNotEmpty() && !out.endsWith(' ') && !out.endsWith('\n')) {
                        out.append(' ')
                    }
                    i = numEnd.coerceAtLeast(i + 1)
                }
                else -> i++
            }
        }
    }

    private fun readBalancedLiteral(s: String, openIdx: Int): Pair<String, Int> {
        val sb = StringBuilder()
        var depth = 0
        var i = openIdx
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                sb.append(ch).append(s[i + 1])
                i += 2
                continue
            }
            if (ch == '(') {
                depth++
                if (depth > 1) sb.append(ch)
            } else if (ch == ')') {
                depth--
                if (depth == 0) return sb.toString() to (i + 1)
                sb.append(ch)
            } else {
                sb.append(ch)
            }
            i++
        }
        return sb.toString() to s.length
    }

    private fun findMatchingBracket(s: String, openIdx: Int): Int {
        var inLiteral = false
        var i = openIdx + 1
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && inLiteral) {
                i += 2
                continue
            }
            if (ch == '(') inLiteral = true
            else if (ch == ')') inLiteral = false
            else if (ch == ']' && !inLiteral) return i
            i++
        }
        return -1
    }

    private fun decodePdfLiteral(raw: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'b' -> { sb.append('\b'); i += 2 }
                    'f' -> { sb.append('\u000C'); i += 2 }
                    '(', ')', '\\' -> { sb.append(next); i += 2 }
                    in '0'..'7' -> {
                        val octEnd = (i + 4).coerceAtMost(raw.length)
                        val octStr = raw.substring(i + 1, octEnd).takeWhile { it in '0'..'7' }
                        sb.append(octStr.toInt(8).toChar())
                        i += 1 + octStr.length
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun decodePdfHex(hexRaw: String): String {
        val cleaned = hexRaw.filter { it.isLetterOrDigit() }
        val padded = if (cleaned.length % 2 == 1) "${cleaned}0" else cleaned
        val bytes = ByteArray(padded.length / 2) { idx ->
            padded.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
        return if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        } else {
            String(bytes, Charsets.ISO_8859_1)
        }
    }

    private fun readBytesCapped(context: Context, uri: Uri, maxBytes: Int): ByteArray {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0
            while (total < maxBytes) {
                val read = input.read(chunk, 0, min(chunk.size, maxBytes - total))
                if (read <= 0) break
                buffer.write(chunk, 0, read)
                total += read
            }
            buffer.toByteArray()
        } ?: ByteArray(0)
    }

    fun parsePageRangeInput(input: String, maxPages: Int): List<Int> {
        if (input.isBlank() || maxPages <= 0) return emptyList()
        val result = mutableListOf<Int>()
        input.split(',', ';', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { part ->
                if (part.contains('-')) {
                    val bounds = part.split('-').mapNotNull { it.trim().toIntOrNull() }
                    if (bounds.size == 2) {
                        val start = bounds[0].coerceIn(1, maxPages)
                        val end = bounds[1].coerceIn(1, maxPages)
                        val range = if (start <= end) start..end else start downTo end
                        range.forEach { result.add(it - 1) }
                    }
                } else {
                    part.toIntOrNull()?.let { p ->
                        if (p in 1..maxPages) result.add(p - 1)
                    }
                }
            }
        return result
    }
}
