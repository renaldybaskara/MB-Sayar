package com.mbsayar.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeasurementDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: MeasurementDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.measurementDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndRetrieveMeasurement() = runBlocking {
        val entity = MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null)
        val id = dao.insert(entity)

        val loaded = dao.getById(id)
        assertEquals(1000L, loaded?.startTime)
        assertEquals(2000L, loaded?.endTime)
        assertNull(loaded?.result)
    }

    @Test
    fun updateMeasurementWithResult() = runBlocking {
        val id = dao.insert(MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null))
        val result = UsageResultEmbedded(
            mobileRxBytes = 100L, mobileTxBytes = 50L,
            wifiRxBytes = 200L, wifiTxBytes = 75L,
            coveredStartTime = 950L, coveredEndTime = 2050L,
            calculatedAt = 3000L
        )
        val updated = dao.getById(id)!!.copy(result = result)
        dao.update(updated)

        val loaded = dao.getById(id)
        assertEquals(100L, loaded?.result?.mobileRxBytes)
        assertEquals(3000L, loaded?.result?.calculatedAt)
    }

    @Test
    fun deleteRemovesMeasurement() = runBlocking {
        val id = dao.insert(MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null))
        dao.deleteById(id)
        assertNull(dao.getById(id))
    }

    @Test
    fun observeAllEmitsInsertedMeasurements() = runBlocking {
        dao.insert(MeasurementEntity(startTime = 1000L, endTime = 2000L, createdAt = 500L, result = null))
        dao.insert(MeasurementEntity(startTime = 3000L, endTime = 4000L, createdAt = 2500L, result = null))

        val all = dao.observeAll().first()
        assertEquals(2, all.size)
    }
}
