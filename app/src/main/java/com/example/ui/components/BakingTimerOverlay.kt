package com.example.ui.components

import android.media.Ringtone
import android.media.RingtoneManager
import android.os.SystemClock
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoMeasurementStyle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

object BakingTimerFormatter {
    const val DEFAULT_DURATION_SECONDS = 15 * 60
    const val MAX_DURATION_SECONDS = 12 * 60 * 60

    fun formatDuration(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    fun clampDuration(seconds: Int): Int = seconds.coerceIn(0, MAX_DURATION_SECONDS)
}

@Stable
class BakingTimerState(
    initialSeconds: Int = BakingTimerFormatter.DEFAULT_DURATION_SECONDS
) {
    var totalSeconds by mutableIntStateOf(initialSeconds)
        private set
    var remainingSeconds by mutableIntStateOf(initialSeconds)
        private set
    var isRunning by mutableStateOf(false)
        private set
    var isFinished by mutableStateOf(false)
        private set
    var isExpanded by mutableStateOf(true)
    var endElapsedRealtimeMs by mutableLongStateOf(0L)
        private set

    val progress: Float
        get() = if (totalSeconds > 0) {
            (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun setPresetMinutes(minutes: Int) {
        val secs = BakingTimerFormatter.clampDuration(minutes * 60)
        isRunning = false
        isFinished = false
        totalSeconds = secs
        remainingSeconds = secs
        endElapsedRealtimeMs = 0L
    }

    fun adjustSeconds(deltaSeconds: Int) {
        if (isFinished) {
            isFinished = false
            remainingSeconds = 0
            totalSeconds = 0
        }
        val newRemaining = BakingTimerFormatter.clampDuration(remainingSeconds + deltaSeconds)
        if (isRunning) {
            remainingSeconds = newRemaining
            totalSeconds = maxOf(totalSeconds, newRemaining)
            endElapsedRealtimeMs = SystemClock.elapsedRealtime() + newRemaining * 1000L
            if (newRemaining == 0) {
                isRunning = false
                isFinished = true
            }
        } else {
            remainingSeconds = newRemaining
            totalSeconds = newRemaining
        }
    }

    fun startOrPause() {
        if (isFinished) {
            reset()
            return
        }
        if (isRunning) {
            syncRemainingFromClock()
            isRunning = false
            endElapsedRealtimeMs = 0L
        } else if (remainingSeconds > 0) {
            isRunning = true
            isFinished = false
            endElapsedRealtimeMs = SystemClock.elapsedRealtime() + remainingSeconds * 1000L
        }
    }

    fun reset() {
        isRunning = false
        isFinished = false
        remainingSeconds = totalSeconds.takeIf { it > 0 } ?: BakingTimerFormatter.DEFAULT_DURATION_SECONDS
        if (totalSeconds <= 0) totalSeconds = remainingSeconds
        endElapsedRealtimeMs = 0L
    }

    fun dismissAlarm() {
        isFinished = false
        isRunning = false
        remainingSeconds = totalSeconds.takeIf { it > 0 } ?: BakingTimerFormatter.DEFAULT_DURATION_SECONDS
        endElapsedRealtimeMs = 0L
    }

    fun syncRemainingFromClock(nowElapsedMs: Long = SystemClock.elapsedRealtime()) {
        if (!isRunning) return
        val remainingMs = (endElapsedRealtimeMs - nowElapsedMs).coerceAtLeast(0L)
        val secs = ((remainingMs + 999L) / 1000L).toInt()
        remainingSeconds = secs
        if (remainingMs <= 0L) {
            isRunning = false
            isFinished = true
            isExpanded = true
            endElapsedRealtimeMs = 0L
        }
    }
}

@Composable
fun rememberBakingTimerState(): BakingTimerState = remember { BakingTimerState() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BakingTimerOverlay(
    timerState: BakingTimerState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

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
            .padding(12.dp)
    ) {
        val parentWidthPx = with(density) { maxWidth.toPx() }
        val parentHeightPx = with(density) { maxHeight.toPx() }
        var cardSize by remember { mutableStateOf(IntSize.Zero) }
        var offsetX by remember { mutableStateOf(0f) }
        var offsetY by remember { mutableStateOf(0f) }
        var hasUserDragged by remember { mutableStateOf(false) }

        // Keep overlay clamped safely inside the screen on collapse/expand/rotation
        val maxOffsetX = (parentWidthPx - cardSize.width).coerceAtLeast(0f)
        val maxOffsetY = (parentHeightPx - cardSize.height).coerceAtLeast(0f)

        LaunchedEffect(parentWidthPx, parentHeightPx, cardSize) {
            if (cardSize.width > 0 && cardSize.height > 0) {
                if (!hasUserDragged) {
                    // Default position: bottom-right clear of top header & recipe photo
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
            targetValue = when {
                timerState.isFinished -> MaterialTheme.colorScheme.errorContainer
                timerState.isRunning -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surface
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
                // Collapsed draggable pill hovering cleanly on top of the recipe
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
                        Text(
                            text = if (timerState.isFinished) {
                                "Done!"
                            } else {
                                BakingTimerFormatter.formatDuration(timerState.remainingSeconds)
                            },
                            style = MonoMeasurementStyle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (timerState.isFinished) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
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
                // Expanded floating Baking Timer Card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = containerColor,
                    border = BorderStroke(1.5.dp, borderColor),
                    shadowElevation = 10.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(min = 260.dp, max = 310.dp)
                        .testTag("baking_timer_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Header row with drag indicator, minimize & close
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
                                Text(
                                    text = if (timerState.isFinished) "Time's Up!" else "Baking Timer",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (timerState.isFinished) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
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
                            // Quick fine adjustments
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(
                                    "-5m" to -300,
                                    "-1m" to -60,
                                    "+1m" to 60,
                                    "+5m" to 300
                                ).forEach { (label, delta) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { timerState.adjustSeconds(delta) },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            // Baking presets
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(5, 10, 15, 30, 45, 60).forEach { mins ->
                                    FilterChip(
                                        selected = !timerState.isRunning && timerState.totalSeconds == mins * 60 && timerState.remainingSeconds == mins * 60,
                                        onClick = { timerState.setPresetMinutes(mins) },
                                        label = {
                                            Text(
                                                text = if (mins == 60) "1h" else "${mins}m",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }

                            // Primary action controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { timerState.startOrPause() },
                                    enabled = timerState.remainingSeconds > 0 || timerState.isRunning,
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
                                    onClick = { timerState.reset() },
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
}
