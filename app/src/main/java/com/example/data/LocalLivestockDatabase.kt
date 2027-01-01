package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.HealthStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.ServiceType
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.calculateGestationFromDates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.util.UUID

private fun newLocalId(): String = UUID.randomUUID().toString().replace("-", "")

internal fun encodeStringListJson(values: List<String>): String {
    val array = JSONArray()
    values.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { array.put(it) }
    return array.toString()
}

internal fun decodeStringListJson(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }.distinct()
    }.getOrDefault(emptyList())
}

@Entity(tableName = "local_animals")
data class LocalAnimalEntity(
    @PrimaryKey val id: String,
    val arete: String,
    val nombre: String,
    val categoria: String,
    val clasificacionEngorde: String = "",
    val raza: String,
    val sexo: String,
    val fechaRegistro: String = "",
    val fechaNacimiento: String,
    val lote: String,
    val estadoSalud: String,
    val estadoReproductivo: String,
    val pesoActualKg: Double,
    val fechaUltimoPeso: String,
    val fechaProbableParto: String,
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
    val notas: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_vaccinations")
data class LocalVaccinationEntity(
    @PrimaryKey val id: String,
    val animalId: String,
    val animalArete: String,
    val animalNombre: String,
    val vacuna: String,
    val dosis: String,
    val loteVacuna: String,
    val fechaAplicacion: String,
    val proximaDosis: String,
    val veterinario: String,
    val observaciones: String,
    val createdAtMillis: Long
)

@Entity(tableName = "local_spray_baths")
data class LocalSprayBathEntity(
    @PrimaryKey val id: String,
    val animalId: String,
    val animalArete: String,
    val animalNombre: String,
    val componente: String,
    val dosis: String,
    val fechaAplicacion: String,
    val observaciones: String,
    val createdAtMillis: Long
)

@Entity(tableName = "local_weights")
data class LocalWeightEntity(
    @PrimaryKey val id: String,
    val animalId: String,
    val animalArete: String,
    val animalNombre: String,
    val pesoKg: Double,
    val fechaPesaje: String,
    val condicionCorporal: Long,
    val notas: String,
    val createdAtMillis: Long
)

@Entity(tableName = "local_inseminations")
data class LocalInseminationEntity(
    @PrimaryKey val id: String,
    val vacaId: String,
    val vacaArete: String,
    val vacaNombre: String,
    val fechaInseminacion: String,
    val tipoServicio: String,
    val toroRaza: String,
    val toroPureza: String = "",
    val codigoPajilla: String,
    val inseminador: String,
    val fechaChequeoPrenez: String,
    val resultado: String,
    val notas: String,
    val createdAtMillis: Long
)

@Entity(tableName = "local_pregnancies")
data class LocalPregnancyEntity(
    @PrimaryKey val id: String,
    val vacaId: String,
    val vacaArete: String,
    val vacaNombre: String,
    val inseminationId: String,
    val tipoServicio: String = "",
    val fechaInseminacion: String = "",
    val fechaConfirmacion: String,
    val fechaProbableParto: String,
    val toroPadre: String,
    val toroPureza: String = "",
    val mesesGestacion: Long,
    val estado: String,
    val notas: String,
    val createdAtMillis: Long
)

@Entity(tableName = "local_calvings")
data class LocalCalvingEntity(
    @PrimaryKey val id: String,
    val vacaId: String,
    val vacaArete: String,
    val vacaNombre: String,
    val pregnancyId: String,
    val fechaParto: String,
    val estadoParto: String,
    val tipoParto: String,
    val criasVivas: Long,
    val sexoCria: String,
    val pesoCriaKg: Double,
    val observaciones: String,
    val createdAtMillis: Long
)

@Entity(tableName = "local_lots")
data class LocalLotEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val ubicacion: String,
    val fecha: String,
    val animalIdsJson: String,
    val notas: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface LocalGanadoDao {
    @Query("SELECT * FROM local_animals ORDER BY updatedAtMillis DESC")
    fun observeAnimals(): Flow<List<LocalAnimalEntity>>

    @Query("SELECT * FROM local_animals ORDER BY updatedAtMillis DESC")
    suspend fun getAnimalsOnce(): List<LocalAnimalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnimal(entity: LocalAnimalEntity)

    @Query("UPDATE local_animals SET pesoActualKg = :pesoKg, fechaUltimoPeso = :fecha, updatedAtMillis = :ts WHERE id = :animalId")
    suspend fun updateAnimalWeight(animalId: String, pesoKg: Double, fecha: String, ts: Long)

    @Query("UPDATE local_animals SET estadoReproductivo = :repro, fechaProbableParto = :fechaParto, updatedAtMillis = :ts WHERE id = :animalId")
    suspend fun updateAnimalRepro(animalId: String, repro: String, fechaParto: String, ts: Long)

    @Query("UPDATE local_animals SET estadoReproductivo = :repro, updatedAtMillis = :ts WHERE id = :animalId")
    suspend fun updateAnimalReproStatusOnly(animalId: String, repro: String, ts: Long)

    @Query("DELETE FROM local_animals WHERE id = :id")
    suspend fun deleteAnimal(id: String)

    // Vaccinations
    @Query("SELECT * FROM local_vaccinations ORDER BY fechaAplicacion DESC, createdAtMillis DESC")
    fun observeVaccinations(): Flow<List<LocalVaccinationEntity>>

    @Query("SELECT * FROM local_vaccinations")
    suspend fun getVaccinationsOnce(): List<LocalVaccinationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccination(entity: LocalVaccinationEntity)

    @Query("DELETE FROM local_vaccinations WHERE id = :id")
    suspend fun deleteVaccination(id: String)

    @Query("UPDATE local_vaccinations SET vacuna = :vacuna, dosis = :dosis, loteVacuna = :lote, fechaAplicacion = :fecha, proximaDosis = :proxima, veterinario = :vet, observaciones = :obs WHERE id = :id")
    suspend fun updateVaccination(
        id: String,
        vacuna: String,
        dosis: String,
        lote: String,
        fecha: String,
        proxima: String,
        vet: String,
        obs: String
    )

    // Spray Baths
    @Query("SELECT * FROM local_spray_baths ORDER BY fechaAplicacion DESC, createdAtMillis DESC")
    fun observeSprayBaths(): Flow<List<LocalSprayBathEntity>>

    @Query("SELECT * FROM local_spray_baths")
    suspend fun getSprayBathsOnce(): List<LocalSprayBathEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSprayBath(entity: LocalSprayBathEntity)

    @Query("DELETE FROM local_spray_baths WHERE id = :id")
    suspend fun deleteSprayBath(id: String)

    @Query("UPDATE local_spray_baths SET componente = :componente, dosis = :dosis, fechaAplicacion = :fecha, observaciones = :obs WHERE id = :id")
    suspend fun updateSprayBath(id: String, componente: String, dosis: String, fecha: String, obs: String)

    // Weights
    @Query("SELECT * FROM local_weights ORDER BY fechaPesaje DESC, createdAtMillis DESC")
    fun observeWeights(): Flow<List<LocalWeightEntity>>

    @Query("SELECT * FROM local_weights")
    suspend fun getWeightsOnce(): List<LocalWeightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeight(entity: LocalWeightEntity)

    @Query("DELETE FROM local_weights WHERE id = :id")
    suspend fun deleteWeight(id: String)

    @Query("UPDATE local_weights SET pesoKg = :pesoKg, fechaPesaje = :fechaPesaje, condicionCorporal = :condicionCorporal, notas = :notas WHERE id = :id")
    suspend fun updateWeight(id: String, pesoKg: Double, fechaPesaje: String, condicionCorporal: Long, notas: String)

    @Query("SELECT * FROM local_weights WHERE animalId = :animalId ORDER BY fechaPesaje DESC, createdAtMillis DESC LIMIT 1")
    suspend fun getLatestWeightForAnimal(animalId: String): LocalWeightEntity?

    @Transaction
    suspend fun updateWeightAndSyncAnimal(
        id: String,
        animalId: String,
        pesoKg: Double,
        fechaPesaje: String,
        condicionCorporal: Long,
        notas: String
    ) {
        updateWeight(id, pesoKg, fechaPesaje, condicionCorporal, notas)
        if (animalId.isNotBlank()) {
            getLatestWeightForAnimal(animalId)?.let { latest ->
                updateAnimalWeight(animalId, latest.pesoKg, latest.fechaPesaje, System.currentTimeMillis())
            }
        }
    }

    @Transaction
    suspend fun insertVaccinationsBatch(entities: List<LocalVaccinationEntity>) {
        entities.forEach { insertVaccination(it) }
    }

    @Transaction
    suspend fun insertSprayBathsBatch(entities: List<LocalSprayBathEntity>) {
        entities.forEach { insertSprayBath(it) }
    }

    @Transaction
    suspend fun insertWeightAndUpdateAnimal(entity: LocalWeightEntity) {
        insertWeight(entity)
        updateAnimalWeight(entity.animalId, entity.pesoKg, entity.fechaPesaje, System.currentTimeMillis())
    }

    @Transaction
    suspend fun insertWeightsBatchAndUpdateAnimals(entities: List<LocalWeightEntity>) {
        val now = System.currentTimeMillis()
        entities.forEach { entity ->
            insertWeight(entity)
            updateAnimalWeight(entity.animalId, entity.pesoKg, entity.fechaPesaje, now)
        }
    }

    // Inseminations
    @Query("SELECT * FROM local_inseminations ORDER BY fechaInseminacion DESC, createdAtMillis DESC")
    fun observeInseminations(): Flow<List<LocalInseminationEntity>>

    @Query("SELECT * FROM local_inseminations")
    suspend fun getInseminationsOnce(): List<LocalInseminationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInsemination(entity: LocalInseminationEntity)

    @Query("UPDATE local_inseminations SET resultado = :resultado WHERE id = :id")
    suspend fun updateInseminationResult(id: String, resultado: String)

    @Query("UPDATE local_inseminations SET fechaInseminacion = :fecha, tipoServicio = :tipo, toroRaza = :toro, toroPureza = :pureza, codigoPajilla = :codigo, inseminador = :inseminador, fechaChequeoPrenez = :chequeo, resultado = :resultado, notas = :notas WHERE id = :id")
    suspend fun updateInsemination(
        id: String,
        fecha: String,
        tipo: String,
        toro: String,
        pureza: String,
        codigo: String,
        inseminador: String,
        chequeo: String,
        resultado: String,
        notas: String
    )

    @Transaction
    suspend fun updateInseminationAndSyncCow(
        id: String,
        vacaId: String,
        fecha: String,
        tipo: String,
        toro: String,
        pureza: String,
        codigo: String,
        inseminador: String,
        chequeo: String,
        resultado: String,
        notas: String,
        newRepro: String
    ) {
        updateInsemination(id, fecha, tipo, toro, pureza, codigo, inseminador, chequeo, resultado, notas)
        if (vacaId.isNotBlank()) {
            updateAnimalReproStatusOnly(vacaId, newRepro, System.currentTimeMillis())
        }
    }

    @Query("DELETE FROM local_inseminations WHERE id = :id")
    suspend fun deleteInsemination(id: String)

    @Transaction
    suspend fun insertInseminationAndSyncCow(entity: LocalInseminationEntity, newRepro: String) {
        insertInsemination(entity)
        updateAnimalReproStatusOnly(entity.vacaId, newRepro, System.currentTimeMillis())
    }

    @Transaction
    suspend fun insertInseminationsBatchAndSyncCows(pairs: List<Pair<LocalInseminationEntity, String>>) {
        val now = System.currentTimeMillis()
        pairs.forEach { (entity, newRepro) ->
            insertInsemination(entity)
            updateAnimalReproStatusOnly(entity.vacaId, newRepro, now)
        }
    }

    // Pregnancies
    @Query("SELECT * FROM local_pregnancies ORDER BY fechaProbableParto DESC, createdAtMillis DESC")
    fun observePregnancies(): Flow<List<LocalPregnancyEntity>>

    @Query("SELECT * FROM local_pregnancies")
    suspend fun getPregnanciesOnce(): List<LocalPregnancyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPregnancy(entity: LocalPregnancyEntity)

    @Query("UPDATE local_pregnancies SET mesesGestacion = :meses, estado = :estado, fechaProbableParto = :fechaParto, notas = :notas, fechaInseminacion = :fechaInsem, fechaConfirmacion = :fechaConf, toroPadre = :toroPadre, toroPureza = :toroPureza, tipoServicio = :tipoServicio WHERE id = :id")
    suspend fun updatePregnancy(
        id: String,
        meses: Long,
        estado: String,
        fechaParto: String,
        notas: String,
        fechaInsem: String,
        fechaConf: String,
        toroPadre: String,
        toroPureza: String,
        tipoServicio: String
    )

    @Query("UPDATE local_pregnancies SET estado = :estado WHERE id = :id")
    suspend fun updatePregnancyStatus(id: String, estado: String)

    @Query("DELETE FROM local_pregnancies WHERE id = :id")
    suspend fun deletePregnancy(id: String)

    @Transaction
    suspend fun confirmInseminationPositive(
        insemId: String,
        pregnancy: LocalPregnancyEntity
    ) {
        updateInseminationResult(insemId, InseminationResult.POSITIVA.name)
        insertPregnancy(pregnancy)
        updateAnimalRepro(
            pregnancy.vacaId,
            ReproductiveStatus.PRENADA.name,
            pregnancy.fechaProbableParto,
            System.currentTimeMillis()
        )
    }

    @Transaction
    suspend fun insertPregnancyAndSyncCow(entity: LocalPregnancyEntity) {
        insertPregnancy(entity)
        updateAnimalRepro(
            entity.vacaId,
            ReproductiveStatus.PRENADA.name,
            entity.fechaProbableParto,
            System.currentTimeMillis()
        )
    }

    // Calvings
    @Query("SELECT * FROM local_calvings ORDER BY fechaParto DESC, createdAtMillis DESC")
    fun observeCalvings(): Flow<List<LocalCalvingEntity>>

    @Query("SELECT * FROM local_calvings")
    suspend fun getCalvingsOnce(): List<LocalCalvingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalving(entity: LocalCalvingEntity)

    @Query("UPDATE local_calvings SET fechaParto = :fechaParto, estadoParto = :estado, tipoParto = :tipo, criasVivas = :crias, sexoCria = :sexo, pesoCriaKg = :peso, observaciones = :obs WHERE id = :id")
    suspend fun updateCalving(id: String, fechaParto: String, estado: String, tipo: String, crias: Long, sexo: String, peso: Double, obs: String)

    @Query("DELETE FROM local_calvings WHERE id = :id")
    suspend fun deleteCalving(id: String)

    @Transaction
    suspend fun insertCalvingAndSync(entity: LocalCalvingEntity) {
        insertCalving(entity)
        val inProcess = entity.estadoParto == CalvingStatus.EN_PROCESO.name
        updateAnimalRepro(
            entity.vacaId,
            if (inProcess) ReproductiveStatus.EN_PARTO.name else ReproductiveStatus.VACIA.name,
            if (inProcess) entity.fechaParto else "",
            System.currentTimeMillis()
        )
        if (!inProcess && entity.pregnancyId.isNotBlank()) {
            updatePregnancyStatus(entity.pregnancyId, PregnancyStatus.FINALIZADA.name)
        }
    }

    @Transaction
    suspend fun completeCalvingAndSync(
        calvingId: String,
        vacaId: String,
        pregnancyId: String,
        wasInProcess: Boolean,
        newDate: String,
        newStatus: CalvingStatus,
        tipoParto: CalvingType,
        criasVivas: Long,
        sexoCria: CalfSex,
        pesoCriaKg: Double,
        observaciones: String
    ) {
        updateCalving(
            id = calvingId,
            fechaParto = newDate,
            estado = newStatus.name,
            tipo = tipoParto.name,
            crias = criasVivas,
            sexo = sexoCria.name,
            peso = pesoCriaKg,
            obs = observaciones
        )
        val inProcess = newStatus == CalvingStatus.EN_PROCESO
        if (inProcess) {
            updateAnimalRepro(
                vacaId,
                ReproductiveStatus.EN_PARTO.name,
                newDate,
                System.currentTimeMillis()
            )
        } else if (wasInProcess) {
            updateAnimalRepro(
                vacaId,
                ReproductiveStatus.VACIA.name,
                "",
                System.currentTimeMillis()
            )
            if (pregnancyId.isNotBlank()) {
                updatePregnancyStatus(pregnancyId, PregnancyStatus.FINALIZADA.name)
            }
        }
    }

    // Lots
    @Query("SELECT * FROM local_lots ORDER BY fecha DESC, updatedAtMillis DESC")
    fun observeLots(): Flow<List<LocalLotEntity>>

    @Query("SELECT * FROM local_lots ORDER BY fecha DESC, updatedAtMillis DESC")
    suspend fun getLotsOnce(): List<LocalLotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLot(entity: LocalLotEntity)

    @Query("DELETE FROM local_lots WHERE id = :id")
    suspend fun deleteLot(id: String)

    @Query("DELETE FROM local_lots")
    suspend fun clearLots()

    @Query("DELETE FROM local_calvings")
    suspend fun clearCalvings()

    @Query("DELETE FROM local_pregnancies")
    suspend fun clearPregnancies()

    @Query("DELETE FROM local_inseminations")
    suspend fun clearInseminations()

    @Query("DELETE FROM local_weights")
    suspend fun clearWeights()

    @Query("DELETE FROM local_vaccinations")
    suspend fun clearVaccinations()

    @Query("DELETE FROM local_spray_baths")
    suspend fun clearSprayBaths()

    @Query("DELETE FROM local_animals")
    suspend fun clearAnimals()

    @Transaction
    suspend fun clearAll() {
        clearLots()
        clearCalvings()
        clearPregnancies()
        clearInseminations()
        clearWeights()
        clearVaccinations()
        clearSprayBaths()
        clearAnimals()
    }

    @Transaction
    suspend fun importAll(
        animals: List<LocalAnimalEntity>,
        vaccinations: List<LocalVaccinationEntity>,
        weights: List<LocalWeightEntity>,
        inseminations: List<LocalInseminationEntity>,
        pregnancies: List<LocalPregnancyEntity>,
        calvings: List<LocalCalvingEntity>,
        sprayBaths: List<LocalSprayBathEntity> = emptyList(),
        lots: List<LocalLotEntity> = emptyList()
    ) {
        animals.forEach { upsertAnimal(it) }
        vaccinations.forEach { insertVaccination(it) }
        sprayBaths.forEach { insertSprayBath(it) }
        weights.forEach { insertWeight(it) }
        inseminations.forEach { insertInsemination(it) }
        pregnancies.forEach { insertPregnancy(it) }
        calvings.forEach { insertCalving(it) }
        lots.forEach { upsertLot(it) }
    }
}

@Database(
    entities = [
        LocalAnimalEntity::class,
        LocalVaccinationEntity::class,
        LocalSprayBathEntity::class,
        LocalWeightEntity::class,
        LocalInseminationEntity::class,
        LocalPregnancyEntity::class,
        LocalCalvingEntity::class,
        LocalLotEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class LocalLivestockDatabase : RoomDatabase() {
    abstract fun dao(): LocalGanadoDao

    companion object {
        @Volatile
        private var INSTANCE: LocalLivestockDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_animals ADD COLUMN fechaRegistro TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_animals ADD COLUMN clasificacionEngorde TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_pregnancies ADD COLUMN tipoServicio TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_animals ADD COLUMN numeroPartos INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE local_animals ADD COLUMN madreId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_animals ADD COLUMN madreNombre TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_animals ADD COLUMN padreId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_animals ADD COLUMN padreNombre TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_animals ADD COLUMN nivelPureza TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_animals ADD COLUMN padrePureza TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_inseminations ADD COLUMN toroPureza TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_pregnancies ADD COLUMN fechaInseminacion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_pregnancies ADD COLUMN toroPureza TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_animals ADD COLUMN madrePureza TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `local_spray_baths` (`id` TEXT NOT NULL, `animalId` TEXT NOT NULL, `animalArete` TEXT NOT NULL, `animalNombre` TEXT NOT NULL, `componente` TEXT NOT NULL, `dosis` TEXT NOT NULL, `fechaAplicacion` TEXT NOT NULL, `observaciones` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_animals ADD COLUMN madreRaza TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_animals ADD COLUMN padreRaza TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `local_lots` (`id` TEXT NOT NULL, `nombre` TEXT NOT NULL, `ubicacion` TEXT NOT NULL, `fecha` TEXT NOT NULL, `animalIdsJson` TEXT NOT NULL, `notas` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_animals ADD COLUMN promedioLecheKgDia REAL NOT NULL DEFAULT 0.0")
            }
        }

        fun getInstance(context: Context): LocalLivestockDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalLivestockDatabase::class.java,
                    "ganadopro_local.db"
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11
                ).build().also { INSTANCE = it }
            }
        }

        fun clearAllLocalData(context: Context) {
            getInstance(context).clearAllTables()
        }
    }
}

