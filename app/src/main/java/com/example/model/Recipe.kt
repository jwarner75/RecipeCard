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
) {
    val categoryList: List<String>
        get() = RecipeCategories.parseList(category).ifEmpty { listOf("Other") }
}

object RecipeCategories {
    const val SEPARATOR = ", "
    const val MAX_STORED_LENGTH = 500

    val editableCategories = listOf(
        "Breakfast",
        "Lunch",
        "Dinner",
        "Appetizers",
        "Side Dishes",
        "Soups & Stews",
        "Salads",
        "Baked Goods",
        "Dessert",
        "Snacks",
        "Sauces",
        "Seasoning",
        "Drinks",
        "Keto",
        "Vegan",
        "Vegetarian",
        "Gluten-Free",
        "Slow Cooker",
        "Grill & BBQ",
        "Quick & Easy",
        "Other"
    )

    val filterOptions = listOf("All", "Favorites") + editableCategories

    fun parseList(raw: String): List<String> {
        val parts = raw.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (parts.isEmpty()) return emptyList()
        val seen = LinkedHashSet<String>()
        val seenLower = HashSet<String>()
        parts.forEach { part ->
            val canonical = editableCategories.firstOrNull {
                it.equals(part, ignoreCase = true)
            } ?: part.take(40)
            if (seenLower.add(canonical.lowercase())) {
                seen.add(canonical)
            }
        }
        return seen.toList()
    }

    fun formatList(categories: Collection<String>): String {
        val normalized = categories
            .flatMap { parseList(it) }
            .distinctBy { it.lowercase() }
        return if (normalized.isEmpty()) {
            "Other"
        } else {
            normalized.joinToString(SEPARATOR).take(MAX_STORED_LENGTH)
        }
    }

    fun matchesFilter(rawCategories: String, filterCategory: String): Boolean {
        if (filterCategory == "All") return true
        return parseList(rawCategories).any { it.equals(filterCategory, ignoreCase = true) }
    }
}
