package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChartRange
import com.example.data.GoldRepository
import com.example.data.GoldSnapshot
import com.example.data.HistoricalPoint
import com.example.data.Karat
import com.example.data.Market
import com.example.data.WeightUnit
import com.example.widget.GoldPriceWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab {
    HOME, COMPARE, CALCULATOR
}

data class GoldUiState(
    val activeTab: AppTab = AppTab.HOME,
    val snapshot: GoldSnapshot? = null,
    val isLoadingLive: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val selectedMarket: Market = Market.INDIA,
    val includeIndiaTax: Boolean = true,
    val isDarkTheme: Boolean = true,
    val selectedRange: ChartRange = ChartRange.DAY_1,
    val chartKarat: Karat = Karat.K24,
    val chartWeight: WeightUnit = WeightUnit.GRAM_10,
    val historyPoints: List<HistoricalPoint> = emptyList(),
    val isLoadingHistory: Boolean = true,
    val secondsToNextRefresh: Int = 30,
    // Calculator state
    val calcMarket: Market = Market.INDIA,
    val calcKarat: Karat = Karat.K22,
    val calcGrams: Double = 10.0,
    val calcMakingPercent: Float = 8f,
    val calcTaxPercent: Float = 3f
)

class GoldViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GoldRepository(application)

    private val _uiState = MutableStateFlow(
        GoldUiState(
            snapshot = repository.getCachedSnapshot(),
            isLoadingLive = repository.getCachedSnapshot() == null,
            includeIndiaTax = repository.cache.getIncludeIndiaTax(),
            isDarkTheme = repository.cache.getIsDarkTheme(),
            historyPoints = repository.getCachedHistory(ChartRange.DAY_1).orEmpty(),
            isLoadingHistory = repository.getCachedHistory(ChartRange.DAY_1).isNullOrEmpty()
        )
    )
    val uiState: StateFlow<GoldUiState> = _uiState.asStateFlow()

    init {
        refreshAll(forceHistory = false)
        startLiveAutoPolling()
    }

    private fun startLiveAutoPolling() {
        viewModelScope.launch {
            while (isActive) {
                for (sec in 30 downTo 1) {
                    _uiState.update { it.copy(secondsToNextRefresh = sec) }
                    delay(1000L)
                }
                refreshLivePrice(silent = true)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectMarket(market: Market) {
        _uiState.update { it.copy(selectedMarket = market) }
    }

    fun toggleIndiaTax() {
        val next = !_uiState.value.includeIndiaTax
        repository.cache.setIncludeIndiaTax(next)
        _uiState.update { it.copy(includeIndiaTax = next) }
        GoldPriceWidgetProvider.requestWidgetUiSync(getApplication())
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        repository.cache.setIsDarkTheme(next)
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun selectChartRange(range: ChartRange) {
        if (range == _uiState.value.selectedRange && _uiState.value.historyPoints.isNotEmpty()) return
        val cached = repository.getCachedHistory(range).orEmpty()
        _uiState.update {
            it.copy(
                selectedRange = range,
                historyPoints = cached,
                isLoadingHistory = true
            )
        }
        loadHistory(range, forceRefresh = false)
    }

    fun selectChartKarat(karat: Karat) {
        _uiState.update { it.copy(chartKarat = karat) }
    }

    fun selectChartWeight(weightUnit: WeightUnit) {
        _uiState.update { it.copy(chartWeight = weightUnit) }
    }

    fun openCalculatorWith(karat: Karat, grams: Double, market: Market) {
        val resolvedMarket = if (market == Market.USA) Market.USA else Market.INDIA
        _uiState.update {
            it.copy(
                activeTab = AppTab.CALCULATOR,
                calcMarket = resolvedMarket,
                calcKarat = karat,
                calcGrams = grams,
                calcTaxPercent = if (resolvedMarket == Market.INDIA) 3f else 0f
            )
        }
    }

    fun updateCalcMarket(market: Market) {
        val resolved = if (market == Market.USA) Market.USA else Market.INDIA
        _uiState.update {
            it.copy(
                calcMarket = resolved,
                calcTaxPercent = if (resolved == Market.INDIA) 3f else 0f
            )
        }
    }

    fun updateCalcKarat(karat: Karat) {
        _uiState.update { it.copy(calcKarat = karat) }
    }

    fun updateCalcGrams(grams: Double) {
        _uiState.update { it.copy(calcGrams = grams.coerceIn(0.1, 1000.0)) }
    }

    fun updateCalcMakingPercent(percent: Float) {
        _uiState.update { it.copy(calcMakingPercent = percent.coerceIn(0f, 30f)) }
    }

    fun updateCalcTaxPercent(percent: Float) {
        _uiState.update { it.copy(calcTaxPercent = percent.coerceIn(0f, 15f)) }
    }

    fun refreshAll(forceHistory: Boolean = true) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshing = true,
                    errorMessage = null,
                    isLoadingLive = it.snapshot == null
                )
            }
            val liveResult = repository.fetchLiveSnapshot()
            liveResult.onSuccess { fresh ->
                _uiState.update {
                    it.copy(
                        snapshot = fresh,
                        isLoadingLive = false,
                        isRefreshing = false,
                        errorMessage = null,
                        secondsToNextRefresh = 30
                    )
                }
                GoldPriceWidgetProvider.requestWidgetUiSync(getApplication())
                loadHistory(_uiState.value.selectedRange, forceRefresh = forceHistory, snapshotOverride = fresh)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingLive = false,
                        isRefreshing = false,
                        errorMessage = if (it.snapshot == null) {
                            err.message ?: "Unable to connect to live gold market feeds."
                        } else {
                            null
                        }
                    )
                }
                loadHistory(_uiState.value.selectedRange, forceRefresh = false)
            }
        }
    }

    private fun refreshLivePrice(silent: Boolean) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isRefreshing = true) }
            }
            repository.fetchLiveSnapshot().onSuccess { fresh ->
                _uiState.update {
                    it.copy(
                        snapshot = fresh,
                        isLoadingLive = false,
                        isRefreshing = false,
                        errorMessage = null,
                        secondsToNextRefresh = 30
                    )
                }
                GoldPriceWidgetProvider.requestWidgetUiSync(getApplication())
                // Update last live point in current chart seamlessly
                val currentPoints = _uiState.value.historyPoints
                if (currentPoints.isNotEmpty()) {
                    val updatedDateIso = if (_uiState.value.selectedRange == ChartRange.DAY_1) {
                        java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault())
                            .format(java.util.Date(fresh.timestampMillis))
                    } else {
                        currentPoints.last().dateIso
                    }
                    val updated = currentPoints.dropLast(1) + currentPoints.last().copy(
                        dateIso = updatedDateIso,
                        xauUsdPerOz = fresh.xauUsdPerOz,
                        xauInrPerOz = fresh.xauUsdPerOz * fresh.usdToInr,
                        usdToInr = fresh.usdToInr
                    )
                    _uiState.update { it.copy(historyPoints = updated) }
                }
            }.onFailure {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private fun loadHistory(
        range: ChartRange,
        forceRefresh: Boolean,
        snapshotOverride: GoldSnapshot? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true) }
            val result = repository.fetchHistory(
                range = range,
                liveSnapshot = snapshotOverride ?: _uiState.value.snapshot,
                forceRefresh = forceRefresh
            )
            result.onSuccess { points ->
                if (_uiState.value.selectedRange == range) {
                    _uiState.update {
                        it.copy(
                            historyPoints = points,
                            isLoadingHistory = false
                        )
                    }
                }
            }.onFailure {
                if (_uiState.value.selectedRange == range) {
                    _uiState.update { it.copy(isLoadingHistory = false) }
                }
            }
        }
    }
}
