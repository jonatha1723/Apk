package com.example.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(modifier: Modifier = Modifier) {
    var isWebViewLoading by remember { mutableStateOf(true) }
    var minDelayPassed by remember { mutableStateOf(false) }
    var pageFinishedLoading by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        delay(4000) // 4 segundos de carregamento antes de revelar
        minDelayPassed = true
    }

    LaunchedEffect(pageFinishedLoading) {
        if (pageFinishedLoading) {
            delay(1000) // espera 1 segundo extra após carregar
            isWebViewLoading = false
        } else {
            isWebViewLoading = true
        }
    }
    
    val showLoading = isWebViewLoading || !minDelayPassed
    
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF353A47))) {
        AuthWebViewComponent(
            url = AuthApi.getBaseUrl(), // URL ofuscada
            onPageStarted = { pageFinishedLoading = false },
            onPageFinished = { pageFinishedLoading = true },
            onAccessGranted = { key ->
                com.example.state.AuthState.setAccessGranted(key)
            }
        )
        
        if (showLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF353A47)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color(0xFF00E676))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Carregando...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
