package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.sqrt

data class ComplexNumber(val real: Double, val imag: Double) {
    fun formatted(precision: Int = 6): String {
        val r = ScientificEngine.cleanFloatingNoise(real)
        val i = ScientificEngine.cleanFloatingNoise(imag)
        return when {
            abs(i) < 1e-12 -> ScientificEngine.formatNumber(r, precision, false)
            abs(r) < 1e-12 -> {
                val iStr = ScientificEngine.formatNumber(i, precision, false)
                when (iStr) {
                    "1" -> "i"
                    "-1" -> "-i"
                    else -> "${iStr}i"
                }
            }
            else -> {
                val rStr = ScientificEngine.formatNumber(r, precision, false)
                val absI = ScientificEngine.formatNumber(abs(i), precision, false)
                val sign = if (i >= 0) "+" else "-"
                val imagUnit = if (absI == "1") "i" else "${absI}i"
                "$rStr $sign $imagUnit"
            }
        }
    }
}

sealed interface PolynomialSolution {
    val steps: List<String>

    data class Linear(val x: Double, override val steps: List<String> = emptyList()) : PolynomialSolution

    data class Quadratic(
        val discriminant: Double,
        val roots: List<ComplexNumber>,
        val vertexX: Double,
        val vertexY: Double,
        val isComplex: Boolean,
        override val steps: List<String> = emptyList(),
    ) : PolynomialSolution

    data class Cubic(
        val discriminant: Double,
        val roots: List<ComplexNumber>,
        override val steps: List<String> = emptyList(),
    ) : PolynomialSolution

    data class Degenerate(
        val isInfinite: Boolean,
        override val steps: List<String> = emptyList(),
    ) : PolynomialSolution
}

sealed interface LinearSystemSolution {
    val steps: List<String>

    data class Unique(
        val values: List<Double>,
        val determinant: Double,
        override val steps: List<String> = emptyList(),
    ) : LinearSystemSolution

    data class InfiniteSolutions(
        val determinant: Double,
        override val steps: List<String> = emptyList(),
    ) : LinearSystemSolution

    data class NoSolution(
        val determinant: Double,
        override val steps: List<String> = emptyList(),
    ) : LinearSystemSolution
}

object EquationSolverEngine {

    private fun fmt(v: Double): String = ScientificEngine.formatNumber(v, 5, false)

    fun solveLinear(a: Double, b: Double): PolynomialSolution {
        val steps = mutableListOf("${fmt(a)}x + (${fmt(b)}) = 0")
        if (abs(a) < 1e-14) {
            return if (abs(b) < 1e-14) {
                steps.add("0 = 0  (∀x ∈ ℝ)")
                PolynomialSolution.Degenerate(isInfinite = true, steps = steps)
            } else {
                steps.add("${fmt(b)} = 0  (⊥)")
                PolynomialSolution.Degenerate(isInfinite = false, steps = steps)
            }
        }
        val x = ScientificEngine.cleanFloatingNoise(-b / a)
        steps.add("${fmt(a)}x = ${fmt(-b)}")
        steps.add("x = ${fmt(-b)} / ${fmt(a)} = ${fmt(x)}")
        return PolynomialSolution.Linear(x, steps)
    }

