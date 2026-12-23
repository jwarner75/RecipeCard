package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppSettings
import com.example.data.AppSettingsRepository
import com.example.data.NetworkMonitor
import com.example.data.NutritionEstimationService
import com.example.data.RecipeRepository
import com.example.data.RecipeViewMode
import com.example.data.local.RecipeDatabase
import com.example.firebase.configureAppCheck
import com.example.model.Recipe
import com.example.ui.components.BakingTimerOverlay
import com.example.ui.components.DriveBackupSheet
import com.example.ui.components.PhotoSourceSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.UnitConverterOverlay
import com.example.ui.components.rememberBakingTimerState
import com.example.ui.components.rememberUnitConverterOverlayState
import com.example.ui.screens.RecipeCardDetailScreen
import com.example.ui.screens.RecipeEditorScreen
import com.example.ui.screens.RecipeLibraryScreen
import com.example.ui.theme.RecipeCardTheme
import com.example.util.SavedPhotoResult
import com.example.viewmodel.RecipeBoxViewModel
import com.example.viewmodel.RecipesUiState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val settingsRepository = remember { AppSettingsRepository(applicationContext) }
            val appSettings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val appScope = rememberCoroutineScope()

            LaunchedEffect(appSettings.autoRotateEnabled) {
                runCatching {
                    requestedOrientation = if (appSettings.autoRotateEnabled) {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_LOCKED
                    }
                }
            }

            RecipeCardTheme {
                AppNavigation(
                    appSettings = appSettings,
                    onToggleAutoRotate = { enabled ->
                        appScope.launch { settingsRepository.setAutoRotateEnabled(enabled) }
                    },
                    onToggleBakingTimer = { enabled ->
                        appScope.launch { settingsRepository.setBakingTimerEnabled(enabled) }
                    },
                    onToggleUnitConverter = { enabled ->
                        appScope.launch { settingsRepository.setUnitConverterEnabled(enabled) }
                    },
                    onToggleSortOrder = {
                        appScope.launch { settingsRepository.setSortOrder(appSettings.sortOrder.toggled()) }
                    },
                    onSelectViewMode = { mode ->
                        appScope.launch { settingsRepository.setViewMode(mode) }
                    },
                    onSaveTimer = { timer ->
                        appScope.launch { settingsRepository.addSavedTimer(timer) }
                    },
                    onDeleteSavedTimer = { id ->
                        appScope.launch { settingsRepository.deleteSavedTimer(id) }
                    }
                )
            }
        }
    }
}

private sealed interface ActivePane {
    data object Library : ActivePane
    data class Detail(val recipeId: String) : ActivePane
    data class Edit(val draft: Recipe) : ActivePane
}

private data class PhotoTarget(
    val recipeId: String?
)

@Composable
fun AppNavigation(
    appSettings: AppSettings,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleBakingTimer: (Boolean) -> Unit,
    onToggleUnitConverter: (Boolean) -> Unit,
    onToggleSortOrder: () -> Unit,
    onSelectViewMode: (RecipeViewMode) -> Unit,
    onSaveTimer: (com.example.data.SavedBakingTimer) -> Unit,
    onDeleteSavedTimer: (String) -> Unit
) {
    RecipeBoxApp(
        appSettings = appSettings,
        onToggleAutoRotate = onToggleAutoRotate,
        onToggleBakingTimer = onToggleBakingTimer,
        onToggleUnitConverter = onToggleUnitConverter,
        onToggleSortOrder = onToggleSortOrder,
        onSelectViewMode = onSelectViewMode,
        onSaveTimer = onSaveTimer,
        onDeleteSavedTimer = onDeleteSavedTimer
    )
}

