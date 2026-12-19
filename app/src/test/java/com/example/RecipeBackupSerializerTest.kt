package com.example

import com.example.data.RecipeBackupSerializer
import com.example.model.Recipe
import com.example.model.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecipeBackupSerializerTest {

    @Test
    fun roundTripsRecipeDatabasePayload() {
        val sample = listOf(
            Recipe(
                title = "Lemon Herb Salmon",
                description = "Crispy skin salmon with garlic butter.",
                category = "Dinner",
                servings = 2,
                prepTimeMinutes = 10,
                cookTimeMinutes = 14,
                sourceUrl = "",
                sourcePlatform = "Manual",
                ingredients = listOf(
                    RecipeIngredient(2.0, "fillets", "salmon", "pat dry"),
                    RecipeIngredient(1.5, "tbsp", "olive oil", "")
                ),
                directions = listOf("Season salmon.", "Sear skin-side down for 5 minutes."),
                notes = "Finish with fresh dill.",
                calories = 460,
                proteinGrams = 38.5,
                carbsGrams = 2.0,
                fatGrams = 32.0,
                fiberGrams = 0.5,
                sugarGrams = 0.5,
                sodiumMg = 410,
                favorite = true
            )
        )

        val json = RecipeBackupSerializer.toJson(sample)
        val restored = RecipeBackupSerializer.fromJson(json)

        assertEquals(1, restored.version)
        assertEquals(1, restored.recipes.size)
        val r = restored.recipes.first()
        assertEquals("Lemon Herb Salmon", r.title)
        assertEquals("Manual", r.sourcePlatform)
        assertEquals(2, r.ingredients.size)
        assertEquals("fillets", r.ingredients[0].unit)
        assertEquals(1.5, r.ingredients[1].quantity, 0.001)
        assertTrue(r.favorite)
        assertEquals(460, r.calories)
    }
}
