package com.aglakadam.app.core.scanning

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanFlowUiState(
    val isCheckingPaper: Boolean = false,
    val isReadingForm: Boolean = false,
    val autoReadCountdownSeconds: Int? = null,
    val countdownDismissedForSession: Boolean = false
)

/**
 * Pure coroutine-driven coordinator for Stage 2 scan progression:
 * - Tracks OCR checking progress ("Checking your paper...")
 * - Runs a cancellable single-page countdown when Cloud AI is enabled
 * - Tracks AI reading state ("Reading your form...") and clean cancellation
 */
class ScanFlowCoordinator(
    private val countdownStartSeconds: Int = 3,
    private val stepDelayMillis: Long = 1_000L
) {
    private val _state = MutableStateFlow(ScanFlowUiState())
    val state: StateFlow<ScanFlowUiState> = _state.asStateFlow()

    private var countdownJob: Job? = null

    fun resetForNewSession() {
        countdownJob?.cancel()
        countdownJob = null
        _state.value = ScanFlowUiState()
    }

    fun onCheckingStarted() {
        countdownJob?.cancel()
        countdownJob = null
        _state.update {
            it.copy(
                isCheckingPaper = true,
                autoReadCountdownSeconds = null
            )
        }
    }

    fun onCheckingFailed() {
        _state.update {
            it.copy(
                isCheckingPaper = false,
                autoReadCountdownSeconds = null
            )
        }
    }

    fun onCheckingFinished(
        scope: CoroutineScope,
        scanState: ScanSessionState,
        aiAllowed: Boolean,
        onCountdownStarted: () -> Unit = {},
        onAutoStartReading: () -> Unit
    ) {
        _state.update { it.copy(isCheckingPaper = false) }
        maybeStartSinglePageCountdown(
            scope = scope,
            scanState = scanState,
            aiAllowed = aiAllowed,
            onCountdownStarted = onCountdownStarted,
            onAutoStartReading = onAutoStartReading
        )
    }

    fun onConfirmBlankConfirmed(
        scope: CoroutineScope,
        scanState: ScanSessionState,
        aiAllowed: Boolean,
        onCountdownStarted: () -> Unit = {},
        onAutoStartReading: () -> Unit
    ) {
        maybeStartSinglePageCountdown(
            scope = scope,
            scanState = scanState,
            aiAllowed = aiAllowed,
            onCountdownStarted = onCountdownStarted,
            onAutoStartReading = onAutoStartReading
        )
    }

    fun cancelCountdown(dismissForSession: Boolean = true) {
        countdownJob?.cancel()
        countdownJob = null
        _state.update {
            it.copy(
                autoReadCountdownSeconds = null,
                countdownDismissedForSession = it.countdownDismissedForSession || dismissForSession
            )
        }
    }

    fun onReadingStarted() {
        countdownJob?.cancel()
        countdownJob = null
        _state.update {
            it.copy(
                isCheckingPaper = false,
                isReadingForm = true,
                autoReadCountdownSeconds = null
            )
        }
    }

    fun onReadingFinished() {
        _state.update {
            it.copy(
                isReadingForm = false,
                autoReadCountdownSeconds = null
            )
        }
    }

    fun cancelReading() {
        countdownJob?.cancel()
        countdownJob = null
        _state.update {
            it.copy(
                isReadingForm = false,
                autoReadCountdownSeconds = null,
                countdownDismissedForSession = true
            )
        }
    }

    private fun maybeStartSinglePageCountdown(
        scope: CoroutineScope,
        scanState: ScanSessionState,
        aiAllowed: Boolean,
        onCountdownStarted: () -> Unit,
        onAutoStartReading: () -> Unit
    ) {
        val current = _state.value
        val eligible = scanState.pages.size == 1 &&
            scanState.canProceedToReading &&
            aiAllowed &&
            !current.countdownDismissedForSession &&
            !current.isReadingForm &&
            !current.isCheckingPaper

        countdownJob?.cancel()
        countdownJob = null

        if (!eligible) {
            _state.update { it.copy(autoReadCountdownSeconds = null) }
            return
        }

        countdownJob = scope.launch {
            try {
                onCountdownStarted()
                for (sec in countdownStartSeconds downTo 1) {
                    _state.update { it.copy(autoReadCountdownSeconds = sec) }
                    delay(stepDelayMillis)
                }
                _state.update { it.copy(autoReadCountdownSeconds = null) }
                onAutoStartReading()
            } catch (cancel: CancellationException) {
                throw cancel
            }
        }
    }
}
