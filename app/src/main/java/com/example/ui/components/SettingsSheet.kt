package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.util.BakersPercentagesCalculator
import com.example.util.IngredientWeightLookup
import com.example.util.MeasurementUnit
import com.example.viewmodel.BackupUiState
import java.io.File

private enum class SettingsDestination(val title: String) {
    MAIN("Settings"),
    BACKUP_RESTORE("Backup & Restore"),
    BAKERS_PERCENTAGES("Baker's Percentages")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    recipeCount: Int,
    backupState: BackupUiState,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleBakingTimer: (Boolean) -> Unit,
    onToggleUnitConverter: (Boolean) -> Unit,
    onResetBackupState: () -> Unit,
    onPrepareShareFile: (onReady: (File) -> Unit) -> Unit,
    onBackupError: (String) -> Unit,
    onExportToUri: (Uri) -> Unit,
    onImportFromUri: (Uri, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var currentDestinationName by rememberSaveable { mutableStateOf(SettingsDestination.MAIN.name) }
    val currentDestination = remember(currentDestinationName) {
        SettingsDestination.entries.firstOrNull { it.name == currentDestinationName }
            ?: SettingsDestination.MAIN
    }

    // Unit Converter inline state
    var amountInput by remember { mutableStateOf("1") }
    var fromUnit by remember { mutableStateOf(MeasurementUnit.CUP) }
    var toUnit by remember { mutableStateOf(MeasurementUnit.GRAM) }
    var selectedWeightProfileId by remember { mutableStateOf(IngredientWeightLookup.DEFAULT_ID) }

    // Baker's Percentages state preserved when navigating back and forth within Settings
    var selectedPreset by remember { mutableStateOf(BakersPercentagesCalculator.presets.first()) }
    var flourWeightText by remember { mutableStateOf("500") }
    var bakerRows by remember { mutableStateOf(selectedPreset.rows) }
    var bakerPctInputs by remember {
        mutableStateOf(selectedPreset.rows.associate { it.id to formatBakerEditableNumber(it.percentage) })
    }

    var showAboutDialog by remember { mutableStateOf(false) }

    fun navigateTo(destination: SettingsDestination) {
        if (destination == SettingsDestination.BACKUP_RESTORE) {
            onResetBackupState()
        }
        currentDestinationName = destination.name
    }

    fun navigateBackToMain() {
        if (currentDestination == SettingsDestination.BACKUP_RESTORE) {
            onResetBackupState()
        }
        currentDestinationName = SettingsDestination.MAIN.name
    }

    BackHandler(enabled = currentDestination != SettingsDestination.MAIN) {
        navigateBackToMain()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
                val forward = targetState != SettingsDestination.MAIN
                if (forward) {
                    (slideInHorizontally { width -> width } + fadeIn()) togetherWith
                        (slideOutHorizontally { width -> -width / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { width -> -width / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { width -> width } + fadeOut())
                }
            },
            label = "settings_navigation"
        ) { destination ->
            when (destination) {
                SettingsDestination.MAIN -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = destination.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // 1. Display & Auto-Rotate
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onToggleAutoRotate(!settings.autoRotateEnabled) }
                                .testTag("auto_rotate_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ScreenRotation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "Auto-Rotate",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (settings.autoRotateEnabled) {
                                                "On — rotates automatically with device orientation"
                                            } else {
                                                "Off — locks current screen orientation"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Switch(
                                    checked = settings.autoRotateEnabled,
                                    onCheckedChange = onToggleAutoRotate,
                                    modifier = Modifier.testTag("auto_rotate_switch")
                                )
                            }
                        }

                        // 2. Baking Timer
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onToggleBakingTimer(!settings.bakingTimerEnabled) }
                                .testTag("baking_timer_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "Baking Timer",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (settings.bakingTimerEnabled) {
                                                "On — programmable timer appears with saved timers"
                                            } else {
                                                "Off — turn on to open the programmable baking timer"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Switch(
                                    checked = settings.bakingTimerEnabled,
                                    onCheckedChange = onToggleBakingTimer,
                                    modifier = Modifier.testTag("baking_timer_switch")
                                )
                            }
                        }