class LocalLivestockRepository(
    private val dao: LocalGanadoDao
) : LivestockDataSource {

    constructor(context: Context) : this(LocalLivestockDatabase.getInstance(context).dao())

    fun observeLocalRecordCount(): Flow<Int> = combine(
        dao.observeAnimals(),
        dao.observeVaccinations(),
        dao.observeSprayBaths(),
        dao.observeWeights(),
        dao.observeInseminations(),
        dao.observePregnancies(),
        dao.observeCalvings(),
        dao.observeLots()
    ) { lists ->
        lists.sumOf { it.size }
    }

    override fun observeAnimals(): Flow<List<Animal>> = dao.observeAnimals().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeVaccinations(): Flow<List<VaccinationRecord>> = dao.observeVaccinations().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeSprayBaths(): Flow<List<SprayBathRecord>> = dao.observeSprayBaths().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeWeights(): Flow<List<WeightRecord>> = dao.observeWeights().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeInseminations(): Flow<List<InseminationRecord>> = dao.observeInseminations().map { list ->
        list.map { it.toDomain() }
    }

    override fun observePregnancies(): Flow<List<PregnancyRecord>> = dao.observePregnancies().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeCalvings(): Flow<List<CalvingRecord>> = dao.observeCalvings().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeLots(): Flow<List<LotRecord>> = dao.observeLots().map { list ->
        list.map { it.toDomain() }
    }

    override suspend fun saveAnimal(animal: Animal): Result<String> = runSafely {
        val id = animal.id.ifBlank { newLocalId() }
        val category = AnimalCategory.fromRaw(animal.categoria).name
        val clasificacion = if (category == AnimalCategory.ENGORDE.name) {
            com.example.model.EngordeClassification.fromRaw(animal.clasificacionEngorde).name
        } else ""
        val sex = AnimalSex.fromRaw(animal.sexo).name
        val resolvedRepro = if (category == AnimalCategory.ENGORDE.name || sex == AnimalSex.MACHO.name) {
            ReproductiveStatus.NO_APLICA.name
        } else {
            ReproductiveStatus.fromRaw(animal.estadoReproductivo).name
        }
        val isCow = category == AnimalCategory.VACA.name && sex == AnimalSex.HEMBRA.name
        val resolvedPartos = if (isCow) {
            animal.numeroPartos.coerceIn(0L, 50L)
        } else {
            0L
        }
        val resolvedLecheKgDia = if (isCow) {
            animal.promedioLecheKgDia.coerceIn(0.0, 150.0)
        } else {
            0.0
        }
        val safeMadreId = animal.madreId.trim().take(128).takeIf { it != id }.orEmpty()
        val safePadreId = animal.padreId.trim().take(128).takeIf { it != id }.orEmpty()
        val safeNivelPureza = animal.nivelPureza.trim().take(50)
        val safeMadrePureza = animal.madrePureza.trim().take(50)
        val safePadrePureza = animal.padrePureza.trim().take(50)
        val entity = LocalAnimalEntity(
            id = id,
            arete = animal.arete.trim().take(30),
            nombre = animal.nombre.trim().take(60),
            categoria = category,
            clasificacionEngorde = clasificacion,
            raza = animal.raza.trim().take(50),
            sexo = sex,
            fechaRegistro = animal.fechaRegistro.trim().take(20),
            fechaNacimiento = animal.fechaNacimiento.trim().take(20),
            lote = "",
            estadoSalud = HealthStatus.SANO.name,
            estadoReproductivo = resolvedRepro,
            pesoActualKg = animal.pesoActualKg.coerceIn(0.0, 2500.0),
            fechaUltimoPeso = animal.fechaUltimoPeso.trim().take(20),
            fechaProbableParto = animal.fechaProbableParto.trim().take(20),
            numeroPartos = resolvedPartos,
            promedioLecheKgDia = resolvedLecheKgDia,
            madreId = safeMadreId,
            madreNombre = animal.madreNombre.trim().take(80),
            madreRaza = animal.madreRaza.trim().take(50),
            madrePureza = safeMadrePureza,
            padreId = safePadreId,
            padreNombre = animal.padreNombre.trim().take(80),
            padreRaza = animal.padreRaza.trim().take(50),
            nivelPureza = safeNivelPureza,
            padrePureza = safePadrePureza,
            notas = animal.notas.trim().take(500),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertAnimal(entity)
        id
    }

    override suspend fun deleteAnimal(animalId: String): Result<Unit> = runSafely {
        dao.deleteAnimal(animalId)
    }

    override suspend fun addVaccination(record: VaccinationRecord): Result<Unit> = runSafely {
        dao.insertVaccination(record.toLocalEntity())
    }

    override suspend fun addVaccinations(records: List<VaccinationRecord>): Result<Int> = runSafely {
        if (records.isEmpty()) return@runSafely 0
        val now = System.currentTimeMillis()
        val entities = records.mapIndexed { idx, rec -> rec.toLocalEntity(now + idx) }
        dao.insertVaccinationsBatch(entities)
        entities.size
    }

    override suspend fun updateVaccination(record: VaccinationRecord): Result<Unit> = runSafely {
        require(record.id.isNotBlank()) { "Registro de vacunación inválido." }
        dao.updateVaccination(
            id = record.id,
            vacuna = record.vacuna.trim().take(80),
            dosis = record.dosis.trim().take(40),
            lote = record.loteVacuna.trim().take(40),
            fecha = record.fechaAplicacion.trim().take(20),
            proxima = record.proximaDosis.trim().take(20),
            vet = record.veterinario.trim().take(60),
            obs = record.observaciones.trim().take(300)
        )
    }

    override suspend fun deleteVaccination(vaccinationId: String): Result<Unit> = runSafely {
        dao.deleteVaccination(vaccinationId)
    }

    override suspend fun addSprayBath(record: SprayBathRecord): Result<Unit> = runSafely {
        dao.insertSprayBath(record.toLocalEntity())
    }

    override suspend fun addSprayBaths(records: List<SprayBathRecord>): Result<Int> = runSafely {
        if (records.isEmpty()) return@runSafely 0
        val now = System.currentTimeMillis()
        val entities = records.mapIndexed { idx, rec -> rec.toLocalEntity(now + idx) }
        dao.insertSprayBathsBatch(entities)
        entities.size
    }

    override suspend fun updateSprayBath(record: SprayBathRecord): Result<Unit> = runSafely {
        require(record.id.isNotBlank()) { "Registro de baño inválido." }
        dao.updateSprayBath(
            id = record.id,
            componente = record.componente.trim().take(80),
            dosis = record.dosis.trim().take(40),
            fecha = record.fechaAplicacion.trim().take(20),
            obs = record.observaciones.trim().take(300)
        )
    }

    override suspend fun deleteSprayBath(sprayBathId: String): Result<Unit> = runSafely {
        dao.deleteSprayBath(sprayBathId)
    }

    override suspend fun addWeightRecord(record: WeightRecord): Result<Unit> = runSafely {
        dao.insertWeightAndUpdateAnimal(record.toLocalEntity())
    }

    override suspend fun addWeightRecords(records: List<WeightRecord>): Result<Int> = runSafely {
        if (records.isEmpty()) return@runSafely 0
        val now = System.currentTimeMillis()
        val entities = records.mapIndexed { idx, rec -> rec.toLocalEntity(now + idx) }
        dao.insertWeightsBatchAndUpdateAnimals(entities)
        entities.size
    }

    override suspend fun updateWeightRecord(record: WeightRecord): Result<Unit> = runSafely {
        require(record.id.isNotBlank()) { "Registro de pesaje inválido." }
        dao.updateWeightAndSyncAnimal(
            id = record.id,
            animalId = record.animalId,
            pesoKg = record.pesoKg.coerceIn(1.0, 2500.0),
            fechaPesaje = record.fechaPesaje.trim().take(20),
            condicionCorporal = record.condicionCorporal.coerceIn(1L, 5L),
            notas = record.notas.trim().take(300)
        )
    }

    override suspend fun deleteWeightRecord(weightId: String): Result<Unit> = runSafely {
        dao.deleteWeight(weightId)
    }

    override suspend fun addInsemination(record: InseminationRecord): Result<Unit> = runSafely {
        val (entity, newRepro) = record.toLocalEntityWithStatus()
        dao.insertInseminationAndSyncCow(entity, newRepro)
    }

    override suspend fun addInseminations(records: List<InseminationRecord>): Result<Int> = runSafely {
        if (records.isEmpty()) return@runSafely 0
        val now = System.currentTimeMillis()
        val pairs = records.mapIndexed { idx, rec -> rec.toLocalEntityWithStatus(now + idx) }
        dao.insertInseminationsBatchAndSyncCows(pairs)
        pairs.size
    }

    override suspend fun updateInsemination(record: InseminationRecord): Result<Unit> = runSafely {
        require(record.id.isNotBlank()) { "Registro de servicio inválido." }
        val resultStatus = InseminationResult.fromRaw(record.resultado).name
        val newRepro = when (resultStatus) {
            InseminationResult.POSITIVA.name -> ReproductiveStatus.PRENADA.name
            InseminationResult.NEGATIVA.name -> ReproductiveStatus.VACIA.name
            else -> ReproductiveStatus.INSEMINADA.name
        }
        dao.updateInseminationAndSyncCow(
            id = record.id,
            vacaId = record.vacaId,
            fecha = record.fechaInseminacion.trim().take(20),
            tipo = ServiceType.fromRaw(record.tipoServicio).name,
            toro = record.toroRaza.trim().take(80),
            pureza = record.toroPureza.trim().take(50),
            codigo = record.codigoPajilla.trim().take(40),
            inseminador = record.inseminador.trim().take(60),
            chequeo = record.fechaChequeoPrenez.trim().take(20),
            resultado = resultStatus,
            notas = record.notas.trim().take(300),
            newRepro = newRepro
        )
    }

    private fun VaccinationRecord.toLocalEntity(ts: Long = System.currentTimeMillis()) = LocalVaccinationEntity(
        id = id.ifBlank { newLocalId() },
        animalId = animalId,
        animalArete = animalArete.trim().take(30),
        animalNombre = animalNombre.trim().take(60),
        vacuna = vacuna.trim().take(80),
        dosis = dosis.trim().take(40),
        loteVacuna = loteVacuna.trim().take(40),
        fechaAplicacion = fechaAplicacion.trim().take(20),
        proximaDosis = proximaDosis.trim().take(20),
        veterinario = veterinario.trim().take(60),
        observaciones = observaciones.trim().take(300),
        createdAtMillis = ts
    )

    private fun SprayBathRecord.toLocalEntity(ts: Long = System.currentTimeMillis()) = LocalSprayBathEntity(
        id = id.ifBlank { newLocalId() },
        animalId = animalId,
        animalArete = animalArete.trim().take(30),
        animalNombre = animalNombre.trim().take(60),
        componente = componente.trim().take(80),
        dosis = dosis.trim().take(40),
        fechaAplicacion = fechaAplicacion.trim().take(20),
        observaciones = observaciones.trim().take(300),
        createdAtMillis = ts
    )

    private fun WeightRecord.toLocalEntity(ts: Long = System.currentTimeMillis()) = LocalWeightEntity(
        id = id.ifBlank { newLocalId() },
        animalId = animalId,
        animalArete = animalArete.trim().take(30),
        animalNombre = animalNombre.trim().take(60),
        pesoKg = pesoKg.coerceIn(1.0, 2500.0),
        fechaPesaje = fechaPesaje.trim().take(20),
        condicionCorporal = condicionCorporal.coerceIn(1L, 5L),
        notas = notas.trim().take(300),
        createdAtMillis = ts
    )

    private fun InseminationRecord.toLocalEntityWithStatus(ts: Long = System.currentTimeMillis()): Pair<LocalInseminationEntity, String> {
        val resultStatus = InseminationResult.fromRaw(resultado).name
        val newRepro = when (resultStatus) {
            InseminationResult.POSITIVA.name -> ReproductiveStatus.PRENADA.name
            InseminationResult.NEGATIVA.name -> ReproductiveStatus.VACIA.name
            else -> ReproductiveStatus.INSEMINADA.name
        }
        val entity = LocalInseminationEntity(
            id = id.ifBlank { newLocalId() },
            vacaId = vacaId,
            vacaArete = vacaArete.trim().take(30),
            vacaNombre = vacaNombre.trim().take(60),
            fechaInseminacion = fechaInseminacion.trim().take(20),
            tipoServicio = ServiceType.fromRaw(tipoServicio).name,
            toroRaza = toroRaza.trim().take(80),
            toroPureza = toroPureza.trim().take(50),
            codigoPajilla = codigoPajilla.trim().take(40),
            inseminador = inseminador.trim().take(60),
            fechaChequeoPrenez = fechaChequeoPrenez.trim().take(20),
            resultado = resultStatus,
            notas = notas.trim().take(300),
            createdAtMillis = ts
        )
        return entity to newRepro
    }

    override suspend fun confirmInseminationOutcome(
        record: InseminationRecord,
        newResult: InseminationResult,
        fechaConfirmacion: String,
        fechaProbableParto: String,
        mesesGestacion: Long
    ): Result<Unit> = runSafely {
        if (newResult == InseminationResult.POSITIVA) {
            val autoCalc = calculateGestationFromDates(record.fechaInseminacion)
            val resolvedMonths = (autoCalc?.months ?: mesesGestacion).coerceIn(1L, 10L)
            val resolvedExpected = fechaProbableParto.trim().ifBlank { autoCalc?.probableCalvingDateIso.orEmpty() }.take(20)
            val pregStatus = if (resolvedMonths >= 8L) {
                PregnancyStatus.PROXIMA_PARTO.name
            } else {
                PregnancyStatus.ACTIVA.name
            }
            dao.confirmInseminationPositive(
                insemId = record.id,
                pregnancy = LocalPregnancyEntity(
                    id = newLocalId(),
                    vacaId = record.vacaId,
                    vacaArete = record.vacaArete,
                    vacaNombre = record.vacaNombre,
                    inseminationId = record.id,
                    tipoServicio = ServiceType.fromRaw(record.tipoServicio).name,
                    fechaInseminacion = record.fechaInseminacion.trim().take(20),
                    fechaConfirmacion = fechaConfirmacion.trim().take(20),
                    fechaProbableParto = resolvedExpected,
                    toroPadre = record.toroRaza.trim().take(80),
                    toroPureza = record.toroPureza.trim().take(50),
                    mesesGestacion = resolvedMonths,
                    estado = pregStatus,
                    notas = "Confirmada desde servicio (${record.fechaInseminacion})",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        } else {
            dao.updateInseminationResult(record.id, newResult.name)
            if (newResult == InseminationResult.NEGATIVA) {
                dao.updateAnimalReproStatusOnly(
                    record.vacaId,
                    ReproductiveStatus.VACIA.name,
                    System.currentTimeMillis()
                )
            }
        }
    }

    override suspend fun deleteInsemination(inseminationId: String): Result<Unit> = runSafely {
        dao.deleteInsemination(inseminationId)
    }

    override suspend fun addPregnancy(record: PregnancyRecord): Result<Unit> = runSafely {
        val autoCalc = calculateGestationFromDates(record.fechaInseminacion)
        val resolvedMonths = (autoCalc?.months ?: record.mesesGestacion).coerceIn(1L, 10L)
        val resolvedExpected = record.fechaProbableParto.trim().ifBlank { autoCalc?.probableCalvingDateIso.orEmpty() }.take(20)
        dao.insertPregnancyAndSyncCow(
            LocalPregnancyEntity(
                id = record.id.ifBlank { newLocalId() },
                vacaId = record.vacaId,
                vacaArete = record.vacaArete.trim().take(30),
                vacaNombre = record.vacaNombre.trim().take(60),
                inseminationId = record.inseminationId.trim().take(128),
                tipoServicio = record.tipoServicio.trim().take(40).ifBlank { ServiceType.ARTIFICIAL.name },
                fechaInseminacion = record.fechaInseminacion.trim().take(20),
                fechaConfirmacion = record.fechaConfirmacion.trim().take(20),
                fechaProbableParto = resolvedExpected,
                toroPadre = record.toroPadre.trim().take(80),
                toroPureza = record.toroPureza.trim().take(50),
                mesesGestacion = resolvedMonths,
                estado = PregnancyStatus.fromRaw(record.estado).name,
                notas = record.notas.trim().take(300),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun updatePregnancy(
        pregnancy: PregnancyRecord,
        newMonths: Long,
        newStatus: PregnancyStatus,
        newExpectedDate: String,
        newNotes: String,
        newServiceDate: String,
        newConfirmationDate: String,
        newBull: String,
        newBullPurity: String,
        newServiceType: String
    ): Result<Unit> = runSafely {
        val safeServiceDate = newServiceDate.trim().take(20)
        val safeConfDate = newConfirmationDate.trim().take(20)
        val safeServiceType = newServiceType.trim().takeIf {
            it == ServiceType.ARTIFICIAL.name || it == ServiceType.MONTA_NATURAL.name
        }.orEmpty()
        val autoCalc = calculateGestationFromDates(safeServiceDate)
        val resolvedMonths = (autoCalc?.months ?: newMonths).coerceIn(1L, 10L)
        dao.updatePregnancy(
            id = pregnancy.id,
            meses = resolvedMonths,
            estado = newStatus.name,
            fechaParto = newExpectedDate.trim().take(20),
            notas = newNotes.trim().take(300),
            fechaInsem = safeServiceDate,
            fechaConf = safeConfDate,
            toroPadre = newBull.trim().take(80),
            toroPureza = newBullPurity.trim().take(50),
            tipoServicio = safeServiceType
        )
        val cowRepro = when (newStatus) {
            PregnancyStatus.ACTIVA, PregnancyStatus.PROXIMA_PARTO -> ReproductiveStatus.PRENADA.name
            PregnancyStatus.FINALIZADA, PregnancyStatus.PERDIDA -> ReproductiveStatus.VACIA.name
        }
        val cowDate = if (newStatus == PregnancyStatus.FINALIZADA || newStatus == PregnancyStatus.PERDIDA) {
            ""
        } else {
            newExpectedDate.trim().take(20)
        }
        dao.updateAnimalRepro(pregnancy.vacaId, cowRepro, cowDate, System.currentTimeMillis())
    }

    override suspend fun deletePregnancy(pregnancyId: String): Result<Unit> = runSafely {
        dao.deletePregnancy(pregnancyId)
    }

    override suspend fun addCalving(record: CalvingRecord): Result<Unit> = runSafely {
        dao.insertCalvingAndSync(
            LocalCalvingEntity(
                id = record.id.ifBlank { newLocalId() },
                vacaId = record.vacaId,
                vacaArete = record.vacaArete.trim().take(30),
                vacaNombre = record.vacaNombre.trim().take(60),
                pregnancyId = record.pregnancyId.trim().take(128),
                fechaParto = record.fechaParto.trim().take(20),
                estadoParto = CalvingStatus.fromRaw(record.estadoParto).name,
                tipoParto = CalvingType.fromRaw(record.tipoParto).name,
                criasVivas = record.criasVivas.coerceIn(0L, 4L),
                sexoCria = CalfSex.fromRaw(record.sexoCria).name,
                pesoCriaKg = record.pesoCriaKg.coerceIn(0.0, 120.0),
                observaciones = record.observaciones.trim().take(400),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun completeCalving(
        calving: CalvingRecord,
        newStatus: CalvingStatus,
        tipoParto: CalvingType,
        criasVivas: Long,
        sexoCria: CalfSex,
        pesoCriaKg: Double,
        observaciones: String,
        newDate: String
    ): Result<Unit> = runSafely {
        val safeDate = newDate.trim().ifBlank { calving.fechaParto.trim() }.take(20)
        dao.completeCalvingAndSync(
            calvingId = calving.id,
            vacaId = calving.vacaId,
            pregnancyId = calving.pregnancyId,
            wasInProcess = calving.estadoParto == CalvingStatus.EN_PROCESO.name,
            newDate = safeDate,
            newStatus = newStatus,
            tipoParto = tipoParto,
            criasVivas = criasVivas.coerceIn(0L, 4L),
            sexoCria = sexoCria,
            pesoCriaKg = pesoCriaKg.coerceIn(0.0, 120.0),
            observaciones = observaciones.trim().take(400)
        )
    }

    override suspend fun deleteCalving(calvingId: String): Result<Unit> = runSafely {
        dao.deleteCalving(calvingId)
    }

    override suspend fun saveLot(lot: LotRecord): Result<String> = runSafely {
        val now = System.currentTimeMillis()
        val id = lot.id.ifBlank { newLocalId() }
        val nombre = lot.nombre.trim().take(60)
        val ubicacion = lot.ubicacion.trim().take(80)
        val fecha = lot.fecha.trim().take(20)
        require(nombre.isNotEmpty()) { "Ingresa el nombre del lote." }
        require(ubicacion.isNotEmpty()) { "Ingresa la ubicación del lote." }
        require(fecha.isNotEmpty()) { "Selecciona la fecha del lote." }
        dao.upsertLot(
            LocalLotEntity(
                id = id,
                nombre = nombre,
                ubicacion = ubicacion,
                fecha = fecha,
                animalIdsJson = encodeStringListJson(lot.animalIds.take(500)),
                notas = lot.notas.trim().take(400),
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        id
    }

    override suspend fun deleteLot(lotId: String): Result<Unit> = runSafely {
        dao.deleteLot(lotId)
    }

    suspend fun syncAllToCloud(cloudRepo: LivestockRepository): Result<Int> = runSafely {
        val animals = dao.getAnimalsOnce().map { it.toDomain() }
        val vaccinations = dao.getVaccinationsOnce().map { it.toDomain() }
        val sprayBaths = dao.getSprayBathsOnce().map { it.toDomain() }
        val weights = dao.getWeightsOnce().map { it.toDomain() }
        val inseminations = dao.getInseminationsOnce().map { it.toDomain() }
        val pregnancies = dao.getPregnanciesOnce().map { it.toDomain() }
        val calvings = dao.getCalvingsOnce().map { it.toDomain() }
        val lots = dao.getLotsOnce().map { it.toDomain() }

        val total = animals.size + vaccinations.size + sprayBaths.size + weights.size +
            inseminations.size + pregnancies.size + calvings.size + lots.size

        if (total == 0) return@runSafely 0

        cloudRepo.importLocalRecords(
            animals = animals,
            vaccinations = vaccinations,
            weights = weights,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            sprayBaths = sprayBaths,
            lots = lots
        ).getOrThrow()

        dao.clearAll()
        total
    }

    override suspend fun importBackupRecords(
        animals: List<Animal>,
        vaccinations: List<VaccinationRecord>,
        weights: List<WeightRecord>,
        inseminations: List<InseminationRecord>,
        pregnancies: List<PregnancyRecord>,
        calvings: List<CalvingRecord>,
        sprayBaths: List<SprayBathRecord>,
        lots: List<LotRecord>
    ): Result<Int> = runSafely {
        val now = System.currentTimeMillis()
        dao.importAll(
            animals = animals.map { a ->
                LocalAnimalEntity(
                    id = a.id.ifBlank { newLocalId() },
                    arete = a.arete.trim().take(30),
                    nombre = a.nombre.trim().take(60),
                    categoria = AnimalCategory.fromRaw(a.categoria).name,
                    clasificacionEngorde = if (AnimalCategory.fromRaw(a.categoria) == AnimalCategory.ENGORDE) {
                        com.example.model.EngordeClassification.fromRaw(a.clasificacionEngorde).name
                    } else "",
                    raza = a.raza.trim().take(50),
                    sexo = AnimalSex.fromRaw(a.sexo).name,
                    fechaRegistro = a.fechaRegistro.trim().take(20),
                    fechaNacimiento = a.fechaNacimiento.trim().take(20),
                    lote = a.lote.trim().take(60),
                    estadoSalud = HealthStatus.fromRaw(a.estadoSalud).name,
                    estadoReproductivo = ReproductiveStatus.fromRaw(a.estadoReproductivo).name,
                    pesoActualKg = a.pesoActualKg.coerceIn(0.0, 2500.0),
                    fechaUltimoPeso = a.fechaUltimoPeso.trim().take(20),
                    fechaProbableParto = a.fechaProbableParto.trim().take(20),
                    numeroPartos = if (AnimalCategory.fromRaw(a.categoria) == AnimalCategory.VACA &&
                        AnimalSex.fromRaw(a.sexo) == AnimalSex.HEMBRA
                    ) a.numeroPartos.coerceIn(0L, 50L) else 0L,
                    promedioLecheKgDia = if (AnimalCategory.fromRaw(a.categoria) == AnimalCategory.VACA &&
                        AnimalSex.fromRaw(a.sexo) == AnimalSex.HEMBRA
                    ) a.promedioLecheKgDia.coerceIn(0.0, 150.0) else 0.0,
                    madreId = a.madreId.trim().take(128),
                    madreNombre = a.madreNombre.trim().take(80),
                    madreRaza = a.madreRaza.trim().take(50),
                    madrePureza = a.madrePureza.trim().take(50),
                    padreId = a.padreId.trim().take(128),
                    padreNombre = a.padreNombre.trim().take(80),
                    padreRaza = a.padreRaza.trim().take(50),
                    nivelPureza = a.nivelPureza.trim().take(50),
                    padrePureza = a.padrePureza.trim().take(50),
                    notas = a.notas.trim().take(500),
                    updatedAtMillis = now
                )
            },
            vaccinations = vaccinations.map { v ->
                LocalVaccinationEntity(
                    id = v.id.ifBlank { newLocalId() },
                    animalId = v.animalId,
                    animalArete = v.animalArete.trim().take(30),
                    animalNombre = v.animalNombre.trim().take(60),
                    vacuna = v.vacuna.trim().take(80),
                    dosis = v.dosis.trim().take(40),
                    loteVacuna = v.loteVacuna.trim().take(40),
                    fechaAplicacion = v.fechaAplicacion.trim().take(20),
                    proximaDosis = v.proximaDosis.trim().take(20),
                    veterinario = v.veterinario.trim().take(60),
                    observaciones = v.observaciones.trim().take(300),
                    createdAtMillis = now
                )
            },
            weights = weights.map { w ->
                LocalWeightEntity(
                    id = w.id.ifBlank { newLocalId() },
                    animalId = w.animalId,
                    animalArete = w.animalArete.trim().take(30),
                    animalNombre = w.animalNombre.trim().take(60),
                    pesoKg = w.pesoKg.coerceIn(1.0, 2500.0),
                    fechaPesaje = w.fechaPesaje.trim().take(20),
                    condicionCorporal = w.condicionCorporal.coerceIn(1L, 5L),
                    notas = w.notas.trim().take(300),
                    createdAtMillis = now
                )
            },
            inseminations = inseminations.map { ins ->
                LocalInseminationEntity(
                    id = ins.id.ifBlank { newLocalId() },
                    vacaId = ins.vacaId,
                    vacaArete = ins.vacaArete.trim().take(30),
                    vacaNombre = ins.vacaNombre.trim().take(60),
                    fechaInseminacion = ins.fechaInseminacion.trim().take(20),
                    tipoServicio = ServiceType.fromRaw(ins.tipoServicio).name,
                    toroRaza = ins.toroRaza.trim().take(80),
                    toroPureza = ins.toroPureza.trim().take(50),
                    codigoPajilla = ins.codigoPajilla.trim().take(40),
                    inseminador = ins.inseminador.trim().take(60),
                    fechaChequeoPrenez = ins.fechaChequeoPrenez.trim().take(20),
                    resultado = InseminationResult.fromRaw(ins.resultado).name,
                    notas = ins.notas.trim().take(300),
                    createdAtMillis = now
                )
            },
            pregnancies = pregnancies.map { p ->
                LocalPregnancyEntity(
                    id = p.id.ifBlank { newLocalId() },
                    vacaId = p.vacaId,
                    vacaArete = p.vacaArete.trim().take(30),
                    vacaNombre = p.vacaNombre.trim().take(60),
                    inseminationId = p.inseminationId.trim().take(128),
                    tipoServicio = p.tipoServicio.trim().take(40),
                    fechaInseminacion = p.fechaInseminacion.trim().take(20),
                    fechaConfirmacion = p.fechaConfirmacion.trim().take(20),
                    fechaProbableParto = p.fechaProbableParto.trim().take(20),
                    toroPadre = p.toroPadre.trim().take(80),
                    toroPureza = p.toroPureza.trim().take(50),
                    mesesGestacion = p.mesesGestacion.coerceIn(1L, 10L),
                    estado = PregnancyStatus.fromRaw(p.estado).name,
                    notas = p.notas.trim().take(300),
                    createdAtMillis = now
                )
            },
            calvings = calvings.map { c ->
                LocalCalvingEntity(
                    id = c.id.ifBlank { newLocalId() },
                    vacaId = c.vacaId,
                    vacaArete = c.vacaArete.trim().take(30),
                    vacaNombre = c.vacaNombre.trim().take(60),
                    pregnancyId = c.pregnancyId.trim().take(128),
                    fechaParto = c.fechaParto.trim().take(20),
                    estadoParto = CalvingStatus.fromRaw(c.estadoParto).name,
                    tipoParto = CalvingType.fromRaw(c.tipoParto).name,
                    criasVivas = c.criasVivas.coerceIn(0L, 4L),
                    sexoCria = CalfSex.fromRaw(c.sexoCria).name,
                    pesoCriaKg = c.pesoCriaKg.coerceIn(0.0, 120.0),
                    observaciones = c.observaciones.trim().take(400),
                    createdAtMillis = now
                )
            },
            sprayBaths = sprayBaths.map { s ->
                LocalSprayBathEntity(
                    id = s.id.ifBlank { newLocalId() },
                    animalId = s.animalId,
                    animalArete = s.animalArete.trim().take(30),
                    animalNombre = s.animalNombre.trim().take(60),
                    componente = s.componente.trim().take(80),
                    dosis = s.dosis.trim().take(40),
                    fechaAplicacion = s.fechaAplicacion.trim().take(20),
                    observaciones = s.observaciones.trim().take(300),
                    createdAtMillis = now
                )
            },
            lots = lots.map { l ->
                LocalLotEntity(
                    id = l.id.ifBlank { newLocalId() },
                    nombre = l.nombre.trim().take(60),
                    ubicacion = l.ubicacion.trim().take(80),
                    fecha = l.fecha.trim().take(20),
                    animalIdsJson = encodeStringListJson(l.animalIds.take(500)),
                    notas = l.notas.trim().take(400),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
        )
        animals.size + vaccinations.size + sprayBaths.size + weights.size +
            inseminations.size + pregnancies.size + calvings.size + lots.size
    }

    suspend fun clearAllLocal(): Result<Unit> = runSafely {
        dao.clearAll()
    }

    private inline fun <T> runSafely(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun LocalAnimalEntity.toDomain() = Animal(
    id = id,
    arete = arete,
    nombre = nombre,
    categoria = categoria,
    clasificacionEngorde = clasificacionEngorde,
    raza = raza,
    sexo = sexo,
    fechaRegistro = fechaRegistro,
    fechaNacimiento = fechaNacimiento,
    lote = lote,
    estadoSalud = estadoSalud,
    estadoReproductivo = estadoReproductivo,
    pesoActualKg = pesoActualKg,
    fechaUltimoPeso = fechaUltimoPeso,
    fechaProbableParto = fechaProbableParto,
    numeroPartos = numeroPartos,
    promedioLecheKgDia = promedioLecheKgDia,
    madreId = madreId,
    madreNombre = madreNombre,
    madreRaza = madreRaza,
    madrePureza = madrePureza,
    padreId = padreId,
    padreNombre = padreNombre,
    padreRaza = padreRaza,
    nivelPureza = nivelPureza,
    padrePureza = padrePureza,
    notas = notas
)

private fun LocalVaccinationEntity.toDomain() = VaccinationRecord(
    id = id,
    animalId = animalId,
    animalArete = animalArete,
    animalNombre = animalNombre,
    vacuna = vacuna,
    dosis = dosis,
    loteVacuna = loteVacuna,
    fechaAplicacion = fechaAplicacion,
    proximaDosis = proximaDosis,
    veterinario = veterinario,
    observaciones = observaciones
)

private fun LocalSprayBathEntity.toDomain() = SprayBathRecord(
    id = id,
    animalId = animalId,
    animalArete = animalArete,
    animalNombre = animalNombre,
    componente = componente,
    dosis = dosis,
    fechaAplicacion = fechaAplicacion,
    observaciones = observaciones
)

private fun LocalWeightEntity.toDomain() = WeightRecord(
    id = id,
    animalId = animalId,
    animalArete = animalArete,
    animalNombre = animalNombre,
    pesoKg = pesoKg,
    fechaPesaje = fechaPesaje,
    condicionCorporal = condicionCorporal,
    notas = notas
)

private fun LocalInseminationEntity.toDomain() = InseminationRecord(
    id = id,
    vacaId = vacaId,
    vacaArete = vacaArete,
    vacaNombre = vacaNombre,
    fechaInseminacion = fechaInseminacion,
    tipoServicio = tipoServicio,
    toroRaza = toroRaza,
    toroPureza = toroPureza,
    codigoPajilla = codigoPajilla,
    inseminador = inseminador,
    fechaChequeoPrenez = fechaChequeoPrenez,
    resultado = resultado,
    notas = notas
)

private fun LocalPregnancyEntity.toDomain() = PregnancyRecord(
    id = id,
    vacaId = vacaId,
    vacaArete = vacaArete,
    vacaNombre = vacaNombre,
    inseminationId = inseminationId,
    tipoServicio = tipoServicio,
    fechaInseminacion = fechaInseminacion,
    fechaConfirmacion = fechaConfirmacion,
    fechaProbableParto = fechaProbableParto,
    toroPadre = toroPadre,
    toroPureza = toroPureza,
    mesesGestacion = mesesGestacion,
    estado = estado,
    notas = notas
)

private fun LocalCalvingEntity.toDomain() = CalvingRecord(
    id = id,
    vacaId = vacaId,
    vacaArete = vacaArete,
    vacaNombre = vacaNombre,
    pregnancyId = pregnancyId,
    fechaParto = fechaParto,
    estadoParto = estadoParto,
    tipoParto = tipoParto,
    criasVivas = criasVivas,
    sexoCria = sexoCria,
    pesoCriaKg = pesoCriaKg,
    observaciones = observaciones
)

private fun LocalLotEntity.toDomain() = LotRecord(
    id = id,
    nombre = nombre,
    ubicacion = ubicacion,
    fecha = fecha,
    animalIds = decodeStringListJson(animalIdsJson),
    notas = notas
)
