package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoMeasurementStyle
import com.example.util.BakerIngredientRow
import com.example.util.BakerPresetFormula
import com.example.util.BakersPercentagesCalculator
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BakersPercentagesContent(
    selectedPreset: BakerPresetFormula,
    flourWeightText: String,
    rows: List<BakerIngredientRow>,
    pctInputs: Map<String, String>,
    onSelectPreset: (BakerPresetFormula) -> Unit,
    onFlourWeightChange: (String) -> Unit,
    onRowsChange: (List<BakerIngredientRow>, Map<String, String>) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFormulaMenu by remember { mutableStateOf(false) }

    val flourGrams = flourWeightText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val summary = remember(flourGrams, rows) {
        BakersPercentagesCalculator.compute(flourGrams, rows)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bakers_percentages_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Scale dough formulas relative to total flour weight (100%). Choose a preset or customize ratios and ingredients.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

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
                    .padding(14.dp),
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

        // Formula preset selector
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
                Text(
                    text = "Formula Preset",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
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
                                    onSelectPreset(preset)
                                    showFormulaMenu = false
                                },
                                modifier = Modifier.testTag("bakers_preset_${preset.id}")
                            )
                        }
                    }
                }

                // Total flour weight input + quick presets
                OutlinedTextField(
                    value = flourWeightText,
                    onValueChange = { input ->
                        onFlourWeightChange(input.filter { it.isDigit() || it == '.' }.take(7))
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
                            onClick = { onFlourWeightChange(presetGrams) },
                            label = { Text("${presetGrams}g") }
                        )
                    }
                }
            }
        }

        // Ingredient percentage rows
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ingredients",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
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
                                        val updatedRows = rows.map {
                                            if (it.id == row.id) it.copy(name = updatedName.take(28)) else it
                                        }
                                        onRowsChange(updatedRows, pctInputs)
                                    },
                                    singleLine = true,
                                    label = { Text("Ingredient") },
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pctInputs[row.id] ?: formatBakerEditableNumber(row.percentage),
                                    onValueChange = { input ->
                                        val cleaned = input.filter { it.isDigit() || it == '.' }.take(5)
                                        val updatedInputs = pctInputs + (row.id to cleaned)
                                        val parsed = cleaned.toDoubleOrNull() ?: 0.0
                                        val updatedRows = rows.map {
                                            if (it.id == row.id) it.copy(percentage = parsed) else it
                                        }
                                        onRowsChange(updatedRows, updatedInputs)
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
                                        onRowsChange(
                                            rows.filterNot { it.id == row.id },
                                            pctInputs - row.id
                                        )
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
                        onRowsChange(rows + newRow, pctInputs + (newId to "5"))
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
        }
    }
}

fun formatBakerEditableNumber(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
