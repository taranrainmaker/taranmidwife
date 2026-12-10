package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val email: String,
    val phone: String?,
    val passwordHash: String,
    val role: String,
    val status: String = "active",
    val verificationStatus: String? = null
)

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val priceAmount: Int,
    val description: String?,
    val limitations: String?,
    val active: Boolean = true
)

@Entity(tableName = "areas")
data class AreaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val active: Boolean = true
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val code: String,
    val patientId: Int,
    val partnerId: Int?,
    val serviceId: String,
    val serviceName: String,
    val areaId: String,
    val areaName: String,
    val status: String,
    val scheduledStartIso: String,
    val priceAmount: Int,
    val addressLine: String,
    val landmark: String?,
    val contactPhone: String,
    val patientLat: Double?,
    val patientLng: Double?,
    val idempotencyKey: String,
    val cancelReason: String? = null,
    val offerExpiresAtIso: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "booking_history")
data class BookingHistoryEntity(
    @PrimaryKey val id: String,
    val bookingId: String,
    val status: String,
    val note: String?,
    val occurredAtIso: String,
    val orderIndex: Long = System.currentTimeMillis()
)

@Entity(tableName = "partner_profiles")
data class PartnerProfileEntity(
    @PrimaryKey val userId: Int,
    val verificationStatus: String,
    val nikMasked: String? = null,
    val sipNumber: String? = null,
    val sipIssuer: String? = null,
    val sipExpiresOn: String? = null,
    val practiceArea: String? = null,
    val reviewReason: String? = null,
    val acceptingRequests: Boolean = false,
    val serviceIdsCsv: String = "",
    val areaIdsCsv: String = "",
    val availabilityJson: String = "[]",
    val baseLat: Double? = null,
    val baseLng: Double? = null,
    val serviceRadiusKm: Int? = null
)

@Entity(tableName = "partner_documents", primaryKeys = ["userId", "type"])
data class PartnerDocumentEntity(
    val userId: Int,
    val type: String,
    val mime: String,
    val sizeBytes: Int,
    val localUri: String? = null
)

@Entity(tableName = "complaints")
data class ComplaintEntity(
    @PrimaryKey val id: String,
    val reporterId: Int,
    val bookingId: String,
    val bookingCode: String,
    val category: String,
    val description: String,
    val status: String = "OPEN",
    val safetyFlag: Boolean = false,
    val resolutionNote: String? = null,
    val createdAtIso: String
)
