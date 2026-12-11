package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class GoldRepository(context: Context) {
    private val api = GoldNetworkClient.api
    val cache = GoldCacheStore(context.applicationContext)

    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val shortLabelFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    private val monthYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM ''yy", Locale.US)

    fun getCachedSnapshot(): GoldSnapshot? = cache.loadSnapshot()?.copy(isCached = true)

    fun getCachedHistory(range: ChartRange): List<HistoricalPoint>? {
        val env = cache.loadHistory(range) ?: return null
        return env.points.takeIf { it.size >= 2 }
    }

    suspend fun fetchLiveSnapshot(): Result<GoldSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val liveSpotDeferred = async {
                    runCatching { api.getLiveSpotGold(GoldNetworkClient.LIVE_XAU_SPOT_URL) }.getOrNull()
                }
                val liveFxDeferred = async {
                    runCatching { api.getUsdExchangeRates(GoldNetworkClient.LIVE_USD_FX_URL) }.getOrNull()
                }
                val latestCdnDeferred = async { fetchXauForDateTag("latest") }
                val yesterdayTag = dateTagDaysAgo(1)
                val twoDaysAgoTag = dateTagDaysAgo(2)
                val prevCdnDeferred = async {
                    fetchXauForDateTag(yesterdayTag) ?: fetchXauForDateTag(twoDaysAgoTag)
                }

                val spotResp = liveSpotDeferred.await()
                val fxResp = liveFxDeferred.await()
                val latestCdn = latestCdnDeferred.await()
                val prevCdn = prevCdnDeferred.await()

                val cdnLatestUsd = latestCdn?.xau?.get("usd")?.takeIf { it > 500.0 }
                val cdnLatestInr = latestCdn?.xau?.get("inr")?.takeIf { it > 40_000.0 }

                val liveXauUsd = spotResp?.price?.takeIf { it > 500.0 }
                    ?: cdnLatestUsd
                    ?: throw IllegalStateException("Live gold spot quote unavailable")

                val derivedCdnFx = if (cdnLatestUsd != null && cdnLatestInr != null && cdnLatestUsd > 0.0) {
                    cdnLatestInr / cdnLatestUsd
                } else {
                    null
                }

                val liveUsdToInr = fxResp?.rates?.get("INR")?.takeIf { it > 40.0 }
                    ?: derivedCdnFx
                    ?: throw IllegalStateException("USD/INR exchange rate unavailable")

                val prevUsd = prevCdn?.xau?.get("usd")?.takeIf { it > 500.0 } ?: liveXauUsd
                val prevInr = prevCdn?.xau?.get("inr")?.takeIf { it > 40_000.0 }
                val prevFx = if (prevInr != null && prevUsd > 0.0) prevInr / prevUsd else liveUsdToInr

                val source = if (spotResp?.price != null && fxResp?.rates?.get("INR") != null) {
                    "Live Spot • XAU/USD & INR"
                } else {
                    "Global Bullion Feed"
                }

                val snapshot = GoldSnapshot(
                    xauUsdPerOz = liveXauUsd,
                    usdToInr = liveUsdToInr,
                    previousXauUsdPerOz = prevUsd,
                    previousUsdToInr = prevFx,
                    timestampMillis = System.currentTimeMillis(),
                    sourceLabel = source,
                    isCached = false
                )
                cache.saveSnapshot(snapshot)
                snapshot
            }
        }
    }

    private val intradayTimeFormat: SimpleDateFormat
        get() = SimpleDateFormat("h:mm a", Locale.getDefault())

    private val intradayDetailFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    suspend fun fetchHistory(
        range: ChartRange,
        liveSnapshot: GoldSnapshot? = null,
        forceRefresh: Boolean = false
    ): Result<List<HistoricalPoint>> = withContext(Dispatchers.IO) {
        if (range == ChartRange.DAY_1) {
            return@withContext fetchIntraday1D(liveSnapshot, forceRefresh)
        }

        val cached = cache.loadHistory(range)
        val cacheAgeMs = cached?.let { System.currentTimeMillis() - it.savedAtMillis } ?: Long.MAX_VALUE
        // Reuse cached historical daily closes if less than 2 hours old (append live quote on top)
        if (!forceRefresh && cached != null && cached.points.size >= 4 && cacheAgeMs < 2 * 60 * 60 * 1000L) {
            val merged = appendLivePoint(cached.points, liveSnapshot)
            return@withContext Result.success(merged)
        }

        runCatching {
            val dates = buildSampleDates(range)
            val fetched = coroutineScope {
                dates.map { (dateTag, displayLabel) ->
                    async {
                        val response = fetchXauForDateTag(dateTag)
                        val usd = response?.xau?.get("usd")?.takeIf { it > 500.0 }
                        val inr = response?.xau?.get("inr")?.takeIf { it > 40_000.0 }
                        if (usd != null && inr != null) {
                            HistoricalPoint(
                                dateIso = dateTag,
                                label = displayLabel,
                                xauUsdPerOz = usd,
                                xauInrPerOz = inr,
                                usdToInr = inr / usd
                            )
                        } else {
                            null
                        }
                    }
                }.awaitAll().filterNotNull().sortedBy { it.dateIso }
            }

            if (fetched.size < 2) {
                if (cached != null && cached.points.size >= 2) {
                    return@runCatching appendLivePoint(cached.points, liveSnapshot)
                }
                throw IllegalStateException("Insufficient historical data received")
            }

            cache.saveHistory(range, fetched)
            appendLivePoint(fetched, liveSnapshot)
        }
    }

    private suspend fun fetchIntraday1D(
        liveSnapshot: GoldSnapshot?,
        forceRefresh: Boolean
    ): Result<List<HistoricalPoint>> = runCatching {
        val cached = cache.loadHistory(ChartRange.DAY_1)
        val cacheAgeMs = cached?.let { System.currentTimeMillis() - it.savedAtMillis } ?: Long.MAX_VALUE
        if (!forceRefresh && cached != null && cached.points.size >= 4 && cacheAgeMs < 2 * 60 * 1000L) {
            return@runCatching appendIntradayLivePoint(cached.points, liveSnapshot)
        }

        val (goldSeries, fxSeries) = coroutineScope {
            val goldDeferred = async {
                fetchYahooSeries(
                    GoldNetworkClient.YAHOO_GOLD_1D_PRIMARY,
                    GoldNetworkClient.YAHOO_GOLD_1D_FALLBACK
                )
            }
            val fxDeferred = async {
                fetchYahooSeries(
                    GoldNetworkClient.YAHOO_INR_1D_PRIMARY,
                    GoldNetworkClient.YAHOO_INR_1D_FALLBACK
                )
            }
            goldDeferred.await() to fxDeferred.await()
        }

        val fallbackFx = liveSnapshot?.usdToInr ?: cache.loadSnapshot()?.usdToInr ?: 84.5

        if (goldSeries.size >= 2) {
            // Downsample evenly to ~36 clean points for crisp Bezier rendering & scrubbing
            val sampled = downsampleSeries(goldSeries, maxPoints = 36)
            // Anchor COMEX futures close gently to live XAU/USD spot so the 1D curve meets the live ticker cleanly
            val lastFutures = sampled.last().second
            val spotRatio = if (liveSnapshot != null && lastFutures > 500.0) {
                (liveSnapshot.xauUsdPerOz / lastFutures).coerceIn(0.95, 1.05)
            } else {
                1.0
            }

            val points = sampled.map { (epochSec, futuresUsd) ->
                val date = Date(epochSec * 1000L)
                val fxAtTime = nearestValueForTimestamp(fxSeries, epochSec) ?: fallbackFx
                val spotUsd = futuresUsd * spotRatio
                HistoricalPoint(
                    dateIso = intradayDetailFormat.format(date),
                    label = intradayTimeFormat.format(date),
                    xauUsdPerOz = spotUsd,
                    xauInrPerOz = spotUsd * fxAtTime,
                    usdToInr = fxAtTime
                )
            }

            cache.saveHistory(ChartRange.DAY_1, points)
            return@runCatching appendIntradayLivePoint(points, liveSnapshot)
        }

        // If intraday feed unavailable (e.g. market closed / transient limit), use cached 1D or prev close -> live
        if (cached != null && cached.points.size >= 2) {
            return@runCatching appendIntradayLivePoint(cached.points, liveSnapshot)
        }

        val snap = liveSnapshot ?: cache.loadSnapshot()
            ?: throw IllegalStateException("1D intraday data currently unavailable")

        val prevTime = Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000L)
        val nowTime = Date(snap.timestampMillis)
        listOf(
            HistoricalPoint(
                dateIso = intradayDetailFormat.format(prevTime),
                label = "Prev Close",
                xauUsdPerOz = snap.previousXauUsdPerOz,
                xauInrPerOz = snap.previousXauUsdPerOz * snap.previousUsdToInr,
                usdToInr = snap.previousUsdToInr
            ),
            HistoricalPoint(
                dateIso = intradayDetailFormat.format(nowTime),
                label = "Live",
                xauUsdPerOz = snap.xauUsdPerOz,
                xauInrPerOz = snap.xauUsdPerOz * snap.usdToInr,
                usdToInr = snap.usdToInr
            )
        )
    }

    private suspend fun fetchYahooSeries(
        primaryUrl: String,
        fallbackUrl: String
    ): List<Pair<Long, Double>> {
        val response = runCatching { api.getYahooIntradayChart(primaryUrl) }.getOrNull()
            ?: runCatching { api.getYahooIntradayChart(fallbackUrl) }.getOrNull()
            ?: return emptyList()

        val result = response.chart?.result?.firstOrNull() ?: return emptyList()
        val timestamps = result.timestamp.orEmpty()
        val closes = result.indicators?.quote?.firstOrNull()?.close.orEmpty()
        val count = minOf(timestamps.size, closes.size)

        val pairs = mutableListOf<Pair<Long, Double>>()
        for (i in 0 until count) {
            val price = closes[i]
            if (price != null && price > 0.0) {
                pairs.add(timestamps[i] to price)
            }
        }
        return pairs
    }

    private fun downsampleSeries(
        series: List<Pair<Long, Double>>,
        maxPoints: Int
    ): List<Pair<Long, Double>> {
        if (series.size <= maxPoints) return series
        val step = (series.size - 1).toDouble() / (maxPoints - 1).toDouble()
        return (0 until maxPoints).map { idx ->
            val sourceIdx = (idx * step).toInt().coerceIn(0, series.lastIndex)
            series[sourceIdx]
        }
    }

    private fun nearestValueForTimestamp(
        series: List<Pair<Long, Double>>,
        targetEpochSec: Long
    ): Double? {
        if (series.isEmpty()) return null
        return series.minByOrNull { kotlin.math.abs(it.first - targetEpochSec) }?.second
    }

    private fun appendIntradayLivePoint(
        intraday: List<HistoricalPoint>,
        liveSnapshot: GoldSnapshot?
    ): List<HistoricalPoint> {
        if (liveSnapshot == null) return intraday
        val nowDate = Date(liveSnapshot.timestampMillis)
        val livePoint = HistoricalPoint(
            dateIso = intradayDetailFormat.format(nowDate),
            label = "Live",
            xauUsdPerOz = liveSnapshot.xauUsdPerOz,
            xauInrPerOz = liveSnapshot.xauUsdPerOz * liveSnapshot.usdToInr,
            usdToInr = liveSnapshot.usdToInr
        )
        val trimmed = if (intraday.lastOrNull()?.label == "Live") intraday.dropLast(1) else intraday
        return trimmed + livePoint
    }

    private fun appendLivePoint(
        historical: List<HistoricalPoint>,
        liveSnapshot: GoldSnapshot?
    ): List<HistoricalPoint> {
        if (liveSnapshot == null) return historical
        val todayTag = dateTagDaysAgo(0)
        val livePoint = HistoricalPoint(
            dateIso = todayTag,
            label = "Live",
            xauUsdPerOz = liveSnapshot.xauUsdPerOz,
            xauInrPerOz = liveSnapshot.xauUsdPerOz * liveSnapshot.usdToInr,
            usdToInr = liveSnapshot.usdToInr
        )
        val withoutToday = historical.filterNot { it.dateIso == todayTag }
        return withoutToday + livePoint
    }

    private suspend fun fetchXauForDateTag(dateTag: String): CurrencyApiXauResponse? {
        val primary = runCatching {
            api.getXauRatesByUrl(GoldNetworkClient.jsDelivrXauUrl(dateTag))
        }.getOrNull()
        if (primary?.xau?.get("usd") != null) return primary

        return runCatching {
            api.getXauRatesByUrl(GoldNetworkClient.cloudflareXauUrl(dateTag))
        }.getOrNull()
    }

    private fun dateTagDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return isoFormat.format(cal.time)
    }

    private fun buildSampleDates(range: ChartRange): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val totalDays = range.daysBack
        val count = range.sampleCount
        val useMonthYear = range == ChartRange.YEAR_1 || range == ChartRange.MONTH_6

        val dayOffsets = (0 until count).map { idx ->
            val fraction = idx.toDouble() / (count - 1).coerceAtLeast(1).toDouble()
            // Spread from totalDays ago down to 1 day ago (today is appended live)
            val daysAgo = (totalDays * (1.0 - fraction)).toInt().coerceAtLeast(1)
            daysAgo
        }.distinct().sortedDescending()

        val labelFormatter = if (useMonthYear) monthYearFormat else shortLabelFormat
        for (daysAgo in dayOffsets) {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val date: Date = cal.time
            result.add(isoFormat.format(date) to labelFormatter.format(date))
        }
        return result
    }
}
