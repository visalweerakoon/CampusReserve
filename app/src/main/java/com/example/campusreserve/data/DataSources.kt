package com.example.campusreserve.data

import com.example.campusreserve.model.AppNotification
import com.example.campusreserve.model.Facility
import com.example.campusreserve.model.Reservation
import com.example.campusreserve.model.ReservationStatus
import com.example.campusreserve.model.User

/**
 * Abstraction for user account persistence and credential updates.
 */
interface UserDataSource {
    fun findUserByUserId(userId: String): User?
    fun insertUser(user: User): Long
    fun updatePassword(userId: String, newHash: String, newSalt: String): Boolean
}

/**
 * Abstraction for lecture hall / laboratory facility lookup and reservation persistence.
 */
interface ReservationDataSource {
    fun getAllFacilities(): List<Facility>
    fun findFacilityByCode(code: String): Facility?
    fun getAllReservations(): List<Reservation>
    fun getReservationsForDate(dateIso: String): List<Reservation>
    fun hasConflict(hallCode: String, dateIso: String, timeSlot: String, excludeReservationId: Long = -1L): Boolean
    fun insertReservation(reservation: Reservation): Long
    fun updateReservationStatus(reservationId: Long, status: ReservationStatus): Boolean
    fun deleteReservation(reservationId: Long): Boolean
}

/**
 * Abstraction for in-app notification persistence.
 */
interface NotificationDataSource {
    fun getNotifications(): List<AppNotification>
    fun insertNotification(notification: AppNotification): Long
    fun markAllNotificationsRead()
    fun getUnreadNotificationCount(): Int
}
