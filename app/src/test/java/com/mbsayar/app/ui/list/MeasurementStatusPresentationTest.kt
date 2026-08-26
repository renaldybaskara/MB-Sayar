package com.mbsayar.app.ui.list

import com.mbsayar.app.domain.MeasurementState
import org.junit.Assert.assertEquals
import org.junit.Test

class MeasurementStatusPresentationTest {

    @Test
    fun mapsEveryDerivedStateToItsListPresentation() {
        assertEquals(MeasurementStatusPresentation.INACTIVE, MeasurementState.SCHEDULED.toPresentation())
        assertEquals(MeasurementStatusPresentation.ON_PROGRESS, MeasurementState.ACTIVE.toPresentation())
        assertEquals(
            MeasurementStatusPresentation.READY_TO_CALCULATE,
            MeasurementState.READY_TO_CALCULATE.toPresentation()
        )
        assertEquals(MeasurementStatusPresentation.DONE_CALCULATING, MeasurementState.CALCULATED.toPresentation())
    }
}
