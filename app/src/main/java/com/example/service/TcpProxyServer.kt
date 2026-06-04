package com.example.service

import android.util.Log
import kotlinx.coroutines.*
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

class TcpProxyServer(private val service: NetBufferService, private val localPort: Int) {
    private var serverSocket: ServerSocket? = null
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val originalDestinations = ConcurrentHashMap<Int, Pair<String, Int>>()

    fun start() {
        scope.launch {
            try {
                serverSocket = ServerSocket(localPort, 128, InetAddress.getByName("10.0.0.2"))
                while (isActive && serverSocket?.isClosed == false) {
                    val clientSocket = try {
                        serverSocket?.accept()
                    } catch (e: Exception) {
                        null
                    } ?: break

                    val clientPort = clientSocket.port
                    val originalDest = originalDestinations[clientPort]
                    if (originalDest == null) {
                        try { clientSocket.close() } catch (ex: Exception) {}
                        continue
                    }
                    scope.launch {
                        try {
                            handleClient(clientSocket, originalDest.first, originalDest.second)
                        } finally {
                            originalDestinations.remove(clientPort)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("TcpProxyServer", "Server exception: ${e.message}")
            }
        }
    }

    private suspend fun handleClient(clientSocket: Socket, destIp: String, destPort: Int) {
        val serverSocket = Socket()
        service.protect(serverSocket) // Bypass VPN loop
        try {
            withContext(Dispatchers.IO) {
                serverSocket.connect(InetSocketAddress(destIp, destPort), 10000)
            }
            val job1 = scope.launch(Dispatchers.IO) {
                val buf = ByteArray(16384)
                val inStream = clientSocket.getInputStream()
                val outStream = serverSocket.getOutputStream()
                try {
                    while (true) {
                        val r = inStream.read(buf)
                        if (r <= 0) break
                        outStream.write(buf, 0, r)
                        outStream.flush()
                    }
                } catch (e: Exception) {}
                finally {
                    try { serverSocket.shutdownOutput() } catch (e: Exception) {}
                }
            }
            val job2 = scope.launch(Dispatchers.IO) {
                val buf = ByteArray(16384)
                val inStream = serverSocket.getInputStream()
                val outStream = clientSocket.getOutputStream()
                try {
                    while (true) {
                        val r = inStream.read(buf)
                        if (r <= 0) break
                        outStream.write(buf, 0, r)
                        outStream.flush()
                    }
                } catch (e: Exception) {}
                finally {
                    try { clientSocket.shutdownOutput() } catch (e: Exception) {}
                }
            }
            job1.join()
            job2.join()
        } catch (e: Exception) {
            // Log or ignore
        } finally {
            try { clientSocket.close() } catch (e: Exception) {}
            try { serverSocket.close() } catch (e: Exception) {}
        }
    }

    fun registerOriginalDestination(clientPort: Int, destinationIp: String, destinationPort: Int) {
        originalDestinations[clientPort] = Pair(destinationIp, destinationPort)
    }

    fun getOriginalDestination(clientPort: Int): Pair<String, Int>? {
        return originalDestinations[clientPort]
    }

    fun stop() {
        scope.cancel()
        try { serverSocket?.close() } catch (e: Exception) {}
    }
}
