package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

class AiPhotoService {

    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateDishPhoto(
        title: String,
        description: String,
        category: String
    ): Result<Bitmap> {
        return try {
            val cleanTitle = title.trim().ifBlank { "Homemade Dish" }
            val cleanDesc = description.trim()
            val prompt = buildString {
                append("Warm natural-light editorial food photography of ")
                append(cleanTitle)
                if (cleanDesc.isNotBlank()) {
                    append(". Dish details: ")
                    append(cleanDesc)
                }
                if (category.isNotBlank() && category != "Other") {
                    append(". Culinary category: ")
                    append(category)
                }
                append(". Plated appetizingly on handmade ceramic dishware resting on soft linen, shallow depth of field, rich textures, high resolution, no text or watermarks.")
            }

            val bitmap = withTimeout(60_000L) {
                val response = imageModel.generateContent(prompt)
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
            }

            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("No image was returned by Gemini."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI photo quota exceeded", e)
            Result.failure(IllegalStateException("AI photo quota exceeded. Please try again later."))
        } catch (e: Exception) {
            Log.e(TAG, "AI dish photo generation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "AiPhotoService"
    }
}
