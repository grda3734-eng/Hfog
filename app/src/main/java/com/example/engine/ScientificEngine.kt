package com.example.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.acosh
import kotlin.math.asin
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.atanh
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

enum class AngleUnit(val shortLabel: String) {
    DEG("DEG"),
    RAD("RAD"),
    GRAD("GRAD"),
}

enum class NumberFormatStyle(val example: String) {
    INTERNATIONAL("1,234.56"),
    EUROPEAN("1.234,56"),
    ISO_SPACE("1 234.56"),
}

enum class MathErrorCode {
    EMPTY,
    SYNTAX,
    UNDEFINED,
    OVERFLOW,
    DIV_ZERO,
    MOD_ZERO,
    MISSING_PAREN,
    UNKNOWN_CHAR,
    UNKNOWN_VAR,
    UNKNOWN_FUNC,
    ARG_COUNT,
    DOMAIN_ERROR,
    COMPLEX_NOT_SUPPORTED,
}

data class ScientificConstant(
    val symbol: String,
    val token: String,
    val value: Double,
    val nameFa: String,
    val nameEn: String,
    val nameAr: String,
    val unit: String,
)

object ScientificConstants {
    val all = listOf(
        ScientificConstant("π", "pi", PI, "عدد پی", "Pi", "باي", "—"),
        ScientificConstant("e", "e", kotlin.math.E, "عدد اویلر (نپر)", "Euler's Number", "عدد أويلر", "—"),
        ScientificConstant("φ", "phi", (1.0 + sqrt(5.0)) / 2.0, "نسبت طلایی", "Golden Ratio", "النسبة الذهبية", "—"),
        ScientificConstant("c", "c_light", 299792458.0, "سرعت نور در خلأ", "Speed of Light", "سرعة الضوء", "m/s"),
        ScientificConstant("g", "g_grav", 9.80665, "شتاب گرانش استاندارد", "Standard Gravity", "تسارع الجاذبية", "m/s²"),
        ScientificConstant("G", "G_const", 6.67430e-11, "ثابت گرانش نیوتن", "Gravitational Constant", "ثابت الجذب العام", "m³/(kg·s²)"),
        ScientificConstant("h", "h_planck", 6.62607015e-34, "ثابت پلانک", "Planck Constant", "ثابت بلانك", "J·s"),
        ScientificConstant("Nₐ", "N_A", 6.02214076e23, "عدد آووگادرو", "Avogadro Constant", "ثابت أفوجادرو", "1/mol"),
        ScientificConstant("R", "R_gas", 8.314462618, "ثابت جهانی گازها", "Ideal Gas Constant", "ثابت الغازات العام", "J/(mol·K)"),
        ScientificConstant("kB", "k_B", 1.380649e-23, "ثابت بولتزمن", "Boltzmann Constant", "ثابت بولتزمان", "J/K"),
        ScientificConstant("ε₀", "eps0", 8.8541878128e-12, "گذردهی خلأ", "Vacuum Permittivity", "سماحية الفراغ", "F/m"),
        ScientificConstant("μ₀", "mu0", 1.25663706212e-6, "تراوایی مغناطیسی خلأ", "Vacuum Permeability", "نفاذية الفراغ", "N/A²"),
        ScientificConstant("qₑ", "q_e", 1.602176634e-19, "بار بنیادی الکترون", "Elementary Charge", "الشحنة الأولية", "C"),
        ScientificConstant("mₑ", "m_e", 9.1093837015e-31, "جرم الکترون", "Electron Mass", "كتلة الإلكترون", "kg"),
        ScientificConstant("mₚ", "m_p", 1.67262192369e-27, "جرم پروتون", "Proton Mass", "كتلة البروتون", "kg"),
    )

    val lookupMap: Map<String, Double> = buildMap {
        all.forEach {
            put(it.token.lowercase(), it.value)
            put(it.symbol.lowercase(), it.value)
        }
        put("π", PI)
        put("φ", (1.0 + sqrt(5.0)) / 2.0)
    }
}

sealed interface EvalResult {
    data class Success(
        val value: Double,
        val formatted: String,
        val exactForm: String? = null,
    ) : EvalResult

    data class SuccessComplex(
        val complex: ComplexNumber,
        val formatted: String,
        val polarForm: String,
    ) : EvalResult

    data class Error(
        val code: MathErrorCode,
        val detail: String = "",
    ) : EvalResult
}

data class GraphExtremum(val x: Double, val y: Double, val isMaximum: Boolean)

data class FunctionTableRow(val x: Double, val y1: Double?, val y2: Double?)

object ScientificEngine {

    private enum class TokenType {
        NUMBER, IDENTIFIER, PLUS, MINUS, MUL, DIV, MOD, POW, ANGLE, FACT, PERCENT, LPAREN, RPAREN, COMMA
    }

    private data class Token(val type: TokenType, val text: String, val numValue: Double = 0.0)

