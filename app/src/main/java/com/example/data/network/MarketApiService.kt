package com.example.data.network

import android.util.Log
import com.example.domain.model.Candle
import com.example.domain.model.DataFeedStatus
import com.example.domain.model.MarketTick
import com.example.domain.model.Timeframe
import com.example.domain.model.TradingPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

class MarketDataUnavailableException(message: String) : IOException(message)

data class CandleFeedResult(
    val candles: List<Candle>,
    val feedStatus: DataFeedStatus,
    val sourceName: String
)

class MarketApiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private companion object {
        const val TAG = "MarketApiService"
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) BilalAITrader/1.0"
    }

    suspend fun fetchLiveMarketTicks(): Result<List<MarketTick>> = withContext(Dispatchers.IO) {
        try {
            val krakenTicks = fetchKrakenTickers()
            val goldYahoo = fetchYahooQuote(TradingPair.XAU_USD)

            val results = coroutineScope {
                TradingPair.entries.map { pair ->
                    async {
                        val tick = when (pair) {
                            TradingPair.XAU_USD -> {
                                // Prefer true Gold Futures/Spot feed (COMEX GC=F) when available, else PAXG/USD spot gold proxy
                                goldYahoo ?: krakenTicks[pair]
                            }
                            else -> krakenTicks[pair] ?: fetchYahooQuote(pair)
                        }
                        if (tick != null) {
                            val spark = fetchSparklineSafe(pair)
                            tick.copy(sparkline = spark)
                        } else {
                            null
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            if (results.isEmpty()) {
                Result.failure(
                    MarketDataUnavailableException(
                        "Unable to reach live market feeds. Check internet connectivity and tap Retry."
                    )
                )
            } else {
                Result.success(results)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching live market ticks", e)
            Result.failure(
                MarketDataUnavailableException(
                    e.localizedMessage ?: "Live market feed unavailable."
                )
            )
        }
    }

    suspend fun fetchCandles(pair: TradingPair, timeframe: Timeframe): Result<CandleFeedResult> =
        withContext(Dispatchers.IO) {
            try {
                // For XAU/USD prefer Yahoo COMEX Gold (GC=F) for 15m/30m/1h/1d, or Kraken PAXGUSD for 1m/5m/4h
                val primary = if (pair == TradingPair.XAU_USD) {
                    fetchYahooCandles(pair, timeframe) ?: fetchKrakenCandles(pair, timeframe)
                } else {
                    fetchKrakenCandles(pair, timeframe) ?: fetchYahooCandles(pair, timeframe)
                }

                if (primary != null && primary.candles.size >= 10) {
                    Result.success(primary)
                } else {
                    Result.failure(
                        MarketDataUnavailableException(
                            "Insufficient OHLC candle data for ${pair.symbol} (${timeframe.label})."
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching candles for ${pair.symbol} ${timeframe.label}", e)
                Result.failure(
                    MarketDataUnavailableException(
                        e.localizedMessage ?: "Candle feed unavailable for ${pair.symbol}."
                    )
                )
            }
        }

    private fun fetchKrakenTickers(): Map<TradingPair, MarketTick> {
        val pairsParam = TradingPair.entries.joinToString(",") { it.krakenPair }
        val url = "https://api.kraken.com/0/public/Ticker?pair=$pairsParam"
        val body = executeGet(url) ?: return emptyMap()
        val json = JSONObject(body)
        val errors = json.optJSONArray("error")
        if (errors != null && errors.length() > 0) {
            Log.w(TAG, "Kraken ticker error: $errors")
        }
        val resultObj = json.optJSONObject("result") ?: return emptyMap()
        val map = mutableMapOf<TradingPair, MarketTick>()
        val now = System.currentTimeMillis()

        for (pair in TradingPair.entries) {
            val matchedKey = pair.krakenResultKeys.firstOrNull { resultObj.has(it) } ?: continue
            val obj = resultObj.optJSONObject(matchedKey) ?: continue
            val ask = obj.optJSONArray("a")?.optString(0)?.toDoubleOrNull() ?: continue
            val bid = obj.optJSONArray("b")?.optString(0)?.toDoubleOrNull() ?: continue
            val last = obj.optJSONArray("c")?.optString(0)?.toDoubleOrNull() ?: continue
            val low24h = obj.optJSONArray("l")?.optString(1)?.toDoubleOrNull() ?: last
            val high24h = obj.optJSONArray("h")?.optString(1)?.toDoubleOrNull() ?: last
            val open = obj.optString("o").toDoubleOrNull() ?: last
            val changePct = if (open > 0.0) ((last - open) / open) * 100.0 else 0.0

            val sourceLabel = if (pair == TradingPair.XAU_USD) "Kraken PAXG/USD Spot Proxy" else "Kraken Live Feed"
            map[pair] = MarketTick(
                pair = pair,
                lastPrice = last,
                bid = bid,
                ask = ask,
                open24h = open,
                high24h = high24h,
                low24h = low24h,
                changePercent = changePct,
                sourceName = sourceLabel,
                feedStatus = DataFeedStatus.LIVE,
                updatedAtMillis = now
            )
        }
        return map
    }

    private fun fetchKrakenCandles(pair: TradingPair, timeframe: Timeframe): CandleFeedResult? {
        val url = "https://api.kraken.com/0/public/OHLC?pair=${pair.krakenPair}&interval=${timeframe.krakenMinutes}"
        val body = executeGet(url) ?: return null
        val json = JSONObject(body)
        val resultObj = json.optJSONObject("result") ?: return null
        val matchedKey = pair.krakenResultKeys.firstOrNull { resultObj.has(it) }
            ?: resultObj.keys().asSequence().firstOrNull { it != "last" }
            ?: return null
        val arr = resultObj.optJSONArray(matchedKey) ?: return null
        val candles = mutableListOf<Candle>()
        val startIdx = max(0, arr.length() - 160)
        for (i in startIdx until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            val ts = row.optLong(0)
            val open = row.optString(1).toDoubleOrNull() ?: continue
            val high = row.optString(2).toDoubleOrNull() ?: continue
            val low = row.optString(3).toDoubleOrNull() ?: continue
            val close = row.optString(4).toDoubleOrNull() ?: continue
            val vol = row.optString(6).toDoubleOrNull() ?: 0.0
            candles.add(Candle(ts, open, high, low, close, vol))
        }
        if (candles.isEmpty()) return null
        val source = if (pair == TradingPair.XAU_USD) "Kraken Spot Gold Proxy" else "Kraken Live OHLC"
        return CandleFeedResult(candles, DataFeedStatus.LIVE, source)
    }

    private fun fetchYahooQuote(pair: TradingPair): MarketTick? {
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/${pair.yahooSymbol}?interval=5m&range=1d"
        val body = executeGet(url) ?: return null
        val json = JSONObject(body)
        val resultArr = json.optJSONObject("chart")?.optJSONArray("result") ?: return null
        if (resultArr.length() == 0) return null
        val first = resultArr.getJSONObject(0)
        val meta = first.optJSONObject("meta") ?: return null

        val price = meta.optDouble("regularMarketPrice", Double.NaN)
        if (price.isNaN() || price <= 0.0) return null
        val prevClose = meta.optDouble("chartPreviousClose", price)
        val changePct = meta.optDouble(
            "regularMarketChangePercent",
            if (prevClose > 0.0) ((price - prevClose) / prevClose) * 100.0 else 0.0
        )
        val dayHigh = meta.optDouble("regularMarketDayHigh", price)
        val dayLow = meta.optDouble("regularMarketDayLow", price)
        val marketTimeSec = meta.optLong("regularMarketTime", 0L)
        val nowSec = System.currentTimeMillis() / 1000L
        val ageSec = if (marketTimeSec > 0L) (nowSec - marketTimeSec) else 0L
        val status = if (ageSec > 900L) DataFeedStatus.DELAYED else DataFeedStatus.LIVE
        val halfSpread = pair.pipSize * 1.5

        return MarketTick(
            pair = pair,
            lastPrice = price,
            bid = price - halfSpread,
            ask = price + halfSpread,
            open24h = prevClose,
            high24h = if (dayHigh.isNaN()) price else dayHigh,
            low24h = if (dayLow.isNaN()) price else dayLow,
            changePercent = if (changePct.isNaN()) 0.0 else changePct,
            sourceName = if (pair == TradingPair.XAU_USD) "COMEX Gold (Yahoo)" else "Yahoo Finance FX",
            feedStatus = status,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun fetchYahooCandles(pair: TradingPair, timeframe: Timeframe): CandleFeedResult? {
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/${pair.yahooSymbol}?interval=${timeframe.yahooInterval}&range=${timeframe.yahooRange}"
        val body = executeGet(url) ?: return null
        val json = JSONObject(body)
        val resultArr = json.optJSONObject("chart")?.optJSONArray("result") ?: return null
        if (resultArr.length() == 0) return null
        val first = resultArr.getJSONObject(0)
        val meta = first.optJSONObject("meta")
        val timestamps = first.optJSONArray("timestamp") ?: return null
        val quote = first.optJSONObject("indicators")
            ?.optJSONArray("quote")
            ?.optJSONObject(0) ?: return null

        val opens = quote.optJSONArray("open") ?: return null
        val highs = quote.optJSONArray("high") ?: return null
        val lows = quote.optJSONArray("low") ?: return null
        val closes = quote.optJSONArray("close") ?: return null
        val vols = quote.optJSONArray("volume")

        val rawCandles = mutableListOf<Candle>()
        for (i in 0 until timestamps.length()) {
            val o = opens.optDouble(i, Double.NaN)
            val h = highs.optDouble(i, Double.NaN)
            val l = lows.optDouble(i, Double.NaN)
            val c = closes.optDouble(i, Double.NaN)
            if (o.isNaN() || h.isNaN() || l.isNaN() || c.isNaN()) continue
            val v = vols?.optDouble(i, 0.0)?.let { if (it.isNaN()) 0.0 else it } ?: 0.0
            rawCandles.add(Candle(timestamps.optLong(i), o, h, l, c, v))
        }
        if (rawCandles.isEmpty()) return null

        val finalCandles = if (timeframe == Timeframe.H4) {
            aggregateTo4H(rawCandles).takeLast(140)
        } else {
            rawCandles.takeLast(160)
        }

        val marketTimeSec = meta?.optLong("regularMarketTime", 0L) ?: 0L
        val nowSec = System.currentTimeMillis() / 1000L
        val status = if (marketTimeSec > 0L && (nowSec - marketTimeSec) > 900L) {
            DataFeedStatus.DELAYED
        } else {
            DataFeedStatus.LIVE
        }
        val source = if (pair == TradingPair.XAU_USD) "COMEX Gold (Yahoo)" else "Yahoo Finance FX"
        return CandleFeedResult(finalCandles, status, source)
    }

    private fun aggregateTo4H(hourly: List<Candle>): List<Candle> {
        if (hourly.size < 4) return hourly
        return hourly.chunked(4).map { chunk ->
            Candle(
                timestampSec = chunk.first().timestampSec,
                open = chunk.first().open,
                high = chunk.maxOf { it.high },
                low = chunk.minOf { it.low },
                close = chunk.last().close,
                volume = chunk.sumOf { it.volume }
            )
        }
    }

    private fun fetchSparklineSafe(pair: TradingPair): List<Double> {
        return try {
            val candles = if (pair == TradingPair.XAU_USD) {
                fetchYahooCandles(pair, Timeframe.M15)?.candles
                    ?: fetchKrakenCandles(pair, Timeframe.M15)?.candles
            } else {
                fetchKrakenCandles(pair, Timeframe.M15)?.candles
                    ?: fetchYahooCandles(pair, Timeframe.M15)?.candles
            }
            candles?.takeLast(24)?.map { it.close } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun executeGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "HTTP ${resp.code} from $url")
                return null
            }
            resp.body?.string()
        }
    }
}
