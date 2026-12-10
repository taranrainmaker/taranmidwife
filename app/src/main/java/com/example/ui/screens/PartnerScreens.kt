package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ApiException
import com.example.data.model.AreaItem
import com.example.data.model.BookingItem
import com.example.data.model.ComplaintItem
import com.example.data.model.Formatters
import com.example.data.model.PARTNER_DOCUMENT_TYPES
import com.example.data.model.PartnerAction
import com.example.data.model.PartnerOfferings
import com.example.data.model.PartnerProfileData
import com.example.data.model.ServiceItem
import com.example.data.model.ServicePoint
import com.example.data.model.UserInfo
import com.example.data.model.isPartnerActive
import com.example.data.model.partnerActionsFor
import com.example.data.model.partnerDocumentLabel
import com.example.data.model.partnerStatusLabel
import com.example.ui.components.ComplaintsListScreen
import com.example.ui.components.CreateComplaintDialog
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PartnerStatusBadge
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.RetryStateView
import com.example.ui.components.ServiceCategoryIcon
import com.example.ui.components.StatusBadge
import com.example.ui.components.TaranAmbientBackground
import com.example.ui.components.TaranPrimaryPillButton
import com.example.ui.components.hasLocationPermission
import com.example.ui.components.openExternalUrl
import com.example.ui.components.readBestLastKnownLocation
import com.example.ui.theme.TaranColors
import com.example.ui.viewmodel.TaranViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

private enum class PartnerSubScreen { NONE, PROFILE_FORM, DOCUMENTS, COMPLAINTS }

