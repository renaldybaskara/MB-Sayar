package com.mbsayar.app.data

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager

data class BucketSummary(
    val rxBytes: Long,
    val txBytes: Long,
    val coveredStart: Long,
    val coveredEnd: Long
)

data class BucketSample(
    val rxBytes: Long,
    val txBytes: Long,
    val bucketStart: Long,
    val bucketEnd: Long
)

fun sumBuckets(buckets: List<BucketSample>, requestedStart: Long, requestedEnd: Long): BucketSummary {
    if (buckets.isEmpty()) {
        return BucketSummary(rxBytes = 0, txBytes = 0, coveredStart = requestedStart, coveredEnd = requestedEnd)
    }
    var rx = 0L
    var tx = 0L
    var earliest = buckets[0].bucketStart
    var latest = buckets[0].bucketEnd
    for (b in buckets) {
        rx += b.rxBytes
        tx += b.txBytes
        if (b.bucketStart < earliest) earliest = b.bucketStart
        if (b.bucketEnd > latest) latest = b.bucketEnd
    }
    return BucketSummary(rxBytes = rx, txBytes = tx, coveredStart = earliest, coveredEnd = latest)
}

open class NetworkUsageSource(private val statsManager: NetworkStatsManager?) {

    open fun querySummary(networkType: Int, start: Long, end: Long): BucketSummary {
        val buckets = mutableListOf<BucketSample>()
        val stats: NetworkStats = statsManager!!.querySummary(networkType, null, start, end)
        try {
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                buckets.add(
                    BucketSample(
                        rxBytes = bucket.rxBytes,
                        txBytes = bucket.txBytes,
                        bucketStart = bucket.startTimeStamp,
                        bucketEnd = bucket.endTimeStamp
                    )
                )
            }
        } finally {
            stats.close()
        }
        return sumBuckets(buckets, requestedStart = start, requestedEnd = end)
    }
}
