package com.mbsayar.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mbsayar.app.data.CalculationResult
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.domain.Measurement
import com.mbsayar.app.domain.UsageResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Idle : DetailUiState
    data object Loading : DetailUiState
    data class Calculated(val result: UsageResult) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

class MeasurementDetailViewModel(
    private val measurementId: Long,
    private val repository: MeasurementRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Idle)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private val _measurement = MutableStateFlow<Measurement?>(null)
    val measurement: StateFlow<Measurement?> = _measurement.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAll().collect { list ->
                _measurement.value = list.find { it.id == measurementId }
                _measurement.value?.result?.let { _uiState.value = DetailUiState.Calculated(it) }
            }
        }
    }

    fun calculate() {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            when (val result = repository.calculate(measurementId)) {
                is CalculationResult.Success -> _uiState.value = DetailUiState.Calculated(result.result)
                is CalculationResult.PeriodNotFinished ->
                    _uiState.value = DetailUiState.Error("Measurement period has not finished yet.")
                is CalculationResult.PermissionMissing ->
                    _uiState.value = DetailUiState.Error("Usage Access permission is required.")
                is CalculationResult.StatsUnavailable ->
                    _uiState.value = DetailUiState.Error("Network usage data is unavailable for this period.")
                is CalculationResult.Failed ->
                    _uiState.value = DetailUiState.Error("Unable to calculate network usage. Please try again.")
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.delete(measurementId)
            onDeleted()
        }
    }
}
