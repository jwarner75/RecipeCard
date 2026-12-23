package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.local.RecipeDao
import com.example.data.local.RecipeEntity
import com.example.model.Recipe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.UUID

class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun isCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return false
        return try {
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun observeIsOnline(): Flow<Boolean> = callbackFlow {
        val cm = connectivityManager
        trySend(isCurrentlyOnline())
        if (cm == null) {
            awaitClose {}
            return@callbackFlow
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(isCurrentlyOnline())
            }

            override fun onLost(network: Network) {
                trySend(isCurrentlyOnline())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                trySend(isCurrentlyOnline())
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val registered = runCatching {
            cm.registerNetworkCallback(request, callback)
            true
        }.getOrDefault(false)
        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()
}

class RecipeRepository(
    private val recipeDao: RecipeDao
) {
    fun observeRecipes(): Flow<List<Recipe>> =
        recipeDao.observeAllRecipes().map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun addRecipe(recipe: Recipe): Result<String> {
        return try {
            require(recipe.title.trim().isNotEmpty()) { "Recipe title is required." }
            require(recipe.servings in 1..200) { "Servings must be between 1 and 200." }

            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val entity = RecipeEntity.fromDomain(
                recipe = recipe,
                idOverride = id,
                createdAtMs = now,
                updatedAtMs = now
            )
            recipeDao.upsert(entity)
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateRecipe(recipe: Recipe): Result<Unit> {
        return try {
            require(recipe.id.isNotBlank()) { "Recipe ID must not be blank." }
            require(recipe.title.trim().isNotEmpty()) { "Recipe title is required." }
            require(recipe.servings in 1..200) { "Servings must be between 1 and 200." }

            val now = System.currentTimeMillis()
            val createdAt = recipe.createdAtEpochMs.takeIf { it > 0L } ?: now
            val entity = RecipeEntity.fromDomain(
                recipe = recipe,
                idOverride = recipe.id,
                createdAtMs = createdAt,
                updatedAtMs = now
            )
            recipeDao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(recipeId: String, favorite: Boolean): Result<Unit> {
        return try {
            require(recipeId.isNotBlank()) { "Recipe ID must not be blank." }
            recipeDao.updateFavorite(
                id = recipeId,
                favorite = favorite,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateNotes(recipeId: String, notes: String): Result<Unit> {
        return try {
            require(recipeId.isNotBlank()) { "Recipe ID must not be blank." }
            recipeDao.updateNotes(
                id = recipeId,
                notes = notes.trim().take(5000),
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePhoto(
        recipeId: String,
        photoUrl: String,
        localPhotoPath: String,
        thumbnailBase64: String
    ): Result<Unit> {
        return try {
            require(recipeId.isNotBlank()) { "Recipe ID must not be blank." }
            recipeDao.updatePhoto(
                id = recipeId,
                photoUrl = photoUrl.trim().take(2000),
                localPhotoPath = localPhotoPath.trim().take(500),
                thumbnailBase64 = thumbnailBase64.take(250000),
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateNutrition(
        recipeId: String,
        nutrition: NutritionFacts
    ): Result<Unit> {
        return try {
            require(recipeId.isNotBlank()) { "Recipe ID must not be blank." }
            recipeDao.updateNutrition(
                id = recipeId,
                calories = nutrition.calories.coerceIn(0, 10000),
                proteinGrams = nutrition.proteinGrams.coerceIn(0.0, 1000.0),
                carbsGrams = nutrition.carbsGrams.coerceIn(0.0, 1000.0),
                fatGrams = nutrition.fatGrams.coerceIn(0.0, 1000.0),
                fiberGrams = nutrition.fiberGrams.coerceIn(0.0, 500.0),
                sugarGrams = nutrition.sugarGrams.coerceIn(0.0, 500.0),
                sodiumMg = nutrition.sodiumMg.coerceIn(0, 50000),
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRecipe(recipeId: String): Result<Unit> {
        return try {
            require(recipeId.isNotBlank()) { "Recipe ID must not be blank." }
            recipeDao.deleteById(recipeId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importRecipesBatch(
        recipesToImport: List<Recipe>,
        skipDuplicates: Boolean,
        existingRecipes: List<Recipe>,
        saveThumbnailLocally: suspend (String) -> String
    ): Result<ImportBatchResult> {
        return try {
            val existingKeys = existingRecipes.map {
                normalizeDuplicateKey(it.title, it.sourceUrl)
            }.toMutableSet()

            val now = System.currentTimeMillis()
            val entitiesToInsert = mutableListOf<RecipeEntity>()
            var skippedCount = 0

            for (incoming in recipesToImport) {
                val cleanTitle = incoming.title.trim()
                if (cleanTitle.isEmpty()) {
                    skippedCount++
                    continue
                }
                val key = normalizeDuplicateKey(cleanTitle, incoming.sourceUrl)
                if (skipDuplicates && key in existingKeys) {
                    skippedCount++
                    continue
                }
                existingKeys.add(key)

                val localPath = if (incoming.photoThumbnailBase64.isNotBlank()) {
                    saveThumbnailLocally(incoming.photoThumbnailBase64)
                } else ""

                val newId = UUID.randomUUID().toString()
                val createdAt = incoming.createdAtEpochMs.takeIf { it > 0L } ?: now
                entitiesToInsert.add(
                    RecipeEntity.fromDomain(
                        recipe = incoming.copy(localPhotoPath = localPath),
                        idOverride = newId,
                        createdAtMs = createdAt,
                        updatedAtMs = now
                    )
                )
            }

            if (entitiesToInsert.isEmpty()) {
                return Result.success(ImportBatchResult(importedCount = 0, skippedCount = skippedCount))
            }

            recipeDao.upsertAll(entitiesToInsert)
            Result.success(ImportBatchResult(importedCount = entitiesToInsert.size, skippedCount = skippedCount))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeDuplicateKey(title: String, sourceUrl: String): String {
        val normTitle = title.trim().lowercase()
        val normUrl = sourceUrl.trim().lowercase()
        return "$normTitle|$normUrl"
    }
}

data class ImportBatchResult(
    val importedCount: Int,
    val skippedCount: Int
)
