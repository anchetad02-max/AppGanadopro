package com.example.drive

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.EngordeClassification
import com.example.model.InseminationResult
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.ServiceType
import com.example.model.buildEngordeAnimalReport
import com.example.model.daysBetweenIsoUtc
import com.example.model.formatAnimalLabel
import com.example.model.resolveBullPurityDisplay
import com.example.model.resolveDamPurity
import com.example.model.resolvePregnancyGestationMonths
import com.example.model.resolvePregnancyServiceDate
import com.example.model.resolvePregnancyServiceType
import com.example.model.resolvePregnancySirePurity
import com.example.model.resolveSirePurity
import com.example.model.todayIsoDateUtc
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

const val DRIVE_EXCEL_FILE_NAME = "GanadoPro_Libro_Completo.xlsx"
const val DRIVE_EXCEL_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

private sealed interface ExcelCell {
    val styleIndex: Int

    data class Text(val value: String, override val styleIndex: Int = 0) : ExcelCell
    data class Decimal(val value: Double, override val styleIndex: Int = 3) : ExcelCell
    data class Whole(val value: Long, override val styleIndex: Int = 5) : ExcelCell
}

private data class ExcelSheet(
    val name: String,
    val headers: List<String>,
    val rows: List<List<ExcelCell>>,
    val freezeHeaderRow: Boolean = true
)

fun buildGanadoExcelWorkbook(
    payload: GanadoDriveBackupPayload,
    generatedDateDisplay: String = currentDisplayTimestamp()
): ByteArray {
    val domain = payload.toDomainLists()
    val animalsById = domain.animals.associateBy { it.id }

    val sheets = listOf(
        buildSummarySheet(payload, domain, generatedDateDisplay),
        buildInventorySheet(domain),
        buildWeightsAndEngordeSheet(domain, animalsById),
        buildVaccinationsSheet(domain, animalsById),
        buildInseminationsSheet(domain),
        buildPregnanciesSheet(domain),
        buildCalvingsSheet(domain)
    )

    val out = ByteArrayOutputStream(16_384)
    ZipOutputStream(out).use { zip ->
        writeZipTextEntry(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
        writeZipTextEntry(zip, "_rels/.rels", buildRootRelsXml())
        writeZipTextEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
        writeZipTextEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
        writeZipTextEntry(zip, "xl/styles.xml", buildStylesXml())
        sheets.forEachIndexed { index, sheet ->
            writeZipTextEntry(
                zip,
                "xl/worksheets/sheet${index + 1}.xml",
                buildWorksheetXml(sheet)
            )
        }
    }
    return out.toByteArray()
}

fun createShareExcelIntent(
    context: Context,
    payload: GanadoDriveBackupPayload
): Result<Intent> = runCatching {
    val bytes = buildGanadoExcelWorkbook(payload)
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, DRIVE_EXCEL_FILE_NAME)
    outFile.writeBytes(bytes)
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = DRIVE_EXCEL_MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Libro Excel GanadoPro")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    Intent.createChooser(sendIntent, "Exportar libro completo de Excel")
}

