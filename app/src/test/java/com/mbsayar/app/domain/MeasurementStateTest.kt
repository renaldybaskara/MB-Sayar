package com.mbsayar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MeasurementStateTest {

    private val start = 1_000_000L
    private val end = 2_000_000L

    @Test
    fun `before start time is SCHEDULED`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.SCHEDULED, m.stateAt(now = start - 1))
    }

    @Test
    fun `at exactly start time is ACTIVE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.ACTIVE, m.stateAt(now = start))
    }

    @Test
    fun `between start and end is ACTIVE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.ACTIVE, m.stateAt(now = start + 500_000))
    }

    @Test
    fun `at exactly end time with no result is READY_TO_CALCULATE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.READY_TO_CALCULATE, m.stateAt(now = end))
    }

    @Test
    fun `after end time with no result is READY_TO_CALCULATE`() {
        val m = Measurement(startTime = start, endTime = end, result = null)
        assertEquals(MeasurementState.READY_TO_CALCULATE, m.stateAt(now = end + 999_999_999))
    }

    @Test
    fun `with a result is CALCULATED regardless of now`() {
        val m = Measurement(startTime = start, endTime = end, result = UsageResult(calculatedAt = end + 10))
        assertEquals(MeasurementState.CALCULATED, m.stateAt(now = start - 1))
        assertEquals(MeasurementState.CALCULATED, m.stateAt(now = end + 999_999_999))
    }
}
