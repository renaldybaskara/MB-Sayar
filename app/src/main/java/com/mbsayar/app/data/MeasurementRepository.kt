package com.mbsayar.app.data

import android.net.ConnectivityManager
import com.mbsayar.app.domain.Measurement
import com.mbsayar.app.domain.UsageResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface CalculationResult {
    data class Success(val result: UsageResult) : CalculationResult
    data object PeriodNotFinished : CalculationResult
    data object PermissionMissing : CalculationResult
    data object StatsUnavailable : CalculationResult
    data object Failed : CalculationResult
}

class MeasurementRepository(
    private val dao: MeasurementDao,
    private val networkSource: NetworkUsageSource,
    private val hasUsageAccess: () -> Boolean,
    private val now: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun observeAll(): Flow<List<Measurement>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun create(startTime: Long, endTime: Long): Long =
        dao.insert(MeasurementEntity(startTime = startTime, endTime = endTime, createdAt = now(), result = null))

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun calculate(id: Long): CalculationResult {
        val entity = dao.getById(id) ?: return CalculationResult.Failed
        if (now() < entity.endTime) return CalculationResult.PeriodNotFinished
        if (!hasUsageAccess()) return CalculationResult.PermissionMissing

        return try {
            val (mobile, wifi) = withContext(ioDispatcher) {
                val mobile = networkSource.querySummary(ConnectivityManager.TYPE_MOBILE, entity.startTime, entity.endTime)
                val wifi = networkSource.querySummary(ConnectivityManager.TYPE_WIFI, entity.startTime, entity.endTime)
                mobile to wifi
            }

            val combined = UsageResultEmbedded(
                mobileRxBytes = mobile.rxBytes,
                mobileTxBytes = mobile.txBytes,
                wifiRxBytes = wifi.rxBytes,
                wifiTxBytes = wifi.txBytes,
                coveredStartTime = minOf(mobile.coveredStart, wifi.coveredStart),
                coveredEndTime = maxOf(mobile.coveredEnd, wifi.coveredEnd),
                calculatedAt = now()
            )
            dao.update(entity.copy(result = combined))
            CalculationResult.Success(combined.toDomain())
        } catch (e: Exception) {
            CalculationResult.Failed
        }
    }
}

private fun MeasurementEntity.toDomain(): Measurement = Measurement(
    id = id,
    startTime = startTime,
    endTime = endTime,
    createdAt = createdAt,
    result = result?.toDomain()
)

private fun UsageResultEmbedded.toDomain(): UsageResult = UsageResult(
    mobileRxBytes = mobileRxBytes,
    mobileTxBytes = mobileTxBytes,
    wifiRxBytes = wifiRxBytes,
    wifiTxBytes = wifiTxBytes,
    coveredStartTime = coveredStartTime,
    coveredEndTime = coveredEndTime,
    calculatedAt = calculatedAt
)
