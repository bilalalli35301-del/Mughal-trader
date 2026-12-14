package com.example.domain.model

enum class TradingPair(
    val symbol: String,
    val displayName: String,
    val urduName: String,
    val pipSize: Double,
    val pipValuePerStdLotUsd: Double,
    val decimals: Int,
    val krakenPair: String,
    val krakenResultKeys: List<String>,
    val yahooSymbol: String,
    val category: String
) {
    XAU_USD(
        symbol = "XAU/USD",
        displayName = "Gold / US Dollar",
        urduName = "سونا / امریکی ڈالر",
        pipSize = 0.1,
        pipValuePerStdLotUsd = 10.0,
        decimals = 2,
        krakenPair = "PAXGUSD",
        krakenResultKeys = listOf("PAXGUSD"),
        yahooSymbol = "GC=F",
        category = "Metals"
    ),
    EUR_USD(
        symbol = "EUR/USD",
        displayName = "Euro / US Dollar",
        urduName = "یورو / امریکی ڈالر",
        pipSize = 0.0001,
        pipValuePerStdLotUsd = 10.0,
        decimals = 5,
        krakenPair = "EURUSD",
        krakenResultKeys = listOf("ZEURZUSD", "EURUSD"),
        yahooSymbol = "EURUSD=X",
        category = "Forex"
    ),
    GBP_USD(
        symbol = "GBP/USD",
        displayName = "British Pound / USD",
        urduName = "برطانوی پاؤنڈ / ڈالر",
        pipSize = 0.0001,
        pipValuePerStdLotUsd = 10.0,
        decimals = 5,
        krakenPair = "GBPUSD",
        krakenResultKeys = listOf("ZGBPZUSD", "GBPUSD"),
        yahooSymbol = "GBPUSD=X",
        category = "Forex"
    ),
    USD_JPY(
        symbol = "USD/JPY",
        displayName = "US Dollar / Japanese Yen",
        urduName = "امریکی ڈالر / جاپانی ین",
        pipSize = 0.01,
        pipValuePerStdLotUsd = 6.5,
        decimals = 3,
        krakenPair = "USDJPY",
        krakenResultKeys = listOf("ZUSDZJPY", "USDJPY"),
        yahooSymbol = "JPY=X",
        category = "Forex"
    ),
    BTC_USD(
        symbol = "BTC/USD",
        displayName = "Bitcoin / US Dollar",
        urduName = "بٹ کوائن / امریکی ڈالر",
        pipSize = 1.0,
        pipValuePerStdLotUsd = 1.0,
        decimals = 2,
        krakenPair = "XBTUSD",
        krakenResultKeys = listOf("XXBTZUSD", "XBTUSD"),
        yahooSymbol = "BTC-USD",
        category = "Crypto"
    );

    companion object {
        fun fromSymbol(symbol: String): TradingPair =
            entries.firstOrNull { it.symbol == symbol } ?: XAU_USD
    }
}

enum class Timeframe(
    val label: String,
    val krakenMinutes: Int,
    val yahooInterval: String,
    val yahooRange: String
) {
    M1("1m", 1, "1m", "1d"),
    M5("5m", 5, "5m", "1d"),
    M15("15m", 15, "15m", "5d"),
    M30("30m", 30, "30m", "5d"),
    H1("1H", 60, "60m", "1mo"),
    H4("4H", 240, "60m", "3mo"),
    D1("1D", 1440, "1d", "1y")
}

enum class DataFeedStatus {
    LIVE,
    DELAYED,
    UNAVAILABLE
}

enum class SignalAction {
    BUY,
    SELL,
    WAIT
}

enum class TradeDirection {
    BUY,
    SELL
}

enum class AppLanguage {
    ENGLISH,
    URDU
}

enum class TrendDirection {
    BULLISH,
    BEARISH,
    NEUTRAL
}

data class MarketTick(
    val pair: TradingPair,
    val lastPrice: Double,
    val bid: Double,
    val ask: Double,
    val open24h: Double,
    val high24h: Double,
    val low24h: Double,
    val changePercent: Double,
    val sourceName: String,
    val feedStatus: DataFeedStatus,
    val updatedAtMillis: Long,
    val sparkline: List<Double> = emptyList()
)

data class Candle(
    val timestampSec: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class CandlestickPattern(
    val nameEn: String,
    val nameUr: String,
    val bullish: Boolean?,
    val candleIndex: Int
)

data class TechnicalIndicators(
    val rsi14: Double,
    val macdLine: Double,
    val macdSignal: Double,
    val macdHistogram: Double,
    val ema20: Double,
    val ema50: Double,
    val sma200: Double,
    val atr14: Double,
    val nearestSupport: Double,
    val nearestResistance: Double,
    val trendDirection: TrendDirection,
    val higherTimeframeTrend: TrendDirection,
    val detectedPatterns: List<CandlestickPattern>,
    val ema20Series: List<Double?> = emptyList(),
    val ema50Series: List<Double?> = emptyList(),
    val rsiSeries: List<Double?> = emptyList(),
    val macdHistogramSeries: List<Double?> = emptyList()
)

data class TradingSignal(
    val id: String,
    val pair: TradingPair,
    val timeframe: Timeframe,
    val action: SignalAction,
    val entryPrice: Double,
    val stopLoss: Double,
    val takeProfit1: Double,
    val takeProfit2: Double,
    val riskRewardRatio: String,
    val confidencePercent: Int,
    val reasonEn: String,
    val reasonUr: String,
    val indicators: TechnicalIndicators,
    val generatedAtMillis: Long,
    val feedStatus: DataFeedStatus,
    val sourceName: String
)

data class RiskCalculationResult(
    val positionLots: Double,
    val units: Double,
    val riskAmountUsd: Double,
    val riskPercent: Double,
    val stopLossPips: Double,
    val rewardTp1Usd: Double,
    val rewardTp2Usd: Double,
    val warningEn: String? = null,
    val warningUr: String? = null
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long,
    val isSampleAi: Boolean = false
)

fun formatPrice(price: Double, pair: TradingPair): String {
    return "%.${pair.decimals}f".format(java.util.Locale.US, price)
}