    fun evaluate(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        ans: Double = 0.0,
        ansComplex: ComplexNumber? = null,
        customVars: Map<String, Double> = emptyMap(),
        precision: Int = 10,
        useGrouping: Boolean = true,
        formatStyle: NumberFormatStyle = NumberFormatStyle.INTERNATIONAL,
        complexMode: Boolean = false,
    ): EvalResult {
        val cleaned = normalizeExpression(expression)
        if (cleaned.isEmpty()) {
            return EvalResult.Error(MathErrorCode.EMPTY)
        }
        return try {
            val tokens = tokenize(cleaned)
            val withImplicit = insertImplicitMultiplication(tokens)
            val usesComplex = complexMode ||
                ansComplex != null && abs(ansComplex.imag) > 1e-12 && containsAns(withImplicit) ||
                withImplicit.any {
                    it.type == TokenType.ANGLE ||
                        (it.type == TokenType.IDENTIFIER && it.text.lowercase() in setOf("i", "conj", "re", "im", "arg"))
                }

            if (usesComplex) {
                val cAns = ansComplex ?: ComplexNumber(ans, 0.0)
                val parser = ComplexParser(withImplicit, angleUnit, cAns, customVars)
                val cVal = parser.parseExpression()
                if (!parser.isAtEnd()) {
                    return EvalResult.Error(MathErrorCode.SYNTAX)
                }
                if (cVal.real.isNaN() || cVal.imag.isNaN()) {
                    return EvalResult.Error(MathErrorCode.UNDEFINED)
                }
                if (cVal.real.isInfinite() || cVal.imag.isInfinite()) {
                    return EvalResult.Error(MathErrorCode.OVERFLOW)
                }
                val cleanR = cleanFloatingNoise(cVal.real)
                val cleanI = cleanFloatingNoise(cVal.imag)
                if (abs(cleanI) < 1e-12) {
                    val exact = formatExactRationalOrPi(cleanR)
                    return EvalResult.Success(cleanR, formatNumber(cleanR, precision, useGrouping, formatStyle), exact)
                }
                val cleanedComplex = ComplexNumber(cleanR, cleanI)
                val mag = hypot(cleanR, cleanI)
                val radAngle = atan2(cleanI, cleanR)
                val angleOut = when (angleUnit) {
                    AngleUnit.DEG -> radAngle * 180.0 / PI
                    AngleUnit.RAD -> radAngle
                    AngleUnit.GRAD -> radAngle * 200.0 / PI
                }
                val polar = "${formatNumber(mag, min(precision, 6), useGrouping, formatStyle)} ∠ ${formatNumber(angleOut, 4, false, formatStyle)}${if (angleUnit == AngleUnit.DEG) "°" else ""}"
                EvalResult.SuccessComplex(
                    complex = cleanedComplex,
                    formatted = formatComplex(cleanedComplex, precision, useGrouping, formatStyle),
                    polarForm = polar,
                )
            } else {
                val parser = Parser(withImplicit, angleUnit, ans, customVars)
                val value = parser.parseExpression()
                if (!parser.isAtEnd()) {
                    return EvalResult.Error(MathErrorCode.SYNTAX)
                }
                if (value.isNaN()) {
                    return EvalResult.Error(MathErrorCode.UNDEFINED)
                }
                if (value.isInfinite()) {
                    return EvalResult.Error(MathErrorCode.OVERFLOW)
                }
                val cleanedVal = cleanFloatingNoise(value)
                val exact = formatExactRationalOrPi(cleanedVal)
                EvalResult.Success(cleanedVal, formatNumber(cleanedVal, precision, useGrouping, formatStyle), exact)
            }
        } catch (e: MathEvalException) {
            EvalResult.Error(e.code, e.detail)
        } catch (_: Exception) {
            EvalResult.Error(MathErrorCode.SYNTAX)
        }
    }

    private fun containsAns(tokens: List<Token>): Boolean =
        tokens.any { it.type == TokenType.IDENTIFIER && it.text.equals("ans", ignoreCase = true) }

    fun formatComplex(
        c: ComplexNumber,
        precision: Int = 8,
        useGrouping: Boolean = true,
        formatStyle: NumberFormatStyle = NumberFormatStyle.INTERNATIONAL,
    ): String {
        val r = cleanFloatingNoise(c.real)
        val i = cleanFloatingNoise(c.imag)
        return when {
            abs(i) < 1e-12 -> formatNumber(r, precision, useGrouping, formatStyle)
            abs(r) < 1e-12 -> {
                val iStr = formatNumber(i, precision, useGrouping, formatStyle)
                when (iStr) {
                    "1" -> "i"
                    "-1" -> "-i"
                    else -> "${iStr}i"
                }
            }
            else -> {
                val rStr = formatNumber(r, precision, useGrouping, formatStyle)
                val absIStr = formatNumber(abs(i), precision, useGrouping, formatStyle)
                val sign = if (i >= 0) "+" else "-"
                val imagPart = if (absIStr == "1") "i" else "${absIStr}i"
                "$rStr $sign $imagPart"
            }
        }
    }

    fun formatExactRationalOrPi(value: Double): String? {
        if (!value.isFinite() || abs(value) > 1e6 || abs(value) < 1e-9) return null
        // Check integer -> no need for redundant exact badge
        if (abs(value - round(value)) < 1e-11) return null

        // 1. Check simple rational fraction p/q
        approximateFraction(value, maxDenom = 2000)?.let { (num, den) ->
            if (den > 1) return "$num/$den"
        }

        // 2. Check π multiple: value / PI ≈ p / q
        val piRatio = value / PI
        if (abs(piRatio - round(piRatio)) < 1e-9) {
            val k = round(piRatio).toLong()
            if (k != 0L) return when (k) {
                1L -> "π"
                -1L -> "-π"
                else -> "${k}π"
            }
        }
        approximateFraction(piRatio, maxDenom = 144)?.let { (num, den) ->
            if (den > 1) {
                val numPart = when (num) {
                    1L -> "π"
                    -1L -> "-π"
                    else -> "${num}π"
                }
                return "$numPart/$den"
            }
        }
        return null
    }

    private fun approximateFraction(x: Double, maxDenom: Int): Pair<Long, Long>? {
        val sign = if (x < 0) -1L else 1L
        val v = abs(x)
        var h1 = 1L; var h2 = 0L
        var k1 = 0L; var k2 = 1L
        var b = v
        repeat(24) {
            val a = floor(b).toLong()
            val auxH = h1
            h1 = a * h1 + h2
            h2 = auxH
            val auxK = k1
            k1 = a * k1 + k2
            k2 = auxK
            if (k1 > maxDenom) return null
            val approx = h1.toDouble() / k1.toDouble()
            if (abs(v - approx) < 1e-9) {
                return (sign * h1) to k1
            }
            val frac = b - a
            if (frac < 1e-12) return null
            b = 1.0 / frac
        }
        return null
    }

