package com.example

import org.junit.Assert.assertEquals
import org.junit.Test
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingStatus
import com.example.model.INITIAL_ENGORDE_WEIGHT_NOTE
import com.example.model.InseminationResult
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildEngordeAnimalReport
import com.example.model.daysBetweenIsoUtc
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

    @Test
    fun engordeCategoryResolvesFromRaw() {
        assertEquals(AnimalCategory.ENGORDE, AnimalCategory.fromRaw("ENGORDE"))
        assertEquals("Engorde", AnimalCategory.ENGORDE.label)
    }

    @Test
    fun engordeReportComputesDaysGainsBetweenWeighInsAndVaccines() {
        val animal = Animal(
            id = "eng_1",
            arete = "Novillo 01",
            nombre = "Novillo 01",
            categoria = AnimalCategory.ENGORDE.name,
            raza = "Brahman",
            sexo = AnimalSex.MACHO.name,
            fechaRegistro = "2026-11-01",
            pesoActualKg = 345.0
        )
        val otherAnimalWeight = WeightRecord(
            id = "w_other",
            animalId = "cow_99",
            pesoKg = 500.0,
            fechaPesaje = "2026-11-15"
        )
        val weights = listOf(
            otherAnimalWeight,
            WeightRecord(
                id = "w3",
                animalId = "eng_1",
                pesoKg = 345.0,
                fechaPesaje = "2026-12-01"
            ),
            WeightRecord(
                id = "w1",
                animalId = "eng_1",
                pesoKg = 300.0,
                fechaPesaje = "2026-11-01",
                notas = INITIAL_ENGORDE_WEIGHT_NOTE
            ),
            WeightRecord(
                id = "w2",
                animalId = "eng_1",
                pesoKg = 320.0,
                fechaPesaje = "2026-11-16"
            )
        )
        val vaccines = listOf(
            VaccinationRecord(
                id = "v1",
                animalId = "eng_1",
                vacuna = "Fiebre Aftosa",
                dosis = "5 ml SC",
                fechaAplicacion = "2026-11-16"
            ),
            VaccinationRecord(
                id = "v_other",
                animalId = "cow_99",
                vacuna = "Rabia",
                dosis = "2 ml",
                fechaAplicacion = "2026-11-20"
            )
        )

        val report = buildEngordeAnimalReport(
            animal = animal,
            allWeights = weights,
            allVaccinations = vaccines,
            referenceDateIso = "2026-12-05"
        )

        assertEquals(34L, report.daysSinceFirstRecord)
        assertEquals(300.0, report.initialWeightKg!!, 0.01)
        assertEquals(345.0, report.currentWeightKg, 0.01)
        assertEquals(45.0, report.totalGainKg!!, 0.01)
        assertEquals(1.5, report.averageDailyGainKg!!, 0.01)

        assertEquals(3, report.weightSteps.size)
        assertEquals(0L, report.weightSteps[0].daysSinceFirstRecord)
        assertEquals(null, report.weightSteps[0].gainFromPreviousKg)

        assertEquals(15L, report.weightSteps[1].daysSinceFirstRecord)
        assertEquals(20.0, report.weightSteps[1].gainFromPreviousKg!!, 0.01)

        assertEquals(30L, report.weightSteps[2].daysSinceFirstRecord)
        assertEquals(25.0, report.weightSteps[2].gainFromPreviousKg!!, 0.01)
        assertEquals(45.0, report.weightSteps[2].totalGainFromStartKg, 0.01)

        assertEquals(1, report.vaccineSteps.size)
        assertEquals("Fiebre Aftosa", report.vaccineSteps[0].record.vacuna)
        assertEquals(15L, report.vaccineSteps[0].daysSinceFirstRecord)
        assertEquals(34L, daysBetweenIsoUtc("2026-11-01", "2026-12-05"))
    }
}
