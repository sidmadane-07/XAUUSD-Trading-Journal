package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DashboardStats
import com.example.model.GoldTrade
import com.example.model.MonthlyAnalytics
import com.example.model.TradeCalculator
import com.example.model.TradeResultStatus
import com.example.model.UiState
import com.example.ui.components.DailyPnlBarChart
import com.example.ui.components.EmptyTerminalState
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.MetricStatCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GlassNavyBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonBg
import com.example.ui.theme.LossCrimsonBright
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.ProfitEmeraldBright
import com.example.ui.theme.SlateMutedText

@Composable
fun DashboardScreen(
    tradesState: UiState<List<GoldTrade>>,
    stats: DashboardStats,
    monthlyAnalytics: MonthlyAnalytics,
    contractSizeOz: Double,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddTradeClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onTradeSelected: (GoldTrade) -> Unit,
    modifier: Modifier = Modifier
) {
    when (tradesState) {
        is UiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = BrightGold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Syncing XAUUSD trading desk...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMutedText
                    )
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyTerminalState(
                    icon = Icons.Rounded.ShowChart,
                    title = "Unable to sync trades",
                    description = tradesState.message
                )
            }
        }
        is UiState.Success -> {
            val allTrades = tradesState.data
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("dashboard_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Hero Net P/L Spotlight Card
                item {
                    val isPositive = stats.netProfitLossUsd >= 0.0
                    val pnlAccent = if (isPositive) ProfitEmeraldBright else LossCrimsonBright
                    val borderAccent = if (stats.totalTrades == 0) GlassNavyBorder else if (isPositive) ProfitEmerald.copy(alpha = 0.55f) else LossCrimson.copy(alpha = 0.55f)

                    GoldGlassCard(
                        accentBorderColor = borderAccent,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MetallicGold.copy(alpha = 0.18f))
                                        .border(1.dp, GlassNavyBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "XAUUSD • ${contractSizeOz.toInt()} OZ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrightGold
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isPositive) ProfitEmeraldBg else LossCrimsonBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "WIN RATE ${String.format("%.1f", stats.winRatePercent)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pnlAccent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "NET PROFIT / LOSS (USD)",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = SlateMutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = TradeCalculator.formatUsd(stats.netProfitLossUsd, signed = true),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            color = if (stats.totalTrades == 0) BrightGold else pnlAccent
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("GROSS PROFIT", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                                Text(
                                    text = TradeCalculator.formatUsd(stats.totalProfitUsd, signed = false),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = ProfitEmeraldBright
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("GROSS LOSS", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                                Text(
                                    text = TradeCalculator.formatUsd(-stats.totalLossUsd, signed = true),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = LossCrimsonBright
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        GoldPrimaryButton(
                            text = "Log New XAUUSD Trade",
                            onClick = onAddTradeClick,
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "dashboard_log_trade_button"
                        )
                    }
                }

                // 2. Complete KPI Grid (All Required Dashboard Metrics)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricStatCard(
                                label = "Total Trades",
                                value = stats.totalTrades.toString(),
                                icon = Icons.Rounded.BarChart,
                                valueColor = IvoryText,
                                iconTint = BrightGold,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Win Rate",
                                value = "${String.format("%.1f", stats.winRatePercent)}%",
                                icon = Icons.Rounded.Percent,
                                valueColor = BrightGold,
                                iconTint = BrightGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricStatCard(
                                label = "Winning Trades",
                                value = stats.winningTrades.toString(),
                                icon = Icons.Rounded.CheckCircle,
                                valueColor = ProfitEmeraldBright,
                                iconTint = ProfitEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Losing Trades",
                                value = stats.losingTrades.toString(),
                                icon = Icons.Rounded.TrendingDown,
                                valueColor = LossCrimsonBright,
                                iconTint = LossCrimson,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricStatCard(
                                label = "Total Profit",
                                value = TradeCalculator.formatUsd(stats.totalProfitUsd, signed = false),
                                icon = Icons.Rounded.TrendingUp,
                                valueColor = ProfitEmeraldBright,
                                iconTint = ProfitEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Total Loss",
                                value = TradeCalculator.formatUsd(-stats.totalLossUsd, signed = true),
                                icon = Icons.Rounded.AccountBalanceWallet,
                                valueColor = LossCrimsonBright,
                                iconTint = LossCrimson,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricStatCard(
                                label = "Avg R:R Ratio",
                                value = TradeCalculator.formatRiskReward(stats.avgRiskRewardRatio),
                                icon = Icons.Rounded.Scale,
                                valueColor = BrightGold,
                                iconTint = MetallicGold,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Avg Duration",
                                value = TradeCalculator.formatDuration(stats.avgDurationMinutes),
                                icon = Icons.Rounded.Schedule,
                                valueColor = IvoryText,
                                iconTint = BrightGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3. Monthly Performance Daily P/L Chart
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonthSelectorBar(
                            monthLabel = monthlyAnalytics.monthLabel,
                            onPrevious = onPreviousMonth,
                            onNext = onNextMonth
                        )
                        DailyPnlBarChart(
                            points = monthlyAnalytics.dailyPnl,
                            title = "Monthly Daily P/L — ${monthlyAnalytics.monthLabel}"
                        )
                    }
                }

                // 4. Recent XAUUSD Trades
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent XAUUSD Trades",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        if (allTrades.isNotEmpty()) {
                            TextButton(onClick = onViewHistoryClick) {
                                Text("View All", color = BrightGold)
                            }
                        }
                    }
                }

                if (allTrades.isEmpty()) {
                    item {
                        EmptyTerminalState(
                            icon = Icons.Rounded.ShowChart,
                            title = "Your Gold Journal is Ready",
                            description = "Record your first XAUUSD BUY or SELL position to unlock instant P/L, risk-reward tracking, and monthly PDF reports.",
                            actionLabel = "Add First Trade",
                            onAction = onAddTradeClick
                        )
                    }
                } else {
                    items(allTrades.take(4), key = { it.id.ifBlank { it.fingerprint } }) { trade ->
                        CompactTradeRowCard(
                            trade = trade,
                            onClick = { onTradeSelected(trade) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTradeRowCard(
    trade: GoldTrade,
    onClick: () -> Unit
) {
    val isProfit = trade.resultEnum() == TradeResultStatus.PROFIT
    val accent = if (isProfit) ProfitEmeraldBright else LossCrimsonBright
    val dirColor = if (trade.direction == "BUY") ProfitEmeraldBright else LossCrimsonBright

    GoldGlassCard(
        onClick = onClick,
        accentBorderColor = if (isProfit) ProfitEmerald.copy(alpha = 0.35f) else LossCrimson.copy(alpha = 0.35f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(dirColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = trade.direction,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = dirColor
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "XAUUSD • ${TradeCalculator.formatLotSize(trade.lotSize)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText
                    )
                    Text(
                        text = "${TradeCalculator.formatDisplayDate(trade.tradeDate)} • ${TradeCalculator.formatDuration(trade.totalDurationMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedText
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = TradeCalculator.formatUsd(trade.profitLossUsd, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accent
                )
                Text(
                    text = "R:R ${TradeCalculator.formatRiskReward(trade.riskRewardRatio)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold
                )
            }
        }
    }
}
