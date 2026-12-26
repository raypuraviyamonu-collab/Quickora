package com.example.engine

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xml.sax.InputSource
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.io.StringWriter
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

data class FileInspectionResult(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val detectedSignature: String,
    val sha256Short: String,
)

data class ZipExtractResult(
    val fileNames: List<String>,
    val extractedFiles: List<File>,
)

object NativeFileEngine {

    suspend fun inspectFile(context: Context, uri: Uri): FileInspectionResult = withContext(Dispatchers.IO) {
        val name = ExportHelper.getFileDisplayName(context, uri)
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val size = ExportHelper.getFileSizeBytes(context, uri)

        val header = ByteArray(16)
        var headerLen = 0
        val digest = MessageDigest.getInstance("SHA-256")
        var countedSize = 0L

        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            var firstChunk = true
            while (read > 0) {
                if (firstChunk) {
                    headerLen = read.coerceAtMost(header.size)
                    System.arraycopy(buf, 0, header, 0, headerLen)
                    firstChunk = false
                }
                digest.update(buf, 0, read)
                countedSize += read
                read = input.read(buf)
            }
        }

        val shaHex = digest.digest().joinToString("") { "%02x".format(it) }.take(16) + "…"
        val signature = detectMagicSignature(header.copyOf(headerLen))

        FileInspectionResult(
            displayName = name,
            mimeType = mime,
            sizeBytes = if (size >= 0L) size else countedSize,
            detectedSignature = signature,
            sha256Short = shaHex,
        )
    }

    private fun detectMagicSignature(bytes: ByteArray): String {
        if (bytes.size >= 4 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() && bytes[3] == 'F'.code.toByte()
        ) return "PDF Document (%PDF)"
        if (bytes.size >= 4 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte()
        ) return "PNG Image"
        if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte())
            return "JPEG Image"
        if (bytes.size >= 12 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "RIFF" &&
            String(bytes, 8, 4, Charsets.ISO_8859_1) == "WEBP"
        ) return "WebP Image"
        if (bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()
        ) return "ZIP / DOCX / XLSX Archive"
        return if (bytes.isEmpty()) "Empty file" else "Text / Generic Binary"
    }

    fun formatJson(raw: String, minify: Boolean = false): Result<String> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Enter JSON text first." }
        val indent = if (minify) 0 else 2
        when {
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                if (minify) obj.toString() else obj.toString(indent)
            }
            trimmed.startsWith("[") -> {
                val arr = JSONArray(trimmed)
                if (minify) arr.toString() else arr.toString(indent)
            }
            else -> throw IllegalArgumentException("JSON must start with '{' or '['")
        }
    }

    fun formatXml(raw: String, minify: Boolean = false): Result<String> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Enter XML text first." }
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            try {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            } catch (_: Exception) { /* unsupported on some Android parsers */ }
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(trimmed)))
        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no")
            setOutputProperty(OutputKeys.INDENT, if (minify) "no" else "yes")
            if (!minify) {
                setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")
            }
        }
        val writer = StringWriter()
        transformer.transform(DOMSource(doc), StreamResult(writer))
        writer.toString().trim()
    }

    fun encodeBase64(input: String, urlSafe: Boolean = false): String {
        val flags = if (urlSafe) Base64.URL_SAFE or Base64.NO_WRAP else Base64.NO_WRAP
        return Base64.encodeToString(input.toByteArray(Charsets.UTF_8), flags)
    }

    fun decodeBase64(input: String, urlSafe: Boolean = false): Result<String> = runCatching {
        val flags = if (urlSafe) Base64.URL_SAFE else Base64.DEFAULT
        val bytes = Base64.decode(input.trim(), flags)
        String(bytes, Charsets.UTF_8)
    }

    fun parseCsv(raw: String, delimiter: Char = ','): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        raw.lineSequence()
            .filter { it.isNotBlank() }
            .take(200)
            .forEach { line ->
                val cells = mutableListOf<String>()
                val current = StringBuilder()
                var inQuotes = false
                var i = 0
                while (i < line.length) {
                    val ch = line[i]
                    when {
                        ch == '"' && inQuotes && line.getOrNull(i + 1) == '"' -> {
                            current.append('"'); i += 2; continue
                        }
                        ch == '"' -> inQuotes = !inQuotes
                        ch == delimiter && !inQuotes -> {
                            cells.add(current.toString().trim())
                            current.setLength(0)
                        }
                        else -> current.append(ch)
                    }
                    i++
                }
                cells.add(current.toString().trim())
                rows.add(cells)
            }
        return rows
    }

    suspend fun createZip(
        context: Context,
        uris: List<Uri>,
        outputName: String = "quickora_archive_${System.currentTimeMillis()}.zip",
    ): File = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Select at least one file." }
        val outFile = ExportHelper.newExportFile(context, outputName)
        val usedNames = mutableSetOf<String>()

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            uris.forEach { uri ->
                var name = ExportHelper.getFileDisplayName(context, uri)
                if (name in usedNames) {
                    name = "${System.currentTimeMillis()}_$name"
                }
                usedNames.add(name)
                zos.putNextEntry(ZipEntry(name))
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.copyTo(zos)
                }
                zos.closeEntry()
            }
        }
        outFile
    }

    suspend fun listAndExtractZip(
        context: Context,
        zipUri: Uri,
    ): ZipExtractResult = withContext(Dispatchers.IO) {
        val targetRoot = File(ExportHelper.exportsDir(context), "unzipped_${System.currentTimeMillis()}").apply {
            mkdirs()
        }
        val canonicalRoot = targetRoot.canonicalPath
        val names = mutableListOf<String>()
        val extracted = mutableListOf<File>()

        context.contentResolver.openInputStream(zipUri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val safeName = entry.name
                    val candidate = File(targetRoot, safeName)
                    // Zip-Slip path traversal protection
                    if (!candidate.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                        zis.closeEntry()
                        entry = zis.nextEntry
                        continue
                    }
                    if (entry.isDirectory) {
                        candidate.mkdirs()
                    } else {
                        candidate.parentFile?.mkdirs()
                        FileOutputStream(candidate).use { out -> zis.copyTo(out) }
                        names.add(safeName)
                        extracted.add(candidate)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        ZipExtractResult(names, extracted)
    }

    fun convertLineEndings(text: String, toCrlf: Boolean): String {
        val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
        return if (toCrlf) normalized.replace("\n", "\r\n") else normalized
    }
}
