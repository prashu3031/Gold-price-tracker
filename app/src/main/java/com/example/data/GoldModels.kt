package com.example.data

import com.squareup.moshi.JsonClass
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

const val GRAMS_PER_TROY_OUNCE = 31.1034768

// India retail bullion landed factor: 6% customs duty + 3% GST = 1.06 * 1.03 = 1.0918
const val INDIA_RETAIL_TAX_MULTIPLIER = 1.0918

enum class Market(
    val displayName: String,
    val currencyCode: String,
    val symbol: String,
    val shortLabel: String
) {
    INDIA("India", "INR", "₹", "IN"),
    USA("USA", "USD", "$", "US"),
    BOTH("Both", "INR / USD", "₹ / $", "BOTH")
}

enum class Karat(
    val label: String,
    val subtitle: String,
    val purityRatio: Double
) {
    K24("24K", "99.9% Pure", 1.0),
    K22("22K", "91.6% Hallmark", 22.0 / 24.0),
    K18("18K", "75.0% Jewellery", 18.0 / 24.0)
}

enum class WeightUnit(
    val label: String,
    val subtitle: String,
    val grams: Double
) {
    GRAM_10("10g", "Standard 10g", 10.0),
    GRAM_8("8g", "1 Sovereign", 8.0),
    GRAM_1("1g", "Per Gram", 1.0),
    TROY_OZ("1 oz", "Troy Ounce", GRAMS_PER_TROY_OUNCE)
}

enum class ChartRange(
    val label: String,
    val daysBack: Int,
    val sampleCount: Int
) {
    DAY_1("1D", 1, 24),
    WEEK_1("1W", 7, 7),
    MONTH_1("1M", 30, 14),
    MONTH_3("3M", 90, 16),
    MONTH_6("6M", 180, 16),
    YEAR_1("1Y", 365, 20)
}

@JsonClass(generateAdapter = true)
data class GoldSnapshot(
    val xauUsdPerOz: Double,
    val usdToInr: Double,
    val previousXauUsdPerOz: Double,
    val previousUsdToInr: Double,
    val timestampMillis: Long,
    val sourceLabel: String = "Live Bullion Feed",
    val isCached: Boolean = false
) {
    fun pricePerGramUsd(karat: Karat): Double {
        return (xauUsdPerOz / GRAMS_PER_TROY_OUNCE) * karat.purityRatio
    }

    fun pricePerGramInr(karat: Karat, includeIndiaTax: Boolean): Double {
        val spotInrPerGram = ((xauUsdPerOz * usdToInr) / GRAMS_PER_TROY_OUNCE) * karat.purityRatio
        return if (includeIndiaTax) spotInrPerGram * INDIA_RETAIL_TAX_MULTIPLIER else spotInrPerGram
    }

    fun priceUsd(karat: Karat, grams: Double): Double = pricePerGramUsd(karat) * grams

    fun priceInr(karat: Karat, grams: Double, includeIndiaTax: Boolean): Double =
        pricePerGramInr(karat, includeIndiaTax) * grams

    fun previousPriceUsd(karat: Karat, grams: Double): Double {
        return (previousXauUsdPerOz / GRAMS_PER_TROY_OUNCE) * karat.purityRatio * grams
    }

    fun previousPriceInr(karat: Karat, grams: Double, includeIndiaTax: Boolean): Double {
        val base = ((previousXauUsdPerOz * previousUsdToInr) / GRAMS_PER_TROY_OUNCE) * karat.purityRatio * grams
        return if (includeIndiaTax) base * INDIA_RETAIL_TAX_MULTIPLIER else base
    }

    fun dayChangeAmountUsd(karat: Karat, grams: Double): Double =
        priceUsd(karat, grams) - previousPriceUsd(karat, grams)

    fun dayChangeAmountInr(karat: Karat, grams: Double, includeIndiaTax: Boolean): Double =
        priceInr(karat, grams, includeIndiaTax) - previousPriceInr(karat, grams, includeIndiaTax)

    fun dayChangePercentUsd(): Double {
        if (previousXauUsdPerOz <= 0.0) return 0.0
        return ((xauUsdPerOz - previousXauUsdPerOz) / previousXauUsdPerOz) * 100.0
    }

    fun dayChangePercentInr(): Double {
        val prevInrOz = previousXauUsdPerOz * previousUsdToInr
        val currInrOz = xauUsdPerOz * usdToInr
        if (prevInrOz <= 0.0) return 0.0
        return ((currInrOz - prevInrOz) / prevInrOz) * 100.0
    }
}

@JsonClass(generateAdapter = true)
data class HistoricalPoint(
    val dateIso: String,
    val label: String,
    val xauUsdPerOz: Double,
    val xauInrPerOz: Double,
    val usdToInr: Double
) {
    fun priceUsd(karat: Karat, grams: Double): Double {
        return (xauUsdPerOz / GRAMS_PER_TROY_OUNCE) * karat.purityRatio * grams
    }

    fun priceInr(karat: Karat, grams: Double, includeIndiaTax: Boolean): Double {
        val spot = (xauInrPerOz / GRAMS_PER_TROY_OUNCE) * karat.purityRatio * grams
        return if (includeIndiaTax) spot * INDIA_RETAIL_TAX_MULTIPLIER else spot
    }
}

@JsonClass(generateAdapter = true)
data class CachedHistoryEnvelope(
    val rangeKey: String,
    val savedAtMillis: Long,
    val points: List<HistoricalPoint>
)

object PriceFormatter {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(amount: Double, showDecimals: Boolean = false): String {
        val format = NumberFormat.getCurrencyInstance(indianLocale) as DecimalFormat
        format.maximumFractionDigits = if (showDecimals) 2 else 0
        format.minimumFractionDigits = if (showDecimals) 2 else 0
        val raw = format.format(amount)
        return raw.replace("INR", "₹").replace("Rs.", "₹").replace("Rs", "₹").trim()
    }

    fun formatUsd(amount: Double, showDecimals: Boolean = true): String {
        val format = NumberFormat.getCurrencyInstance(Locale.US) as DecimalFormat
        format.maximumFractionDigits = if (showDecimals) 2 else 0
        format.minimumFractionDigits = if (showDecimals) 2 else 0
        return format.format(amount)
    }

    fun formatSignedPercent(pct: Double): String {
        val prefix = if (pct >= 0) "+" else ""
        return String.format(Locale.US, "%s%.2f%%", prefix, pct)
    }

    fun formatSignedInr(amount: Double): String {
        val prefix = if (amount >= 0) "+" else "-"
        return "$prefix${formatInr(kotlin.math.abs(amount), showDecimals = false)}"
    }

    fun formatSignedUsd(amount: Double): String {
        val prefix = if (amount >= 0) "+" else "-"
        return "$prefix${formatUsd(kotlin.math.abs(amount), showDecimals = true)}"
    }
}
