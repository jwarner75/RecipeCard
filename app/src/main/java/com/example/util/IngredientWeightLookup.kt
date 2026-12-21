package com.example.util

import kotlin.math.abs

/**
 * Standard US culinary weight-to-grams profile for converting volume measurements
 * (tsp, tbsp, fl oz, cup, etc.) into grams based on real ingredient density.
 *
 * Reference values follow standard US baking/culinary charts (1 US cup = 236.5882365 ml).
 */
data class IngredientWeightProfile(
    val id: String,
    val label: String,
    val gramsPerCup: Double,
    val keywords: List<String> = emptyList(),
    val isDefault: Boolean = false
) {
    val gramsPerMl: Double get() = gramsPerCup / MeasurementUnit.CUP.toBaseFactor
    val gramsPerTablespoon: Double get() = gramsPerCup / 16.0
    val gramsPerTeaspoon: Double get() = gramsPerCup / 48.0
}

object IngredientWeightLookup {

    const val DEFAULT_ID = "water_standard"

    /**
     * Ordered from most specific phrases to generic fallbacks so keyword matching
     * prefers e.g. "bread flour" over "flour" and "brown sugar" over "sugar".
     */
    val profiles: List<IngredientWeightProfile> = listOf(
        IngredientWeightProfile(
            id = DEFAULT_ID,
            label = "Water / Standard Liquid",
            gramsPerCup = MeasurementUnit.CUP.toBaseFactor,
            keywords = listOf("water", "broth", "stock"),
            isDefault = true
        ),
        // Flours & Starches
        IngredientWeightProfile(
            id = "bread_flour",
            label = "Bread Flour",
            gramsPerCup = 127.0,
            keywords = listOf("bread flour")
        ),
        IngredientWeightProfile(
            id = "whole_wheat_flour",
            label = "Whole Wheat Flour",
            gramsPerCup = 113.0,
            keywords = listOf("whole wheat flour", "whole-wheat flour", "wheat flour")
        ),
        IngredientWeightProfile(
            id = "cake_flour",
            label = "Cake / Pastry Flour",
            gramsPerCup = 113.0,
            keywords = listOf("cake flour", "pastry flour")
        ),
        IngredientWeightProfile(
            id = "almond_flour",
            label = "Almond Flour",
            gramsPerCup = 96.0,
            keywords = listOf("almond flour", "almond meal")
        ),
        IngredientWeightProfile(
            id = "ap_flour",
            label = "All-Purpose Flour",
            gramsPerCup = 120.0,
            keywords = listOf("all-purpose flour", "all purpose flour", "ap flour", "flour")
        ),
        IngredientWeightProfile(
            id = "cornstarch",
            label = "Cornstarch",
            gramsPerCup = 128.0,
            keywords = listOf("cornstarch", "corn starch")
        ),
        IngredientWeightProfile(
            id = "cocoa_powder",
            label = "Cocoa Powder",
            gramsPerCup = 85.0,
            keywords = listOf("cocoa powder", "unsweetened cocoa", "cocoa")
        ),
        // Sugars & Sweeteners
        IngredientWeightProfile(
            id = "brown_sugar",
            label = "Brown Sugar (packed)",
            gramsPerCup = 213.0,
            keywords = listOf("brown sugar")
        ),
        IngredientWeightProfile(
            id = "powdered_sugar",
            label = "Powdered Sugar",
            gramsPerCup = 113.0,
            keywords = listOf("powdered sugar", "confectioners", "icing sugar")
        ),
        IngredientWeightProfile(
            id = "sugar",
            label = "Granulated Sugar",
            gramsPerCup = 200.0,
            keywords = listOf("granulated sugar", "white sugar", "cane sugar", "sugar")
        ),
        IngredientWeightProfile(
            id = "honey",
            label = "Honey",
            gramsPerCup = 340.0,
            keywords = listOf("honey")
        ),
        IngredientWeightProfile(
            id = "maple_syrup",
            label = "Maple Syrup",
            gramsPerCup = 312.0,
            keywords = listOf("maple syrup")
        ),
        IngredientWeightProfile(
            id = "molasses",
            label = "Molasses / Corn Syrup",
            gramsPerCup = 328.0,
            keywords = listOf("molasses", "corn syrup", "golden syrup")
        ),
        // Fats & Dairy
        IngredientWeightProfile(
            id = "butter",
            label = "Butter",
            gramsPerCup = 227.0,
            keywords = listOf("unsalted butter", "salted butter", "melted butter", "butter")
        ),
        IngredientWeightProfile(
            id = "cream_cheese",
            label = "Cream Cheese",
            gramsPerCup = 227.0,
            keywords = listOf("cream cheese")
        ),
        IngredientWeightProfile(
            id = "heavy_cream",
            label = "Heavy Cream",
            gramsPerCup = 238.0,
            keywords = listOf("heavy cream", "whipping cream", "cream")
        ),
        IngredientWeightProfile(
            id = "sour_cream",
            label = "Sour Cream / Yogurt",
            gramsPerCup = 240.0,
            keywords = listOf("sour cream", "greek yogurt", "yogurt")
        ),
        IngredientWeightProfile(
            id = "buttermilk",
            label = "Buttermilk",
            gramsPerCup = 242.0,
            keywords = listOf("buttermilk")
        ),
        IngredientWeightProfile(
            id = "milk",
            label = "Milk",
            gramsPerCup = 244.0,
            keywords = listOf("whole milk", "skim milk", "almond milk", "oat milk", "milk")
        ),
        IngredientWeightProfile(
            id = "oil",
            label = "Oil (Olive / Veg.)",
            gramsPerCup = 218.0,
            keywords = listOf("olive oil", "vegetable oil", "canola oil", "coconut oil", "avocado oil", "oil")
        ),
        IngredientWeightProfile(
            id = "mayonnaise",
            label = "Mayonnaise",
            gramsPerCup = 220.0,
            keywords = listOf("mayonnaise", "mayo")
        ),
        // Leaveners, Salt & Spices
        IngredientWeightProfile(
            id = "kosher_salt",
            label = "Kosher Salt",
            gramsPerCup = 192.0,
            keywords = listOf("kosher salt")
        ),
        IngredientWeightProfile(
            id = "salt",
            label = "Table Salt",
            gramsPerCup = 288.0,
            keywords = listOf("sea salt", "table salt", "fine salt", "salt")
        ),
        IngredientWeightProfile(
            id = "baking_powder",
            label = "Baking Powder",
            gramsPerCup = 192.0,
            keywords = listOf("baking powder")
        ),
        IngredientWeightProfile(
            id = "baking_soda",
            label = "Baking Soda",
            gramsPerCup = 220.8,
            keywords = listOf("baking soda", "bicarbonate")
        ),
        IngredientWeightProfile(
            id = "yeast",
            label = "Active Dry / Instant Yeast",
            gramsPerCup = 149.0,
            keywords = listOf("instant yeast", "active dry yeast", "dry yeast", "yeast")
        ),
        IngredientWeightProfile(
            id = "vanilla_extract",
            label = "Vanilla Extract",
            gramsPerCup = 208.0,
            keywords = listOf("vanilla extract", "vanilla")
        ),
        IngredientWeightProfile(
            id = "spices",
            label = "Ground Spices / Cinnamon",
            gramsPerCup = 125.0,
            keywords = listOf(
                "cinnamon", "nutmeg", "ginger", "paprika", "cumin",
                "turmeric", "chili powder", "garlic powder", "onion powder",
                "oregano", "thyme", "rosemary", "basil", "black pepper", "pepper"
            )
        ),
        // Grains, Nuts & Mix-ins
        IngredientWeightProfile(
            id = "oats",
            label = "Rolled Oats",
            gramsPerCup = 90.0,
            keywords = listOf("rolled oats", "old-fashioned oats", "oats")
        ),
        IngredientWeightProfile(
            id = "rice",
            label = "Uncooked Rice",
            gramsPerCup = 185.0,
            keywords = listOf("white rice", "brown rice", "jasmine rice", "basmati rice", "rice")
        ),
        IngredientWeightProfile(
            id = "peanut_butter",
            label = "Peanut / Nut Butter",
            gramsPerCup = 258.0,
            keywords = listOf("peanut butter", "almond butter", "nut butter", "tahini")
        ),
        IngredientWeightProfile(
            id = "chocolate_chips",
            label = "Chocolate Chips",
            gramsPerCup = 170.0,
            keywords = listOf("chocolate chips", "chocolate chunks")
        ),
        IngredientWeightProfile(
            id = "nuts",
            label = "Chopped Nuts",
            gramsPerCup = 113.0,
            keywords = listOf("walnuts", "pecans", "almonds", "cashews", "peanuts", "nuts")
        ),
        IngredientWeightProfile(
            id = "raisins",
            label = "Raisins / Dried Fruit",
            gramsPerCup = 145.0,
            keywords = listOf("raisins", "dried cranberries", "dried fruit")
        ),
        IngredientWeightProfile(
            id = "breadcrumbs",
            label = "Dry Breadcrumbs",
            gramsPerCup = 108.0,
            keywords = listOf("breadcrumbs", "bread crumbs", "panko")
        ),
        IngredientWeightProfile(
            id = "parmesan",
            label = "Grated Parmesan",
            gramsPerCup = 100.0,
            keywords = listOf("parmesan")
        ),
        IngredientWeightProfile(
            id = "cheese_shredded",
            label = "Shredded Cheese",
            gramsPerCup = 113.0,
            keywords = listOf("cheddar", "mozzarella", "shredded cheese", "cheese")
        ),
        IngredientWeightProfile(
            id = "tomato_paste",
            label = "Tomato Paste",
            gramsPerCup = 262.0,
            keywords = listOf("tomato paste")
        ),
        IngredientWeightProfile(
            id = "jam",
            label = "Jam / Jelly / Preserves",
            gramsPerCup = 320.0,
            keywords = listOf("jam", "jelly", "preserves", "marmalade")
        ),
        IngredientWeightProfile(
            id = "minced_garlic",
            label = "Minced Garlic",
            gramsPerCup = 224.0,
            keywords = listOf("minced garlic", "garlic")
        )
    )

