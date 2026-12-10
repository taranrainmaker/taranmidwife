package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.ui.graphics.vector.ImageVector

enum class UserRole(val apiValue: String, val displayLabel: String) {
    PATIENT("patient", "Pasien"),
    PARTNER("partner", "Mitra Bidan");

    companion object {
        fun fromApi(raw: String?): UserRole? = entries.firstOrNull {
            it.apiValue.equals(raw, ignoreCase = true)
        }
    }
}

data class UserInfo(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    val verificationStatus: String? = null
)

data class ServiceItem(
    val id: String,
    val name: String,
    val priceAmount: Int,
    val description: String? = null,
    val limitations: String? = null
)

data class AreaItem(
    val id: String,
    val name: String
)

data class BookingStatusEvent(
    val status: String,
    val note: String? = null,
    val occurredAtIso: String
)

data class BookingItem(
    val id: String,
    val code: String,
    val status: String,
    val scheduledStartIso: String,
    val priceAmount: Int,
    val service: String? = null,
    val area: String? = null,
    val addressLine: String? = null,
    val landmark: String? = null,
    val contactPhone: String? = null,
    val distanceKm: Double? = null,
    val offerExpiresAtIso: String? = null,
    val history: List<BookingStatusEvent> = emptyList()
)

data class StatusVisualInfo(
    val label: String,
    val icon: ImageVector
)

val CANCELLABLE_BOOKING_STATUSES = setOf(
    "REQUESTED",
    "NEEDS_INFO",
    "WAITING_MIDWIFE",
    "OFFERED",
    "CONFIRMED"
)

fun bookingStatusInfo(status: String): StatusVisualInfo = when (status.uppercase()) {
    "REQUESTED" -> StatusVisualInfo("Menunggu konfirmasi", Icons.Outlined.HourglassTop)
    "NEEDS_INFO" -> StatusVisualInfo("Perlu informasi tambahan", Icons.Outlined.HelpOutline)
    "WAITING_MIDWIFE" -> StatusVisualInfo("Mencari bidan", Icons.Outlined.Search)
    "OFFERED" -> StatusVisualInfo("Menunggu jawaban bidan", Icons.Outlined.Send)
    "CONFIRMED" -> StatusVisualInfo("Dikonfirmasi", Icons.Outlined.CheckCircle)
    "IN_PROGRESS" -> StatusVisualInfo("Kunjungan berlangsung", Icons.Outlined.DirectionsWalk)
    "COMPLETED" -> StatusVisualInfo("Selesai", Icons.Outlined.TaskAlt)
    "CANCELLED" -> StatusVisualInfo("Dibatalkan", Icons.Outlined.Cancel)
    "UNFULFILLED" -> StatusVisualInfo("Tidak terlaksana", Icons.Outlined.Block)
    else -> StatusVisualInfo(status, Icons.Outlined.Info)
}

enum class PartnerAction(val path: String, val label: String, val needsActive: Boolean) {
    ACCEPT("accept", "Terima tugas", true),
    DECLINE("decline", "Tolak", false),
    START("start", "Mulai kunjungan", true),
    COMPLETE("complete", "Selesaikan kunjungan", true)
}

fun partnerActionsFor(status: String): List<PartnerAction> = when (status.uppercase()) {
    "OFFERED" -> listOf(PartnerAction.ACCEPT, PartnerAction.DECLINE)
    "CONFIRMED" -> listOf(PartnerAction.START)
    "IN_PROGRESS" -> listOf(PartnerAction.COMPLETE)
    else -> emptyList()
}

fun isPartnerActive(verificationStatus: String?): Boolean =
    verificationStatus.equals("ACTIVE", ignoreCase = true)

val PARTNER_EDITABLE_STATUSES = setOf("DRAFT", "NEEDS_CORRECTION", "EXPIRED")
val PARTNER_DOCUMENT_TYPES = listOf("SIP", "STR", "IDENTITY", "FACE_PHOTO")
const val PARTNER_DOCUMENT_MAX_BYTES = 5 * 1024 * 1024

fun partnerDocumentLabel(type: String): String = when (type) {
    "SIP" -> "Surat Izin Praktik (SIP)"
    "STR" -> "Surat Tanda Registrasi (STR)"
    "IDENTITY" -> "KTP / Identitas"
    "FACE_PHOTO" -> "Foto Wajah"
    else -> type
}

fun partnerDocumentExtensions(type: String): List<String> =
    if (type == "FACE_PHOTO") listOf("jpg", "jpeg", "png")
    else listOf("jpg", "jpeg", "png", "pdf")

fun partnerStatusLabel(status: String?): String = when (status?.uppercase().orEmpty()) {
    "DRAFT" -> "Belum diajukan"
    "SUBMITTED" -> "Menunggu tinjauan"
    "IN_REVIEW" -> "Sedang ditinjau"
    "NEEDS_CORRECTION" -> "Perlu perbaikan"
    "APPROVED" -> "Disetujui, menunggu aktivasi"
    "ACTIVE" -> "Aktif"
    "REJECTED" -> "Ditolak"
    "SUSPENDED" -> "Ditangguhkan"
    "EXPIRED" -> "SIP kedaluwarsa"
    "" -> "Belum diverifikasi"
    else -> status.orEmpty()
}

