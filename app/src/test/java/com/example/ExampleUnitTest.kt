package com.example

import com.example.data.ai.SampleAiRepository
import com.example.domain.analysis.RiskCalculatorEngine
import com.example.domain.analysis.TechnicalAnalysisEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.Candle
import com.example.domain.model.DataFeedStatus
import com.example.domain.model.SignalAction
import com.example.domain.model.Timeframe
import com.example.domain.model.TradeDirection
import com.example.domain.model.TradingPair
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun technicalAnalysis_detectsBullishTrendAndValidLevels() {
        val candles = (1..80).map { i ->
            val base = 2600.0 + i * 1.5
            Candle(
                timestampSec = 1_700_000_000L + i * 900L,
                open = base - 0.5,
                high = base + 1.5,
                low = base - 1.0,
                close = base + 0.8,
                volume = 120.0
            )
        }
        val signal = TechnicalAnalysisEngine.analyzeSignal(
            pair = TradingPair.XAU_USD,
            timeframe = Timeframe.M15,
            primaryCandles = candles,
            higherTfCandles = candles,
            feedStatus = DataFeedStatus.LIVE,
            sourceName = "UnitTest"
        )
        assertEquals(SignalAction.BUY, signal.action)
        assertTrue(signal.stopLoss < signal.entryPrice)
        assertTrue(signal.takeProfit1 > signal.entryPrice)
        assertTrue(signal.takeProfit2 > signal.takeProfit1)
        assertTrue(signal.confidencePercent in 45..88)
    }

    @Test
    fun riskCalculator_onePercentDefaultSizingAndPnl() {
        val res = RiskCalculatorEngine.calculatePositionSize(
            accountBalanceUsd = 10_000.0,
            riskPercent = 1.0,
            stopLossPips = 25.0,
            pair = TradingPair.EUR_USD,
            maxDailyLossPercent = 3.0,
            currentDailyLossUsd = 0.0
        )
        assertEquals(100.0, res.riskAmountUsd, 0.01)
        assertEquals(0.40, res.positionLots, 0.01)

        val pnl = RiskCalculatorEngine.calculatePnlUsd(
            pair = TradingPair.EUR_USD,
            direction = TradeDirection.BUY,
            entryPrice = 1.08000,
            currentOrExitPrice = 1.08500,
            lotSize = 0.40
        )
        assertEquals(200.0, pnl, 0.5)
    }

    @Test
    fun sampleAiRepository_labelsSampleResponsesInUrduAndEnglish() = runTest {
        val repo = SampleAiRepository()
        val urReply = repo.chatWithBilalAi(
            userMessage = "1% رسک مینجمنٹ کیا ہے؟",
            history = emptyList(),
            marketTicks = emptyList(),
            signals = emptyList(),
            demoBalance = 10_000.0,
            dailyPnl = 0.0,
            preferredLanguage = AppLanguage.URDU
        )
        assertTrue(urReply.isSampleResponse)
        assertTrue(urReply.text.contains("نمونہ"))
        assertNotNull(urReply.text)
    }
}
