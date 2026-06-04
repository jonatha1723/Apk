package com.example.service

import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import kotlinx.coroutines.*
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.net.DatagramSocket
import java.util.concurrent.ConcurrentHashMap

class VpnTunnelManager(private val service: NetBufferService, private val serviceScope: CoroutineScope) {
    var vpnInterface: ParcelFileDescriptor? = null
    private var packetProxyJob: Job? = null
    private var tcpProxyServer: TcpProxyServer? = null
    private val tcpPort = 19999

    fun establish() {
        if (vpnInterface != null) return
        try {
            val vpnIntent = VpnService.prepare(service)
            if (vpnIntent == null) {
                val builder = service.Builder()
                    .setSession("NetBuffer Core")
                    .addAddress("10.0.0.2", 24)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer("8.8.8.8")
                    .setMtu(1500)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    builder.addDisallowedApplication(service.packageName)
                }

                vpnInterface = builder.establish()
                Log.d("VpnTunnelManager", "VPN Tunnel established successfully: $vpnInterface")
                startPacketProxy()
            }
        } catch (e: Exception) {
            Log.e("VpnTunnelManager", "Failed establishing VPN interface: ${e.message}")
        }
    }

    fun close() {
        stopPacketProxy()
        if (vpnInterface != null) {
            try {
                vpnInterface?.close()
                Log.d("VpnTunnelManager", "VPN Tunnel closed safely")
            } catch (e: Exception) {
                Log.e("VpnTunnelManager", "Error closing VPN interface: ${e.message}")
            }
            vpnInterface = null
        }
    }

    private fun startPacketProxy() {
        val pfd = vpnInterface ?: return
        val fis = FileInputStream(pfd.fileDescriptor)
        val fos = FileOutputStream(pfd.fileDescriptor)

        tcpProxyServer = TcpProxyServer(service, tcpPort)
        tcpProxyServer?.start()

        packetProxyJob = serviceScope.launch(Dispatchers.IO) {
            val buffer = ByteBuffer.allocate(32767)
            val fileChannel = fis.channel
            val udpSockets = ConcurrentHashMap<String, DatagramSocket>()

            try {
                while (isActive && vpnInterface != null) {
                    buffer.clear()
                    val readBytes = try {
                        fileChannel.read(buffer)
                    } catch (e: Exception) {
                        break
                    }
                    if (readBytes <= 0) {
                        delay(1)
                        continue
                    }

                    buffer.flip()
                    val packetBytes = ByteArray(readBytes)
                    buffer.get(packetBytes)

                    if (packetBytes[0].toInt() shr 4 == 4) { // IPv4
                        val protocol = packetBytes[9].toInt() and 0xFF
                        val ipHeaderLen = (packetBytes[0].toInt() and 0x0F) * 4

                        if (protocol == 17) { // UDP
                            UdpPacketProcessor.processUdp(
                                packetBytes, readBytes, ipHeaderLen, fos, udpSockets,
                                serviceScope, service, vpnInterfaceActive = { vpnInterface != null }
                            )
                        } else if (protocol == 6) { // TCP
                            TcpPacketProcessor.processTcp(
                                packetBytes, readBytes, ipHeaderLen, fos, tcpProxyServer, tcpPort
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("VpnTunnelManager", "Exception inside VPN packet proxy: ${e.message}")
            } finally {
                for (socket in udpSockets.values) {
                    try { socket.close() } catch (e: Exception) {}
                }
                udpSockets.clear()
            }
        }
    }

    private fun stopPacketProxy() {
        packetProxyJob?.cancel()
        packetProxyJob = null
        tcpProxyServer?.stop()
        tcpProxyServer = null
    }
}
