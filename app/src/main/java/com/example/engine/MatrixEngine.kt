package com.example.engine

import kotlin.math.abs
import kotlin.math.sqrt

data class MatrixStepResult(
    val matrix: List<List<Double>>? = null,
    val scalarValue: Double? = null,
    val steps: List<String> = emptyList(),
)

object MatrixEngine {

    private fun fmt(v: Double): String = ScientificEngine.formatNumber(ScientificEngine.cleanFloatingNoise(v), 4, false)

    fun add(a: List<List<Double>>, b: List<List<Double>>): List<List<Double>> =
        List(a.size) { r -> List(a[r].size) { c -> ScientificEngine.cleanFloatingNoise(a[r][c] + b[r][c]) } }

    fun subtract(a: List<List<Double>>, b: List<List<Double>>): List<List<Double>> =
        List(a.size) { r -> List(a[r].size) { c -> ScientificEngine.cleanFloatingNoise(a[r][c] - b[r][c]) } }

    fun scalarMultiply(a: List<List<Double>>, k: Double): List<List<Double>> =
        List(a.size) { r -> List(a[r].size) { c -> ScientificEngine.cleanFloatingNoise(a[r][c] * k) } }

    fun multiply(a: List<List<Double>>, b: List<List<Double>>): List<List<Double>> {
        val rows = a.size
        val cols = b[0].size
        val inner = b.size
        return List(rows) { r ->
            List(cols) { c ->
                var sum = 0.0
                for (k in 0 until inner) sum += a[r][k] * b[k][c]
                ScientificEngine.cleanFloatingNoise(sum)
            }
        }
    }

    fun transpose(a: List<List<Double>>): List<List<Double>> {
        val rows = a.size
        val cols = a[0].size
        return List(cols) { c -> List(rows) { r -> a[r][c] } }
    }

    fun trace(a: List<List<Double>>): Double {
        var sum = 0.0
        for (i in a.indices) sum += a[i][i]
        return ScientificEngine.cleanFloatingNoise(sum)
    }

    fun determinant(a: List<List<Double>>): Double? = determinantWithSteps(a).scalarValue

    fun determinantWithSteps(a: List<List<Double>>): MatrixStepResult {
        val n = a.size
        if (n == 0 || a[0].size != n) return MatrixStepResult()
        val m = Array(n) { r -> DoubleArray(n) { c -> a[r][c] } }
        val steps = mutableListOf<String>()
        var det = 1.0
        val pivots = mutableListOf<Double>()
        var signFlip = 1
        for (i in 0 until n) {
            var pivot = i
            for (r in i + 1 until n) {
                if (abs(m[r][i]) > abs(m[pivot][i])) pivot = r
            }
            if (abs(m[pivot][i]) < 1e-12) {
                steps.add("Pivot(${i + 1},${i + 1}) = 0  ⇒  det(A) = 0")
                return MatrixStepResult(scalarValue = 0.0, steps = steps)
            }
            if (pivot != i) {
                val tmp = m[i]; m[i] = m[pivot]; m[pivot] = tmp
                det = -det
                signFlip = -signFlip
                steps.add("R${i + 1} ↔ R${pivot + 1} (sign × -1)")
            }
            pivots.add(m[i][i])
            det *= m[i][i]
            for (r in i + 1 until n) {
                val factor = m[r][i] / m[i][i]
                if (abs(factor) > 1e-11) {
                    for (c in i until n) m[r][c] -= factor * m[i][c]
                    steps.add("R${r + 1} ← R${r + 1} - (${fmt(factor)})·R${i + 1}")
                }
            }
        }
        val cleanDet = ScientificEngine.cleanFloatingNoise(det)
        val signPrefix = if (signFlip < 0) "-1 × " else ""
        steps.add("det(A) = $signPrefix${pivots.joinToString(" × ") { fmt(it) }} = ${fmt(cleanDet)}")
        return MatrixStepResult(scalarValue = cleanDet, steps = steps)
    }

    fun inverse(a: List<List<Double>>): List<List<Double>>? = inverseWithSteps(a).matrix

    fun inverseWithSteps(a: List<List<Double>>): MatrixStepResult {
        val n = a.size
        if (n == 0 || a[0].size != n) return MatrixStepResult()
        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c ->
                when {
                    c < n -> a[r][c]
                    c - n == r -> 1.0
                    else -> 0.0
                }
            }
        }
        val steps = mutableListOf("Setup [A | I]")
        for (i in 0 until n) {
            var pivot = i
            for (r in i + 1 until n) {
                if (abs(aug[r][i]) > abs(aug[pivot][i])) pivot = r
            }
            if (abs(aug[pivot][i]) < 1e-12) {
                steps.add("Pivot(${i + 1},${i + 1}) = 0  ⇒  Singular Matrix")
                return MatrixStepResult(matrix = null, steps = steps)
            }
            if (pivot != i) {
                val tmp = aug[i]; aug[i] = aug[pivot]; aug[pivot] = tmp
                steps.add("R${i + 1} ↔ R${pivot + 1}")
            }
            val div = aug[i][i]
            if (abs(div - 1.0) > 1e-9) {
                for (c in 0 until 2 * n) aug[i][c] /= div
                steps.add("R${i + 1} ← R${i + 1} / ${fmt(div)}")
            }
            for (r in 0 until n) {
                if (r != i && abs(aug[r][i]) > 1e-11) {
                    val factor = aug[r][i]
                    for (c in 0 until 2 * n) aug[r][c] -= factor * aug[i][c]
                    steps.add("R${r + 1} ← R${r + 1} - (${fmt(factor)})·R${i + 1}")
                }
            }
        }
        val inv = List(n) { r -> List(n) { c -> ScientificEngine.cleanFloatingNoise(aug[r][n + c]) } }
        steps.add("Result [I | A⁻¹] complete.")
        return MatrixStepResult(matrix = inv, steps = steps)
    }

    fun rank(a: List<List<Double>>): Int {
        val rows = a.size
        val cols = a[0].size
        val m = Array(rows) { r -> DoubleArray(cols) { c -> a[r][c] } }
        var rnk = 0
        for (col in 0 until cols) {
            if (rnk >= rows) break
            var pivot = rnk
            for (r in rnk + 1 until rows) {
                if (abs(m[r][col]) > abs(m[pivot][col])) pivot = r
            }
            if (abs(m[pivot][col]) < 1e-10) continue
            val tmp = m[rnk]; m[rnk] = m[pivot]; m[pivot] = tmp
            val div = m[rnk][col]
            for (c in col until cols) m[rnk][c] /= div
            for (r in 0 until rows) {
                if (r != rnk) {
                    val factor = m[r][col]
                    for (c in col until cols) m[r][c] -= factor * m[rnk][c]
                }
            }
            rnk++
        }
        return rnk
    }

    fun eigenvalues2x2(a: List<List<Double>>): List<ComplexNumber>? {
        if (a.size != 2 || a[0].size != 2) return null
        val tr = a[0][0] + a[1][1]
        val det = a[0][0] * a[1][1] - a[0][1] * a[1][0]
        val disc = tr * tr - 4.0 * det
        return if (disc >= 0) {
            val s = sqrt(disc)
            listOf(ComplexNumber((tr + s) / 2.0, 0.0), ComplexNumber((tr - s) / 2.0, 0.0))
        } else {
            val s = sqrt(-disc)
            listOf(ComplexNumber(tr / 2.0, s / 2.0), ComplexNumber(tr / 2.0, -s / 2.0))
        }
    }
}
