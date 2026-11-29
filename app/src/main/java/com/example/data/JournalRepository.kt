package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BackupImportSummary
import com.example.model.GoldTrade
import com.example.model.MonthlyReportArchive
import com.example.model.TraderSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class JournalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeTrades(userId: String): Flow<List<GoldTrade>> = flow {
        require(userId.isNotBlank()) { "Authenticated userId is required." }
        val path = "users/$userId/trades"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("trades")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GoldTrade::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<GoldTrade> { it.tradeDate }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(userId: String): Flow<TraderSettings> = flow {
        require(userId.isNotBlank()) { "Authenticated userId is required." }
        val path = "users/$userId/settings/preferences"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("settings")
                .document(SETTINGS_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            TraderSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: TraderSettings(userId = userId)
                    } else {
                        TraderSettings(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMonthlyReports(userId: String): Flow<List<MonthlyReportArchive>> = flow {
        require(userId.isNotBlank()) { "Authenticated userId is required." }
        val path = "users/$userId/monthly_reports"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("monthly_reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MonthlyReportArchive::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.yearMonth }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSettings(
        contractSizeOz: Double,
        autoMonthlyPdf: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            require(contractSizeOz > 0.0 && contractSizeOz <= 10000.0) {
                "Contract size must be between 0.01 and 10,000 oz."
            }
            val docRef = db.collection("users")
                .document(uid)
                .collection("settings")
                .document(SETTINGS_DOC_ID)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "contractSizeOz" to contractSizeOz,
                        "currency" to "USD",
                        "autoMonthlyPdf" to autoMonthlyPdf,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "contractSizeOz" to contractSizeOz,
                        "currency" to "USD",
                        "autoMonthlyPdf" to autoMonthlyPdf,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTrade(trade: GoldTrade): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades"
        return try {
            val uid = requireUserId()
            validateTradeBounds(trade)
            val docRef = db.collection("users")
                .document(uid)
                .collection("trades")
                .document()
            docPath = docRef.path
            val payload = buildCreateTradePayload(uid, trade)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrade(tradeId: String, trade: GoldTrade): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades/$tradeId"
        return try {
            val uid = requireUserId()
            require(tradeId.isNotBlank()) { "Trade ID must not be blank for update." }
            validateTradeBounds(trade)
            val docRef = db.collection("users")
                .document(uid)
                .collection("trades")
                .document(tradeId)
            docPath = docRef.path
            val trimmedNotes = trade.notes?.trim()?.take(500)
            val updateMap = buildMap<String, Any?> {
                put("tradeDate", trade.tradeDate)
                put("tradeMonth", trade.tradeMonth)
                put("direction", trade.direction)
                put("entryPrice", trade.entryPrice)
                put("exitPrice", trade.exitPrice)
                put("stopLossPrice", trade.stopLossPrice)
                put("lotSize", trade.lotSize)
                put("contractSize", trade.contractSize)
                put("priceDifference", trade.priceDifference)
                put("profitLossUsd", trade.profitLossUsd)
                put("riskUsd", trade.riskUsd)
                put("riskRewardRatio", trade.riskRewardRatio)
                put("resultStatus", trade.resultStatus)
                put("durationHours", trade.durationHours)
                put("durationMinutes", trade.durationMinutes)
                put("totalDurationMinutes", trade.totalDurationMinutes)
                put("fingerprint", trade.fingerprint)
                put("notes", if (trimmedNotes.isNullOrEmpty()) null else trimmedNotes)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTrade(tradeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades/$tradeId"
        return try {
            val uid = requireUserId()
            require(tradeId.isNotBlank()) { "Trade ID must not be blank." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("trades")
                .document(tradeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertMonthlyReport(report: MonthlyReportArchive): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/monthly_reports/${report.yearMonth}"
        return try {
            val uid = requireUserId()
            require(report.yearMonth.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) {
                "Invalid yearMonth format."
            }
            val docRef = db.collection("users")
                .document(uid)
                .collection("monthly_reports")
                .document(report.yearMonth)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "monthLabel" to report.monthLabel.take(40),
                        "totalTrades" to report.totalTrades,
                        "winningTrades" to report.winningTrades,
                        "losingTrades" to report.losingTrades,
                        "winRatePercent" to report.winRatePercent.coerceIn(0.0, 100.0),
                        "grossProfitUsd" to report.grossProfitUsd.coerceAtLeast(0.0),
                        "grossLossUsd" to report.grossLossUsd.coerceAtLeast(0.0),
                        "netProfitLossUsd" to report.netProfitLossUsd,
                        "avgRiskReward" to report.avgRiskReward.coerceAtLeast(0.0),
                        "fileName" to report.fileName.take(128),
                        "autoGenerated" to report.autoGenerated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "yearMonth" to report.yearMonth,
                        "monthLabel" to report.monthLabel.take(40),
                        "totalTrades" to report.totalTrades,
                        "winningTrades" to report.winningTrades,
                        "losingTrades" to report.losingTrades,
                        "winRatePercent" to report.winRatePercent.coerceIn(0.0, 100.0),
                        "grossProfitUsd" to report.grossProfitUsd.coerceAtLeast(0.0),
                        "grossLossUsd" to report.grossLossUsd.coerceAtLeast(0.0),
                        "netProfitLossUsd" to report.netProfitLossUsd,
                        "avgRiskReward" to report.avgRiskReward.coerceAtLeast(0.0),
                        "fileName" to report.fileName.take(128),
                        "autoGenerated" to report.autoGenerated,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importTrades(
        trades: List<GoldTrade>,
        existingFingerprints: Set<String>,
        contractSizeToRestore: Double?
    ): Result<BackupImportSummary> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trades"
        return try {
            val uid = requireUserId()
            val seen = existingFingerprints.toMutableSet()
            var imported = 0
            var skipped = 0
            for (trade in trades) {
                if (trade.fingerprint.isBlank() || seen.contains(trade.fingerprint)) {
                    skipped++
                    continue
                }
                validateTradeBounds(trade)
                val docRef = db.collection("users").document(uid).collection("trades").document()
                docPath = docRef.path
                docRef.set(buildCreateTradePayload(uid, trade)).await()
                seen.add(trade.fingerprint)
                imported++
            }
            var updatedSettings = false
            if (contractSizeToRestore != null && contractSizeToRestore > 0.0 && contractSizeToRestore <= 10000.0) {
                saveSettings(contractSizeOz = contractSizeToRestore, autoMonthlyPdf = true)
                updatedSettings = true
            }
            Result.success(BackupImportSummary(imported, skipped, updatedSettings))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun validateTradeBounds(trade: GoldTrade) {
        require(trade.pair == "XAUUSD") { "Trading pair must be XAUUSD." }
        require(trade.tradeDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Invalid trade date." }
        require(trade.tradeMonth.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) { "Invalid trade month." }
        require(trade.direction == "BUY" || trade.direction == "SELL") { "Invalid direction." }
        require(trade.entryPrice > 0.0 && trade.exitPrice > 0.0 && trade.stopLossPrice > 0.0) {
            "Prices must be positive."
        }
        if (trade.direction == "BUY") {
            require(trade.stopLossPrice < trade.entryPrice) {
                "BUY trade requires Stop Loss strictly below Entry Price."
            }
        } else {
            require(trade.stopLossPrice > trade.entryPrice) {
                "SELL trade requires Stop Loss strictly above Entry Price."
            }
        }
        require(trade.lotSize > 0.0 && trade.contractSize > 0.0 && trade.riskUsd > 0.0) {
            "Lot size, contract size, and risk must be positive."
        }
        require(trade.resultStatus == "PROFIT" || trade.resultStatus == "LOSS") {
            "Result status must be PROFIT or LOSS."
        }
        require(trade.durationHours in 0L..10000L && trade.durationMinutes in 0L..59L) {
            "Invalid trade duration."
        }
        require(trade.fingerprint.isNotBlank() && trade.fingerprint.length <= 128) {
            "Invalid trade fingerprint."
        }
    }

    private fun buildCreateTradePayload(uid: String, trade: GoldTrade): Map<String, Any> {
        val trimmedNotes = trade.notes?.trim()?.take(500)
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "pair" to "XAUUSD",
            "tradeDate" to trade.tradeDate,
            "tradeMonth" to trade.tradeMonth,
            "direction" to trade.direction,
            "entryPrice" to trade.entryPrice,
            "exitPrice" to trade.exitPrice,
            "stopLossPrice" to trade.stopLossPrice,
            "lotSize" to trade.lotSize,
            "contractSize" to trade.contractSize,
            "priceDifference" to trade.priceDifference,
            "profitLossUsd" to trade.profitLossUsd,
            "riskUsd" to trade.riskUsd,
            "riskRewardRatio" to trade.riskRewardRatio,
            "resultStatus" to trade.resultStatus,
            "durationHours" to trade.durationHours,
            "durationMinutes" to trade.durationMinutes,
            "totalDurationMinutes" to trade.totalDurationMinutes,
            "fingerprint" to trade.fingerprint,
            "notes" to trimmedNotes?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    companion object {
        const val SETTINGS_DOC_ID = "preferences"
    }
}
