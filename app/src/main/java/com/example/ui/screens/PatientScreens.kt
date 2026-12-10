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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ApiException
import com.example.data.model.BookingItem
import com.example.data.model.CANCELLABLE_BOOKING_STATUSES
import com.example.data.model.ComplaintItem
import com.example.data.model.CoverageResult
import com.example.data.model.Formatters
import com.example.data.model.ServiceItem
import com.example.data.model.UserInfo
import com.example.data.model.bookingStatusInfo
import com.example.data.repository.TaranRepository
import com.example.ui.components.ComplaintsListScreen
import com.example.ui.components.CreateComplaintDialog
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.EmergencyNoteCard
import com.example.ui.components.EmptyStateView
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
import kotlinx.coroutines.launch

private data class NavTabSpec(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientShell(
    user: UserInfo,
    viewModel: TaranViewModel
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var selectedServiceForBooking by remember { mutableStateOf<ServiceItem?>(null) }
    var showComplaints by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val services by viewModel.services.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val catalogLoading by viewModel.catalogLoading.collectAsStateWithLifecycle()
    val catalogError by viewModel.catalogError.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val bookingsLoading by viewModel.bookingsLoading.collectAsStateWithLifecycle()
    val bookingsError by viewModel.bookingsError.collectAsStateWithLifecycle()
    val complaints by viewModel.complaints.collectAsStateWithLifecycle()
    val coverage by viewModel.coverageResult.collectAsStateWithLifecycle()
    val useRemoteApi by viewModel.useRemoteApi.collectAsStateWithLifecycle()

    if (selectedServiceForBooking != null) {
        BackHandler { selectedServiceForBooking = null }
        BookingFormScreen(
            service = selectedServiceForBooking!!,
            areas = areas,
            onBack = { selectedServiceForBooking = null },
            onBooked = {
                selectedServiceForBooking = null
                tabIndex = 2
                viewModel.loadBookings()
                scope.launch {
                    snackbarHostState.showSnackbar("Permintaan diterima. Jadwal belum final sampai dikonfirmasi.")
                }
            },
            onSubmitBooking = { key, svcId, areaId, iso, addr, landmark, phone, lat, lng ->
                viewModel.createBooking(key, svcId, areaId, iso, addr, landmark, phone, lat, lng)
            }
        )
        return
    }

    if (showComplaints) {
        BackHandler { showComplaints = false }
        ComplaintsListScreen(
            complaints = complaints,
            onBack = { showComplaints = false }
        )
        return
    }

    val navItems = remember {
        listOf(
            NavTabSpec("Beranda", Icons.Filled.Home, Icons.Outlined.Home, "patient_nav_home"),
            NavTabSpec("Layanan", Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices, "patient_nav_services"),
            NavTabSpec("Pesanan", Icons.Filled.Assignment, Icons.Outlined.Assignment, "patient_nav_orders"),
            NavTabSpec("Profil", Icons.Filled.Person, Icons.Outlined.Person, "patient_nav_profile")
        )
    }

    val activeBookingsCount = bookings.count {
        it.status in setOf("REQUESTED", "NEEDS_INFO", "WAITING_MIDWIFE", "OFFERED", "CONFIRMED", "IN_PROGRESS")
    }

    TaranAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                TaranBottomNavigationBar(
                    items = navItems,
                    selectedIndex = tabIndex,
                    onSelect = { idx ->
                        tabIndex = idx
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
                    0 -> PatientHomeTab(
                        user = user,
                        services = services,
                        loading = catalogLoading,
                        error = catalogError,
                        coverage = coverage,
                        activeBookingsCount = activeBookingsCount,
                        useRemoteApi = useRemoteApi,
                        onRetry = { viewModel.loadCatalog() },
                        onCheckCoverage = { lat, lng -> viewModel.checkCoverage(lat, lng) },
                        onOpenServicesTab = { tabIndex = 1 },
                        onOpenNotifications = {
                            viewModel.loadBookings()
                            showNotificationsSheet = true
                        },
                        onSelectService = { selectedServiceForBooking = it }
                    )
                    1 -> PatientServicesTab(
                        services = services,
                        loading = catalogLoading,
                        error = catalogError,
                        onRetry = { viewModel.loadCatalog() },
                        onSelectService = { selectedServiceForBooking = it }
                    )
                    2 -> PatientOrdersTab(
                        bookings = bookings,
                        loading = bookingsLoading,
                        error = bookingsError,
                        useRemoteApi = useRemoteApi,
                        onRefresh = { viewModel.loadBookings() },
                        onCancelBooking = { id, reason -> viewModel.cancelBooking(id, reason) },
                        onSimulateOffer = { id -> viewModel.simulateOfferToDemoPartner(id) },
                        onCreateComplaint = { bId, cat, desc -> viewModel.createComplaint(bId, cat, desc) }
                    )
                    3 -> PatientProfileTab(
                        user = user,
                        useRemoteApi = useRemoteApi,
                        complaintsCount = complaints.size,
                        onOpenComplaints = { viewModel.loadComplaints(); showComplaints = true },
                        onDeleteAccount = { pwd -> viewModel.deleteAccount(pwd) },
                        onLogout = { viewModel.logout() }
                    )
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = TaranColors.SurfaceWhite
        ) {
            PatientNotificationsSheetContent(
                bookings = bookings,
                complaints = complaints,
                onOpenOrders = {
                    showNotificationsSheet = false
                    tabIndex = 2
                    viewModel.loadBookings()
                }
            )
        }
    }
}

@Composable
private fun TaranBottomNavigationBar(
    items: List<NavTabSpec>,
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
                        modifier = Modifier.size(24.dp)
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
                            .width(24.dp)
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
private fun PatientHomeTab(
    user: UserInfo,
    services: List<ServiceItem>,
    loading: Boolean,
    error: String?,
    coverage: CoverageResult?,
    activeBookingsCount: Int,
    useRemoteApi: Boolean,
    onRetry: () -> Unit,
    onCheckCoverage: suspend (Double, Double) -> Result<CoverageResult>,
    onOpenServicesTab: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSelectService: (ServiceItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showRationale by remember { mutableStateOf(false) }
    var coverageBusy by remember { mutableStateOf(false) }
    var coverageError by remember { mutableStateOf<String?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        scope.launch {
            coverageBusy = true
            coverageError = null
            val coords = if (granted) readBestLastKnownLocation(context) else null
            val (lat, lng) = coords ?: (TaranRepository.PILOT_CENTER_LAT to TaranRepository.PILOT_CENTER_LNG)
            if (coords == null) {
                coverageError = if (granted) {
                    "GPS perangkat tidak mengembalikan titik lokasi; memeriksa titik pusat area uji coba Batu Bara."
                } else {
                    "Izin lokasi ditolak; memeriksa jangkauan area uji coba Kabupaten Batu Bara tanpa GPS."
                }
            }
            onCheckCoverage(lat, lng).onFailure { ex ->
                coverageError = (ex as? ApiException)?.displayMessage ?: ex.message
            }
            coverageBusy = false
        }
    }

    if (loading && services.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TaranColors.RosePink)
        }
        return
    }
    if (error != null && services.isEmpty()) {
        RetryStateView(message = error, onRetry = onRetry)
        return
    }

    val firstName = remember(user.name) {
        user.name.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Bunda" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Layered Beranda Header + Greeting + Top-Right Pregnant Woman Hero Art matching Image 2
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hero_pregnant_clean),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .width(168.dp)
                        .height(178.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_taran_midwife),
                            contentDescription = "TaranMidwife Home Visit Midwife Service",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(40.dp)
                        )
                        Surface(
                            onClick = onOpenNotifications,
                            shape = CircleShape,
                            color = TaranColors.SurfaceWhite,
                            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                            shadowElevation = 2.dp,
                            modifier = Modifier.testTag("notifications_bell_button")
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifikasi status pesanan",
                                    tint = TaranColors.Navy,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (activeBookingsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 9.dp, end = 10.dp)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(TaranColors.RosePink)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier.padding(end = 136.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Halo, $firstName",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TaranColors.Navy
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = TaranColors.RosePink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Selamat datang di TaranMidwife\nLayanan kebidanan untuk Anda dan si Kecil",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TaranColors.Navy.copy(alpha = 0.85f)
                        )
                        Text(
                            text = if (useRemoteApi) "Terhubung ke server HTTPS" else "[DATA SINTETIS] Mode Demo Lokal",
                            style = MaterialTheme.typography.labelSmall,
                            color = TaranColors.RosePink
                        )
                    }
                }
            }
        }

        // Rose Pink Gradient CTA Card ("Cari Layanan Kebidanan") matching Image 2
        item {
            Surface(
                onClick = onOpenServicesTab,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 3.dp,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_services_banner")
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(TaranColors.RosePink, TaranColors.RosePinkLight)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = TaranColors.RosePink,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cari Layanan Kebidanan",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Pilih layanan yang Anda butuhkan",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Lihat semua layanan",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 3 + 2 Category Quick Grid Card matching Image 2
        if (services.isNotEmpty()) {
            item {
                val topRow = services.take(3)
                val bottomRow = services.drop(3).take(2)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TaranColors.SurfaceWhite,
                    border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            topRow.forEach { svc ->
                                QuickServiceGridItem(
                                    service = svc,
                                    onClick = { onSelectService(svc) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (bottomRow.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Spacer(modifier = Modifier.weight(0.5f))
                                bottomRow.forEach { svc ->
                                    QuickServiceGridItem(
                                        service = svc,
                                        onClick = { onSelectService(svc) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.weight(0.5f))
                            }
                        }
                    }
                }
            }
        }

        // Editorial Midwife Home Visit Banner matching Image 2
        item {
            Surface(
                onClick = onOpenServicesTab,
                shape = RoundedCornerShape(22.dp),
                color = TaranColors.SurfaceWhite,
                border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(TaranColors.BlushPink.copy(alpha = 0.65f), TaranColors.SurfaceWhite)
                            )
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Pendampingan",
                            style = MaterialTheme.typography.titleSmall,
                            color = TaranColors.RosePink
                        )
                        Text(
                            text = "Ibu dan Bayi",
                            style = MaterialTheme.typography.titleLarge,
                            color = TaranColors.Navy
                        )
                        Text(
                            text = "oleh Bidan Profesional",
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.Navy
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(TaranColors.RosePink),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Jelajahi layanan",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.banner_midwife_v2),
                        contentDescription = "Pendampingan ibu dan bayi oleh bidan profesional",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1.0f)
                            .height(142.dp)
                            .clip(RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp))
                    )
                }
            }
        }

        // 4 Trust Pillars Strip with subtle vertical dividers matching bottom of Image 2
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TaranColors.SurfaceWhite,
                border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TrustBadgeColumn(
                        icon = Icons.Outlined.Home,
                        tint = TaranColors.RosePink,
                        label = "Home Visit\nService",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(TaranColors.OutlineSoft)
                    )
                    TrustBadgeColumn(
                        icon = Icons.Outlined.VerifiedUser,
                        tint = TaranColors.TechnologyBlue,
                        label = "Bidan\nProfesional",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(TaranColors.OutlineSoft)
                    )
                    TrustBadgeColumn(
                        icon = Icons.Outlined.Lock,
                        tint = TaranColors.RosePink,
                        label = "Aman &\nTerpercaya",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(TaranColors.OutlineSoft)
                    )
                    TrustBadgeColumn(
                        icon = Icons.Outlined.FavoriteBorder,
                        tint = TaranColors.LavenderAccent,
                        label = "Mudah &\nPraktis",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Mandatory safety disclaimer
        item { EmergencyNoteCard() }

        // Foreground Coverage check card (Kabupaten Batu Bara)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TaranColors.SurfaceWhite,
                border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(TaranColors.MintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = TaranColors.Teal)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Cek Jangkauan Layanan",
                            style = MaterialTheme.typography.titleMedium,
                            color = TaranColors.Navy
                        )
                    }
                    Text(
                        text = "Periksa apakah lokasi Anda berada dalam wilayah uji coba (${TaranRepository.PILOT_NAME}). Lokasi hanya dibaca saat Anda menekan tombol.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TaranColors.TextSecondary
                    )
                    if (coverage != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (coverage.serviceable) TaranColors.MintSoft else TaranColors.GoldSoft
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (coverage.inPilotArea) {
                                        "Di dalam area uji coba: ${coverage.pilotName}"
                                    } else {
                                        "Di luar area uji coba: ${coverage.pilotName}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TaranColors.Navy
                                )
                                Text(
                                    text = if (coverage.inPilotArea) {
                                        "Jumlah bidan aktif terdekat: ${coverage.partnersNearby} mitra (identitas dirahasiakan)."
                                    } else {
                                        "Layanan belum menjangkau titik lokasi ini."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TaranColors.Navy
                                )
                            }
                        }
                    }
                    if (coverageError != null) {
                        Text(
                            text = coverageError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.TextSecondary
                        )
                    }
                    FilledTonalButton(
                        enabled = !coverageBusy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = TaranColors.BlushPink,
                            contentColor = TaranColors.Navy
                        ),
                        onClick = {
                            if (hasLocationPermission(context)) {
                                scope.launch {
                                    coverageBusy = true
                                    coverageError = null
                                    val coords = readBestLastKnownLocation(context)
                                    val (lat, lng) = coords ?: (TaranRepository.PILOT_CENTER_LAT to TaranRepository.PILOT_CENTER_LNG)
                                    if (coords == null) {
                                        coverageError = "Titik GPS perangkat belum tersedia; memakai titik pusat area uji coba."
                                    }
                                    onCheckCoverage(lat, lng).onFailure { ex ->
                                        coverageError = (ex as? ApiException)?.displayMessage ?: ex.message
                                    }
                                    coverageBusy = false
                                }
                            } else {
                                showRationale = true
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("check_coverage_button")
                    ) {
                        if (coverageBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TaranColors.RosePink)
                        } else {
                            Icon(Icons.Outlined.MyLocation, contentDescription = null, tint = TaranColors.RosePink, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cek jangkauan")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            containerColor = TaranColors.SurfaceWhite,
            title = { Text("Izin Lokasi Diperlukan", color = TaranColors.Navy) },
            text = {
                Text(
                    "Lokasi hanya digunakan saat ini (foreground) untuk memeriksa apakah titik Anda termasuk dalam area layanan uji coba Kabupaten Batu Bara. Lokasi tidak dilacak di latar belakang.",
                    color = TaranColors.Navy
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = TaranColors.RosePink),
                    onClick = {
                        showRationale = false
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) {
                    Text("Izinkan lokasi")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRationale = false
                        scope.launch {
                            coverageBusy = true
                            onCheckCoverage(TaranRepository.PILOT_CENTER_LAT, TaranRepository.PILOT_CENTER_LNG)
                            coverageError = "Memeriksa jangkauan area uji coba tanpa GPS."
                            coverageBusy = false
                        }
                    }
                ) {
                    Text("Lanjut tanpa GPS", color = TaranColors.Navy)
                }
            }
        )
    }
}

