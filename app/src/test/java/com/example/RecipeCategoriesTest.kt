package com.example

import com.example.model.Recipe
import com.example.model.RecipeCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeCategoriesTest {

    @Test
    fun parsesAndFormatsMultipleCategoriesWithoutDuplicates() {
        val parsed = RecipeCategories.parseList("baked goods, Lunch, dinner, LUNCH, ")
        assertEquals(listOf("Baked Goods", "Lunch", "Dinner"), parsed)
        assertEquals("Baked Goods, Lunch, Dinner", RecipeCategories.formatList(parsed))
        assertEquals("Other", RecipeCategories.formatList(emptyList()))
    }

    @Test
    fun matchesAnyAssignedCategoryFilter() {
        val stuffingCategory = "Baked Goods, Lunch, Dinner"
        assertTrue(RecipeCategories.matchesFilter(stuffingCategory, "All"))
        assertTrue(RecipeCategories.matchesFilter(stuffingCategory, "Baked Goods"))
        assertTrue(RecipeCategories.matchesFilter(stuffingCategory, "Lunch"))
        assertTrue(RecipeCategories.matchesFilter(stuffingCategory, "Dinner"))
        assertFalse(RecipeCategories.matchesFilter(stuffingCategory, "Dessert"))
        assertFalse(RecipeCategories.matchesFilter(stuffingCategory, "Keto"))
    }

    @Test
    fun exposesMultipleCategoriesOnRecipe() {
        val stuffing = Recipe(
            title = "Holiday Herb Stuffing",
            category = "Baked Goods, Lunch, Dinner, Side Dishes"
        )
        assertEquals(
            listOf("Baked Goods", "Lunch", "Dinner", "Side Dishes"),
            stuffing.categoryList
        )
    }

    @Test
    fun instantPotCategoryAvailableAndFilterable() {
        assertTrue("Instant Pot" in RecipeCategories.editableCategories)
        assertTrue("Instant Pot" in RecipeCategories.filterOptions)
        assertTrue(RecipeCategories.matchesFilter("Instant Pot, Dinner", "Instant Pot"))
        assertFalse(RecipeCategories.matchesFilter("Baked Goods, Dessert", "Instant Pot"))
    }

    @Test
    fun newRecipeLeavesCategoryEmptyByDefault() {
        val draft = Recipe(title = "New Chili")
        assertEquals("", draft.category)
        assertTrue(draft.categoryList.isEmpty())
    }
}
