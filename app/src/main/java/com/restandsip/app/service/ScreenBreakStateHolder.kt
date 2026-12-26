package com.restandsip.app.service

import com.restandsip.app.domain.model.ScreenBreakState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process state bridge between [ScreenBreakMonitorService] and the Compose UI.
 */
object ScreenBreakStateHolder {
    private val _state = MutableStateFlow(ScreenBreakState())
    val state: StateFlow<ScreenBreakState> = _state.asStateFlow()

    fun update(newState: ScreenBreakState) {
        _state.value = newState
    }

    fun reset(isMonitoring: Boolean = false, targetMinutes: Int = 30, isScreenOn: Boolean = true) {
        _state.value = ScreenBreakState(
            isMonitoring = isMonitoring,
            isScreenOn = isScreenOn,
            elapsedSeconds = 0L,
            targetSeconds = targetMinutes * 60L,
            isBreakDue = false
        )
    }
}
