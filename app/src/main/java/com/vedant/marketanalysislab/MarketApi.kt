package com.vedant.marketanalysislab

import com.google.gson.JsonObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.QueryMap
import java.time.LocalDate
import java.time.ZoneOffset

enum class AssetCategory(val label: String) {
    STOCKS("Stocks"),
    FOREX("Forex"),
    CRYPTO("Crypto")
}

interface AlphaVantageService {
    @GET("query")
    suspend fun query(@QueryMap parameters: Map<String, String>): JsonObject
}

object MarketApi {
    private val service: AlphaVantageService by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.alphavantage.co/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AlphaVantageService::class.java)
    }

    suspend fun dailyCandles(
        symbol: String,
        apiKey: String,
        category: AssetCategory
    ): List<Candle> {
        val normalized = symbol.trim().uppercase()
        require(normalized.isNotBlank()) { "Enter a ticker symbol." }
        require(apiKey.isNotBlank()) { "Enter your Alpha Vantage API key." }

        val parameters = linkedMapOf(
            "apikey" to apiKey.trim(),
            "outputsize" to "compact"
        )
        val seriesKey: String

        when (category) {
            AssetCategory.STOCKS -> {
                require(Regex("^[A-Z0-9.\\-]+$").matches(normalized)) {
                    "For stocks, enter a symbol such as AAPL or IBM."
                }
                parameters["function"] = "TIME_SERIES_DAILY"
                parameters["symbol"] = normalized
                seriesKey = "Time Series (Daily)"
            }
            AssetCategory.FOREX -> {
                val pair = normalized.replace('-', '/').split('/')
                require(pair.size == 2 && pair.all { it.matches(Regex("^[A-Z]{3}$")) }) {
                    "For forex, use a pair such as EUR/USD."
                }
                parameters["function"] = "FX_DAILY"
                parameters["from_symbol"] = pair[0]
                parameters["to_symbol"] = pair[1]
                seriesKey = "Time Series FX (Daily)"
            }
            AssetCategory.CRYPTO -> {
                val pair = normalized.replace('-', '/').split('/')
                require(pair.size == 2 && pair[0].matches(Regex("^[A-Z0-9]{2,12}$")) &&
                    pair[1].matches(Regex("^[A-Z]{3}$"))) {
                    "For crypto, use a pair such as BTC/USD."
                }
                parameters["function"] = "DIGITAL_CURRENCY_DAILY"
                parameters["symbol"] = pair[0]
                parameters["market"] = pair[1]
                seriesKey = "Time Series (Digital Currency Daily)"
            }
        }

        val response = service.query(parameters)
        throwIfProviderError(response)

        val series = response.getAsJsonObject(seriesKey)
            ?: throw IllegalStateException(
                "Alpha Vantage returned no $category daily series. Check the symbol, market, API plan, and provider limits."
            )

        val candles = series.entrySet().mapNotNull { (date, element) ->
            try {
                val values = element.asJsonObject
                fun number(key: String): Double =
                    values.get(key)?.asString?.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Missing or invalid $key")

                val open: Double
                val high: Double
                val low: Double
                val close: Double
                val volume: Double

                when (category) {
                    AssetCategory.STOCKS -> {
                        open = number("1. open")
                        high = number("2. high")
                        low = number("3. low")
                        close = number("4. close")
                        volume = number("5. volume")
                    }
                    AssetCategory.FOREX -> {
                        open = number("1. open")
                        high = number("2. high")
                        low = number("3. low")
                        close = number("4. close")
                        volume = 0.0
                    }
                    AssetCategory.CRYPTO -> {
                        val quote = parameters.getValue("market")
                        open = number("1a. open ($quote)")
                        high = number("2a. high ($quote)")
                        low = number("3a. low ($quote)")
                        close = number("4a. close ($quote)")
                        volume = number("5. volume")
                    }
                }

                val timestamp = LocalDate.parse(date)
                    .atStartOfDay()
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()
                if (listOf(open, high, low, close, volume).any { !it.isFinite() } ||
                    low > minOf(open, close) || high < maxOf(open, close) || high < low) {
                    null
                } else {
                    Candle(timestamp, open, high, low, close, volume)
                }
            } catch (_: Exception) {
                null
            }
        }.sortedBy { it.timestamp }

        if (candles.isEmpty()) {
            throw IllegalStateException("The provider returned no valid daily candles for $normalized.")
        }
        return candles
    }

    private fun throwIfProviderError(response: JsonObject) {
        val message = listOf("Error Message", "Information", "Note")
            .firstNotNullOfOrNull { key ->
                response.get(key)?.takeUnless { it.isJsonNull }?.asString
                    ?.takeIf { it.isNotBlank() }?.let { "$key: $it" }
            }
        if (message != null) throw IllegalStateException(message)
    }
}
