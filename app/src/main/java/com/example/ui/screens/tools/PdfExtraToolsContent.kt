package com.example.ui.screens.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.engine.ExportHelper
import com.example.engine.NativePdfEngine
import com.example.engine.PdfExportResult
import com.example.engine.PdfMetadataInfo
import com.example.engine.PdfPageThumbnail
import kotlinx.coroutines.launch
import java.io.File

@Composable
internal fun PdfCompressPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var originalSize by remember { mutableLongStateOf(0L) }
    var preset by remember { mutableStateOf("Balanced") }
    var isProcessing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PdfExportResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = ExportHelper.getFileDisplayName(context, picked)
            originalSize = ExportHelper.getFileSizeBytes(context, picked)
            result = null
            error = null
        }
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved compressed PDF" else "Save failed")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "PDF Compressor",
                subtitle = "Re-encodes pages at your selected quality preset strictly on device.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (uri == null) "Select PDF to Compress" else name)
            }
        }
        if (uri != null) {
            item {
                Text("Original Size: ${ExportHelper.formatBytes(originalSize)}", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Light", "Balanced", "Strong").forEach { option ->
                        FilterChip(selected = preset == option, onClick = { preset = option }, label = { Text(option) })
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val target = uri ?: return@Button
                        isProcessing = true
                        error = null
                        result = null
                        val (scale, q) = when (preset) {
                            "Light" -> 0.95f to 80
                            "Strong" -> 0.65f to 42
                            else -> 0.8f to 62
                        }
                        scope.launch {
                            runCatching {
                                val pages = NativePdfEngine.getPageCount(context, target)
                                NativePdfEngine.exportSelectedPages(
                                    context = context,
                                    uri = target,
                                    pageOrder = (0 until pages).toList(),
                                    compressionScale = scale,
                                    jpegQuality = q,
                                    outputFileName = "quickora_compressed_${System.currentTimeMillis()}.pdf",
                                )
                            }.onSuccess {
                                result = it
                                onRecordActivity("pdf_compressor", "$preset (${ExportHelper.formatBytes(it.outputSizeBytes)})")
                                onShowMessage("Compressed PDF ready")
                            }.onFailure { error = it.localizedMessage ?: "Compression failed" }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Compress, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compress PDF ($preset)")
                }
            }
        }
        if (isProcessing) item { ProgressBanner("Compressing pages locally…") }
        error?.let { item { ErrorBanner(it) } }
        result?.let { res ->
            item {
                PdfExportSuccessCard(
                    result = res,
                    onSave = { saver.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, "application/pdf") },
                )
            }
        }
    }
}

@Composable
internal fun ImageToPdfPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val images = remember { mutableStateListOf<Uri>() }
    var pageSize by remember { mutableStateOf("A4") }
    var isProcessing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PdfExportResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) {
            images.addAll(uris)
            result = null
            error = null
        }
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved PDF" else "Save failed")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "Image to PDF Converter",
                subtitle = "Uses Android's zero-permission Photo Picker to compile selected photos into a clean PDF.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (images.isEmpty()) "Select Photos" else "Add More (${images.size} selected)")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A4", "Letter", "Fit Image").forEach { size ->
                    FilterChip(selected = pageSize == size, onClick = { pageSize = size }, label = { Text(size) })
                }
            }
        }
        if (images.isNotEmpty()) {
            item {
                Button(
                    onClick = {
                        isProcessing = true
                        error = null
                        result = null
                        scope.launch {
                            runCatching {
                                NativePdfEngine.imagesToPdf(context, images.toList(), pageSizePreset = pageSize)
                            }.onSuccess {
                                result = it
                                onRecordActivity("image_to_pdf", "Created ${it.pageCount}-page PDF")
                                onShowMessage(it.message)
                            }.onFailure { error = it.localizedMessage ?: "Failed to create PDF" }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create PDF (${images.size} images)")
                }
            }
            item {
                OutlinedButton(onClick = { images.clear(); result = null }, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear Photos")
                }
            }
        }
        if (isProcessing) item { ProgressBanner("Compiling images into PDF…") }
        error?.let { item { ErrorBanner(it) } }
        result?.let { res ->
            item {
                PdfExportSuccessCard(
                    result = res,
                    onSave = { saver.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, "application/pdf") },
                )
            }
        }
    }
}

