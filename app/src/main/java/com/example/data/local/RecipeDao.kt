package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {

    @Query("SELECT * FROM recipes ORDER BY updatedAtEpochMs DESC, createdAtEpochMs DESC")
    fun observeAllRecipes(): Flow<List<RecipeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<RecipeEntity>)

    @Query("UPDATE recipes SET favorite = :favorite, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: String, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE recipes SET notes = :notes, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: String, notes: String, updatedAt: Long)

    @Query(
        "UPDATE recipes SET photoUrl = :photoUrl, localPhotoPath = :localPhotoPath, " +
            "photoThumbnailBase64 = :thumbnailBase64, updatedAtEpochMs = :updatedAt WHERE id = :id"
    )
    suspend fun updatePhoto(
        id: String,
        photoUrl: String,
        localPhotoPath: String,
        thumbnailBase64: String,
        updatedAt: Long
    )

    @Query(
        "UPDATE recipes SET calories = :calories, proteinGrams = :proteinGrams, " +
            "carbsGrams = :carbsGrams, fatGrams = :fatGrams, fiberGrams = :fiberGrams, " +
            "sugarGrams = :sugarGrams, sodiumMg = :sodiumMg, updatedAtEpochMs = :updatedAt WHERE id = :id"
    )
    suspend fun updateNutrition(
        id: String,
        calories: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double,
        fiberGrams: Double,
        sugarGrams: Double,
        sodiumMg: Int,
        updatedAt: Long
    )

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteById(id: String)
}
