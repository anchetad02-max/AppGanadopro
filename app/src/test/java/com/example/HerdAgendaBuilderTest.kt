package com.example

import com.example.calendar.HerdAgendaType
import com.example.calendar.buildHerdAgendaEvents
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.VaccinationRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HerdAgendaBuilderTest {

    @Test
    fun buildHerdAgendaEventsCollectsAndSortsAllScheduledDates() {
        val pregnancies = listOf(
            PregnancyRecord(
                id = "p1",
                vacaArete = "ARE-01",
                vacaNombre = "Lucero",
                fechaProbableParto = "2026-12-28",
                mesesGestacion = 8,
                estado = PregnancyStatus.PROXIMA_PARTO.name
            ),
            PregnancyRecord(
                id = "p2",
                vacaArete = "ARE-02",
                vacaNombre = "Estrella",
                fechaProbableParto = "2026-12-10",
                estado = PregnancyStatus.FINALIZADA.name
            )
        )
        val inseminations = listOf(
            InseminationRecord(
                id = "i1",
                vacaArete = "ARE-03",
                vacaNombre = "Canela",
                fechaInseminacion = "2026-11-01",
                fechaChequeoPrenez = "",
                toroRaza = "Brahman",
                resultado = InseminationResult.PENDIENTE.name
            ),
            InseminationRecord(
                id = "i2",
                vacaArete = "ARE-04",
                vacaNombre = "Paloma",
                fechaInseminacion = "2026-10-01",
                fechaChequeoPrenez = "2026-11-05",
                resultado = InseminationResult.POSITIVA.name
            )
        )
        val vaccinations = listOf(
            VaccinationRecord(
                id = "v1",
                animalArete = "ARE-05",
                animalNombre = "Torito",
                vacuna = "Aftosa",
                dosis = "5 ml",
                fechaAplicacion = "2026-06-15",
                proximaDosis = "2026-12-15"
            )
        )
        val calvings = listOf(
            CalvingRecord(
                id = "c1",
                vacaArete = "ARE-06",
                vacaNombre = "Brisa",
                fechaParto = "2026-12-03",
                estadoParto = CalvingStatus.EN_PROCESO.name
            )
        )

        val events = buildHerdAgendaEvents(
            pregnancies = pregnancies,
            inseminations = inseminations,
            vaccinations = vaccinations,
            calvings = calvings
        )

        assertEquals(4, events.size)
        assertEquals(HerdAgendaType.CHEQUEO_PRENEZ, events[0].type)
        assertEquals("2026-11-27", events[0].isoDate)

        assertEquals(HerdAgendaType.PARTO_ACTIVO, events[1].type)
        assertEquals("2026-12-03", events[1].isoDate)

        assertEquals(HerdAgendaType.VACUNA_REFUERZO, events[2].type)
        assertEquals("2026-12-15", events[2].isoDate)

        assertEquals(HerdAgendaType.PARTO_PROBABLE, events[3].type)
        assertEquals("2026-12-28", events[3].isoDate)
        assertTrue(events.none { it.syncKey == "preg_p2" || it.syncKey == "insem_i2" })
    }
}
