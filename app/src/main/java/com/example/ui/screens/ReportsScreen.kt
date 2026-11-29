package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MonthlyPdfGenerator
import com.example.model.GoldTrade
import com.example.model.MonthlyReportArchive
import com.example.model.TradeCalculator
import com.example.ui.components.EmptyTerminalState
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DividerNavy
import com.example.ui.theme.GlassNavyBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LossCrimsonBright
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.ProfitEmeraldBright
import com.example.ui.theme.SlateMutedText

@Composable
fun ReportsScreen(
    selectedMonth: String,
    allTrades: List<GoldTrade>,
    archivedReports: List<MonthlyReportArchive>,
    isGeneratingPdf: Boolean,
    autoMonthlyPdfEnabled: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGeneratePdf: (yearMonth: String, afterGenerated: (java.io.File) -> Unit) -> Unit,
    onPostMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedAnalytics = TradeCalculator.computeMonthlyAnalytics(allTrades, selectedMonth)

    fun ensureAndRun(yearMonth: String, action: (java.io.File) -> Unit) {
        onGeneratePdf(yearMonth) { file ->
            action(file)
        }
    }

    fun downloadReport(yearMonth: String) {
        ensureAndRun(yearMonth) { file ->
            MonthlyPdfGenerator.savePdfToDownloads(context, file)
                .onSuccess { savedPath ->
                    onPostMessage("Saved PDF to $savedPath")
                }
                .onFailure { err ->
                    onPostMessage(err.localizedMessage ?: "Unable to save PDF to Downloads.")
                }
        }
    }

    fun shareReport(yearMonth: String) {
        ensureAndRun(yearMonth) { file ->
            try {
                val intent = MonthlyPdfGenerator.createShareIntent(context, file)
                context.startActivity(Intent.createChooser(intent, "Share Monthly Gold Journal PDF"))
            } catch (_: Exception) {
                onPostMessage("No app available to share PDF.")
            }
        }
    }

    fun openReport(yearMonth: String) {
        ensureAndRun(yearMonth) { file ->
            try {
                val intent = MonthlyPdfGenerator.createViewIntent(context, file)
                context.startActivity(Intent.createChooser(intent, "Open Monthly Gold Journal PDF"))
            } catch (_: Exception) {
                onPostMessage("PDF saved to app archive. Tap Download to export to Downloads.")
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Monthly PDF Reports",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
                Text(
                    text = "Executive dark-navy & gold XAUUSD PDF trading journals",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
            }
        }

        // Auto-archive status pill
        item {
            GoldGlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MetallicGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BrightGold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (autoMonthlyPdfEnabled) "Automatic Month-End Archiving Active" else "Manual Monthly PDF Mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText
                        )
                        Text(
                            text = "Completed months are automatically compiled into multi-page PDF reports with cover, charts, and full trade tables.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedText
                        )
                    }
                }
            }
        }

        // Month Selector + Featured PDF Builder Card
        item {
            MonthSelectorBar(
                monthLabel = selectedAnalytics.monthLabel,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth
            )
        }

        item {
            val isPositive = selectedAnalytics.netProfitLossUsd >= 0.0
            val pnlColor = if (selectedAnalytics.totalTrades == 0) BrightGold else if (isPositive) ProfitEmeraldBright else LossCrimsonBright

            GoldGlassCard(
                accentBorderColor = MetallicGold.copy(alpha = 0.55f),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gold_logo_crest_1795911231002),
                        contentDescription = "PDF Cover Logo Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.2.dp, MetallicGoldBrush, RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MONTHLY TRADING JOURNAL",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = BrightGold
                        )
                        Text(
                            text = selectedAnalytics.monthLabel,
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "${selectedAnalytics.totalTrades} XAUUSD Trades • Win Rate ${String.format("%.1f", selectedAnalytics.winRatePercent)}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = DividerNavy)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("NET P/L (USD)", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                        Text(
                            text = TradeCalculator.formatUsd(selectedAnalytics.netProfitLossUsd, signed = true),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = pnlColor
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("AVG R:R RATIO", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                        Text(
                            text = TradeCalculator.formatRiskReward(selectedAnalytics.avgRiskRewardRatio),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = BrightGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isGeneratingPdf) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = BrightGold,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Compiling Dark Navy & Gold PDF...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrightGold
                        )
                    }
                } else {
                    GoldPrimaryButton(
                        text = "Download Monthly PDF",
                        onClick = { downloadReport(selectedMonth) },
                        icon = Icons.Rounded.Download,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "download_monthly_pdf_button"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { shareReport(selectedMonth) },
                            border = BorderStroke(1.dp, GlassNavyBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_monthly_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share PDF", color = IvoryText)
                        }
                        OutlinedButton(
                            onClick = { openReport(selectedMonth) },
                            border = BorderStroke(1.dp, GlassNavyBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_monthly_pdf_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview", color = IvoryText)
                        }
                    }
                }
            }
        }

        // Previous Monthly Reports Archive Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Previous Monthly Reports",
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText
            )
            Text(
                text = "Archived journals can be viewed, downloaded, shared, or regenerated anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMutedText
            )
        }

        if (archivedReports.isEmpty()) {
            item {
                EmptyTerminalState(
                    icon = Icons.Rounded.PictureAsPdf,
                    title = "No Archived Reports Yet",
                    description = "Tap Download Monthly PDF above to generate your first journal, or past months will auto-archive automatically."
                )
            }
        } else {
            items(archivedReports, key = { it.yearMonth }) { archive ->
                ArchivedReportCard(
                    archive = archive,
                    onDownload = { downloadReport(archive.yearMonth) },
                    onShare = { shareReport(archive.yearMonth) },
                    onRegenerate = {
                        onGeneratePdf(archive.yearMonth) {
                            onPostMessage("Regenerated ${archive.monthLabel} PDF report.")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ArchivedReportCard(
    archive: MonthlyReportArchive,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit
) {
    val isPositive = archive.netProfitLossUsd >= 0.0
    val pnlColor = if (isPositive) ProfitEmeraldBright else LossCrimsonBright

    GoldGlassCard(
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier.testTag("archived_report_${archive.yearMonth}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MetallicGold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = BrightGold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = archive.monthLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                    Text(
                        text = "${archive.totalTrades} trades • ${String.format("%.1f", archive.winRatePercent)}% Win • R:R ${TradeCalculator.formatRiskReward(archive.avgRiskReward)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedText
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = TradeCalculator.formatUsd(archive.netProfitLossUsd, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = pnlColor
                )
                if (archive.autoGenerated) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ProfitEmeraldBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "AUTO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ProfitEmerald
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = DividerNavy)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onRegenerate) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SlateMutedText, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Regenerate", color = SlateMutedText, style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = IvoryText, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share", color = IvoryText, style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onDownload) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Download", color = BrightGold, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
