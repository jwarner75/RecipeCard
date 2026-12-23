package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoMeasurementStyle
import com.example.util.IngredientWeightLookup
import com.example.util.MeasurementCategory
import com.example.util.MeasurementUnit
import com.example.util.UnitConverter
import kotlin.math.roundToInt

@Stable
class UnitConverterOverlayState {
    var isExpanded by mutableStateOf(true)
    var amountInput by mutableStateOf("1")
    var fromUnit by mutableStateOf(MeasurementUnit.CUP)
    var toUnit by mutableStateOf(MeasurementUnit.GRAM)
    var selectedWeightProfileId by mutableStateOf(IngredientWeightLookup.DEFAULT_ID)
}

@Composable
fun rememberUnitConverterOverlayState(): UnitConverterOverlayState =
    remember { UnitConverterOverlayState() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitConverterOverlay(
    converterState: UnitConverterOverlayState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    val parsedAmount = remember(converterState.amountInput) {
        UnitConverter.parseAmountInput(converterState.amountInput)?.takeIf { it >= 0.0 }
    }
    val selectedWeightProfile = remember(converterState.selectedWeightProfileId) {
        IngredientWeightLookup.byId(converterState.selectedWeightProfileId)
    }
    val conversionResult = remember(parsedAmount, converterState.fromUnit, converterState.toUnit, selectedWeightProfile) {
        parsedAmount?.let {
            UnitConverter.convert(it, converterState.fromUnit, converterState.toUnit, selectedWeightProfile)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(12.dp)
    ) {
        val availableHeightDp = maxHeight
        val parentWidthPx = with(density) { maxWidth.toPx() }
        val parentHeightPx = with(density) { maxHeight.toPx() }
        var cardSize by remember { mutableStateOf(IntSize.Zero) }
        var offsetX by remember { mutableStateOf(0f) }
        var offsetY by remember { mutableStateOf(0f) }
        var hasUserDragged by remember { mutableStateOf(false) }

        val maxOffsetX = (parentWidthPx - cardSize.width).coerceAtLeast(0f)
        val maxOffsetY = (parentHeightPx - cardSize.height).coerceAtLeast(0f)

        LaunchedEffect(parentWidthPx, parentHeightPx, cardSize) {
            if (cardSize.width > 0 && cardSize.height > 0) {
                if (!hasUserDragged) {
                    // Default position: bottom-left (keeps clear of Baking Timer on bottom-right)
                    offsetX = 0f
                    offsetY = maxOffsetY
                } else {
                    offsetX = offsetX.coerceIn(0f, maxOffsetX)
                    offsetY = offsetY.coerceIn(0f, maxOffsetY)
                }
            }
        }

        val dragModifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .onSizeChanged { cardSize = it }
            .pointerInput(maxOffsetX, maxOffsetY) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    hasUserDragged = true
                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, maxOffsetX)
                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, maxOffsetY)
                }
            }

        AnimatedContent(
            targetState = converterState.isExpanded,
            transitionSpec = {
                fadeIn(spring()) togetherWith fadeOut(spring())
            },
            modifier = dragModifier.testTag("unit_converter_overlay"),
            label = "converter_expand_collapse"
        ) { expanded ->
            if (!expanded) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                    shadowElevation = 8.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .clickable { converterState.isExpanded = true }
                        .testTag("unit_converter_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Straighten,
                            contentDescription = "Expand unit converter",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val pillText = if (conversionResult != null && parsedAmount != null) {
                            "${UnitConverter.formatConvertedNumber(parsedAmount)} ${converterState.fromUnit.symbol} = ${conversionResult.formattedValue} ${conversionResult.targetUnit.symbol}"
                        } else {
                            "Unit Converter"
                        }
                        Text(
                            text = pillText,
                            style = MonoMeasurementStyle.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                    shadowElevation = 10.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(min = 280.dp, max = 330.dp)
                        .heightIn(max = availableHeightDp)
                        .testTag("unit_converter_card")
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = "Drag to move converter",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Unit Converter",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { converterState.isExpanded = false },
                                    modifier = Modifier.testTag("unit_converter_minimize_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Minimize unit converter",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onClose,
                                    modifier = Modifier.testTag("unit_converter_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Turn off unit converter",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        MeasurementUnitConverterBody(
                            amountInput = converterState.amountInput,
                            onAmountChange = { converterState.amountInput = it },
                            fromUnit = converterState.fromUnit,
                            onFromUnitChange = { converterState.fromUnit = it },
                            toUnit = converterState.toUnit,
                            onToUnitChange = { converterState.toUnit = it },
                            selectedWeightProfileId = converterState.selectedWeightProfileId,
                            onWeightProfileChange = { converterState.selectedWeightProfileId = it },
                            showEquivalents = false,
                            presetOptions = listOf("1/4", "1/3", "1/2", "1", "2"),
                            tagPrefix = "overlay_converter"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeasurementUnitConverterBody(
    amountInput: String,
    onAmountChange: (String) -> Unit,
    fromUnit: MeasurementUnit,
    onFromUnitChange: (MeasurementUnit) -> Unit,
    toUnit: MeasurementUnit,
    onToUnitChange: (MeasurementUnit) -> Unit,
    selectedWeightProfileId: String = IngredientWeightLookup.DEFAULT_ID,
    onWeightProfileChange: (String) -> Unit = {},
    showEquivalents: Boolean = true,
    presetOptions: List<String> = listOf("1/4", "1/3", "1/2", "1", "2", "4"),
    tagPrefix: String = "converter"
) {
    var showFromMenu by remember { mutableStateOf(false) }
    var showToMenu by remember { mutableStateOf(false) }
    var showIngredientMenu by remember { mutableStateOf(false) }

    val parsedAmount = remember(amountInput) {
        UnitConverter.parseAmountInput(amountInput)?.takeIf { it >= 0.0 }
    }
    val isCrossCategory = fromUnit.category != toUnit.category
    val selectedProfile = remember(selectedWeightProfileId) {
        IngredientWeightLookup.byId(selectedWeightProfileId)
    }
    val conversionResult = remember(parsedAmount, fromUnit, toUnit, selectedProfile) {
        parsedAmount?.let { UnitConverter.convert(it, fromUnit, toUnit, selectedProfile) }
    }
    val sameCategoryEquivalents = remember(parsedAmount, fromUnit, showEquivalents) {
        if (showEquivalents) {
            parsedAmount?.let { UnitConverter.allSameCategoryEquivalents(it, fromUnit) }.orEmpty()
        } else {
            emptyList()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = amountInput,
            onValueChange = onAmountChange,
            singleLine = true,
            label = { Text("Amount (e.g., 1/2, 1.5)") },
            isError = amountInput.isNotBlank() && parsedAmount == null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_amount_input")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presetOptions.forEach { preset ->
                FilterChip(
                    selected = amountInput.trim() == preset,
                    onClick = { onAmountChange(preset) },
                    label = { Text(preset) }
                )
            }
        }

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
                        .testTag("${tagPrefix}_from_unit_button")
                ) {
                    Text(
                        text = fromUnit.symbol,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select source unit")
                }
                MeasurementUnitPickerMenu(
                    expanded = showFromMenu,
                    onDismiss = { showFromMenu = false },
                    onSelect = { selected ->
                        onFromUnitChange(selected)
                        showFromMenu = false
                    }
                )
            }

            IconButton(
                onClick = {
                    val oldFrom = fromUnit
                    onFromUnitChange(toUnit)
                    onToUnitChange(oldFrom)
                },
                modifier = Modifier.testTag("${tagPrefix}_swap_button")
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
                        .testTag("${tagPrefix}_to_unit_button")
                ) {
                    Text(
                        text = toUnit.symbol,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select target unit")
                }
                MeasurementUnitPickerMenu(
                    expanded = showToMenu,
                    onDismiss = { showToMenu = false },
                    onSelect = { selected ->
                        onToUnitChange(selected)
                        showToMenu = false
                    }
                )
            }
        }

        if (isCrossCategory) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Ingredient (US Weight to Grams)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showIngredientMenu = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("${tagPrefix}_ingredient_weight_button")
                    ) {
                        Text(
                            text = "${selectedProfile.label} (${IngredientWeightLookup.formatGrams(selectedProfile.gramsPerCup)} g/cup)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select ingredient weight")
                    }
                    DropdownMenu(
                        expanded = showIngredientMenu,
                        onDismissRequest = { showIngredientMenu = false },
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        IngredientWeightLookup.profiles.forEach { profile ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${profile.label} (${IngredientWeightLookup.formatGrams(profile.gramsPerCup)} g/cup)",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (profile.id == selectedProfile.id) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            }
                                        )
                                    )
                                },
                                onClick = {
                                    onWeightProfileChange(profile.id)
                                    showIngredientMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (conversionResult != null && parsedAmount != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_result_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${UnitConverter.formatConvertedNumber(parsedAmount)} ${fromUnit.symbol} = ${conversionResult.formattedValue} ${conversionResult.targetUnit.symbol}",
                        style = MonoMeasurementStyle.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = MaterialTheme.typography.titleMedium.fontSize
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (conversionResult.isApproximateDensity) {
                        val profileUsed = conversionResult.weightProfile ?: selectedProfile
                        Text(
                            text = if (profileUsed.isDefault) {
                                "Standard US liquid weight (1 ml ≈ 1 g, ${IngredientWeightLookup.formatGrams(profileUsed.gramsPerCup)} g/cup)."
                            } else {
                                "Standard US weight: ${profileUsed.label} (${IngredientWeightLookup.formatGrams(profileUsed.gramsPerCup)} g/cup)."
                            },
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
                            onClick = { onToUnitChange(eq.targetUnit) },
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

@Composable
private fun MeasurementUnitPickerMenu(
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
