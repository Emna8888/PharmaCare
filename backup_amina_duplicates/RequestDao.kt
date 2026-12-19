
package com.pharmacare.app.data.local.amina

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestDao {

    @Query("""
        SELECT * FROM pharmacy_requests
        WHERE patientId = :patientId AND deleted = 0
        ORDER BY createdAt DESC
    """)
    fun observeForPatient(patientId: String): Flow<List<RequestEntity>>

    @Query("""
        SELECT * FROM pharmacy_requests
        WHERE pharmacyId = :pharmacyId AND deleted = 0
        ORDER BY createdAt DESC
    """)
    fun observeForPharmacy(pharmacyId: String): Flow<List<RequestEntity>>

    @Query("""
        SELECT * FROM pharmacy_requests
        WHERE id = :id AND deleted = 0 LIMIT 1
    """)
    suspend fun getById(id: String): RequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(request: RequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(requests: List<RequestEntity>)

    @Query("""
        UPDATE pharmacy_requests
        SET status = :status, updatedAt = :updatedAt,
            syncStatus = 'PENDING'
        WHERE id = :id AND deleted = 0
    """)
    suspend fun updateStatus(
        id: String,
        status: String,
        updatedAt: Long
    )

    @Query("""
        UPDATE pharmacy_requests
        SET deleted = 1, updatedAt = :updatedAt, syncStatus = 'PENDING'
        WHERE id = :id
    """)
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("""
        SELECT * FROM pharmacy_requests
        WHERE syncStatus = 'PENDING'
    """)
    suspend fun getPending(): List<RequestEntity>

    @Query("""
        UPDATE pharmacy_requests
        SET syncStatus = 'SYNCED'
        WHERE id = :id AND updatedAt = :updatedAt
    """)
    suspend fun markSynced(id: String, updatedAt: Long)
}
