package com.example.drive

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import com.example.BuildConfig
import com.example.model.Animal
import com.example.model.CalvingRecord
import com.example.model.InseminationRecord
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

const val GOOGLE_DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
const val DRIVE_BACKUP_FOLDER_NAME = "GanadoPro Respaldos"
const val DRIVE_BACKUP_FILE_NAME = "ganadopro_respaldo.json"
private const val DRIVE_FOLDER_MIME = "application/vnd.google-apps.folder"
private const val DRIVE_APP_PROP_KEY = "ganadoProBackup"
private const val DRIVE_APP_PROP_VAL = "true"

@JsonClass(generateAdapter = true)
data class GanadoDriveBackupPayload(
    val version: Int = 1,
    val exportedAtIso: String = "",
    val sourceMode: String = "local",
    val farmName: String = "",
    val ownerName: String = "",
    val animals: List<AnimalBackupDto> = emptyList(),
    val vaccinations: List<VaccinationBackupDto> = emptyList(),
    val weights: List<WeightBackupDto> = emptyList(),
    val inseminations: List<InseminationBackupDto> = emptyList(),
    val pregnancies: List<PregnancyBackupDto> = emptyList(),
    val calvings: List<CalvingBackupDto> = emptyList(),
    val sprayBaths: List<SprayBathBackupDto> = emptyList(),
    val lots: List<LotBackupDto> = emptyList()
) {
    fun totalRecordCount(): Int =
        animals.size + vaccinations.size + sprayBaths.size + weights.size +
            inseminations.size + pregnancies.size + calvings.size + lots.size
}

@JsonClass(generateAdapter = true)
data class AnimalBackupDto(
    val id: String = "",
    val arete: String = "",
    val nombre: String = "",
    val categoria: String = "",
    val raza: String = "",
    val sexo: String = "",
    val fechaRegistro: String = "",
    val fechaNacimiento: String = "",
    val lote: String = "",
    val estadoSalud: String = "",
    val estadoReproductivo: String = "",
    val pesoActualKg: Double = 0.0,
    val fechaUltimoPeso: String = "",
    val fechaProbableParto: String = "",
    val clasificacionEngorde: String = "",
    val numeroPartos: Long = 0L,
    val promedioLecheKgDia: Double = 0.0,
    val madreId: String = "",
    val madreNombre: String = "",
    val madreRaza: String = "",
    val madrePureza: String = "",
    val padreId: String = "",
    val padreNombre: String = "",
    val padreRaza: String = "",
    val nivelPureza: String = "",
    val padrePureza: String = "",
    val notas: String = ""
)

@JsonClass(generateAdapter = true)
data class VaccinationBackupDto(
    val id: String = "",
    val animalId: String = "",
    val animalArete: String = "",
    val animalNombre: String = "",
    val vacuna: String = "",
    val dosis: String = "",
    val loteVacuna: String = "",
    val fechaAplicacion: String = "",
    val proximaDosis: String = "",
    val veterinario: String = "",
    val observaciones: String = ""
)

@JsonClass(generateAdapter = true)
data class SprayBathBackupDto(
    val id: String = "",
    val animalId: String = "",
    val animalArete: String = "",
    val animalNombre: String = "",
    val componente: String = "",
    val dosis: String = "",
    val fechaAplicacion: String = "",
    val observaciones: String = ""
)

@JsonClass(generateAdapter = true)
data class WeightBackupDto(
    val id: String = "",
    val animalId: String = "",
    val animalArete: String = "",
    val animalNombre: String = "",
    val pesoKg: Double = 0.0,
    val fechaPesaje: String = "",
    val condicionCorporal: Long = 3L,
    val notas: String = ""
)

@JsonClass(generateAdapter = true)
data class InseminationBackupDto(
    val id: String = "",
    val vacaId: String = "",
    val vacaArete: String = "",
    val vacaNombre: String = "",
    val fechaInseminacion: String = "",
    val tipoServicio: String = "",
    val toroRaza: String = "",
    val toroPureza: String = "",
    val codigoPajilla: String = "",
    val inseminador: String = "",
    val fechaChequeoPrenez: String = "",
    val resultado: String = "",
    val notas: String = ""
)

