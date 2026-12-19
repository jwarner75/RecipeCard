package com.example

import com.example.model.RecipeIngredient
import com.example.util.IngredientScaler
import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientScalerTest {

    @Test
    fun scalesUpAndFormatsKitchenFractions() {
        val flour = RecipeIngredient(quantity = 1.5, unit = "cups", name = "all-purpose flour")
        val doubled = IngredientScaler.formatScaledIngredient(flour, baseServings = 4, targetServings = 8)
        assertEquals("3 cups", doubled.measure)

        val halved = IngredientScaler.formatScaledIngredient(flour, baseServings = 4, targetServings = 2)
        assertEquals("¾ cups", halved.measure)

        val oneThird = RecipeIngredient(quantity = 1.0, unit = "tbsp", name = "olive oil")
        val scaledThird = IngredientScaler.formatScaledIngredient(oneThird, baseServings = 6, targetServings = 2)
        assertEquals("⅓ tbsp", scaledThird.measure)
    }

    @Test
    fun preservesZeroQuantityForToTasteItems() {
        val salt = RecipeIngredient(quantity = 0.0, unit = "", name = "kosher salt", note = "to taste")
        val scaled = IngredientScaler.formatScaledIngredient(salt, baseServings = 4, targetServings = 12)
        assertEquals("", scaled.measure)
        assertEquals("kosher salt", scaled.name)
        assertEquals("to taste", scaled.note)
    }
}
