package com.example.campusreserve.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Date formatting and parsing helpers for schedule cards (`yyyy-MM-dd` <-> Month/Day/Year)
 * and calendar event integration.
 */
object DateUtils {

    private const val ISO_PATTERN = "yyyy-MM-dd"
    private const val DISPLAY_PATTERN = "dd MMM yyyy"

    /**
     * Parsed components displayed in the left date column of each schedule card.
     */
    data class CardDateParts(
        val monthUpper: String,
        val day: String,
        val year: String
    )

    fun todayIso(): String = formatIso(Date())

    fun offsetDaysIso(daysFromToday: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return formatIso(calendar.time)
    }

    fun formatIso(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)
    }

    fun formatIso(date: Date): String =
        SimpleDateFormat(ISO_PATTERN, Locale.US).format(date)

    fun formatReadableDate(dateIso: String): String {
        val parsed = parseIso(dateIso) ?: return dateIso
        return SimpleDateFormat(DISPLAY_PATTERN, Locale.US).format(parsed)
    }

    fun extractCardDateParts(dateIso: String): CardDateParts {
        val parsed = parseIso(dateIso)
        if (parsed == null) {
            return CardDateParts(monthUpper = "DATE", day = "--", year = "----")
        }
        val month = SimpleDateFormat("MMMM", Locale.US).format(parsed).uppercase(Locale.US)
        val day = SimpleDateFormat("d", Locale.US).format(parsed)
        val year = SimpleDateFormat("yyyy", Locale.US).format(parsed)
        return CardDateParts(monthUpper = month, day = day, year = year)
    }

    /**
     * Converts [dateIso] and a range string like `"8:00 AM - 10:00 AM"` into start/end epoch millis
     * for Android Calendar event export.
     */
    fun toEventMillis(dateIso: String, timeSlot: String): Pair<Long, Long> {
        val baseDate = parseIso(dateIso) ?: Date()
        val parts = timeSlot.split("-").map { it.trim() }
        val startCal = Calendar.getInstance().apply { time = baseDate }
        val endCal = Calendar.getInstance().apply { time = baseDate }

        val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
        val startTime = parts.getOrNull(0)?.let { runCatching { timeFormat.parse(it) }.getOrNull() }
        val endTime = parts.getOrNull(1)?.let { runCatching { timeFormat.parse(it) }.getOrNull() }

        if (startTime != null) {
            val tCal = Calendar.getInstance().apply { time = startTime }
            startCal.set(Calendar.HOUR_OF_DAY, tCal.get(Calendar.HOUR_OF_DAY))
            startCal.set(Calendar.MINUTE, tCal.get(Calendar.MINUTE))
        } else {
            startCal.set(Calendar.HOUR_OF_DAY, 8)
            startCal.set(Calendar.MINUTE, 0)
        }

        if (endTime != null) {
            val tCal = Calendar.getInstance().apply { time = endTime }
            endCal.set(Calendar.HOUR_OF_DAY, tCal.get(Calendar.HOUR_OF_DAY))
            endCal.set(Calendar.MINUTE, tCal.get(Calendar.MINUTE))
        } else {
            endCal.timeInMillis = startCal.timeInMillis + 2 * 60 * 60 * 1000L
        }

        return startCal.timeInMillis to endCal.timeInMillis
    }

    fun nowTimestampLabel(): String =
        SimpleDateFormat("dd MMM, h:mm a", Locale.US).format(Date())

    private fun parseIso(dateIso: String): Date? =
        runCatching {
            SimpleDateFormat(ISO_PATTERN, Locale.US).apply { isLenient = false }.parse(dateIso)
        }.getOrNull()
}
