package com.example.util

import com.example.data.RecipeUnitPreference
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MeasurementCategory {
    VOLUME,
    WEIGHT
}

enum class MeasurementUnit(
    val symbol: String,
    val displayName: String,
    val category: MeasurementCategory,
    /** Milliliters for VOLUME, grams for WEIGHT. */
    val toBaseFactor: Double
) {
    // Volume (base = ml, exact US culinary ratios)
    TEASPOON("tsp", "Teaspoon (tsp)", MeasurementCategory.VOLUME, 4.92892159375),
    TABLESPOON("tbsp", "Tablespoon (tbsp)", MeasurementCategory.VOLUME, 14.78676478125),
    FLUID_OUNCE("fl oz", "Fluid Ounce (fl oz)", MeasurementCategory.VOLUME, 29.5735295625),
    CUP("cup", "Cup", MeasurementCategory.VOLUME, 236.5882365),
    PINT("pt", "Pint (pt)", MeasurementCategory.VOLUME, 473.176473),
    QUART("qt", "Quart (qt)", MeasurementCategory.VOLUME, 946.352946),
    GALLON("gal", "Gallon (gal)", MeasurementCategory.VOLUME, 3785.411784),
    MILLILITER("ml", "Milliliter (ml)", MeasurementCategory.VOLUME, 1.0),
    LITER("L", "Liter (L)", MeasurementCategory.VOLUME, 1000.0),

    // Weight (base = g)
    MILLIGRAM("mg", "Milligram (mg)", MeasurementCategory.WEIGHT, 0.001),
    GRAM("g", "Gram (g)", MeasurementCategory.WEIGHT, 1.0),
    KILOGRAM("kg", "Kilogram (kg)", MeasurementCategory.WEIGHT, 1000.0),
    OUNCE("oz", "Ounce (oz)", MeasurementCategory.WEIGHT, 28.349523125),
    POUND("lb", "Pound (lb)", MeasurementCategory.WEIGHT, 453.59237)
}

enum class IngredientDisplayUnitMode(val shortLabel: String) {
    ORIGINAL("Original"),
    US_CUSTOMARY("US"),
    METRIC("Metric"),
    TEASPOON("tsp"),
    TABLESPOON("tbsp"),
    CUP("cup"),
    MILLILITER("ml"),
    FLUID_OUNCE("fl oz"),
    GRAM("grams");

    companion object {
        fun fromPreference(preference: RecipeUnitPreference): IngredientDisplayUnitMode =
            when (preference) {
                RecipeUnitPreference.ORIGINAL -> ORIGINAL
                RecipeUnitPreference.US_CUSTOMARY -> US_CUSTOMARY
                RecipeUnitPreference.METRIC -> METRIC
            }
    }
}

data class UnitConversionResult(
    val value: Double,
    val formattedValue: String,
    val targetUnit: MeasurementUnit,
    val isApproximateDensity: Boolean,
    val weightProfile: IngredientWeightProfile? = null
)

data class ConvertedQuantityAndUnit(
    val quantity: Double,
    val unit: String
)

object UnitConverter {

    private val unicodeFractions = mapOf(
        '⅛' to 0.125,
        '¼' to 0.25,
        '⅓' to (1.0 / 3.0),
        '⅜' to 0.375,
        '½' to 0.5,
        '⅝' to 0.625,
        '⅔' to (2.0 / 3.0),
        '¾' to 0.75,
        '⅞' to 0.875
    )

    fun parseUnit(rawUnit: String): MeasurementUnit? {
        val trimmed = rawUnit.trim().trimEnd('.')
        if (trimmed.isEmpty()) return null
        if (trimmed == "T") return MeasurementUnit.TABLESPOON
        if (trimmed == "t") return MeasurementUnit.TEASPOON

        return when (trimmed.lowercase()) {
            "tsp", "tsps", "teaspoon", "teaspoons" -> MeasurementUnit.TEASPOON
            "tbsp", "tbsps", "tbs", "tbl", "tablespoon", "tablespoons" -> MeasurementUnit.TABLESPOON
            "fl oz", "fl. oz", "floz", "fluid oz", "fluid ounce", "fluid ounces" -> MeasurementUnit.FLUID_OUNCE
            "c", "cup", "cups" -> MeasurementUnit.CUP
            "pt", "pts", "pint", "pints" -> MeasurementUnit.PINT
            "qt", "qts", "quart", "quarts" -> MeasurementUnit.QUART
            "gal", "gals", "gallon", "gallons" -> MeasurementUnit.GALLON
            "ml", "mls", "milliliter", "milliliters", "millilitre", "millilitres", "cc" -> MeasurementUnit.MILLILITER
            "l", "liter", "liters", "litre", "litres" -> MeasurementUnit.LITER
            "mg", "milligram", "milligrams" -> MeasurementUnit.MILLIGRAM
            "g", "gm", "gms", "gram", "grams" -> MeasurementUnit.GRAM
            "kg", "kgs", "kilogram", "kilograms" -> MeasurementUnit.KILOGRAM
            "oz", "ozs", "ounce", "ounces" -> MeasurementUnit.OUNCE
            "lb", "lbs", "pound", "pounds" -> MeasurementUnit.POUND
            else -> null
        }
    }

