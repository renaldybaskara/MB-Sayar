package com.mbsayar.app.ui.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mbsayar.app.data.MeasurementRepository
import kotlinx.coroutines.launch

class CreateMeasurementViewModel(private val repository: MeasurementRepository) : ViewModel() {

    sealed interface SaveResult {
        data object Success : SaveResult
        data class Invalid(val message: String) : SaveResult
    }

    fun save(startTime: Long, endTime: Long, onResult: (SaveResult) -> Unit) {
        if (endTime <= startTime) {
            onResult(SaveResult.Invalid("End time must be later than start time."))
            return
        }
        viewModelScope.launch {
            repository.create(startTime, endTime)
            onResult(SaveResult.Success)
        }
    }
}
