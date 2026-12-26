package com.example.ui.screens.tools

import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.ExportHelper
import com.example.engine.ImageExportResult
import com.example.engine.ImageInfo
import com.example.engine.ImageOutputFormat
import com.example.engine.NativeImageEngine
import com.example.ui.components.QuickoraTopBar
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class ImageToolMode(val label: String) {
    COMPRESS("Compress"),
    RESIZE("Resize"),
    CONVERT("Convert"),
    CROP("Crop"),
    ROTATE("Rotate/Flip"),
    WATERMARK("Watermark"),
    PASSPORT("Passport ID"),
    BATCH("Batch Convert"),
    INSPECT("Resolution"),
    BACKDROP("Gradient BG"),
}

fun imageToolModeForId(toolId: String): ImageToolMode = when (toolId) {
    "image_compressor" -> ImageToolMode.COMPRESS
    "image_resizer" -> ImageToolMode.RESIZE
    "jpg_to_png", "png_to_jpg", "webp_converter", "image_format_converter_file" -> ImageToolMode.CONVERT
    "image_cropper" -> ImageToolMode.CROP
    "image_rotator" -> ImageToolMode.ROTATE
    "image_watermark" -> ImageToolMode.WATERMARK
    "passport_photo_resizer" -> ImageToolMode.PASSPORT
    "batch_image_converter" -> ImageToolMode.BATCH
    "image_resolution_checker" -> ImageToolMode.INSPECT
    "background_generator_img" -> ImageToolMode.BACKDROP
    else -> ImageToolMode.COMPRESS
}

@Composable
fun ImageToolsSuiteScreen(
    initialMode: ImageToolMode = ImageToolMode.COMPRESS,
    initialFormat: ImageOutputFormat = ImageOutputFormat.JPEG,
    onBack: () -> Unit,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    Scaffold(
        topBar = { QuickoraTopBar(title = "Image & Photo Tools", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("image_tools_screen"),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ImageToolMode.entries, key = { it.name }) { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = { mode = item },
                        label = { Text(item.label) },
                        modifier = Modifier.testTag("img_mode_${item.name.lowercase()}"),
                    )
                }
            }

            when (mode) {
                ImageToolMode.BATCH -> BatchImagePanel(onRecordActivity, onShowMessage)
                ImageToolMode.BACKDROP -> GradientBackdropPanel(onRecordActivity, onShowMessage)
                else -> SingleImageEditorPanel(mode, initialFormat, onRecordActivity, onShowMessage)
            }
        }
    }
}

