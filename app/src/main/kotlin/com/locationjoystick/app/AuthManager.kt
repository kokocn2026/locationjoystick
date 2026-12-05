package com.locationjoystick.app

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AuthManager {
    // 你的卡密后台接口
    private const val API_URL = "http://api.okoka.top/api.php"
    // 你的 API Key
    private const val API_TOKEN = "fd6a7cc207ea16e719a586ad0f7ff17f25e715959d9cd8ff6c0c32adea626ade"
    // 你的项目 ID
    private const val PROJECT_ID = 1

    // 获取设备唯一码（防白嫖核心）
    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
    }

    // 核心验证方法（后续咱们会往这里传账号密码，现在先写死测试）
    suspend fun checkAuth(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL(API_URL)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            conn.connectTimeout = 8000
            conn.readTimeout = 8000

            // 这里咱们先构造一个登录请求测试。假设用户名是 testuser，密码 123456
            // 后面会改成用户在界面上输入的
            val jsonInputString = """
                {
                    "action": "login",
                    "project_id": $PROJECT_ID,
                    "username": "testuser",
                    "password": "123456",
                    "device_id": "$deviceId"
                }
            """.trimIndent()

            OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(jsonInputString)
            }

            val responseCode = conn.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                // 简单粗暴的判断：服务器返回内容里有没有 "success":true
                return@withContext response.contains("\"success\":true")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext false // 网络差、服务器挂了、账号密码错，一律拦截
    }
}