    fun evaluateRaw(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.RAD,
        xValue: Double? = null,
        ans: Double = 0.0,
        customVars: Map<String, Double> = emptyMap(),
    ): Double? {
        val vars = if (xValue != null) customVars + ("x" to xValue) else customVars
        return when (val res = evaluate(expression, angleUnit, ans, null, vars, 12, false)) {
            is EvalResult.Success -> res.value
            else -> null
        }
    }

    fun numericalDerivative(
        expression: String,
        x: Double,
        angleUnit: AngleUnit = AngleUnit.RAD,
        customVars: Map<String, Double> = emptyMap(),
    ): Double? {
        val h = max(1e-5, abs(x) * 1e-5)
        val f1 = evaluateRaw(expression, angleUnit, x - 2 * h, customVars = customVars) ?: return null
        val f2 = evaluateRaw(expression, angleUnit, x - h, customVars = customVars) ?: return null
        val f3 = evaluateRaw(expression, angleUnit, x + h, customVars = customVars) ?: return null
        val f4 = evaluateRaw(expression, angleUnit, x + 2 * h, customVars = customVars) ?: return null
        val d = (f1 - 8 * f2 + 8 * f3 - f4) / (12 * h)
        return if (d.isFinite()) cleanFloatingNoise(d) else null
    }

    fun numericalIntegral(
        expression: String,
        a: Double,
        b: Double,
        angleUnit: AngleUnit = AngleUnit.RAD,
        subdivisions: Int = 200,
        customVars: Map<String, Double> = emptyMap(),
    ): Double? {
        if (a == b) return 0.0
        val n = if (subdivisions % 2 == 0) subdivisions else subdivisions + 1
        val h = (b - a) / n
        val fa = evaluateRaw(expression, angleUnit, a, customVars = customVars) ?: return null
        val fb = evaluateRaw(expression, angleUnit, b, customVars = customVars) ?: return null
        var sum = fa + fb
        for (i in 1 until n) {
            val xi = a + i * h
            val fi = evaluateRaw(expression, angleUnit, xi, customVars = customVars) ?: return null
            sum += if (i % 2 == 0) 2.0 * fi else 4.0 * fi
        }
        val res = (h / 3.0) * sum
        return if (res.isFinite()) cleanFloatingNoise(res) else null
    }

    fun findRootsInRange(
        expression: String,
        minX: Double,
        maxX: Double,
        angleUnit: AngleUnit = AngleUnit.RAD,
        samples: Int = 360,
        customVars: Map<String, Double> = emptyMap(),
    ): List<Double> {
        val roots = mutableListOf<Double>()
        val step = (maxX - minX) / samples
        var prevX = minX
        var prevY = evaluateRaw(expression, angleUnit, prevX, customVars = customVars)
        for (i in 1..samples) {
            val curX = minX + i * step
            val curY = evaluateRaw(expression, angleUnit, curX, customVars = customVars)
            if (prevY != null && curY != null) {
                if (abs(curY) < 1e-10) {
                    if (roots.none { abs(it - curX) < step * 1.5 }) roots.add(cleanFloatingNoise(curX))
                } else if (prevY * curY < 0) {
                    var lo = prevX
                    var hi = curX
                    var yLo: Double = prevY!!
                    repeat(40) {
                        val mid = (lo + hi) / 2.0
                        val yMid = evaluateRaw(expression, angleUnit, mid, customVars = customVars) ?: return@repeat
                        if (abs(yMid) < 1e-12) {
                            lo = mid; hi = mid; return@repeat
                        }
                        if (yLo * yMid <= 0) {
                            hi = mid
                        } else {
                            lo = mid; yLo = yMid
                        }
                    }
                    val root = cleanFloatingNoise((lo + hi) / 2.0)
                    val verify = evaluateRaw(expression, angleUnit, root, customVars = customVars)
                    if (verify != null && abs(verify) < 1e-3 && roots.none { abs(it - root) < step }) {
                        roots.add(root)
                    }
                }
            }
            prevX = curX
            prevY = curY
        }
        return roots
    }

    fun findExtremaInRange(
        expression: String,
        minX: Double,
        maxX: Double,
        angleUnit: AngleUnit = AngleUnit.RAD,
        samples: Int = 240,
        customVars: Map<String, Double> = emptyMap(),
    ): List<GraphExtremum> {
        val extrema = mutableListOf<GraphExtremum>()
        val step = (maxX - minX) / samples
        var prevX = minX
        var prevD = numericalDerivative(expression, prevX, angleUnit, customVars)
        for (i in 1..samples) {
            val curX = minX + i * step
            val curD = numericalDerivative(expression, curX, angleUnit, customVars)
            if (prevD != null && curD != null) {
                if (abs(curD) < 1e-8 && i < samples) {
                    val leftD = numericalDerivative(expression, curX - step * 0.25, angleUnit, customVars)
                    val rightD = numericalDerivative(expression, curX + step * 0.25, angleUnit, customVars)
                    if (leftD != null && rightD != null && leftD * rightD < 0) {
                        val exX = cleanFloatingNoise(curX)
                        val exY = evaluateRaw(expression, angleUnit, exX, customVars = customVars)
                        if (exY != null && exY.isFinite() && extrema.none { abs(it.x - exX) < step * 1.5 }) {
                            extrema.add(GraphExtremum(exX, cleanFloatingNoise(exY), leftD > 0 && rightD < 0))
                        }
                    }
                } else if (prevD * curD < 0) {
                    var lo = prevX
                    var hi = curX
                    var dLo: Double = prevD
                    repeat(32) {
                        val mid = (lo + hi) / 2.0
                        val dMid = numericalDerivative(expression, mid, angleUnit, customVars) ?: return@repeat
                        if (abs(dMid) < 1e-10) {
                            lo = mid; hi = mid; return@repeat
                        }
                        if (dLo * dMid <= 0) hi = mid else { lo = mid; dLo = dMid }
                    }
                    val exX = cleanFloatingNoise((lo + hi) / 2.0)
                    val exY = evaluateRaw(expression, angleUnit, exX, customVars = customVars)
                    if (exY != null && exY.isFinite() && extrema.none { abs(it.x - exX) < step * 1.5 }) {
                        val isMax = prevD > 0 && curD < 0
                        extrema.add(GraphExtremum(exX, cleanFloatingNoise(exY), isMax))
                    }
                }
            }
            prevX = curX
            prevD = curD
        }
        return extrema
    }

