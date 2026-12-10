package com.example.data.model

import java.text.NumberFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

object Formatters {
    val PARTNER_SLOT_HOURS = listOf(8, 10, 12, 14, 16)

    data class WeekdayOption(val weekday: Int, val name: String)

    // Matches PostgreSQL extract(dow): 0 = Minggu, 1 = Senin ... 6 = Sabtu
    val PARTNER_WEEKDAYS = listOf(
        WeekdayOption(1, "Senin"),
        WeekdayOption(2, "Selasa"),
        WeekdayOption(3, "Rabu"),
        WeekdayOption(4, "Kamis"),
        WeekdayOption(5, "Jumat"),
        WeekdayOption(6, "Sabtu"),
        WeekdayOption(0, "Minggu")
    )

    private val WIB_ZONE = ZoneId.of("Asia/Jakarta")
    private val WIB_DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm 'WIB'")
    private val WIB_DATE_ONLY = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("id", "ID"))

    fun formatRupiah(amount: Int): String {
        val nf = NumberFormat.getIntegerInstance(Locale("in", "ID"))
        return "Rp${nf.format(amount)}"
    }

    fun formatWib(iso: String?): String {
        if (iso.isNullOrBlank()) return "-"
        return try {
            val instant = runCatching { Instant.parse(iso) }
                .getOrElse { OffsetDateTime.parse(iso).toInstant() }
            WIB_DISPLAY.format(instant.atZone(WIB_ZONE))
        } catch (_: Exception) {
            iso
        }
    }

    fun formatDateId(iso: String?): String {
        if (iso.isNullOrBlank()) return "-"
        return try {
            val instant = runCatching { Instant.parse(iso) }
                .getOrElse { OffsetDateTime.parse(iso).toInstant() }
            WIB_DATE_ONLY.format(instant.atZone(WIB_ZONE))
        } catch (_: Exception) {
            iso
        }
    }

    fun formatFileSize(bytes: Int?): String {
        if (bytes == null) return "-"
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "${kb.toInt()} KB"
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun maskNik(nik: String): String {
        val clean = nik.trim()
        if (clean.length <= 4) return clean
        return "*".repeat(clean.length - 4) + clean.takeLast(4)
    }

    fun roundCoord6(value: Double): Double = (value * 1_000_000.0).roundToLong() / 1_000_000.0

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun validateDocument(type: String, filename: String, sizeBytes: Int): String? {
        if (sizeBytes <= 0) return "Berkas kosong atau tidak terbaca."
        if (sizeBytes > PARTNER_DOCUMENT_MAX_BYTES) return "Ukuran berkas maksimal 5 MB."
        val ext = filename.substringAfterLast('.', "").lowercase()
        val allowed = partnerDocumentExtensions(type)
        if (ext !in allowed) {
            return if (type == "FACE_PHOTO") {
                "Foto wajah harus berformat JPG atau PNG."
            } else {
                "Format berkas harus JPG, PNG, atau PDF."
            }
        }
        return null
    }
}
