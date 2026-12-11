package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.GRAMS_PER_TROY_OUNCE
import com.example.data.Karat
import com.example.data.Market
import com.example.data.PriceFormatter
import com.example.ui.GoldUiState
import com.example.ui.charts.CostBreakdownDonutChart
import com.example.ui.theme.LocalGoldColors
import com.example.ui.theme.MonoTextStyles
import java.util.Locale

@Composable
fun CalculatorScreen(
    uiState: GoldUiState,
    onSelectMarket: (Market) -> Unit,
    onSelectKarat: (Karat) -> Unit,
    onUpdateGrams: (Double) -> Unit,
    onUpdateMakingPercent: (Float) -> Unit,
    onUpdateTaxPercent: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current
    val snapshot = uiState.snapshot

    var gramsText by remember { mutableStateOf(formatGramInput(uiState.calcGrams)) }
    LaunchedEffect(uiState.calcGrams) {
        val parsed = gramsText.toDoubleOrNull()
        if (parsed == null || kotlin.math.abs(parsed - uiState.calcGrams) > 0.05) {
            gramsText = formatGramInput(uiState.calcGrams)
        }
    }

    val quickWeights = remember {
        listOf(
            "1g" to 1.0,
            "8g (1 Sov)" to 8.0,
            "10g" to 10.0,
            "20g" to 20.0,
            "1 oz" to GRAMS_PER_TROY_OUNCE,
            "50g" to 50.0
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
                        text = "Gold Price Calculator",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Estimate bullion or jewellery cost with making charges & taxes",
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
                                text = "Loading live gold rates...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val isIndia = uiState.calcMarket != Market.USA
                val baseGoldPrice = if (isIndia) {
                    // Use spot + import duty (6%) base before GST so user's GST slider doesn't double-count 3% GST
                    val spotInr = snapshot.priceInr(uiState.calcKarat, uiState.calcGrams, includeIndiaTax = false)
                    if (uiState.includeIndiaTax) spotInr * 1.06 else spotInr
                } else {
                    snapshot.priceUsd(uiState.calcKarat, uiState.calcGrams)
                }

                val makingCost = baseGoldPrice * (uiState.calcMakingPercent / 100.0)
                val subtotal = baseGoldPrice + makingCost
                val taxCost = subtotal * (uiState.calcTaxPercent / 100.0)
                val grandTotal = subtotal + taxCost

                val crossCurrencyTotal = if (isIndia) {
                    grandTotal / snapshot.usdToInr
                } else {
                    grandTotal * snapshot.usdToInr
                }

                fun fmt(value: Double): String =
                    if (isIndia) PriceFormatter.formatInr(value) else PriceFormatter.formatUsd(value)

                // Live Calculated Result & Donut Chart Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, goldColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calculator_result_card")
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CostBreakdownDonutChart(
                                    goldValue = baseGoldPrice,
                                    makingValue = makingCost,
                                    taxValue = taxCost,
                                    centerLabel = fmt(grandTotal)
                                )

                                Spacer(Modifier.width(16.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CalcLegendRow(
                                        color = goldColors.gold24k,
                                        label = "${uiState.calcKarat.label} Gold (${formatGramInput(uiState.calcGrams)}g)",
                                        value = fmt(baseGoldPrice)
                                    )
                                    CalcLegendRow(
                                        color = goldColors.usaLine,
                                        label = "Making (${uiState.calcMakingPercent.toInt()}%)",
                                        value = fmt(makingCost)
                                    )
                                    CalcLegendRow(
                                        color = goldColors.gold18k,
                                        label = if (isIndia) "GST (${String.format(Locale.US, "%.1f", uiState.calcTaxPercent)}%)"
                                        else "Tax (${String.format(Locale.US, "%.1f", uiState.calcTaxPercent)}%)",
                                        value = fmt(taxCost)
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Estimated Total",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = fmt(grandTotal),
                                        style = MonoTextStyles.CardPrice,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isIndia) "In US Dollars" else "In Indian Rupees",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isIndia) PriceFormatter.formatUsd(crossCurrencyTotal)
                                        else PriceFormatter.formatInr(crossCurrencyTotal),
                                        style = MonoTextStyles.CompactPrice,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Controls Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, goldColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Market selector
                            Text(
                                text = "Market & Currency",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(Market.INDIA to "India (INR ₹)", Market.USA to "USA (USD $)").forEach { (m, text) ->
                                        val selected = uiState.calcMarket == m
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else Color.Transparent
                                                )
                                                .clickable { onSelectMarket(m) }
                                                .padding(vertical = 10.dp)
                                                .testTag("calc_market_${m.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = text,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Karat selector
                            Text(
                                text = "Gold Purity (Karat)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Karat.entries.forEach { karat ->
                                    FilterChip(
                                        selected = uiState.calcKarat == karat,
                                        onClick = { onSelectKarat(karat) },
                                        label = { Text("${karat.label} (${karat.subtitle.substringBefore(" ")})") },
                                        modifier = Modifier.testTag("calc_karat_${karat.label.lowercase()}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }

                            // Weight input & Quick Presets (including 8g & 10g!)
                            Text(
                                text = "Weight in Grams",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickWeights.forEach { (label, grams) ->
                                    val isSelected = kotlin.math.abs(uiState.calcGrams - grams) < 0.05
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onUpdateGrams(grams) },
                                        label = { Text(label, style = MonoTextStyles.Badge) },
                                        modifier = Modifier.testTag("calc_preset_${label.replace(" ", "_")}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = gramsText,
                                onValueChange = { input ->
                                    gramsText = input
                                    input.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { onUpdateGrams(it) }
                                },
                                label = { Text("Custom weight (grams)") },
                                suffix = { Text("g") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_grams_input")
                            )

                            // Making Charge Slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Making / Crafting Charges",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${uiState.calcMakingPercent.toInt()}%",
                                        style = MonoTextStyles.Badge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = uiState.calcMakingPercent,
                                    onValueChange = onUpdateMakingPercent,
                                    valueRange = 0f..25f,
                                    steps = 24,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("calc_making_slider")
                                )
                            }

                            // Tax / GST Slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isIndia) "India GST (Standard 3%)" else "US State Sales Tax",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", uiState.calcTaxPercent),
                                        style = MonoTextStyles.Badge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = uiState.calcTaxPercent,
                                    onValueChange = onUpdateTaxPercent,
                                    valueRange = 0f..12f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("calc_tax_slider")
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CalcLegendRow(
    color: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MonoTextStyles.CompactPrice,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatGramInput(grams: Double): String {
    return if (kotlin.math.abs(grams - grams.toInt()) < 0.001) {
        grams.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", grams)
    }
}
