package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.TaranAmbientBackground
import com.example.ui.components.TaranPrimaryPillButton
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PartnerShell
import com.example.ui.screens.PatientShell
import com.example.ui.theme.TaranColors
import com.example.ui.theme.TaranMidwifeTheme
import com.example.ui.viewmodel.AuthState
import com.example.ui.viewmodel.TaranViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            TaranMidwifeTheme {
                val vm: TaranViewModel = viewModel()
                val authState by vm.authState.collectAsStateWithLifecycle()

                when (val state = authState) {
                    AuthState.Loading -> {
                        TaranAmbientBackground {
                            Scaffold(containerColor = Color.Transparent) { padding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(padding),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = TaranColors.RosePink)
                                }
                            }
                        }
                    }
                    AuthState.SignedOut -> AuthScreen(viewModel = vm)
                    is AuthState.SignedIn -> {
                        when (state.user.role.lowercase()) {
                            "patient" -> PatientShell(user = state.user, viewModel = vm)
                            "partner" -> PartnerShell(user = state.user, viewModel = vm)
                            else -> {
                                TaranAmbientBackground {
                                    Scaffold(containerColor = Color.Transparent) { padding ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(padding)
                                                .padding(24.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "Peran akun (${state.user.role}) hanya dapat diakses melalui dashboard admin web.",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = TaranColors.Navy,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            TaranPrimaryPillButton(text = "Keluar", onClick = { vm.logout() })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
