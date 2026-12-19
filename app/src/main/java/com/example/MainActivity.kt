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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.AiPhotoService
import com.example.data.AppSettings
import com.example.data.AppSettingsRepository
import com.example.data.GoogleDriveBackupService
import com.example.data.NetworkMonitor
import com.example.data.NutritionEstimationService
import com.example.data.RecipeRepository
import com.example.data.RecipeUnitPreference
import com.example.data.local.RecipeDatabase
import com.example.firebase.configureAppCheck
import com.example.model.Recipe
import com.example.ui.components.BakingTimerOverlay
import com.example.ui.components.DriveBackupSheet
import com.example.ui.components.PhotoSourceSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.rememberBakingTimerState
import com.example.ui.screens.RecipeCardDetailScreen
import com.example.ui.screens.RecipeEditorScreen
import com.example.ui.screens.RecipeLibraryScreen
import com.example.ui.theme.RecipeCardTheme
import com.example.util.SavedPhotoResult
import com.example.viewmodel.AiPhotoUiState
import com.example.viewmodel.RecipeBoxViewModel
import com.example.viewmodel.RecipesUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
                requestedOrientation = if (appSettings.autoRotateEnabled) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_LOCKED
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
                    onSelectUnitPreference = { pref ->
                        appScope.launch { settingsRepository.setUnitPreference(pref) }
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
    val recipeId: String?,
    val title: String,
    val description: String,
    val category: String
)

@Composable
fun AppNavigation(
    appSettings: AppSettings,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleBakingTimer: (Boolean) -> Unit,
    onSelectUnitPreference: (RecipeUnitPreference) -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    RecipeBoxApp(
        userEmail = currentUser?.email,
        appSettings = appSettings,
        onToggleAutoRotate = onToggleAutoRotate,
        onToggleBakingTimer = onToggleBakingTimer,
        onSelectUnitPreference = onSelectUnitPreference,
        onRefreshAuthUser = { currentUser = auth.currentUser }
    )
}

