package com.example.ui.components

import android.media.Ringtone
import android.media.RingtoneManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SavedBakingTimer
import com.example.ui.theme.MonoMeasurementStyle
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun BakingTimerOverlay(
    timerState: BakingTimerState,
    savedTimers: List<SavedBakingTimer> = emptyList(),
    onSaveTimer: (SavedBakingTimer) -> Unit = {},
    onDeleteSavedTimer: (String) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val initialTriple = remember(timerState.totalSeconds) {
        BakingTimerFormatter.secondsToHms(timerState.totalSeconds)
    }
    var hoursInput by remember { mutableStateOf(initialTriple.first.toString()) }
    var minutesInput by remember { mutableStateOf(initialTriple.second.toString()) }
    var secondsInput by remember { mutableStateOf(initialTriple.third.toString()) }
    var showSavedMenu by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveNameDraft by remember { mutableStateOf("") }

    fun syncInputsFromSeconds(totalSeconds: Int) {
        val (h, m, s) = BakingTimerFormatter.secondsToHms(totalSeconds)
        hoursInput = h.toString()
        minutesInput = m.toString()
        secondsInput = s.toString()
    }

    fun parsedInputSeconds(): Int {
        val h = hoursInput.toIntOrNull() ?: 0
        val m = minutesInput.toIntOrNull() ?: 0
        val s = secondsInput.toIntOrNull() ?: 0
        return BakingTimerFormatter.hmsToSeconds(h, m, s)
    }

    fun applyProgrammedTime(clearLabel: Boolean = true) {
        val secs = parsedInputSeconds()
        if (secs > 0) {
            timerState.setDurationSeconds(secs, label = if (clearLabel) null else timerState.activeLabel)
            syncInputsFromSeconds(secs)
        }
    }

    // Drive countdown using monotonic elapsedRealtime clock
    LaunchedEffect(timerState.isRunning, timerState.endElapsedRealtimeMs) {
        while (timerState.isRunning) {
            timerState.syncRemainingFromClock()
            if (!timerState.isRunning) break
            delay(250L)
        }
    }

    // Play default alarm/notification tone safely when timer finishes
    DisposableEffect(timerState.isFinished) {
        var ringtone: Ringtone? = null
        if (timerState.isFinished) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                if (uri != null) {
                    ringtone = RingtoneManager.getRingtone(context, uri)?.also { it.play() }
                }
            }
        }
        onDispose {
            runCatching { ringtone?.stop() }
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
                    offsetX = maxOffsetX
                    offsetY = maxOffsetY
                } else {
                    offsetX = offsetX.coerceIn(0f, maxOffsetX)
                    offsetY = offsetY.coerceIn(0f, maxOffsetY)
                }
            }
        }

        val alertTransition = rememberInfiniteTransition(label = "timer_alert")
        val pulseAlpha by alertTransition.animateFloat(
            initialValue = 1f,
            targetValue = if (timerState.isFinished) 0.65f else 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "timer_pulse"
        )

        val containerColor by animateColorAsState(
            targetValue = if (timerState.isFinished) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            label = "timer_container_color"
        )
        val borderColor by animateColorAsState(
            targetValue = when {
                timerState.isFinished -> MaterialTheme.colorScheme.error
                timerState.isRunning -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            },
            label = "timer_border_color"
        )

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
            targetState = timerState.isExpanded,
            transitionSpec = {
                fadeIn(spring()) togetherWith fadeOut(spring())
            },
            modifier = dragModifier.testTag("baking_timer_overlay"),
            label = "timer_expand_collapse"
        ) { expanded ->
            if (!expanded) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = containerColor,
                    border = BorderStroke(1.5.dp, borderColor),
                    shadowElevation = 8.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .alpha(if (timerState.isFinished) pulseAlpha else 1f)
                        .clickable { timerState.isExpanded = true }
                        .testTag("baking_timer_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (timerState.isFinished) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.Timer
                            },
                            contentDescription = "Expand baking timer",
                            tint = if (timerState.isFinished) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val durationText = if (timerState.isFinished) {
                            "Done!"
                        } else {
                            BakingTimerFormatter.formatDuration(timerState.remainingSeconds)
                        }
                        Text(
                            text = if (!timerState.activeLabel.isNullOrBlank() && !timerState.isFinished) {
                                "${timerState.activeLabel!!.take(14)} • $durationText"
                            } else {
                                durationText
                            },
                            style = MonoMeasurementStyle.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (timerState.isFinished) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { timerState.startOrPause() },
                            modifier = Modifier.testTag("baking_timer_pill_play_pause")
                        ) {
                            Icon(
                                imageVector = when {
                                    timerState.isFinished -> Icons.Rounded.Refresh
                                    timerState.isRunning -> Icons.Rounded.Pause
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = when {
                                    timerState.isFinished -> "Reset baking timer"
                                    timerState.isRunning -> "Pause baking timer"
                                    else -> "Start baking timer"
                                },
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = containerColor,
                    border = BorderStroke(1.5.dp, borderColor),
                    shadowElevation = 10.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(min = 276.dp, max = 330.dp)
                        .heightIn(max = availableHeightDp)
                        .testTag("baking_timer_card")
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Header row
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
                                    contentDescription = "Drag to move timer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Icon(
                                    imageVector = if (timerState.isFinished) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.Timer
                                    },
                                    contentDescription = null,
                                    tint = if (timerState.isFinished) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = if (timerState.isFinished) "Time's Up!" else "Baking Timer",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (timerState.isFinished) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (!timerState.activeLabel.isNullOrBlank()) {
                                        Text(
                                            text = timerState.activeLabel!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { timerState.isExpanded = false },
                                    modifier = Modifier.testTag("baking_timer_minimize_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Minimize baking timer",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        timerState.dismissAlarm()
                                        onClose()
                                    },
                                    modifier = Modifier.testTag("baking_timer_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Turn off baking timer",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Countdown display
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = BakingTimerFormatter.formatDuration(timerState.remainingSeconds),
                                style = MonoMeasurementStyle.copy(
                                    fontSize = 36.sp,
                                    lineHeight = 40.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (timerState.isFinished) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier
                                    .alpha(if (timerState.isFinished) pulseAlpha else 1f)
                                    .testTag("baking_timer_display")
                            )

                            LinearProgressIndicator(
                                progress = { if (timerState.isFinished) 0f else timerState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp),
                                color = if (timerState.isFinished) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        if (timerState.isFinished) {
                            Button(
                                onClick = { timerState.dismissAlarm() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("baking_timer_dismiss_alarm_button")
                            ) {
                                Text("Dismiss Alarm")
                            }
                        } else {
                            if (!timerState.isRunning) {
                                // Saved Timers dropdown menu
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { showSavedMenu = true },
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("baking_timer_saved_dropdown_button")
                                    ) {
                                        Text(
                                            text = timerState.activeLabel ?: "Saved Timers (${savedTimers.size})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = "Open saved timers"
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSavedMenu,
                                        onDismissRequest = { showSavedMenu = false },
                                        modifier = Modifier.heightIn(max = 280.dp)
                                    ) {
                                        if (savedTimers.isEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "No saved timers yet. Set a time and tap Save.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                onClick = { showSavedMenu = false },
                                                enabled = false
                                            )
                                        } else {
                                            savedTimers.forEach { saved ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = saved.name,
                                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                                        fontWeight = if (saved.name == timerState.activeLabel) {
                                                                            FontWeight.Bold
                                                                        } else {
                                                                            FontWeight.Normal
                                                                        }
                                                                    ),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = BakingTimerFormatter.formatDuration(saved.durationSeconds),
                                                                    style = MonoMeasurementStyle,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    if (timerState.activeLabel == saved.name) {
                                                                        timerState.activeLabel = null
                                                                    }
                                                                    onDeleteSavedTimer(saved.id)
                                                                }
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                                    contentDescription = "Delete ${saved.name}",
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        timerState.setDurationSeconds(saved.durationSeconds, label = saved.name)
                                                        syncInputsFromSeconds(saved.durationSeconds)
                                                        showSavedMenu = false
                                                    },
                                                    modifier = Modifier.testTag("saved_timer_item_${saved.id}")
                                                )
                                            }
                                        }
                                    }
                                }

                                // Programmable Hours / Minutes / Seconds inputs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = hoursInput,
                                        onValueChange = { hoursInput = it.filter { c -> c.isDigit() }.take(2) },
                                        singleLine = true,
                                        label = { Text("Hr") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = MonoMeasurementStyle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("baking_timer_hours_input")
                                    )
                                    OutlinedTextField(
                                        value = minutesInput,
                                        onValueChange = { minutesInput = it.filter { c -> c.isDigit() }.take(3) },
                                        singleLine = true,
                                        label = { Text("Min") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = MonoMeasurementStyle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("baking_timer_minutes_input")
                                    )
                                    OutlinedTextField(
                                        value = secondsInput,
                                        onValueChange = { secondsInput = it.filter { c -> c.isDigit() }.take(2) },
                                        singleLine = true,
                                        label = { Text("Sec") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = MonoMeasurementStyle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("baking_timer_seconds_input")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { applyProgrammedTime(clearLabel = true) },
                                        enabled = parsedInputSeconds() > 0,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("baking_timer_set_button")
                                    ) {
                                        Text("Set")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val secs = parsedInputSeconds()
                                            if (secs > 0) {
                                                applyProgrammedTime(clearLabel = false)
                                                saveNameDraft = timerState.activeLabel.orEmpty()
                                                showSaveDialog = true
                                            }
                                        },
                                        enabled = parsedInputSeconds() > 0,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("baking_timer_save_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save")
                                    }
                                }
                            }

                            // Primary action controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (!timerState.isRunning) {
                                            val programmed = parsedInputSeconds()
                                            if (programmed > 0 && programmed != timerState.totalSeconds) {
                                                timerState.setDurationSeconds(programmed, label = null)
                                                syncInputsFromSeconds(programmed)
                                            }
                                        }
                                        timerState.startOrPause()
                                    },
                                    enabled = timerState.isRunning || timerState.remainingSeconds > 0 || parsedInputSeconds() > 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("baking_timer_start_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (timerState.isRunning) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (timerState.isRunning) "Pause" else "Start")
                                }

                                OutlinedButton(
                                    onClick = {
                                        timerState.reset()
                                        syncInputsFromSeconds(timerState.remainingSeconds)
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("baking_timer_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Reset baking timer",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        val durationToSave = parsedInputSeconds().coerceAtLeast(timerState.totalSeconds)
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Duration: ${BakingTimerFormatter.formatDuration(durationToSave)}",
                        style = MonoMeasurementStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = saveNameDraft,
                        onValueChange = { saveNameDraft = it.take(40) },
                        singleLine = true,
                        label = { Text("Timer Name") },
                        placeholder = { Text("e.g., First Rise (Bread)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_timer_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = saveNameDraft.trim()
                        if (trimmed.isNotEmpty() && durationToSave > 0) {
                            val newTimer = SavedBakingTimer(
                                id = UUID.randomUUID().toString(),
                                name = trimmed,
                                durationSeconds = durationToSave
                            )
                            onSaveTimer(newTimer)
                            timerState.setDurationSeconds(durationToSave, label = trimmed)
                            syncInputsFromSeconds(durationToSave)
                            showSaveDialog = false
                        }
                    },
                    enabled = saveNameDraft.trim().isNotEmpty() && durationToSave > 0,
                    modifier = Modifier.testTag("save_timer_confirm_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("save_timer_dialog")
        )
    }
}
