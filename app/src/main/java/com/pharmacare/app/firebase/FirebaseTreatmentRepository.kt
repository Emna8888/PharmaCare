
package com.pharmacare.app.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.model.DoseLog
import com.pharmacare.app.common.model.Treatment
import com.pharmacare.app.common.repository.TreatmentRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseTreatmentRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : TreatmentRepository {

    private val treatmentsCollection = db.collection("treatments")

    // Observe all treatments belonging to a patient
    override fun observeTreatments(patientId: String): Flow<List<Treatment>> =
        callbackFlow {
            val listener = treatmentsCollection
                .whereEqualTo("patientId", patientId)
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    val treatments = snapshot?.documents?.mapNotNull { document ->
                        document.toObject(Treatment::class.java)
                            ?.copy(id = document.id)
                    } ?: emptyList()

                    trySend(treatments.filter { !it.deleted })
                }

            awaitClose { listener.remove() }
        }

    // Retrieve one treatment
    override suspend fun getTreatment(id: String): Treatment? {
        return try {
            val document = treatmentsCollection.document(id).get().await()

            if (!document.exists()) {
                null
            } else {
                document.toObject(Treatment::class.java)
                    ?.copy(id = document.id)
                    ?.takeIf { !it.deleted }
            }
        } catch (e: Exception) {
            null
        }
    }

    // Save or update a treatment
    override suspend fun saveTreatment(
        treatment: Treatment
    ): AppResult<Unit> {
        return try {
            if (treatment.id.isBlank()) {
                return AppResult.Failure(
                    "Treatment ID cannot be empty"
                )
            }

            treatmentsCollection
                .document(treatment.id)
                .set(treatment)
                .await()

            AppResult.Success(Unit)

        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Could not save treatment",
                e
            )
        }
    }

    // Soft-delete a treatment and its dose logs
    override suspend fun deleteTreatment(
        id: String
    ): AppResult<Unit> {
        return try {
            treatmentsCollection
                .document(id)
                .update("deleted", true)
                .await()

            val doseDocuments = db.collectionGroup("doses")
                .whereEqualTo("treatmentId", id)
                .get()
                .await()

            val batch = db.batch()

            doseDocuments.documents.forEach { document ->
                batch.update(document.reference, "deleted", true)
            }

            batch.commit().await()

            AppResult.Success(Unit)

        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Could not delete treatment",
                e
            )
        }
    }

    // Observe doses belonging to one treatment
    override fun observeDoses(
        treatmentId: String
    ): Flow<List<DoseLog>> = callbackFlow {

        val listener = treatmentsCollection
            .document(treatmentId)
            .collection("doses")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val doses = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(DoseLog::class.java)
                        ?.copy(id = document.id)
                } ?: emptyList()

                trySend(
                    doses.filter { !it.deleted }
                        .sortedBy { it.scheduledAt }
                )
            }

        awaitClose { listener.remove() }
    }

    // Observe all doses belonging to a patient
    override fun observeDosesForPatient(
        patientId: String
    ): Flow<List<DoseLog>> = callbackFlow {

        val listener = db.collectionGroup("doses")
            .whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val doses = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(DoseLog::class.java)
                        ?.copy(id = document.id)
                } ?: emptyList()

                trySend(
                    doses.filter { !it.deleted }
                        .sortedBy { it.scheduledAt }
                )
            }

        awaitClose { listener.remove() }
    }

    // Save multiple dose logs using a Firestore batch
    override suspend fun saveDoses(
        doses: List<DoseLog>
    ): AppResult<Unit> {
        return try {
            val batch = db.batch()

            doses.forEach { dose ->

                if (dose.id.isBlank() || dose.treatmentId.isBlank()) {
                    return AppResult.Failure(
                        "Dose ID and treatment ID cannot be empty"
                    )
                }

                val reference = treatmentsCollection
                    .document(dose.treatmentId)
                    .collection("doses")
                    .document(dose.id)

                batch.set(reference, dose)
            }

            batch.commit().await()

            AppResult.Success(Unit)

        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Could not save doses",
                e
            )
        }
    }

    // Update one dose
    override suspend fun updateDose(
        dose: DoseLog
    ): AppResult<Unit> {
        return saveDoses(listOf(dose))
    }
}
