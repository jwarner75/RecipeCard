package com.example

import com.example.model.RecipeIngredient
import com.example.util.IngredientDisplayUnitMode
import com.example.util.IngredientScaler
import com.example.util.MeasurementUnit
import com.example.util.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitConverterTest {

    @Test
    fun convertsCupsToTablespoonsTeaspoonsMlAndFlOz() {
        val toTbsp = UnitConverter.convert(1.0, MeasurementUnit.CUP, MeasurementUnit.TABLESPOON)
        assertEquals(16.0, toTbsp.value, 0.001)
        assertEquals("16", toTbsp.formattedValue)
        assertFalse(toTbsp.isApproximateDensity)

        val toTsp = UnitConverter.convert(1.0, MeasurementUnit.CUP, MeasurementUnit.TEASPOON)
        assertEquals(48.0, toTsp.value, 0.001)
        assertEquals("48", toTsp.formattedValue)

        val toFlOz = UnitConverter.convert(1.0, MeasurementUnit.CUP, MeasurementUnit.FLUID_OUNCE)
        assertEquals(8.0, toFlOz.value, 0.001)
        assertEquals("8", toFlOz.formattedValue)

        val toMl = UnitConverter.convert(1.0, MeasurementUnit.CUP, MeasurementUnit.MILLILITER)
        assertEquals(236.588, toMl.value, 0.01)
        assertEquals("236.6", toMl.formattedValue)
    }

    @Test
    fun convertsTeaspoonsToTablespoonsAndPoundsToOunces() {
        val tspToTbsp = UnitConverter.convert(3.0, MeasurementUnit.TEASPOON, MeasurementUnit.TABLESPOON)
        assertEquals(1.0, tspToTbsp.value, 0.001)

        val lbToOz = UnitConverter.convert(1.0, MeasurementUnit.POUND, MeasurementUnit.OUNCE)
        assertEquals(16.0, lbToOz.value, 0.001)
    }

    @Test
    fun parsesFractionsAndMixedNumbers() {
        assertEquals(0.5, UnitConverter.parseAmountInput("1/2")!!, 0.001)
        assertEquals(1.5, UnitConverter.parseAmountInput("1 1/2")!!, 0.001)
        assertEquals(0.25, UnitConverter.parseAmountInput("¼")!!, 0.001)
        assertEquals(2.5, UnitConverter.parseAmountInput("2½")!!, 0.001)
    }

    @Test
    fun convertsCrossCategoryWithApproximateFlag() {
        val cupToOz = UnitConverter.convert(1.0, MeasurementUnit.CUP, MeasurementUnit.OUNCE)
        assertTrue(cupToOz.isApproximateDensity)
        assertEquals(8.345, cupToOz.value, 0.05)
    }

    @Test
    fun scalesAndConvertsRecipeIngredientsOnTheFly() {
        val flour = RecipeIngredient(quantity = 1.0, unit = "cup", name = "milk")
        val inTbsp = IngredientScaler.formatScaledIngredient(
            ingredient = flour,
            baseServings = 2,
            targetServings = 2,
            displayUnitMode = IngredientDisplayUnitMode.TABLESPOON
        )
        assertEquals("16 tbsp", inTbsp.measure)

        val inTsp = IngredientScaler.formatScaledIngredient(
            ingredient = flour,
            baseServings = 2,
            targetServings = 2,
            displayUnitMode = IngredientDisplayUnitMode.TEASPOON
        )
        assertEquals("48 tsp", inTsp.measure)

        val inMl = IngredientScaler.formatScaledIngredient(
            ingredient = flour,
            baseServings = 2,
            targetServings = 2,
            displayUnitMode = IngredientDisplayUnitMode.MILLILITER
        )
        assertEquals("236.6 ml", inMl.measure)

        // Non-convertible units remain unchanged
        val garlic = RecipeIngredient(quantity = 3.0, unit = "cloves", name = "garlic")
        val garlicInMl = IngredientScaler.formatScaledIngredient(
            ingredient = garlic,
            baseServings = 2,
            targetServings = 2,
            displayUnitMode = IngredientDisplayUnitMode.MILLILITER
        )
        assertEquals("3 cloves", garlicInMl.measure)
    }

    @Test
    fun convertsVolumeToStandardUsWeightInGrams() {
        val flourProfile = com.example.util.IngredientWeightLookup.byId("ap_flour")
        val cupFlour = UnitConverter.convert(1.0, MeasurementUnit.CUP, MeasurementUnit.GRAM, flourProfile)
        assertEquals(120.0, cupFlour.value, 0.05)

        val tbspFlour = UnitConverter.convert(1.0, MeasurementUnit.TABLESPOON, MeasurementUnit.GRAM, flourProfile)
        assertEquals(7.5, tbspFlour.value, 0.05)

        val tspFlour = UnitConverter.convert(1.0, MeasurementUnit.TEASPOON, MeasurementUnit.GRAM, flourProfile)
        assertEquals(2.5, tspFlour.value, 0.05)

        // IngredientScaler matches recipe ingredients automatically when GRAM mode is selected
        val flour = RecipeIngredient(quantity = 1.0, unit = "cup", name = "all-purpose flour")
        assertEquals(
            "120 g",
            IngredientScaler.formatScaledIngredient(flour, 4, 4, IngredientDisplayUnitMode.GRAM).measure
        )

        val sugar = RecipeIngredient(quantity = 0.5, unit = "cup", name = "granulated sugar")
        assertEquals(
            "100 g",
            IngredientScaler.formatScaledIngredient(sugar, 4, 4, IngredientDisplayUnitMode.GRAM).measure
        )

        val butter = RecipeIngredient(quantity = 1.0, unit = "tbsp", name = "unsalted butter")
        assertEquals(
            "14 g",
            IngredientScaler.formatScaledIngredient(butter, 4, 4, IngredientDisplayUnitMode.GRAM).measure
        )

        val tableSalt = RecipeIngredient(quantity = 1.0, unit = "tsp", name = "salt")
        assertEquals(
            "6 g",
            IngredientScaler.formatScaledIngredient(tableSalt, 4, 4, IngredientDisplayUnitMode.GRAM).measure
        )

        val kosherSalt = RecipeIngredient(quantity = 1.0, unit = "tsp", name = "kosher salt")
        assertEquals(
            "4 g",
            IngredientScaler.formatScaledIngredient(kosherSalt, 4, 4, IngredientDisplayUnitMode.GRAM).measure
        )
    }
}