    /**
     * Parses decimals ("1.5"), slash fractions ("1/2", "1 1/2"), or unicode fractions ("1½", "¼").
     */
    fun parseAmountInput(rawInput: String): Double? {
        var text = rawInput.trim()
        if (text.isEmpty()) return null

        // Replace unicode fraction characters with space + decimal representation
        for ((ch, value) in unicodeFractions) {
            if (ch in text) {
                val before = text.substringBefore(ch).trim()
                val whole = if (before.isEmpty()) 0.0 else before.toDoubleOrNull() ?: return null
                return whole + value
            }
        }

        // Handle mixed numbers like "1 1/2" or simple fractions "3/4"
        if ('/' in text) {
            val parts = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (parts.size == 1) {
                return parseSlashFraction(parts[0])
            } else if (parts.size == 2) {
                val whole = parts[0].toDoubleOrNull() ?: return null
                val frac = parseSlashFraction(parts[1]) ?: return null
                return whole + frac
            }
            return null
        }

        text = text.replace(",", "")
        return text.toDoubleOrNull()
    }

    private fun parseSlashFraction(token: String): Double? {
        val halves = token.split('/')
        if (halves.size != 2) return null
        val num = halves[0].trim().toDoubleOrNull() ?: return null
        val den = halves[1].trim().toDoubleOrNull() ?: return null
        if (den == 0.0) return null
        return num / den
    }

    fun convert(
        amount: Double,
        from: MeasurementUnit,
        to: MeasurementUnit,
        weightProfile: IngredientWeightProfile? = null
    ): UnitConversionResult {
        val isCrossCategory = from.category != to.category
        val appliedProfile = if (isCrossCategory) {
            weightProfile ?: IngredientWeightLookup.defaultProfile
        } else {
            null
        }
        val converted = if (!isCrossCategory) {
            (amount * from.toBaseFactor) / to.toBaseFactor
        } else if (from.category == MeasurementCategory.VOLUME) {
            val ml = amount * from.toBaseFactor
            val grams = ml * appliedProfile!!.gramsPerMl
            grams / to.toBaseFactor
        } else {
            val grams = amount * from.toBaseFactor
            val ml = grams / appliedProfile!!.gramsPerMl
            ml / to.toBaseFactor
        }
        return UnitConversionResult(
            value = converted,
            formattedValue = formatConvertedNumber(converted),
            targetUnit = to,
            isApproximateDensity = isCrossCategory,
            weightProfile = appliedProfile
        )
    }

    fun allSameCategoryEquivalents(
        amount: Double,
        from: MeasurementUnit
    ): List<UnitConversionResult> {
        return MeasurementUnit.entries
            .filter { it.category == from.category && it != from }
            .map { target -> convert(amount, from, target) }
    }

