package com.example.ui.screens.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.ExportHelper
import com.example.engine.FileInspectionResult
import com.example.engine.NativeFileEngine
import com.example.engine.NativePdfEngine
import com.example.engine.PdfExportResult
import com.example.engine.ZipExtractResult
import com.example.ui.components.QuickoraTopBar
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.pow

enum class FileToolMode(val label: String) {
    INSPECTOR("Inspector"),
    SIZE_CONVERT("File Size"),
    JSON("JSON"),
    XML("XML"),
    BASE64("Base64"),
    CSV("CSV Viewer"),
    TXT_TO_PDF("TXT → PDF"),
    TEXT_CONVERT("Text Endings"),
    ZIP_CREATE("Create ZIP"),
    ZIP_EXTRACT("Extract ZIP"),
    SHARE("Share Helper"),
}

fun fileToolModeForId(toolId: String): FileToolMode = when (toolId) {
    "file_format_inspector" -> FileToolMode.INSPECTOR
    "file_size_converter" -> FileToolMode.SIZE_CONVERT
    "json_formatter" -> FileToolMode.JSON
    "xml_formatter" -> FileToolMode.XML
    "base64_tool" -> FileToolMode.BASE64
    "csv_viewer" -> FileToolMode.CSV
    "txt_to_pdf" -> FileToolMode.TXT_TO_PDF
    "text_file_converter" -> FileToolMode.TEXT_CONVERT
    "zip_creator" -> FileToolMode.ZIP_CREATE
    "zip_extractor" -> FileToolMode.ZIP_EXTRACT
    "file_sharing_helper" -> FileToolMode.SHARE
    else -> FileToolMode.INSPECTOR
}

@Composable
fun FileToolsSuiteScreen(
    initialMode: FileToolMode = FileToolMode.INSPECTOR,
    onBack: () -> Unit,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    Scaffold(
        topBar = { QuickoraTopBar(title = "File & Conversion Tools", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("file_tools_screen"),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(FileToolMode.entries, key = { it.name }) { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = { mode = item },
                        label = { Text(item.label) },
                    )
                }
            }

            when (mode) {
                FileToolMode.INSPECTOR, FileToolMode.SHARE -> FileInspectorPanel(isShareHelper = mode == FileToolMode.SHARE, onRecordActivity, onShowMessage)
                FileToolMode.SIZE_CONVERT -> FileSizeConverterPanel(onShowMessage)
                FileToolMode.JSON -> FormatterPanel(isXml = false, onRecordActivity, onShowMessage)
                FileToolMode.XML -> FormatterPanel(isXml = true, onRecordActivity, onShowMessage)
                FileToolMode.BASE64 -> Base64Panel(onRecordActivity, onShowMessage)
                FileToolMode.CSV -> CsvViewerPanel(onRecordActivity)
                FileToolMode.TXT_TO_PDF -> TxtToPdfPanel(onRecordActivity, onShowMessage)
                FileToolMode.TEXT_CONVERT -> TextLineEndingPanel(onShowMessage)
                FileToolMode.ZIP_CREATE -> ZipCreatePanel(onRecordActivity, onShowMessage)
                FileToolMode.ZIP_EXTRACT -> ZipExtractPanel(onRecordActivity, onShowMessage)
            }
        }
    }
}

