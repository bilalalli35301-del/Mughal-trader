package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.SampleAiRepository
import com.example.data.local.BilalTraderDatabase
import com.example.data.local.DemoTradeEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.UserSettings
import com.example.data.network.MarketApiService
import com.example.data.repository.LocalTradingRepository
import com.example.domain.analysis.RiskCalculatorEngine
import com.example.domain.analysis.TechnicalAnalysisEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.Candle
import com.example.domain.model.ChatMessage
import com.example.domain.model.DataFeedStatus
import com.example.domain.model.MarketTick
import com.example.domain.model.SignalAction
import com.example.domain.model.TechnicalIndicators
import com.example.domain.model.Timeframe
import com.example.domain.model.TradeDirection
import com.example.domain.model.TradingPair
import com.example.domain.model.TradingSignal
import com.example.domain.model.formatPrice
import com.example.notifications.TradingNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

sealed interface AuthState {
    data object Checking : AuthState
    data class Unauthenticated(val errorMessage: String? = null, val isBusy: Boolean = false) : AuthState
    data class Authenticated(val user: UserEntity) : AuthState
}

sealed interface MarketState {
    data object Loading : MarketState
    data class Success(val ticks: List<MarketTick>, val lastUpdatedMillis: Long) : MarketState
    data class Error(val message: String) : MarketState
}

sealed interface ChartState {
    data object Loading : ChartState
    data class Success(
        val pair: TradingPair,
        val timeframe: Timeframe,
        val candles: List<Candle>,
        val indicators: TechnicalIndicators,
        val signal: TradingSignal,
        val feedStatus: DataFeedStatus,
        val sourceName: String
    ) : ChartState
    data class Error(val message: String) : ChartState
}

sealed interface SignalsState {
    data object Loading : SignalsState
    data class Success(val signals: List<TradingSignal>) : SignalsState
    data class Error(val message: String) : SignalsState
}

data class OrderDraft(
    val pair: TradingPair = TradingPair.XAU_USD,
    val direction: TradeDirection = TradeDirection.BUY,
    val lotSize: String = "0.05",
    val stopLoss: String = "",
    val takeProfit: String = ""
)

