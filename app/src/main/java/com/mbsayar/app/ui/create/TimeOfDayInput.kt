package com.mbsayar.app.ui.create

data class TimeOfDay(val hour: Int, val minute: Int)

fun parseTimeOfDay(hourText: String, minuteText: String): TimeOfDay? {
    val hour = hourText.toIntOrNull() ?: return null
    val minute = minuteText.toIntOrNull() ?: return null
    return TimeOfDay(hour, minute).takeIf { hour in 0..23 && minute in 0..59 }
}