private fun buildSummarySheet(
    payload: GanadoDriveBackupPayload,
    domain: BackupDomainLists,
    generatedDateDisplay: String
): ExcelSheet {
    val headers = listOf("Sección / Indicador", "Valor", "Detalle")
    val rows = mutableListOf<List<ExcelCell>>()

    fun addHighlight(label: String, value: Long, detail: String) {
        rows += listOf(
            ExcelCell.Text(label, styleIndex = 2),
            ExcelCell.Whole(value, styleIndex = 10),
            ExcelCell.Text(detail, styleIndex = 2)
        )
    }

    fun addTextRow(label: String, value: String, detail: String, zebra: Boolean) {
        val textStyle = if (zebra) 6 else 0
        rows += listOf(
            ExcelCell.Text(label, styleIndex = textStyle),
            ExcelCell.Text(value, styleIndex = textStyle),
            ExcelCell.Text(detail, styleIndex = textStyle)
        )
    }

    fun addIntRow(label: String, value: Long, detail: String, zebra: Boolean) {
        val textStyle = if (zebra) 6 else 0
        val intStyle = if (zebra) 9 else 5
        rows += listOf(
            ExcelCell.Text(label, styleIndex = textStyle),
            ExcelCell.Whole(value, styleIndex = intStyle),
            ExcelCell.Text(detail, styleIndex = textStyle)
        )
    }

    fun addDecimalRow(label: String, value: Double, detail: String, zebra: Boolean) {
        val textStyle = if (zebra) 6 else 0
        val decStyle = if (zebra) 7 else 3
        rows += listOf(
            ExcelCell.Text(label, styleIndex = textStyle),
            ExcelCell.Decimal(value, styleIndex = decStyle),
            ExcelCell.Text(detail, styleIndex = textStyle)
        )
    }

    if (payload.farmName.isNotBlank()) {
        addTextRow("Finca / Ganadería", payload.farmName, "Nombre de la finca", false)
    }
    if (payload.ownerName.isNotBlank()) {
        addTextRow("Propietario", payload.ownerName, "Responsable del hato", true)
    }
    addTextRow("Generado", generatedDateDisplay, "Libro completo de Excel (.xlsx)", false)
    addTextRow(
        "Origen de datos",
        if (payload.sourceMode == "cloud") "Nube (Firebase + Local)" else "Almacenamiento local",
        payload.exportedAtIso.ifBlank { todayIsoDateUtc() },
        true
    )
    addHighlight("Total de registros", payload.totalRecordCount().toLong(), "Todas las hojas del libro")

    addHighlight("Inventario de animales", domain.animals.size.toLong(), "Desglose por categoría")
    AnimalCategory.entries.forEachIndexed { idx, category ->
        val count = domain.animals.count { it.categoria == category.name }.toLong()
        addIntRow("• ${category.label}", count, "Cabezas registradas", idx % 2 == 1)
    }

    val weightedAnimals = domain.animals.filter { it.pesoActualKg > 0.0 }
    val avgWeight = if (weightedAnimals.isNotEmpty()) {
        weightedAnimals.map { it.pesoActualKg }.average()
    } else 0.0
    addDecimalRow("Peso promedio del hato (kg)", avgWeight, "${weightedAnimals.size} animales con peso", false)

    val engordeAnimals = domain.animals.filter { it.categoria == AnimalCategory.ENGORDE.name }
    val propiosEngorde = engordeAnimals.count {
        EngordeClassification.fromRaw(it.clasificacionEngorde) == EngordeClassification.PROPIOS
    }.toLong()
    val negocioEngorde = engordeAnimals.count {
        EngordeClassification.fromRaw(it.clasificacionEngorde) == EngordeClassification.NEGOCIO
    }.toLong()
    val engordeReports = engordeAnimals.map {
        buildEngordeAnimalReport(it, domain.weights, domain.vaccinations)
    }
    val engordeGains = engordeReports.mapNotNull { it.totalGainKg }
    val engordeAdgs = engordeReports.mapNotNull { it.averageDailyGainKg }
    addHighlight("Módulo Engorde y Pesajes", engordeAnimals.size.toLong(), "Animales en engorde")
    addIntRow("• Engorde: Propios", propiosEngorde, "Clasificación Propios", false)
    addIntRow("• Engorde: Negocio", negocioEngorde, "Clasificación Negocio", true)
    addIntRow("Total de pesajes registrados", domain.weights.size.toLong(), "Incluye historial de pesadas", false)
    if (engordeGains.isNotEmpty()) {
        addDecimalRow(
            "Ganancia promedio en engorde (kg)",
            engordeGains.average(),
            "${engordeGains.size} animales con 2+ pesadas",
            true
        )
    }
    if (engordeAdgs.isNotEmpty()) {
        addDecimalRow(
            "Ganancia diaria promedio (kg/día)",
            engordeAdgs.average(),
            "Promedio entre primera y última pesada",
            false
        )
    }

    addHighlight("Sanidad y Reproducción", domain.vaccinations.size.toLong(), "Vacunas aplicadas")
    addIntRow("Inseminaciones registradas", domain.inseminations.size.toLong(), "Historial de servicios", false)
    val positiveInsem = domain.inseminations.count { it.resultado == InseminationResult.POSITIVA.name }.toLong()
    addIntRow("Inseminaciones positivas", positiveInsem, "Confirmadas con preñez", true)
    val activePreg = domain.pregnancies.count {
        it.estado == PregnancyStatus.ACTIVA.name || it.estado == PregnancyStatus.PROXIMA_PARTO.name
    }.toLong()
    addIntRow("Vacas en preñez activa", activePreg, "${domain.pregnancies.size} registros totales", false)
    addIntRow("Partos registrados", domain.calvings.size.toLong(), "Historial de partos", true)

    return ExcelSheet(name = "Resumen", headers = headers, rows = rows, freezeHeaderRow = true)
}

