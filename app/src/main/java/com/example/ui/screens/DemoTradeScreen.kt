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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DemoTradeEntity
import com.example.domain.analysis.RiskCalculatorEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.MarketTick
import com.example.domain.model.TradeDirection
import com.example.domain.model.TradingPair
import com.example.domain.model.formatPrice
import com.example.ui.components.LuxuryTradingCard
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BearishContainer
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BullishContainer
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MarketState
import com.example.ui.viewmodel.OrderDraft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DemoTradeScreen(
    language: AppLanguage,
    demoBalance: Double,
    unrealizedPnl: Double,
    dailyPnl: Double,
    defaultRiskPct: Double,
    marketState: MarketState,
    trades: List<DemoTradeEntity>,
    orderDraft: OrderDraft,
    feedbackMessage: String?,
    onUpdateDraft: (OrderDraft) -> Unit,
    onPlaceOrder: (TradingPair, TradeDirection, Double, Double, Double) -> Unit,
    onCloseOrder: (DemoTradeEntity) -> Unit,
    onResetDemo: () -> Unit,
    onClearFeedback: () -> Unit
) {
    val strings = stringsFor(language)
    var showResetDialog by remember { mutableStateOf(false) }

    val tickMap: Map<String, MarketTick> = (marketState as? MarketState.Success)
        ?.ticks?.associateBy { it.pair.symbol } ?: emptyMap()
    val currentTick = tickMap[orderDraft.pair.symbol]
    val openTrades = trades.filter { it.status == "OPEN" }
    val closedTrades = trades.filter { it.status == "CLOSED" }
    val equity = demoBalance + unrealizedPnl

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(if (language == AppLanguage.URDU) "ڈیمو اکاؤنٹ ری سیٹ کریں؟" else "Reset Demo Account?") },
            text = {
                Text(
                    if (language == AppLanguage.URDU) "تمام ڈیمو ٹریڈز حذف ہو جائیں گی اور ورچوئل بیلنس $10,000 پر آ جائے گا۔"
                    else "This clears your virtual trade history and resets your Demo balance to $10,000.00."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    onResetDemo()
                }) { Text(strings.resetDemo, color = BrightGold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(if (language == AppLanguage.URDU) "منسوخ" else "Cancel", color = TextSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Demo Equity Banner
        item {
            LuxuryTradingCard(accentBorder = SovereignGold.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        text = strings.demoBadge,
                        textColor = BrightGold,
                        containerColor = GoldContainer,
                        dotColor = BrightGold
                    )
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        border = BorderStroke(1.dp, SovereignGold.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("demo_reset_button")
                    ) {
                        Text(strings.resetDemo, color = BrightGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(strings.accountBalanceDemo, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            text = "$${"%,.2f".format(Locale.US, demoBalance)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (language == AppLanguage.URDU) "ایکویٹی" else "Equity", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            text = "$${"%,.2f".format(Locale.US, equity)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (unrealizedPnl >= 0) BullishEmerald else BearishCrimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${strings.dailyPnl}: ${if (dailyPnl >= 0) "+" else ""}$${"%.2f".format(Locale.US, dailyPnl)}  •  ${if (language == AppLanguage.URDU) "جاری نفع/نقصان" else "Floating"}: ${if (unrealizedPnl >= 0) "+" else ""}$${"%.2f".format(Locale.US, unrealizedPnl)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        // Order Ticket
        item {
            LuxuryTradingCard {
                Text(
                    text = if (language == AppLanguage.URDU) "ورچوئل آرڈر ٹکٹ (کوئی اصلی رقم نہیں)" else "Virtual Order Ticket (No Real Money)",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold
                )
                Spacer(Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TradingPair.entries) { pair ->
                        val selected = pair == orderDraft.pair
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateDraft(orderDraft.copy(pair = pair)) },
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

                Spacer(Modifier.height(8.dp))
                Text(
                    text = currentTick?.let {
                        "Live Bid ${formatPrice(it.bid, it.pair)}  |  Ask ${formatPrice(it.ask, it.pair)}"
                    } ?: (if (language == AppLanguage.URDU) "لائیو قیمت دستیاب نہیں" else "Live market quote unavailable — refresh dashboard first."),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (currentTick != null) BullishEmerald else BearishCrimson
                )

                Spacer(Modifier.height(10.dp))

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SovereignGold,
                    unfocusedBorderColor = BorderNavy,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = orderDraft.lotSize,
                        onValueChange = { onUpdateDraft(orderDraft.copy(lotSize = it)) },
                        label = { Text(if (language == AppLanguage.URDU) "لاٹ سائز" else "Lot Size") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("demo_lot_input")
                    )
                    OutlinedButton(
                        onClick = {
                            if (currentTick != null) {
                                val slDist = currentTick.pair.pipSize * 30.0
                                val tpDist = currentTick.pair.pipSize * 60.0
                                val sl = currentTick.lastPrice - slDist
                                val tp = currentTick.lastPrice + tpDist
                                val calc = RiskCalculatorEngine.calculatePositionSize(
                                    accountBalanceUsd = demoBalance,
                                    riskPercent = defaultRiskPct,
                                    stopLossPips = 30.0,
                                    pair = currentTick.pair,
                                    maxDailyLossPercent = 3.0,
                                    currentDailyLossUsd = 0.0
                                )
                                onUpdateDraft(
                                    orderDraft.copy(
                                        lotSize = "%.2f".format(Locale.US, calc.positionLots),
                                        stopLoss = formatPrice(sl, currentTick.pair),
                                        takeProfit = formatPrice(tp, currentTick.pair)
                                    )
                                )
                            }
                        },
                        border = BorderStroke(1.dp, SovereignGold),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text("Auto ${defaultRiskPct}%", color = BrightGold)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = orderDraft.stopLoss,
                        onValueChange = { onUpdateDraft(orderDraft.copy(stopLoss = it)) },
                        label = { Text("Stop Loss") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("demo_sl_input")
                    )
                    OutlinedTextField(
                        value = orderDraft.takeProfit,
                        onValueChange = { onUpdateDraft(orderDraft.copy(takeProfit = it)) },
                        label = { Text("Take Profit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("demo_tp_input")
                    )
                }

                if (!feedbackMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = feedbackMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = BrightGold
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onClearFeedback()
                            val lots = orderDraft.lotSize.toDoubleOrNull() ?: 0.05
                            val sl = orderDraft.stopLoss.toDoubleOrNull() ?: 0.0
                            val tp = orderDraft.takeProfit.toDoubleOrNull() ?: 0.0
                            onPlaceOrder(orderDraft.pair, TradeDirection.BUY, lots, sl, tp)
                        },
                        enabled = currentTick != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BullishEmerald,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("demo_buy_button")
                    ) {
                        Text(strings.practiceBuy, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onClearFeedback()
                            val lots = orderDraft.lotSize.toDoubleOrNull() ?: 0.05
                            val sl = orderDraft.stopLoss.toDoubleOrNull() ?: 0.0
                            val tp = orderDraft.takeProfit.toDoubleOrNull() ?: 0.0
                            onPlaceOrder(orderDraft.pair, TradeDirection.SELL, lots, sl, tp)
                        },
                        enabled = currentTick != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BearishCrimson,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("demo_sell_button")
                    ) {
                        Text(strings.practiceSell, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Open Positions
        item {
            Text(
                text = "${strings.openPositions} (${openTrades.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        if (openTrades.isEmpty()) {
            item {
                LuxuryTradingCard {
                    Text(
                        text = if (language == AppLanguage.URDU) "کوئی جاری ڈیمو ٹریڈ نہیں۔ اوپر سے ڈیمو خرید یا فروخت کریں۔"
                        else "No open demo positions. Practice a BUY or SELL setup above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(openTrades, key = { it.id }) { trade ->
                val pair = TradingPair.fromSymbol(trade.pairSymbol)
                val livePrice = tickMap[trade.pairSymbol]?.lastPrice ?: trade.entryPrice
                val dir = if (trade.direction == TradeDirection.BUY.name) TradeDirection.BUY else TradeDirection.SELL
                val livePnl = RiskCalculatorEngine.calculatePnlUsd(pair, dir, trade.entryPrice, livePrice, trade.lotSize)
                val pnlPos = livePnl >= 0.0

                LuxuryTradingCard(
                    accentBorder = if (pnlPos) BullishEmerald.copy(alpha = 0.45f) else BearishCrimson.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(trade.pairSymbol, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(
                                    text = "${trade.direction} ${trade.lotSize}",
                                    textColor = if (dir == TradeDirection.BUY) BullishEmerald else BearishCrimson,
                                    containerColor = if (dir == TradeDirection.BUY) BullishContainer else BearishContainer
                                )
                            }
                            Text(
                                text = "Entry ${formatPrice(trade.entryPrice, pair)}  •  Now ${formatPrice(livePrice, pair)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${if (pnlPos) "+" else ""}$${"%.2f".format(Locale.US, livePnl)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (pnlPos) BullishEmerald else BearishCrimson,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { onCloseOrder(trade) },
                                border = BorderStroke(1.dp, SovereignGold),
                                modifier = Modifier.testTag("close_trade_${trade.id}")
                            ) {
                                Text(strings.closeTrade, color = BrightGold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Trade History
        item {
            Text(
                text = "${strings.tradeHistory} (${closedTrades.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        items(closedTrades.take(20), key = { it.id }) { trade ->
            val pair = TradingPair.fromSymbol(trade.pairSymbol)
            val pnlPos = trade.realizedPnlUsd >= 0.0
            val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)

            LuxuryTradingCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${trade.pairSymbol} • ${trade.direction} (${trade.lotSize} lots)",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${formatPrice(trade.entryPrice, pair)} → ${formatPrice(trade.exitPrice ?: trade.entryPrice, pair)} (${trade.closeReason ?: "CLOSED"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = fmt.format(Date(trade.closedAt ?: trade.openedAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "${if (pnlPos) "+" else ""}$${"%.2f".format(Locale.US, trade.realizedPnlUsd)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (pnlPos) BullishEmerald else BearishCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            RiskDisclaimerBanner(text = strings.riskDisclaimer)
        }
    }
}
