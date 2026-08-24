package com.mbsayar.app.domain

enum class MeasurementState {
    SCHEDULED,
    ACTIVE,
    READY_TO_CALCULATE,
    CALCULATED
}

fun Measurement.stateAt(now: Long): MeasurementState = when {
    result != null -> MeasurementState.CALCULATED
    now >= endTime -> MeasurementState.READY_TO_CALCULATE
    now >= startTime -> MeasurementState.ACTIVE
    else -> MeasurementState.SCHEDULED
}
