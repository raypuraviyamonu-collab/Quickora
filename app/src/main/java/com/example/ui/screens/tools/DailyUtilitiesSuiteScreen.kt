package com.example.ui.screens.tools

import android.content.Context
import androidx.core.content.edit
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.ExportHelper
import com.example.engine.NativeUtilityEngine
import com.example.engine.UnitCategory
import com.example.ui.components.QuickoraTopBar
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class DailyUtilityMode(val label: String) {
    PASSWORD("Password Gen"),
    UNIT_CONVERTER("Units"),
    STOPWATCH("Stopwatch"),
    TIMER("Timer"),
    WORLD_CLOCK("World Clock"),
    WORD_COUNTER("Text / Words"),
    NOTEPAD("Notepad"),
    RANDOM_NUM("Random #"),
    STORAGE("Storage"),
}

fun utilityModeForId(toolId: String): Pair<DailyUtilityMode, UnitCategory> = when (toolId) {
    "password_generator" -> DailyUtilityMode.PASSWORD to UnitCategory.LENGTH
    "stopwatch" -> DailyUtilityMode.STOPWATCH to UnitCategory.LENGTH
    "countdown_timer" -> DailyUtilityMode.TIMER to UnitCategory.LENGTH
    "world_clock", "timezone_converter" -> DailyUtilityMode.WORLD_CLOCK to UnitCategory.LENGTH
    "text_counter", "word_counter" -> DailyUtilityMode.WORD_COUNTER to UnitCategory.LENGTH
    "notepad" -> DailyUtilityMode.NOTEPAD to UnitCategory.LENGTH
    "random_number_generator" -> DailyUtilityMode.RANDOM_NUM to UnitCategory.LENGTH
    "storage_usage_viewer", "cache_cleanup_assistant" -> DailyUtilityMode.STORAGE to UnitCategory.LENGTH
    "weight_converter" -> DailyUtilityMode.UNIT_CONVERTER to UnitCategory.WEIGHT
    "temperature_converter" -> DailyUtilityMode.UNIT_CONVERTER to UnitCategory.TEMPERATURE
    "area_converter" -> DailyUtilityMode.UNIT_CONVERTER to UnitCategory.AREA
    "volume_converter" -> DailyUtilityMode.UNIT_CONVERTER to UnitCategory.VOLUME
    "speed_converter" -> DailyUtilityMode.UNIT_CONVERTER to UnitCategory.SPEED
    else -> DailyUtilityMode.UNIT_CONVERTER to UnitCategory.LENGTH
}

@Composable
fun DailyUtilitiesSuiteScreen(
    initialMode: DailyUtilityMode = DailyUtilityMode.PASSWORD,
    initialUnitCategory: UnitCategory = UnitCategory.LENGTH,
    onBack: () -> Unit,
    onClearCache: () -> Unit,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    Scaffold(
        topBar = { QuickoraTopBar(title = "Daily Utilities", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("daily_utilities_screen"),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DailyUtilityMode.entries, key = { it.name }) { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = { mode = item },
                        label = { Text(item.label) },
                    )
                }
            }

            when (mode) {
                DailyUtilityMode.PASSWORD -> PasswordGeneratorPanel(onRecordActivity, onShowMessage)
                DailyUtilityMode.UNIT_CONVERTER -> UnitConverterPanel(initialUnitCategory, onShowMessage)
                DailyUtilityMode.STOPWATCH -> StopwatchPanel(onShowMessage)
                DailyUtilityMode.TIMER -> CountdownTimerPanel(onShowMessage)
                DailyUtilityMode.WORLD_CLOCK -> WorldClockPanel()
                DailyUtilityMode.WORD_COUNTER -> TextCounterPanel(onShowMessage)
                DailyUtilityMode.NOTEPAD -> NotepadPanel(onShowMessage)
                DailyUtilityMode.RANDOM_NUM -> RandomNumberPanel(onShowMessage)
                DailyUtilityMode.STORAGE -> StorageAssistantPanel(onClearCache)
            }
        }
    }
}