private data class PartnerNavSpec(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerShell(
    user: UserInfo,
    viewModel: TaranViewModel
) {
    var tabIndex by remember { mutableIntStateOf(if (isPartnerActive(user.verificationStatus)) 2 else 0) }
    var subScreen by remember { mutableStateOf(PartnerSubScreen.NONE) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val profile by viewModel.partnerProfile.collectAsStateWithLifecycle()
    val offerings by viewModel.partnerOfferings.collectAsStateWithLifecycle()
    val partnerLoading by viewModel.partnerLoading.collectAsStateWithLifecycle()
    val partnerError by viewModel.partnerError.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val bookingsLoading by viewModel.bookingsLoading.collectAsStateWithLifecycle()
    val bookingsError by viewModel.bookingsError.collectAsStateWithLifecycle()
    val complaints by viewModel.complaints.collectAsStateWithLifecycle()
    val useRemoteApi by viewModel.useRemoteApi.collectAsStateWithLifecycle()

    when (subScreen) {
        PartnerSubScreen.PROFILE_FORM -> {
            val currentProfile = profile ?: PartnerProfileData(user.verificationStatus ?: "DRAFT")
            BackHandler { subScreen = PartnerSubScreen.NONE }
            PartnerProfileFormScreen(
                profile = currentProfile,
                onBack = { subScreen = PartnerSubScreen.NONE },
                onSave = { nik, sipNum, sipIssuer, sipExp, area ->
                    viewModel.savePartnerProfile(nik, sipNum, sipIssuer, sipExp, area)
                }
            )
            return
        }
        PartnerSubScreen.DOCUMENTS -> {
            val currentProfile = profile ?: PartnerProfileData(user.verificationStatus ?: "DRAFT")
            BackHandler { subScreen = PartnerSubScreen.NONE }
            PartnerDocumentsScreen(
                profile = currentProfile,
                onBack = { subScreen = PartnerSubScreen.NONE },
                onUpload = { type, bytes, filename, mime, uri ->
                    viewModel.uploadPartnerDocument(type, bytes, filename, mime, uri)
                }
            )
            return
        }
        PartnerSubScreen.COMPLAINTS -> {
            BackHandler { subScreen = PartnerSubScreen.NONE }
            ComplaintsListScreen(
                complaints = complaints,
                onBack = { subScreen = PartnerSubScreen.NONE }
            )
            return
        }
        PartnerSubScreen.NONE -> Unit
    }

    val navItems = remember {
        listOf(
            PartnerNavSpec("Beranda", Icons.Filled.Home, Icons.Outlined.Home, "partner_nav_home"),
            PartnerNavSpec("Jadwal", Icons.Filled.EventAvailable, Icons.Outlined.EventAvailable, "partner_nav_schedule"),
            PartnerNavSpec("Pesanan", Icons.Filled.Assignment, Icons.Outlined.Assignment, "partner_nav_orders"),
            PartnerNavSpec("Pendapatan", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "partner_nav_earnings"),
            PartnerNavSpec("Profil", Icons.Filled.Person, Icons.Outlined.Person, "partner_nav_profile")
        )
    }

    TaranAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                PartnerBottomNavBar(
                    items = navItems,
                    selectedIndex = tabIndex,
                    onSelect = { idx ->
                        tabIndex = idx
                        if (idx == 0) viewModel.loadPartnerData()
                        if (idx == 2) viewModel.loadBookings()
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding()
            ) {
                when (tabIndex) {
                    0 -> PartnerHomeTab(
                        user = user,
                        profile = profile,
                        offerings = offerings,
                        loading = partnerLoading,
                        error = partnerError,
                        useRemoteApi = useRemoteApi,
                        onRetry = { viewModel.loadPartnerData() },
                        onOpenProfileForm = { subScreen = PartnerSubScreen.PROFILE_FORM },
                        onOpenDocuments = { subScreen = PartnerSubScreen.DOCUMENTS },
                        onOpenOfferings = { tabIndex = 1 },
                        onSubmitVerification = { viewModel.submitPartnerVerification() },
                        onSimulateActivate = { viewModel.simulateActivatePartner() },
                        onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )
                    1 -> PartnerOfferingsTab(
                        services = services,
                        areas = areas,
                        initialOfferings = offerings,
                        onSaveOfferings = { next -> viewModel.savePartnerOfferings(next) },
                        onSavedMessage = { scope.launch { snackbarHostState.showSnackbar("Pengaturan jadwal & layanan tersimpan.") } }
                    )
                    2 -> PartnerTasksTab(
                        user = user,
                        bookings = bookings,
                        loading = bookingsLoading,
                        error = bookingsError,
                        onRefresh = { viewModel.loadBookings() },
                        onGoToVerification = { tabIndex = 0 },
                        onAction = { id, path -> viewModel.partnerBookingAction(id, path) },
                        onCreateComplaint = { bId, cat, desc -> viewModel.createComplaint(bId, cat, desc) }
                    )
                    3 -> PartnerEarningsTab()
                    4 -> PartnerProfileTab(
                        user = user,
                        useRemoteApi = useRemoteApi,
                        complaintsCount = complaints.size,
                        onOpenOnboarding = { tabIndex = 0 },
                        onOpenOfferings = { tabIndex = 1 },
                        onOpenComplaints = { viewModel.loadComplaints(); subScreen = PartnerSubScreen.COMPLAINTS },
                        onDeleteAccount = { pwd -> viewModel.deleteAccount(pwd) },
                        onLogout = { viewModel.logout() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PartnerBottomNavBar(
    items: List<PartnerNavSpec>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        color = TaranColors.SurfaceWhite,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, TaranColors.OutlineSoft)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 10.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = selectedIndex == index
                val contentColor = if (selected) TaranColors.RosePink else TaranColors.TextSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(index) }
                        .padding(vertical = 4.dp)
                        .testTag(item.tag),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = contentColor,
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) TaranColors.RosePink else Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
private fun PartnerHomeTab(
    user: UserInfo,
    profile: PartnerProfileData?,
    offerings: PartnerOfferings,
    loading: Boolean,
    error: String?,
    useRemoteApi: Boolean,
    onRetry: () -> Unit,
    onOpenProfileForm: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenOfferings: () -> Unit,
    onSubmitVerification: suspend () -> Result<PartnerProfileData>,
    onSimulateActivate: suspend () -> Result<Unit>,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var submitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }

    if (loading && profile == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TaranColors.RosePink)
        }
        return
    }
    if (error != null && profile == null) {
        RetryStateView(message = error, onRetry = onRetry)
        return
    }

    val p = profile ?: PartnerProfileData("DRAFT")
    val status = p.verificationStatus.uppercase()
    val docsUploaded = PARTNER_DOCUMENT_TYPES.size - p.missingDocuments.size
    val lackingOfferings = buildList {
        if (!offerings.hasServices) add("layanan")
        if (!offerings.hasAreas) add("wilayah")
        if (!offerings.hasSchedule) add("jadwal")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top header with logo & Mitra pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_taran_midwife),
                contentDescription = "TaranMidwife Mitra",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(36.dp)
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = TaranColors.BlushPink
            ) {
                Text(
                    text = if (useRemoteApi) "Mitra • HTTPS" else "Mitra • Demo",
                    style = MaterialTheme.typography.labelMedium,
                    color = TaranColors.RosePink,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Greeting
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Halo, ${user.name}",
                style = MaterialTheme.typography.headlineSmall,
                color = TaranColors.Navy
            )
            Text(
                text = "Kelola verifikasi dan kesiapan praktik kunjungan rumah Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = TaranColors.TextSecondary
            )
        }

        // Partner visual status card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = TaranColors.SurfaceWhite,
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            shadowElevation = 2.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(TaranColors.BlushPink.copy(alpha = 0.5f), TaranColors.SurfaceWhite)
                            )
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Status Verifikasi Mitra",
                            style = MaterialTheme.typography.labelLarge,
                            color = TaranColors.TextSecondary
                        )
                        PartnerStatusBadge(status)
                    }
                    Image(
                        painter = painterResource(id = R.drawable.banner_partner_v2),
                        contentDescription = "Ilustrasi verifikasi mitra bidan",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(120.dp)
                            .clip(RoundedCornerShape(topEnd = 22.dp))
                    )
                }
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = verificationStatusExplanation(status),
                        style = MaterialTheme.typography.bodySmall,
                        color = TaranColors.Navy
                    )
                    if (status == "NEEDS_CORRECTION" && !p.reviewReason.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TaranColors.ErrorContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "Catatan peninjau:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TaranColors.ErrorRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(p.reviewReason, style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
                            }
                        }
                    }
                }
            }
        }

        // Onboarding checklist steps
        Text("Kelengkapan Akun & Verifikasi", style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)

        StepActionCard(
            done = p.hasProfessionalData,
            title = "1. Data profesi",
            subtitle = if (p.hasProfessionalData) "NIK (${p.nikMasked}), SIP, wilayah praktik terisi"
            else "NIK (16 digit), nomor SIP, masa berlaku, wilayah praktik",
            onClick = onOpenProfileForm,
            tag = "step_professional_data"
        )
        StepActionCard(
            done = p.missingDocuments.isEmpty(),
            title = "2. Dokumen verifikasi",
            subtitle = "$docsUploaded dari ${PARTNER_DOCUMENT_TYPES.size} dokumen terunggah (SIP, STR, KTP, Foto Wajah)",
            onClick = onOpenDocuments,
            tag = "step_documents"
        )
        StepActionCard(
            done = offerings.hasServices && offerings.hasAreas && offerings.hasSchedule,
            title = "3. Layanan, wilayah, dan jadwal",
            subtitle = if (lackingOfferings.isEmpty()) "Sudah diatur (${offerings.totalSlots} slot/minggu)"
            else "Belum diatur: ${lackingOfferings.joinToString(", ")}",
            onClick = onOpenOfferings,
            tag = "step_offerings"
        )

        if (p.editable) {
            if (submitError != null) {
                Text(submitError!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
            }
            TaranPrimaryPillButton(
                text = if (status == "DRAFT") "Ajukan verifikasi" else "Ajukan ulang",
                enabled = p.readyToSubmit,
                busy = submitting,
                onClick = {
                    scope.launch {
                        submitting = true
                        submitError = null
                        val res = onSubmitVerification()
                        submitting = false
                        res.onSuccess {
                            onMessage("Pengajuan verifikasi terkirim. Tim kami akan meninjau data Anda.")
                        }.onFailure { ex ->
                            val apiEx = ex as? ApiException
                            submitError = if (apiEx?.code == "INCOMPLETE_PROFILE" && apiEx.missing.isNotEmpty()) {
                                "Belum lengkap: ${formatMissingFields(apiEx.missing)}."
                            } else {
                                apiEx?.displayMessage ?: ex.message
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_verification_button")
            )
            if (!p.readyToSubmit) {
                Text(
                    "Lengkapi data profesi dan keempat dokumen verifikasi untuk dapat mengajukan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.TextSecondary
                )
            }
        }

        if (!useRemoteApi && status != "ACTIVE") {
            FilledTonalButton(
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = TaranColors.BlushPink,
                    contentColor = TaranColors.Navy
                ),
                onClick = {
                    scope.launch {
                        onSimulateActivate()
                        onMessage("[Simulasi Admin] Akun mitra diaktifkan. Anda sekarang dapat menerima tugas.")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("[Simulasi Admin] Aktifkan Akun Mitra")
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

private fun verificationStatusExplanation(status: String): String = when (status) {
    "DRAFT" -> "Lengkapi data profesi dan keempat dokumen verifikasi lalu ajukan peninjauan."
    "SUBMITTED" -> "Pengajuan diterima. Data dikunci sementara selama menunggu antrean peninjauan."
    "IN_REVIEW" -> "Tim verifikasi sedang memeriksa dokumen Anda. Data tidak dapat diubah sementara."
    "NEEDS_CORRECTION" -> "Ada data atau dokumen yang perlu diperbaiki. Periksa catatan peninjau dan ajukan ulang."
    "APPROVED" -> "Data disetujui, namun belum aktif. Hanya akun berstatus Aktif yang boleh menerima tawaran."
    "ACTIVE" -> "Akun Anda aktif dan dapat menerima tawaran kunjungan sesuai layanan serta jadwal."
    "REJECTED" -> "Pengajuan ditolak. Hubungi tim operasional TaranMidwife untuk informasi lebih lanjut."
    "EXPIRED" -> "Masa berlaku SIP Anda telah habis. Perbarui SIP dan dokumen lalu ajukan ulang."
    "SUSPENDED" -> "Akun ditangguhkan sementara. Hubungi tim operasional TaranMidwife."
    else -> "Status akun: $status"
}

private fun formatMissingFields(missing: List<String>): String {
    val map = mapOf(
        "nik" to "NIK",
        "sip_number" to "Nomor SIP",
        "sip_issuer" to "Penerbit SIP",
        "sip_expires_on" to "Masa berlaku SIP",
        "practice_area" to "Wilayah praktik"
    )
    return missing.joinToString(", ") { item ->
        if (item.startsWith("document:")) partnerDocumentLabel(item.removePrefix("document:"))
        else map[item] ?: item
    }
}

@Composable
private fun StepActionCard(
    done: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = TaranColors.SurfaceWhite,
        border = BorderStroke(1.dp, TaranColors.OutlineSoft),
        shadowElevation = 1.dp,
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (done) TaranColors.MintSoft else TaranColors.BlushPink),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (done) "Lengkap" else "Belum lengkap",
                    tint = if (done) TaranColors.Teal else TaranColors.RosePink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TaranColors.TextSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TaranColors.TextSecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnerOfferingsTab(
    services: List<ServiceItem>,
    areas: List<AreaItem>,
    initialOfferings: PartnerOfferings,
    onSaveOfferings: suspend (PartnerOfferings) -> Result<PartnerOfferings>,
    onSavedMessage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var accepting by remember(initialOfferings) { mutableStateOf(initialOfferings.acceptingRequests) }
    var serviceIds by remember(initialOfferings) { mutableStateOf(initialOfferings.serviceIds) }
    var areaIds by remember(initialOfferings) { mutableStateOf(initialOfferings.areaIds) }
    var availability by remember(initialOfferings) { mutableStateOf(initialOfferings.availability) }
    var latText by remember(initialOfferings) { mutableStateOf(initialOfferings.servicePoint?.lat?.toString() ?: "") }
    var lngText by remember(initialOfferings) { mutableStateOf(initialOfferings.servicePoint?.lng?.toString() ?: "") }
    var radiusText by remember(initialOfferings) { mutableStateOf(initialOfferings.servicePoint?.radiusKm?.toString() ?: "") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            val coords = readBestLastKnownLocation(context)
            if (coords != null) {
                latText = coords.first.toString()
                lngText = coords.second.toString()
                if (radiusText.isBlank()) radiusText = "10"
            } else {
                error = "Titik GPS perangkat belum tersedia; masukkan koordinat secara manual."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Jadwal & Layanan Mitra", style = MaterialTheme.typography.headlineSmall, color = TaranColors.Navy)

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TaranColors.SurfaceWhite,
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Terima permintaan baru", style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
                    Text(
                        "Matikan bila Anda sedang tidak bertugas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TaranColors.TextSecondary
                    )
                }
                Switch(
                    checked = accepting,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TaranColors.RosePink
                    ),
                    onCheckedChange = { accepting = it },
                    modifier = Modifier.testTag("partner_accepting_switch")
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TaranColors.SurfaceWhite,
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Layanan yang Anda berikan", style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                services.forEach { s ->
                    val checked = s.id in serviceIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                serviceIds = if (checked) serviceIds - s.id else serviceIds + s.id
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            colors = CheckboxDefaults.colors(checkedColor = TaranColors.RosePink),
                            onCheckedChange = { on ->
                                serviceIds = if (on) serviceIds + s.id else serviceIds - s.id
                            }
                        )
                        ServiceCategoryIcon(serviceName = s.name, size = 36.dp, iconSize = 18.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(s.name, style = MaterialTheme.typography.bodyMedium, color = TaranColors.Navy)
                            Text(Formatters.formatRupiah(s.priceAmount), style = MaterialTheme.typography.labelSmall, color = TaranColors.RosePink)
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TaranColors.SurfaceWhite,
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Wilayah layanan", style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                areas.forEach { a ->
                    val checked = a.id in areaIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = checked,
                            colors = CheckboxDefaults.colors(checkedColor = TaranColors.RosePink),
                            onCheckedChange = { on ->
                                areaIds = if (on) areaIds + a.id else areaIds - a.id
                            }
                        )
                        Text(a.name, style = MaterialTheme.typography.bodyMedium, color = TaranColors.Navy)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TaranColors.SurfaceWhite,
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Jadwal mingguan (jam mulai WIB)", style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                Formatters.PARTNER_WEEKDAYS.forEach { day ->
                    val hours = availability[day.weekday].orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(day.name, style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Formatters.PARTNER_SLOT_HOURS.forEach { h ->
                                val selected = h in hours
                                FilterChip(
                                    selected = selected,
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TaranColors.BlushPink,
                                        selectedLabelColor = TaranColors.RosePink
                                    ),
                                    onClick = {
                                        val nextMap = availability.toMutableMap()
                                        val nextSet = hours.toMutableSet()
                                        if (selected) nextSet.remove(h) else nextSet.add(h)
                                        if (nextSet.isEmpty()) nextMap.remove(day.weekday) else nextMap[day.weekday] = nextSet
                                        availability = nextMap
                                    },
                                    label = { Text("${h.toString().padStart(2, '0')}:00") }
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TaranColors.SurfaceWhite,
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Titik layanan perkiraan & radius", style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                Text(
                    "Gunakan titik perkiraan (mis. pusat kelurahan/kecamatan), bukan alamat rumah pribadi. Kosongkan semua bila tidak dibatasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Lintang") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Bujur") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = radiusText,
                        onValueChange = { radiusText = it },
                        label = { Text("Radius (1–100 km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                        onClick = {
                            if (hasLocationPermission(context)) {
                                val coords = readBestLastKnownLocation(context)
                                if (coords != null) {
                                    latText = coords.first.toString()
                                    lngText = coords.second.toString()
                                    if (radiusText.isBlank()) radiusText = "10"
                                }
                            } else {
                                gpsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = "Isi dari GPS", tint = TaranColors.RosePink)
                    }
                }
            }
        }

        if (error != null) {
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
        }

        TaranPrimaryPillButton(
            text = "Simpan pengaturan",
            busy = saving,
            onClick = {
                error = null
                val latS = latText.trim()
                val lngS = lngText.trim()
                val radS = radiusText.trim()
                val servicePoint = if (latS.isEmpty() && lngS.isEmpty() && radS.isEmpty()) {
                    null
                } else {
                    val la = latS.replace(',', '.').toDoubleOrNull()
                    val ln = lngS.replace(',', '.').toDoubleOrNull()
                    val rd = radS.toIntOrNull()
                    if (la == null || ln == null || rd == null) {
                        error = "Isi lintang, bujur, dan radius dengan angka, atau kosongkan semua."
                        return@TaranPrimaryPillButton
                    }
                    if (la < -90.0 || la > 90.0) {
                        error = "Lintang harus antara -90 dan 90."
                        return@TaranPrimaryPillButton
                    }
                    if (ln < -180.0 || ln > 180.0) {
                        error = "Bujur harus antara -180 dan 180."
                        return@TaranPrimaryPillButton
                    }
                    if (rd < 1 || rd > 100) {
                        error = "Radius harus 1–100 km."
                        return@TaranPrimaryPillButton
                    }
                    ServicePoint(la, ln, rd)
                }

                scope.launch {
                    saving = true
                    val next = PartnerOfferings(
                        acceptingRequests = accepting,
                        serviceIds = serviceIds,
                        areaIds = areaIds,
                        availability = availability,
                        servicePoint = servicePoint
                    )
                    val res = onSaveOfferings(next)
                    saving = false
                    res.onSuccess { onSavedMessage() }
                        .onFailure { ex ->
                            error = (ex as? ApiException)?.displayMessage ?: ex.message
                        }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_offerings_button")
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartnerTasksTab(
    user: UserInfo,
    bookings: List<BookingItem>,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onGoToVerification: () -> Unit,
    onAction: suspend (String, String) -> Result<BookingItem>,
    onCreateComplaint: suspend (String, String, String) -> Result<Pair<ComplaintItem, String?>>
) {
    val active = isPartnerActive(user.verificationStatus)
    var selectedTask by remember { mutableStateOf<BookingItem?>(null) }
    var complaintTarget by remember { mutableStateOf<BookingItem?>(null) }

    if (loading && bookings.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TaranColors.RosePink)
        }
        return
    }
    if (error != null && bookings.isEmpty()) {
        RetryStateView(message = error, onRetry = onRefresh)
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tugas & Tawaran Kunjungan", style = MaterialTheme.typography.headlineSmall, color = TaranColors.Navy)
                TextButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = TaranColors.RosePink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Muat ulang", color = TaranColors.RosePink)
                }
            }
        }

        if (!active) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TaranColors.ErrorContainer,
                    border = BorderStroke(1.dp, TaranColors.MutedRose)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Akun mitra Anda belum aktif (${partnerStatusLabel(user.verificationStatus)}). Anda belum dapat menerima atau memulai kunjungan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.Navy
                        )
                        OutlinedButton(
                            onClick = onGoToVerification,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, TaranColors.RosePink)
                        ) {
                            Text("Lengkapi & cek status akun", color = TaranColors.Navy)
                        }
                    }
                }
            }
        }

        if (bookings.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Belum ada tugas",
                    subtitle = "Tawaran dan tugas kunjungan yang diberikan kepada Anda akan muncul di sini."
                )
            }
        } else {
            items(bookings, key = { it.id }) { b ->
                Surface(
                    onClick = { selectedTask = b },
                    shape = RoundedCornerShape(20.dp),
                    color = TaranColors.SurfaceWhite,
                    border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("partner_task_card_${b.code}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ServiceCategoryIcon(serviceName = b.service ?: "Layanan", size = 46.dp, iconSize = 22.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(b.service ?: "Layanan", style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                                Text(b.code, style = MaterialTheme.typography.labelMedium, color = TaranColors.TextSecondary)
                            }
                            Text(
                                text = Formatters.formatWib(b.scheduledStartIso),
                                style = MaterialTheme.typography.bodySmall,
                                color = TaranColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(b.status)
                                if (b.distanceKm != null) {
                                    Text(
                                        text = "Jarak ~${b.distanceKm} km",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TaranColors.RosePink
                                    )
                                }
                            }
                            if (b.status == "OFFERED" && !b.offerExpiresAtIso.isNullOrBlank()) {
                                OfferCountdownChip(expiresAtIso = b.offerExpiresAtIso)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (selectedTask != null) {
        val current = bookings.firstOrNull { it.id == selectedTask!!.id } ?: selectedTask!!
        ModalBottomSheet(
            onDismissRequest = { selectedTask = null },
            containerColor = TaranColors.SurfaceWhite
        ) {
            PartnerTaskDetailSheet(
                booking = current,
                active = active,
                onAction = { path ->
                    val res = onAction(current.id, path)
                    if (res.isSuccess) selectedTask = null
                    res
                },
                onOpenComplaint = {
                    val target = current
                    selectedTask = null
                    complaintTarget = target
                }
            )
        }
    }

    if (complaintTarget != null) {
        CreateComplaintDialog(
            bookingId = complaintTarget!!.id,
            bookingCode = complaintTarget!!.code,
            onDismiss = { complaintTarget = null },
            onSubmit = onCreateComplaint
        )
    }
}

@Composable
private fun OfferCountdownChip(expiresAtIso: String) {
    var remainingSeconds by remember(expiresAtIso) { mutableLongStateOf(0L) }

    LaunchedEffect(expiresAtIso) {
        while (true) {
            val exp = runCatching { Instant.parse(expiresAtIso) }.getOrNull()
            remainingSeconds = if (exp != null) {
                Duration.between(Instant.now(), exp).seconds.coerceAtLeast(0L)
            } else 0L
            if (remainingSeconds <= 0L) break
            delay(1000L)
        }
    }

    val mm = (remainingSeconds / 60).toString().padStart(2, '0')
    val ss = (remainingSeconds % 60).toString().padStart(2, '0')
    Surface(
        shape = RoundedCornerShape(50),
        color = if (remainingSeconds > 0) TaranColors.GoldSoft else TaranColors.ErrorContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = "Batas waktu tawaran",
                tint = if (remainingSeconds > 0) Color(0xFF7D5D1C) else TaranColors.ErrorRed,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (remainingSeconds > 0) "Sisa waktu tawaran: $mm:$ss" else "Tawaran kedaluwarsa",
                style = MaterialTheme.typography.labelSmall,
                color = if (remainingSeconds > 0) Color(0xFF7D5D1C) else TaranColors.ErrorRed,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun PartnerTaskDetailSheet(
    booking: BookingItem,
    active: Boolean,
    onAction: suspend (String) -> Result<BookingItem>,
    onOpenComplaint: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDecline by remember { mutableStateOf(false) }
    val actions = partnerActionsFor(booking.status)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceCategoryIcon(serviceName = booking.service ?: "Layanan", size = 44.dp, iconSize = 22.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(booking.service ?: "Layanan", style = MaterialTheme.typography.titleLarge, color = TaranColors.Navy)
                StatusBadge(booking.status)
            }
        }
        if (booking.status == "OFFERED" && !booking.offerExpiresAtIso.isNullOrBlank()) {
            OfferCountdownChip(booking.offerExpiresAtIso)
        }

        HorizontalDivider(color = TaranColors.OutlineSoft)
        Text("Kode: ${booking.code}", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
        Text("Jadwal: ${Formatters.formatWib(booking.scheduledStartIso)}", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
        if (!booking.area.isNullOrBlank()) Text("Wilayah: ${booking.area}", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
        if (booking.distanceKm != null) Text("Perkiraan jarak: ${booking.distanceKm} km", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
        Text("Biaya layanan: ${Formatters.formatRupiah(booking.priceAmount)}", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)

        if (!booking.addressLine.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(14.dp), color = TaranColors.BlushPink.copy(alpha = 0.6f)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Kontak & Alamat Pasien", style = MaterialTheme.typography.labelLarge, color = TaranColors.Navy)
                    Text("Alamat: ${booking.addressLine}", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
                    if (!booking.landmark.isNullOrBlank()) Text("Patokan: ${booking.landmark}", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
                    if (!booking.contactPhone.isNullOrBlank()) Text("Telepon: ${booking.contactPhone}", style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
                }
            }
        } else if (booking.status == "OFFERED") {
            Text(
                "Alamat dan nomor telepon pasien baru dibuka setelah Anda menerima tugas.",
                style = MaterialTheme.typography.bodySmall,
                color = TaranColors.TextSecondary
            )
        }

        if (error != null) {
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
        }

        actions.forEach { act ->
            if (act == PartnerAction.DECLINE) {
                OutlinedButton(
                    enabled = !busy,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TaranColors.ErrorRed.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TaranColors.ErrorRed),
                    onClick = { confirmDecline = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("partner_action_decline")
                ) {
                    Text(act.label)
                }
            } else {
                TaranPrimaryPillButton(
                    text = act.label,
                    enabled = !act.needsActive || active,
                    busy = busy,
                    onClick = {
                        scope.launch {
                            busy = true
                            error = null
                            val res = onAction(act.path)
                            busy = false
                            res.onFailure { ex ->
                                error = (ex as? ApiException)?.displayMessage ?: ex.message
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_action_${act.path}")
                )
            }
        }

        OutlinedButton(
            onClick = onOpenComplaint,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Outlined.ReportProblem, contentDescription = null, tint = TaranColors.Navy, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Buat pengaduan", color = TaranColors.Navy)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (confirmDecline) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmDecline = false },
            containerColor = TaranColors.SurfaceWhite,
            title = { Text("Tolak tugas ini?", color = TaranColors.Navy) },
            text = { Text("Pesanan akan ditawarkan ke bidan lain yang tersedia.", color = TaranColors.TextSecondary) },
            confirmButton = {
                Button(
                    enabled = !busy,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = TaranColors.ErrorRed),
                    onClick = {
                        scope.launch {
                            busy = true
                            error = null
                            val res = onAction(PartnerAction.DECLINE.path)
                            busy = false
                            confirmDecline = false
                            res.onFailure { ex ->
                                error = (ex as? ApiException)?.displayMessage ?: ex.message
                            }
                        }
                    }
                ) { Text("Tolak") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { confirmDecline = false }) { Text("Kembali", color = TaranColors.Navy) }
            }
        )
    }
}

@Composable
private fun PartnerEarningsTab() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = TaranColors.SurfaceWhite,
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(TaranColors.BlushPink),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = "Pendapatan belum aktif",
                        tint = TaranColors.RosePink,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "Pendapatan Belum Diaktifkan",
                    style = MaterialTheme.typography.titleLarge,
                    color = TaranColors.Navy,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.earnings_inactive),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TaranColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PartnerProfileTab(
    user: UserInfo,
    useRemoteApi: Boolean,
    complaintsCount: Int,
    onOpenOnboarding: () -> Unit,
    onOpenOfferings: () -> Unit,
    onOpenComplaints: () -> Unit,
    onDeleteAccount: suspend (String) -> Result<Unit>,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var showPrivacy by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profil Mitra Bidan", style = MaterialTheme.typography.headlineSmall, color = TaranColors.Navy)

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = TaranColors.SurfaceWhite),
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = TaranColors.BlushPink,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = TaranColors.RosePink, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(user.name, style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = TaranColors.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PartnerStatusBadge(user.verificationStatus)
                        Text(
                            text = if (useRemoteApi) "HTTPS" else "Demo",
                            style = MaterialTheme.typography.labelSmall,
                            color = TaranColors.TextSecondary
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = TaranColors.SurfaceWhite),
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column {
                ProfileActionRow(
                    icon = Icons.Outlined.Home,
                    title = "Kelengkapan & verifikasi mitra",
                    subtitle = "Data profesi, 4 dokumen, ajukan verifikasi",
                    onClick = onOpenOnboarding
                )
                HorizontalDivider(color = TaranColors.OutlineSoft)
                ProfileActionRow(
                    icon = Icons.Outlined.EventAvailable,
                    title = "Layanan, wilayah, dan jadwal",
                    subtitle = "Atur jadwal mingguan dan titik layanan",
                    onClick = onOpenOfferings
                )
                HorizontalDivider(color = TaranColors.OutlineSoft)
                ProfileActionRow(
                    icon = Icons.Outlined.Feedback,
                    title = "Riwayat pengaduan",
                    subtitle = "$complaintsCount pengaduan tercatat",
                    onClick = onOpenComplaints
                )
                HorizontalDivider(color = TaranColors.OutlineSoft)
                ProfileActionRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = "Kebijakan Privasi",
                    subtitle = "Ringkasan privasi dokumen & data mitra",
                    onClick = { showPrivacy = true }
                )
                HorizontalDivider(color = TaranColors.OutlineSoft)
                ProfileActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Hapus akun",
                    subtitle = "Ditolak bila masih ada pesanan aktif",
                    onClick = { showDelete = true }
                )
                HorizontalDivider(color = TaranColors.OutlineSoft)
                ProfileActionRow(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    title = "Permintaan hapus akun lewat web",
                    subtitle = BuildConfig.DELETION_URL,
                    onClick = { openExternalUrl(context, BuildConfig.DELETION_URL) }
                )
            }
        }

        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("partner_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = TaranColors.Navy, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Keluar", color = TaranColors.Navy)
        }
    }

    if (showPrivacy) {
        PrivacyPolicyDialog(context = context, onDismiss = { showPrivacy = false })
    }
    if (showDelete) {
        DeleteAccountDialog(
            onDismiss = { showDelete = false },
            onConfirmDelete = onDeleteAccount
        )
    }
}
