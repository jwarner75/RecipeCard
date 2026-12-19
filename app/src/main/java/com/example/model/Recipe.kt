package com.example.model

data class RecipeIngredient(
    val quantity: Double = 0.0,
    val unit: String = "",
    val name: String = "",
    val note: String = ""
)

data class Recipe(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Dinner",
    val servings: Int = 4,
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val photoUrl: String = "",
    val localPhotoPath: String = "",
    val photoThumbnailBase64: String = "",
    val sourceUrl: String = "",
    val sourcePlatform: String = "Manual",
    val ingredients: List<RecipeIngredient> = emptyList(),
    val directions: List<String> = emptyList(),
    val notes: String = "",
    val calories: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val sugarGrams: Double = 0.0,
    val sodiumMg: Int = 0,
    val favorite: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

object RecipeCategories {
    val filterOptions = listOf(
        "All",
        "Favorites",
        "Breakfast",
        "Lunch",
        "Dinner",
        "Dessert",
        "Snacks",
        "Drinks",
        "Vegan",
        "Quick & Easy",
        "Other"
    )

    val editableCategories = listOf(
        "Breakfast",
        "Lunch",
        "Dinner",
        "Dessert",
        "Snacks",
        "Drinks",
        "Vegan",
        "Quick & Easy",
        "Other"
    )
}
