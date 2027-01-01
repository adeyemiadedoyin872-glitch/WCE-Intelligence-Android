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
    val signalTime: String,
    val stake: Double? = null,
    val payoutRate: Double? = null,
    val pnl: Double? = null,
    val settledAt: String? = null
)

data class WcePerformanceRecord(
    val signalId: String,
    val strategy: String,
    val market: String,
    val direction: String,
    val outcome: String,
    val stake: Double?,
    val payoutRate: Double?,
    val pnl: Double?,
    val settledAt: String?,
    val source: String
)

data class WceScanCandidate(
    val market: String,
    val signal: String,
    val strength: Int,
    val strategy: String,
    val expiry: Int,
    val zoneWarning: String?,
    val signalId: String,
    val candleTime: String
)

data class WceScanResult(
    val strategy: String,
    val marketMode: String,
    val expiry: Int,
    val scanned: Int,
    val unavailable: Int,
    val candidates: List<WceScanCandidate>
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
                                signalTime = item.optString("signal_time"),
                                stake = item.optDouble("stake", Double.NaN)
                                    .takeIf { item.has("stake") && !item.isNull("stake") && it.isFinite() },
                                payoutRate = item.optDouble("payout_rate", Double.NaN)
                                    .takeIf { item.has("payout_rate") && !item.isNull("payout_rate") && it.isFinite() },
                                pnl = item.optDouble("pnl", Double.NaN)
                                    .takeIf { item.has("pnl") && !item.isNull("pnl") && it.isFinite() },
                                settledAt = item.optString("settled_at")
                                    .takeIf { it.isNotBlank() && it != "null" }
                            )
                        )
                    }
                }
            } finally {
                connection?.disconnect()
            }
        }

    suspend fun loadAnalytics(context: Context): List<WcePerformanceRecord> =
        withContext(Dispatchers.IO) {
            val key = SecureKeyStore.load(context)
                ?: throw IllegalStateException("Secure pairing required. Pair the app in Settings.")

            var connection: HttpURLConnection? = null
            try {
                connection = URL("http://127.0.0.1:8765/api/analytics")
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
                    throw IllegalStateException(
                        response.optString("error", "Analytics request failed (HTTP $code).")
                    )
                }

                val records = response.optJSONArray("records") ?: JSONArray()

                fun optionalDouble(item: JSONObject, field: String): Double? {
                    if (!item.has(field) || item.isNull(field)) return null
                    val value = item.optDouble(field, Double.NaN)
                    return value.takeIf { it.isFinite() }
                }

                buildList {
                    for (i in 0 until records.length()) {
                        val item = records.optJSONObject(i) ?: continue
                        add(
                            WcePerformanceRecord(
                                signalId = item.optString("signal_id"),
                                strategy = item.optString("strategy"),
                                market = item.optString("market"),
                                direction = item.optString("direction"),
                                outcome = item.optString("outcome").uppercase(),
                                stake = optionalDouble(item, "stake"),
                                payoutRate = optionalDouble(item, "payout_rate"),
                                pnl = optionalDouble(item, "pnl"),
                                settledAt = item.optString("settled_at")
                                    .takeIf { it.isNotBlank() && it != "null" },
                                source = item.optString("source")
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
        outcome: String,
        stake: Double? = null,
        payoutRate: Double? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val result = outcome.uppercase()
        require(result in listOf("WIN", "LOSS", "DRAW", "WAIT")) {
            "Result must be WIN, LOSS, DRAW or WAIT."
        }
        if (result == "WIN" || result == "LOSS" || result == "DRAW") {
            require(stake != null && stake.isFinite() && stake > 0) {
                "Enter a valid stake greater than zero."
            }
        }
        if (result == "WIN") {
            require(payoutRate != null && payoutRate.isFinite() && payoutRate > 0 && payoutRate <= 100) {
                "Enter a valid payout percentage above 0 and no more than 100."
            }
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
                .put("outcome", result)

            if (result == "WIN" || result == "LOSS" || result == "DRAW") request.put("stake", stake)
            if (result == "WIN") request.put("payout_rate", payoutRate)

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


    suspend fun scan(
        context: Context,
        strategy: String,
        marketMode: String,
        expiry: Int
    ): WceScanResult = withContext(Dispatchers.IO) {

        val key = SecureKeyStore.load(context)
            ?: throw IllegalStateException("Secure pairing required. Pair the app in Settings.")

        var connection: HttpURLConnection? = null

        try {
            connection = URL("http://127.0.0.1:8765/api/scan")
                .openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 600000
            connection.setRequestProperty("X-WCE-App-Key", key)
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")

            val request = JSONObject()
                .put("strategy", strategy)
                .put("market_mode", marketMode)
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

            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val response = JSONObject(body)

            if (code !in 200..299) {
                throw IllegalStateException(
                    response.optString("error").ifBlank {
                        "Market scan failed (HTTP $code)."
                    }
                )
            }

            val items = response.optJSONArray("candidates") ?: JSONArray()
            val candidates = mutableListOf<WceScanCandidate>()

            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                candidates.add(
                    WceScanCandidate(
                        market = item.optString("market"),
                        signal = item.optString("signal", "WAIT").uppercase(),
                        strength = item.optInt("strength", 0),
                        strategy = item.optString("strategy", strategy),
                        expiry = item.optInt("expiry", expiry),
                        zoneWarning = item.optString("zone_warning").takeIf { it.isNotBlank() && it != "null" },
                        signalId = item.optString("signal_id"),
                        candleTime = item.optString("candle_time")
                    )
                )
            }

            WceScanResult(
                strategy = response.optString("strategy", strategy),
                marketMode = response.optString("market_mode", marketMode),
                expiry = response.optInt("expiry", expiry),
                scanned = response.optInt("scanned", 0),
                unavailable = response.optInt("unavailable", 0),
                candidates = candidates
            )
        } finally {
            connection?.disconnect()
        }
    }


    private suspend fun executionRequest(
        context: Context,
        path: String,
        method: String,
        payload: JSONObject? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        val key = SecureKeyStore.load(context)
            ?: throw IllegalStateException("Secure pairing required. Pair the app in Settings.")

        var connection: HttpURLConnection? = null

        try {
            connection = URL("http://127.0.0.1:8765$path")
                .openConnection() as HttpURLConnection

            connection.requestMethod = method
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.setRequestProperty("X-WCE-App-Key", key)
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")

            if (method == "POST") {
                connection.doOutput = true
                connection.outputStream.use {
                    it.write((payload ?: JSONObject()).toString().toByteArray(Charsets.UTF_8))
                }
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val response = if (body.isBlank()) JSONObject() else JSONObject(body)

            if (code !in 200..299) {
                throw IllegalStateException(
                    response.optString("error").ifBlank {
                        response.optString("reason").ifBlank {
                            "Execution request failed (HTTP $code)."
                        }
                    }
                )
            }

            response
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun startExecutionSession(
        context: Context,
        strategy: String,
        asset: String,
        expiry: Int,
        targetStart: Double,
        targetStop: Double,
        fixedStake: Double
    ): JSONObject = executionRequest(
        context,
        "/api/execution/start-session",
        "POST",
        JSONObject()
            .put("strategy", strategy)
            .put("asset", asset)
            .put("expiry", expiry)
            .put("target_start", targetStart)
            .put("target_stop", targetStop)
            .put("fixed_stake", fixedStake)
    )

    suspend fun loadExecutionStatus(context: Context): JSONObject =
        executionRequest(context, "/api/execution", "GET")

    suspend fun loadDisciplineStatus(context: Context): JSONObject =
        executionRequest(context, "/api/discipline", "GET")

    suspend fun stopExecution(context: Context): JSONObject =
        executionRequest(context, "/api/execution/stop", "POST")

}
