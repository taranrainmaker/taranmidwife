package com.example.data.repository

import com.example.data.local.AreaEntity
import com.example.data.local.BookingEntity
import com.example.data.local.BookingHistoryEntity
import com.example.data.local.ComplaintEntity
import com.example.data.local.PartnerDocumentEntity
import com.example.data.local.PartnerProfileEntity
import com.example.data.local.ServiceEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.TaranDao
import com.example.data.local.UserEntity
import com.example.data.model.ApiException
import com.example.data.model.AreaItem
import com.example.data.model.BookingItem
import com.example.data.model.BookingStatusEvent
import com.example.data.model.CANCELLABLE_BOOKING_STATUSES
import com.example.data.model.ComplaintItem
import com.example.data.model.CoverageResult
import com.example.data.model.Formatters
import com.example.data.model.PARTNER_DOCUMENT_TYPES
import com.example.data.model.PARTNER_EDITABLE_STATUSES
import com.example.data.model.PartnerDocumentInfo
import com.example.data.model.PartnerOfferings
import com.example.data.model.PartnerProfileData
import com.example.data.model.ServiceItem
import com.example.data.model.ServicePoint
import com.example.data.model.UserInfo
import com.example.data.remote.TaranApiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class TaranRepository(
    private val dao: TaranDao,
    private val prefs: SessionPreferences,
    private val api: TaranApiClient
) {
    companion object {
        // Pilot region defaults matching backend/config/taran.php
        const val PILOT_NAME = "Kabupaten Batu Bara, Sumatera Utara"
        const val PILOT_CENTER_LAT = 3.20
        const val PILOT_CENTER_LNG = 99.50
        const val PILOT_RADIUS_KM = 40.0

        private val ACTIVE_STATUSES = setOf(
            "REQUESTED", "NEEDS_INFO", "WAITING_MIDWIFE", "OFFERED", "CONFIRMED", "IN_PROGRESS"
        )
    }

    val useRemoteApiFlow: Flow<Boolean> = prefs.useRemoteApiFlow
    val apiBaseUrlFlow: Flow<String> = prefs.apiBaseUrlFlow

    suspend fun setRemoteApiMode(enabled: Boolean) {
        prefs.setRemoteApiEnabled(enabled)
    }

    suspend fun setApiBaseUrl(url: String) {
        prefs.setApiBaseUrl(url)
    }

    suspend fun ensureSeeded() {
        if (dao.getServices().isNotEmpty()) return

        val services = listOf(
            ServiceEntity(
                id = "01JBSERVICE000000000000001",
                code = "DEMO-KEHAMILAN",
                name = "Pemeriksaan Kehamilan",
                priceAmount = 150_000,
                description = "Kontrol kesehatan ibu hamil secara rutin di rumah. [DATA UJI]",
                limitations = "Bukan layanan gawat darurat. Segera ke IGD bila mengalami perdarahan atau nyeri hebat."
            ),
            ServiceEntity(
                id = "01JBSERVICE000000000000002",
                code = "DEMO-NIFAS",
                name = "Perawatan Ibu dan Bayi",
                priceAmount = 150_000,
                description = "Perawatan pasca persalinan, pemantauan nifas, dan edukasi perawatan bayi baru lahir. [DATA UJI]",
                limitations = "Bukan layanan gawat darurat."
            ),
            ServiceEntity(
                id = "01JBSERVICE000000000000003",
                code = "DEMO-KONSULTASI",
                name = "Konsultasi Kesehatan",
                priceAmount = 100_000,
                description = "Konsultasi seputar kesehatan ibu dan anak bersama bidan terverifikasi. [DATA UJI]",
                limitations = "Bukan layanan gawat darurat atau diagnosis dokter spesialis."
            ),
            ServiceEntity(
                id = "01JBSERVICE000000000000004",
                code = "DEMO-MENYUSUI",
                name = "Konsultasi Menyusui",
                priceAmount = 120_000,
                description = "Pendampingan posisi menyusui, perlekatan, dan edukasi manajemen laktasi. [DATA UJI]",
                limitations = "Bukan layanan gawat darurat."
            ),
            ServiceEntity(
                id = "01JBSERVICE000000000000005",
                code = "DEMO-KB",
                name = "Keluarga Berencana",
                priceAmount = 100_000,
                description = "Konseling dan informasi KB yang aman sesuai kebutuhan ibu dan keluarga. [DATA UJI]",
                limitations = "Bukan layanan gawat darurat."
            )
        )
        dao.insertServices(services)

        val areas = listOf(
            AreaEntity(id = "01JBAREA000000000000000001", name = "Sei Suka"),
            AreaEntity(id = "01JBAREA000000000000000002", name = "Air Putih"),
            AreaEntity(id = "01JBAREA000000000000000003", name = "Lima Puluh"),
            AreaEntity(id = "01JBAREA000000000000000004", name = "Talawi")
        )
        dao.insertAreas(areas)

        val demoPassHash = hashPassword("DemoTaran2026!")
        dao.upsertUser(
            UserEntity(
                id = 1,
                name = "Pasien Demo",
                email = "patient.demo@example.test",
                phone = "+6281200000001",
                passwordHash = demoPassHash,
                role = "patient",
                verificationStatus = null
            )
        )
        dao.upsertUser(
            UserEntity(
                id = 2,
                name = "Bidan Sari Demo",
                email = "partner.demo@example.test",
                phone = "+6281200000002",
                passwordHash = demoPassHash,
                role = "partner",
                verificationStatus = "ACTIVE"
            )
        )
        dao.upsertUser(
            UserEntity(
                id = 3,
                name = "Bidan Baru (Draft)",
                email = "partner.draft@example.test",
                phone = "+6281200000003",
                passwordHash = demoPassHash,
                role = "partner",
                verificationStatus = "DRAFT"
            )
        )

        val fullWeekAvail = JSONArray().apply {
            for (d in 0..6) {
                put(JSONObject().put("weekday", d).put("hours", JSONArray(Formatters.PARTNER_SLOT_HOURS)))
            }
        }.toString()

        dao.upsertPartnerProfile(
            PartnerProfileEntity(
                userId = 2,
                verificationStatus = "ACTIVE",
                nikMasked = "************8821",
                sipNumber = "DEMO-SIP-0001",
                sipIssuer = "Dinas Kesehatan Kab. Batu Bara (data uji)",
                sipExpiresOn = LocalDate.now().plusYears(1).toString(),
                practiceArea = "Kecamatan Sei Suka, Batu Bara",
                acceptingRequests = true,
                serviceIdsCsv = services.joinToString(",") { it.id },
                areaIdsCsv = areas.take(2).joinToString(",") { it.id },
                availabilityJson = fullWeekAvail,
                baseLat = PILOT_CENTER_LAT,
                baseLng = PILOT_CENTER_LNG,
                serviceRadiusKm = 15
            )
        )
        PARTNER_DOCUMENT_TYPES.forEach { docType ->
            dao.upsertPartnerDocument(
                PartnerDocumentEntity(
                    userId = 2,
                    type = docType,
                    mime = "image/jpeg",
                    sizeBytes = 245_760
                )
            )
        }

        dao.upsertPartnerProfile(
            PartnerProfileEntity(
                userId = 3,
                verificationStatus = "DRAFT",
                acceptingRequests = false
            )
        )

        val now = Instant.now()
        val tomorrowAt10 = LocalDate.now().plusDays(1)
            .atTime(10, 0)
            .atZone(ZoneId.of("Asia/Jakarta"))
            .toOffsetDateTime()
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

        val dayAfterAt14 = LocalDate.now().plusDays(2)
            .atTime(14, 0)
            .atZone(ZoneId.of("Asia/Jakarta"))
            .toOffsetDateTime()
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

        val offeredId = "01JBBOOKING000000000000001"
        dao.upsertBooking(
            BookingEntity(
                id = offeredId,
                code = "TM-DEMO-001",
                patientId = 1,
                partnerId = 2,
                serviceId = services[0].id,
                serviceName = services[0].name,
                areaId = areas[0].id,
                areaName = areas[0].name,
                status = "OFFERED",
                scheduledStartIso = tomorrowAt10,
                priceAmount = services[0].priceAmount,
                addressLine = "Jl. Lintas Sumatera Km 112, Sei Suka (Data Sintetis)",
                landmark = "Dekat Balai Desa",
                contactPhone = "+6281200000001",
                patientLat = 3.218,
                patientLng = 99.512,
                idempotencyKey = "seed-demo-booking-001",
                offerExpiresAtIso = now.plusSeconds(600).toString(),
                createdAtEpochMs = System.currentTimeMillis() - 120_000
            )
        )
        dao.insertBookingHistory(
            BookingHistoryEntity(
                id = "01JBHIST000000000000000001",
                bookingId = offeredId,
                status = "REQUESTED",
                note = "Permintaan kunjungan dibuat",
                occurredAtIso = now.minusSeconds(300).toString(),
                orderIndex = 1
            )
        )
        dao.insertBookingHistory(
            BookingHistoryEntity(
                id = "01JBHIST000000000000000002",
                bookingId = offeredId,
                status = "OFFERED",
                note = "Ditawarkan ke mitra terdekat",
                occurredAtIso = now.minusSeconds(120).toString(),
                orderIndex = 2
            )
        )

        val confirmedId = "01JBBOOKING000000000000002"
        dao.upsertBooking(
            BookingEntity(
                id = confirmedId,
                code = "TM-DEMO-002",
                patientId = 1,
                partnerId = 2,
                serviceId = services[1].id,
                serviceName = services[1].name,
                areaId = areas[1].id,
                areaName = areas[1].name,
                status = "CONFIRMED",
                scheduledStartIso = dayAfterAt14,
                priceAmount = services[1].priceAmount,
                addressLine = "Dusun Melati No. 14, Indrapura (Data Sintetis)",
                landmark = "Rumah pagar hijau",
                contactPhone = "+6281200000001",
                patientLat = 3.192,
                patientLng = 99.485,
                idempotencyKey = "seed-demo-booking-002",
                createdAtEpochMs = System.currentTimeMillis() - 3_600_000
            )
        )
        dao.insertBookingHistory(
            BookingHistoryEntity(
                id = "01JBHIST000000000000000003",
                bookingId = confirmedId,
                status = "REQUESTED",
                note = "Permintaan kunjungan dibuat",
                occurredAtIso = now.minusSeconds(3600).toString(),
                orderIndex = 1
            )
        )
        dao.insertBookingHistory(
            BookingHistoryEntity(
                id = "01JBHIST000000000000000004",
                bookingId = confirmedId,
                status = "CONFIRMED",
                note = "Bidan menerima jadwal kunjungan",
                occurredAtIso = now.minusSeconds(1800).toString(),
                orderIndex = 2
            )
        )
    }

    // Auth
    suspend fun bootstrapSession(): UserInfo? {
        ensureSeeded()
        return if (prefs.isRemoteApiEnabled()) {
            val token = prefs.getAuthToken()
            if (token.isNullOrBlank()) null
            else runCatching { api.me() }.getOrNull()
        } else {
            val uid = prefs.getLocalUserId() ?: return null
            val u = dao.getActiveUserById(uid) ?: return null
            toUserInfo(u)
        }
    }

    suspend fun refreshUser(): UserInfo? {
        return if (prefs.isRemoteApiEnabled()) {
            runCatching { api.me() }.getOrNull()
        } else {
            val uid = prefs.getLocalUserId() ?: return null
            dao.getActiveUserById(uid)?.let { toUserInfo(it) }
        }
    }

    suspend fun login(email: String, password: String): UserInfo {
        ensureSeeded()
        val cleanEmail = email.trim().lowercase()
        if (prefs.isRemoteApiEnabled()) {
            val (token, user) = api.login(cleanEmail, password)
            prefs.setAuthToken(token)
            return user
        }
        val user = dao.getActiveUserByEmail(cleanEmail)
        if (user == null || user.passwordHash != hashPassword(password)) {
            throw ApiException(401, "Email atau kata sandi tidak sesuai.")
        }
        prefs.setLocalUserId(user.id)
        return toUserInfo(user)
    }

    suspend fun quickDemoLogin(email: String): UserInfo {
        ensureSeeded()
        val user = dao.getActiveUserByEmail(email)
            ?: throw ApiException(404, "Akun demo tidak ditemukan.")
        prefs.setRemoteApiEnabled(false)
        prefs.setLocalUserId(user.id)
        return toUserInfo(user)
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String,
        phone: String?,
        role: String
    ): UserInfo {
        ensureSeeded()
        val cleanEmail = email.trim().lowercase()
        if (password.length < 10) {
            throw ApiException(422, "Kata sandi minimal 10 karakter.")
        }
        if (password != passwordConfirmation) {
            throw ApiException(422, "Konfirmasi kata sandi tidak sama.")
        }
        if (role != "patient" && role != "partner") {
            throw ApiException(422, "Peran akun tidak valid.")
        }
        if (prefs.isRemoteApiEnabled()) {
            val (token, user) = api.register(name.trim(), cleanEmail, password, passwordConfirmation, phone?.trim(), role)
            prefs.setAuthToken(token)
            return user
        }
        if (dao.getActiveUserByEmail(cleanEmail) != null) {
            throw ApiException(422, "Email sudah terdaftar. Silakan masuk atau gunakan email lain.")
        }
        val nextId = dao.maxUserId() + 1
        val verificationStatus = if (role == "partner") "DRAFT" else null
        val entity = UserEntity(
            id = nextId,
            name = name.trim(),
            email = cleanEmail,
            phone = phone?.trim()?.ifBlank { null },
            passwordHash = hashPassword(password),
            role = role,
            verificationStatus = verificationStatus
        )
        dao.upsertUser(entity)
        if (role == "partner") {
            dao.upsertPartnerProfile(
                PartnerProfileEntity(userId = nextId, verificationStatus = "DRAFT")
            )
        }
        prefs.setLocalUserId(nextId)
        return toUserInfo(entity)
    }

    suspend fun forgotPassword(email: String): String {
        val clean = email.trim().lowercase()
        if (prefs.isRemoteApiEnabled()) {
            return api.forgotPassword(clean)
        }
        return "Jika email terdaftar, tautan pengaturan ulang kata sandi telah dikirim (simulasi lokal: gunakan token DEMO-RESET-2026)."
    }

    suspend fun resetPassword(email: String, token: String, newPassword: String, confirm: String): String {
        val clean = email.trim().lowercase()
        if (newPassword.length < 10) throw ApiException(422, "Kata sandi minimal 10 karakter.")
        if (newPassword != confirm) throw ApiException(422, "Konfirmasi kata sandi tidak sama.")
        if (prefs.isRemoteApiEnabled()) {
            return api.resetPassword(clean, token.trim(), newPassword, confirm)
        }
        if (token.trim() != "DEMO-RESET-2026") {
            throw ApiException(422, "Token tidak valid atau sudah kedaluwarsa. (Token simulasi lokal: DEMO-RESET-2026)", code = "INVALID_RESET_TOKEN")
        }
        val user = dao.getActiveUserByEmail(clean)
            ?: throw ApiException(422, "Tautan tidak valid atau sudah kedaluwarsa.", code = "INVALID_RESET_TOKEN")
        dao.upsertUser(user.copy(passwordHash = hashPassword(newPassword)))
        return "Kata sandi diperbarui. Silakan masuk."
    }

    suspend fun logout() {
        if (prefs.isRemoteApiEnabled()) {
            api.logout()
        }
        prefs.clearSession()
    }

    suspend fun deleteAccount(password: String) {
        if (password.isEmpty()) throw ApiException(422, "Masukkan kata sandi untuk konfirmasi.")
        if (prefs.isRemoteApiEnabled()) {
            api.deleteAccount(password)
            prefs.clearSession()
            return
        }
        val uid = prefs.getLocalUserId() ?: throw ApiException(401, "Sesi tidak ditemukan.")
        val user = dao.getActiveUserById(uid) ?: throw ApiException(401, "Akun tidak ditemukan.")
        if (user.passwordHash != hashPassword(password)) {
            throw ApiException(422, "Kata sandi konfirmasi tidak sesuai.")
        }
        val active = dao.getActiveBookingsForUser(uid)
        if (active.isNotEmpty()) {
            throw ApiException(
                409,
                "Masih ada pesanan yang berjalan. Selesaikan atau batalkan dulu sebelum menghapus akun.",
                code = "ACTIVE_BOOKINGS"
            )
        }
        // Anonymize bookings and mark user deleted
        dao.getAllPatientBookings(uid).forEach { b ->
            dao.upsertBooking(
                b.copy(
                    addressLine = "[Data dihapus]",
                    landmark = null,
                    contactPhone = "[Dihapus]",
                    patientLat = null,
                    patientLng = null
                )
            )
        }
        dao.deletePartnerDocuments(uid)
        dao.upsertUser(
            user.copy(
                name = "Akun Dihapus",
                email = "deleted_${uid}@anonymized.invalid",
                phone = null,
                status = "deleted",
                verificationStatus = null
            )
        )
        prefs.clearSession()
    }

    // Catalog & Coverage
    suspend fun getServices(): List<ServiceItem> {
        ensureSeeded()
        if (prefs.isRemoteApiEnabled()) return api.getServices()
        return dao.getServices().map {
            ServiceItem(it.id, it.name, it.priceAmount, it.description, it.limitations)
        }
    }

    suspend fun getAreas(): List<AreaItem> {
        ensureSeeded()
        if (prefs.isRemoteApiEnabled()) return api.getAreas()
        return dao.getAreas().map { AreaItem(it.id, it.name) }
    }

    suspend fun checkCoverage(lat: Double, lng: Double, serviceId: String?): CoverageResult {
        if (prefs.isRemoteApiEnabled()) return api.checkCoverage(lat, lng, serviceId)
        val distPilot = Formatters.haversineKm(lat, lng, PILOT_CENTER_LAT, PILOT_CENTER_LNG)
        val inPilot = distPilot <= PILOT_RADIUS_KM
        if (!inPilot) {
            return CoverageResult(
                inPilotArea = false,
                pilotName = PILOT_NAME,
                partnersNearby = 0,
                serviceable = false
            )
        }
        val partners = dao.getActiveAcceptingPartners().count { p ->
            val serviceMatch = serviceId == null || p.serviceIdsCsv.split(",").contains(serviceId)
            val distMatch = if (p.baseLat != null && p.baseLng != null && p.serviceRadiusKm != null) {
                Formatters.haversineKm(lat, lng, p.baseLat, p.baseLng) <= p.serviceRadiusKm
            } else {
                true
            }
            serviceMatch && distMatch
        }
        return CoverageResult(
            inPilotArea = true,
            pilotName = PILOT_NAME,
            partnersNearby = partners,
            serviceable = partners > 0
        )
    }

    // Bookings
    suspend fun getBookings(viewer: UserInfo): List<BookingItem> {
        ensureSeeded()
        if (prefs.isRemoteApiEnabled()) return api.getBookings()
        val list = if (viewer.role == "partner") {
            dao.getAllPartnerBookings(viewer.id)
        } else {
            dao.getAllPatientBookings(viewer.id)
        }
        val partnerProfile = if (viewer.role == "partner") dao.getPartnerProfile(viewer.id) else null
        return list.map { entity ->
            val hist = dao.getBookingHistory(entity.id).map {
                BookingStatusEvent(it.status, it.note, it.occurredAtIso)
            }
            presentBooking(entity, viewer, partnerProfile, hist)
        }
    }

    fun observeBookings(viewer: UserInfo): Flow<List<BookingItem>> {
        val flow = if (viewer.role == "partner") {
            dao.observePartnerBookings(viewer.id)
        } else {
            dao.observePatientBookings(viewer.id)
        }
        return flow.map { list ->
            val partnerProfile = if (viewer.role == "partner") dao.getPartnerProfile(viewer.id) else null
            list.map { entity ->
                val hist = dao.getBookingHistory(entity.id).map {
                    BookingStatusEvent(it.status, it.note, it.occurredAtIso)
                }
                presentBooking(entity, viewer, partnerProfile, hist)
            }
        }
    }

    suspend fun getBookingDetail(id: String, viewer: UserInfo): BookingItem {
        if (prefs.isRemoteApiEnabled()) return api.getBookingDetail(id)
        val b = dao.getBooking(id) ?: throw ApiException(404, "Pesanan tidak ditemukan.")
        val partnerProfile = if (viewer.role == "partner") dao.getPartnerProfile(viewer.id) else null
        val hist = dao.getBookingHistory(b.id).map {
            BookingStatusEvent(it.status, it.note, it.occurredAtIso)
        }
        return presentBooking(b, viewer, partnerProfile, hist)
    }

    suspend fun createBooking(
        viewer: UserInfo,
        idempotencyKey: String,
        serviceId: String,
        areaId: String,
        scheduledStartIso: String,
        addressLine: String,
        landmark: String?,
        contactPhone: String,
        latitude: Double?,
        longitude: Double?
    ): BookingItem {
        if (prefs.isRemoteApiEnabled()) {
            return api.createBooking(
                idempotencyKey = idempotencyKey,
                serviceId = serviceId,
                areaId = areaId,
                scheduledStartIso = scheduledStartIso,
                addressLine = addressLine,
                landmark = landmark,
                contactPhone = contactPhone,
                latitude = latitude,
                longitude = longitude
            )
        }
        val existing = dao.getBookingByIdempotency(viewer.id, idempotencyKey)
        if (existing != null) {
            return presentBooking(existing, viewer, null, dao.getBookingHistory(existing.id).map {
                BookingStatusEvent(it.status, it.note, it.occurredAtIso)
            })
        }
        val service = dao.getService(serviceId) ?: throw ApiException(422, "Layanan tidak tersedia.")
        val area = dao.getArea(areaId) ?: throw ApiException(422, "Wilayah belum dilayani.")
        if (latitude != null && longitude != null) {
            if (Formatters.haversineKm(latitude, longitude, PILOT_CENTER_LAT, PILOT_CENTER_LNG) > PILOT_RADIUS_KM) {
                throw ApiException(422, "Lokasi Anda di luar area layanan pilot kami.", code = "OUT_OF_COVERAGE")
            }
        }
        val newId = "01JB" + UUID.randomUUID().toString().replace("-", "").take(22).uppercase()
        val shortCode = "TM-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd")) + "-" +
            UUID.randomUUID().toString().take(6).uppercase()
        val nowIso = Instant.now().toString()
        val booking = BookingEntity(
            id = newId,
            code = shortCode,
            patientId = viewer.id,
            partnerId = null,
            serviceId = service.id,
            serviceName = service.name,
            areaId = area.id,
            areaName = area.name,
            status = "REQUESTED",
            scheduledStartIso = scheduledStartIso,
            priceAmount = service.priceAmount,
            addressLine = addressLine.trim(),
            landmark = landmark?.trim()?.ifBlank { null },
            contactPhone = contactPhone.trim(),
            patientLat = latitude?.let { Formatters.roundCoord6(it) },
            patientLng = longitude?.let { Formatters.roundCoord6(it) },
            idempotencyKey = idempotencyKey
        )
        dao.upsertBooking(booking)
        val hist = BookingHistoryEntity(
            id = "01JBH" + UUID.randomUUID().toString().replace("-", "").take(21).uppercase(),
            bookingId = newId,
            status = "REQUESTED",
            note = "Permintaan kunjungan diterima",
            occurredAtIso = nowIso,
            orderIndex = System.currentTimeMillis()
        )
        dao.insertBookingHistory(hist)
        return presentBooking(booking, viewer, null, listOf(BookingStatusEvent("REQUESTED", hist.note, nowIso)))
    }

    suspend fun cancelBooking(id: String, reason: String?) {
        if (prefs.isRemoteApiEnabled()) {
            api.cancelBooking(id, reason)
            return
        }
        val b = dao.getBooking(id) ?: throw ApiException(404, "Pesanan tidak ditemukan.")
        if (b.status !in CANCELLABLE_BOOKING_STATUSES) {
            throw ApiException(409, "Pesanan pada status ini tidak dapat dibatalkan.", code = "INVALID_TRANSITION")
        }
        dao.upsertBooking(b.copy(status = "CANCELLED", cancelReason = reason?.trim()?.ifBlank { null }, partnerId = null))
        dao.insertBookingHistory(
            BookingHistoryEntity(
                id = "01JBH" + UUID.randomUUID().toString().replace("-", "").take(21).uppercase(),
                bookingId = id,
                status = "CANCELLED",
                note = reason?.trim()?.ifBlank { null } ?: "Dibatalkan oleh pasien",
                occurredAtIso = Instant.now().toString(),
                orderIndex = System.currentTimeMillis()
            )
        )
    }

    // Demo-only Ops Admin dispatch helper (clearly labeled in UI as [Simulasi Ops Admin])
    suspend fun simulateOfferToDemoPartner(bookingId: String) {
        if (prefs.isRemoteApiEnabled()) return
        val b = dao.getBooking(bookingId) ?: throw ApiException(404, "Pesanan tidak ditemukan.")
        if (b.status != "REQUESTED" && b.status != "WAITING_MIDWIFE") {
            throw ApiException(409, "Hanya pesanan baru/menunggu bidan yang dapat ditawarkan.", code = "INVALID_TRANSITION")
        }
        val expiresAt = Instant.now().plusSeconds(600).toString()
        dao.upsertBooking(b.copy(status = "OFFERED", partnerId = 2, offerExpiresAtIso = expiresAt))
        dao.insertBookingHistory(
            BookingHistoryEntity(
                id = "01JBH" + UUID.randomUUID().toString().replace("-", "").take(21).uppercase(),
                bookingId = bookingId,
                status = "OFFERED",
                note = "[Simulasi Ops] Ditawarkan ke Bidan Sari Demo (batas 10 menit)",
                occurredAtIso = Instant.now().toString(),
                orderIndex = System.currentTimeMillis()
            )
        )
    }

    // Complaints
    fun observeComplaints(userId: Int): Flow<List<ComplaintItem>> =
        dao.observeComplaints(userId).map { list ->
            list.map {
                ComplaintItem(
                    id = it.id,
                    bookingCode = it.bookingCode,
                    category = it.category,
                    description = it.description,
                    status = it.status,
                    createdAtIso = it.createdAtIso,
                    resolutionNote = it.resolutionNote
                )
            }
        }

    suspend fun getComplaints(userId: Int): List<ComplaintItem> {
        if (prefs.isRemoteApiEnabled()) return api.getComplaints()
        return dao.getComplaints(userId).map {
            ComplaintItem(
                id = it.id,
                bookingCode = it.bookingCode,
                category = it.category,
                description = it.description,
                status = it.status,
                createdAtIso = it.createdAtIso,
                resolutionNote = it.resolutionNote
            )
        }
    }

    suspend fun createComplaint(
        userId: Int,
        bookingId: String,
        category: String,
        description: String
    ): Pair<ComplaintItem, String?> {
        val trimmed = description.trim()
        if (trimmed.length < 10) {
            throw ApiException(422, "Uraian pengaduan minimal 10 karakter.")
        }
        if (prefs.isRemoteApiEnabled()) {
            return api.createComplaint(bookingId, category, trimmed)
        }
        val booking = dao.getBooking(bookingId) ?: throw ApiException(404, "Pesanan tidak ditemukan.")
        val dup = dao.countActiveDuplicateComplaints(bookingId, userId, category)
        if (dup > 0) {
            throw ApiException(
                409,
                "Pengaduan dengan kategori yang sama untuk pesanan ini masih diproses.",
                code = "DUPLICATE_COMPLAINT"
            )
        }
        val id = "01JBC" + UUID.randomUUID().toString().replace("-", "").take(21).uppercase()
        val nowIso = Instant.now().toString()
        val isSafety = category == "SAFETY"
        val entity = ComplaintEntity(
            id = id,
            reporterId = userId,
            bookingId = bookingId,
            bookingCode = booking.code,
            category = category,
            description = trimmed,
            status = "OPEN",
            safetyFlag = isSafety,
            createdAtIso = nowIso
        )
        dao.upsertComplaint(entity)
        val notice = if (isSafety) {
            "Jika ini keadaan darurat, segera hubungi layanan gawat darurat setempat. Pengaduan ini tidak menggantikan bantuan darurat."
        } else null
        return ComplaintItem(
            id = entity.id,
            bookingCode = entity.bookingCode,
            category = entity.category,
            description = entity.description,
            status = entity.status,
            createdAtIso = entity.createdAtIso
        ) to notice
    }

    // Partner Verification & Offerings
    suspend fun getPartnerProfile(userId: Int): PartnerProfileData {
        if (prefs.isRemoteApiEnabled()) return api.getPartnerProfile()
        val p = dao.getPartnerProfile(userId) ?: PartnerProfileEntity(userId, "DRAFT").also {
            dao.upsertPartnerProfile(it)
        }
        val docs = dao.getPartnerDocuments(userId).map {
            PartnerDocumentInfo(it.type, it.mime, it.sizeBytes, it.localUri)
        }
        return PartnerProfileData(
            verificationStatus = p.verificationStatus,
            nikMasked = p.nikMasked,
            sipNumber = p.sipNumber,
            sipIssuer = p.sipIssuer,
            sipExpiresOn = p.sipExpiresOn,
            practiceArea = p.practiceArea,
            reviewReason = if (p.verificationStatus == "NEEDS_CORRECTION") p.reviewReason else null,
            documents = docs
        )
    }

    suspend fun savePartnerProfile(
        userId: Int,
        nik: String?,
        sipNumber: String,
        sipIssuer: String,
        sipExpiresOn: String,
        practiceArea: String
    ): PartnerProfileData {
        if (prefs.isRemoteApiEnabled()) {
            return api.savePartnerProfile(nik, sipNumber, sipIssuer, sipExpiresOn, practiceArea)
        }
        val p = dao.getPartnerProfile(userId) ?: PartnerProfileEntity(userId, "DRAFT")
        if (p.verificationStatus.uppercase() !in PARTNER_EDITABLE_STATUSES) {
            throw ApiException(409, "Data tidak dapat diubah pada status ini.", code = "PROFILE_LOCKED")
        }
        val updatedNik = if (!nik.isNullOrBlank()) Formatters.maskNik(nik) else p.nikMasked
        val next = p.copy(
            nikMasked = updatedNik,
            sipNumber = sipNumber.trim(),
            sipIssuer = sipIssuer.trim(),
            sipExpiresOn = sipExpiresOn.trim(),
            practiceArea = practiceArea.trim()
        )
        dao.upsertPartnerProfile(next)
        return getPartnerProfile(userId)
    }

    suspend fun uploadPartnerDocument(
        userId: Int,
        type: String,
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        localUri: String?
    ) {
        if (prefs.isRemoteApiEnabled()) {
            api.uploadPartnerDocument(type, bytes, filename, mimeType)
            return
        }
        val p = dao.getPartnerProfile(userId) ?: PartnerProfileEntity(userId, "DRAFT")
        if (p.verificationStatus.uppercase() !in PARTNER_EDITABLE_STATUSES) {
            throw ApiException(409, "Dokumen tidak dapat diubah pada status ini.", code = "PROFILE_LOCKED")
        }
        dao.upsertPartnerDocument(
            PartnerDocumentEntity(
                userId = userId,
                type = type,
                mime = mimeType,
                sizeBytes = bytes.size,
                localUri = localUri
            )
        )
    }

    suspend fun submitPartnerVerification(userId: Int): PartnerProfileData {
        if (prefs.isRemoteApiEnabled()) return api.submitPartnerVerification()
        val p = dao.getPartnerProfile(userId) ?: PartnerProfileEntity(userId, "DRAFT")
        if (p.verificationStatus.uppercase() !in PARTNER_EDITABLE_STATUSES) {
            throw ApiException(409, "Pengajuan tidak dapat dikirim pada status ini.", code = "INVALID_TRANSITION")
        }
        val missing = mutableListOf<String>()
        if (p.nikMasked.isNullOrBlank()) missing.add("nik")
        if (p.sipNumber.isNullOrBlank()) missing.add("sip_number")
        if (p.sipIssuer.isNullOrBlank()) missing.add("sip_issuer")
        if (p.sipExpiresOn.isNullOrBlank()) missing.add("sip_expires_on")
        if (p.practiceArea.isNullOrBlank()) missing.add("practice_area")
        val uploaded = dao.getPartnerDocuments(userId).map { it.type }.toSet()
        PARTNER_DOCUMENT_TYPES.forEach { t ->
            if (t !in uploaded) missing.add("document:$t")
        }
        if (missing.isNotEmpty()) {
            throw ApiException(422, "Data atau dokumen belum lengkap.", code = "INCOMPLETE_PROFILE", missing = missing)
        }
        dao.upsertPartnerProfile(p.copy(verificationStatus = "SUBMITTED", reviewReason = null))
        dao.getActiveUserById(userId)?.let { u ->
            dao.upsertUser(u.copy(verificationStatus = "SUBMITTED"))
        }
        return getPartnerProfile(userId)
    }

    // Demo-only helper to simulate admin verification steps on DRAFT/SUBMITTED partner
    suspend fun simulateActivatePartner(userId: Int) {
        if (prefs.isRemoteApiEnabled()) return
        val p = dao.getPartnerProfile(userId) ?: return
        dao.upsertPartnerProfile(p.copy(verificationStatus = "ACTIVE"))
        dao.getActiveUserById(userId)?.let { u ->
            dao.upsertUser(u.copy(verificationStatus = "ACTIVE"))
        }
    }

    suspend fun getPartnerOfferings(userId: Int): PartnerOfferings {
        if (prefs.isRemoteApiEnabled()) return api.getPartnerOfferings()
        val p = dao.getPartnerProfile(userId) ?: return PartnerOfferings()
        val serviceIds = p.serviceIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
        val areaIds = p.areaIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
        val avail = mutableMapOf<Int, Set<Int>>()
        runCatching {
            val arr = JSONArray(p.availabilityJson)
            for (i in 0 until arr.length()) {
                val row = arr.getJSONObject(i)
                val w = row.getInt("weekday")
                val hArr = row.optJSONArray("hours") ?: JSONArray()
                val hSet = mutableSetOf<Int>()
                for (j in 0 until hArr.length()) hSet.add(hArr.getInt(j))
                if (hSet.isNotEmpty()) avail[w] = hSet
            }
        }
        val sp = if (p.baseLat != null && p.baseLng != null && p.serviceRadiusKm != null) {
            ServicePoint(p.baseLat, p.baseLng, p.serviceRadiusKm)
        } else null
        return PartnerOfferings(
            acceptingRequests = p.acceptingRequests,
            serviceIds = serviceIds,
            areaIds = areaIds,
            availability = avail,
            servicePoint = sp
        )
    }

    suspend fun savePartnerOfferings(userId: Int, offerings: PartnerOfferings): PartnerOfferings {
        if (prefs.isRemoteApiEnabled()) return api.savePartnerOfferings(offerings)
        val p = dao.getPartnerProfile(userId) ?: PartnerProfileEntity(userId, "DRAFT")
        val arr = JSONArray()
        offerings.availability.keys.sorted().forEach { w ->
            val h = offerings.availability[w].orEmpty().sorted()
            if (h.isNotEmpty()) arr.put(JSONObject().put("weekday", w).put("hours", JSONArray(h)))
        }
        val updated = p.copy(
            acceptingRequests = offerings.acceptingRequests,
            serviceIdsCsv = offerings.serviceIds.sorted().joinToString(","),
            areaIdsCsv = offerings.areaIds.sorted().joinToString(","),
            availabilityJson = arr.toString(),
            baseLat = offerings.servicePoint?.lat?.let { Formatters.roundCoord6(it) },
            baseLng = offerings.servicePoint?.lng?.let { Formatters.roundCoord6(it) },
            serviceRadiusKm = offerings.servicePoint?.radiusKm
        )
        dao.upsertPartnerProfile(updated)
        return getPartnerOfferings(userId)
    }

    suspend fun partnerBookingAction(viewer: UserInfo, bookingId: String, actionPath: String): BookingItem {
        if (prefs.isRemoteApiEnabled()) return api.partnerBookingAction(bookingId, actionPath)
        val b = dao.getBooking(bookingId) ?: throw ApiException(404, "Tugas tidak ditemukan.")
        val profile = dao.getPartnerProfile(viewer.id)
        val isActive = profile?.verificationStatus.equals("ACTIVE", ignoreCase = true)

        if (actionPath != "decline" && !isActive) {
            throw ApiException(403, "Akun mitra belum aktif.", code = "PARTNER_NOT_ACTIVE")
        }

        val (nextStatus, note) = when (actionPath) {
            "accept" -> {
                if (b.status != "OFFERED") throw ApiException(409, "Status pesanan tidak sesuai.", code = "INVALID_TRANSITION")
                if (!b.offerExpiresAtIso.isNullOrBlank()) {
                    val exp = runCatching { Instant.parse(b.offerExpiresAtIso) }.getOrNull()
                    if (exp != null && Instant.now().isAfter(exp)) {
                        throw ApiException(409, "Tawaran sudah kedaluwarsa.", code = "OFFER_EXPIRED")
                    }
                }
                "CONFIRMED" to "Diterima oleh mitra bidan"
            }
            "decline" -> {
                if (b.status != "OFFERED") throw ApiException(409, "Status pesanan tidak sesuai.", code = "INVALID_TRANSITION")
                "WAITING_MIDWIFE" to "Ditolak oleh mitra; mencari bidan lain"
            }
            "start" -> {
                if (b.status != "CONFIRMED") throw ApiException(409, "Status pesanan tidak sesuai.", code = "INVALID_TRANSITION")
                "IN_PROGRESS" to "Kunjungan dimulai"
            }
            "complete" -> {
                if (b.status != "IN_PROGRESS") throw ApiException(409, "Status pesanan tidak sesuai.", code = "INVALID_TRANSITION")
                "COMPLETED" to "Kunjungan selesai"
            }
            else -> throw ApiException(400, "Aksi tidak dikenal.")
        }

        val updated = b.copy(
            status = nextStatus,
            partnerId = if (actionPath == "decline") null else b.partnerId,
            offerExpiresAtIso = if (actionPath == "accept" || actionPath == "decline") null else b.offerExpiresAtIso
        )
        dao.upsertBooking(updated)
        dao.insertBookingHistory(
            BookingHistoryEntity(
                id = "01JBH" + UUID.randomUUID().toString().replace("-", "").take(21).uppercase(),
                bookingId = bookingId,
                status = nextStatus,
                note = note,
                occurredAtIso = Instant.now().toString(),
                orderIndex = System.currentTimeMillis()
            )
        )
        val hist = dao.getBookingHistory(bookingId).map { BookingStatusEvent(it.status, it.note, it.occurredAtIso) }
        return presentBooking(updated, viewer, profile, hist)
    }

    // Helpers
    private fun presentBooking(
        b: BookingEntity,
        viewer: UserInfo,
        partnerProfile: PartnerProfileEntity?,
        history: List<BookingStatusEvent>
    ): BookingItem {
        // Privacy enforcement matching BookingPresenter.php:
        // Partner only sees address/landmark/phone when CONFIRMED or IN_PROGRESS.
        // Partner NEVER receives patient coordinates (only rounded distance_km).
        val showContact = when (viewer.role) {
            "patient" -> b.patientId == viewer.id
            "partner" -> b.status == "CONFIRMED" || b.status == "IN_PROGRESS"
            else -> false
        }
        val distKm = if (viewer.role == "partner" &&
            b.patientLat != null && b.patientLng != null &&
            partnerProfile?.baseLat != null && partnerProfile.baseLng != null
        ) {
            val raw = Formatters.haversineKm(partnerProfile.baseLat, partnerProfile.baseLng, b.patientLat, b.patientLng)
            Math.round(raw * 10.0) / 10.0
        } else null

        return BookingItem(
            id = b.id,
            code = b.code,
            status = b.status,
            scheduledStartIso = b.scheduledStartIso,
            priceAmount = b.priceAmount,
            service = b.serviceName,
            area = b.areaName,
            addressLine = if (showContact) b.addressLine else null,
            landmark = if (showContact) b.landmark else null,
            contactPhone = if (showContact) b.contactPhone else null,
            distanceKm = distKm,
            offerExpiresAtIso = if (viewer.role == "partner" && b.status == "OFFERED") b.offerExpiresAtIso else null,
            history = history
        )
    }

    private fun toUserInfo(u: UserEntity) = UserInfo(
        id = u.id,
        name = u.name,
        email = u.email,
        role = u.role,
        verificationStatus = u.verificationStatus
    )

    private fun hashPassword(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