@JsonClass(generateAdapter = true)
data class PregnancyBackupDto(
    val id: String = "",
    val vacaId: String = "",
    val vacaArete: String = "",
    val vacaNombre: String = "",
    val inseminationId: String = "",
    val tipoServicio: String = "",
    val fechaInseminacion: String = "",
    val fechaConfirmacion: String = "",
    val fechaProbableParto: String = "",
    val toroPadre: String = "",
    val toroPureza: String = "",
    val mesesGestacion: Long = 1L,
    val estado: String = "",
    val notas: String = ""
)

@JsonClass(generateAdapter = true)
data class CalvingBackupDto(
    val id: String = "",
    val vacaId: String = "",
    val vacaArete: String = "",
    val vacaNombre: String = "",
    val pregnancyId: String = "",
    val fechaParto: String = "",
    val estadoParto: String = "",
    val tipoParto: String = "",
    val criasVivas: Long = 1L,
    val sexoCria: String = "",
    val pesoCriaKg: Double = 0.0,
    val observaciones: String = ""
)

@JsonClass(generateAdapter = true)
data class LotBackupDto(
    val id: String = "",
    val nombre: String = "",
    val ubicacion: String = "",
    val fecha: String = "",
    val animalIds: List<String> = emptyList(),
    val notas: String = ""
)

@JsonClass(generateAdapter = true)
data class DriveFilesListResponse(
    val files: List<DriveFileDto>? = null
)

@JsonClass(generateAdapter = true)
data class DriveFileDto(
    val id: String? = null,
    val name: String? = null,
    val mimeType: String? = null,
    val modifiedTime: String? = null,
    val size: String? = null,
    val webViewLink: String? = null
)

@JsonClass(generateAdapter = true)
data class DriveCreateFolderRequest(
    val name: String,
    val mimeType: String = DRIVE_FOLDER_MIME
)

@JsonClass(generateAdapter = true)
data class DriveFileMetadataRequest(
    val name: String,
    val mimeType: String = "application/json",
    val description: String = "Respaldo automático de GanadoPro",
    val parents: List<String>? = null,
    val appProperties: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class DriveTrashRequest(
    val trashed: Boolean = true
)

data class DriveBackupFileInfo(
    val id: String,
    val name: String,
    val modifiedTime: String,
    val sizeBytes: Long,
    val recordCount: Int = 0,
    val webViewLink: String = ""
)

data class DriveFullBackupResult(
    val folderId: String = "",
    val jsonFile: DriveBackupFileInfo,
    val excelFile: DriveBackupFileInfo
)

data class DriveRemoteStatus(
    val jsonFile: DriveBackupFileInfo?,
    val excelFile: DriveBackupFileInfo?
)

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsResolution(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Failed(
        val message: String,
        val isApiConsoleUnregistered: Boolean = false
    ) : DriveAuthOutcome
}

interface GoogleDriveApi {
    @GET("drive/v3/files")
    suspend fun listFiles(
        @Header("Authorization") bearer: String,
        @Query("q") query: String,
        @Query("spaces") spaces: String = "drive",
        @Query("fields") fields: String = "files(id,name,mimeType,modifiedTime,size,webViewLink)",
        @Query("orderBy") orderBy: String? = null,
        @Query("pageSize") pageSize: Int = 10
    ): DriveFilesListResponse

    @POST("drive/v3/files")
    suspend fun createFolder(
        @Header("Authorization") bearer: String,
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime,size,webViewLink",
        @Body body: DriveCreateFolderRequest
    ): DriveFileDto

    @POST("upload/drive/v3/files")
    suspend fun createFileMultipart(
        @Header("Authorization") bearer: String,
        @Query("uploadType") uploadType: String = "multipart",
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime,size,webViewLink",
        @Body body: RequestBody
    ): DriveFileDto

    @PATCH("upload/drive/v3/files/{fileId}")
    suspend fun updateFileMultipart(
        @Header("Authorization") bearer: String,
        @Path("fileId") fileId: String,
        @Query("uploadType") uploadType: String = "multipart",
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime,size,webViewLink",
        @Body body: RequestBody
    ): DriveFileDto

    @GET("drive/v3/files/{fileId}")
    suspend fun downloadFileMedia(
        @Header("Authorization") bearer: String,
        @Path("fileId") fileId: String,
        @Query("alt") alt: String = "media"
    ): ResponseBody

    @PATCH("drive/v3/files/{fileId}")
    suspend fun trashFile(
        @Header("Authorization") bearer: String,
        @Path("fileId") fileId: String,
        @Body body: DriveTrashRequest = DriveTrashRequest()
    ): DriveFileDto
}

fun currentIsoTimestampUtc(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date())
}

