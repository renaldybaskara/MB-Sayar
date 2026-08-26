package com.mbsayar.app.ui.create

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMeasurementScreen(
    viewModel: CreateMeasurementViewModel,
    onSaved: () -> Unit
) {
    val now = remember { Calendar.getInstance() }
    var startDateMillis by remember { mutableLongStateOf(startOfDay(now)) }
    var startHour by remember { mutableStateOf(now.get(Calendar.HOUR_OF_DAY)) }
    var startMinute by remember { mutableStateOf(now.get(Calendar.MINUTE)) }
    var endDateMillis by remember { mutableLongStateOf(startOfDay(now)) }
    var endHour by remember { mutableStateOf(now.get(Calendar.HOUR_OF_DAY)) }
    var endMinute by remember { mutableStateOf(now.get(Calendar.MINUTE)) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun clearError() { errorMessage = null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_title), style = MaterialTheme.typography.headlineSmall) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            PeriodSection(
                title = stringResource(R.string.create_start_section),
                hour = startHour,
                minute = startMinute,
                dateMillis = startDateMillis,
                onHourChange = { startHour = it; clearError() },
                onMinuteChange = { startMinute = it; clearError() },
                onDateChange = { startDateMillis = it; clearError() }
            )
            Spacer(Modifier.height(16.dp))
            PeriodSection(
                title = stringResource(R.string.create_end_section),
                hour = endHour,
                minute = endMinute,
                dateMillis = endDateMillis,
                onHourChange = { endHour = it; clearError() },
                onMinuteChange = { endMinute = it; clearError() },
                onDateChange = { endDateMillis = it; clearError() }
            )
            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    viewModel.save(
                        combine(startDateMillis, startHour, startMinute),
                        combine(endDateMillis, endHour, endMinute)
                    ) { result ->
                        when (result) {
                            is CreateMeasurementViewModel.SaveResult.Success -> onSaved()
                            is CreateMeasurementViewModel.SaveResult.Invalid -> errorMessage = result.message
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(stringResource(R.string.create_save))
            }
        }
    }
}

@Composable
private fun PeriodSection(
    title: String,
    hour: Int,
    minute: Int,
    dateMillis: Long,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onDateChange: (Long) -> Unit
) {
    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(8.dp))
            WheelTimePicker(
                hour = hour,
                minute = minute,
                onHourChange = onHourChange,
                onMinuteChange = onMinuteChange,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            DateSummaryRow(dateMillis = dateMillis, onDateSelected = onDateChange)
        }
    }
}

private fun startOfDay(reference: Calendar): Long {
    return (reference.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun combine(dateMillis: Long, hour: Int, minute: Int): Long {
    return Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
