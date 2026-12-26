package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ImageOutputFormat(val label: String, val extension: String, val mimeType: String, val supportsAlpha: Boolean) {
    JPEG("JPG", "jpg", "image/jpeg", false),
    PNG("PNG", "png", "image/png", true),
    WEBP("WebP", "webp", "image/webp", true),
}

data class ImageInfo(
    val displayName: String,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val fileSizeBytes: Long,
    val hasAlpha: Boolean,
)

data class ImageExportResult(
    val file: File,
    val outputWidth: Int,
    val outputHeight: Int,
    val outputSizeBytes: Long,
    val format: ImageOutputFormat,
)

object NativeImageEngine {

    fun decodeSampledBitmap(context: Context, uri: Uri, maxDimensionPx: Int = 2048): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimensionPx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun inspectImage(context: Context, uri: Uri): ImageInfo? = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
        } catch (_: Exception) {
            return@withContext null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        val mime = context.contentResolver.getType(uri) ?: bounds.outMimeType ?: "image/*"
        val name = ExportHelper.getFileDisplayName(context, uri)
        val size = ExportHelper.getFileSizeBytes(context, uri)
        val preview = decodeSampledBitmap(context, uri, 256)
        val hasAlpha = preview?.hasAlpha() ?: false
        preview?.recycle()
        ImageInfo(
            displayName = name,
            width = bounds.outWidth,
            height = bounds.outHeight,
            mimeType = mime,
            fileSizeBytes = size,
            hasAlpha = hasAlpha,
        )
    }

    suspend fun processAndSave(
        context: Context,
        uri: Uri,
        targetWidth: Int? = null,
        targetHeight: Int? = null,
        format: ImageOutputFormat = ImageOutputFormat.JPEG,
        quality: Int = 82,
        rotationDegrees: Float = 0f,
        flipHorizontal: Boolean = false,
        flipVertical: Boolean = false,
        watermarkText: String? = null,
        cropFraction: Float = 1f, // 1f = full, <1f = centered crop
        aspectRatioTarget: Float? = null, // width/height
        flattenAlphaColor: Int = Color.WHITE,
        outputNamePrefix: String = "quickora_img",
    ): ImageExportResult? = withContext(Dispatchers.IO) {
        val source = decodeSampledBitmap(context, uri, 2400) ?: return@withContext null
        var current = source

        // Optional aspect ratio or centered crop
        if (aspectRatioTarget != null || cropFraction < 0.99f) {
            val cropScale = cropFraction.coerceIn(0.3f, 1f)
            var cw = (current.width * cropScale).roundToInt()
            var ch = (current.height * cropScale).roundToInt()
            if (aspectRatioTarget != null && aspectRatioTarget > 0f) {
                val curRatio = cw.toFloat() / ch.toFloat()
                if (curRatio > aspectRatioTarget) {
                    cw = (ch * aspectRatioTarget).roundToInt()
                } else {
                    ch = (cw / aspectRatioTarget).roundToInt()
                }
            }
            cw = cw.coerceIn(1, current.width)
            ch = ch.coerceIn(1, current.height)
            val x = (current.width - cw) / 2
            val y = (current.height - ch) / 2
            val cropped = Bitmap.createBitmap(current, x, y, cw, ch)
            if (cropped != current) current.recycle()
            current = cropped
        }

        // Rotate / flip
        if (rotationDegrees % 360f != 0f || flipHorizontal || flipVertical) {
            val matrix = Matrix().apply {
                postRotate(rotationDegrees)
                postScale(if (flipHorizontal) -1f else 1f, if (flipVertical) -1f else 1f)
            }
            val transformed = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
            if (transformed != current) current.recycle()
            current = transformed
        }

        // Resize
        if (targetWidth != null && targetHeight != null && targetWidth > 0 && targetHeight > 0) {
            val resized = current.scale(
                targetWidth.coerceIn(16, 4096),
                targetHeight.coerceIn(16, 4096),
            )
            if (resized != current) current.recycle()
            current = resized
        }

        // Flatten alpha when exporting to JPEG
        if (!format.supportsAlpha && current.hasAlpha()) {
            val flat = createBitmap(current.width, current.height)
            val c = Canvas(flat)
            c.drawColor(flattenAlphaColor)
            c.drawBitmap(current, 0f, 0f, null)
            current.recycle()
            current = flat
        }

        // Optional watermark
        if (!watermarkText.isNullOrBlank()) {
            val mutable = if (current.isMutable) current else current.copy(Bitmap.Config.ARGB_8888, true).also {
                if (it != current) current.recycle()
            }
            val canvas = Canvas(mutable)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 255, 255, 255)
                textSize = min(mutable.width, mutable.height) * 0.065f
                isFakeBoldText = true
                setShadowLayer(4f, 1f, 2f, Color.argb(150, 0, 0, 0))
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(
                watermarkText,
                mutable.width - 24f,
                mutable.height - 28f,
                paint,
            )
            current = mutable
        }

        val outFile = ExportHelper.newExportFile(
            context,
            "${outputNamePrefix}_${System.currentTimeMillis()}.${format.extension}",
        )
        val compressFormat = when (format) {
            ImageOutputFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ImageOutputFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageOutputFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
        FileOutputStream(outFile).use { out ->
            current.compress(compressFormat, quality.coerceIn(10, 100), out)
        }
        val outW = current.width
        val outH = current.height
        current.recycle()

        ImageExportResult(
            file = outFile,
            outputWidth = outW,
            outputHeight = outH,
            outputSizeBytes = outFile.length(),
            format = format,
        )
    }

    suspend fun generateGradientBackground(
        context: Context,
        startColor: Int,
        endColor: Int,
        width: Int = 1080,
        height: Int = 1920,
    ): ImageExportResult = withContext(Dispatchers.IO) {
        val bmp = createBitmap(width, height)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                startColor, endColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(Rect(0, 0, width, height), paint)
        val outFile = ExportHelper.newExportFile(context, "quickora_backdrop_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        ImageExportResult(outFile, width, height, outFile.length(), ImageOutputFormat.PNG)
    }
}
