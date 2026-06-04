package com.example.service

data class PacketMock(
    val timestamp: Long,
    val size: Int,
    val data: ByteArray
)

object VpnPacketHelper {
    fun buildUdpPacket(srcIp: String, srcPort: Int, dstIp: String, dstPort: Int, payload: ByteArray): ByteArray {
        val ipLen = 20 + 8 + payload.size
        val packet = ByteArray(ipLen)

        // IPv4 Header
        packet[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
        packet[1] = 0x00.toByte() // TOS
        packet[2] = ((ipLen shr 8) and 0xFF).toByte()
        packet[3] = (ipLen and 0xFF).toByte()
        packet[4] = 0x00.toByte() // Identification
        packet[5] = 0x00.toByte()
        packet[6] = 0x40.toByte() // Flags (Don't Fragment)
        packet[7] = 0x00.toByte()
        packet[8] = 0x40.toByte() // TTL (64)
        packet[9] = 17.toByte()  // Protocol UDP

        // Source and Destination IPs
        val srcParts = srcIp.split(".")
        val dstParts = dstIp.split(".")
        if (srcParts.size == 4 && dstParts.size == 4) {
            for (i in 0..3) {
                packet[12 + i] = srcParts[i].toInt().toByte()
                packet[16 + i] = dstParts[i].toInt().toByte()
            }
        }

        // Compute IP Checksum
        val checksum = computeIpChecksum(packet, 20)
        packet[10] = ((checksum shr 8) and 0xFF).toByte()
        packet[11] = (checksum and 0xFF).toByte()

        // UDP Header
        val udpOffset = 20
        packet[udpOffset] = ((srcPort shr 8) and 0xFF).toByte()
        packet[udpOffset + 1] = (srcPort and 0xFF).toByte()
        packet[udpOffset + 2] = ((dstPort shr 8) and 0xFF).toByte()
        packet[udpOffset + 3] = (dstPort and 0xFF).toByte()

        val udpLen = 8 + payload.size
        packet[udpOffset + 4] = ((udpLen shr 8) and 0xFF).toByte()
        packet[udpOffset + 5] = (udpLen and 0xFF).toByte()
        packet[udpOffset + 6] = 0x00.toByte() // Checksum 0 (disabled)
        packet[udpOffset + 7] = 0x00.toByte()

        // Payload
        System.arraycopy(payload, 0, packet, 28, payload.size)
        return packet
    }

    fun computeIpChecksum(header: ByteArray, length: Int): Int {
        header[10] = 0
        header[11] = 0
        var sum = 0
        var i = 0
        while (i < length) {
            val word = ((header[i].toInt() and 0xFF) shl 8) or (header[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        while (sum shr 16 != 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return (sum.inv()) and 0xFFFF
    }

    fun computeTcpChecksum(packet: ByteArray, ipHeaderLen: Int, tcpLen: Int): Int {
        var sum = 0
        sum += ((packet[12].toInt() and 0xFF) shl 8) or (packet[13].toInt() and 0xFF)
        sum += ((packet[14].toInt() and 0xFF) shl 8) or (packet[15].toInt() and 0xFF)
        sum += ((packet[16].toInt() and 0xFF) shl 8) or (packet[17].toInt() and 0xFF)
        sum += ((packet[18].toInt() and 0xFF) shl 8) or (packet[19].toInt() and 0xFF)
        sum += 6
        sum += tcpLen

        val checksumOffset = ipHeaderLen + 16
        packet[checksumOffset] = 0
        packet[checksumOffset + 1] = 0

        var i = ipHeaderLen
        val end = ipHeaderLen + tcpLen
        while (i < end - 1) {
            val word = ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if (i == end - 1) {
            val word = (packet[i].toInt() and 0xFF) shl 8
            sum += word
        }
        while (sum shr 16 != 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return (sum.inv()) and 0xFFFF
    }
}
