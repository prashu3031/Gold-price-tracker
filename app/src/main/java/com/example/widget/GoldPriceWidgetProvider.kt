package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.GoldRepository
import com.example.data.GoldSnapshot
import com.example.data.Karat
import com.example.data.Market
import com.example.data.PriceFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GoldPriceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val repo = GoldRepository(context)
        val cached = repo.getCachedSnapshot()
        // Immediately render cached state for instant responsiveness
        renderAll(context, appWidgetManager, appWidgetIds, cached, repo)

        // Fetch fresh live gold prices asynchronously
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val fresh = repo.fetchLiveSnapshot().getOrNull() ?: cached
                renderAll(context, appWidgetManager, appWidgetIds, fresh, repo)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, GoldPriceWidgetProvider::class.java)
        val widgetIds = appWidgetManager.getAppWidgetIds(component)
        if (widgetIds.isEmpty()) return

        when (action) {
            ACTION_TOGGLE_MARKET -> {
                val repo = GoldRepository(context)
                val current = repo.cache.getWidgetMarket()
                val next = if (current == Market.USA) Market.INDIA else Market.USA
                repo.cache.setWidgetMarket(next)
                renderAll(context, appWidgetManager, widgetIds, repo.getCachedSnapshot(), repo)
            }

            ACTION_REFRESH_GOLD -> {
                val repo = GoldRepository(context)
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val fresh = repo.fetchLiveSnapshot().getOrNull() ?: repo.getCachedSnapshot()
                        renderAll(context, appWidgetManager, widgetIds, fresh, repo)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_GOLD = "com.example.widget.ACTION_REFRESH_GOLD"
        const val ACTION_TOGGLE_MARKET = "com.example.widget.ACTION_TOGGLE_MARKET"

        fun requestWidgetUiSync(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, GoldPriceWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val repo = GoldRepository(context)
            renderAll(context, manager, ids, repo.getCachedSnapshot(), repo)
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, GoldPriceWidgetProvider::class.java)
            return appWidgetManager.requestPinAppWidget(provider, null, null)
        }

        private fun renderAll(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            snapshot: GoldSnapshot?,
            repo: GoldRepository
        ) {
            val market = repo.cache.getWidgetMarket()
            val includeIndiaTax = repo.cache.getIncludeIndiaTax()
            val showInr = market != Market.USA

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_gold_price)

                // Clicking body opens GoldPulse app
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val launchPending = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, launchPending)

                // Toggle IN ₹ / US $ button inside widget
                val toggleIntent = Intent(context, GoldPriceWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_MARKET
                }
                val togglePending = PendingIntent.getBroadcast(
                    context,
                    101,
                    toggleIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_market_toggle, togglePending)
                views.setTextViewText(
                    R.id.widget_market_toggle,
                    if (showInr) "IN ₹" else "US $"
                )

                // Manual refresh button inside widget
                val refreshIntent = Intent(context, GoldPriceWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_GOLD
                }
                val refreshPending = PendingIntent.getBroadcast(
                    context,
                    102,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

                if (snapshot != null) {
                    val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
                    val marketMode = if (showInr) {
                        if (includeIndiaTax) "India Retail" else "India Spot"
                    } else {
                        "USA Spot"
                    }
                    views.setTextViewText(
                        R.id.widget_subtitle,
                        "$marketMode • ${timeFmt.format(Date(snapshot.timestampMillis))}"
                    )

                    fun fmt(karat: Karat, grams: Double): String {
                        return if (showInr) {
                            PriceFormatter.formatInr(snapshot.priceInr(karat, grams, includeIndiaTax))
                        } else {
                            PriceFormatter.formatUsd(snapshot.priceUsd(karat, grams))
                        }
                    }

                    views.setTextViewText(R.id.widget_24k_10g, fmt(Karat.K24, 10.0))
                    views.setTextViewText(R.id.widget_24k_8g, fmt(Karat.K24, 8.0))
                    views.setTextViewText(R.id.widget_22k_10g, fmt(Karat.K22, 10.0))
                    views.setTextViewText(R.id.widget_22k_8g, fmt(Karat.K22, 8.0))

                    views.setTextViewText(
                        R.id.widget_spot_footer,
                        "1 oz: ${PriceFormatter.formatUsd(snapshot.xauUsdPerOz, false)} • ₹${
                            String.format(Locale.US, "%.2f", snapshot.usdToInr)
                        }/$"
                    )

                    val pct = if (showInr) snapshot.dayChangePercentInr() else snapshot.dayChangePercentUsd()
                    views.setTextViewText(
                        R.id.widget_delta_footer,
                        "24h ${PriceFormatter.formatSignedPercent(pct)}"
                    )
                    views.setTextColor(
                        R.id.widget_delta_footer,
                        if (pct >= 0.0) Color.parseColor("#2EE59D") else Color.parseColor("#FF5E7E")
                    )
                } else {
                    views.setTextViewText(R.id.widget_subtitle, "Tap refresh for live rates")
                    views.setTextViewText(R.id.widget_24k_10g, "Syncing...")
                    views.setTextViewText(R.id.widget_24k_8g, "--")
                    views.setTextViewText(R.id.widget_22k_10g, "--")
                    views.setTextViewText(R.id.widget_22k_8g, "--")
                }

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
