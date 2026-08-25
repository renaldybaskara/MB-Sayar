package com.mbsayar.app.ui.create

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeOfDayInputTest {

    @Test
    fun parsesZeroPadded24HourTime() {
        assertEquals(TimeOfDay(6, 5), parseTimeOfDay("06", "05"))
    }

    @Test
    fun rejectsValuesOutsideA24HourClock() {
        assertNull(parseTimeOfDay("24", "00"))
        assertNull(parseTimeOfDay("10", "60"))
        assertNull(parseTimeOfDay("", "05"))
        assertNull(parseTimeOfDay("ab", "05"))
    }

    @Test
    fun trimsDirectInputAndAcceptsOneDigitFields() {
        assertEquals(TimeOfDay(6, 5), parseTimeOfDay(" 6 ", "5 "))
    }
}
