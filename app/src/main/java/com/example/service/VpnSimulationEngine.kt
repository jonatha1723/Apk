package com.example.service

import com.example.state.NetBufferState
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentLinkedQueue

object VpnSimulationEngine {
    fun startSimulationLoop(
        scope: CoroutineScope,
        packetQueue: ConcurrentLinkedQueue<PacketMock>,
        establishVpn: () -> Unit,
        closeVpn: () -> Unit
    ): Job {
        return scope.launch {
            var lastChokingState = false
            while (isActive) {
                val delayMs = NetBufferState.delayMs.value
                val isChoking = NetBufferState.isChoking.value
                val mode = NetBufferState.blockMode.value

                // Keep VPN connected continuously when choking is active
                val shouldBeVpnActive = isChoking

                // Adjust VPN tunnel connection on demand based on dynamic filtering activity
                if (shouldBeVpnActive != lastChokingState) {
                    lastChokingState = shouldBeVpnActive
                    if (shouldBeVpnActive) {
                        establishVpn()
                    } else {
                        closeVpn()
                    }
                }

                if (isChoking) {
                    // Generate simulate packets to hold (representing the blocked traffic direction)
                    val simulatedPacketSize = (40..140).random()
                    packetQueue.add(
                        PacketMock(
                            timestamp = System.currentTimeMillis(),
                            size = simulatedPacketSize,
                            data = ByteArray(simulatedPacketSize)
                        )
                    )
                    NetBufferState.incrementBuffered(1)

                    // Companion packets in the unblocked direction continue passing through
                    if (mode == 0) {
                        // Mode 0: Reter Upload. You don't send updates, but continue receiving other players' packets!
                        launch {
                            val rxCount = (1..2).random()
                            if (delayMs > 0) {
                                delay(delayMs.toLong())
                            }
                            NetBufferState.registerPacketsSent(rxCount)
                        }
                    } else if (mode == 1) {
                        // Mode 1: Reter Download. You keep uploading actions, but don't receive others.
                        launch {
                            val txCount = (1..2).random()
                            if (delayMs > 0) {
                                delay(delayMs.toLong())
                            }
                            NetBufferState.registerPacketsSent(txCount)
                        }
                    }
                    // Mode 2: Bloqueio Total (UP & DOWN). Total choke, absolutely nothing goes through.

                    delay(30)
                } else {
                    // Normal state or Flush queue
                    if (packetQueue.isNotEmpty()) {
                        val packetList = mutableListOf<PacketMock>()
                        while (packetQueue.isNotEmpty()) {
                            val pkt = packetQueue.poll()
                            if (pkt != null) {
                                packetList.add(pkt)
                            }
                        }
                        // Delayed transmission (Simulation of packet release)
                        launch {
                            if (delayMs > 0) {
                                delay(delayMs.toLong())
                            }
                            NetBufferState.registerPacketsSent(packetList.size)
                        }
                    } else {
                        // Regular lightweight packets passing through with normal configured delay
                        val packetCount = (1..3).random()
                        launch {
                            if (delayMs > 0) {
                                delay(delayMs.toLong())
                            }
                            NetBufferState.registerPacketsSent(packetCount)
                        }
                        delay(120) // regular passive stream
                    }
                }

                // Update real-time stats
                NetBufferState.updateMetricsHistory()
                delay(60) // loop pacing to maintain 0% CPU bottleneck
            }
        }
    }
}
