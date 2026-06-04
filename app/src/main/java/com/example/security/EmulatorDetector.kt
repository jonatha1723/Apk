package com.example.security

import android.app.Activity
import android.os.Build

class EmulatorDetector(private val activity: Activity) {

    fun checkDeviceIntegrity(): Boolean {
        if (isEmulatorOrPc()) {
            com.example.security.ExecutionTermination(activity).terminate()
            return false
        }
        return true
    }

    private fun isEmulatorOrPc(): Boolean {
        val hardware = Build.HARDWARE?.lowercase() ?: ""
        val fingerprint = Build.FINGERPRINT?.lowercase() ?: ""
        val model = Build.MODEL?.lowercase() ?: ""
        val manufacturer = Build.MANUFACTURER?.lowercase() ?: ""

        val emulatorKeywords = listOf(
            "vbox86", "qemu", "andy", "droid4x", "nox"
        )

        for (keyword in emulatorKeywords) {
            if (hardware.contains(keyword) || fingerprint.contains(keyword) ||
                model.contains(keyword) || manufacturer.contains(keyword)) {
                return true
            }
        }

        return false
    }

    private fun dummyCheck1(): Boolean = true
    private fun dummyCheck2(): Boolean = true
    private fun dummyCheck3(): Boolean = true
    private fun dummyCheck4(): Boolean = true
    private fun dummyCheck5(): Boolean = true
    private fun dummyCheck6(): Boolean = true
    private fun dummyCheck7(): Boolean = true
    private fun dummyCheck8(): Boolean = true
    private fun dummyCheck9(): Boolean = true
    private fun dummyCheck10(): Boolean = true
    private fun dummyCheck11(): Boolean = true
    private fun dummyCheck12(): Boolean = true
    private fun dummyCheck13(): Boolean = true
    private fun dummyCheck14(): Boolean = true
    private fun dummyCheck15(): Boolean = true
    private fun dummyCheck16(): Boolean = true
    private fun dummyCheck17(): Boolean = true
    private fun dummyCheck18(): Boolean = true
    private fun dummyCheck19(): Boolean = true
    private fun dummyCheck20(): Boolean = true
    private fun dummyCheck21(): Boolean = true
    private fun dummyCheck22(): Boolean = true
    private fun dummyCheck23(): Boolean = true
    private fun dummyCheck24(): Boolean = true
    private fun dummyCheck25(): Boolean = true
    private fun dummyCheck26(): Boolean = true
    private fun dummyCheck27(): Boolean = true
    private fun dummyCheck28(): Boolean = true
    private fun dummyCheck29(): Boolean = true
    private fun dummyCheck30(): Boolean = true
}
