package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChartRange
import com.example.data.GoldSnapshot
import com.example.data.Karat
import com.example.data.Market
import com.example.data.PriceFormatter
import com.example.data.WeightUnit
import com.example.ui.GoldUiState
import com.example.ui.charts.IndiaVsUsaComparisonChart
import com.example.ui.charts.InteractivePriceHistoryChart
import com.example.ui.charts.KaratWeightBarChart
import com.example.ui.theme.LocalGoldColors
import com.example.ui.theme.MonoTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: GoldUiState,
    onSelectMarket: (Market) -> Unit,
    onToggleIndiaTax: () -> Unit,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onSelectRange: (ChartRange) -> Unit,
    onSelectChartKarat: (Karat) -> Unit,
    onSelectChartWeight: (WeightUnit) -> Unit,
    onTapPriceCard: (Karat, Double, Market) -> Unit,
    onPinWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Header Bar
            item {
                HomeTopHeader(
                    uiState = uiState,
                    onRefresh = onRefresh,
                    onToggleTheme = onToggleTheme,
                    onPinWidget = onPinWidget
                )
            }

            // 2. Market Segmented Control + India Retail Tax Toggle
            item {
                MarketControlSection(
                    selectedMarket = uiState.selectedMarket,
                    includeIndiaTax = uiState.includeIndiaTax,
                    onSelectMarket = onSelectMarket,
                    onToggleIndiaTax = onToggleIndiaTax
                )
            }

            // 3. Loading / Error / Content
            if (uiState.isLoadingLive && uiState.snapshot == null) {
                item {
                    LiveLoadingStateCard()
                }
            } else if (uiState.errorMessage != null && uiState.snapshot == null) {
                item {
                    LiveErrorStateCard(
                        message = uiState.errorMessage,
                        onRetry = onRefresh
                    )
                }
            } else if (uiState.snapshot != null) {
                val snapshot = uiState.snapshot

                // Hero Live Spot Banner Card
                item {
                    HeroLivePriceCard(
                        snapshot = snapshot,
                        market = uiState.selectedMarket,
                        includeIndiaTax = uiState.includeIndiaTax,
                        secondsToRefresh = uiState.secondsToNextRefresh
                    )
                }

                // 10g & 8g Breakdown Grid for 24K & 22K Gold
                item {
                    WeightKaratMatrixSection(
                        snapshot = snapshot,
                        market = uiState.selectedMarket,
                        includeIndiaTax = uiState.includeIndiaTax,
                        onCardClick = { karat, grams ->
                            onTapPriceCard(karat, grams, uiState.selectedMarket)
                        }
                    )
                }

                // Chart 1: Interactive Price History Line Chart
                item {
                    ChartContainerCard(
                        title = "Price History",
                        subtitle = "Drag or tap line to inspect historical dates",
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    ) {
                        // Timeframe selector pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChartRange.entries.forEach { range ->
                                val selected = uiState.selectedRange == range
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectRange(range) },
                                    label = {
                                        Text(
                                            text = range.label,
                                            style = MonoTextStyles.Badge
                                        )
                                    },
                                    modifier = Modifier.testTag("range_chip_${range.label.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Karat + Weight compact selectors
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(Karat.K24, Karat.K22).forEach { karat ->
                                val sel = uiState.chartKarat == karat
                                SmallTogglePill(
                                    label = karat.label,
                                    selected = sel,
                                    onClick = { onSelectChartKarat(karat) },
                                    testTag = "chart_karat_${karat.label.lowercase()}"
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            WeightUnit.entries.forEach { unit ->
                                val sel = uiState.chartWeight == unit
                                SmallTogglePill(
                                    label = unit.label,
                                    selected = sel,
                                    onClick = { onSelectChartWeight(unit) },
                                    testTag = "chart_weight_${unit.label.replace(" ", "")}"
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        InteractivePriceHistoryChart(
                            points = uiState.historyPoints,
                            market = uiState.selectedMarket,
                            karat = uiState.chartKarat,
                            weightUnit = uiState.chartWeight,
                            includeIndiaTax = uiState.includeIndiaTax,
                            isLoading = uiState.isLoadingHistory
                        )
                    }
                }

                // Chart 2: India vs USA Comparative Performance Chart
                item {
                    ChartContainerCard(
                        title = "India (INR) vs USA (USD) Trend",
                        subtitle = "${uiState.selectedRange.label} relative growth & USD/INR currency impact",
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = goldColors.usaLine,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    ) {
                        IndiaVsUsaComparisonChart(points = uiState.historyPoints)
                    }
                }

                // Chart 3: Karat & Weight (10g vs 8g) Visual Bar Chart
                item {
                    ChartContainerCard(
                        title = "24K • 22K • 18K (10g vs 8g)",
                        subtitle = "Tap any purity tier to compare 10g & 8g Sovereign rates",
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = goldColors.gold22k,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    ) {
                        KaratWeightBarChart(
                            snapshot = snapshot,
                            market = uiState.selectedMarket,
                            includeIndiaTax = uiState.includeIndiaTax
                        )
                    }
                }

                // Home Screen Widget Preview & Quick-Pin Card
                item {
                    HomeScreenWidgetCard(
                        snapshot = snapshot,
                        includeIndiaTax = uiState.includeIndiaTax,
                        onPinWidget = onPinWidget
                    )
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    uiState: GoldUiState,
    onRefresh: () -> Unit,
    onToggleTheme: () -> Unit,
    onPinWidget: () -> Unit
) {
    val goldColors = LocalGoldColors.current
    val pulse = rememberInfiniteTransition(label = "live_dot")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = goldColors.gainContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(dotAlpha)
                                .clip(CircleShape)
                                .background(goldColors.gain)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (uiState.snapshot?.isCached == true) {
                                stringResource(R.string.cached_status_badge)
                            } else {
                                stringResource(R.string.live_status_badge)
                            },
                            style = MonoTextStyles.Badge,
                            color = goldColors.gain
                        )
                    }
                }
            }
            val updatedText = uiState.snapshot?.let { snap ->
                val fmt = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
                "Updated ${fmt.format(Date(snap.timestampMillis))} • Next in ${uiState.secondsToNextRefresh}s"
            } ?: "Connecting to live bullion feeds..."
            Text(
                text = updatedText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onPinWidget,
                modifier = Modifier.testTag("header_pin_widget_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = stringResource(R.string.pin_widget_content_desc),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.toggle_theme_content_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("refresh_button")
            ) {
                if (uiState.isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.refresh_content_desc),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketControlSection(
    selectedMarket: Market,
    includeIndiaTax: Boolean,
    onSelectMarket: (Market) -> Unit,
    onToggleIndiaTax: () -> Unit
) {
    val goldColors = LocalGoldColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 3-way Market Switcher
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, goldColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Market.entries.forEach { market ->
                    val selected = selectedMarket == market
                    val label = when (market) {
                        Market.INDIA -> "India (₹)"
                        Market.USA -> "USA ($)"
                        Market.BOTH -> "Both Markets"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            )
                            .clickable { onSelectMarket(market) }
                            .padding(vertical = 10.dp)
                            .testTag("market_tab_${market.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // India Landed Tax/Duty Toggle (shown for India & Both)
        if (selectedMarket != Market.USA) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.india_retail_toggle),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (includeIndiaTax) "Reflects Indian retail bullion & jeweller rate"
                            else "Showing raw international XAU spot converted to INR",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeIndiaTax,
                        onCheckedChange = { onToggleIndiaTax() },
                        modifier = Modifier.testTag("india_tax_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroLivePriceCard(
    snapshot: GoldSnapshot,
    market: Market,
    includeIndiaTax: Boolean,
    secondsToRefresh: Int
) {
    val goldColors = LocalGoldColors.current
    val showInrHeadline = market != Market.USA
    val headline24k10g = if (showInrHeadline) {
        snapshot.priceInr(Karat.K24, 10.0, includeIndiaTax)
    } else {
        snapshot.priceUsd(Karat.K24, 10.0)
    }
    val dayPct = if (showInrHeadline) snapshot.dayChangePercentInr() else snapshot.dayChangePercentUsd()
    val dayAmt = if (showInrHeadline) {
        snapshot.dayChangeAmountInr(Karat.K24, 10.0, includeIndiaTax)
    } else {
        snapshot.dayChangeAmountUsd(Karat.K24, 10.0)
    }
    val isUp = dayPct >= 0.0

    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, goldColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF12141B)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_price_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle luxury brushed molten gold ambient artwork
            Image(
                painter = painterResource(id = R.drawable.img_gold_hero_bg_1797006563155),
                contentDescription = stringResource(R.string.hero_bg_content_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.45f)
            )
            // Soft dark scrim from left so typography stays razor-sharp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEE101218),
                                Color(0xCC12151E),
                                Color(0x6612151E)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showInrHeadline) {
                            if (includeIndiaTax) "INDIA 24K RETAIL • 10 GRAMS" else "INDIA 24K SPOT • 10 GRAMS"
                        } else {
                            "USA 24K SPOT • 10 GRAMS"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFF5C542)
                    )
                    Text(
                        text = "1 USD = ₹${String.format(Locale.US, "%.2f", snapshot.usdToInr)}",
                        style = MonoTextStyles.Badge,
                        color = goldColors.heroTextSecondary
                    )
                }

                Spacer(Modifier.height(10.dp))

                AnimatedContent(targetState = headline24k10g, label = "hero_price_anim") { price ->
                    Text(
                        text = if (showInrHeadline) PriceFormatter.formatInr(price)
                        else PriceFormatter.formatUsd(price),
                        style = MonoTextStyles.HeroPrice,
                        color = goldColors.heroTextPrimary
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isUp) Color(0x2E2EE59D) else Color(0x2EFF5E7E)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp
                                else Icons.AutoMirrored.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = if (isUp) Color(0xFF2EE59D) else Color(0xFFFF5E7E),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${
                                    if (showInrHeadline) PriceFormatter.formatSignedInr(dayAmt)
                                    else PriceFormatter.formatSignedUsd(dayAmt)
                                } (${PriceFormatter.formatSignedPercent(dayPct)})",
                                style = MonoTextStyles.Badge,
                                color = if (isUp) Color(0xFF2EE59D) else Color(0xFFFF5E7E)
                            )
                        }
                    }
                    Text(
                        text = "24h",
                        style = MaterialTheme.typography.labelMedium,
                        color = goldColors.heroTextSecondary
                    )
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color(0x26FFFFFF))
                Spacer(Modifier.height(12.dp))

                // Bottom quick telemetry strip (1 Troy Oz USD | 1g 24K | 1g 22K)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HeroMiniStat(
                        label = "Spot 1 Troy Oz",
                        value = PriceFormatter.formatUsd(snapshot.xauUsdPerOz)
                    )
                    HeroMiniStat(
                        label = if (showInrHeadline) "24K / 1g" else "USA 24K / 1g",
                        value = if (showInrHeadline) PriceFormatter.formatInr(snapshot.pricePerGramInr(Karat.K24, includeIndiaTax))
                        else PriceFormatter.formatUsd(snapshot.pricePerGramUsd(Karat.K24))
                    )
                    HeroMiniStat(
                        label = if (showInrHeadline) "22K / 1g" else "USA 22K / 1g",
                        value = if (showInrHeadline) PriceFormatter.formatInr(snapshot.pricePerGramInr(Karat.K22, includeIndiaTax))
                        else PriceFormatter.formatUsd(snapshot.pricePerGramUsd(Karat.K22))
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFB5B0A4)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoTextStyles.CompactPrice,
            color = Color(0xFFFFFBF2)
        )
    }
}

