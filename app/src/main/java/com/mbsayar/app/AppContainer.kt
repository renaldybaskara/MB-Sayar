package com.mbsayar.app

import android.app.usage.NetworkStatsManager
import android.content.Context
import com.mbsayar.app.data.AppDatabase
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.data.NetworkUsageSource
import com.mbsayar.app.data.UsagePermission

class AppContainer(context: Context) {
    private val database = AppDatabase.build(context)
    private val statsManager = context.getSystemService(NetworkStatsManager::class.java)
    private val networkSource = NetworkUsageSource(statsManager)

    val repository = MeasurementRepository(
        dao = database.measurementDao(),
        networkSource = networkSource,
        hasUsageAccess = { UsagePermission.isGranted(context) }
    )
}
