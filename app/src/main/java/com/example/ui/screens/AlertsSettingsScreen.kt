package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.NotificationEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserSettings
import com.example.domain.model.AppLanguage
import com.example.notifications.TradingNotificationHelper
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LuxuryTradingCard
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BearishContainer
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlertsSettingsScreen(
    user: UserEntity,
    settings: UserSettings,
    notifications: List<NotificationEntity>,
    onLanguageChange: (AppLanguage) -> Unit,
    onUpdateNotificationToggles: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    val strings = stringsFor(settings.language)
    var hasNotifPerm by remember {
        mutableStateOf(TradingNotificationHelper.hasNotificationPermission(context))
    }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(
                    if (settings.language == AppLanguage.URDU) "اکاؤنٹ مستقل طور پر حذف کریں؟"
                    else "Permanently Delete Account?"
                )
            },
            text = {
                Text(
                    if (settings.language == AppLanguage.URDU) "آپ کی پروفائل، تمام ڈیمو ٹریڈز اور الرٹس مستقل طور پر مٹا دیے جائیں گے۔"
                    else "This permanently deletes your profile, demo trade history, and saved preferences from this device."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteAccount()
                }) {
                    Text(strings.deleteAccount, color = BearishCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(if (settings.language == AppLanguage.URDU) "منسوخ" else "Cancel", color = TextSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile & Language
        item {
            LuxuryTradingCard(accentBorder = SovereignGold.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(user.fullName, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    LanguageTogglePill(current = settings.language, onSelect = onLanguageChange)
                }
            }
        }

        // System Notification Permission & Toggles
        item {
            LuxuryTradingCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = BrightGold)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.notificationsAndSettings, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    TextButton(onClick = onMarkAllRead) {
                        Text(
                            if (settings.language == AppLanguage.URDU) "سب پڑھا ہوا" else "Mark Read",
                            color = BrightGold
                        )
                    }
                }

                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(Modifier.height(8.dp))
                    PrimaryGoldButton(
                        text = if (settings.language == AppLanguage.URDU) "نوٹیفکیشن کی اجازت دیں" else "Enable Push Alerts Permission",
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth().testTag("request_notif_permission_btn")
                    )
                }

                Spacer(Modifier.height(8.dp))
                NotifToggleRow(
                    label = if (settings.language == AppLanguage.URDU) "نئے BUY / SELL سگنل الرٹس" else "New BUY / SELL Signals",
                    checked = settings.notifySignals,
                    onCheckedChange = {
                        onUpdateNotificationToggles(it, settings.notifyMarketMoves, settings.notifySlTp, settings.notifyRiskWarnings)
                    }
                )
                NotifToggleRow(
                    label = if (settings.language == AppLanguage.URDU) "بڑی مارکیٹ حرکتیں" else "Important Market Movements",
                    checked = settings.notifyMarketMoves,
                    onCheckedChange = {
                        onUpdateNotificationToggles(settings.notifySignals, it, settings.notifySlTp, settings.notifyRiskWarnings)
                    }
                )
                NotifToggleRow(
                    label = if (settings.language == AppLanguage.URDU) "اسٹاپ لاس اور ٹیک پرافٹ الرٹس" else "Stop Loss & Take Profit Events",
                    checked = settings.notifySlTp,
                    onCheckedChange = {
                        onUpdateNotificationToggles(settings.notifySignals, settings.notifyMarketMoves, it, settings.notifyRiskWarnings)
                    }
                )
                NotifToggleRow(
                    label = if (settings.language == AppLanguage.URDU) "رسک اور یومیہ نقصان وارننگ" else "Daily Loss & Risk Warnings",
                    checked = settings.notifyRiskWarnings,
                    onCheckedChange = {
                        onUpdateNotificationToggles(settings.notifySignals, settings.notifyMarketMoves, settings.notifySlTp, it)
                    }
                )
            }
        }

        // Alert Feed
        item {
            Text(
                text = if (settings.language == AppLanguage.URDU) "حالیہ الرٹس (${notifications.size})" else "Recent Alerts (${notifications.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        if (notifications.isEmpty()) {
            item {
                LuxuryTradingCard {
                    Text(
                        text = if (settings.language == AppLanguage.URDU) "ابھی تک کوئی الرٹ نہیں ہے۔" else "No alerts yet. Live signals and SL/TP triggers appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(notifications.take(15), key = { it.id }) { notif ->
                val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)
                LuxuryTradingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (settings.language == AppLanguage.URDU) notif.titleUr else notif.titleEn,
                            style = MaterialTheme.typography.labelLarge,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold
                        )
                        StatusBadge(
                            text = notif.category,
                            textColor = SovereignGold,
                            containerColor = GoldContainer
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (settings.language == AppLanguage.URDU) notif.bodyUr else notif.bodyEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = fmt.format(Date(notif.createdAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Important Trading Rules
        item {
            LuxuryTradingCard {
                Text(
                    text = if (settings.language == AppLanguage.URDU) "اہم ٹریڈنگ اصول" else "Important Trading Rules",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold
                )
                Spacer(Modifier.height(6.dp))
                val rules = if (settings.language == AppLanguage.URDU) {
                    "• منافع کی کوئی جھوٹی ضمانت نہیں۔\n• کوئی بھی سگنل 100% درست نہیں ہوتا۔\n• صارف کی واضح اجازت کے بغیر کوئی حقیقی ٹریڈ نہیں کی جاتی۔\n• لائیو، تاخیر شدہ اور ڈیمو ڈیٹا واضح طور پر الگ دکھایا جاتا ہے۔"
                } else {
                    "• Never promises guaranteed profits.\n• Never claims 100% accurate signals.\n• Never executes real trades without explicit user authorization.\n• Live, delayed, and demo data are always clearly badged."
                }
                Text(text = rules, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Logout & Delete Account
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onLogout,
                    border = BorderStroke(1.dp, SovereignGold),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = BrightGold)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.logout, color = BrightGold)
                }

                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    border = BorderStroke(1.dp, BearishCrimson),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = BearishContainer),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("delete_account_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = BearishCrimson)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.deleteAccount, color = BearishCrimson, maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))
            RiskDisclaimerBanner(text = strings.riskDisclaimer)
        }
    }
}

@Composable
private fun NotifToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = SovereignGold
            )
        )
    }
}
