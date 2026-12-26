package com.example.ui.screens.tools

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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.engine.CalculatorMath
import com.example.engine.ExportHelper
import com.example.ui.components.QuickoraTopBar
import java.math.BigDecimal
import java.math.RoundingMode

enum class CalculatorMode(val toolId: String, val label: String) {
    BASIC("basic_calculator", "Basic"),
    SCIENTIFIC("scientific_calculator", "Scientific"),
    GST("gst_calculator", "GST"),
    EMI("emi_calculator", "EMI"),
    LOAN("loan_calculator", "Loan"),
    PERCENTAGE("percentage_calculator", "Percentage"),
    DISCOUNT("discount_calculator", "Discount"),
    AGE("age_calculator", "Age"),
    DATE_DIFF("date_difference", "Date Diff"),
    SIMPLE_INTEREST("simple_interest", "Simple Int."),
    COMPOUND_INTEREST("compound_interest", "Compound Int."),
    PROFIT_LOSS("profit_loss_calculator", "Profit/Loss"),
    SALARY("salary_calculator", "Salary"),
    TIP("tip_calculator", "Tip"),
    SPLIT_BILL("split_bill_calculator", "Split Bill"),
}

fun calculatorModeForId(toolId: String): CalculatorMode =
    CalculatorMode.entries.firstOrNull { it.toolId == toolId } ?: CalculatorMode.BASIC

@Composable
fun CalculatorSuiteScreen(
    initialMode: CalculatorMode = CalculatorMode.BASIC,
    onBack: () -> Unit,
    onRecordActivity: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    Scaffold(
        topBar = { QuickoraTopBar(title = "${mode.label} Calculator", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("calculator_suite_screen"),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CalculatorMode.entries, key = { it.name }) { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = {
                            mode = item
                            onRecordActivity(item.toolId, "Opened calculator")
                        },
                        label = { Text(item.label) },
                        modifier = Modifier.testTag("calc_mode_${item.name.lowercase()}"),
                    )
                }
            }

            when (mode) {
                CalculatorMode.BASIC -> ExpressionCalculatorPanel(isScientific = false, onShowMessage = onShowMessage)
                CalculatorMode.SCIENTIFIC -> ExpressionCalculatorPanel(isScientific = true, onShowMessage = onShowMessage)
                CalculatorMode.GST -> GstCalculatorPanel(onShowMessage)
                CalculatorMode.EMI, CalculatorMode.LOAN -> EmiCalculatorPanel(onShowMessage)
                CalculatorMode.PERCENTAGE -> PercentageCalculatorPanel(onShowMessage)
                CalculatorMode.DISCOUNT -> DiscountCalculatorPanel(onShowMessage)
                CalculatorMode.AGE -> AgeCalculatorPanel(onShowMessage)
                CalculatorMode.DATE_DIFF -> DateDiffCalculatorPanel(onShowMessage)
                CalculatorMode.SIMPLE_INTEREST -> InterestCalculatorPanel(isCompound = false, onShowMessage = onShowMessage)
                CalculatorMode.COMPOUND_INTEREST -> InterestCalculatorPanel(isCompound = true, onShowMessage = onShowMessage)
                CalculatorMode.PROFIT_LOSS -> ProfitLossPanel(onShowMessage)
                CalculatorMode.SALARY -> SalaryCalculatorPanel(onShowMessage)
                CalculatorMode.TIP -> TipAndSplitPanel(isSplitMode = false, onShowMessage = onShowMessage)
                CalculatorMode.SPLIT_BILL -> TipAndSplitPanel(isSplitMode = true, onShowMessage = onShowMessage)
            }
        }
    }
}

