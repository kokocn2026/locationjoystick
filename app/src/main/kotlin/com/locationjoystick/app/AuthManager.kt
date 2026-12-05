package com.locationjoystick.app

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AuthManager {
    private const val API_URL = "http://api.okoka.top/api.php"
    private const val API_TOKEN = "fd6a7cc207ea16e719a586ad0f7ff17f25e715959d9cd8ff6c0c32adea626ade"
    private const val PROJECT_ID = 1

    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
    }

    // 核心请求方法：返回 Pair(是否成功, 提示信息)
    suspend fun doAuth(context: Context, username: String, password: String, isRegister: Boolean): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL(API_URL)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            conn.connectTimeout = 8000
            conn.readTimeout = 8000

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
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext Pair(false, "网络请求失败，请检查网络")
    }
}
