package com.example

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.service.NetBufferService
import com.example.service.OverlayWindowService
import com.example.state.AuthState
import com.example.state.NetBufferState
import com.example.ui.DashboardScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.components.OfflineScreen
import com.example.ui.theme.MyApplicationTheme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import com.example.service.SecurityHelper
import com.example.state.NetworkMonitor
import com.example.state.AuthStatus

class MainActivity : ComponentActivity() {

    private val vpnPrepareLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startFilterService()
        } else {
            Toast.makeText(this, "Permissão de VPN recusada.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (!SecurityHelper.performSecurityCheck(this)) {
            finish()
            return
        }
        
        com.example.config.AppLayoutMetrics().measureLayout(this)
        
        AuthState.init(this)
        NetworkMonitor.startMonitoring(this)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF353A47)),
                    contentColor = Color.White
                ) { innerPadding ->
                    val isOnline by NetworkMonitor.isOnline.collectAsState()
                    val authStatus by AuthState.authStatus.collectAsState()
                    
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Main Content
                        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                            when (authStatus) {
                                AuthStatus.LOADING -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(Color(0xFF353A47)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = Color(0xFF00E676))
                                    }
                                }
                                AuthStatus.AUTHENTICATED -> {
                                    DashboardScreen(
                                        modifier = Modifier.fillMaxSize(),
                                        onToggleFilter = { active ->
                                            if (active) {
                                                prepareAndStartVpn()
                                            } else {
                                                stopFilterService()
                                            }
                                        }
                                    )
                                }
                                AuthStatus.UNAUTHENTICATED -> {
                                    AuthScreen(
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                AuthStatus.ERROR -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(Color(0xFF353A47)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.foundation.layout.Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(24.dp)
                                        ) {
                                            androidx.compose.material3.Text(
                                                text = "Erro de Conexão",
                                                color = Color.Red,
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                fontSize = 18.sp
                                            )
                                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                                            androidx.compose.material3.Text(
                                                text = AuthState.lastErrorMessage,
                                                color = Color.White,
                                                fontSize = 14.sp
                                            )
                                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                                            androidx.compose.material3.Button(
                                                onClick = { AuthState.logout() },
                                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
                                            ) {
                                                androidx.compose.material3.Text("Tentar Novamente", color = Color.Black)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Offline Message Overlay
                        if (!isOnline) {
                            OfflineScreen(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(10f)
                            )
                        }
                    }
                }
            }
        }
    }

    private fun prepareAndStartVpn() {
        val vpnIntent = VpnService.prepare(this)
        if (vpnIntent != null) {
            vpnPrepareLauncher.launch(vpnIntent)
        } else {
            startFilterService()
        }
    }

    private fun startFilterService() {
        val startIntent = Intent(this, NetBufferService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(startIntent)
        } else {
            startService(startIntent)
        }
    }

    private fun stopFilterService() {
        val stopIntent = Intent(this, NetBufferService::class.java).apply {
            action = NetBufferService.ACTION_STOP
        }
        startService(stopIntent)
    }

    override fun onResume() {
        super.onResume()
        NetBufferState.updateOverlayPermission(this)
        if (NetBufferState.shouldAutoStartOverlay.value) {
            if (NetBufferState.overlayPermissionGranted.value) {
                NetBufferState.setShouldAutoStartOverlay(false)
                val serviceIntent = Intent(this, OverlayWindowService::class.java)
                startService(serviceIntent)
            }
        }
    }
}
