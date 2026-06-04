package com.example.ui.auth

import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ValidationResult(
    val isValid: Boolean,
    val status: String,
    val message: String
)

object AuthApi {
    
    // URL do Servidor (Nova URL)
    private const val BASE_URL = "https://ais-pre-sv4avejq5bjwkipyf6ub2v-49975429625.us-east1.run.app/"
    private const val VALIDATE_URL = "https://ais-pre-sv4avejq5bjwkipyf6ub2v-49975429625.us-east1.run.app/api/validate"

    fun getBaseUrl(): String {
        return BASE_URL
    }

    private fun getValidateUrl(): String {
        return VALIDATE_URL
    }

    suspend fun validateKey(key: String, context: android.content.Context? = null): ValidationResult = withContext(Dispatchers.IO) {
        try {
            val urlString = getValidateUrl()
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            
            val cookieManager = android.webkit.CookieManager.getInstance()
            val cookies = cookieManager.getCookie(urlString)
            if (cookies != null) {
                connection.setRequestProperty("Cookie", cookies)
            }
            
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.doOutput = true
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            val jsonParam = JSONObject()
            jsonParam.put("key", key)

            // Informações do Dispositivo
            val androidId = context?.let { 
                android.provider.Settings.Secure.getString(it.contentResolver, android.provider.Settings.Secure.ANDROID_ID)
            } ?: "unknown"
            
            jsonParam.put("device_id", androidId)
            jsonParam.put("architecture", android.os.Build.SUPPORTED_ABIS.joinToString(","))
            jsonParam.put("hardware", android.os.Build.HARDWARE)
            jsonParam.put("fingerprint", android.os.Build.FINGERPRINT)
            jsonParam.put("model", android.os.Build.MODEL)
            jsonParam.put("manufacturer", android.os.Build.MANUFACTURER)

            val os = connection.outputStream
            val writer = OutputStreamWriter(os, "UTF-8")
            writer.write(jsonParam.toString())
            writer.flush()
            writer.close()
            os.close()

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == 400 || responseCode == 401 || responseCode == 403) {
                val inputStream = if (responseCode == HttpURLConnection.HTTP_OK) connection.inputStream else connection.errorStream
                val responseString = inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                android.util.Log.d("AuthApi", "Response content[$responseCode]: $responseString")
                
                if (responseString.isNullOrBlank()) {
                    return@withContext ValidationResult(false, "error", "Servidor retornou resposta vazia.")
                }

                // Verifica se a resposta não é JSON, mas sim HTML (captive portal/intercepção)
                if (responseString.contains("<html", ignoreCase = true) || responseString.contains("<!DOCTYPE html", ignoreCase = true)) {
                    Log.e("AuthApi", "Redirect or Captive Portal detected. Response: $responseString")
                    return@withContext ValidationResult(false, "error", "Parece que você está em uma rede Wi-Fi que precisa de autenticação ou que está bloqueando a conexão. Verifique sua conexão ou tente usar outra rede.")
                }
                
                // Exemplo de resposta: {"valid": true, "status": "active", "message": "Chave válida..."}
                return@withContext try {
                    val jsonResponse = JSONObject(responseString)
                    val isValid = jsonResponse.optBoolean("valid", false)
                    val status = jsonResponse.optString("status", "")
                    val message = jsonResponse.optString("message", "")
                    
                    ValidationResult(isValid, status, message)
                } catch (e: org.json.JSONException) {
                    Log.e("AuthApi", "JSON Parse error. Response: $responseString", e)
                    ValidationResult(false, "error", "Falha de comunicação: Formato de resposta inválido.")
                }
            } else {
                ValidationResult(false, "error", "Network error (Code: $responseCode)")
            }
        } catch (e: org.json.JSONException) {
            Log.e("AuthApi", "JSON Parse error", e)
            ValidationResult(false, "error", "Falha de comunicação com o servidor. Resposta inválida da API.")
        } catch (e: Exception) {
            Log.e("AuthApi", "Validation error", e)
            ValidationResult(false, "error", "Erro de conexão: ${e.message ?: "Desconhecido"}")
        }
    }
}
