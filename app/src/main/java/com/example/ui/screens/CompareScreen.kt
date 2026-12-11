package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GRAMS_PER_TROY_OUNCE
import com.example.data.INDIA_RETAIL_TAX_MULTIPLIER
import com.example.data.Karat
import com.example.data.PriceFormatter
import com.example.ui.GoldUiState
import com.example.ui.charts.IndiaVsUsaComparisonChart
import com.example.ui.theme.LocalGoldColors
import com.example.ui.theme.MonoTextStyles
import java.util.Locale

private data class WeightRowSpec(
    val title: String,
    val subtitle: String,
    val grams: Double,
    val highlighted: Boolean = false
)

@Composable
fun CompareScreen(
    uiState: GoldUiState,
    onToggleIndiaTax: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current
    val snapshot = uiState.snapshot
    var selectedKarat by remember { mutableStateOf(Karat.K24) }

    val weightRows = remember {
        listOf(
            WeightRowSpec("1 gram", "Base unit", 1.0),
            WeightRowSpec("8 grams", "1 Sovereign / Pavan", 8.0, highlighted = true),
            WeightRowSpec("10 grams", "Indian standard", 10.0, highlighted = true),
            WeightRowSpec("1 Troy Oz", "31.103g Global", GRAMS_PER_TROY_OUNCE),
            WeightRowSpec("100 grams", "Bullion bar", 100.0)
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "India vs USA Markets",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Side-by-side bullion pricing, exchange rate & tariff breakdown",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (snapshot == null) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Waiting for live market data...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Live FX & Spread Banner
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, goldColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CurrencyExchange,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Live USD / INR Rate",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "1 USD = ₹${String.format(Locale.US, "%.2f", snapshot.usdToInr)}",
                                        style = MonoTextStyles.CardPrice,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Surface(
                                onClick = onToggleIndiaTax,
                                shape = RoundedCornerShape(10.dp),
                                color = if (uiState.includeIndiaTax) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.testTag("compare_tax_toggle")
                            ) {
                                Text(
                                    text = if (uiState.includeIndiaTax) "Duty+GST ON" else "Spot Only",
                                    style = MonoTextStyles.Badge,
                                    color = if (uiState.includeIndiaTax) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Karat Filter Chips + Full Side-by-Side Table
                item {
                    ChartContainerCard(
                        title = "Weight-by-Weight Matrix",
                        subtitle = "Direct India (₹) vs USA ($) comparison",
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.CompareArrows,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Karat.entries.forEach { karat ->
                                FilterChip(
                                    selected = selectedKarat == karat,
                                    onClick = { selectedKarat = karat },
                                    label = {
                                        Text(
                                            text = "${karat.label} (${karat.subtitle.substringBefore(" ")})",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier.testTag("compare_karat_${karat.label.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "WEIGHT",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1.05f)
                            )
                            Text(
                                text = "INDIA (INR)",
                                style = MaterialTheme.typography.labelMedium,
                                color = goldColors.indiaLine,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "USA (USD)",
                                style = MaterialTheme.typography.labelMedium,
                                color = goldColors.usaLine,
                                modifier = Modifier.weight(0.95f)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        weightRows.forEachIndexed { idx, row ->
                            val inr = snapshot.priceInr(selectedKarat, row.grams, uiState.includeIndiaTax)
                            val usd = snapshot.priceUsd(selectedKarat, row.grams)
                            val rowBg = if (row.highlighted) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(rowBg)
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.05f)) {
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (row.highlighted) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = row.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = PriceFormatter.formatInr(inr),
                                    style = MonoTextStyles.CompactPrice,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = PriceFormatter.formatUsd(usd),
                                    style = MonoTextStyles.CompactPrice,
                                    fontWeight = FontWeight.SemiBold,
                                    color = goldColors.usaLine,
                                    modifier = Modifier.weight(0.95f)
                                )
                            }
                            if (idx < weightRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                // India Retail Landed Breakdown Card (for 10g 24K)
                item {
                    val spot10gInr = snapshot.priceInr(selectedKarat, 10.0, includeIndiaTax = false)
                    val duty6 = spot10gInr * 0.06
                    val gst3 = (spot10gInr + duty6) * 0.03
                    val landed10g = spot10gInr * INDIA_RETAIL_TAX_MULTIPLIER

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, goldColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Why India Retail Differs from US Spot (${selectedKarat.label} • 10g)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            BreakdownRow("International Spot (INR equiv.)", PriceFormatter.formatInr(spot10gInr))
                            BreakdownRow("Est. Customs Duty (~6%)", "+ ${PriceFormatter.formatInr(duty6)}")
                            BreakdownRow("Goods & Services Tax (3% GST)", "+ ${PriceFormatter.formatInr(gst3)}")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            BreakdownRow(
                                label = "Est. India Retail Rate (10g)",
                                value = PriceFormatter.formatInr(landed10g),
                                emphasize = true
                            )
                        }
                    }
                }

                // Dual Line Performance Chart
                item {
                    ChartContainerCard(
                        title = "Currency & Performance Spread",
                        subtitle = "How USD/INR moves amplify Indian gold trends",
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

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, emphasize: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            color = if (emphasize) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (emphasize) MonoTextStyles.CardPrice else MonoTextStyles.CompactPrice,
            color = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