fun buildDriveBackupPayload(
    animals: List<Animal>,
    vaccinations: List<VaccinationRecord>,
    weights: List<WeightRecord>,
    inseminations: List<InseminationRecord>,
    pregnancies: List<PregnancyRecord>,
    calvings: List<CalvingRecord>,
    sourceMode: String,
    exportedAtIso: String = currentIsoTimestampUtc(),
    farmName: String = "",
    ownerName: String = "",
    sprayBaths: List<SprayBathRecord> = emptyList(),
    lots: List<LotRecord> = emptyList()
): GanadoDriveBackupPayload {
    return GanadoDriveBackupPayload(
        version = 1,
        exportedAtIso = exportedAtIso,
        sourceMode = sourceMode,
        farmName = farmName.trim(),
        ownerName = ownerName.trim(),
        animals = animals.sortedBy { it.id }.map {
            AnimalBackupDto(
                id = it.id,
                arete = it.arete,
                nombre = it.nombre,
                categoria = it.categoria,
                raza = it.raza,
                sexo = it.sexo,
                fechaRegistro = it.fechaRegistro,
                fechaNacimiento = it.fechaNacimiento,
                lote = it.lote,
                estadoSalud = it.estadoSalud,
                estadoReproductivo = it.estadoReproductivo,
                pesoActualKg = it.pesoActualKg,
                fechaUltimoPeso = it.fechaUltimoPeso,
                fechaProbableParto = it.fechaProbableParto,
                clasificacionEngorde = it.clasificacionEngorde,
                numeroPartos = it.numeroPartos,
                promedioLecheKgDia = it.promedioLecheKgDia,
                madreId = it.madreId,
                madreNombre = it.madreNombre,
                madreRaza = it.madreRaza,
                madrePureza = it.madrePureza,
                padreId = it.padreId,
                padreNombre = it.padreNombre,
                padreRaza = it.padreRaza,
                nivelPureza = it.nivelPureza,
                padrePureza = it.padrePureza,
                notas = it.notas
            )
        },
        vaccinations = vaccinations.sortedBy { it.id }.map {
            VaccinationBackupDto(
                id = it.id,
                animalId = it.animalId,
                animalArete = it.animalArete,
                animalNombre = it.animalNombre,
                vacuna = it.vacuna,
                dosis = it.dosis,
                loteVacuna = it.loteVacuna,
                fechaAplicacion = it.fechaAplicacion,
                proximaDosis = it.proximaDosis,
                veterinario = it.veterinario,
                observaciones = it.observaciones
            )
        },
        weights = weights.sortedBy { it.id }.map {
            WeightBackupDto(
                id = it.id,
                animalId = it.animalId,
                animalArete = it.animalArete,
                animalNombre = it.animalNombre,
                pesoKg = it.pesoKg,
                fechaPesaje = it.fechaPesaje,
                condicionCorporal = it.condicionCorporal,
                notas = it.notas
            )
        },
        inseminations = inseminations.sortedBy { it.id }.map {
            InseminationBackupDto(
                id = it.id,
                vacaId = it.vacaId,
                vacaArete = it.vacaArete,
                vacaNombre = it.vacaNombre,
                fechaInseminacion = it.fechaInseminacion,
                tipoServicio = it.tipoServicio,
                toroRaza = it.toroRaza,
                toroPureza = it.toroPureza,
                codigoPajilla = it.codigoPajilla,
                inseminador = it.inseminador,
                fechaChequeoPrenez = it.fechaChequeoPrenez,
                resultado = it.resultado,
                notas = it.notas
            )
        },
        pregnancies = pregnancies.sortedBy { it.id }.map {
            PregnancyBackupDto(
                id = it.id,
                vacaId = it.vacaId,
                vacaArete = it.vacaArete,
                vacaNombre = it.vacaNombre,
                inseminationId = it.inseminationId,
                tipoServicio = it.tipoServicio,
                fechaInseminacion = it.fechaInseminacion,
                fechaConfirmacion = it.fechaConfirmacion,
                fechaProbableParto = it.fechaProbableParto,
                toroPadre = it.toroPadre,
                toroPureza = it.toroPureza,
                mesesGestacion = it.mesesGestacion,
                estado = it.estado,
                notas = it.notas
            )
        },
        calvings = calvings.sortedBy { it.id }.map {
            CalvingBackupDto(
                id = it.id,
                vacaId = it.vacaId,
                vacaArete = it.vacaArete,
                vacaNombre = it.vacaNombre,
                pregnancyId = it.pregnancyId,
                fechaParto = it.fechaParto,
                estadoParto = it.estadoParto,
                tipoParto = it.tipoParto,
                criasVivas = it.criasVivas,
                sexoCria = it.sexoCria,
                pesoCriaKg = it.pesoCriaKg,
                observaciones = it.observaciones
            )
        },
        sprayBaths = sprayBaths.sortedBy { it.id }.map {
            SprayBathBackupDto(
                id = it.id,
                animalId = it.animalId,
                animalArete = it.animalArete,
                animalNombre = it.animalNombre,
                componente = it.componente,
                dosis = it.dosis,
                fechaAplicacion = it.fechaAplicacion,
                observaciones = it.observaciones
            )
        },
        lots = lots.sortedBy { it.id }.map {
            LotBackupDto(
                id = it.id,
                nombre = it.nombre,
                ubicacion = it.ubicacion,
                fecha = it.fecha,
                animalIds = it.animalIds.distinct(),
                notas = it.notas
            )
        }
    )
}

