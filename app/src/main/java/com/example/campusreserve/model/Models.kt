package com.example.campusreserve.model

/**
 * Represents the academic role of an authenticated user in the reservation system.
 */
enum class UserRole(val displayName: String) {
    STUDENT("Student"),
    LECTURER("Lecturer");

    companion object {
        fun fromString(value: String?): UserRole =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: STUDENT
    }
}

/**
 * Lifecycle state of a lecture hall or lab reservation.
 */
enum class ReservationStatus(val displayName: String) {
    CONFIRMED("Confirmed"),
    PENDING("Pending"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(value: String?): ReservationStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CONFIRMED
    }
}

/**
 * Category of campus room available for reservation.
 */
enum class RoomType(val displayName: String) {
    LECTURE_HALL("Lecture Hall"),
    COMPUTER_LAB("Computer Lab"),
    SEMINAR_ROOM("Seminar Room");

    companion object {
        fun fromString(value: String?): RoomType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LECTURE_HALL
    }
}

/**
 * Application appearance preference persisted by [com.example.campusreserve.data.SessionManager].
 */
enum class ThemePreference(val displayName: String) {
    DARK("Dark Mode"),
    LIGHT("Light Mode"),
    SYSTEM("System Default");

    companion object {
        fun fromString(value: String?): ThemePreference =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DARK
    }
}

/**
 * Domain model representing a registered student or lecturer.
 */
data class User(
    val id: Long = 0L,
    val userId: String,
    val fullName: String,
    val role: UserRole,
    val department: String,
    val passwordHash: String,
    val salt: String
)

/**
 * Domain model representing a bookable lecture hall or laboratory.
 */
data class Facility(
    val id: Long = 0L,
    val code: String,
    val name: String,
    val roomType: RoomType,
    val capacity: Int,
    val equipment: String
) {
    val label: String
        get() = "$code — $name (${roomType.displayName}, $capacity seats)"
}

/**
 * Domain model representing a scheduled lecture or laboratory reservation.
 */
data class Reservation(
    val id: Long = 0L,
    val subject: String,
    val department: String,
    val hallCode: String,
    val hallName: String,
    val roomType: RoomType,
    val capacity: Int,
    val equipment: String,
    val dateIso: String,
    val timeSlot: String,
    val targetYear: String,
    val lecturerName: String,
    val reservedByUserId: String,
    val status: ReservationStatus = ReservationStatus.CONFIRMED,
    val notes: String = ""
)

/**
 * Domain model for an in-app reminder or booking alert.
 */
data class AppNotification(
    val id: Long = 0L,
    val title: String,
    val message: String,
    val timestampLabel: String,
    val isRead: Boolean = false
)

/**
 * Result wrapper for authentication operations.
 */
sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

/**
 * Result wrapper for reservation booking and management operations.
 */
sealed class BookingResult {
    data class Success(val reservationId: Long, val message: String) : BookingResult()
    data class Error(val message: String) : BookingResult()
}