                        // 3. Measurement Unit Converter (Toggle On/Off + Pop-Out)
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable { onToggleUnitConverter(!settings.unitConverterEnabled) }
                                        .padding(14.dp)
                                        .testTag("unit_converter_toggle_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "Measurement Unit Converter",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = if (settings.unitConverterEnabled) {
                                                    "On — pops out on the main screen and when adding a recipe"
                                                } else {
                                                    "Off — turn on to pop out a floating unit converter"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = settings.unitConverterEnabled,
                                        onCheckedChange = onToggleUnitConverter,
                                        modifier = Modifier.testTag("unit_converter_switch")
                                    )
                                }

                                AnimatedVisibility(
                                    visible = settings.unitConverterEnabled,
                                    enter = expandVertically(),
                                    exit = shrinkVertically()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = "Convert between cups, teaspoons, tablespoons, ml, fl oz, oz, pounds, grams, and more.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        MeasurementUnitConverterBody(
                                            amountInput = amountInput,
                                            onAmountChange = { amountInput = it },
                                            fromUnit = fromUnit,
                                            onFromUnitChange = { fromUnit = it },
                                            toUnit = toUnit,
                                            onToUnitChange = { toUnit = it },
                                            selectedWeightProfileId = selectedWeightProfileId,
                                            onWeightProfileChange = { selectedWeightProfileId = it },
                                            showEquivalents = true,
                                            tagPrefix = "converter"
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Baker's Percentages (slides right to dedicated sub-screen)
                        SettingsNavigationRow(
                            icon = Icons.Rounded.BakeryDining,
                            title = "Baker's Percentages",
                            subtitle = "${selectedPreset.name} • Ratio & hydration calculator",
                            contentDescription = "Open Baker's Percentages calculator",
                            testTag = "settings_bakers_percentages_row",
                            onClick = { navigateTo(SettingsDestination.BAKERS_PERCENTAGES) }
                        )

                        // 5. Backup & Restore (slides right to dedicated sub-screen)
                        SettingsNavigationRow(
                            icon = Icons.Rounded.CloudUpload,
                            title = "Backup & Restore",
                            subtitle = "No sign-in required • $recipeCount saved on this device",
                            contentDescription = "Open Backup and Restore",
                            testTag = "settings_backup_row",
                            onClick = { navigateTo(SettingsDestination.BACKUP_RESTORE) }
                        )

                        // 6. About
                        SettingsNavigationRow(
                            icon = Icons.Rounded.Info,
                            title = "About",
                            subtitle = "Version ${BuildConfig.VERSION_NAME} • About this app",
                            contentDescription = "Open About",
                            testTag = "settings_about_row",
                            onClick = { showAboutDialog = true }
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                SettingsDestination.BACKUP_RESTORE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSubscreenHeader(
                            title = destination.title,
                            onBack = ::navigateBackToMain,
                            backButtonTag = "backup_screen_back_button"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BackupRestoreContent(
                            recipeCount = recipeCount,
                            backupState = backupState,
                            onPrepareShareFile = onPrepareShareFile,
                            onBackupError = onBackupError,
                            onExportToUri = onExportToUri,
                            onImportFromUri = onImportFromUri
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                SettingsDestination.BAKERS_PERCENTAGES -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSubscreenHeader(
                            title = destination.title,
                            onBack = ::navigateBackToMain,
                            backButtonTag = "bakers_screen_back_button"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BakersPercentagesContent(
                            selectedPreset = selectedPreset,
                            flourWeightText = flourWeightText,
                            rows = bakerRows,
                            pctInputs = bakerPctInputs,
                            onSelectPreset = { preset ->
                                selectedPreset = preset
                                bakerRows = preset.rows
                                bakerPctInputs = preset.rows.associate {
                                    it.id to formatBakerEditableNumber(it.percentage)
                                }
                            },
                            onFlourWeightChange = { flourWeightText = it },
                            onRowsChange = { updatedRows, updatedInputs ->
                                bakerRows = updatedRows
                                bakerPctInputs = updatedInputs
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("About RecipeCard") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "This app was designed with AI Studio by Google. Any feedback on features you may be interested in, bugs that need crushed or anything else, please reach out and I'll take New Features and/or options in consideration and try to crush those bugs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAboutDialog = false },
                    modifier = Modifier.testTag("about_dialog_close_button")
                ) {
                    Text("Close")
                }
            },
            modifier = Modifier.testTag("about_dialog")
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsSubscreenHeader(
    title: String,
    onBack: () -> Unit,
    backButtonTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag(backButtonTag)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Settings"
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
