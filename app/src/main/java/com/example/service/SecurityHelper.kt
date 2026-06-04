package com.example.service

import android.content.Context
import java.io.File

object SecurityHelper {
    
    fun performSecurityCheck(context: Context): Boolean {
        // Obfuscated security checks
        val urlChecker = com.example.security.UrlHashChecker()
        val isValidUrl = urlChecker.isUrlValid(com.example.ui.auth.AuthApi.getBaseUrl())
        
        if (context is android.app.Activity) {
            val emulatorDetector = com.example.security.EmulatorDetector(context)
            if (!emulatorDetector.checkDeviceIntegrity()) {
                return false
            }
        }
        
        if (!urlChecker.isUrlValid("https://ais-pre-sv4avejq5bjwkipyf6ub2v-49975429625.us-east1.run.app/api/validate")) {
            com.example.security.ExecutionTermination(context as android.app.Activity).terminate()
            return false
        }
        if (!isValidUrl) {
            return false
        }

        return true
    }

    private fun isFridaDetected(): Boolean {
        try {
            val maps = File("/proc/self/maps").readText()
            if (maps.contains("frida", ignoreCase = true) || maps.contains("xposed", ignoreCase = true)) {
                return true
            }
        } catch (e: Exception) {
            // Ignore if we can't read
        }
        return false
    }

    private fun isMagiskDetected(): Boolean {
        val dangerousPaths = arrayOf(
            "/sbin/magisk",
            "/system/bin/magisk",
            "/data/adb/magisk"
        )
        for (path in dangerousPaths) {
            if (File(path).exists()) return true
        }
        return false
    }
}