@Composable
private fun SingleImageEditorPanel(
    mode: ImageToolMode,
    initialFormat: ImageOutputFormat,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var info by remember { mutableStateOf<ImageInfo?>(null) }
    var quality by remember { mutableFloatStateOf(78f) }
    var format by remember(initialFormat) { mutableStateOf(initialFormat) }
    var widthStr by remember { mutableStateOf("") }
    var heightStr by remember { mutableStateOf("") }
    var lockRatio by remember { mutableStateOf(true) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var watermark by remember { mutableStateOf("© Quickora") }
    var cropFraction by remember { mutableFloatStateOf(1f) }
    var cropRatio by remember { mutableStateOf<Float?>(null) }
    var passportPreset by remember { mutableStateOf("India (413×531)") }
    var isProcessing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ImageExportResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked != null) {
            uri = picked
            result = null
            rotation = 0f; flipH = false; flipV = false
            scope.launch {
                val meta = NativeImageEngine.inspectImage(context, picked)
                info = meta
                if (meta != null) {
                    widthStr = meta.width.toString()
                    heightStr = meta.height.toString()
                    if (mode == ImageToolMode.INSPECT) {
                        onRecordActivity("image_resolution_checker", "${meta.width}×${meta.height} px")
                    }
                }
            }
        }
    }

    val saver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(result?.format?.mimeType ?: "image/jpeg")
    ) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved image copy" else "Save failed")
    }

    val previewBmp = remember(result) {
        result?.file?.let { f ->
            runCatching { android.graphics.BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PdfToolHeaderCard(
                title = when (mode) {
                    ImageToolMode.COMPRESS -> "Image Compressor"
                    ImageToolMode.RESIZE -> "Image Resizer"
                    ImageToolMode.CONVERT -> "JPG / PNG / WebP Converter"
                    ImageToolMode.CROP -> "Image Cropper"
                    ImageToolMode.ROTATE -> "Image Rotator & Flip"
                    ImageToolMode.WATERMARK -> "Image Watermark Tool"
                    ImageToolMode.PASSPORT -> "Passport Photo Resizer"
                    ImageToolMode.INSPECT -> "Image Resolution Checker"
                    else -> "Image Tool"
                },
                subtitle = "Uses Android's zero-permission Photo Picker & OOM-safe bitmap processing. Original photos stay untouched.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("img_pick_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (info == null) "Select Photo" else "Change Photo")
            }
        }
        info?.let { meta ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(meta.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${meta.width} × ${meta.height} px • ${meta.mimeType} • ${ExportHelper.formatBytes(meta.fileSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (meta.hasAlpha) {
                            Text(
                                "Transparency detected (PNG/WebP preserves it; JPG flattens to white).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
            if (mode == ImageToolMode.COMPRESS || mode == ImageToolMode.CONVERT) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ImageOutputFormat.entries.forEach { f ->
                            FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.label) })
                        }
                    }
                }
                if (format != ImageOutputFormat.PNG) {
                    item {
                        Text("Quality: ${quality.roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = quality, onValueChange = { quality = it }, valueRange = 15f..100f)
                    }
                }
            }
            if (mode == ImageToolMode.RESIZE) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = widthStr,
                            onValueChange = { newW ->
                                widthStr = newW
                                if (lockRatio) {
                                    val w = newW.toIntOrNull()
                                    if (w != null && meta.width > 0) {
                                        heightStr = ((w.toFloat() * meta.height / meta.width).roundToInt()).toString()
                                    }
                                }
                            },
                            label = { Text("Width (px)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = heightStr,
                            onValueChange = { heightStr = it },
                            label = { Text("Height (px)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Lock aspect ratio", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = lockRatio, onCheckedChange = { lockRatio = it })
                    }
                }
            }
            if (mode == ImageToolMode.CROP) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Free" to null, "1:1" to 1f, "4:3" to 4f / 3f, "16:9" to 16f / 9f, "3:4" to 3f / 4f).forEach { (lbl, r) ->
                            FilterChip(selected = cropRatio == r, onClick = { cropRatio = r }, label = { Text(lbl) })
                        }
                    }
                    Text("Zoom Crop: ${(cropFraction * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = cropFraction, onValueChange = { cropFraction = it }, valueRange = 0.4f..1f)
                }
            }
            if (mode == ImageToolMode.ROTATE) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { rotation = (rotation + 90f) % 360f }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${rotation.toInt()}°")
                        }
                        OutlinedButton(onClick = { flipH = !flipH }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (flipH) "Flipped H" else "Flip H")
                        }
                        OutlinedButton(onClick = { flipV = !flipV }, modifier = Modifier.weight(1f)) {
                            Text(if (flipV) "Flipped V" else "Flip V")
                        }
                    }
                }
            }
            if (mode == ImageToolMode.WATERMARK) {
                item {
                    OutlinedTextField(
                        value = watermark,
                        onValueChange = { watermark = it },
                        label = { Text("Watermark text") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
            }
            if (mode == ImageToolMode.PASSPORT) {
                val presets = listOf(
                    "India (413×531)" to (413 to 531),
                    "US (600×600)" to (600 to 600),
                    "UK/EU (413×531)" to (413 to 531),
                    "Stamp (236×295)" to (236 to 295),
                )
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { (lbl, dims) ->
                            FilterChip(
                                selected = passportPreset == lbl,
                                onClick = {
                                    passportPreset = lbl
                                    widthStr = dims.first.toString()
                                    heightStr = dims.second.toString()
                                },
                                label = { Text(lbl) },
                            )
                        }
                    }
                }
            }
            if (mode != ImageToolMode.INSPECT) {
                item {
                    Button(
                        onClick = {
                            val target = uri ?: return@Button
                            isProcessing = true
                            scope.launch {
                                val (tw, th) = when (mode) {
                                    ImageToolMode.RESIZE -> (widthStr.toIntOrNull() to heightStr.toIntOrNull())
                                    ImageToolMode.PASSPORT -> {
                                        val w = widthStr.toIntOrNull() ?: 413
                                        val h = heightStr.toIntOrNull() ?: 531
                                        w to h
                                    }
                                    else -> null to null
                                }
                                val aspect = when (mode) {
                                    ImageToolMode.PASSPORT -> (tw ?: 413).toFloat() / (th ?: 531).coerceAtLeast(1)
                                    ImageToolMode.CROP -> cropRatio
                                    else -> null
                                }
                                result = NativeImageEngine.processAndSave(
                                    context = context,
                                    uri = target,
                                    targetWidth = tw,
                                    targetHeight = th,
                                    format = if (mode == ImageToolMode.PASSPORT) ImageOutputFormat.JPEG else format,
                                    quality = quality.roundToInt(),
                                    rotationDegrees = if (mode == ImageToolMode.ROTATE) rotation else 0f,
                                    flipHorizontal = mode == ImageToolMode.ROTATE && flipH,
                                    flipVertical = mode == ImageToolMode.ROTATE && flipV,
                                    watermarkText = if (mode == ImageToolMode.WATERMARK) watermark else null,
                                    cropFraction = if (mode == ImageToolMode.CROP) cropFraction else 1f,
                                    aspectRatioTarget = aspect,
                                )
                                result?.let {
                                    onRecordActivity("image_${mode.name.lowercase()}", "${it.outputWidth}×${it.outputHeight} • ${ExportHelper.formatBytes(it.outputSizeBytes)}")
                                    onShowMessage("Image ready!")
                                } ?: onShowMessage("Could not process image")
                                isProcessing = false
                            }
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("img_process_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("Process Image") }
                }
            }
        }
        if (isProcessing) item { ProgressBanner("Processing image locally…") }
        result?.let { res ->
            item {
                ImageSuccessCard(
                    result = res,
                    preview = previewBmp,
                    onSave = { saver.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, res.format.mimeType) },
                )
            }
        }
    }
}

