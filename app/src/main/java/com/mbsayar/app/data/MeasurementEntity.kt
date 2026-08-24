package com.mbsayar.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val createdAt: Long,
    @Embedded(prefix = "result_") val result: UsageResultEmbedded?
)

data class UsageResultEmbedded(
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val wifiRxBytes: Long,
    val wifiTxBytes: Long,
    val coveredStartTime: Long,
    val coveredEndTime: Long,
    val calculatedAt: Long
)
