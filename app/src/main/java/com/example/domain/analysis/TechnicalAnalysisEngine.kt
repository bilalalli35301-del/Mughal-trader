package com.example.domain.analysis

import com.example.domain.model.Candle
import com.example.domain.model.CandlestickPattern
import com.example.domain.model.DataFeedStatus
import com.example.domain.model.SignalAction
import com.example.domain.model.TechnicalIndicators
import com.example.domain.model.Timeframe
import com.example.domain.model.TradingPair
import com.example.domain.model.TradingSignal
import com.example.domain.model.TrendDirection
import com.example.domain.model.formatPrice
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object TechnicalAnalysisEngine {

    fun calculateSma(values: List<Double>, period: Int): List<Double?> {
        if (period <= 0 || values.isEmpty()) return emptyList()
        val result = MutableList<Double?>(values.size) { null }
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) {
                sum -= values[i - period]
            }
            if (i >= period - 1) {
                result[i] = sum / period
            }
        }
        return result
    }

    fun calculateEma(values: List<Double>, period: Int): List<Double?> {
        if (period <= 0 || values.size < period) return List(values.size) { null }
        val result = MutableList<Double?>(values.size) { null }
        val k = 2.0 / (period + 1)
        var ema = values.take(period).average()
        result[period - 1] = ema
        for (i in period until values.size) {
            ema = values[i] * k + ema * (1.0 - k)
            result[i] = ema
        }
        return result
    }

    fun calculateRsi(closes: List<Double>, period: Int = 14): List<Double?> {
        if (closes.size <= period) return List(closes.size) { null }
        val result = MutableList<Double?>(closes.size) { null }
        var gainSum = 0.0
        var lossSum = 0.0
        for (i in 1..period) {
            val diff = closes[i] - closes[i - 1]
            if (diff >= 0) gainSum += diff else lossSum += abs(diff)
        }
        var avgGain = gainSum / period
        var avgLoss = lossSum / period
        result[period] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))

        for (i in (period + 1) until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) abs(diff) else 0.0
            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period
            result[i] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        }
        return result
    }

    data class MacdOutput(
        val macdLine: List<Double?>,
        val signalLine: List<Double?>,
        val histogram: List<Double?>
    )

    fun calculateMacd(closes: List<Double>): MacdOutput {
        val ema12 = calculateEma(closes, 12)
        val ema26 = calculateEma(closes, 26)
        val macdLine = MutableList<Double?>(closes.size) { null }
        val validMacdValues = mutableListOf<Double>()
        val validIndices = mutableListOf<Int>()
        for (i in closes.indices) {
            val f = ema12[i]
            val s = ema26[i]
            if (f != null && s != null) {
                val diff = f - s
                macdLine[i] = diff
                validMacdValues.add(diff)
                validIndices.add(i)
            }
        }
        val signalSub = calculateEma(validMacdValues, 9)
        val signalLine = MutableList<Double?>(closes.size) { null }
        val histogram = MutableList<Double?>(closes.size) { null }
        for (k in validIndices.indices) {
            val idx = validIndices[k]
            val sig = signalSub.getOrNull(k)
            val m = macdLine[idx]
            if (sig != null && m != null) {
                signalLine[idx] = sig
                histogram[idx] = m - sig
            }
        }
        return MacdOutput(macdLine, signalLine, histogram)
    }

    fun calculateAtr(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < 2) return candles.lastOrNull()?.let { it.high - it.low } ?: 0.0
        val trs = mutableListOf<Double>()
        for (i in 1 until candles.size) {
            val cur = candles[i]
            val prevClose = candles[i - 1].close
            val tr = max(
                cur.high - cur.low,
                max(abs(cur.high - prevClose), abs(cur.low - prevClose))
            )
            trs.add(tr)
        }
        return trs.takeLast(period).average()
    }

    fun detectSupportResistance(candles: List<Candle>): Pair<Double, Double> {
        if (candles.isEmpty()) return 0.0 to 0.0
        val recent = candles.takeLast(60)
        val lastPrice = recent.last().close
        val swingLows = mutableListOf<Double>()
        val swingHighs = mutableListOf<Double>()

        for (i in 2 until recent.size - 2) {
            val c = recent[i]
            if (c.low <= recent[i - 1].low && c.low <= recent[i - 2].low &&
                c.low <= recent[i + 1].low && c.low <= recent[i + 2].low
            ) {
                swingLows.add(c.low)
            }
            if (c.high >= recent[i - 1].high && c.high >= recent[i - 2].high &&
                c.high >= recent[i + 1].high && c.high >= recent[i + 2].high
            ) {
                swingHighs.add(c.high)
            }
        }
        val support = swingLows.filter { it <= lastPrice }.maxOrNull()
            ?: recent.minOf { it.low }
        val resistance = swingHighs.filter { it >= lastPrice }.minOrNull()
            ?: recent.maxOf { it.high }
        return support to resistance
    }

    fun detectCandlestickPatterns(candles: List<Candle>): List<CandlestickPattern> {
        if (candles.size < 3) return emptyList()
        val patterns = mutableListOf<CandlestickPattern>()
        val lastIdx = candles.lastIndex
        val prev = candles[lastIdx - 1]
        val cur = candles[lastIdx]
        val prev2 = candles[lastIdx - 2]

        val curBody = abs(cur.close - cur.open)
        val curRange = max(cur.high - cur.low, 1e-9)
        val upperWick = cur.high - max(cur.open, cur.close)
        val lowerWick = min(cur.open, cur.close) - cur.low

        // Doji
        if (curBody <= curRange * 0.12) {
            patterns.add(
                CandlestickPattern(
                    nameEn = "Doji (Indecision)",
                    nameUr = "ڈوجی کینڈل (مارکیٹ ہچکچاہٹ)",
                    bullish = null,
                    candleIndex = lastIdx
                )
            )
        }
        // Hammer (bullish reversal wick)
        if (lowerWick >= curBody * 2.0 && upperWick <= curBody * 0.6 && curBody > 0) {
            patterns.add(
                CandlestickPattern(
                    nameEn = "Bullish Hammer",
                    nameUr = "ہیمر کینڈل (تیزی کا اشارہ)",
                    bullish = true,
                    candleIndex = lastIdx
                )
            )
        }
        // Shooting Star (bearish reversal wick)
        if (upperWick >= curBody * 2.0 && lowerWick <= curBody * 0.6 && curBody > 0) {
            patterns.add(
                CandlestickPattern(
                    nameEn = "Shooting Star",
                    nameUr = "شوٹنگ اسٹار (مندے کا اشارہ)",
                    bullish = false,
                    candleIndex = lastIdx
                )
            )
        }
        // Bullish Engulfing
        if (prev.close < prev.open && cur.close > cur.open &&
            cur.open <= prev.close && cur.close >= prev.open
        ) {
            patterns.add(
                CandlestickPattern(
                    nameEn = "Bullish Engulfing",
                    nameUr = "بلش اینگلفنگ (خریداری کی طاقت)",
                    bullish = true,
                    candleIndex = lastIdx
                )
            )
        }
        // Bearish Engulfing
        if (prev.close > prev.open && cur.close < cur.open &&
            cur.open >= prev.close && cur.close <= prev.open
        ) {
            patterns.add(
                CandlestickPattern(
                    nameEn = "Bearish Engulfing",
                    nameUr = "بیرش اینگلفنگ (فروخت کا دباؤ)",
                    bullish = false,
                    candleIndex = lastIdx
                )
            )
        }
        // Morning Star (3-candle bullish reversal)
        val prev2Body = abs(prev2.close - prev2.open)
        val prevBody = abs(prev.close - prev.open)
        if (prev2.close < prev2.open && prevBody < prev2Body * 0.4 &&
            cur.close > cur.open && cur.close > (prev2.open + prev2.close) / 2.0
        ) {
            patterns.add(
                CandlestickPattern(
                    nameEn = "Morning Star Reversal",
                    nameUr = "مارننگ اسٹار ریورسل (تیزی کی واپسی)",
                    bullish = true,
                    candleIndex = lastIdx
                )
            )
        }
        return patterns
    }

    fun analyzeSignal(
        pair: TradingPair,
        timeframe: Timeframe,
        primaryCandles: List<Candle>,
        higherTfCandles: List<Candle>,
        feedStatus: DataFeedStatus,
        sourceName: String
    ): TradingSignal {
        require(primaryCandles.isNotEmpty()) { "Cannot compute signal without market candles" }

        val closes = primaryCandles.map { it.close }
        val ema20Series = calculateEma(closes, 20)
        val ema50Series = calculateEma(closes, 50)
        val sma200Series = calculateSma(closes, min(200, max(20, closes.size / 2)))
        val rsiSeries = calculateRsi(closes, 14)
        val macd = calculateMacd(closes)
        val atr = calculateAtr(primaryCandles, 14)
        val (support, resistance) = detectSupportResistance(primaryCandles)
        val patterns = detectCandlestickPatterns(primaryCandles)

        val lastPrice = closes.last()
        val ema20 = ema20Series.lastOrNull() ?: lastPrice
        val ema50 = ema50Series.lastOrNull() ?: lastPrice
        val sma200 = sma200Series.lastOrNull() ?: lastPrice
        val rsi = rsiSeries.lastOrNull() ?: 50.0
        val macdVal = macd.macdLine.lastOrNull() ?: 0.0
        val macdSig = macd.signalLine.lastOrNull() ?: 0.0
        val macdHist = macd.histogram.lastOrNull() ?: 0.0

        val primaryTrend = when {
            ema20 > ema50 && lastPrice > ema20 -> TrendDirection.BULLISH
            ema20 < ema50 && lastPrice < ema20 -> TrendDirection.BEARISH
            else -> TrendDirection.NEUTRAL
        }

        val htfCloses = higherTfCandles.map { it.close }
        val htfEma20 = calculateEma(htfCloses, 20).lastOrNull() ?: htfCloses.lastOrNull() ?: lastPrice
        val htfEma50 = calculateEma(htfCloses, 50).lastOrNull() ?: htfCloses.lastOrNull() ?: lastPrice
        val htfTrend = when {
            htfCloses.isEmpty() -> TrendDirection.NEUTRAL
            htfEma20 > htfEma50 -> TrendDirection.BULLISH
            htfEma20 < htfEma50 -> TrendDirection.BEARISH
            else -> TrendDirection.NEUTRAL
        }

        var bullScore = 0
        var bearScore = 0
        val reasonsEn = mutableListOf<String>()
        val reasonsUr = mutableListOf<String>()

        // 1. EMA trend confluence
        if (ema20 > ema50) {
            bullScore += 2
            reasonsEn.add("EMA 20 (${formatPrice(ema20, pair)}) is above EMA 50 (${formatPrice(ema50, pair)}), showing upward momentum.")
            reasonsUr.add("EMA 20 اوپر اور EMA 50 نیچے ہے، جو اوپر کے رجحان کی نشاندہی کرتا ہے۔")
        } else if (ema20 < ema50) {
            bearScore += 2
            reasonsEn.add("EMA 20 (${formatPrice(ema20, pair)}) is below EMA 50 (${formatPrice(ema50, pair)}), showing bearish structure.")
            reasonsUr.add("EMA 20 نیچے اور EMA 50 اوپر ہے، جو مندی کے رجحان کو ظاہر کرتا ہے۔")
        }

        // 2. Higher timeframe alignment
        if (htfTrend == TrendDirection.BULLISH) {
            bullScore += 2
            reasonsEn.add("Higher timeframe confirms a bullish trend bias.")
            reasonsUr.add("بڑے ٹائم فریم پر بھی مارکیٹ کا رجحان تیزی (Bullish) میں ہے۔")
        } else if (htfTrend == TrendDirection.BEARISH) {
            bearScore += 2
            reasonsEn.add("Higher timeframe confirms a bearish trend bias.")
            reasonsUr.add("بڑے ٹائم فریم پر بھی مارکیٹ دباؤ (Bearish) میں ہے۔")
        }

        // 3. RSI analysis
        when {
            rsi < 35.0 -> {
                bullScore += 2
                reasonsEn.add("RSI(14) is ${rsi.roundToInt()} (oversold zone), suggesting potential bullish reversal.")
                reasonsUr.add("RSI ${rsi.roundToInt()} پر ہے (اوور سولڈ)، جہاں سے قیمت اوپر پلٹ سکتی ہے۔")
            }
            rsi in 50.0..68.0 -> {
                bullScore += 1
                reasonsEn.add("RSI(14) at ${rsi.roundToInt()} supports healthy buying strength without exhaustion.")
                reasonsUr.add("RSI ${rsi.roundToInt()} پر متوازن خریداری کی طاقت دکھا رہا ہے۔")
            }
            rsi > 68.0 -> {
                bearScore += 2
                reasonsEn.add("RSI(14) is ${rsi.roundToInt()} (overbought zone), raising pullback/sell risk.")
                reasonsUr.add("RSI ${rsi.roundToInt()} پر (اوور باٹ) ہے، جہاں قیمت نیچے آ سکتی ہے۔")
            }
            rsi in 35.0..48.0 -> {
                bearScore += 1
                reasonsEn.add("RSI(14) at ${rsi.roundToInt()} reflects mild bearish pressure.")
                reasonsUr.add("RSI ${rsi.roundToInt()} پر فروخت کے دباؤ کی نشاندہی کر رہا ہے۔")
            }
        }

        // 4. MACD momentum
        if (macdVal > macdSig && macdHist > 0) {
            bullScore += 2
            reasonsEn.add("MACD is above its signal line with positive histogram momentum.")
            reasonsUr.add("MACD سگنل لائن سے اوپر ہے اور مثبت رفتار دکھا رہا ہے۔")
        } else if (macdVal < macdSig && macdHist < 0) {
            bearScore += 2
            reasonsEn.add("MACD is below its signal line with negative histogram momentum.")
            reasonsUr.add("MACD سگنل لائن سے نیچے ہے جو فروخت کی رفتار بتا رہا ہے۔")
        }

        // 5. Candlestick pattern detection
        patterns.forEach { pat ->
            when (pat.bullish) {
                true -> {
                    bullScore += 1
                    reasonsEn.add("Candlestick pattern detected: ${pat.nameEn}.")
                    reasonsUr.add("کینڈل پیٹرن ملا: ${pat.nameUr}۔")
                }
                false -> {
                    bearScore += 1
                    reasonsEn.add("Candlestick pattern detected: ${pat.nameEn}.")
                    reasonsUr.add("کینڈل پیٹرن ملا: ${pat.nameUr}۔")
                }
                null -> {
                    reasonsEn.add("Indecision candle (${pat.nameEn}) suggests waiting for breakout confirmation.")
                    reasonsUr.add("غیر یقینی کینڈل (${pat.nameUr}) واضح سمت کے انتظار کا مشورہ دیتی ہے۔")
                }
            }
        }

        val netDiff = bullScore - bearScore
        val action = when {
            bullScore >= 5 && netDiff >= 2 -> SignalAction.BUY
            bearScore >= 5 && netDiff <= -2 -> SignalAction.SELL
            else -> SignalAction.WAIT
        }

        val totalSignals = max(1, bullScore + bearScore)
        val rawConfidence = when (action) {
            SignalAction.BUY -> 52 + ((bullScore.toDouble() / totalSignals) * 34).roundToInt()
            SignalAction.SELL -> 52 + ((bearScore.toDouble() / totalSignals) * 34).roundToInt()
            SignalAction.WAIT -> 48 + (abs(netDiff) * 5)
        }.coerceIn(45, 86) // Never claim 100% certainty

        val effectiveAtr = max(atr, pair.pipSize * 8.0)
        val slDist = effectiveAtr * 1.5
        val tp1Dist = slDist * 1.5
        val tp2Dist = slDist * 2.5

        val (sl, tp1, tp2) = when (action) {
            SignalAction.BUY -> Triple(
                min(lastPrice - slDist, support - effectiveAtr * 0.25),
                lastPrice + tp1Dist,
                lastPrice + tp2Dist
            )
            SignalAction.SELL -> Triple(
                max(lastPrice + slDist, resistance + effectiveAtr * 0.25),
                lastPrice - tp1Dist,
                lastPrice - tp2Dist
            )
            SignalAction.WAIT -> Triple(
                lastPrice - slDist,
                lastPrice + tp1Dist,
                lastPrice + tp2Dist
            )
        }

        val risk = max(abs(lastPrice - sl), pair.pipSize)
        val reward = abs(tp2 - lastPrice)
        val rrRatio = "1:${"%.1f".format(java.util.Locale.US, (reward / risk).coerceIn(1.0, 5.0))}"

        val indicators = TechnicalIndicators(
            rsi14 = rsi,
            macdLine = macdVal,
            macdSignal = macdSig,
            macdHistogram = macdHist,
            ema20 = ema20,
            ema50 = ema50,
            sma200 = sma200,
            atr14 = effectiveAtr,
            nearestSupport = support,
            nearestResistance = resistance,
            trendDirection = primaryTrend,
            higherTimeframeTrend = htfTrend,
            detectedPatterns = patterns,
            ema20Series = ema20Series,
            ema50Series = ema50Series,
            rsiSeries = rsiSeries,
            macdHistogramSeries = macd.histogram
        )

        val waitSummaryEn = "Mixed signals between bulls and bears (S: ${formatPrice(support, pair)}, R: ${formatPrice(resistance, pair)}). Wait for a clean breakout before risking capital."
        val waitSummaryUr = "مارکیٹ میں خریداروں اور فروخت کنندگان کے درمیان توازن ہے۔ محفوظ انٹری کے لیے واضح بریک آؤٹ کا انتظار کریں۔"

        val finalReasonEn = if (action == SignalAction.WAIT) {
            "$waitSummaryEn " + reasonsEn.take(2).joinToString(" ")
        } else {
            reasonsEn.take(4).joinToString(" ")
        }
        val finalReasonUr = if (action == SignalAction.WAIT) {
            "$waitSummaryUr " + reasonsUr.take(2).joinToString(" ")
        } else {
            reasonsUr.take(4).joinToString(" ")
        }

        return TradingSignal(
            id = "${pair.symbol}_${timeframe.label}_${System.currentTimeMillis()}",
            pair = pair,
            timeframe = timeframe,
            action = action,
            entryPrice = lastPrice,
            stopLoss = sl,
            takeProfit1 = tp1,
            takeProfit2 = tp2,
            riskRewardRatio = rrRatio,
            confidencePercent = rawConfidence,
            reasonEn = finalReasonEn,
            reasonUr = finalReasonUr,
            indicators = indicators,
            generatedAtMillis = System.currentTimeMillis(),
            feedStatus = feedStatus,
            sourceName = sourceName
        )
    }
}
