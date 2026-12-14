package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "demo_trades",
    indices = [Index(value = ["userId"])]
)
data class DemoTradeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val pairSymbol: String,
    val direction: String, // BUY or SELL
    val lotSize: Double,
    val entryPrice: Double,
    val stopLoss: Double,
    val takeProfit: Double,
    val status: String, // OPEN or CLOSED
    val exitPrice: Double? = null,
    val realizedPnlUsd: Double = 0.0,
    val closeReason: String? = null, // MANUAL, SL, TP
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val titleEn: String,
    val titleUr: String,
    val bodyEn: String,
    val bodyUr: String,
    val category: String, // SIGNAL, MARKET, SL_TP, RISK
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