fun GanadoDriveBackupPayload.toDomainLists(): BackupDomainLists = BackupDomainLists(
    animals = animals.map {
        Animal(
            id = it.id,
            arete = it.arete,
            nombre = it.nombre,
            categoria = it.categoria,
            raza = it.raza,
            sexo = it.sexo,
            fechaRegistro = it.fechaRegistro,
            fechaNacimiento = it.fechaNacimiento,
            lote = it.lote,
            estadoSalud = it.estadoSalud,
            estadoReproductivo = it.estadoReproductivo,
            pesoActualKg = it.pesoActualKg,
            fechaUltimoPeso = it.fechaUltimoPeso,
            fechaProbableParto = it.fechaProbableParto,
            clasificacionEngorde = it.clasificacionEngorde,
            numeroPartos = it.numeroPartos,
            promedioLecheKgDia = it.promedioLecheKgDia,
            madreId = it.madreId,
            madreNombre = it.madreNombre,
            madreRaza = it.madreRaza,
            madrePureza = it.madrePureza,
            padreId = it.padreId,
            padreNombre = it.padreNombre,
            padreRaza = it.padreRaza,
            nivelPureza = it.nivelPureza,
            padrePureza = it.padrePureza,
            notas = it.notas
        )
    },
    vaccinations = vaccinations.map {
        VaccinationRecord(
            id = it.id,
            animalId = it.animalId,
            animalArete = it.animalArete,
            animalNombre = it.animalNombre,
            vacuna = it.vacuna,
            dosis = it.dosis,
            loteVacuna = it.loteVacuna,
            fechaAplicacion = it.fechaAplicacion,
            proximaDosis = it.proximaDosis,
            veterinario = it.veterinario,
            observaciones = it.observaciones
        )
    },
    weights = weights.map {
        WeightRecord(
            id = it.id,
            animalId = it.animalId,
            animalArete = it.animalArete,
            animalNombre = it.animalNombre,
            pesoKg = it.pesoKg,
            fechaPesaje = it.fechaPesaje,
            condicionCorporal = it.condicionCorporal,
            notas = it.notas
        )
    },
    inseminations = inseminations.map {
        InseminationRecord(
            id = it.id,
            vacaId = it.vacaId,
            vacaArete = it.vacaArete,
            vacaNombre = it.vacaNombre,
            fechaInseminacion = it.fechaInseminacion,
            tipoServicio = it.tipoServicio,
            toroRaza = it.toroRaza,
            toroPureza = it.toroPureza,
            codigoPajilla = it.codigoPajilla,
            inseminador = it.inseminador,
            fechaChequeoPrenez = it.fechaChequeoPrenez,
            resultado = it.resultado,
            notas = it.notas
        )
    },
    pregnancies = pregnancies.map {
        PregnancyRecord(
            id = it.id,
            vacaId = it.vacaId,
            vacaArete = it.vacaArete,
            vacaNombre = it.vacaNombre,
            inseminationId = it.inseminationId,
            tipoServicio = it.tipoServicio,
            fechaInseminacion = it.fechaInseminacion,
            fechaConfirmacion = it.fechaConfirmacion,
            fechaProbableParto = it.fechaProbableParto,
            toroPadre = it.toroPadre,
            toroPureza = it.toroPureza,
            mesesGestacion = it.mesesGestacion,
            estado = it.estado,
            notas = it.notas
        )
    },
    calvings = calvings.map {
        CalvingRecord(
            id = it.id,
            vacaId = it.vacaId,
            vacaArete = it.vacaArete,
            vacaNombre = it.vacaNombre,
            pregnancyId = it.pregnancyId,
            fechaParto = it.fechaParto,
            estadoParto = it.estadoParto,
            tipoParto = it.tipoParto,
            criasVivas = it.criasVivas,
            sexoCria = it.sexoCria,
            pesoCriaKg = it.pesoCriaKg,
            observaciones = it.observaciones
        )
    },
    sprayBaths = sprayBaths.map {
        SprayBathRecord(
            id = it.id,
            animalId = it.animalId,
            animalArete = it.animalArete,
            animalNombre = it.animalNombre,
            componente = it.componente,
            dosis = it.dosis,
            fechaAplicacion = it.fechaAplicacion,
            observaciones = it.observaciones
        )
    },
    lots = lots.map {
        LotRecord(
            id = it.id,
            nombre = it.nombre,
            ubicacion = it.ubicacion,
            fecha = it.fecha,
            animalIds = it.animalIds.distinct(),
            notas = it.notas
        )
    }
)

