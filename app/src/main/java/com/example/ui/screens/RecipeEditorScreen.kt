package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Recipe
import com.example.model.RecipeCategories
import com.example.model.RecipeIngredient
import com.example.ui.components.RecipePhotoView
import com.example.util.RecipeTextParser
import com.example.viewmodel.EditorNutritionUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorScreen(
    initialRecipe: Recipe,
    overridePhotoLocalPath: String? = null,
    overridePhotoBase64: String? = null,
    editorNutritionState: EditorNutritionUiState = EditorNutritionUiState.Idle,
    onAutoCalculateNutrition: (title: String, category: String, servings: Int, ingredients: List<RecipeIngredient>) -> Unit = { _, _, _, _ -> },
    onConsumeEditorNutrition: () -> Unit = {},
    onOpenPhotoSource: (title: String, description: String, category: String) -> Unit,
    onSave: (Recipe) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember(initialRecipe) { mutableStateOf(initialRecipe.title) }
    var description by remember(initialRecipe) { mutableStateOf(initialRecipe.description) }
    var selectedCategories by remember(initialRecipe) {
        mutableStateOf(
            RecipeCategories.parseList(initialRecipe.category).toSet()
        )
    }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    val categorySummary = remember(selectedCategories) {
        if (selectedCategories.isEmpty()) "" else RecipeCategories.formatList(selectedCategories)
    }
    var servingsText by remember(initialRecipe) {
        mutableStateOf(initialRecipe.servings.coerceAtLeast(1).toString())
    }
    var prepMinutesText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.prepTimeMinutes > 0) initialRecipe.prepTimeMinutes.toString() else "")
    }
    var cookMinutesText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.cookTimeMinutes > 0) initialRecipe.cookTimeMinutes.toString() else "")
    }
    var notes by remember(initialRecipe) { mutableStateOf(initialRecipe.notes) }

    var caloriesText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.calories > 0) initialRecipe.calories.toString() else "")
    }
    var proteinText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.proteinGrams > 0) initialRecipe.proteinGrams.toString() else "")
    }
    var carbsText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.carbsGrams > 0) initialRecipe.carbsGrams.toString() else "")
    }
    var fatText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.fatGrams > 0) initialRecipe.fatGrams.toString() else "")
    }
    var fiberText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.fiberGrams > 0) initialRecipe.fiberGrams.toString() else "")
    }
    var sugarText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.sugarGrams > 0) initialRecipe.sugarGrams.toString() else "")
    }
    var sodiumText by remember(initialRecipe) {
        mutableStateOf(if (initialRecipe.sodiumMg > 0) initialRecipe.sodiumMg.toString() else "")
    }

    var ingredientsText by remember(initialRecipe) {
        mutableStateOf(RecipeTextParser.formatIngredients(initialRecipe.ingredients))
    }
    var directionsText by remember(initialRecipe) {
        mutableStateOf(RecipeTextParser.formatDirections(initialRecipe.directions))
    }

    val parsedIngredients = remember(ingredientsText) {
        RecipeTextParser.parseIngredients(ingredientsText)
    }
    val parsedDirections = remember(directionsText) {
        RecipeTextParser.parseDirections(directionsText)
    }

    val effectiveLocalPath = overridePhotoLocalPath ?: initialRecipe.localPhotoPath
    val effectiveThumbnail = overridePhotoBase64 ?: initialRecipe.photoThumbnailBase64
    val effectivePhotoUrl = if (overridePhotoLocalPath != null) "" else initialRecipe.photoUrl

    val initialCategorySummary = remember(initialRecipe) {
        val parsed = RecipeCategories.parseList(initialRecipe.category)
        if (parsed.isEmpty()) "" else RecipeCategories.formatList(parsed)
    }
    val initialIngredientsText = remember(initialRecipe) {
        RecipeTextParser.formatIngredients(initialRecipe.ingredients)
    }
    val initialDirectionsText = remember(initialRecipe) {
        RecipeTextParser.formatDirections(initialRecipe.directions)
    }

    val isDirty = title != initialRecipe.title ||
        description != initialRecipe.description ||
        categorySummary != initialCategorySummary ||
        servingsText != initialRecipe.servings.coerceAtLeast(1).toString() ||
        prepMinutesText != (if (initialRecipe.prepTimeMinutes > 0) initialRecipe.prepTimeMinutes.toString() else "") ||
        cookMinutesText != (if (initialRecipe.cookTimeMinutes > 0) initialRecipe.cookTimeMinutes.toString() else "") ||
        notes != initialRecipe.notes ||
        ingredientsText != initialIngredientsText ||
        directionsText != initialDirectionsText ||
        caloriesText != (if (initialRecipe.calories > 0) initialRecipe.calories.toString() else "") ||
        proteinText != (if (initialRecipe.proteinGrams > 0) initialRecipe.proteinGrams.toString() else "") ||
        carbsText != (if (initialRecipe.carbsGrams > 0) initialRecipe.carbsGrams.toString() else "") ||
        fatText != (if (initialRecipe.fatGrams > 0) initialRecipe.fatGrams.toString() else "") ||
        fiberText != (if (initialRecipe.fiberGrams > 0) initialRecipe.fiberGrams.toString() else "") ||
        sugarText != (if (initialRecipe.sugarGrams > 0) initialRecipe.sugarGrams.toString() else "") ||
        sodiumText != (if (initialRecipe.sodiumMg > 0) initialRecipe.sodiumMg.toString() else "") ||
        overridePhotoLocalPath != null

    var showUnsavedDialog by remember { mutableStateOf(false) }

    fun buildRecipe(): Recipe = initialRecipe.copy(
        title = title.trim().take(120),
        description = description.trim().take(2000),
        category = categorySummary,
        servings = servingsText.toIntOrNull()?.coerceIn(1, 200) ?: 4,
        prepTimeMinutes = prepMinutesText.toIntOrNull()?.coerceIn(0, 1440) ?: 0,
        cookTimeMinutes = cookMinutesText.toIntOrNull()?.coerceIn(0, 1440) ?: 0,
        photoUrl = effectivePhotoUrl,
        localPhotoPath = effectiveLocalPath,
        photoThumbnailBase64 = effectiveThumbnail,
        ingredients = parsedIngredients,
        directions = parsedDirections,
        notes = notes.trim().take(5000),
        calories = caloriesText.toIntOrNull()?.coerceIn(0, 10000) ?: 0,
        proteinGrams = proteinText.toDoubleOrNull()?.coerceIn(0.0, 1000.0) ?: 0.0,
        carbsGrams = carbsText.toDoubleOrNull()?.coerceIn(0.0, 1000.0) ?: 0.0,
        fatGrams = fatText.toDoubleOrNull()?.coerceIn(0.0, 1000.0) ?: 0.0,
        fiberGrams = fiberText.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 0.0,
        sugarGrams = sugarText.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 0.0,
        sodiumMg = sodiumText.toIntOrNull()?.coerceIn(0, 50000) ?: 0
    )

    fun requestExit() {
        if (isDirty) {
            showUnsavedDialog = true
        } else {
            onCancel()
        }
    }

    BackHandler(enabled = true) {
        requestExit()
    }

    LaunchedEffect(editorNutritionState) {
        if (editorNutritionState is EditorNutritionUiState.Ready) {
            val facts = editorNutritionState.facts
            caloriesText = facts.calories.toString()
            proteinText = facts.proteinGrams.toString()
            carbsText = facts.carbsGrams.toString()
            fatText = facts.fatGrams.toString()
            fiberText = facts.fiberGrams.toString()
            sugarText = facts.sugarGrams.toString()
            sodiumText = facts.sodiumMg.toString()
            onConsumeEditorNutrition()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = { requestExit() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Cancel editing"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (initialRecipe.id.isBlank()) "Create Recipe Card" else "Edit Recipe Card",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (isDirty) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.testTag("editor_unsaved_indicator")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary)
                                )
                                Text(
                                    text = "Unsaved changes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                },
                actions = {
                    Button(
                        onClick = { onSave(buildRecipe()) },
                        enabled = title.trim().isNotEmpty(),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("editor_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Photo Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecipePhotoView(
                        localPhotoPath = effectiveLocalPath,
                        photoThumbnailBase64 = effectiveThumbnail,
                        photoUrl = effectivePhotoUrl,
                        contentDescription = title.ifBlank { "Recipe photo" },
                        modifier = Modifier
                            .width(110.dp)
                            .aspectRatio(1f)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Recipe Photo",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Take a photo with your camera or choose from your phone gallery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { onOpenPhotoSource(title, description, categorySummary) },
                            modifier = Modifier.testTag("editor_photo_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Photo")
                        }
                    }
                }
            }

            // Title & Description
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Recipe Title *") },
                placeholder = { Text("e.g., Crispy Garlic Parmesan Pasta") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                minLines = 2,
                maxLines = 5,
                label = { Text("Description") },
                placeholder = { Text("Describe the flavors, texture, and serving style...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_description_input")
            )

            // Multi-Select Categories Dropdown
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = categorySummary,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    maxLines = 2,
                    label = { Text("Categories") },
                    placeholder = { Text("Select category(ies)") },
                    supportingText = {
                        Text(
                            if (selectedCategories.isEmpty()) {
                                "No category selected — tap to choose one or more"
                            } else {
                                "Tap to select one or more categories"
                            }
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = if (categoryMenuExpanded) {
                                Icons.Rounded.ArrowDropUp
                            } else {
                                Icons.Rounded.ArrowDropDown
                            },
                            contentDescription = if (categoryMenuExpanded) {
                                "Close categories menu"
                            } else {
                                "Open categories menu"
                            }
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = if (categoryMenuExpanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        disabledLabelColor = if (categoryMenuExpanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        disabledSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .clickable { categoryMenuExpanded = true }
                        .testTag("editor_category_dropdown")
                )

                DropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false },
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 420.dp)
                        .heightIn(max = 380.dp)
                        .testTag("editor_category_menu")
                ) {
                    RecipeCategories.editableCategories.forEach { option ->
                        val isSelected = option in selectedCategories
                        DropdownMenuItem(
                            text = { Text(option) },
                            leadingIcon = {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = null
                                )
                            },
                            onClick = {
                                selectedCategories = if (isSelected) {
                                    selectedCategories - option
                                } else {
                                    selectedCategories + option
                                }
                            },
                            modifier = Modifier.testTag(
                                "editor_category_option_${option.lowercase().replace(" ", "_")}"
                            )
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (selectedCategories.isEmpty()) {
                                    "Done (none selected)"
                                } else {
                                    "Done (${selectedCategories.size} selected)"
                                },
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = { categoryMenuExpanded = false },
                        modifier = Modifier.testTag("editor_category_done_button")
                    )
                }
            }

            // Servings & Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { servingsText = it.filter { c -> c.isDigit() }.take(3) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Servings", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = prepMinutesText,
                    onValueChange = { prepMinutesText = it.filter { c -> c.isDigit() }.take(4) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Prep (m)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cookMinutesText,
                    onValueChange = { cookMinutesText = it.filter { c -> c.isDigit() }.take(4) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Cook (m)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Ingredients Section (Single text box, one ingredient per line)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ingredients", style = MaterialTheme.typography.titleLarge)
                        val ingredientItemCount = parsedIngredients.count { !RecipeTextParser.isSectionHeader(it) }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = if (ingredientItemCount == 1) "1 item" else "$ingredientItemCount items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ingredientsText,
                        onValueChange = { ingredientsText = it },
                        minLines = 5,
                        maxLines = 14,
                        placeholder = {
                            Text("[Pie Crust]\n1 1/4 cups all-purpose flour\n1/2 cup butter, cold\n[Filling]\n4 cups apples, sliced\n1/2 cup sugar")
                        },
                        supportingText = {
                            Text("One per line. Use [Brackets] like [Wet], [Dry], [Filling], or [Pie Crust] to add bold highlighted section titles.")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_ingredients_input")
                    )
                }
            }

            // Directions Section (Single separate text box, one step per line)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Directions", style = MaterialTheme.typography.titleLarge)
                        val directionStepCount = parsedDirections.count { RecipeTextParser.extractSectionTitle(it) == null }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = if (directionStepCount == 1) "1 step" else "$directionStepCount steps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = directionsText,
                        onValueChange = { directionsText = it },
                        minLines = 5,
                        maxLines = 16,
                        placeholder = {
                            Text("[Pie Crust]\nMix flour and butter.\nPress into pie pan.\n[Filling]\nToss apples with sugar and pour into crust.")
                        },
                        supportingText = {
                            Text("One step per line. Use [Brackets] like [Pie Crust] or [Filling] to highlight sections. Step numbers reset in each section.")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_directions_input")
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                minLines = 3,
                maxLines = 6,
                label = { Text("Chef's Notes") },
                placeholder = { Text("Storage tips, substitutions, or variations...") },
                modifier = Modifier.fillMaxWidth()
            )

            // Nutritional Information
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val hasAnyIngredient = parsedIngredients.any { !RecipeTextParser.isSectionHeader(it) }
                    val isCalculatingNutrition = editorNutritionState is EditorNutritionUiState.Loading

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nutritional Info (Per Serving)",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                onAutoCalculateNutrition(
                                    title,
                                    categorySummary,
                                    servingsText.toIntOrNull()?.coerceIn(1, 200) ?: 4,
                                    parsedIngredients
                                )
                            },
                            enabled = hasAnyIngredient && !isCalculatingNutrition,
                            modifier = Modifier.testTag("editor_auto_nutrition_button")
                        ) {
                            if (isCalculatingNutrition) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Calculating…")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auto-Calculate")
                            }
                        }
                    }

                    Text(
                        text = "Leave blank to auto-generate nutritional facts from your ingredients when you tap Save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (editorNutritionState is EditorNutritionUiState.Error) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = editorNutritionState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = it.filter { c -> c.isDigit() }.take(5) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            label = { Text("Calories") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("Protein (g)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("Carbs (g)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("Fat (g)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = fiberText,
                            onValueChange = { fiberText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("Fiber (g)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sugarText,
                            onValueChange = { sugarText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("Sugar (g)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sodiumText,
                            onValueChange = { sodiumText = it.filter { c -> c.isDigit() }.take(5) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            label = { Text("Sodium (mg)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showUnsavedDialog) {
        val canSave = title.trim().isNotEmpty()
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Unsaved recipe warning",
                    tint = MaterialTheme.colorScheme.tertiary
                )
            },
            title = {
                Text(text = "Unsaved changes")
            },
            text = {
                Text(
                    text = if (canSave) {
                        "This recipe has not been saved yet. Would you like to save your changes before leaving?"
                    } else {
                        "This recipe has not been saved yet. Add a recipe title to save it, or discard your draft."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedDialog = false
                        onSave(buildRecipe())
                    },
                    enabled = canSave,
                    modifier = Modifier.testTag("unsaved_dialog_save_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showUnsavedDialog = false
                            onCancel()
                        },
                        modifier = Modifier.testTag("unsaved_dialog_discard_button")
                    ) {
                        Text(
                            text = "Discard",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    TextButton(
                        onClick = { showUnsavedDialog = false },
                        modifier = Modifier.testTag("unsaved_dialog_keep_button")
                    ) {
                        Text("Stay")
                    }
                }
            },
            modifier = Modifier.testTag("unsaved_recipe_dialog")
        )
    }
}

