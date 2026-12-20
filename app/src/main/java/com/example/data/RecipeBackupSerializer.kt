package com.example.data

import com.example.model.Recipe
import com.example.model.RecipeCategories
import com.example.model.RecipeIngredient
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class RecipeBackupPayload(
    val version: Int,
    val exportedAtIso: String,
    val recipes: List<Recipe>
)

object RecipeBackupSerializer {

    const val BACKUP_FILE_NAME = "recipecard_backup.json"
    const val BACKUP_MIME_TYPE = "application/json"

    private const val FORMAT_ID = "recipecard_backup"
    private const val CURRENT_VERSION = 1

    fun toJson(recipes: List<Recipe>): String {
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val recipesArray = JSONArray()
        recipes.forEach { recipe ->
            recipesArray.put(recipeToJsonObject(recipe))
        }

        val root = JSONObject().apply {
            put("format", FORMAT_ID)
            put("version", CURRENT_VERSION)
            put("exportedAtIso", isoFormatter.format(Date()))
            put("recipeCount", recipes.size)
            put("recipes", recipesArray)
        }
        return root.toString(2)
    }

    fun fromJson(rawJson: String): RecipeBackupPayload {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) {
            throw IllegalArgumentException("Backup file is empty.")
        }

        val root = JSONObject(trimmed)
        val recipesArray = root.optJSONArray("recipes")
            ?: throw IllegalArgumentException("Invalid RecipeCard backup file: missing 'recipes' array.")

        val recipes = buildList {
            for (i in 0 until recipesArray.length()) {
                val obj = recipesArray.optJSONObject(i) ?: continue
                add(jsonObjectToRecipe(obj))
            }
        }

        return RecipeBackupPayload(
            version = root.optInt("version", 1),
            exportedAtIso = root.optString("exportedAtIso", ""),
            recipes = recipes
        )
    }

    private fun recipeToJsonObject(recipe: Recipe): JSONObject {
        val ingredientsArray = JSONArray()
        recipe.ingredients.forEach { ing ->
            ingredientsArray.put(
                JSONObject().apply {
                    put("quantity", ing.quantity)
                    put("unit", ing.unit)
                    put("name", ing.name)
                    put("note", ing.note)
                }
            )
        }

        val directionsArray = JSONArray()
        recipe.directions.forEach { step ->
            directionsArray.put(step)
        }

        return JSONObject().apply {
            put("title", recipe.title)
            put("description", recipe.description)
            put("category", recipe.category)
            put("servings", recipe.servings)
            put("prepTimeMinutes", recipe.prepTimeMinutes)
            put("cookTimeMinutes", recipe.cookTimeMinutes)
            put("photoUrl", recipe.photoUrl)
            put("photoThumbnailBase64", recipe.photoThumbnailBase64)
            put("sourceUrl", recipe.sourceUrl)
            put("sourcePlatform", recipe.sourcePlatform)
            put("ingredients", ingredientsArray)
            put("directions", directionsArray)
            put("notes", recipe.notes)
            put("calories", recipe.calories)
            put("proteinGrams", recipe.proteinGrams)
            put("carbsGrams", recipe.carbsGrams)
            put("fatGrams", recipe.fatGrams)
            put("fiberGrams", recipe.fiberGrams)
            put("sugarGrams", recipe.sugarGrams)
            put("sodiumMg", recipe.sodiumMg)
            put("favorite", recipe.favorite)
        }
    }

    private fun jsonObjectToRecipe(obj: JSONObject): Recipe {
        val ingredientsJson = obj.optJSONArray("ingredients") ?: JSONArray()
        val ingredients = buildList {
            for (i in 0 until ingredientsJson.length()) {
                val ingObj = ingredientsJson.optJSONObject(i) ?: continue
                val name = ingObj.optString("name").trim()
                if (name.isNotBlank()) {
                    add(
                        RecipeIngredient(
                            quantity = ingObj.optDouble("quantity", 0.0).coerceAtLeast(0.0),
                            unit = ingObj.optString("unit").trim(),
                            name = name,
                            note = ingObj.optString("note").trim()
                        )
                    )
                }
            }
        }

        val directionsJson = obj.optJSONArray("directions") ?: JSONArray()
        val directions = buildList {
            for (i in 0 until directionsJson.length()) {
                val step = directionsJson.optString(i).trim()
                if (step.isNotBlank()) add(step)
            }
        }

        val rawCategory = obj.optString("category", "Dinner")
        val category = RecipeCategories.editableCategories.firstOrNull {
            it.equals(rawCategory, ignoreCase = true)
        } ?: rawCategory.trim().ifBlank { "Other" }.take(40)

        return Recipe(
            title = obj.optString("title").trim().ifBlank { "Untitled Recipe" }.take(120),
            description = obj.optString("description").take(2000),
            category = category,
            servings = obj.optInt("servings", 4).coerceIn(1, 200),
            prepTimeMinutes = obj.optInt("prepTimeMinutes", 0).coerceIn(0, 1440),
            cookTimeMinutes = obj.optInt("cookTimeMinutes", 0).coerceIn(0, 1440),
            photoUrl = obj.optString("photoUrl").take(2000),
            localPhotoPath = "",
            photoThumbnailBase64 = obj.optString("photoThumbnailBase64").take(250000),
            sourceUrl = obj.optString("sourceUrl").take(2000),
            sourcePlatform = obj.optString("sourcePlatform", "Manual").ifBlank { "Manual" }.take(40),
            ingredients = ingredients,
            directions = directions,
            notes = obj.optString("notes").take(5000),
            calories = obj.optInt("calories", 0).coerceIn(0, 10000),
            proteinGrams = obj.optDouble("proteinGrams", 0.0).coerceIn(0.0, 1000.0),
            carbsGrams = obj.optDouble("carbsGrams", 0.0).coerceIn(0.0, 1000.0),
            fatGrams = obj.optDouble("fatGrams", 0.0).coerceIn(0.0, 1000.0),
            fiberGrams = obj.optDouble("fiberGrams", 0.0).coerceIn(0.0, 500.0),
            sugarGrams = obj.optDouble("sugarGrams", 0.0).coerceIn(0.0, 500.0),
            sodiumMg = obj.optInt("sodiumMg", 0).coerceIn(0, 50000),
            favorite = obj.optBoolean("favorite", false)
        )
    }
}
