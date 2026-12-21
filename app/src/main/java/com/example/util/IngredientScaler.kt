package com.example.util

import com.example.model.RecipeIngredient
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

object IngredientScaler {

    private val commonFractions = listOf(
        0.125 to "⅛",
        0.25 to "¼",
        0.3333 to "⅓",
        0.375 to "⅜",
        0.5 to "½",
        0.625 to "⅝",
        0.6667 to "⅔",
        0.75 to "¾",
        0.875 to "⅞"
    )

    fun scaleQuantity(
        baseQuantity: Double,
        baseServings: Int,
        targetServings: Int
    ): Double {
        if (baseQuantity <= 0.0) return 0.0
        val safeBase = baseServings.coerceAtLeast(1)
        val safeTarget = targetServings.coerceAtLeast(1)
        return baseQuantity * (safeTarget.toDouble() / safeBase.toDouble())
    }

    fun formatQuantity(quantity: Double): String {
        if (quantity <= 0.0) return ""
        val whole = floor(quantity).toInt()
        val remainder = quantity - whole

        if (remainder < 0.04) {
            return if (whole == 0) formatDecimal(quantity) else whole.toString()
        }
        if (remainder > 0.96) {
            return (whole + 1).toString()
        }

        val nearestFraction = commonFractions.minByOrNull { abs(it.first - remainder) }
        if (nearestFraction != null && abs(nearestFraction.first - remainder) <= 0.045) {
            return if (whole > 0) "$whole${nearestFraction.second}" else nearestFraction.second
        }

        return formatDecimal(quantity)
    }

    fun formatScaledIngredient(
        ingredient: RecipeIngredient,
        baseServings: Int,
        targetServings: Int,
        displayUnitMode: IngredientDisplayUnitMode = IngredientDisplayUnitMode.ORIGINAL
    ): FormattedIngredient {
        val scaledQty = scaleQuantity(ingredient.quantity, baseServings, targetServings)
        val rawConverted = UnitConverter.convertIngredientMeasurement(
            quantity = scaledQty,
            rawUnit = ingredient.unit,
            targetMode = displayUnitMode,
            ingredientName = ingredient.name
        )
        val converted = if (
            targetServings != baseServings &&
            scaledQty > 0.0 &&
            (displayUnitMode == IngredientDisplayUnitMode.ORIGINAL ||
                displayUnitMode == IngredientDisplayUnitMode.US_CUSTOMARY)
        ) {
            autoAdjustKitchenVolume(rawConverted.quantity, rawConverted.unit)
        } else {
            rawConverted
        }
        val rawConvertedWithPlural = if (
            displayUnitMode == IngredientDisplayUnitMode.US_CUSTOMARY &&
            converted.unit == "cup" &&
            converted.quantity > 1.04
        ) {
            converted.copy(unit = "cups")
        } else {
            converted
        }
        val qtyText = if (displayUnitMode == IngredientDisplayUnitMode.GRAM && rawConvertedWithPlural.unit == "g") {
            IngredientWeightLookup.formatGrams(rawConvertedWithPlural.quantity)
        } else if (displayUnitMode == IngredientDisplayUnitMode.MILLILITER && rawConvertedWithPlural.quantity >= 10.0) {
            UnitConverter.formatConvertedNumber(rawConvertedWithPlural.quantity)
        } else if (displayUnitMode == IngredientDisplayUnitMode.METRIC && (rawConvertedWithPlural.unit == "ml" || rawConvertedWithPlural.unit == "g") && rawConvertedWithPlural.quantity >= 10.0) {
            UnitConverter.formatConvertedNumber(rawConvertedWithPlural.quantity)
        } else {
            formatQuantity(rawConvertedWithPlural.quantity)
        }
        val measure = listOf(qtyText, rawConvertedWithPlural.unit)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return FormattedIngredient(
            measure = measure,
            name = ingredient.name.trim(),
            note = ingredient.note.trim()
        )
    }

