package com.example

import com.example.util.BakersPercentagesCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class BakersPercentagesCalculatorTest {

    @Test
    fun computesSourdoughWeightsAndHydration() {
        val sourdough = BakersPercentagesCalculator.presets.first { it.id == "sourdough" }
        val summary = BakersPercentagesCalculator.compute(flourWeightGrams = 500.0, rows = sourdough.rows)

        assertEquals(500.0, summary.flourWeightGrams, 0.01)
        assertEquals(70.0, summary.hydrationPercentage, 0.01)
        assertEquals(192.0, summary.totalPercentage, 0.01)
        assertEquals(960.0, summary.totalWeightGrams, 0.01)

        val waterRow = summary.rows.first { it.row.id == "water" }
        assertEquals(350.0, waterRow.weightGrams, 0.01)
        val saltRow = summary.rows.first { it.row.id == "salt" }
        assertEquals(10.0, saltRow.weightGrams, 0.01)
    }

    @Test
    fun formatsWeightsAndPercentagesCleanly() {
        assertEquals("70%", BakersPercentagesCalculator.formatPercent(70.0))
        assertEquals("66.7%", BakersPercentagesCalculator.formatPercent(66.7))
        assertEquals("350 g", BakersPercentagesCalculator.formatWeightGrams(350.0))
        assertEquals("7.5 g", BakersPercentagesCalculator.formatWeightGrams(7.5))
    }
}
