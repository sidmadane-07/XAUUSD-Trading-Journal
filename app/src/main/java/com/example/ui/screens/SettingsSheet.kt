package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.TradeCalculator
import com.example.model.TraderSettings
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.DividerNavy
import com.example.ui.theme.GlassNavyBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonBright
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateMutedText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsModalSheet(
    settings: TraderSettings,
    userEmail: String?,
    onDismiss: () -> Unit,
    onSaveSettings: (contractSizeOz: Double, autoMonthlyPdf: Boolean) -> Unit,
    onExportJson: () -> String,
    onRestoreJson: (String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var contractSizeText by remember(settings.contractSizeOz) {
        mutableStateOf(
            if (settings.contractSizeOz == settings.contractSizeOz.toInt().toDouble()) {
                settings.contractSizeOz.toInt().toString()
            } else {
                settings.contractSizeOz.toString()
            }
        )
    }
    var autoMonthlyPdf by remember(settings.autoMonthlyPdf) { mutableStateOf(settings.autoMonthlyPdf) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val payload = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                onStatusMessage("Backup exported successfully.")
            } catch (e: Exception) {
                onStatusMessage(e.localizedMessage ?: "Failed to export backup.")
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader().readText()
                }.orEmpty()
                if (jsonText.isNotBlank()) {
                    onRestoreJson(jsonText)
                } else {
                    onStatusMessage("Selected backup file is empty.")
                }
            } catch (e: Exception) {
                onStatusMessage(e.localizedMessage ?: "Failed to read backup file.")
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNavyBg,
        contentColor = IvoryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Terminal Settings & Backup",
                style = MaterialTheme.typography.headlineSmall,
                color = BrightGold
            )

            // 1. XAUUSD Contract Specification
            GoldGlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "XAUUSD CONTRACT SIZE (OZ / STANDARD LOT)",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Standard Gold Forex contracts use 100 oz per lot. Adjust if your broker uses mini (10 oz) or micro (1 oz) specifications.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = contractSizeText,
                    onValueChange = {
                        contractSizeText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8)
                        validationError = null
                    },
                    label = { Text("Contract Size (oz)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrightGold,
                        unfocusedBorderColor = DividerNavy,
                        focusedLabelColor = BrightGold,
                        unfocusedLabelColor = SlateMutedText,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        cursorColor = BrightGold,
                        focusedContainerColor = NavySurface,
                        unfocusedContainerColor = NavySurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contract_size_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("100" to "100 oz (Std)", "10" to "10 oz (Mini)", "1" to "1 oz").forEach { (valStr, label) ->
                        FilterChip(
                            selected = contractSizeText == valStr,
                            onClick = {
                                contractSizeText = valStr
                                validationError = null
                            },
                            label = { Text(label, fontFamily = JetBrainsMonoFontFamily) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MetallicGold.copy(alpha = 0.24f),
                                selectedLabelColor = BrightGold,
                                containerColor = NavySurfaceElevated,
                                labelColor = SlateMutedText
                            )
                        )
                    }
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(validationError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = LossCrimsonBright)
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = DividerNavy)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Archive Monthly PDF", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                        Text("Automatically generate PDF journal at month end", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                    }
                    Switch(
                        checked = autoMonthlyPdf,
                        onCheckedChange = { autoMonthlyPdf = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = MetallicGold,
                            uncheckedTrackColor = NavySurfaceElevated
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                GoldPrimaryButton(
                    text = "Save Trading Settings",
                    icon = Icons.Rounded.Save,
                    onClick = {
                        val parsed = contractSizeText.toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0 || parsed > 10000.0) {
                            validationError = "Enter a valid contract size between 0.01 and 10,000 oz."
                        } else {
                            onSaveSettings(parsed, autoMonthlyPdf)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_settings_button"
                )
            }

            // 2. Data Backup & Restore (JSON Export / Import + Cloud Sync)
            GoldGlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "DATA BACKUP & RESTORE",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Your journal automatically syncs to your private cloud account. You can also export or restore a local JSON backup anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            exportLauncher.launch("GoldJournalPro_Backup_${TradeCalculator.currentIsoDate()}.json")
                        },
                        border = BorderStroke(1.dp, GlassNavyBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup", color = IvoryText)
                    }
                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        border = BorderStroke(1.dp, GlassNavyBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore", color = IvoryText)
                    }
                }
            }

            // 3. Account & Sign Out
            GoldGlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("SIGNED-IN TRADER ACCOUNT", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = userEmail ?: "Authenticated Google Trader",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryText
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    border = BorderStroke(1.dp, LossCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = LossCrimsonBright)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", color = LossCrimsonBright, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
