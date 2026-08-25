package com.mbsayar.app.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import com.mbsayar.app.data.UsagePermission
import com.mbsayar.app.domain.MeasurementState
import com.mbsayar.app.domain.stateAt
import com.mbsayar.app.ui.formatBytes
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementDetailScreen(
    viewModel: MeasurementDetailViewModel,
    onDeleted: () -> Unit
) {
    val context = LocalContext.current
    val measurement by viewModel.measurement.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.detail_title)) }) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            measurement?.let { m ->
                Text("${df.format(Date(m.startTime))} → ${df.format(Date(m.endTime))}")

                val state = m.stateAt(System.currentTimeMillis())
                val currentUiState = uiState
                when (currentUiState) {
                    is DetailUiState.Loading -> {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.detail_calculating))
                    }
                    is DetailUiState.Error -> {
                        Text(currentUiState.message)
                        if (currentUiState.message == stringResource(R.string.detail_permission_missing) ||
                            !UsagePermission.isGranted(context)
                        ) {
                            Button(onClick = { context.startActivity(UsagePermission.settingsIntent()) }) {
                                Text(stringResource(R.string.detail_grant_permission))
                            }
                        } else if (state == MeasurementState.READY_TO_CALCULATE) {
                            Button(onClick = { viewModel.calculate() }) {
                                Text(stringResource(R.string.detail_calculate))
                            }
                        }
                    }
                    is DetailUiState.Calculated -> {
                        val result = currentUiState.result
                        Text("${stringResource(R.string.detail_mobile_download)}: ${formatBytes(context, result.mobileRxBytes)}")
                        Text("${stringResource(R.string.detail_mobile_upload)}: ${formatBytes(context, result.mobileTxBytes)}")
                        Text("${stringResource(R.string.detail_wifi_download)}: ${formatBytes(context, result.wifiRxBytes)}")
                        Text("${stringResource(R.string.detail_wifi_upload)}: ${formatBytes(context, result.wifiTxBytes)}")
                        Text(
                            stringResource(
                                R.string.detail_covered_window_caveat,
                                df.format(Date(result.coveredStartTime)),
                                df.format(Date(result.coveredEndTime)),
                                df.format(Date(m.startTime)),
                                df.format(Date(m.endTime))
                            )
                        )
                    }
                    is DetailUiState.Idle -> {
                        if (state == MeasurementState.READY_TO_CALCULATE) {
                            Button(onClick = { viewModel.calculate() }) {
                                Text(stringResource(R.string.detail_calculate))
                            }
                        }
                    }
                }

                Button(onClick = { showDeleteConfirm = true }) {
                    Text(stringResource(R.string.detail_delete))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.detail_delete_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete(onDeleted)
                }) { Text(stringResource(R.string.detail_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