@Composable
private fun BatchImagePanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uris = remember { mutableStateListOf<Uri>() }
    var format by remember { mutableStateOf(ImageOutputFormat.JPEG) }
    var quality by remember { mutableFloatStateOf(78f) }
    var isProcessing by remember { mutableStateOf(false) }
    val results = remember { mutableStateListOf<ImageExportResult>() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { picked ->
        if (picked.isNotEmpty()) { uris.addAll(picked); results.clear() }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PdfToolHeaderCard(
                title = "Batch Image Converter",
                subtitle = "Convert & compress multiple selected photos together on device.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text(if (uris.isEmpty()) "Select Multiple Photos" else "Add More (${uris.size} queued)") }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ImageOutputFormat.entries.forEach { f ->
                    FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.label) })
                }
            }
            if (format != ImageOutputFormat.PNG) {
                Text("Quality: ${quality.roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                Slider(value = quality, onValueChange = { quality = it }, valueRange = 20f..100f)
            }
        }
        if (uris.isNotEmpty()) {
            item {
                Button(
                    onClick = {
                        isProcessing = true
                        results.clear()
                        scope.launch {
                            uris.forEach { uri ->
                                NativeImageEngine.processAndSave(context, uri, format = format, quality = quality.roundToInt())?.let {
                                    results.add(it)
                                }
                            }
                            if (results.isNotEmpty()) {
                                onRecordActivity("batch_image_converter", "Converted ${results.size} photo(s)")
                                onShowMessage("Converted ${results.size} photo(s)")
                            }
                            isProcessing = false
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Convert ${uris.size} Photo(s) to ${format.label}") }
            }
        }
        if (isProcessing) item { ProgressBanner("Converting batch…") }
        items(results, key = { it.file.absolutePath }) { res ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(res.file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text("${res.outputWidth}×${res.outputHeight} • ${ExportHelper.formatBytes(res.outputSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { ExportHelper.shareFile(context, res.file, res.format.mimeType) }) { Text("Share") }
                }
            }
        }
    }
}

@Composable
private fun GradientBackdropPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palettes = listOf(
        "Quickora Aurora" to (Color.rgb(37, 99, 235) to Color.rgb(124, 58, 237)),
        "Cyan Ocean" to (Color.rgb(6, 182, 212) to Color.rgb(15, 23, 42)),
        "Sunset Glow" to (Color.rgb(249, 115, 22) to Color.rgb(225, 29, 72)),
        "Emerald Mist" to (Color.rgb(16, 185, 129) to Color.rgb(6, 78, 59)),
        "Clean Studio" to (Color.rgb(241, 245, 249) to Color.rgb(203, 213, 225)),
    )
    var selectedIdx by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<ImageExportResult?>(null) }

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved backdrop" else "Save failed")
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PdfToolHeaderCard(
                title = "Studio Gradient Backdrop Generator",
                subtitle = "Create crisp 1080×1920 gradient PNG backgrounds offline.",
            )
        }
        item {
            val (c1, c2) = palettes[selectedIdx].second
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(c1), androidx.compose.ui.graphics.Color(c2)))),
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(palettes.size) { idx ->
                    FilterChip(selected = selectedIdx == idx, onClick = { selectedIdx = idx }, label = { Text(palettes[idx].first) })
                }
            }
        }
        item {
            Button(
                onClick = {
                    val (c1, c2) = palettes[selectedIdx].second
                    scope.launch {
                        result = NativeImageEngine.generateGradientBackground(context, c1, c2)
                        onRecordActivity("background_generator_img", palettes[selectedIdx].first)
                        onShowMessage("Generated 1080×1920 backdrop")
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Generate 1080×1920 PNG") }
        }
        result?.let { res ->
            item {
                ImageSuccessCard(
                    result = res,
                    preview = null,
                    onSave = { saver.launch(res.file.name) },
                    onShare = { ExportHelper.shareFile(context, res.file, "image/png") },
                )
            }
        }
    }
}

@Composable
private fun ImageSuccessCard(
    result: ImageExportResult,
    preview: android.graphics.Bitmap?,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("${result.format.label} Ready • ${result.outputWidth}×${result.outputHeight} px", style = MaterialTheme.typography.titleSmall)
            }
            Text("Output size: ${ExportHelper.formatBytes(result.outputSizeBytes)}", style = MaterialTheme.typography.bodySmall)
            preview?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Processed preview",
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}