    fun solveQuadratic(a: Double, b: Double, c: Double): PolynomialSolution {
        if (abs(a) < 1e-14) return solveLinear(b, c)
        val steps = mutableListOf<String>()
        steps.add("${fmt(a)}x² + (${fmt(b)})x + (${fmt(c)}) = 0")
        val delta = b * b - 4.0 * a * c
        steps.add("Δ = b² - 4ac = (${fmt(b)})² - 4(${fmt(a)})(${fmt(c)}) = ${fmt(delta)}")
        val vertexX = -b / (2.0 * a)
        val vertexY = a * vertexX * vertexX + b * vertexX + c

        return if (delta > 1e-12) {
            val sqrtD = sqrt(delta)
            val x1 = (-b + sqrtD) / (2.0 * a)
            val x2 = (-b - sqrtD) / (2.0 * a)
            steps.add("√Δ = ${fmt(sqrtD)}")
            steps.add("x₁ = (${fmt(-b)} + ${fmt(sqrtD)}) / ${fmt(2 * a)} = ${fmt(x1)}")
            steps.add("x₂ = (${fmt(-b)} - ${fmt(sqrtD)}) / ${fmt(2 * a)} = ${fmt(x2)}")
            steps.add("Vertex = (${fmt(vertexX)}, ${fmt(vertexY)})")
            PolynomialSolution.Quadratic(
                discriminant = ScientificEngine.cleanFloatingNoise(delta),
                roots = listOf(ComplexNumber(x1, 0.0), ComplexNumber(x2, 0.0)),
                vertexX = ScientificEngine.cleanFloatingNoise(vertexX),
                vertexY = ScientificEngine.cleanFloatingNoise(vertexY),
                isComplex = false,
                steps = steps,
            )
        } else if (abs(delta) <= 1e-12) {
            val x = -b / (2.0 * a)
            steps.add("Δ = 0  ⇒  x₁ = x₂ = -b / (2a) = ${fmt(x)}")
            steps.add("Vertex = (${fmt(vertexX)}, ${fmt(vertexY)})")
            PolynomialSolution.Quadratic(
                discriminant = 0.0,
                roots = listOf(ComplexNumber(x, 0.0)),
                vertexX = ScientificEngine.cleanFloatingNoise(vertexX),
                vertexY = ScientificEngine.cleanFloatingNoise(vertexY),
                isComplex = false,
                steps = steps,
            )
        } else {
            val real = -b / (2.0 * a)
            val imag = sqrt(-delta) / (2.0 * a)
            val r1 = ComplexNumber(real, imag)
            val r2 = ComplexNumber(real, -imag)
            steps.add("Δ < 0  ⇒  √Δ = ${fmt(sqrt(-delta))}i")
            steps.add("x₁ = ${r1.formatted(5)}")
            steps.add("x₂ = ${r2.formatted(5)}")
            PolynomialSolution.Quadratic(
                discriminant = ScientificEngine.cleanFloatingNoise(delta),
                roots = listOf(r1, r2),
                vertexX = ScientificEngine.cleanFloatingNoise(vertexX),
                vertexY = ScientificEngine.cleanFloatingNoise(vertexY),
                isComplex = true,
                steps = steps,
            )
        }
    }

    fun solveCubic(a: Double, b: Double, c: Double, d: Double): PolynomialSolution {
        if (abs(a) < 1e-14) return solveQuadratic(b, c, d)
        val p = b / a
        val q = c / a
        val r = d / a
        val shift = p / 3.0
        val bigA = q - (p * p) / 3.0
        val bigB = (2.0 * p * p * p) / 27.0 - (p * q) / 3.0 + r
        val disc = (bigB * bigB) / 4.0 + (bigA * bigA * bigA) / 27.0

        val steps = mutableListOf(
            "x³ + (${fmt(p)})x² + (${fmt(q)})x + (${fmt(r)}) = 0",
            "x = t - ${fmt(shift)}  ⇒  t³ + (${fmt(bigA)})t + (${fmt(bigB)}) = 0",
            "Δ_dep = (B/2)² + (A/3)³ = ${fmt(disc)}",
        )

        val roots = if (disc > 1e-12) {
            val sqrtDisc = sqrt(disc)
            val u = cbrt(-bigB / 2.0 + sqrtDisc)
            val v = cbrt(-bigB / 2.0 - sqrtDisc)
            val t1 = u + v
            val realPart = -(u + v) / 2.0 - shift
            val imagPart = (u - v) * sqrt(3.0) / 2.0
            listOf(
                ComplexNumber(t1 - shift, 0.0),
                ComplexNumber(realPart, imagPart),
                ComplexNumber(realPart, -imagPart),
            )
        } else if (abs(disc) <= 1e-12) {
            if (abs(bigA) < 1e-12 && abs(bigB) < 1e-12) {
                val root = -shift
                listOf(ComplexNumber(root, 0.0), ComplexNumber(root, 0.0), ComplexNumber(root, 0.0))
            } else {
                val t1 = 3.0 * bigB / bigA
                val t2 = -3.0 * bigB / (2.0 * bigA)
                listOf(
                    ComplexNumber(t1 - shift, 0.0),
                    ComplexNumber(t2 - shift, 0.0),
                    ComplexNumber(t2 - shift, 0.0),
                )
            }
        } else {
            val rho = sqrt(-bigA * bigA * bigA / 27.0)
            val cosArg = (-bigB / (2.0 * rho)).coerceIn(-1.0, 1.0)
            val theta = acos(cosArg)
            val factor = 2.0 * sqrt(-bigA / 3.0)
            listOf(
                ComplexNumber(factor * cos(theta / 3.0) - shift, 0.0),
                ComplexNumber(factor * cos((theta + 2.0 * PI) / 3.0) - shift, 0.0),
                ComplexNumber(factor * cos((theta + 4.0 * PI) / 3.0) - shift, 0.0),
            )
        }
        roots.forEachIndexed { idx, root ->
            steps.add("x${idx + 1} = ${root.formatted(5)}")
        }
        return PolynomialSolution.Cubic(
            discriminant = ScientificEngine.cleanFloatingNoise(-4.0 * bigA * bigA * bigA - 27.0 * bigB * bigB),
            roots = roots,
            steps = steps,
        )
    }

