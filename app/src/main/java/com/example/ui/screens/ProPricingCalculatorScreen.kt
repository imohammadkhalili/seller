package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.MarginMode
import com.example.model.PricingInput
import com.example.model.PricingValidationError
import com.example.model.UserPreferences
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import com.example.ui.components.BentoKpiTile
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.GlowingPrimaryPillButton
import com.example.ui.components.MockupDeltaPill
import com.example.ui.components.MockupRadii
import com.example.ui.components.ThousandsSeparatorTransformation
import com.example.ui.theme.LocalHeroGradientColors
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProPricingCalculatorScreen(
    currency: CurrencyUnit,
    defaultInstallmentRatePercent: Double,
    usePersianDigits: Boolean,
    defaultRoundingEnabled: Boolean,
    defaultRoundingMultiple: Long,
    onShareQuote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyLabel = stringResource(currency.labelRes)
    val allowDecimals = currency == CurrencyUnit.USD
    val numberTransformation = remember(usePersianDigits) {
        ThousandsSeparatorTransformation(usePersianDigits)
    }

    var productTitle by remember { mutableStateOf("") }
    var purchasePriceText by remember { mutableStateOf("") }
    var freightPercentText by remember { mutableStateOf("") }
    var extraOverheadPercentText by remember { mutableStateOf("") }

    var isDirectCashMode by remember { mutableStateOf(false) }
    var directCashText by remember { mutableStateOf("") }
    var marginMode by remember { mutableStateOf(MarginMode.MARKUP_PERCENT) }
    var marginText by remember { mutableStateOf("") }

    var isManualInstallmentMode by remember { mutableStateOf(false) }
    var installmentRateText by remember(defaultInstallmentRatePercent) {
        mutableStateOf(
            PricingEngine.formatPercent(defaultInstallmentRatePercent, usePersianDigits = false)
        )
    }
    var manualInstallmentText by remember { mutableStateOf("") }
    var installmentMonths by remember { mutableIntStateOf(6) }
    var customMonthsText by remember { mutableStateOf("6") }
    var downPaymentText by remember { mutableStateOf("") }

    var roundingEnabled by remember(defaultRoundingEnabled) { mutableStateOf(defaultRoundingEnabled) }
    var roundingMultiple by remember(defaultRoundingMultiple) { mutableStateOf(defaultRoundingMultiple) }

    val purchase = remember(purchasePriceText) { PricingEngine.parseAmount(purchasePriceText) }
    val freightPct = remember(freightPercentText) { PricingEngine.parseAmount(freightPercentText) }
    val extraOverheadPct = remember(extraOverheadPercentText) { PricingEngine.parseAmount(extraOverheadPercentText) }
    val combinedFreightPct = freightPct + extraOverheadPct

    val freightCost = purchase * (freightPct / 100.0)
    val extraOverheadCost = purchase * (extraOverheadPct / 100.0)
    val totalUnitCost = purchase + freightCost + extraOverheadCost

    val calcResult = remember(
        purchasePriceText,
        combinedFreightPct,
        marginText,
        marginMode,
        roundingEnabled,
        roundingMultiple
    ) {
        PricingEngine.calculate(
            PricingInput(
                productName = productTitle,
                purchasePriceText = purchasePriceText,
                freightPercentText = combinedFreightPct.toString(),
                marginText = marginText,
                marginMode = marginMode,
                roundingEnabled = roundingEnabled,
                roundingMultiple = roundingMultiple
            )
        )
    }

    val directCashVal = remember(directCashText) { PricingEngine.parseAmount(directCashText) }
    val directAnalysis = remember(totalUnitCost, directCashVal) {
        PricingEngine.analyzeDirectCashPrice(totalUnitCost, directCashVal)
    }
    val effectiveCashPrice = if (isDirectCashMode) directCashVal else calcResult.cashPrice
    val cashMarginAmount = if (isDirectCashMode) directAnalysis.marginAmount else calcResult.marginAmount
    val cashMarkupPct = if (isDirectCashMode) {
        directAnalysis.markupPercentOnCost
    } else {
        calcResult.markupPercentOnCost
    }
    val cashGrossPct = if (isDirectCashMode) {
        directAnalysis.grossMarginPercentOnSale
    } else {
        calcResult.grossMarginPercentOnSale
    }

    val instRateVal = remember(installmentRateText) {
        PricingEngine.parseAmount(installmentRateText).coerceIn(0.0, 200.0)
    }
    val autoInstPrice = remember(effectiveCashPrice, instRateVal, roundingEnabled, roundingMultiple) {
        PricingEngine.roundAmount(
            value = effectiveCashPrice * (1.0 + instRateVal / 100.0),
            enabled = roundingEnabled,
            multiple = roundingMultiple
        )
    }
    val manualInstVal = remember(manualInstallmentText) { PricingEngine.parseAmount(manualInstallmentText) }
    val manualInstAnalysis = remember(effectiveCashPrice, totalUnitCost, manualInstVal) {
        PricingEngine.analyzeManualInstallmentPrice(
            cashPrice = effectiveCashPrice,
            totalCost = totalUnitCost,
            targetInstallmentPrice = manualInstVal
        )
    }
    val effectiveInstallmentPrice = if (isManualInstallmentMode && manualInstVal > 0.0) {
        manualInstVal
    } else {
        autoInstPrice
    }
    val instProfitTotal = effectiveInstallmentPrice - totalUnitCost
    val instMarkupOverCashPct = if (effectiveCashPrice > 0.0) {
        ((effectiveInstallmentPrice - effectiveCashPrice) / effectiveCashPrice) * 100.0
    } else 0.0
    val instMarkupOverCostPct = if (totalUnitCost > 0.0) {
        (instProfitTotal / totalUnitCost) * 100.0
    } else 0.0

    val safeMonths = installmentMonths.coerceIn(1, 60)
    val downPayment = remember(downPaymentText, effectiveInstallmentPrice) {
        PricingEngine.parseAmount(downPaymentText).coerceIn(0.0, effectiveInstallmentPrice)
    }
    val remainingInstallment = (effectiveInstallmentPrice - downPayment).coerceAtLeast(0.0)
    val monthlyInstallment = remainingInstallment / safeMonths.toDouble()

    val fieldShape = RoundedCornerShape(MockupRadii.InputPill)
    val cardRadius = MockupRadii.Card
    val monthPresets = remember { listOf(3, 4, 6, 9, 12, 18, 24) }
    val roundingPresets = remember { listOf(1000L, 5000L, 10000L, 50000L, 100000L) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pro_calculator_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Section 1: Cost Breakdown Card
        item(key = "pro_calc_cost_card") {
            FintechSurfaceCard(
                cornerRadius = cardRadius,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.pro_calc_cost_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = productTitle,
                        onValueChange = { productTitle = it.take(60) },
                        label = { Text(stringResource(R.string.label_product_name)) },
                        placeholder = { Text(stringResource(R.string.pro_calc_product_placeholder)) },
                        leadingIcon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_calc_product_input")
                    )

                    OutlinedTextField(
                        value = purchasePriceText,
                        onValueChange = { raw ->
                            purchasePriceText = PricingEngine.sanitizeNumericInput(raw, allowDecimals)
                        },
                        label = { Text(stringResource(R.string.label_purchase_price)) },
                        placeholder = { Text(stringResource(R.string.placeholder_purchase_price)) },
                        leadingIcon = { Icon(Icons.Outlined.ShoppingBag, contentDescription = null) },
                        trailingIcon = {
                            Text(
                                text = currencyLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                        ),
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_calc_purchase_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = freightPercentText,
                            onValueChange = { raw ->
                                freightPercentText = PricingEngine.sanitizeNumericInput(
                                    raw,
                                    allowDecimal = true,
                                    maxLength = 6
                                )
                            },
                            label = { Text(stringResource(R.string.label_freight_percent)) },
                            placeholder = { Text(stringResource(R.string.placeholder_freight_percent)) },
                            leadingIcon = { Icon(Icons.Outlined.LocalShipping, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pro_calc_freight_input")
                        )

                        OutlinedTextField(
                            value = extraOverheadPercentText,
                            onValueChange = { raw ->
                                extraOverheadPercentText = PricingEngine.sanitizeNumericInput(
                                    raw,
                                    allowDecimal = true,
                                    maxLength = 6
                                )
                            },
                            label = { Text(stringResource(R.string.pro_calc_extra_overhead_label)) },
                            placeholder = { Text(stringResource(R.string.pro_calc_extra_overhead_placeholder)) },
                            leadingIcon = { Icon(Icons.Outlined.Percent, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pro_calc_overhead_input")
                        )
                    }

                    if (totalUnitCost > 0.0 && (freightCost > 0.0 || extraOverheadCost > 0.0)) {
                        Text(
                            text = stringResource(
                                R.string.pro_calc_extra_overhead_equivalent_format,
                                PricingEngine.formatMoney(totalUnitCost, usePersianDigits, allowDecimals),
                                currencyLabel
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Section 2: Cash Pricing Card (Calculator vs Direct Entry)
        item(key = "pro_calc_cash_card") {
            FintechSurfaceCard(
                cornerRadius = cardRadius,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.warehouse_cash_price_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isDirectCashMode,
                            onClick = { isDirectCashMode = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("pro_calc_cash_mode_calculator")
                        ) {
                            Text(
                                text = stringResource(R.string.warehouse_cash_mode_calculator),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = isDirectCashMode,
                            onClick = {
                                if (!isDirectCashMode) {
                                    isDirectCashMode = true
                                    if (directCashText.isBlank() && calcResult.cashPrice > 0.0) {
                                        directCashText = calcResult.cashPrice.toLong().toString()
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("pro_calc_cash_mode_direct")
                        ) {
                            Text(
                                text = stringResource(R.string.warehouse_cash_mode_direct),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isDirectCashMode) {
                        val marginModes = MarginMode.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            marginModes.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = marginMode == mode,
                                    onClick = {
                                        if (marginMode != mode) {
                                            marginMode = mode
                                            marginText = ""
                                        }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(idx, marginModes.size),
                                    modifier = Modifier.testTag("pro_calc_margin_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = stringResource(mode.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val isPct = marginMode != MarginMode.FIXED_AMOUNT
                        val marginLabel = when (marginMode) {
                            MarginMode.FIXED_AMOUNT -> R.string.label_margin_value
                            MarginMode.MARKUP_PERCENT -> R.string.label_margin_percent_markup
                            MarginMode.GROSS_MARGIN_PERCENT -> R.string.label_margin_percent_gross
                        }
                        val isError = calcResult.validationError == PricingValidationError.GROSS_MARGIN_TOO_HIGH

                        OutlinedTextField(
                            value = marginText,
                            onValueChange = { raw ->
                                marginText = PricingEngine.sanitizeNumericInput(
                                    raw = raw,
                                    allowDecimal = isPct || allowDecimals,
                                    maxLength = if (isPct) 6 else 14
                                )
                            },
                            label = { Text(stringResource(marginLabel)) },
                            leadingIcon = { Icon(Icons.Outlined.TrendingUp, contentDescription = null) },
                            trailingIcon = {
                                Text(
                                    text = if (isPct) "٪" else currencyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            isError = isError,
                            supportingText = if (isError) {
                                { Text(stringResource(R.string.error_gross_margin_limit)) }
                            } else null,
                            visualTransformation = if (isPct) VisualTransformation.None else numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (isPct || allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_calc_margin_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = directCashText,
                            onValueChange = { raw ->
                                directCashText = PricingEngine.sanitizeNumericInput(raw, allowDecimals)
                            },
                            label = { Text(stringResource(R.string.warehouse_direct_cash_price_label)) },
                            placeholder = { Text(stringResource(R.string.warehouse_direct_cash_price_placeholder)) },
                            leadingIcon = { Icon(Icons.Outlined.Sell, contentDescription = null) },
                            trailingIcon = {
                                Text(
                                    text = currencyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_calc_direct_cash_input")
                        )
                    }

                    // Rounding Toggle + Step Selection
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pro_calc_rounding_toggle),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = roundingEnabled,
                            onCheckedChange = { roundingEnabled = it },
                            modifier = Modifier.testTag("pro_calc_rounding_switch")
                        )
                    }
                    AnimatedVisibility(visible = roundingEnabled) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            roundingPresets.forEach { step ->
                                FilterChip(
                                    selected = roundingMultiple == step,
                                    onClick = { roundingMultiple = step },
                                    label = {
                                        Text(
                                            text = "${PricingEngine.formatMoney(step.toDouble(), usePersianDigits, false)} $currencyLabel",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Installment Planning Card (Auto Rate vs Manual Installment Price + Custom Months + Down Payment)
        item(key = "pro_calc_installment_card") {
            FintechSurfaceCard(
                cornerRadius = cardRadius,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.warehouse_installment_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    val rateStr = PricingEngine.formatPercent(instRateVal, usePersianDigits)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isManualInstallmentMode,
                            onClick = { isManualInstallmentMode = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("pro_calc_inst_mode_auto")
                        ) {
                            Text(
                                text = stringResource(R.string.warehouse_installment_mode_auto, rateStr),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = isManualInstallmentMode,
                            onClick = {
                                if (!isManualInstallmentMode) {
                                    isManualInstallmentMode = true
                                    if (manualInstallmentText.isBlank() && autoInstPrice > 0.0) {
                                        manualInstallmentText = autoInstPrice.toLong().toString()
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("pro_calc_inst_mode_manual")
                        ) {
                            Text(
                                text = stringResource(R.string.warehouse_installment_mode_manual),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isManualInstallmentMode) {
                        OutlinedTextField(
                            value = installmentRateText,
                            onValueChange = { raw ->
                                installmentRateText = PricingEngine.sanitizeNumericInput(
                                    raw = raw,
                                    allowDecimal = true,
                                    maxLength = 6
                                )
                            },
                            label = { Text(stringResource(R.string.settings_installment_rate_title)) },
                            leadingIcon = { Icon(Icons.Outlined.Percent, contentDescription = null) },
                            trailingIcon = {
                                Text(
                                    text = "٪",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_calc_inst_rate_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = manualInstallmentText,
                            onValueChange = { raw ->
                                manualInstallmentText = PricingEngine.sanitizeNumericInput(raw, allowDecimals)
                            },
                            label = { Text(stringResource(R.string.warehouse_manual_installment_label)) },
                            placeholder = { Text(stringResource(R.string.warehouse_manual_installment_placeholder)) },
                            leadingIcon = { Icon(Icons.Outlined.TrendingUp, contentDescription = null) },
                            trailingIcon = {
                                Text(
                                    text = currencyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_calc_manual_inst_input")
                        )
                    }

                    // Installment Months Presets + Custom Entry
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        monthPresets.forEach { m ->
                            val mFormatted = PricingEngine.formatCount(m, usePersianDigits)
                            FilterChip(
                                selected = installmentMonths == m,
                                onClick = {
                                    installmentMonths = m
                                    customMonthsText = m.toString()
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.label_installments_count_format, mFormatted),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customMonthsText,
                            onValueChange = { raw ->
                                val clean = PricingEngine.sanitizeNumericInput(raw, false, 2)
                                customMonthsText = clean
                                clean.toIntOrNull()?.takeIf { it in 1..60 }?.let {
                                    installmentMonths = it
                                }
                            },
                            label = { Text(stringResource(R.string.pro_calc_custom_months_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .weight(0.42f)
                                .testTag("pro_calc_months_input")
                        )

                        OutlinedTextField(
                            value = downPaymentText,
                            onValueChange = { raw ->
                                downPaymentText = PricingEngine.sanitizeNumericInput(raw, allowDecimals)
                            },
                            label = { Text(stringResource(R.string.label_down_payment)) },
                            placeholder = { Text(stringResource(R.string.placeholder_down_payment)) },
                            leadingIcon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null) },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .weight(0.58f)
                                .testTag("pro_calc_down_payment_input")
                        )
                    }
                }
            }
        }

        // Section 4: Hero Analytical Result Card + Share Button
        if (purchase > 0.0 && effectiveCashPrice > 0.0 && (isDirectCashMode || calcResult.isValid)) {
            item(key = "pro_calc_result_hero") {
                val cashStr = PricingEngine.formatMoney(effectiveCashPrice, usePersianDigits, allowDecimals)
                val costStr = PricingEngine.formatMoney(totalUnitCost, usePersianDigits, allowDecimals)
                val profitSign = if (cashMarginAmount >= 0.0) "+" else "-"
                val cashProfitStr = PricingEngine.formatMoney(abs(cashMarginAmount), usePersianDigits, allowDecimals)
                val markupStr = PricingEngine.formatPercent(cashMarkupPct, usePersianDigits)
                val grossStr = PricingEngine.formatPercent(cashGrossPct, usePersianDigits)
                val instStr = PricingEngine.formatMoney(effectiveInstallmentPrice, usePersianDigits, allowDecimals)
                val instRateDisp = PricingEngine.formatPercent(instMarkupOverCashPct, usePersianDigits)
                val instOverCostDisp = PricingEngine.formatPercent(instMarkupOverCostPct, usePersianDigits)
                val instProfitSign = if (instProfitTotal >= 0.0) "+" else "-"
                val instProfitStr = PricingEngine.formatMoney(abs(instProfitTotal), usePersianDigits, allowDecimals)
                val monthlyStr = PricingEngine.formatMoney(monthlyInstallment, usePersianDigits, allowDecimals)
                val remainingStr = PricingEngine.formatMoney(remainingInstallment, usePersianDigits, allowDecimals)
                val downStr = PricingEngine.formatMoney(downPayment, usePersianDigits, allowDecimals)
                val monthsCountStr = PricingEngine.formatCount(safeMonths, usePersianDigits)

                val hero = LocalHeroGradientColors.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FrostedBentoContainer(
                        cornerRadius = MockupRadii.FeatureCard,
                        warmCornerGlow = true,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_calc_result_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FintechIconTile(
                                        icon = Icons.Rounded.Calculate,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        containerColor = if (hero.isDark) {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        } else {
                                            Color.White.copy(alpha = 0.88f)
                                        },
                                        size = 34.dp,
                                        cornerRadius = MockupRadii.IconTile
                                    )
                                    Text(
                                        text = stringResource(R.string.label_cash_price),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                MockupDeltaPill(
                                    text = "+$markupStr٪ • مارجین $grossStr٪",
                                    cobaltStyle = true
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BentoKpiTile(
                                    title = stringResource(R.string.label_cash_price),
                                    value = "$cashStr $currencyLabel",
                                    subtitle = "$profitSign$cashProfitStr $currencyLabel",
                                    icon = Icons.Rounded.Payments,
                                    highlightedPeach = true,
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                    valueTestTag = "pro_calc_cash_result",
                                    modifier = Modifier.weight(1f)
                                )
                                BentoKpiTile(
                                    title = stringResource(R.string.label_total_cost),
                                    value = "$costStr $currencyLabel",
                                    subtitle = stringResource(R.string.label_net_profit),
                                    icon = Icons.Rounded.TrendingUp,
                                    highlightedPeach = false,
                                    valueColor = if (cashMarginAmount >= 0.0) hero.growthMintInk else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(MockupRadii.Card),
                                color = if (hero.isDark) {
                                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
                                } else {
                                    Color.White.copy(alpha = 0.86f)
                                },
                                border = BorderStroke(1.dp, hero.glassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.label_installment_price)} (+${instRateDisp}٪)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "$instStr $currencyLabel",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.testTag("pro_calc_inst_result")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.label_installments_count_format, monthsCountStr)} • هر قسط $monthlyStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${stringResource(R.string.pro_calc_total_profit_with_inst)}: $instProfitSign$instProfitStr (${instOverCostDisp}٪)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = hero.growthMintInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val titlePart = productTitle.trim().ifBlank { stringResource(R.string.pro_calc_unit_label) }
                    val downLine = if (downPayment > 0.0) {
                        "\nپیش‌پرداخت: $downStr $currencyLabel | مانده: $remainingStr $currencyLabel"
                    } else ""
                    val shareSummary = buildString {
                        append(titlePart).append('\n')
                        append("قیمت نقدی: ").append(cashStr).append(' ').append(currencyLabel).append('\n')
                        append("قیمت اقساطی ($monthsCountStr ماهه): ").append(instStr).append(' ').append(currencyLabel)
                        append(downLine)
                        append("\nمبلغ هر قسط: ").append(monthlyStr).append(' ').append(currencyLabel)
                    }

                    GlowingPrimaryPillButton(
                        text = stringResource(R.string.pro_calc_share_button),
                        icon = Icons.Rounded.Share,
                        onClick = { onShareQuote(shareSummary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_calc_share_button")
                    )
                }
            }
        }
    }
}
