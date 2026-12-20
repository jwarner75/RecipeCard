package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiPhotoService
import com.example.data.NetworkMonitor
import com.example.data.NutritionEstimationService
import com.example.data.NutritionFacts
import com.example.data.RecipeBackupSerializer
import com.example.data.RecipeRepository
import com.example.model.Recipe
import com.example.model.RecipeIngredient
import com.example.util.BackupShareHelper
import com.example.util.PhotoStorageHelper
import com.example.util.SavedPhotoResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface RecipesUiState {
    data object Loading : RecipesUiState
    data class Success(val recipes: List<Recipe>) : RecipesUiState
    data class Error(val message: String) : RecipesUiState
}

sealed interface AiPhotoUiState {
    data object Idle : AiPhotoUiState
    data object Loading : AiPhotoUiState
    data class Success(val photo: SavedPhotoResult) : AiPhotoUiState
    data class Error(val message: String) : AiPhotoUiState
}

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data class Loading(val message: String) : BackupUiState
    data class Success(val message: String) : BackupUiState
    data class Error(val message: String) : BackupUiState
}

sealed interface EditorNutritionUiState {
    data object Idle : EditorNutritionUiState
    data object Loading : EditorNutritionUiState
    data class Ready(val facts: NutritionFacts) : EditorNutritionUiState
    data class Error(val message: String) : EditorNutritionUiState
}