private fun buildInventorySheet(domain: BackupDomainLists): ExcelSheet {
    val headers = listOf(
        "ID",
        "Nombre / Código / Arete",
        "Categoría",
        "Clasificación Engorde",
        "Raza",
        "Sexo",
        "Fecha de Registro",
        "Fecha de Nacimiento",
        "Peso Actual (kg)",
        "Último Pesaje",
        "Estado Reproductivo",
        "N° Partos",
        "Prom. Leche (kg/día)",
        "Fecha Probable Parto",
        "Madre",
        "Padre",
        "Nivel Pureza",
        "Pureza Madre",
        "Pureza Padre",
        "Notas"
    )
    val sorted = domain.animals.sortedBy {
        formatAnimalLabel(it.arete, it.nombre).lowercase(Locale.getDefault())
    }
    val animalById = domain.animals.associateBy { it.id }
    val rows = if (sorted.isEmpty()) {
        listOf(emptyInfoRow(headers.size, "Sin animales registrados"))
    } else {
        sorted.mapIndexed { idx, a ->
            val zebra = idx % 2 == 1
            val ts = if (zebra) 6 else 0
            val ds = if (zebra) 7 else 3
            val isMaleOrEngorde = a.categoria == AnimalCategory.ENGORDE.name || a.sexo == AnimalSex.MACHO.name
            val isCow = a.categoria == AnimalCategory.VACA.name && a.sexo == AnimalSex.HEMBRA.name
            val engordeClass = if (a.categoria == AnimalCategory.ENGORDE.name) {
                EngordeClassification.fromRaw(a.clasificacionEngorde).label
            } else ""
            val madreText = a.madreId.takeIf { it.isNotBlank() }?.let { id ->
                animalById[id]?.let { formatAnimalLabel(it.arete, it.nombre) }
            } ?: a.madreNombre
            val padreText = a.padreId.takeIf { it.isNotBlank() }?.let { id ->
                animalById[id]?.let { formatAnimalLabel(it.arete, it.nombre) }
            } ?: a.padreNombre
            val animalPurityText = resolveBullPurityDisplay(a.nivelPureza)
            val motherPurityText = resolveBullPurityDisplay(resolveDamPurity(a, domain.animals))
            val fatherPurityText = resolveBullPurityDisplay(resolveSirePurity(a, domain.animals))
            listOf(
                ExcelCell.Text(a.id, ts),
                ExcelCell.Text(formatAnimalLabel(a.arete, a.nombre), ts),
                ExcelCell.Text(AnimalCategory.fromRaw(a.categoria).label, ts),
                ExcelCell.Text(engordeClass, ts),
                ExcelCell.Text(a.raza, ts),
                ExcelCell.Text(AnimalSex.fromRaw(a.sexo).label, ts),
                ExcelCell.Text(a.fechaRegistro, ts),
                ExcelCell.Text(a.fechaNacimiento, ts),
                if (a.pesoActualKg > 0.0) ExcelCell.Decimal(a.pesoActualKg, ds) else ExcelCell.Text("", ts),
                ExcelCell.Text(a.fechaUltimoPeso, ts),
                ExcelCell.Text(
                    if (isMaleOrEngorde) ReproductiveStatus.NO_APLICA.label else ReproductiveStatus.fromRaw(a.estadoReproductivo).label,
                    ts
                ),
                if (isCow) ExcelCell.Whole(a.numeroPartos, if (zebra) 8 else 2) else ExcelCell.Text("", ts),
                if (isCow && a.promedioLecheKgDia > 0.0) ExcelCell.Decimal(a.promedioLecheKgDia, ds) else ExcelCell.Text("", ts),
                ExcelCell.Text(a.fechaProbableParto, ts),
                ExcelCell.Text(madreText, ts),
                ExcelCell.Text(padreText, ts),
                ExcelCell.Text(animalPurityText, ts),
                ExcelCell.Text(motherPurityText, ts),
                ExcelCell.Text(fatherPurityText, ts),
                ExcelCell.Text(a.notas, ts)
            )
        }
    }
    return ExcelSheet(name = "Inventario", headers = headers, rows = rows)
}

