package com.locationjoystick.app

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object AuthManager {
    // 确认用 https
    private const val API_URL = "https://api.okoka.top/api.php"
    private const val API_TOKEN = "fd6a7cc207ea16e719a586ad0f7ff17f25e715959d9cd8ff6c0c32adea626ade"
    private const val PROJECT_ID = 1

    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
    }

    suspend fun doAuth(context: Context, username: String, password: String, isRegister: Boolean): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL(API_URL)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            
            // 伪装成浏览器，防止宝塔防火墙拦截
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0.0.0 Safari/537.36")
            
            conn.doOutput = true
            conn.connectTimeout = 15000
            conn.readTimeout = 15000

            val action = if (isRegister) "register" else "login"
            
            // 构造 JSON 请求体
            val jsonInputString = """
                {
                    "action": "$action",
                    "token": "$API_TOKEN",
                    "project_id": $PROJECT_ID,
                    "username": "$username",
                    "password": "$password",
                    "device_id": "$deviceId"
                }
            """.trimIndent()

            OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(jsonInputString)
            }

            val responseCode = conn.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                val success = json.optBoolean("success", false)
                val message = json.optString("message", "未知错误")
                return@withContext Pair(success, message)
            } else {
                return@withContext Pair(false, "服务器状态码异常: $responseCode")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext Pair(false, "异常信息: ${e.message}")
        }
    }

    // ======== 下面是新增的支付请求 ========
    suspend fun createPayment(context: Context, username: String): String? = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.okoka.top/pay.php")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            conn.doOutput = true
            conn.connectTimeout = 10000
            conn.readTimeout = 10000

            val postData = "username=${URLEncoder.encode(username, "UTF-8")}&money=0.01"
            OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(postData) }

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                if (json.optBoolean("success", false)) {
                    return@withContext json.optString("pay_url")
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext null
    }
}
