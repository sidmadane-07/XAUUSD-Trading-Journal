package com.example.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object TradeCalculator {

    fun validateAndCalculate(
        direction: TradeDirection,
        entryPriceText: String,
        exitPriceText: String,
        stopLossText: String,
        lotSizeText: String,
        contractSizeOz: Double
    ): CalculationValidationResult {
        if (entryPriceText.isBlank() || exitPriceText.isBlank() || stopLossText.isBlank() || lotSizeText.isBlank()) {
            return CalculationValidationResult.Incomplete
        }

        val entry = entryPriceText.trim().toBigDecimalOrNull()
            ?: return CalculationValidationResult.Invalid("Enter a valid numeric Entry Price.")
        val exit = exitPriceText.trim().toBigDecimalOrNull()
            ?: return CalculationValidationResult.Invalid("Enter a valid numeric Exit Price.")
        val stopLoss = stopLossText.trim().toBigDecimalOrNull()
            ?: return CalculationValidationResult.Invalid("Enter a valid numeric Stop Loss Price.")
        val lots = lotSizeText.trim().toBigDecimalOrNull()
            ?: return CalculationValidationResult.Invalid("Enter a valid numeric Lot Size.")
        val contract = BigDecimal.valueOf(contractSizeOz)

        if (entry <= BigDecimal.ZERO || entry > BigDecimal("1000000")) {
            return CalculationValidationResult.Invalid("Entry Price must be greater than 0.")
        }
        if (exit <= BigDecimal.ZERO || exit > BigDecimal("1000000")) {
            return CalculationValidationResult.Invalid("Exit Price must be greater than 0.")
        }
        if (stopLoss <= BigDecimal.ZERO || stopLoss > BigDecimal("1000000")) {
            return CalculationValidationResult.Invalid("Stop Loss Price must be greater than 0.")
        }
        if (lots <= BigDecimal.ZERO || lots > BigDecimal("10000")) {
            return CalculationValidationResult.Invalid("Lot Size must be between 0.001 and 10,000.")
        }
        if (contract <= BigDecimal.ZERO || contract > BigDecimal("10000")) {
            return CalculationValidationResult.Invalid("Contract Size must be positive.")
        }

        // Strict directional validation so Risk-Reward Ratio is never invalid or misleading
        when (direction) {
            TradeDirection.BUY -> {
                if (stopLoss >= entry) {
                    return CalculationValidationResult.Invalid(
                        "Invalid Stop Loss for BUY: Stop Loss must be strictly below Entry Price."
                    )
                }
            }
            TradeDirection.SELL -> {
                if (stopLoss <= entry) {
                    return CalculationValidationResult.Invalid(
                        "Invalid Stop Loss for SELL: Stop Loss must be strictly above Entry Price."
                    )
                }
            }
        }

        val priceDiff = when (direction) {
            TradeDirection.BUY -> exit.subtract(entry)
            TradeDirection.SELL -> entry.subtract(exit)
        }

        val riskPrice = when (direction) {
            TradeDirection.BUY -> entry.subtract(stopLoss)
            TradeDirection.SELL -> stopLoss.subtract(entry)
        }

        if (riskPrice <= BigDecimal.ZERO) {
            return CalculationValidationResult.Invalid("Risk distance must be greater than zero.")
        }

        val multiplier = lots.multiply(contract)
        val pnlUsd = priceDiff.multiply(multiplier).setScale(2, RoundingMode.HALF_UP)
        val riskUsd = riskPrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP)

        val absRewardPrice = priceDiff.abs()
        val rrRatio = absRewardPrice.divide(riskPrice, 4, RoundingMode.HALF_UP)
            .setScale(2, RoundingMode.HALF_UP)

        val suggestedOutcome = if (pnlUsd >= BigDecimal.ZERO) {
            TradeResultStatus.PROFIT
        } else {
            TradeResultStatus.LOSS
        }

        return CalculationValidationResult.Valid(
            TradeCalculationPreview(
                direction = direction,
                entryPrice = entry.setScale(3, RoundingMode.HALF_UP).toDouble(),
                exitPrice = exit.setScale(3, RoundingMode.HALF_UP).toDouble(),
                stopLossPrice = stopLoss.setScale(3, RoundingMode.HALF_UP).toDouble(),
                lotSize = lots.setScale(3, RoundingMode.HALF_UP).toDouble(),
                contractSize = contract.setScale(2, RoundingMode.HALF_UP).toDouble(),
                priceDifference = priceDiff.setScale(3, RoundingMode.HALF_UP).toDouble(),
                calculatedProfitLossUsd = pnlUsd.toDouble(),
                riskUsd = riskUsd.toDouble(),
                riskRewardRatio = rrRatio.toDouble(),
                suggestedOutcome = suggestedOutcome
            )
        )
    }

    fun applyConfirmedOutcome(
        preview: TradeCalculationPreview,
        confirmedStatus: TradeResultStatus
    ): Double {
        val magnitude = abs(preview.calculatedProfitLossUsd)
        return when (confirmedStatus) {
            TradeResultStatus.PROFIT -> magnitude
            TradeResultStatus.LOSS -> -magnitude
        }
    }

    fun computeFingerprint(
        tradeDate: String,
        direction: TradeDirection,
        entryPrice: Double,
        exitPrice: Double,
        stopLossPrice: Double,
        lotSize: Double,
        totalDurationMinutes: Long
    ): String {
        return String.format(
            Locale.US,
            "%s|%s|%.3f|%.3f|%.3f|%.3f|%d",
            tradeDate,
            direction.name,
            entryPrice,
            exitPrice,
            stopLossPrice,
            lotSize,
            totalDurationMinutes
        )
    }

    fun computeDashboardStats(trades: List<GoldTrade>): DashboardStats {
        if (trades.isEmpty()) return DashboardStats()
        val total = trades.size
        val wins = trades.filter { it.resultEnum() == TradeResultStatus.PROFIT }
        val losses = trades.filter { it.resultEnum() == TradeResultStatus.LOSS }
        val totalProfit = wins.sumOf { abs(it.profitLossUsd) }
        val totalLoss = losses.sumOf { abs(it.profitLossUsd) }
        val netPnl = trades.sumOf { it.profitLossUsd }
        val winRate = (wins.size.toDouble() / total.toDouble()) * 100.0
        val avgRr = trades.map { it.riskRewardRatio }.average()
        val avgDuration = (trades.sumOf { it.totalDurationMinutes } / total)

        return DashboardStats(
            totalTrades = total,
            winningTrades = wins.size,
            losingTrades = losses.size,
            winRatePercent = round2(winRate),
            totalProfitUsd = round2(totalProfit),
            totalLossUsd = round2(totalLoss),
            netProfitLossUsd = round2(netPnl),
            avgRiskRewardRatio = round2(avgRr),
            avgDurationMinutes = avgDuration
        )
    }

    fun computeMonthlyAnalytics(trades: List<GoldTrade>, yearMonth: String): MonthlyAnalytics {
        val monthTrades = trades
            .filter { it.tradeMonth == yearMonth }
            .sortedWith(compareBy<GoldTrade> { it.tradeDate }.thenBy { it.createdAt?.seconds ?: 0L })

        val label = formatMonthLabel(yearMonth)
        if (monthTrades.isEmpty()) {
            return MonthlyAnalytics(yearMonth = yearMonth, monthLabel = label)
        }

        val total = monthTrades.size
        val wins = monthTrades.filter { it.resultEnum() == TradeResultStatus.PROFIT }
        val losses = monthTrades.filter { it.resultEnum() == TradeResultStatus.LOSS }

        val grossProfit = wins.sumOf { abs(it.profitLossUsd) }
        val grossLoss = losses.sumOf { abs(it.profitLossUsd) }
        val netPnl = monthTrades.sumOf { it.profitLossUsd }
        val winRate = (wins.size.toDouble() / total.toDouble()) * 100.0
        val avgWin = if (wins.isNotEmpty()) grossProfit / wins.size else 0.0
        val avgLoss = if (losses.isNotEmpty()) grossLoss / losses.size else 0.0
        val bestTrade = monthTrades.maxByOrNull { it.profitLossUsd }
        val worstTrade = monthTrades.minByOrNull { it.profitLossUsd }
        val avgRr = monthTrades.map { it.riskRewardRatio }.average()
        val totalDuration = monthTrades.sumOf { it.totalDurationMinutes }
        val avgDuration = totalDuration / total

        val dailyGroups = monthTrades.groupBy { it.tradeDate }.toSortedMap()
        val dailyPnl = dailyGroups.map { (isoDate, dayTrades) ->
            val dayNum = isoDate.takeLast(2).toIntOrNull() ?: 1
            DailyPnlPoint(
                dayOfMonth = dayNum,
                isoDate = isoDate,
                netPnlUsd = round2(dayTrades.sumOf { it.profitLossUsd }),
                tradeCount = dayTrades.size
            )
        }

        var runningEquity = 0.0
        val equityCurve = mutableListOf(
            EquityCurvePoint(label = "Start", isoDate = "$yearMonth-01", cumulativePnlUsd = 0.0)
        )
        monthTrades.forEachIndexed { idx, trade ->
            runningEquity += trade.profitLossUsd
            val dayPart = trade.tradeDate.takeLast(2)
            equityCurve.add(
                EquityCurvePoint(
                    label = "#${idx + 1} (D$dayPart)",
                    isoDate = trade.tradeDate,
                    cumulativePnlUsd = round2(runningEquity)
                )
            )
        }

        val buyTrades = monthTrades.filter { it.directionEnum() == TradeDirection.BUY }
        val sellTrades = monthTrades.filter { it.directionEnum() == TradeDirection.SELL }

        return MonthlyAnalytics(
            yearMonth = yearMonth,
            monthLabel = label,
            totalTrades = total,
            winningTrades = wins.size,
            losingTrades = losses.size,
            winRatePercent = round2(winRate),
            totalGrossProfitUsd = round2(grossProfit),
            totalGrossLossUsd = round2(grossLoss),
            netProfitLossUsd = round2(netPnl),
            avgProfitPerWinUsd = round2(avgWin),
            avgLossPerLossUsd = round2(avgLoss),
            bestTrade = bestTrade,
            worstTrade = worstTrade,
            avgRiskRewardRatio = round2(avgRr),
            totalDurationMinutes = totalDuration,
            avgDurationMinutes = avgDuration,
            dailyPnl = dailyPnl,
            equityCurve = equityCurve,
            buyBreakdown = computeDirectionBreakdown(TradeDirection.BUY, buyTrades),
            sellBreakdown = computeDirectionBreakdown(TradeDirection.SELL, sellTrades)
        )
    }

    private fun computeDirectionBreakdown(
        direction: TradeDirection,
        trades: List<GoldTrade>
    ): DirectionBreakdown {
        if (trades.isEmpty()) {
            return DirectionBreakdown(direction, 0, 0, 0, 0.0, 0.0)
        }
        val wins = trades.count { it.resultEnum() == TradeResultStatus.PROFIT }
        val losses = trades.size - wins
        return DirectionBreakdown(
            direction = direction,
            totalTrades = trades.size,
            winningTrades = wins,
            losingTrades = losses,
            winRatePercent = round2((wins.toDouble() / trades.size) * 100.0),
            netPnlUsd = round2(trades.sumOf { it.profitLossUsd })
        )
    }

    fun round2(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun formatUsd(amount: Double, signed: Boolean = true): String {
        val formatter = DecimalFormat("#,##0.00")
        val absVal = formatter.format(abs(amount))
        return when {
            !signed -> "$$absVal"
            amount > 0.004 -> "+$$absVal"
            amount < -0.004 -> "-$$absVal"
            else -> "$0.00"
        }
    }

    fun formatPrice(price: Double): String {
        return String.format(Locale.US, "%.2f", price)
    }

    fun formatLotSize(lots: Double): String {
        val formatted = DecimalFormat("0.##").format(lots)
        return "$formatted lot"
    }

    fun formatRiskReward(ratio: Double): String {
        val clean = if (abs(ratio - ratio.toInt()) < 0.005) {
            ratio.toInt().toString()
        } else {
            DecimalFormat("0.##").format(ratio)
        }
        return "1:$clean"
    }

    fun formatDuration(totalMinutes: Long): String {
        val safe = totalMinutes.coerceAtLeast(0L)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun currentIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun currentYearMonth(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date())
    }

    fun millisToIsoDate(utcMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(utcMillis))
    }

    fun isoDateToUtcMillis(isoDate: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.parse(isoDate)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun formatDisplayDate(isoDate: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("MMM dd, yyyy", Locale.US)
            val parsed = inFmt.parse(isoDate)
            if (parsed != null) outFmt.format(parsed) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatMonthLabel(yearMonth: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)
            val outFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
            val parsed = inFmt.parse(yearMonth)
            if (parsed != null) outFmt.format(parsed) else yearMonth
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = fmt.parse(yearMonth) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = date
                add(Calendar.MONTH, deltaMonths)
            }
            fmt.format(cal.time)
        } catch (_: Exception) {
            currentYearMonth()
        }
    }
}