    fun solveLinearSystem(matrixA: List<List<Double>>, vectorB: List<Double>): LinearSystemSolution {
        val n = matrixA.size
        val det = MatrixEngine.determinant(matrixA) ?: 0.0
        val aug = Array(n) { r ->
            DoubleArray(n + 1) { c ->
                if (c < n) matrixA[r][c] else vectorB[r]
            }
        }
        val steps = mutableListOf("det(A) = ${fmt(det)}")
        steps.add("[A | B]₀:\n" + formatAugmented(aug, n))

        var rankA = 0
        for (col in 0 until n) {
            var pivotRow = rankA
            var maxVal = abs(aug[rankA][col])
            for (r in rankA + 1 until n) {
                if (abs(aug[r][col]) > maxVal) {
                    maxVal = abs(aug[r][col])
                    pivotRow = r
                }
            }
            if (maxVal < 1e-11) continue
            if (pivotRow != rankA) {
                val tmp = aug[rankA]
                aug[rankA] = aug[pivotRow]
                aug[pivotRow] = tmp
                steps.add("R${rankA + 1} ↔ R${pivotRow + 1}")
            }

            val pivot = aug[rankA][col]
            if (abs(pivot - 1.0) > 1e-9) {
                for (c in col..n) aug[rankA][c] /= pivot
                steps.add("R${rankA + 1} ← R${rankA + 1} / ${fmt(pivot)}")
            }

            for (r in 0 until n) {
                if (r != rankA && abs(aug[r][col]) > 1e-11) {
                    val factor = aug[r][col]
                    for (c in col..n) aug[r][c] -= factor * aug[rankA][c]
                    steps.add("R${r + 1} ← R${r + 1} - (${fmt(factor)})·R${rankA + 1}")
                }
            }
            rankA++
        }
        steps.add("RREF [I | X]:\n" + formatAugmented(aug, n))

        for (r in rankA until n) {
            if (abs(aug[r][n]) > 1e-9) {
                return LinearSystemSolution.NoSolution(ScientificEngine.cleanFloatingNoise(det), steps)
            }
        }
        if (rankA < n) {
            return LinearSystemSolution.InfiniteSolutions(ScientificEngine.cleanFloatingNoise(det), steps)
        }

        val solution = List(n) { r -> ScientificEngine.cleanFloatingNoise(aug[r][n]) }
        return LinearSystemSolution.Unique(solution, ScientificEngine.cleanFloatingNoise(det), steps)
    }

    private fun formatAugmented(aug: Array<DoubleArray>, n: Int): String =
        aug.joinToString("\n") { row ->
            val left = (0 until n).joinToString("  ") { fmt(ScientificEngine.cleanFloatingNoise(row[it])) }
            "[ $left | ${fmt(ScientificEngine.cleanFloatingNoise(row[n]))} ]"
        }
}
