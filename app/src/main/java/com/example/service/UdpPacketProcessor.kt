package com.example.service

import android.net.VpnService
import android.util.Log
import com.example.state.NetBufferState
import kotlinx.coroutines.*
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap

object UdpPacketProcessor {
    fun processUdp(
        packetBytes: ByteArray,
        readBytes: Int,
        ipHeaderLen: Int,
        fos: FileOutputStream,
        udpSockets: ConcurrentHashMap<String, DatagramSocket>,
        serviceScope: CoroutineScope,
        vpnService: VpnService,
        vpnInterfaceActive: () -> Boolean
    ) {
        val srcIp = "${packetBytes[12].toInt() and 0xFF}.${packetBytes[13].toInt() and 0xFF}.${packetBytes[14].toInt() and 0xFF}.${packetBytes[15].toInt() and 0xFF}"
        val dstIp = "${packetBytes[16].toInt() and 0xFF}.${packetBytes[17].toInt() and 0xFF}.${packetBytes[18].toInt() and 0xFF}.${packetBytes[19].toInt() and 0xFF}"

        val srcPort = ((packetBytes[ipHeaderLen].toInt() and 0xFF) shl 8) or (packetBytes[ipHeaderLen + 1].toInt() and 0xFF)
        val dstPort = ((packetBytes[ipHeaderLen + 2].toInt() and 0xFF) shl 8) or (packetBytes[ipHeaderLen + 3].toInt() and 0xFF)

        val payloadOffset = ipHeaderLen + 8
        val payloadLen = readBytes - payloadOffset

        if (payloadLen <= 0) return

        val payload = ByteArray(payloadLen)
        System.arraycopy(packetBytes, payloadOffset, payload, 0, payloadLen)

        val key = "$srcIp:$srcPort->$dstIp:$dstPort"
        val isDns = (srcPort == 53 || dstPort == 53)

        val socket = udpSockets.getOrPut(key) {
            DatagramSocket().apply {
                vpnService.protect(this) // Bypass VPN loop
                connect(InetAddress.getByName(dstIp), dstPort)

                // Reader thread for incoming server updates
                serviceScope.launch(Dispatchers.IO) {
                    val rxBuffer = ByteArray(8192)
                    try {
                        while (isActive && vpnInterfaceActive()) {
                            val rxPacket = DatagramPacket(rxBuffer, rxBuffer.size)
                            receive(rxPacket)

                            val mode = NetBufferState.blockMode.value
                            val isChoking = NetBufferState.isChoking.value

                            // Reter Download: blocks/drops incoming updates from server
                            val shouldBlockRx = !isDns && isChoking && (mode == 1 || mode == 2)

                            if (!shouldBlockRx) {
                                val rxPayload = rxPacket.data.copyOf(rxPacket.length)
                                val rawResponse = VpnPacketHelper.buildUdpPacket(
                                    srcIp = dstIp,
                                    srcPort = dstPort,
                                    dstIp = srcIp,
                                    dstPort = srcPort,
                                    payload = rxPayload
                                )
                                synchronized(fos) {
                                    fos.write(rawResponse)
                                    fos.flush()
                                }
                                NetBufferState.registerPacketsSent(1)
                            } else {
                                NetBufferState.incrementBuffered(1)
                            }
                        }
                    } catch (e: Exception) {
                        // Socket closed or VPN torn down
                    }
                }
            }
        }

        val mode = NetBufferState.blockMode.value
        val isChoking = NetBufferState.isChoking.value

        // Reter Upload: blocks/drops outgoing updates from client
        val shouldBlockTx = !isDns && isChoking && (mode == 0 || mode == 2)

        if (!shouldBlockTx) {
            try {
                val txPacket = DatagramPacket(payload, payload.size)
                socket.send(txPacket)
                NetBufferState.registerPacketsSent(1)
            } catch (e: Exception) {
                Log.e("UdpPacketProcessor", "Error sending UDP payload to server: ${e.message}")
            }
        } else {
            NetBufferState.incrementBuffered(1)
        }
    }
}
