package com.mbsayar.app.ui.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import com.mbsayar.app.domain.Measurement
import com.mbsayar.app.domain.MeasurementState
import com.mbsayar.app.domain.stateAt
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementListScreen(
    viewModel: MeasurementListViewModel,
    onAddClick: () -> Unit,
    onMeasurementClick: (Long) -> Unit,
    onAboutClick: () -> Unit
) {
    val measurements by viewModel.measurements.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.list_title)) },
                actions = {
                    IconButton(onClick = onAboutClick) {
                        Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.about_title))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.list_add_measurement))
            }
        }
    ) { padding ->
        if (measurements.isEmpty()) {
            Column(Modifier.padding(padding).fillMaxSize()) {
                Text(stringResource(R.string.list_empty), modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(measurements) { measurement ->
                    MeasurementCard(measurement, onClick = { onMeasurementClick(measurement.id) })
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun MeasurementCard(measurement: Measurement, onClick: () -> Unit) {
    val state = measurement.stateAt(System.currentTimeMillis())
    val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    Card(onClick = onClick, modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("${df.format(Date(measurement.startTime))} → ${df.format(Date(measurement.endTime))}")
            Text(stateLabel(state))
        }
    }
}

@Composable
private fun stateLabel(state: MeasurementState): String = when (state) {
    MeasurementState.SCHEDULED -> stringResource(R.string.state_scheduled)
    MeasurementState.ACTIVE -> stringResource(R.string.state_active)
    MeasurementState.READY_TO_CALCULATE -> stringResource(R.string.state_ready_to_calculate)
    MeasurementState.CALCULATED -> stringResource(R.string.state_calculated)
}