    /**
     * Auto-adjusts US culinary volume units (tsp, tbsp, cup) when scaling up or down:
     * - 4 tbsp -> 1/4 cup, 8 tbsp -> 1/2 cup, 12 tbsp -> 3/4 cup, 16+ tbsp -> cup(s)
     * - 3+ tsp -> tbsp (when clean whole/half tbsp)
     * - < 1/4 cup -> tbsp (when clean whole/half tbsp)
     * - < 1 tbsp -> tsp
     */
    private fun autoAdjustKitchenVolume(quantity: Double, rawUnit: String): ConvertedQuantityAndUnit {
        val parsedUnit = UnitConverter.parseUnit(rawUnit) ?: return ConvertedQuantityAndUnit(quantity, rawUnit)
        val totalTsp = when (parsedUnit) {
            MeasurementUnit.TEASPOON -> quantity
            MeasurementUnit.TABLESPOON -> quantity * 3.0
            MeasurementUnit.CUP -> quantity * 48.0
            else -> return ConvertedQuantityAndUnit(quantity, rawUnit)
        }

        if (totalTsp <= 0.0) return ConvertedQuantityAndUnit(quantity, rawUnit)

        val cups = totalTsp / 48.0
        // 1 cup or more always displays in cups
        if (cups >= 0.985) {
            val cupUnit = if (cups <= 1.04) "cup" else "cups"
            return ConvertedQuantityAndUnit(cups, cupUnit)
        }

        // Between 1/4 cup (4 tbsp / 12 tsp) and 1 cup: promote exact common cup fractions
        if (totalTsp >= 11.9) {
            val cleanCupFractions = listOf(0.25, 1.0 / 3.0, 0.5, 2.0 / 3.0, 0.75)
            val matchedCup = cleanCupFractions.firstOrNull { abs(cups - it) <= 0.015 }
            if (matchedCup != null) {
                return ConvertedQuantityAndUnit(matchedCup, "cup")
            }
        }

        val tbsp = totalTsp / 3.0
        // Down-convert small fractions of a cup (< 1/4 cup) into tablespoons
        if (parsedUnit == MeasurementUnit.CUP && totalTsp in 2.95..11.9) {
            return ConvertedQuantityAndUnit(tbsp, "tbsp")
        }

        // Promote clean whole or half tablespoons from teaspoons (e.g., 3 tsp -> 1 tbsp, 6 tsp -> 2 tbsp)
        if (parsedUnit == MeasurementUnit.TEASPOON && totalTsp >= 2.95) {
            if (isNearMultiple(tbsp, 0.5, tolerance = 0.03)) {
                return ConvertedQuantityAndUnit(tbsp, "tbsp")
            }
        }

        // Down-convert less than 1 tablespoon into teaspoons (e.g., 1/3 tbsp -> 1 tsp, 1/2 tbsp -> 1½ tsp)
        if ((parsedUnit == MeasurementUnit.TABLESPOON || parsedUnit == MeasurementUnit.CUP) && totalTsp < 2.95) {
            return ConvertedQuantityAndUnit(totalTsp, "tsp")
        }

        return ConvertedQuantityAndUnit(quantity, rawUnit)
    }

    private fun isNearMultiple(value: Double, step: Double, tolerance: Double): Boolean {
        val nearest = (value / step).roundToInt() * step
        return abs(value - nearest) <= tolerance
    }

    private fun formatDecimal(value: Double): String {
        val roundedTwo = (value * 100.0).roundToInt() / 100.0
        return if (abs(roundedTwo - roundedTwo.roundToInt()) < 0.001) {
            roundedTwo.roundToInt().toString()
        } else if (abs((roundedTwo * 10.0) - (roundedTwo * 10.0).roundToInt()) < 0.05) {
            String.format(java.util.Locale.US, "%.1f", roundedTwo)
        } else {
            String.format(java.util.Locale.US, "%.2f", roundedTwo)
        }
    }
}

data class FormattedIngredient(
    val measure: String,
    val name: String,
    val note: String
)
