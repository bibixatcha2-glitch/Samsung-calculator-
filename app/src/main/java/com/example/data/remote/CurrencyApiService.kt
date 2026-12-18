package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET

@JsonClass(generateAdapter = true)
data class ExchangeRateResponse(
    @Json(name = "result") val result: String? = null,
    @Json(name = "base_code") val baseCode: String? = null,
    @Json(name = "rates") val rates: Map<String, Double> = emptyMap()
)

interface CurrencyApiService {
    @GET("v6/latest/USD")
    suspend fun getUsdRates(): ExchangeRateResponse
}
