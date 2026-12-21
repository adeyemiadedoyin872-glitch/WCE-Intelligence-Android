package com.wce.intelligence

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WceSignalResult(
    val signal: String,
    val strategy: String,
    val market: String,
    val expiry: Int,
    val strength: Int,
    val signalId: String,
    val candleTime: String,
    val zoneWarning: String,
    val details: JSONObject,
    val candles: JSONArray
)

object SignalApi {
    suspend fun generate(
        context: Context,
        strategy: String,
        asset: String,
        expiry: Int
    ): WceSignalResult = withContext(Dispatchers.IO) {

        val key = SecureKeyStore.load(context)
            ?: throw IllegalStateException("Secure pairing required. Pair the app in Settings.")

        var connection: HttpURLConnection? = null

        try {
            connection = URL("http://127.0.0.1:8765/api/signal")
                .openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 60000
            connection.setRequestProperty("X-WCE-App-Key", key)
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")

            val request = JSONObject()
                .put("strategy", strategy)
                .put("asset", asset)
                .put("expiry", expiry)

            connection.outputStream.use {
                it.write(request.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val response = JSONObject(responseText)

            if (code !in 200..299) {
                throw IllegalStateException(
                    response.optString("error").ifBlank {
                        "Signal request failed (HTTP $code)."
                    }
                )
            }

            WceSignalResult(
                signal = response.optString("signal", "WAIT").uppercase(),
                strategy = response.optString("strategy", strategy),
                market = response.optString("market", asset),
                expiry = response.optInt("expiry", expiry),
                strength = response.optInt("strength", 0),
                signalId = response.optString("signal_id"),
                candleTime = response.optString("candle_time"),
                zoneWarning = response.optString("zone_warning"),
                details = response.optJSONObject("details") ?: JSONObject(),
                candles = response.optJSONArray("candles") ?: JSONArray()
            )
        } finally {
            connection?.disconnect()
        }
    }
}
