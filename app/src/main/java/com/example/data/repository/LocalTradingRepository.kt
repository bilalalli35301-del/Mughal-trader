package com.example.data.repository

import com.example.data.local.BilalTraderDatabase
import com.example.data.local.DemoTradeEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PasswordHasher
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.domain.analysis.RiskCalculatorEngine
import com.example.domain.model.TradeDirection
import com.example.domain.model.TradingPair
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class LocalTradingRepository(
    private val db: BilalTraderDatabase,
    private val prefs: UserPreferencesDataStore
) {
    private val userDao = db.userDao()
    private val tradeDao = db.demoTradeDao()
    private val notificationDao = db.notificationDao()

    suspend fun registerUser(fullName: String, email: String, password: String): Result<UserEntity> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Please enter your full name."))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        val existing = userDao.getUserByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalStateException("An account with this email already exists."))
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            salt = salt
        )
        userDao.insertUser(user)
        prefs.setDemoBalance(user.id, UserPreferencesDataStore.DEFAULT_DEMO_BALANCE)
        prefs.setActiveUserId(user.id)
        logNotification(
            userId = user.id,
            titleEn = "Welcome to Bilal AI Trader",
            titleUr = "بلال اے آئی ٹریڈر میں خوش آمدید",
            bodyEn = "Your $10,000 virtual demo account is ready. Default risk is set to 1% per trade.",
            bodyUr = "آپ کا $10,000 ورچوئل ڈیمو اکاؤنٹ تیار ہے۔ فی ٹریڈ رسک 1% مقرر کیا گیا ہے۔",
            category = "RISK"
        )
        return Result.success(user)
    }

    suspend fun loginUser(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val user = userDao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for this email."))
        val valid = PasswordHasher.verifyPassword(password, user.salt, user.passwordHash)
        if (!valid) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }
        prefs.setActiveUserId(user.id)
        return Result.success(user)
    }

    suspend fun getUserById(userId: String): UserEntity? = userDao.getUserById(userId)

    suspend fun logout() {
        prefs.setActiveUserId(null)
    }

    suspend fun deleteAccount(userId: String) {
        tradeDao.deleteAllTradesForUser(userId)
        notificationDao.deleteAllForUser(userId)
        userDao.deleteUserById(userId)
        prefs.clearUserDemoBalance(userId)
        prefs.setActiveUserId(null)
    }

    fun observeTrades(userId: String): Flow<List<DemoTradeEntity>> = tradeDao.observeTrades(userId)

    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> =
        notificationDao.observeNotifications(userId)

    suspend fun openDemoTrade(
        userId: String,
        pair: TradingPair,
        direction: TradeDirection,
        lotSize: Double,
        entryPrice: Double,
        stopLoss: Double,
        takeProfit: Double
    ): Result<DemoTradeEntity> {
        if (lotSize <= 0.0 || entryPrice <= 0.0) {
            return Result.failure(IllegalArgumentException("Invalid order parameters."))
        }
        val trade = DemoTradeEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            pairSymbol = pair.symbol,
            direction = direction.name,
            lotSize = lotSize,
            entryPrice = entryPrice,
            stopLoss = stopLoss,
            takeProfit = takeProfit,
            status = "OPEN"
        )
        tradeDao.insertTrade(trade)
        return Result.success(trade)
    }

    suspend fun closeDemoTrade(
        userId: String,
        trade: DemoTradeEntity,
        exitPrice: Double,
        currentBalance: Double,
        reason: String = "MANUAL"
    ): Double {
        val pair = TradingPair.fromSymbol(trade.pairSymbol)
        val dir = if (trade.direction == TradeDirection.BUY.name) TradeDirection.BUY else TradeDirection.SELL
        val pnl = RiskCalculatorEngine.calculatePnlUsd(
            pair = pair,
            direction = dir,
            entryPrice = trade.entryPrice,
            currentOrExitPrice = exitPrice,
            lotSize = trade.lotSize
        )
        tradeDao.closeTrade(
            tradeId = trade.id,
            exitPrice = exitPrice,
            pnlUsd = pnl,
            reason = reason,
            closedAt = System.currentTimeMillis()
        )
        val newBalance = (currentBalance + pnl).coerceAtLeast(0.0)
        prefs.setDemoBalance(userId, newBalance)
        return pnl
    }

    suspend fun getOpenTrades(userId: String): List<DemoTradeEntity> = tradeDao.getOpenTrades(userId)

    suspend fun resetDemoAccount(userId: String) {
        tradeDao.deleteAllTradesForUser(userId)
        prefs.setDemoBalance(userId, UserPreferencesDataStore.DEFAULT_DEMO_BALANCE)
    }

    suspend fun logNotification(
        userId: String,
        titleEn: String,
        titleUr: String,
        bodyEn: String,
        bodyUr: String,
        category: String
    ) {
        notificationDao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                titleEn = titleEn,
                titleUr = titleUr,
                bodyEn = bodyEn,
                bodyUr = bodyUr,
                category = category
            )
        )
    }

    suspend fun markAllNotificationsRead(userId: String) {
        notificationDao.markAllRead(userId)
    }
}
