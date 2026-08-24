package com.mbsayar.app.ui.create

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMeasurementScreen(
    viewModel: CreateMeasurementViewModel,
    onSaved: () -> Unit
) {
    val startDateState = rememberDatePickerState()
    val startTimeState = rememberTimePickerState()
    val endDateState = rememberDatePickerState()
    val endTimeState = rememberTimePickerState()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.create_title)) }) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(stringResource(R.string.create_start_date))
            DatePicker(state = startDateState)
            Text(stringResource(R.string.create_start_time))
            TimePicker(state = startTimeState)
            Text(stringResource(R.string.create_end_date))
            DatePicker(state = endDateState)
            Text(stringResource(R.string.create_end_time))
            TimePicker(state = endTimeState)

            errorMessage?.let { Text(it) }

            Button(onClick = {
                val start = toEpochMillis(startDateState, startTimeState)
                val end = toEpochMillis(endDateState, endTimeState)
                viewModel.save(start, end) { result ->
                    when (result) {
                        is CreateMeasurementViewModel.SaveResult.Success -> onSaved()
                        is CreateMeasurementViewModel.SaveResult.Invalid -> errorMessage = result.message
                    }
                }
            }) {
                Text(stringResource(R.string.create_save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun toEpochMillis(dateState: DatePickerState, timeState: TimePickerState): Long {
    val calendar = Calendar.getInstance()
    dateState.selectedDateMillis?.let { calendar.timeInMillis = it }
    calendar.set(Calendar.HOUR_OF_DAY, timeState.hour)
    calendar.set(Calendar.MINUTE, timeState.minute)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}