    fun findIntersections(
        expr1: String,
        expr2: String,
        minX: Double,
        maxX: Double,
        angleUnit: AngleUnit = AngleUnit.RAD,
        customVars: Map<String, Double> = emptyMap(),
    ): List<Pair<Double, Double>> {
        if (expr1.isBlank() || expr2.isBlank()) return emptyList()
        val diffExpr = "($expr1)-($expr2)"
        val xs = findRootsInRange(diffExpr, minX, maxX, angleUnit, samples = 300, customVars = customVars)
        return xs.mapNotNull { x ->
            val y = evaluateRaw(expr1, angleUnit, x, customVars = customVars)
            if (y != null && y.isFinite()) x to cleanFloatingNoise(y) else null
        }
    }

    fun generateTable(
        expr1: String,
        expr2: String,
        startX: Double,
        endX: Double,
        step: Double,
        angleUnit: AngleUnit = AngleUnit.RAD,
        customVars: Map<String, Double> = emptyMap(),
    ): List<FunctionTableRow> {
        if (step <= 0.0 || endX < startX) return emptyList()
        val rows = mutableListOf<FunctionTableRow>()
        var x = startX
        var count = 0
        while (x <= endX + 1e-9 && count < 100) {
            val cleanX = cleanFloatingNoise(x)
            val y1 = if (expr1.isNotBlank()) evaluateRaw(expr1, angleUnit, cleanX, customVars = customVars) else null
            val y2 = if (expr2.isNotBlank()) evaluateRaw(expr2, angleUnit, cleanX, customVars = customVars) else null
            rows.add(FunctionTableRow(cleanX, y1?.let(::cleanFloatingNoise), y2?.let(::cleanFloatingNoise)))
            x += step
            count++
        }
        return rows
    }

    private fun normalizeExpression(raw: String): String {
        val persianDigits = "۰۱۲۳۴۵۶۷۸۹"
        val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val pIdx = persianDigits.indexOf(ch)
            val aIdx = arabicDigits.indexOf(ch)
            when {
                pIdx >= 0 -> sb.append(('0'.code + pIdx).toChar())
                aIdx >= 0 -> sb.append(('0'.code + aIdx).toChar())
                ch == '×' || ch == '·' -> sb.append('*')
                ch == '÷' -> sb.append('/')
                ch == '−' || ch == '–' -> sb.append('-')
                ch == '٫' -> sb.append('.')
                ch == '،' -> sb.append(',')
                ch == 'π' -> sb.append("pi")
                ch == 'φ' -> sb.append("phi")
                ch == '√' -> sb.append("sqrt")
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    private fun tokenize(expr: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = expr.length
        while (i < n) {
            val c = expr[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var hasDot = (c == '.')
                    i++
                    while (i < n && (expr[i].isDigit() || (!hasDot && expr[i] == '.'))) {
                        if (expr[i] == '.') hasDot = true
                        i++
                    }
                    if (i < n && (expr[i] == 'e' || expr[i] == 'E')) {
                        val nextIdx = i + 1
                        val hasSign = nextIdx < n && (expr[nextIdx] == '+' || expr[nextIdx] == '-')
                        val digitStart = if (hasSign) nextIdx + 1 else nextIdx
                        if (digitStart < n && expr[digitStart].isDigit()) {
                            i = digitStart
                            while (i < n && expr[i].isDigit()) i++
                        }
                    }
                    val numStr = expr.substring(start, i)
                    val numVal = numStr.toDoubleOrNull()
                        ?: throw MathEvalException(MathErrorCode.SYNTAX, numStr)
                    tokens.add(Token(TokenType.NUMBER, numStr, numVal))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    i++
                    while (i < n && (expr[i].isLetterOrDigit() || expr[i] == '_')) i++
                    val id = expr.substring(start, i)
                    if (id.equals("mod", ignoreCase = true)) {
                        tokens.add(Token(TokenType.MOD, "mod"))
                    } else {
                        tokens.add(Token(TokenType.IDENTIFIER, id))
                    }
                }
                c == '+' -> { tokens.add(Token(TokenType.PLUS, "+")); i++ }
                c == '-' -> { tokens.add(Token(TokenType.MINUS, "-")); i++ }
                c == '*' -> { tokens.add(Token(TokenType.MUL, "*")); i++ }
                c == '/' -> { tokens.add(Token(TokenType.DIV, "/")); i++ }
                c == '^' -> { tokens.add(Token(TokenType.POW, "^")); i++ }
                c == '∠' -> { tokens.add(Token(TokenType.ANGLE, "∠")); i++ }
                c == '!' -> { tokens.add(Token(TokenType.FACT, "!")); i++ }
                c == '%' -> { tokens.add(Token(TokenType.PERCENT, "%")); i++ }
                c == '(' -> { tokens.add(Token(TokenType.LPAREN, "(")); i++ }
                c == ')' -> { tokens.add(Token(TokenType.RPAREN, ")")); i++ }
                c == ',' -> { tokens.add(Token(TokenType.COMMA, ",")); i++ }
                else -> throw MathEvalException(MathErrorCode.UNKNOWN_CHAR, c.toString())
            }
        }
        return tokens
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.isEmpty()) return tokens
        val out = mutableListOf<Token>()
        for (idx in tokens.indices) {
            val cur = tokens[idx]
            if (idx > 0) {
                val prev = tokens[idx - 1]
                val prevEndsValue = prev.type == TokenType.NUMBER ||
                    prev.type == TokenType.RPAREN ||
                    prev.type == TokenType.FACT ||
                    prev.type == TokenType.PERCENT ||
                    (prev.type == TokenType.IDENTIFIER && !isFunctionName(prev.text))
                val curStartsValue = cur.type == TokenType.NUMBER ||
                    cur.type == TokenType.LPAREN ||
                    cur.type == TokenType.IDENTIFIER
                if (prevEndsValue && curStartsValue) {
                    out.add(Token(TokenType.MUL, "*"))
                }
            }
            out.add(cur)
        }
        return out
    }

