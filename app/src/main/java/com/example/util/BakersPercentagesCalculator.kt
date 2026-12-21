package com.example.util

import kotlin.math.round

data class BakerIngredientRow(
    val id: String,
    val name: String,
    val percentage: Double,
    val isFlourBase: Boolean = false,
    val isLiquid: Boolean = false
)

data class BakerPresetFormula(
    val id: String,
    val name: String,
    val description: String,
    val rows: List<BakerIngredientRow>
)

data class ComputedBakerRow(
    val row: BakerIngredientRow,
    val weightGrams: Double
)

data class BakerFormulaSummary(
    val flourWeightGrams: Double,
    val totalWeightGrams: Double,
    val totalPercentage: Double,
    val hydrationPercentage: Double,
    val rows: List<ComputedBakerRow>
)

object BakersPercentagesCalculator {

    val presets: List<BakerPresetFormula> = listOf(
        BakerPresetFormula(
            id = "sourdough",
            name = "Artisan Sourdough",
            description = "Classic crusty country loaf",
            rows = listOf(
                BakerIngredientRow("flour", "Flour", 100.0, isFlourBase = true),
                BakerIngredientRow("water", "Water", 70.0, isLiquid = true),
                BakerIngredientRow("starter", "Starter (100% hydr.)", 20.0),
                BakerIngredientRow("salt", "Salt", 2.0)
            )
        ),
        BakerPresetFormula(
            id = "sandwich",
            name = "Sandwich Bread",
            description = "Soft everyday pan loaf",
            rows = listOf(
                BakerIngredientRow("flour", "Flour", 100.0, isFlourBase = true),
                BakerIngredientRow("water", "Water / Milk", 65.0, isLiquid = true),
                BakerIngredientRow("sugar", "Sugar / Honey", 5.0),
                BakerIngredientRow("fat", "Butter / Oil", 5.0),
                BakerIngredientRow("salt", "Salt", 2.0),
                BakerIngredientRow("yeast", "Instant Yeast", 1.5)
            )
        ),
        BakerPresetFormula(
            id = "pizza",
            name = "Pizza Dough",
            description = "Chewy Neapolitan-style crust",
            rows = listOf(
                BakerIngredientRow("flour", "Flour", 100.0, isFlourBase = true),
                BakerIngredientRow("water", "Water", 62.0, isLiquid = true),
                BakerIngredientRow("salt", "Salt", 2.5),
                BakerIngredientRow("oil", "Olive Oil", 2.0),
                BakerIngredientRow("yeast", "Instant Yeast", 0.5)
            )
        ),
        BakerPresetFormula(
            id = "focaccia",
            name = "Focaccia",
            description = "Airy high-hydration flatbread",
            rows = listOf(
                BakerIngredientRow("flour", "Flour", 100.0, isFlourBase = true),
                BakerIngredientRow("water", "Water", 80.0, isLiquid = true),
                BakerIngredientRow("oil", "Olive Oil", 6.0),
                BakerIngredientRow("salt", "Salt", 2.5),
                BakerIngredientRow("yeast", "Instant Yeast", 1.0)
            )
        ),
        BakerPresetFormula(
            id = "brioche",
            name = "Brioche",
            description = "Rich enriched French dough",
            rows = listOf(
                BakerIngredientRow("flour", "Flour", 100.0, isFlourBase = true),
                BakerIngredientRow("milk", "Milk", 20.0, isLiquid = true),
                BakerIngredientRow("eggs", "Eggs", 50.0),
                BakerIngredientRow("butter", "Butter", 50.0),
                BakerIngredientRow("sugar", "Sugar", 12.0),
                BakerIngredientRow("salt", "Salt", 2.0),
                BakerIngredientRow("yeast", "Instant Yeast", 2.0)
            )
        ),
        BakerPresetFormula(
            id = "bagels",
            name = "Bagels",
            description = "Dense chewy New York-style",
            rows = listOf(
                BakerIngredientRow("flour", "Bread Flour", 100.0, isFlourBase = true),
                BakerIngredientRow("water", "Water", 57.0, isLiquid = true),
                BakerIngredientRow("sugar", "Barley Malt / Sugar", 4.0),
                BakerIngredientRow("salt", "Salt", 2.0),
                BakerIngredientRow("yeast", "Instant Yeast", 1.0)
            )
        ),
        BakerPresetFormula(
            id = "pie_crust",
            name = "Pie Crust (3-2-1)",
            description = "Classic flaky pastry ratio",
            rows = listOf(
                BakerIngredientRow("flour", "Flour", 100.0, isFlourBase = true),
                BakerIngredientRow("butter", "Cold Butter", 66.7),
                BakerIngredientRow("water", "Ice Water", 33.3, isLiquid = true),
                BakerIngredientRow("salt", "Salt", 2.0)
            )
        )
    )

    fun compute(flourWeightGrams: Double, rows: List<BakerIngredientRow>): BakerFormulaSummary {
        val safeFlour = flourWeightGrams.coerceAtLeast(0.0)
        val computedRows = rows.map { row ->
            val pct = if (row.isFlourBase) 100.0 else row.percentage.coerceAtLeast(0.0)
            ComputedBakerRow(
                row = row.copy(percentage = pct),
                weightGrams = safeFlour * (pct / 100.0)
            )
        }
        val totalPct = computedRows.sumOf { it.row.percentage }
        val totalWeight = computedRows.sumOf { it.weightGrams }
        val hydrationPct = computedRows
            .filter { it.row.isLiquid }
            .sumOf { it.row.percentage }

        return BakerFormulaSummary(
            flourWeightGrams = safeFlour,
            totalWeightGrams = totalWeight,
            totalPercentage = totalPct,
            hydrationPercentage = hydrationPct,
            rows = computedRows
        )
    }

    fun formatPercent(value: Double): String {
        val rounded = round(value * 10.0) / 10.0
        return if (rounded == rounded.toLong().toDouble()) {
            "${rounded.toLong()}%"
        } else {
            String.format(java.util.Locale.US, "%.1f%%", rounded)
        }
    }

    fun formatWeightGrams(grams: Double): String {
        val rounded = round(grams * 10.0) / 10.0
        return if (rounded >= 100.0 || rounded == rounded.toLong().toDouble()) {
            "${round(rounded).toInt()} g"
        } else {
            String.format(java.util.Locale.US, "%.1f g", rounded)
        }
    }

    fun formatWeightOunces(grams: Double): String {
        val oz = grams / MeasurementUnit.OUNCE.toBaseFactor
        return String.format(java.util.Locale.US, "%.1f oz", oz)
    }
}
