package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GoldApiSpotResponse(
    val price: Double? = null,
    val symbol: String? = null,
    val currency: String? = null,
    val updatedAt: String? = null,
    val updatedAtReadable: String? = null
)

@JsonClass(generateAdapter = true)
data class ExchangeRateResponse(
    val result: String? = null,
    val rates: Map<String, Double>? = null
)

@JsonClass(generateAdapter = true)
data class CurrencyApiXauResponse(
    val date: String? = null,
    val xau: Map<String, Double>? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartResponse(
    val chart: YahooChartBody? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartBody(
    val result: List<YahooChartResult>? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartResult(
    val timestamp: List<Long>? = null,
    val indicators: YahooChartIndicators? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartIndicators(
    val quote: List<YahooChartQuote>? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartQuote(
    val close: List<Double?>? = null
)

interface GoldMarketApi {
    @GET
    suspend fun getLiveSpotGold(@Url url: String): GoldApiSpotResponse

    @GET
    suspend fun getUsdExchangeRates(@Url url: String): ExchangeRateResponse

    @GET
    suspend fun getXauRatesByUrl(@Url url: String): CurrencyApiXauResponse

    @retrofit2.http.Headers("User-Agent: Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
    @GET
    suspend fun getYahooIntradayChart(@Url url: String): YahooChartResponse
}

object GoldNetworkClient {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val api: GoldMarketApi = Retrofit.Builder()
        .baseUrl("https://api.gold-api.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoldMarketApi::class.java)

    const val LIVE_XAU_SPOT_URL = "https://api.gold-api.com/price/XAU"
    const val LIVE_USD_FX_URL = "https://open.er-api.com/v6/latest/USD"

    const val YAHOO_GOLD_1D_PRIMARY =
        "https://query1.finance.yahoo.com/v8/finance/chart/GC=F?interval=15m&range=1d"
    const val YAHOO_GOLD_1D_FALLBACK =
        "https://query2.finance.yahoo.com/v8/finance/chart/GC=F?interval=15m&range=1d"
    const val YAHOO_INR_1D_PRIMARY =
        "https://query1.finance.yahoo.com/v8/finance/chart/INR=X?interval=15m&range=1d"
    const val YAHOO_INR_1D_FALLBACK =
        "https://query2.finance.yahoo.com/v8/finance/chart/INR=X?interval=15m&range=1d"

    fun jsDelivrXauUrl(dateTag: String): String =
        "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@$dateTag/v1/currencies/xau.min.json"

    fun cloudflareXauUrl(dateTag: String): String =
        "https://$dateTag.currency-api.pages.dev/v1/currencies/xau.min.json"
}
