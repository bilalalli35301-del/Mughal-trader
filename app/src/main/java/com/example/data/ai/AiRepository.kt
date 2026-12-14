package com.example.data.ai

import com.example.domain.model.AppLanguage
import com.example.domain.model.ChatMessage
import com.example.domain.model.MarketTick
import com.example.domain.model.SignalAction
import com.example.domain.model.TradingSignal
import com.example.domain.model.formatPrice
import kotlin.math.roundToInt

data class AiNarrativeResult(
    val text: String,
    val isSampleResponse: Boolean = true
)

interface AiRepository {
    suspend fun generateDailyMarketSummary(
        ticks: List<MarketTick>,
        signals: List<TradingSignal>,
        language: AppLanguage
    ): AiNarrativeResult

    suspend fun chatWithBilalAi(
        userMessage: String,
        history: List<ChatMessage>,
        marketTicks: List<MarketTick>,
        signals: List<TradingSignal>,
        demoBalance: Double,
        dailyPnl: Double,
        preferredLanguage: AppLanguage
    ): AiNarrativeResult
}

/**
 * Sample implementation used when Firebase AI Logic is not enabled.
 * All outputs are clearly labeled as sample responses and grounded in live quantitative indicators.
 */
class SampleAiRepository : AiRepository {

    override suspend fun generateDailyMarketSummary(
        ticks: List<MarketTick>,
        signals: List<TradingSignal>,
        language: AppLanguage
    ): AiNarrativeResult {
        if (ticks.isEmpty()) {
            val emptyMsg = if (language == AppLanguage.URDU) {
                "[نمونہ اے آئی خلاصہ — فائربیس درکار ہے]\nمارکیٹ ڈیٹا دستیاب ہونے پر یہاں روزانہ کا تجزیہ دکھایا جائے گا۔"
            } else {
                "[Sample AI Summary — Firebase Required]\nConnect to live market feeds to generate your daily market briefing."
            }
            return AiNarrativeResult(emptyMsg, isSampleResponse = true)
        }

        val topMover = ticks.maxByOrNull { kotlin.math.abs(it.changePercent) } ?: ticks.first()
        val buyCount = signals.count { it.action == SignalAction.BUY }
        val sellCount = signals.count { it.action == SignalAction.SELL }
        val waitCount = signals.count { it.action == SignalAction.WAIT }

        val text = if (language == AppLanguage.URDU) {
            "[نمونہ اے آئی خلاصہ — فائربیس اے آئی لوجک فعال نہیں]\n" +
                "آج کی مارکیٹ میں سب سے زیادہ حرکت ${topMover.pair.symbol} میں دیکھی گئی (${"%.2f".format(java.util.Locale.US, topMover.changePercent)}%)، " +
                "موجودہ قیمت ${formatPrice(topMover.lastPrice, topMover.pair)} ہے۔ " +
                "تکنیکی اشاروں کے مطابق $buyCount خرید (BUY)، $sellCount فروخت (SELL) اور $waitCount انتظار (WAIT) سگنل موجود ہیں۔ " +
                "ہمیشہ اسٹاپ لاس اور 1% رسک اصول کی پابندی کریں۔"
        } else {
            "[Sample AI Summary — Firebase Required]\n" +
                "Top mover right now is ${topMover.pair.symbol} at ${formatPrice(topMover.lastPrice, topMover.pair)} " +
                "(${"%.2f".format(java.util.Locale.US, topMover.changePercent)}%). " +
                "Technical scanner shows $buyCount BUY, $sellCount SELL, and $waitCount WAIT setups across tracked pairs. " +
                "No signal is 100% guaranteed — keep risk capped at 1% per trade."
        }
        return AiNarrativeResult(text, isSampleResponse = true)
    }