    fun convertIngredientMeasurement(
        quantity: Double,
        rawUnit: String,
        targetMode: IngredientDisplayUnitMode,
        ingredientName: String = ""
    ): ConvertedQuantityAndUnit {
        if (targetMode == IngredientDisplayUnitMode.ORIGINAL || quantity <= 0.0) {
            return ConvertedQuantityAndUnit(quantity, rawUnit.trim())
        }

        val parsedUnit = parseUnit(rawUnit)
            ?: return ConvertedQuantityAndUnit(quantity, rawUnit.trim())

        val targetUnit: MeasurementUnit = when (targetMode) {
            IngredientDisplayUnitMode.ORIGINAL -> return ConvertedQuantityAndUnit(quantity, rawUnit.trim())
            IngredientDisplayUnitMode.METRIC -> {
                if (parsedUnit.category == MeasurementCategory.VOLUME) {
                    val ml = quantity * parsedUnit.toBaseFactor
                    if (ml >= 1000.0) MeasurementUnit.LITER else MeasurementUnit.MILLILITER
                } else {
                    val grams = quantity * parsedUnit.toBaseFactor
                    if (grams >= 1000.0) MeasurementUnit.KILOGRAM else MeasurementUnit.GRAM
                }
            }
            IngredientDisplayUnitMode.US_CUSTOMARY -> {
                if (parsedUnit.category == MeasurementCategory.VOLUME) {
                    val ml = quantity * parsedUnit.toBaseFactor
                    when {
                        ml < MeasurementUnit.TABLESPOON.toBaseFactor -> MeasurementUnit.TEASPOON
                        ml < MeasurementUnit.CUP.toBaseFactor * 0.24 -> MeasurementUnit.TABLESPOON
                        ml < MeasurementUnit.QUART.toBaseFactor -> MeasurementUnit.CUP
                        ml < MeasurementUnit.GALLON.toBaseFactor -> MeasurementUnit.QUART
                        else -> MeasurementUnit.GALLON
                    }
                } else {
                    val grams = quantity * parsedUnit.toBaseFactor
                    if (grams >= MeasurementUnit.POUND.toBaseFactor) {
                        MeasurementUnit.POUND
                    } else {
                        MeasurementUnit.OUNCE
                    }
                }
            }
            IngredientDisplayUnitMode.TEASPOON -> {
                if (parsedUnit.category != MeasurementCategory.VOLUME) {
                    return ConvertedQuantityAndUnit(quantity, rawUnit.trim())
                }
                MeasurementUnit.TEASPOON
            }
            IngredientDisplayUnitMode.TABLESPOON -> {
                if (parsedUnit.category != MeasurementCategory.VOLUME) {
                    return ConvertedQuantityAndUnit(quantity, rawUnit.trim())
                }
                MeasurementUnit.TABLESPOON
            }
            IngredientDisplayUnitMode.CUP -> {
                if (parsedUnit.category != MeasurementCategory.VOLUME) {
                    return ConvertedQuantityAndUnit(quantity, rawUnit.trim())
                }
                MeasurementUnit.CUP
            }
            IngredientDisplayUnitMode.MILLILITER -> {
                if (parsedUnit.category != MeasurementCategory.VOLUME) {
                    return ConvertedQuantityAndUnit(quantity, rawUnit.trim())
                }
                MeasurementUnit.MILLILITER
            }
            IngredientDisplayUnitMode.FLUID_OUNCE -> {
                if (parsedUnit.category != MeasurementCategory.VOLUME) {
                    return ConvertedQuantityAndUnit(quantity, rawUnit.trim())
                }
                MeasurementUnit.FLUID_OUNCE
            }
            IngredientDisplayUnitMode.GRAM -> MeasurementUnit.GRAM
        }

        val profile = if (parsedUnit.category != targetUnit.category) {
            IngredientWeightLookup.findMatch(ingredientName) ?: IngredientWeightLookup.defaultProfile
        } else {
            null
        }
        val converted = convert(quantity, parsedUnit, targetUnit, weightProfile = profile).value
        return ConvertedQuantityAndUnit(
            quantity = converted,
            unit = targetUnit.symbol
        )
    }

    fun formatConvertedNumber(value: Double): String {
        if (value <= 0.0) return "0"
        return when {
            value >= 100.0 -> {
                val rounded = (value * 10.0).roundToInt() / 10.0
                if (abs(rounded - rounded.roundToInt()) < 0.05) {
                    rounded.roundToInt().toString()
                } else {
                    String.format(java.util.Locale.US, "%.1f", rounded)
                }
            }
            value >= 10.0 -> {
                val rounded = (value * 10.0).roundToInt() / 10.0
                if (abs(rounded - rounded.roundToInt()) < 0.01) {
                    rounded.roundToInt().toString()
                } else {
                    String.format(java.util.Locale.US, "%.1f", rounded)
                }
            }
            value >= 0.1 -> {
                val rounded = (value * 100.0).roundToInt() / 100.0
                if (abs(rounded - rounded.roundToInt()) < 0.005) {
                    rounded.roundToInt().toString()
                } else if (abs((rounded * 10.0) - (rounded * 10.0).roundToInt()) < 0.02) {
                    String.format(java.util.Locale.US, "%.1f", rounded)
                } else {
                    String.format(java.util.Locale.US, "%.2f", rounded)
                }
            }
            else -> {
                val rounded = (value * 1000.0).roundToInt() / 1000.0
                String.format(java.util.Locale.US, "%.3f", rounded).trimEnd('0').trimEnd('.')
            }
        }
    }
}
