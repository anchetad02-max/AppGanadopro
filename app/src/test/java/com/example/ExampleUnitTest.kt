package com.example

import org.junit.Assert.assertEquals
import org.junit.Test
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.BullPurityLevel
import com.example.model.CalvingStatus
import com.example.model.INITIAL_ENGORDE_WEIGHT_NOTE
import com.example.model.InseminationResult
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildEngordeAnimalReport
import com.example.model.calculateGestationFromDates
import com.example.model.daysBetweenIsoUtc
import com.example.model.estimateOffspringPurityLabel
import com.example.model.formatAnimalLabel
import com.example.model.formatGestationSummaryText
import com.example.model.resolveBullPurityDisplay
import com.example.model.resolveDamPurity
import com.example.model.resolvePregnancyGestationMonths
import com.example.model.resolvePregnancySirePurity
import com.example.model.resolveSirePurity
import com.example.ui.components.FormDismissAction
import com.example.ui.components.addDaysIso
import com.example.ui.components.buildAnimalSelectionGroups
import com.example.ui.components.filterAnimalsForPicker
import com.example.ui.components.resolveFormDismissAction
import com.example.ui.components.toggleGroupSelection

import com.example.drive.DRIVE_BACKUP_FILE_NAME
import com.example.drive.DRIVE_EXCEL_FILE_NAME
import com.example.drive.DriveCreateFolderRequest
import com.example.drive.DriveFileDto
import com.example.drive.DriveFilesListResponse
import com.example.drive.DriveTrashRequest
import com.example.drive.GoogleDriveApi
import com.example.drive.GoogleDriveBackupRepository
import com.example.drive.buildDriveBackupPayload
import com.example.drive.buildGanadoExcelWorkbook
import com.example.drive.shouldRunAutoBackupOnChangeOrConnect
import com.example.drive.shouldRunDailyAutoBackup
import com.example.calendar.DeviceCalendarAccount
import com.example.calendar.appendGanadoProMarker
import com.example.calendar.extractGanadoProKeyFromMetadata
import com.example.calendar.isoDateToUtcMidnightMillis
import com.example.calendar.millisToIsoDate
import com.example.calendar.resolvePreferredDeviceCalendar
import com.example.data.buildHeaderDisplayTitle
import com.example.data.buildHeaderSubtitle
import com.example.model.CalvingRecord
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.EngordeClassification
import com.example.model.InbreedingRiskLevel
import com.example.model.InseminationRecord
import com.example.model.PregnancyRecord
import com.example.model.ServiceType
import com.example.model.buildAnimalDetailedReport
import com.example.model.buildAnimalGenealogyReport
import com.example.model.filterEngordeAnimals
import com.example.model.filterPesajeAnimals
import com.example.model.resolvePregnancyServiceType
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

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
        assertEquals(15.0, report.totalGainPercent!!, 0.01)
        assertEquals(1.5, report.averageDailyGainKg!!, 0.01)

        assertEquals(3, report.weightSteps.size)
        assertEquals(0L, report.weightSteps[0].daysSinceFirstRecord)
        assertNull(report.weightSteps[0].gainFromPreviousKg)
        assertNull(report.weightSteps[0].gainPercentFromPrevious)
        assertNull(report.weightSteps[0].totalGainFromStartPercent)

        assertEquals(15L, report.weightSteps[1].daysSinceFirstRecord)
        assertEquals(20.0, report.weightSteps[1].gainFromPreviousKg!!, 0.01)
        assertEquals(6.67, report.weightSteps[1].gainPercentFromPrevious!!, 0.01)
        assertEquals(1.333, report.weightSteps[1].dailyGainKg!!, 0.01)

        assertEquals(30L, report.weightSteps[2].daysSinceFirstRecord)
        assertEquals(25.0, report.weightSteps[2].gainFromPreviousKg!!, 0.01)
        assertEquals(7.81, report.weightSteps[2].gainPercentFromPrevious!!, 0.01)
        assertEquals(1.667, report.weightSteps[2].dailyGainKg!!, 0.01)
        assertEquals(45.0, report.weightSteps[2].totalGainFromStartKg, 0.01)
        assertEquals(15.0, report.weightSteps[2].totalGainFromStartPercent!!, 0.01)

        assertEquals(1, report.vaccineSteps.size)
        assertEquals("Fiebre Aftosa", report.vaccineSteps[0].record.vacuna)
        assertEquals(15L, report.vaccineSteps[0].daysSinceFirstRecord)
        assertEquals(34L, daysBetweenIsoUtc("2026-11-01", "2026-12-05"))
    }

    @Test
    fun excelWorkbookContainsAllSevenValidXmlSheetsAndData() {
        val animals = listOf(
            Animal(
                id = "a1",
                arete = "ENG-01 & Toro",
                nombre = "ENG-01 & Toro",
                categoria = AnimalCategory.ENGORDE.name,
                clasificacionEngorde = EngordeClassification.NEGOCIO.name,
                raza = "Brahman <Puro>",
                sexo = AnimalSex.MACHO.name,
                fechaRegistro = "2026-11-01",
                pesoActualKg = 345.5,
                fechaUltimoPeso = "2026-12-01"
            ),
            Animal(
                id = "a2",
                arete = "Maravilla",
                nombre = "Maravilla",
                categoria = AnimalCategory.VACA.name,
                raza = "Holstein",
                sexo = AnimalSex.HEMBRA.name
            )
        )
        val weights = listOf(
            WeightRecord(
                id = "w1",
                animalId = "a1",
                animalArete = "ENG-01 & Toro",
                animalNombre = "ENG-01 & Toro",
                pesoKg = 300.0,
                fechaPesaje = "2026-11-01",
                notas = INITIAL_ENGORDE_WEIGHT_NOTE
            ),
            WeightRecord(
                id = "w2",
                animalId = "a1",
                animalArete = "ENG-01 & Toro",
                animalNombre = "ENG-01 & Toro",
                pesoKg = 345.5,
                fechaPesaje = "2026-12-01"
            )
        )
        val vaccinations = listOf(
            VaccinationRecord(
                id = "v1",
                animalId = "a1",
                animalArete = "ENG-01 & Toro",
                animalNombre = "ENG-01 & Toro",
                vacuna = "Aftosa",
                dosis = "5 ml",
                fechaAplicacion = "2026-11-10"
            )
        )
        val inseminations = listOf(
            InseminationRecord(
                id = "i1",
                vacaId = "a2",
                vacaArete = "Maravilla",
                vacaNombre = "Maravilla",
                fechaInseminacion = "2026-10-01",
                tipoServicio = ServiceType.ARTIFICIAL.name,
                toroRaza = "Holstein Elite",
                resultado = InseminationResult.POSITIVA.name
            )
        )
        val pregnancies = listOf(
            PregnancyRecord(
                id = "p1",
                vacaId = "a2",
                vacaArete = "Maravilla",
                vacaNombre = "Maravilla",
                fechaConfirmacion = "2026-11-15",
                fechaProbableParto = "2027-07-10",
                tipoServicio = ServiceType.MONTA_NATURAL.name,
                mesesGestacion = 2L,
                estado = PregnancyStatus.ACTIVA.name
            )
        )
        val calvings = listOf(
            CalvingRecord(
                id = "c1",
                vacaId = "a2",
                vacaArete = "Maravilla",
                vacaNombre = "Maravilla",
                fechaParto = "2025-09-01",
                estadoParto = CalvingStatus.COMPLETADO.name,
                tipoParto = CalvingType.NORMAL.name,
                criasVivas = 1L,
                sexoCria = CalfSex.HEMBRA.name,
                pesoCriaKg = 34.5
            )
        )

        val payload = buildDriveBackupPayload(
            animals = animals,
            vaccinations = vaccinations,
            weights = weights,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            sourceMode = "cloud"
        )
        val xlsxBytes = buildGanadoExcelWorkbook(payload, generatedDateDisplay = "05/12/2026 07:00")
        assertTrue(xlsxBytes.isNotEmpty())

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val expectedEntries = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml",
            "xl/worksheets/sheet3.xml",
            "xl/worksheets/sheet4.xml",
            "xl/worksheets/sheet5.xml",
            "xl/worksheets/sheet6.xml",
            "xl/worksheets/sheet7.xml"
        )
        expectedEntries.forEach { name ->
            assertTrue("Missing zip entry: $name", entries.containsKey(name))
        }

        val docBuilder = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder()
        entries.forEach { (name, data) ->
            val doc = docBuilder.parse(ByteArrayInputStream(data))
            assertTrue("Empty XML document: $name", doc.documentElement.tagName.isNotBlank())
        }

        val workbookXml = entries.getValue("xl/workbook.xml").toString(Charsets.UTF_8)
        listOf("Resumen", "Inventario", "Engorde y Pesajes", "Vacunaciones", "Inseminaciones", "Preñez", "Partos")
            .forEach { sheetName ->
                assertTrue("Missing sheet $sheetName", workbookXml.contains(sheetName))
            }

        val stylesXml = entries.getValue("xl/styles.xml").toString(Charsets.UTF_8)
        assertTrue("Excel theme should use blue palette", stylesXml.contains("0F4C81"))
        assertFalse("Excel theme should not contain legacy green", stylesXml.contains("1B5E20"))

        val summarySheetXml = entries.getValue("xl/worksheets/sheet1.xml").toString(Charsets.UTF_8)
        assertTrue(summarySheetXml.contains("Engorde: Negocio"))

        val inventorySheetXml = entries.getValue("xl/worksheets/sheet2.xml").toString(Charsets.UTF_8)
        assertTrue(inventorySheetXml.contains("Clasificación Engorde"))
        assertTrue(inventorySheetXml.contains("Negocio"))
        assertFalse("Lote / Potrero column must be removed", inventorySheetXml.contains("Lote / Potrero"))
        assertFalse("Estado Salud column must be removed", inventorySheetXml.contains("Estado Salud"))

        val weightsSheetXml = entries.getValue("xl/worksheets/sheet3.xml").toString(Charsets.UTF_8)
        assertTrue(weightsSheetXml.contains("ENG-01 &amp; Toro"))
        assertTrue(weightsSheetXml.contains("Negocio"))
        assertTrue(weightsSheetXml.contains("Ganancia vs Anterior (%)"))
        assertFalse("Condición Corporal column must be removed", weightsSheetXml.contains("Condición Corporal"))
        assertTrue(weightsSheetXml.contains("45.5"))
        assertTrue(weightsSheetXml.contains("15.1667"))

        val pregnanciesSheetXml = entries.getValue("xl/worksheets/sheet6.xml").toString(Charsets.UTF_8)
        assertTrue(pregnanciesSheetXml.contains("Tipo Servicio"))
        assertTrue(pregnanciesSheetXml.contains("Monta Natural"))
    }

    @Test
    fun dailyAutoBackupRuleRunsOncePerDayOnConnection() {
        assertFalse(
            shouldRunDailyAutoBackup(
                todayIso = "2026-12-05",
                lastBackupDate = "",
                pendingBackup = false,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = false
            )
        )
        assertFalse(
            shouldRunDailyAutoBackup(
                todayIso = "2026-12-05",
                lastBackupDate = "2026-12-05",
                pendingBackup = false,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = true
            )
        )
        assertTrue(
            shouldRunDailyAutoBackup(
                todayIso = "2026-12-05",
                lastBackupDate = "2026-12-04",
                pendingBackup = false,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = true
            )
        )
        assertTrue(
            shouldRunDailyAutoBackup(
                todayIso = "2026-12-05",
                lastBackupDate = "2026-12-05",
                pendingBackup = true,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = true
            )
        )
    }

    @Test
    fun autoBackupOnChangeOrConnectTriggersWhenDataChangesSameDay() {
        assertFalse(
            shouldRunAutoBackupOnChangeOrConnect(
                todayIso = "2026-12-05",
                lastBackupDate = "2026-12-05",
                lastPayloadHash = "hash_v1",
                currentPayloadHash = "hash_v2",
                pendingBackup = false,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = false
            )
        )
        assertFalse(
            shouldRunAutoBackupOnChangeOrConnect(
                todayIso = "2026-12-05",
                lastBackupDate = "2026-12-05",
                lastPayloadHash = "hash_v1",
                currentPayloadHash = "hash_v1",
                pendingBackup = false,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = true
            )
        )
        assertTrue(
            shouldRunAutoBackupOnChangeOrConnect(
                todayIso = "2026-12-05",
                lastBackupDate = "2026-12-05",
                lastPayloadHash = "hash_v1",
                currentPayloadHash = "hash_v2",
                pendingBackup = false,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = true
            )
        )
        assertTrue(
            shouldRunAutoBackupOnChangeOrConnect(
                todayIso = "2026-12-05",
                lastBackupDate = "2026-12-04",
                lastPayloadHash = "hash_v1",
                currentPayloadHash = "hash_v1",
                pendingBackup = false,
                hasRecordsOrHistory = true,
                isConnected = true,
                autoBackupEnabled = true,
                isOnline = true
            )
        )
    }

    @Test
    fun detailedAnimalReportComputesPercentagesAndGatingBySex() {
        val cow = Animal(
            id = "vaca_1",
            arete = "Maravilla",
            nombre = "Maravilla",
            categoria = AnimalCategory.VACA.name,
            sexo = AnimalSex.HEMBRA.name
        )
        val bull = Animal(
            id = "toro_1",
            arete = "Relámpago",
            nombre = "Relámpago",
            categoria = AnimalCategory.TORO.name,
            sexo = AnimalSex.MACHO.name
        )
        val vaccines = listOf(
            VaccinationRecord(id = "v1", animalId = "vaca_1", vacuna = "Aftosa", fechaAplicacion = "2026-10-01", proximaDosis = "2027-04-01"),
            VaccinationRecord(id = "v2", animalId = "vaca_1", vacuna = "Aftosa", fechaAplicacion = "2026-11-01", proximaDosis = "2026-12-10"),
            VaccinationRecord(id = "v3", animalId = "vaca_1", vacuna = "Rabia", fechaAplicacion = "2026-11-15", proximaDosis = ""),
            VaccinationRecord(id = "v4", animalId = "toro_1", vacuna = "Aftosa", fechaAplicacion = "2026-11-01", proximaDosis = "2027-05-01")
        )
        val inseminations = listOf(
            InseminationRecord(id = "i1", vacaId = "vaca_1", tipoServicio = ServiceType.ARTIFICIAL.name, resultado = InseminationResult.POSITIVA.name),
            InseminationRecord(id = "i2", vacaId = "vaca_1", tipoServicio = ServiceType.ARTIFICIAL.name, resultado = InseminationResult.NEGATIVA.name),
            InseminationRecord(id = "i3", vacaId = "vaca_1", tipoServicio = ServiceType.MONTA_NATURAL.name, resultado = InseminationResult.POSITIVA.name),
            InseminationRecord(id = "i4", vacaId = "vaca_1", tipoServicio = ServiceType.ARTIFICIAL.name, resultado = InseminationResult.PENDIENTE.name)
        )
        val pregnancies = listOf(
            PregnancyRecord(id = "p1", vacaId = "vaca_1", mesesGestacion = 6L, estado = PregnancyStatus.ACTIVA.name),
            PregnancyRecord(id = "p2", vacaId = "vaca_1", mesesGestacion = 9L, estado = PregnancyStatus.FINALIZADA.name)
        )
        val calvings = listOf(
            CalvingRecord(id = "c1", vacaId = "vaca_1", estadoParto = CalvingStatus.COMPLETADO.name, tipoParto = CalvingType.NORMAL.name, criasVivas = 1L, sexoCria = CalfSex.HEMBRA.name, pesoCriaKg = 34.0),
            CalvingRecord(id = "c2", vacaId = "vaca_1", estadoParto = CalvingStatus.ASISTIDO.name, tipoParto = CalvingType.DISTOCICO.name, criasVivas = 1L, sexoCria = CalfSex.MACHO.name, pesoCriaKg = 38.0)
        )

        val femaleReport = buildAnimalDetailedReport(
            animal = cow,
            vaccinations = vaccines,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            referenceDateIso = "2026-12-05"
        )
        assertTrue(femaleReport.isFemale)
        assertEquals(3, femaleReport.vaccinationReport.totalDoses)
        assertEquals(33.33, femaleReport.vaccinationReport.upToDatePercent, 0.1)
        assertEquals(33.33, femaleReport.vaccinationReport.dueOrOverduePercent, 0.1)
        assertEquals(33.33, femaleReport.vaccinationReport.noBoosterPercent, 0.1)
        assertEquals(66.67, femaleReport.vaccinationReport.cleanCompliancePercent, 0.1)
        assertEquals("Aftosa", femaleReport.vaccinationReport.vaccineTypeBreakdown[0].label)
        assertEquals(66.67, femaleReport.vaccinationReport.vaccineTypeBreakdown[0].percent, 0.1)

        val insemRep = femaleReport.inseminationReport!!
        assertEquals(4, insemRep.totalAttempts)
        assertEquals(50.0, insemRep.positivePercentOfTotal, 0.01)
        assertEquals(25.0, insemRep.failedPercentOfTotal, 0.01)
        assertEquals(25.0, insemRep.pendingPercentOfTotal, 0.01)
        assertEquals(66.67, insemRep.effectivenessPercent, 0.1)
        assertEquals(75.0, insemRep.artificialPercent, 0.01)
        assertEquals(25.0, insemRep.naturalPercent, 0.01)

        val pregRep = femaleReport.pregnancyReport!!
        assertEquals(2, pregRep.totalPregnancies)
        assertEquals(50.0, pregRep.activePercent, 0.01)
        assertEquals(50.0, pregRep.completedPercent, 0.01)
        assertEquals(66.67, pregRep.currentGestationPercent, 0.1)

        val calvRep = femaleReport.calvingReport!!
        assertEquals(2, calvRep.totalCalvings)
        assertEquals(50.0, calvRep.normalTypePercent, 0.01)
        assertEquals(50.0, calvRep.dystocicPercent, 0.01)
        assertEquals(50.0, calvRep.femaleCalvesPercent, 0.01)
        assertEquals(50.0, calvRep.maleCalvesPercent, 0.01)
        assertEquals(36.0, calvRep.avgBirthWeightKg!!, 0.01)

        val bullWeights = listOf(
            WeightRecord(id = "bw1", animalId = "toro_1", pesoKg = 500.0, fechaPesaje = "2026-11-05"),
            WeightRecord(id = "bw2", animalId = "toro_1", pesoKg = 525.0, fechaPesaje = "2026-11-30")
        )
        val maleReport = buildAnimalDetailedReport(
            animal = bull,
            vaccinations = vaccines,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            weights = bullWeights,
            referenceDateIso = "2026-12-05"
        )
        assertFalse(maleReport.isFemale)
        assertEquals(1, maleReport.vaccinationReport.totalDoses)
        assertEquals(100.0, maleReport.vaccinationReport.upToDatePercent, 0.01)
        assertEquals(25.0, maleReport.weightReport.totalGainKg!!, 0.01)
        assertEquals(5.0, maleReport.weightReport.totalGainPercent!!, 0.01)
        assertEquals(1.0, maleReport.weightReport.averageDailyGainKg!!, 0.01)
        assertNull(maleReport.inseminationReport)
        assertNull(maleReport.pregnancyReport)
        assertNull(maleReport.calvingReport)

        val engordeFemale = Animal(
            id = "eng_f1",
            arete = "Novilla Engorde",
            nombre = "Novilla Engorde",
            categoria = AnimalCategory.ENGORDE.name,
            sexo = AnimalSex.HEMBRA.name,
            estadoReproductivo = ReproductiveStatus.NO_APLICA.name
        )
        val engordeFemaleReport = buildAnimalDetailedReport(
            animal = engordeFemale,
            vaccinations = vaccines,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            referenceDateIso = "2026-12-05"
        )
        assertFalse("ENGORDE animals must not expose female reproductive reports", engordeFemaleReport.isFemale)
        assertNull(engordeFemaleReport.inseminationReport)
        assertNull(engordeFemaleReport.pregnancyReport)
        assertNull(engordeFemaleReport.calvingReport)
    }

    @Test
    fun engordeClassificationResolvesAndFiltersWithSearchQuery() {
        assertEquals(EngordeClassification.NEGOCIO, EngordeClassification.fromRaw("NEGOCIO"))
        assertEquals(EngordeClassification.PROPIOS, EngordeClassification.fromRaw("PROPIOS"))
        assertEquals(EngordeClassification.PROPIOS, EngordeClassification.fromRaw(""))

        val animals = listOf(
            Animal(
                id = "e1",
                arete = "Pinto 10",
                nombre = "Pinto 10",
                categoria = AnimalCategory.ENGORDE.name,
                clasificacionEngorde = EngordeClassification.NEGOCIO.name,
                raza = "Brahman"
            ),
            Animal(
                id = "e2",
                arete = "Toro 20",
                nombre = "Toro 20",
                categoria = AnimalCategory.ENGORDE.name,
                clasificacionEngorde = EngordeClassification.PROPIOS.name,
                raza = "Nelore"
            ),
            Animal(
                id = "e3",
                arete = "Novillo 30",
                nombre = "Novillo 30",
                categoria = AnimalCategory.ENGORDE.name,
                clasificacionEngorde = "",
                raza = "Simmental"
            ),
            Animal(
                id = "v1",
                arete = "Maravilla",
                nombre = "Maravilla",
                categoria = AnimalCategory.VACA.name,
                clasificacionEngorde = EngordeClassification.NEGOCIO.name
            )
        )

        assertEquals(listOf("e1", "e2", "e3"), filterEngordeAnimals(animals, null, "").map { it.id })
        assertEquals(listOf("e1"), filterEngordeAnimals(animals, EngordeClassification.NEGOCIO, "").map { it.id })
        assertEquals(listOf("e2", "e3"), filterEngordeAnimals(animals, EngordeClassification.PROPIOS, "").map { it.id })
        assertEquals(listOf("e1"), filterEngordeAnimals(animals, null, "negocio").map { it.id })
        assertEquals(listOf("e1"), filterEngordeAnimals(animals, null, "negocio pinto").map { it.id })
        assertEquals(listOf("e2"), filterEngordeAnimals(animals, EngordeClassification.PROPIOS, "nelore").map { it.id })
    }

    @Test
    fun driveUploadUpdatesSingleExcelBookInPlaceAndTrashesDuplicates() = runBlocking {
        val updatedIds = mutableListOf<String>()
        val createdNames = mutableListOf<String>()
        val trashedIds = mutableListOf<String>()

        val fakeApi = object : GoogleDriveApi {
            override suspend fun listFiles(
                bearer: String,
                query: String,
                spaces: String,
                fields: String,
                orderBy: String?,
                pageSize: Int
            ): DriveFilesListResponse {
                return when {
                    query.contains("vnd.google-apps.folder") -> DriveFilesListResponse(
                        files = listOf(DriveFileDto(id = "folder_1", name = "GanadoPro Respaldos"))
                    )
                    query.contains(DRIVE_BACKUP_FILE_NAME) -> DriveFilesListResponse(
                        files = listOf(DriveFileDto(id = "json_1", name = DRIVE_BACKUP_FILE_NAME))
                    )
                    query.contains(DRIVE_EXCEL_FILE_NAME) -> DriveFilesListResponse(
                        files = listOf(
                            DriveFileDto(id = "excel_keep", name = DRIVE_EXCEL_FILE_NAME),
                            DriveFileDto(id = "excel_dup_old", name = DRIVE_EXCEL_FILE_NAME)
                        )
                    )
                    else -> DriveFilesListResponse(files = emptyList())
                }
            }

            override suspend fun createFolder(
                bearer: String,
                fields: String,
                body: DriveCreateFolderRequest
            ): DriveFileDto = DriveFileDto(id = "folder_1", name = body.name)

            override suspend fun createFileMultipart(
                bearer: String,
                uploadType: String,
                fields: String,
                body: RequestBody
            ): DriveFileDto {
                createdNames += "created"
                return DriveFileDto(id = "created_id", name = DRIVE_EXCEL_FILE_NAME)
            }

            override suspend fun updateFileMultipart(
                bearer: String,
                fileId: String,
                uploadType: String,
                fields: String,
                body: RequestBody
            ): DriveFileDto {
                updatedIds += fileId
                val name = if (fileId == "json_1") DRIVE_BACKUP_FILE_NAME else DRIVE_EXCEL_FILE_NAME
                return DriveFileDto(id = fileId, name = name)
            }

            override suspend fun downloadFileMedia(
                bearer: String,
                fileId: String,
                alt: String
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())

            override suspend fun trashFile(
                bearer: String,
                fileId: String,
                body: DriveTrashRequest
            ): DriveFileDto {
                trashedIds += fileId
                return DriveFileDto(id = fileId)
            }
        }

        val repo = GoogleDriveBackupRepository(api = fakeApi)
        val payload = buildDriveBackupPayload(
            animals = listOf(Animal(id = "a1", arete = "Toro", nombre = "Toro", categoria = "ENGORDE")),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "local"
        )

        val result = repo.uploadFullBackup(
            accessToken = "fake_token",
            payload = payload,
            knownFolderId = "folder_1",
            knownJsonFileId = "json_1",
            knownExcelFileId = "excel_keep"
        ).getOrThrow()

        assertEquals("folder_1", result.folderId)
        assertEquals("excel_keep", result.excelFile.id)
        assertTrue("No new Excel files should be created when one already exists", createdNames.isEmpty())
        assertEquals(listOf("json_1", "excel_keep"), updatedIds)
        assertEquals(listOf("excel_dup_old"), trashedIds)
    }

    @Test
    fun farmHeaderDisplayAndExcelIncludeFarmAndOwner() {
        assertEquals("GanadoPro", buildHeaderDisplayTitle("   ", "GanadoPro"))
        assertEquals("Hacienda El Porvenir", buildHeaderDisplayTitle("  Hacienda El Porvenir ", "GanadoPro"))
        assertEquals("Resumen", buildHeaderSubtitle("", "Resumen"))
        assertEquals("Carlos Mendoza • Inventario", buildHeaderSubtitle(" Carlos Mendoza ", "Inventario"))

        val payload = buildDriveBackupPayload(
            animals = emptyList(),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "local",
            farmName = "Finca La Esperanza",
            ownerName = "Luis Rojas"
        )
        val xlsxBytes = buildGanadoExcelWorkbook(payload, generatedDateDisplay = "05/12/2026 08:00")
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val summaryXml = entries.getValue("xl/worksheets/sheet1.xml").toString(Charsets.UTF_8)
        assertTrue(summaryXml.contains("Finca La Esperanza"))
        assertTrue(summaryXml.contains("Luis Rojas"))
    }

    @Test
    fun deviceCalendarHelpersParseKeysAndSelectPreferredAccount() {
        val desc = appendGanadoProMarker("Parto probable vaca Maravilla", "preg_42")
        assertEquals("preg_42", extractGanadoProKeyFromMetadata(desc, null))
        assertEquals("vacc_9", extractGanadoProKeyFromMetadata("sin marcador", "ganadopro://agenda/vacc_9"))

        val utcMidnight = isoDateToUtcMidnightMillis("2026-12-15")!!
        assertEquals("2026-12-15", millisToIsoDate(utcMidnight, isAllDay = true))

        val localCal = DeviceCalendarAccount(
            id = 1L,
            displayName = "Calendario del teléfono",
            accountName = "local",
            accountType = "LOCAL",
            isPrimary = false,
            isGoogleAccount = false
        )
        val googlePrimary = DeviceCalendarAccount(
            id = 2L,
            displayName = "Personal",
            accountName = "finca@gmail.com",
            accountType = "com.google",
            isPrimary = true,
            isGoogleAccount = true
        )
        val googleSecondary = DeviceCalendarAccount(
            id = 3L,
            displayName = "Trabajo",
            accountName = "otro@gmail.com",
            accountType = "com.google",
            isPrimary = false,
            isGoogleAccount = true
        )

        val resolvedDefault = resolvePreferredDeviceCalendar(
            calendars = listOf(localCal, googleSecondary, googlePrimary),
            preferredEmail = "",
            savedCalendarId = -1L
        )
        assertEquals(2L, resolvedDefault?.id)

        val resolvedByEmail = resolvePreferredDeviceCalendar(
            calendars = listOf(localCal, googlePrimary, googleSecondary),
            preferredEmail = "otro@gmail.com",
            savedCalendarId = -1L
        )
        assertEquals(3L, resolvedByEmail?.id)

        val resolvedSaved = resolvePreferredDeviceCalendar(
            calendars = listOf(localCal, googlePrimary, googleSecondary),
            preferredEmail = "otro@gmail.com",
            savedCalendarId = 1L
        )
        assertEquals(1L, resolvedSaved?.id)
    }

    @Test
    fun pesajeFilterSupportsAllCategoriesAndNestedEngordeClassifications() {
        val animals = listOf(
            Animal(id = "v1", arete = "Mariposa", nombre = "Mariposa", categoria = AnimalCategory.VACA.name, raza = "Holstein"),
            Animal(id = "t1", arete = "Zeus", nombre = "Zeus", categoria = AnimalCategory.TORO.name, raza = "Brahman"),
            Animal(id = "e1", arete = "Torete 1", nombre = "Torete 1", categoria = AnimalCategory.ENGORDE.name, clasificacionEngorde = EngordeClassification.PROPIOS.name, raza = "Nelore"),
            Animal(id = "e2", arete = "Torete 2", nombre = "Torete 2", categoria = AnimalCategory.ENGORDE.name, clasificacionEngorde = EngordeClassification.NEGOCIO.name, raza = "Angus")
        )

        assertEquals(listOf("v1", "t1", "e1", "e2"), filterPesajeAnimals(animals, null, null, "").map { it.id })
        assertEquals(listOf("v1"), filterPesajeAnimals(animals, AnimalCategory.VACA, null, "").map { it.id })
        assertEquals(listOf("t1"), filterPesajeAnimals(animals, AnimalCategory.TORO, null, "").map { it.id })
        assertEquals(listOf("e1", "e2"), filterPesajeAnimals(animals, AnimalCategory.ENGORDE, null, "").map { it.id })
        assertEquals(listOf("e1"), filterPesajeAnimals(animals, AnimalCategory.ENGORDE, EngordeClassification.PROPIOS, "").map { it.id })
        assertEquals(listOf("e2"), filterPesajeAnimals(animals, AnimalCategory.ENGORDE, EngordeClassification.NEGOCIO, "").map { it.id })
        // Classification filter applies only within Engorde category
        assertEquals(listOf("v1"), filterPesajeAnimals(animals, AnimalCategory.VACA, EngordeClassification.PROPIOS, "").map { it.id })
        assertEquals(listOf("t1"), filterPesajeAnimals(animals, null, null, "brahman").map { it.id })
    }

    @Test
    fun resolvePregnancyServiceTypeUsesDirectFieldAndInseminationFallback() {
        val inseminations = listOf(
            InseminationRecord(id = "ins_ia", vacaId = "v1", tipoServicio = ServiceType.ARTIFICIAL.name),
            InseminationRecord(id = "ins_mn", vacaId = "v2", tipoServicio = ServiceType.MONTA_NATURAL.name)
        )
        val directMonta = PregnancyRecord(id = "p1", vacaId = "v3", tipoServicio = ServiceType.MONTA_NATURAL.name)
        val linkedLegacyIa = PregnancyRecord(id = "p2", vacaId = "v1", inseminationId = "ins_ia", tipoServicio = "")
        val linkedLegacyMonta = PregnancyRecord(id = "p3", vacaId = "v2", inseminationId = "ins_mn", tipoServicio = "")
        val unlinkedLegacy = PregnancyRecord(id = "p4", vacaId = "v4", inseminationId = "", tipoServicio = "")

        assertEquals(ServiceType.MONTA_NATURAL, resolvePregnancyServiceType(directMonta, inseminations))
        assertEquals(ServiceType.ARTIFICIAL, resolvePregnancyServiceType(linkedLegacyIa, inseminations))
        assertEquals(ServiceType.MONTA_NATURAL, resolvePregnancyServiceType(linkedLegacyMonta, inseminations))
        assertNull(resolvePregnancyServiceType(unlinkedLegacy, inseminations))
    }

    @Test
    fun genealogyTreeComputesInbreedingAffinityAndMatingRecommendations() {
        val bull = Animal(id = "toro_1", arete = "T-01", nombre = "Titan", categoria = AnimalCategory.TORO.name, sexo = AnimalSex.MACHO.name, raza = "Brahman")
        val cowA = Animal(id = "vaca_a", arete = "V-01", nombre = "Estrella", categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name, raza = "Brahman", numeroPartos = 2L)
        val cowB = Animal(id = "vaca_b", arete = "V-02", nombre = "Lucero", categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name, raza = "Brahman", numeroPartos = 1L)
        val unrelatedBull = Animal(id = "toro_2", arete = "T-02", nombre = "Centauro", categoria = AnimalCategory.TORO.name, sexo = AnimalSex.MACHO.name, raza = "Gyr")

        // Half-siblings sharing sire Titan
        val halfSibSon = Animal(
            id = "hijo_1", arete = "M-10", nombre = "Hijo Uno",
            categoria = AnimalCategory.TORETE.name, sexo = AnimalSex.MACHO.name,
            madreId = "vaca_a", padreId = "toro_1"
        )
        val halfSibDaughter = Animal(
            id = "hija_2", arete = "H-11", nombre = "Hija Dos",
            categoria = AnimalCategory.NOVILLA.name, sexo = AnimalSex.HEMBRA.name,
            madreId = "vaca_b", padreId = "toro_1"
        )
        // Full sister of halfSibSon
        val fullSister = Animal(
            id = "hija_1", arete = "H-10", nombre = "Hija Uno",
            categoria = AnimalCategory.NOVILLA.name, sexo = AnimalSex.HEMBRA.name,
            madreId = "vaca_a", padreId = "toro_1"
        )
        // Calf born from mating half-siblings (expected F = 12.5%)
        val inbredFromHalfSibs = Animal(
            id = "cria_half", arete = "C-01", nombre = "Cria Media",
            categoria = AnimalCategory.TERNERO.name, sexo = AnimalSex.HEMBRA.name,
            madreId = "hija_2", padreId = "hijo_1"
        )
        // Calf born from mating full siblings (expected F = 25.0%)
        val inbredFromFullSibs = Animal(
            id = "cria_full", arete = "C-02", nombre = "Cria Herm",
            categoria = AnimalCategory.TERNERO.name, sexo = AnimalSex.MACHO.name,
            madreId = "hija_1", padreId = "hijo_1"
        )
        // Two daughters of the same external AI bull should be detected as paternal half-siblings
        val aiDaughter1 = Animal(
            id = "ia_1", arete = "IA-1", nombre = "Pajilla 1",
            categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name,
            padreNombre = "Angus Elite 404"
        )
        val aiDaughter2 = Animal(
            id = "ia_2", arete = "IA-2", nombre = "Pajilla 2",
            categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name,
            padreNombre = "  angus elite 404 "
        )

        val herd = listOf(
            bull, cowA, cowB, unrelatedBull,
            halfSibSon, halfSibDaughter, fullSister,
            inbredFromHalfSibs, inbredFromFullSibs,
            aiDaughter1, aiDaughter2
        )

        // Unrelated founder mating: 0% inbreeding
        val halfSibSonReport = buildAnimalGenealogyReport(halfSibSon, herd)
        assertEquals(0.0, halfSibSonReport.inbreedingPercent, 0.01)
        assertEquals(InbreedingRiskLevel.NULA, halfSibSonReport.inbreedingRisk)
        assertEquals("V-01 • Estrella", halfSibSonReport.pedigreeTree.mother?.label)
        assertEquals("T-01 • Titan", halfSibSonReport.pedigreeTree.father?.label)
        assertEquals(2, halfSibSonReport.pedigreeTree.offspring.size)

        // Mating recommendations for halfSibSon: unrelated cow/heifer (0%) first, related females with higher risk
        val recIds = halfSibSonReport.matingRecommendations.map { it.candidate.id }
        assertTrue(recIds.indexOf("vaca_b") < recIds.indexOf("hija_2"))
        val halfSibRec = halfSibSonReport.matingRecommendations.first { it.candidate.id == "hija_2" }
        assertEquals(25.0, halfSibRec.geneticAffinityPercent, 0.01)
        assertEquals(12.5, halfSibRec.expectedCalfInbreedingPercent, 0.01)
        assertFalse(halfSibRec.isRecommended)

        // Half-sibling offspring F = 12.5%
        val halfInbredReport = buildAnimalGenealogyReport(inbredFromHalfSibs, herd)
        assertEquals(12.5, halfInbredReport.inbreedingPercent, 0.01)
        assertEquals(InbreedingRiskLevel.ALTA, halfInbredReport.inbreedingRisk)
        assertTrue(halfInbredReport.parentsAreRelated)
        assertEquals(25.0, halfInbredReport.parentsAffinityPercent, 0.01)
        assertEquals("T-01 • Titan", halfInbredReport.pedigreeTree.maternalGrandfather?.label)
        assertEquals("T-01 • Titan", halfInbredReport.pedigreeTree.paternalGrandfather?.label)

        // Full-sibling offspring F = 25.0%
        val fullInbredReport = buildAnimalGenealogyReport(inbredFromFullSibs, herd)
        assertEquals(25.0, fullInbredReport.inbreedingPercent, 0.01)
        assertEquals(InbreedingRiskLevel.ALTA, fullInbredReport.inbreedingRisk)

        // External bull name matching half-sisters (25% genetic affinity, 12.5% expected calf F)
        val aiReport = buildAnimalGenealogyReport(aiDaughter1, herd)
        val sisterEntry = aiReport.relatives.firstOrNull { it.animal.id == "ia_2" }
        assertTrue("External AI bull should link paternal half-sisters", sisterEntry != null)
        assertEquals(25.0, sisterEntry!!.geneticAffinityPercent, 0.01)
        assertEquals(12.5, sisterEntry.expectedCalfInbreedingPercent, 0.01)
    }

    @Test
    fun detailedReportIncludesDeclaredNumeroPartosAndExcelExportsLineageColumns() {
        val cow = Animal(
            id = "v_partos",
            arete = "ARE-500",
            nombre = "Paloma",
            categoria = AnimalCategory.VACA.name,
            raza = "Holstein",
            sexo = AnimalSex.HEMBRA.name,
            numeroPartos = 4L,
            madreNombre = "Abuela Sol",
            padreNombre = "Toro Imperio"
        )
        val detailed = buildAnimalDetailedReport(
            animal = cow,
            vaccinations = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            allAnimals = listOf(cow)
        )
        assertEquals(4L, detailed.calvingReport?.declaredPreviousCalvings)
        assertEquals(0, detailed.calvingReport?.totalCalvings)

        val payload = buildDriveBackupPayload(
            animals = listOf(cow),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "local"
        )
        val xlsxBytes = buildGanadoExcelWorkbook(payload, generatedDateDisplay = "06/12/2026 09:00")
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val inventorySheetXml = entries.getValue("xl/worksheets/sheet2.xml").toString(Charsets.UTF_8)
        assertTrue(inventorySheetXml.contains("N° Partos"))
        assertTrue(inventorySheetXml.contains("Nivel Pureza"))
        assertTrue(inventorySheetXml.contains("Pureza Madre"))
        assertTrue(inventorySheetXml.contains("Pureza Padre"))
        assertTrue(inventorySheetXml.contains("Madre"))
        assertTrue(inventorySheetXml.contains("Padre"))
        assertTrue(inventorySheetXml.contains("Abuela Sol"))
        assertTrue(inventorySheetXml.contains("Toro Imperio"))
        assertTrue(inventorySheetXml.contains(">4<"))
    }

    @Test
    fun automaticGestationCalculationUsesServiceAndConfirmationDates() {
        val sameDay = calculateGestationFromDates("2026-06-01", "2026-06-01")
        assertEquals(0L, sameDay?.daysSinceService)
        assertEquals(1L, sameDay?.months)
        assertEquals("2027-03-11", sameDay?.probableCalvingDateIso)

        val twoMonths = calculateGestationFromDates("2026-06-01", "2026-08-01")
        assertEquals(61L, twoMonths?.daysSinceService)
        assertEquals(2L, twoMonths?.months)

        val eightMonths = calculateGestationFromDates("2026-01-01", "2026-09-02")
        assertEquals(8L, eightMonths?.months)

        assertNull(calculateGestationFromDates("2026-08-01", "2026-07-31"))

        assertEquals(
            "3 meses (92 días desde la inseminación)",
            formatGestationSummaryText(3L, 92L, com.example.model.ServiceType.ARTIFICIAL)
        )
        assertEquals(
            "3 meses (92 días desde la monta natural)",
            formatGestationSummaryText(3L, 92L, com.example.model.ServiceType.MONTA_NATURAL)
        )

        val insem = InseminationRecord(
            id = "ins_auto",
            vacaId = "v1",
            fechaInseminacion = "2026-03-01",
            tipoServicio = com.example.model.ServiceType.MONTA_NATURAL.name,
            toroRaza = "Brahman",
            toroPureza = BullPurityLevel.PURO_REGISTRO.name
        )
        val pregLinked = PregnancyRecord(
            id = "p_linked",
            vacaId = "v1",
            inseminationId = "ins_auto",
            fechaConfirmacion = "2026-05-01",
            fechaProbableParto = "2026-12-09",
            mesesGestacion = 1L,
            estado = PregnancyStatus.ACTIVA.name,
            toroPadre = "Brahman"
        )
        // Aunque se confirmó a los 2 meses (2026-05-01), al 2026-08-01 la gestación acumulada desde la monta es de 5 meses
        assertEquals(5L, resolvePregnancyGestationMonths(pregLinked, listOf(insem), referenceDateIso = "2026-08-01"))
        assertEquals(BullPurityLevel.PURO_REGISTRO.name, resolvePregnancySirePurity(pregLinked, listOf(insem)))

        val pregDirect = PregnancyRecord(
            id = "p_direct",
            vacaId = "v1",
            fechaInseminacion = "2026-01-10",
            fechaConfirmacion = "2026-04-15",
            fechaProbableParto = "2026-10-20",
            mesesGestacion = 2L,
            estado = PregnancyStatus.ACTIVA.name
        )
        assertEquals(6L, resolvePregnancyGestationMonths(pregDirect, referenceDateIso = "2026-07-12"))

        // En preñez finalizada se respeta la fecha de parto esperado (máx ~9 meses)
        val pregFinished = pregDirect.copy(estado = PregnancyStatus.FINALIZADA.name)
        assertEquals(9L, resolvePregnancyGestationMonths(pregFinished, referenceDateIso = "2026-12-15"))

        // En preñez perdida se detiene en la fecha de confirmación
        val pregLost = pregDirect.copy(estado = PregnancyStatus.PERDIDA.name)
        assertEquals(3L, resolvePregnancyGestationMonths(pregLost, referenceDateIso = "2026-12-15"))
    }

    @Test
    fun purityForCowsAndBullsFlowsIntoPedigreeTreeAndExpectedCalfPurity() {
        assertEquals("75% (3/4)", estimateOffspringPurityLabel(BullPurityLevel.MEDIA_SANGRE.name, BullPurityLevel.PURO_REGISTRO.name))
        assertEquals("87.5% (7/8)", estimateOffspringPurityLabel(BullPurityLevel.TRES_CUARTOS.name, BullPurityLevel.PURO_REGISTRO.name))
        assertEquals("62.5% (5/8)", estimateOffspringPurityLabel(BullPurityLevel.MEDIA_SANGRE.name, BullPurityLevel.TRES_CUARTOS.name))

        val sireBull = Animal(
            id = "bull_puro",
            arete = "T-100",
            nombre = "Rey Puro",
            categoria = AnimalCategory.TORO.name,
            sexo = AnimalSex.MACHO.name,
            raza = "Gyr",
            nivelPureza = BullPurityLevel.PURO_REGISTRO.name
        )
        val damCow = Animal(
            id = "cow_f1",
            arete = "V-50",
            nombre = "Lucero",
            categoria = AnimalCategory.VACA.name,
            sexo = AnimalSex.HEMBRA.name,
            raza = "Girolando",
            nivelPureza = BullPurityLevel.MEDIA_SANGRE.name,
            madreNombre = "Abuela Externa",
            madrePureza = BullPurityLevel.COMERCIAL.name,
            padreNombre = "Toro Fundador",
            padrePureza = BullPurityLevel.PURO_REGISTRO.name
        )
        val daughter = Animal(
            id = "heifer_34",
            arete = "H-75",
            nombre = "Estrella 3/4",
            categoria = AnimalCategory.NOVILLA.name,
            sexo = AnimalSex.HEMBRA.name,
            raza = "Girolando",
            nivelPureza = BullPurityLevel.TRES_CUARTOS.name,
            madreId = "cow_f1",
            padreId = "bull_puro"
        )
        val herd = listOf(sireBull, damCow, daughter)

        assertEquals(BullPurityLevel.MEDIA_SANGRE.name, resolveDamPurity(daughter, herd))
        assertEquals(BullPurityLevel.PURO_REGISTRO.name, resolveSirePurity(daughter, herd))
        assertEquals(BullPurityLevel.COMERCIAL.name, resolveDamPurity(damCow, herd))
        assertEquals(BullPurityLevel.PURO_REGISTRO.name, resolveSirePurity(damCow, herd))

        val report = buildAnimalGenealogyReport(daughter, herd)
        assertEquals(BullPurityLevel.TRES_CUARTOS.name, report.pedigreeTree.subject.purity)
        assertEquals(BullPurityLevel.MEDIA_SANGRE.name, report.pedigreeTree.mother?.purity)
        assertEquals(BullPurityLevel.PURO_REGISTRO.name, report.pedigreeTree.father?.purity)
        assertEquals(BullPurityLevel.COMERCIAL.name, report.pedigreeTree.maternalGrandmother?.purity)
        assertEquals(BullPurityLevel.PURO_REGISTRO.name, report.pedigreeTree.maternalGrandfather?.purity)
        assertTrue(report.pedigreeTree.subject.subtitle.contains("75% (3/4)"))

        val damReport = buildAnimalGenealogyReport(damCow, herd)
        val recForDamWithBull = damReport.matingRecommendations.first { it.candidate.id == "bull_puro" }
        assertEquals("75% (3/4)", recForDamWithBull.expectedCalfPurityLabel)
        assertEquals("100% Puro", resolveBullPurityDisplay(damReport.pedigreeTree.father?.purity.orEmpty()))
        assertEquals(BullPurityLevel.TRES_CUARTOS.name, damReport.pedigreeTree.offspring.first().purity)
    }

    @Test
    fun sprayBathReportBuildsAnimalHistoryAndComponentBreakdown() {
        val cow = Animal(
            id = "vaca_bano",
            arete = "V-88",
            nombre = "Brisa",
            categoria = AnimalCategory.VACA.name,
            sexo = AnimalSex.HEMBRA.name
        )
        val sprayBaths = listOf(
            SprayBathRecord(
                id = "sb1",
                animalId = "vaca_bano",
                animalArete = "V-88",
                animalNombre = "Brisa",
                componente = "Amitraz",
                dosis = "1 ml/L",
                fechaAplicacion = "2026-10-05"
            ),
            SprayBathRecord(
                id = "sb2",
                animalId = "vaca_bano",
                animalArete = "V-88",
                animalNombre = "Brisa",
                componente = "Cipermetrina",
                dosis = "20 ml / 20 L",
                fechaAplicacion = "2026-12-01"
            ),
            SprayBathRecord(
                id = "sb3",
                animalId = "vaca_bano",
                animalArete = "V-88",
                animalNombre = "Brisa",
                componente = "Amitraz",
                dosis = "1 ml/L",
                fechaAplicacion = "2026-11-10"
            ),
            SprayBathRecord(
                id = "sb_other",
                animalId = "otro_animal",
                animalArete = "T-02",
                animalNombre = "Toro",
                componente = "Coumafos",
                dosis = "1.5 ml/L",
                fechaAplicacion = "2026-12-02"
            )
        )

        val report = buildAnimalDetailedReport(
            animal = cow,
            vaccinations = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sprayBaths = sprayBaths
        )

        assertEquals(3, report.sprayBathReport.totalBaths)
        assertEquals(2, report.sprayBathReport.uniqueComponentsCount)
        assertEquals("2026-12-01", report.sprayBathReport.lastBathDate)
        assertEquals(listOf("sb2", "sb3", "sb1"), report.sprayBathReport.records.map { it.id })
        assertEquals("Amitraz", report.sprayBathReport.componentBreakdown[0].label)
        assertEquals(2, report.sprayBathReport.componentBreakdown[0].count)
        assertEquals(66.67, report.sprayBathReport.componentBreakdown[0].percent, 0.1)
    }

    @Test
    fun groupSelectionHelpersBuildCategoryEngordeReproPresetsAndToggleCleanly() {
        val herd = listOf(
            Animal(id = "v1", arete = "A-01", nombre = "Luna", categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name, raza = "Holstein", estadoReproductivo = ReproductiveStatus.VACIA.name),
            Animal(id = "v2", arete = "A-02", nombre = "Sol", categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name, raza = "Gyr", estadoReproductivo = ReproductiveStatus.INSEMINADA.name),
            Animal(id = "n1", arete = "N-01", nombre = "Canela", categoria = AnimalCategory.NOVILLA.name, sexo = AnimalSex.HEMBRA.name, raza = "Brahman", estadoReproductivo = ReproductiveStatus.VACIA.name),
            Animal(id = "e1", arete = "E-01", nombre = "Novillo 1", categoria = AnimalCategory.ENGORDE.name, clasificacionEngorde = EngordeClassification.PROPIOS.name, sexo = AnimalSex.MACHO.name, raza = "Nelore"),
            Animal(id = "e2", arete = "E-02", nombre = "Novillo 2", categoria = AnimalCategory.ENGORDE.name, clasificacionEngorde = EngordeClassification.NEGOCIO.name, sexo = AnimalSex.MACHO.name, raza = "Angus")
        )

        val generalGroups = buildAnimalSelectionGroups(herd, showReproGroups = false)
        assertEquals("Todos (5)", generalGroups.first { it.id == "all" }.label)
        assertEquals(setOf("v1", "v2"), generalGroups.first { it.id == "cat_VACA" }.animalIds)
        assertEquals(setOf("e1"), generalGroups.first { it.id == "engorde_propios" }.animalIds)
        assertEquals(setOf("e2"), generalGroups.first { it.id == "engorde_negocio" }.animalIds)
        assertFalse(generalGroups.any { it.id == "repro_vacias" })

        val reproGroups = buildAnimalSelectionGroups(
            herd.filter { it.sexo == AnimalSex.HEMBRA.name },
            showReproGroups = true
        )
        assertEquals(setOf("v1", "n1"), reproGroups.first { it.id == "repro_vacias" }.animalIds)
        assertEquals(setOf("v2"), reproGroups.first { it.id == "repro_inseminadas" }.animalIds)

        // Toggling a partially selected group completes it; toggling a fully selected group removes it
        val afterFirstToggle = toggleGroupSelection(setOf("v1"), setOf("v1", "v2"))
        assertEquals(setOf("v1", "v2"), afterFirstToggle)
        val afterSecondToggle = toggleGroupSelection(afterFirstToggle, setOf("v1", "v2"))
        assertEquals(emptySet<String>(), afterSecondToggle)

        // Filtering matches arete, nombre, raza, or category label
        assertEquals(listOf("e2"), filterAnimalsForPicker(herd, "angus").map { it.id })
        assertEquals(listOf("v1", "v2"), filterAnimalsForPicker(herd, "vaca").map { it.id })
    }

    @Test
    fun formDismissActionProtectsUnsavedDraftsAndActiveSaves() {
        assertEquals(
            FormDismissAction.DISMISS,
            resolveFormDismissAction(hasUnsavedChanges = false, isSaving = false)
        )
        assertEquals(
            FormDismissAction.PROMPT_DISCARD,
            resolveFormDismissAction(hasUnsavedChanges = true, isSaving = false)
        )
        assertEquals(
            FormDismissAction.IGNORE,
            resolveFormDismissAction(hasUnsavedChanges = false, isSaving = true)
        )
        assertEquals(
            FormDismissAction.IGNORE,
            resolveFormDismissAction(hasUnsavedChanges = true, isSaving = true)
        )
    }
}
