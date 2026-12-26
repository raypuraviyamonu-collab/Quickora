package com.example.engine

import android.content.Context
import android.os.Environment
import android.os.StatFs
import java.io.File
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.log2

data class StorageStats(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val appCacheBytes: Long,
)

data class TextStats(
    val characters: Int,
    val charactersNoSpaces: Int,
    val words: Int,
    val uniqueWords: Int,
    val lines: Int,
    val sentences: Int,
    val readingTimeSeconds: Int,
    val utf8Bytes: Int,
)

enum class UnitCategory(val label: String, val units: List<Pair<String, Double>>) {
    LENGTH(
        "Length",
        listOf(
            "m" to 1.0,
            "km" to 1000.0,
            "cm" to 0.01,
            "mm" to 0.001,
            "mi" to 1609.344,
            "yd" to 0.9144,
            "ft" to 0.3048,
            "in" to 0.0254,
        ),
    ),
    WEIGHT(
        "Weight",
        listOf(
            "kg" to 1.0,
            "g" to 0.001,
            "mg" to 0.000001,
            "t" to 1000.0,
            "lb" to 0.45359237,
            "oz" to 0.028349523,
        ),
    ),
    AREA(
        "Area",
        listOf(
            "sq m" to 1.0,
            "sq km" to 1_000_000.0,
            "sq ft" to 0.09290304,
            "sq yd" to 0.83612736,
            "acre" to 4046.8564224,
            "hectare" to 10_000.0,
        ),
    ),
    VOLUME(
        "Volume",
        listOf(
            "L" to 1.0,
            "mL" to 0.001,
            "gal (US)" to 3.785411784,
            "gal (UK)" to 4.54609,
            "cup" to 0.2365882365,
            "fl oz" to 0.0295735296,
        ),
    ),
    SPEED(
        "Speed",
        listOf(
            "m/s" to 1.0,
            "km/h" to 0.277777778,
            "mph" to 0.44704,
            "knot" to 0.514444444,
        ),
    ),
    TEMPERATURE(
        "Temperature",
        listOf("°C" to 1.0, "°F" to 1.0, "K" to 1.0),
    ),
}

object NativeUtilityEngine {
    private val secureRandom = SecureRandom()

    fun getStorageStats(context: Context): StorageStats {
        val statFs = StatFs(Environment.getDataDirectory().path)
        val total = statFs.totalBytes
        val free = statFs.availableBytes
        val cacheBytes = dirSize(context.cacheDir)
        return StorageStats(
            totalBytes = total,
            freeBytes = free,
            usedBytes = (total - free).coerceAtLeast(0L),
            appCacheBytes = cacheBytes,
        )
    }

    private fun dirSize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    fun generatePassword(
        length: Int,
        includeUpper: Boolean,
        includeLower: Boolean,
        includeDigits: Boolean,
        includeSymbols: Boolean,
    ): Pair<String, Double> {
        val pools = buildString {
            if (includeUpper) append("ABCDEFGHJKLMNPQRSTUVWXYZ")
            if (includeLower) append("abcdefghijkmnopqrstuvwxyz")
            if (includeDigits) append("23456789")
            if (includeSymbols) append("!@#\$%^&*()-_=+[]{}?")
        }.ifEmpty { "abcdefghijkmnopqrstuvwxyz23456789" }

        val safeLen = length.coerceIn(6, 64)
        val password = buildString {
            repeat(safeLen) {
                append(pools[secureRandom.nextInt(pools.length)])
            }
        }
        val entropyBits = safeLen * log2(pools.length.toDouble())
        return password to entropyBits
    }

    fun generateRandomNumbers(minVal: Int, maxVal: Int, count: Int, unique: Boolean): List<Int> {
        val low = minOf(minVal, maxVal)
        val high = maxOf(minVal, maxVal)
        val rangeSize = (high.toLong() - low.toLong() + 1L)
        val targetCount = count.coerceIn(1, 50)
        return if (unique && rangeSize >= targetCount) {
            val picked = mutableSetOf<Int>()
            while (picked.size < targetCount) {
                val n = low + secureRandom.nextInt(rangeSize.toInt())
                picked.add(n)
            }
            picked.toList()
        } else {
            List(targetCount) {
                val bound = rangeSize.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                low + secureRandom.nextInt(bound)
            }
        }
    }

    fun convertUnit(value: Double, category: UnitCategory, fromUnit: String, toUnit: String): Double {
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (fromUnit) {
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            return when (toUnit) {
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        }
        val fromFactor = category.units.firstOrNull { it.first == fromUnit }?.second ?: 1.0
        val toFactor = category.units.firstOrNull { it.first == toUnit }?.second ?: 1.0
        return (value * fromFactor) / toFactor
    }

    fun analyzeText(text: String): TextStats {
        val wordsList = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val unique = wordsList.map { it.lowercase().trim { c -> !c.isLetterOrDigit() } }.filter { it.isNotEmpty() }.toSet()
        val lines = if (text.isEmpty()) 0 else text.lines().size
        val sentences = text.split(Regex("[.!?]+")).count { it.trim().isNotEmpty() }
        val readingSec = ((wordsList.size / 200.0) * 60.0).toInt()
        return TextStats(
            characters = text.length,
            charactersNoSpaces = text.count { !it.isWhitespace() },
            words = wordsList.size,
            uniqueWords = unique.size,
            lines = lines,
            sentences = sentences,
            readingTimeSeconds = readingSec,
            utf8Bytes = text.toByteArray(Charsets.UTF_8).size,
        )
    }

    fun formatWorldClockTime(tzId: String, nowMillis: Long = System.currentTimeMillis()): Pair<String, String> {
        val tz = TimeZone.getTimeZone(tzId)
        val timeFmt = SimpleDateFormat("hh:mm:ss a", Locale.US).apply { timeZone = tz }
        val dateFmt = SimpleDateFormat("EEE, dd MMM", Locale.US).apply { timeZone = tz }
        val offsetHours = tz.getOffset(nowMillis) / 3_600_000.0
        val sign = if (offsetHours >= 0) "+" else ""
        val offsetStr = if (offsetHours % 1.0 == 0.0) {
            "UTC$sign${offsetHours.toInt()}"
        } else {
            "UTC$sign${"%.1f".format(offsetHours)}"
        }
        return timeFmt.format(Date(nowMillis)) to "${dateFmt.format(Date(nowMillis))} • $offsetStr"
    }
}
