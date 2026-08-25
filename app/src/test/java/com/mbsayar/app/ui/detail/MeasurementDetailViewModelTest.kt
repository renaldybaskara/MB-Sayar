package com.mbsayar.app.ui.detail

import com.mbsayar.app.data.CalculationResult
import com.mbsayar.app.data.MeasurementDao
import com.mbsayar.app.data.MeasurementEntity
import com.mbsayar.app.data.MeasurementRepository
import com.mbsayar.app.data.NetworkUsageSource
import com.mbsayar.app.data.UsageResultEmbedded
import com.mbsayar.app.domain.UsageResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MeasurementDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeDao(private var entity: MeasurementEntity) : MeasurementDao {
        override suspend fun insert(e: MeasurementEntity) = 1L
        override suspend fun update(e: MeasurementEntity) { entity = e }
        override suspend fun getById(id: Long) = entity
        override fun observeAll() = flowOf(listOf(entity))
        override suspend fun deleteById(id: Long) {}
    }

    @Test
    fun `calculate on a finished period updates state to Calculated`() = runTest {
        val entity = MeasurementEntity(id = 1, startTime = 1000, endTime = 2000, createdAt = 500, result = null)
        val repository = MeasurementRepository(
            dao = FakeDao(entity),
            networkSource = object : NetworkUsageSource(statsManager = null) {
                override fun querySummary(networkType: Int, start: Long, end: Long) =
                    com.mbsayar.app.data.BucketSummary(rxBytes = 10, txBytes = 5, coveredStart = start, coveredEnd = end)
            },
            hasUsageAccess = { true },
            now = { 3000L },
            ioDispatcher = testDispatcher
        )
        val viewModel = MeasurementDetailViewModel(measurementId = 1, repository = repository)

        viewModel.calculate()

        assertTrue(viewModel.uiState.value is DetailUiState.Calculated)
    }

    @Test
    fun `calculate before period ends updates state to Error with exact PRD copy`() = runTest {
        val entity = MeasurementEntity(id = 1, startTime = 1000, endTime = 9_999_999_999, createdAt = 500, result = null)
        val repository = MeasurementRepository(
            dao = FakeDao(entity),
            networkSource = object : NetworkUsageSource(statsManager = null) {},
            hasUsageAccess = { true },
            now = { 3000L },
            ioDispatcher = testDispatcher
        )
        val viewModel = MeasurementDetailViewModel(measurementId = 1, repository = repository)

        viewModel.calculate()

        val state = viewModel.uiState.value
        assertTrue(state is DetailUiState.Error)
        assertTrue((state as DetailUiState.Error).message == "Measurement period has not finished yet.")
    }

    @Test
    fun `existing result opens in calculated state without recalculation`() = runTest {
        val result = UsageResultEmbedded(
            mobileRxBytes = 10,
            mobileTxBytes = 5,
            wifiRxBytes = 8,
            wifiTxBytes = 4,
            coveredStartTime = 1000,
            coveredEndTime = 2000,
            calculatedAt = 3000
        )
        val entity = MeasurementEntity(id = 1, startTime = 1000, endTime = 2000, createdAt = 500, result = result)
        val repository = MeasurementRepository(
            dao = FakeDao(entity),
            networkSource = object : NetworkUsageSource(statsManager = null) {},
            hasUsageAccess = { true },
            now = { 3000L },
            ioDispatcher = testDispatcher
        )

        val viewModel = MeasurementDetailViewModel(measurementId = 1, repository = repository)

        assertTrue(viewModel.uiState.value is DetailUiState.Calculated)
    }
}
