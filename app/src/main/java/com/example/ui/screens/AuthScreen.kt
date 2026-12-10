package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ApiException
import com.example.data.model.UserRole
import com.example.ui.components.EmergencyNoteCard
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.TaranAmbientBackground
import com.example.ui.components.TaranPrimaryPillButton
import com.example.ui.theme.TaranColors
import com.example.ui.viewmodel.TaranViewModel
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(viewModel: TaranViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val useRemoteApi by viewModel.useRemoteApi.collectAsStateWithLifecycle()
    val apiBaseUrl by viewModel.apiBaseUrl.collectAsStateWithLifecycle()

    var isRegister by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(UserRole.PATIENT) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var agreedPrivacy by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }

    TaranAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .safeDrawingPadding()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top brand header with official TaranMidwife logo + server settings icon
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
                            shape = CircleShape,
                            color = TaranColors.SurfaceWhite,
                            border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = { showServerDialog = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("server_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Pengaturan koneksi server",
                                    tint = TaranColors.Navy
                                )
                            }
                        }
                    }

                    // Official Banner Aplikasi matching brand guideline sheet
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TaranColors.SurfaceWhite,
                        border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                        shadowElevation = 2.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.banner_taran_midwife),
                            contentDescription = "Layanan Kebidanan Profesional - Kini Lebih Dekat dengan Bunda",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1104f / 346f)
                        )
                    }

                    // Mandatory emergency disclaimer at entry point
                    EmergencyNoteCard()

                    // Quick synthetic demo access bar
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TaranColors.SurfaceWhite,
                        border = BorderStroke(1.dp, TaranColors.MutedRose.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (useRemoteApi) "Mode Server API HTTPS ($apiBaseUrl)"
                                else "[DATA SINTETIS] Mode Demo Lokal — Uji alur langsung:",
                                style = MaterialTheme.typography.labelMedium,
                                color = TaranColors.Navy,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    enabled = !busy,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, TaranColors.RosePink),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = TaranColors.BlushPink.copy(alpha = 0.45f),
                                        contentColor = TaranColors.Navy
                                    ),
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            error = null
                                            viewModel.quickDemoLogin("patient.demo@example.test")
                                                .onFailure { error = it.message }
                                            busy = false
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("demo_patient_button")
                                ) {
                                    Text("Pasien", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    enabled = !busy,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, TaranColors.Navy.copy(alpha = 0.35f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TaranColors.Navy),
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            error = null
                                            viewModel.quickDemoLogin("partner.demo@example.test")
                                                .onFailure { error = it.message }
                                            busy = false
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("demo_partner_button")
                                ) {
                                    Text("Mitra Aktif", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    enabled = !busy,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TaranColors.Navy),
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            error = null
                                            viewModel.quickDemoLogin("partner.draft@example.test")
                                                .onFailure { error = it.message }
                                            busy = false
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("demo_partner_draft_button")
                                ) {
                                    Text("Mitra Draft", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Auth Form Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = TaranColors.SurfaceWhite,
                        border = BorderStroke(1.dp, TaranColors.OutlineSoft),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isRegister) "Daftar Akun Baru" else "Masuk ke Akun",
                                style = MaterialTheme.typography.titleLarge,
                                color = TaranColors.Navy
                            )

                            if (isRegister) {
                                Text(
                                    text = "Pilih peran akun:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TaranColors.Navy
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    UserRole.entries.forEach { role ->
                                        FilterChip(
                                            selected = selectedRole == role,
                                            onClick = { selectedRole = role },
                                            label = { Text(role.displayLabel) },
                                            shape = RoundedCornerShape(50),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = TaranColors.BlushPink,
                                                selectedLabelColor = TaranColors.RosePink
                                            ),
                                            modifier = Modifier.testTag("role_chip_${role.apiValue}")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text("Nama lengkap") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_email_input")
                            )

                            if (isRegister) {
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text("Nomor telepon (opsional, 8–15 angka)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_phone_input")
                                )
                            }

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Kata sandi") },
                                supportingText = if (isRegister) {
                                    { Text("Minimal 10 karakter.") }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (passwordVisible) "Sembunyikan kata sandi" else "Tampilkan kata sandi"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )

                            if (isRegister) {
                                OutlinedTextField(
                                    value = confirm,
                                    onValueChange = { confirm = it },
                                    label = { Text("Ulangi kata sandi") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_confirm_input")
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = agreedPrivacy,
                                        onCheckedChange = { agreedPrivacy = it },
                                        colors = CheckboxDefaults.colors(checkedColor = TaranColors.RosePink),
                                        modifier = Modifier.testTag("privacy_consent_checkbox")
                                    )
                                    Text(
                                        text = "Saya menyetujui Kebijakan Privasi dan ketentuan layanan TaranMidwife.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TaranColors.Navy,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                TextButton(onClick = { showPrivacyDialog = true }) {
                                    Text("Baca Kebijakan Privasi", color = TaranColors.RosePink)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { showForgotDialog = true },
                                        modifier = Modifier.testTag("forgot_password_button")
                                    ) {
                                        Icon(
                                            Icons.Outlined.LockReset,
                                            contentDescription = null,
                                            tint = TaranColors.RosePink,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Lupa kata sandi?", color = TaranColors.RosePink)
                                    }
                                }
                            }

                            if (error != null) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TaranColors.ErrorContainer)
                                        .padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = TaranColors.ErrorRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = error!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TaranColors.ErrorRed
                                    )
                                }
                            }

                            TaranPrimaryPillButton(
                                text = if (isRegister) "Daftar" else "Masuk",
                                busy = busy,
                                onClick = {
                                    error = null
                                    if (email.trim().isEmpty() || !email.contains("@")) {
                                        error = "Masukkan email yang valid."
                                        return@TaranPrimaryPillButton
                                    }
                                    if (isRegister) {
                                        if (name.trim().isEmpty()) {
                                            error = "Nama lengkap wajib diisi."
                                            return@TaranPrimaryPillButton
                                        }
                                        val cleanPhone = phone.trim()
                                        if (cleanPhone.isNotEmpty() && !Regex("^\\+?[0-9]{8,15}$").matches(cleanPhone)) {
                                            error = "Nomor telepon harus 8–15 angka."
                                            return@TaranPrimaryPillButton
                                        }
                                        if (password.length < 10) {
                                            error = "Kata sandi minimal 10 karakter."
                                            return@TaranPrimaryPillButton
                                        }
                                        if (password != confirm) {
                                            error = "Konfirmasi kata sandi tidak sama."
                                            return@TaranPrimaryPillButton
                                        }
                                        if (!agreedPrivacy) {
                                            error = "Setujui Kebijakan Privasi untuk melanjutkan."
                                            return@TaranPrimaryPillButton
                                        }
                                    } else {
                                        if (password.isEmpty()) {
                                            error = "Kata sandi wajib diisi."
                                            return@TaranPrimaryPillButton
                                        }
                                    }
                                    scope.launch {
                                        busy = true
                                        val res = if (isRegister) {
                                            viewModel.register(
                                                name = name.trim(),
                                                email = email.trim(),
                                                password = password,
                                                confirm = confirm,
                                                phone = phone.trim().ifBlank { null },
                                                role = selectedRole.apiValue
                                            )
                                        } else {
                                            viewModel.login(email.trim(), password)
                                        }
                                        busy = false
                                        res.onFailure { ex ->
                                            error = (ex as? ApiException)?.displayMessage
                                                ?: ex.message
                                                ?: "Gagal memproses permintaan."
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_submit_button")
                            )

                            TextButton(
                                enabled = !busy,
                                onClick = {
                                    isRegister = !isRegister
                                    error = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_toggle_mode_button")
                            ) {
                                Text(
                                    text = if (isRegister) "Sudah punya akun? Masuk"
                                    else "Belum punya akun? Daftar",
                                    color = TaranColors.Navy
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(context = context, onDismiss = { showPrivacyDialog = false })
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotDialog = false },
            onForgot = { viewModel.forgotPassword(it) },
            onReset = { em, tok, pw, cf -> viewModel.resetPassword(em, tok, pw, cf) }
        )
    }

    if (showServerDialog) {
        ServerConfigDialog(
            useRemote = useRemoteApi,
            currentUrl = apiBaseUrl.ifBlank { BuildConfig.API_BASE_URL },
            onDismiss = { showServerDialog = false },
            onSave = { remote, url ->
                scope.launch {
                    viewModel.setApiBaseUrl(url)
                    viewModel.setRemoteApiMode(remote)
                    showServerDialog = false
                }
            }
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onForgot: suspend (String) -> Result<String>,
    onReset: suspend (String, String, String, String) -> Result<String>
) {
    val scope = rememberCoroutineScope()
    var stepReset by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf(initialEmail) }
    var token by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = TaranColors.SurfaceWhite,
        title = { Text(if (stepReset) "Atur Ulang Kata Sandi" else "Lupa Kata Sandi", color = TaranColors.Navy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email terdaftar") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (stepReset) {
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Token dari email") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Kata sandi baru (min 10 karakter)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it },
                        label = { Text("Ulangi kata sandi baru") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (message != null) {
                    Text(
                        text = message!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) TaranColors.ErrorRed else TaranColors.Teal
                    )
                }
                TextButton(onClick = { stepReset = !stepReset; message = null }) {
                    Text(
                        text = if (stepReset) "Minta tautan baru" else "Sudah punya token reset? Masukkan di sini",
                        color = TaranColors.RosePink
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TaranColors.RosePink),
                onClick = {
                    scope.launch {
                        busy = true
                        message = null
                        val res = if (!stepReset) {
                            onForgot(email)
                        } else {
                            onReset(email, token, newPassword, confirm)
                        }
                        busy = false
                        res.onSuccess { msg ->
                            isError = false
                            message = msg
                            if (!stepReset) stepReset = true
                        }.onFailure { ex ->
                            isError = true
                            message = (ex as? ApiException)?.displayMessage ?: ex.message
                        }
                    }
                }
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                else Text(if (stepReset) "Simpan kata sandi" else "Kirim tautan")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Tutup", color = TaranColors.Navy) }
        }
    )
}

@Composable
private fun ServerConfigDialog(
    useRemote: Boolean,
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (Boolean, String) -> Unit
) {
    var remoteEnabled by remember { mutableStateOf(useRemote) }
    var url by remember { mutableStateOf(currentUrl) }
    var urlError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TaranColors.SurfaceWhite,
        title = { Text("Mode Koneksi API", color = TaranColors.Navy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gunakan Server API HTTPS", style = MaterialTheme.typography.titleSmall, color = TaranColors.Navy)
                        Text(
                            "Matikan untuk memakai Mode Demo Lokal (data sintetis di perangkat).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TaranColors.TextSecondary
                        )
                    }
                    Switch(checked = remoteEnabled, onCheckedChange = { remoteEnabled = it })
                }
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; urlError = null },
                    enabled = remoteEnabled,
                    label = { Text("Alamat API (HTTPS)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (urlError != null) {
                    Text(urlError!!, style = MaterialTheme.typography.bodySmall, color = TaranColors.ErrorRed)
                }
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TaranColors.RosePink),
                onClick = {
                    if (remoteEnabled && !url.trim().startsWith("https://")) {
                        urlError = "Alamat server wajib menggunakan HTTPS."
                        return@Button
                    }
                    onSave(remoteEnabled, url.trim())
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = TaranColors.Navy) }
        }
    )
}
