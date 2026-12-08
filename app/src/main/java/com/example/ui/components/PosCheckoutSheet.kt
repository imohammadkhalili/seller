package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Discount
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CartItem
import com.example.model.CurrencyUnit
import com.example.model.Customer
import com.example.model.DiscountMode
import com.example.model.PaymentGateway
import com.example.model.PaymentMethod
import com.example.model.PricingInput
import com.example.model.SaleType
import com.example.model.UserPreferences
import com.example.model.WarehouseItem
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PosCheckoutSheet(
    cartItems: List<CartItem>,
    customers: List<Customer>,
    enabledGateways: List<PaymentGateway>,
    currency: CurrencyUnit,
    installmentEnabled: Boolean,
    installmentRatePercent: Double,
    usePersianDigits: Boolean,
    roundingEnabled: Boolean = false,
    roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    onAddCartItem: (WarehouseItem) -> Unit,
    onDecrementCartItem: (Long) -> Unit,
    onClearCart: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmCheckout: (
        customer: Customer?,
        saleType: SaleType,
        installmentMonths: Int,
        discountMode: DiscountMode,
        discountText: String,
        paymentMethod: PaymentMethod,
        selectedGateway: PaymentGateway?,
        cashPaidText: String,
        nonCashPaidText: String,
        recordNonCashAsDebt: Boolean,
        invoiceNote: String
    ) -> Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nowDateDisplay = remember(usePersianDigits) {
        JalaliCalendar.formatDateForDisplay(JalaliCalendar.today().toIsoLikeString(), usePersianDigits)
    }
    val nowTimeDisplay = remember(usePersianDigits) {
        JalaliCalendar.formatTimeForDisplay(JalaliCalendar.currentTimeHHmm(), usePersianDigits)
    }

    val activeCurrency = cartItems.firstOrNull()?.item?.currency ?: currency
    val curLabel = stringResource(activeCurrency.labelRes)
    val allowDec = activeCurrency == CurrencyUnit.USD
    val numberTransformation = remember(usePersianDigits) {
        ThousandsSeparatorTransformation(usePersianDigits)
    }

    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var customerDropdownExpanded by remember { mutableStateOf(false) }
    var saleType by remember { mutableStateOf(SaleType.CASH) }
    var installmentMonths by remember { mutableIntStateOf(PricingInput.DEFAULT_INSTALLMENT_MONTHS) }

    var discountMode by remember { mutableStateOf(DiscountMode.FIXED_AMOUNT) }
    var discountText by remember { mutableStateOf("") }

    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var selectedGatewayId by remember(enabledGateways) {
        mutableStateOf(enabledGateways.firstOrNull()?.id.orEmpty())
    }
    val selectedGateway = remember(enabledGateways, selectedGatewayId) {
        enabledGateways.firstOrNull { it.id == selectedGatewayId } ?: enabledGateways.firstOrNull()
    }
    var cashPaidText by remember { mutableStateOf("") }
    var nonCashPaidText by remember { mutableStateOf("") }
    var recordNonCashAsDebt by remember { mutableStateOf(false) }
    var invoiceNote by remember { mutableStateOf("") }

    val effectiveSaleType = if (installmentEnabled) saleType else SaleType.CASH
    val grossSubtotal = remember(cartItems, effectiveSaleType, installmentRatePercent, roundingEnabled, roundingMultiple) {
        cartItems.sumOf { cartItem ->
            val unitPrice = if (effectiveSaleType == SaleType.INSTALLMENT) {
                PricingEngine.resolveInstallmentPrice(
                    item = cartItem.item,
                    defaultRatePercent = installmentRatePercent,
                    roundingEnabled = roundingEnabled,
                    roundingMultiple = roundingMultiple
                )
            } else {
                cartItem.item.cashPrice
            }
            unitPrice * cartItem.quantity
        }
    }
    val totalCost = remember(cartItems) {
        cartItems.sumOf { it.item.unitTotalCost * it.quantity }
    }
    val rawDiscount = PricingEngine.parseAmount(discountText)
    val discountAmount = PricingEngine.computeDiscountAmount(grossSubtotal, discountMode, rawDiscount)
    val finalPayable = (grossSubtotal - discountAmount).coerceAtLeast(0.0)

    val effectiveCashPaid = when (paymentMethod) {
        PaymentMethod.CASH -> finalPayable
        PaymentMethod.NON_CASH -> 0.0
        PaymentMethod.SPLIT -> PricingEngine.parseAmount(cashPaidText).coerceIn(0.0, finalPayable)
    }
    val effectiveNonCashPaid = when (paymentMethod) {
        PaymentMethod.CASH -> 0.0
        PaymentMethod.NON_CASH -> finalPayable
        PaymentMethod.SPLIT -> {
            val parsed = PricingEngine.parseAmount(nonCashPaidText)
            if (parsed > 0.0) parsed.coerceIn(0.0, (finalPayable - effectiveCashPaid).coerceAtLeast(0.0))
            else (finalPayable - effectiveCashPaid).coerceAtLeast(0.0)
        }
    }
    val previewDebt = if (recordNonCashAsDebt && selectedCustomer != null) effectiveNonCashPaid else 0.0
    val previewFeePercent = (selectedGateway?.feePercent ?: 0.0).coerceIn(0.0, 100.0)
    val previewGatewayFee = (finalPayable - previewDebt).coerceAtLeast(0.0) * (previewFeePercent / 100.0)
    val netProfit = finalPayable - totalCost - previewGatewayFee

    // Keep split payment fields clamped and balanced whenever finalPayable changes (discount/qty change)
    LaunchedEffect(finalPayable, paymentMethod) {
        if (paymentMethod == PaymentMethod.SPLIT) {
            val curCash = PricingEngine.parseAmount(cashPaidText)
            val clampedCash = curCash.coerceIn(0.0, finalPayable)
            val remNonCash = (finalPayable - clampedCash).coerceAtLeast(0.0)
            if (curCash > finalPayable || (curCash == 0.0 && PricingEngine.parseAmount(nonCashPaidText) == 0.0 && finalPayable > 0.0)) {
                val halfCash = (finalPayable / 2.0).roundToLong()
                val halfNonCash = (finalPayable - halfCash).coerceAtLeast(0.0).roundToLong()
                cashPaidText = if (halfCash > 0L) halfCash.toString() else "0"
                nonCashPaidText = if (halfNonCash > 0L) halfNonCash.toString() else "0"
            } else {
                nonCashPaidText = remNonCash.roundToLong().toString()
            }
        }
    }

    // Never allow orphan customer debt if walk-in customer is chosen
    LaunchedEffect(selectedCustomer) {
        if (selectedCustomer == null && recordNonCashAsDebt) {
            recordNonCashAsDebt = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = com.example.ui.theme.LocalHeroGradientColors.current.sheetScrim,
        shape = RoundedCornerShape(topStart = MockupRadii.SheetTop, topEnd = MockupRadii.SheetTop),
        dragHandle = { MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.pos_cart_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (cartItems.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            onClearCart()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("pos_clear_cart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.pos_clear_cart))
                    }
                }
            }

            // Automatic Shamsi Date & Exact Time
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.quick_tx_auto_datetime_format,
                            nowDateDisplay,
                            nowTimeDisplay
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Cart Line Items
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cartItems.forEachIndexed { idx, cartItem ->
                        val unitPrice = if (effectiveSaleType == SaleType.INSTALLMENT) {
                            PricingEngine.resolveInstallmentPrice(
                                item = cartItem.item,
                                defaultRatePercent = installmentRatePercent,
                                roundingEnabled = roundingEnabled,
                                roundingMultiple = roundingMultiple
                            )
                        } else {
                            cartItem.item.cashPrice
                        }
                        val rowTotal = unitPrice * cartItem.quantity
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cartItem.item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${PricingEngine.formatMoney(rowTotal, usePersianDigits, allowDec)} $curLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onDecrementCartItem(cartItem.item.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.cd_decrease_qty),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = PricingEngine.formatCount(cartItem.quantity, usePersianDigits),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { onAddCartItem(cartItem.item) },
                                    enabled = cartItem.quantity < cartItem.item.stockQuantity,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_increase_qty),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (idx < cartItems.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            // Customer Dropdown Selector
            ExposedDropdownMenuBox(
                expanded = customerDropdownExpanded,
                onExpandedChange = { customerDropdownExpanded = !customerDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCustomer?.name ?: stringResource(R.string.pos_walkin_customer),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.pos_select_customer)) },
                    leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownExpanded) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("pos_customer_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = customerDropdownExpanded,
                    onDismissRequest = { customerDropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.pos_walkin_customer)) },
                        onClick = {
                            selectedCustomer = null
                            customerDropdownExpanded = false
                        }
                    )
                    customers.forEach { cust ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(cust.name, fontWeight = FontWeight.SemiBold)
                                    if (cust.phone.isNotBlank()) {
                                        Text(
                                            text = if (usePersianDigits) PricingEngine.toPersianDigits(cust.phone) else cust.phone,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                selectedCustomer = cust
                                customerDropdownExpanded = false
                            },
                            modifier = Modifier.testTag("pos_customer_item_${cust.id}")
                        )
                    }
                }
            }

            // Cash vs Installment Pricing Mode (when installment feature is enabled in Settings)
            if (installmentEnabled) {
                val saleTypes = listOf(SaleType.CASH, SaleType.INSTALLMENT)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    saleTypes.forEachIndexed { idx, type ->
                        SegmentedButton(
                            selected = saleType == type,
                            onClick = {
                                saleType = type
                                if (type == SaleType.INSTALLMENT && paymentMethod == PaymentMethod.CASH) {
                                    paymentMethod = PaymentMethod.NON_CASH
                                    recordNonCashAsDebt = selectedCustomer != null
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, saleTypes.size),
                            modifier = Modifier.testTag("pos_sale_type_${type.code.lowercase()}")
                        ) {
                            Text(stringResource(type.labelRes))
                        }
                    }
                }

                AnimatedVisibility(visible = saleType == SaleType.INSTALLMENT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PricingInput.ALLOWED_INSTALLMENT_MONTHS.forEach { months ->
                            val mStr = PricingEngine.formatCount(months, usePersianDigits)
                            val perMonth = (effectiveNonCashPaid.takeIf { it > 0.0 } ?: finalPayable) / months
                            FilterChip(
                                selected = installmentMonths == months,
                                onClick = { installmentMonths = months },
                                label = {
                                    Text(
                                        text = "${stringResource(R.string.label_installments_count_format, mStr)} • ${
                                            PricingEngine.formatMoney(perMonth, usePersianDigits, allowDec)
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Discount Section (% or Fixed Amount)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.pos_discount_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_discount_mode_selector")
                ) {
                    DiscountMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = discountMode == mode,
                            onClick = {
                                if (discountMode != mode) {
                                    discountMode = mode
                                    discountText = ""
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, DiscountMode.entries.size),
                            modifier = Modifier.testTag("pos_discount_mode_${mode.name.lowercase()}")
                        ) {
                            Text(stringResource(mode.labelRes))
                        }
                    }
                }

                val isPctDiscount = discountMode == DiscountMode.PERCENT
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { raw ->
                        discountText = PricingEngine.sanitizeNumericInput(
                            raw = raw,
                            allowDecimal = isPctDiscount || allowDec,
                            maxLength = if (isPctDiscount) 5 else 14
                        )
                    },
                    placeholder = {
                        Text(
                            stringResource(
                                if (isPctDiscount) R.string.pos_discount_placeholder_percent
                                else R.string.pos_discount_placeholder_amount
                            )
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Discount, contentDescription = null) },
                    trailingIcon = {
                        Text(
                            text = if (isPctDiscount) "٪" else curLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    visualTransformation = if (isPctDiscount) VisualTransformation.None else numberTransformation,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isPctDiscount || allowDec) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_discount_input")
                )
            }

            // Payment Method Section: Cash / Non-Cash / Split (Exact Cash + Non-Cash amounts)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.pos_payment_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val methods = PaymentMethod.entries
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_payment_method_selector")
                ) {
                    methods.forEachIndexed { idx, method ->
                        SegmentedButton(
                            selected = paymentMethod == method,
                            onClick = {
                                paymentMethod = method
                                if (method == PaymentMethod.SPLIT) {
                                    val halfCash = (finalPayable / 2.0).roundToLong()
                                    val halfNonCash = (finalPayable - halfCash).coerceAtLeast(0.0).roundToLong()
                                    cashPaidText = if (halfCash > 0L) halfCash.toString() else ""
                                    nonCashPaidText = if (halfNonCash > 0L) halfNonCash.toString() else ""
                                } else if (method == PaymentMethod.CASH) {
                                    recordNonCashAsDebt = false
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, methods.size),
                            modifier = Modifier.testTag("pos_payment_${method.code.lowercase()}")
                        ) {
                            Text(
                                text = stringResource(method.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = paymentMethod == PaymentMethod.SPLIT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = cashPaidText,
                            onValueChange = { raw ->
                                val clean = PricingEngine.sanitizeNumericInput(raw, allowDecimal = allowDec)
                                cashPaidText = clean
                                val cVal = PricingEngine.parseAmount(clean).coerceIn(0.0, finalPayable)
                                val rem = (finalPayable - cVal).coerceAtLeast(0.0)
                                nonCashPaidText = if (rem > 0.0) rem.roundToLong().toString() else "0"
                            },
                            label = { Text(stringResource(R.string.pos_cash_paid_label)) },
                            leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null) },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (allowDec) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pos_cash_paid_input")
                        )

                        OutlinedTextField(
                            value = nonCashPaidText,
                            onValueChange = { raw ->
                                val clean = PricingEngine.sanitizeNumericInput(raw, allowDecimal = allowDec)
                                nonCashPaidText = clean
                                val ncVal = PricingEngine.parseAmount(clean).coerceIn(0.0, finalPayable)
                                val remCash = (finalPayable - ncVal).coerceAtLeast(0.0)
                                cashPaidText = if (remCash > 0.0) remCash.roundToLong().toString() else "0"
                            },
                            label = { Text(stringResource(R.string.pos_non_cash_paid_label)) },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (allowDec) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pos_non_cash_paid_input")
                        )
                    }
                }

                // Debt Toggle for Non-Cash portion
                AnimatedVisibility(visible = paymentMethod != PaymentMethod.CASH) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.pos_non_cash_as_debt_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (selectedCustomer == null) {
                                        stringResource(R.string.pos_debt_requires_customer)
                                    } else {
                                        stringResource(R.string.pos_non_cash_as_debt_subtitle)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedCustomer == null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Switch(
                                checked = recordNonCashAsDebt && selectedCustomer != null,
                                enabled = selectedCustomer != null,
                                onCheckedChange = { recordNonCashAsDebt = it },
                                modifier = Modifier.testTag("pos_non_cash_debt_switch")
                            )
                        }
                    }
                }
            }

            // Payment Gateway / Channel Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.pos_gateway_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (enabledGateways.isEmpty()) {
                    Text(
                        text = stringResource(R.string.pos_gateway_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pos_gateway_selector")
                    ) {
                        enabledGateways.forEach { gw ->
                            val isSelected = selectedGateway?.id == gw.id
                            val chipLabel = if (gw.feePercent > 0.0) {
                                "${gw.name} (${PricingEngine.formatPercent(gw.feePercent, usePersianDigits)}٪)"
                            } else {
                                gw.name
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedGatewayId = gw.id },
                                label = {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("pos_gateway_chip_${gw.id}")
                            )
                        }
                    }
                }
            }

            // Optional Invoice Note
            OutlinedTextField(
                value = invoiceNote,
                onValueChange = { invoiceNote = it.take(80) },
                label = { Text(stringResource(R.string.label_customer_note)) },
                placeholder = { Text(stringResource(R.string.placeholder_customer_note)) },
                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pos_invoice_note_input")
            )

            // Final Summary Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryRow(
                        label = stringResource(R.string.pos_subtotal_label),
                        value = "${PricingEngine.formatMoney(grossSubtotal, usePersianDigits, allowDec)} $curLabel"
                    )
                    if (discountAmount > 0.0) {
                        SummaryRow(
                            label = stringResource(R.string.pos_discount_row_label),
                            value = "-${PricingEngine.formatMoney(discountAmount, usePersianDigits, allowDec)} $curLabel",
                            highlight = true
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pos_payable_total_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${PricingEngine.formatMoney(finalPayable, usePersianDigits, allowDec)} $curLabel",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("pos_final_payable_value")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stringResource(R.string.pos_cash_paid_label)}: ${
                                PricingEngine.formatMoney(effectiveCashPaid, usePersianDigits, allowDec)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${stringResource(R.string.pos_non_cash_paid_label)}: ${
                                PricingEngine.formatMoney(effectiveNonCashPaid, usePersianDigits, allowDec)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (previewGatewayFee > 0.0 && selectedGateway != null) {
                        SummaryRow(
                            label = stringResource(
                                R.string.pos_gateway_fee_preview_format,
                                selectedGateway.name,
                                PricingEngine.formatPercent(previewFeePercent, usePersianDigits)
                            ),
                            value = "-${PricingEngine.formatMoney(previewGatewayFee, usePersianDigits, allowDec)} $curLabel",
                            highlight = true,
                            isError = true
                        )
                    }
                    SummaryRow(
                        label = stringResource(R.string.label_invoice_profit),
                        value = "${if (netProfit >= 0.0) "+" else ""}${PricingEngine.formatMoney(netProfit, usePersianDigits, allowDec)} $curLabel",
                        highlight = true,
                        isError = netProfit < 0.0
                    )
                }
            }

            Button(
                onClick = {
                    val ok = onConfirmCheckout(
                        selectedCustomer,
                        effectiveSaleType,
                        installmentMonths,
                        discountMode,
                        discountText,
                        paymentMethod,
                        selectedGateway,
                        cashPaidText,
                        nonCashPaidText,
                        recordNonCashAsDebt,
                        invoiceNote
                    )
                    if (ok) onDismiss()
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("pos_confirm_checkout_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pos_confirm_sale_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    isError: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight || isError) FontWeight.Bold else FontWeight.SemiBold,
            color = when {
                isError -> MaterialTheme.colorScheme.error
                highlight -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
