package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RecipeSortOrder
import com.example.data.RecipeViewMode
import com.example.model.Recipe
import com.example.model.RecipeCategories
import com.example.ui.components.RecipeCompactListItem
import com.example.ui.components.RecipeDetailedListCard
import com.example.ui.components.RecipeIconGridCard
import com.example.util.sortRecipes
import com.example.viewmodel.RecipesUiState

@Composable
fun RecipeLibraryScreen(
    recipesState: RecipesUiState,
    searchQuery: String,
    selectedCategory: String,
    sortOrder: RecipeSortOrder,
    viewMode: RecipeViewMode,
    selectedRecipeId: String? = null,
    isOnline: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onToggleSortOrder: () -> Unit,
    onSelectViewMode: (RecipeViewMode) -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    onToggleFavorite: (Recipe) -> Unit,
    onCreateRecipe: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showViewMenu by remember { mutableStateOf(false) }
    val hasRecipes = recipesState is RecipesUiState.Success && recipesState.recipes.isNotEmpty()
    val recipeCount = (recipesState as? RecipesUiState.Success)?.recipes?.size ?: 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            // Top Editorial Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = buildString {
                            if (hasRecipes) {
                                append(if (recipeCount == 1) "1 recipe • " else "$recipeCount recipes • ")
                            }
                            append(if (isOnline) "Saved on device" else "Offline")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOnline) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasRecipes) {
                        IconButton(
                            onClick = onCreateRecipe,
                            modifier = Modifier.testTag("top_new_recipe_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.new_recipe),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Offline Banner
            AnimatedVisibility(visible = !isOnline) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = stringResource(R.string.offline_banner),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Top Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_recipes_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                shape = MaterialTheme.shapes.extraLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("recipe_search_input")
            )

            // Category, Sort & View Controls Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    FilterChip(
                        selected = selectedCategory != "All",
                        onClick = { showCategoryMenu = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = selectedCategory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary,
                            selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .semantics {
                                contentDescription = "Category filter: $selectedCategory. Tap to choose category."
                            }
                            .testTag("category_dropdown_button")
                    )

                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false },
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .testTag("category_dropdown_menu")
                    ) {
                        RecipeCategories.filterOptions.forEach { category ->
                            val isSelected = selectedCategory == category
                            DropdownMenuItem(
                                text = { Text(category) },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    showCategoryMenu = false
                                    onCategorySelected(category)
                                },
                                modifier = Modifier.testTag("category_option_${category.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                val nextSortLabel = sortOrder.toggled().label
                FilterChip(
                    selected = false,
                    onClick = onToggleSortOrder,
                    leadingIcon = {
                        Icon(
                            imageVector = if (sortOrder == RecipeSortOrder.ASCENDING) {
                                Icons.Rounded.ArrowUpward
                            } else {
                                Icons.Rounded.ArrowDownward
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(sortOrder.shortLabel) },
                    modifier = Modifier
                        .semantics {
                            contentDescription = "Sort order: ${sortOrder.label}. Tap to switch to $nextSortLabel."
                        }
                        .testTag("sort_order_toggle")
                )

                Box {
                            FilterChip(
                                selected = showViewMenu,
                                onClick = { showViewMenu = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = viewModeIcon(viewMode),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text("View") },
                                modifier = Modifier
                                    .semantics {
                                        contentDescription = "Recipe view: ${viewMode.label}. Tap to change layout."
                                    }
                                    .testTag("view_mode_button")
                            )

                            DropdownMenu(
                                expanded = showViewMenu,
                                onDismissRequest = { showViewMenu = false },
                                modifier = Modifier.testTag("view_mode_menu")
                            ) {
                                RecipeViewMode.entries.forEach { mode ->
                                    val isCurrent = mode == viewMode
                                    DropdownMenuItem(
                                        text = { Text(mode.label) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = viewModeIcon(mode),
                                                contentDescription = null,
                                                tint = if (isCurrent) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        },
                                        trailingIcon = if (isCurrent) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            showViewMenu = false
                                            onSelectViewMode(mode)
                                        },
                                        modifier = Modifier.testTag("view_mode_option_${mode.name.lowercase()}")
                                    )
                                }
                            }
                }
            }

            // Content Area
            when (recipesState) {
                is RecipesUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is RecipesUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(
                                text = recipesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is RecipesUiState.Success -> {
                    val displayedRecipes = remember(recipesState.recipes, sortOrder) {
                        sortRecipes(recipesState.recipes, sortOrder)
                    }
                    if (displayedRecipes.isEmpty()) {
                        EmptyLibraryState(
                            hasActiveFilter = searchQuery.isNotBlank() || selectedCategory != "All",
                            onClearFilter = {
                                onSearchQueryChange("")
                                onCategorySelected("All")
                            },
                            onCreateRecipe = onCreateRecipe,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val gridColumns = when (viewMode) {
                                RecipeViewMode.LIST,
                                RecipeViewMode.DETAILED_LIST,
                                RecipeViewMode.LARGE_ICON -> {
                                    GridCells.Fixed(if (maxWidth >= 600.dp) 2 else 1)
                                }
                                RecipeViewMode.MEDIUM_ICON -> GridCells.Adaptive(minSize = 148.dp)
                                RecipeViewMode.SMALL_ICON -> GridCells.Adaptive(minSize = 96.dp)
                            }
                            val spacing = when (viewMode) {
                                RecipeViewMode.LIST -> 8.dp
                                RecipeViewMode.SMALL_ICON -> 8.dp
                                RecipeViewMode.MEDIUM_ICON -> 10.dp
                                RecipeViewMode.DETAILED_LIST,
                                RecipeViewMode.LARGE_ICON -> 12.dp
                            }

                            key(viewMode) {
                                LazyVerticalGrid(
                                    columns = gridColumns,
                                    contentPadding = PaddingValues(
                                        start = 20.dp,
                                        end = 20.dp,
                                        top = 6.dp,
                                        bottom = 32.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(spacing),
                                    verticalArrangement = Arrangement.spacedBy(spacing),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .navigationBarsPadding()
                                        .testTag("recipe_collection_${viewMode.name.lowercase()}")
                                ) {
                                    items(
                                        items = displayedRecipes,
                                        key = { it.id }
                                    ) { recipe ->
                                        val isSelected = recipe.id == selectedRecipeId
                                        when (viewMode) {
                                            RecipeViewMode.LIST -> RecipeCompactListItem(
                                                recipe = recipe,
                                                isSelected = isSelected,
                                                onClick = { onRecipeClick(recipe) },
                                                onToggleFavorite = { onToggleFavorite(recipe) }
                                            )
                                            RecipeViewMode.DETAILED_LIST -> RecipeDetailedListCard(
                                                recipe = recipe,
                                                isSelected = isSelected,
                                                onClick = { onRecipeClick(recipe) },
                                                onToggleFavorite = { onToggleFavorite(recipe) }
                                            )
                                            RecipeViewMode.SMALL_ICON,
                                            RecipeViewMode.MEDIUM_ICON,
                                            RecipeViewMode.LARGE_ICON -> RecipeIconGridCard(
                                                recipe = recipe,
                                                viewMode = viewMode,
                                                isSelected = isSelected,
                                                onClick = { onRecipeClick(recipe) },
                                                onToggleFavorite = { onToggleFavorite(recipe) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun viewModeIcon(mode: RecipeViewMode) = when (mode) {
    RecipeViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
    RecipeViewMode.DETAILED_LIST -> Icons.Rounded.ViewAgenda
    RecipeViewMode.SMALL_ICON -> Icons.Rounded.Apps
    RecipeViewMode.MEDIUM_ICON -> Icons.Rounded.GridView
    RecipeViewMode.LARGE_ICON -> Icons.Rounded.PhotoSizeSelectLarge
}

@Composable
private fun EmptyLibraryState(
    hasActiveFilter: Boolean,
    onClearFilter: () -> Unit,
    onCreateRecipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasActiveFilter) {
                    Image(
                        painter = painterResource(id = R.drawable.img_culinary_hero),
                        contentDescription = "Recipe card collection illustration",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop
                    )
                }
                Text(
                    text = if (hasActiveFilter) "No matching recipes" else stringResource(R.string.empty_recipes_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hasActiveFilter) {
                        "Try adjusting your search or switching category filters."
                    } else {
                        stringResource(R.string.empty_recipes_body)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (hasActiveFilter) {
                    Button(onClick = onClearFilter) {
                        Text("Reset Filters")
                    }
                } else {
                    Button(
                        onClick = onCreateRecipe,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Recipe")
                    }
                }
            }
        }
    }
}
