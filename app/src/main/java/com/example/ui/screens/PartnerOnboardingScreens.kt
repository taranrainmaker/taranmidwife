package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ApiException
import com.example.data.model.Formatters
import com.example.data.model.PARTNER_DOCUMENT_TYPES
import com.example.data.model.PartnerProfileData
import com.example.data.model.partnerDocumentLabel
import com.example.ui.components.TaranAmbientBackground
import com.example.ui.components.TaranPrimaryPillButton
import com.example.ui.theme.TaranColors
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerProfileFormScreen(
    profile: PartnerProfileData,
    onBack: () -> Unit,
    onSave: suspend (
        nik: String?,
        sipNumber: String,
        sipIssuer: String,
        sipExpiresOn: String,
        practiceArea: String
    ) -> Result<PartnerProfileData>
) {
    val scope = rememberCoroutineScope()
    var nik by remember { mutableStateOf("") }
    var sipNumber by remember(profile) { mutableStateOf(profile.sipNumber ?: "") }
    var sipIssuer by remember(profile) { mutableStateOf(profile.sipIssuer ?: "") }
    var sipExpiresOn by remember(profile) { mutableStateOf(profile.sipExpiresOn ?: "") }
    var practiceArea by remember(profile) { mutableStateOf(profile.practiceArea ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val hasExistingNik = !profile.nikMasked.isNullOrBlank()

    TaranAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Data Profesi Mitra", color = TaranColors.Navy) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TaranColors.Navy)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!profile.editable) {
                    Surface(shape = RoundedCornerShape(14.dp), color = TaranColors.GoldSoft) {
                        Text(
                            text = "Data profesi dikunci sementara pada status verifikasi ini (${profile.verificationStatus}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.Navy,
                            modifier = Modifier.padding(12.dp)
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = nik,
                            onValueChange = { if (it.length <= 16) nik = it.filter { ch -> ch.isDigit() } },
                            enabled = profile.editable,
                            label = { Text("NIK (16 digit)") },
                            supportingText = {
                                Text(
                                    if (hasExistingNik) "Tersimpan: ${profile.nikMasked}. Kosongkan bila tidak diubah."
                                    else "Hanya dipakai untuk verifikasi, disamarkan setelah disimpan."
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_nik_input")
                        )

                        OutlinedTextField(
                            value = sipNumber,
                            onValueChange = { if (it.length <= 60) sipNumber = it },
                            enabled = profile.editable,
                            label = { Text("Nomor SIP") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_sip_number_input")
                        )

                        OutlinedTextField(
                            value = sipIssuer,
                            onValueChange = { if (it.length <= 120) sipIssuer = it },
                            enabled = profile.editable,
                            label = { Text("Penerbit SIP (mis. Dinas Kesehatan)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_sip_issuer_input")
                        )

                        OutlinedButton(
                            enabled = profile.editable,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TaranColors.RosePink, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (sipExpiresOn.isBlank()) "Pilih masa berlaku SIP"
                                else "SIP berlaku sampai: $sipExpiresOn",
                                color = TaranColors.Navy
                            )
                        }

                        OutlinedTextField(
                            value = practiceArea,
                            onValueChange = { if (it.length <= 120) practiceArea = it },
                            enabled = profile.editable,
                            label = { Text("Wilayah praktik (kecamatan/desa)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_practice_area_input")
                        )
                    }
                }

                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
                }

                TaranPrimaryPillButton(
                    text = "Simpan data profesi",
                    enabled = profile.editable,
                    busy = busy,
                    onClick = {
                        error = null
                        val nikClean = nik.trim()
                        if (nikClean.isEmpty() && !hasExistingNik) {
                            error = "NIK 16 digit wajib diisi."
                            return@TaranPrimaryPillButton
                        }
                        if (nikClean.isNotEmpty() && !Regex("^\\d{16}$").matches(nikClean)) {
                            error = "NIK harus tepat 16 digit angka."
                            return@TaranPrimaryPillButton
                        }
                        if (sipNumber.trim().isEmpty() || sipIssuer.trim().isEmpty() ||
                            sipExpiresOn.trim().isEmpty() || practiceArea.trim().isEmpty()
                        ) {
                            error = "Lengkapi semua kolom SIP dan wilayah praktik."
                            return@TaranPrimaryPillButton
                        }
                        scope.launch {
                            busy = true
                            val res = onSave(
                                nikClean.ifBlank { null },
                                sipNumber.trim(),
                                sipIssuer.trim(),
                                sipExpiresOn.trim(),
                                practiceArea.trim()
                            )
                            busy = false
                            res.onSuccess { onBack() }
                                .onFailure { ex ->
                                    error = (ex as? ApiException)?.displayMessage ?: ex.message
                                }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_partner_profile_button")
                )
            }
        }
    }

    if (showDatePicker) {
        val tomorrowMillis = LocalDate.now().plusDays(1)
            .atStartOfDay(ZoneId.of("UTC"))
            .toInstant()
            .toEpochMilli()
        val maxMillis = LocalDate.now().plusYears(15)
            .atStartOfDay(ZoneId.of("UTC"))
            .toInstant()
            .toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = tomorrowMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis in tomorrowMillis..maxMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { ms ->
                            sipExpiresOn = Instant.ofEpochMilli(ms).atZone(ZoneId.of("UTC")).toLocalDate().toString()
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih", color = TaranColors.RosePink) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal", color = TaranColors.Navy) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerDocumentsScreen(
    profile: PartnerProfileData,
    onBack: () -> Unit,
    onUpload: suspend (
        type: String,
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        localUri: String?
    ) -> Result<PartnerProfileData>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Security rule: protect sensitive documents (KTP, SIP, STR, Foto Wajah) from screenshots/recents preview
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    var currentProfile by remember(profile) { mutableStateOf(profile) }
    var busyType by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingPickType by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showCameraRationale by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val type = pendingPickType
        pendingPickType = null
        if (uri == null || type == null) return@rememberLauncherForActivityResult
        scope.launch {
            val read = readUriBytes(context, uri)
            if (read == null) {
                error = "Tidak dapat membaca berkas yang dipilih."
                return@launch
            }
            val (filename, mime, bytes) = read
            val invalid = Formatters.validateDocument(type, filename, bytes.size)
            if (invalid != null) {
                error = invalid
                return@launch
            }
            busyType = type
            error = null
            val res = onUpload(type, bytes, filename, mime, uri.toString())
            busyType = null
            res.onSuccess { currentProfile = it }
                .onFailure { ex -> error = (ex as? ApiException)?.displayMessage ?: ex.message }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val type = pendingPickType
        val uri = pendingCameraUri
        pendingPickType = null
        pendingCameraUri = null
        if (!success || uri == null || type == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes == null) {
                error = "Gagal membaca hasil foto kamera."
                return@launch
            }
            val filename = "${type.lowercase()}.jpg"
            val invalid = Formatters.validateDocument(type, filename, bytes.size)
            if (invalid != null) {
                error = invalid
                return@launch
            }
            busyType = type
            error = null
            val res = onUpload(type, bytes, filename, "image/jpeg", uri.toString())
            busyType = null
            res.onSuccess { currentProfile = it }
                .onFailure { ex -> error = (ex as? ApiException)?.displayMessage ?: ex.message }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            pendingPickType = null
            error = "Izin kamera ditolak. Anda tetap dapat memilih foto dari galeri/berkas."
        }
    }

    val uploadedMap = currentProfile.documents.associateBy { it.type }

    TaranAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Dokumen Verifikasi", color = TaranColors.Navy) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TaranColors.Navy)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TaranColors.BlushPink.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, TaranColors.MutedRose.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = TaranColors.RosePink, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.privacy_notice_docs) +
                                " Unggah foto jelas atau PDF (maks 5 MB). Foto wajah hanya JPG/PNG.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.Navy
                        )
                    }
                }

                PARTNER_DOCUMENT_TYPES.forEach { docType ->
                    val doc = uploadedMap[docType]
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = TaranColors.SurfaceWhite),
                        border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (doc != null) TaranColors.MintSoft else TaranColors.BlushPink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (doc != null) Icons.Outlined.CheckCircle else Icons.Outlined.UploadFile,
                                        contentDescription = null,
                                        tint = if (doc != null) TaranColors.Teal else TaranColors.RosePink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(partnerDocumentLabel(docType), style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
                                    Text(
                                        if (doc != null) "Terunggah (${Formatters.formatFileSize(doc.sizeBytes)})"
                                        else "Belum diunggah",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (doc != null) TaranColors.Teal else TaranColors.TextSecondary
                                    )
                                }
                            }

                            if (!doc?.localUri.isNullOrBlank() && doc?.mime?.startsWith("image/") == true) {
                                AsyncImage(
                                    model = doc.localUri,
                                    contentDescription = "Pratinjau ${partnerDocumentLabel(docType)}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (docType == "FACE_PHOTO") {
                                    Button(
                                        enabled = busyType == null && currentProfile.editable,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = TaranColors.RosePink),
                                        onClick = {
                                            pendingPickType = docType
                                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                                PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                val uri = createTempImageUri(context)
                                                pendingCameraUri = uri
                                                takePictureLauncher.launch(uri)
                                            } else {
                                                showCameraRationale = true
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        if (busyType == docType) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                        } else {
                                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (doc != null) "Foto ulang" else "Ambil foto")
                                        }
                                    }
                                }

                                OutlinedButton(
                                    enabled = busyType == null && currentProfile.editable,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                                    onClick = {
                                        pendingPickType = docType
                                        val mimes = if (docType == "FACE_PHOTO") {
                                            arrayOf("image/jpeg", "image/png")
                                        } else {
                                            arrayOf("image/jpeg", "image/png", "application/pdf")
                                        }
                                        filePickerLauncher.launch(mimes)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    if (busyType == docType && docType != "FACE_PHOTO") {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TaranColors.RosePink)
                                    } else {
                                        Text(if (doc != null) "Ganti berkas" else "Pilih berkas", color = TaranColors.Navy)
                                    }
                                }
                            }
                        }
                    }
                }

                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
                }
            }
        }
    }

    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = { showCameraRationale = false; pendingPickType = null },
            containerColor = TaranColors.SurfaceWhite,
            title = { Text("Izin Kamera", color = TaranColors.Navy) },
            text = { Text("Kamera hanya dipakai untuk mengambil foto wajah verifikasi mitra bidan.", color = TaranColors.Navy) },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = TaranColors.RosePink),
                    onClick = {
                        showCameraRationale = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) { Text("Izinkan kamera") }
            },
            dismissButton = {
                TextButton(onClick = { showCameraRationale = false; pendingPickType = null }) { Text("Batal", color = TaranColors.Navy) }
            }
        )
    }
}

private fun createTempImageUri(context: Context): Uri {
    val dir = File(context.cacheDir, "captures").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun readUriBytes(context: Context, uri: Uri): Triple<String, String, ByteArray>? {
    val cr = context.contentResolver
    val mime = cr.getType(uri) ?: "application/octet-stream"
    var name = "dokumen"
    cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) name = cursor.getString(idx) ?: name
        }
    }
    if (!name.contains('.')) {
        val ext = when (mime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "application/pdf" -> "pdf"
            else -> ""
        }
        if (ext.isNotEmpty()) name = "$name.$ext"
    }
    val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return null
    return Triple(name, mime, bytes)
}
