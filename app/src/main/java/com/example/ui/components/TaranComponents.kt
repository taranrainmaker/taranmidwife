package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pending
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ApiException
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintItem
import com.example.data.model.Formatters
import com.example.data.model.bookingStatusInfo
import com.example.data.model.complaintStatusLabel
import com.example.data.model.partnerStatusLabel
import com.example.ui.theme.TaranColors
import kotlinx.coroutines.launch

@Composable
fun TaranAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TaranColors.IvoryWhite)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        TaranColors.BlushPink.copy(alpha = 0.65f),
                        TaranColors.BlushPink.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(920f, 80f),
                    radius = 950f
                )
            ),
        content = content
    )
}

data class ServiceVisualStyle(
    @DrawableRes val iconRes: Int,
    val containerColor: Color,
    val tintColor: Color
)

fun serviceVisualStyle(serviceName: String): ServiceVisualStyle {
    val n = serviceName.lowercase()
    return when {
        n.contains("hamil") || n.contains("anc") || n.contains("kehamilan") -> ServiceVisualStyle(
            iconRes = R.drawable.ic_cat_kehamilan,
            containerColor = TaranColors.BlushPink,
            tintColor = TaranColors.RosePink
        )
        n.contains("nifas") || n.contains("bayi") || n.contains("perawatan") -> ServiceVisualStyle(
            iconRes = R.drawable.ic_cat_ibu_bayi,
            containerColor = TaranColors.PeachSoft,
            tintColor = TaranColors.PeachAccent
        )
        n.contains("menyusui") || n.contains("laktasi") || n.contains("asi") -> ServiceVisualStyle(
            iconRes = R.drawable.ic_cat_menyusui,
            containerColor = TaranColors.AmberSoft,
            tintColor = TaranColors.AmberAccent
        )
        n.contains("keluarga") || n.contains("kb") -> ServiceVisualStyle(
            iconRes = R.drawable.ic_cat_kb,
            containerColor = TaranColors.LavenderSoft,
            tintColor = TaranColors.LavenderAccent
        )
        n.contains("konsultasi") -> ServiceVisualStyle(
            iconRes = R.drawable.ic_cat_konsultasi,
            containerColor = TaranColors.BlueSoft,
            tintColor = TaranColors.TechnologyBlue
        )
        else -> ServiceVisualStyle(
            iconRes = R.drawable.ic_cat_konsultasi,
            containerColor = TaranColors.MintSoft,
            tintColor = TaranColors.Teal
        )
    }
}

