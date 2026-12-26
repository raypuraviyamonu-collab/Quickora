package com.example.ui.screens.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ExportHelper
import com.example.engine.NativePdfEngine
import com.example.engine.PdfExportResult
import com.example.engine.PdfPageThumbnail
import com.example.ui.components.QuickoraTopBar
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch

enum class PdfToolMode(val label: String, val icon: ImageVector) {
    MERGE("Merge", Icons.Rounded.MergeType),
    SPLIT("Split", Icons.Rounded.CallSplit),
    EXTRACT_TEXT("Extract Text", Icons.Rounded.TextFields),
    COMPRESS("Compress", Icons.Rounded.Compress),
    IMAGE_TO_PDF("Img → PDF", Icons.Rounded.Image),
    PDF_TO_IMAGE("PDF → Img", Icons.Rounded.PictureAsPdf),
    ORGANIZE("Rotate/Edit", Icons.Rounded.Description),
    WATERMARK("Watermark", Icons.Rounded.Description),
    METADATA("Metadata", Icons.Rounded.Info),
    READER("Reader", Icons.Rounded.PictureAsPdf),
}

fun pdfToolModeForId(toolId: String): PdfToolMode = when (toolId) {
    "pdf_merger", "batch_pdf_processing" -> PdfToolMode.MERGE
    "pdf_splitter" -> PdfToolMode.SPLIT
    "pdf_text_extractor" -> PdfToolMode.EXTRACT_TEXT
    "pdf_compressor" -> PdfToolMode.COMPRESS
    "image_to_pdf" -> PdfToolMode.IMAGE_TO_PDF
    "pdf_to_image" -> PdfToolMode.PDF_TO_IMAGE
    "pdf_page_reorder", "pdf_page_rotator", "pdf_page_deletion" -> PdfToolMode.ORGANIZE
    "pdf_watermark" -> PdfToolMode.WATERMARK
    "pdf_metadata_viewer" -> PdfToolMode.METADATA
    "pdf_reader" -> PdfToolMode.READER
    else -> PdfToolMode.MERGE
}

