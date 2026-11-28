package com.example.campusreserve

import android.app.Application
import com.example.campusreserve.data.CampusDatabaseHelper
import com.example.campusreserve.data.CampusRepository
import com.example.campusreserve.data.SessionManager
import com.example.campusreserve.util.NotificationHelper

/**
 * Application entry point providing shared repository, SQLite helper, and session state.
 */
class CampusReserveApplication : Application() {

    lateinit var databaseHelper: CampusDatabaseHelper
        private set

    lateinit var repository: CampusRepository
        private set

    lateinit var sessionManager: SessionManager
        private set

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager(this)
        sessionManager.applySavedTheme()

        databaseHelper = CampusDatabaseHelper(this)
        repository = CampusRepository(
            userDataSource = databaseHelper,
            reservationDataSource = databaseHelper,
            notificationDataSource = databaseHelper
        )

        NotificationHelper.ensureChannel(this)
    }
}
