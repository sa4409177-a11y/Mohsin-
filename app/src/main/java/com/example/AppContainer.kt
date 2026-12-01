package com.example

import android.content.Context
import com.example.data.local.IslamicHidayatDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.QuranApiService
import com.example.data.repository.BackupManager
import com.example.data.repository.IslamicHidayatRepository

class AppContainer(context: Context) {
    val database: IslamicHidayatDatabase = IslamicHidayatDatabase.getInstance(context)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(context)
    val quranApiService: QuranApiService = QuranApiService()
    val repository: IslamicHidayatRepository = IslamicHidayatRepository(
        context = context.applicationContext,
        db = database,
        api = quranApiService
    )
    val backupManager: BackupManager = BackupManager(database)
}
