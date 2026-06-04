package com.example.service

import androidx.compose.runtime.*
import com.example.state.NetBufferState

@Composable
fun FloatingPanelContent(
    onDrag: (Int, Int) -> Unit,
    onClose: () -> Unit
) {
    var isMinimized by remember { mutableStateOf(false) }
    val isChoking by NetBufferState.isChoking.collectAsState()
    val isServiceActive by NetBufferState.isServiceActive.collectAsState()

    if (isMinimized) {
        MinimizedPanel(
            isChoking = isChoking,
            isServiceActive = isServiceActive,
            onDrag = onDrag,
            onExpand = { isMinimized = false }
        )
    } else {
        ExpandedPanel(
            isChoking = isChoking,
            isServiceActive = isServiceActive,
            onDrag = onDrag,
            onMinimize = { isMinimized = true },
            onClose = onClose
        )
    }
}
