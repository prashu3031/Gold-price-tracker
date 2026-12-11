package com.example.data

import android.content.Context
import android.content.SharedPreferences

class GoldCacheStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val snapshotAdapter = GoldNetworkClient.moshi.adapter(GoldSnapshot::class.java)
    private val historyAdapter = GoldNetworkClient.moshi.adapter(CachedHistoryEnvelope::class.java)

    fun saveSnapshot(snapshot: GoldSnapshot) {
        val json = snapshotAdapter.toJson(snapshot)
        prefs.edit().putString(KEY_LAST_SNAPSHOT, json).apply()
    }

    fun loadSnapshot(): GoldSnapshot? {
        val json = prefs.getString(KEY_LAST_SNAPSHOT, null) ?: return null
        return runCatching { snapshotAdapter.fromJson(json) }.getOrNull()
    }

    fun saveHistory(range: ChartRange, points: List<HistoricalPoint>) {
        val envelope = CachedHistoryEnvelope(
            rangeKey = range.name,
            savedAtMillis = System.currentTimeMillis(),
            points = points
        )
        val json = historyAdapter.toJson(envelope)
        prefs.edit().putString("${KEY_HISTORY_PREFIX}${range.name}", json).apply()
    }

    fun loadHistory(range: ChartRange): CachedHistoryEnvelope? {
        val json = prefs.getString("${KEY_HISTORY_PREFIX}${range.name}", null) ?: return null
        return runCatching { historyAdapter.fromJson(json) }.getOrNull()
    }

    fun getIncludeIndiaTax(): Boolean = prefs.getBoolean(KEY_INCLUDE_INDIA_TAX, true)

    fun setIncludeIndiaTax(include: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_INDIA_TAX, include).apply()
    }

    fun getIsDarkTheme(): Boolean = prefs.getBoolean(KEY_IS_DARK_THEME, true)

    fun setIsDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_IS_DARK_THEME, isDark).apply()
    }

    fun getWidgetMarket(): Market {
        val name = prefs.getString(KEY_WIDGET_MARKET, Market.INDIA.name) ?: Market.INDIA.name
        return runCatching { Market.valueOf(name) }.getOrDefault(Market.INDIA)
    }

    fun setWidgetMarket(market: Market) {
        prefs.edit().putString(KEY_WIDGET_MARKET, market.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "goldpulse_market_cache"
        private const val KEY_LAST_SNAPSHOT = "last_snapshot_json"
        private const val KEY_HISTORY_PREFIX = "history_json_"
        private const val KEY_INCLUDE_INDIA_TAX = "include_india_tax"
        private const val KEY_IS_DARK_THEME = "is_dark_theme"
        private const val KEY_WIDGET_MARKET = "widget_market"
    }
}
