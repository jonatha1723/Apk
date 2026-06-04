package com.example.config

import android.app.Activity
import android.content.pm.PackageManager
import kotlin.system.exitProcess

class AppLayoutMetrics {
    fun measureLayout(activity: Activity) {
        try {
            // Verify if critical classes are still in the application
            // If they are missing or deleted, this will throw a NoClassDefFoundError 
            val h1 = com.example.security.UrlHashChecker().hashCode()
            val h2 = com.example.security.EmulatorDetector(activity).hashCode()
            
            // Verify the APK signature dynamically (hidden check)
            val packageInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                activity.packageManager.getPackageInfo(
                    activity.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                activity.packageManager.getPackageInfo(
                    activity.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }
            
            val sigValid = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.signingInfo != null
            } else {
                packageInfo.signatures?.isNotEmpty() == true
            }

            if (!sigValid || h1 == 0 && h2 == 0) {
                resetLayout(activity)
            }
        } catch (t: Throwable) {
            resetLayout(activity)
        }
    }

    private fun resetLayout(activity: Activity) {
        activity.finishAffinity()
        android.os.Process.killProcess(android.os.Process.myPid())
        exitProcess(0)
    }
}