@Composable
private fun QuickServiceGridItem(
    service: ServiceItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("quick_service_${service.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ServiceCategoryIcon(
            serviceName = service.name,
            size = 54.dp,
            iconSize = 26.dp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = service.name,
            style = MaterialTheme.typography.labelMedium,
            color = TaranColors.Navy,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrustBadgeColumn(
    icon: ImageVector,
    tint: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TaranColors.Navy,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PatientServicesTab(
    services: List<ServiceItem>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onSelectService: (ServiceItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(services, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) services
        else services.filter {
            it.name.lowercase().contains(q) || (it.description?.lowercase()?.contains(q) == true)
        }
    }

    if (loading && services.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TaranColors.RosePink)
        }
        return
    }
    if (error != null && services.isEmpty()) {
        RetryStateView(message = error, onRetry = onRetry)
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Layanan Kebidanan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TaranColors.Navy
                )
                Text(
                    text = "Pilih layanan kunjungan bidan profesional ke rumah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.TextSecondary
                )
            }
        }

        // Rounded white search bar matching Image 1
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari layanan...", color = TaranColors.TextSecondary) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = TaranColors.TextSecondary)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Bersihkan pencarian", tint = TaranColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TaranColors.SurfaceWhite,
                    unfocusedContainerColor = TaranColors.SurfaceWhite,
                    focusedBorderColor = TaranColors.RosePink,
                    unfocusedBorderColor = TaranColors.OutlineSoft
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("services_search_input")
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Layanan tidak ditemukan",
                    subtitle = "Coba kata kunci lain atau bersihkan kolom pencarian."
                )
            }
        } else {
            items(filtered, key = { it.id }) { service ->
                Surface(
                    onClick = { onSelectService(service) },
                    shape = RoundedCornerShape(20.dp),
                    color = TaranColors.SurfaceWhite,
                    border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("book_service_${service.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ServiceCategoryIcon(
                            serviceName = service.name,
                            size = 54.dp,
                            iconSize = 26.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = service.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TaranColors.Navy
                            )
                            if (!service.description.isNullOrBlank()) {
                                Text(
                                    text = service.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TaranColors.TextSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = TaranColors.BlushPink.copy(alpha = 0.75f)
                                ) {
                                    Text(
                                        text = Formatters.formatRupiah(service.priceAmount),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TaranColors.RosePink,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (!service.limitations.isNullOrBlank()) {
                                Text(
                                    text = "Batas: ${service.limitations}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TaranColors.TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Pesan ${service.name}",
                            tint = TaranColors.TextSecondary
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatientOrdersTab(
    bookings: List<BookingItem>,
    loading: Boolean,
    error: String?,
    useRemoteApi: Boolean,
    onRefresh: () -> Unit,
    onCancelBooking: suspend (String, String?) -> Result<Unit>,
    onSimulateOffer: suspend (String) -> Result<Unit>,
    onCreateComplaint: suspend (String, String, String) -> Result<Pair<ComplaintItem, String?>>
) {
    var selectedBooking by remember { mutableStateOf<BookingItem?>(null) }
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
                Text("Daftar Pesanan", style = MaterialTheme.typography.headlineSmall, color = TaranColors.Navy)
                TextButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_orders_button")) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = TaranColors.RosePink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Muat ulang", color = TaranColors.RosePink)
                }
            }
        }

        if (bookings.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Belum ada pesanan",
                    subtitle = "Pilih layanan di tab Beranda atau Layanan untuk memesan kunjungan bidan."
                )
            }
        } else {
            items(bookings, key = { it.id }) { b ->
                Surface(
                    onClick = { selectedBooking = b },
                    shape = RoundedCornerShape(20.dp),
                    color = TaranColors.SurfaceWhite,
                    border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("order_card_${b.code}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ServiceCategoryIcon(
                            serviceName = b.service ?: "Layanan",
                            size = 46.dp,
                            iconSize = 22.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = b.service ?: "Layanan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TaranColors.Navy,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = b.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TaranColors.TextSecondary
                                )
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
                                Text(
                                    text = Formatters.formatRupiah(b.priceAmount),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TaranColors.Navy
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (selectedBooking != null) {
        val current = bookings.firstOrNull { it.id == selectedBooking!!.id } ?: selectedBooking!!
        ModalBottomSheet(
            onDismissRequest = { selectedBooking = null },
            containerColor = TaranColors.SurfaceWhite
        ) {
            PatientBookingDetailContent(
                booking = current,
                useRemoteApi = useRemoteApi,
                onCancel = { reason ->
                    val res = onCancelBooking(current.id, reason)
                    if (res.isSuccess) selectedBooking = null
                    res
                },
                onSimulateOffer = {
                    onSimulateOffer(current.id)
                },
                onOpenComplaint = {
                    val target = current
                    selectedBooking = null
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
private fun PatientNotificationsSheetContent(
    bookings: List<BookingItem>,
    complaints: List<ComplaintItem>,
    onOpenOrders: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Pembaruan Status & Notifikasi", style = MaterialTheme.typography.titleLarge, color = TaranColors.Navy)
        if (bookings.isEmpty() && complaints.isEmpty()) {
            EmptyStateView(
                title = "Belum ada pembaruan",
                subtitle = "Pembaruan status pesanan dan pengaduan Anda akan muncul di sini."
            )
        } else {
            bookings.take(6).forEach { b ->
                val info = bookingStatusInfo(b.status)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TaranColors.IvoryWhite,
                    border = BorderStroke(1.dp, TaranColors.OutlineSoft)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ServiceCategoryIcon(serviceName = b.service ?: "Layanan", size = 40.dp, iconSize = 20.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${b.service ?: "Layanan"} (${b.code})", style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
                            Text("Status: ${info.label}", style = MaterialTheme.typography.bodySmall, color = TaranColors.RosePink)
                            Text(Formatters.formatWib(b.scheduledStartIso), style = MaterialTheme.typography.labelSmall, color = TaranColors.TextSecondary)
                        }
                    }
                }
            }
            if (complaints.isNotEmpty()) {
                Text(
                    text = "${complaints.size} pengaduan tercatat pada akun Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.TextSecondary
                )
            }
            TaranPrimaryPillButton(
                text = "Buka Daftar Pesanan",
                onClick = onOpenOrders,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PatientBookingDetailContent(
    booking: BookingItem,
    useRemoteApi: Boolean,
    onCancel: suspend (String?) -> Result<Unit>,
    onSimulateOffer: suspend () -> Result<Unit>,
    onOpenComplaint: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showCancelDialog by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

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
        EmergencyNoteCard()

        HorizontalDivider(color = TaranColors.OutlineSoft)
        DetailRow("Kode pesanan", booking.code)
        DetailRow("Jadwal (WIB)", Formatters.formatWib(booking.scheduledStartIso))
        if (!booking.area.isNullOrBlank()) DetailRow("Wilayah", booking.area)
        DetailRow("Biaya", Formatters.formatRupiah(booking.priceAmount))
        if (!booking.addressLine.isNullOrBlank()) DetailRow("Alamat", booking.addressLine)
        if (!booking.landmark.isNullOrBlank()) DetailRow("Patokan", booking.landmark)
        if (!booking.contactPhone.isNullOrBlank()) DetailRow("Telepon", booking.contactPhone)

        if (booking.history.isNotEmpty()) {
            HorizontalDivider(color = TaranColors.OutlineSoft)
            Text("Riwayat Status", style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
            booking.history.forEach { ev ->
                val info = bookingStatusInfo(ev.status)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(info.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = TaranColors.Navy)
                        if (!ev.note.isNullOrBlank()) {
                            Text(ev.note, style = MaterialTheme.typography.labelSmall, color = TaranColors.TextSecondary)
                        }
                    }
                    Text(
                        Formatters.formatWib(ev.occurredAtIso),
                        style = MaterialTheme.typography.labelSmall,
                        color = TaranColors.TextSecondary
                    )
                }
            }
        }

        if (error != null) {
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
        }

        if (!useRemoteApi && booking.status == "REQUESTED") {
            FilledTonalButton(
                enabled = !busy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = TaranColors.BlushPink,
                    contentColor = TaranColors.Navy
                ),
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        onSimulateOffer().onFailure { error = it.message }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("[Simulasi Ops Admin] Tawarkan ke Mitra Demo")
            }
        }

        OutlinedButton(
            onClick = onOpenComplaint,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_complaint_button")
        ) {
            Icon(Icons.Outlined.ReportProblem, contentDescription = null, tint = TaranColors.Navy, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Buat pengaduan", color = TaranColors.Navy)
        }

        if (booking.status in CANCELLABLE_BOOKING_STATUSES) {
            OutlinedButton(
                enabled = !busy,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TaranColors.ErrorRed.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TaranColors.ErrorRed),
                onClick = { showCancelDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("cancel_booking_button")
            ) {
                Text("Batalkan pesanan")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showCancelDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!busy) showCancelDialog = false },
            containerColor = TaranColors.SurfaceWhite,
            title = { Text("Batalkan pesanan?", color = TaranColors.Navy) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 200) reason = it },
                    label = { Text("Alasan pembatalan (opsional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = TaranColors.ErrorRed),
                    onClick = {
                        scope.launch {
                            busy = true
                            error = null
                            val res = onCancel(reason.trim().ifBlank { null })
                            busy = false
                            res.onSuccess { showCancelDialog = false }
                                .onFailure { ex ->
                                    error = (ex as? ApiException)?.displayMessage ?: ex.message
                                    showCancelDialog = false
                                }
                        }
                    }
                ) {
                    Text("Ya, batalkan")
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { showCancelDialog = false }) { Text("Kembali", color = TaranColors.Navy) }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TaranColors.TextSecondary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PatientProfileTab(
    user: UserInfo,
    useRemoteApi: Boolean,
    complaintsCount: Int,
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
        Text("Profil Akun", style = MaterialTheme.typography.headlineSmall, color = TaranColors.Navy)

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.name, style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = TaranColors.TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(shape = RoundedCornerShape(50), color = TaranColors.BlushPink) {
                        Text(
                            text = if (useRemoteApi) "Pasien • Server HTTPS" else "Pasien • Demo Lokal",
                            style = MaterialTheme.typography.labelSmall,
                            color = TaranColors.RosePink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        EmergencyNoteCard()

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = TaranColors.SurfaceWhite),
            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column {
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
                    subtitle = "Ringkasan perlindungan data & tautan web",
                    onClick = { showPrivacy = true }
                )
                HorizontalDivider(color = TaranColors.OutlineSoft)
                ProfileActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Hapus akun",
                    subtitle = "Menghapus atau menganonimkan data pribadi Anda",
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
                .testTag("logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = TaranColors.Navy, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Keluar", color = TaranColors.Navy)
        }

        Text(
            text = "TaranMidwife ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = TaranColors.TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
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

@Composable
fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TaranColors.BlushPink.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = TaranColors.RosePink, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TaranColors.TextSecondary)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TaranColors.TextSecondary)
    }
}
