package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Recipe
import com.example.model.RecipeIngredient
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val servings: Int,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val photoUrl: String,
    val localPhotoPath: String,
    val photoThumbnailBase64: String,
    val sourceUrl: String,
    val sourcePlatform: String,
    val ingredientsJson: String,
    val directionsJson: String,
    val notes: String,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val sugarGrams: Double,
    val sodiumMg: Int,
    val favorite: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    fun toDomain(): Recipe = Recipe(
        id = id,
        title = title,
        description = description,
        category = category,
        servings = servings,
        prepTimeMinutes = prepTimeMinutes,
        cookTimeMinutes = cookTimeMinutes,
        photoUrl = photoUrl,
        localPhotoPath = localPhotoPath,
        photoThumbnailBase64 = photoThumbnailBase64,
        sourceUrl = sourceUrl,
        sourcePlatform = sourcePlatform,
        ingredients = parseIngredientsJson(ingredientsJson),
        directions = parseDirectionsJson(directionsJson),
        notes = notes,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        fiberGrams = fiberGrams,
        sugarGrams = sugarGrams,
        sodiumMg = sodiumMg,
        favorite = favorite,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )

    companion object {
        fun fromDomain(
            recipe: Recipe,
            idOverride: String = recipe.id,
            createdAtMs: Long,
            updatedAtMs: Long
        ): RecipeEntity = RecipeEntity(
            id = idOverride,
            title = recipe.title.trim().take(120),
            description = recipe.description.trim().take(2000),
            category = com.example.model.RecipeCategories.formatList(listOf(recipe.category)),
            servings = recipe.servings.coerceIn(1, 200),
            prepTimeMinutes = recipe.prepTimeMinutes.coerceIn(0, 1440),
            cookTimeMinutes = recipe.cookTimeMinutes.coerceIn(0, 1440),
            photoUrl = recipe.photoUrl.trim().take(2000),
            localPhotoPath = recipe.localPhotoPath.trim().take(500),
            photoThumbnailBase64 = recipe.photoThumbnailBase64.take(250000),
            sourceUrl = recipe.sourceUrl.trim().take(2000),
            sourcePlatform = recipe.sourcePlatform.trim().ifBlank { "Manual" }.take(40),
            ingredientsJson = serializeIngredients(recipe.ingredients.take(80)),
            directionsJson = serializeDirections(recipe.directions.take(60)),
            notes = recipe.notes.trim().take(5000),
            calories = recipe.calories.coerceIn(0, 10000),
            proteinGrams = recipe.proteinGrams.coerceIn(0.0, 1000.0),
            carbsGrams = recipe.carbsGrams.coerceIn(0.0, 1000.0),
            fatGrams = recipe.fatGrams.coerceIn(0.0, 1000.0),
            fiberGrams = recipe.fiberGrams.coerceIn(0.0, 500.0),
            sugarGrams = recipe.sugarGrams.coerceIn(0.0, 500.0),
            sodiumMg = recipe.sodiumMg.coerceIn(0, 50000),
            favorite = recipe.favorite,
            createdAtEpochMs = createdAtMs,
            updatedAtEpochMs = updatedAtMs
        )

        private fun serializeIngredients(ingredients: List<RecipeIngredient>): String {
            val array = JSONArray()
            ingredients.forEach { ing ->
                array.put(
                    JSONObject().apply {
                        put("quantity", ing.quantity)
                        put("unit", ing.unit)
                        put("name", ing.name)
                        put("note", ing.note)
                    }
                )
            }
            return array.toString()
        }

        private fun parseIngredientsJson(raw: String): List<RecipeIngredient> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim()
                        if (name.isNotBlank()) {
                            add(
                                RecipeIngredient(
                                    quantity = obj.optDouble("quantity", 0.0).coerceAtLeast(0.0),
                                    unit = obj.optString("unit").trim(),
                                    name = name,
                                    note = obj.optString("note").trim()
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun serializeDirections(directions: List<String>): String {
            val array = JSONArray()
            directions.forEach { array.put(it) }
            return array.toString()
        }

        private fun parseDirectionsJson(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val step = array.optString(i).trim()
                        if (step.isNotBlank()) add(step)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
