
package com.pharmacare.app.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.model.DoseLog
import com.pharmacare.app.common.model.Treatment
import com.pharmacare.app.common.repository.TreatmentRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import com.pharmacare.app.common.model.DoseStatus

class FirebaseTreatmentRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : TreatmentRepository {

    private val treatmentsCollection = db.collection("treatments")
    // Observe all treatments belonging to a patient
    override fun observeTreatments(
        patientId: String
    ): Flow<List<Treatment>> = callbackFlow {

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

    // Observe all treatments belonging to a patient
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeDosesForPatient(
        patientId: String
    ): Flow<List<DoseLog>> =
        observeTreatments(patientId).flatMapLatest { treatments ->
            if (treatments.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(treatments.map { treatment ->
                    observeDoses(treatment.id)
                }) { doseLists ->
                    doseLists
                        .flatMap { it }
                        .filter { it.patientId == patientId }
                        .sortedBy { it.scheduledAt }
                }
            }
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
                    "L'identifiant du traitement ne peut pas être vide"
                )
            }

            treatmentsCollection
                .document(treatment.id)
                .set(treatment)
                .await()

            AppResult.Success(Unit)

        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Impossible d'enregistrer le traitement",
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

            val doseDocuments = treatmentsCollection
                .document(id)
                .collection("doses")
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
                e.localizedMessage ?: "Impossible de supprimer le traitement",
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


    // Save multiple dose logs using a Firestore batch
    override suspend fun saveDoses(
        doses: List<DoseLog>
    ): AppResult<Unit> {
        return try {
            val batch = db.batch()

            doses.forEach { dose ->

                if (dose.id.isBlank() || dose.treatmentId.isBlank()) {
                    return AppResult.Failure(
                        "Les identifiants de la dose et du traitement ne peuvent pas être vides"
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
                e.localizedMessage ?: "Impossible d'enregistrer les doses",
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
    // Atomically mark a dose as taken and decrement remaining pills
    override suspend fun markDoseTaken(
        dose: DoseLog
    ): AppResult<Unit> {
        return try {
            if (dose.id.isBlank() || dose.treatmentId.isBlank()) {
                return AppResult.Failure("Les identifiants de la dose et du traitement ne peuvent pas être vides")
            }

            val treatmentRef = treatmentsCollection.document(dose.treatmentId)
            val doseRef = treatmentRef
                .collection("doses")
                .document(dose.id)

            db.runTransaction { transaction ->

                val doseSnapshot = transaction.get(doseRef)
                val treatmentSnapshot = transaction.get(treatmentRef)

                if (!doseSnapshot.exists() || !treatmentSnapshot.exists()) {
                    throw IllegalStateException("Dose ou traitement introuvable")
                }

                val currentDose = doseSnapshot.toObject(DoseLog::class.java)
                    ?: throw IllegalStateException("Impossible de lire la dose")

                val currentTreatment = treatmentSnapshot.toObject(Treatment::class.java)
                    ?: throw IllegalStateException("Impossible de lire le traitement")

                if (currentDose.deleted || currentTreatment.deleted) {
                    throw IllegalStateException("La dose ou le traitement a été supprimé")
                }

                if (currentDose.status != DoseStatus.PENDING) {
                    throw IllegalStateException("Cette dose a déjà été traitée")
                }

                val updatedDose = currentDose.copy(
                    status = DoseStatus.TAKEN,
                    takenAt = dose.takenAt,
                    updatedAt = dose.updatedAt
                )

                val updatedTreatment = currentTreatment.copy(
                    pillsLeft = (currentTreatment.pillsLeft - 1).coerceAtLeast(0),
                    updatedAt = dose.updatedAt
                )

                transaction.set(doseRef, updatedDose)
                transaction.set(treatmentRef, updatedTreatment)

                null
            }.await()

            AppResult.Success(Unit)

        } catch (e: Exception) {
            AppResult.Failure(
                e.localizedMessage ?: "Impossible de marquer la dose comme prise",
                e
            )
        }
    }
}
