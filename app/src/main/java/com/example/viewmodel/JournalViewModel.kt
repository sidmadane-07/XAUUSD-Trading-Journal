package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupJsonSerializer
import com.example.data.JournalRepository
import com.example.data.MonthlyPdfGenerator
import com.example.model.DashboardStats
import com.example.model.GoldTrade
import com.example.model.HistoryQuickFilter
import com.example.model.MonthlyAnalytics
import com.example.model.MonthlyReportArchive
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeFilterState
import com.example.model.TradeResultStatus
import com.example.model.TraderSettings
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class JournalViewModel(
    private val repository: JournalRepository,
    private val currentUserId: String
) : ViewModel() {

    val tradesState: StateFlow<UiState<List<GoldTrade>>> = repository.observeTrades(currentUserId)
        .map<List<GoldTrade>, UiState<List<GoldTrade>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing trades", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load trades"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val settingsState: StateFlow<TraderSettings> = repository.observeSettings(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", firestoreError ?: error)
            emit(TraderSettings(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TraderSettings(userId = currentUserId)
        )

    val archivedReportsState: StateFlow<List<MonthlyReportArchive>> = repository.observeMonthlyReports(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing monthly reports", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _selectedDashboardMonth = MutableStateFlow(TradeCalculator.currentYearMonth())
    val selectedDashboardMonth: StateFlow<String> = _selectedDashboardMonth.asStateFlow()

    private val _selectedAnalyticsMonth = MutableStateFlow(TradeCalculator.currentYearMonth())
    val selectedAnalyticsMonth: StateFlow<String> = _selectedAnalyticsMonth.asStateFlow()

    private val _selectedReportMonth = MutableStateFlow(TradeCalculator.currentYearMonth())
    val selectedReportMonth: StateFlow<String> = _selectedReportMonth.asStateFlow()

    private val _filterState = MutableStateFlow(TradeFilterState())
    val filterState: StateFlow<TradeFilterState> = _filterState.asStateFlow()

    private val _editingTrade = MutableStateFlow<GoldTrade?>(null)
    val editingTrade: StateFlow<GoldTrade?> = _editingTrade.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    private val autoArchivedMonths = mutableSetOf<String>()

    val dashboardStats: StateFlow<DashboardStats> = tradesState
        .map { state ->
            when (state) {
                is UiState.Success -> TradeCalculator.computeDashboardStats(state.data)
                else -> DashboardStats()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DashboardStats())

    val dashboardMonthlyAnalytics: StateFlow<MonthlyAnalytics> = combine(
        tradesState,
        _selectedDashboardMonth
    ) { state, month ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        TradeCalculator.computeMonthlyAnalytics(list, month)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        TradeCalculator.computeMonthlyAnalytics(emptyList(), TradeCalculator.currentYearMonth())
    )

    val analyticsReport: StateFlow<MonthlyAnalytics> = combine(
        tradesState,
        _selectedAnalyticsMonth
    ) { state, month ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        TradeCalculator.computeMonthlyAnalytics(list, month)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        TradeCalculator.computeMonthlyAnalytics(emptyList(), TradeCalculator.currentYearMonth())
    )

    val filteredTrades: StateFlow<List<GoldTrade>> = combine(
        tradesState,
        _filterState
    ) { state, filter ->
        val all = (state as? UiState.Success)?.data.orEmpty()
        all.filter { trade ->
            val matchesQuick = when (filter.quickFilter) {
                HistoryQuickFilter.ALL -> true
                HistoryQuickFilter.WINNING -> trade.resultEnum() == TradeResultStatus.PROFIT
                HistoryQuickFilter.LOSING -> trade.resultEnum() == TradeResultStatus.LOSS
                HistoryQuickFilter.BUY -> trade.directionEnum() == TradeDirection.BUY
                HistoryQuickFilter.SELL -> trade.directionEnum() == TradeDirection.SELL
            }
            val matchesStart = filter.startDateIso == null || trade.tradeDate >= filter.startDateIso
            val matchesEnd = filter.endDateIso == null || trade.tradeDate <= filter.endDateIso
            matchesQuick && matchesStart && matchesEnd
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    fun shiftDashboardMonth(delta: Int) {
        _selectedDashboardMonth.value = TradeCalculator.shiftYearMonth(_selectedDashboardMonth.value, delta)
    }

    fun shiftAnalyticsMonth(delta: Int) {
        _selectedAnalyticsMonth.value = TradeCalculator.shiftYearMonth(_selectedAnalyticsMonth.value, delta)
    }

    fun shiftReportMonth(delta: Int) {
        _selectedReportMonth.value = TradeCalculator.shiftYearMonth(_selectedReportMonth.value, delta)
    }

    fun setReportMonth(yearMonth: String) {
        _selectedReportMonth.value = yearMonth
    }

    fun setQuickFilter(filter: HistoryQuickFilter) {
        _filterState.value = _filterState.value.copy(quickFilter = filter)
    }

    fun setDateRangeFilter(startIso: String?, endIso: String?) {
        _filterState.value = _filterState.value.copy(startDateIso = startIso, endDateIso = endIso)
    }

    fun clearDateRangeFilter() {
        _filterState.value = _filterState.value.copy(startDateIso = null, endDateIso = null)
    }

    fun startEditingTrade(trade: GoldTrade) {
        _editingTrade.value = trade
    }

    fun clearEditingTrade() {
        _editingTrade.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun saveTrade(
        trade: GoldTrade,
        editingTradeId: String?,
        onSuccess: () -> Unit
    ) {
        val existingTrades = (tradesState.value as? UiState.Success)?.data.orEmpty()
        val duplicateExists = existingTrades.any { existing ->
            existing.fingerprint == trade.fingerprint && existing.id != editingTradeId
        }
        if (duplicateExists) {
            _statusMessage.value = "Duplicate trade detected: an identical XAUUSD entry already exists."
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val result = if (editingTradeId.isNullOrBlank()) {
                repository.addTrade(trade).map { Unit }
            } else {
                repository.updateTrade(editingTradeId, trade)
            }
            _isSaving.value = false
            result.onSuccess {
                _editingTrade.value = null
                _statusMessage.value = if (editingTradeId.isNullOrBlank()) {
                    "XAUUSD trade saved to journal."
                } else {
                    "Trade updated successfully."
                }
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save trade."
            }
        }
    }

    fun deleteTrade(tradeId: String) {
        viewModelScope.launch {
            val result = repository.deleteTrade(tradeId)
            result.onSuccess {
                _statusMessage.value = "Trade deleted."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to delete trade."
            }
        }
    }

    fun updateSettings(contractSizeOz: Double, autoMonthlyPdf: Boolean) {
        viewModelScope.launch {
            val result = repository.saveSettings(contractSizeOz, autoMonthlyPdf)
            result.onSuccess {
                _statusMessage.value = "Settings saved (${contractSizeOz.toInt()} oz/lot)."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save settings."
            }
        }
    }

    fun autoArchiveCompletedMonths(context: Context) {
        if (!settingsState.value.autoMonthlyPdf) return
        val trades = (tradesState.value as? UiState.Success)?.data.orEmpty()
        if (trades.isEmpty()) return

        val currentMonth = TradeCalculator.currentYearMonth()
        val existingArchiveMonths = archivedReportsState.value.map { it.yearMonth }.toSet()

        val completedMonthsToArchive = trades
            .map { it.tradeMonth }
            .distinct()
            .filter { ym ->
                ym < currentMonth &&
                    !autoArchivedMonths.contains(ym) &&
                    (!existingArchiveMonths.contains(ym) || !MonthlyPdfGenerator.getReportFile(context, ym).exists())
            }

        if (completedMonthsToArchive.isEmpty()) return

        viewModelScope.launch {
            val appCtx = context.applicationContext
            completedMonthsToArchive.forEach { ym ->
                autoArchivedMonths.add(ym)
                val genResult = withContext(Dispatchers.IO) {
                    MonthlyPdfGenerator.generateAndSaveMonthlyPdf(
                        context = appCtx,
                        yearMonth = ym,
                        allTrades = trades,
                        autoGenerated = true
                    )
                }
                genResult.onSuccess { (_, archive) ->
                    repository.upsertMonthlyReport(archive)
                }
            }
        }
    }

    fun generateMonthlyPdf(
        context: Context,
        yearMonth: String,
        onGenerated: (File) -> Unit = {}
    ) {
        val trades = (tradesState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            val appCtx = context.applicationContext
            val genResult = withContext(Dispatchers.IO) {
                MonthlyPdfGenerator.generateAndSaveMonthlyPdf(
                    context = appCtx,
                    yearMonth = yearMonth,
                    allTrades = trades,
                    autoGenerated = false
                )
            }
            genResult.onSuccess { (file, archive) ->
                repository.upsertMonthlyReport(archive)
                _isGeneratingPdf.value = false
                _statusMessage.value = "PDF ready for ${archive.monthLabel}."
                onGenerated(file)
            }.onFailure { err ->
                _isGeneratingPdf.value = false
                _statusMessage.value = err.localizedMessage ?: "Failed to generate PDF report."
            }
        }
    }

    fun exportBackupJson(): String {
        val trades = (tradesState.value as? UiState.Success)?.data.orEmpty()
        return BackupJsonSerializer.exportToJson(trades, settingsState.value)
    }

    fun restoreBackupJson(jsonText: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val parsed = BackupJsonSerializer.importFromJson(jsonText)
            parsed.onFailure { err ->
                _isSaving.value = false
                _statusMessage.value = err.localizedMessage ?: "Invalid backup JSON file."
            }.onSuccess { payload ->
                val existingFingerprints = (tradesState.value as? UiState.Success)?.data
                    .orEmpty()
                    .map { it.fingerprint }
                    .toSet()
                val importResult = repository.importTrades(
                    trades = payload.trades,
                    existingFingerprints = existingFingerprints,
                    contractSizeToRestore = payload.contractSizeOz
                )
                _isSaving.value = false
                importResult.onSuccess { summary ->
                    _statusMessage.value = "Restored ${summary.importedCount} trades (${summary.skippedDuplicates} duplicates skipped)."
                }.onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to restore backup."
                }
            }
        }
    }

    private companion object {
        const val TAG = "JournalVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
