package com.example.service

import java.io.FileOutputStream

object TcpPacketProcessor {
    fun processTcp(
        packetBytes: ByteArray,
        readBytes: Int,
        ipHeaderLen: Int,
        fos: FileOutputStream,
        tcpProxyServer: TcpProxyServer?,
        tcpPort: Int
    ) {
        val srcIp = "${packetBytes[12].toInt() and 0xFF}.${packetBytes[13].toInt() and 0xFF}.${packetBytes[14].toInt() and 0xFF}.${packetBytes[15].toInt() and 0xFF}"
        val dstIp = "${packetBytes[16].toInt() and 0xFF}.${packetBytes[17].toInt() and 0xFF}.${packetBytes[18].toInt() and 0xFF}.${packetBytes[19].toInt() and 0xFF}"

        val srcPort = ((packetBytes[ipHeaderLen].toInt() and 0xFF) shl 8) or (packetBytes[ipHeaderLen + 1].toInt() and 0xFF)
        val dstPort = ((packetBytes[ipHeaderLen + 2].toInt() and 0xFF) shl 8) or (packetBytes[ipHeaderLen + 3].toInt() and 0xFF)

        if (srcPort != tcpPort && dstPort != tcpPort) {
            // Client to Server: Register original destination & redirect to local ServerSocket
            tcpProxyServer?.registerOriginalDestination(srcPort, dstIp, dstPort)

            packetBytes[16] = 10
            packetBytes[17] = 0
            packetBytes[18] = 0
            packetBytes[19] = 2

            packetBytes[ipHeaderLen + 2] = ((tcpPort shr 8) and 0xFF).toByte()
            packetBytes[ipHeaderLen + 3] = (tcpPort and 0xFF).toByte()

            val ipChecksum = VpnPacketHelper.computeIpChecksum(packetBytes, ipHeaderLen)
            packetBytes[10] = ((ipChecksum shr 8) and 0xFF).toByte()
            packetBytes[11] = (ipChecksum and 0xFF).toByte()

            val tcpLen = readBytes - ipHeaderLen
            val tcpChecksum = VpnPacketHelper.computeTcpChecksum(packetBytes, ipHeaderLen, tcpLen)
            packetBytes[ipHeaderLen + 16] = ((tcpChecksum shr 8) and 0xFF).toByte()
            packetBytes[ipHeaderLen + 17] = (tcpChecksum and 0xFF).toByte()

            synchronized(fos) {
                try {
                    fos.write(packetBytes)
                    fos.flush()
                } catch (e: Exception) {}
            }
        } else if (srcPort == tcpPort) {
            // Server to Client: Redirect source IP & Port back to original dest
            val originalDest = tcpProxyServer?.getOriginalDestination(dstPort)
            if (originalDest != null) {
                val realIp = originalDest.first
                val realPort = originalDest.second

                val parts = realIp.split(".")
                if (parts.size == 4) {
                    packetBytes[12] = parts[0].toInt().toByte()
                    packetBytes[13] = parts[1].toInt().toByte()
                    packetBytes[14] = parts[2].toInt().toByte()
                    packetBytes[15] = parts[3].toInt().toByte()
                }

                packetBytes[ipHeaderLen] = ((realPort shr 8) and 0xFF).toByte()
                packetBytes[ipHeaderLen + 1] = (realPort and 0xFF).toByte()

                val ipChecksum = VpnPacketHelper.computeIpChecksum(packetBytes, ipHeaderLen)
                packetBytes[10] = ((ipChecksum shr 8) and 0xFF).toByte()
                packetBytes[11] = (ipChecksum and 0xFF).toByte()

                val tcpLen = readBytes - ipHeaderLen
                val tcpChecksum = VpnPacketHelper.computeTcpChecksum(packetBytes, ipHeaderLen, tcpLen)
                packetBytes[ipHeaderLen + 16] = ((tcpChecksum shr 8) and 0xFF).toByte()
                packetBytes[ipHeaderLen + 17] = (tcpChecksum and 0xFF).toByte()

                synchronized(fos) {
                    try {
                        fos.write(packetBytes)
                        fos.flush()
                    } catch (e: Exception) {}
                }
            }
        }
    }
}
