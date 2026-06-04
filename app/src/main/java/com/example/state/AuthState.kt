package com.example.state

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.auth.AuthApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AuthStatus {
    LOADING,
    AUTHENTICATED,
    UNAUTHENTICATED,
    ERROR
}

object AuthState {
    private val _authStatus = MutableStateFlow(AuthStatus.LOADING)
    val authStatus: StateFlow<AuthStatus> = _authStatus.asStateFlow()
    
    var lastErrorMessage: String = ""

    private var prefs: SharedPreferences? = null
    private var appCtx: Context? = null

    fun init(context: Context) {
        appCtx = context.applicationContext
        prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val savedKey = prefs?.getString("login_key", null)
        
        if (!savedKey.isNullOrEmpty()) {
            CoroutineScope(Dispatchers.IO).launch {
                delay(2000)
                validateWithServer(savedKey)
            }
        } else {
            _authStatus.value = AuthStatus.UNAUTHENTICATED
        }
    }

    private fun validateWithServer(key: String) {
        CoroutineScope(Dispatchers.IO).launch {
            _authStatus.value = AuthStatus.LOADING
            val result = AuthApi.validateKey(key, appCtx)
            android.util.Log.d("AuthState", "Validation result: $result")
            if (result.isValid) {
                _authStatus.value = AuthStatus.AUTHENTICATED
            } else {
                if (result.status == "revoked" || result.status == "invalid") {
                    logout() // Chave banida ou inválida, forçar logout
                } else {
                    // Erro de rede ou outro problema.
                    android.util.Log.e("AuthState", "Network error or other issue: ${result.message}")
                    lastErrorMessage = result.message
                    _authStatus.value = AuthStatus.ERROR
                }
            }
        }
    }


    fun setAccessGranted(key: String) {
        prefs?.edit()?.putString("login_key", key)?.apply()
        validateWithServer(key)
    }

    fun logout() {
        prefs?.edit()?.remove("login_key")?.apply()
        _authStatus.value = AuthStatus.UNAUTHENTICATED
    }
}
