package com.example

import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.viewmodel.calculateInseminationStats
import org.junit.Assert.assertEquals
import org.junit.Test

class InseminationStatsTest {

    @Test
    fun emptyRecordsReturnZeroCountsAndZeroRates() {
        val stats = calculateInseminationStats(emptyList())
        assertEquals(0, stats.totalAttempts)
        assertEquals(0, stats.positiveCount)
        assertEquals(0, stats.failedCount)
        assertEquals(0, stats.pendingCount)
        assertEquals(0.0, stats.successRatePercent, 0.001)
        assertEquals(0.0, stats.failureRatePercent, 0.001)
    }

    @Test
    fun pendingOnlyRecordsDoNotCountTowardResolvedRates() {
        val records = listOf(
            InseminationRecord(id = "1", vacaId = "v1", resultado = InseminationResult.PENDIENTE.name),
            InseminationRecord(id = "2", vacaId = "v2", resultado = InseminationResult.PENDIENTE.name)
        )
        val stats = calculateInseminationStats(records)
        assertEquals(2, stats.totalAttempts)
        assertEquals(0, stats.positiveCount)
        assertEquals(0, stats.failedCount)
        assertEquals(2, stats.pendingCount)
        assertEquals(0.0, stats.successRatePercent, 0.001)
        assertEquals(0.0, stats.failureRatePercent, 0.001)
    }

    @Test
    fun mixedRecordsCalculateFailureCountAndSuccessFailurePercentages() {
        val records = listOf(
            InseminationRecord(id = "1", vacaId = "v1", resultado = InseminationResult.NEGATIVA.name),
            InseminationRecord(id = "2", vacaId = "v1", resultado = InseminationResult.NEGATIVA.name),
            InseminationRecord(id = "3", vacaId = "v1", resultado = InseminationResult.POSITIVA.name),
            InseminationRecord(id = "4", vacaId = "v2", resultado = InseminationResult.POSITIVA.name),
            InseminationRecord(id = "5", vacaId = "v3", resultado = InseminationResult.PENDIENTE.name)
        )
        val stats = calculateInseminationStats(records)
        assertEquals(5, stats.totalAttempts)
        assertEquals(2, stats.positiveCount)
        assertEquals(2, stats.failedCount)
        assertEquals(1, stats.pendingCount)
        assertEquals(50.0, stats.successRatePercent, 0.001)
        assertEquals(50.0, stats.failureRatePercent, 0.001)
        assertEquals("Fallida", InseminationResult.NEGATIVA.label)
    }
}
