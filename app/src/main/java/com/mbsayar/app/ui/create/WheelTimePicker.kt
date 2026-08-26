package com.mbsayar.app.ui.create

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mbsayar.app.R
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.math.abs

@Composable
private fun WheelColumn(
    range: IntRange,
    selected: Int,
    onSelectedChange: (Int) -> Unit,
    onEditRequested: () -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 52.dp
) {
    val values = remember(range) { range.toList() }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = values.indexOf(selected).coerceAtLeast(0)
    )
    val centerIndex by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - center)
            }?.index ?: values.indexOf(selected).coerceAtLeast(0)
        }
    }

    LaunchedEffect(listState, selected) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                values.getOrNull(centerIndex)?.let { candidate ->
                    if (candidate != selected) onSelectedChange(candidate)
                }
            }
    }

    Box(
        modifier = modifier.height(itemHeight * 3),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(vertical = itemHeight),
            modifier = Modifier.height(itemHeight * 3)
        ) {
            itemsIndexed(values) { index, value ->
                val centered = index == centerIndex
                Text(
                    text = value.toString().padStart(2, '0'),
                    modifier = Modifier
                        .height(itemHeight)
                        .width(84.dp)
                        .clickable { if (centered) onEditRequested() },
                    textAlign = TextAlign.Center,
                    style = if (centered) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineSmall,
                    fontWeight = if (centered) FontWeight.Normal else FontWeight.Normal,
                    color = if (centered) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    }
                )
            }
        }
    }
}

@Composable
fun WheelTimePicker(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var entryMode by remember { mutableStateOf(false) }
    var hourText by remember(hour, entryMode) { mutableStateOf(hour.toString().padStart(2, '0')) }
    var minuteText by remember(minute, entryMode) { mutableStateOf(minute.toString().padStart(2, '0')) }
    var showInvalidTime by remember { mutableStateOf(false) }

    fun commitManualTime() {
        val parsed = parseTimeOfDay(hourText, minuteText)
        if (parsed == null) {
            showInvalidTime = true
        } else {
            onHourChange(parsed.hour)
            onMinuteChange(parsed.minute)
            showInvalidTime = false
            entryMode = false
        }
    }

    if (entryMode) {
        androidx.compose.foundation.layout.Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.create_enter_time), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { hourText = it.take(2); showInvalidTime = false },
                    label = { Text(stringResource(R.string.create_hour)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(100.dp)
                )
                Text(" : ", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { minuteText = it.take(2); showInvalidTime = false },
                    label = { Text(stringResource(R.string.create_minute)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(100.dp)
                )
            }
            if (showInvalidTime) {
                Text(
                    text = stringResource(R.string.error_invalid_time),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Row(modifier = Modifier.padding(top = 8.dp)) {
                TextButton(onClick = { entryMode = false; showInvalidTime = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(onClick = ::commitManualTime) {
                    Text(stringResource(R.string.action_done))
                }
            }
        }
    } else {
        androidx.compose.foundation.layout.Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheelColumn(0..23, hour, onHourChange, { entryMode = true })
                Text(" : ", style = MaterialTheme.typography.displayLarge)
                WheelColumn(0..59, minute, onMinuteChange, { entryMode = true })
            }
            TextButton(onClick = { entryMode = true }) {
                Text(stringResource(R.string.create_edit_time))
            }
        }
    }
}
