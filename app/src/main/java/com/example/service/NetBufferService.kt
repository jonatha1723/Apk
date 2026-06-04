package com.example.service

import android.content.Intent
import android.net.VpnService
import android.os.IBinder
import com.example.state.NetBufferState
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentLinkedQueue

class NetBufferService : VpnService() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var simulationJob: Job? = null
    private var tunnelManager: VpnTunnelManager? = null
    private val packetQueue = ConcurrentLinkedQueue<PacketMock>()

    companion object {
        const val ACTION_STOP = "com.example.service.STOP"
    }

    override fun onBind(intent: Intent?): IBinder? {
        return if (intent != null && "android.net.VpnService" == intent.action) {
            super.onBind(intent)
        } else {
            null
        }
    }

    override fun onCreate() {
        super.onCreate()
        VpnNotificationHelper.createNotificationChannel(this)
        tunnelManager = VpnTunnelManager(this, serviceScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopService()
            return START_NOT_STICKY
        }

        VpnNotificationHelper.startForegroundCompat(this)
        startVpnEngine()
        return START_STICKY
    }

    private fun startVpnEngine() {
        NetBufferState.setServiceActive(true)
        val tm = tunnelManager ?: return
        simulationJob = VpnSimulationEngine.startSimulationLoop(
            scope = serviceScope,
            packetQueue = packetQueue,
            establishVpn = { tm.establish() },
            closeVpn = { tm.close() }
        )
    }

    private fun stopService() {
        NetBufferState.setServiceActive(false)
        simulationJob?.cancel()
        packetQueue.clear()
        tunnelManager?.close()
        stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        stopService()
        serviceScope.cancel()
        super.onDestroy()
    }
}