private fun buildWeightsAndEngordeSheet(
    domain: BackupDomainLists,
    animalsById: Map<String, Animal>
): ExcelSheet {
    val headers = listOf(
        "Animal",
        "Categoría",
        "Clasificación Engorde",
        "N° Pesada",
        "Fecha de Registro Animal",
        "Fecha de Pesaje",
        "Días desde 1er Registro",
        "Peso (kg)",
        "Ganancia vs Anterior (kg)",
        "Ganancia vs Anterior (%)",
        "Días entre Pesadas",
        "Ganancia Diaria (kg/día)",
        "Ganancia Acumulada (kg)",
        "Ganancia Acumulada (%)",
        "Notas"
    )

    val rows = mutableListOf<List<ExcelCell>>()
    val weightsByAnimal = domain.weights.groupBy { it.animalId }

    val orderedAnimalIds = weightsByAnimal.keys.sortedBy { animalId ->
        val animal = animalsById[animalId]
        val isEngorde = animal?.categoria == AnimalCategory.ENGORDE.name
        val label = animal?.let { formatAnimalLabel(it.arete, it.nombre) }
            ?: weightsByAnimal[animalId]?.firstOrNull()?.let {
                formatAnimalLabel(it.animalArete, it.animalNombre)
            }.orEmpty()
        "${if (isEngorde) "0" else "1"}_${label.lowercase(Locale.getDefault())}"
    }

    var rowIdx = 0
    for (animalId in orderedAnimalIds) {
        val rawAnimalWeights = weightsByAnimal[animalId].orEmpty()
        val firstSample = rawAnimalWeights.firstOrNull()
        val animal = animalsById[animalId] ?: Animal(
            id = animalId,
            arete = firstSample?.animalArete.orEmpty(),
            nombre = firstSample?.animalNombre.orEmpty(),
            categoria = AnimalCategory.VACA.name,
            fechaRegistro = rawAnimalWeights.minOfOrNull { it.fechaPesaje }.orEmpty()
        )
        val report = buildEngordeAnimalReport(
            animal = animal,
            allWeights = rawAnimalWeights,
            allVaccinations = emptyList()
        )
        val animalLabel = formatAnimalLabel(animal.arete, animal.nombre)
        val catLabel = AnimalCategory.fromRaw(animal.categoria).label
        val engordeClass = if (animal.categoria == AnimalCategory.ENGORDE.name) {
            EngordeClassification.fromRaw(animal.clasificacionEngorde).label
        } else ""

        for (step in report.weightSteps) {
            val zebra = rowIdx % 2 == 1
            val ts = if (zebra) 6 else 0
            val ds1 = if (zebra) 7 else 3
            val ds2 = if (zebra) 8 else 4
            val isWhole = if (zebra) 9 else 5

            val daysSinceFirst = step.daysSinceFirstRecord
                ?: daysBetweenIsoUtc(report.firstRecordDateIso, step.record.fechaPesaje)

            rows += listOf(
                ExcelCell.Text(animalLabel, ts),
                ExcelCell.Text(catLabel, ts),
                ExcelCell.Text(engordeClass, ts),
                ExcelCell.Whole(step.stepNumber.toLong(), isWhole),
                ExcelCell.Text(report.firstRecordDateIso, ts),
                ExcelCell.Text(step.record.fechaPesaje, ts),
                daysSinceFirst?.let { ExcelCell.Whole(it, isWhole) } ?: ExcelCell.Text("", ts),
                ExcelCell.Decimal(step.record.pesoKg, ds1),
                step.gainFromPreviousKg?.let { ExcelCell.Decimal(it, ds1) } ?: ExcelCell.Text("", ts),
                step.gainPercentFromPrevious?.let { ExcelCell.Decimal(it, ds1) } ?: ExcelCell.Text("", ts),
                step.daysFromPrevious?.let { ExcelCell.Whole(it, isWhole) } ?: ExcelCell.Text("", ts),
                step.dailyGainKg?.let { ExcelCell.Decimal(it, ds2) } ?: ExcelCell.Text("", ts),
                ExcelCell.Decimal(step.totalGainFromStartKg, ds1),
                step.totalGainFromStartPercent?.let { ExcelCell.Decimal(it, ds1) } ?: ExcelCell.Text("", ts),
                ExcelCell.Text(step.record.notas, ts)
            )
            rowIdx++
        }
    }

    if (rows.isEmpty()) {
        rows += emptyInfoRow(headers.size, "Sin pesajes registrados")
    }
    return ExcelSheet(name = "Engorde y Pesajes", headers = headers, rows = rows)
}