data class PartnerDocumentInfo(
    val type: String,
    val mime: String? = null,
    val sizeBytes: Int? = null,
    val localUri: String? = null
)

data class PartnerProfileData(
    val verificationStatus: String,
    val nikMasked: String? = null,
    val sipNumber: String? = null,
    val sipIssuer: String? = null,
    val sipExpiresOn: String? = null,
    val practiceArea: String? = null,
    val reviewReason: String? = null,
    val documents: List<PartnerDocumentInfo> = emptyList()
) {
    val editable: Boolean
        get() = PARTNER_EDITABLE_STATUSES.contains(verificationStatus.uppercase())

    val uploadedTypes: Set<String>
        get() = documents.map { it.type }.toSet()

    val hasProfessionalData: Boolean
        get() = !nikMasked.isNullOrBlank() &&
            !sipNumber.isNullOrBlank() &&
            !sipIssuer.isNullOrBlank() &&
            !sipExpiresOn.isNullOrBlank() &&
            !practiceArea.isNullOrBlank()

    val missingDocuments: List<String>
        get() = PARTNER_DOCUMENT_TYPES.filter { it !in uploadedTypes }

    val readyToSubmit: Boolean
        get() = hasProfessionalData && missingDocuments.isEmpty()
}

data class ServicePoint(
    val lat: Double,
    val lng: Double,
    val radiusKm: Int
)

data class PartnerOfferings(
    val acceptingRequests: Boolean = false,
    val serviceIds: Set<String> = emptySet(),
    val areaIds: Set<String> = emptySet(),
    val availability: Map<Int, Set<Int>> = emptyMap(),
    val servicePoint: ServicePoint? = null
) {
    val totalSlots: Int get() = availability.values.sumOf { it.size }
    val hasServices: Boolean get() = serviceIds.isNotEmpty()
    val hasAreas: Boolean get() = areaIds.isNotEmpty()
    val hasSchedule: Boolean get() = totalSlots > 0
}

data class CoverageResult(
    val inPilotArea: Boolean,
    val pilotName: String,
    val partnersNearby: Int,
    val serviceable: Boolean
)

enum class ComplaintCategory(val apiValue: String, val label: String) {
    SERVICE_QUALITY("SERVICE_QUALITY", "Kualitas layanan"),
    PARTNER_CONDUCT("PARTNER_CONDUCT", "Perilaku mitra"),
    SCHEDULING("SCHEDULING", "Jadwal kunjungan"),
    PRICE_OR_PAYMENT("PRICE_OR_PAYMENT", "Biaya atau pembayaran"),
    PRIVACY("PRIVACY", "Privasi dan data"),
    SAFETY("SAFETY", "Keselamatan (darurat/risiko)"),
    OTHER("OTHER", "Lainnya")
}

data class ComplaintItem(
    val id: String,
    val bookingCode: String?,
    val category: String,
    val description: String,
    val status: String,
    val createdAtIso: String?,
    val resolutionNote: String? = null
)

fun complaintStatusLabel(status: String): String = when (status.uppercase()) {
    "OPEN" -> "Diterima"
    "IN_REVIEW" -> "Sedang ditinjau"
    "RESOLVED" -> "Selesai ditangani"
    "CLOSED" -> "Ditutup"
    else -> status
}

class ApiException(
    val status: Int,
    override val message: String,
    val code: String? = null,
    val fieldErrors: Map<String, List<String>> = emptyMap(),
    val missing: List<String> = emptyList()
) : Exception(message) {
    val isNetwork: Boolean get() = status == 0

    val displayMessage: String
        get() {
            val firstField = fieldErrors.values.firstOrNull { it.isNotEmpty() }?.firstOrNull()
            return firstField ?: when (code) {
                "ACTIVE_BOOKINGS" -> "Masih ada pesanan aktif. Selesaikan atau batalkan pesanan terlebih dahulu."
                "OUT_OF_COVERAGE" -> "Lokasi berada di luar area layanan uji coba saat ini."
                "PARTNER_NOT_ACTIVE" -> "Akun mitra belum aktif untuk menerima atau menjalankan kunjungan."
                "PROFILE_LOCKED" -> "Data profil tidak dapat diubah pada status verifikasi saat ini."
                "OFFER_EXPIRED" -> "Batas waktu tawaran telah berakhir."
                "INVALID_TRANSITION" -> "Status pesanan sudah berubah. Muat ulang daftar pesanan."
                "SLOT_UNAVAILABLE" -> "Slot waktu yang dipilih sudah tidak tersedia."
                "DUPLICATE_COMPLAINT" -> "Pengaduan dengan kategori yang sama untuk pesanan ini masih diproses."
                else -> message
            }
        }
}
