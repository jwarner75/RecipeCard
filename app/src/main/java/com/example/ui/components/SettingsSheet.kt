package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.GoogleSignInButton
import com.example.data.AppSettings
import com.example.data.RecipeUnitPreference
import com.example.ui.theme.MonoMeasurementStyle
import com.example.util.MeasurementCategory
import com.example.util.MeasurementUnit
import com.example.util.UnitConverter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    userEmail: String?,
    recipeCount: Int,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleBakingTimer: (Boolean) -> Unit,
    onSelectUnitPreference: (RecipeUnitPreference) -> Unit,
    onSignInSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDriveBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amountInput by remember { mutableStateOf("1") }
    var fromUnit by remember { mutableStateOf(MeasurementUnit.CUP) }
    var toUnit by remember { mutableStateOf(MeasurementUnit.TABLESPOON) }
    var showFromMenu by remember { mutableStateOf(false) }
    var showToMenu by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val parsedAmount = remember(amountInput) {
        UnitConverter.parseAmountInput(amountInput)?.takeIf { it >= 0.0 }
    }
    val conversionResult = remember(parsedAmount, fromUnit, toUnit) {
        parsedAmount?.let { UnitConverter.convert(it, fromUnit, toUnit) }
    }
    val sameCategoryEquivalents = remember(parsedAmount, fromUnit) {
        parsedAmount?.let { UnitConverter.allSameCategoryEquivalents(it, fromUnit) }.orEmpty()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Settings",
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
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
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

            // 2. Pop-Out Baking Timer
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
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Pop-Out Baking Timer",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (settings.bakingTimerEnabled) {
                                    "On — floating timer appears on top of opened recipes"
                                } else {
                                    "Off — turn on to float a draggable baking timer"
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

            // 3. Google Sign-In & Drive Sync (Optional)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_google_sync_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (userEmail.isNullOrBlank()) {
                                Icons.Rounded.PhoneAndroid
                            } else {
                                Icons.Rounded.CloudDone
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive Sync",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (userEmail.isNullOrBlank()) {
                                    "Optional • Recipes stay saved on this device ($recipeCount saved)"
                                } else {
                                    "Signed in as $userEmail"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (userEmail.isNullOrBlank()) {
                        Text(
                            text = "You don't need an account to use RecipeCard. Sign in with Google only if you want to back up or restore your recipes with Google Drive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!authError.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        GoogleSignInButton(
                            onAuthSuccess = {
                                authError = null
                                onSignInSuccess()
                            },
                            onAuthError = { message ->
                                authError = message
                            }
                        )
                    } else {
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenDriveBackup()
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_drive_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Google Drive Backup & Restore")
                        }

                        OutlinedButton(
                            onClick = {
                                authError = null
                                onSignOut()
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign out")
                        }
                    }
                }
            }

            // 3. Default Recipe Measurement Units
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Straighten,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Default Recipe Units",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = settings.unitPreference.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecipeUnitPreference.entries.forEach { pref ->
                            FilterChip(
                                selected = settings.unitPreference == pref,
                                onClick = { onSelectUnitPreference(pref) },
                                label = { Text(pref.label) },
                                modifier = Modifier.testTag("default_unit_${pref.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 4. Kitchen Unit Converter (Cups, tsp, tbsp, ml, fl oz, oz, lb, g, kg)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Measurement Unit Converter",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Convert between cups, teaspoons, tablespoons, ml, fl oz, oz, pounds, grams, and more.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        singleLine = true,
                        label = { Text("Amount (decimals or fractions like 1/2, 1 1/2)") },
                        isError = amountInput.isNotBlank() && parsedAmount == null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("converter_amount_input")
                    )

                    // Quick amount presets
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("1/4", "1/3", "1/2", "1", "2", "4").forEach { preset ->
                            FilterChip(
                                selected = amountInput.trim() == preset,
                                onClick = { amountInput = preset },
                                label = { Text(preset) }
                            )
                        }
                    }

                    // From -> Swap -> To
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showFromMenu = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("converter_from_unit_button")
                            ) {
                                Text(
                                    text = fromUnit.symbol,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select source unit")
                            }
                            UnitPickerMenu(
                                expanded = showFromMenu,
                                onDismiss = { showFromMenu = false },
                                onSelect = { selected ->
                                    fromUnit = selected
                                    showFromMenu = false
                                }
                            )
                        }

                        IconButton(
                            onClick = {
                                val oldFrom = fromUnit
                                fromUnit = toUnit
                                toUnit = oldFrom
                            },
                            modifier = Modifier.testTag("converter_swap_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Swap units",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showToMenu = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("converter_to_unit_button")
                            ) {
                                Text(
                                    text = toUnit.symbol,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select target unit")
                            }
                            UnitPickerMenu(
                                expanded = showToMenu,
                                onDismiss = { showToMenu = false },
                                onSelect = { selected ->
                                    toUnit = selected
                                    showToMenu = false
                                }
                            )
                        }
                    }

                    // Conversion Result Banner
                    if (conversionResult != null && parsedAmount != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("converter_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${UnitConverter.formatConvertedNumber(parsedAmount)} ${fromUnit.symbol} = ${conversionResult.formattedValue} ${conversionResult.targetUnit.symbol}",
                                    style = MonoMeasurementStyle.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = MaterialTheme.typography.titleLarge.fontSize
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (conversionResult.isApproximateDensity) {
                                    Text(
                                        text = "Approximate culinary conversion (using water density: 1 ml ≈ 1 g).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        if (sameCategoryEquivalents.isNotEmpty()) {
                            Text(
                                text = "All ${if (fromUnit.category == MeasurementCategory.VOLUME) "Volume" else "Weight"} Equivalents",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sameCategoryEquivalents.forEach { eq ->
                                    FilterChip(
                                        selected = eq.targetUnit == toUnit,
                                        onClick = { toUnit = eq.targetUnit },
                                        label = {
                                            Text(
                                                text = "${eq.formattedValue} ${eq.targetUnit.symbol}",
                                                style = MonoMeasurementStyle
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    } else if (amountInput.isNotBlank()) {
                        Text(
                            text = "Enter a valid number or fraction (such as 1.5 or 1/2).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun UnitPickerMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (MeasurementUnit) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text = "Volume",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            },
            onClick = {},
            enabled = false
        )
        MeasurementUnit.entries
            .filter { it.category == MeasurementCategory.VOLUME }
            .forEach { unit ->
                DropdownMenuItem(
                    text = { Text(unit.displayName) },
                    onClick = { onSelect(unit) }
                )
            }

        HorizontalDivider()

        DropdownMenuItem(
            text = {
                Text(
                    text = "Weight",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            },
            onClick = {},
            enabled = false
        )
        MeasurementUnit.entries
            .filter { it.category == MeasurementCategory.WEIGHT }
            .forEach { unit ->
                DropdownMenuItem(
                    text = { Text(unit.displayName) },
                    onClick = { onSelect(unit) }
                )
            }
    }
}