private fun buildVaccinationsSheet(
    domain: BackupDomainLists,
    animalsById: Map<String, Animal>
): ExcelSheet {
    val headers = listOf(
        "ID",
        "Animal",
        "Categoría",
        "Vacuna",
        "Dosis",
        "Lote Vacuna",
        "Fecha Aplicación",
        "Próxima Dosis",
        "Veterinario",
        "Observaciones"
    )
    val sorted = domain.vaccinations.sortedByDescending { it.fechaAplicacion }
    val rows = if (sorted.isEmpty()) {
        listOf(emptyInfoRow(headers.size, "Sin vacunaciones registradas"))
    } else {
        sorted.mapIndexed { idx, v ->
            val ts = if (idx % 2 == 1) 6 else 0
            val catLabel = animalsById[v.animalId]?.let { AnimalCategory.fromRaw(it.categoria).label }.orEmpty()
            listOf(
                ExcelCell.Text(v.id, ts),
                ExcelCell.Text(formatAnimalLabel(v.animalArete, v.animalNombre), ts),
                ExcelCell.Text(catLabel, ts),
                ExcelCell.Text(v.vacuna, ts),
                ExcelCell.Text(v.dosis, ts),
                ExcelCell.Text(v.loteVacuna, ts),
                ExcelCell.Text(v.fechaAplicacion, ts),
                ExcelCell.Text(v.proximaDosis, ts),
                ExcelCell.Text(v.veterinario, ts),
                ExcelCell.Text(v.observaciones, ts)
            )
        }
    }
    return ExcelSheet(name = "Vacunaciones", headers = headers, rows = rows)
}

