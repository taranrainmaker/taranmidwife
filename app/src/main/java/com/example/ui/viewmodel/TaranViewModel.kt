package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.local.TaranDatabase
import com.example.data.model.ApiException
import com.example.data.model.AreaItem
import com.example.data.model.BookingItem
import com.example.data.model.ComplaintItem
import com.example.data.model.CoverageResult
import com.example.data.model.PartnerOfferings
import com.example.data.model.PartnerProfileData
import com.example.data.model.ServiceItem
import com.example.data.model.UserInfo
import com.example.data.remote.TaranApiClient
import com.example.data.repository.TaranRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val user: UserInfo) : AuthState
}

class TaranViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TaranDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    private val apiClient = TaranApiClient(prefs)
    private val repo = TaranRepository(db.dao(), prefs, apiClient)

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    val useRemoteApi: StateFlow<Boolean> = repo.useRemoteApiFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val apiBaseUrl: StateFlow<String> = repo.apiBaseUrlFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _services = MutableStateFlow<List<ServiceItem>>(emptyList())
    val services: StateFlow<List<ServiceItem>> = _services.asStateFlow()

    private val _areas = MutableStateFlow<List<AreaItem>>(emptyList())
    val areas: StateFlow<List<AreaItem>> = _areas.asStateFlow()

    private val _catalogLoading = MutableStateFlow(false)
    val catalogLoading: StateFlow<Boolean> = _catalogLoading.asStateFlow()

    private val _catalogError = MutableStateFlow<String?>(null)
    val catalogError: StateFlow<String?> = _catalogError.asStateFlow()

    private val _bookings = MutableStateFlow<List<BookingItem>>(emptyList())
    val bookings: StateFlow<List<BookingItem>> = _bookings.asStateFlow()

    private val _bookingsLoading = MutableStateFlow(false)
    val bookingsLoading: StateFlow<Boolean> = _bookingsLoading.asStateFlow()

    private val _bookingsError = MutableStateFlow<String?>(null)
    val bookingsError: StateFlow<String?> = _bookingsError.asStateFlow()

    private val _complaints = MutableStateFlow<List<ComplaintItem>>(emptyList())
    val complaints: StateFlow<List<ComplaintItem>> = _complaints.asStateFlow()

    private val _coverageResult = MutableStateFlow<CoverageResult?>(null)
    val coverageResult: StateFlow<CoverageResult?> = _coverageResult.asStateFlow()

    private val _partnerProfile = MutableStateFlow<PartnerProfileData?>(null)
    val partnerProfile: StateFlow<PartnerProfileData?> = _partnerProfile.asStateFlow()

    private val _partnerOfferings = MutableStateFlow(PartnerOfferings())
    val partnerOfferings: StateFlow<PartnerOfferings> = _partnerOfferings.asStateFlow()

    private val _partnerLoading = MutableStateFlow(false)
    val partnerLoading: StateFlow<Boolean> = _partnerLoading.asStateFlow()

    private val _partnerError = MutableStateFlow<String?>(null)
    val partnerError: StateFlow<String?> = _partnerError.asStateFlow()

    init {
        apiClient.onUnauthorized = {
            viewModelScope.launch {
                prefs.clearSession()
                _authState.value = AuthState.SignedOut
            }
        }
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val user = repo.bootstrapSession()
            if (user != null) {
                _authState.value = AuthState.SignedIn(user)
                loadPostLoginData(user)
            } else {
                _authState.value = AuthState.SignedOut
            }
        }
    }

    private fun loadPostLoginData(user: UserInfo) {
        loadCatalog()
        loadBookings()
        loadComplaints()
        if (user.role == "partner") {
            loadPartnerData()
        }
    }

    suspend fun setRemoteApiMode(enabled: Boolean) {
        repo.setRemoteApiMode(enabled)
    }

    suspend fun setApiBaseUrl(url: String) {
        repo.setApiBaseUrl(url)
    }

    suspend fun login(email: String, password: String): Result<UserInfo> = runCatching {
        val user = repo.login(email, password)
        _authState.value = AuthState.SignedIn(user)
        loadPostLoginData(user)
        user
    }

    suspend fun quickDemoLogin(email: String): Result<UserInfo> = runCatching {
        val user = repo.quickDemoLogin(email)
        _authState.value = AuthState.SignedIn(user)
        loadPostLoginData(user)
        user
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        confirm: String,
        phone: String?,
        role: String
    ): Result<UserInfo> = runCatching {
        val user = repo.register(name, email, password, confirm, phone, role)
        _authState.value = AuthState.SignedIn(user)
        loadPostLoginData(user)
        user
    }

    suspend fun forgotPassword(email: String): Result<String> = runCatching {
        repo.forgotPassword(email)
    }

    suspend fun resetPassword(
        email: String,
        token: String,
        newPassword: String,
        confirm: String
    ): Result<String> = runCatching {
        repo.resetPassword(email, token, newPassword, confirm)
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _bookings.value = emptyList()
            _complaints.value = emptyList()
            _partnerProfile.value = null
            _coverageResult.value = null
            _authState.value = AuthState.SignedOut
        }
    }

    suspend fun deleteAccount(password: String): Result<Unit> = runCatching {
        repo.deleteAccount(password)
        _bookings.value = emptyList()
        _complaints.value = emptyList()
        _partnerProfile.value = null
        _authState.value = AuthState.SignedOut
    }

    fun refreshUser() {
        viewModelScope.launch {
            val fresh = repo.refreshUser() ?: return@launch
            _authState.value = AuthState.SignedIn(fresh)
        }
    }

    fun loadCatalog() {
        viewModelScope.launch {
            _catalogLoading.value = true
            _catalogError.value = null
            try {
                _services.value = repo.getServices()
                _areas.value = repo.getAreas()
            } catch (e: ApiException) {
                _catalogError.value = e.displayMessage
            } catch (e: Exception) {
                _catalogError.value = e.message ?: "Gagal memuat katalog."
            } finally {
                _catalogLoading.value = false
            }
        }
    }

    suspend fun checkCoverage(lat: Double, lng: Double, serviceId: String? = null): Result<CoverageResult> =
        runCatching {
            val res = repo.checkCoverage(lat, lng, serviceId)
            _coverageResult.value = res
            res
        }

    fun loadBookings() {
        val user = (_authState.value as? AuthState.SignedIn)?.user ?: return
        viewModelScope.launch {
            _bookingsLoading.value = true
            _bookingsError.value = null
            try {
                _bookings.value = repo.getBookings(user)
            } catch (e: ApiException) {
                _bookingsError.value = e.displayMessage
            } catch (e: Exception) {
                _bookingsError.value = e.message ?: "Gagal memuat pesanan."
            } finally {
                _bookingsLoading.value = false
            }
        }
    }

    suspend fun getBookingDetail(id: String): Result<BookingItem> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        repo.getBookingDetail(id, user)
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
    ): Result<BookingItem> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        val item = repo.createBooking(
            viewer = user,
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
        loadBookings()
        item
    }

    suspend fun cancelBooking(id: String, reason: String?): Result<Unit> = runCatching {
        repo.cancelBooking(id, reason)
        loadBookings()
    }

    suspend fun simulateOfferToDemoPartner(bookingId: String): Result<Unit> = runCatching {
        repo.simulateOfferToDemoPartner(bookingId)
        loadBookings()
    }

    fun loadComplaints() {
        val user = (_authState.value as? AuthState.SignedIn)?.user ?: return
        viewModelScope.launch {
            runCatching { repo.getComplaints(user.id) }
                .onSuccess { _complaints.value = it }
        }
    }

    suspend fun createComplaint(
        bookingId: String,
        category: String,
        description: String
    ): Result<Pair<ComplaintItem, String?>> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        val res = repo.createComplaint(user.id, bookingId, category, description)
        loadComplaints()
        res
    }

    fun loadPartnerData() {
        val user = (_authState.value as? AuthState.SignedIn)?.user ?: return
        if (user.role != "partner") return
        viewModelScope.launch {
            _partnerLoading.value = true
            _partnerError.value = null
            try {
                _partnerProfile.value = repo.getPartnerProfile(user.id)
                _partnerOfferings.value = repo.getPartnerOfferings(user.id)
            } catch (e: ApiException) {
                _partnerError.value = e.displayMessage
            } catch (e: Exception) {
                _partnerError.value = e.message ?: "Gagal memuat data mitra."
            } finally {
                _partnerLoading.value = false
            }
        }
    }

    suspend fun savePartnerProfile(
        nik: String?,
        sipNumber: String,
        sipIssuer: String,
        sipExpiresOn: String,
        practiceArea: String
    ): Result<PartnerProfileData> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        val updated = repo.savePartnerProfile(user.id, nik, sipNumber, sipIssuer, sipExpiresOn, practiceArea)
        _partnerProfile.value = updated
        updated
    }

    suspend fun uploadPartnerDocument(
        type: String,
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        localUri: String?
    ): Result<PartnerProfileData> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        repo.uploadPartnerDocument(user.id, type, bytes, filename, mimeType, localUri)
        val fresh = repo.getPartnerProfile(user.id)
        _partnerProfile.value = fresh
        fresh
    }

    suspend fun submitPartnerVerification(): Result<PartnerProfileData> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        val updated = repo.submitPartnerVerification(user.id)
        _partnerProfile.value = updated
        refreshUser()
        updated
    }

    suspend fun simulateActivatePartner(): Result<Unit> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        repo.simulateActivatePartner(user.id)
        loadPartnerData()
        refreshUser()
    }

    suspend fun savePartnerOfferings(offerings: PartnerOfferings): Result<PartnerOfferings> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        val saved = repo.savePartnerOfferings(user.id, offerings)
        _partnerOfferings.value = saved
        saved
    }

    suspend fun partnerBookingAction(bookingId: String, actionPath: String): Result<BookingItem> = runCatching {
        val user = (_authState.value as? AuthState.SignedIn)?.user
            ?: throw ApiException(401, "Sesi berakhir.")
        val updated = repo.partnerBookingAction(user, bookingId, actionPath)
        loadBookings()
        updated
    }
}
