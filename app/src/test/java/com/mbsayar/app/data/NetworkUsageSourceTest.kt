package com.mbsayar.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkUsageSourceTest {

    @Test
    fun `sums rx and tx across multiple buckets`() {
        val buckets = listOf(
            BucketSample(rxBytes = 100, txBytes = 10, bucketStart = 1000, bucketEnd = 2000),
            BucketSample(rxBytes = 200, txBytes = 20, bucketStart = 2000, bucketEnd = 3000)
        )
        val summary = sumBuckets(buckets, requestedStart = 1000, requestedEnd = 3000)
        assertEquals(300L, summary.rxBytes)
        assertEquals(30L, summary.txBytes)
    }

    @Test
    fun `covered window tracks earliest bucket start and latest bucket end`() {
        val buckets = listOf(
            BucketSample(rxBytes = 100, txBytes = 10, bucketStart = 800, bucketEnd = 2000),
            BucketSample(rxBytes = 200, txBytes = 20, bucketStart = 2000, bucketEnd = 3100)
        )
        val summary = sumBuckets(buckets, requestedStart = 1000, requestedEnd = 3000)
        assertEquals(800L, summary.coveredStart)
        assertEquals(3100L, summary.coveredEnd)
    }

    @Test
    fun `empty bucket list falls back to requested range with zero bytes`() {
        val summary = sumBuckets(emptyList(), requestedStart = 1000, requestedEnd = 3000)
        assertEquals(0L, summary.rxBytes)
        assertEquals(0L, summary.txBytes)
        assertEquals(1000L, summary.coveredStart)
        assertEquals(3000L, summary.coveredEnd)
    }

    @Test
    fun `single bucket exactly matching requested range reports no overhang`() {
        val buckets = listOf(
            BucketSample(rxBytes = 500, txBytes = 50, bucketStart = 1000, bucketEnd = 3000)
        )
        val summary = sumBuckets(buckets, requestedStart = 1000, requestedEnd = 3000)
        assertEquals(1000L, summary.coveredStart)
        assertEquals(3000L, summary.coveredEnd)
    }
}
