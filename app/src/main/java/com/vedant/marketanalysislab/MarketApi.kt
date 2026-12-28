package com.vedant.marketanalysislab
import com.google.gson.JsonObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.QueryMap
import java.time.LocalDate
import java.time.ZoneOffset

interface AlphaVantageService {
 @GET("query") suspend fun query(@QueryMap parameters: Map<String,String>): JsonObject
}
object MarketApi {
 private val service: AlphaVantageService by lazy {
  Retrofit.Builder().baseUrl("https://www.alphavantage.co/")
   .addConverterFactory(GsonConverterFactory.create()).build().create(AlphaVantageService::class.java)
 }
 suspend fun dailyCandles(symbol: String, apiKey: String): List<Candle> {
  val response = service.query(mapOf("function" to "TIME_SERIES_DAILY","symbol" to symbol.trim().uppercase(),"outputsize" to "compact","apikey" to apiKey.trim()))
  val series = response.getAsJsonObject("Time Series (Daily)") ?: throw IllegalStateException(
   response.get("Note")?.asString ?: response.get("Information")?.asString ?: response.get("Error Message")?.asString ?: "No data returned; check symbol and API key.")
  return series.entrySet().mapNotNull { (date, values) ->
   try {
    val v=values.asJsonObject
    Candle(LocalDate.parse(date).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
     v.get("1. open").asDouble,v.get("2. high").asDouble,v.get("3. low").asDouble,v.get("4. close").asDouble,v.get("5. volume").asDouble)
   } catch (_: Exception) { null }
  }.sortedBy { it.timestamp }
 }
}