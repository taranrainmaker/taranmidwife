package com.example.data.remote

import com.example.data.local.SessionPreferences
import com.example.data.model.ApiException
import com.example.data.model.AreaItem
import com.example.data.model.BookingItem
import com.example.data.model.BookingStatusEvent
import com.example.data.model.ComplaintItem
import com.example.data.model.CoverageResult
import com.example.data.model.PartnerDocumentInfo
import com.example.data.model.PartnerOfferings
import com.example.data.model.PartnerProfileData
import com.example.data.model.ServiceItem
import com.example.data.model.ServicePoint
import com.example.data.model.UserInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class TaranApiClient(
    private val prefs: SessionPreferences
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val uploadClient = client.newBuilder()
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    var onUnauthorized: (() -> Unit)? = null

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private suspend fun buildUrl(path: String, query: Map<String, String> = emptyMap()): String {
        val base = prefs.getApiBaseUrl().trimEnd('/')
        val full = "$base$path"
        val parsed = full.toHttpUrlOrNull() ?: throw ApiException(0, "Alamat API tidak valid (wajib HTTPS).")
        if (!parsed.isHttps) throw ApiException(0, "Koneksi wajib menggunakan HTTPS.")
        val builder = parsed.newBuilder()
        query.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private suspend fun sendJson(
        method: String,
        path: String,
        query: Map<String, String> = emptyMap(),
        body: JSONObject? = null,
        headers: Map<String, String> = emptyMap(),
        auth: Boolean = true
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = buildUrl(path, query)
        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
        headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
        if (auth) {
            val token = prefs.getAuthToken()
            if (!token.isNullOrBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $token")
            }
        }
        val requestBody = body?.toString()?.toRequestBody(jsonMedia)
            ?: if (method == "POST" || method == "PUT" || method == "DELETE") "{}".toRequestBody(jsonMedia) else null

        when (method.uppercase()) {
            "GET" -> reqBuilder.get()
            "POST" -> reqBuilder.post(requestBody!!)
            "PUT" -> reqBuilder.put(requestBody!!)
            "DELETE" -> reqBuilder.delete(requestBody)
            else -> reqBuilder.method(method, requestBody)
        }

        execute(client, reqBuilder.build(), auth)
    }

    suspend fun uploadMultipart(
        path: String,
        fileField: String,
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        fields: Map<String, String>
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = buildUrl(path)
        val bodyBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)
        fields.forEach { (k, v) -> bodyBuilder.addFormDataPart(k, v) }
        bodyBuilder.addFormDataPart(fileField, filename, bytes.toRequestBody(mimeType.toMediaType()))

        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
        val token = prefs.getAuthToken()
        if (!token.isNullOrBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer $token")
        }
        reqBuilder.post(bodyBuilder.build())
        execute(uploadClient, reqBuilder.build(), auth = true)
    }

    private suspend fun execute(httpClient: OkHttpClient, request: Request, auth: Boolean): JSONObject {
        val response = try {
            httpClient.newCall(request).execute()
        } catch (_: Exception) {
            throw ApiException(0, "Tidak dapat terhubung ke server. Periksa koneksi internet Anda lalu coba lagi.")
        }

        val rawBody = response.body?.string().orEmpty()
        val json = runCatching {
            if (rawBody.isNotBlank()) JSONObject(rawBody) else JSONObject()
        }.getOrElse { JSONObject() }

        if (response.isSuccessful) return json

        if (response.code == 401 && auth) {
            prefs.setAuthToken(null)
            onUnauthorized?.invoke()
        }

        val errorsMap = mutableMapOf<String, List<String>>()
        val errorsObj = json.optJSONObject("errors")
        if (errorsObj != null) {
            errorsObj.keys().forEach { key ->
                val arr = errorsObj.optJSONArray(key)
                if (arr != null && arr.length() > 0) {
                    errorsMap[key] = List(arr.length()) { i -> arr.optString(i) }
                }
            }
        }
        val missingList = mutableListOf<String>()
        val missingArr = json.optJSONArray("missing")
        if (missingArr != null) {
            for (i in 0 until missingArr.length()) {
                missingList.add(missingArr.optString(i))
            }
        }
        val msg = json.optString("message").ifBlank { fallbackError(response.code) }
        val code = json.optString("code").ifBlank { null }
        throw ApiException(
            status = response.code,
            message = msg,
            code = code,
            fieldErrors = errorsMap,
            missing = missingList
        )
    }

    private fun fallbackError(status: Int): String = when {
        status == 401 -> "Sesi telah berakhir. Silakan masuk kembali."
        status == 403 -> "Anda tidak memiliki akses untuk tindakan ini."
        status == 404 -> "Data tidak ditemukan."
        status == 429 -> "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
        status >= 500 -> "Terjadi gangguan pada server. Coba lagi beberapa saat."
        else -> "Permintaan gagal (kode $status)."
    }

    // Auth endpoints
    suspend fun login(email: String, password: String): Pair<String, UserInfo> {
        val res = sendJson(
            "POST",
            "/auth/login",
            body = JSONObject().put("email", email).put("password", password),
            auth = false
        )
        return parseAuthResult(res)
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String,
        phone: String?,
        role: String
    ): Pair<String, UserInfo> {
        val payload = JSONObject()
            .put("name", name)
            .put("email", email)
            .put("password", password)
            .put("password_confirmation", passwordConfirmation)
            .put("role", role)
        if (!phone.isNullOrBlank()) payload.put("phone", phone)
        val res = sendJson("POST", "/auth/register", body = payload, auth = false)
        return parseAuthResult(res)
    }

    suspend fun me(): UserInfo {
        val res = sendJson("GET", "/me")
        return parseUser(res.getJSONObject("user"))
    }

    suspend fun logout() {
        runCatching { sendJson("POST", "/auth/logout") }
        prefs.setAuthToken(null)
    }

    suspend fun deleteAccount(password: String) {
        sendJson("DELETE", "/me", body = JSONObject().put("password", password))
        prefs.setAuthToken(null)
    }

    suspend fun forgotPassword(email: String): String {
        val res = sendJson("POST", "/auth/forgot-password", body = JSONObject().put("email", email), auth = false)
        return res.optString("message", "Jika email terdaftar, tautan pengaturan ulang kata sandi telah dikirim.")
    }

    suspend fun resetPassword(email: String, token: String, password: String, confirmation: String): String {
        val res = sendJson(
            "POST",
            "/auth/reset-password",
            body = JSONObject()
                .put("email", email)
                .put("token", token)
                .put("password", password)
                .put("password_confirmation", confirmation),
            auth = false
        )
        return res.optString("message", "Kata sandi diperbarui. Silakan masuk.")
    }

    // Catalog & Coverage
    suspend fun getServices(): List<ServiceItem> {
        val res = sendJson("GET", "/services", auth = false)
        val arr = res.optJSONArray("data") ?: JSONArray()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ServiceItem(
                id = o.getString("id"),
                name = o.getString("name"),
                priceAmount = o.getInt("price_amount"),
                description = o.optString("description").ifBlank { null },
                limitations = o.optString("limitations").ifBlank { null }
            )
        }
    }

    suspend fun getAreas(): List<AreaItem> {
        val res = sendJson("GET", "/areas", auth = false)
        val arr = res.optJSONArray("data") ?: JSONArray()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            AreaItem(id = o.getString("id"), name = o.getString("name"))
        }
    }

    suspend fun checkCoverage(lat: Double, lng: Double, serviceId: String?): CoverageResult {
        val q = mutableMapOf("lat" to lat.toString(), "lng" to lng.toString())
        if (!serviceId.isNullOrBlank()) q["service_id"] = serviceId
        val res = sendJson("GET", "/coverage", query = q)
        val d = res.getJSONObject("data")
        return CoverageResult(
            inPilotArea = d.optBoolean("in_pilot_area"),
            pilotName = d.optString("pilot_name", "Kabupaten Batu Bara"),
            partnersNearby = d.optInt("partners_nearby"),
            serviceable = d.optBoolean("serviceable")
        )
    }

    // Bookings
    suspend fun getBookings(): List<BookingItem> {
        val res = sendJson("GET", "/bookings", query = mapOf("per_page" to "50"))
        val arr = res.optJSONArray("data") ?: JSONArray()
        return List(arr.length()) { i -> parseBooking(arr.getJSONObject(i)) }
    }

    suspend fun getBookingDetail(id: String): BookingItem {
        val res = sendJson("GET", "/bookings/$id")
        return parseBooking(res.getJSONObject("data"))
    }

    suspend fun createBooking(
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
        val payload = JSONObject()
            .put("service_id", serviceId)
            .put("area_id", areaId)
            .put("scheduled_start", scheduledStartIso)
            .put("address_line", addressLine)
            .put("contact_phone", contactPhone)
        if (!landmark.isNullOrBlank()) payload.put("landmark", landmark)
        if (latitude != null && longitude != null) {
            payload.put("latitude", latitude).put("longitude", longitude)
        }
        val res = sendJson(
            "POST",
            "/bookings",
            headers = mapOf("Idempotency-Key" to idempotencyKey),
            body = payload
        )
        return parseBooking(res.getJSONObject("data"))
    }

    suspend fun cancelBooking(id: String, reason: String?) {
        val payload = JSONObject()
        if (!reason.isNullOrBlank()) payload.put("reason", reason)
        sendJson("POST", "/bookings/$id/cancel", body = payload)
    }

    // Complaints
    suspend fun getComplaints(): List<ComplaintItem> {
        val res = sendJson("GET", "/complaints", query = mapOf("per_page" to "50"))
        val arr = res.optJSONArray("data") ?: JSONArray()
        return List(arr.length()) { i -> parseComplaint(arr.getJSONObject(i)) }
    }

    suspend fun createComplaint(bookingId: String, category: String, description: String): Pair<ComplaintItem, String?> {
        val res = sendJson(
            "POST",
            "/complaints",
            body = JSONObject()
                .put("booking_id", bookingId)
                .put("category", category)
                .put("description", description)
        )
        val item = parseComplaint(res.getJSONObject("data"))
        val notice = res.optString("notice").ifBlank { null }
        return item to notice
    }

    // Partner endpoints
    suspend fun getPartnerProfile(): PartnerProfileData {
        val res = sendJson("GET", "/midwife/profile")
        return parsePartnerProfile(res.getJSONObject("data"))
    }

    suspend fun savePartnerProfile(
        nik: String?,
        sipNumber: String,
        sipIssuer: String,
        sipExpiresOn: String,
        practiceArea: String
    ): PartnerProfileData {
        val payload = JSONObject()
            .put("sip_number", sipNumber)
            .put("sip_issuer", sipIssuer)
            .put("sip_expires_on", sipExpiresOn)
            .put("practice_area", practiceArea)
        if (!nik.isNullOrBlank()) payload.put("nik", nik)
        val res = sendJson("PUT", "/midwife/profile", body = payload)
        return parsePartnerProfile(res.getJSONObject("data"))
    }

    suspend fun uploadPartnerDocument(type: String, bytes: ByteArray, filename: String, mimeType: String) {
        uploadMultipart(
            path = "/midwife/documents",
            fileField = "file",
            bytes = bytes,
            filename = filename,
            mimeType = mimeType,
            fields = mapOf("type" to type)
        )
    }

    suspend fun submitPartnerVerification(): PartnerProfileData {
        val res = sendJson("POST", "/midwife/verification/submit")
        return parsePartnerProfile(res.getJSONObject("data"))
    }

    suspend fun getPartnerOfferings(): PartnerOfferings {
        val res = sendJson("GET", "/midwife/offerings")
        return parseOfferings(res.getJSONObject("data"))
    }

    suspend fun savePartnerOfferings(offerings: PartnerOfferings): PartnerOfferings {
        val availArr = JSONArray()
        offerings.availability.keys.sorted().forEach { day ->
            val hours = offerings.availability[day].orEmpty().sorted()
            if (hours.isNotEmpty()) {
                availArr.put(JSONObject().put("weekday", day).put("hours", JSONArray(hours)))
            }
        }
        val payload = JSONObject()
            .put("service_ids", JSONArray(offerings.serviceIds.sorted()))
            .put("area_ids", JSONArray(offerings.areaIds.sorted()))
            .put("availability", availArr)
            .put("accepting_requests", offerings.acceptingRequests)
        if (offerings.servicePoint != null) {
            payload.put(
                "service_point",
                JSONObject()
                    .put("lat", offerings.servicePoint.lat)
                    .put("lng", offerings.servicePoint.lng)
                    .put("radius_km", offerings.servicePoint.radiusKm)
            )
        } else {
            payload.put("service_point", JSONObject.NULL)
        }
        val res = sendJson("PUT", "/midwife/offerings", body = payload)
        return parseOfferings(res.getJSONObject("data"))
    }

    suspend fun partnerBookingAction(bookingId: String, actionPath: String): BookingItem {
        val res = sendJson("POST", "/midwife/bookings/$bookingId/$actionPath")
        return parseBooking(res.getJSONObject("data"))
    }

    // Parsers
    private fun parseAuthResult(res: JSONObject): Pair<String, UserInfo> {
        val token = res.optString("token")
        if (token.isBlank()) throw ApiException(500, "Respons server tidak lengkap.")
        return token to parseUser(res.getJSONObject("user"))
    }

    private fun parseUser(o: JSONObject) = UserInfo(
        id = o.getInt("id"),
        name = o.optString("name"),
        email = o.optString("email"),
        role = o.optString("role"),
        verificationStatus = o.optString("verification_status").ifBlank { null }
    )

    private fun parseBooking(o: JSONObject): BookingItem {
        val histArr = o.optJSONArray("history")
        val history = if (histArr != null) {
            List(histArr.length()) { i ->
                val h = histArr.getJSONObject(i)
                BookingStatusEvent(
                    status = h.optString("to_status", h.optString("status")),
                    note = h.optString("note").ifBlank { null },
                    occurredAtIso = h.optString("occurred_at")
                )
            }
        } else emptyList()

        return BookingItem(
            id = o.getString("id"),
            code = o.getString("code"),
            status = o.getString("status"),
            scheduledStartIso = o.getString("scheduled_start"),
            priceAmount = o.getInt("price_amount"),
            service = o.optString("service").ifBlank { null },
            area = o.optString("area").ifBlank { null },
            addressLine = o.optString("address_line").ifBlank { null },
            landmark = o.optString("landmark").ifBlank { null },
            contactPhone = o.optString("contact_phone").ifBlank { null },
            distanceKm = if (o.has("distance_km") && !o.isNull("distance_km")) o.optDouble("distance_km") else null,
            offerExpiresAtIso = o.optString("offer_expires_at").ifBlank { null },
            history = history
        )
    }

    private fun parseComplaint(o: JSONObject) = ComplaintItem(
        id = o.getString("id"),
        bookingCode = o.optString("booking_code").ifBlank { null },
        category = o.getString("category"),
        description = o.getString("description"),
        status = o.getString("status"),
        createdAtIso = o.optString("created_at").ifBlank { null },
        resolutionNote = o.optString("resolution_note").ifBlank { null }
    )

    private fun parsePartnerProfile(o: JSONObject): PartnerProfileData {
        val docsArr = o.optJSONArray("documents") ?: JSONArray()
        val docs = List(docsArr.length()) { i ->
            val d = docsArr.getJSONObject(i)
            PartnerDocumentInfo(
                type = d.optString("type"),
                mime = d.optString("mime").ifBlank { null },
                sizeBytes = if (d.has("size_bytes") && !d.isNull("size_bytes")) d.optInt("size_bytes") else null
            )
        }
        return PartnerProfileData(
            verificationStatus = o.optString("verification_status", "DRAFT"),
            nikMasked = o.optString("nik").ifBlank { null },
            sipNumber = o.optString("sip_number").ifBlank { null },
            sipIssuer = o.optString("sip_issuer").ifBlank { null },
            sipExpiresOn = o.optString("sip_expires_on").ifBlank { null },
            practiceArea = o.optString("practice_area").ifBlank { null },
            reviewReason = o.optString("review_reason").ifBlank { null },
            documents = docs
        )
    }

    private fun parseOfferings(o: JSONObject): PartnerOfferings {
        val serviceIds = mutableSetOf<String>()
        val sArr = o.optJSONArray("service_ids") ?: JSONArray()
        for (i in 0 until sArr.length()) serviceIds.add(sArr.optString(i))

        val areaIds = mutableSetOf<String>()
        val aArr = o.optJSONArray("area_ids") ?: JSONArray()
        for (i in 0 until aArr.length()) areaIds.add(aArr.optString(i))

        val avail = mutableMapOf<Int, Set<Int>>()
        val avArr = o.optJSONArray("availability") ?: JSONArray()
        for (i in 0 until avArr.length()) {
            val row = avArr.getJSONObject(i)
            val w = row.getInt("weekday")
            val hArr = row.optJSONArray("hours") ?: JSONArray()
            val hSet = mutableSetOf<Int>()
            for (j in 0 until hArr.length()) hSet.add(hArr.getInt(j))
            avail[w] = hSet
        }

        val spObj = o.optJSONObject("service_point")
        val sp = if (spObj != null) {
            ServicePoint(
                lat = spObj.getDouble("lat"),
                lng = spObj.getDouble("lng"),
                radiusKm = spObj.getInt("radius_km")
            )
        } else null

        return PartnerOfferings(
            acceptingRequests = o.optBoolean("accepting_requests"),
            serviceIds = serviceIds,
            areaIds = areaIds,
            availability = avail,
            servicePoint = sp
        )
    }
}