@Composable
private fun PasswordGeneratorPanel(
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var length by remember { mutableFloatStateOf(16f) }
    var upper by remember { mutableStateOf(true) }
    var lower by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var generated by remember { mutableStateOf(NativeUtilityEngine.generatePassword(16, true, true, true, true)) }

    fun regenerate() {
        generated = NativeUtilityEngine.generatePassword(length.roundToInt(), upper, lower, digits, symbols)
        onRecordActivity("password_generator", "Generated ${length.roundToInt()}-char key")
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(generated.first, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Est. entropy: ${"%.0f".format(generated.second)} bits • Never saved or logged", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { regenerate() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Regenerate")
                }
                OutlinedButton(onClick = {
                    copyToClipboard(context, "Password", generated.first)
                    onShowMessage("Password copied to clipboard")
                }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }
        item {
            Text("Length: ${length.roundToInt()}", style = MaterialTheme.typography.titleSmall)
            Slider(value = length, onValueChange = { length = it }, valueRange = 8f..48f)
        }
        item {
            ToggleOption("Uppercase (A–Z)", upper) { upper = it }
            ToggleOption("Lowercase (a–z)", lower) { lower = it }
            ToggleOption("Digits (2–9)", digits) { digits = it }
            ToggleOption("Symbols (!@#\$)", symbols) { symbols = it }
        }
    }
}

@Composable
private fun ToggleOption(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitConverterPanel(initialCategory: UnitCategory, onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var fromUnit by remember(category) { mutableStateOf(category.units.first().first) }
    var toUnit by remember(category) { mutableStateOf(category.units.getOrElse(1) { category.units.first() }.first) }
    var valueStr by remember { mutableStateOf("1") }
    val inputVal = valueStr.toDoubleOrNull() ?: 0.0
    val output = NativeUtilityEngine.convertUnit(inputVal, category, fromUnit, toUnit)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(UnitCategory.entries, key = { it.name }) { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                }
            }
        }
        item { OutlinedTextField(valueStr, { valueStr = it }, label = { Text("Value ($fromUnit)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            Text("From", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                category.units.forEach { (u, _) -> FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text(u) }) }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("To", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                category.units.forEach { (u, _) -> FilterChip(selected = toUnit == u, onClick = { toUnit = u }, label = { Text(u) }) }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                Row(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("$valueStr $fromUnit =", style = MaterialTheme.typography.bodySmall)
                        Text("${"%.6f".format(output).trimEnd('0').trimEnd('.')} $toUnit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = {
                        copyToClipboard(context, "Unit Result", "$output $toUnit")
                        onShowMessage("Copied conversion")
                    }) { Text("Copy") }
                }
            }
        }
    }
}

@Composable
private fun StopwatchPanel(onShowMessage: (String) -> Unit) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    val laps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(running) {
        if (running) {
            var last = System.currentTimeMillis()
            while (running) {
                delay(40L)
                val now = System.currentTimeMillis()
                elapsedMs += (now - last)
                last = now
            }
        }
    }

    fun fmt(ms: Long): String {
        val m = ms / 60_000
        val s = (ms % 60_000) / 1000
        val cs = (ms % 1000) / 10
        return "%02d:%02d.%02d".format(m, s, cs)
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = fmt(elapsedMs),
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.padding(vertical = 32.dp, horizontal = 16.dp),
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { running = !running }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(if (running) "Pause" else if (elapsedMs == 0L) "Start" else "Resume")
                }
                OutlinedButton(onClick = {
                    if (running) laps.add(0, elapsedMs) else { elapsedMs = 0L; laps.clear(); onShowMessage("Stopwatch reset") }
                }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(if (running) "Lap" else "Reset")
                }
            }
        }
        items(laps.indices.toList()) { idx ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Lap ${laps.size - idx}", style = MaterialTheme.typography.titleSmall)
                    Text(fmt(laps[idx]), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CountdownTimerPanel(onShowMessage: (String) -> Unit) {
    var remainingSec by remember { mutableIntStateOf(60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        if (running) {
            while (running && remainingSec > 0) {
                delay(1000L)
                remainingSec--
            }
            if (remainingSec == 0 && running) {
                running = false
                onShowMessage("Timer finished!")
            }
        }
    }

    val m = remainingSec / 60
    val s = remainingSec % 60

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Text("%02d:%02d".format(m, s), style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(32.dp))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("30s" to 30, "1m" to 60, "5m" to 300, "15m" to 900, "25m" to 1500).forEach { (lbl, sec) ->
                    FilterChip(selected = !running && remainingSec == sec, onClick = { running = false; remainingSec = sec }, label = { Text(lbl) })
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (remainingSec > 0) running = !running }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(if (running) "Pause" else "Start")
                }
                OutlinedButton(onClick = { running = false; remainingSec = 60 }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text("Reset")
                }
            }
        }
    }
}

