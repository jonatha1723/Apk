package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import com.example.state.NetworkMonitor
import com.example.state.NetBufferState
import com.example.ui.components.*

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    onToggleFilter: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val isOnline by NetworkMonitor.isOnline.collectAsState()
    val isServiceActive by NetBufferState.isServiceActive.collectAsState()
    val delayMs by NetBufferState.delayMs.collectAsState()
    val blockMode by NetBufferState.blockMode.collectAsState()
    val isOverlayActive by NetBufferState.isOverlayActive.collectAsState()
    val overlayPermissionGranted by NetBufferState.overlayPermissionGranted.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                NetBufferState.updateOverlayPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        NetBufferState.updateOverlayPermission(context)
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF353A47))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            DashboardHeader()

            Spacer(modifier = Modifier.height(20.dp))

        OverlayControlCard(
            context = context,
            overlayPermissionGranted = overlayPermissionGranted,
            isOverlayActive = isOverlayActive
        )

        Spacer(modifier = Modifier.height(20.dp))

        InstructionGuideCard()

        Spacer(modifier = Modifier.height(16.dp))

        LatencyServiceToggleCard(
            isServiceActive = isServiceActive,
            onToggleFilter = onToggleFilter
        )

        Spacer(modifier = Modifier.height(16.dp))

        BlockModeSelectorCard(blockMode = blockMode)

        Spacer(modifier = Modifier.height(16.dp))

        LatencySliderCard(delayMs = delayMs)

        Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