    override suspend fun chatWithBilalAi(
        userMessage: String,
        history: List<ChatMessage>,
        marketTicks: List<MarketTick>,
        signals: List<TradingSignal>,
        demoBalance: Double,
        dailyPnl: Double,
        preferredLanguage: AppLanguage
    ): AiNarrativeResult {
        val lower = userMessage.lowercase()
        val hasUrduScript = userMessage.any { it in '\u0600'..'\u06FF' }
        val isRomanUrduOrHindi = listOf(
            "salam", "assalam", "namaste", "kya", "kaise", "kyun", "samjhao",
            "samjha", "batao", "khareed", "bech", "nuksan", "munafa", "paisa",
            "sona", "urdu", "hindi", "bhai", "shukriya", "madad", "seekhna"
        ).any { it in lower }

        val replyInUrdu = hasUrduScript || preferredLanguage == AppLanguage.URDU
        val replyInRoman = !hasUrduScript && isRomanUrduOrHindi

        val goldTick = marketTicks.firstOrNull { it.pair.symbol == "XAU/USD" }
        val targetSignal = signals.firstOrNull { sig ->
            lower.contains(sig.pair.symbol.lowercase()) ||
                (lower.contains("gold") || lower.contains("sona") || lower.contains("سونا")) && sig.pair.symbol == "XAU/USD" ||
                (lower.contains("eur") || lower.contains("euro")) && sig.pair.symbol == "EUR/USD" ||
                (lower.contains("gbp") || lower.contains("pound")) && sig.pair.symbol == "GBP/USD" ||
                (lower.contains("jpy") || lower.contains("yen")) && sig.pair.symbol == "USD/JPY" ||
                (lower.contains("btc") || lower.contains("bitcoin")) && sig.pair.symbol == "BTC/USD"
        } ?: signals.firstOrNull()

        val response = when {
            lower.contains("psych") || lower.contains("emotion") || lower.contains("fear") ||
                lower.contains("greed") || lower.contains("نفسیات") || lower.contains("صبر") -> {
                when {
                    replyInUrdu -> "[نمونہ بلال اے آئی جواب — فائربیس درکار ہے]\n" +
                        "ٹریڈنگ میں کامیابی کا 80% حصہ آپ کے جذبات پر قابو (Trading Psychology) پر منحصر ہے:\n" +
                        "1. لالچ (Greed) سے بچیں: بڑے منافع کے چکر میں زیادہ لاٹ سائز نہ لگائیں۔\n" +
                        "2. بدلہ ٹریڈنگ (Revenge Trading) نہ کریں: اگر اسٹاپ لاس ہٹ ہو جائے تو فوراً دوسری ٹریڈ نہ کھولیں۔\n" +
                        "3. ہر ٹریڈ میں صرف 1% رسک لیں تاکہ نقصان کی صورت میں ذہنی دباؤ نہ ہو۔"
                    replyInRoman -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Trading psychology sab se ahem hai:\n" +
                        "1. Lalach aur khauf par qabu rakhein — hamesha apna Stop Loss pehle se set karein.\n" +
                        "2. Loss ke baad foran revenge trade na karein; thoda waqfay ke baad chart dubara dekhein.\n" +
                        "3. Har trade mein sirf 1% risk lein taa ke aap sukoon se faisla kar sakein."
                    else -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Trading psychology is what separates consistent traders from gamblers:\n" +
                        "1. Never revenge-trade after a Stop Loss — step away and wait for the next clean A+ setup.\n" +
                        "2. Keep risk at 1% per trade so a single loss never triggers panic.\n" +
                        "3. Accept uncertainty: even strong setups can lose, which is why Risk-to-Reward (1:2+) matters."
                }
            }

            lower.contains("risk") || lower.contains("1%") || lower.contains("lot") ||
                lower.contains("nuksan") || lower.contains("رسک") || lower.contains("نقصان") -> {
                val riskDollar = demoBalance * 0.01
                when {
                    replyInUrdu -> "[نمونہ بلال اے آئی جواب — فائربیس درکار ہے]\n" +
                        "اسمارٹ رسک مینجمنٹ کا سنہری اصول 1% رسک فی ٹریڈ ہے:\n" +
                        "• آپ کے موجودہ ڈیمو بیلنس $${"%.2f".format(java.util.Locale.US, demoBalance)} پر 1% رسک $${"%.2f".format(java.util.Locale.US, riskDollar)} بنتا ہے۔\n" +
                        "• ہمیشہ ٹریڈ کھولنے سے پہلے Stop Loss لگائیں۔\n" +
                        "• روزانہ کے زیادہ سے زیادہ نقصان کی حد (مثلاً 3%) سے آگے ہرگز نہ جائیں۔"
                    replyInRoman -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Smart Risk Management ka sab se zaroori usool 1% rule hai:\n" +
                        "• Aap ke $${"%.2f".format(java.util.Locale.US, demoBalance)} demo balance par 1% risk $${"%.2f".format(java.util.Locale.US, riskDollar)} banta hai.\n" +
                        "• Hamesha Stop Loss ke mutabiq Lot Size calculate karein (Risk Calculator tab use karein).\n" +
                        "• Kabhi bhi guaranteed profit ka wada ya 100% yaqeen na karein."
                    else -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Professional Risk Management protects your account first:\n" +
                        "• On your $${"%.2f".format(java.util.Locale.US, demoBalance)} demo balance, 1% risk equals $${"%.2f".format(java.util.Locale.US, riskDollar)} max loss per trade.\n" +
                        "• Always size your lots from your Stop Loss distance using the Risk Calculator tab.\n" +
                        "• Respect your Max Daily Loss limit to avoid emotional overtrading."
                }
            }

            lower.contains("signal") || lower.contains("explain") || lower.contains("samjha") ||
                lower.contains("gold") || lower.contains("xau") || lower.contains("eur") ||
                lower.contains("سگنل") || lower.contains("سمجھ") -> {
                if (targetSignal != null) {
                    val s = targetSignal
                    when {
                        replyInUrdu -> "[نمونہ بلال اے آئی جواب — فائربیس درکار ہے]\n" +
                            "${s.pair.symbol} (${s.timeframe.label}) کا موجودہ سگنل: ${s.action.name}\n" +
                            "• انٹری: ${formatPrice(s.entryPrice, s.pair)} | اسٹاپ لاس: ${formatPrice(s.stopLoss, s.pair)}\n" +
                            "• ٹیک پرافٹ 1: ${formatPrice(s.takeProfit1, s.pair)} | ٹیک پرافٹ 2: ${formatPrice(s.takeProfit2, s.pair)}\n" +
                            "• RSI: ${s.indicators.rsi14.roundToInt()} | اعتماد: ${s.confidencePercent}%\n" +
                            "آسان اردو وضاحت: ${s.reasonUr}\n" +
                            "یاد رکھیں: کوئی بھی سگنل 100% یقینی نہیں ہوتا، پہلے ڈیمو میں پریکٹس کریں۔"
                        replyInRoman -> "[Sample Bilal AI — Firebase Required]\n" +
                            "${s.pair.symbol} (${s.timeframe.label}) ka signal ${s.action.name} hai:\n" +
                            "• Entry: ${formatPrice(s.entryPrice, s.pair)} | SL: ${formatPrice(s.stopLoss, s.pair)} | TP1: ${formatPrice(s.takeProfit1, s.pair)}\n" +
                            "• RSI(14): ${s.indicators.rsi14.roundToInt()} | Confidence: ${s.confidencePercent}%\n" +
                            "Wajah: ${s.reasonEn}\n" +
                            "Hamesha yaad rakhein: koi signal 100% guaranteed nahi hota, pehle Demo account mein practice karein."
                        else -> "[Sample Bilal AI — Firebase Required]\n" +
                            "Latest ${s.pair.symbol} (${s.timeframe.label}) technical signal is **${s.action.name}** (${s.confidencePercent}% confidence):\n" +
                            "• Entry: ${formatPrice(s.entryPrice, s.pair)} | SL: ${formatPrice(s.stopLoss, s.pair)} | TP1: ${formatPrice(s.takeProfit1, s.pair)} | TP2: ${formatPrice(s.takeProfit2, s.pair)} (R:R ${s.riskRewardRatio})\n" +
                            "• RSI(14): ${s.indicators.rsi14.roundToInt()}, Support: ${formatPrice(s.indicators.nearestSupport, s.pair)}, Resistance: ${formatPrice(s.indicators.nearestResistance, s.pair)}\n" +
                            "Reason: ${s.reasonEn}\n" +
                            "Note: Signals are technical probabilities, never profit guarantees."
                    }
                } else {
                    if (replyInUrdu) "[نمونہ بلال اے آئی جواب — فائربیس درکار ہے]\nبراہِ کرم لائیو چارٹ یا سگنل اسکرین سے ڈیٹا ریفریش کریں تاکہ میں موجودہ سگنل کی وضاحت کر سکوں۔"
                    else "[Sample Bilal AI — Firebase Required]\nPlease refresh live market data so I can break down the current indicators for you."
                }
            }

            lower.contains("beginner") || lower.contains("learn") || lower.contains("basic") ||
                lower.contains("forex") || lower.contains("seekh") || lower.contains("بنیادی") -> {
                when {
                    replyInUrdu -> "[نمونہ بلال اے آئی جواب — فائربیس درکار ہے]\n" +
                        "فاریکس ٹریڈنگ سیکھنے کے 4 بنیادی قدم:\n" +
                        "1. کرنسی جوڑے (Pairs) اور Pip کو سمجھیں (مثلاً EUR/USD میں 0.0001 ایک پپ ہے)۔\n" +
                        "2. سپورٹ اور ریزسٹنس (Support & Resistance) دیکھ کر خریداری یا فروخت کی سطح پہچانیں۔\n" +
                        "3. RSI اور EMA جیسے اشاروں کو ٹرینڈ کے ساتھ ملا کر استعمال کریں۔\n" +
                        "4. اصلی پیسوں سے پہلے ڈیمو اکاؤنٹ ($10,000) پر کم از کم چند ہفتے پریکٹس کریں۔"
                    replyInRoman -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Forex trading shuru karne ke 4 bunyadi qadam:\n" +
                        "1. Currency Pairs aur Pip samjhein.\n" +
                        "2. Support aur Resistance levels par candlestick patterns dekhein.\n" +
                        "3. RSI (overbought/oversold) aur EMA trend direction check karein.\n" +
                        "4. Pehle Bilal AI Trader ke $10,000 Demo account par 1% risk ke sath practice karein."
                    else -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Forex Roadmap (Beginner to Pro):\n" +
                        "1. Master Pips, Lots, and Spreads before placing any order.\n" +
                        "2. Identify Higher-Timeframe Trend (EMA 20 / EMA 50) + Key Support & Resistance.\n" +
                        "3. Confirm momentum with RSI(14), MACD, and Candlestick Patterns.\n" +
                        "4. Practice every setup in your $10,000 Demo Account using strict 1% risk per trade."
                }
            }

            else -> {
                val goldNote = goldTick?.let {
                    "XAU/USD: ${formatPrice(it.lastPrice, it.pair)}"
                } ?: ""
                when {
                    replyInUrdu -> "[نمونہ بلال اے آئی جواب — فائربیس درکار ہے]\n" +
                        "وعلیکم السلام! میں بلال اے آئی ہوں۔ $goldNote\n" +
                        "آپ مجھ سے اردو، ہندی یا انگریزی میں پوچھ سکتے ہیں:\n" +
                        "• موجودہ سگنل کی اردو وضاحت\n" +
                        "• فاریکس اور گولڈ ٹریڈنگ کی تعلیم\n" +
                        "• 1% رسک مینجمنٹ اور ٹریڈنگ سائیکالوجی"
                    replyInRoman -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Assalam-o-Alaikum / Namaste! Main Bilal AI hoon. $goldNote\n" +
                        "Aap mujh se pooch sakte hain:\n" +
                        "• 'Signal samjhao' (Gold, EUR/USD, GBP/USD)\n" +
                        "• 'Forex basics seekhna hai'\n" +
                        "• 'Risk management aur 1% rule'\n" +
                        "• 'Trading psychology'"
                    else -> "[Sample Bilal AI — Firebase Required]\n" +
                        "Hello! I am Bilal AI (Urdu, Hindi & English). $goldNote\n" +
                        "Ask me to:\n" +
                        "• Explain any live BUY/SELL/WAIT signal in simple Urdu or English\n" +
                        "• Teach Forex basics, RSI, MACD, EMA, or Support & Resistance\n" +
                        "• Coach you on 1% risk management and trading psychology"
                }
            }
        }
        return AiNarrativeResult(response, isSampleResponse = true)
    }
}