private fun buildInseminationsSheet(domain: BackupDomainLists): ExcelSheet {
    val headers = listOf(
        "ID",
        "Vaca / Novilla",
        "Fecha Inseminación",
        "Tipo Servicio",
        "Toro / Raza",
        "Pureza Toro",
        "Código Pajilla",
        "Inseminador",
        "Fecha Chequeo Preñez",
        "Resultado",
        "Notas"
    )
    val sorted = domain.inseminations.sortedByDescending { it.fechaInseminacion }
    val rows = if (sorted.isEmpty()) {
        listOf(emptyInfoRow(headers.size, "Sin inseminaciones registradas"))
    } else {
        sorted.mapIndexed { idx, ins ->
            val ts = if (idx % 2 == 1) 6 else 0
            listOf(
                ExcelCell.Text(ins.id, ts),
                ExcelCell.Text(formatAnimalLabel(ins.vacaArete, ins.vacaNombre), ts),
                ExcelCell.Text(ins.fechaInseminacion, ts),
                ExcelCell.Text(ServiceType.fromRaw(ins.tipoServicio).label, ts),
                ExcelCell.Text(ins.toroRaza, ts),
                ExcelCell.Text(resolveBullPurityDisplay(ins.toroPureza), ts),
                ExcelCell.Text(ins.codigoPajilla, ts),
                ExcelCell.Text(ins.inseminador, ts),
                ExcelCell.Text(ins.fechaChequeoPrenez, ts),
                ExcelCell.Text(InseminationResult.fromRaw(ins.resultado).label, ts),
                ExcelCell.Text(ins.notas, ts)
            )
        }
    }
    return ExcelSheet(name = "Inseminaciones", headers = headers, rows = rows)
}

private fun buildPregnanciesSheet(domain: BackupDomainLists): ExcelSheet {
    val headers = listOf(
        "ID",
        "Vaca / Novilla",
        "Fecha Servicio",
        "Fecha Confirmación",
        "Fecha Probable Parto",
        "Meses Gestación",
        "Tipo Servicio",
        "Toro Padre",
        "Pureza Toro",
        "Estado",
        "Notas"
    )
    val sorted = domain.pregnancies.sortedBy { it.fechaProbableParto }
    val rows = if (sorted.isEmpty()) {
        listOf(emptyInfoRow(headers.size, "Sin registros de preñez"))
    } else {
        sorted.mapIndexed { idx, p ->
            val ts = if (idx % 2 == 1) 6 else 0
            val ws = if (idx % 2 == 1) 9 else 5
            val serviceLabel = resolvePregnancyServiceType(p, domain.inseminations)?.label.orEmpty()
            val serviceDate = resolvePregnancyServiceDate(p, domain.inseminations)
            val resolvedMonths = resolvePregnancyGestationMonths(p, domain.inseminations)
            val sirePurity = resolveBullPurityDisplay(
                resolvePregnancySirePurity(p, domain.inseminations, domain.animals)
            )
            listOf(
                ExcelCell.Text(p.id, ts),
                ExcelCell.Text(formatAnimalLabel(p.vacaArete, p.vacaNombre), ts),
                ExcelCell.Text(serviceDate, ts),
                ExcelCell.Text(p.fechaConfirmacion, ts),
                ExcelCell.Text(p.fechaProbableParto, ts),
                ExcelCell.Whole(resolvedMonths, ws),
                ExcelCell.Text(serviceLabel, ts),
                ExcelCell.Text(p.toroPadre, ts),
                ExcelCell.Text(sirePurity, ts),
                ExcelCell.Text(PregnancyStatus.fromRaw(p.estado).label, ts),
                ExcelCell.Text(p.notas, ts)
            )
        }
    }
    return ExcelSheet(name = "Preñez", headers = headers, rows = rows)
}