@Composable
private fun WorldClockPanel() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            now = System.currentTimeMillis()
        }
    }
    val cities = listOf(
        "India (IST)" to "Asia/Kolkata",
        "London (GMT/BST)" to "Europe/London",
        "Dubai (GST)" to "Asia/Dubai",
        "New York (ET)" to "America/New_York",
        "San Francisco (PT)" to "America/Los_Angeles",
        "Tokyo (JST)" to "Asia/Tokyo",
        "Singapore (SGT)" to "Asia/Singapore",
    )

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(cities, key = { it.second }) { (label, tzId) ->
            val (timeStr, sub) = NativeUtilityEngine.formatWorldClockTime(tzId, now)
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(timeStr, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun TextCounterPanel(onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    val stats = remember(text) { NativeUtilityEngine.analyzeText(text) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(text, { text = it }, label = { Text("Paste or type text to analyze") }, modifier = Modifier.fillMaxWidth().height(160.dp)) }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatLine("Words", stats.words.toString())
                    StatLine("Unique Words", stats.uniqueWords.toString())
                    StatLine("Characters", stats.characters.toString())
                    StatLine("Characters (no spaces)", stats.charactersNoSpaces.toString())
                    StatLine("Sentences", stats.sentences.toString())
                    StatLine("Lines", stats.lines.toString())
                    StatLine("Est. Reading Time", "${stats.readingTimeSeconds}s")
                    StatLine("UTF-8 Size", "${stats.utf8Bytes} B")
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { copyToClipboard(context, "Text Stats", "Words: ${stats.words}, Chars: ${stats.characters}"); onShowMessage("Stats copied") }, modifier = Modifier.weight(1f)) { Text("Copy Stats") }
                OutlinedButton(onClick = { text = "" }, modifier = Modifier.weight(1f)) { Text("Clear") }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NotepadPanel(onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("quickora_notepad", Context.MODE_PRIVATE) }
    var note by remember { mutableStateOf(prefs.getString("saved_note", "") ?: "") }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(note, { note = it }, label = { Text("Quick offline scratchpad") }, modifier = Modifier.fillMaxWidth().height(260.dp)) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    prefs.edit { putString("saved_note", note) }
                    onShowMessage("Note saved locally on device")
                }, modifier = Modifier.weight(1f)) { Text("Save Note") }
                OutlinedButton(onClick = { ExportHelper.shareText(context, note, "Share note") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun RandomNumberPanel(onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    var minStr by remember { mutableStateOf("1") }
    var maxStr by remember { mutableStateOf("100") }
    var countStr by remember { mutableStateOf("5") }
    var unique by remember { mutableStateOf(true) }
    var results by remember { mutableStateOf<List<Int>>(emptyList()) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(minStr, { minStr = it }, label = { Text("Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(maxStr, { maxStr = it }, label = { Text("Max") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(countStr, { countStr = it }, label = { Text("Count") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item { ToggleOption("Unique numbers only", unique) { unique = it } }
        item {
            Button(onClick = {
                results = NativeUtilityEngine.generateRandomNumbers(
                    minStr.toIntOrNull() ?: 1,
                    maxStr.toIntOrNull() ?: 100,
                    countStr.toIntOrNull() ?: 1,
                    unique,
                )
            }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Generate") }
        }
        if (results.isNotEmpty()) {
            item {
                val str = results.joinToString(", ")
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(str, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        OutlinedButton(onClick = { copyToClipboard(context, "Random Numbers", str); onShowMessage("Copied") }) { Text("Copy") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageAssistantPanel(onClearCache: () -> Unit) {
    val context = LocalContext.current
    var stats by remember { mutableStateOf(NativeUtilityEngine.getStorageStats(context)) }
    val usedPct = if (stats.totalBytes > 0L) (stats.usedBytes.toFloat() / stats.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PdfToolHeaderCard(
                title = "Storage Usage & Safe Cleanup",
                subtitle = "Shows real Android StatFs storage figures. Only Quickora's own cache directory is cleaned — other apps' private caches are protected by Android.",
            )
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Device Data Partition", style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(progress = { usedPct }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    StatLine("Total Storage", ExportHelper.formatBytes(stats.totalBytes))
                    StatLine("Used Storage", ExportHelper.formatBytes(stats.usedBytes))
                    StatLine("Available Space", ExportHelper.formatBytes(stats.freeBytes))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StatLine("Quickora Temp Cache", ExportHelper.formatBytes(stats.appCacheBytes))
                }
            }
        }
        item {
            Button(
                onClick = {
                    onClearCache()
                    stats = NativeUtilityEngine.getStorageStats(context)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clear Quickora Temp Cache")
            }
        }
    }
}