    private val functionNames = setOf(
        "sin", "cos", "tan", "cot", "sec", "csc",
        "asin", "acos", "atan", "acot", "asec", "acsc",
        "sinh", "cosh", "tanh", "coth", "asinh", "acosh", "atanh",
        "ln", "log", "log10", "log2", "exp", "sqrt", "cbrt", "root",
        "abs", "floor", "ceil", "round", "sign", "pow",
        "npr", "ncr", "p", "c", "gcd", "lcm", "min", "max", "mod", "deg", "rad",
        "conj", "re", "im", "arg"
    )

    private fun isFunctionName(name: String): Boolean = functionNames.contains(name.lowercase())

    private class MathEvalException(val code: MathErrorCode, val detail: String = "") : RuntimeException(code.name)

    private class Parser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit,
        private val ans: Double,
        private val customVars: Map<String, Double>,
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double = parseAddSub()

        private fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (peek()?.type == TokenType.PLUS || peek()?.type == TokenType.MINUS) {
                val op = consume()
                val right = parseMulDiv()
                left = if (op.type == TokenType.PLUS) left + right else left - right
            }
            return left
        }

        private fun parseMulDiv(): Double {
            var left = parseUnary()
            while (peek()?.type == TokenType.MUL || peek()?.type == TokenType.DIV || peek()?.type == TokenType.MOD) {
                val op = consume()
                val right = parseUnary()
                left = when (op.type) {
                    TokenType.MUL -> left * right
                    TokenType.DIV -> {
                        if (right == 0.0) throw MathEvalException(MathErrorCode.DIV_ZERO)
                        left / right
                    }
                    else -> {
                        if (right == 0.0) throw MathEvalException(MathErrorCode.MOD_ZERO)
                        left % right
                    }
                }
            }
            return left
        }

        private fun parseUnary(): Double = when (peek()?.type) {
            TokenType.PLUS -> { consume(); parseUnary() }
            TokenType.MINUS -> { consume(); -parseUnary() }
            else -> parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            if (peek()?.type == TokenType.POW) {
                consume()
                val exponent = parseUnary()
                return base.pow(exponent)
            }
            return base
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (peek()?.type == TokenType.FACT || peek()?.type == TokenType.PERCENT) {
                val op = consume()
                value = if (op.type == TokenType.FACT) computeFactorial(value) else value / 100.0
            }
            return value
        }

        private fun parsePrimary(): Double {
            val t = peek() ?: throw MathEvalException(MathErrorCode.SYNTAX)
            return when (t.type) {
                TokenType.NUMBER -> { consume(); t.numValue }
                TokenType.LPAREN -> {
                    consume()
                    val v = parseExpression()
                    if (peek()?.type != TokenType.RPAREN) throw MathEvalException(MathErrorCode.MISSING_PAREN)
                    consume()
                    v
                }
                TokenType.IDENTIFIER -> {
                    consume()
                    val name = t.text.lowercase()
                    if (peek()?.type == TokenType.LPAREN) {
                        consume()
                        val args = mutableListOf<Double>()
                        if (peek()?.type != TokenType.RPAREN) {
                            args.add(parseExpression())
                            while (peek()?.type == TokenType.COMMA) {
                                consume()
                                args.add(parseExpression())
                            }
                        }
                        if (peek()?.type != TokenType.RPAREN) throw MathEvalException(MathErrorCode.MISSING_PAREN)
                        consume()
                        evalFunction(name, args)
                    } else {
                        resolveVariable(t.text)
                    }
                }
                else -> throw MathEvalException(MathErrorCode.SYNTAX, t.text)
            }
        }

        private fun resolveVariable(rawName: String): Double {
            val lower = rawName.lowercase()
            if (lower == "ans") return ans
            customVars[rawName]?.let { return it }
            customVars[lower]?.let { return it }
            ScientificConstants.lookupMap[lower]?.let { return it }
            throw MathEvalException(MathErrorCode.UNKNOWN_VAR, rawName)
        }

        private fun toRadians(angle: Double): Double = when (angleUnit) {
            AngleUnit.DEG -> angle * PI / 180.0
            AngleUnit.RAD -> angle
            AngleUnit.GRAD -> angle * PI / 200.0
        }

        private fun fromRadians(rad: Double): Double = when (angleUnit) {
            AngleUnit.DEG -> rad * 180.0 / PI
            AngleUnit.RAD -> rad
            AngleUnit.GRAD -> rad * 200.0 / PI
        }

        private fun requireArgs(name: String, args: List<Double>, count: Int) {
            if (args.size != count) throw MathEvalException(MathErrorCode.ARG_COUNT, name)
        }

        private fun evalFunction(name: String, args: List<Double>): Double {
            return when (name) {
                "sin" -> { requireArgs(name, args, 1); sin(toRadians(args[0])) }
                "cos" -> { requireArgs(name, args, 1); cos(toRadians(args[0])) }
                "tan" -> {
                    requireArgs(name, args, 1)
                    val rad = toRadians(args[0])
                    if (abs(cos(rad)) < 1e-15) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    tan(rad)
                }
                "cot" -> {
                    requireArgs(name, args, 1)
                    val rad = toRadians(args[0])
                    val s = sin(rad)
                    if (abs(s) < 1e-15) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    cos(rad) / s
                }
                "sec" -> {
                    requireArgs(name, args, 1)
                    val c = cos(toRadians(args[0]))
                    if (abs(c) < 1e-15) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    1.0 / c
                }
                "csc" -> {
                    requireArgs(name, args, 1)
                    val s = sin(toRadians(args[0]))
                    if (abs(s) < 1e-15) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    1.0 / s
                }
                "asin" -> {
                    requireArgs(name, args, 1)
                    if (args[0] < -1.0 || args[0] > 1.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    fromRadians(asin(args[0]))
                }
                "acos" -> {
                    requireArgs(name, args, 1)
                    if (args[0] < -1.0 || args[0] > 1.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    fromRadians(acos(args[0]))
                }
                "atan" -> { requireArgs(name, args, 1); fromRadians(atan(args[0])) }
                "acot" -> { requireArgs(name, args, 1); fromRadians(PI / 2.0 - atan(args[0])) }
                "asec" -> {
                    requireArgs(name, args, 1)
                    if (abs(args[0]) < 1.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    fromRadians(acos(1.0 / args[0]))
                }
                "acsc" -> {
                    requireArgs(name, args, 1)
                    if (abs(args[0]) < 1.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    fromRadians(asin(1.0 / args[0]))
                }
                "sinh" -> { requireArgs(name, args, 1); sinh(args[0]) }
                "cosh" -> { requireArgs(name, args, 1); cosh(args[0]) }
                "tanh" -> { requireArgs(name, args, 1); tanh(args[0]) }
                "coth" -> {
                    requireArgs(name, args, 1)
                    if (args[0] == 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    1.0 / tanh(args[0])
                }
                "asinh" -> { requireArgs(name, args, 1); asinh(args[0]) }
                "acosh" -> {
                    requireArgs(name, args, 1)
                    if (args[0] < 1.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    acosh(args[0])
                }
                "atanh" -> {
                    requireArgs(name, args, 1)
                    if (abs(args[0]) >= 1.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    atanh(args[0])
                }
                "ln" -> {
                    requireArgs(name, args, 1)
                    if (args[0] <= 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    ln(args[0])
                }
                "log10" -> {
                    requireArgs(name, args, 1)
                    if (args[0] <= 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    log10(args[0])
                }
                "log2" -> {
                    requireArgs(name, args, 1)
                    if (args[0] <= 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    log2(args[0])
                }
                "log" -> when (args.size) {
                    1 -> {
                        if (args[0] <= 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                        log10(args[0])
                    }
                    2 -> {
                        if (args[0] <= 0.0 || args[0] == 1.0 || args[1] <= 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                        ln(args[1]) / ln(args[0])
                    }
                    else -> throw MathEvalException(MathErrorCode.ARG_COUNT, name)
                }
                "exp" -> { requireArgs(name, args, 1); exp(args[0]) }
                "sqrt" -> {
                    requireArgs(name, args, 1)
                    if (args[0] < 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    sqrt(args[0])
                }
                "cbrt" -> { requireArgs(name, args, 1); cbrt(args[0]) }
                "root" -> {
                    requireArgs(name, args, 2)
                    val n = args[0]; val x = args[1]
                    if (n == 0.0) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    if (x < 0.0) {
                        val intN = n.toLong()
                        if (abs(n - intN) < 1e-12 && intN % 2 != 0L) -abs(x).pow(1.0 / n)
                        else throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    } else x.pow(1.0 / n)
                }
                "abs" -> { requireArgs(name, args, 1); abs(args[0]) }
                "floor" -> { requireArgs(name, args, 1); floor(args[0]) }
                "ceil" -> { requireArgs(name, args, 1); ceil(args[0]) }
                "round" -> { requireArgs(name, args, 1); round(args[0]) }
                "sign" -> { requireArgs(name, args, 1); sign(args[0]) }
                "pow" -> { requireArgs(name, args, 2); args[0].pow(args[1]) }
                "deg" -> { requireArgs(name, args, 1); args[0] * 180.0 / PI }
                "rad" -> { requireArgs(name, args, 1); args[0] * PI / 180.0 }
                "npr", "p" -> {
                    requireArgs(name, args, 2)
                    val n = args[0].toLong(); val r = args[1].toLong()
                    if (args[0] < 0 || args[1] < 0 || abs(args[0] - n) > 1e-9 || abs(args[1] - r) > 1e-9 || r > n)
                        throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    permutation(n, r)
                }
                "ncr", "c" -> {
                    requireArgs(name, args, 2)
                    val n = args[0].toLong(); val r = args[1].toLong()
                    if (args[0] < 0 || args[1] < 0 || abs(args[0] - n) > 1e-9 || abs(args[1] - r) > 1e-9 || r > n)
                        throw MathEvalException(MathErrorCode.DOMAIN_ERROR, name)
                    combination(n, r)
                }
                "gcd" -> { requireArgs(name, args, 2); gcd(abs(args[0].toLong()), abs(args[1].toLong())).toDouble() }
                "lcm" -> {
                    requireArgs(name, args, 2)
                    val a = abs(args[0].toLong()); val b = abs(args[1].toLong())
                    if (a == 0L || b == 0L) 0.0 else ((a / gcd(a, b)) * b).toDouble()
                }
                "mod" -> {
                    requireArgs(name, args, 2)
                    if (args[1] == 0.0) throw MathEvalException(MathErrorCode.MOD_ZERO)
                    args[0] % args[1]
                }
                "min" -> {
                    if (args.isEmpty()) throw MathEvalException(MathErrorCode.ARG_COUNT, name)
                    args.min()
                }
                "max" -> {
                    if (args.isEmpty()) throw MathEvalException(MathErrorCode.ARG_COUNT, name)
                    args.max()
                }
                else -> throw MathEvalException(MathErrorCode.UNKNOWN_FUNC, name)
            }
        }

        private fun computeFactorial(x: Double): Double {
            if (x < 0 || abs(x - round(x)) > 1e-9) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, "!")
            val n = round(x).toInt()
            if (n > 170) throw MathEvalException(MathErrorCode.OVERFLOW)
            var res = 1.0
            for (i in 2..n) res *= i
            return res
        }

        private fun permutation(n: Long, r: Long): Double {
            var res = BigInteger.ONE
            for (i in 0 until r) res = res.multiply(BigInteger.valueOf(n - i))
            return res.toDouble()
        }

        private fun combination(n: Long, r: Long): Double {
            val k = min(r, n - r)
            var res = BigInteger.ONE
            for (i in 1..k) res = res.multiply(BigInteger.valueOf(n - k + i)).divide(BigInteger.valueOf(i))
            return res.toDouble()
        }

        private fun gcd(a: Long, b: Long): Long {
            var x = a; var y = b
            while (y != 0L) { val t = x % y; x = y; y = t }
            return x
        }
    }

    // --- Complex Field ℂ Parser & Evaluator ---
    private class ComplexParser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit,
        private val ans: ComplexNumber,
        private val customVars: Map<String, Double>,
    ) {
        private var pos = 0
        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): ComplexNumber = parseAddSub()

        private fun parseAddSub(): ComplexNumber {
            var left = parseMulDiv()
            while (peek()?.type == TokenType.PLUS || peek()?.type == TokenType.MINUS) {
                val op = consume()
                val right = parseMulDiv()
                left = if (op.type == TokenType.PLUS) {
                    ComplexNumber(left.real + right.real, left.imag + right.imag)
                } else {
                    ComplexNumber(left.real - right.real, left.imag - right.imag)
                }
            }
            return left
        }

        private fun parseMulDiv(): ComplexNumber {
            var left = parseUnary()
            while (peek()?.type == TokenType.MUL || peek()?.type == TokenType.DIV) {
                val op = consume()
                val right = parseUnary()
                left = if (op.type == TokenType.MUL) {
                    cMul(left, right)
                } else {
                    cDiv(left, right)
                }
            }
            return left
        }

        private fun parseUnary(): ComplexNumber = when (peek()?.type) {
            TokenType.PLUS -> { consume(); parseUnary() }
            TokenType.MINUS -> { consume(); val v = parseUnary(); ComplexNumber(-v.real, -v.imag) }
            else -> parsePolarAndPower()
        }

        private fun parsePolarAndPower(): ComplexNumber {
            var base = parsePostfix()
            while (peek()?.type == TokenType.ANGLE || peek()?.type == TokenType.POW) {
                val op = consume()
                val rhs = parseUnary()
                base = if (op.type == TokenType.ANGLE) {
                    if (abs(base.imag) > 1e-12 || abs(rhs.imag) > 1e-12) {
                        throw MathEvalException(MathErrorCode.DOMAIN_ERROR, "∠")
                    }
                    val rad = when (angleUnit) {
                        AngleUnit.DEG -> rhs.real * PI / 180.0
                        AngleUnit.RAD -> rhs.real
                        AngleUnit.GRAD -> rhs.real * PI / 200.0
                    }
                    ComplexNumber(base.real * cos(rad), base.real * sin(rad))
                } else {
                    cPow(base, rhs)
                }
            }
            return base
        }

        private fun parsePostfix(): ComplexNumber {
            var v = parsePrimary()
            while (peek()?.type == TokenType.PERCENT) {
                consume()
                v = ComplexNumber(v.real / 100.0, v.imag / 100.0)
            }
            return v
        }

        private fun parsePrimary(): ComplexNumber {
            val t = peek() ?: throw MathEvalException(MathErrorCode.SYNTAX)
            return when (t.type) {
                TokenType.NUMBER -> { consume(); ComplexNumber(t.numValue, 0.0) }
                TokenType.LPAREN -> {
                    consume()
                    val v = parseExpression()
                    if (peek()?.type != TokenType.RPAREN) throw MathEvalException(MathErrorCode.MISSING_PAREN)
                    consume()
                    v
                }
                TokenType.IDENTIFIER -> {
                    consume()
                    val name = t.text.lowercase()
                    if (peek()?.type == TokenType.LPAREN) {
                        consume()
                        val args = mutableListOf<ComplexNumber>()
                        if (peek()?.type != TokenType.RPAREN) {
                            args.add(parseExpression())
                            while (peek()?.type == TokenType.COMMA) {
                                consume()
                                args.add(parseExpression())
                            }
                        }
                        if (peek()?.type != TokenType.RPAREN) throw MathEvalException(MathErrorCode.MISSING_PAREN)
                        consume()
                        evalComplexFunc(name, args)
                    } else {
                        when (name) {
                            "i" -> ComplexNumber(0.0, 1.0)
                            "ans" -> ans
                            else -> {
                                val realVal = customVars[t.text] ?: customVars[name] ?: ScientificConstants.lookupMap[name]
                                    ?: throw MathEvalException(MathErrorCode.UNKNOWN_VAR, t.text)
                                ComplexNumber(realVal, 0.0)
                            }
                        }
                    }
                }
                else -> throw MathEvalException(MathErrorCode.SYNTAX, t.text)
            }
        }

        private fun cMul(a: ComplexNumber, b: ComplexNumber) = ComplexNumber(
            a.real * b.real - a.imag * b.imag,
            a.real * b.imag + a.imag * b.real,
        )

        private fun cDiv(a: ComplexNumber, b: ComplexNumber): ComplexNumber {
            val denom = b.real * b.real + b.imag * b.imag
            if (denom < 1e-24) throw MathEvalException(MathErrorCode.DIV_ZERO)
            return ComplexNumber(
                (a.real * b.real + a.imag * b.imag) / denom,
                (a.imag * b.real - a.real * b.imag) / denom,
            )
        }

        private fun cExp(z: ComplexNumber): ComplexNumber {
            val e = exp(z.real)
            return ComplexNumber(e * cos(z.imag), e * sin(z.imag))
        }

        private fun cLn(z: ComplexNumber): ComplexNumber {
            val r = hypot(z.real, z.imag)
            if (r < 1e-24) throw MathEvalException(MathErrorCode.DOMAIN_ERROR, "ln")
            return ComplexNumber(ln(r), atan2(z.imag, z.real))
        }

        private fun cPow(base: ComplexNumber, expVal: ComplexNumber): ComplexNumber {
            if (abs(base.real) < 1e-15 && abs(base.imag) < 1e-15) {
                return if (abs(expVal.real) < 1e-15 && abs(expVal.imag) < 1e-15) ComplexNumber(1.0, 0.0)
                else ComplexNumber(0.0, 0.0)
            }
            return cExp(cMul(expVal, cLn(base)))
        }

        private fun cSqrt(z: ComplexNumber): ComplexNumber {
            val r = hypot(z.real, z.imag)
            val real = sqrt((r + z.real) / 2.0)
            val imag = (if (z.imag >= 0) 1.0 else -1.0) * sqrt(max(0.0, (r - z.real) / 2.0))
            return ComplexNumber(real, imag)
        }

        private fun evalComplexFunc(name: String, args: List<ComplexNumber>): ComplexNumber {
            if (args.size != 1) throw MathEvalException(MathErrorCode.ARG_COUNT, name)
            val z = args[0]
            return when (name) {
                "sqrt" -> cSqrt(z)
                "exp" -> cExp(z)
                "ln" -> cLn(z)
                "log", "log10" -> cDiv(cLn(z), ComplexNumber(ln(10.0), 0.0))
                "log2" -> cDiv(cLn(z), ComplexNumber(ln(2.0), 0.0))
                "abs" -> ComplexNumber(hypot(z.real, z.imag), 0.0)
                "conj" -> ComplexNumber(z.real, -z.imag)
                "re" -> ComplexNumber(z.real, 0.0)
                "im" -> ComplexNumber(z.imag, 0.0)
                "arg" -> {
                    val rad = atan2(z.imag, z.real)
                    val out = when (angleUnit) {
                        AngleUnit.DEG -> rad * 180.0 / PI
                        AngleUnit.RAD -> rad
                        AngleUnit.GRAD -> rad * 200.0 / PI
                    }
                    ComplexNumber(out, 0.0)
                }
                "sin" -> ComplexNumber(sin(z.real) * cosh(z.imag), cos(z.real) * sinh(z.imag))
                "cos" -> ComplexNumber(cos(z.real) * cosh(z.imag), -sin(z.real) * sinh(z.imag))
                "tan" -> {
                    val s = ComplexNumber(sin(z.real) * cosh(z.imag), cos(z.real) * sinh(z.imag))
                    val c = ComplexNumber(cos(z.real) * cosh(z.imag), -sin(z.real) * sinh(z.imag))
                    cDiv(s, c)
                }
                else -> throw MathEvalException(MathErrorCode.COMPLEX_NOT_SUPPORTED, name)
            }
        }
    }

    fun cleanFloatingNoise(value: Double): Double {
        if (abs(value) < 1e-13) return 0.0
        val rounded = round(value)
        if (abs(value - rounded) < 1e-12 && abs(value) < 1e14) {
            return rounded
        }
        return value
    }

    fun formatNumber(
        value: Double,
        precision: Int = 10,
        useGrouping: Boolean = true,
        formatStyle: NumberFormatStyle = NumberFormatStyle.INTERNATIONAL,
    ): String {
        if (value.isNaN()) return "NaN"
        if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
        val cleaned = cleanFloatingNoise(value)
        if (cleaned == 0.0) return "0"

        val decimalChar = if (formatStyle == NumberFormatStyle.EUROPEAN) ',' else '.'
        val groupChar = when (formatStyle) {
            NumberFormatStyle.INTERNATIONAL -> ','
            NumberFormatStyle.EUROPEAN -> '.'
            NumberFormatStyle.ISO_SPACE -> ' '
        }

        val absVal = abs(cleaned)
        if (absVal >= 1e13 || (absVal > 0 && absVal < 1e-8)) {
            val bd = BigDecimal(cleaned, MathContext(min(precision, 12), RoundingMode.HALF_UP))
                .stripTrailingZeros()
            return bd.toString().replace('.', decimalChar)
        }

        val roundedBd = BigDecimal.valueOf(cleaned)
            .setScale(precision, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val plain = roundedBd.toPlainString()
        val parts = plain.split(".")
        val intPart = parts[0]
        if (!useGrouping) {
            return if (parts.size > 1) "$intPart$decimalChar${parts[1]}" else intPart
        }

        val isNeg = intPart.startsWith("-")
        val digits = if (isNeg) intPart.substring(1) else intPart
        val grouped = buildString {
            for (i in digits.indices) {
                if (i > 0 && (digits.length - i) % 3 == 0) append(groupChar)
                append(digits[i])
            }
        }
        val signedInt = if (isNeg) "-$grouped" else grouped
        return if (parts.size > 1) "$signedInt$decimalChar${parts[1]}" else signedInt
    }
}
