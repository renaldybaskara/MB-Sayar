package com.mbsayar.app.data

import com.mbsayar.app.domain.MeasurementState
import com.mbsayar.app.domain.stateAt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MeasurementRepositoryTest {

    private class FakeDao : MeasurementDao {
        val store = mutableMapOf<Long, MeasurementEntity>()
        var nextId = 1L
        override suspend fun insert(entity: MeasurementEntity): Long {
            val id = nextId++
            store[id] = entity.copy(id = id)
            return id
        }
        override suspend fun update(entity: MeasurementEntity) { store[entity.id] = entity }
        override suspend fun getById(id: Long): MeasurementEntity? = store[id]
        override fun observeAll() = flowOf(store.values.toList())
        override suspend fun deleteById(id: Long) { store.remove(id) }
    }

    private class FakeNetworkSource : NetworkUsageSource(statsManager = null) {
        var mobileResult = BucketSummary(rxBytes = 100, txBytes = 10, coveredStart = 0, coveredEnd = 0)
        var wifiResult = BucketSummary(rxBytes = 200, txBytes = 20, coveredStart = 0, coveredEnd = 0)
        override fun querySummary(networkType: Int, start: Long, end: Long): BucketSummary =
            if (networkType == android.net.ConnectivityManager.TYPE_MOBILE) mobileResult else wifiResult
    }

    @Test
    fun `calculate before end time returns PeriodNotFinished`() = runTest {
        val dao = FakeDao()
        val id = dao.insert(MeasurementEntity(startTime = 1000, endTime = 2000, createdAt = 500, result = null))
        val repo = MeasurementRepository(
            dao = dao,
            networkSource = FakeNetworkSource(),
            hasUsageAccess = { true },
            now = { 1500L },
            ioDispatcher = UnconfinedTestDispatcher(testScheduler)
        )
        val result = repo.calculate(id)
        assertTrue(result is CalculationResult.PeriodNotFinished)
    }

    @Test
    fun `calculate without usage access returns PermissionMissing`() = runTest {
        val dao = FakeDao()
        val id = dao.insert(MeasurementEntity(startTime = 1000, endTime = 2000, createdAt = 500, result = null))
        val repo = MeasurementRepository(
            dao = dao,
            networkSource = FakeNetworkSource(),
            hasUsageAccess = { false },
            now = { 3000L },
            ioDispatcher = UnconfinedTestDispatcher(testScheduler)
        )
        val result = repo.calculate(id)
        assertTrue(result is CalculationResult.PermissionMissing)
    }

    @Test
    fun `successful calculate persists combined result and returns Success`() = runTest {
        val dao = FakeDao()
        val id = dao.insert(MeasurementEntity(startTime = 1000, endTime = 2000, createdAt = 500, result = null))
        val repo = MeasurementRepository(
            dao = dao,
            networkSource = FakeNetworkSource(),
            hasUsageAccess = { true },
            now = { 3000L },
            ioDispatcher = UnconfinedTestDispatcher(testScheduler)
        )
        val result = repo.calculate(id)
        assertTrue(result is CalculationResult.Success)
        val stored = dao.getById(id)
        assertEquals(100L, stored?.result?.mobileRxBytes)
        assertEquals(200L, stored?.result?.wifiRxBytes)
    }
}