@Composable
fun PdfUtilitiesScreen(
    initialMode: PdfToolMode = PdfToolMode.MERGE,
    onBack: () -> Unit,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }

    Scaffold(
        topBar = {
            QuickoraTopBar(
                title = "PDF Utilities",
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("pdf_utilities_screen"),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(PdfToolMode.entries, key = { it.name }) { mode ->
                    FilterChip(
                        selected = activeMode == mode,
                        onClick = { activeMode = mode },
                        label = { Text(mode.label) },
                        leadingIcon = {
                            Icon(mode.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.testTag("pdf_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            when (activeMode) {
                PdfToolMode.MERGE -> PdfMergePanel(onRecordActivity, onShowMessage)
                PdfToolMode.SPLIT -> PdfSplitPanel(onRecordActivity, onShowMessage)
                PdfToolMode.EXTRACT_TEXT -> PdfExtractTextPanel(onRecordActivity, onShowMessage)
                PdfToolMode.COMPRESS -> PdfCompressPanel(onRecordActivity, onShowMessage)
                PdfToolMode.IMAGE_TO_PDF -> ImageToPdfPanel(onRecordActivity, onShowMessage)
                PdfToolMode.PDF_TO_IMAGE -> PdfToImagePanel(onRecordActivity, onShowMessage)
                PdfToolMode.ORGANIZE -> PdfOrganizePanel(onRecordActivity, onShowMessage)
                PdfToolMode.WATERMARK -> PdfWatermarkPanel(onRecordActivity, onShowMessage)
                PdfToolMode.METADATA -> PdfMetadataPanel(onRecordActivity, onShowMessage)
                PdfToolMode.READER -> PdfReaderPanel(onRecordActivity, onShowMessage)
            }
        }
    }
}

private data class PickedPdfItem(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val pageCount: Int,
)

@Composable
private fun PdfMergePanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickedFiles = remember { mutableStateListOf<PickedPdfItem>() }
    var isProcessing by remember { mutableStateOf(false) }
    var progressText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<PdfExportResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val multiPdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            var skipped = 0
            uris.forEach { uri ->
                val name = ExportHelper.getFileDisplayName(context, uri)
                val size = ExportHelper.getFileSizeBytes(context, uri)
                val count = runCatching { NativePdfEngine.getPageCount(context, uri) }.getOrDefault(0)
                if (count > 0) {
                    pickedFiles.add(PickedPdfItem(uri, name, size, count))
                } else {
                    skipped++
                }
            }
            result = null
            errorMsg = if (skipped > 0) {
                "Skipped $skipped unreadable or password-protected PDF(s)."
            } else {
                null
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            val ok = ExportHelper.copyFileToUri(context, file, destUri)
            onShowMessage(if (ok) "Saved merged PDF successfully" else "Could not write to selected location")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "Merge Multiple PDFs",
                subtitle = "Combine 2 or more PDF files in your exact order using native Android PdfRenderer & PdfDocument. Originals remain untouched.",
            )
        }
        item {
            Button(
                onClick = { multiPdfPicker.launch(arrayOf("application/pdf")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pdf_merge_pick_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (pickedFiles.isEmpty()) "Select PDFs to Merge" else "Add More PDFs")
            }
        }

        itemsIndexed(pickedFiles) { index, item ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = "#${index + 1}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${item.pageCount} page${if (item.pageCount == 1) "" else "s"} • ${ExportHelper.formatBytes(item.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (index > 0) {
                        IconButton(onClick = {
                            val moved = pickedFiles.removeAt(index)
                            pickedFiles.add(index - 1, moved)
                        }) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (index < pickedFiles.lastIndex) {
                        IconButton(onClick = {
                            val moved = pickedFiles.removeAt(index)
                            pickedFiles.add(index + 1, moved)
                        }) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { pickedFiles.removeAt(index) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove file", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (pickedFiles.size >= 2) {
            item {
                Button(
                    onClick = {
                        isProcessing = true
                        errorMsg = null
                        result = null
                        scope.launch {
                            runCatching {
                                NativePdfEngine.mergePdfs(
                                    context = context,
                                    uris = pickedFiles.map { it.uri },
                                    onProgress = { done, total -> progressText = "Rendering page $done of $total…" },
                                )
                            }.onSuccess {
                                result = it
                                onRecordActivity("pdf_merger", "Merged ${it.pageCount} pages")
                                onShowMessage(it.message)
                            }.onFailure {
                                errorMsg = it.localizedMessage ?: "Failed to merge PDFs"
                            }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pdf_merge_execute_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.MergeType, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Merge ${pickedFiles.size} PDFs (${pickedFiles.sumOf { it.pageCount }} pages)")
                }
            }
        }

        if (isProcessing) {
            item {
                ProgressBanner(progressText.ifBlank { "Merging PDFs locally…" })
            }
        }
        errorMsg?.let { msg -> item { ErrorBanner(msg) } }
        result?.let { res ->
            item {
                PdfExportSuccessCard(
                    result = res,
                    onSave = { saveLauncher.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, "application/pdf", "Share merged PDF") },
                )
            }
        }
        if (pickedFiles.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = {
                        pickedFiles.clear()
                        result = null
                        errorMsg = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Selection")
                }
            }
        }
    }
}

@Composable
private fun PdfSplitPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var pageCount by remember { mutableIntStateOf(0) }
    var thumbnails by remember { mutableStateOf<List<PdfPageThumbnail>>(emptyList()) }
    val selectedPages = remember { mutableStateListOf<Int>() }
    var rangeInput by remember { mutableStateOf("") }
    var isLoadingThumbs by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PdfExportResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        sourceUri = uri
        fileName = ExportHelper.getFileDisplayName(context, uri)
        result = null
        errorMsg = null
        selectedPages.clear()
        isLoadingThumbs = true
        scope.launch {
            runCatching {
                val count = NativePdfEngine.getPageCount(context, uri)
                pageCount = count
                NativePdfEngine.renderThumbnails(context, uri, maxPages = 24)
            }.onSuccess { thumbs ->
                thumbnails = thumbs
                rangeInput = if (pageCount > 0) "1-${pageCount.coerceAtMost(2)}" else ""
                selectedPages.addAll(NativePdfEngine.parsePageRangeInput(rangeInput, pageCount))
            }.onFailure {
                errorMsg = it.localizedMessage ?: "Could not open PDF. It may be password-protected or corrupted."
            }
            isLoadingThumbs = false
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) {
            val ok = ExportHelper.copyFileToUri(context, file, dest)
            onShowMessage(if (ok) "Saved split PDF" else "Could not save file")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "Split & Extract Pages",
                subtitle = "Pick a PDF, choose pages via thumbnails or range (e.g. 1-3, 5), and export a fresh PDF copy.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pdf_split_pick_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (sourceUri == null) "Choose PDF to Split" else "Change PDF ($fileName)")
            }
        }
        if (isLoadingThumbs) {
            item { ProgressBanner("Loading page thumbnails…") }
        }
        if (pageCount > 0) {
            item {
                OutlinedTextField(
                    value = rangeInput,
                    onValueChange = { input ->
                        rangeInput = input
                        val parsed = NativePdfEngine.parsePageRangeInput(input, pageCount)
                        selectedPages.clear()
                        selectedPages.addAll(parsed.distinct())
                    },
                    label = { Text("Page range (1–$pageCount, e.g. 1-3, 5)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }
            item {
                Text(
                    text = "Tap thumbnails to toggle (${selectedPages.size} selected)",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(thumbnails, key = { it.pageIndex }) { thumb ->
                        val isSelected = thumb.pageIndex in selectedPages
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(92.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    if (isSelected) selectedPages.remove(thumb.pageIndex)
                                    else selectedPages.add(thumb.pageIndex)
                                    selectedPages.sort()
                                    rangeInput = selectedPages.joinToString(", ") { (it + 1).toString() }
                                }
                                .padding(6.dp),
                        ) {
                            Image(
                                bitmap = thumb.bitmap.asImageBitmap(),
                                contentDescription = "Page ${thumb.pageIndex + 1}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.75f)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Fit,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Page ${thumb.pageIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val uri = sourceUri ?: return@Button
                        if (selectedPages.isEmpty()) {
                            errorMsg = "Select at least one page to split."
                            return@Button
                        }
                        isProcessing = true
                        errorMsg = null
                        result = null
                        scope.launch {
                            runCatching {
                                NativePdfEngine.exportSelectedPages(
                                    context = context,
                                    uri = uri,
                                    pageOrder = selectedPages.toList(),
                                    outputFileName = "quickora_split_${System.currentTimeMillis()}.pdf",
                                )
                            }.onSuccess {
                                result = it
                                onRecordActivity("pdf_splitter", "Split ${it.pageCount} pages")
                                onShowMessage(it.message)
                            }.onFailure {
                                errorMsg = it.localizedMessage ?: "Failed to split PDF"
                            }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing && selectedPages.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pdf_split_execute_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.CallSplit, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export ${selectedPages.size} Selected Page${if (selectedPages.size == 1) "" else "s"}")
                }
            }
        }
        if (isProcessing) item { ProgressBanner("Exporting selected pages…") }
        errorMsg?.let { item { ErrorBanner(it) } }
        result?.let { res ->
            item {
                PdfExportSuccessCard(
                    result = res,
                    onSave = { saveLauncher.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, "application/pdf", "Share split PDF") },
                )
            }
        }
    }
}

@Composable
private fun PdfExtractTextPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fileName by remember { mutableStateOf("") }
    var extractedText by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        fileName = ExportHelper.getFileDisplayName(context, uri)
        isProcessing = true
        statusMessage = null
        extractedText = ""
        scope.launch {
            runCatching { NativePdfEngine.extractTextFromPdf(context, uri) }
                .onSuccess { text ->
                    if (text.isBlank()) {
                        statusMessage = "No selectable text stream found. This PDF may be scanned/image-only or use an encrypted/custom font encoding."
                    } else {
                        extractedText = text
                        onRecordActivity("pdf_text_extractor", "Extracted ${text.length} chars")
                    }
                }
                .onFailure {
                    statusMessage = it.localizedMessage ?: "Failed to read PDF bytes."
                }
            isProcessing = false
        }
    }

    val saveTxtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { dest ->
        if (dest != null && extractedText.isNotBlank()) {
            val ok = ExportHelper.writeTextToUri(context, extractedText, dest)
            onShowMessage(if (ok) "Saved extracted text (.txt)" else "Failed to save TXT")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "PDF Text Extractor",
                subtitle = "Extracts selectable text directly on device from uncompressed and FlateDecode PDF streams.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pdf_extract_pick_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.TextFields, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (fileName.isBlank()) "Choose PDF to Extract Text" else "Change PDF ($fileName)")
            }
        }
        if (isProcessing) item { ProgressBanner("Parsing PDF text streams locally…") }
        statusMessage?.let { msg -> item { ErrorBanner(msg) } }
        if (extractedText.isNotBlank()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            copyToClipboard(context, "PDF Text", extractedText)
                            onShowMessage("Copied ${extractedText.length} characters")
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { ExportHelper.shareText(context, extractedText, "Share extracted text") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                    OutlinedButton(
                        onClick = { saveTxtLauncher.launch("${fileName.removeSuffix(".pdf")}.txt") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    SelectionContainer {
                        Text(
                            text = extractedText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfReaderPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var nightMode by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var isLoading by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        uri = picked
        fileName = ExportHelper.getFileDisplayName(context, picked)
        currentPage = 0
        scope.launch {
            runCatching { NativePdfEngine.getPageCount(context, picked) }
                .onSuccess { count ->
                    pageCount = count
                    onRecordActivity("pdf_reader", "Opened ($count pages)")
                }
                .onFailure { onShowMessage("Could not open PDF: ${it.localizedMessage}") }
        }
    }

    LaunchedEffect(uri, currentPage) {
        val target = uri ?: return@LaunchedEffect
        isLoading = true
        pageBitmap = runCatching {
            NativePdfEngine.renderPageBitmap(context, target, currentPage, maxDimensionPx = 1280)
        }.getOrNull()
        isLoading = false
    }

    val invertMatrix = remember {
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (fileName.isBlank()) "Open PDF to Read" else fileName)
            }
        }
        if (pageCount > 0) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Page ${currentPage + 1} of $pageCount", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Night Tint", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(checked = nightMode, onCheckedChange = { nightMode = it })
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (currentPage > 0) currentPage-- },
                        enabled = currentPage > 0,
                        modifier = Modifier.weight(1f),
                    ) { Text("Prev") }
                    OutlinedButton(
                        onClick = { if (currentPage < pageCount - 1) currentPage++ },
                        enabled = currentPage < pageCount - 1,
                        modifier = Modifier.weight(1f),
                    ) { Text("Next") }
                }
            }
            if (isLoading) item { ProgressBanner("Rendering page…") }
            pageBitmap?.let { bmp ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page ${currentPage + 1}",
                            colorFilter = if (nightMode) ColorFilter.colorMatrix(invertMatrix) else null,
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding((12 * (2f - zoom).coerceAtLeast(0f)).dp),
                        )
                    }
                }
            }
            item {
                Column {
                    Text("Frame Padding / Zoom: ${(zoom * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..2f)
                }
            }
        }
    }
}

@Composable
internal fun PdfToolHeaderCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ProgressBanner(label: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
internal fun ErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
        )
    }
}

@Composable
internal fun PdfExportSuccessCard(
    result: PdfExportResult,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(result.message, style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = "Output: ${result.pageCount} page(s) • ${ExportHelper.formatBytes(result.outputSizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Copy")
                }
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

internal fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
