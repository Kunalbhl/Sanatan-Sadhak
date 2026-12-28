package com.example

import com.example.data.CloudBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudBackupCodecTest {
    @Test
    fun gzipRoundTripKeepsHindiAndEmoji() {
        val json = """[{"deed":"गायत्री मंत्र जप 🙏","timestamp":1766900000000,"streak":3}]"""
        assertEquals(json, CloudBackupCodec.gunzip(CloudBackupCodec.gzip(json)))
    }

    @Test
    fun largeLogsCompressWellUnderCloudLimit() {
        val rows = (1..9000).joinToString(",", "[", "]") { """{"date":"2026-12-28","deed":"Seva $it","timestamp":${1766900000000L + it}}""" }
        val packedBytes = CloudBackupCodec.gzip(rows).size
        assertTrue("compressed ${packedBytes}B", packedBytes * 4 / 3 < CloudBackupCodec.MAX_PACKED_CHARS)
    }
}
