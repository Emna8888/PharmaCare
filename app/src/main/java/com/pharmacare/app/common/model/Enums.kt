package com.pharmacare.app.common.model

enum class UserRole { PATIENT, PHARMACIST }

/** PENDING = changed locally and not yet pushed to Firestore. */
enum class SyncStatus { SYNCED, PENDING }

enum class TreatmentStatus { ACTIVE, COMPLETED, CANCELLED }

enum class DoseStatus { PENDING, TAKEN, SKIPPED, MISSED }

enum class RequestType { PRESCRIPTION, RESERVATION }

enum class RequestStatus { SENT, PREPARING, READY, PICKED_UP, EXPIRED, CANCELLED }
