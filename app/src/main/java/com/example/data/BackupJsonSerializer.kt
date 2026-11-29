package com.example.data

import com.example.model.GoldTrade
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeResultStatus
import com.example.model.TraderSettings
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ParsedBackupPayload(
    val trades: List<GoldTrade>,
    val contractSizeOz: Double?
)

object BackupJsonSerializer {

    fun exportToJson(trades: List<GoldTrade>, settings: TraderSettings): String {
        val root = JSONObject()
        root.put("app", "GOLD JOURNAL PRO")
        root.put("schemaVersion", 1)
        root.put(
            "exportedAt",
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        )
        root.put("contractSizeOz", settings.contractSizeOz)
        root.put("currency", settings.currency)

        val tradesArray = JSONArray()
        trades.forEach { t ->
            val obj = JSONObject().apply {
                put("pair", t.pair)
                put("tradeDate", t.tradeDate)
                put("tradeMonth", t.tradeMonth)
                put("direction", t.direction)
                put("entryPrice", t.entryPrice)
                put("exitPrice", t.exitPrice)
                put("stopLossPrice", t.stopLossPrice)
                put("lotSize", t.lotSize)
                put("contractSize", t.contractSize)
                put("priceDifference", t.priceDifference)
                put("profitLossUsd", t.profitLossUsd)
                put("riskUsd", t.riskUsd)
                put("riskRewardRatio", t.riskRewardRatio)
                put("resultStatus", t.resultStatus)
                put("durationHours", t.durationHours)
                put("durationMinutes", t.durationMinutes)
                put("totalDurationMinutes", t.totalDurationMinutes)
                put("fingerprint", t.fingerprint)
                if (!t.notes.isNullOrBlank()) {
                    put("notes", t.notes)
                }
            }
            tradesArray.put(obj)
        }
        root.put("trades", tradesArray)
        return root.toString(2)
    }

    fun importFromJson(jsonText: String): Result<ParsedBackupPayload> {
        return try {
            val root = JSONObject(jsonText)
            val contractSize = if (root.has("contractSizeOz")) {
                root.optDouble("contractSizeOz", 100.0).takeIf { it > 0.0 && it <= 10000.0 }
            } else {
                null
            }
            val tradesArray = root.optJSONArray("trades")
                ?: return Result.failure(IllegalArgumentException("Backup file does not contain a trades array."))

            val parsed = mutableListOf<GoldTrade>()
            for (i in 0 until tradesArray.length()) {
                val obj = tradesArray.optJSONObject(i) ?: continue
                val tradeDate = obj.optString("tradeDate", "").trim()
                if (!tradeDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) continue
                val tradeMonth = tradeDate.take(7)
                val direction = TradeDirection.fromRaw(obj.optString("direction", "BUY"))
                val entryPrice = obj.optDouble("entryPrice", 0.0)
                val exitPrice = obj.optDouble("exitPrice", 0.0)
                val stopLossPrice = obj.optDouble("stopLossPrice", 0.0)
                val lotSize = obj.optDouble("lotSize", 0.0)
                val cSize = obj.optDouble("contractSize", contractSize ?: 100.0)
                val durationHours = obj.optLong("durationHours", 0L).coerceIn(0L, 10000L)
                val durationMinutes = obj.optLong("durationMinutes", 0L).coerceIn(0L, 59L)
                val totalDuration = durationHours * 60L + durationMinutes
                val resultStatus = TradeResultStatus.fromRaw(obj.optString("resultStatus", "PROFIT"))

                val calc = TradeCalculator.validateAndCalculate(
                    direction = direction,
                    entryPriceText = entryPrice.toString(),
                    exitPriceText = exitPrice.toString(),
                    stopLossText = stopLossPrice.toString(),
                    lotSizeText = lotSize.toString(),
                    contractSizeOz = cSize
                )
                if (calc !is com.example.model.CalculationValidationResult.Valid) continue
                val preview = calc.preview
                val signedPnl = TradeCalculator.applyConfirmedOutcome(preview, resultStatus)
                val fingerprint = TradeCalculator.computeFingerprint(
                    tradeDate = tradeDate,
                    direction = direction,
                    entryPrice = preview.entryPrice,
                    exitPrice = preview.exitPrice,
                    stopLossPrice = preview.stopLossPrice,
                    lotSize = preview.lotSize,
                    totalDurationMinutes = totalDuration
                )
                parsed.add(
                    GoldTrade(
                        pair = "XAUUSD",
                        tradeDate = tradeDate,
                        tradeMonth = tradeMonth,
                        direction = direction.name,
                        entryPrice = preview.entryPrice,
                        exitPrice = preview.exitPrice,
                        stopLossPrice = preview.stopLossPrice,
                        lotSize = preview.lotSize,
                        contractSize = preview.contractSize,
                        priceDifference = preview.priceDifference,
                        profitLossUsd = signedPnl,
                        riskUsd = preview.riskUsd,
                        riskRewardRatio = preview.riskRewardRatio,
                        resultStatus = resultStatus.name,
                        durationHours = durationHours,
                        durationMinutes = durationMinutes,
                        totalDurationMinutes = totalDuration,
                        fingerprint = fingerprint,
                        notes = obj.optString("notes", "").takeIf { it.isNotBlank() }?.take(500)
                    )
                )
            }
            Result.success(ParsedBackupPayload(trades = parsed, contractSizeOz = contractSize))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
