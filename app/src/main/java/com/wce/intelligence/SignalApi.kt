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


data class WceJournalRecord(
    val signalId: String,
    val strategy: String,
    val market: String,
    val direction: String,
    val expiry: Int,
    val strength: Int,
    val status: String,
    val outcome: String?,
    val createdAt: String,
    val signalTime: String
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

    suspend fun loadJournal(context: Context): List<WceJournalRecord> =
        withContext(Dispatchers.IO) {
            val key = SecureKeyStore.load(context)
                ?: throw IllegalStateException("Secure pairing required. Pair the app in Settings.")

            var connection: HttpURLConnection? = null
            try {
                connection = URL("http://127.0.0.1:8765/api/journal")
                    .openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 20000
                connection.setRequestProperty("X-WCE-App-Key", key)

                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val response = JSONObject(body)

                if (code !in 200..299) {
                    throw IllegalStateException(response.optString("error", "Journal request failed (HTTP $code)."))
                }

                val records = response.optJSONArray("records") ?: JSONArray()
                buildList {
                    for (i in 0 until records.length()) {
                        val item = records.optJSONObject(i) ?: continue
                        add(
                            WceJournalRecord(
                                signalId = item.optString("signal_id"),
                                strategy = item.optString("strategy"),
                                market = item.optString("market"),
                                direction = item.optString("direction"),
                                expiry = item.optInt("expiry"),
                                strength = item.optInt("strength"),
                                status = item.optString("status"),
                                outcome = item.optString("outcome").takeIf { it.isNotBlank() && it != "null" },
                                createdAt = item.optString("created_at"),
                                signalTime = item.optString("signal_time")
                            )
                        )
                    }
                }
            } finally {
                connection?.disconnect()
            }
        }

    suspend fun saveManualResult(
        context: Context,
        signalId: String,
        outcome: String
    ): Boolean = withContext(Dispatchers.IO) {
        require(outcome.uppercase() in listOf("WIN", "LOSS", "WAIT")) {
            "Result must be WIN, LOSS or WAIT."
        }

        val key = SecureKeyStore.load(context)
            ?: throw IllegalStateException("Secure pairing required. Pair the app in Settings.")

        var connection: HttpURLConnection? = null
        try {
            connection = URL("http://127.0.0.1:8765/api/journal/result")
                .openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 20000
            connection.setRequestProperty("X-WCE-App-Key", key)
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")

            val request = JSONObject()
                .put("signal_id", signalId)
                .put("outcome", outcome.uppercase())

            connection.outputStream.use {
                it.write(request.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val error = JSONObject(body).optString("error", "Could not save result (HTTP $code).")
                throw IllegalStateException(error)
            }

            JSONObject(body).optBoolean("saved", false)
        } finally {
            connection?.disconnect()
        }
    }


    suspend fun deleteWaitSignals(context: Context, signalId: String? = null): Int =
        withContext(Dispatchers.IO) {
            val key = SecureKeyStore.load(context)
                ?: throw IllegalStateException("Secure pairing required. Pair the app in Settings.")

            var connection: HttpURLConnection? = null
            try {
                connection = URL("http://127.0.0.1:8765/api/journal/delete-wait")
                    .openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.connectTimeout = 10000
                connection.readTimeout = 20000
                connection.setRequestProperty("X-WCE-App-Key", key)
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")

                val request = JSONObject()
                if (signalId != null) request.put("signal_id", signalId)

                connection.outputStream.use {
                    it.write(request.toString().toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                if (code !in 200..299) {
                    throw IllegalStateException(JSONObject(body).optString("error", "Could not delete WAIT signals (HTTP $code)."))
                }

                JSONObject(body).optInt("deleted", 0)
            } finally {
                connection?.disconnect()
            }
        }

}
