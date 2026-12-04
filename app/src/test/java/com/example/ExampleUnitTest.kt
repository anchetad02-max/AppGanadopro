package com.example

import org.junit.Assert.assertEquals
import org.junit.Test
import com.example.model.AnimalCategory
import com.example.model.CalvingStatus
import com.example.model.InseminationResult
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.formatAnimalLabel
import com.example.ui.components.addDaysIso

class ExampleUnitTest {
    @Test
    fun enumFallbacksHandleUnknownValuesSafely() {
        assertEquals(AnimalCategory.VACA, AnimalCategory.fromRaw("UNKNOWN"))
        assertEquals(ReproductiveStatus.VACIA, ReproductiveStatus.fromRaw("UNKNOWN"))
        assertEquals(InseminationResult.PENDIENTE, InseminationResult.fromRaw("UNKNOWN"))
        assertEquals(PregnancyStatus.ACTIVA, PregnancyStatus.fromRaw("UNKNOWN"))
        assertEquals(CalvingStatus.EN_PROCESO, CalvingStatus.fromRaw("UNKNOWN"))
    }

    @Test
    fun gestationDateCalculationAdds283DaysCorrectly() {
        assertEquals("2026-02-14", addDaysIso("2026-01-01", 44))
    }

    @Test
    fun formatAnimalLabelUnifiesIdenticalOrLegacyPlaceholders() {
        assertEquals("Maravilla", formatAnimalLabel("Maravilla", "Maravilla"))
        assertEquals("Maravilla", formatAnimalLabel("s/n", "Maravilla"))
        assertEquals("ARE-104", formatAnimalLabel("ARE-104", ""))
        assertEquals("ARE-01 • Lucero", formatAnimalLabel("ARE-01", "Lucero"))
    }
}
