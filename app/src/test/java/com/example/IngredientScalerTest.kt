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
        assertEquals("¾ cup", halved.measure)

        val oneThird = RecipeIngredient(quantity = 1.0, unit = "tbsp", name = "olive oil")
        val scaledThird = IngredientScaler.formatScaledIngredient(oneThird, baseServings = 6, targetServings = 2)
        assertEquals("1 tsp", scaledThird.measure)
    }

    @Test
    fun autoAdjustsTablespoonsToCupsWhenScalingUp() {
        val butterTbs = RecipeIngredient(quantity = 2.0, unit = "tbs", name = "butter")
        assertEquals(
            "¼ cup",
            IngredientScaler.formatScaledIngredient(butterTbs, baseServings = 2, targetServings = 4).measure
        )
        assertEquals(
            "½ cup",
            IngredientScaler.formatScaledIngredient(butterTbs, baseServings = 2, targetServings = 8).measure
        )
        assertEquals(
            "¾ cup",
            IngredientScaler.formatScaledIngredient(butterTbs, baseServings = 2, targetServings = 12).measure
        )
        assertEquals(
            "1 cup",
            IngredientScaler.formatScaledIngredient(butterTbs, baseServings = 2, targetServings = 16).measure
        )
        assertEquals(
            "2 cups",
            IngredientScaler.formatScaledIngredient(butterTbs, baseServings = 2, targetServings = 32).measure
        )

        // Non-clean cup fraction stays in tablespoons
        val fiveTbsp = RecipeIngredient(quantity = 2.5, unit = "tbsp", name = "honey")
        assertEquals(
            "5 tbsp",
            IngredientScaler.formatScaledIngredient(fiveTbsp, baseServings = 2, targetServings = 4).measure
        )
    }

    @Test
    fun autoAdjustsBetweenTeaspoonsTablespoonsAndCups() {
        // 1.5 tsp doubled -> 3 tsp -> 1 tbsp
        val vanilla = RecipeIngredient(quantity = 1.5, unit = "tsp", name = "vanilla extract")
        assertEquals(
            "1 tbsp",
            IngredientScaler.formatScaledIngredient(vanilla, baseServings = 2, targetServings = 4).measure
        )
        assertEquals(
            "2 tbsp",
            IngredientScaler.formatScaledIngredient(vanilla, baseServings = 2, targetServings = 8).measure
        )

        // 1/4 cup halved -> 2 tbsp
        val milk = RecipeIngredient(quantity = 0.25, unit = "cup", name = "milk")
        assertEquals(
            "2 tbsp",
            IngredientScaler.formatScaledIngredient(milk, baseServings = 4, targetServings = 2).measure
        )

        // Unscaled servings keep the original unit untouched
        val fourTbsp = RecipeIngredient(quantity = 4.0, unit = "tbsp", name = "cream")
        assertEquals(
            "4 tbsp",
            IngredientScaler.formatScaledIngredient(fourTbsp, baseServings = 4, targetServings = 4).measure
        )

        // Non-volume units remain untouched
        val cloves = RecipeIngredient(quantity = 2.0, unit = "cloves", name = "garlic")
        assertEquals(
            "4 cloves",
            IngredientScaler.formatScaledIngredient(cloves, baseServings = 2, targetServings = 4).measure
        )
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

