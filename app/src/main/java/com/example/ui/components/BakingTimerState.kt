package com.example.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import java.util.Locale

object BakingTimerFormatter {
    const val DEFAULT_DURATION_SECONDS = 15 * 60
    const val MAX_DURATION_SECONDS = 24 * 60 * 60

    fun formatDuration(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun hmsToSeconds(hours: Int, minutes: Int, seconds: Int): Int {
        val total = hours.coerceAtLeast(0) * 3600L +
            minutes.coerceAtLeast(0) * 60L +
            seconds.coerceAtLeast(0)
        return total.coerceIn(0L, MAX_DURATION_SECONDS.toLong()).toInt()
    }

    fun secondsToHms(totalSeconds: Int): Triple<Int, Int, Int> {
        val clamped = totalSeconds.coerceAtLeast(0)
        return Triple(clamped / 3600, (clamped % 3600) / 60, clamped % 60)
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
    var activeLabel by mutableStateOf<String?>(null)
    var endElapsedRealtimeMs by mutableLongStateOf(0L)
        private set

    val progress: Float
        get() = if (totalSeconds > 0) {
            (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun setDurationSeconds(seconds: Int, label: String? = null) {
        val clamped = BakingTimerFormatter.clampDuration(seconds)
        isRunning = false
        isFinished = false
        totalSeconds = clamped
        remainingSeconds = clamped
        activeLabel = label
        endElapsedRealtimeMs = 0L
    }

    fun setDurationHms(hours: Int, minutes: Int, seconds: Int, label: String? = null) {
        setDurationSeconds(BakingTimerFormatter.hmsToSeconds(hours, minutes, seconds), label = label)
    }

    fun setPresetMinutes(minutes: Int) {
        setDurationSeconds(minutes * 60, label = null)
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