class RecipeBoxViewModel(
    private val repository: RecipeRepository,
    private val aiPhotoService: AiPhotoService,
    private val nutritionService: NutritionEstimationService,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _aiPhotoState = MutableStateFlow<AiPhotoUiState>(AiPhotoUiState.Idle)
    val aiPhotoState: StateFlow<AiPhotoUiState> = _aiPhotoState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    private val _calculatingNutritionRecipeIds = MutableStateFlow<Set<String>>(emptySet())
    val calculatingNutritionRecipeIds: StateFlow<Set<String>> = _calculatingNutritionRecipeIds.asStateFlow()

    private val _editorNutritionState = MutableStateFlow<EditorNutritionUiState>(EditorNutritionUiState.Idle)
    val editorNutritionState: StateFlow<EditorNutritionUiState> = _editorNutritionState.asStateFlow()

    private val nutritionJobs = mutableMapOf<String, Job>()

    val isOnline: StateFlow<Boolean> = networkMonitor.observeIsOnline()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = networkMonitor.isCurrentlyOnline()
        )

    val allRecipesState: StateFlow<RecipesUiState> = repository.observeRecipes()
        .map<List<Recipe>, RecipesUiState> { RecipesUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing recipes", error)
            emit(RecipesUiState.Error(error.message ?: "Failed to load recipes."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = RecipesUiState.Loading
        )

    val filteredRecipesState: StateFlow<RecipesUiState> = combine(
        allRecipesState,
        _searchQuery,
        _selectedCategory
    ) { state, query, category ->
        when (state) {
            is RecipesUiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.recipes.filter { recipe ->
                    val categoryMatches = when (category) {
                        "All" -> true
                        "Favorites" -> recipe.favorite
                        else -> recipe.category.equals(category, ignoreCase = true)
                    }
                    val queryMatches = if (q.isBlank()) {
                        true
                    } else {
                        recipe.title.lowercase().contains(q) ||
                            recipe.description.lowercase().contains(q) ||
                            recipe.category.lowercase().contains(q) ||
                            recipe.notes.lowercase().contains(q) ||
                            recipe.ingredients.any {
                                it.name.lowercase().contains(q) || it.note.lowercase().contains(q)
                            }
                    }
                    categoryMatches && queryMatches
                }
                RecipesUiState.Success(filtered)
            }
            else -> state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RecipesUiState.Loading
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun resetAiPhotoState() {
        _aiPhotoState.value = AiPhotoUiState.Idle
    }

    fun saveRecipe(
        recipe: Recipe,
        onSaved: (String) -> Unit = {}
    ) {
        val existing = if (recipe.id.isNotBlank()) {
            (allRecipesState.value as? RecipesUiState.Success)?.recipes?.firstOrNull { it.id == recipe.id }
        } else null

        val shouldAutoNutrition = shouldAutoCalculateNutrition(recipe, existing)

        viewModelScope.launch {
            if (recipe.id.isBlank()) {
                repository.addRecipe(recipe).fold(
                    onSuccess = { newId ->
                        onSaved(newId)
                        if (shouldAutoNutrition) {
                            if (isOnline.value) {
                                _statusBanner.value = "Recipe saved on device. Calculating nutritional facts…"
                                launchNutritionCalculation(recipe.copy(id = newId))
                            } else {
                                _statusBanner.value = "Saved on device. Connect to calculate nutritional facts."
                            }
                        } else {
                            _statusBanner.value = "Recipe card saved on device."
                        }
                    },
                    onFailure = { error ->
                        _statusBanner.value = error.localizedMessage ?: "Could not save recipe."
                    }
                )
            } else {
                repository.updateRecipe(recipe).fold(
                    onSuccess = {
                        onSaved(recipe.id)
                        if (shouldAutoNutrition) {
                            if (isOnline.value) {
                                _statusBanner.value = "Recipe updated. Calculating nutritional facts…"
                                launchNutritionCalculation(recipe)
                            } else {
                                _statusBanner.value = "Updated on device. Connect to calculate nutritional facts."
                            }
                        } else {
                            _statusBanner.value = "Recipe card updated."
                        }
                    },
                    onFailure = { error ->
                        _statusBanner.value = error.localizedMessage ?: "Could not update recipe."
                    }
                )
            }
        }
    }

    fun recalculateNutritionForRecipe(recipe: Recipe) {
        if (recipe.id.isBlank()) return
        if (recipe.ingredients.isEmpty()) {
            _statusBanner.value = "Add ingredients first to calculate nutritional facts."
            return
        }
        if (!isOnline.value) {
            _statusBanner.value = "Connect to the internet to calculate nutritional facts."
            return
        }
        launchNutritionCalculation(recipe, announceSuccess = true)
    }

    fun calculateNutritionForEditor(
        title: String,
        category: String,
        servings: Int,
        ingredients: List<RecipeIngredient>
    ) {
        if (ingredients.none { it.name.trim().isNotEmpty() }) {
            _editorNutritionState.value = EditorNutritionUiState.Error(
                "Add at least one ingredient first."
            )
            return
        }
        if (!isOnline.value) {
            _editorNutritionState.value = EditorNutritionUiState.Error(
                "Connect to the internet to calculate nutritional facts."
            )
            return
        }
        viewModelScope.launch {
            _editorNutritionState.value = EditorNutritionUiState.Loading
            nutritionService.estimateNutrition(
                title = title,
                category = category,
                servings = servings,
                ingredients = ingredients
            ).fold(
                onSuccess = { facts ->
                    _editorNutritionState.value = EditorNutritionUiState.Ready(facts)
                },
                onFailure = { error ->
                    _editorNutritionState.value = EditorNutritionUiState.Error(
                        error.localizedMessage ?: "Failed to estimate nutritional facts."
                    )
                }
            )
        }
    }

    fun resetEditorNutritionState() {
        _editorNutritionState.value = EditorNutritionUiState.Idle
    }

    private fun shouldAutoCalculateNutrition(recipe: Recipe, existing: Recipe?): Boolean {
        if (recipe.ingredients.none { it.name.trim().isNotEmpty() }) return false
        val hasNutrition = recipe.calories > 0 ||
            recipe.proteinGrams > 0.0 ||
            recipe.carbsGrams > 0.0 ||
            recipe.fatGrams > 0.0 ||
            recipe.fiberGrams > 0.0 ||
            recipe.sugarGrams > 0.0 ||
            recipe.sodiumMg > 0
        if (!hasNutrition) return true

        if (existing != null) {
            val ingredientsOrServingsChanged =
                existing.ingredients != recipe.ingredients || existing.servings != recipe.servings
            val nutritionUnchanged =
                recipe.calories == existing.calories &&
                    recipe.proteinGrams == existing.proteinGrams &&
                    recipe.carbsGrams == existing.carbsGrams &&
                    recipe.fatGrams == existing.fatGrams &&
                    recipe.fiberGrams == existing.fiberGrams &&
                    recipe.sugarGrams == existing.sugarGrams &&
                    recipe.sodiumMg == existing.sodiumMg
            return ingredientsOrServingsChanged && nutritionUnchanged
        }
        return false
    }

    private fun launchNutritionCalculation(recipe: Recipe, announceSuccess: Boolean = true) {
        val recipeId = recipe.id
        if (recipeId.isBlank()) return
        nutritionJobs[recipeId]?.cancel()
        nutritionJobs[recipeId] = viewModelScope.launch {
            _calculatingNutritionRecipeIds.value = _calculatingNutritionRecipeIds.value + recipeId
            try {
                val result = nutritionService.estimateNutrition(
                    title = recipe.title,
                    category = recipe.category,
                    servings = recipe.servings,
                    ingredients = recipe.ingredients
                )
                result.fold(
                    onSuccess = { facts ->
                        repository.updateNutrition(recipeId, facts).fold(
                            onSuccess = {
                                if (announceSuccess) {
                                    _statusBanner.value = "Nutritional facts updated (${facts.calories} kcal/serving)."
                                }
                            },
                            onFailure = { error ->
                                _statusBanner.value = error.localizedMessage
                                    ?: "Calculated nutrition, but failed to save."
                            }
                        )
                    },
                    onFailure = { error ->
                        _statusBanner.value = error.localizedMessage
                            ?: "Could not calculate nutritional facts."
                    }
                )
            } finally {
                _calculatingNutritionRecipeIds.value = _calculatingNutritionRecipeIds.value - recipeId
            }
        }
    }

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch {
            repository.toggleFavorite(recipe.id, !recipe.favorite).onFailure { error ->
                _statusBanner.value = error.localizedMessage ?: "Failed to update favorite."
            }
        }
    }

    fun updateNotes(recipeId: String, notes: String) {
        viewModelScope.launch {
            repository.updateNotes(recipeId, notes).fold(
                onSuccess = { _statusBanner.value = "Notes saved." },
                onFailure = { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to save notes."
                }
            )
        }
    }

    fun deleteRecipe(recipeId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId).fold(
                onSuccess = {
                    _statusBanner.value = "Recipe deleted."
                    onDeleted()
                },
                onFailure = { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to delete recipe."
                }
            )
        }
    }

    fun savePhotoFromUri(
        context: Context,
        uri: Uri,
        recipeId: String? = null,
        onPhotoSaved: (SavedPhotoResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = PhotoStorageHelper.saveUri(context, uri)
            if (saved == null) {
                _statusBanner.value = "Could not load the selected image."
                return@launch
            }
            if (!recipeId.isNullOrBlank()) {
                repository.updatePhoto(
                    recipeId = recipeId,
                    photoUrl = "",
                    localPhotoPath = saved.localPath,
                    thumbnailBase64 = saved.thumbnailBase64
                ).onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to update photo."
                }
            }
            onPhotoSaved(saved)
        }
    }

    fun savePhotoFromCameraFile(
        context: Context,
        file: File,
        recipeId: String? = null,
        onPhotoSaved: (SavedPhotoResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = PhotoStorageHelper.saveUri(context, Uri.fromFile(file))
            if (saved == null) {
                _statusBanner.value = "Could not read captured photo."
                return@launch
            }
            if (!recipeId.isNullOrBlank()) {
                repository.updatePhoto(
                    recipeId = recipeId,
                    photoUrl = "",
                    localPhotoPath = saved.localPath,
                    thumbnailBase64 = saved.thumbnailBase64
                ).onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to update photo."
                }
            }
            onPhotoSaved(saved)
        }
    }

    fun generateAiDishPhoto(
        context: Context,
        title: String,
        description: String,
        category: String,
        recipeId: String? = null,
        onPhotoSaved: (SavedPhotoResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            _aiPhotoState.value = AiPhotoUiState.Loading
            val result = aiPhotoService.generateDishPhoto(title, description, category)
            result.fold(
                onSuccess = { bitmap ->
                    val saved = PhotoStorageHelper.saveBitmap(context, bitmap)
                    bitmap.recycle()
                    if (!recipeId.isNullOrBlank()) {
                        repository.updatePhoto(
                            recipeId = recipeId,
                            photoUrl = "",
                            localPhotoPath = saved.localPath,
                            thumbnailBase64 = saved.thumbnailBase64
                        )
                    }
                    _aiPhotoState.value = AiPhotoUiState.Success(saved)
                    onPhotoSaved(saved)
                },
                onFailure = { error ->
                    _aiPhotoState.value = AiPhotoUiState.Error(
                        error.localizedMessage ?: "AI image generation failed."
                    )
                }
            )
        }
    }

    fun resetBackupState() {
        _backupState.value = BackupUiState.Idle
    }

    fun setBackupError(message: String) {
        _backupState.value = BackupUiState.Error(message)
    }

    fun prepareBackupShareFile(
        context: Context,
        onReady: (File) -> Unit
    ) {
        val recipes = (allRecipesState.value as? RecipesUiState.Success)?.recipes.orEmpty()
        if (recipes.isEmpty()) {
            _backupState.value = BackupUiState.Error("There are no recipes to export yet.")
            return
        }
        viewModelScope.launch {
            _backupState.value = BackupUiState.Loading("Preparing backup file...")
            try {
                val json = RecipeBackupSerializer.toJson(recipes)
                val file = withContext(Dispatchers.IO) {
                    BackupShareHelper.writeTempBackupFile(context, json)
                }
                _backupState.value = BackupUiState.Idle
                onReady(file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backupState.value = BackupUiState.Error(
                    e.localizedMessage ?: "Failed to prepare backup file."
                )
            }
        }
    }

    fun exportDatabaseToUri(context: Context, uri: Uri) {
        val recipes = (allRecipesState.value as? RecipesUiState.Success)?.recipes.orEmpty()
        viewModelScope.launch {
            _backupState.value = BackupUiState.Loading("Writing backup file...")
            try {
                val json = RecipeBackupSerializer.toJson(recipes)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Unable to open destination file.")
                }
                val msg = "Saved ${recipes.size} recipe card(s) to backup file."
                _backupState.value = BackupUiState.Success(msg)
                _statusBanner.value = msg
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backupState.value = BackupUiState.Error(
                    e.localizedMessage ?: "Failed to save backup file."
                )
            }
        }
    }

    fun importDatabaseFromUri(context: Context, uri: Uri, skipDuplicates: Boolean) {
        val existingRecipes = (allRecipesState.value as? RecipesUiState.Success)?.recipes.orEmpty()
        viewModelScope.launch {
            _backupState.value = BackupUiState.Loading("Reading backup file...")
            try {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: throw IllegalStateException("Unable to read selected backup file.")
                }
                val payload = RecipeBackupSerializer.fromJson(raw)
                restoreRecipesPayload(
                    context = context,
                    recipes = payload.recipes,
                    skipDuplicates = skipDuplicates,
                    existingRecipes = existingRecipes,
                    sourceLabel = "backup file"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backupState.value = BackupUiState.Error(
                    e.localizedMessage ?: "Failed to import backup file."
                )
            }
        }
    }

    private suspend fun restoreRecipesPayload(
        context: Context,
        recipes: List<Recipe>,
        skipDuplicates: Boolean,
        existingRecipes: List<Recipe>,
        sourceLabel: String
    ) {
        if (recipes.isEmpty()) {
            _backupState.value = BackupUiState.Error("The $sourceLabel contains no recipes.")
            return
        }
        _backupState.value = BackupUiState.Loading("Restoring ${recipes.size} recipe(s)...")
        repository.importRecipesBatch(
            recipesToImport = recipes,
            skipDuplicates = skipDuplicates,
            existingRecipes = existingRecipes,
            saveThumbnailLocally = { base64 ->
                val bmp = PhotoStorageHelper.decodeBase64Bitmap(base64)
                if (bmp != null) {
                    try {
                        PhotoStorageHelper.saveBitmap(context, bmp).localPath
                    } finally {
                        bmp.recycle()
                    }
                } else ""
            }
        ).fold(
            onSuccess = { summary ->
                val msg = buildString {
                    append("Restored ${summary.importedCount} recipe(s) from $sourceLabel")
                    if (summary.skippedCount > 0) {
                        append(" (${summary.skippedCount} duplicate(s) skipped)")
                    }
                    append(".")
                }
                _backupState.value = BackupUiState.Success(msg)
                _statusBanner.value = msg
            },
            onFailure = { error ->
                _backupState.value = BackupUiState.Error(
                    error.localizedMessage ?: "Failed to restore recipes."
                )
            }
        )
    }

    private companion object {
        const val TAG = "RecipeBoxVM"
    }
}