    val defaultProfile: IngredientWeightProfile
        get() = profiles.first()

    fun byId(id: String?): IngredientWeightProfile =
        profiles.firstOrNull { it.id == id } ?: defaultProfile

    /**
     * Matches an ingredient name (e.g., "all-purpose flour, sifted") to the best
     * standard US weight-to-grams profile, or returns null when no specific match exists.
     */
    fun findMatch(ingredientName: String): IngredientWeightProfile? {
        val normalized = ingredientName.lowercase().trim()
        if (normalized.isEmpty()) return null
        return profiles
            .filter { !it.isDefault }
            .firstOrNull { profile ->
                profile.keywords.any { keyword ->
                    Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(normalized)
                }
            } ?: if (defaultProfile.keywords.any { kw ->
                Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(normalized)
            }
        ) {
            defaultProfile
        } else {
            null
        }
    }

    /**
     * Formats gram values cleanly for digital kitchen scales:
     * whole numbers for >= 10 g (unless nearly half), 1 decimal under 10 g.
     */
    fun formatGrams(grams: Double): String {
        if (grams <= 0.0) return "0"
        return when {
            grams >= 10.0 -> {
                val rounded = kotlin.math.round(grams).toInt()
                if (abs(grams - rounded) < 0.05) {
                    rounded.toString()
                } else {
                    rounded.toString()
                }
            }
            grams >= 1.0 -> {
                val rounded = kotlin.math.round(grams * 10.0) / 10.0
                if (abs(rounded - kotlin.math.round(rounded)) < 0.05) {
                    kotlin.math.round(rounded).toInt().toString()
                } else {
                    String.format(java.util.Locale.US, "%.1f", rounded)
                }
            }
            else -> {
                val rounded = kotlin.math.round(grams * 100.0) / 100.0
                String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
            }
        }
    }
}
