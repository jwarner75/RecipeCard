package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.NutritionFacts
import com.example.data.RecipeRepository
import com.example.data.local.RecipeDatabase
import com.example.model.Recipe
import com.example.model.RecipeIngredient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecipeRepositoryTest {

    private lateinit var database: RecipeDatabase
    private lateinit var repository: RecipeRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RecipeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RecipeRepository(database.recipeDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `add update toggle favorite notes nutrition and delete persist locally`() = runTest {
        val draft = Recipe(
            title = "Garlic Butter Pasta",
            description = "Quick weeknight dinner",
            category = "Dinner",
            servings = 4,
            ingredients = listOf(
                RecipeIngredient(quantity = 12.0, unit = "oz", name = "spaghetti"),
                RecipeIngredient(quantity = 3.0, unit = "tbsp", name = "butter")
            ),
            directions = listOf("Boil pasta.", "Toss in garlic butter.")
        )

        val addResult = repository.addRecipe(draft)
        assertTrue(addResult.isSuccess)
        val id = addResult.getOrThrow()

        var list = repository.observeRecipes().first()
        assertEquals(1, list.size)
        assertEquals("Garlic Butter Pasta", list[0].title)
        assertEquals(2, list[0].ingredients.size)
        assertEquals(2, list[0].directions.size)

        repository.toggleFavorite(id, true)
        repository.updateNotes(id, "Add extra parmesan.")
        repository.updateNutrition(
            id,
            NutritionFacts(calories = 420, proteinGrams = 14.0, carbsGrams = 56.0, fatGrams = 15.0)
        )

        list = repository.observeRecipes().first()
        assertTrue(list[0].favorite)
        assertEquals("Add extra parmesan.", list[0].notes)
        assertEquals(420, list[0].calories)

        val updated = list[0].copy(title = "Roasted Garlic Butter Pasta", servings = 6)
        assertTrue(repository.updateRecipe(updated).isSuccess)
        list = repository.observeRecipes().first()
        assertEquals("Roasted Garlic Butter Pasta", list[0].title)
        assertEquals(6, list[0].servings)

        assertTrue(repository.deleteRecipe(id).isSuccess)
        list = repository.observeRecipes().first()
        assertTrue(list.isEmpty())
    }

    @Test
    fun `batch import skips duplicates when requested`() = runTest {
        repository.addRecipe(
            Recipe(
                title = "Berry Smoothie",
                ingredients = listOf(RecipeIngredient(1.0, "cup", "berries"))
            )
        )
        val existing = repository.observeRecipes().first()

        val result = repository.importRecipesBatch(
            recipesToImport = listOf(
                Recipe(title = "Berry Smoothie"),
                Recipe(title = "Green Smoothie")
            ),
            skipDuplicates = true,
            existingRecipes = existing,
            saveThumbnailLocally = { "" }
        ).getOrThrow()

        assertEquals(1, result.importedCount)
        assertEquals(1, result.skippedCount)
        assertEquals(2, repository.observeRecipes().first().size)
    }
}
