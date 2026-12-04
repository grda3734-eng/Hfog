package com.example

import com.example.data.AppLanguage
import com.example.engine.AngleUnit
import com.example.engine.BitwiseOp
import com.example.engine.EquationSolverEngine
import com.example.engine.EvalResult
import com.example.engine.FinancialDateEngine
import com.example.engine.FormulaLibraryEngine
import com.example.engine.LinearSystemSolution
import com.example.engine.MatrixEngine
import com.example.engine.NumberBase
import com.example.engine.NumberFormatStyle
import com.example.engine.PolynomialSolution
import com.example.engine.ProgrammerEngine
import com.example.engine.ScientificEngine
import com.example.engine.SimpleDate
import com.example.engine.StatisticsEngine
import com.example.engine.UnitCategory
import com.example.engine.UnitConverterEngine
import com.example.engine.WordSize
import com.example.ui.i18n.StringsProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class CalculatorEnginesTest {

    @Test
    fun scientific_precedence_and_implicit_multiplication() {
        val r1 = ScientificEngine.evaluate("2+3*4^2") as EvalResult.Success
        assertEquals(50.0, r1.value, 1e-9)

        val r2 = ScientificEngine.evaluate("2(3+4) + 5!") as EvalResult.Success
        assertEquals(134.0, r2.value, 1e-9)

        val r3 = ScientificEngine.evaluate("sin(30) + cos(60)", AngleUnit.DEG) as EvalResult.Success
        assertEquals(1.0, r3.value, 1e-9)

        val r4 = ScientificEngine.evaluate("sin(pi/2)", AngleUnit.RAD) as EvalResult.Success
        assertEquals(1.0, r4.value, 1e-9)

        val r5 = ScientificEngine.evaluate("nCr(10, 3) + log(2, 32)") as EvalResult.Success
        assertEquals(125.0, r5.value, 1e-9)
    }

    @Test
    fun scientific_numerical_calculus_and_roots() {
        val integral = ScientificEngine.numericalIntegral("x^2", 0.0, 3.0, AngleUnit.RAD)!!
        assertEquals(9.0, integral, 1e-5)

        val deriv = ScientificEngine.numericalDerivative("sin(x)", 0.0, AngleUnit.RAD)!!
        assertEquals(1.0, deriv, 1e-5)

        val roots = ScientificEngine.findRootsInRange("x^2 - 4", -5.0, 5.0, AngleUnit.RAD)
        assertEquals(2, roots.size)
        assertEquals(-2.0, roots[0], 1e-4)
        assertEquals(2.0, roots[1], 1e-4)
    }

    @Test
    fun programmer_radix_and_bitwise_operations() {
        val andRes = ProgrammerEngine.applyBinaryOp(0b1100L, 0b1010L, BitwiseOp.AND, WordSize.BYTE, false).getOrThrow()
        assertEquals(0b1000L, andRes)

        val flipped = ProgrammerEngine.toggleBit(0L, 3, WordSize.BYTE, false)
        assertEquals(8L, flipped)

        val hex = ProgrammerEngine.formatInBase(255L, NumberBase.HEX, WordSize.BYTE, false)
        assertEquals("FF", hex)
    }

    @Test
    fun equation_solver_quadratic_cubic_and_systems() {
        val quad = EquationSolverEngine.solveQuadratic(1.0, -5.0, 6.0) as PolynomialSolution.Quadratic
        assertEquals(2, quad.roots.size)
        assertEquals(3.0, quad.roots[0].real, 1e-9)
        assertEquals(2.0, quad.roots[1].real, 1e-9)

        val complexQuad = EquationSolverEngine.solveQuadratic(1.0, 0.0, 4.0) as PolynomialSolution.Quadratic
        assertTrue(complexQuad.isComplex)
        assertEquals(2.0, complexQuad.roots[0].imag, 1e-9)

        val cubic = EquationSolverEngine.solveCubic(1.0, -6.0, 11.0, -6.0) as PolynomialSolution.Cubic
        val realRoots = cubic.roots.map { it.real }.sorted()
        assertEquals(1.0, realRoots[0], 1e-6)
        assertEquals(2.0, realRoots[1], 1e-6)
        assertEquals(3.0, realRoots[2], 1e-6)

        val sys = EquationSolverEngine.solveLinearSystem(
            listOf(listOf(2.0, 1.0), listOf(1.0, -1.0)),
            listOf(5.0, 1.0),
        ) as LinearSystemSolution.Unique
        assertEquals(2.0, sys.values[0], 1e-9)
        assertEquals(1.0, sys.values[1], 1e-9)
    }

    @Test
    fun matrix_determinant_and_inverse() {
        val m = listOf(listOf(4.0, 7.0), listOf(2.0, 6.0))
        val det = MatrixEngine.determinant(m)!!
        assertEquals(10.0, det, 1e-9)

        val inv = MatrixEngine.inverse(m)!!
        val prod = MatrixEngine.multiply(m, inv)
        assertEquals(1.0, prod[0][0], 1e-9)
        assertEquals(0.0, prod[0][1], 1e-9)
        assertEquals(0.0, prod[1][0], 1e-9)
        assertEquals(1.0, prod[1][1], 1e-9)

        val singular = listOf(listOf(1.0, 2.0), listOf(2.0, 4.0))
        assertNull(MatrixEngine.inverse(singular))
    }

    @Test
    fun statistics_and_unit_converter() {
        val stats = StatisticsEngine.analyze(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))!!
        assertEquals(5.0, stats.mean, 1e-9)
        assertEquals(4.5, stats.median, 1e-9)
        assertEquals(2.0, stats.populationStdDev, 1e-9)

        val tempUnits = UnitConverterEngine.unitsByCategory[UnitCategory.TEMPERATURE]!!
        val c = tempUnits.first { it.id == "c" }
        val f = tempUnits.first { it.id == "f" }
        assertEquals(212.0, UnitConverterEngine.convert(100.0, UnitCategory.TEMPERATURE, c, f), 1e-9)
    }

    @Test
    fun financial_and_jalali_calendar() {
        val loan = FinancialDateEngine.calculateLoan(12000.0, 12.0, 12)
        assertNotNull(loan)
        assertEquals(1066.19, loan!!.monthlyPayment, 0.05)

        val jalali = FinancialDateEngine.gregorianToJalali(2026, 3, 21)
        assertEquals(SimpleDate(1405, 1, 1), jalali)
        val backToGreg = FinancialDateEngine.jalaliToGregorian(1405, 1, 1)
        assertEquals(SimpleDate(2026, 3, 21), backToGreg)
    }

    @Test
    fun global_number_formats_and_localizations() {
        assertEquals("1,234.56", ScientificEngine.formatNumber(1234.56, 2, true, NumberFormatStyle.INTERNATIONAL))
        assertEquals("1.234,56", ScientificEngine.formatNumber(1234.56, 2, true, NumberFormatStyle.EUROPEAN))
        assertEquals("1 234.56", ScientificEngine.formatNumber(1234.56, 2, true, NumberFormatStyle.ISO_SPACE))

        assertEquals(8, AppLanguage.entries.size)
        val bannedOfflineTokens = listOf(
            "offline",
            "آفلاین",
            "دون إنترنت",
            "hors ligne",
            "sin conexión",
            "离线",
            "オフライン",
        )
        AppLanguage.entries.forEach { lang ->
            val bundle = StringsProvider.get(lang)
            assertEquals("epsilon", bundle.appTitle)
            assertTrue(bundle.aboutCreatorName.contains("رضا زنده دل"))
            assertTrue(bundle.onboardingTitle1.isNotBlank())

            val allTexts = listOf(
                bundle.appTitle,
                bundle.precisionBadge,
                bundle.navFormulas,
                bundle.aboutSummary,
                bundle.aboutPrivacyGuarantee,
                bundle.onboardingTitle1,
                bundle.onboardingSubtitle1,
                bundle.onboardingTitle2,
                bundle.onboardingSubtitle2,
                bundle.onboardingTitle3,
                bundle.onboardingSubtitle3,
                bundle.onboardingTitle4,
                bundle.onboardingSubtitle4,
                bundle.settingsTitle,
            ).joinToString(" ").lowercase()
            bannedOfflineTokens.forEach { token ->
                assertTrue("Found banned offline token '$token' in $lang", !allTexts.contains(token))
            }
        }
    }

    @Test
    fun scientific_complex_numbers_and_exact_forms() {
        val prod = ScientificEngine.evaluate("(3+4i)*(1-2i)", complexMode = true) as EvalResult.SuccessComplex
        assertEquals(11.0, prod.complex.real, 1e-9)
        assertEquals(-2.0, prod.complex.imag, 1e-9)

        val sqrtNeg = ScientificEngine.evaluate("sqrt(-16)", complexMode = true) as EvalResult.SuccessComplex
        assertEquals(0.0, sqrtNeg.complex.real, 1e-9)
        assertEquals(4.0, sqrtNeg.complex.imag, 1e-9)

        val polar = ScientificEngine.evaluate("3+4i", AngleUnit.DEG, complexMode = true) as EvalResult.SuccessComplex
        assertTrue(polar.polarForm.contains("5"))
        assertTrue(polar.polarForm.contains("53.13"))

        assertEquals("3/4", ScientificEngine.formatExactRationalOrPi(0.75))
        assertEquals("π/2", ScientificEngine.formatExactRationalOrPi(PI / 2.0))
    }

    @Test
    fun grapher_extrema_intersections_and_table() {
        val extrema = ScientificEngine.findExtremaInRange("x^2 - 4*x + 3", 0.0, 5.0, AngleUnit.RAD)
        assertEquals(1, extrema.size)
        assertEquals(2.0, extrema[0].x, 1e-4)
        assertEquals(-1.0, extrema[0].y, 1e-4)
        assertTrue(!extrema[0].isMaximum)

        val hits = ScientificEngine.findIntersections("x", "x^2 - 2", -3.0, 3.0, AngleUnit.RAD)
        assertEquals(2, hits.size)
        assertEquals(-1.0, hits[0].first, 1e-3)
        assertEquals(2.0, hits[1].first, 1e-3)

        val table = ScientificEngine.generateTable("x^2", "2*x", 0.0, 2.0, 1.0, AngleUnit.RAD)
        assertEquals(3, table.size)
        assertEquals(4.0, table[2].y1!!, 1e-9)
        assertEquals(4.0, table[2].y2!!, 1e-9)
    }

    @Test
    fun step_traces_formulas_and_amortization_schedule() {
        val quad = EquationSolverEngine.solveQuadratic(1.0, -5.0, 6.0) as PolynomialSolution.Quadratic
        assertTrue(quad.steps.isNotEmpty())

        val sys = EquationSolverEngine.solveLinearSystem(
            listOf(listOf(2.0, 1.0), listOf(1.0, -1.0)),
            listOf(5.0, 1.0),
        ) as LinearSystemSolution.Unique
        assertTrue(sys.steps.isNotEmpty())

        val mat = listOf(listOf(4.0, 7.0), listOf(2.0, 6.0))
        val detSteps = MatrixEngine.determinantWithSteps(mat)
        assertEquals(10.0, detSteps.scalarValue!!, 1e-9)
        assertTrue(detSteps.steps.isNotEmpty())
        val invSteps = MatrixEngine.inverseWithSteps(mat)
        assertNotNull(invSteps.matrix)
        assertTrue(invSteps.steps.isNotEmpty())

        val ohms = FormulaLibraryEngine.formulas.first { it.id == "ohms_law" }
        val current = ohms.solver("I", mapOf("V" to 24.0, "R" to 6.0)).getOrThrow()
        assertEquals(4.0, current, 1e-9)

        val gas = FormulaLibraryEngine.formulas.first { it.id == "ideal_gas" }
        val pressure = gas.solver("P", mapOf("n" to 1.0, "T" to 300.0, "V" to 0.025)).getOrThrow()
        assertTrue(pressure > 99000.0)

        val schedule = FinancialDateEngine.calculateAmortizationSchedule(12000.0, 12.0, 12)
        assertEquals(12, schedule.size)
        assertEquals(0.0, schedule.last().remainingBalance, 0.25)
    }
}
