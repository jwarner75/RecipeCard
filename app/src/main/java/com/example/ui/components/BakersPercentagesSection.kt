package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoMeasurementStyle
import com.example.util.BakerIngredientRow
import com.example.util.BakersPercentagesCalculator
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BakersPercentagesSection(
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showFormulaMenu by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf(BakersPercentagesCalculator.presets.first()) }
    var flourWeightText by remember { mutableStateOf("500") }
    var rows by remember { mutableStateOf(selectedPreset.rows) }
    var pctInputs by remember {
        mutableStateOf(selectedPreset.rows.associate { it.id to formatEditableNumber(it.percentage) })
    }

    val flourGrams = flourWeightText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val summary = remember(flourGrams, rows) {
        BakersPercentagesCalculator.compute(flourGrams, rows)
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_bakers_percentages_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Simplified collapsible header row (closed by default)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { isExpanded = !isExpanded }
                    .padding(14.dp)
                    .testTag("bakers_percentages_header"),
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
                        imageVector = Icons.Rounded.BakeryDining,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Baker's Percentages",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isExpanded) {
                                "${selectedPreset.name} • Flour = 100%"
                            } else {
                                "Tap to open ratio & hydration calculator"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = if (isExpanded) {
                        "Collapse Baker's Percentages"
                    } else {
                        "Expand Baker's Percentages"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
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

                    // Formula preset dropdown menu
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Formula Preset",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showFormulaMenu = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("bakers_formula_dropdown_button")
                            ) {
                                Text(
                                    text = selectedPreset.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = "Choose baking formula"
                                )
                            }
                            DropdownMenu(
                                expanded = showFormulaMenu,
                                onDismissRequest = { showFormulaMenu = false },
                                modifier = Modifier.heightIn(max = 320.dp)
                            ) {
                                BakersPercentagesCalculator.presets.forEach { preset ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = preset.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (preset.id == selectedPreset.id) {
                                                            FontWeight.Bold
                                                        } else {
                                                            FontWeight.Normal
                                                        }
                                                    )
                                                )
                                                Text(
                                                    text = preset.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedPreset = preset
                                            rows = preset.rows
                                            pctInputs = preset.rows.associate {
                                                it.id to formatEditableNumber(it.percentage)
                                            }
                                            showFormulaMenu = false
                                        },
                                        modifier = Modifier.testTag("bakers_preset_${preset.id}")
                                    )
                                }
                            }
                        }
                    }

                    // Total flour weight input + quick presets
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = flourWeightText,
                            onValueChange = { input ->
                                flourWeightText = input.filter { it.isDigit() || it == '.' }.take(7)
                            },
                            singleLine = true,
                            label = { Text("Total Flour Weight (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bakers_flour_weight_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("250", "500", "750", "1000").forEach { presetGrams ->
                                FilterChip(
                                    selected = flourWeightText.trim() == presetGrams,
                                    onClick = { flourWeightText = presetGrams },
                                    label = { Text("${presetGrams}g") }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Ingredient percentage rows
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ingredients",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Ratio • Weight",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        summary.rows.forEach { computed ->
                            val row = computed.row
                            if (row.isFlourBase) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = row.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "100%",
                                                style = MonoMeasurementStyle,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = BakersPercentagesCalculator.formatWeightGrams(computed.weightGrams),
                                                style = MonoMeasurementStyle.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = row.name,
                                            onValueChange = { updatedName ->
                                                rows = rows.map {
                                                    if (it.id == row.id) it.copy(name = updatedName.take(28)) else it
                                                }
                                            },
                                            singleLine = true,
                                            label = { Text("Ingredient") },
                                            textStyle = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = pctInputs[row.id] ?: formatEditableNumber(row.percentage),
                                            onValueChange = { input ->
                                                val cleaned = input.filter { it.isDigit() || it == '.' }.take(5)
                                                pctInputs = pctInputs + (row.id to cleaned)
                                                val parsed = cleaned.toDoubleOrNull() ?: 0.0
                                                rows = rows.map {
                                                    if (it.id == row.id) it.copy(percentage = parsed) else it
                                                }
                                            },
                                            singleLine = true,
                                            label = { Text("%") },
                                            textStyle = MonoMeasurementStyle,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.width(84.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Weight: ${BakersPercentagesCalculator.formatWeightGrams(computed.weightGrams)}",
                                            style = MonoMeasurementStyle.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                rows = rows.filterNot { it.id == row.id }
                                                pctInputs = pctInputs - row.id
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove ${row.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }

                        TextButton(
                            onClick = {
                                val newId = UUID.randomUUID().toString()
                                val newRow = BakerIngredientRow(
                                    id = newId,
                                    name = "Mix-in",
                                    percentage = 5.0
                                )
                                rows = rows + newRow
                                pctInputs = pctInputs + (newId to "5")
                            },
                            modifier = Modifier.testTag("bakers_add_ingredient_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Ingredient")
                        }
                    }

                    // Live summary card: Hydration + Total dough weight
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bakers_summary_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total Dough Weight",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${BakersPercentagesCalculator.formatWeightGrams(summary.totalWeightGrams)} (${BakersPercentagesCalculator.formatWeightOunces(summary.totalWeightGrams)})",
                                    style = MonoMeasurementStyle.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = MaterialTheme.typography.titleMedium.fontSize
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Hydration",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = BakersPercentagesCalculator.formatPercent(summary.hydrationPercentage),
                                    style = MonoMeasurementStyle.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = MaterialTheme.typography.titleMedium.fontSize
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatEditableNumber(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", value)
    }
}
