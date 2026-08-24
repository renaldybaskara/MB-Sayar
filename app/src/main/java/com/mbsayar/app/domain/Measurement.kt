package com.mbsayar.app.domain

data class Measurement(
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val createdAt: Long = startTime,
    val result: UsageResult? = null
)

data class UsageResult(
    val mobileRxBytes: Long = 0,
    val mobileTxBytes: Long = 0,
    val wifiRxBytes: Long = 0,
    val wifiTxBytes: Long = 0,
    val coveredStartTime: Long = 0,
    val coveredEndTime: Long = 0,
    val calculatedAt: Long
)
