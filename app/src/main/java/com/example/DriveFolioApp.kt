package com.example

import android.app.Application
import com.example.data.DriveFolioRepository
import com.example.data.local.DriveFolioDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.GoogleDriveApiService

class AppContainer(application: Application) {
    private val database: DriveFolioDatabase by lazy {
        DriveFolioDatabase.getInstance(application)
    }

    private val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(application)
    }

    private val apiService: GoogleDriveApiService by lazy {
        GoogleDriveApiService.create()
    }

    val repository: DriveFolioRepository by lazy {
        DriveFolioRepository(
            dao = database.dao(),
            settingsDataStore = settingsDataStore,
            apiService = apiService
        )
    }
}

class DriveFolioApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
