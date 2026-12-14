package com.example.domain.analysis

import com.example.domain.model.RiskCalculationResult
import com.example.domain.model.TradeDirection
import com.example.domain.model.TradingPair
import kotlin.math.abs
import kotlin.math.max

object RiskCalculatorEngine {

    fun calculatePositionSize(
        accountBalanceUsd: Double,
        riskPercent: Double,
        stopLossPips: Double,
        pair: TradingPair,
        maxDailyLossPercent: Double,
        currentDailyLossUsd: Double
    ): RiskCalculationResult {
        val safeBalance = max(0.0, accountBalanceUsd)
        val safeRiskPct = riskPercent.coerceIn(0.1, 25.0)
        val safeSlPips = max(1.0, stopLossPips)
        val riskAmount = safeBalance * (safeRiskPct / 100.0)
        val rawLots = riskAmount / (safeSlPips * pair.pipValuePerStdLotUsd)
        val roundedLots = ((rawLots * 100.0).toInt() / 100.0).coerceAtLeast(0.01)
        val units = roundedLots * 100_000.0

        val maxDailyLossUsd = safeBalance * (maxDailyLossPercent / 100.0)
        val (warnEn, warnUr) = buildRiskWarnings(
            riskPercent = safeRiskPct,
            riskAmount = riskAmount,
            maxDailyLossUsd = maxDailyLossUsd,
            currentDailyLossUsd = currentDailyLossUsd
        )

        return RiskCalculationResult(
            positionLots = roundedLots,
            units = units,
            riskAmountUsd = riskAmount,
            riskPercent = safeRiskPct,
            stopLossPips = safeSlPips,
            rewardTp1Usd = riskAmount * 1.5,
            rewardTp2Usd = riskAmount * 2.5,
            warningEn = warnEn,
            warningUr = warnUr
        )
    }

    fun calculateRiskPercentage(
        accountBalanceUsd: Double,
        lotSize: Double,
        stopLossPips: Double,
        pair: TradingPair,
        maxDailyLossPercent: Double,
        currentDailyLossUsd: Double
    ): RiskCalculationResult {
        val safeBalance = max(1.0, accountBalanceUsd)
        val safeLots = max(0.01, lotSize)
        val safeSlPips = max(1.0, stopLossPips)
        val riskAmount = safeLots * safeSlPips * pair.pipValuePerStdLotUsd
        val riskPct = (riskAmount / safeBalance) * 100.0
        val maxDailyLossUsd = safeBalance * (maxDailyLossPercent / 100.0)
        val (warnEn, warnUr) = buildRiskWarnings(
            riskPercent = riskPct,
            riskAmount = riskAmount,
            maxDailyLossUsd = maxDailyLossUsd,
            currentDailyLossUsd = currentDailyLossUsd
        )

        return RiskCalculationResult(
            positionLots = safeLots,
            units = safeLots * 100_000.0,
            riskAmountUsd = riskAmount,
            riskPercent = riskPct,
            stopLossPips = safeSlPips,
            rewardTp1Usd = riskAmount * 1.5,
            rewardTp2Usd = riskAmount * 2.5,
            warningEn = warnEn,
            warningUr = warnUr
        )
    }

    fun calculateStopLossAndTakeProfit(
        entryPrice: Double,
        direction: TradeDirection,
        stopLossPips: Double,
        riskRewardRatio: Double,
        pair: TradingPair
    ): Triple<Double, Double, Double> {
        val slDist = max(1.0, stopLossPips) * pair.pipSize
        val tp1Dist = slDist * max(1.0, riskRewardRatio)
        val tp2Dist = slDist * max(1.5, riskRewardRatio * 1.5)
        return when (direction) {
            TradeDirection.BUY -> Triple(
                entryPrice - slDist,
                entryPrice + tp1Dist,
                entryPrice + tp2Dist
            )
            TradeDirection.SELL -> Triple(
                entryPrice + slDist,
                entryPrice - tp1Dist,
                entryPrice - tp2Dist
            )
        }
    }

    fun calculatePnlUsd(
        pair: TradingPair,
        direction: TradeDirection,
        entryPrice: Double,
        currentOrExitPrice: Double,
        lotSize: Double
    ): Double {
        val priceDiff = when (direction) {
            TradeDirection.BUY -> currentOrExitPrice - entryPrice
            TradeDirection.SELL -> entryPrice - currentOrExitPrice
        }
        val pips = priceDiff / pair.pipSize
        return pips * pair.pipValuePerStdLotUsd * lotSize
    }

    fun pipsBetween(priceA: Double, priceB: Double, pair: TradingPair): Double =
        abs(priceA - priceB) / pair.pipSize

    private fun buildRiskWarnings(
        riskPercent: Double,
        riskAmount: Double,
        maxDailyLossUsd: Double,
        currentDailyLossUsd: Double
    ): Pair<String?, String?> {
        return when {
            currentDailyLossUsd >= maxDailyLossUsd && maxDailyLossUsd > 0 ->
                "Daily loss limit reached! Stop trading for today to protect your capital." to
                    "آپ کی یومیہ نقصان کی حد پوری ہو چکی ہے! اپنے سرمائے کی حفاظت کے لیے آج مزید ٹریڈ نہ کریں۔"
            currentDailyLossUsd + riskAmount > maxDailyLossUsd && maxDailyLossUsd > 0 ->
                "Warning: This trade could breach your Max Daily Loss setting." to
                    "انتباہ: یہ ٹریڈ آپ کی روزانہ کے زیادہ سے زیادہ نقصان کی حد کو عبور کر سکتی ہے۔"
            riskPercent > 2.0 ->
                "High Risk Alert: Risking ${"%.1f".format(java.util.Locale.US, riskPercent)}% per trade exceeds the recommended 1%–2% rule." to
                    "زیادہ رسک انتباہ: فی ٹریڈ ${"%.1f".format(java.util.Locale.US, riskPercent)}% رسک تجویز کردہ 1% اصول سے زیادہ ہے۔"
            else -> null to null
        }
    }
}
