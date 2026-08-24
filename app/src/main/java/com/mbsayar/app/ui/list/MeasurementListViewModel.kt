package com.mbsayar.app.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.domain.Measurement
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MeasurementListViewModel(repository: MeasurementRepository) : ViewModel() {
    val measurements: StateFlow<List<Measurement>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
