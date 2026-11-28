package com.example.campusreserve.data

import android.provider.BaseColumns

/**
 * SQLite schema contract defining table names and columns for users, facilities,
 * reservations, and notifications.
 */
object DatabaseContract {

    const val DATABASE_NAME = "campus_reserve.db"
    const val DATABASE_VERSION = 1

    object UsersTable : BaseColumns {
        const val TABLE_NAME = "users"
        const val COL_USER_ID = "user_id"
        const val COL_FULL_NAME = "full_name"
        const val COL_ROLE = "role"
        const val COL_DEPARTMENT = "department"
        const val COL_PASSWORD_HASH = "password_hash"
        const val COL_SALT = "salt"
    }

    object FacilitiesTable : BaseColumns {
        const val TABLE_NAME = "facilities"
        const val COL_CODE = "code"
        const val COL_NAME = "name"
        const val COL_ROOM_TYPE = "room_type"
        const val COL_CAPACITY = "capacity"
        const val COL_EQUIPMENT = "equipment"
    }

    object ReservationsTable : BaseColumns {
        const val TABLE_NAME = "reservations"
        const val COL_SUBJECT = "subject"
        const val COL_DEPARTMENT = "department"
        const val COL_HALL_CODE = "hall_code"
        const val COL_HALL_NAME = "hall_name"
        const val COL_ROOM_TYPE = "room_type"
        const val COL_CAPACITY = "capacity"
        const val COL_EQUIPMENT = "equipment"
        const val COL_DATE_ISO = "date_iso"
        const val COL_TIME_SLOT = "time_slot"
        const val COL_TARGET_YEAR = "target_year"
        const val COL_LECTURER_NAME = "lecturer_name"
        const val COL_RESERVED_BY = "reserved_by"
        const val COL_STATUS = "status"
        const val COL_NOTES = "notes"
    }

    object NotificationsTable : BaseColumns {
        const val TABLE_NAME = "notifications"
        const val COL_TITLE = "title"
        const val COL_MESSAGE = "message"
        const val COL_TIMESTAMP_LABEL = "timestamp_label"
        const val COL_IS_READ = "is_read"
    }
}
