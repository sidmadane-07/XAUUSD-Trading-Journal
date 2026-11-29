package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyPnlPoint
import com.example.model.DirectionBreakdown
import com.example.model.EquityCurvePoint
import com.example.model.TradeCalculator
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DividerNavy
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonBright
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBright
import com.example.ui.theme.SlateMutedText
import kotlin.math.abs
import kotlin.math.max

@Composable
fun DailyPnlBarChart(
    points: List<DailyPnlPoint>,
    title: String = "Daily Profit & Loss",
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    GoldGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText
                )
                Text(
                    text = if (points.isEmpty()) "No trades this month" else "Tap any bar for daily breakdown",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ProfitEmerald)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Profit", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(LossCrimson)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Loss", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
            }
        }

        val activePoint = selectedIndex?.let { points.getOrNull(it) }
        if (activePoint != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavySurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${TradeCalculator.formatDisplayDate(activePoint.isoDate)} (${activePoint.tradeCount} trade${if (activePoint.tradeCount == 1) "" else "s"})",
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryText
                )
                Text(
                    text = TradeCalculator.formatUsd(activePoint.netPnlUsd, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (activePoint.netPnlUsd >= 0) ProfitEmeraldBright else LossCrimsonBright
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log XAUUSD trades to populate daily P/L bars",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMutedText
                )
            }
        } else {
            val maxAbs = max(1.0, points.maxOf { abs(it.netPnlUsd) })
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isNotEmpty() && size.width > 0) {
                                val step = size.width.toFloat() / points.size
                                val idx = (offset.x / step).toInt().coerceIn(0, points.lastIndex)
                                selectedIndex = if (selectedIndex == idx) null else idx
                            }
                        }
                    }
            ) {
                val padV = 12.dp.toPx()
                val chartH = size.height - padV * 2
                val zeroY = padV + chartH / 2f

                // Grid lines
                drawLine(
                    color = DividerNavy,
                    start = Offset(0f, padV),
                    end = Offset(size.width, padV),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = MetallicGold.copy(alpha = 0.4f),
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = DividerNavy,
                    start = Offset(0f, size.height - padV),
                    end = Offset(size.width, size.height - padV),
                    strokeWidth = 1.dp.toPx()
                )

                val step = size.width / points.size
                val barW = (step * 0.62f).coerceIn(8.dp.toPx(), 28.dp.toPx())
                val maxBarHalf = (chartH / 2f) - 4.dp.toPx()

                points.forEachIndexed { idx, pt ->
                    val cx = step * idx + step / 2f
                    val frac = (abs(pt.netPnlUsd) / maxAbs).toFloat().coerceIn(0.06f, 1f)
                    val barH = frac * maxBarHalf
                    val isProfit = pt.netPnlUsd >= 0.0
                    val isSelected = selectedIndex == idx

                    val barColor = when {
                        isProfit && isSelected -> ProfitEmeraldBright
                        isProfit -> ProfitEmerald
                        isSelected -> LossCrimsonBright
                        else -> LossCrimson
                    }

                    val topY = if (isProfit) zeroY - barH else zeroY
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(cx - barW / 2f, topY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    if (isSelected) {
                        drawRoundRect(
                            color = BrightGold,
                            topLeft = Offset(cx - barW / 2f - 1.dp.toPx(), topY - 1.dp.toPx()),
                            size = Size(barW + 2.dp.toPx(), barH + 2.dp.toPx()),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Day ${points.first().dayOfMonth}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateMutedText
                )
                Text(
                    text = "Peak ±${TradeCalculator.formatUsd(maxAbs, signed = false)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold
                )
                Text(
                    text = "Day ${points.last().dayOfMonth}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateMutedText
                )
            }
        }
    }
}

