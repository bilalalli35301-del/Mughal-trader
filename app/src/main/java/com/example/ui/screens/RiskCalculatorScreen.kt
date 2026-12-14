package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.analysis.RiskCalculatorEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.TradeDirection
import com.example.domain.model.TradingPair
import com.example.domain.model.formatPrice
import com.example.ui.components.LuxuryTradingCard
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun RiskCalculatorScreen(
    language: AppLanguage,
    demoBalance: Double,
    defaultRiskPercent: Double,
    maxDailyLossPercent: Double,
    currentDailyLossUsd: Double,
    onSaveRiskSettings: (defaultRisk: Double, maxDailyLoss: Double) -> Unit
) {
    val strings = stringsFor(language)
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Position Size, 1: Risk %, 2: SL/TP
    var selectedPair by remember { mutableStateOf(TradingPair.XAU_USD) }

    var balanceStr by remember(demoBalance) { mutableStateOf("%.2f".format(Locale.US, demoBalance)) }
    var riskPctStr by remember(defaultRiskPercent) { mutableStateOf("%.1f".format(Locale.US, defaultRiskPercent)) }
    var slPipsStr by remember { mutableStateOf("30") }
    var lotSizeStr by remember { mutableStateOf("0.10") }
    var entryStr by remember { mutableStateOf(if (selectedPair == TradingPair.XAU_USD) "2650.00" else "1.08500") }
    var rrStr by remember { mutableStateOf("2.0") }
    var direction by remember { mutableStateOf(TradeDirection.BUY) }

    var sliderDefaultRisk by remember(defaultRiskPercent) { mutableDoubleStateOf(defaultRiskPercent) }
    var sliderMaxDailyLoss by remember(maxDailyLossPercent) { mutableDoubleStateOf(maxDailyLossPercent) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SovereignGold,
        unfocusedBorderColor = BorderNavy,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.riskCalculator,
                style = MaterialTheme.typography.titleLarge,
                color = BrightGold
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(strings.positionSizeCalc, strings.riskPercentCalc, strings.slTpCalc)
                tabs.forEachIndexed { idx, title ->
                    val selected = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        color = if (selected) SovereignGold else ElevatedNavy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) SovereignGold else BorderNavy),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("risk_tab_$idx")
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ObsidianBlack else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Pair Picker
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TradingPair.entries) { pair ->
                    val selected = pair == selectedPair
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedPair = pair
                            entryStr = when (pair) {
                                TradingPair.XAU_USD -> "2650.00"
                                TradingPair.EUR_USD -> "1.08500"
                                TradingPair.GBP_USD -> "1.27500"
                                TradingPair.USD_JPY -> "155.000"
                                TradingPair.BTC_USD -> "68000.00"
                            }
                        },
                        label = { Text(pair.symbol) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SovereignGold,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ElevatedNavy,
                            labelColor = TextPrimary
                        )
                    )
                }
            }
        }

        // Active Calculator Card
        item {
            val bal = balanceStr.toDoubleOrNull() ?: demoBalance
            val riskPct = riskPctStr.toDoubleOrNull() ?: 1.0
            val slPips = slPipsStr.toDoubleOrNull() ?: 30.0
            val lots = lotSizeStr.toDoubleOrNull() ?: 0.10

            LuxuryTradingCard(accentBorder = SovereignGold.copy(alpha = 0.45f)) {
                when (selectedTab) {
                    0 -> {
                        Text(strings.positionSizeCalc, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = balanceStr,
                            onValueChange = { balanceStr = it },
                            label = { Text(if (language == AppLanguage.URDU) "اکاؤنٹ بیلنس ($)" else "Account Balance ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("calc_balance_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = riskPctStr,
                                onValueChange = { riskPctStr = it },
                                label = { Text("Risk %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f).testTag("calc_risk_pct_input")
                            )
                            OutlinedTextField(
                                value = slPipsStr,
                                onValueChange = { slPipsStr = it },
                                label = { Text("Stop Loss (Pips)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f).testTag("calc_sl_pips_input")
                            )
                        }
                        val res = RiskCalculatorEngine.calculatePositionSize(
                            accountBalanceUsd = bal,
                            riskPercent = riskPct,
                            stopLossPips = slPips,
                            pair = selectedPair,
                            maxDailyLossPercent = sliderMaxDailyLoss,
                            currentDailyLossUsd = currentDailyLossUsd
                        )
                        Spacer(Modifier.height(14.dp))
                        ResultRow("Recommended Lot Size", "${"%.2f".format(Locale.US, res.positionLots)} lots (${res.units.toInt()} units)", BrightGold)
                        ResultRow("Risk Amount", "$${"%.2f".format(Locale.US, res.riskAmountUsd)} (${"%.1f".format(Locale.US, res.riskPercent)}%)", TextPrimary)
                        ResultRow("TP1 (1:1.5) / TP2 (1:2.5)", "+$${"%.2f".format(Locale.US, res.rewardTp1Usd)} / +$${"%.2f".format(Locale.US, res.rewardTp2Usd)}", BullishEmerald)
                        val warn = if (language == AppLanguage.URDU) res.warningUr else res.warningEn
                        if (warn != null) {
                            Spacer(Modifier.height(10.dp))
                            RiskDisclaimerBanner(text = warn)
                        }
                    }

                    1 -> {
                        Text(strings.riskPercentCalc, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = balanceStr,
                            onValueChange = { balanceStr = it },
                            label = { Text("Account Balance ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = lotSizeStr,
                                onValueChange = { lotSizeStr = it },
                                label = { Text("Lot Size") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = slPipsStr,
                                onValueChange = { slPipsStr = it },
                                label = { Text("SL Pips") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val res = RiskCalculatorEngine.calculateRiskPercentage(
                            accountBalanceUsd = bal,
                            lotSize = lots,
                            stopLossPips = slPips,
                            pair = selectedPair,
                            maxDailyLossPercent = sliderMaxDailyLoss,
                            currentDailyLossUsd = currentDailyLossUsd
                        )
                        Spacer(Modifier.height(14.dp))
                        ResultRow("Risk Percentage", "${"%.2f".format(Locale.US, res.riskPercent)}%", if (res.riskPercent > 2.0) BearishCrimson else BullishEmerald)
                        ResultRow("Dollar Risk at SL", "$${"%.2f".format(Locale.US, res.riskAmountUsd)}", BrightGold)
                        val warn = if (language == AppLanguage.URDU) res.warningUr else res.warningEn
                        if (warn != null) {
                            Spacer(Modifier.height(10.dp))
                            RiskDisclaimerBanner(text = warn)
                        }
                    }

                    2 -> {
                        Text(strings.slTpCalc, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TradeDirection.entries.forEach { dir ->
                                FilterChip(
                                    selected = direction == dir,
                                    onClick = { direction = dir },
                                    label = { Text(dir.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (dir == TradeDirection.BUY) BullishEmerald else BearishCrimson,
                                        selectedLabelColor = ObsidianBlack
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = entryStr,
                            onValueChange = { entryStr = it },
                            label = { Text("Entry Price") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = slPipsStr,
                                onValueChange = { slPipsStr = it },
                                label = { Text("SL Pips") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rrStr,
                                onValueChange = { rrStr = it },
                                label = { Text("R:R Multiple") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val entry = entryStr.toDoubleOrNull() ?: 2650.0
                        val rr = rrStr.toDoubleOrNull() ?: 2.0
                        val (sl, tp1, tp2) = RiskCalculatorEngine.calculateStopLossAndTakeProfit(
                            entryPrice = entry,
                            direction = direction,
                            stopLossPips = slPips,
                            riskRewardRatio = rr,
                            pair = selectedPair
                        )
                        Spacer(Modifier.height(14.dp))
                        ResultRow("Stop Loss Price", formatPrice(sl, selectedPair), BearishCrimson)
                        ResultRow("Take Profit 1 (1:${"%.1f".format(Locale.US, rr)})", formatPrice(tp1, selectedPair), BullishEmerald)
                        ResultRow("Take Profit 2", formatPrice(tp2, selectedPair), BrightGold)
                    }
                }
            }
        }

        // Max Daily Loss & Default 1% Risk Configuration
        item {
            LuxuryTradingCard {
                Text(
                    text = if (language == AppLanguage.URDU) "رسک حدود (ڈیفالٹ 1%)" else "Risk Guardrails (Default 1%)",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${strings.defaultRiskPerTrade}: ${"%.1f".format(Locale.US, sliderDefaultRisk)}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Slider(
                    value = sliderDefaultRisk.toFloat(),
                    onValueChange = { sliderDefaultRisk = (it * 2).toInt() / 2.0 },
                    valueRange = 0.5f..5.0f,
                    colors = SliderDefaults.colors(thumbColor = BrightGold, activeTrackColor = SovereignGold)
                )
                Text(
                    text = "${strings.maxDailyLossLimit}: ${"%.1f".format(Locale.US, sliderMaxDailyLoss)}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Slider(
                    value = sliderMaxDailyLoss.toFloat(),
                    onValueChange = { sliderMaxDailyLoss = (it * 2).toInt() / 2.0 },
                    valueRange = 1.0f..10.0f,
                    colors = SliderDefaults.colors(thumbColor = BearishCrimson, activeTrackColor = BearishCrimson)
                )
                Spacer(Modifier.height(8.dp))
                PrimaryGoldButton(
                    text = if (language == AppLanguage.URDU) "رسک سیٹنگز محفوظ کریں" else "Save Risk Settings",
                    onClick = { onSaveRiskSettings(sliderDefaultRisk, sliderMaxDailyLoss) },
                    modifier = Modifier.fillMaxWidth().testTag("save_risk_settings_button")
                )
            }
        }

        item {
            RiskDisclaimerBanner(text = strings.riskDisclaimer)
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.Bold)
    }
}
