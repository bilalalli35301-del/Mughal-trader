package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AlertsSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BilalAiScreen
import com.example.ui.screens.ChartScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DemoTradeScreen
import com.example.ui.screens.RiskCalculatorScreen
import com.example.ui.screens.SignalsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BilalAiTraderTheme
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AuthState
import com.example.ui.viewmodel.TradingViewModel

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_CHART = "chart"
const val ROUTE_SIGNALS = "signals"
const val ROUTE_DEMO = "demo"
const val ROUTE_BILAL_AI = "bilal_ai"
const val ROUTE_RISK = "risk_calculator"
const val ROUTE_ALERTS = "alerts_settings"

private data class NavTab(
    val route: String,
    val labelEn: String,
    val labelUr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BilalAiTraderTheme {
                BilalTraderApp()
            }
        }
    }
}

@Composable
fun BilalTraderApp(
    viewModel: TradingViewModel = viewModel()
) {
    var splashDone by rememberSaveable { mutableStateOf(false) }
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    if (!splashDone) {
        SplashScreen(onFinished = { splashDone = true })
        return
    }

    when (val auth = authState) {
        is AuthState.Checking -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = SovereignGold)
            }
        }

        is AuthState.Unauthenticated -> {
            AuthScreen(
                language = settings.language,
                errorMessage = auth.errorMessage,
                isBusy = auth.isBusy,
                onLanguageChange = viewModel::setLanguage,
                onLogin = viewModel::login,
                onRegister = viewModel::register,
                onClearError = viewModel::clearAuthError
            )
        }

        is AuthState.Authenticated -> {
            AuthenticatedShell(
                user = auth.user,
                viewModel = viewModel
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    user: com.example.data.local.UserEntity,
    viewModel: TradingViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val marketState by viewModel.marketState.collectAsStateWithLifecycle()
    val selectedPair by viewModel.selectedPair.collectAsStateWithLifecycle()
    val selectedTimeframe by viewModel.selectedTimeframe.collectAsStateWithLifecycle()
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val signalsTimeframe by viewModel.signalsTimeframe.collectAsStateWithLifecycle()
    val signalsState by viewModel.signalsState.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val demoBalance by viewModel.demoBalance.collectAsStateWithLifecycle()
    val demoTrades by viewModel.demoTrades.collectAsStateWithLifecycle()
    val orderDraft by viewModel.orderDraft.collectAsStateWithLifecycle()
    val demoFeedback by viewModel.demoActionFeedback.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatBusy by viewModel.chatBusy.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val strings = stringsFor(settings.language)
    val unreadCount = notifications.count { !it.isRead }

    val primaryTabs = listOf(
        NavTab(ROUTE_DASHBOARD, strings.navDashboard, strings.navDashboard, Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
        NavTab(ROUTE_CHART, strings.navCharts, strings.navCharts, Icons.Filled.CandlestickChart, Icons.Outlined.CandlestickChart, "nav_charts"),
        NavTab(ROUTE_SIGNALS, strings.navSignals, strings.navSignals, Icons.Filled.Psychology, Icons.Outlined.Psychology, "nav_signals"),
        NavTab(ROUTE_DEMO, strings.navDemo, strings.navDemo, Icons.Filled.Wallet, Icons.Outlined.Wallet, "nav_demo"),
        NavTab(ROUTE_BILAL_AI, "Bilal AI", "بلال AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_bilal_ai")
    )

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isSecondaryScreen = currentRoute == ROUTE_RISK || currentRoute == ROUTE_ALERTS

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (isSecondaryScreen) {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = if (currentRoute == ROUTE_RISK) strings.riskCalculator else strings.notificationsAndSettings,
                                color = BrightGold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("secondary_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = BrightGold
                                )
                            }
                        },
                        actions = {
                            if (currentRoute != ROUTE_RISK) {
                                IconButton(onClick = { navController.navigate(ROUTE_RISK) }) {
                                    Icon(Icons.Filled.Calculate, contentDescription = strings.riskCalculator, tint = BrightGold)
                                }
                            }
                            if (currentRoute != ROUTE_ALERTS) {
                                IconButton(onClick = { navController.navigate(ROUTE_ALERTS) }) {
                                    Icon(Icons.Filled.Notifications, contentDescription = strings.notificationsAndSettings, tint = BrightGold)
                                }
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = DeepNavy
                        )
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen && !isSecondaryScreen) {
                    NavigationBar(
                        containerColor = DeepNavy,
                        tonalElevation = 0.dp
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelEn
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (settings.language == AppLanguage.URDU) tab.labelUr else tab.labelEn,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrightGold,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen && !isSecondaryScreen) {
                    NavigationRail(containerColor = DeepNavy) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelEn
                                    )
                                },
                                label = {
                                    Text(if (settings.language == AppLanguage.URDU) tab.labelUr else tab.labelEn)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BrightGold,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                        NavigationRailItem(
                            selected = false,
                            onClick = { navController.navigate(ROUTE_RISK) },
                            icon = { Icon(Icons.Filled.Calculate, contentDescription = strings.riskCalculator) },
                            label = { Text(if (settings.language == AppLanguage.URDU) "رسک" else "Risk") },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = { navController.navigate(ROUTE_ALERTS) },
                            icon = { Icon(Icons.Filled.Notifications, contentDescription = strings.notificationsAndSettings) },
                            label = { Text(if (settings.language == AppLanguage.URDU) "الرٹس" else "Alerts") },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            userName = user.fullName,
                            language = settings.language,
                            marketState = marketState,
                            signalsState = signalsState,
                            demoBalance = demoBalance,
                            dailyPnl = viewModel.computeDailyPnlUsd(),
                            dailySummary = dailySummary,
                            unreadNotifications = unreadCount,
                            onLanguageChange = viewModel::setLanguage,
                            onRefreshMarket = viewModel::refreshMarketTicks,
                            onSelectPairForChart = { pair ->
                                viewModel.selectPairAndTimeframe(pair, selectedTimeframe)
                                navigateTopLevel(ROUTE_CHART)
                            },
                            onOpenBilalAi = { navigateTopLevel(ROUTE_BILAL_AI) },
                            onOpenRiskCalc = { navController.navigate(ROUTE_RISK) },
                            onOpenNotifications = { navController.navigate(ROUTE_ALERTS) }
                        )
                    }

                    composable(ROUTE_CHART) {
                        ChartScreen(
                            language = settings.language,
                            selectedPair = selectedPair,
                            selectedTimeframe = selectedTimeframe,
                            chartState = chartState,
                            onSelectPair = { pair -> viewModel.selectPairAndTimeframe(pair, selectedTimeframe) },
                            onSelectTimeframe = { tf -> viewModel.selectPairAndTimeframe(selectedPair, tf) },
                            onRefreshChart = { viewModel.loadChart(selectedPair, selectedTimeframe) },
                            onTradeFromSignal = { sig ->
                                viewModel.prefillOrderFromSignal(sig)
                                navigateTopLevel(ROUTE_DEMO)
                            }
                        )
                    }

                    composable(ROUTE_SIGNALS) {
                        SignalsScreen(
                            language = settings.language,
                            selectedTimeframe = signalsTimeframe,
                            signalsState = signalsState,
                            onSelectTimeframe = { tf -> viewModel.scanAllSignals(tf) },
                            onRefreshSignals = { viewModel.scanAllSignals(signalsTimeframe) },
                            onPracticeInDemo = { sig ->
                                viewModel.prefillOrderFromSignal(sig)
                                navigateTopLevel(ROUTE_DEMO)
                            }
                        )
                    }

                    composable(ROUTE_DEMO) {
                        DemoTradeScreen(
                            language = settings.language,
                            demoBalance = demoBalance,
                            unrealizedPnl = viewModel.computeTotalUnrealizedPnlUsd(),
                            dailyPnl = viewModel.computeDailyPnlUsd(),
                            defaultRiskPct = settings.defaultRiskPercent,
                            marketState = marketState,
                            trades = demoTrades,
                            orderDraft = orderDraft,
                            feedbackMessage = demoFeedback,
                            onUpdateDraft = viewModel::updateOrderDraft,
                            onPlaceOrder = viewModel::placeDemoOrder,
                            onCloseOrder = viewModel::closeDemoOrder,
                            onResetDemo = viewModel::resetDemoAccount,
                            onClearFeedback = viewModel::clearDemoFeedback
                        )
                    }

                    composable(ROUTE_BILAL_AI) {
                        BilalAiScreen(
                            language = settings.language,
                            messages = chatMessages,
                            isBusy = chatBusy,
                            onSendMessage = viewModel::sendChatMessage
                        )
                    }

                    composable(ROUTE_RISK) {
                        RiskCalculatorScreen(
                            language = settings.language,
                            demoBalance = demoBalance,
                            defaultRiskPercent = settings.defaultRiskPercent,
                            maxDailyLossPercent = settings.maxDailyLossPercent,
                            currentDailyLossUsd = viewModel.computeDailyRealizedLossUsd(),
                            onSaveRiskSettings = viewModel::updateRiskSettings
                        )
                    }

                    composable(ROUTE_ALERTS) {
                        AlertsSettingsScreen(
                            user = user,
                            settings = settings,
                            notifications = notifications,
                            onLanguageChange = viewModel::setLanguage,
                            onUpdateNotificationToggles = viewModel::updateNotificationToggles,
                            onMarkAllRead = viewModel::markNotificationsRead,
                            onLogout = viewModel::logout,
                            onDeleteAccount = viewModel::deleteAccount
                        )
                    }
                }
            }
        }
    }
}