@Composable
fun ServiceCategoryIcon(
    serviceName: String,
    size: Dp = 52.dp,
    iconSize: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val style = serviceVisualStyle(serviceName)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(style.containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = style.iconRes),
            contentDescription = serviceName,
            tint = style.tintColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun TaranPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = TaranColors.RosePink,
            contentColor = Color.White,
            disabledContainerColor = TaranColors.MutedRose.copy(alpha = 0.55f),
            disabledContentColor = Color.White.copy(alpha = 0.9f)
        ),
        modifier = modifier.height(50.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        } else {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun EmergencyNoteCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TaranColors.BlushPink.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, TaranColors.MutedRose.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Peringatan darurat",
                    tint = TaranColors.RosePink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.emergency_banner),
                style = MaterialTheme.typography.bodySmall,
                color = TaranColors.Navy,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun StatusBadge(status: String, modifier: Modifier = Modifier) {
    val info = bookingStatusInfo(status)
    val (bg, fg) = when (status.uppercase()) {
        "CONFIRMED", "COMPLETED" -> TaranColors.MintSoft to TaranColors.Teal
        "IN_PROGRESS" -> TaranColors.BlueSoft to TaranColors.TechnologyBlue
        "OFFERED" -> TaranColors.GoldSoft to Color(0xFF7D5D1C)
        "REQUESTED", "WAITING_MIDWIFE" -> TaranColors.BlushPink to TaranColors.RosePink
        "CANCELLED", "UNFULFILLED" -> TaranColors.ErrorContainer to TaranColors.ErrorRed
        else -> Color(0xFFEAF0F6) to TaranColors.Navy
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = info.icon,
                contentDescription = info.label,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = info.label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun PartnerStatusBadge(status: String?, modifier: Modifier = Modifier) {
    val normalized = status?.uppercase().orEmpty()
    val label = partnerStatusLabel(status)
    val (bg, fg, icon) = when (normalized) {
        "ACTIVE" -> Triple(TaranColors.MintSoft, TaranColors.Teal, Icons.Outlined.Verified)
        "APPROVED" -> Triple(TaranColors.BlueSoft, TaranColors.TechnologyBlue, Icons.Outlined.Verified)
        "NEEDS_CORRECTION", "REJECTED", "SUSPENDED", "EXPIRED" ->
            Triple(TaranColors.ErrorContainer, TaranColors.ErrorRed, Icons.Outlined.ReportProblem)
        "SUBMITTED", "IN_REVIEW" -> Triple(TaranColors.GoldSoft, Color(0xFF7D5D1C), Icons.Outlined.Lock)
        else -> Triple(TaranColors.BlushPink, TaranColors.RosePink, Icons.Outlined.Pending)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun RetryStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(TaranColors.ErrorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = "Terjadi kesalahan",
                    tint = TaranColors.ErrorRed,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TaranColors.Navy,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            TaranPrimaryPillButton(
                text = "Coba lagi",
                onClick = onRetry,
                modifier = Modifier.testTag("retry_button")
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(TaranColors.BlushPink),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Inbox,
                contentDescription = title,
                tint = TaranColors.RosePink,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TaranColors.Navy,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TaranColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DeleteAccountDialog(
    onDismiss: () -> Unit,
    onConfirmDelete: suspend (String) -> Result<Unit>
) {
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = TaranColors.SurfaceWhite,
        title = { Text("Hapus akun?", color = TaranColors.Navy) },
        text = {
            Column {
                Text(
                    "Nama, email, telepon, dan alamat pada pesanan Anda akan dihapus atau dianonimkan. Tindakan ini tidak dapat dibatalkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Kata sandi konfirmasi") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_password_input")
                )
                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = TaranColors.ErrorRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TaranColors.ErrorRed),
                onClick = {
                    if (password.isBlank()) {
                        error = "Masukkan kata sandi untuk konfirmasi."
                        return@Button
                    }
                    scope.launch {
                        busy = true
                        error = null
                        val res = onConfirmDelete(password)
                        busy = false
                        res.onSuccess { onDismiss() }
                            .onFailure { ex ->
                                error = (ex as? ApiException)?.displayMessage
                                    ?: ex.message
                                    ?: "Gagal menghapus akun."
                            }
                    }
                },
                modifier = Modifier.testTag("confirm_delete_account_button")
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                else Text("Hapus akun")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text("Batal", color = TaranColors.Navy)
            }
        }
    )
}

@Composable
fun PrivacyPolicyDialog(
    context: Context,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TaranColors.SurfaceWhite,
        icon = { Icon(Icons.Outlined.PrivacyTip, contentDescription = null, tint = TaranColors.RosePink) },
        title = { Text("Kebijakan Privasi TaranMidwife", color = TaranColors.Navy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "1. Data yang dikumpulkan: nama, email, nomor telepon, alamat kunjungan, dan koordinat lokasi (hanya saat Anda memeriksa jangkauan atau menyematkan lokasi).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.Navy
                )
                Text(
                    "2. Privasi mitra & pasien: NIK mitra disamarkan setelah disimpan. Koordinat pasien tidak pernah dikirim ke mitra; alamat dan kontak hanya dibuka saat pesanan berstatus Dikonfirmasi atau Berlangsung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.Navy
                )
                Text(
                    "3. Penghapusan akun: Anda dapat menghapus atau menganonimkan data pribadi langsung dari menu Profil (bila tidak ada pesanan aktif) atau melalui web.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TaranColors.Navy
                )
                Text(
                    "Catatan: Teks kebijakan final menunggu tinjauan hukum resmi PT Taran Rainmaker Group.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TaranColors.TextSecondary
                )
            }
        },
        confirmButton = {
            FilledTonalButton(
                shape = RoundedCornerShape(50),
                onClick = {
                    openExternalUrl(context, BuildConfig.PRIVACY_URL)
                    onDismiss()
                }
            ) {
                Text("Buka halaman web")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = TaranColors.Navy) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateComplaintDialog(
    bookingId: String,
    bookingCode: String,
    onDismiss: () -> Unit,
    onSubmit: suspend (String, String, String) -> Result<Pair<ComplaintItem, String?>>
) {
    var selectedCategory by remember { mutableStateOf(ComplaintCategory.SERVICE_QUALITY) }
    var expanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var safetyNotice by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = TaranColors.SurfaceWhite,
        title = { Text("Buat pengaduan ($bookingCode)", color = TaranColors.Navy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (safetyNotice != null) {
                    EmergencyNoteCard()
                    Text(safetyNotice!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.Navy)
                } else {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Kategori") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            ComplaintCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.label) },
                                    onClick = {
                                        selectedCategory = cat
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedCategory == ComplaintCategory.SAFETY) {
                        EmergencyNoteCard()
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 1000) description = it },
                        label = { Text("Uraian pengaduan (10–1000 karakter)") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complaint_description_input")
                    )

                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
                    }
                }
            }
        },
        confirmButton = {
            if (safetyNotice != null) {
                TaranPrimaryPillButton(text = "Mengerti", onClick = onDismiss)
            } else {
                Button(
                    enabled = !busy,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = TaranColors.RosePink),
                    onClick = {
                        if (description.trim().length < 10) {
                            error = "Uraian pengaduan minimal 10 karakter."
                            return@Button
                        }
                        scope.launch {
                            busy = true
                            error = null
                            val res = onSubmit(bookingId, selectedCategory.apiValue, description.trim())
                            busy = false
                            res.onSuccess { (_, notice) ->
                                if (notice != null) {
                                    safetyNotice = notice
                                } else {
                                    onDismiss()
                                }
                            }.onFailure { ex ->
                                error = (ex as? ApiException)?.displayMessage
                                    ?: ex.message
                                    ?: "Gagal mengirim pengaduan."
                            }
                        }
                    },
                    modifier = Modifier.testTag("submit_complaint_button")
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    else Text("Kirim pengaduan")
                }
            }
        },
        dismissButton = {
            if (safetyNotice == null) {
                TextButton(enabled = !busy, onClick = onDismiss) { Text("Batal", color = TaranColors.Navy) }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintsListScreen(
    complaints: List<ComplaintItem>,
    onBack: () -> Unit
) {
    TaranAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Riwayat Pengaduan", color = TaranColors.Navy) },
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
            if (complaints.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        title = "Belum ada pengaduan",
                        subtitle = "Anda dapat mengajukan pengaduan langsung dari detail pesanan."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }
                    items(complaints, key = { it.id }) { c ->
                        val catLabel = ComplaintCategory.entries
                            .firstOrNull { it.apiValue == c.category }?.label ?: c.category
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = TaranColors.SurfaceWhite),
                            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = catLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TaranColors.Navy
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = TaranColors.BlushPink
                                    ) {
                                        Text(
                                            text = complaintStatusLabel(c.status),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TaranColors.RosePink,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (!c.bookingCode.isNullOrBlank()) {
                                    Text(
                                        text = "Pesanan: ${c.bookingCode}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TaranColors.TextSecondary
                                    )
                                }
                                Text(
                                    text = c.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TaranColors.Navy
                                )
                                if (!c.resolutionNote.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = TaranColors.IvoryWhite,
                                        border = BorderStroke(1.dp, TaranColors.OutlineSoft)
                                    ) {
                                        Text(
                                            text = "Tindak lanjut: ${c.resolutionNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TaranColors.Navy,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                if (!c.createdAtIso.isNullOrBlank()) {
                                    Text(
                                        text = Formatters.formatWib(c.createdAtIso),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TaranColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
fun readBestLastKnownLocation(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    var best: Location? = null
    for (p in providers) {
        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
        if (best == null || loc.accuracy < best.accuracy) {
            best = loc
        }
    }
    return best?.let { Formatters.roundCoord6(it.latitude) to Formatters.roundCoord6(it.longitude) }
}
