package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.Candle
import com.example.domain.model.TechnicalIndicators
import com.example.domain.model.Timeframe
import com.example.domain.model.TradingPair
import com.example.domain.model.TradingSignal
import com.example.domain.model.formatPrice
import com.example.ui.components.FeedStatusBadge
import com.example.ui.components.LuxuryTradingCard
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.SignalActionBadge
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ChartState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ChartScreen(
    language: AppLanguage,
    selectedPair: TradingPair,
    selectedTimeframe: Timeframe,
    chartState: ChartState,
    onSelectPair: (TradingPair) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onRefreshChart: () -> Unit,
    onTradeFromSignal: (TradingSignal) -> Unit
) {
    var showEma by remember { mutableStateOf(true) }
    var showSr by remember { mutableStateOf(true) }
    var visibleCount by remember { mutableIntStateOf(48) }
    var panOffset by remember { mutableFloatStateOf(0f) }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pair selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TradingPair.entries) { pair ->
                    val selected = pair == selectedPair
                    FilterChip(
                        selected = selected,
                        onClick = {
                            inspectedIndex = null
                            panOffset = 0f
                            onSelectPair(pair)
                        },
                        label = { Text(pair.symbol, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SovereignGold,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ElevatedNavy,
                            labelColor = TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderNavy,
                            selectedBorderColor = SovereignGold
                        ),
                        modifier = Modifier.testTag("chart_pair_${pair.name}")
                    )
                }
            }
        }

        // Timeframe selector (1m, 5m, 15m, 30m, 1H, 4H, 1D)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Timeframe.entries) { tf ->
                    val selected = tf == selectedTimeframe
                    Surface(
                        onClick = {
                            inspectedIndex = null
                            panOffset = 0f
                            onSelectTimeframe(tf)
                        },
                        color = if (selected) SovereignGold else ElevatedNavy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) SovereignGold else BorderNavy),
                        modifier = Modifier.testTag("chart_tf_${tf.name}")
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

        when (chartState) {
            is ChartState.Loading -> {
                item {
                    LuxuryTradingCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = SovereignGold)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (language == AppLanguage.URDU) "کینڈل اسٹک چارٹ لوڈ ہو رہا ہے..." else "Loading live candlestick chart...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            is ChartState.Error -> {
                item {
                    LuxuryTradingCard(accentBorder = BearishCrimson.copy(alpha = 0.55f)) {
                        Text(
                            text = chartState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onRefreshChart) {
                            Text(if (language == AppLanguage.URDU) "دوبارہ لوڈ کریں" else "Retry", color = BrightGold)
                        }
                    }
                }
            }

            is ChartState.Success -> {
                val candles = chartState.candles
                val ind = chartState.indicators
                val total = candles.size
                val clampedVisible = visibleCount.coerceIn(18, min(120, max(18, total)))
                val maxPan = max(0, total - clampedVisible).toFloat()
                val clampedPan = panOffset.coerceIn(0f, maxPan)
                val endIdx = (total - clampedPan.roundToInt()).coerceIn(clampedVisible, total)
                val startIdx = (endIdx - clampedVisible).coerceAtLeast(0)
                val slice = candles.subList(startIdx, endIdx)
                val ema20Slice = if (ind.ema20Series.size == total) ind.ema20Series.subList(startIdx, endIdx) else emptyList()
                val ema50Slice = if (ind.ema50Series.size == total) ind.ema50Series.subList(startIdx, endIdx) else emptyList()
                val rsiSlice = if (ind.rsiSeries.size == total) ind.rsiSeries.subList(startIdx, endIdx) else emptyList()
                val macdSlice = if (ind.macdHistogramSeries.size == total) ind.macdHistogramSeries.subList(startIdx, endIdx) else emptyList()

                // Chart Header + Controls
                item {
                    val activeCandle = inspectedIndex?.let { slice.getOrNull(it) } ?: slice.last()
                    val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)

                    LuxuryTradingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${chartState.pair.symbol} • ${chartState.timeframe.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BrightGold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    FeedStatusBadge(status = chartState.feedStatus, language = language)
                                }
                                Text(
                                    text = "${chartState.sourceName} • ${fmt.format(Date(activeCandle.timestampSec * 1000L))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { visibleCount = (visibleCount - 10).coerceAtLeast(18) },
                                    modifier = Modifier.testTag("chart_zoom_in")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Zoom In", tint = BrightGold)
                                }
                                IconButton(
                                    onClick = { visibleCount = (visibleCount + 10).coerceAtMost(120) },
                                    modifier = Modifier.testTag("chart_zoom_out")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Zoom Out", tint = BrightGold)
                                }
                                IconButton(
                                    onClick = onRefreshChart,
                                    modifier = Modifier.testTag("chart_refresh")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = BrightGold)
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        // OHLC Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("O: ${formatPrice(activeCandle.open, chartState.pair)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("H: ${formatPrice(activeCandle.high, chartState.pair)}", style = MaterialTheme.typography.labelSmall, color = BullishEmerald)
                            Text("L: ${formatPrice(activeCandle.low, chartState.pair)}", style = MaterialTheme.typography.labelSmall, color = BearishCrimson)
                            Text("C: ${formatPrice(activeCandle.close, chartState.pair)}", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        }

                        Spacer(Modifier.height(10.dp))

                        // Interactive Candlestick Canvas
                        CandlestickCanvas(
                            candles = slice,
                            ema20 = if (showEma) ema20Slice else emptyList(),
                            ema50 = if (showEma) ema50Slice else emptyList(),
                            support = if (showSr) ind.nearestSupport else null,
                            resistance = if (showSr) ind.nearestResistance else null,
                            selectedIndex = inspectedIndex,
                            onPanDelta = { dx ->
                                panOffset = (panOffset + dx * 0.12f).coerceIn(0f, maxPan)
                            },
                            onSelectCandle = { idx -> inspectedIndex = idx },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .background(ObsidianBlack, RoundedCornerShape(12.dp))
                                .border(1.dp, BorderNavy, RoundedCornerShape(12.dp))
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        )

                        Spacer(Modifier.height(8.dp))

                        // Overlay Toggles
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = showEma,
                                onClick = { showEma = !showEma },
                                label = { Text("EMA 20/50", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
                                    selectedLabelColor = ElectricBlue
                                )
                            )
                            FilterChip(
                                selected = showSr,
                                onClick = { showSr = !showSr },
                                label = { Text("S/R Levels", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SovereignGold.copy(alpha = 0.25f),
                                    selectedLabelColor = BrightGold
                                )
                            )
                        }
                    }
                }

                // RSI & MACD Oscillator Sub-Card
                item {
                    LuxuryTradingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "RSI (14): ${"%.1f".format(Locale.US, ind.rsi14)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    ind.rsi14 >= 70 -> BearishCrimson
                                    ind.rsi14 <= 30 -> BullishEmerald
                                    else -> BrightGold
                                }
                            )
                            Text(
                                text = "MACD Hist: ${"%.5f".format(Locale.US, ind.macdHistogram)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (ind.macdHistogram >= 0) BullishEmerald else BearishCrimson
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OscillatorSubChart(
                            rsiSeries = rsiSlice,
                            macdHist = macdSlice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(95.dp)
                                .background(ObsidianBlack, RoundedCornerShape(10.dp))
                                .padding(6.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Support: ${formatPrice(ind.nearestSupport, chartState.pair)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BullishEmerald
                            )
                            Text(
                                text = "Resistance: ${formatPrice(ind.nearestResistance, chartState.pair)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BearishCrimson
                            )
                        }
                    }
                }

                // Instant AI Technical Analysis Summary Card
                item {
                    val sig = chartState.signal
                    LuxuryTradingCard(accentBorder = SovereignGold.copy(alpha = 0.5f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (language == AppLanguage.URDU) "اے آئی ٹیکنیکل تجزیہ" else "AI Technical Analysis",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold
                            )
                            SignalActionBadge(sig.action)
                        }
                        Spacer(Modifier.height(6.dp))
                        if (ind.detectedPatterns.isNotEmpty()) {
                            val patNames = ind.detectedPatterns.joinToString(" • ") {
                                if (language == AppLanguage.URDU) it.nameUr else it.nameEn
                            }
                            Text(
                                text = patNames,
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        Text(
                            text = if (language == AppLanguage.URDU) sig.reasonUr else sig.reasonEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryGoldButton(
                            text = if (language == AppLanguage.URDU) "اس سگنل پر ڈیمو ٹریڈ کریں" else "Practice This Setup in Demo",
                            onClick = { onTradeFromSignal(sig) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chart_trade_demo_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CandlestickCanvas(
    candles: List<Candle>,
    ema20: List<Double?>,
    ema50: List<Double?>,
    support: Double?,
    resistance: Double?,
    selectedIndex: Int?,
    onPanDelta: (Float) -> Unit,
    onSelectCandle: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .pointerInput(candles.size) {
                detectHorizontalDragGestures { _, dragAmount ->
                    onPanDelta(dragAmount)
                }
            }
            .pointerInput(candles.size) {
                detectTapGestures { offset ->
                    if (candles.isNotEmpty()) {
                        val step = size.width / candles.size.toFloat()
                        val idx = (offset.x / step).toInt().coerceIn(0, candles.lastIndex)
                        onSelectCandle(if (selectedIndex == idx) null else idx)
                    }
                }
            }
    ) {
        if (candles.isEmpty()) return@Canvas
        val minLow = listOfNotNull(
            candles.minOf { it.low },
            support
        ).minOrNull() ?: return@Canvas
        val maxHigh = listOfNotNull(
            candles.maxOf { it.high },
            resistance
        ).maxOrNull() ?: return@Canvas
        val range = (maxHigh - minLow).coerceAtLeast(1e-9)

        fun priceToY(p: Double): Float {
            return size.height - (((p - minLow) / range).toFloat() * size.height)
        }

        // Grid lines
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        for (g in 1..3) {
            val y = size.height * (g / 4f)
            drawLine(
                color = BorderNavy.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
                pathEffect = gridDash
            )
        }

        // Support & Resistance
        support?.let { s ->
            val y = priceToY(s)
            drawLine(
                color = BullishEmerald.copy(alpha = 0.7f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2f,
                pathEffect = gridDash
            )
        }
        resistance?.let { r ->
            val y = priceToY(r)
            drawLine(
                color = BearishCrimson.copy(alpha = 0.7f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2f,
                pathEffect = gridDash
            )
        }

        val stepX = size.width / candles.size
        val candleWidth = (stepX * 0.62f).coerceAtLeast(3f)

        candles.forEachIndexed { idx, c ->
            val centerX = idx * stepX + stepX / 2f
            val isBull = c.close >= c.open
            val color = if (isBull) BullishEmerald else BearishCrimson

            val highY = priceToY(c.high)
            val lowY = priceToY(c.low)
            drawLine(
                color = color,
                start = Offset(centerX, highY),
                end = Offset(centerX, lowY),
                strokeWidth = 2f
            )

            val openY = priceToY(c.open)
            val closeY = priceToY(c.close)
            val top = min(openY, closeY)
            val bodyH = max(abs(closeY - openY), 2.5f)
            drawRect(
                color = color,
                topLeft = Offset(centerX - candleWidth / 2f, top),
                size = Size(candleWidth, bodyH)
            )
        }

        // EMA 20 & EMA 50 overlays
        fun drawEmaLine(series: List<Double?>, color: Color) {
            if (series.size != candles.size) return
            val path = Path()
            var started = false
            series.forEachIndexed { idx, valOpt ->
                if (valOpt != null) {
                    val x = idx * stepX + stepX / 2f
                    val y = priceToY(valOpt)
                    if (!started) {
                        path.moveTo(x, y)
                        started = true
                    } else {
                        path.lineTo(x, y)
                    }
                }
            }
            if (started) {
                drawPath(path, color = color, style = Stroke(width = 2.5f))
            }
        }
        drawEmaLine(ema20, ElectricBlue)
        drawEmaLine(ema50, SovereignGold)

        // Crosshair
        selectedIndex?.let { idx ->
            if (idx in candles.indices) {
                val x = idx * stepX + stepX / 2f
                val y = priceToY(candles[idx].close)
                drawLine(BrightGold.copy(alpha = 0.7f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                drawLine(BrightGold.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                drawCircle(BrightGold, radius = 5f, center = Offset(x, y))
            }
        }
    }
}

@Composable
private fun OscillatorSubChart(
    rsiSeries: List<Double?>,
    macdHist: List<Double?>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (rsiSeries.isEmpty()) return@Canvas
        val stepX = size.width / rsiSeries.size

        // RSI 70 and 30 guide lines
        val y70 = size.height * 0.30f
        val y30 = size.height * 0.70f
        drawLine(BearishCrimson.copy(alpha = 0.35f), Offset(0f, y70), Offset(size.width, y70), 1f)
        drawLine(BullishEmerald.copy(alpha = 0.35f), Offset(0f, y30), Offset(size.width, y30), 1f)

        // MACD histogram bars scaled around center
        val maxAbsHist = macdHist.filterNotNull().maxOfOrNull { abs(it) }?.coerceAtLeast(1e-9) ?: 1.0
        val centerY = size.height / 2f
        val barWidth = (stepX * 0.5f).coerceAtLeast(2f)
        macdHist.forEachIndexed { idx, h ->
            if (h != null) {
                val x = idx * stepX + stepX / 2f
                val barH = ((h / maxAbsHist).toFloat() * (size.height * 0.4f))
                val color = if (h >= 0) BullishEmerald.copy(alpha = 0.4f) else BearishCrimson.copy(alpha = 0.4f)
                drawRect(
                    color = color,
                    topLeft = Offset(x - barWidth / 2f, if (h >= 0) centerY - barH else centerY),
                    size = Size(barWidth, abs(barH))
                )
            }
        }

        // RSI line
        val path = Path()
        var started = false
        rsiSeries.forEachIndexed { idx, r ->
            if (r != null) {
                val x = idx * stepX + stepX / 2f
                val y = size.height - ((r.toFloat().coerceIn(0f, 100f) / 100f) * size.height)
                if (!started) {
                    path.moveTo(x, y)
                    started = true
                } else {
                    path.lineTo(x, y)
                }
            }
        }
        if (started) {
            drawPath(path, color = BrightGold, style = Stroke(width = 2.5f))
        }
    }
}
