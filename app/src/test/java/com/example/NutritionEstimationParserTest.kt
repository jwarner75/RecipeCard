package com.example

import com.example.data.NutritionEstimationService
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NutritionEstimationParserTest {

    @Test
    fun parsesAndRoundsNutritionJson() {
        val raw = """
            {
              "calories": 485,
              "proteinGrams": 32.46,
              "carbsGrams": 44.12,
              "fatGrams": 18.75,
              "fiberGrams": 6.34,
              "sugarGrams": 5.99,
              "sodiumMg": 620
            }
        """.trimIndent()

        val parsed = NutritionEstimationService.parseNutritionJson(raw)
        assertEquals(485, parsed.calories)
        assertEquals(32.5, parsed.proteinGrams, 0.001)
        assertEquals(44.1, parsed.carbsGrams, 0.001)
        assertEquals(18.8, parsed.fatGrams, 0.001)
        assertEquals(6.3, parsed.fiberGrams, 0.001)
        assertEquals(6.0, parsed.sugarGrams, 0.001)
        assertEquals(620, parsed.sodiumMg)
    }

    @Test
    fun clampsNegativeValuesToZero() {
        val raw = """
            {
              "calories": -50,
              "proteinGrams": -4.2,
              "carbsGrams": 10.0,
              "fatGrams": 2.5,
              "fiberGrams": 1.0,
              "sugarGrams": -1.0,
              "sodiumMg": -100
            }
        """.trimIndent()

        val parsed = NutritionEstimationService.parseNutritionJson(raw)
        assertEquals(0, parsed.calories)
        assertEquals(0.0, parsed.proteinGrams, 0.001)
        assertEquals(10.0, parsed.carbsGrams, 0.001)
        assertEquals(0.0, parsed.sugarGrams, 0.001)
        assertEquals(0, parsed.sodiumMg)
    }
}
