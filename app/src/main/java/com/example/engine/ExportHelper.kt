package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.text.DecimalFormat

object ExportHelper {
    private const val EXPORTS_DIR = "exports"

    fun exportsDir(context: Context): File {
        return File(context.cacheDir, EXPORTS_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun newExportFile(context: Context, fileName: String): File {
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(exportsDir(context), safeName)
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String = "Share file"): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        }.isSuccess
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Share result"): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        }.isSuccess
    }

    fun copyFileToUri(context: Context, source: File, destination: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(destination)?.use { out ->
                source.inputStream().use { input ->
                    input.copyTo(out)
                }
            } != null
        } catch (_: Exception) {
            false
        }
    }

    fun writeTextToUri(context: Context, text: String, destination: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(destination)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } != null
        } catch (_: Exception) {
            false
        }
    }

    fun getFileDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: uri.lastPathSegment ?: "document"
        } catch (_: Exception) {
            uri.lastPathSegment ?: "document"
        }
    }

    fun getFileSizeBytes(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else -1L
                } ?: -1L
        } catch (_: Exception) {
            -1L
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "Unknown size"
        val df = DecimalFormat("#,##0.##")
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${df.format(bytes / 1024.0)} KB"
            bytes < 1024L * 1024L * 1024L -> "${df.format(bytes / (1024.0 * 1024.0))} MB"
            else -> "${df.format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
        }
    }
}