@Composable
private fun ExpressionCalculatorPanel(isScientific: Boolean, onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    var expr by remember { mutableStateOf("") }
    var useDeg by remember { mutableStateOf(true) }
    val evalResult = remember(expr, useDeg) {
        if (expr.isBlank()) "" else runCatching {
            CalculatorMath.formatNumber(CalculatorMath.evaluateBasicOrScientific(expr, useDeg))
        }.getOrElse { "" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = expr.ifBlank { "0" },
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (evalResult.isNotBlank()) "= $evalResult" else "",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        if (isScientific) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(selected = useDeg, onClick = { useDeg = true }, label = { Text("DEG") })
                    FilterChip(selected = !useDeg, onClick = { useDeg = false }, label = { Text("RAD") })
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { expr = "" }) { Text("Clear") }
                }
            }
            val sciRows = listOf(
                listOf("sin(", "cos(", "tan(", "√("),
                listOf("log(", "ln(", "^", "π"),
                listOf("(", ")", "!", "e"),
            )
            items(sciRows) { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        OutlinedButton(
                            onClick = { expr += key },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(0.dp),
                        ) { Text(key) }
                    }
                }
            }
        }
        val numRows = listOf(
            listOf("C", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("00", "0", ".", "="),
        )
        items(numRows) { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isPrimary = key == "="
                    if (isPrimary) {
                        Button(
                            onClick = {
                                runCatching {
                                    CalculatorMath.formatNumber(CalculatorMath.evaluateBasicOrScientific(expr, useDeg))
                                }.onSuccess { expr = it.replace(",", "") }
                                    .onFailure { onShowMessage(it.localizedMessage ?: "Invalid expression") }
                            },
                            modifier = Modifier.weight(1f).height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("=") }
                    } else {
                        Surface(
                            onClick = {
                                when (key) {
                                    "C" -> expr = ""
                                    "⌫" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
                                    else -> expr += key
                                }
                            },
                            modifier = Modifier.weight(1f).height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (key in listOf("C", "⌫", "%", "÷", "×", "−", "+")) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(key, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        if (evalResult.isNotBlank()) {
            item {
                ResultActionsRow(
                    copyText = evalResult,
                    shareText = "$expr = $evalResult",
                    onShowMessage = onShowMessage,
                    onReset = { expr = "" },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GstCalculatorPanel(onShowMessage: (String) -> Unit) {
    var amountInput by remember { mutableStateOf("1000") }
    var rateInput by remember { mutableStateOf("18") }
    var inclusive by remember { mutableStateOf(false) }

    val amount = amountInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val rate = rateInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val res = remember(amount, rate, inclusive) {
        CalculatorMath.calculateGst(amount, rate, inclusive)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = amountInput,
                onValueChange = { amountInput = it },
                label = { Text(if (inclusive) "Total Amount (incl. GST) ₹" else "Taxable Amount (excl. GST) ₹") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        item {
            Text("GST Rate", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("0", "5", "12", "18", "28").forEach { preset ->
                    FilterChip(
                        selected = rateInput == preset,
                        onClick = { rateInput = preset },
                        label = { Text("$preset%") },
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = rateInput,
                onValueChange = { rateInput = it },
                label = { Text("Custom GST Rate (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Inclusive GST calculation", style = MaterialTheme.typography.titleSmall)
                Switch(checked = inclusive, onCheckedChange = { inclusive = it })
            }
        }
        item {
            val summary = listOf(
                "Taxable Value" to CalculatorMath.formatIndianCurrency(res.taxableValue),
                "CGST (${rate.divide(BigDecimal(2), 2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()}%)" to CalculatorMath.formatIndianCurrency(res.cgstAmount),
                "SGST (${rate.divide(BigDecimal(2), 2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()}%)" to CalculatorMath.formatIndianCurrency(res.sgstAmount),
                "IGST ($rate%)" to CalculatorMath.formatIndianCurrency(res.igstAmount),
                "Total GST" to CalculatorMath.formatIndianCurrency(res.gstAmount),
                "Final Amount" to CalculatorMath.formatIndianCurrency(res.totalAmount),
            )
            ResultSummaryCard(rows = summary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Estimate for calculation purposes only. Please verify applicable GST rules.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            val shareStr = "GST Calculation ($rate% ${if (inclusive) "Incl." else "Excl."})\nTaxable: ${CalculatorMath.formatIndianCurrency(res.taxableValue)}\nGST: ${CalculatorMath.formatIndianCurrency(res.gstAmount)}\nTotal: ${CalculatorMath.formatIndianCurrency(res.totalAmount)}"
            ResultActionsRow(
                copyText = CalculatorMath.formatIndianCurrency(res.totalAmount),
                shareText = shareStr,
                onShowMessage = onShowMessage,
                onReset = { amountInput = ""; rateInput = "18"; inclusive = false },
            )
        }
    }
}

@Composable
private fun EmiCalculatorPanel(onShowMessage: (String) -> Unit) {
    var principalStr by remember { mutableStateOf("500000") }
    var rateStr by remember { mutableStateOf("9.5") }
    var tenureStr by remember { mutableStateOf("60") }
    var showSchedule by remember { mutableStateOf(false) }

    val result = remember(principalStr, rateStr, tenureStr) {
        val p = principalStr.toBigDecimalOrNull() ?: return@remember null
        val r = rateStr.toBigDecimalOrNull() ?: return@remember null
        val n = tenureStr.toIntOrNull() ?: return@remember null
        runCatching { CalculatorMath.calculateEmi(p, r, n) }.getOrNull()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = principalStr,
                onValueChange = { principalStr = it },
                label = { Text("Loan Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rateStr,
                    onValueChange = { rateStr = it },
                    label = { Text("Annual Rate (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = tenureStr,
                    onValueChange = { tenureStr = it },
                    label = { Text("Tenure (Months)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
        }
        result?.let { emi ->
            item {
                ResultSummaryCard(
                    rows = listOf(
                        "Monthly EMI" to CalculatorMath.formatIndianCurrency(emi.monthlyEmi),
                        "Total Interest" to CalculatorMath.formatIndianCurrency(emi.totalInterest),
                        "Total Repayment" to CalculatorMath.formatIndianCurrency(emi.totalRepayment),
                    )
                )
            }
            item {
                val shareStr = "EMI Summary\nLoan: ₹$principalStr @ $rateStr% for $tenureStr mo\nMonthly EMI: ${CalculatorMath.formatIndianCurrency(emi.monthlyEmi)}\nTotal Interest: ${CalculatorMath.formatIndianCurrency(emi.totalInterest)}\nTotal Repayment: ${CalculatorMath.formatIndianCurrency(emi.totalRepayment)}"
                ResultActionsRow(
                    copyText = CalculatorMath.formatIndianCurrency(emi.monthlyEmi),
                    shareText = shareStr,
                    onShowMessage = onShowMessage,
                    onReset = { principalStr = ""; rateStr = ""; tenureStr = "" },
                )
            }
            item {
                OutlinedButton(
                    onClick = { showSchedule = !showSchedule },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (showSchedule) "Hide Amortization Schedule" else "Show Amortization Schedule (${emi.schedule.size} mo)") }
            }
            if (showSchedule) {
                items(emi.schedule.take(60), key = { it.month }) { row ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("M${row.month}", style = MaterialTheme.typography.labelSmall)
                            Text("P: ${CalculatorMath.formatIndianCurrency(row.principalPaid)}", style = MaterialTheme.typography.bodySmall)
                            Text("I: ${CalculatorMath.formatIndianCurrency(row.interestPaid)}", style = MaterialTheme.typography.bodySmall)
                            Text("Bal: ${CalculatorMath.formatIndianCurrency(row.balanceRemaining)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PercentageCalculatorPanel(onShowMessage: (String) -> Unit) {
    var xStr by remember { mutableStateOf("18") }
    var yStr by remember { mutableStateOf("2500") }
    val x = xStr.toDoubleOrNull() ?: 0.0
    val y = yStr.toDoubleOrNull() ?: 0.0
    val percentOf = x * y / 100.0
    val whatPercent = if (y != 0.0) (x / y) * 100.0 else 0.0
    val increased = y + percentOf
    val decreased = y - percentOf

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = xStr, onValueChange = { xStr = it }, label = { Text("Value X (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = yStr, onValueChange = { yStr = it }, label = { Text("Base Value Y") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item {
            ResultSummaryCard(
                listOf(
                    "$x% of $y" to CalculatorMath.formatNumber(percentOf, 4),
                    "$x as % of $y" to "${CalculatorMath.formatNumber(whatPercent, 2)}%",
                    "$y + $x%" to CalculatorMath.formatNumber(increased, 4),
                    "$y − $x%" to CalculatorMath.formatNumber(decreased, 4),
                )
            )
        }
        item {
            ResultActionsRow(
                copyText = CalculatorMath.formatNumber(percentOf, 4),
                shareText = "$x% of $y = ${CalculatorMath.formatNumber(percentOf, 4)}",
                onShowMessage = onShowMessage,
                onReset = { xStr = ""; yStr = "" },
            )
        }
    }
}

@Composable
private fun DiscountCalculatorPanel(onShowMessage: (String) -> Unit) {
    var priceStr by remember { mutableStateOf("1999") }
    var disc1Str by remember { mutableStateOf("20") }
    var disc2Str by remember { mutableStateOf("0") }
    val price = priceStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val d1 = disc1Str.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val d2 = disc2Str.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val after1 = price.multiply(BigDecimal.ONE.subtract(d1.divide(BigDecimal(100), 6, RoundingMode.HALF_UP)))
    val finalPrice = after1.multiply(BigDecimal.ONE.subtract(d2.divide(BigDecimal(100), 6, RoundingMode.HALF_UP))).setScale(2, RoundingMode.HALF_UP)
    val saved = price.subtract(finalPrice).coerceAtLeast(BigDecimal.ZERO)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("Original Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = disc1Str, onValueChange = { disc1Str = it }, label = { Text("Discount 1 (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = disc2Str, onValueChange = { disc2Str = it }, label = { Text("Extra Disc. (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item {
            ResultSummaryCard(
                listOf(
                    "You Save" to CalculatorMath.formatIndianCurrency(saved),
                    "Final Price" to CalculatorMath.formatIndianCurrency(finalPrice),
                )
            )
        }
        item {
            ResultActionsRow(
                copyText = CalculatorMath.formatIndianCurrency(finalPrice),
                shareText = "Original: ₹$priceStr | Saved: ${CalculatorMath.formatIndianCurrency(saved)} | Final: ${CalculatorMath.formatIndianCurrency(finalPrice)}",
                onShowMessage = onShowMessage,
                onReset = { priceStr = ""; disc1Str = ""; disc2Str = "0" },
            )
        }
    }
}

@Composable
private fun AgeCalculatorPanel(onShowMessage: (String) -> Unit) {
    var yearStr by remember { mutableStateOf("2000") }
    var monthStr by remember { mutableStateOf("1") }
    var dayStr by remember { mutableStateOf("15") }
    val res = remember(yearStr, monthStr, dayStr) {
        val y = yearStr.toIntOrNull() ?: return@remember null
        val m = monthStr.toIntOrNull() ?: return@remember null
        val d = dayStr.toIntOrNull() ?: return@remember null
        if (m !in 1..12 || d !in 1..31 || y !in 1900..2100) null
        else runCatching { CalculatorMath.calculateAge(y, m, d) }.getOrNull()
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dayStr, onValueChange = { dayStr = it }, label = { Text("Day") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = monthStr, onValueChange = { monthStr = it }, label = { Text("Month") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = yearStr, onValueChange = { yearStr = it }, label = { Text("Year") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1.3f), singleLine = true)
            }
        }
        res?.let { a ->
            item {
                ResultSummaryCard(
                    listOf(
                        "Exact Age" to "${a.years} yrs, ${a.months} mo, ${a.days} d",
                        "Total Days Lived" to "%,d days".format(a.totalDays),
                        "Next Birthday In" to "${a.daysToNextBirthday} days",
                    )
                )
            }
            item {
                ResultActionsRow(
                    copyText = "${a.years} years, ${a.months} months, ${a.days} days",
                    shareText = "Age: ${a.years} years, ${a.months} months, ${a.days} days (next birthday in ${a.daysToNextBirthday} days)",
                    onShowMessage = onShowMessage,
                    onReset = { dayStr = "1"; monthStr = "1"; yearStr = "2000" },
                )
            }
        }
    }
}

@Composable
private fun DateDiffCalculatorPanel(onShowMessage: (String) -> Unit) {
    var d1 by remember { mutableStateOf("1") }
    var m1 by remember { mutableStateOf("1") }
    var y1 by remember { mutableStateOf("2026") }
    var d2 by remember { mutableStateOf("31") }
    var m2 by remember { mutableStateOf("12") }
    var y2 by remember { mutableStateOf("2026") }

    val days = remember(d1, m1, y1, d2, m2, y2) {
        runCatching {
            CalculatorMath.calculateDateDiffDays(y1.toInt(), m1.toInt(), d1.toInt(), y2.toInt(), m2.toInt(), d2.toInt())
        }.getOrNull()
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Start Date (DD / MM / YYYY)", style = MaterialTheme.typography.titleSmall) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(d1, { d1 = it }, label = { Text("D") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(m1, { m1 = it }, label = { Text("M") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(y1, { y1 = it }, label = { Text("Y") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1.3f), singleLine = true)
            }
        }
        item { Text("End Date (DD / MM / YYYY)", style = MaterialTheme.typography.titleSmall) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(d2, { d2 = it }, label = { Text("D") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(m2, { m2 = it }, label = { Text("M") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(y2, { y2 = it }, label = { Text("Y") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1.3f), singleLine = true)
            }
        }
        days?.let { total ->
            item {
                ResultSummaryCard(
                    listOf(
                        "Total Days" to "%,d days".format(total),
                        "Weeks" to "${total / 7} wk, ${total % 7} d",
                        "Approx. Months" to "%.1f months".format(total / 30.4375),
                    )
                )
            }
            item {
                ResultActionsRow("$total days", "Difference: $total days (${total / 7} weeks)", onShowMessage) {}
            }
        }
    }
}

@Composable
private fun InterestCalculatorPanel(isCompound: Boolean, onShowMessage: (String) -> Unit) {
    var pStr by remember { mutableStateOf("100000") }
    var rStr by remember { mutableStateOf("8") }
    var yStr by remember { mutableStateOf("3") }
    var freq by remember { mutableIntStateOf(1) }

    val p = pStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val r = rStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val y = yStr.toDoubleOrNull() ?: 0.0
    val (interest, total) = remember(p, r, y, freq, isCompound) {
        if (isCompound) CalculatorMath.calculateCompoundInterest(p, r, y, freq)
        else CalculatorMath.calculateSimpleInterest(p, r, BigDecimal.valueOf(y))
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(pStr, { pStr = it }, label = { Text("Principal (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(rStr, { rStr = it }, label = { Text("Rate (% / yr)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(yStr, { yStr = it }, label = { Text("Years") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        if (isCompound) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Yearly" to 1, "Half-Yr" to 2, "Quarterly" to 4, "Monthly" to 12).forEach { (lbl, n) ->
                        FilterChip(selected = freq == n, onClick = { freq = n }, label = { Text(lbl) })
                    }
                }
            }
        }
        item {
            ResultSummaryCard(
                listOf(
                    "Interest Earned" to CalculatorMath.formatIndianCurrency(interest),
                    "Maturity Value" to CalculatorMath.formatIndianCurrency(total),
                )
            )
        }
        item {
            ResultActionsRow(
                CalculatorMath.formatIndianCurrency(total),
                "Interest: ${CalculatorMath.formatIndianCurrency(interest)} | Total: ${CalculatorMath.formatIndianCurrency(total)}",
                onShowMessage,
            ) { pStr = ""; rStr = ""; yStr = "" }
        }
    }
}

@Composable
private fun ProfitLossPanel(onShowMessage: (String) -> Unit) {
    var cpStr by remember { mutableStateOf("500") }
    var spStr by remember { mutableStateOf("650") }
    var qtyStr by remember { mutableStateOf("1") }
    val cp = cpStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val sp = spStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val qty = qtyStr.toBigDecimalOrNull() ?: BigDecimal.ONE
    val diff = sp.subtract(cp).multiply(qty).setScale(2, RoundingMode.HALF_UP)
    val margin = if (sp > BigDecimal.ZERO) (sp.subtract(cp).toDouble() / sp.toDouble()) * 100.0 else 0.0
    val markup = if (cp > BigDecimal.ZERO) (sp.subtract(cp).toDouble() / cp.toDouble()) * 100.0 else 0.0

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(cpStr, { cpStr = it }, label = { Text("Cost Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(spStr, { spStr = it }, label = { Text("Sell Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item { OutlinedTextField(qtyStr, { qtyStr = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            ResultSummaryCard(
                listOf(
                    (if (diff >= BigDecimal.ZERO) "Net Profit" else "Net Loss") to CalculatorMath.formatIndianCurrency(diff.abs()),
                    "Margin %" to "%.2f%%".format(margin),
                    "Markup %" to "%.2f%%".format(markup),
                )
            )
        }
        item {
            ResultActionsRow(CalculatorMath.formatIndianCurrency(diff), "P&L: ${CalculatorMath.formatIndianCurrency(diff)} | Margin: ${"%.2f".format(margin)}%", onShowMessage) { cpStr = ""; spStr = ""; qtyStr = "1" }
        }
    }
}

@Composable
private fun SalaryCalculatorPanel(onShowMessage: (String) -> Unit) {
    var annualStr by remember { mutableStateOf("600000") }
    var deductionsStr by remember { mutableStateOf("10") }
    val annual = annualStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val dedPct = deductionsStr.toDoubleOrNull() ?: 0.0
    val monthlyGross = annual.divide(BigDecimal(12), 2, RoundingMode.HALF_UP)
    val monthlyDed = monthlyGross.multiply(BigDecimal.valueOf(dedPct / 100.0)).setScale(2, RoundingMode.HALF_UP)
    val monthlyNet = monthlyGross.subtract(monthlyDed).setScale(2, RoundingMode.HALF_UP)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(annualStr, { annualStr = it }, label = { Text("Annual Gross Salary (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(deductionsStr, { deductionsStr = it }, label = { Text("Est. Deductions / Tax (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            ResultSummaryCard(
                listOf(
                    "Monthly Gross" to CalculatorMath.formatIndianCurrency(monthlyGross),
                    "Monthly Deductions" to CalculatorMath.formatIndianCurrency(monthlyDed),
                    "Est. Take-Home / mo" to CalculatorMath.formatIndianCurrency(monthlyNet),
                    "Est. Take-Home / yr" to CalculatorMath.formatIndianCurrency(monthlyNet.multiply(BigDecimal(12))),
                )
            )
        }
        item {
            ResultActionsRow(CalculatorMath.formatIndianCurrency(monthlyNet), "Est. Take-Home: ${CalculatorMath.formatIndianCurrency(monthlyNet)} / month", onShowMessage) { annualStr = ""; deductionsStr = "10" }
        }
    }
}

@Composable
private fun TipAndSplitPanel(isSplitMode: Boolean, onShowMessage: (String) -> Unit) {
    var billStr by remember { mutableStateOf("1200") }
    var tipStr by remember { mutableStateOf("10") }
    var peopleStr by remember { mutableStateOf(if (isSplitMode) "4" else "1") }

    val bill = billStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val tipPct = tipStr.toDoubleOrNull() ?: 0.0
    val people = (peopleStr.toIntOrNull() ?: 1).coerceAtLeast(1)
    val tipAmount = bill.multiply(BigDecimal.valueOf(tipPct / 100.0)).setScale(2, RoundingMode.HALF_UP)
    val total = bill.add(tipAmount)
    val perPerson = total.divide(BigDecimal(people), 2, RoundingMode.HALF_UP)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(billStr, { billStr = it }, label = { Text("Bill Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("0", "5", "10", "15", "20").forEach { pct ->
                    FilterChip(selected = tipStr == pct, onClick = { tipStr = pct }, label = { Text("$pct%") })
                }
            }
        }
        item { OutlinedTextField(peopleStr, { peopleStr = it }, label = { Text("Number of People") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item {
            ResultSummaryCard(
                listOf(
                    "Tip Amount" to CalculatorMath.formatIndianCurrency(tipAmount),
                    "Grand Total" to CalculatorMath.formatIndianCurrency(total),
                    "Per Person ($people)" to CalculatorMath.formatIndianCurrency(perPerson),
                )
            )
        }
        item {
            ResultActionsRow(CalculatorMath.formatIndianCurrency(perPerson), "Bill: ₹$billStr | Tip: $tipStr% | Total: ${CalculatorMath.formatIndianCurrency(total)} | Per person: ${CalculatorMath.formatIndianCurrency(perPerson)}", onShowMessage) { billStr = ""; tipStr = "10"; peopleStr = "1" }
        }
    }
}

@Composable
private fun ResultSummaryCard(rows: List<Pair<String, String>>) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            rows.forEachIndexed { idx, (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        value,
                        style = if (idx == rows.lastIndex) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == rows.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (idx < rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun ResultActionsRow(
    copyText: String,
    shareText: String,
    onShowMessage: (String) -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                copyToClipboard(context, "Quickora Result", copyText)
                onShowMessage("Copied: $copyText")
            },
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy")
        }
        OutlinedButton(
            onClick = { ExportHelper.shareText(context, shareText) },
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share")
        }
        TextButton(onClick = onReset) { Text("Reset") }
    }
}
