package com.example.ui.auth

import android.webkit.JavascriptInterface

class WebAppInterface(private val onAccessGrantedCallback: (String) -> Unit) {
    @JavascriptInterface
    fun onAccessGranted(key: String) {
        onAccessGrantedCallback(key)
    }
}
