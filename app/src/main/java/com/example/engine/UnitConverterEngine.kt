package com.example.engine

import kotlin.math.PI

enum class UnitCategory(val nameFa: String, val nameEn: String) {
    LENGTH("طول", "Length"),
    MASS("جرم و وزن", "Mass"),
    TEMPERATURE("دما", "Temperature"),
    AREA("مساحت", "Area"),
    VOLUME("حجم", "Volume"),
    SPEED("سرعت", "Speed"),
    TIME("زمان", "Time"),
    DATA("داده دیجیتال", "Digital Data"),
    ENERGY("انرژی", "Energy"),
    POWER("توان", "Power"),
    PRESSURE("فشار", "Pressure"),
    ANGLE("زاویه", "Angle"),
}

data class UnitItem(
    val id: String,
    val symbol: String,
    val nameFa: String,
    val nameEn: String,
    val toBaseFactor: Double = 1.0,
)

object UnitConverterEngine {

    val unitsByCategory: Map<UnitCategory, List<UnitItem>> = mapOf(
        UnitCategory.LENGTH to listOf(
            UnitItem("m", "m", "متر", "Meter", 1.0),
            UnitItem("km", "km", "کیلومتر", "Kilometer", 1000.0),
            UnitItem("cm", "cm", "سانتی‌متر", "Centimeter", 0.01),
            UnitItem("mm", "mm", "میلی‌متر", "Millimeter", 0.001),
            UnitItem("um", "μm", "میکرومتر", "Micrometer", 1e-6),
            UnitItem("nm", "nm", "نانومتر", "Nanometer", 1e-9),
            UnitItem("mi", "mi", "مایل", "Mile", 1609.344),
            UnitItem("yd", "yd", "یارد", "Yard", 0.9144),
            UnitItem("ft", "ft", "فوت", "Foot", 0.3048),
            UnitItem("in", "in", "اینچ", "Inch", 0.0254),
            UnitItem("nmi", "nmi", "مایل دریایی", "Nautical Mile", 1852.0),
        ),
        UnitCategory.MASS to listOf(
            UnitItem("kg", "kg", "کیلوگرم", "Kilogram", 1.0),
            UnitItem("g", "g", "گرم", "Gram", 0.001),
            UnitItem("mg", "mg", "میلی‌گرم", "Milligram", 1e-6),
            UnitItem("t", "t", "تن متریک", "Metric Ton", 1000.0),
            UnitItem("lb", "lb", "پوند", "Pound", 0.45359237),
            UnitItem("oz", "oz", "اونس", "Ounce", 0.028349523125),
            UnitItem("ct", "ct", "قیراط", "Carat", 0.0002),
            UnitItem("mesghal", "مثقال", "مثقال شرعی/بازار", "Mesghal (4.6083g)", 0.0046083),
        ),
        UnitCategory.TEMPERATURE to listOf(
            UnitItem("c", "°C", "سلسیوس (سانتی‌گراد)", "Celsius", 1.0),
            UnitItem("f", "°F", "فارنهایت", "Fahrenheit", 1.0),
            UnitItem("k", "K", "کلوین", "Kelvin", 1.0),
            UnitItem("r", "°R", "رانکین", "Rankine", 1.0),
        ),
        UnitCategory.AREA to listOf(
            UnitItem("m2", "m²", "مترمربع", "Square Meter", 1.0),
            UnitItem("km2", "km²", "کیلومترمربع", "Square Kilometer", 1e6),
            UnitItem("cm2", "cm²", "سانتی‌مترمربع", "Square Centimeter", 1e-4),
            UnitItem("ha", "ha", "هکتار", "Hectare", 10000.0),
            UnitItem("acre", "ac", "جریب (Acre)", "Acre", 4046.8564224),
            UnitItem("ft2", "ft²", "فوت‌مربع", "Square Foot", 0.09290304),
            UnitItem("yd2", "yd²", "یاردمربع", "Square Yard", 0.83612736),
        ),
        UnitCategory.VOLUME to listOf(
            UnitItem("l", "L", "لیتر", "Liter", 1.0),
            UnitItem("ml", "mL", "میلی‌لیتر", "Milliliter", 0.001),
            UnitItem("m3", "m³", "مترمکعب", "Cubic Meter", 1000.0),
            UnitItem("cm3", "cm³", "سانتی‌مترمکعب (cc)", "Cubic Centimeter", 0.001),
            UnitItem("gal", "gal", "گالن آمریکایی", "US Gallon", 3.785411784),
            UnitItem("qt", "qt", "کوارت آمریکایی", "US Quart", 0.946352946),
            UnitItem("floz", "fl oz", "اونس مایع", "US Fluid Ounce", 0.0295735295625),
            UnitItem("bbl", "bbl", "بشکه نفت", "Oil Barrel", 158.987294928),
        ),
        UnitCategory.SPEED to listOf(
            UnitItem("ms", "m/s", "متر بر ثانیه", "Meter/Second", 1.0),
            UnitItem("kmh", "km/h", "کیلومتر بر ساعت", "Kilometer/Hour", 1.0 / 3.6),
            UnitItem("mph", "mph", "مایل بر ساعت", "Mile/Hour", 0.44704),
            UnitItem("kn", "kn", "گره دریایی", "Knot", 1852.0 / 3600.0),
            UnitItem("mach", "Ma", "ماخ (سطح دریا)", "Mach", 340.29),
        ),
        UnitCategory.TIME to listOf(
            UnitItem("s", "s", "ثانیه", "Second", 1.0),
            UnitItem("ms", "ms", "میلی‌ثانیه", "Millisecond", 0.001),
            UnitItem("min", "min", "دقیقه", "Minute", 60.0),
            UnitItem("h", "h", "ساعت", "Hour", 3600.0),
            UnitItem("d", "d", "روز", "Day", 86400.0),
            UnitItem("wk", "wk", "هفته", "Week", 604800.0),
            UnitItem("yr", "yr", "سال (۳۶۵.۲۵ روز)", "Julian Year", 31557600.0),
        ),
        UnitCategory.DATA to listOf(
            UnitItem("b", "bit", "بیت", "Bit", 1.0),
            UnitItem("B", "B", "بایت", "Byte", 8.0),
            UnitItem("KB", "KB", "کیلوبایت (10³)", "Kilobyte", 8_000.0),
            UnitItem("KiB", "KiB", "کیبی‌بایت (2¹⁰)", "Kibibyte", 8_192.0),
            UnitItem("MB", "MB", "مگابایت (10⁶)", "Megabyte", 8_000_000.0),
            UnitItem("MiB", "MiB", "مبی‌بایت (2²⁰)", "Mebibyte", 8_388_608.0),
            UnitItem("GB", "GB", "گیگابایت (10⁹)", "Gigabyte", 8_000_000_000.0),
            UnitItem("GiB", "GiB", "گیبی‌بایت (2³⁰)", "Gibibyte", 8_589_934_592.0),
            UnitItem("TB", "TB", "ترابایت (10¹²)", "Terabyte", 8_000_000_000_000.0),
        ),
        UnitCategory.ENERGY to listOf(
            UnitItem("j", "J", "ژول", "Joule", 1.0),
            UnitItem("kj", "kJ", "کیلوژول", "Kilojoule", 1000.0),
            UnitItem("cal", "cal", "کالری", "Calorie", 4.184),
            UnitItem("kcal", "kcal", "کیلوکالری", "Kilocalorie", 4184.0),
            UnitItem("wh", "Wh", "وات‌ساعت", "Watt-hour", 3600.0),
            UnitItem("kwh", "kWh", "کیلووات‌ساعت", "Kilowatt-hour", 3_600_000.0),
            UnitItem("btu", "BTU", "بی‌تی‌یو", "BTU", 1055.05585262),
            UnitItem("ev", "eV", "الکترون‌ولت", "Electronvolt", 1.602176634e-19),
        ),
        UnitCategory.POWER to listOf(
            UnitItem("w", "W", "وات", "Watt", 1.0),
            UnitItem("kw", "kW", "کیلووات", "Kilowatt", 1000.0),
            UnitItem("mw", "MW", "مگاوات", "Megawatt", 1_000_000.0),
            UnitItem("hp", "hp", "اسب بخار مکانیکی", "Horsepower", 745.69987158227),
            UnitItem("btuh", "BTU/h", "بی‌تی‌یو بر ساعت", "BTU/hour", 0.29307107),
        ),
        UnitCategory.PRESSURE to listOf(
            UnitItem("pa", "Pa", "پاسکال", "Pascal", 1.0),
            UnitItem("kpa", "kPa", "کیلوپاسکال", "Kilopascal", 1000.0),
            UnitItem("bar", "bar", "بار", "Bar", 100_000.0),
            UnitItem("atm", "atm", "اتمسفر استاندارد", "Atmosphere", 101_325.0),
            UnitItem("psi", "psi", "پوند بر اینچ مربع", "PSI", 6894.757293168),
            UnitItem("mmhg", "mmHg", "میلی‌متر جیوه", "mmHg", 133.322387415),
        ),
        UnitCategory.ANGLE to listOf(
            UnitItem("deg", "°", "درجه", "Degree", 1.0),
            UnitItem("rad", "rad", "رادیان", "Radian", 180.0 / PI),
            UnitItem("grad", "gon", "گرادیان", "Gradian", 0.9),
            UnitItem("arcmin", "′", "دقیقه قوسی", "Arcminute", 1.0 / 60.0),
            UnitItem("arcsec", "″", "ثانیه قوسی", "Arcsecond", 1.0 / 3600.0),
            UnitItem("rev", "rev", "دور کامل", "Revolution", 360.0),
        ),
    )

    fun convert(
        value: Double,
        category: UnitCategory,
        from: UnitItem,
        to: UnitItem,
    ): Double {
        if (from.id == to.id) return value
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (from.id) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                "r" -> (value - 491.67) * 5.0 / 9.0
                else -> value
            }
            val result = when (to.id) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                "r" -> (celsius + 273.15) * 9.0 / 5.0
                else -> celsius
            }
            return ScientificEngine.cleanFloatingNoise(result)
        }
        val baseVal = value * from.toBaseFactor
        val result = baseVal / to.toBaseFactor
        return ScientificEngine.cleanFloatingNoise(result)
    }
}
