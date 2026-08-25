package com.mbsayar.app.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import com.mbsayar.app.data.UsagePermission
import com.mbsayar.app.domain.MeasurementState
import com.mbsayar.app.domain.UsageResult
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
    val dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.detail_title), style = MaterialTheme.typography.headlineSmall) }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            measurement?.let { measurementValue ->
                val state = measurementValue.stateAt(System.currentTimeMillis())
                SummaryCard(
                    period = "${dateFormat.format(Date(measurementValue.startTime))} → ${dateFormat.format(Date(measurementValue.endTime))}",
                    status = statusLabel(state)
                )
                Spacer(Modifier.height(16.dp))

                when (val current = uiState) {
                    DetailUiState.Loading -> LoadingContent()
                    is DetailUiState.Error -> ErrorContent(
                        message = current.message,
                        showPermissionAction = current.message == stringResource(R.string.detail_permission_missing) || !UsagePermission.isGranted(context),
                        showCalculateAction = state == MeasurementState.READY_TO_CALCULATE,
                        onPermission = { context.startActivity(UsagePermission.settingsIntent()) },
                        onCalculate = viewModel::calculate
                    )
                    is DetailUiState.Calculated -> ResultContent(
                        result = current.result,
                        dateFormat = dateFormat,
                        requestedStart = measurementValue.startTime,
                        requestedEnd = measurementValue.endTime
                    )
                    DetailUiState.Idle -> if (state == MeasurementState.READY_TO_CALCULATE) {
                        CalculateButton(viewModel::calculate)
                    }
                }

                Spacer(Modifier.height(32.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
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

@Composable
private fun SummaryCard(period: String, status: String) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.detail_period), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(period, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(status, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.padding(horizontal = 8.dp))
        Text(stringResource(R.string.detail_calculating))
    }
}

@Composable
private fun ErrorContent(
    message: String,
    showPermissionAction: Boolean,
    showCalculateAction: Boolean,
    onPermission: () -> Unit,
    onCalculate: () -> Unit
) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(12.dp))
    when {
        showPermissionAction -> Button(onClick = onPermission, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.detail_grant_permission))
        }
        showCalculateAction -> CalculateButton(onCalculate)
    }
}

@Composable
private fun CalculateButton(onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
        Text(stringResource(R.string.detail_calculate))
    }
}

@Composable
private fun ResultContent(
    result: UsageResult,
    dateFormat: DateFormat,
    requestedStart: Long,
    requestedEnd: Long
) {
    UsageSummaryCard(
        title = stringResource(R.string.detail_mobile_usage),
        total = formatBytes(LocalContext.current, result.mobileRxBytes + result.mobileTxBytes),
        download = formatBytes(LocalContext.current, result.mobileRxBytes),
        upload = formatBytes(LocalContext.current, result.mobileTxBytes)
    )
    Spacer(Modifier.height(12.dp))
    UsageSummaryCard(
        title = stringResource(R.string.detail_wifi_usage),
        total = formatBytes(LocalContext.current, result.wifiRxBytes + result.wifiTxBytes),
        download = formatBytes(LocalContext.current, result.wifiRxBytes),
        upload = formatBytes(LocalContext.current, result.wifiTxBytes)
    )
    Spacer(Modifier.height(12.dp))
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            stringResource(
                R.string.detail_covered_window_caveat,
                dateFormat.format(Date(result.coveredStartTime)),
                dateFormat.format(Date(result.coveredEndTime)),
                dateFormat.format(Date(requestedStart)),
                dateFormat.format(Date(requestedEnd))
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun UsageSummaryCard(title: String, total: String, download: String, upload: String) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text(total, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            UsageRow(stringResource(R.string.detail_download), download)
            UsageRow(stringResource(R.string.detail_upload), upload)
        }
    }
}

@Composable
private fun UsageRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun statusLabel(state: MeasurementState): String = when (state) {
    MeasurementState.SCHEDULED -> stringResource(R.string.state_scheduled)
    MeasurementState.ACTIVE -> stringResource(R.string.state_active)
    MeasurementState.READY_TO_CALCULATE -> stringResource(R.string.state_ready_to_calculate)
    MeasurementState.CALCULATED -> stringResource(R.string.state_calculated)
}
