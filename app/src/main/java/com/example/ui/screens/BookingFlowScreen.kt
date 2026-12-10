package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApiException
import com.example.data.model.AreaItem
import com.example.data.model.BookingItem
import com.example.data.model.Formatters
import com.example.data.model.ServiceItem
import com.example.ui.components.EmergencyNoteCard
import com.example.ui.components.ServiceCategoryIcon
import com.example.ui.components.TaranAmbientBackground
import com.example.ui.components.TaranPrimaryPillButton
import com.example.ui.components.hasLocationPermission
import com.example.ui.components.readBestLastKnownLocation
import com.example.ui.theme.TaranColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private enum class BookingStep {
    SCHEDULE_AND_ADDRESS,
    CONFIRM,
    SUCCESS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingFormScreen(
    service: ServiceItem,
    areas: List<AreaItem>,
    onBack: () -> Unit,
    onBooked: () -> Unit,
    onSubmitBooking: suspend (
        idempotencyKey: String,
        serviceId: String,
        areaId: String,
        scheduledStartIso: String,
        addressLine: String,
        landmark: String?,
        contactPhone: String,
        latitude: Double?,
        longitude: Double?
    ) -> Result<BookingItem>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val idempotencyKey = remember { "tm-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}" }

    val minDate = remember { LocalDate.now().plusDays(1) }
    val maxDate = remember { LocalDate.now().plusDays(60) }

    var step by remember { mutableStateOf(BookingStep.SCHEDULE_AND_ADDRESS) }
    var selectedArea by remember(areas) { mutableStateOf<AreaItem?>(areas.firstOrNull()) }
    var areaExpanded by remember { mutableStateOf(false) }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(minDate)) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(minDate) }
    var selectedSlotHour by remember { mutableStateOf<Int?>(12) }
    var address by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var attachGps by remember { mutableStateOf(false) }
    var gpsCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var createdBooking by remember { mutableStateOf<BookingItem?>(null) }

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            gpsCoords = readBestLastKnownLocation(context)
            attachGps = gpsCoords != null
            if (gpsCoords == null) {
                error = "Titik GPS perangkat belum tersedia; Anda tetap dapat mengirim pesanan tanpa GPS."
            }
        } else {
            attachGps = false
        }
    }

    BackHandler {
        when (step) {
            BookingStep.SCHEDULE_AND_ADDRESS -> onBack()
            BookingStep.CONFIRM -> if (!busy) step = BookingStep.SCHEDULE_AND_ADDRESS
            BookingStep.SUCCESS -> onBooked()
        }
    }

    TaranAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                if (step != BookingStep.SUCCESS) {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (step == BookingStep.SCHEDULE_AND_ADDRESS) "Jadwal Kunjungan"
                                else "Konfirmasi Pemesanan",
                                color = TaranColors.Navy
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                enabled = !busy,
                                onClick = {
                                    if (step == BookingStep.CONFIRM) step = BookingStep.SCHEDULE_AND_ADDRESS
                                    else onBack()
                                }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = TaranColors.Navy
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                }
            }
        ) { padding ->
            when (step) {
                BookingStep.SCHEDULE_AND_ADDRESS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Selected service header pill
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = TaranColors.SurfaceWhite,
                            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ServiceCategoryIcon(serviceName = service.name, size = 48.dp, iconSize = 24.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = service.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TaranColors.Navy
                                    )
                                    Text(
                                        text = Formatters.formatRupiah(service.priceAmount),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TaranColors.RosePink
                                    )
                                }
                            }
                        }

                        // Visual Month Calendar Grid ("Pilih Tanggal")
                        Text(
                            text = "Pilih Tanggal",
                            style = MaterialTheme.typography.titleMedium,
                            color = TaranColors.Navy
                        )
                        BookingCalendarCard(
                            displayedMonth = displayedMonth,
                            selectedDate = selectedDate,
                            minDate = minDate,
                            maxDate = maxDate,
                            onMonthChange = { displayedMonth = it },
                            onSelectDate = { selectedDate = it }
                        )

                        // 2-Column Time Slot Pill Grid ("Pilih Waktu")
                        Text(
                            text = "Pilih Waktu",
                            style = MaterialTheme.typography.titleMedium,
                            color = TaranColors.Navy
                        )
                        TimeSlotGrid(
                            selectedSlotHour = selectedSlotHour,
                            onSelectSlot = { selectedSlotHour = it }
                        )

                        // Area & Address Card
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
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Lokasi Kunjungan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TaranColors.Navy
                                )
                                ExposedDropdownMenuBox(
                                    expanded = areaExpanded,
                                    onExpandedChange = { areaExpanded = !areaExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = selectedArea?.name ?: "Pilih wilayah",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Wilayah layanan") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaExpanded) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = areaExpanded,
                                        onDismissRequest = { areaExpanded = false }
                                    ) {
                                        areas.forEach { a ->
                                            DropdownMenuItem(
                                                text = { Text(a.name) },
                                                onClick = {
                                                    selectedArea = a
                                                    areaExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { if (it.length <= 300) address = it },
                                    label = { Text("Alamat lengkap kunjungan") },
                                    minLines = 2,
                                    maxLines = 4,
                                    supportingText = { Text("${address.length}/300") },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("booking_address_input")
                                )

                                OutlinedTextField(
                                    value = landmark,
                                    onValueChange = { if (it.length <= 100) landmark = it },
                                    label = { Text("Patokan rumah (opsional)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("booking_landmark_input")
                                )

                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text("Nomor telepon yang dapat dihubungi") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("booking_phone_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Sematkan koordinat GPS (opsional)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TaranColors.Navy
                                        )
                                        Text(
                                            if (gpsCoords != null) "Titik lokasi siap (${gpsCoords!!.first}, ${gpsCoords!!.second})"
                                            else "Membantu mencocokkan bidan terdekat. Koordinat tidak ditampilkan ke mitra.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TaranColors.TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = attachGps,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = TaranColors.RosePink
                                        ),
                                        onCheckedChange = { want ->
                                            if (!want) {
                                                attachGps = false
                                                gpsCoords = null
                                            } else if (hasLocationPermission(context)) {
                                                gpsCoords = readBestLastKnownLocation(context)
                                                attachGps = gpsCoords != null
                                            } else {
                                                gpsLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.schedule_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.TextSecondary
                        )

                        if (error != null) {
                            Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
                        }

                        TaranPrimaryPillButton(
                            text = "Lanjutkan",
                            onClick = {
                                error = null
                                val area = selectedArea
                                val date = selectedDate
                                val slot = selectedSlotHour
                                if (area == null || date == null || slot == null) {
                                    error = "Pilih wilayah, tanggal, dan jam kunjungan."
                                    return@TaranPrimaryPillButton
                                }
                                if (address.trim().isEmpty()) {
                                    error = "Alamat kunjungan wajib diisi."
                                    return@TaranPrimaryPillButton
                                }
                                if (!Regex("^\\+?[0-9]{8,15}$").matches(phone.trim())) {
                                    error = "Nomor telepon harus 8–15 angka."
                                    return@TaranPrimaryPillButton
                                }
                                step = BookingStep.CONFIRM
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("continue_booking_button")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                BookingStep.CONFIRM -> {
                    val date = selectedDate ?: minDate
                    val slot = selectedSlotHour ?: 12
                    val areaName = selectedArea?.name.orEmpty()
                    val dateLabel = date.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale("id", "ID")))
                    val slotLabel = "${slot.toString().padStart(2, '0')}:00 - ${(slot + 2).toString().padStart(2, '0')}:00 WIB"

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Detail Layanan",
                            style = MaterialTheme.typography.titleMedium,
                            color = TaranColors.Navy
                        )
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
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ServiceCategoryIcon(serviceName = service.name, size = 50.dp, iconSize = 26.dp)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = service.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TaranColors.Navy
                                    )
                                    Text(
                                        text = Formatters.formatRupiah(service.priceAmount),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TaranColors.Navy
                                    )
                                }
                            }
                        }

                        // Jadwal & Alamat card matching Image 6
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
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TaranColors.BlushPink),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.CalendarToday,
                                            contentDescription = null,
                                            tint = TaranColors.RosePink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Jadwal Kunjungan",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TaranColors.Navy
                                        )
                                        Text(
                                            "$dateLabel\n$slotLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TaranColors.TextSecondary
                                        )
                                    }
                                }

                                HorizontalDivider(color = TaranColors.OutlineSoft)

                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TaranColors.BlushPink),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = TaranColors.RosePink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Alamat ($areaName)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TaranColors.Navy
                                        )
                                        Text(
                                            address.trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TaranColors.TextSecondary
                                        )
                                        if (landmark.trim().isNotEmpty()) {
                                            Text(
                                                "Patokan: ${landmark.trim()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TaranColors.TextSecondary
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = TaranColors.OutlineSoft)

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TaranColors.BlueSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.Phone,
                                            contentDescription = null,
                                            tint = TaranColors.TechnologyBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Kontak Pasien",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TaranColors.Navy
                                        )
                                        Text(
                                            phone.trim() + if (attachGps && gpsCoords != null) " • GPS tersimpan" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TaranColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // Ringkasan Pembayaran card matching Image 6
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
                                Text(
                                    text = "Ringkasan Pembayaran",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TaranColors.Navy
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total Layanan", style = MaterialTheme.typography.bodyMedium, color = TaranColors.TextSecondary)
                                    Text(Formatters.formatRupiah(service.priceAmount), style = MaterialTheme.typography.bodyMedium, color = TaranColors.Navy)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Biaya Lainnya", style = MaterialTheme.typography.bodyMedium, color = TaranColors.TextSecondary)
                                    Text("Rp0", style = MaterialTheme.typography.bodyMedium, color = TaranColors.Navy)
                                }
                                HorizontalDivider(color = TaranColors.OutlineSoft)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total", style = MaterialTheme.typography.titleMedium, color = TaranColors.Navy)
                                    Text(
                                        Formatters.formatRupiah(service.priceAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TaranColors.Navy
                                    )
                                }
                            }
                        }

                        EmergencyNoteCard()

                        Text(
                            text = stringResource(R.string.schedule_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.TextSecondary
                        )

                        if (error != null) {
                            Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
                        }

                        TaranPrimaryPillButton(
                            text = "Konfirmasi Pesanan",
                            busy = busy,
                            onClick = {
                                error = null
                                val area = selectedArea ?: return@TaranPrimaryPillButton
                                val scheduledIso = date.atTime(slot, 0)
                                    .atZone(ZoneId.of("Asia/Jakarta"))
                                    .toOffsetDateTime()
                                    .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

                                scope.launch {
                                    busy = true
                                    val res = onSubmitBooking(
                                        idempotencyKey,
                                        service.id,
                                        area.id,
                                        scheduledIso,
                                        address.trim(),
                                        landmark.trim().ifBlank { null },
                                        phone.trim(),
                                        if (attachGps) gpsCoords?.first else null,
                                        if (attachGps) gpsCoords?.second else null
                                    )
                                    busy = false
                                    res.onSuccess { item ->
                                        createdBooking = item
                                        step = BookingStep.SUCCESS
                                    }.onFailure { ex ->
                                        error = (ex as? ApiException)?.displayMessage
                                            ?: ex.message
                                            ?: "Gagal mengirim permintaan."
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_booking_button")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                BookingStep.SUCCESS -> {
                    val code = createdBooking?.code ?: "TM-BARU"
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = TaranColors.SurfaceWhite,
                            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                            shadowElevation = 3.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(TaranColors.BlushPink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Pesanan berhasil",
                                        tint = TaranColors.RosePink,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                                Text(
                                    text = "Pesanan Berhasil!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TaranColors.Navy,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = TaranColors.BlushPink.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "Kode: $code",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TaranColors.RosePink,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                                Text(
                                    text = "Permintaan kunjungan ${service.name} Anda telah dicatat. Jadwal belum final sampai dikonfirmasi oleh tim kami.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TaranColors.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                TaranPrimaryPillButton(
                                    text = "Lihat Detail Pesanan",
                                    onClick = onBooked,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("booking_success_view_orders_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingCalendarCard(
    displayedMonth: YearMonth,
    selectedDate: LocalDate?,
    minDate: LocalDate,
    maxDate: LocalDate,
    onMonthChange: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale("id", "ID")) }
    val minMonth = YearMonth.from(minDate)
    val maxMonth = YearMonth.from(maxDate)

    val firstDayOfMonth = displayedMonth.atDay(1)
    // DayOfWeek: 1 = Monday .. 7 = Sunday
    val leadingEmptyDays = firstDayOfMonth.dayOfWeek.value - 1
    val daysInMonth = displayedMonth.lengthOfMonth()
    val totalCells = ((leadingEmptyDays + daysInMonth + 6) / 7) * 7

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = TaranColors.SurfaceWhite,
        border = BorderStroke(1.dp, TaranColors.OutlineSoft),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    enabled = displayedMonth > minMonth,
                    onClick = { onMonthChange(displayedMonth.minusMonths(1)) }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Bulan sebelumnya",
                        tint = if (displayedMonth > minMonth) TaranColors.Navy else TaranColors.OutlineSoft
                    )
                }
                Text(
                    text = displayedMonth.atDay(1).format(monthFormatter)
                        .replaceFirstChar { it.titlecase(Locale("id", "ID")) },
                    style = MaterialTheme.typography.titleSmall,
                    color = TaranColors.Navy
                )
                IconButton(
                    enabled = displayedMonth < maxMonth,
                    onClick = { onMonthChange(displayedMonth.plusMonths(1)) }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Bulan berikutnya",
                        tint = if (displayedMonth < maxMonth) TaranColors.Navy else TaranColors.OutlineSoft
                    )
                }
            }

            // Weekday headers
            val weekdays = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { wd ->
                    Text(
                        text = wd,
                        style = MaterialTheme.typography.labelSmall,
                        color = TaranColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Day grid
            for (rowIndex in 0 until (totalCells / 7)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (colIndex in 0 until 7) {
                        val cellIndex = rowIndex * 7 + colIndex
                        val dayNum = cellIndex - leadingEmptyDays + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = displayedMonth.atDay(dayNum)
                            val inRange = !date.isBefore(minDate) && !date.isAfter(maxDate)
                            val isSelected = selectedDate == date
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) Modifier.background(TaranColors.RosePink, CircleShape)
                                        else Modifier
                                    )
                                    .clickable(enabled = inRange) { onSelectDate(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> Color.White
                                        inRange -> TaranColors.Navy
                                        else -> TaranColors.TextSecondary.copy(alpha = 0.35f)
                                    }
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(42.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeSlotGrid(
    selectedSlotHour: Int?,
    onSelectSlot: (Int) -> Unit
) {
    val rows = remember { Formatters.PARTNER_SLOT_HOURS.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowSlots ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowSlots.forEach { hour ->
                    val selected = selectedSlotHour == hour
                    val label = "${hour.toString().padStart(2, '0')}:00 - ${(hour + 2).toString().padStart(2, '0')}:00"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) TaranColors.BlushPink.copy(alpha = 0.72f) else TaranColors.SurfaceWhite,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) TaranColors.RosePink else TaranColors.OutlineSoft
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectSlot(hour) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TaranColors.RosePink else TaranColors.Navy
                            )
                        }
                    }
                }
                if (rowSlots.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
