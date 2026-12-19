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
        val converted = UnitConverter.convertIngredientMeasurement(
            quantity = scaledQty,
            rawUnit = ingredient.unit,
            targetMode = displayUnitMode
        )
        val qtyText = if (displayUnitMode == IngredientDisplayUnitMode.MILLILITER && converted.quantity >= 10.0) {
            UnitConverter.formatConvertedNumber(converted.quantity)
        } else if (displayUnitMode == IngredientDisplayUnitMode.METRIC && (converted.unit == "ml" || converted.unit == "g") && converted.quantity >= 10.0) {
            UnitConverter.formatConvertedNumber(converted.quantity)
        } else {
            formatQuantity(converted.quantity)
        }
        val measure = listOf(qtyText, converted.unit)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return FormattedIngredient(
            measure = measure,
            name = ingredient.name.trim(),
            note = ingredient.note.trim()
        )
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
