package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

enum class FormulaCategory {
    PHYSICS,
    ELECTRICAL,
    MECHANICS,
    GEOMETRY,
    THERMODYNAMICS,
}

data class FormulaVariable(
    val symbol: String,
    val unit: String,
    val labelFa: String,
    val labelEn: String,
    val labelAr: String,
    val defaultValue: String = "",
)

data class EngineeringFormula(
    val id: String,
    val category: FormulaCategory,
    val equationText: String,
    val titleFa: String,
    val titleEn: String,
    val titleAr: String,
    val variables: List<FormulaVariable>,
    val solver: (targetSymbol: String, known: Map<String, Double>) -> Result<Double>,
)

object FormulaLibraryEngine {

    val formulas: List<EngineeringFormula> = listOf(
        // --- Electrical ---
        EngineeringFormula(
            id = "ohms_law",
            category = FormulaCategory.ELECTRICAL,
            equationText = "V = I × R",
            titleFa = "قانون اهم",
            titleEn = "Ohm's Law",
            titleAr = "قانون أوم",
            variables = listOf(
                FormulaVariable("V", "V", "ولتاژ", "Voltage", "الجهد", "12"),
                FormulaVariable("I", "A", "جریان", "Current", "التيار", "2"),
                FormulaVariable("R", "Ω", "مقاومت", "Resistance", "المقاومة", "6"),
            ),
            solver = { target, k ->
                when (target) {
                    "V" -> Result.success(k.getValue("I") * k.getValue("R"))
                    "I" -> if (k.getValue("R") == 0.0) Result.failure(ArithmeticException("R = 0")) else Result.success(k.getValue("V") / k.getValue("R"))
                    else -> if (k.getValue("I") == 0.0) Result.failure(ArithmeticException("I = 0")) else Result.success(k.getValue("V") / k.getValue("I"))
                }
            },
        ),
        EngineeringFormula(
            id = "elec_power",
            category = FormulaCategory.ELECTRICAL,
            equationText = "P = V × I",
            titleFa = "توان الکتریکی DC",
            titleEn = "Electrical Power",
            titleAr = "القدرة الكهربائية",
            variables = listOf(
                FormulaVariable("P", "W", "توان", "Power", "القدرة", "240"),
                FormulaVariable("V", "V", "ولتاژ", "Voltage", "الجهد", "12"),
                FormulaVariable("I", "A", "جریان", "Current", "التيار", "20"),
            ),
            solver = { target, k ->
                when (target) {
                    "P" -> Result.success(k.getValue("V") * k.getValue("I"))
                    "V" -> if (k.getValue("I") == 0.0) Result.failure(ArithmeticException("I = 0")) else Result.success(k.getValue("P") / k.getValue("I"))
                    else -> if (k.getValue("V") == 0.0) Result.failure(ArithmeticException("V = 0")) else Result.success(k.getValue("P") / k.getValue("V"))
                }
            },
        ),
        EngineeringFormula(
            id = "lc_resonance",
            category = FormulaCategory.ELECTRICAL,
            equationText = "f = 1 / (2π√(L·C))",
            titleFa = "فرکانس تشدید LC",
            titleEn = "LC Resonant Frequency",
            titleAr = "تردد الرنين LC",
            variables = listOf(
                FormulaVariable("f", "Hz", "فرکانس تشدید", "Frequency", "التردد", "159154.9"),
                FormulaVariable("L", "H", "اندوکتانس", "Inductance", "الحث", "0.001"),
                FormulaVariable("C", "F", "ظرفیت خازن", "Capacitance", "السعة", "0.000001"),
            ),
            solver = { target, k ->
                when (target) {
                    "f" -> {
                        val l = k.getValue("L"); val c = k.getValue("C")
                        if (l <= 0 || c <= 0) Result.failure(IllegalArgumentException("L, C > 0"))
                        else Result.success(1.0 / (2.0 * PI * sqrt(l * c)))
                    }
                    "L" -> {
                        val f = k.getValue("f"); val c = k.getValue("C")
                        if (f <= 0 || c <= 0) Result.failure(IllegalArgumentException("f, C > 0"))
                        else Result.success(1.0 / ((2.0 * PI * f).pow(2) * c))
                    }
                    else -> {
                        val f = k.getValue("f"); val l = k.getValue("L")
                        if (f <= 0 || l <= 0) Result.failure(IllegalArgumentException("f, L > 0"))
                        else Result.success(1.0 / ((2.0 * PI * f).pow(2) * l))
                    }
                }
            },
        ),

        // --- Physics ---
        EngineeringFormula(
            id = "kinetic_energy",
            category = FormulaCategory.PHYSICS,
            equationText = "E = ½ · m · v²",
            titleFa = "انرژی جنبشی",
            titleEn = "Kinetic Energy",
            titleAr = "الطاقة الحركية",
            variables = listOf(
                FormulaVariable("E", "J", "انرژی جنبشی", "Kinetic Energy", "الطاقة الحركية", "500"),
                FormulaVariable("m", "kg", "جرم", "Mass", "الكتلة", "10"),
                FormulaVariable("v", "m/s", "سرعت", "Velocity", "السرعة", "10"),
            ),
            solver = { target, k ->
                when (target) {
                    "E" -> Result.success(0.5 * k.getValue("m") * k.getValue("v").pow(2))
                    "m" -> {
                        val v = k.getValue("v")
                        if (v == 0.0) Result.failure(ArithmeticException("v = 0")) else Result.success(2.0 * k.getValue("E") / (v * v))
                    }
                    else -> {
                        val e = k.getValue("E"); val m = k.getValue("m")
                        if (m <= 0 || e < 0) Result.failure(IllegalArgumentException("m > 0, E >= 0"))
                        else Result.success(sqrt(2.0 * e / m))
                    }
                }
            },
        ),
        EngineeringFormula(
            id = "gravitation",
            category = FormulaCategory.PHYSICS,
            equationText = "F = G·m₁·m₂ / r²",
            titleFa = "نیروی گرانش عمومی نیوتن",
            titleEn = "Universal Gravitation",
            titleAr = "الجاذبية الكونية",
            variables = listOf(
                FormulaVariable("F", "N", "نیروی گرانش", "Force", "القوة", "6.6743e-9"),
                FormulaVariable("m1", "kg", "جرم اول", "Mass 1", "الكتلة الأولى", "100"),
                FormulaVariable("m2", "kg", "جرم دوم", "Mass 2", "الكتلة الثانية", "100"),
                FormulaVariable("r", "m", "فاصله مراکز", "Distance", "المسافة", "10"),
            ),
            solver = { target, k ->
                val g = 6.67430e-11
                when (target) {
                    "F" -> {
                        val r = k.getValue("r")
                        if (r == 0.0) Result.failure(ArithmeticException("r = 0"))
                        else Result.success(g * k.getValue("m1") * k.getValue("m2") / (r * r))
                    }
                    "m1" -> {
                        val m2 = k.getValue("m2")
                        if (m2 == 0.0) Result.failure(ArithmeticException("m2 = 0"))
                        else Result.success(k.getValue("F") * k.getValue("r").pow(2) / (g * m2))
                    }
                    "m2" -> {
                        val m1 = k.getValue("m1")
                        if (m1 == 0.0) Result.failure(ArithmeticException("m1 = 0"))
                        else Result.success(k.getValue("F") * k.getValue("r").pow(2) / (g * m1))
                    }
                    else -> {
                        val f = k.getValue("F"); val prod = g * k.getValue("m1") * k.getValue("m2")
                        if (f <= 0 || prod < 0) Result.failure(IllegalArgumentException("F > 0"))
                        else Result.success(sqrt(prod / f))
                    }
                }
            },
        ),

        // --- Mechanics & Fluids ---
        EngineeringFormula(
            id = "stress_axial",
            category = FormulaCategory.MECHANICS,
            equationText = "σ = F / A",
            titleFa = "تنش محوری",
            titleEn = "Axial Stress",
            titleAr = "الإجهاد المحوري",
            variables = listOf(
                FormulaVariable("σ", "Pa", "تنش", "Stress", "الإجهاد", "200000"),
                FormulaVariable("F", "N", "نیرو", "Force", "القوة", "1000"),
                FormulaVariable("A", "m²", "سطح مقطع", "Cross-Section Area", "المساحة", "0.005"),
            ),
            solver = { target, k ->
                when (target) {
                    "σ" -> if (k.getValue("A") == 0.0) Result.failure(ArithmeticException("A = 0")) else Result.success(k.getValue("F") / k.getValue("A"))
                    "F" -> Result.success(k.getValue("σ") * k.getValue("A"))
                    else -> if (k.getValue("σ") == 0.0) Result.failure(ArithmeticException("σ = 0")) else Result.success(k.getValue("F") / k.getValue("σ"))
                }
            },
        ),
        EngineeringFormula(
            id = "reynolds_number",
            category = FormulaCategory.MECHANICS,
            equationText = "Re = (ρ · v · D) / μ",
            titleFa = "عدد رینولدز در مکانیک سیالات",
            titleEn = "Reynolds Number",
            titleAr = "رقم رينولدز",
            variables = listOf(
                FormulaVariable("Re", "—", "عدد رینولدز", "Reynolds Number", "رقم رينولدز", "200000"),
                FormulaVariable("ρ", "kg/m³", "چگالی سیال", "Fluid Density", "الكثافة", "1000"),
                FormulaVariable("v", "m/s", "سرعت جریان", "Velocity", "السرعة", "2"),
                FormulaVariable("D", "m", "قطر هیدرولیکی", "Diameter", "القطر", "0.1"),
                FormulaVariable("μ", "Pa·s", "گرانروی دینامیکی", "Dynamic Viscosity", "اللزوجة", "0.001"),
            ),
            solver = { target, k ->
                when (target) {
                    "Re" -> if (k.getValue("μ") == 0.0) Result.failure(ArithmeticException("μ = 0")) else Result.success(k.getValue("ρ") * k.getValue("v") * k.getValue("D") / k.getValue("μ"))
                    "μ" -> if (k.getValue("Re") == 0.0) Result.failure(ArithmeticException("Re = 0")) else Result.success(k.getValue("ρ") * k.getValue("v") * k.getValue("D") / k.getValue("Re"))
                    "v" -> {
                        val denom = k.getValue("ρ") * k.getValue("D")
                        if (denom == 0.0) Result.failure(ArithmeticException("0")) else Result.success(k.getValue("Re") * k.getValue("μ") / denom)
                    }
                    "D" -> {
                        val denom = k.getValue("ρ") * k.getValue("v")
                        if (denom == 0.0) Result.failure(ArithmeticException("0")) else Result.success(k.getValue("Re") * k.getValue("μ") / denom)
                    }
                    else -> {
                        val denom = k.getValue("v") * k.getValue("D")
                        if (denom == 0.0) Result.failure(ArithmeticException("0")) else Result.success(k.getValue("Re") * k.getValue("μ") / denom)
                    }
                }
            },
        ),

        // --- Thermodynamics ---
        EngineeringFormula(
            id = "ideal_gas",
            category = FormulaCategory.THERMODYNAMICS,
            equationText = "P · V = n · R · T",
            titleFa = "قانون گاز ایده‌آل",
            titleEn = "Ideal Gas Law",
            titleAr = "قانون الغاز المثالي",
            variables = listOf(
                FormulaVariable("P", "Pa", "فشار", "Pressure", "الضغط", "101325"),
                FormulaVariable("V", "m³", "حجم", "Volume", "الحجم", "0.0244"),
                FormulaVariable("n", "mol", "تعداد مول", "Moles", "عدد المولات", "1"),
                FormulaVariable("T", "K", "دمای مطلق", "Temperature", "درجة الحرارة", "298.15"),
            ),
            solver = { target, k ->
                val rGas = 8.314462618
                when (target) {
                    "P" -> if (k.getValue("V") == 0.0) Result.failure(ArithmeticException("V = 0")) else Result.success(k.getValue("n") * rGas * k.getValue("T") / k.getValue("V"))
                    "V" -> if (k.getValue("P") == 0.0) Result.failure(ArithmeticException("P = 0")) else Result.success(k.getValue("n") * rGas * k.getValue("T") / k.getValue("P"))
                    "n" -> if (k.getValue("T") == 0.0) Result.failure(ArithmeticException("T = 0")) else Result.success(k.getValue("P") * k.getValue("V") / (rGas * k.getValue("T")))
                    else -> if (k.getValue("n") == 0.0) Result.failure(ArithmeticException("n = 0")) else Result.success(k.getValue("P") * k.getValue("V") / (k.getValue("n") * rGas))
                }
            },
        ),

        // --- Geometry ---
        EngineeringFormula(
            id = "cylinder_volume",
            category = FormulaCategory.GEOMETRY,
            equationText = "V = π · r² · h",
            titleFa = "حجم استوانه",
            titleEn = "Cylinder Volume",
            titleAr = "حجم الأسطوانة",
            variables = listOf(
                FormulaVariable("V", "m³", "حجم", "Volume", "الحجم", "314.159"),
                FormulaVariable("r", "m", "شعاع قاعده", "Radius", "نصف القطر", "5"),
                FormulaVariable("h", "m", "ارتفاع", "Height", "الارتفاع", "4"),
            ),
            solver = { target, k ->
                when (target) {
                    "V" -> Result.success(PI * k.getValue("r").pow(2) * k.getValue("h"))
                    "h" -> {
                        val r = k.getValue("r")
                        if (r == 0.0) Result.failure(ArithmeticException("r = 0")) else Result.success(k.getValue("V") / (PI * r * r))
                    }
                    else -> {
                        val v = k.getValue("V"); val h = k.getValue("h")
                        if (h <= 0 || v < 0) Result.failure(IllegalArgumentException("h > 0, V >= 0")) else Result.success(sqrt(v / (PI * h)))
                    }
                }
            },
        ),
        EngineeringFormula(
            id = "sphere_volume",
            category = FormulaCategory.GEOMETRY,
            equationText = "V = (4/3) · π · r³",
            titleFa = "حجم کره",
            titleEn = "Sphere Volume",
            titleAr = "حجم الكرة",
            variables = listOf(
                FormulaVariable("V", "m³", "حجم کره", "Volume", "الحجم", "523.599"),
                FormulaVariable("r", "m", "شعاع کره", "Radius", "نصف القطر", "5"),
            ),
            solver = { target, k ->
                when (target) {
                    "V" -> Result.success((4.0 / 3.0) * PI * k.getValue("r").pow(3))
                    else -> {
                        val v = k.getValue("V")
                        if (v < 0) Result.failure(IllegalArgumentException("V >= 0"))
                        else Result.success(kotlin.math.cbrt((3.0 * v) / (4.0 * PI)))
                    }
                }
            },
        ),
    )
}
