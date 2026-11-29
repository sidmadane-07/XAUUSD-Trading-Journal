package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GoldTrade
import com.example.model.HistoryQuickFilter
import com.example.model.TradeCalculator
import com.example.model.TradeFilterState
import com.example.model.TradeResultStatus
import com.example.ui.components.EmptyTerminalState
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.DividerNavy
import com.example.ui.theme.GlassNavyBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonBg
import com.example.ui.theme.LossCrimsonBright
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.ProfitEmeraldBright
import com.example.ui.theme.SlateMutedText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    trades: List<GoldTrade>,
    filterState: TradeFilterState,
    onQuickFilterChange: (HistoryQuickFilter) -> Unit,
    onDateRangeChange: (String?, String?) -> Unit,
    onClearDateRange: () -> Unit,
    onEditTrade: (GoldTrade) -> Unit,
    onDeleteTrade: (String) -> Unit,
    onAddTradeClick: () -> Unit,
    initialSelectedTrade: GoldTrade? = null,
    onDismissInitialTrade: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var detailTrade by remember(initialSelectedTrade) { mutableStateOf(initialSelectedTrade) }
    var tradePendingDelete by remember { mutableStateOf<GoldTrade?>(null) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val filteredNetPnl = remember(trades) { trades.sumOf { it.profitLossUsd } }
    val filteredWins = remember(trades) { trades.count { it.resultEnum() == TradeResultStatus.PROFIT } }
    val filteredWinRate = if (trades.isEmpty()) 0.0 else (filteredWins.toDouble() / trades.size) * 100.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 4.dp)
    ) {
        // Header
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Trade History",
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryText
            )
            Text(
                text = "Filter, inspect, edit, or delete your XAUUSD trades",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMutedText
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryQuickFilter.entries.forEach { filter ->
                val selected = filterState.quickFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onQuickFilterChange(filter) },
                    label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MetallicGold.copy(alpha = 0.24f),
                        selectedLabelColor = BrightGold,
                        containerColor = NavySurface,
                        labelColor = SlateMutedText
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = DividerNavy,
                        selectedBorderColor = MetallicGold
                    ),
                    modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Custom Date Range Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DateFilterChip(
                label = filterState.startDateIso?.let { "From: ${TradeCalculator.formatDisplayDate(it)}" } ?: "Start Date",
                active = filterState.startDateIso != null,
                onClick = { pickingStartDate = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_start_date_button")
            )
            DateFilterChip(
                label = filterState.endDateIso?.let { "To: ${TradeCalculator.formatDisplayDate(it)}" } ?: "End Date",
                active = filterState.endDateIso != null,
                onClick = { pickingEndDate = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_end_date_button")
            )
            if (filterState.startDateIso != null || filterState.endDateIso != null) {
                IconButton(
                    onClick = onClearDateRange,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear date range",
                        tint = BrightGold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Summary Bar for Filtered Results
        GoldGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            cornerRadius = 14.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${trades.size} trade${if (trades.size == 1) "" else "s"} • ${String.format("%.1f", filteredWinRate)}% Win",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
                Text(
                    text = TradeCalculator.formatUsd(filteredNetPnl, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (filteredNetPnl >= 0) ProfitEmeraldBright else LossCrimsonBright
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (trades.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyTerminalState(
                    icon = Icons.Rounded.History,
                    title = "No matching trades",
                    description = "Adjust your filters or log a new XAUUSD trade to build your performance record.",
                    actionLabel = "Add New Trade",
                    onAction = onAddTradeClick
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("history_trade_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(trades, key = { it.id.ifBlank { it.fingerprint } }) { trade ->
                    FullTradeHistoryCard(
                        trade = trade,
                        onViewDetails = { detailTrade = trade },
                        onEdit = { onEditTrade(trade) },
                        onDelete = { tradePendingDelete = trade }
                    )
                }
            }
        }
    }

    // Start Date Picker
    if (pickingStartDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = filterState.startDateIso?.let { TradeCalculator.isoDateToUtcMillis(it) }
                ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        onDateRangeChange(TradeCalculator.millisToIsoDate(ms), filterState.endDateIso)
                    }
                    pickingStartDate = false
                }) { Text("Apply", color = BrightGold) }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartDate = false }) { Text("Cancel", color = SlateMutedText) }
            }
        ) { DatePicker(state = state) }
    }

    // End Date Picker
    if (pickingEndDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = filterState.endDateIso?.let { TradeCalculator.isoDateToUtcMillis(it) }
                ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        onDateRangeChange(filterState.startDateIso, TradeCalculator.millisToIsoDate(ms))
                    }
                    pickingEndDate = false
                }) { Text("Apply", color = BrightGold) }
            },
            dismissButton = {
                TextButton(onClick = { pickingEndDate = false }) { Text("Cancel", color = SlateMutedText) }
            }
        ) { DatePicker(state = state) }
    }

    // Delete Confirmation Dialog
    val pending = tradePendingDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { tradePendingDelete = null },
            containerColor = DeepNavyBg,
            titleContentColor = IvoryText,
            textContentColor = SlateMutedText,
            title = { Text("Delete Trade?") },
            text = {
                Text("Remove this XAUUSD ${pending.direction} trade from ${TradeCalculator.formatDisplayDate(pending.tradeDate)} (${TradeCalculator.formatUsd(pending.profitLossUsd, true)})? Dashboard and analytics will update immediately.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTrade(pending.id)
                    tradePendingDelete = null
                }) {
                    Text("Delete", color = LossCrimsonBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tradePendingDelete = null }) {
                    Text("Cancel", color = SlateMutedText)
                }
            }
        )
    }

    // View Trade Details Bottom Sheet
    val selected = detailTrade
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                detailTrade = null
                onDismissInitialTrade()
            },
            sheetState = sheetState,
            containerColor = DeepNavyBg,
            contentColor = IvoryText
        ) {
            TradeDetailsSheetContent(
                trade = selected,
                onEdit = {
                    detailTrade = null
                    onDismissInitialTrade()
                    onEditTrade(selected)
                },
                onDelete = {
                    detailTrade = null
                    onDismissInitialTrade()
                    tradePendingDelete = selected
                }
            )
        }
    }
}

