package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUserById(id: String)
}

@Dao
interface DemoTradeDao {
    @Query("SELECT * FROM demo_trades WHERE userId = :userId ORDER BY openedAt DESC")
    fun observeTrades(userId: String): Flow<List<DemoTradeEntity>>

    @Query("SELECT * FROM demo_trades WHERE userId = :userId AND status = 'OPEN'")
    suspend fun getOpenTrades(userId: String): List<DemoTradeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: DemoTradeEntity)

    @Query(
        """
        UPDATE demo_trades
        SET status = 'CLOSED', exitPrice = :exitPrice, realizedPnlUsd = :pnlUsd,
            closeReason = :reason, closedAt = :closedAt
        WHERE id = :tradeId
        """
    )
    suspend fun closeTrade(
        tradeId: String,
        exitPrice: Double,
        pnlUsd: Double,
        reason: String,
        closedAt: Long
    )

    @Query("DELETE FROM demo_trades WHERE userId = :userId")
    suspend fun deleteAllTradesForUser(userId: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC LIMIT 80")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: String)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}
