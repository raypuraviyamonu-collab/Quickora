package com.example.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class GstResult(
    val taxableValue: BigDecimal,
    val gstAmount: BigDecimal,
    val cgstAmount: BigDecimal,
    val sgstAmount: BigDecimal,
    val igstAmount: BigDecimal,
    val totalAmount: BigDecimal,
)

data class EmiScheduleRow(
    val month: Int,
    val emi: BigDecimal,
    val principalPaid: BigDecimal,
    val interestPaid: BigDecimal,
    val balanceRemaining: BigDecimal,
)

data class EmiResult(
    val monthlyEmi: BigDecimal,
    val totalInterest: BigDecimal,
    val totalRepayment: BigDecimal,
    val schedule: List<EmiScheduleRow>,
)

data class AgeResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val daysToNextBirthday: Long,
)

object CalculatorMath {
    private val mc = MathContext(16, RoundingMode.HALF_UP)

    fun formatIndianCurrency(value: BigDecimal, symbol: String = "₹"): String {
        val scaled = value.setScale(2, RoundingMode.HALF_UP)
        val negative = scaled < BigDecimal.ZERO
        val abs = scaled.abs()
        val parts = abs.toPlainString().split(".")
        val intPart = parts[0]
        val fracPart = parts.getOrElse(1) { "00" }.padEnd(2, '0').take(2)
        val formattedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val last3 = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            "$groupedRest,$last3"
        }
        return "${if (negative) "-" else ""}$symbol$formattedInt.$fracPart"
    }

    fun formatNumber(value: Double, maxDecimals: Int = 6): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val pattern = "#,##0." + "#".repeat(maxDecimals.coerceAtLeast(1))
        return DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(value)
    }

    fun evaluateBasicOrScientific(expression: String, useDegrees: Boolean = true): Double {
        val cleaned = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", Math.PI.toString())
            .replace("e", Math.E.toString())
            .replace(" ", "")
        require(cleaned.isNotBlank()) { "Enter an expression" }
        return ExpressionParser(cleaned, useDegrees).parse()
    }

    private class ExpressionParser(private val s: String, private val useDegrees: Boolean) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            pos++
            ch = if (pos < s.length) s[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < s.length) throw IllegalArgumentException("Unexpected character: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Cannot divide by zero")
                        x / d
                    }
                    eat('%'.code) -> x / 100.0
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = s.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code || ch == '√'.code) {
                if (eat('√'.code)) {
                    x = sqrt(parseFactor())
                } else {
                    while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                    val func = s.substring(startPos, pos).lowercase()
                    x = parseFactor()
                    val angle = if (useDegrees) Math.toRadians(x) else x
                    x = when (func) {
                        "sqrt" -> sqrt(x)
                        "sin" -> sin(angle)
                        "cos" -> cos(angle)
                        "tan" -> tan(angle)
                        "log" -> log10(x)
                        "ln" -> ln(x)
                        "abs" -> kotlin.math.abs(x)
                        else -> throw IllegalArgumentException("Unknown function: $func")
                    }
                }
            } else {
                throw IllegalArgumentException("Invalid expression")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            if (eat('!'.code)) {
                val n = x.toInt()
                require(n in 0..20) { "Factorial supports 0..20" }
                var acc = 1.0
                for (i in 2..n) acc *= i
                x = acc
            }
            return x
        }
    }

    fun calculateGst(amount: BigDecimal, ratePercent: BigDecimal, inclusive: Boolean): GstResult {
        val hundred = BigDecimal(100)
        val taxable: BigDecimal
        val gst: BigDecimal
        val total: BigDecimal
        if (inclusive) {
            total = amount.setScale(2, RoundingMode.HALF_UP)
            taxable = amount.multiply(hundred, mc)
                .divide(hundred.add(ratePercent), mc)
                .setScale(2, RoundingMode.HALF_UP)
            gst = total.subtract(taxable).setScale(2, RoundingMode.HALF_UP)
        } else {
            taxable = amount.setScale(2, RoundingMode.HALF_UP)
            gst = amount.multiply(ratePercent, mc)
                .divide(hundred, mc)
                .setScale(2, RoundingMode.HALF_UP)
            total = taxable.add(gst).setScale(2, RoundingMode.HALF_UP)
        }
        val halfGst = gst.divide(BigDecimal(2), 2, RoundingMode.HALF_UP)
        return GstResult(
            taxableValue = taxable,
            gstAmount = gst,
            cgstAmount = halfGst,
            sgstAmount = gst.subtract(halfGst),
            igstAmount = gst,
            totalAmount = total,
        )
    }

    fun calculateEmi(principal: BigDecimal, annualRatePercent: BigDecimal, tenureMonths: Int): EmiResult {
        require(principal > BigDecimal.ZERO && tenureMonths > 0) { "Enter valid loan amount and tenure" }
        val monthlyRate = annualRatePercent.toDouble() / 12.0 / 100.0
        val pDouble = principal.toDouble()
        val emiDouble = if (monthlyRate == 0.0) {
            pDouble / tenureMonths
        } else {
            val factor = (1.0 + monthlyRate).pow(tenureMonths)
            pDouble * monthlyRate * factor / (factor - 1.0)
        }
        val emi = BigDecimal.valueOf(emiDouble).setScale(2, RoundingMode.HALF_UP)
        val schedule = mutableListOf<EmiScheduleRow>()
        var balance = principal.setScale(2, RoundingMode.HALF_UP)
        var totalInterest = BigDecimal.ZERO

        for (month in 1..tenureMonths.coerceAtMost(360)) {
            val interest = balance.multiply(BigDecimal.valueOf(monthlyRate), mc).setScale(2, RoundingMode.HALF_UP)
            var principalPaid = emi.subtract(interest)
            if (month == tenureMonths || principalPaid > balance) {
                principalPaid = balance
            }
            balance = (balance.subtract(principalPaid)).coerceAtLeast(BigDecimal.ZERO)
            totalInterest = totalInterest.add(interest)
            schedule.add(
                EmiScheduleRow(
                    month = month,
                    emi = principalPaid.add(interest),
                    principalPaid = principalPaid,
                    interestPaid = interest,
                    balanceRemaining = balance,
                )
            )
        }
        val totalRepayment = principal.setScale(2, RoundingMode.HALF_UP).add(totalInterest)
        return EmiResult(emi, totalInterest, totalRepayment, schedule)
    }

    fun calculateSimpleInterest(principal: BigDecimal, ratePercent: BigDecimal, years: BigDecimal): Pair<BigDecimal, BigDecimal> {
        val interest = principal.multiply(ratePercent, mc)
            .multiply(years, mc)
            .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        return interest to principal.setScale(2, RoundingMode.HALF_UP).add(interest)
    }

    fun calculateCompoundInterest(
        principal: BigDecimal,
        ratePercent: BigDecimal,
        years: Double,
        compoundsPerYear: Int,
    ): Pair<BigDecimal, BigDecimal> {
        val r = ratePercent.toDouble() / 100.0
        val amountDouble = principal.toDouble() * (1.0 + r / compoundsPerYear).pow(compoundsPerYear * years)
        val total = BigDecimal.valueOf(amountDouble).setScale(2, RoundingMode.HALF_UP)
        val interest = total.subtract(principal.setScale(2, RoundingMode.HALF_UP))
        return interest to total
    }

    fun calculateAge(birthYear: Int, birthMonth1To12: Int, birthDay: Int): AgeResult {
        val now = Calendar.getInstance()
        val dob = Calendar.getInstance().apply {
            set(birthYear, birthMonth1To12 - 1, birthDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        require(!dob.after(now)) { "Birth date cannot be in the future" }

        var years = now.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        var months = now.get(Calendar.MONTH) - dob.get(Calendar.MONTH)
        var days = now.get(Calendar.DAY_OF_MONTH) - dob.get(Calendar.DAY_OF_MONTH)

        if (days < 0) {
            months--
            val prevMonth = (now.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
            days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) {
            years--
            months += 12
        }

        val todayMidnight = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val totalDays = ((todayMidnight.timeInMillis - dob.timeInMillis) / 86_400_000L).coerceAtLeast(0L)

        val nextBirthday = Calendar.getInstance().apply {
            set(todayMidnight.get(Calendar.YEAR), birthMonth1To12 - 1, birthDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(todayMidnight)) add(Calendar.YEAR, 1)
        }
        val daysToNext = ((nextBirthday.timeInMillis - todayMidnight.timeInMillis) / 86_400_000L).coerceAtLeast(0L)

        return AgeResult(years, months, days, totalDays, daysToNext)
    }

    fun calculateDateDiffDays(y1: Int, m1: Int, d1: Int, y2: Int, m2: Int, d2: Int): Long {
        val c1 = Calendar.getInstance().apply {
            set(y1, m1 - 1, d1, 0, 0, 0); set(Calendar.MILLISECOND, 0)
        }
        val c2 = Calendar.getInstance().apply {
            set(y2, m2 - 1, d2, 0, 0, 0); set(Calendar.MILLISECOND, 0)
        }
        return kotlin.math.abs((c2.timeInMillis - c1.timeInMillis) / 86_400_000L)
    }
}