@Composable
private fun FileInspectorPanel(
    isShareHelper: Boolean,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var result by remember { mutableStateOf<FileInspectionResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedUri = uri
            scope.launch {
                val res = NativeFileEngine.inspectFile(context, uri)
                result = res
                onRecordActivity(
                    if (isShareHelper) "file_sharing_helper" else "file_format_inspector",
                    res.displayName,
                )
            }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PdfToolHeaderCard(
                title = if (isShareHelper) "File Sharing Helper" else "File Format Inspector",
                subtitle = "Inspect MIME type, true file signature (magic bytes), exact size, and SHA-256 checksum locally via SAF.",
            )
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select Any File")
            }
        }
        result?.let { info ->
            val rows = listOf(
                "File Name" to info.displayName,
                "Detected Type" to info.detectedSignature,
                "MIME Type" to info.mimeType,
                "Exact Size" to "${ExportHelper.formatBytes(info.sizeBytes)} (${info.sizeBytes} B)",
                "SHA-256 (prefix)" to info.sha256Short,
            )
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { (k, v) ->
                            Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(v, style = MaterialTheme.typography.titleSmall)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            copyToClipboard(context, "File Info", rows.joinToString("\n") { "${it.first}: ${it.second}" })
                            onShowMessage("File report copied")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Copy Report") }
                    pickedUri?.let { uri ->
                        Button(
                            onClick = {
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = info.mimeType
                                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(android.content.Intent.createChooser(send, "Share file"))
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileSizeConverterPanel(onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    var amountStr by remember { mutableStateOf("1024") }
    var useBinary by remember { mutableStateOf(true) }
    val units = if (useBinary) listOf("B", "KiB", "MiB", "GiB", "TiB") else listOf("B", "KB", "MB", "GB", "TB")
    var fromUnit by remember(useBinary) { mutableStateOf(units[2]) }
    val base = if (useBinary) 1024.0 else 1000.0
    val amount = amountStr.toDoubleOrNull() ?: 0.0
    val bytes = amount * base.pow(units.indexOf(fromUnit).coerceAtLeast(0))

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (useBinary) "Binary (IEC • 1024)" else "Decimal (SI • 1000)", style = MaterialTheme.typography.titleSmall)
                Switch(checked = useBinary, onCheckedChange = { useBinary = it })
            }
        }
        item { OutlinedTextField(amountStr, { amountStr = it }, label = { Text("Size value") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                units.forEach { u ->
                    FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text(u) })
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    units.forEachIndexed { idx, u ->
                        val converted = bytes / base.pow(idx)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(u, style = MaterialTheme.typography.titleSmall)
                            Text("%.4f $u".format(converted).trimEnd('0').trimEnd('.'), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = {
                copyToClipboard(context, "Bytes", "$bytes bytes")
                onShowMessage("Copied value")
            }, modifier = Modifier.fillMaxWidth()) { Text("Copy Bytes") }
        }
    }
}

@Composable
private fun FormatterPanel(
    isXml: Boolean,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf(if (isXml) "<root><app>Quickora</app></root>" else "{\"app\":\"Quickora\",\"phase\":2,\"offline\":true}") }
    var output by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(if (isXml) "XML input" else "JSON input") },
                modifier = Modifier.fillMaxWidth().height(170.dp),
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val res = if (isXml) NativeFileEngine.formatXml(input, false) else NativeFileEngine.formatJson(input, false)
                        res.onSuccess {
                            output = it; error = null
                            onRecordActivity(if (isXml) "xml_formatter" else "json_formatter", "Validated & formatted")
                        }.onFailure { error = it.localizedMessage ?: "Syntax error" }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Format") }
                OutlinedButton(
                    onClick = {
                        val res = if (isXml) NativeFileEngine.formatXml(input, true) else NativeFileEngine.formatJson(input, true)
                        res.onSuccess { output = it; error = null }
                            .onFailure { error = it.localizedMessage ?: "Syntax error" }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Minify") }
            }
        }
        error?.let { item { ErrorBanner(it) } }
        if (output.isNotBlank()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    SelectionContainer {
                        Text(output, style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(14.dp))
                    }
                }
            }
            item {
                OutlinedButton(onClick = { copyToClipboard(context, "Formatted", output); onShowMessage("Copied formatted output") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Output")
                }
            }
        }
    }
}

@Composable
private fun Base64Panel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var urlSafe by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            OutlinedTextField(input, { input = it }, label = { Text("Plain text or Base64 string") }, modifier = Modifier.fillMaxWidth().height(130.dp))
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("URL-safe Base64", style = MaterialTheme.typography.titleSmall)
                Switch(checked = urlSafe, onCheckedChange = { urlSafe = it })
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    output = NativeFileEngine.encodeBase64(input, urlSafe); error = null
                    onRecordActivity("base64_tool", "Encoded text")
                }, modifier = Modifier.weight(1f)) { Text("Encode") }
                OutlinedButton(onClick = {
                    NativeFileEngine.decodeBase64(input, urlSafe)
                        .onSuccess { output = it; error = null; onRecordActivity("base64_tool", "Decoded Base64") }
                        .onFailure { error = "Invalid Base64 string" }
                }, modifier = Modifier.weight(1f)) { Text("Decode") }
            }
        }
        error?.let { item { ErrorBanner(it) } }
        if (output.isNotBlank()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    SelectionContainer { Text(output, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(14.dp)) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { copyToClipboard(context, "Base64", output); onShowMessage("Copied") }, modifier = Modifier.fillMaxWidth()) { Text("Copy Result") }
            }
        }
    }
}

