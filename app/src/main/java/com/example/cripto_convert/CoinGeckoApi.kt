package com.example.cripto_convert



import retrofit2.http.GET
import retrofit2.http.Query

interface CoinGeckoApi {
    @GET("simple/price")
    suspend fun getPrices(
        @Query("ids") ids: String,              // bitcoin, ethereum, cardano, dogecoin
        @Query("vs_currencies") vsCurrencies: String // usd, eur, brl
    ): Map<String, Map<String, Double>>
}
