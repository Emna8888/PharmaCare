package com.pharmacare.app.data.local.amina

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmacyDao {
    @Query("SELECT * FROM amina_pharmacies WHERE deleted = 0 ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<PharmacyEntity>>

    @Query("SELECT * FROM amina_pharmacies WHERE id = :id AND deleted = 0 LIMIT 1")
    suspend fun getById(id: String): PharmacyEntity?

    @Query("SELECT * FROM amina_pharmacies WHERE deleted = 0 ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<PharmacyEntity>

    @Query("SELECT * FROM amina_pharmacies WHERE syncStatus = 'PENDING' AND deleted = 0")
    suspend fun getPending(): List<PharmacyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PharmacyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PharmacyEntity>)

    @Query("UPDATE amina_pharmacies SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markSynced(id: String)

    @Query("UPDATE amina_pharmacies SET deleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("SELECT COUNT(*) FROM amina_pharmacies WHERE id = :id")
    suspend fun countById(id: String): Int
}

@Dao
interface MedicineDao {
    @Query("SELECT COUNT(*) FROM amina_medicines WHERE id = :id")
    suspend fun countById(id: String): Int
    @Query("SELECT * FROM amina_medicines WHERE pharmacyId = :pharmacyId AND deleted = 0 ORDER BY name COLLATE NOCASE")
    fun observeByPharmacy(pharmacyId: String): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM amina_medicines WHERE id = :id AND deleted = 0 LIMIT 1")
    suspend fun getById(id: String): MedicineEntity?

    @Query("SELECT * FROM amina_medicines WHERE syncStatus = 'PENDING'")
    suspend fun getPending(): List<MedicineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MedicineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MedicineEntity>)

    @Query("UPDATE amina_medicines SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markSynced(id: String)

    @Query("UPDATE amina_medicines SET deleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE amina_medicines SET quantity = :quantity, available = :available, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun setQuantity(id: String, quantity: Int, available: Boolean, now: Long): Int
}

@Dao
interface RequestDao {
    @Query("SELECT * FROM amina_requests WHERE patientId = :patientId AND deleted = 0 ORDER BY createdAt DESC")
    fun observeForPatient(patientId: String): Flow<List<RequestEntity>>

    @Query("SELECT * FROM amina_requests WHERE pharmacyId = :pharmacyId AND deleted = 0 ORDER BY createdAt DESC")
    fun observeForPharmacy(pharmacyId: String): Flow<List<RequestEntity>>

    @Query("SELECT * FROM amina_requests WHERE id = :id AND deleted = 0 LIMIT 1")
    suspend fun getById(id: String): RequestEntity?

    @Query("SELECT * FROM amina_requests WHERE syncStatus = 'PENDING'")
    suspend fun getPending(): List<RequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<RequestEntity>)

    @Query("UPDATE amina_requests SET status = :status, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, now: Long): Int

    @Query("UPDATE amina_requests SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markSynced(id: String)
}