@Composable
private fun CsvViewerPanel(onRecordActivity: (String, String) -> Unit) {
    val context = LocalContext.current
    var rawCsv by remember { mutableStateOf("Name,Category,Phase\nGST Calculator,Calculators,Ready\nPDF Merger,PDF & Docs,Ready\nImage Compressor,Images,Ready") }
    var delimiter by remember { mutableStateOf(',') }
    val rows = remember(rawCsv, delimiter) { NativeFileEngine.parseCsv(rawCsv, delimiter) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (text != null) {
                    rawCsv = text.take(200_000)
                    onRecordActivity("csv_viewer", "Opened CSV")
                }
            }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Button(onClick = { picker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text("Open CSV File")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Comma (,)" to ',', "Semicolon (;)" to ';', "Tab" to '\t').forEach { (lbl, d) ->
                    FilterChip(selected = delimiter == d, onClick = { delimiter = d }, label = { Text(lbl) })
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    rows.forEachIndexed { rIdx, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            row.forEach { cell ->
                                Text(
                                    text = cell,
                                    style = if (rIdx == 0) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                                    fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.width(120.dp),
                                )
                            }
                        }
                        if (rIdx < rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun TxtToPdfPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("My Notes") }
    var body by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<PdfExportResult?>(null) }

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { dest ->
        val file = result?.file ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved PDF" else "Save failed")
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(title, { title = it }, label = { Text("Document Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(body, { body = it }, label = { Text("Text content to convert to PDF") }, modifier = Modifier.fillMaxWidth().height(200.dp)) }
        item {
            Button(
                onClick = {
                    scope.launch {
                        runCatching { NativePdfEngine.textToPdf(context, body, title) }
                            .onSuccess {
                                result = it
                                onRecordActivity("txt_to_pdf", "Created ${it.pageCount}-page PDF")
                            }
                            .onFailure { onShowMessage(it.localizedMessage ?: "Enter some text") }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Generate PDF") }
        }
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
private fun TextLineEndingPanel(onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var toCrlf by remember { mutableStateOf(false) }

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { dest ->
        if (dest != null) {
            val converted = NativeFileEngine.convertLineEndings(text, toCrlf)
            onShowMessage(if (ExportHelper.writeTextToUri(context, converted, dest)) "Saved UTF-8 text" else "Save failed")
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PdfToolHeaderCard("Text File Converter", "Normalize line endings (LF for Android/Linux/macOS or CRLF for Windows) and save as clean UTF-8.")
        }
        item { OutlinedTextField(text, { text = it }, label = { Text("Paste text") }, modifier = Modifier.fillMaxWidth().height(160.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !toCrlf, onClick = { toCrlf = false }, label = { Text("LF (Unix)") })
                FilterChip(selected = toCrlf, onClick = { toCrlf = true }, label = { Text("CRLF (Windows)") })
            }
        }
        item {
            Button(onClick = { saver.launch("quickora_converted.txt") }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Converted TXT")
            }
        }
    }
}

@Composable
private fun ZipCreatePanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picked = remember { mutableStateListOf<Uri>() }
    var outputZip by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) { picked.addAll(uris); outputZip = null }
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { dest ->
        val file = outputZip ?: return@rememberLauncherForActivityResult
        if (dest != null) onShowMessage(if (ExportHelper.copyFileToUri(context, file, dest)) "Saved ZIP archive" else "Save failed")
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PdfToolHeaderCard("ZIP File Creator", "Bundle user-selected files into a standard ZIP archive locally.") }
        item {
            Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Rounded.FolderZip, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (picked.isEmpty()) "Select Files to Zip" else "Add More (${picked.size} selected)")
            }
        }
        if (picked.isNotEmpty()) {
            item {
                Button(onClick = {
                    scope.launch {
                        runCatching { NativeFileEngine.createZip(context, picked.toList()) }
                            .onSuccess {
                                outputZip = it
                                onRecordActivity("zip_creator", "Zipped ${picked.size} files")
                                onShowMessage("Created ${it.name}")
                            }
                            .onFailure { onShowMessage(it.localizedMessage ?: "ZIP failed") }
                    }
                }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Create ZIP (${picked.size} files)") }
            }
        }
        outputZip?.let { zip ->
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${zip.name} • ${ExportHelper.formatBytes(zip.length())}", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { saver.launch(zip.name) }, modifier = Modifier.weight(1f)) { Text("Save") }
                            OutlinedButton(onClick = { ExportHelper.shareFile(context, zip, "application/zip") }, modifier = Modifier.weight(1f)) { Text("Share") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZipExtractPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<ZipExtractResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { NativeFileEngine.listAndExtractZip(context, uri) }
                    .onSuccess {
                        result = it
                        onRecordActivity("zip_extractor", "Extracted ${it.fileNames.size} file(s)")
                        onShowMessage("Extracted ${it.fileNames.size} file(s)")
                    }
                    .onFailure { onShowMessage(it.localizedMessage ?: "Invalid ZIP archive") }
            }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PdfToolHeaderCard("ZIP File Extractor", "Safely extracts archive entries with Zip-Slip path traversal protection.") }
        item {
            Button(onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed")) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Select ZIP to Extract")
            }
        }
        result?.let { res ->
            items(res.extractedFiles, key = { it.absolutePath }) { file ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(ExportHelper.formatBytes(file.length()), style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(onClick = { ExportHelper.shareFile(context, file, "*/*") }) { Text("Share") }
                    }
                }
            }
        }
    }
}
