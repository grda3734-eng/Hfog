package com.example.engine

import kotlin.math.abs
import kotlin.math.pow

data class LoanResult(
    val monthlyPayment: Double,
    val totalPayment: Double,
    val totalInterest: Double,
    val principalRatioPercent: Double,
)

data class AmortizationRow(
    val month: Int,
    val payment: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val remainingBalance: Double,
)

data class CompoundInterestResult(
    val futureValue: Double,
    val totalPrincipal: Double,
    val totalInterest: Double,
)

data class SimpleDate(val year: Int, val month: Int, val day: Int)

data class DateDiffResult(
    val totalDays: Long,
    val years: Int,
    val months: Int,
    val days: Int,
    val totalWeeks: Double,
    val totalHours: Long,
)

object FinancialDateEngine {

    fun calculateLoan(principal: Double, annualRatePercent: Double, months: Int): LoanResult? {
        if (principal <= 0.0 || annualRatePercent < 0.0 || months <= 0) return null
        val monthlyPayment = if (annualRatePercent == 0.0) {
            principal / months
        } else {
            val r = (annualRatePercent / 100.0) / 12.0
            val factor = (1.0 + r).pow(months.toDouble())
            principal * (r * factor) / (factor - 1.0)
        }
        val totalPayment = monthlyPayment * months
        val totalInterest = totalPayment - principal
        val principalRatio = (principal / totalPayment) * 100.0
        return LoanResult(
            monthlyPayment = ScientificEngine.cleanFloatingNoise(monthlyPayment),
            totalPayment = ScientificEngine.cleanFloatingNoise(totalPayment),
            totalInterest = ScientificEngine.cleanFloatingNoise(totalInterest),
            principalRatioPercent = ScientificEngine.cleanFloatingNoise(principalRatio),
        )
    }

    fun calculateAmortizationSchedule(
        principal: Double,
        annualRatePercent: Double,
        months: Int,
    ): List<AmortizationRow> {
        val summary = calculateLoan(principal, annualRatePercent, months) ?: return emptyList()
        val monthlyRate = (annualRatePercent / 100.0) / 12.0
        val payment = summary.monthlyPayment
        var balance = principal
        val rows = ArrayList<AmortizationRow>(months.coerceAtMost(600))
        for (m in 1..months.coerceAtMost(600)) {
            val interest = ScientificEngine.cleanFloatingNoise(balance * monthlyRate)
            val princ = ScientificEngine.cleanFloatingNoise((payment - interest).coerceAtMost(balance))
            balance = ScientificEngine.cleanFloatingNoise((balance - princ).coerceAtLeast(0.0))
            rows.add(
                AmortizationRow(
                    month = m,
                    payment = payment,
                    principalPaid = princ,
                    interestPaid = interest,
                    remainingBalance = balance,
                )
            )
        }
        return rows
    }

    fun calculateCompoundInterest(
        initialPrincipal: Double,
        annualRatePercent: Double,
        years: Double,
        compoundsPerYear: Int,
        monthlyContribution: Double = 0.0,
    ): CompoundInterestResult? {
        if (initialPrincipal < 0.0 || annualRatePercent < 0.0 || years < 0.0 || compoundsPerYear <= 0) return null
        val r = annualRatePercent / 100.0
        val fvPrincipal = if (r == 0.0) {
            initialPrincipal
        } else {
            initialPrincipal * (1.0 + r / compoundsPerYear).pow(compoundsPerYear * years)
        }
        val totalMonths = (years * 12.0).toInt()
        val monthlyRate = r / 12.0
        val fvContrib = if (monthlyContribution == 0.0 || totalMonths == 0) {
            0.0
        } else if (monthlyRate == 0.0) {
            monthlyContribution * totalMonths
        } else {
            monthlyContribution * (((1.0 + monthlyRate).pow(totalMonths.toDouble()) - 1.0) / monthlyRate)
        }
        val futureValue = fvPrincipal + fvContrib
        val totalPrincipal = initialPrincipal + monthlyContribution * totalMonths
        val totalInterest = futureValue - totalPrincipal
        return CompoundInterestResult(
            futureValue = ScientificEngine.cleanFloatingNoise(futureValue),
            totalPrincipal = ScientificEngine.cleanFloatingNoise(totalPrincipal),
            totalInterest = ScientificEngine.cleanFloatingNoise(totalInterest),
        )
    }

    // --- Deterministic Gregorian & Jalali (Shamsi) Calendar Calculations ---

    fun gregorianToJdn(y: Int, m: Int, d: Int): Long {
        val a = (14 - m) / 12
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        return d.toLong() + (153 * mm + 2) / 5 + 365L * yy + yy / 4 - yy / 100 + yy / 400 - 32045
    }

    fun jdnToGregorian(jdn: Long): SimpleDate {
        val a = jdn + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (146097 * b) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = (e - (153 * m + 2) / 5 + 1).toInt()
        val month = (m + 3 - 12 * (m / 10)).toInt()
        val year = (100 * b + d - 4800 + (m / 10)).toInt()
        return SimpleDate(year, month, day)
    }

    fun isJalaliLeap(jy: Int): Boolean {
        val breaks = intArrayOf(-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178)
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): SimpleDate {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30 + 186)
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days--
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return SimpleDate(gy, gm, gd)
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): SimpleDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return SimpleDate(jy, jm, jd)
    }

    fun isValidGregorian(y: Int, m: Int, d: Int): Boolean {
        if (y !in 1..9999 || m !in 1..12 || d < 1) return false
        val isLeap = (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0)
        val maxD = when (m) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeap) 29 else 28
            else -> 30
        }
        return d <= maxD
    }

    fun isValidJalali(y: Int, m: Int, d: Int): Boolean {
        if (y !in 1..3178 || m !in 1..12 || d < 1) return false
        val maxD = when {
            m <= 6 -> 31
            m <= 11 -> 30
            isJalaliLeap(y) -> 30
            else -> 29
        }
        return d <= maxD
    }

    fun dateDifferenceGregorian(d1: SimpleDate, d2: SimpleDate): DateDiffResult? {
        if (!isValidGregorian(d1.year, d1.month, d1.day) || !isValidGregorian(d2.year, d2.month, d2.day)) return null
        val j1 = gregorianToJdn(d1.year, d1.month, d1.day)
        val j2 = gregorianToJdn(d2.year, d2.month, d2.day)
        val totalDays = abs(j2 - j1)
        val start = if (j1 <= j2) d1 else d2
        val end = if (j1 <= j2) d2 else d1

        var years = end.year - start.year
        var months = end.month - start.month
        var days = end.day - start.day
        if (days < 0) {
            months--
            val prevMonth = if (end.month == 1) 12 else end.month - 1
            val prevYear = if (end.month == 1) end.year - 1 else end.year
            val isLeap = (prevYear % 4 == 0 && prevYear % 100 != 0) || (prevYear % 400 == 0)
            val daysInPrevMonth = when (prevMonth) {
                1, 3, 5, 7, 8, 10, 12 -> 31
                4, 6, 9, 11 -> 30
                2 -> if (isLeap) 29 else 28
                else -> 30
            }
            days += daysInPrevMonth
        }
        if (months < 0) {
            years--
            months += 12
        }
        return DateDiffResult(
            totalDays = totalDays,
            years = years,
            months = months,
            days = days,
            totalWeeks = totalDays / 7.0,
            totalHours = totalDays * 24L,
        )
    }
}
