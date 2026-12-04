package com.example.engine

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

data class StatisticsSummary(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val median: Double,
    val modes: List<Double>,
    val min: Double,
    val max: Double,
    val range: Double,
    val sampleVariance: Double,
    val populationVariance: Double,
    val sampleStdDev: Double,
    val populationStdDev: Double,
    val geometricMean: Double?,
    val harmonicMean: Double?,
    val q1: Double,
    val q3: Double,
    val iqr: Double,
    val skewness: Double?,
    val sortedValues: List<Double>,
    val histogramCounts: List<Int>,
)

object StatisticsEngine {

    fun parseDataset(raw: String): List<Double> {
        val normalized = raw
            .replace('،', ',')
            .replace('؛', ';')
            .replace('٫', '.')
        return normalized.split(Regex("[,;\\s\\n]+"))
            .mapNotNull { token ->
                val trimmed = token.trim()
                if (trimmed.isEmpty()) null else convertPersianDigits(trimmed).toDoubleOrNull()
            }
    }

    private fun convertPersianDigits(s: String): String {
        val p = "۰۱۲۳۴۵۶۷۸۹"
        val a = "٠١٢٣٤٥٦٧٨٩"
        return buildString(s.length) {
            for (c in s) {
                val pi = p.indexOf(c)
                val ai = a.indexOf(c)
                when {
                    pi >= 0 -> append(('0'.code + pi).toChar())
                    ai >= 0 -> append(('0'.code + ai).toChar())
                    else -> append(c)
                }
            }
        }
    }

    fun analyze(values: List<Double>): StatisticsSummary? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val minVal = sorted.first()
        val maxVal = sorted.last()
        val range = maxVal - minVal
        val median = percentile(sorted, 50.0)
        val q1 = percentile(sorted, 25.0)
        val q3 = percentile(sorted, 75.0)
        val iqr = q3 - q1

        val freq = mutableMapOf<Double, Int>()
        for (v in sorted) freq[v] = (freq[v] ?: 0) + 1
        val maxFreq = freq.values.maxOrNull() ?: 1
        val modes = if (maxFreq > 1) freq.filterValues { it == maxFreq }.keys.sorted() else emptyList()

        val sumSqDiff = sorted.sumOf { (it - mean) * (it - mean) }
        val popVar = sumSqDiff / n
        val sampleVar = if (n > 1) sumSqDiff / (n - 1) else 0.0
        val popStd = sqrt(popVar)
        val sampleStd = sqrt(sampleVar)

        val geomMean = if (sorted.all { it > 0.0 }) {
            exp(sorted.sumOf { ln(it) } / n)
        } else null

        val harmMean = if (sorted.all { it != 0.0 }) {
            val denom = sorted.sumOf { 1.0 / it }
            if (denom != 0.0) n / denom else null
        } else null

        val skewness = if (n >= 3 && sampleStd > 1e-12) {
            val m3 = sorted.sumOf { ((it - mean) / sampleStd).pow(3.0) }
            (n.toDouble() / ((n - 1.0) * (n - 2.0))) * m3
        } else null

        // Histogram (up to 8 bins)
        val binCount = minOf(8, maxOf(1, n))
        val bins = IntArray(binCount)
        if (range == 0.0) {
            bins[0] = n
        } else {
            for (v in sorted) {
                val idx = (((v - minVal) / range) * binCount).toInt().coerceIn(0, binCount - 1)
                bins[idx]++
            }
        }

        return StatisticsSummary(
            count = n,
            sum = ScientificEngine.cleanFloatingNoise(sum),
            mean = ScientificEngine.cleanFloatingNoise(mean),
            median = ScientificEngine.cleanFloatingNoise(median),
            modes = modes,
            min = minVal,
            max = maxVal,
            range = ScientificEngine.cleanFloatingNoise(range),
            sampleVariance = ScientificEngine.cleanFloatingNoise(sampleVar),
            populationVariance = ScientificEngine.cleanFloatingNoise(popVar),
            sampleStdDev = ScientificEngine.cleanFloatingNoise(sampleStd),
            populationStdDev = ScientificEngine.cleanFloatingNoise(popStd),
            geometricMean = geomMean?.let { ScientificEngine.cleanFloatingNoise(it) },
            harmonicMean = harmMean?.let { ScientificEngine.cleanFloatingNoise(it) },
            q1 = ScientificEngine.cleanFloatingNoise(q1),
            q3 = ScientificEngine.cleanFloatingNoise(q3),
            iqr = ScientificEngine.cleanFloatingNoise(iqr),
            skewness = skewness?.let { ScientificEngine.cleanFloatingNoise(it) },
            sortedValues = sorted,
            histogramCounts = bins.toList(),
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted[0]
        val rank = (p / 100.0) * (sorted.size - 1)
        val lo = rank.toInt()
        val hi = minOf(lo + 1, sorted.size - 1)
        val frac = rank - lo
        return sorted[lo] + frac * (sorted[hi] - sorted[lo])
    }
}
