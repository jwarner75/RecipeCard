package com.example.util

import com.example.data.RecipeSortOrder
import com.example.model.Recipe
import java.util.Locale

fun sortRecipes(
    recipes: List<Recipe>,
    sortOrder: RecipeSortOrder
): List<Recipe> {
    return when (sortOrder) {
        RecipeSortOrder.ASCENDING -> recipes.sortedWith(
            compareBy<Recipe>(
                { it.title.trim().lowercase(Locale.ROOT) },
                { it.updatedAtEpochMs },
                { it.id }
            )
        )
        RecipeSortOrder.DESCENDING -> recipes.sortedWith(
            compareByDescending<Recipe> { it.title.trim().lowercase(Locale.ROOT) }
                .thenByDescending { it.updatedAtEpochMs }
                .thenByDescending { it.id }
        )
    }
}
