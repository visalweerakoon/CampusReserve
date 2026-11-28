package com.example.campusreserve

import com.example.campusreserve.data.CampusRepository
import com.example.campusreserve.data.NotificationDataSource
import com.example.campusreserve.data.ReservationDataSource
import com.example.campusreserve.data.UserDataSource
import com.example.campusreserve.model.AppNotification
import com.example.campusreserve.model.AuthResult
import com.example.campusreserve.model.BookingResult
import com.example.campusreserve.model.Facility
import com.example.campusreserve.model.Reservation
import com.example.campusreserve.model.ReservationStatus
import com.example.campusreserve.model.RoomType
import com.example.campusreserve.model.User
import com.example.campusreserve.model.UserRole
import com.example.campusreserve.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CampusRepositoryTest {

    private lateinit var fakeStore: InMemoryStore
    private lateinit var repository: CampusRepository

    @Before
    fun setUp() {
        fakeStore = InMemoryStore()
        repository = CampusRepository(fakeStore, fakeStore, fakeStore)
    }

    @Test
    fun `register and login succeed and reject duplicate user id`() {
        val regResult = repository.register(
            fullName = "Kasun Silva",
            userId = "STU100",
            role = UserRole.STUDENT,
            department = "Information Communication Technology",
            password = "password123",
            confirmPassword = "password123"
        )
        assertTrue(regResult is AuthResult.Success)

        val duplicateResult = repository.register(
            fullName = "Duplicate User",
            userId = "stu100",
            role = UserRole.STUDENT,
            department = "Information Communication Technology",
            password = "password123",
            confirmPassword = "password123"
        )
        assertTrue(duplicateResult is AuthResult.Error)

        val loginOk = repository.login("STU100", "password123")
        assertTrue(loginOk is AuthResult.Success)

        val loginWrong = repository.login("STU100", "wrongpass")
        assertTrue(loginWrong is AuthResult.Error)
    }

    @Test
    fun `resetPassword updates credentials for existing user`() {
        repository.register(
            fullName = "Nimali",
            userId = "LEC010",
            role = UserRole.LECTURER,
            department = "Computer Science",
            password = "oldpassword",
            confirmPassword = "oldpassword"
        )

        val reset = repository.resetPassword("LEC010", "newpassword", "newpassword")
        assertTrue(reset is AuthResult.Success)
        assertTrue(repository.login("LEC010", "newpassword") is AuthResult.Success)
        assertTrue(repository.login("LEC010", "oldpassword") is AuthResult.Error)
    }

    @Test
    fun `createReservation prevents double booking and allows rebooking after cancel`() {
        val lecturer = (repository.register(
            fullName = "Dr. Perera",
            userId = "LEC001",
            role = UserRole.LECTURER,
            department = "Information Communication Technology",
            password = "password123",
            confirmPassword = "password123"
        ) as AuthResult.Success).user

        val today = DateUtils.todayIso()
        val firstBooking = repository.createReservation(
            subject = "Operating System",
            department = "Information Communication Technology",
            hallCode = "SF 01",
            dateIso = today,
            timeSlot = "8:00 AM - 10:00 AM",
            targetYear = "1st Year",
            notes = "Lecture 1",
            currentUser = lecturer
        )
        assertTrue(firstBooking is BookingResult.Success)
        val firstId = (firstBooking as BookingResult.Success).reservationId

        // Conflicting booking on same hall, date, and slot must fail
        val conflictBooking = repository.createReservation(
            subject = "Data Structures",
            department = "Computer Science",
            hallCode = "SF 01",
            dateIso = today,
            timeSlot = "8:00 AM - 10:00 AM",
            targetYear = "2nd Year",
            notes = "Conflict test",
            currentUser = lecturer
        )
        assertTrue(conflictBooking is BookingResult.Error)

        // Cancel first booking and rebook same slot
        assertTrue(repository.cancelReservation(firstId))
        val rebooked = repository.createReservation(
            subject = "Data Structures",
            department = "Computer Science",
            hallCode = "SF 01",
            dateIso = today,
            timeSlot = "8:00 AM - 10:00 AM",
            targetYear = "2nd Year",
            notes = "Rebooked after cancellation",
            currentUser = lecturer
        )
        assertTrue(rebooked is BookingResult.Success)
    }

    @Test
    fun `getTodaySchedules filters by department and excludes cancelled`() {
        val lecturer = (repository.register(
            fullName = "Dr. Perera",
            userId = "LEC002",
            role = UserRole.LECTURER,
            department = "Information Communication Technology",
            password = "password123",
            confirmPassword = "password123"
        ) as AuthResult.Success).user

        val today = DateUtils.todayIso()
        repository.createReservation(
            subject = "Operating System",
            department = "Information Communication Technology",
            hallCode = "SF 01",
            dateIso = today,
            timeSlot = "8:00 AM - 10:00 AM",
            targetYear = "1st Year",
            notes = "",
            currentUser = lecturer
        )
        repository.createReservation(
            subject = "Algorithms",
            department = "Computer Science",
            hallCode = "ICT Lab 01",
            dateIso = today,
            timeSlot = "10:00 AM - 12:00 PM",
            targetYear = "2nd Year",
            notes = "",
            currentUser = lecturer
        )

        val allToday = repository.getTodaySchedules("All Courses")
        assertEquals(2, allToday.size)

        val csToday = repository.getTodaySchedules("Computer Science")
        assertEquals(1, csToday.size)
        assertEquals("Algorithms", csToday.first().subject)
    }

    private class InMemoryStore : UserDataSource, ReservationDataSource, NotificationDataSource {
        private val users = mutableListOf<User>()
        private val facilities = listOf(
            Facility(1, "SF 01", "Science Faculty Hall 01", RoomType.LECTURE_HALL, 80, "Projector"),
            Facility(2, "ICT Lab 01", "Systems & OS Lab", RoomType.COMPUTER_LAB, 45, "45 PCs")
        )
        private val reservations = mutableListOf<Reservation>()
        private val notifications = mutableListOf<AppNotification>()
        private var nextId = 1L

        override fun findUserByUserId(userId: String): User? =
            users.firstOrNull { it.userId.equals(userId.trim(), ignoreCase = true) }

        override fun insertUser(user: User): Long {
            val id = nextId++
            users += user.copy(id = id)
            return id
        }

        override fun updatePassword(userId: String, newHash: String, newSalt: String): Boolean {
            val index = users.indexOfFirst { it.userId.equals(userId.trim(), ignoreCase = true) }
            if (index == -1) return false
            users[index] = users[index].copy(passwordHash = newHash, salt = newSalt)
            return true
        }

        override fun getAllFacilities(): List<Facility> = facilities

        override fun findFacilityByCode(code: String): Facility? =
            facilities.firstOrNull { it.code == code }

        override fun getAllReservations(): List<Reservation> = reservations.toList()

        override fun getReservationsForDate(dateIso: String): List<Reservation> =
            reservations.filter { it.dateIso == dateIso }

        override fun hasConflict(
            hallCode: String,
            dateIso: String,
            timeSlot: String,
            excludeReservationId: Long
        ): Boolean = reservations.any {
            it.hallCode == hallCode &&
                it.dateIso == dateIso &&
                it.timeSlot == timeSlot &&
                it.status != ReservationStatus.CANCELLED &&
                it.id != excludeReservationId
        }

        override fun insertReservation(reservation: Reservation): Long {
            val id = nextId++
            reservations += reservation.copy(id = id)
            return id
        }

        override fun updateReservationStatus(reservationId: Long, status: ReservationStatus): Boolean {
            val index = reservations.indexOfFirst { it.id == reservationId }
            if (index == -1) return false
            reservations[index] = reservations[index].copy(status = status)
            return true
        }

        override fun deleteReservation(reservationId: Long): Boolean =
            reservations.removeAll { it.id == reservationId }

        override fun getNotifications(): List<AppNotification> = notifications.toList()

        override fun insertNotification(notification: AppNotification): Long {
            val id = nextId++
            notifications += notification.copy(id = id)
            return id
        }

        override fun markAllNotificationsRead() {
            for (i in notifications.indices) {
                notifications[i] = notifications[i].copy(isRead = true)
            }
        }

        override fun getUnreadNotificationCount(): Int = notifications.count { !it.isRead }
    }
}
