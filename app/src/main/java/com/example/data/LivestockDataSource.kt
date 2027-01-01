package com.example.data

import com.example.model.Animal
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import kotlinx.coroutines.flow.Flow

interface LivestockDataSource {
    fun observeAnimals(): Flow<List<Animal>>
    fun observeVaccinations(): Flow<List<VaccinationRecord>>
    fun observeSprayBaths(): Flow<List<SprayBathRecord>>
    fun observeWeights(): Flow<List<WeightRecord>>
    fun observeInseminations(): Flow<List<InseminationRecord>>
    fun observePregnancies(): Flow<List<PregnancyRecord>>
    fun observeCalvings(): Flow<List<CalvingRecord>>
    fun observeLots(): Flow<List<LotRecord>>

    suspend fun saveAnimal(animal: Animal): Result<String>
    suspend fun deleteAnimal(animalId: String): Result<Unit>

    suspend fun addVaccination(record: VaccinationRecord): Result<Unit>
    suspend fun addVaccinations(records: List<VaccinationRecord>): Result<Int>
    suspend fun updateVaccination(record: VaccinationRecord): Result<Unit>
    suspend fun deleteVaccination(vaccinationId: String): Result<Unit>

    suspend fun addSprayBath(record: SprayBathRecord): Result<Unit>
    suspend fun addSprayBaths(records: List<SprayBathRecord>): Result<Int>
    suspend fun updateSprayBath(record: SprayBathRecord): Result<Unit>
    suspend fun deleteSprayBath(sprayBathId: String): Result<Unit>

    suspend fun addWeightRecord(record: WeightRecord): Result<Unit>
    suspend fun addWeightRecords(records: List<WeightRecord>): Result<Int>
    suspend fun updateWeightRecord(record: WeightRecord): Result<Unit>
    suspend fun deleteWeightRecord(weightId: String): Result<Unit>

    suspend fun addInsemination(record: InseminationRecord): Result<Unit>
    suspend fun addInseminations(records: List<InseminationRecord>): Result<Int>
    suspend fun updateInsemination(record: InseminationRecord): Result<Unit>
    suspend fun confirmInseminationOutcome(
        record: InseminationRecord,
        newResult: InseminationResult,
        fechaConfirmacion: String,
        fechaProbableParto: String,
        mesesGestacion: Long
    ): Result<Unit>
    suspend fun deleteInsemination(inseminationId: String): Result<Unit>

    suspend fun addPregnancy(record: PregnancyRecord): Result<Unit>
    suspend fun updatePregnancy(
        pregnancy: PregnancyRecord,
        newMonths: Long,
        newStatus: PregnancyStatus,
        newExpectedDate: String,
        newNotes: String,
        newServiceDate: String = pregnancy.fechaInseminacion,
        newConfirmationDate: String = pregnancy.fechaConfirmacion,
        newBull: String = pregnancy.toroPadre,
        newBullPurity: String = pregnancy.toroPureza,
        newServiceType: String = pregnancy.tipoServicio
    ): Result<Unit>
    suspend fun deletePregnancy(pregnancyId: String): Result<Unit>

    suspend fun addCalving(record: CalvingRecord): Result<Unit>
    suspend fun completeCalving(
        calving: CalvingRecord,
        newStatus: CalvingStatus,
        tipoParto: CalvingType,
        criasVivas: Long,
        sexoCria: CalfSex,
        pesoCriaKg: Double,
        observaciones: String,
        newDate: String = calving.fechaParto
    ): Result<Unit>
    suspend fun deleteCalving(calvingId: String): Result<Unit>

    suspend fun saveLot(lot: LotRecord): Result<String>
    suspend fun deleteLot(lotId: String): Result<Unit>

    suspend fun importBackupRecords(
        animals: List<Animal>,
        vaccinations: List<VaccinationRecord>,
        weights: List<WeightRecord>,
        inseminations: List<InseminationRecord>,
        pregnancies: List<PregnancyRecord>,
        calvings: List<CalvingRecord>,
        sprayBaths: List<SprayBathRecord> = emptyList(),
        lots: List<LotRecord> = emptyList()
    ): Result<Int>
}
