package com.mbsayar.app.ui.list

import com.mbsayar.app.domain.MeasurementState

enum class MeasurementStatusPresentation {
    INACTIVE,
    ON_PROGRESS,
    READY_TO_CALCULATE,
    DONE_CALCULATING
}

fun MeasurementState.toPresentation(): MeasurementStatusPresentation = when (this) {
    MeasurementState.SCHEDULED -> MeasurementStatusPresentation.INACTIVE
    MeasurementState.ACTIVE -> MeasurementStatusPresentation.ON_PROGRESS
    MeasurementState.READY_TO_CALCULATE -> MeasurementStatusPresentation.READY_TO_CALCULATE
    MeasurementState.CALCULATED -> MeasurementStatusPresentation.DONE_CALCULATING
}
