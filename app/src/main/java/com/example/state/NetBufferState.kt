package com.example.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

object NetBufferState {
    private val _isServiceActive = MutableStateFlow(false)
    val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

    private val _delayMs = MutableStateFlow(100) // Default 100ms
    val delayMs: StateFlow<Int> = _delayMs.asStateFlow()

    // 0: Reter Upload, 1: Reter Download, 2: Bloquear Todos (Filtro Total)
    private val _blockMode = MutableStateFlow(0)
    val blockMode: StateFlow<Int> = _blockMode.asStateFlow()

    // Choke means packets are held in buffer
    private val _isChoking = MutableStateFlow(false)
    val isChoking: StateFlow<Boolean> = _isChoking.asStateFlow()

    private val _isOverlayActive = MutableStateFlow(false)
    val isOverlayActive: StateFlow<Boolean> = _isOverlayActive.asStateFlow()

    private val _packetsBuffered = MutableStateFlow(0)
    val packetsBuffered: StateFlow<Int> = _packetsBuffered.asStateFlow()

    private val _packetsSent = MutableStateFlow(0)
    val packetsSent: StateFlow<Int> = _packetsSent.asStateFlow()

    private val _burstsFlushed = MutableStateFlow(0)
    val burstsFlushed: StateFlow<Int> = _burstsFlushed.asStateFlow()

    private val _packetsHistory = MutableStateFlow<List<Float>>(List(30) { 0f })
    val packetsHistory: StateFlow<List<Float>> = _packetsHistory.asStateFlow()

    private val _bufferedHistory = MutableStateFlow<List<Float>>(List(30) { 0f })
    val bufferedHistory: StateFlow<List<Float>> = _bufferedHistory.asStateFlow()

    fun setServiceActive(active: Boolean) {
        _isServiceActive.value = active
        _packetsBuffered.value = 0
        _isChoking.value = false
    }

    fun setDelayMs(ms: Int) {
        _delayMs.value = ms.coerceIn(0, 500)
    }

    fun setBlockMode(mode: Int) {
        _blockMode.value = mode.coerceIn(0, 2)
    }

    fun setChoking(choking: Boolean) {
        _isChoking.value = choking
        if (!choking && _packetsBuffered.value > 0) {
            // Flush!
            val count = _packetsBuffered.value
            _packetsSent.value += count
            _packetsBuffered.value = 0
            _burstsFlushed.value += 1
        }
    }

    fun setOverlayActive(active: Boolean) {
        _isOverlayActive.value = active
    }

    private val _overlayPermissionGranted = MutableStateFlow(false)
    val overlayPermissionGranted: StateFlow<Boolean> = _overlayPermissionGranted.asStateFlow()

    private val _shouldAutoStartOverlay = MutableStateFlow(false)
    val shouldAutoStartOverlay: StateFlow<Boolean> = _shouldAutoStartOverlay.asStateFlow()

    fun setShouldAutoStartOverlay(should: Boolean) {
        _shouldAutoStartOverlay.value = should
    }

    fun updateOverlayPermission(context: android.content.Context) {
        val granted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.provider.Settings.canDrawOverlays(context)
        } else {
            true
        }
        _overlayPermissionGranted.value = granted
    }

    fun incrementBuffered(count: Int = 1) {
        if (_isServiceActive.value) {
            _packetsBuffered.value += count
        }
    }

    fun registerPacketsSent(count: Int) {
        if (_isServiceActive.value) {
            _packetsSent.value += count
        }
    }

    fun updateMetricsHistory() {
        if (!_isServiceActive.value) {
            _packetsHistory.value = List(30) { 0f }
            _bufferedHistory.value = List(30) { 0f }
            return
        }

        // Add current points to history and drop oldest
        val currentSent = _packetsSent.value.toFloat()
        val currentBuffered = _packetsBuffered.value.toFloat()

        val newSent = _packetsHistory.value.toMutableList()
        newSent.removeAt(0)
        newSent.add(currentSent.coerceAtMost(100f)) // Normalised max representation
        _packetsHistory.value = newSent

        val newBuffered = _bufferedHistory.value.toMutableList()
        newBuffered.removeAt(0)
        newBuffered.add(currentBuffered.coerceAtMost(100f))
        _bufferedHistory.value = newBuffered

        // Slow release reset for sent stats representation
        _packetsSent.value = (_packetsSent.value / 2).coerceAtLeast(0)
    }
}
