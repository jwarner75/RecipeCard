package com.example

import com.example.model.RecipeIngredient
import com.example.util.RecipeTextParser
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeTextParserTest {

    @Test
    fun parseIngredients_handlesWholeDecimalsFractionsMixedAndUnicode() {
        val raw = """
            2 cups all-purpose flour
            1.5 tsp vanilla extract
            1/2 tsp baking soda
            1 1/4 cups brown sugar, packed
            ¾ cup butter, softened
            1½ tbsp olive oil
        """.trimIndent()

        val parsed = RecipeTextParser.parseIngredients(raw)
        assertEquals(6, parsed.size)

        assertEquals(RecipeIngredient(2.0, "cups", "all-purpose flour", ""), parsed[0])
        assertEquals(RecipeIngredient(1.5, "tsp", "vanilla extract", ""), parsed[1])
        assertEquals(RecipeIngredient(0.5, "tsp", "baking soda", ""), parsed[2])
        assertEquals(RecipeIngredient(1.25, "cups", "brown sugar", "packed"), parsed[3])
        assertEquals(RecipeIngredient(0.75, "cup", "butter", "softened"), parsed[4])
        assertEquals(RecipeIngredient(1.5, "tbsp", "olive oil", ""), parsed[5])
    }

    @Test
    fun parseIngredients_handlesMultiWordUnitsNoUnitsNoQuantitiesBulletsAndRanges() {
        val raw = """
            - 4 fl oz heavy cream
            * 2 large eggs
            • Salt and pepper to taste
            1-2 tbsp. honey
            
            [ ] 3 cloves garlic, minced
        """.trimIndent()

        val parsed = RecipeTextParser.parseIngredients(raw)
        assertEquals(5, parsed.size)

        assertEquals(RecipeIngredient(4.0, "fl oz", "heavy cream", ""), parsed[0])
        assertEquals(RecipeIngredient(2.0, "", "large eggs", ""), parsed[1])
        assertEquals(RecipeIngredient(0.0, "", "Salt and pepper to taste", ""), parsed[2])
        assertEquals(RecipeIngredient(1.0, "tbsp", "honey", ""), parsed[3])
        assertEquals(RecipeIngredient(3.0, "cloves", "garlic", "minced"), parsed[4])
    }

    @Test
    fun parseDirections_stripsLeadingNumbersStepLabelsAndBullets() {
        val raw = """
            1. Preheat oven to 375°F.
            2) Mix flour and salt together.
            Step 3: Fold in wet ingredients.
            - Bake for 25 minutes.
            
            Let cool before slicing.
        """.trimIndent()

        val steps = RecipeTextParser.parseDirections(raw)
        assertEquals(
            listOf(
                "Preheat oven to 375°F.",
                "Mix flour and salt together.",
                "Fold in wet ingredients.",
                "Bake for 25 minutes.",
                "Let cool before slicing."
            ),
            steps
        )
    }

    @Test
    fun formatAndReparse_roundTripsCleanly() {
        val original = listOf(
            RecipeIngredient(1.5, "cups", "rolled oats", ""),
            RecipeIngredient(0.5, "tsp", "cinnamon", "ground"),
            RecipeIngredient(2.0, "", "bananas", "mashed"),
            RecipeIngredient(0.0, "", "Pinch of sea salt", "")
        )

        val formatted = RecipeTextParser.formatIngredients(original)
        val reparsed = RecipeTextParser.parseIngredients(formatted)
        assertEquals(original, reparsed)
    }

    @Test
    fun parseIngredients_doesNotLoseLineWhenOnlyQuantityAndUnit() {
        val parsed = RecipeTextParser.parseIngredients("2 cups")
        assertEquals(1, parsed.size)
        assertEquals(RecipeIngredient(0.0, "", "2 cups", ""), parsed[0])
    }

    @Test
    fun sectionHeaders_parseHighlightAndRoundTripInIngredientsAndDirections() {
        assertEquals("Wet", RecipeTextParser.extractSectionTitle("[Wet]"))
        assertEquals("Pie Crust", RecipeTextParser.extractSectionTitle("  [ Pie Crust ]  "))
        assertEquals(null, RecipeTextParser.extractSectionTitle("[ ]"))
        assertEquals(null, RecipeTextParser.extractSectionTitle("[x]"))
        assertEquals(null, RecipeTextParser.extractSectionTitle("[ ] 2 eggs"))

        val rawIngredients = """
            [Dry]
            2 cups flour
            1 tsp salt
            [Wet]
            1 cup milk
        """.trimIndent()
        val parsedIng = RecipeTextParser.parseIngredients(rawIngredients)
        assertEquals(5, parsedIng.size)
        assertEquals(true, RecipeTextParser.isSectionHeader(parsedIng[0]))
        assertEquals("[Dry]", parsedIng[0].name)
        assertEquals(false, RecipeTextParser.isSectionHeader(parsedIng[1]))
        assertEquals(true, RecipeTextParser.isSectionHeader(parsedIng[3]))
        assertEquals("[Wet]", parsedIng[3].name)

        // Round-trips cleanly
        val formattedIng = RecipeTextParser.formatIngredients(parsedIng)
        assertEquals(parsedIng, RecipeTextParser.parseIngredients(formattedIng))

        val rawDirections = """
            [Pie Crust]
            1. Cut butter into flour.
            2. Press into pan.
            [Filling]
            1. Combine apples and sugar.
        """.trimIndent()
        val parsedDirs = RecipeTextParser.parseDirections(rawDirections)
        assertEquals(
            listOf(
                "[Pie Crust]",
                "Cut butter into flour.",
                "Press into pan.",
                "[Filling]",
                "Combine apples and sugar."
            ),
            parsedDirs
        )
        assertEquals("Pie Crust", RecipeTextParser.extractSectionTitle(parsedDirs[0]))
        assertEquals("Filling", RecipeTextParser.extractSectionTitle(parsedDirs[3]))
    }
}

