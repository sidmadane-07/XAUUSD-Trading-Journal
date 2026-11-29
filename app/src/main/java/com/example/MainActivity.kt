package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.JournalRepository
import com.example.model.GoldTrade
import com.example.model.UiState
import com.example.ui.components.BrandTopHeader
import com.example.ui.components.TerminalBackground
import com.example.ui.screens.AddTradeScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LuxurySplashScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsModalSheet
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.GoldContainerDark
import com.example.ui.theme.GoldJournalProTheme
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateMutedText
import com.example.viewmodel.JournalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class TerminalTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    ADD_TRADE("add_trade", "Add Trade", Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline),
    HISTORY("history", "History", Icons.Rounded.History, Icons.Outlined.History),
    ANALYTICS("analytics", "Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    REPORTS("reports", "Reports", Icons.Rounded.PictureAsPdf, Icons.Outlined.PictureAsPdf)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            GoldJournalProTheme {
                GoldJournalAppRoot()
            }
        }
    }
}

@Composable
private fun GoldJournalAppRoot() {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (showSplash) {
        LuxurySplashScreen(onSplashComplete = { showSplash = false })
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedJournalApp(
                currentUserId = uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedJournalApp(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: JournalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JournalViewModel(
                    repository = JournalRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val tradesState by viewModel.tradesState.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val archivedReports by viewModel.archivedReportsState.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val dashboardMonthlyAnalytics by viewModel.dashboardMonthlyAnalytics.collectAsStateWithLifecycle()
    val analyticsReport by viewModel.analyticsReport.collectAsStateWithLifecycle()
    val selectedReportMonth by viewModel.selectedReportMonth.collectAsStateWithLifecycle()
    val filteredTrades by viewModel.filteredTrades.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val editingTrade by viewModel.editingTrade.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isGeneratingPdf by viewModel.isGeneratingPdf.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(TerminalTab.DASHBOARD) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var inspectedTradeFromDashboard by remember { mutableStateOf<GoldTrade?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // BackHandler returns to Dashboard from secondary tabs
    BackHandler(enabled = currentTab != TerminalTab.DASHBOARD) {
        if (currentTab == TerminalTab.ADD_TRADE && editingTrade != null) {
            viewModel.clearEditingTrade()
        }
        currentTab = TerminalTab.DASHBOARD
    }

    // Automatically archive completed previous months' PDF reports
    LaunchedEffect(tradesState, settings.autoMonthlyPdf) {
        if (tradesState is UiState.Success) {
            viewModel.autoArchiveCompletedMonths(context)
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val allTrades = (tradesState as? UiState.Success)?.data.orEmpty()

    TerminalBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = NavySurface,
                            contentColor = IvoryText,
                            actionColor = BrightGold
                        )
                    }
                },
                topBar = {
                    BrandTopHeader(
                        subtitle = "Smart XAUUSD Trading Tracker",
                        onOpenSettings = { showSettingsSheet = true },
                        modifier = Modifier.statusBarsPadding()
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = DeepNavyBg.copy(alpha = 0.96f),
                            tonalElevation = 8.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            TerminalTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab != TerminalTab.ADD_TRADE) {
                                            viewModel.clearEditingTrade()
                                        }
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = BrightGold,
                                        selectedTextColor = BrightGold,
                                        indicatorColor = GoldContainerDark,
                                        unselectedIconColor = SlateMutedText,
                                        unselectedTextColor = SlateMutedText
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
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
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = DeepNavyBg.copy(alpha = 0.92f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            TerminalTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab != TerminalTab.ADD_TRADE) {
                                            viewModel.clearEditingTrade()
                                        }
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = BrightGold,
                                        selectedTextColor = BrightGold,
                                        indicatorColor = GoldContainerDark,
                                        unselectedIconColor = SlateMutedText,
                                        unselectedTextColor = SlateMutedText
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize()
                        ) {
                            when (currentTab) {
                                TerminalTab.DASHBOARD -> {
                                    DashboardScreen(
                                        tradesState = tradesState,
                                        stats = dashboardStats,
                                        monthlyAnalytics = dashboardMonthlyAnalytics,
                                        contractSizeOz = settings.contractSizeOz,
                                        onPreviousMonth = { viewModel.shiftDashboardMonth(-1) },
                                        onNextMonth = { viewModel.shiftDashboardMonth(1) },
                                        onAddTradeClick = {
                                            viewModel.clearEditingTrade()
                                            currentTab = TerminalTab.ADD_TRADE
                                        },
                                        onViewHistoryClick = { currentTab = TerminalTab.HISTORY },
                                        onTradeSelected = { trade ->
                                            inspectedTradeFromDashboard = trade
                                            currentTab = TerminalTab.HISTORY
                                        }
                                    )
                                }
                                TerminalTab.ADD_TRADE -> {
                                    AddTradeScreen(
                                        contractSizeOz = settings.contractSizeOz,
                                        editingTrade = editingTrade,
                                        isSaving = isSaving,
                                        onCancelEdit = { viewModel.clearEditingTrade() },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onSaveTrade = { trade, editingId ->
                                            viewModel.saveTrade(trade, editingId) {
                                                currentTab = TerminalTab.DASHBOARD
                                            }
                                        }
                                    )
                                }
                                TerminalTab.HISTORY -> {
                                    HistoryScreen(
                                        trades = filteredTrades,
                                        filterState = filterState,
                                        onQuickFilterChange = { viewModel.setQuickFilter(it) },
                                        onDateRangeChange = { s, e -> viewModel.setDateRangeFilter(s, e) },
                                        onClearDateRange = { viewModel.clearDateRangeFilter() },
                                        onEditTrade = { trade ->
                                            viewModel.startEditingTrade(trade)
                                            currentTab = TerminalTab.ADD_TRADE
                                        },
                                        onDeleteTrade = { tradeId -> viewModel.deleteTrade(tradeId) },
                                        onAddTradeClick = {
                                            viewModel.clearEditingTrade()
                                            currentTab = TerminalTab.ADD_TRADE
                                        },
                                        initialSelectedTrade = inspectedTradeFromDashboard,
                                        onDismissInitialTrade = { inspectedTradeFromDashboard = null }
                                    )
                                }
                                TerminalTab.ANALYTICS -> {
                                    AnalyticsScreen(
                                        analytics = analyticsReport,
                                        onPreviousMonth = { viewModel.shiftAnalyticsMonth(-1) },
                                        onNextMonth = { viewModel.shiftAnalyticsMonth(1) }
                                    )
                                }
                                TerminalTab.REPORTS -> {
                                    ReportsScreen(
                                        selectedMonth = selectedReportMonth,
                                        allTrades = allTrades,
                                        archivedReports = archivedReports,
                                        isGeneratingPdf = isGeneratingPdf,
                                        autoMonthlyPdfEnabled = settings.autoMonthlyPdf,
                                        onPreviousMonth = { viewModel.shiftReportMonth(-1) },
                                        onNextMonth = { viewModel.shiftReportMonth(1) },
                                        onGeneratePdf = { ym, callback ->
                                            viewModel.generateMonthlyPdf(context, ym, callback)
                                        },
                                        onPostMessage = { viewModel.postMessage(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsModalSheet(
            settings = settings,
            userEmail = userEmail,
            onDismiss = { showSettingsSheet = false },
            onSaveSettings = { sizeOz, autoPdf ->
                viewModel.updateSettings(sizeOz, autoPdf)
            },
            onExportJson = { viewModel.exportBackupJson() },
            onRestoreJson = { json -> viewModel.restoreBackupJson(json) },
            onStatusMessage = { msg -> viewModel.postMessage(msg) },
            onSignOut = {
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope
                )
            }
        )
    }
}