class TradingViewModel @JvmOverloads constructor(
    application: Application,
    private val marketApi: MarketApiService = MarketApiService(),
    private val aiRepository: AiRepository = SampleAiRepository()
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = BilalTraderDatabase.getInstance(appContext)
    private val prefs = UserPreferencesDataStore(appContext)
    private val repository = LocalTradingRepository(db, prefs)

    val settings: StateFlow<UserSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    private val _authState = MutableStateFlow<AuthState>(AuthState.Checking)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _marketState = MutableStateFlow<MarketState>(MarketState.Loading)
    val marketState: StateFlow<MarketState> = _marketState.asStateFlow()

    private val _selectedPair = MutableStateFlow(TradingPair.XAU_USD)
    val selectedPair: StateFlow<TradingPair> = _selectedPair.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow(Timeframe.M15)
    val selectedTimeframe: StateFlow<Timeframe> = _selectedTimeframe.asStateFlow()

    private val _chartState = MutableStateFlow<ChartState>(ChartState.Loading)
    val chartState: StateFlow<ChartState> = _chartState.asStateFlow()

    private val _signalsTimeframe = MutableStateFlow(Timeframe.H1)
    val signalsTimeframe: StateFlow<Timeframe> = _signalsTimeframe.asStateFlow()

    private val _signalsState = MutableStateFlow<SignalsState>(SignalsState.Loading)
    val signalsState: StateFlow<SignalsState> = _signalsState.asStateFlow()

    private val _dailySummary = MutableStateFlow("")
    val dailySummary: StateFlow<String> = _dailySummary.asStateFlow()

    private val _orderDraft = MutableStateFlow(OrderDraft())
    val orderDraft: StateFlow<OrderDraft> = _orderDraft.asStateFlow()

    private val _demoActionFeedback = MutableStateFlow<String?>(null)
    val demoActionFeedback: StateFlow<String?> = _demoActionFeedback.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val demoBalance: StateFlow<Double> = settings.flatMapLatest { s ->
        val uid = s.activeUserId
        if (uid.isNullOrBlank()) flowOf(UserPreferencesDataStore.DEFAULT_DEMO_BALANCE)
        else prefs.observeDemoBalance(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesDataStore.DEFAULT_DEMO_BALANCE)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val demoTrades: StateFlow<List<DemoTradeEntity>> = settings.flatMapLatest { s ->
        val uid = s.activeUserId
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else repository.observeTrades(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<NotificationEntity>> = settings.flatMapLatest { s ->
        val uid = s.activeUserId
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else repository.observeNotifications(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var pollingJob: Job? = null
    private val lastSignalActions = mutableMapOf<String, SignalAction>()
    private val notifiedBigMoves = mutableSetOf<String>()
    private var dailyLossWarned = false

    init {
        TradingNotificationHelper.ensureChannels(appContext)
        observeSession()
    }

    private fun observeSession() {
        viewModelScope.launch {
            prefs.settingsFlow.collect { s ->
                val uid = s.activeUserId
                if (uid.isNullOrBlank()) {
                    stopPolling()
                    if (_authState.value !is AuthState.Unauthenticated) {
                        _authState.value = AuthState.Unauthenticated()
                    }
                } else {
                    val user = repository.getUserById(uid)
                    if (user != null) {
                        val wasAuthed = _authState.value is AuthState.Authenticated
                        _authState.value = AuthState.Authenticated(user)
                        if (!wasAuthed) {
                            seedWelcomeChat(s.language)
                            startPolling()
                            loadChart(_selectedPair.value, _selectedTimeframe.value)
                            scanAllSignals(_signalsTimeframe.value)
                        }
                    } else {
                        prefs.setActiveUserId(null)
                        _authState.value = AuthState.Unauthenticated()
                    }
                }
            }
        }
    }

    private fun seedWelcomeChat(language: AppLanguage) {
        if (_chatMessages.value.isNotEmpty()) return
        val welcome = if (language == AppLanguage.URDU) {
            "السلام علیکم! میں بلال اے آئی ہوں۔ آپ مجھ سے اردو، ہندی یا انگریزی میں فاریکس ٹریڈنگ، سگنلز، رسک مینجمنٹ اور ٹریڈنگ سائیکالوجی کے بارے میں پوچھ سکتے ہیں۔"
        } else {
            "Assalam-o-Alaikum! I am Bilal AI. Ask me in Urdu, Hindi, or English about live signals, Forex fundamentals, 1% risk management, or trading psychology."
        }
        _chatMessages.value = listOf(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = welcome,
                timestampMillis = System.currentTimeMillis(),
                isSampleAi = true
            )
        )
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Unauthenticated(isBusy = true)
            val result = repository.loginUser(email, password)
            result.onSuccess { user ->
                _authState.value = AuthState.Authenticated(user)
            }.onFailure { err ->
                _authState.value = AuthState.Unauthenticated(
                    errorMessage = err.localizedMessage ?: "Sign in failed.",
                    isBusy = false
                )
            }
        }
    }

    fun register(fullName: String, email: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Unauthenticated(isBusy = true)
            val result = repository.registerUser(fullName, email, password)
            result.onSuccess { user ->
                _authState.value = AuthState.Authenticated(user)
            }.onFailure { err ->
                _authState.value = AuthState.Unauthenticated(
                    errorMessage = err.localizedMessage ?: "Registration failed.",
                    isBusy = false
                )
            }
        }
    }

    fun clearAuthError() {
        val cur = _authState.value
        if (cur is AuthState.Unauthenticated && cur.errorMessage != null) {
            _authState.value = cur.copy(errorMessage = null)
        }
    }

    fun logout() {
        viewModelScope.launch {
            stopPolling()
            _chatMessages.value = emptyList()
            repository.logout()
        }
    }

    fun deleteAccount() {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        viewModelScope.launch {
            stopPolling()
            _chatMessages.value = emptyList()
            repository.deleteAccount(uid)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(language)
            val ticks = (_marketState.value as? MarketState.Success)?.ticks ?: emptyList()
            val sigs = (_signalsState.value as? SignalsState.Success)?.signals ?: emptyList()
            if (ticks.isNotEmpty()) {
                _dailySummary.value = aiRepository.generateDailyMarketSummary(ticks, sigs, language).text
            }
        }
    }

    fun updateRiskSettings(defaultRiskPct: Double, maxDailyLossPct: Double) {
        viewModelScope.launch {
            prefs.updateRiskSettings(defaultRiskPct, maxDailyLossPct)
        }
    }

    fun updateNotificationToggles(signals: Boolean, moves: Boolean, slTp: Boolean, risk: Boolean) {
        viewModelScope.launch {
            prefs.updateNotificationToggles(signals, moves, slTp, risk)
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                refreshMarketTicks()
                delay(20_000L)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun refreshMarketTicks() {
        viewModelScope.launch {
            if (_marketState.value !is MarketState.Success) {
                _marketState.value = MarketState.Loading
            }
            val result = marketApi.fetchLiveMarketTicks()
            result.onSuccess { ticks ->
                _marketState.value = MarketState.Success(ticks, System.currentTimeMillis())
                val sigs = (_signalsState.value as? SignalsState.Success)?.signals ?: emptyList()
                _dailySummary.value = aiRepository.generateDailyMarketSummary(
                    ticks = ticks,
                    signals = sigs,
                    language = settings.value.language
                ).text
                evaluateOpenDemoTrades(ticks)
                checkSignificantMarketMoves(ticks)
            }.onFailure { err ->
                Log.e("TradingVM", "Market tick fetch failed", err)
                if (_marketState.value !is MarketState.Success) {
                    _marketState.value = MarketState.Error(
                        err.localizedMessage ?: "Live market data unavailable."
                    )
                }
            }
        }
    }

    fun selectPairAndTimeframe(pair: TradingPair, timeframe: Timeframe) {
        _selectedPair.value = pair
        _selectedTimeframe.value = timeframe
        loadChart(pair, timeframe)
    }

    fun loadChart(pair: TradingPair = _selectedPair.value, timeframe: Timeframe = _selectedTimeframe.value) {
        viewModelScope.launch {
            _chartState.value = ChartState.Loading
            try {
                val higherTf = when (timeframe) {
                    Timeframe.M1, Timeframe.M5, Timeframe.M15 -> Timeframe.H1
                    Timeframe.M30, Timeframe.H1 -> Timeframe.H4
                    Timeframe.H4, Timeframe.D1 -> Timeframe.D1
                }
                val primaryRes = marketApi.fetchCandles(pair, timeframe)
                val higherRes = marketApi.fetchCandles(pair, higherTf)

                primaryRes.onSuccess { feed ->
                    val higherCandles = higherRes.getOrNull()?.candles ?: emptyList()
                    val signal = TechnicalAnalysisEngine.analyzeSignal(
                        pair = pair,
                        timeframe = timeframe,
                        primaryCandles = feed.candles,
                        higherTfCandles = higherCandles,
                        feedStatus = feed.feedStatus,
                        sourceName = feed.sourceName
                    )
                    _chartState.value = ChartState.Success(
                        pair = pair,
                        timeframe = timeframe,
                        candles = feed.candles,
                        indicators = signal.indicators,
                        signal = signal,
                        feedStatus = feed.feedStatus,
                        sourceName = feed.sourceName
                    )
                }.onFailure { err ->
                    _chartState.value = ChartState.Error(
                        err.localizedMessage ?: "Chart data unavailable for ${pair.symbol}."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chartState.value = ChartState.Error(e.localizedMessage ?: "Failed to load chart.")
            }
        }
    }

    fun scanAllSignals(timeframe: Timeframe = _signalsTimeframe.value) {
        _signalsTimeframe.value = timeframe
        viewModelScope.launch {
            _signalsState.value = SignalsState.Loading
            try {
                val higherTf = if (timeframe == Timeframe.D1 || timeframe == Timeframe.H4) {
                    Timeframe.D1
                } else {
                    Timeframe.H4
                }
                val signals = coroutineScope {
                    TradingPair.entries.map { pair ->
                        async {
                            val primary = marketApi.fetchCandles(pair, timeframe).getOrNull()
                            val higher = marketApi.fetchCandles(pair, higherTf).getOrNull()
                            if (primary != null && primary.candles.size >= 15) {
                                TechnicalAnalysisEngine.analyzeSignal(
                                    pair = pair,
                                    timeframe = timeframe,
                                    primaryCandles = primary.candles,
                                    higherTfCandles = higher?.candles ?: emptyList(),
                                    feedStatus = primary.feedStatus,
                                    sourceName = primary.sourceName
                                )
                            } else {
                                null
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
                if (signals.isEmpty()) {
                    _signalsState.value = SignalsState.Error("Unable to analyze live signals. Check network connection.")
                } else {
                    _signalsState.value = SignalsState.Success(signals)
                    val ticks = (_marketState.value as? MarketState.Success)?.ticks ?: emptyList()
                    if (ticks.isNotEmpty()) {
                        _dailySummary.value = aiRepository.generateDailyMarketSummary(
                            ticks = ticks,
                            signals = signals,
                            language = settings.value.language
                        ).text
                    }
                    notifyNewActionableSignals(signals)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _signalsState.value = SignalsState.Error(e.localizedMessage ?: "Signal analysis failed.")
            }
        }
    }

    private suspend fun notifyNewActionableSignals(signals: List<TradingSignal>) {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        val s = settings.value
        if (!s.notifySignals) return

        for (sig in signals) {
            val prev = lastSignalActions[sig.pair.symbol]
            lastSignalActions[sig.pair.symbol] = sig.action
            if (sig.action != SignalAction.WAIT && prev != sig.action) {
                val titleEn = "${sig.action.name} Signal: ${sig.pair.symbol} (${sig.timeframe.label})"
                val titleUr = "${sig.pair.symbol} پر نیا ${sig.action.name} سگنل"
                val bodyEn = "Entry ${formatPrice(sig.entryPrice, sig.pair)} • SL ${formatPrice(sig.stopLoss, sig.pair)} • TP1 ${formatPrice(sig.takeProfit1, sig.pair)} (${sig.confidencePercent}% conf.)"
                val bodyUr = "انٹری ${formatPrice(sig.entryPrice, sig.pair)} • اسٹاپ لاس ${formatPrice(sig.stopLoss, sig.pair)} • ٹیک پرافٹ ${formatPrice(sig.takeProfit1, sig.pair)}"

                repository.logNotification(uid, titleEn, titleUr, bodyEn, bodyUr, "SIGNAL")
                TradingNotificationHelper.postNotification(
                    context = appContext,
                    channelId = TradingNotificationHelper.CHANNEL_SIGNALS,
                    title = if (s.language == AppLanguage.URDU) titleUr else titleEn,
                    body = if (s.language == AppLanguage.URDU) bodyUr else bodyEn,
                    notificationId = sig.pair.symbol.hashCode()
                )
            }
        }
    }

    private suspend fun checkSignificantMarketMoves(ticks: List<MarketTick>) {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        val s = settings.value
        if (!s.notifyMarketMoves) return
        for (tick in ticks) {
            if (abs(tick.changePercent) >= 1.5 && notifiedBigMoves.add(tick.pair.symbol)) {
                val dirEn = if (tick.changePercent >= 0) "surged" else "dropped"
                val titleEn = "Market Move: ${tick.pair.symbol}"
                val titleUr = "مارکیٹ میں بڑی حرکت: ${tick.pair.symbol}"
                val bodyEn = "${tick.pair.symbol} $dirEn ${"%.2f".format(java.util.Locale.US, tick.changePercent)}% to ${formatPrice(tick.lastPrice, tick.pair)}."
                val bodyUr = "${tick.pair.symbol} کی قیمت میں ${"%.2f".format(java.util.Locale.US, tick.changePercent)}% تبدیلی، نئی قیمت ${formatPrice(tick.lastPrice, tick.pair)}۔"
                repository.logNotification(uid, titleEn, titleUr, bodyEn, bodyUr, "MARKET")
                TradingNotificationHelper.postNotification(
                    context = appContext,
                    channelId = TradingNotificationHelper.CHANNEL_ALERTS,
                    title = if (s.language == AppLanguage.URDU) titleUr else titleEn,
                    body = if (s.language == AppLanguage.URDU) bodyUr else bodyEn,
                    notificationId = ("MOVE_" + tick.pair.symbol).hashCode()
                )
            }
        }
    }

    private suspend fun evaluateOpenDemoTrades(ticks: List<MarketTick>) {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        val tickMap = ticks.associateBy { it.pair.symbol }
        val openTrades = repository.getOpenTrades(uid)
        var currentBal = demoBalance.value
        val s = settings.value

        for (trade in openTrades) {
            val tick = tickMap[trade.pairSymbol] ?: continue
            val price = tick.lastPrice
            val isBuy = trade.direction == TradeDirection.BUY.name
            val hitSl = trade.stopLoss > 0.0 && ((isBuy && price <= trade.stopLoss) || (!isBuy && price >= trade.stopLoss))
            val hitTp = trade.takeProfit > 0.0 && ((isBuy && price >= trade.takeProfit) || (!isBuy && price <= trade.takeProfit))

            if (hitSl || hitTp) {
                val reason = if (hitTp) "TP" else "SL"
                val exitPrice = if (hitTp) trade.takeProfit else trade.stopLoss
                val pnl = repository.closeDemoTrade(uid, trade, exitPrice, currentBal, reason)
                currentBal = (currentBal + pnl).coerceAtLeast(0.0)
                if (s.notifySlTp) {
                    val labelEn = if (hitTp) "Take Profit Hit" else "Stop Loss Triggered"
                    val labelUr = if (hitTp) "ٹیک پرافٹ ہٹ ہو گیا" else "اسٹاپ لاس ٹریگر ہو گیا"
                    val bodyEn = "${trade.pairSymbol} ${trade.direction} closed at ${formatPrice(exitPrice, tick.pair)} (Demo P&L: ${"%.2f".format(java.util.Locale.US, pnl)} USD)"
                    val bodyUr = "${trade.pairSymbol} ڈیمو ٹریڈ ${formatPrice(exitPrice, tick.pair)} پر بند ہوئی (نفع/نقصان: ${"%.2f".format(java.util.Locale.US, pnl)} ڈالر)"
                    repository.logNotification(uid, labelEn, labelUr, bodyEn, bodyUr, "SL_TP")
                    TradingNotificationHelper.postNotification(
                        context = appContext,
                        channelId = TradingNotificationHelper.CHANNEL_ALERTS,
                        title = if (s.language == AppLanguage.URDU) labelUr else labelEn,
                        body = if (s.language == AppLanguage.URDU) bodyUr else bodyEn,
                        notificationId = trade.id.hashCode()
                    )
                }
            }
        }

        // Check max daily loss limit warning
        val dailyLoss = computeDailyRealizedLossUsd()
        val maxAllowedLoss = currentBal * (s.maxDailyLossPercent / 100.0)
        if (s.notifyRiskWarnings && !dailyLossWarned && dailyLoss >= maxAllowedLoss && maxAllowedLoss > 0) {
            dailyLossWarned = true
            val titleEn = "Max Daily Loss Limit Reached"
            val titleUr = "روزانہ نقصان کی زیادہ سے زیادہ حد پوری"
            val bodyEn = "Demo daily loss ($${"%.2f".format(java.util.Locale.US, dailyLoss)}) reached your ${s.maxDailyLossPercent}% limit. Pause and review your setups."
            val bodyUr = "آج کا ڈیمو نقصان $${"%.2f".format(java.util.Locale.US, dailyLoss)} آپ کی ${s.maxDailyLossPercent}% حد تک پہنچ گیا ہے۔"
            repository.logNotification(uid, titleEn, titleUr, bodyEn, bodyUr, "RISK")
            TradingNotificationHelper.postNotification(
                context = appContext,
                channelId = TradingNotificationHelper.CHANNEL_ALERTS,
                title = if (s.language == AppLanguage.URDU) titleUr else titleEn,
                body = if (s.language == AppLanguage.URDU) bodyUr else bodyEn,
                notificationId = 9001
            )
        }
    }

    fun computeDailyRealizedLossUsd(): Double {
        val dayStart = System.currentTimeMillis() - 86_400_000L
        val sum = demoTrades.value
            .filter { it.status == "CLOSED" && (it.closedAt ?: 0L) >= dayStart }
            .sumOf { it.realizedPnlUsd }
        return if (sum < 0.0) abs(sum) else 0.0
    }

    fun computeDailyPnlUsd(): Double {
        val dayStart = System.currentTimeMillis() - 86_400_000L
        val realized = demoTrades.value
            .filter { it.status == "CLOSED" && (it.closedAt ?: 0L) >= dayStart }
            .sumOf { it.realizedPnlUsd }
        val unrealized = computeTotalUnrealizedPnlUsd()
        return realized + unrealized
    }

    fun computeTotalUnrealizedPnlUsd(): Double {
        val ticks = (_marketState.value as? MarketState.Success)?.ticks?.associateBy { it.pair.symbol }
            ?: return 0.0
        return demoTrades.value
            .filter { it.status == "OPEN" }
            .sumOf { trade ->
                val tick = ticks[trade.pairSymbol] ?: return@sumOf 0.0
                val dir = if (trade.direction == TradeDirection.BUY.name) TradeDirection.BUY else TradeDirection.SELL
                RiskCalculatorEngine.calculatePnlUsd(
                    pair = tick.pair,
                    direction = dir,
                    entryPrice = trade.entryPrice,
                    currentOrExitPrice = tick.lastPrice,
                    lotSize = trade.lotSize
                )
            }
    }

    fun prefillOrderFromSignal(signal: TradingSignal) {
        val dir = if (signal.action == SignalAction.SELL) TradeDirection.SELL else TradeDirection.BUY
        val slPips = RiskCalculatorEngine.pipsBetween(signal.entryPrice, signal.stopLoss, signal.pair)
        val riskCalc = RiskCalculatorEngine.calculatePositionSize(
            accountBalanceUsd = demoBalance.value,
            riskPercent = settings.value.defaultRiskPercent,
            stopLossPips = slPips,
            pair = signal.pair,
            maxDailyLossPercent = settings.value.maxDailyLossPercent,
            currentDailyLossUsd = computeDailyRealizedLossUsd()
        )
        _orderDraft.value = OrderDraft(
            pair = signal.pair,
            direction = dir,
            lotSize = "%.2f".format(java.util.Locale.US, riskCalc.positionLots),
            stopLoss = formatPrice(signal.stopLoss, signal.pair),
            takeProfit = formatPrice(signal.takeProfit1, signal.pair)
        )
    }

    fun updateOrderDraft(draft: OrderDraft) {
        _orderDraft.value = draft
    }

    fun placeDemoOrder(
        pair: TradingPair,
        direction: TradeDirection,
        lotSize: Double,
        stopLoss: Double,
        takeProfit: Double
    ) {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        val tick = (_marketState.value as? MarketState.Success)?.ticks?.firstOrNull { it.pair == pair }
        if (tick == null) {
            _demoActionFeedback.value = "Cannot place demo order: live price for ${pair.symbol} is unavailable."
            return
        }
        val entry = if (direction == TradeDirection.BUY) tick.ask else tick.bid
        viewModelScope.launch {
            val res = repository.openDemoTrade(uid, pair, direction, lotSize, entry, stopLoss, takeProfit)
            res.onSuccess {
                _demoActionFeedback.value = "Demo ${direction.name} ${pair.symbol} ($lotSize lots) opened at ${formatPrice(entry, pair)}."
            }.onFailure { err ->
                _demoActionFeedback.value = err.localizedMessage ?: "Unable to open demo trade."
            }
        }
    }

    fun closeDemoOrder(trade: DemoTradeEntity) {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        val tick = (_marketState.value as? MarketState.Success)?.ticks?.firstOrNull { it.pair.symbol == trade.pairSymbol }
        if (tick == null) {
            _demoActionFeedback.value = "Live market price unavailable to close ${trade.pairSymbol}."
            return
        }
        viewModelScope.launch {
            val pnl = repository.closeDemoTrade(uid, trade, tick.lastPrice, demoBalance.value, "MANUAL")
            _demoActionFeedback.value = "Closed ${trade.pairSymbol} demo trade (P&L: ${"%.2f".format(java.util.Locale.US, pnl)} USD)."
        }
    }

    fun resetDemoAccount() {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        viewModelScope.launch {
            dailyLossWarned = false
            repository.resetDemoAccount(uid)
            _demoActionFeedback.value = "Demo account reset to $10,000.00 virtual funds."
        }
    }

    fun clearDemoFeedback() {
        _demoActionFeedback.value = null
    }

    fun sendChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _chatBusy.value) return
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean,
            timestampMillis = System.currentTimeMillis()
        )
        _chatMessages.value = _chatMessages.value + userMsg
        _chatBusy.value = true

        viewModelScope.launch {
            try {
                val ticks = (_marketState.value as? MarketState.Success)?.ticks ?: emptyList()
                val sigs = (_signalsState.value as? SignalsState.Success)?.signals ?: emptyList()
                val res = aiRepository.chatWithBilalAi(
                    userMessage = clean,
                    history = _chatMessages.value,
                    marketTicks = ticks,
                    signals = sigs,
                    demoBalance = demoBalance.value,
                    dailyPnl = computeDailyPnlUsd(),
                    preferredLanguage = settings.value.language
                )
                val botMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = res.text,
                    timestampMillis = System.currentTimeMillis(),
                    isSampleAi = res.isSampleResponse
                )
                _chatMessages.value = _chatMessages.value + botMsg
            } finally {
                _chatBusy.value = false
            }
        }
    }

    fun markNotificationsRead() {
        val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
        viewModelScope.launch {
            repository.markAllNotificationsRead(uid)
        }
    }
}
