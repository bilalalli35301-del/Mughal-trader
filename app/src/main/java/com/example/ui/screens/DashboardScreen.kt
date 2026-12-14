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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.MarketTick
import com.example.domain.model.TradingPair
import com.example.domain.model.TradingSignal
import com.example.domain.model.formatPrice
import com.example.ui.components.FeedStatusBadge
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LuxuryTradingCard
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.components.SignalActionBadge
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BearishContainer
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BullishContainer
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MarketState
import com.example.ui.viewmodel.SignalsState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    userName: String,
    language: AppLanguage,
    marketState: MarketState,
    signalsState: SignalsState,
    demoBalance: Double,
    dailyPnl: Double,
    dailySummary: String,
    unreadNotifications: Int,
    onLanguageChange: (AppLanguage) -> Unit,
    onRefreshMarket: () -> Unit,
    onSelectPairForChart: (TradingPair) -> Unit,
    onOpenBilalAi: () -> Unit,
    onOpenRiskCalc: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val strings = stringsFor(language)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = BrightGold
                    )
                    Text(
                        text = if (language == AppLanguage.URDU) "خوش آمدید، $userName" else "Welcome back, $userName",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LanguageTogglePill(current = language, onSelect = onLanguageChange)
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("dashboard_notifications_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                                tint = BrightGold
                            )
                            if (unreadNotifications > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .align(Alignment.TopEnd)
                                        .background(BearishCrimson, shape = androidx.compose.foundation.shape.CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Account Balance & Daily P&L Card (DEMO DATA)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(GoldContainer, DeepNavy, ElevatedNavy)
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.accountBalanceDemo,
                            style = MaterialTheme.typography.labelLarge,
                            color = BrightGold
                        )
                        StatusBadge(
                            text = strings.demoBadge,
                            textColor = SovereignGold,
                            containerColor = ObsidianBlack.copy(alpha = 0.65f),
                            dotColor = SovereignGold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$${"%,.2f".format(Locale.US, demoBalance)}",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    val pnlPositive = dailyPnl >= 0.0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${strings.dailyPnl}: ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${if (pnlPositive) "+" else ""}$${"%.2f".format(Locale.US, dailyPnl)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (pnlPositive) BullishEmerald else BearishCrimson,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = onRefreshMarket,
                            modifier = Modifier.testTag("dashboard_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = strings.refresh,
                                tint = BrightGold
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Shortcuts (Bilal AI & Smart Risk Manager)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenBilalAi,
                    color = ElevatedNavy,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SovereignGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_bilal_ai_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.bilalAiAssistant,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = if (language == AppLanguage.URDU) "اردو / ہندی / انگریزی" else "Urdu • Hindi • EN",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenRiskCalc,
                    color = ElevatedNavy,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderNavy),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_risk_calc_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = null,
                            tint = BullishEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.riskCalculator,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = if (language == AppLanguage.URDU) "1% اصول کیلکولیٹر" else "1% Lot Sizing",
                                style = MaterialTheme.typography.labelSmall,
                                color = BullishEmerald
                            )
                        }
                    }
                }
            }
        }

        // Live Market Prices Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.liveMarketPrices,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (marketState is MarketState.Success) {
                    val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
                    Text(
                        text = fmt.format(Date(marketState.lastUpdatedMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Live Market Cards or Error / Loading
        when (marketState) {
            is MarketState.Loading -> {
                item {
                    LuxuryTradingCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        ) {
                            CircularProgressIndicator(color = SovereignGold, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = if (language == AppLanguage.URDU) "لائیو قیمتیں لوڈ ہو رہی ہیں..." else "Fetching live Forex & Gold prices...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            is MarketState.Error -> {
                item {
                    LuxuryTradingCard(accentBorder = BearishCrimson.copy(alpha = 0.6f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = BearishCrimson
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = marketState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onRefreshMarket,
                            border = BorderStroke(1.dp, SovereignGold),
                            modifier = Modifier.testTag("retry_market_button")
                        ) {
                            Text(strings.retry, color = BrightGold)
                        }
                    }
                }
            }

            is MarketState.Success -> {
                items(marketState.ticks, key = { it.pair.symbol }) { tick ->
                    MarketTickRowCard(
                        tick = tick,
                        language = language,
                        onClick = { onSelectPairForChart(tick.pair) }
                    )
                }
            }
        }

        // Current Market Trends Strip
        if (signalsState is SignalsState.Success && signalsState.signals.isNotEmpty()) {
            item {
                Text(
                    text = strings.marketTrends,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(signalsState.signals, key = { it.pair.symbol }) { sig ->
                        TrendMiniChip(sig = sig, onClick = { onSelectPairForChart(sig.pair) })
                    }
                }
            }
        }

        // Daily Market Summary + Firebase AI Notice
        item {
            LuxuryTradingCard(accentBorder = SovereignGold.copy(alpha = 0.4f)) {
                Text(
                    text = strings.dailyMarketSummary,
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = dailySummary.ifBlank {
                        if (language == AppLanguage.URDU) "مارکیٹ خلاصہ تیار کیا جا رہا ہے۔"
                        else "Preparing live market summary..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
                FirebaseAiNoticeBanner(text = strings.firebaseAiNotice)
            }
        }

        // Trading Rules & Risk Warning
        item {
            RiskDisclaimerBanner(text = strings.riskDisclaimer)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MarketTickRowCard(
    tick: MarketTick,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val isUp = tick.changePercent >= 0.0
    LuxuryTradingCard(
        onClick = onClick,
        modifier = Modifier.testTag("market_card_${tick.pair.name}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tick.pair.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    FeedStatusBadge(status = tick.feedStatus, language = language)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (language == AppLanguage.URDU) tick.pair.urduName else tick.pair.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = tick.sourceName,
                    style = MaterialTheme.typography.labelSmall,
                    color = SovereignGold.copy(alpha = 0.85f)
                )
            }

            if (tick.sparkline.size >= 2) {
                SparklineChart(
                    prices = tick.sparkline,
                    isPositive = isUp,
                    modifier = Modifier
                        .width(68.dp)
                        .height(34.dp)
                        .padding(horizontal = 4.dp)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatPrice(tick.lastPrice, tick.pair),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(3.dp))
                Surface(
                    color = if (isUp) BullishContainer else BearishContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = if (isUp) BullishEmerald else BearishCrimson,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${if (isUp) "+" else ""}${"%.2f".format(Locale.US, tick.changePercent)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUp) BullishEmerald else BearishCrimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Bid ${formatPrice(tick.bid, tick.pair)}  •  Ask ${formatPrice(tick.ask, tick.pair)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CandlestickChart,
                    contentDescription = null,
                    tint = BrightGold,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (language == AppLanguage.URDU) "چارٹ دیکھیں" else "Chart",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold
                )
            }
        }
    }
}

@Composable
private fun TrendMiniChip(sig: TradingSignal, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = ElevatedNavy,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sig.pair.symbol,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.width(6.dp))
                SignalActionBadge(sig.action)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "RSI ${sig.indicators.rsi14.toInt()} • ${sig.indicators.trendDirection.name}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
