# PharmaCare shared contract

Everything lives in `app/src/main/java/com/pharmacare/app/common/`.
Changing anything here needs both of us to agree (PR with the `contract:` prefix).

## How to use it

Screens never create repositories. They ask the ServiceLocator:

    val pharmacies = ServiceLocator.pharmacyRepository.observeAll()   // Flow, call inside a coroutine
    ServiceLocator.intentHelper.call(context, "+21600000001")

Everything starts with FAKE implementations (sample data in memory), so the
whole app runs before any Firebase or SQLite code exists. When a real version
is ready, its owner replaces the property in ServiceLocator.

Test as a pharmacist without logging in:

    (ServiceLocator.sessionManager as? FakeSessionManager)?.loginAs(UserRole.PHARMACIST)

Test accounts in the fake login: patient@test.com and pharmacist@test.com (any password).

## Who owns what

| Part | Owner |
|---|---|
| AuthRepository, SessionManager, PatientRepository, TreatmentRepository, NotificationHelper | Emna |
| PharmacyRepository, MedicineRepository, RequestRepository, IntentHelper | Amina |
| SyncManager, Config, ServiceLocator, models | Both |

## Entities and Firestore paths

| Entity | Firestore | Owner |
|---|---|---|
| User | users/{uid} | Emna |
| PatientProfile | patients/{uid} | Emna |
| Treatment | treatments/{id} | Emna |
| DoseLog | treatments/{id}/doses/{doseId} | Emna |
| Pharmacy | pharmacies/{id} (id = pharmacist uid) | Amina |
| Medicine | pharmacies/{id}/medicines/{medicineId} | Amina |
| PharmacyRequest | requests/{id} | Amina |

Every entity has `updatedAt`, `syncStatus` (SYNCED or PENDING) and `deleted`
(soft delete, so deletions can be synchronised). Dates are epoch milliseconds.
All fields have defaults: Firestore needs a no-argument constructor.

## Differences from the first plan (all additions)

- DoseStatus also has SKIPPED (the patient can skip a dose).
- DoseLog carries patientId and medicineName (copied) to list "all my doses".
- Medicine has stockCapacity: the max of the stock ProgressBar.
- Every entity has a `deleted` flag.
- The wrapper is called AppResult (not Result) to avoid clashing with Kotlin's own Result.

## Sync rules

1. Screens read from SQLite. A write goes to SQLite first, marked PENDING.
2. SyncManager.syncAll() calls push() then pull() on every registered SyncTask.
3. Conflicts: the latest `updatedAt` wins.
4. The sync ProgressBar observes SyncManager.state (Idle, Running(done,total), Finished, Failed).
