package com.example

import com.example.data.RecipeSortOrder
import com.example.data.RecipeViewMode
import com.example.model.Recipe
import com.example.util.sortRecipes
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeSortHelperTest {

    private val sampleRecipes = listOf(
        Recipe(id = "1", title = "zucchini bread", updatedAtEpochMs = 100L),
        Recipe(id = "2", title = "Apple Pie", updatedAtEpochMs = 200L),
        Recipe(id = "3", title = "  banana muffins", updatedAtEpochMs = 300L),
        Recipe(id = "4", title = "apple pie", updatedAtEpochMs = 500L)
    )

    @Test
    fun sortsAscendingCaseInsensitiveAndTrimmed() {
        val sorted = sortRecipes(sampleRecipes, RecipeSortOrder.ASCENDING)
        assertEquals(listOf("2", "4", "3", "1"), sorted.map { it.id })
    }

    @Test
    fun sortsDescendingCaseInsensitiveAndTrimmed() {
        val sorted = sortRecipes(sampleRecipes, RecipeSortOrder.DESCENDING)
        assertEquals(listOf("1", "3", "4", "2"), sorted.map { it.id })
    }

    @Test
    fun togglesAndRestoresPreferencesSafely() {
        assertEquals(RecipeSortOrder.DESCENDING, RecipeSortOrder.ASCENDING.toggled())
        assertEquals(RecipeSortOrder.ASCENDING, RecipeSortOrder.DESCENDING.toggled())
        assertEquals(RecipeSortOrder.ASCENDING, RecipeSortOrder.fromStored("UNKNOWN"))
        assertEquals(RecipeViewMode.DETAILED_LIST, RecipeViewMode.fromStored(null))
        assertEquals(RecipeViewMode.SMALL_ICON, RecipeViewMode.fromStored("SMALL_ICON"))
        assertEquals(RecipeViewMode.LARGE_ICON, RecipeViewMode.fromStored("LARGE_ICON"))
    }
}
