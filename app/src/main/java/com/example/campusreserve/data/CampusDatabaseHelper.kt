package com.example.campusreserve.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.provider.BaseColumns
import com.example.campusreserve.data.DatabaseContract.FacilitiesTable
import com.example.campusreserve.data.DatabaseContract.NotificationsTable
import com.example.campusreserve.data.DatabaseContract.ReservationsTable
import com.example.campusreserve.data.DatabaseContract.UsersTable
import com.example.campusreserve.model.AppNotification
import com.example.campusreserve.model.Facility
import com.example.campusreserve.model.Reservation
import com.example.campusreserve.model.ReservationStatus
import com.example.campusreserve.model.RoomType
import com.example.campusreserve.model.User
import com.example.campusreserve.model.UserRole
import com.example.campusreserve.util.DateUtils
import com.example.campusreserve.util.PasswordHasher

/**
 * SQLite database implementation backing users, campus halls/labs, reservations, and alerts.
 */
class CampusDatabaseHelper(context: Context) :
    SQLiteOpenHelper(
        context.applicationContext,
        DatabaseContract.DATABASE_NAME,
        null,
        DatabaseContract.DATABASE_VERSION
    ),
    UserDataSource,
    ReservationDataSource,
    NotificationDataSource {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE ${UsersTable.TABLE_NAME} (
                ${BaseColumns._ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${UsersTable.COL_USER_ID} TEXT NOT NULL UNIQUE,
                ${UsersTable.COL_FULL_NAME} TEXT NOT NULL,
                ${UsersTable.COL_ROLE} TEXT NOT NULL,
                ${UsersTable.COL_DEPARTMENT} TEXT NOT NULL,
                ${UsersTable.COL_PASSWORD_HASH} TEXT NOT NULL,
                ${UsersTable.COL_SALT} TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE ${FacilitiesTable.TABLE_NAME} (
                ${BaseColumns._ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${FacilitiesTable.COL_CODE} TEXT NOT NULL UNIQUE,
                ${FacilitiesTable.COL_NAME} TEXT NOT NULL,
                ${FacilitiesTable.COL_ROOM_TYPE} TEXT NOT NULL,
                ${FacilitiesTable.COL_CAPACITY} INTEGER NOT NULL,
                ${FacilitiesTable.COL_EQUIPMENT} TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE ${ReservationsTable.TABLE_NAME} (
                ${BaseColumns._ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${ReservationsTable.COL_SUBJECT} TEXT NOT NULL,
                ${ReservationsTable.COL_DEPARTMENT} TEXT NOT NULL,
                ${ReservationsTable.COL_HALL_CODE} TEXT NOT NULL,
                ${ReservationsTable.COL_HALL_NAME} TEXT NOT NULL,
                ${ReservationsTable.COL_ROOM_TYPE} TEXT NOT NULL,
                ${ReservationsTable.COL_CAPACITY} INTEGER NOT NULL,
                ${ReservationsTable.COL_EQUIPMENT} TEXT NOT NULL,
                ${ReservationsTable.COL_DATE_ISO} TEXT NOT NULL,
                ${ReservationsTable.COL_TIME_SLOT} TEXT NOT NULL,
                ${ReservationsTable.COL_TARGET_YEAR} TEXT NOT NULL,
                ${ReservationsTable.COL_LECTURER_NAME} TEXT NOT NULL,
                ${ReservationsTable.COL_RESERVED_BY} TEXT NOT NULL,
                ${ReservationsTable.COL_STATUS} TEXT NOT NULL,
                ${ReservationsTable.COL_NOTES} TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE ${NotificationsTable.TABLE_NAME} (
                ${BaseColumns._ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${NotificationsTable.COL_TITLE} TEXT NOT NULL,
                ${NotificationsTable.COL_MESSAGE} TEXT NOT NULL,
                ${NotificationsTable.COL_TIMESTAMP_LABEL} TEXT NOT NULL,
                ${NotificationsTable.COL_IS_READ} INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS ${NotificationsTable.TABLE_NAME}")
        db.execSQL("DROP TABLE IF EXISTS ${ReservationsTable.TABLE_NAME}")
        db.execSQL("DROP TABLE IF EXISTS ${FacilitiesTable.TABLE_NAME}")
        db.execSQL("DROP TABLE IF EXISTS ${UsersTable.TABLE_NAME}")
        onCreate(db)
    }

    override fun findUserByUserId(userId: String): User? {
        val db = readableDatabase
        db.query(
            UsersTable.TABLE_NAME,
            null,
            "LOWER(${UsersTable.COL_USER_ID}) = LOWER(?)",
            arrayOf(userId.trim()),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toUser() else null
        }
    }

    override fun insertUser(user: User): Long {
        val values = ContentValues().apply {
            put(UsersTable.COL_USER_ID, user.userId.trim())
            put(UsersTable.COL_FULL_NAME, user.fullName.trim())
            put(UsersTable.COL_ROLE, user.role.name)
            put(UsersTable.COL_DEPARTMENT, user.department.trim())
            put(UsersTable.COL_PASSWORD_HASH, user.passwordHash)
            put(UsersTable.COL_SALT, user.salt)
        }
        return writableDatabase.insert(UsersTable.TABLE_NAME, null, values)
    }

    override fun updatePassword(userId: String, newHash: String, newSalt: String): Boolean {
        val values = ContentValues().apply {
            put(UsersTable.COL_PASSWORD_HASH, newHash)
            put(UsersTable.COL_SALT, newSalt)
        }
        val rows = writableDatabase.update(
            UsersTable.TABLE_NAME,
            values,
            "LOWER(${UsersTable.COL_USER_ID}) = LOWER(?)",
            arrayOf(userId.trim())
        )
        return rows > 0
    }

    override fun getAllFacilities(): List<Facility> {
        val result = mutableListOf<Facility>()
        readableDatabase.query(
            FacilitiesTable.TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "${FacilitiesTable.COL_CODE} ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += cursor.toFacility()
            }
        }
        return result
    }

    override fun findFacilityByCode(code: String): Facility? {
        readableDatabase.query(
            FacilitiesTable.TABLE_NAME,
            null,
            "${FacilitiesTable.COL_CODE} = ?",
            arrayOf(code),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toFacility() else null
        }
    }

    override fun getAllReservations(): List<Reservation> {
        val result = mutableListOf<Reservation>()
        readableDatabase.query(
            ReservationsTable.TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "${ReservationsTable.COL_DATE_ISO} ASC, ${ReservationsTable.COL_TIME_SLOT} ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += cursor.toReservation()
            }
        }
        return result
    }

    override fun getReservationsForDate(dateIso: String): List<Reservation> {
        val result = mutableListOf<Reservation>()
        readableDatabase.query(
            ReservationsTable.TABLE_NAME,
            null,
            "${ReservationsTable.COL_DATE_ISO} = ?",
            arrayOf(dateIso),
            null,
            null,
            "${ReservationsTable.COL_TIME_SLOT} ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += cursor.toReservation()
            }
        }
        return result
    }

    override fun hasConflict(
        hallCode: String,
        dateIso: String,
        timeSlot: String,
        excludeReservationId: Long
    ): Boolean {
        val selection = """
            ${ReservationsTable.COL_HALL_CODE} = ?
            AND ${ReservationsTable.COL_DATE_ISO} = ?
            AND ${ReservationsTable.COL_TIME_SLOT} = ?
            AND ${ReservationsTable.COL_STATUS} != ?
            AND ${BaseColumns._ID} != ?
        """.trimIndent()
        readableDatabase.query(
            ReservationsTable.TABLE_NAME,
            arrayOf(BaseColumns._ID),
            selection,
            arrayOf(
                hallCode,
                dateIso,
                timeSlot,
                ReservationStatus.CANCELLED.name,
                excludeReservationId.toString()
            ),
            null,
            null,
            null
        ).use { cursor ->
            return cursor.count > 0
        }
    }

    override fun insertReservation(reservation: Reservation): Long {
        return writableDatabase.insert(
            ReservationsTable.TABLE_NAME,
            null,
            reservation.toContentValues()
        )
    }

    override fun updateReservationStatus(reservationId: Long, status: ReservationStatus): Boolean {
        val values = ContentValues().apply {
            put(ReservationsTable.COL_STATUS, status.name)
        }
        val rows = writableDatabase.update(
            ReservationsTable.TABLE_NAME,
            values,
            "${BaseColumns._ID} = ?",
            arrayOf(reservationId.toString())
        )
        return rows > 0
    }

    override fun deleteReservation(reservationId: Long): Boolean {
        val rows = writableDatabase.delete(
            ReservationsTable.TABLE_NAME,
            "${BaseColumns._ID} = ?",
            arrayOf(reservationId.toString())
        )
        return rows > 0
    }

    override fun getNotifications(): List<AppNotification> {
        val result = mutableListOf<AppNotification>()
        readableDatabase.query(
            NotificationsTable.TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "${BaseColumns._ID} DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += AppNotification(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(BaseColumns._ID)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(NotificationsTable.COL_TITLE)),
                    message = cursor.getString(cursor.getColumnIndexOrThrow(NotificationsTable.COL_MESSAGE)),
                    timestampLabel = cursor.getString(cursor.getColumnIndexOrThrow(NotificationsTable.COL_TIMESTAMP_LABEL)),
                    isRead = cursor.getInt(cursor.getColumnIndexOrThrow(NotificationsTable.COL_IS_READ)) == 1
                )
            }
        }
        return result
    }

    override fun insertNotification(notification: AppNotification): Long {
        val values = ContentValues().apply {
            put(NotificationsTable.COL_TITLE, notification.title)
            put(NotificationsTable.COL_MESSAGE, notification.message)
            put(NotificationsTable.COL_TIMESTAMP_LABEL, notification.timestampLabel)
            put(NotificationsTable.COL_IS_READ, if (notification.isRead) 1 else 0)
        }
        return writableDatabase.insert(NotificationsTable.TABLE_NAME, null, values)
    }

    override fun markAllNotificationsRead() {
        val values = ContentValues().apply {
            put(NotificationsTable.COL_IS_READ, 1)
        }
        writableDatabase.update(NotificationsTable.TABLE_NAME, values, null, null)
    }

    override fun getUnreadNotificationCount(): Int {
        readableDatabase.query(
            NotificationsTable.TABLE_NAME,
            arrayOf(BaseColumns._ID),
            "${NotificationsTable.COL_IS_READ} = 0",
            null,
            null,
            null,
            null
        ).use { cursor ->
            return cursor.count
        }
    }

    private fun seedInitialData(db: SQLiteDatabase) {
        val studentSalt = PasswordHasher.generateSalt()
        val lecturerSalt = PasswordHasher.generateSalt()
        val demoUsers = listOf(
            User(
                userId = "STU001",
                fullName = "Amal Perera",
                role = UserRole.STUDENT,
                department = "Information Communication Technology",
                passwordHash = PasswordHasher.hashPassword("pass123", studentSalt),
                salt = studentSalt
            ),
            User(
                userId = "LEC001",
                fullName = "Dr. Nimali Silva",
                role = UserRole.LECTURER,
                department = "Information Communication Technology",
                passwordHash = PasswordHasher.hashPassword("pass123", lecturerSalt),
                salt = lecturerSalt
            )
        )
        demoUsers.forEach { user ->
            val values = ContentValues().apply {
                put(UsersTable.COL_USER_ID, user.userId)
                put(UsersTable.COL_FULL_NAME, user.fullName)
                put(UsersTable.COL_ROLE, user.role.name)
                put(UsersTable.COL_DEPARTMENT, user.department)
                put(UsersTable.COL_PASSWORD_HASH, user.passwordHash)
                put(UsersTable.COL_SALT, user.salt)
            }
            db.insert(UsersTable.TABLE_NAME, null, values)
        }

        val facilities = listOf(
            Facility(0, "SF 01", "Science Faculty Hall 01", RoomType.LECTURE_HALL, 80, "Projector, Audio System, Whiteboard"),
            Facility(0, "SF 02", "Science Faculty Hall 02", RoomType.LECTURE_HALL, 60, "Smart Board, Projector"),
            Facility(0, "LH 01", "Main Lecture Auditorium", RoomType.LECTURE_HALL, 150, "Dual Projectors, Microphone Array"),
            Facility(0, "ICT Lab 01", "Systems & OS Lab", RoomType.COMPUTER_LAB, 45, "45 Workstations, Linux Dual Boot, Projector"),
            Facility(0, "ICT Lab 02", "Software Engineering Lab", RoomType.COMPUTER_LAB, 40, "40 Workstations, High-Speed LAN"),
            Facility(0, "NET Lab", "Networking & Security Lab", RoomType.COMPUTER_LAB, 30, "Cisco Racks, Switches, 30 Workstations")
        )
        facilities.forEach { f ->
            val values = ContentValues().apply {
                put(FacilitiesTable.COL_CODE, f.code)
                put(FacilitiesTable.COL_NAME, f.name)
                put(FacilitiesTable.COL_ROOM_TYPE, f.roomType.name)
                put(FacilitiesTable.COL_CAPACITY, f.capacity)
                put(FacilitiesTable.COL_EQUIPMENT, f.equipment)
            }
            db.insert(FacilitiesTable.TABLE_NAME, null, values)
        }

        val today = DateUtils.todayIso()
        val tomorrow = DateUtils.offsetDaysIso(1)
        val dayAfter = DateUtils.offsetDaysIso(2)

        val reservations = listOf(
            Reservation(
                subject = "Operating System",
                department = "Information Communication Technology",
                hallCode = "SF 01",
                hallName = "Science Faculty Hall 01",
                roomType = RoomType.LECTURE_HALL,
                capacity = 80,
                equipment = "Projector, Audio System, Whiteboard",
                dateIso = today,
                timeSlot = "8:00 AM - 10:00 AM",
                targetYear = "1st Year",
                lecturerName = "Dr. Nimali Silva",
                reservedByUserId = "LEC001",
                status = ReservationStatus.CONFIRMED,
                notes = "Process scheduling & thread synchronization lecture."
            ),
            Reservation(
                subject = "Database Management Systems",
                department = "Information Communication Technology",
                hallCode = "ICT Lab 01",
                hallName = "Systems & OS Lab",
                roomType = RoomType.COMPUTER_LAB,
                capacity = 45,
                equipment = "45 Workstations, Linux Dual Boot, Projector",
                dateIso = today,
                timeSlot = "10:00 AM - 12:00 PM",
                targetYear = "2nd Year",
                lecturerName = "Mr. Kasun Jayawardena",
                reservedByUserId = "LEC001",
                status = ReservationStatus.CONFIRMED,
                notes = "SQL normalization & indexing practical lab."
            ),
            Reservation(
                subject = "Mobile App Development",
                department = "Software Engineering",
                hallCode = "ICT Lab 02",
                hallName = "Software Engineering Lab",
                roomType = RoomType.COMPUTER_LAB,
                capacity = 40,
                equipment = "40 Workstations, High-Speed LAN",
                dateIso = today,
                timeSlot = "1:00 PM - 3:00 PM",
                targetYear = "3rd Year",
                lecturerName = "Ms. Dilani Fernando",
                reservedByUserId = "LEC001",
                status = ReservationStatus.CONFIRMED,
                notes = "Kotlin Android Navigation & SQLite workshop."
            ),
            Reservation(
                subject = "Computer Networks",
                department = "Network Technology",
                hallCode = "NET Lab",
                hallName = "Networking & Security Lab",
                roomType = RoomType.COMPUTER_LAB,
                capacity = 30,
                equipment = "Cisco Racks, Switches, 30 Workstations",
                dateIso = today,
                timeSlot = "3:00 PM - 5:00 PM",
                targetYear = "2nd Year",
                lecturerName = "Dr. Ruwan Bandara",
                reservedByUserId = "LEC001",
                status = ReservationStatus.CONFIRMED,
                notes = "VLAN trunking and OSPF routing configuration."
            ),
            Reservation(
                subject = "Algorithms & Complexity",
                department = "Computer Science",
                hallCode = "SF 02",
                hallName = "Science Faculty Hall 02",
                roomType = RoomType.LECTURE_HALL,
                capacity = 60,
                equipment = "Smart Board, Projector",
                dateIso = tomorrow,
                timeSlot = "8:00 AM - 10:00 AM",
                targetYear = "2nd Year",
                lecturerName = "Prof. S. Wickramasinghe",
                reservedByUserId = "LEC001",
                status = ReservationStatus.CONFIRMED,
                notes = "Dynamic programming and graph traversal."
            ),
            Reservation(
                subject = "Human Computer Interaction",
                department = "Information Communication Technology",
                hallCode = "LH 01",
                hallName = "Main Lecture Auditorium",
                roomType = RoomType.LECTURE_HALL,
                capacity = 150,
                equipment = "Dual Projectors, Microphone Array",
                dateIso = dayAfter,
                timeSlot = "10:00 AM - 12:00 PM",
                targetYear = "3rd Year",
                lecturerName = "Dr. Nimali Silva",
                reservedByUserId = "STU001",
                status = ReservationStatus.PENDING,
                notes = "UI prototype review session."
            )
        )
        reservations.forEach { res ->
            db.insert(ReservationsTable.TABLE_NAME, null, res.toContentValues())
        }

        val notifications = listOf(
            AppNotification(
                title = "Today's Lecture Confirmed",
                message = "Operating System is scheduled in SF 01 from 8:00 AM - 10:00 AM.",
                timestampLabel = "Today, 7:30 AM",
                isRead = false
            ),
            AppNotification(
                title = "Lab Equipment Ready",
                message = "ICT Lab 01 workstations are prepared for Database Management Systems.",
                timestampLabel = "Today, 9:15 AM",
                isRead = false
            )
        )
        notifications.forEach { n ->
            val values = ContentValues().apply {
                put(NotificationsTable.COL_TITLE, n.title)
                put(NotificationsTable.COL_MESSAGE, n.message)
                put(NotificationsTable.COL_TIMESTAMP_LABEL, n.timestampLabel)
                put(NotificationsTable.COL_IS_READ, 0)
            }
            db.insert(NotificationsTable.TABLE_NAME, null, values)
        }
    }

    private fun Reservation.toContentValues(): ContentValues = ContentValues().apply {
        put(ReservationsTable.COL_SUBJECT, subject)
        put(ReservationsTable.COL_DEPARTMENT, department)
        put(ReservationsTable.COL_HALL_CODE, hallCode)
        put(ReservationsTable.COL_HALL_NAME, hallName)
        put(ReservationsTable.COL_ROOM_TYPE, roomType.name)
        put(ReservationsTable.COL_CAPACITY, capacity)
        put(ReservationsTable.COL_EQUIPMENT, equipment)
        put(ReservationsTable.COL_DATE_ISO, dateIso)
        put(ReservationsTable.COL_TIME_SLOT, timeSlot)
        put(ReservationsTable.COL_TARGET_YEAR, targetYear)
        put(ReservationsTable.COL_LECTURER_NAME, lecturerName)
        put(ReservationsTable.COL_RESERVED_BY, reservedByUserId)
        put(ReservationsTable.COL_STATUS, status.name)
        put(ReservationsTable.COL_NOTES, notes)
    }

    private fun Cursor.toUser(): User = User(
        id = getLong(getColumnIndexOrThrow(BaseColumns._ID)),
        userId = getString(getColumnIndexOrThrow(UsersTable.COL_USER_ID)),
        fullName = getString(getColumnIndexOrThrow(UsersTable.COL_FULL_NAME)),
        role = UserRole.fromString(getString(getColumnIndexOrThrow(UsersTable.COL_ROLE))),
        department = getString(getColumnIndexOrThrow(UsersTable.COL_DEPARTMENT)),
        passwordHash = getString(getColumnIndexOrThrow(UsersTable.COL_PASSWORD_HASH)),
        salt = getString(getColumnIndexOrThrow(UsersTable.COL_SALT))
    )

    private fun Cursor.toFacility(): Facility = Facility(
        id = getLong(getColumnIndexOrThrow(BaseColumns._ID)),
        code = getString(getColumnIndexOrThrow(FacilitiesTable.COL_CODE)),
        name = getString(getColumnIndexOrThrow(FacilitiesTable.COL_NAME)),
        roomType = RoomType.fromString(getString(getColumnIndexOrThrow(FacilitiesTable.COL_ROOM_TYPE))),
        capacity = getInt(getColumnIndexOrThrow(FacilitiesTable.COL_CAPACITY)),
        equipment = getString(getColumnIndexOrThrow(FacilitiesTable.COL_EQUIPMENT))
    )

    private fun Cursor.toReservation(): Reservation = Reservation(
        id = getLong(getColumnIndexOrThrow(BaseColumns._ID)),
        subject = getString(getColumnIndexOrThrow(ReservationsTable.COL_SUBJECT)),
        department = getString(getColumnIndexOrThrow(ReservationsTable.COL_DEPARTMENT)),
        hallCode = getString(getColumnIndexOrThrow(ReservationsTable.COL_HALL_CODE)),
        hallName = getString(getColumnIndexOrThrow(ReservationsTable.COL_HALL_NAME)),
        roomType = RoomType.fromString(getString(getColumnIndexOrThrow(ReservationsTable.COL_ROOM_TYPE))),
        capacity = getInt(getColumnIndexOrThrow(ReservationsTable.COL_CAPACITY)),
        equipment = getString(getColumnIndexOrThrow(ReservationsTable.COL_EQUIPMENT)),
        dateIso = getString(getColumnIndexOrThrow(ReservationsTable.COL_DATE_ISO)),
        timeSlot = getString(getColumnIndexOrThrow(ReservationsTable.COL_TIME_SLOT)),
        targetYear = getString(getColumnIndexOrThrow(ReservationsTable.COL_TARGET_YEAR)),
        lecturerName = getString(getColumnIndexOrThrow(ReservationsTable.COL_LECTURER_NAME)),
        reservedByUserId = getString(getColumnIndexOrThrow(ReservationsTable.COL_RESERVED_BY)),
        status = ReservationStatus.fromString(getString(getColumnIndexOrThrow(ReservationsTable.COL_STATUS))),
        notes = getString(getColumnIndexOrThrow(ReservationsTable.COL_NOTES))
    )
}