@Composable
private fun RecipeBoxApp(
    appSettings: AppSettings,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleBakingTimer: (Boolean) -> Unit,
    onToggleUnitConverter: (Boolean) -> Unit,
    onToggleSortOrder: () -> Unit,
    onSelectViewMode: (RecipeViewMode) -> Unit,
    onSaveTimer: (com.example.data.SavedBakingTimer) -> Unit,
    onDeleteSavedTimer: (String) -> Unit
) {
    val context = LocalContext.current

    val viewModel: RecipeBoxViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val recipeDao = RecipeDatabase.getInstance(app).recipeDao()
                val networkMonitor = NetworkMonitor(app)
                RecipeBoxViewModel(
                    repository = RecipeRepository(recipeDao),
                    nutritionService = NutritionEstimationService(),
                    networkMonitor = networkMonitor
                )
            }
        }
    )

    val allRecipesState by viewModel.allRecipesState.collectAsStateWithLifecycle()
    val filteredRecipesState by viewModel.filteredRecipesState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val calculatingNutritionRecipeIds by viewModel.calculatingNutritionRecipeIds.collectAsStateWithLifecycle()
    val editorNutritionState by viewModel.editorNutritionState.collectAsStateWithLifecycle()

    var savedPaneType by rememberSaveable { mutableStateOf("library") }
    var savedPaneRecipeId by rememberSaveable { mutableStateOf("") }
    var activePane by remember { mutableStateOf<ActivePane>(ActivePane.Library) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showBackupSheet by rememberSaveable { mutableStateOf(false) }
    var backupSheetModeName by rememberSaveable { mutableStateOf(com.example.ui.components.BackupSheetMode.BACKUP.name) }
    val backupSheetMode = remember(backupSheetModeName) {
        com.example.ui.components.BackupSheetMode.entries.firstOrNull { it.name == backupSheetModeName }
            ?: com.example.ui.components.BackupSheetMode.BACKUP
    }
    var photoTargetActive by rememberSaveable { mutableStateOf(false) }
    var photoTargetRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    val photoTarget = if (photoTargetActive) PhotoTarget(recipeId = photoTargetRecipeId) else null
    var editorPhotoLocalPath by rememberSaveable { mutableStateOf<String?>(null) }
    var editorPhotoBase64 by rememberSaveable { mutableStateOf<String?>(null) }
    val editorPhotoOverride = remember(editorPhotoLocalPath, editorPhotoBase64) {
        val path = editorPhotoLocalPath
        if (!path.isNullOrBlank()) SavedPhotoResult(path, editorPhotoBase64.orEmpty()) else null
    }

    fun setActivePaneSynced(pane: ActivePane) {
        activePane = pane
        when (pane) {
            ActivePane.Library -> {
                savedPaneType = "library"
                savedPaneRecipeId = ""
            }
            is ActivePane.Detail -> {
                savedPaneType = "detail"
                savedPaneRecipeId = pane.recipeId
            }
            is ActivePane.Edit -> {
                savedPaneType = if (pane.draft.id.isNotBlank()) "edit_existing" else "edit_new"
                savedPaneRecipeId = pane.draft.id
            }
        }
    }

    fun openPhotoPicker(recipeId: String?) {
        photoTargetRecipeId = recipeId
        photoTargetActive = true
    }

    fun closePhotoPicker() {
        photoTargetActive = false
        photoTargetRecipeId = null
    }

    fun setEditorPhotoOverride(result: SavedPhotoResult?) {
        editorPhotoLocalPath = result?.localPath
        editorPhotoBase64 = result?.thumbnailBase64
    }

    val bakingTimerState = rememberBakingTimerState()
    val unitConverterState = rememberUnitConverterOverlayState()

    val snackbarHostState = remember { SnackbarHostState() }

    val allRecipes = (allRecipesState as? RecipesUiState.Success)?.recipes.orEmpty()

    // Rehydrate active pane after Android process death (e.g., returning from Camera on low-RAM phones)
    LaunchedEffect(allRecipesState, savedPaneType, savedPaneRecipeId) {
        if (activePane is ActivePane.Library && savedPaneType != "library") {
            when (savedPaneType) {
                "edit_new" -> activePane = ActivePane.Edit(Recipe())
                "detail" -> {
                    if (allRecipesState is RecipesUiState.Success && savedPaneRecipeId.isNotBlank()) {
                        activePane = if (allRecipes.any { it.id == savedPaneRecipeId }) {
                            ActivePane.Detail(savedPaneRecipeId)
                        } else {
                            savedPaneType = "library"
                            savedPaneRecipeId = ""
                            ActivePane.Library
                        }
                    }
                }
                "edit_existing" -> {
                    if (allRecipesState is RecipesUiState.Success && savedPaneRecipeId.isNotBlank()) {
                        val match = allRecipes.firstOrNull { it.id == savedPaneRecipeId }
                        activePane = if (match != null) {
                            ActivePane.Edit(match)
                        } else {
                            savedPaneType = "library"
                            savedPaneRecipeId = ""
                            ActivePane.Library
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(appSettings.bakingTimerEnabled) {
        if (appSettings.bakingTimerEnabled) {
            bakingTimerState.isExpanded = true
        }
    }

    LaunchedEffect(appSettings.unitConverterEnabled) {
        if (appSettings.unitConverterEnabled) {
            unitConverterState.isExpanded = true
        }
    }

    LaunchedEffect(activePane) {
        if (appSettings.unitConverterEnabled && activePane is ActivePane.Edit) {
            unitConverterState.isExpanded = true
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // System back button handling for detail pane (editor handles its own BackHandler for unsaved warning)
    BackHandler(enabled = activePane is ActivePane.Detail) {
        viewModel.resetEditorNutritionState()
        setActivePaneSynced(ActivePane.Library)
        setEditorPhotoOverride(null)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { outerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding())
                .consumeWindowInsets(outerPadding)
        ) {
            val isExpandedLayout = maxWidth >= 840.dp

            if (isExpandedLayout) {
                Row(modifier = Modifier.fillMaxSize()) {
                    val selectedId = (activePane as? ActivePane.Detail)?.recipeId
                    RecipeLibraryScreen(
                        recipesState = filteredRecipesState,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        sortOrder = appSettings.sortOrder,
                        viewMode = appSettings.viewMode,
                        selectedRecipeId = selectedId,
                        isOnline = isOnline,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onCategorySelected = viewModel::setSelectedCategory,
                        onToggleSortOrder = onToggleSortOrder,
                        onSelectViewMode = onSelectViewMode,
                        onRecipeClick = { recipe -> setActivePaneSynced(ActivePane.Detail(recipe.id)) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onCreateRecipe = {
                            viewModel.resetEditorNutritionState()
                            setEditorPhotoOverride(null)
                            setActivePaneSynced(ActivePane.Edit(Recipe()))
                        },
                        onOpenSettings = { showSettingsSheet = true },
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                    )

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        when (val pane = activePane) {
                            is ActivePane.Edit -> {
                                RecipeEditorScreen(
                                    initialRecipe = pane.draft,
                                    overridePhotoLocalPath = editorPhotoOverride?.localPath,
                                    overridePhotoBase64 = editorPhotoOverride?.thumbnailBase64,
                                    editorNutritionState = editorNutritionState,
                                    onAutoCalculateNutrition = viewModel::calculateNutritionForEditor,
                                    onConsumeEditorNutrition = viewModel::resetEditorNutritionState,
                                    onOpenPhotoSource = { _, _, _ ->
                                        openPhotoPicker(pane.draft.id.takeIf { it.isNotBlank() })
                                    },
                                    onSave = { updated ->
                                        viewModel.resetEditorNutritionState()
                                        viewModel.saveRecipe(updated) { savedId ->
                                            setEditorPhotoOverride(null)
                                            setActivePaneSynced(ActivePane.Detail(savedId))
                                        }
                                    },
                                    onCancel = {
                                        viewModel.resetEditorNutritionState()
                                        setEditorPhotoOverride(null)
                                        setActivePaneSynced(
                                            if (pane.draft.id.isNotBlank()) {
                                                ActivePane.Detail(pane.draft.id)
                                            } else {
                                                ActivePane.Library
                                            }
                                        )
                                    }
                                )
                            }
                            is ActivePane.Detail -> {
                                val recipe = allRecipes.firstOrNull { it.id == pane.recipeId }
                                if (recipe != null) {
                                    RecipeCardDetailScreen(
                                        recipe = recipe,
                                        showBackButton = false,
                                        isCalculatingNutrition = recipe.id in calculatingNutritionRecipeIds,
                                        onBack = { setActivePaneSynced(ActivePane.Library) },
                                        onEdit = {
                                            viewModel.resetEditorNutritionState()
                                            setEditorPhotoOverride(null)
                                            setActivePaneSynced(ActivePane.Edit(recipe))
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                                        onSaveNotes = { notes -> viewModel.updateNotes(recipe.id, notes) },
                                        onChangePhoto = {
                                            openPhotoPicker(recipe.id)
                                        },
                                        onCalculateNutrition = { viewModel.recalculateNutritionForRecipe(recipe) },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onDelete = {
                                            viewModel.deleteRecipe(recipe.id) {
                                                setActivePaneSynced(ActivePane.Library)
                                            }
                                        }
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Select a recipe card to view.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            ActivePane.Library -> {
                                val firstRecipe = allRecipes.firstOrNull()
                                if (firstRecipe != null) {
                                    RecipeCardDetailScreen(
                                        recipe = firstRecipe,
                                        showBackButton = false,
                                        isCalculatingNutrition = firstRecipe.id in calculatingNutritionRecipeIds,
                                        onBack = {},
                                        onEdit = {
                                            viewModel.resetEditorNutritionState()
                                            setEditorPhotoOverride(null)
                                            setActivePaneSynced(ActivePane.Edit(firstRecipe))
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(firstRecipe) },
                                        onSaveNotes = { notes -> viewModel.updateNotes(firstRecipe.id, notes) },
                                        onChangePhoto = {
                                            openPhotoPicker(firstRecipe.id)
                                        },
                                        onCalculateNutrition = { viewModel.recalculateNutritionForRecipe(firstRecipe) },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onDelete = { viewModel.deleteRecipe(firstRecipe.id) }
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Your selected recipe card will appear here.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (val pane = activePane) {
                    ActivePane.Library -> {
                        RecipeLibraryScreen(
                            recipesState = filteredRecipesState,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            sortOrder = appSettings.sortOrder,
                            viewMode = appSettings.viewMode,
                            isOnline = isOnline,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onCategorySelected = viewModel::setSelectedCategory,
                            onToggleSortOrder = onToggleSortOrder,
                            onSelectViewMode = onSelectViewMode,
                            onRecipeClick = { recipe -> setActivePaneSynced(ActivePane.Detail(recipe.id)) },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCreateRecipe = {
                                viewModel.resetEditorNutritionState()
                                setEditorPhotoOverride(null)
                                setActivePaneSynced(ActivePane.Edit(Recipe()))
                            },
                            onOpenSettings = { showSettingsSheet = true }
                        )
                    }
                    is ActivePane.Detail -> {
                        val recipe = allRecipes.firstOrNull { it.id == pane.recipeId }
                        if (recipe != null) {
                            RecipeCardDetailScreen(
                                recipe = recipe,
                                showBackButton = true,
                                isCalculatingNutrition = recipe.id in calculatingNutritionRecipeIds,
                                onBack = { setActivePaneSynced(ActivePane.Library) },
                                onEdit = {
                                    viewModel.resetEditorNutritionState()
                                    setEditorPhotoOverride(null)
                                    setActivePaneSynced(ActivePane.Edit(recipe))
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                                onSaveNotes = { notes -> viewModel.updateNotes(recipe.id, notes) },
                                onChangePhoto = {
                                    openPhotoPicker(recipe.id)
                                },
                                onCalculateNutrition = { viewModel.recalculateNutritionForRecipe(recipe) },
                                onOpenSettings = { showSettingsSheet = true },
                                onDelete = {
                                    viewModel.deleteRecipe(recipe.id) {
                                        setActivePaneSynced(ActivePane.Library)
                                    }
                                }
                            )
                        } else if (allRecipesState is RecipesUiState.Success) {
                            setActivePaneSynced(ActivePane.Library)
                        }
                    }
                    is ActivePane.Edit -> {
                        RecipeEditorScreen(
                            initialRecipe = pane.draft,
                            overridePhotoLocalPath = editorPhotoOverride?.localPath,
                            overridePhotoBase64 = editorPhotoOverride?.thumbnailBase64,
                            editorNutritionState = editorNutritionState,
                            onAutoCalculateNutrition = viewModel::calculateNutritionForEditor,
                            onConsumeEditorNutrition = viewModel::resetEditorNutritionState,
                            onOpenPhotoSource = { _, _, _ ->
                                openPhotoPicker(pane.draft.id.takeIf { it.isNotBlank() })
                            },
                            onSave = { updated ->
                                viewModel.resetEditorNutritionState()
                                viewModel.saveRecipe(updated) { savedId ->
                                    setEditorPhotoOverride(null)
                                    setActivePaneSynced(ActivePane.Detail(savedId))
                                }
                            },
                            onCancel = {
                                viewModel.resetEditorNutritionState()
                                setEditorPhotoOverride(null)
                                setActivePaneSynced(
                                    if (pane.draft.id.isNotBlank()) {
                                        ActivePane.Detail(pane.draft.id)
                                    } else {
                                        ActivePane.Library
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

        if (appSettings.unitConverterEnabled) {
            UnitConverterOverlay(
                converterState = unitConverterState,
                onClose = { onToggleUnitConverter(false) }
            )
        }

        if (appSettings.bakingTimerEnabled) {
            BakingTimerOverlay(
                timerState = bakingTimerState,
                savedTimers = appSettings.savedTimers,
                onSaveTimer = onSaveTimer,
                onDeleteSavedTimer = onDeleteSavedTimer,
                onClose = { onToggleBakingTimer(false) }
            )
        }
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = appSettings,
            recipeCount = allRecipes.size,
            onToggleAutoRotate = onToggleAutoRotate,
            onToggleBakingTimer = onToggleBakingTimer,
            onToggleUnitConverter = onToggleUnitConverter,
            onOpenBackup = { mode ->
                viewModel.resetBackupState()
                backupSheetModeName = mode.name
                showBackupSheet = true
            },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showBackupSheet) {
        DriveBackupSheet(
            recipeCount = allRecipes.size,
            backupState = backupState,
            initialMode = backupSheetMode,
            onDismiss = {
                showBackupSheet = false
                viewModel.resetBackupState()
            },
            onPrepareShareFile = { onReady ->
                viewModel.prepareBackupShareFile(context, onReady)
            },
            onBackupError = viewModel::setBackupError,
            onExportToUri = { uri ->
                viewModel.exportDatabaseToUri(context, uri)
            },
            onImportFromUri = { uri, skipDuplicates ->
                viewModel.importDatabaseFromUri(context, uri, skipDuplicates)
            }
        )
    }

    photoTarget?.let { target ->
        PhotoSourceSheet(
            onDismiss = {
                closePhotoPicker()
            },
            onPickFromDevice = { uri ->
                val isEditing = activePane is ActivePane.Edit || savedPaneType.startsWith("edit_")
                viewModel.savePhotoFromUri(
                    context = context,
                    uri = uri,
                    recipeId = if (isEditing) null else target.recipeId
                ) { saved ->
                    if (isEditing) {
                        setEditorPhotoOverride(saved)
                    }
                }
            },
            onCaptureCamera = { file ->
                val isEditing = activePane is ActivePane.Edit || savedPaneType.startsWith("edit_")
                viewModel.savePhotoFromCameraFile(
                    context = context,
                    file = file,
                    recipeId = if (isEditing) null else target.recipeId
                ) { saved ->
                    if (isEditing) {
                        setEditorPhotoOverride(saved)
                    }
                }
            }
        )
    }
}
