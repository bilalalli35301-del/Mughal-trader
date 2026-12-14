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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.SignalAction
import com.example.domain.model.Timeframe
import com.example.domain.model.TradingSignal
import com.example.domain.model.formatPrice
import com.example.ui.components.FeedStatusBadge
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.LuxuryTradingCard
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.components.SignalActionBadge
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
import com.example.ui.viewmodel.SignalsState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SignalsScreen(
    language: AppLanguage,
    selectedTimeframe: Timeframe,
    signalsState: SignalsState,
    onSelectTimeframe: (Timeframe) -> Unit,
    onRefreshSignals: () -> Unit,
    onPracticeInDemo: (TradingSignal) -> Unit
) {
    val strings = stringsFor(language)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.URDU) "اے آئی ٹریڈنگ برین سگنلز" else "AI Trading Brain Signals",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold
                        )
                        Text(
                            text = if (language == AppLanguage.URDU) "RSI • MACD • EMA • سپورٹ و ریزسٹنس" else "Multi-Timeframe • RSI • MACD • EMA • S/R",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshSignals,
                    modifier = Modifier.testTag("signals_refresh_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = strings.refresh, tint = BrightGold)
                }
            }
        }

        // Timeframe chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Timeframe.entries) { tf ->
                    val selected = tf == selectedTimeframe
                    Surface(
                        onClick = { onSelectTimeframe(tf) },
                        color = if (selected) SovereignGold else ElevatedNavy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) SovereignGold else BorderNavy),
                        modifier = Modifier.testTag("signals_tf_${tf.name}")
                    ) {
                        Text(
                            text = tf.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ObsidianBlack else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            FirebaseAiNoticeBanner(text = strings.firebaseAiNotice)
        }

        when (signalsState) {
            is SignalsState.Loading -> {
                item {
                    LuxuryTradingCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = SovereignGold, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = if (language == AppLanguage.URDU) "لائیو مارکیٹ کا تجزیہ جاری ہے..." else "Analyzing multi-timeframe candlesticks...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            is SignalsState.Error -> {
                item {
                    LuxuryTradingCard(accentBorder = BearishCrimson.copy(alpha = 0.6f)) {
                        Text(signalsState.message, color = TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onRefreshSignals) {
                            Text(strings.retry, color = BrightGold)
                        }
                    }
                }
            }

            is SignalsState.Success -> {
                items(signalsState.signals, key = { it.id }) { sig ->
                    SignalDetailCard(
                        signal = sig,
                        language = language,
                        onPracticeInDemo = { onPracticeInDemo(sig) }
                    )
                }
            }
        }

        item {
            RiskDisclaimerBanner(text = strings.riskDisclaimer)
        }
    }
}

@Composable
private fun SignalDetailCard(
    signal: TradingSignal,
    language: AppLanguage,
    onPracticeInDemo: () -> Unit
) {
    val accent = when (signal.action) {
        SignalAction.BUY -> BullishEmerald.copy(alpha = 0.5f)
        SignalAction.SELL -> BearishCrimson.copy(alpha = 0.5f)
        SignalAction.WAIT -> SovereignGold.copy(alpha = 0.45f)
    }
    val fmt = SimpleDateFormat("dd MMM, HH:mm:ss", Locale.US)

    LuxuryTradingCard(
        accentBorder = accent,
        modifier = Modifier.testTag("signal_card_${signal.pair.name}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${signal.pair.symbol} (${signal.timeframe.label})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    FeedStatusBadge(status = signal.feedStatus, language = language)
                }
                Text(
                    text = fmt.format(Date(signal.generatedAtMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            SignalActionBadge(signal.action)
        }

        Spacer(Modifier.height(12.dp))

        // Entry / SL / TP1 / TP2 / R:R Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SignalMetric(
                label = if (language == AppLanguage.URDU) "انٹری" else "Entry",
                value = formatPrice(signal.entryPrice, signal.pair),
                color = BrightGold
            )
            SignalMetric(
                label = if (language == AppLanguage.URDU) "اسٹاپ لاس" else "Stop Loss",
                value = formatPrice(signal.stopLoss, signal.pair),
                color = BearishCrimson
            )
            SignalMetric(
                label = "TP 1",
                value = formatPrice(signal.takeProfit1, signal.pair),
                color = BullishEmerald
            )
            SignalMetric(
                label = "TP 2",
                value = formatPrice(signal.takeProfit2, signal.pair),
                color = BullishEmerald
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "R:R ${signal.riskRewardRatio}  •  RSI ${signal.indicators.rsi14.toInt()}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Text(
                text = "${if (language == AppLanguage.URDU) "اعتماد" else "Confidence"}: ${signal.confidencePercent}%",
                style = MaterialTheme.typography.labelMedium,
                color = BrightGold,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { signal.confidencePercent / 100f },
            color = when (signal.action) {
                SignalAction.BUY -> BullishEmerald
                SignalAction.SELL -> BearishCrimson
                SignalAction.WAIT -> SovereignGold
            },
            trackColor = ElevatedNavy,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )

        Spacer(Modifier.height(10.dp))
        Text(
            text = if (language == AppLanguage.URDU) signal.reasonUr else signal.reasonEn,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )

        Spacer(Modifier.height(12.dp))
        PrimaryGoldButton(
            text = if (language == AppLanguage.URDU) "ڈیمو اکاؤنٹ میں پریکٹس کریں" else "Practice in Demo Account",
            onClick = onPracticeInDemo,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("practice_demo_btn_${signal.pair.name}")
        )
    }
}

@Composable
private fun SignalMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}
