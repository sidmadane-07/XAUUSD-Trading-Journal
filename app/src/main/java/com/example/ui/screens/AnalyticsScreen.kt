package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GoldTrade
import com.example.model.MonthlyAnalytics
import com.example.model.TradeCalculator
import com.example.ui.components.BuySellComparisonCard
import com.example.ui.components.DailyPnlBarChart
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.MetricStatCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.MonthlyEquityCurveChart
import com.example.ui.components.WinLossDonutChart
import com.example.ui.theme.BrightGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonBright
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBright
import com.example.ui.theme.SlateMutedText

@Composable
fun AnalyticsScreen(
    analytics: MonthlyAnalytics,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Monthly Performance Report",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
                Text(
                    text = "Deep XAUUSD institutional analytics & equity tracking",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
            }
        }

        item {
            MonthSelectorBar(
                monthLabel = analytics.monthLabel,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth
            )
        }

        // Core Net P/L Hero Card for the Month
        item {
            val isPositive = analytics.netProfitLossUsd >= 0.0
            val pnlColor = if (analytics.totalTrades == 0) BrightGold else if (isPositive) ProfitEmeraldBright else LossCrimsonBright
            GoldGlassCard(
                accentBorderColor = if (analytics.totalTrades == 0) MetallicGold.copy(alpha = 0.4f) else if (isPositive) ProfitEmerald.copy(alpha = 0.55f) else LossCrimson.copy(alpha = 0.55f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "NET MONTHLY PROFIT / LOSS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = SlateMutedText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = TradeCalculator.formatUsd(analytics.netProfitLossUsd, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    color = pnlColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Gross Profit: ${TradeCalculator.formatUsd(analytics.totalGrossProfitUsd, false)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ProfitEmeraldBright
                    )
                    Text(
                        text = "Gross Loss: ${TradeCalculator.formatUsd(-analytics.totalGrossLossUsd, true)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LossCrimsonBright
                    )
                }
            }
        }

        // Complete 10-Metric Grid (covering every required monthly KPI)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Total Trades",
                        value = analytics.totalTrades.toString(),
                        icon = Icons.Rounded.BarChart,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Win Rate",
                        value = "${String.format("%.1f", analytics.winRatePercent)}%",
                        icon = Icons.Rounded.Percent,
                        valueColor = BrightGold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Winning Trades",
                        value = analytics.winningTrades.toString(),
                        icon = Icons.Rounded.CheckCircle,
                        valueColor = ProfitEmeraldBright,
                        iconTint = ProfitEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Losing Trades",
                        value = analytics.losingTrades.toString(),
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
                        label = "Avg Profit / Win",
                        value = TradeCalculator.formatUsd(analytics.avgProfitPerWinUsd, signed = false),
                        icon = Icons.Rounded.TrendingUp,
                        valueColor = ProfitEmeraldBright,
                        iconTint = ProfitEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Avg Loss / Loss",
                        value = TradeCalculator.formatUsd(-analytics.avgLossPerLossUsd, signed = true),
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
                        value = TradeCalculator.formatRiskReward(analytics.avgRiskRewardRatio),
                        icon = Icons.Rounded.Scale,
                        valueColor = BrightGold,
                        iconTint = MetallicGold,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Total Duration",
                        value = TradeCalculator.formatDuration(analytics.totalDurationMinutes),
                        icon = Icons.Rounded.Schedule,
                        subtitle = "Avg ${TradeCalculator.formatDuration(analytics.avgDurationMinutes)}/trade",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Best & Worst Trade Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExtremeTradeCard(
                    title = "Best Trade",
                    trade = analytics.bestTrade,
                    accent = ProfitEmeraldBright,
                    borderAccent = ProfitEmerald.copy(alpha = 0.45f),
                    icon = Icons.Rounded.EmojiEvents,
                    modifier = Modifier.weight(1f)
                )
                ExtremeTradeCard(
                    title = "Worst Trade",
                    trade = analytics.worstTrade,
                    accent = LossCrimsonBright,
                    borderAccent = LossCrimson.copy(alpha = 0.45f),
                    icon = Icons.Rounded.WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Profit/Loss Chart
        item {
            DailyPnlBarChart(
                points = analytics.dailyPnl,
                title = "Daily Profit / Loss Chart"
            )
        }

        // Monthly Equity Curve
        item {
            MonthlyEquityCurveChart(points = analytics.equityCurve)
        }

        // BUY vs SELL Performance
        item {
            BuySellComparisonCard(
                buy = analytics.buyBreakdown,
                sell = analytics.sellBreakdown
            )
        }

        // Winning vs Losing Trade Statistics Donut
        item {
            WinLossDonutChart(
                winningTrades = analytics.winningTrades,
                losingTrades = analytics.losingTrades,
                winRatePercent = analytics.winRatePercent,
                avgProfitWin = analytics.avgProfitPerWinUsd,
                avgLossLoss = analytics.avgLossPerLossUsd
            )
        }
    }
}

@Composable
private fun ExtremeTradeCard(
    title: String,
    trade: GoldTrade?,
    accent: Color,
    borderAccent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    GoldGlassCard(
        modifier = modifier,
        accentBorderColor = borderAccent,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Icon(imageVector = icon, contentDescription = null, tint = accent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (trade == null) {
            Text(
                text = "—",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = SlateMutedText
            )
            Text(
                text = "No data yet",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMutedText
            )
        } else {
            Text(
                text = TradeCalculator.formatUsd(trade.profitLossUsd, signed = true),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${trade.direction} • ${TradeCalculator.formatDisplayDate(trade.tradeDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = IvoryText
            )
            Text(
                text = "R:R ${TradeCalculator.formatRiskReward(trade.riskRewardRatio)} • ${TradeCalculator.formatLotSize(trade.lotSize)}",
                style = MaterialTheme.typography.labelMedium,
                color = SlateMutedText
            )
        }
    }
}
