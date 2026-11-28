package com.example.campusreserve.util

/**
 * Shared academic course, time slot, and batch level options used across filters and booking forms.
 */
object CampusCatalog {

    val DEPARTMENTS = listOf(
        "Information Communication Technology",
        "Software Engineering",
        "Computer Science",
        "Network Technology"
    )

    val COURSE_FILTERS = listOf("All Courses") + DEPARTMENTS

    val TIME_SLOTS = listOf(
        "8:00 AM - 10:00 AM",
        "10:00 AM - 12:00 PM",
        "1:00 PM - 3:00 PM",
        "3:00 PM - 5:00 PM"
    )

    val YEAR_LEVELS = listOf(
        "1st Year",
        "2nd Year",
        "3rd Year",
        "4th Year"
    )
}
