package com.example.domain.math

enum class ConversionCategory(val titleUz: String) {
    CURRENCY("Valyuta"),
    LENGTH("Uzunlik"),
    MASS("Og‘irlik"),
    TEMPERATURE("Harorat"),
    AREA("Yuza"),
    VOLUME("Hajm"),
    SPEED("Tezlik"),
    TIME("Vaqt"),
    DATA("Ma’lumot")
}

data class ConversionUnit(
    val code: String,
    val nameUz: String,
    val symbol: String,
    val toBaseFactor: Double = 1.0 // Factor to category base unit (ignored for Temperature & Currency)
)

object UnitConverterEngine {

    val defaultCurrencyRatesFromUsd: Map<String, Double> = mapOf(
        "USD" to 1.0,
        "UZS" to 12850.0,
        "EUR" to 0.92,
        "RUB" to 96.5,
        "GBP" to 0.79,
        "TRY" to 34.4,
        "KZT" to 495.0,
        "CNY" to 7.24,
        "AED" to 3.67,
        "KRW" to 1395.0,
        "JPY" to 154.0
    )

    fun unitsFor(category: ConversionCategory): List<ConversionUnit> = when (category) {
        ConversionCategory.CURRENCY -> listOf(
            ConversionUnit("USD", "AQSH dollari", "$"),
            ConversionUnit("UZS", "O‘zbekiston so‘mi", "so‘m"),
            ConversionUnit("EUR", "Yevro", "€"),
            ConversionUnit("RUB", "Rossiya rubli", "₽"),
            ConversionUnit("GBP", "Funt sterling", "£"),
            ConversionUnit("TRY", "Turk lirasi", "₺"),
            ConversionUnit("KZT", "Qozog‘iston tengesi", "₸"),
            ConversionUnit("CNY", "Xitoy yuani", "¥"),
            ConversionUnit("AED", "BAA dirhami", "AED"),
            ConversionUnit("KRW", "Koreya voni", "₩"),
            ConversionUnit("JPY", "Yapon iyenasi", "¥")
        )
        ConversionCategory.LENGTH -> listOf(
            ConversionUnit("m", "Metr", "m", 1.0),
            ConversionUnit("km", "Kilometr", "km", 1000.0),
            ConversionUnit("cm", "Santimetr", "cm", 0.01),
            ConversionUnit("mm", "Millimetr", "mm", 0.001),
            ConversionUnit("mi", "Mil", "mi", 1609.344),
            ConversionUnit("yd", "Yard", "yd", 0.9144),
            ConversionUnit("ft", "Fut", "ft", 0.3048),
            ConversionUnit("in", "Dyum", "in", 0.0254)
        )
        ConversionCategory.MASS -> listOf(
            ConversionUnit("kg", "Kilogramm", "kg", 1.0),
            ConversionUnit("g", "Gramm", "g", 0.001),
            ConversionUnit("mg", "Milligramm", "mg", 0.000001),
            ConversionUnit("t", "Tonna", "t", 1000.0),
            ConversionUnit("lb", "Funt", "lb", 0.45359237),
            ConversionUnit("oz", "Unsiya", "oz", 0.0283495231)
        )
        ConversionCategory.TEMPERATURE -> listOf(
            ConversionUnit("C", "Selsiy", "°C"),
            ConversionUnit("F", "Farengeyt", "°F"),
            ConversionUnit("K", "Kelvin", "K")
        )
        ConversionCategory.AREA -> listOf(
            ConversionUnit("m2", "Kvadrat metr", "m²", 1.0),
            ConversionUnit("km2", "Kvadrat kilometr", "km²", 1_000_000.0),
            ConversionUnit("ha", "Gektar", "ga", 10_000.0),
            ConversionUnit("cm2", "Kvadrat santimetr", "cm²", 0.0001),
            ConversionUnit("ft2", "Kvadrat fut", "ft²", 0.09290304),
            ConversionUnit("ac", "Akr", "acre", 4046.8564224)
        )
        ConversionCategory.VOLUME -> listOf(
            ConversionUnit("l", "Litr", "L", 1.0),
            ConversionUnit("ml", "Millilitr", "mL", 0.001),
            ConversionUnit("m3", "Kub metr", "m³", 1000.0),
            ConversionUnit("gal", "Gallon (US)", "gal", 3.785411784),
            ConversionUnit("cup", "Stakan (US)", "cup", 0.2365882365),
            ConversionUnit("tsp", "Choy qoshiq", "tsp", 0.00492892159)
        )
        ConversionCategory.SPEED -> listOf(
            ConversionUnit("kmh", "km/soat", "km/h", 1.0 / 3.6),
            ConversionUnit("ms", "m/soniya", "m/s", 1.0),
            ConversionUnit("mph", "mil/soat", "mph", 0.44704),
            ConversionUnit("kn", "Uzel", "kn", 0.514444444)
        )
        ConversionCategory.TIME -> listOf(
            ConversionUnit("s", "Soniya", "s", 1.0),
            ConversionUnit("ms", "Millisoniya", "ms", 0.001),
            ConversionUnit("min", "Daqiqa", "min", 60.0),
            ConversionUnit("h", "Soat", "soat", 3600.0),
            ConversionUnit("d", "Kun", "kun", 86400.0),
            ConversionUnit("w", "Hafta", "hafta", 604800.0),
            ConversionUnit("y", "Yil", "yil", 31536000.0)
        )
        ConversionCategory.DATA -> listOf(
            ConversionUnit("MB", "Megabayt", "MB", 1024.0 * 1024.0),
            ConversionUnit("GB", "Gigabayt", "GB", 1024.0 * 1024.0 * 1024.0),
            ConversionUnit("TB", "Terabayt", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0),
            ConversionUnit("KB", "Kilobayt", "KB", 1024.0),
            ConversionUnit("B", "Bayt", "B", 1.0)
        )
    }

    fun convert(
        value: Double,
        category: ConversionCategory,
        from: ConversionUnit,
        to: ConversionUnit,
        currencyRatesFromUsd: Map<String, Double> = defaultCurrencyRatesFromUsd
    ): Double {
        if (from.code == to.code) return value
        return when (category) {
            ConversionCategory.TEMPERATURE -> {
                val celsius = when (from.code) {
                    "C" -> value
                    "F" -> (value - 32.0) * 5.0 / 9.0
                    "K" -> value - 273.15
                    else -> value
                }
                when (to.code) {
                    "C" -> celsius
                    "F" -> celsius * 9.0 / 5.0 + 32.0
                    "K" -> celsius + 273.15
                    else -> celsius
                }
            }
            ConversionCategory.CURRENCY -> {
                val fromRate = currencyRatesFromUsd[from.code]
                    ?: defaultCurrencyRatesFromUsd[from.code]
                    ?: 1.0
                val toRate = currencyRatesFromUsd[to.code]
                    ?: defaultCurrencyRatesFromUsd[to.code]
                    ?: 1.0
                val inUsd = value / fromRate
                inUsd * toRate
            }
            else -> {
                val inBase = value * from.toBaseFactor
                inBase / to.toBaseFactor
            }
        }
    }
}