@Composable
private fun DateFilterChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) MetallicGold.copy(alpha = 0.2f) else NavySurface,
        border = BorderStroke(1.dp, if (active) MetallicGold else DividerNavy),
        modifier = modifier.height(40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = if (active) BrightGold else SlateMutedText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) BrightGold else SlateMutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FullTradeHistoryCard(
    trade: GoldTrade,
    onViewDetails: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isProfit = trade.resultEnum() == TradeResultStatus.PROFIT
    val resultAccent = if (isProfit) ProfitEmeraldBright else LossCrimsonBright
    val resultBg = if (isProfit) ProfitEmeraldBg else LossCrimsonBg
    val dirColor = if (trade.direction == "BUY") ProfitEmeraldBright else LossCrimsonBright

    GoldGlassCard(
        onClick = onViewDetails,
        accentBorderColor = if (isProfit) ProfitEmerald.copy(alpha = 0.4f) else LossCrimson.copy(alpha = 0.4f),
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier.testTag("trade_history_card_${trade.id}")
    ) {
        // Top Row: Pair, Direction, Date, Result Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = trade.pair,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BrightGold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(dirColor.copy(alpha = 0.18f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = trade.direction,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = dirColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = TradeCalculator.formatDisplayDate(trade.tradeDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(resultBg)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = trade.resultStatus,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = resultAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main P/L + R:R + Duration Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text("PROFIT / LOSS", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                Text(
                    text = TradeCalculator.formatUsd(trade.profitLossUsd, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = resultAccent
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("R:R RATIO", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                    Text(
                        text = TradeCalculator.formatRiskReward(trade.riskRewardRatio),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = BrightGold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("DURATION", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                    Text(
                        text = TradeCalculator.formatDuration(trade.totalDurationMinutes),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = IvoryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = DividerNavy)
        Spacer(modifier = Modifier.height(10.dp))

        // Price & Lot Telemetry Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MiniPriceField("ENTRY", TradeCalculator.formatPrice(trade.entryPrice))
            MiniPriceField("EXIT", TradeCalculator.formatPrice(trade.exitPrice))
            MiniPriceField("STOP LOSS", TradeCalculator.formatPrice(trade.stopLossPrice))
            MiniPriceField("LOT SIZE", String.format("%.2f", trade.lotSize))
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Row: View, Edit, Delete
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onViewDetails) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Details", color = BrightGold, style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = IvoryText, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Edit", color = IvoryText, style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = LossCrimsonBright, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Delete", color = LossCrimsonBright, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun MiniPriceField(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = IvoryText
        )
    }
}

@Composable
private fun TradeDetailsSheetContent(
    trade: GoldTrade,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isProfit = trade.resultEnum() == TradeResultStatus.PROFIT
    val accent = if (isProfit) ProfitEmeraldBright else LossCrimsonBright

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${trade.pair} • ${trade.direction}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = BrightGold
                )
                Text(
                    text = TradeCalculator.formatDisplayDate(trade.tradeDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
            }
            Text(
                text = TradeCalculator.formatUsd(trade.profitLossUsd, signed = true),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = accent
            )
        }

        GoldGlassCard(contentPadding = PaddingValues(14.dp)) {
            DetailRow("Result Status", trade.resultStatus, accent)
            DetailRow("Entry Price", TradeCalculator.formatPrice(trade.entryPrice))
            DetailRow("Exit Price", TradeCalculator.formatPrice(trade.exitPrice))
            DetailRow("Stop Loss Price", TradeCalculator.formatPrice(trade.stopLossPrice))
            DetailRow("Price Difference", "${if (trade.priceDifference >= 0) "+" else ""}${String.format("%.2f", trade.priceDifference)} pts")
            DetailRow("Lot Size", TradeCalculator.formatLotSize(trade.lotSize))
            DetailRow("Contract Size", "${trade.contractSize.toInt()} oz / lot")
            DetailRow("Initial Risk (USD)", TradeCalculator.formatUsd(trade.riskUsd, signed = false))
            DetailRow("Risk-Reward Ratio", TradeCalculator.formatRiskReward(trade.riskRewardRatio), BrightGold)
            DetailRow("Trade Duration", TradeCalculator.formatDuration(trade.totalDurationMinutes))
        }

        if (!trade.notes.isNullOrBlank()) {
            GoldGlassCard(contentPadding = PaddingValues(14.dp)) {
                Text("TRADE NOTES", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = trade.notes, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDelete,
                border = BorderStroke(1.dp, LossCrimson),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = LossCrimsonBright)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete", color = LossCrimsonBright)
            }
            GoldPrimaryButton(
                text = "Edit Trade",
                onClick = onEdit,
                icon = Icons.Rounded.Edit,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = IvoryText
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = valueColor
        )
    }
}