private fun buildCalvingsSheet(domain: BackupDomainLists): ExcelSheet {
    val headers = listOf(
        "ID",
        "Vaca / Novilla",
        "Fecha Parto",
        "Estado Parto",
        "Tipo Parto",
        "Crías Vivas",
        "Sexo Cría",
        "Peso Cría (kg)",
        "Observaciones"
    )
    val sorted = domain.calvings.sortedByDescending { it.fechaParto }
    val rows = if (sorted.isEmpty()) {
        listOf(emptyInfoRow(headers.size, "Sin partos registrados"))
    } else {
        sorted.mapIndexed { idx, c ->
            val ts = if (idx % 2 == 1) 6 else 0
            val ws = if (idx % 2 == 1) 9 else 5
            val ds = if (idx % 2 == 1) 7 else 3
            listOf(
                ExcelCell.Text(c.id, ts),
                ExcelCell.Text(formatAnimalLabel(c.vacaArete, c.vacaNombre), ts),
                ExcelCell.Text(c.fechaParto, ts),
                ExcelCell.Text(CalvingStatus.fromRaw(c.estadoParto).label, ts),
                ExcelCell.Text(CalvingType.fromRaw(c.tipoParto).label, ts),
                ExcelCell.Whole(c.criasVivas, ws),
                ExcelCell.Text(CalfSex.fromRaw(c.sexoCria).label, ts),
                if (c.pesoCriaKg > 0.0) ExcelCell.Decimal(c.pesoCriaKg, ds) else ExcelCell.Text("", ts),
                ExcelCell.Text(c.observaciones, ts)
            )
        }
    }
    return ExcelSheet(name = "Partos", headers = headers, rows = rows)
}

private fun emptyInfoRow(columnCount: Int, message: String): List<ExcelCell> =
    List(columnCount) { idx ->
        ExcelCell.Text(if (idx == 0) message else "", styleIndex = 0)
    }

private fun writeZipTextEntry(zip: ZipOutputStream, entryName: String, content: String) {
    zip.putNextEntry(ZipEntry(entryName))
    zip.write(content.toByteArray(Charsets.UTF_8))
    zip.closeEntry()
}

private fun buildContentTypesXml(sheetCount: Int): String = buildString {
    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
    append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
    append("""<Default Extension="xml" ContentType="application/xml"/>""")
    append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
    append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
    for (i in 1..sheetCount) {
        append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
    }
    append("""</Types>""")
}

private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

