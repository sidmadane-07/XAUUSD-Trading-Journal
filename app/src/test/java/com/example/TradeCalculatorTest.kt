package com.example

import com.example.model.CalculationValidationResult
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeResultStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TradeCalculatorTest {

    @Test
    fun buyProfitTrade_calculatesExactUsdAndRiskReward() {
        val result = TradeCalculator.validateAndCalculate(
            direction = TradeDirection.BUY,
            entryPriceText = "2650.50",
            exitPriceText = "2680.50",
            stopLossText = "2640.50",
            lotSizeText = "0.50",
            contractSizeOz = 100.0
        )
        assertTrue(result is CalculationValidationResult.Valid)
        val preview = (result as CalculationValidationResult.Valid).preview
        assertEquals(30.0, preview.priceDifference, 0.001)
        assertEquals(1500.0, preview.calculatedProfitLossUsd, 0.01)
        assertEquals(500.0, preview.riskUsd, 0.01)
        assertEquals(3.0, preview.riskRewardRatio, 0.01)
        assertEquals(TradeResultStatus.PROFIT, preview.suggestedOutcome)
        assertEquals("1:3", TradeCalculator.formatRiskReward(preview.riskRewardRatio))
    }

    @Test
    fun sellProfitTrade_withCustomContractSize_calculatesAccurately() {
        val result = TradeCalculator.validateAndCalculate(
            direction = TradeDirection.SELL,
            entryPriceText = "2670.00",
            exitPriceText = "2650.00",
            stopLossText = "2680.00",
            lotSizeText = "1.00",
            contractSizeOz = 10.0
        )
        assertTrue(result is CalculationValidationResult.Valid)
        val preview = (result as CalculationValidationResult.Valid).preview
        assertEquals(20.0, preview.priceDifference, 0.001)
        assertEquals(200.0, preview.calculatedProfitLossUsd, 0.01)
        assertEquals(100.0, preview.riskUsd, 0.01)
        assertEquals(2.0, preview.riskRewardRatio, 0.01)
        assertEquals("1:2", TradeCalculator.formatRiskReward(preview.riskRewardRatio))
    }

    @Test
    fun invalidStopLossDirection_isRejected() {
        val badBuy = TradeCalculator.validateAndCalculate(
            direction = TradeDirection.BUY,
            entryPriceText = "2650.00",
            exitPriceText = "2670.00",
            stopLossText = "2655.00",
            lotSizeText = "0.10",
            contractSizeOz = 100.0
        )
        assertTrue(badBuy is CalculationValidationResult.Invalid)

        val badSell = TradeCalculator.validateAndCalculate(
            direction = TradeDirection.SELL,
            entryPriceText = "2650.00",
            exitPriceText = "2630.00",
            stopLossText = "2645.00",
            lotSizeText = "0.10",
            contractSizeOz = 100.0
        )
        assertTrue(badSell is CalculationValidationResult.Invalid)
    }
}