@Composable
private fun WeightKaratMatrixSection(
    snapshot: GoldSnapshot,
    market: Market,
    includeIndiaTax: Boolean,
    onCardClick: (Karat, Double) -> Unit
) {
    val goldColors = LocalGoldColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "24K & 22K Rates (10g & 8g)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tap any card to calculate jewellery making & GST",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Row 1: 24K Pure Gold — 10g & 8g
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BullionRateCard(
                karat = Karat.K24,
                weightUnit = WeightUnit.GRAM_10,
                snapshot = snapshot,
                market = market,
                includeIndiaTax = includeIndiaTax,
                accentColor = goldColors.gold24k,
                onClick = { onCardClick(Karat.K24, 10.0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_24k_10g")
            )
            BullionRateCard(
                karat = Karat.K24,
                weightUnit = WeightUnit.GRAM_8,
                snapshot = snapshot,
                market = market,
                includeIndiaTax = includeIndiaTax,
                accentColor = goldColors.gold24k,
                onClick = { onCardClick(Karat.K24, 8.0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_24k_8g")
            )
        }

        // Row 2: 22K Hallmark Gold — 10g & 8g (1 Sovereign)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BullionRateCard(
                karat = Karat.K22,
                weightUnit = WeightUnit.GRAM_10,
                snapshot = snapshot,
                market = market,
                includeIndiaTax = includeIndiaTax,
                accentColor = goldColors.gold22k,
                onClick = { onCardClick(Karat.K22, 10.0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_22k_10g")
            )
            BullionRateCard(
                karat = Karat.K22,
                weightUnit = WeightUnit.GRAM_8,
                snapshot = snapshot,
                market = market,
                includeIndiaTax = includeIndiaTax,
                accentColor = goldColors.gold22k,
                onClick = { onCardClick(Karat.K22, 8.0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_22k_8g")
            )
        }
    }
}

@Composable
private fun BullionRateCard(
    karat: Karat,
    weightUnit: WeightUnit,
    snapshot: GoldSnapshot,
    market: Market,
    includeIndiaTax: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current
    val inrPrice = snapshot.priceInr(karat, weightUnit.grams, includeIndiaTax)
    val usdPrice = snapshot.priceUsd(karat, weightUnit.grams)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = karat.label,
                        style = MonoTextStyles.Badge,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = weightUnit.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = weightUnit.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            when (market) {
                Market.INDIA -> {
                    Text(
                        text = PriceFormatter.formatInr(inrPrice),
                        style = MonoTextStyles.CardPrice,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "USA ${PriceFormatter.formatUsd(usdPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = goldColors.usaLine
                    )
                }

                Market.USA -> {
                    Text(
                        text = PriceFormatter.formatUsd(usdPrice),
                        style = MonoTextStyles.CardPrice,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "IN ${PriceFormatter.formatInr(inrPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = goldColors.indiaLine
                    )
                }

                Market.BOTH -> {
                    Text(
                        text = PriceFormatter.formatInr(inrPrice),
                        style = MonoTextStyles.CompactPrice,
                        fontWeight = FontWeight.Bold,
                        color = goldColors.indiaLine,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = PriceFormatter.formatUsd(usdPrice),
                        style = MonoTextStyles.CompactPrice,
                        fontWeight = FontWeight.Bold,
                        color = goldColors.usaLine,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ChartContainerCard(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val goldColors = LocalGoldColors.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, goldColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SmallTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MonoTextStyles.Badge,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun HomeScreenWidgetCard(
    snapshot: GoldSnapshot,
    includeIndiaTax: Boolean,
    onPinWidget: () -> Unit
) {
    val goldColors = LocalGoldColors.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, goldColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddToHomeScreen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Home Screen Live Widget",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pin 24K & 22K (10g & 8g) rates right to your home screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Miniature live widget preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0E1117),
                border = BorderStroke(1.dp, Color(0x4DF5C542)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GOLDPULSE • LIVE",
                            style = MonoTextStyles.Badge,
                            color = Color(0xFFF5C542)
                        )
                        Text(
                            text = "IN (₹) | US ($)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9AA3B5)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "24K • 10g",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9AA3B5)
                            )
                            Text(
                                text = PriceFormatter.formatInr(snapshot.priceInr(Karat.K24, 10.0, includeIndiaTax)),
                                style = MonoTextStyles.CompactPrice,
                                color = Color(0xFFFFFBF2)
                            )
                            Text(
                                text = PriceFormatter.formatUsd(snapshot.priceUsd(Karat.K24, 10.0)),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF56B4FF)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "22K • 8g (1 Sov)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9AA3B5)
                            )
                            Text(
                                text = PriceFormatter.formatInr(snapshot.priceInr(Karat.K22, 8.0, includeIndiaTax)),
                                style = MonoTextStyles.CompactPrice,
                                color = Color(0xFFE59A3C)
                            )
                            Text(
                                text = PriceFormatter.formatUsd(snapshot.priceUsd(Karat.K22, 8.0)),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF56B4FF)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onPinWidget,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_widget_cta_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Add Live Widget to Home Screen",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun LiveLoadingStateCard() {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Fetching live India & USA gold rates...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LiveErrorStateCard(message: String, onRetry: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.error_network_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_network_button")
            ) {
                Text(stringResource(R.string.error_network_retry))
            }
        }
    }
}
