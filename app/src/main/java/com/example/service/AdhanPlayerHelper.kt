package com.example.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object AdhanPlayerHelper {
    suspend fun resolveRedirect(url: String): String = withContext(Dispatchers.IO) {
        try {
            var currentUrl = url
            var count = 0
            while (count < 8) {
                val urlObj = URL(currentUrl)
                val conn = urlObj.openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.requestMethod = "GET"
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                
                try {
                    val responseCode = conn.responseCode
                    if (responseCode in 300..399) {
                        val loc = conn.getHeaderField("Location")
                        if (!loc.isNullOrEmpty()) {
                            currentUrl = if (loc.startsWith("http://") || loc.startsWith("https://")) {
                                loc
                            } else {
                                URL(urlObj, loc).toString()
                            }
                            count++
                            continue
                        }
                    }
                    break
                } finally {
                    conn.disconnect()
                }
            }
            currentUrl
        } catch (e: Exception) {
            e.printStackTrace()
            url
        }
    }
}
