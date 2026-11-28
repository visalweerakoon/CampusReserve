package com.example.campusreserve.data

import com.example.campusreserve.model.AppNotification
import com.example.campusreserve.model.AuthResult
import com.example.campusreserve.model.BookingResult
import com.example.campusreserve.model.Facility
import com.example.campusreserve.model.Reservation
import com.example.campusreserve.model.ReservationStatus
import com.example.campusreserve.model.RoomType
import com.example.campusreserve.model.User
import com.example.campusreserve.model.UserRole
import com.example.campusreserve.util.AuthValidator
import com.example.campusreserve.util.DateUtils
import com.example.campusreserve.util.PasswordHasher
import com.example.campusreserve.util.ValidationResult

/**
 * Coordinates authentication, reservation conflict detection, schedule filtering,
 * and notifications using injected data source interfaces.
 */
class CampusRepository(
    private val userDataSource: UserDataSource,
    private val reservationDataSource: ReservationDataSource,
    private val notificationDataSource: NotificationDataSource
) {

    fun login(userId: String, password: String): AuthResult {
        val validation = AuthValidator.validateLogin(userId, password)
        if (validation is ValidationResult.Invalid) {
            return AuthResult.Error(validation.message)
        }

        val user = userDataSource.findUserByUserId(userId)
            ?: return AuthResult.Error("No account found for User ID \"${userId.trim()}\".")

        if (!PasswordHasher.verifyPassword(password, user.salt, user.passwordHash)) {
            return AuthResult.Error("Incorrect password. Please try again.")
        }

        return AuthResult.Success(user)
    }

    fun register(
        fullName: String,
        userId: String,
        role: UserRole,
        department: String,
        password: String,
        confirmPassword: String
    ): AuthResult {
        val validation = AuthValidator.validateRegistration(
            fullName = fullName,
            userId = userId,
            department = department,
            password = password,
            confirmPassword = confirmPassword
        )
        if (validation is ValidationResult.Invalid) {
            return AuthResult.Error(validation.message)
        }

        val normalizedId = userId.trim()
        if (userDataSource.findUserByUserId(normalizedId) != null) {
            return AuthResult.Error("User ID \"$normalizedId\" is already registered.")
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val newUser = User(
            userId = normalizedId,
            fullName = fullName.trim(),
            role = role,
            department = department.trim(),
            passwordHash = hash,
            salt = salt
        )
        val rowId = userDataSource.insertUser(newUser)
        if (rowId <= 0L) {
            return AuthResult.Error("Could not create account. Please try again.")
        }

        return AuthResult.Success(newUser.copy(id = rowId))
    }

    fun resetPassword(userId: String, newPassword: String, confirmPassword: String): AuthResult {
        val validation = AuthValidator.validatePasswordReset(userId, newPassword, confirmPassword)
        if (validation is ValidationResult.Invalid) {
            return AuthResult.Error(validation.message)
        }

        val existing = userDataSource.findUserByUserId(userId)
            ?: return AuthResult.Error("No account found for User ID \"${userId.trim()}\".")

        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val updated = userDataSource.updatePassword(existing.userId, newHash, newSalt)
        if (!updated) {
            return AuthResult.Error("Unable to update password.")
        }

        return AuthResult.Success(existing.copy(passwordHash = newHash, salt = newSalt))
    }

    fun getUser(userId: String): User? = userDataSource.findUserByUserId(userId)

    fun getFacilities(): List<Facility> = reservationDataSource.getAllFacilities()

    fun getTodaySchedules(departmentFilter: String? = null): List<Reservation> {
        val today = DateUtils.todayIso()
        return filterSchedules(
            reservations = reservationDataSource.getReservationsForDate(today),
            department = departmentFilter,
            includeCancelled = false
        )
    }

    fun getSchedulesForDate(dateIso: String, departmentFilter: String? = null): List<Reservation> {
        return filterSchedules(
            reservations = reservationDataSource.getReservationsForDate(dateIso),
            department = departmentFilter,
            includeCancelled = false
        )
    }

    fun getAllSchedules(
        query: String = "",
        roomTypeFilter: RoomType? = null,
        onlyReservedByUserId: String? = null
    ): List<Reservation> {
        val normalizedQuery = query.trim().lowercase()
        return reservationDataSource.getAllReservations().filter { item ->
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.subject.lowercase().contains(normalizedQuery) ||
                item.hallCode.lowercase().contains(normalizedQuery) ||
                item.hallName.lowercase().contains(normalizedQuery) ||
                item.department.lowercase().contains(normalizedQuery) ||
                item.lecturerName.lowercase().contains(normalizedQuery)

            val matchesRoomType = roomTypeFilter == null || item.roomType == roomTypeFilter
            val matchesOwner = onlyReservedByUserId == null ||
                item.reservedByUserId.equals(onlyReservedByUserId, ignoreCase = true)

            matchesQuery && matchesRoomType && matchesOwner
        }
    }

    /**
     * Creates a reservation after validating inputs and checking for hall/lab slot conflicts.
     */
    fun createReservation(
        subject: String,
        department: String,
        hallCode: String,
        dateIso: String,
        timeSlot: String,
        targetYear: String,
        notes: String,
        currentUser: User
    ): BookingResult {
        val validation = AuthValidator.validateReservation(subject, department, hallCode, dateIso, timeSlot)
        if (validation is ValidationResult.Invalid) {
            return BookingResult.Error(validation.message)
        }

        val facility = reservationDataSource.findFacilityByCode(hallCode)
            ?: return BookingResult.Error("Selected hall or lab ($hallCode) does not exist.")

        if (reservationDataSource.hasConflict(hallCode, dateIso, timeSlot)) {
            return BookingResult.Error("$hallCode is already reserved on ${DateUtils.formatReadableDate(dateIso)} for $timeSlot.")
        }

        val initialStatus = if (currentUser.role == UserRole.LECTURER) {
            ReservationStatus.CONFIRMED
        } else {
            ReservationStatus.PENDING
        }

        val reservation = Reservation(
            subject = subject.trim(),
            department = department.trim(),
            hallCode = facility.code,
            hallName = facility.name,
            roomType = facility.roomType,
            capacity = facility.capacity,
            equipment = facility.equipment,
            dateIso = dateIso,
            timeSlot = timeSlot,
            targetYear = targetYear,
            lecturerName = currentUser.fullName,
            reservedByUserId = currentUser.userId,
            status = initialStatus,
            notes = notes.trim().ifEmpty { "Scheduled via CampusReserve." }
        )

        val id = reservationDataSource.insertReservation(reservation)
        if (id <= 0L) {
            return BookingResult.Error("Failed to save reservation. Please try again.")
        }

        notificationDataSource.insertNotification(
            AppNotification(
                title = "Reservation ${initialStatus.displayName}",
                message = "${reservation.subject} booked in ${facility.code} on ${DateUtils.formatReadableDate(dateIso)} ($timeSlot).",
                timestampLabel = DateUtils.nowTimestampLabel(),
                isRead = false
            )
        )

        return BookingResult.Success(
            reservationId = id,
            message = "${facility.code} reserved for ${reservation.subject}."
        )
    }

    fun approveReservation(reservationId: Long): Boolean =
        reservationDataSource.updateReservationStatus(reservationId, ReservationStatus.CONFIRMED)

    fun cancelReservation(reservationId: Long): Boolean =
        reservationDataSource.updateReservationStatus(reservationId, ReservationStatus.CANCELLED)

    fun getNotifications(): List<AppNotification> = notificationDataSource.getNotifications()

    fun addReminderNotification(reservation: Reservation) {
        notificationDataSource.insertNotification(
            AppNotification(
                title = "Reminder Set: ${reservation.subject}",
                message = "${reservation.hallCode} on ${DateUtils.formatReadableDate(reservation.dateIso)} (${reservation.timeSlot}).",
                timestampLabel = DateUtils.nowTimestampLabel(),
                isRead = false
            )
        )
    }

    fun markNotificationsRead() = notificationDataSource.markAllNotificationsRead()

    fun getUnreadNotificationCount(): Int = notificationDataSource.getUnreadNotificationCount()

    private fun filterSchedules(
        reservations: List<Reservation>,
        department: String?,
        includeCancelled: Boolean
    ): List<Reservation> {
        val cleanDept = department?.trim()
        return reservations.filter { item ->
            val statusOk = includeCancelled || item.status != ReservationStatus.CANCELLED
            val deptOk = cleanDept.isNullOrEmpty() ||
                cleanDept.equals("All Courses", ignoreCase = true) ||
                item.department.equals(cleanDept, ignoreCase = true)
            statusOk && deptOk
        }
    }
}