@Composable
private fun RecipeBoxApp(
    userEmail: String?,
    appSettings: AppSettings,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleBakingTimer: (Boolean) -> Unit,
    onSelectUnitPreference: (RecipeUnitPreference) -> Unit,
    onRefreshAuthUser: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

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
                    aiPhotoService = AiPhotoService(),
                    nutritionService = NutritionEstimationService(),
                    driveBackupService = GoogleDriveBackupService(),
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
    val aiPhotoState by viewModel.aiPhotoState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val driveBackupState by viewModel.driveBackupState.collectAsStateWithLifecycle()
    val driveBackupInfo by viewModel.driveBackupInfo.collectAsStateWithLifecycle()
    val calculatingNutritionRecipeIds by viewModel.calculatingNutritionRecipeIds.collectAsStateWithLifecycle()
    val editorNutritionState by viewModel.editorNutritionState.collectAsStateWithLifecycle()

    var activePane by remember { mutableStateOf<ActivePane>(ActivePane.Library) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var photoTarget by remember { mutableStateOf<PhotoTarget?>(null) }
    var editorPhotoOverride by remember { mutableStateOf<SavedPhotoResult?>(null) }
    val defaultUnitPreference = appSettings.unitPreference
    val bakingTimerState = rememberBakingTimerState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(appSettings.bakingTimerEnabled) {
        if (appSettings.bakingTimerEnabled) {
            bakingTimerState.isExpanded = true
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(aiPhotoState) {
        if (aiPhotoState is AiPhotoUiState.Success) {
            val saved = (aiPhotoState as AiPhotoUiState.Success).photo
            if (activePane is ActivePane.Edit) {
                editorPhotoOverride = saved
            }
            photoTarget = null
            viewModel.resetAiPhotoState()
        }
    }

    // System back button handling for secondary panes
    BackHandler(enabled = activePane !is ActivePane.Library) {
        viewModel.resetEditorNutritionState()
        activePane = ActivePane.Library
        editorPhotoOverride = null
    }

    val allRecipes = (allRecipesState as? RecipesUiState.Success)?.recipes.orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { outerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding())
        ) {
            val isExpandedLayout = maxWidth >= 840.dp

            if (isExpandedLayout) {
                Row(modifier = Modifier.fillMaxSize()) {
                    val selectedId = (activePane as? ActivePane.Detail)?.recipeId
                    RecipeLibraryScreen(
                        recipesState = filteredRecipesState,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        selectedRecipeId = selectedId,
                        isOnline = isOnline,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onCategorySelected = viewModel::setSelectedCategory,
                        onRecipeClick = { recipe -> activePane = ActivePane.Detail(recipe.id) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onCreateRecipe = {
                            viewModel.resetEditorNutritionState()
                            editorPhotoOverride = null
                            activePane = ActivePane.Edit(Recipe())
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
                                    onOpenPhotoSource = { title, desc, cat ->
                                        viewModel.resetAiPhotoState()
                                        photoTarget = PhotoTarget(
                                            recipeId = pane.draft.id.takeIf { it.isNotBlank() },
                                            title = title,
                                            description = desc,
                                            category = cat
                                        )
                                    },
                                    onSave = { updated ->
                                        viewModel.resetEditorNutritionState()
                                        viewModel.saveRecipe(updated) { savedId ->
                                            editorPhotoOverride = null
                                            activePane = ActivePane.Detail(savedId)
                                        }
                                    },
                                    onCancel = {
                                        viewModel.resetEditorNutritionState()
                                        editorPhotoOverride = null
                                        activePane = if (pane.draft.id.isNotBlank()) {
                                            ActivePane.Detail(pane.draft.id)
                                        } else {
                                            ActivePane.Library
                                        }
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
                                        defaultUnitPreference = defaultUnitPreference,
                                        onBack = { activePane = ActivePane.Library },
                                        onEdit = {
                                            viewModel.resetEditorNutritionState()
                                            editorPhotoOverride = null
                                            activePane = ActivePane.Edit(recipe)
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                                        onSaveNotes = { notes -> viewModel.updateNotes(recipe.id, notes) },
                                        onChangePhoto = {
                                            viewModel.resetAiPhotoState()
                                            photoTarget = PhotoTarget(
                                                recipeId = recipe.id,
                                                title = recipe.title,
                                                description = recipe.description,
                                                category = recipe.category
                                            )
                                        },
                                        onCalculateNutrition = { viewModel.recalculateNutritionForRecipe(recipe) },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onDelete = {
                                            viewModel.deleteRecipe(recipe.id) {
                                                activePane = ActivePane.Library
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
                                        defaultUnitPreference = defaultUnitPreference,
                                        onBack = {},
                                        onEdit = {
                                            viewModel.resetEditorNutritionState()
                                            editorPhotoOverride = null
                                            activePane = ActivePane.Edit(firstRecipe)
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(firstRecipe) },
                                        onSaveNotes = { notes -> viewModel.updateNotes(firstRecipe.id, notes) },
                                        onChangePhoto = {
                                            viewModel.resetAiPhotoState()
                                            photoTarget = PhotoTarget(
                                                recipeId = firstRecipe.id,
                                                title = firstRecipe.title,
                                                description = firstRecipe.description,
                                                category = firstRecipe.category
                                            )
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
                            isOnline = isOnline,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onCategorySelected = viewModel::setSelectedCategory,
                            onRecipeClick = { recipe -> activePane = ActivePane.Detail(recipe.id) },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCreateRecipe = {
                                viewModel.resetEditorNutritionState()
                                editorPhotoOverride = null
                                activePane = ActivePane.Edit(Recipe())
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
                                defaultUnitPreference = defaultUnitPreference,
                                onBack = { activePane = ActivePane.Library },
                                onEdit = {
                                    viewModel.resetEditorNutritionState()
                                    editorPhotoOverride = null
                                    activePane = ActivePane.Edit(recipe)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                                onSaveNotes = { notes -> viewModel.updateNotes(recipe.id, notes) },
                                onChangePhoto = {
                                    viewModel.resetAiPhotoState()
                                    photoTarget = PhotoTarget(
                                        recipeId = recipe.id,
                                        title = recipe.title,
                                        description = recipe.description,
                                        category = recipe.category
                                    )
                                },
                                onCalculateNutrition = { viewModel.recalculateNutritionForRecipe(recipe) },
                                onOpenSettings = { showSettingsSheet = true },
                                onDelete = {
                                    viewModel.deleteRecipe(recipe.id) {
                                        activePane = ActivePane.Library
                                    }
                                }
                            )
                        } else {
                            activePane = ActivePane.Library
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
                            onOpenPhotoSource = { title, desc, cat ->
                                viewModel.resetAiPhotoState()
                                photoTarget = PhotoTarget(
                                    recipeId = pane.draft.id.takeIf { it.isNotBlank() },
                                    title = title,
                                    description = desc,
                                    category = cat
                                )
                            },
                            onSave = { updated ->
                                viewModel.resetEditorNutritionState()
                                viewModel.saveRecipe(updated) { savedId ->
                                    editorPhotoOverride = null
                                    activePane = ActivePane.Detail(savedId)
                                }
                            },
                            onCancel = {
                                viewModel.resetEditorNutritionState()
                                editorPhotoOverride = null
                                activePane = if (pane.draft.id.isNotBlank()) {
                                    ActivePane.Detail(pane.draft.id)
                                } else {
                                    ActivePane.Library
                                }
                            }
                        )
                    }
                }
            }
        }
    }

        if (appSettings.bakingTimerEnabled) {
            BakingTimerOverlay(
                timerState = bakingTimerState,
                onClose = { onToggleBakingTimer(false) }
            )
        }
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = appSettings,
            userEmail = userEmail,
            recipeCount = allRecipes.size,
            onToggleAutoRotate = onToggleAutoRotate,
            onToggleBakingTimer = onToggleBakingTimer,
            onSelectUnitPreference = onSelectUnitPreference,
            onSignInSuccess = onRefreshAuthUser,
            onSignOut = { signOutUser(credentialManager, scope) },
            onOpenDriveBackup = {
                viewModel.resetDriveBackupState()
                showBackupSheet = true
            },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showBackupSheet) {
        DriveBackupSheet(
            userEmail = userEmail,
            recipeCount = allRecipes.size,
            isOnline = isOnline,
            backupState = driveBackupState,
            backupInfo = driveBackupInfo,
            onDismiss = {
                showBackupSheet = false
                viewModel.resetDriveBackupState()
            },
            onRefreshDriveInfo = viewModel::refreshDriveBackupInfo,
            onExportToDrive = viewModel::exportDatabaseToDrive,
            onImportFromDrive = { token, skipDuplicates ->
                viewModel.importDatabaseFromDrive(
                    context = context,
                    accessToken = token,
                    skipDuplicates = skipDuplicates
                )
            },
            onDriveAuthError = viewModel::setDriveBackupError,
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
            title = target.title,
            description = target.description,
            category = target.category,
            aiPhotoState = aiPhotoState,
            onDismiss = {
                photoTarget = null
                viewModel.resetAiPhotoState()
            },
            onPickFromDevice = { uri ->
                viewModel.savePhotoFromUri(
                    context = context,
                    uri = uri,
                    recipeId = if (activePane is ActivePane.Edit) null else target.recipeId
                ) { saved ->
                    if (activePane is ActivePane.Edit) {
                        editorPhotoOverride = saved
                    }
                }
            },
            onCaptureCamera = { file ->
                viewModel.savePhotoFromCameraFile(
                    context = context,
                    file = file,
                    recipeId = if (activePane is ActivePane.Edit) null else target.recipeId
                ) { saved ->
                    if (activePane is ActivePane.Edit) {
                        editorPhotoOverride = saved
                    }
                }
            },
            onGenerateAiPhoto = { ctx, title, desc, cat ->
                viewModel.generateAiDishPhoto(
                    context = ctx,
                    title = title,
                    description = desc,
                    category = cat,
                    recipeId = if (activePane is ActivePane.Edit) null else target.recipeId
                ) { saved ->
                    if (activePane is ActivePane.Edit) {
                        editorPhotoOverride = saved
                    }
                }
            }
        )
    }
}