private fun buildWorkbookXml(sheets: List<ExcelSheet>): String = buildString {
    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
    append("""<sheets>""")
    sheets.forEachIndexed { idx, sheet ->
        val safeName = sanitizeSheetName(sheet.name)
        append("""<sheet name="${escapeXml(safeName)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
    }
    append("""</sheets>""")
    append("""</workbook>""")
}

private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
    for (i in 1..sheetCount) {
        append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
    }
    append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
    append("""</Relationships>""")
}

private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<numFmts count="3">
  <numFmt numFmtId="164" formatCode="0.00"/>
  <numFmt numFmtId="165" formatCode="#,##0.0"/>
  <numFmt numFmtId="166" formatCode="#,##0"/>
</numFmts>
<fonts count="3">
  <font><sz val="11"/><color rgb="FF0E1B2A"/><name val="Calibri"/></font>
  <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  <font><b/><sz val="11"/><color rgb="FF0F4C81"/><name val="Calibri"/></font>
</fonts>
<fills count="5">
  <fill><patternFill patternType="none"/></fill>
  <fill><patternFill patternType="gray125"/></fill>
  <fill><patternFill patternType="solid"><fgColor rgb="FF0F4C81"/></patternFill></fill>
  <fill><patternFill patternType="solid"><fgColor rgb="FFD6E6FF"/></patternFill></fill>
  <fill><patternFill patternType="solid"><fgColor rgb="FFF4F8FC"/></patternFill></fill>
</fills>
<borders count="2">
  <border><left/><right/><top/><bottom/><diagonal/></border>
  <border>
    <left style="thin"><color rgb="FFD0DCE8"/></left>
    <right style="thin"><color rgb="FFD0DCE8"/></right>
    <top style="thin"><color rgb="FFD0DCE8"/></top>
    <bottom style="thin"><color rgb="FFD0DCE8"/></bottom>
    <diagonal/>
  </border>
</borders>
<cellStyleXfs count="1">
  <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
</cellStyleXfs>
<cellXfs count="12">
  <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyAlignment="1"><alignment vertical="center"/></xf>
  <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
  <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
  <xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  <xf numFmtId="166" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  <xf numFmtId="0" fontId="0" fillId="4" borderId="1" xfId="0" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>
  <xf numFmtId="165" fontId="0" fillId="4" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  <xf numFmtId="164" fontId="0" fillId="4" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  <xf numFmtId="166" fontId="0" fillId="4" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  <xf numFmtId="166" fontId="2" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  <xf numFmtId="165" fontId="2" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
</cellXfs>
<cellStyles count="1">
  <cellStyle name="Normal" xfId="0" builtinId="0"/>
</cellStyles>
</styleSheet>"""

private fun buildWorksheetXml(sheet: ExcelSheet): String = buildString(8192) {
    val colCount = sheet.headers.size
    val maxLens = IntArray(colCount) { idx -> sheet.headers[idx].length }
    for (row in sheet.rows) {
        for (c in 0 until minOf(colCount, row.size)) {
            val cellLen = when (val cell = row[c]) {
                is ExcelCell.Text -> cell.value.length
                is ExcelCell.Decimal -> String.format(Locale.US, "%.2f", cell.value).length
                is ExcelCell.Whole -> cell.value.toString().length
            }
            if (cellLen > maxLens[c]) maxLens[c] = cellLen
        }
    }

    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
    if (sheet.freezeHeaderRow) {
        append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
    }
    append("""<cols>""")
    for (c in 0 until colCount) {
        val width = (maxLens[c] + 4).coerceIn(12, 42)
        append("""<col min="${c + 1}" max="${c + 1}" width="$width" customWidth="1"/>""")
    }
    append("""</cols>""")
    append("""<sheetData>""")

    // Header row (Row 1)
    append("""<row r="1" ht="24" customHeight="1">""")
    sheet.headers.forEachIndexed { colIdx, title ->
        val ref = "${columnLetter(colIdx)}1"
        append("""<c r="$ref" t="inlineStr" s="1"><is><t xml:space="preserve">${escapeXml(title)}</t></is></c>""")
    }
    append("""</row>""")

    // Data rows (Row 2+)
    sheet.rows.forEachIndexed { rIdx, row ->
        val rowNum = rIdx + 2
        append("""<row r="$rowNum">""")
        for (cIdx in 0 until minOf(colCount, row.size)) {
            val ref = "${columnLetter(cIdx)}$rowNum"
            when (val cell = row[cIdx]) {
                is ExcelCell.Text -> {
                    append("""<c r="$ref" t="inlineStr" s="${cell.styleIndex}"><is><t xml:space="preserve">${escapeXml(cell.value)}</t></is></c>""")
                }
                is ExcelCell.Decimal -> {
                    val numStr = if (cell.value.isFinite()) {
                        String.format(Locale.US, "%.4f", cell.value).trimEnd('0').trimEnd('.')
                    } else "0"
                    append("""<c r="$ref" t="n" s="${cell.styleIndex}"><v>$numStr</v></c>""")
                }
                is ExcelCell.Whole -> {
                    append("""<c r="$ref" t="n" s="${cell.styleIndex}"><v>${cell.value}</v></c>""")
                }
            }
        }
        append("""</row>""")
    }

    append("""</sheetData>""")
    append("""</worksheet>""")
}

private fun columnLetter(zeroBasedIndex: Int): String {
    var index = zeroBasedIndex + 1
    val sb = StringBuilder()
    while (index > 0) {
        val rem = (index - 1) % 26
        sb.append(('A'.code + rem).toChar())
        index = (index - 1) / 26
    }
    return sb.reverse().toString()
}

private fun sanitizeSheetName(raw: String): String {
    val cleaned = raw.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim()
    return cleaned.take(31).ifBlank { "Hoja" }
}

private fun escapeXml(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            '&' -> sb.append("&amp;")
            '<' -> sb.append("&lt;")
            '>' -> sb.append("&gt;")
            '"' -> sb.append("&quot;")
            '\'' -> sb.append("&apos;")
            else -> {
                val code = ch.code
                val validXml = code == 0x9 || code == 0xA || code == 0xD || code >= 0x20
                if (validXml) sb.append(ch)
            }
        }
    }
    return sb.toString()
}

private fun currentDisplayTimestamp(): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date())
}