data class BackupDomainLists(
    val animals: List<Animal>,
    val vaccinations: List<VaccinationRecord>,
    val weights: List<WeightRecord>,
    val inseminations: List<InseminationRecord>,
    val pregnancies: List<PregnancyRecord>,
    val calvings: List<CalvingRecord>,
    val sprayBaths: List<SprayBathRecord> = emptyList(),
    val lots: List<LotRecord> = emptyList()
)

private val sharedMoshi: Moshi by lazy {
    Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
}

fun serializeBackupPayload(payload: GanadoDriveBackupPayload): String =
    sharedMoshi.adapter(GanadoDriveBackupPayload::class.java).toJson(payload)

fun parseBackupPayload(json: String): GanadoDriveBackupPayload? =
    sharedMoshi.adapter(GanadoDriveBackupPayload::class.java).fromJson(json)

fun computeBackupHash(payload: GanadoDriveBackupPayload): String {
    val normalizedJson = serializeBackupPayload(payload.copy(exportedAtIso = ""))
    val digest = MessageDigest.getInstance("SHA-256").digest(normalizedJson.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

private object DriveBackupSyncLock {
    val mutex = Mutex()
}

internal const val DRIVE_UNREGISTERED_APK_MESSAGE =
    "La firma de este APK no coincide con el certificado SHA-1 registrado en Google Cloud. Usa \"Guardar Excel\" abajo para vincular y actualizar tu libro directo en la app Google Drive de este teléfono."

internal fun isPlayServicesUnregisteredError(error: Throwable): Boolean {
    val raw = "${error.localizedMessage.orEmpty()} ${error.message.orEmpty()}"
    if (raw.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) ||
        raw.contains("DEVELOPER_ERROR", ignoreCase = true)
    ) {
        return true
    }
    return error is com.google.android.gms.common.api.ApiException && error.statusCode == 10
}

class GoogleDriveBackupRepository(
    private val api: GoogleDriveApi = defaultDriveApi()
) {
    suspend fun requestDriveToken(
        context: Context,
        preferredEmail: String = ""
    ): DriveAuthOutcome {
        return try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GOOGLE_DRIVE_FILE_SCOPE)))
            if (preferredEmail.isNotBlank()) {
                builder.setAccount(Account(preferredEmail.trim(), "com.google"))
            }
            val result = Identity.getAuthorizationClient(context)
                .authorize(builder.build())
                .await()
            val pending = result.pendingIntent
            if (result.hasResolution() && pending != null) {
                DriveAuthOutcome.NeedsResolution(pending)
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    DriveAuthOutcome.Failed("No se recibió token de acceso para Google Drive.")
                } else {
                    DriveAuthOutcome.Authorized(token)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val unregistered = isPlayServicesUnregisteredError(e)
            val raw = e.localizedMessage.orEmpty()
            val friendly = if (unregistered) {
                DRIVE_UNREGISTERED_APK_MESSAGE
            } else {
                raw.ifBlank { "No se pudo autorizar el acceso a Google Drive." }
            }
            DriveAuthOutcome.Failed(
                message = friendly,
                isApiConsoleUnregistered = unregistered
            )
        }
    }

    suspend fun findLatestBackup(accessToken: String): Result<DriveBackupFileInfo?> = runSafely {
        withContext(Dispatchers.IO) {
            val bearer = "Bearer $accessToken"
            val query = "name = '$DRIVE_BACKUP_FILE_NAME' and trashed = false"
            val response = api.listFiles(
                bearer = bearer,
                query = query,
                orderBy = "modifiedTime desc",
                pageSize = 5
            )
            response.files.orEmpty().firstOrNull { !it.id.isNullOrBlank() }?.toBackupInfo(0, DRIVE_BACKUP_FILE_NAME)
        }
    }

    suspend fun findRemoteBackupStatus(accessToken: String): Result<DriveRemoteStatus> = runSafely {
        withContext(Dispatchers.IO) {
            val bearer = "Bearer $accessToken"
            val jsonDto = api.listFiles(
                bearer = bearer,
                query = "name = '$DRIVE_BACKUP_FILE_NAME' and trashed = false",
                orderBy = "modifiedTime desc",
                pageSize = 5
            ).files.orEmpty().firstOrNull { !it.id.isNullOrBlank() }

            val excelDto = api.listFiles(
                bearer = bearer,
                query = "name = '$DRIVE_EXCEL_FILE_NAME' and trashed = false",
                orderBy = "modifiedTime desc",
                pageSize = 5
            ).files.orEmpty().firstOrNull { !it.id.isNullOrBlank() }

            DriveRemoteStatus(
                jsonFile = jsonDto?.toBackupInfo(0, DRIVE_BACKUP_FILE_NAME),
                excelFile = excelDto?.toBackupInfo(0, DRIVE_EXCEL_FILE_NAME)
            )
        }
    }

    suspend fun uploadFullBackup(
        accessToken: String,
        payload: GanadoDriveBackupPayload,
        knownFolderId: String = "",
        knownJsonFileId: String = "",
        knownExcelFileId: String = ""
    ): Result<DriveFullBackupResult> = runSafely {
        DriveBackupSyncLock.mutex.withLock {
            withContext(Dispatchers.IO) {
                val bearer = "Bearer $accessToken"
                val folderId = findOrCreateBackupFolder(bearer, knownFolderId)
                val appProps = mapOf(
                    DRIVE_APP_PROP_KEY to DRIVE_APP_PROP_VAL,
                    "recordCount" to payload.totalRecordCount().toString()
                )

                // 1. Update in-place (or create once) JSON backup (lossless restore)
                val payloadJson = serializeBackupPayload(payload)
                val jsonInfo = upsertFileInFolder(
                    bearer = bearer,
                    folderId = folderId,
                    fileName = DRIVE_BACKUP_FILE_NAME,
                    contentMime = "application/json",
                    description = "Copia de respaldo única GanadoPro (JSON restaurable)",
                    contentBytes = payloadJson.toByteArray(Charsets.UTF_8),
                    appProperties = appProps,
                    recordCount = payload.totalRecordCount(),
                    knownFileId = knownJsonFileId
                )

                // 2. Update in-place (or create once) the single Excel workbook (.xlsx)
                val excelBytes = buildGanadoExcelWorkbook(payload)
                val excelInfo = upsertFileInFolder(
                    bearer = bearer,
                    folderId = folderId,
                    fileName = DRIVE_EXCEL_FILE_NAME,
                    contentMime = DRIVE_EXCEL_MIME,
                    description = "Libro único de Excel GanadoPro (actualizado automáticamente en cada respaldo)",
                    contentBytes = excelBytes,
                    appProperties = appProps,
                    recordCount = payload.totalRecordCount(),
                    knownFileId = knownExcelFileId
                )

                DriveFullBackupResult(
                    folderId = folderId,
                    jsonFile = jsonInfo,
                    excelFile = excelInfo
                )
            }
        }
    }

    suspend fun downloadBackup(
        accessToken: String,
        fileId: String
    ): Result<GanadoDriveBackupPayload> = runSafely {
        withContext(Dispatchers.IO) {
            val bearer = "Bearer $accessToken"
            val json = api.downloadFileMedia(bearer = bearer, fileId = fileId).use { it.string() }
            parseBackupPayload(json)
                ?: throw IllegalStateException("El archivo de respaldo no tiene un formato válido.")
        }
    }

    private suspend fun upsertFileInFolder(
        bearer: String,
        folderId: String,
        fileName: String,
        contentMime: String,
        description: String,
        contentBytes: ByteArray,
        appProperties: Map<String, String>,
        recordCount: Int,
        knownFileId: String = ""
    ): DriveBackupFileInfo {
        val folderQuery =
            "name = '$fileName' and '$folderId' in parents and trashed = false"
        val folderCandidates = api.listFiles(
            bearer = bearer,
            query = folderQuery,
            orderBy = "modifiedTime desc",
            pageSize = 20
        ).files.orEmpty().filter { !it.id.isNullOrBlank() }

        val candidates = if (folderCandidates.isNotEmpty()) {
            folderCandidates
        } else {
            api.listFiles(
                bearer = bearer,
                query = "name = '$fileName' and trashed = false",
                orderBy = "modifiedTime desc",
                pageSize = 20
            ).files.orEmpty().filter { !it.id.isNullOrBlank() }
        }

        val targetId = candidates.firstOrNull { it.id == knownFileId }?.id
            ?: candidates.firstOrNull()?.id
            ?: knownFileId.takeIf { it.isNotBlank() }

        val savedDto = if (targetId != null) {
            val updateMetadata = DriveFileMetadataRequest(
                name = fileName,
                mimeType = contentMime,
                description = description,
                appProperties = appProperties
            )
            val updateBody = buildMultipartRelatedBytesBody(
                metadataJson = sharedMoshi.adapter(DriveFileMetadataRequest::class.java).toJson(updateMetadata),
                contentMimeType = contentMime,
                contentBytes = contentBytes
            )
            try {
                val updated = api.updateFileMultipart(
                    bearer = bearer,
                    fileId = targetId,
                    body = updateBody
                )
                candidates
                    .mapNotNull { it.id }
                    .filter { it != targetId }
                    .forEach { dupId -> runCatching { api.trashFile(bearer = bearer, fileId = dupId) } }
                updated
            } catch (e: HttpException) {
                if (e.code() == 404 && candidates.isEmpty()) {
                    createSingleFile(
                        bearer = bearer,
                        folderId = folderId,
                        fileName = fileName,
                        contentMime = contentMime,
                        description = description,
                        contentBytes = contentBytes,
                        appProperties = appProperties
                    )
                } else {
                    throw e
                }
            }
        } else {
            createSingleFile(
                bearer = bearer,
                folderId = folderId,
                fileName = fileName,
                contentMime = contentMime,
                description = description,
                contentBytes = contentBytes,
                appProperties = appProperties
            )
        }
        return savedDto.toBackupInfo(recordCount, fileName)
    }

    private suspend fun createSingleFile(
        bearer: String,
        folderId: String,
        fileName: String,
        contentMime: String,
        description: String,
        contentBytes: ByteArray,
        appProperties: Map<String, String>
    ): DriveFileDto {
        val metadata = DriveFileMetadataRequest(
            name = fileName,
            mimeType = contentMime,
            description = description,
            parents = listOf(folderId),
            appProperties = appProperties
        )
        val body = buildMultipartRelatedBytesBody(
            metadataJson = sharedMoshi.adapter(DriveFileMetadataRequest::class.java).toJson(metadata),
            contentMimeType = contentMime,
            contentBytes = contentBytes
        )
        return api.createFileMultipart(
            bearer = bearer,
            body = body
        )
    }

    private suspend fun findOrCreateBackupFolder(
        bearer: String,
        knownFolderId: String = ""
    ): String {
        val query =
            "name = '$DRIVE_BACKUP_FOLDER_NAME' and mimeType = '$DRIVE_FOLDER_MIME' and trashed = false"
        val folders = api.listFiles(
            bearer = bearer,
            query = query,
            orderBy = "modifiedTime desc",
            pageSize = 20
        ).files.orEmpty().filter { !it.id.isNullOrBlank() }

        val existing = folders.firstOrNull { it.id == knownFolderId } ?: folders.firstOrNull()
        if (existing?.id != null) return existing.id

        val created = api.createFolder(
            bearer = bearer,
            body = DriveCreateFolderRequest(name = DRIVE_BACKUP_FOLDER_NAME)
        )
        return created.id ?: throw IllegalStateException("No se pudo crear la carpeta de respaldo en Drive.")
    }

    private fun buildMultipartRelatedBytesBody(
        metadataJson: String,
        contentMimeType: String,
        contentBytes: ByteArray
    ): RequestBody {
        val boundary = "ganadopro_${UUID.randomUUID().toString().replace("-", "")}"
        val out = ByteArrayOutputStream(metadataJson.length + contentBytes.size + 512)
        val part1Header = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: ").append(contentMimeType).append("\r\n\r\n")
        }
        out.write(part1Header.toByteArray(Charsets.UTF_8))
        out.write(contentBytes)
        out.write("\r\n--$boundary--".toByteArray(Charsets.UTF_8))
        return out.toByteArray().toRequestBody("multipart/related; boundary=$boundary".toMediaType())
    }

    private inline fun <T> runSafely(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        val msg = when (e.code()) {
            401, 403 -> "Tu sesión de Google Drive expiró o requiere autorización. Toca para volver a conectar."
            else -> "Error al comunicarse con Google Drive (${e.code()})."
        }
        Result.failure(IllegalStateException(msg, e))
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        private fun defaultDriveApi(): GoogleDriveApi {
            val logging = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()
            return Retrofit.Builder()
                .baseUrl("https://www.googleapis.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(sharedMoshi))
                .build()
                .create(GoogleDriveApi::class.java)
        }
    }
}

private fun DriveFileDto.toBackupInfo(recordCount: Int, fallbackName: String): DriveBackupFileInfo =
    DriveBackupFileInfo(
        id = id.orEmpty(),
        name = name ?: fallbackName,
        modifiedTime = modifiedTime.orEmpty(),
        sizeBytes = size?.toLongOrNull() ?: 0L,
        recordCount = recordCount,
        webViewLink = webViewLink.orEmpty()
    )
