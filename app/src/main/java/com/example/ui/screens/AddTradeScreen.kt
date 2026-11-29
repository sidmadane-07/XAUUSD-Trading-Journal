package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculationValidationResult
import com.example.model.GoldTrade
import com.example.model.TradeCalculationPreview
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeResultStatus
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
fun AddTradeScreen(
    contractSizeOz: Double,
    editingTrade: GoldTrade?,
    isSaving: Boolean,
    onCancelEdit: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveTrade: (trade: GoldTrade, editingTradeId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var tradeDateIso by remember { mutableStateOf(TradeCalculator.currentIsoDate()) }
    var direction by remember { mutableStateOf(TradeDirection.BUY) }
    var entryPriceText by remember { mutableStateOf("") }
    var exitPriceText by remember { mutableStateOf("") }
    var stopLossText by remember { mutableStateOf("") }
    var lotSizeText by remember { mutableStateOf("0.10") }
    var durationHoursText by remember { mutableStateOf("1") }
    var durationMinutesText by remember { mutableStateOf("0") }
    var notesText by remember { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showConfirmationSheet by remember { mutableStateOf(false) }
    var confirmedOutcome by remember { mutableStateOf(TradeResultStatus.PROFIT) }
    var durationValidationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editingTrade?.id) {
        if (editingTrade != null) {
            tradeDateIso = editingTrade.tradeDate
            direction = editingTrade.directionEnum()
            entryPriceText = TradeCalculator.formatPrice(editingTrade.entryPrice)
            exitPriceText = TradeCalculator.formatPrice(editingTrade.exitPrice)
            stopLossText = TradeCalculator.formatPrice(editingTrade.stopLossPrice)
            lotSizeText = editingTrade.lotSize.toString()
            durationHoursText = editingTrade.durationHours.toString()
            durationMinutesText = editingTrade.durationMinutes.toString()
            notesText = editingTrade.notes.orEmpty()
            confirmedOutcome = editingTrade.resultEnum()
        }
    }

    val effectiveContractSize = editingTrade?.contractSize ?: contractSizeOz

    val validationResult by remember(
        direction,
        entryPriceText,
        exitPriceText,
        stopLossText,
        lotSizeText,
        effectiveContractSize
    ) {
        derivedStateOf {
            TradeCalculator.validateAndCalculate(
                direction = direction,
                entryPriceText = entryPriceText,
                exitPriceText = exitPriceText,
                stopLossText = stopLossText,
                lotSizeText = lotSizeText,
                contractSizeOz = effectiveContractSize
            )
        }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BrightGold,
        unfocusedBorderColor = DividerNavy,
        focusedLabelColor = BrightGold,
        unfocusedLabelColor = SlateMutedText,
        focusedTextColor = IvoryText,
        unfocusedTextColor = IvoryText,
        cursorColor = BrightGold,
        focusedContainerColor = NavySurface.copy(alpha = 0.7f),
        unfocusedContainerColor = NavySurface.copy(alpha = 0.55f)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header / Edit Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (editingTrade == null) "Add New Trade" else "Edit XAUUSD Trade",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
                Text(
                    text = "Enter prices & lot size — P/L and R:R calculate automatically",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )
            }
            if (editingTrade != null) {
                IconButton(onClick = {
                    onCancelEdit()
                    entryPriceText = ""
                    exitPriceText = ""
                    stopLossText = ""
                    notesText = ""
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel edit",
                        tint = SlateMutedText
                    )
                }
            }
        }

        // 1. Fixed Trading Pair & Date Card
        GoldGlassCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TRADING PAIR (FIXED)", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "XAUUSD",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = BrightGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gold / US Dollar",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedText
                        )
                    }
                }
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(10.dp),
                    color = MetallicGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, GlassNavyBorder)
                ) {
                    Text(
                        text = "${effectiveContractSize.toInt()} oz/lot",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrightGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DividerNavy)
            Spacer(modifier = Modifier.height(14.dp))

            // Trade Date Picker Trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavySurfaceElevated)
                    .border(1.dp, DividerNavy, RoundedCornerShape(12.dp))
                    .clickable { showDatePicker = true }
                    .testTag("trade_date_selector")
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TRADE DATE", style = MaterialTheme.typography.labelSmall, color = SlateMutedText)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = TradeCalculator.formatDisplayDate(tradeDateIso),
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Select trade date",
                    tint = BrightGold
                )
            }
        }

        // 2. Trade Direction Selector (BUY / SELL)
        GoldGlassCard(contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "TRADE DIRECTION",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMutedText
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DirectionOptionButton(
                    label = "BUY",
                    subtitle = "Long Gold",
                    selected = direction == TradeDirection.BUY,
                    accentColor = ProfitEmerald,
                    accentBright = ProfitEmeraldBright,
                    icon = Icons.Rounded.TrendingUp,
                    onClick = { direction = TradeDirection.BUY },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("direction_buy_button")
                )
                DirectionOptionButton(
                    label = "SELL",
                    subtitle = "Short Gold",
                    selected = direction == TradeDirection.SELL,
                    accentColor = LossCrimson,
                    accentBright = LossCrimsonBright,
                    icon = Icons.Rounded.TrendingDown,
                    onClick = { direction = TradeDirection.SELL },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("direction_sell_button")
                )
            }
        }

        // 3. Prices & Lot Size Inputs
        GoldGlassCard(contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "EXECUTION PRICES & POSITION SIZE",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMutedText
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = entryPriceText,
                    onValueChange = { entryPriceText = filterDecimalInput(it) },
                    label = { Text("Entry Price") },
                    placeholder = { Text("2650.50", color = SlateMutedText.copy(alpha = 0.6f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_price_input")
                )
                OutlinedTextField(
                    value = exitPriceText,
                    onValueChange = { exitPriceText = filterDecimalInput(it) },
                    label = { Text("Exit Price") },
                    placeholder = { Text("2675.00", color = SlateMutedText.copy(alpha = 0.6f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exit_price_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = stopLossText,
                    onValueChange = { stopLossText = filterDecimalInput(it) },
                    label = { Text("Stop Loss") },
                    placeholder = {
                        Text(
                            if (direction == TradeDirection.BUY) "< Entry" else "> Entry",
                            color = SlateMutedText.copy(alpha = 0.6f)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stop_loss_input")
                )
                OutlinedTextField(
                    value = lotSizeText,
                    onValueChange = { lotSizeText = filterDecimalInput(it) },
                    label = { Text("Lot Size") },
                    placeholder = { Text("0.10", color = SlateMutedText.copy(alpha = 0.6f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lot_size_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Quick Lot Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("0.01", "0.05", "0.10", "0.50", "1.00").forEach { preset ->
                    FilterChip(
                        selected = lotSizeText == preset,
                        onClick = { lotSizeText = preset },
                        label = {
                            Text(
                                preset,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MetallicGold.copy(alpha = 0.24f),
                            selectedLabelColor = BrightGold,
                            containerColor = NavySurfaceElevated,
                            labelColor = SlateMutedText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = lotSizeText == preset,
                            borderColor = DividerNavy,
                            selectedBorderColor = MetallicGold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = notesText,
                onValueChange = { if (it.length <= 500) notesText = it },
                label = { Text("Trade Notes (Optional)") },
                placeholder = { Text("Session, setup, confluence...", color = SlateMutedText.copy(alpha = 0.6f)) },
                maxLines = 3,
                colors = textFieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trade_notes_input")
            )
        }

        // 4. Real-Time Automatic Calculations & Strict Validation Panel
        when (val res = validationResult) {
            is CalculationValidationResult.Invalid -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LossCrimsonBg)
                        .border(1.dp, LossCrimson, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Validation Error",
                            tint = LossCrimsonBright,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = res.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LossCrimsonBright
                        )
                    }
                }
            }
            is CalculationValidationResult.Valid -> {
                LiveCalculationPreviewCard(preview = res.preview)
            }
            CalculationValidationResult.Incomplete -> {
                GoldGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Enter Entry, Exit, Stop Loss, and Lot Size to preview automatic XAUUSD P/L, Risk, and Risk-Reward Ratio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedText
                    )
                }
            }
        }

        // 5. Primary Action -> Opens Confirmation Step (Result Confirmation + Duration)
        val validPreview = (validationResult as? CalculationValidationResult.Valid)?.preview
        GoldPrimaryButton(
            text = if (editingTrade == null) "Continue to Confirmation" else "Review & Update Trade",
            onClick = {
                if (validPreview != null) {
                    if (editingTrade == null) {
                        confirmedOutcome = validPreview.suggestedOutcome
                    }
                    durationValidationError = null
                    showConfirmationSheet = true
                }
            },
            enabled = validPreview != null && !isSaving,
            icon = Icons.Rounded.CheckCircle,
            modifier = Modifier.fillMaxWidth(),
            testTag = "continue_confirm_trade_button"
        )
    }

    // Material 3 Date Picker Dialog
    if (showDatePicker) {
        val initialMillis = TradeCalculator.isoDateToUtcMillis(tradeDateIso) ?: System.currentTimeMillis()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        tradeDateIso = TradeCalculator.millisToIsoDate(millis)
                    }
                    showDatePicker = false
                }) {
                    Text("Confirm", color = BrightGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = SlateMutedText)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Trade Result Confirmation & Duration Sheet (Prompt Section 4)
    val previewForSheet = (validationResult as? CalculationValidationResult.Valid)?.preview
    if (showConfirmationSheet && previewForSheet != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showConfirmationSheet = false },
            sheetState = sheetState,
            containerColor = DeepNavyBg,
            contentColor = IvoryText
        ) {
            val finalPnlUsd = TradeCalculator.applyConfirmedOutcome(previewForSheet, confirmedOutcome)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Confirm Trade Outcome",
                    style = MaterialTheme.typography.headlineSmall,
                    color = BrightGold
                )

                // Question 1: How did this trade perform?
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "How did this trade perform?",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                    Text(
                        text = "Auto-calculated: ${TradeCalculator.formatUsd(previewForSheet.calculatedProfitLossUsd, true)} (${previewForSheet.suggestedOutcome.name}). Tap to confirm or correct.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutcomeToggleCard(
                            label = "PROFIT",
                            amountText = TradeCalculator.formatUsd(kotlin.math.abs(previewForSheet.calculatedProfitLossUsd), signed = true),
                            selected = confirmedOutcome == TradeResultStatus.PROFIT,
                            accentColor = ProfitEmerald,
                            accentBright = ProfitEmeraldBright,
                            onClick = { confirmedOutcome = TradeResultStatus.PROFIT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_outcome_profit")
                        )
                        OutcomeToggleCard(
                            label = "LOSS",
                            amountText = TradeCalculator.formatUsd(-kotlin.math.abs(previewForSheet.calculatedProfitLossUsd), signed = true),
                            selected = confirmedOutcome == TradeResultStatus.LOSS,
                            accentColor = LossCrimson,
                            accentBright = LossCrimsonBright,
                            onClick = { confirmedOutcome = TradeResultStatus.LOSS },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_outcome_loss")
                        )
                    }
                }

                HorizontalDivider(color = DividerNavy)

                // Question 2: How long did this trade take to complete?
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "How long did this trade take to complete?",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = durationHoursText,
                            onValueChange = {
                                durationHoursText = it.filter { ch -> ch.isDigit() }.take(4)
                                durationValidationError = null
                            },
                            label = { Text("Hours") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("duration_hours_input")
                        )
                        OutlinedTextField(
                            value = durationMinutesText,
                            onValueChange = {
                                durationMinutesText = it.filter { ch -> ch.isDigit() }.take(2)
                                durationValidationError = null
                            },
                            label = { Text("Minutes (0-59)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("duration_minutes_input")
                        )
                    }

                    // Quick Duration Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "15m" to (0 to 15),
                            "30m" to (0 to 30),
                            "1h" to (1 to 0),
                            "2h" to (2 to 0),
                            "4h" to (4 to 0)
                        ).forEach { (chipLabel, pair) ->
                            FilterChip(
                                selected = durationHoursText == pair.first.toString() && durationMinutesText == pair.second.toString(),
                                onClick = {
                                    durationHoursText = pair.first.toString()
                                    durationMinutesText = pair.second.toString()
                                    durationValidationError = null
                                },
                                label = { Text(chipLabel, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MetallicGold.copy(alpha = 0.24f),
                                    selectedLabelColor = BrightGold,
                                    containerColor = NavySurfaceElevated,
                                    labelColor = SlateMutedText
                                )
                            )
                        }
                    }

                    AnimatedVisibility(visible = durationValidationError != null) {
                        Text(
                            text = durationValidationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = LossCrimsonBright
                        )
                    }
                }

                // Summary Bar before saving
                GoldGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Final Result", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                        Text(
                            text = "${TradeCalculator.formatUsd(finalPnlUsd, true)} (${confirmedOutcome.name})",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (confirmedOutcome == TradeResultStatus.PROFIT) ProfitEmeraldBright else LossCrimsonBright
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Risk / R:R Ratio", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                        Text(
                            text = "${TradeCalculator.formatUsd(previewForSheet.riskUsd, false)}  •  ${TradeCalculator.formatRiskReward(previewForSheet.riskRewardRatio)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = BrightGold
                        )
                    }
                }

                GoldPrimaryButton(
                    text = if (isSaving) "Saving..." else "Save Trade to Journal",
                    enabled = !isSaving,
                    onClick = {
                        val hrs = durationHoursText.toLongOrNull() ?: 0L
                        val mins = durationMinutesText.toLongOrNull() ?: 0L
                        if (mins > 59L) {
                            durationValidationError = "Minutes must be between 0 and 59."
                            return@GoldPrimaryButton
                        }
                        if (hrs == 0L && mins == 0L) {
                            durationValidationError = "Please enter a trade duration greater than 0 minutes."
                            return@GoldPrimaryButton
                        }
                        val totalMins = hrs * 60L + mins
                        val fp = TradeCalculator.computeFingerprint(
                            tradeDate = tradeDateIso,
                            direction = previewForSheet.direction,
                            entryPrice = previewForSheet.entryPrice,
                            exitPrice = previewForSheet.exitPrice,
                            stopLossPrice = previewForSheet.stopLossPrice,
                            lotSize = previewForSheet.lotSize,
                            totalDurationMinutes = totalMins
                        )
                        val tradeToSave = GoldTrade(
                            id = editingTrade?.id.orEmpty(),
                            pair = "XAUUSD",
                            tradeDate = tradeDateIso,
                            tradeMonth = tradeDateIso.take(7),
                            direction = previewForSheet.direction.name,
                            entryPrice = previewForSheet.entryPrice,
                            exitPrice = previewForSheet.exitPrice,
                            stopLossPrice = previewForSheet.stopLossPrice,
                            lotSize = previewForSheet.lotSize,
                            contractSize = previewForSheet.contractSize,
                            priceDifference = previewForSheet.priceDifference,
                            profitLossUsd = finalPnlUsd,
                            riskUsd = previewForSheet.riskUsd,
                            riskRewardRatio = previewForSheet.riskRewardRatio,
                            resultStatus = confirmedOutcome.name,
                            durationHours = hrs,
                            durationMinutes = mins,
                            totalDurationMinutes = totalMins,
                            fingerprint = fp,
                            notes = notesText.trim().takeIf { it.isNotEmpty() }
                        )
                        showConfirmationSheet = false
                        onSaveTrade(tradeToSave, editingTrade?.id)
                        if (editingTrade == null) {
                            entryPriceText = ""
                            exitPriceText = ""
                            stopLossText = ""
                            notesText = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_trade_confirm_button"
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun LiveCalculationPreviewCard(preview: TradeCalculationPreview) {
    val isProfit = preview.calculatedProfitLossUsd >= 0.0
    val accent = if (isProfit) ProfitEmeraldBright else LossCrimsonBright

    GoldGlassCard(
        accentBorderColor = if (isProfit) ProfitEmerald.copy(alpha = 0.5f) else LossCrimson.copy(alpha = 0.5f),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AUTO-CALCULATED METRICS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = BrightGold
            )
            Text(
                text = preview.suggestedOutcome.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Profit / Loss (USD)", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                Text(
                    text = TradeCalculator.formatUsd(preview.calculatedProfitLossUsd, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = accent
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Risk-Reward Ratio", style = MaterialTheme.typography.bodySmall, color = SlateMutedText)
                Text(
                    text = TradeCalculator.formatRiskReward(preview.riskRewardRatio),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = BrightGold
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = DividerNavy)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Price Diff: ${if (preview.priceDifference >= 0) "+" else ""}${String.format("%.2f", preview.priceDifference)} pts",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = IvoryText
            )
            Text(
                text = "Risk: ${TradeCalculator.formatUsd(preview.riskUsd, signed = false)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = SlateMutedText
            )
        }
    }
}

@Composable
private fun DirectionOptionButton(
    label: String,
    subtitle: String,
    selected: Boolean,
    accentColor: Color,
    accentBright: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.22f) else NavySurfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentBright else DividerNavy
        ),
        modifier = modifier.height(64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentBright else SlateMutedText,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) accentBright else IvoryText
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMutedText
                )
            }
        }
    }
}

@Composable
private fun OutcomeToggleCard(
    label: String,
    amountText: String,
    selected: Boolean,
    accentColor: Color,
    accentBright: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.24f) else NavySurfaceElevated,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentBright else DividerNavy
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) accentBright else IvoryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = amountText,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (selected) accentBright else SlateMutedText
            )
        }
    }
}

private fun filterDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !hasDot -> {
                hasDot = true
                sb.append(ch)
            }
        }
    }
    return sb.toString().take(12)
}