@Composable
fun MonthlyEquityCurveChart(
    points: List<EquityCurvePoint>,
    modifier: Modifier = Modifier
) {
    GoldGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        val currentEquity = points.lastOrNull()?.cumulativePnlUsd ?: 0.0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Monthly Equity Curve",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText
                )
                Text(
                    text = "Cumulative XAUUSD performance",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
            }
            Text(
                text = TradeCalculator.formatUsd(currentEquity, signed = true),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (currentEquity >= 0) ProfitEmeraldBright else LossCrimsonBright
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (points.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Equity curve updates automatically as you log trades",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMutedText
                )
            }
        } else {
            val minVal = minOf(0.0, points.minOf { it.cumulativePnlUsd })
            val maxVal = maxOf(0.0, points.maxOf { it.cumulativePnlUsd })
            val span = max(1.0, maxVal - minVal)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
            ) {
                val padV = 12.dp.toPx()
                val padH = 8.dp.toPx()
                val chartW = size.width - padH * 2
                val chartH = size.height - padV * 2

                fun mapY(v: Double): Float {
                    val norm = ((v - minVal) / span).toFloat()
                    return (size.height - padV) - norm * chartH
                }

                val zeroY = mapY(0.0)
                drawLine(
                    color = DividerNavy,
                    start = Offset(padH, zeroY),
                    end = Offset(size.width - padH, zeroY),
                    strokeWidth = 1.dp.toPx()
                )

                val stepX = chartW / (points.size - 1)
                val linePath = Path()
                val fillPath = Path()

                points.forEachIndexed { idx, pt ->
                    val x = padH + idx * stepX
                    val y = mapY(pt.cumulativePnlUsd)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, zeroY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(padH + chartW, zeroY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MetallicGold.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        startY = padV,
                        endY = size.height - padV
                    )
                )

                drawPath(
                    path = linePath,
                    brush = MetallicGoldBrush,
                    style = Stroke(
                        width = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                points.forEachIndexed { idx, pt ->
                    val x = padH + idx * stepX
                    val y = mapY(pt.cumulativePnlUsd)
                    drawCircle(
                        color = BrightGold,
                        radius = 3.5.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Low: ${TradeCalculator.formatUsd(minVal, signed = true)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LossCrimsonBright
                )
                Text(
                    text = "High: ${TradeCalculator.formatUsd(maxVal, signed = true)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ProfitEmeraldBright
                )
            }
        }
    }
}

@Composable
fun WinLossDonutChart(
    winningTrades: Int,
    losingTrades: Int,
    winRatePercent: Double,
    avgProfitWin: Double,
    avgLossLoss: Double,
    modifier: Modifier = Modifier
) {
    GoldGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Winning vs Losing Statistics",
            style = MaterialTheme.typography.titleMedium,
            color = IvoryText
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                val total = max(1, winningTrades + losingTrades)
                val winSweep = if (winningTrades + losingTrades == 0) 0f else (winningTrades.toFloat() / total) * 360f
                val lossSweep = if (winningTrades + losingTrades == 0) 0f else 360f - winSweep

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 13.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = DividerNavy,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )
                    if (winSweep > 0f) {
                        drawArc(
                            color = ProfitEmerald,
                            startAngle = -90f,
                            sweepAngle = winSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                    }
                    if (lossSweep > 0f) {
                        drawArc(
                            color = LossCrimson,
                            startAngle = -90f + winSweep,
                            sweepAngle = lossSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${String.format("%.1f", winRatePercent)}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = BrightGold
                    )
                    Text(
                        text = "WIN RATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMutedText
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Winning Trades", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                    Text(
                        "$winningTrades",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = ProfitEmeraldBright
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Avg Win", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                    Text(
                        TradeCalculator.formatUsd(avgProfitWin, signed = false),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = ProfitEmeraldBright
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Losing Trades", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                    Text(
                        "$losingTrades",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = LossCrimsonBright
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Avg Loss", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                    Text(
                        TradeCalculator.formatUsd(-avgLossLoss, signed = true),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = LossCrimsonBright
                    )
                }
            }
        }
    }
}

@Composable
fun BuySellComparisonCard(
    buy: DirectionBreakdown,
    sell: DirectionBreakdown,
    modifier: Modifier = Modifier
) {
    GoldGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "BUY vs SELL Performance",
            style = MaterialTheme.typography.titleMedium,
            color = IvoryText
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DirectionColumn(
                title = "BUY (LONG)",
                breakdown = buy,
                accentColor = ProfitEmerald,
                modifier = Modifier.weight(1f)
            )
            DirectionColumn(
                title = "SELL (SHORT)",
                breakdown = sell,
                accentColor = LossCrimson,
                modifier = Modifier.weight(1f)
            )
        }
        val total = buy.totalTrades + sell.totalTrades
        if (total > 0) {
            Spacer(modifier = Modifier.height(12.dp))
            val buyFraction = (buy.totalTrades.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DividerNavy)
            ) {
                Box(
                    modifier = Modifier
                        .weight(buyFraction)
                        .fillMaxSize()
                        .background(ProfitEmerald)
                )
                Box(
                    modifier = Modifier
                        .weight(1f - buyFraction)
                        .fillMaxSize()
                        .background(LossCrimson)
                )
            }
        }
    }
}

@Composable
private fun DirectionColumn(
    title: String,
    breakdown: DirectionBreakdown,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NavySurfaceElevated.copy(alpha = 0.8f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accentColor
        )
        Text(
            text = TradeCalculator.formatUsd(breakdown.netPnlUsd, signed = true),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = if (breakdown.netPnlUsd >= 0) ProfitEmeraldBright else LossCrimsonBright
        )
        Text(
            text = "${breakdown.totalTrades} trades • ${breakdown.winningTrades}W/${breakdown.losingTrades}L",
            style = MaterialTheme.typography.bodySmall,
            color = SlateMutedText
        )
        Text(
            text = "Win Rate: ${String.format("%.1f", breakdown.winRatePercent)}%",
            style = MaterialTheme.typography.labelMedium,
            color = BrightGold
        )
    }
}
