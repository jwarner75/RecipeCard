package com.example.data

import android.util.Log
import com.example.model.RecipeIngredient
import com.example.util.IngredientScaler
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.roundToInt

data class NutritionFacts(
    val calories: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val sugarGrams: Double = 0.0,
    val sodiumMg: Int = 0
)

class NutritionEstimationService {

    private val nutritionSchema = Schema.obj(
        properties = mapOf(
            "calories" to Schema.integer(description = "Estimated calories (kcal) per single serving"),
            "proteinGrams" to Schema.double(description = "Estimated protein in grams per single serving"),
            "carbsGrams" to Schema.double(description = "Estimated total carbohydrates in grams per single serving"),
            "fatGrams" to Schema.double(description = "Estimated total fat in grams per single serving"),
            "fiberGrams" to Schema.double(description = "Estimated dietary fiber in grams per single serving"),
            "sugarGrams" to Schema.double(description = "Estimated total sugars in grams per single serving"),
            "sodiumMg" to Schema.integer(description = "Estimated sodium in milligrams per single serving")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = nutritionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun estimateNutrition(
        title: String,
        category: String,
        servings: Int,
        ingredients: List<RecipeIngredient>
    ): Result<NutritionFacts> {
        val validIngredients = ingredients.filter {
            it.name.trim().isNotEmpty() && !com.example.util.RecipeTextParser.isSectionHeader(it)
        }
        if (validIngredients.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Add at least one ingredient to estimate nutritional facts.")
            )
        }

        val safeServings = servings.coerceIn(1, 200)
        val ingredientsBlock = validIngredients.joinToString("\n") { ing ->
            val qtyText = if (ing.quantity > 0.0) {
                IngredientScaler.formatQuantity(ing.quantity)
            } else {
                ""
            }
            val measure = listOf(qtyText, ing.unit.trim()).filter { it.isNotBlank() }.joinToString(" ")
            val note = if (ing.note.isNotBlank()) " (${ing.note.trim()})" else ""
            if (measure.isNotBlank()) "- $measure ${ing.name.trim()}$note"
            else "- ${ing.name.trim()}$note (to taste / standard small amount)"
        }

        val prompt = """
            You are a registered dietitian and culinary nutrition analyst.
            Calculate realistic, USDA-consistent PER-SERVING nutritional facts for the recipe below.
            
            Rules:
            - Compute total nutrition across ALL listed ingredients, then divide evenly by $safeServings serving(s).
            - Use standard culinary assumptions when an item says "to taste" (e.g., pinch of salt/pepper).
            - Return per-serving values only (not whole-batch totals).
            - Round macros to 1 decimal place and calories/sodium to whole integers.
            
            Recipe Title: ${title.trim().ifBlank { "Home-cooked dish" }}
            Category: ${category.trim().ifBlank { "General" }}
            Total Servings: $safeServings
            Ingredients:
            $ingredientsBlock
        """.trimIndent()

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text
                    if (!text.isNullOrEmpty()) {
                        buffer.append(text)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Nutrition calculation returned an empty response."))
            }

            Result.success(parseNutritionJson(jsonString))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Nutrition estimation timed out after fallback", e)
            Result.failure(IllegalStateException("Nutrition calculation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Nutrition estimation failed", e)
            Result.failure(e)
        }
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary nutrition model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary nutrition model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    companion object {
        private const val TAG = "NutritionEstService"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )

        fun parseNutritionJson(jsonString: String): NutritionFacts {
            val json = JSONObject(jsonString)
            return NutritionFacts(
                calories = json.optDouble("calories", 0.0).roundToInt().coerceIn(0, 10000),
                proteinGrams = roundOneDecimal(json.optDouble("proteinGrams", 0.0)).coerceIn(0.0, 1000.0),
                carbsGrams = roundOneDecimal(json.optDouble("carbsGrams", 0.0)).coerceIn(0.0, 1000.0),
                fatGrams = roundOneDecimal(json.optDouble("fatGrams", 0.0)).coerceIn(0.0, 1000.0),
                fiberGrams = roundOneDecimal(json.optDouble("fiberGrams", 0.0)).coerceIn(0.0, 500.0),
                sugarGrams = roundOneDecimal(json.optDouble("sugarGrams", 0.0)).coerceIn(0.0, 500.0),
                sodiumMg = json.optDouble("sodiumMg", 0.0).roundToInt().coerceIn(0, 50000)
            )
        }

        private fun roundOneDecimal(value: Double): Double {
            if (value.isNaN() || value.isInfinite()) return 0.0
            return (value * 10.0).roundToInt() / 10.0
        }
    }
}
