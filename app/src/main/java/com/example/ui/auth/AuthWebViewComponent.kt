package com.example.ui.auth

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AuthWebViewComponent(
    url: String,
    onPageStarted: () -> Unit,
    onPageFinished: () -> Unit,
    onAccessGranted: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                
                val jsInterface = WebAppInterface { key ->
                    post { onAccessGranted(key) }
                }
                addJavascriptInterface(jsInterface, "AndroidBridge")
                
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        onPageStarted()
                        super.onPageStarted(view, url, favicon)
                    }
                    
                    override fun onPageFinished(view: WebView?, url: String?) {
                        onPageFinished()
                        super.onPageFinished(view, url)
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val requestUrl = request?.url?.toString() ?: ""
                        if (requestUrl.startsWith("netbuffer://access-granted")) {
                            val key = request?.url?.getQueryParameter("key") ?: "unknown"
                            post { onAccessGranted(key) }
                            return true
                        }
                        return super.shouldOverrideUrlLoading(view, request)
                    }
                }
                loadUrl(url)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