@Composable
internal fun PdfToImagePanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var format by remember { mutableStateOf("PNG") }
    var rangeText by remember { mutableStateOf("1") }
    var isProcessing by remember { mutableStateOf(false) }
    var outputs by remember { mutableStateOf<List<File>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            outputs = emptyList()
            scope.launch {
                pageCount = runCatching { NativePdfEngine.getPageCount(context, picked) }.getOrDefault(0)
                if (pageCount > 0) rangeText = "1-${pageCount.coerceAtMost(3)}"
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "PDF to Image Converter",
                subtitle = "Render selected PDF pages into crisp PNG or JPG images locally.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text(if (pageCount == 0) "Select PDF" else "PDF loaded ($pageCount pages)") }
        }
        if (pageCount > 0) {
            item {
                OutlinedTextField(
                    value = rangeText,
                    onValueChange = { rangeText = it },
                    label = { Text("Pages to render (e.g. 1-3, 5)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PNG", "JPG").forEach { fmt ->
                        FilterChip(selected = format == fmt, onClick = { format = fmt }, label = { Text(fmt) })
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val target = uri ?: return@Button
                        val pages = NativePdfEngine.parsePageRangeInput(rangeText, pageCount).distinct()
                        if (pages.isEmpty()) { onShowMessage("Enter valid page numbers"); return@Button }
                        isProcessing = true
                        scope.launch {
                            outputs = runCatching { NativePdfEngine.pdfToImages(context, target, pages, format) }.getOrDefault(emptyList())
                            if (outputs.isNotEmpty()) onRecordActivity("pdf_to_image", "Rendered ${outputs.size} $format image(s)")
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Convert to $format Images") }
            }
        }
        if (isProcessing) item { ProgressBanner("Rendering pages to $format…") }
        items(outputs, key = { it.absolutePath }) { file ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(ExportHelper.formatBytes(file.length()), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = {
                        ExportHelper.shareFile(context, file, if (format == "PNG") "image/png" else "image/jpeg")
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfOrganizePanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    val thumbs = remember { mutableStateListOf<PdfPageThumbnail>() }
    val rotations = remember { mutableStateMapOf<Int, Float>() }
    var isProcessing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PdfExportResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        uri = picked
        thumbs.clear()
        rotations.clear()
        result = null
        scope.launch {
            thumbs.addAll(runCatching { NativePdfEngine.renderThumbnails(context, picked, maxPages = 24) }.getOrDefault(emptyList()))
        }
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved updated PDF" else "Save failed")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "Rotate, Reorder & Delete Pages",
                subtitle = "Move pages left/right, rotate 90°, or delete unwanted pages before saving a new PDF copy.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text(if (thumbs.isEmpty()) "Select PDF to Edit Pages" else "Change PDF (${thumbs.size} pages left)") }
        }
        if (thumbs.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(thumbs, key = { it.pageIndex }) { item ->
                        val idx = thumbs.indexOf(item)
                        val deg = rotations[item.pageIndex] ?: 0f
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(142.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    bitmap = item.bitmap.asImageBitmap(),
                                    contentDescription = "Page ${item.pageIndex + 1}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.8f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .rotate(deg),
                                    contentScale = ContentScale.Fit,
                                )
                                Text("Orig P${item.pageIndex + 1} • ${deg.toInt()}°", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                    IconButton(onClick = {
                                        if (idx > 0) {
                                            val moved = thumbs.removeAt(idx)
                                            thumbs.add(idx - 1, moved)
                                        }
                                    }) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Move earlier", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = {
                                        rotations[item.pageIndex] = (deg + 90f) % 360f
                                    }) { Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = {
                                        if (idx < thumbs.lastIndex) {
                                            val moved = thumbs.removeAt(idx)
                                            thumbs.add(idx + 1, moved)
                                        }
                                    }) { Icon(Icons.Rounded.ArrowForward, contentDescription = "Move later", modifier = Modifier.size(18.dp)) }
                                }
                                IconButton(onClick = { thumbs.removeAt(idx) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete page", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val target = uri ?: return@Button
                        isProcessing = true
                        scope.launch {
                            runCatching {
                                NativePdfEngine.exportSelectedPages(
                                    context = context,
                                    uri = target,
                                    pageOrder = thumbs.map { it.pageIndex },
                                    rotations = rotations.toMap(),
                                    outputFileName = "quickora_edited_${System.currentTimeMillis()}.pdf",
                                )
                            }.onSuccess {
                                result = it
                                onRecordActivity("pdf_page_reorder", "Edited ${it.pageCount} pages")
                            }.onFailure { onShowMessage(it.localizedMessage ?: "Export failed") }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Save Edited PDF (${thumbs.size} pages)") }
            }
        }
        if (isProcessing) item { ProgressBanner("Rebuilding PDF…") }
        result?.let { res ->
            item {
                PdfExportSuccessCard(
                    result = res,
                    onSave = { saver.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, "application/pdf") },
                )
            }
        }
    }
}

@Composable
internal fun PdfWatermarkPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var text by remember { mutableStateOf("CONFIDENTIAL") }
    var opacity by remember { mutableFloatStateOf(0.24f) }
    var isProcessing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PdfExportResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) { uri = picked; result = null }
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved watermarked PDF" else "Save failed")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "PDF Watermark Tool",
                subtitle = "Stamp a crisp diagonal text watermark across every page of your PDF locally.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text(if (uri == null) "Select PDF" else "Change PDF") }
        }
        item {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Watermark text") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        item {
            Text("Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
            Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.08f..0.7f)
        }
        if (uri != null && text.isNotBlank()) {
            item {
                Button(
                    onClick = {
                        val target = uri ?: return@Button
                        isProcessing = true
                        scope.launch {
                            runCatching {
                                val pages = NativePdfEngine.getPageCount(context, target)
                                NativePdfEngine.exportSelectedPages(
                                    context = context,
                                    uri = target,
                                    pageOrder = (0 until pages).toList(),
                                    watermarkText = text.trim(),
                                    watermarkOpacity = opacity,
                                    outputFileName = "quickora_watermarked_${System.currentTimeMillis()}.pdf",
                                )
                            }.onSuccess {
                                result = it
                                onRecordActivity("pdf_watermark", "Stamped '${text.trim()}'")
                            }.onFailure { onShowMessage(it.localizedMessage ?: "Failed") }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.BrandingWatermark, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Apply Watermark")
                }
            }
        }
        if (isProcessing) item { ProgressBanner("Stamping pages…") }
        result?.let { res ->
            item {
                PdfExportSuccessCard(
                    result = res,
                    onSave = { saver.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, "application/pdf") },
                )
            }
        }
    }
}

@Composable
internal fun PdfMetadataPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<PdfMetadataInfo?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            scope.launch {
                val meta = NativePdfEngine.readMetadata(context, picked)
                info = meta
                onRecordActivity("pdf_metadata_viewer", "Inspected ${meta.displayName}")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = "PDF Metadata Viewer",
                subtitle = "Inspect page count, PDF version, page size, encryption flag, title, author, and producer.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select PDF to Inspect")
            }
        }
        info?.let { meta ->
            val rows = listOf(
                "File Name" to meta.displayName,
                "File Size" to ExportHelper.formatBytes(meta.fileSizeBytes),
                "Pages" to meta.pageCount.toString(),
                "Page 1 Size" to "${meta.firstPageWidthPt} × ${meta.firstPageHeightPt} pt",
                "PDF Version" to meta.pdfVersion,
                "Encrypted" to if (meta.isEncrypted) "Yes" else "No",
                "Title" to (meta.title ?: "—"),
                "Author" to (meta.author ?: "—"),
                "Creator" to (meta.creator ?: "—"),
                "Producer" to (meta.producer ?: "—"),
            )
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        val summary = rows.joinToString("\n") { "${it.first}: ${it.second}" }
                        copyToClipboard(context, "PDF Metadata", summary)
                        onShowMessage("Metadata copied")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Copy Summary") }
            }
        }
    }
}
