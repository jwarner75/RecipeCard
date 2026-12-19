package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.model.Recipe
import com.example.model.RecipeCategories
import com.example.model.RecipeIngredient
import com.example.ui.components.RecipePhotoView
import com.example.util.RecipeTextParser
import com.example.viewmodel.EditorNutritionUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var category by remember(initialRecipe) {
        mutableStateOf(initialRecipe.category.ifBlank { "Dinner" })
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
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Cancel editing"
                        )
                    }
                },
                title = {
                    Text(
                        text = if (initialRecipe.id.isBlank()) "Create Recipe Card" else "Edit Recipe Card",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    Button(
                        onClick = {
                            val built = initialRecipe.copy(
                                title = title.trim().take(120),
                                description = description.trim().take(2000),
                                category = category,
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
                            onSave(built)
                        },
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
                            text = "Upload from device, snap with camera, or AI generate from description.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { onOpenPhotoSource(title, description, category) },
                            modifier = Modifier.testTag("editor_photo_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add / AI Photo")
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

            // Category
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RecipeCategories.editableCategories.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option) }
                        )
                    }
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
                    label = { Text("Servings") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = prepMinutesText,
                    onValueChange = { prepMinutesText = it.filter { c -> c.isDigit() }.take(4) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Prep (m)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cookMinutesText,
                    onValueChange = { cookMinutesText = it.filter { c -> c.isDigit() }.take(4) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Cook (m)") },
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
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = if (parsedIngredients.size == 1) "1 item" else "${parsedIngredients.size} items",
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
                            Text("2 cups all-purpose flour\n1/2 tsp salt\n2 eggs, lightly beaten")
                        },
                        supportingText = {
                            Text("Enter one ingredient per line. Quantities, units, and notes after commas are detected automatically.")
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
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = if (parsedDirections.size == 1) "1 step" else "${parsedDirections.size} steps",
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
                            Text("Preheat oven to 375°F.\nMix dry ingredients in a large bowl.\nBake for 25 minutes until golden.")
                        },
                        supportingText = {
                            Text("Enter one step per line. Step numbers are added automatically on the recipe card.")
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
                    val hasAnyIngredient = parsedIngredients.isNotEmpty()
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
                                    category,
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
                            label = { Text("Fiber (g)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sugarText,
                            onValueChange = { sugarText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("Sugar (g)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sodiumText,
                            onValueChange = { sodiumText = it.filter { c -> c.isDigit() }.take(5) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            label = { Text("Sodium (mg)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
