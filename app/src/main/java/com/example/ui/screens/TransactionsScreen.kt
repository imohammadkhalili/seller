package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.InvoiceTransactionGroup
import com.example.model.PaymentGateway
import com.example.model.SaleRecord
import com.example.model.SaleType
import com.example.ui.components.DiagonalHatchedCard
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.MockupRadii
import com.example.ui.components.MockupSegmentedTabStrip
import com.example.ui.components.RadioDotCapsuleChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.MockupPastelApricot
import com.example.ui.theme.MockupPastelPink
import com.example.ui.theme.MockupPastelYellow
import com.example.ui.theme.MockupPeriwinkleSoft

private enum class SaleTypeFilter {
    ALL, CASH, INSTALLMENT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    sales: List<SaleRecord>,
    paymentGateways: List<PaymentGateway>,
    usePersianDigits: Boolean,
    onExportInvoicePdf: (InvoiceTransactionGroup) -> Unit,
    onShareInvoice: (InvoiceTransactionGroup) -> Unit,
    onDeleteInvoice: (InvoiceTransactionGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    if (sales.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp)
                .testTag("transactions_empty_state"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 380.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.transactions_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.transactions_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var startDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var endDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }
    var activeSaleTypeFilter by remember { mutableStateOf(SaleTypeFilter.ALL) }
    var selectedGatewayName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteGroup by remember { mutableStateOf<InvoiceTransactionGroup?>(null) }

    // Group every invoice into ONE single transaction with a transaction number & line items
    val invoiceGroups = remember(sales) {
        PricingEngine.groupSalesByInvoice(sales)
    }

    val availableGatewayNames = remember(paymentGateways, sales) {
        val fromPrefs = paymentGateways.filter { it.isEnabled }.map { it.name.trim() }.filter { it.isNotEmpty() }
        val fromSales = sales.map { it.paymentGatewayName.trim() }.filter { it.isNotEmpty() }
        (fromPrefs + fromSales).distinct()
    }

    val filteredGroups = remember(
        invoiceGroups,
        searchQuery,
        startDateIso,
        endDateIso,
        activeSaleTypeFilter,
        selectedGatewayName
    ) {
        invoiceGroups.filter { group ->
            val normDate = JalaliCalendar.normalizeDateString(group.saleDate)
            val matchesStart = startDateIso == null || normDate >= startDateIso!!
            val matchesEnd = endDateIso == null || normDate <= endDateIso!!
            val matchesSaleType = when (activeSaleTypeFilter) {
                SaleTypeFilter.ALL -> true
                SaleTypeFilter.CASH -> group.saleType == SaleType.CASH
                SaleTypeFilter.INSTALLMENT -> group.saleType == SaleType.INSTALLMENT
            }
            val matchesGateway = selectedGatewayName == null ||
                group.paymentGatewayName.trim().equals(selectedGatewayName, ignoreCase = true)

            val q = searchQuery.trim()
            val normQ = PricingEngine.normalizeDigits(q)
            val matchesSearch = q.isEmpty() ||
                group.transactionNumber.contains(normQ, ignoreCase = true) ||
                group.customerName.contains(q, ignoreCase = true) ||
                group.paymentGatewayName.contains(q, ignoreCase = true) ||
                group.customerNote.contains(q, ignoreCase = true) ||
                group.saleDate.contains(normQ) ||
                group.saleTime.contains(normQ) ||
                group.items.any { it.productName.contains(q, ignoreCase = true) }

            matchesStart && matchesEnd && matchesSaleType && matchesGateway && matchesSearch
        }
    }

    val hasAnyFilter = searchQuery.isNotBlank() ||
        startDateIso != null ||
        endDateIso != null ||
        activeSaleTypeFilter != SaleTypeFilter.ALL ||
        selectedGatewayName != null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Search Bar
        item(key = "transactions_search") {
            val hero = LocalHeroGradientColors.current
            val fieldFill = if (hero.isDark) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            } else {
                Color.White.copy(alpha = 0.86f)
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.transactions_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_reset),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = fieldFill,
                    unfocusedContainerColor = fieldFill,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = hero.glassBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("transactions_search_input")
            )
        }

        // 2. Date Range Filter (از تاریخ تا تاریخ)
        item(key = "transactions_date_filter") {
            val isDateFiltered = startDateIso != null || endDateIso != null
            val fromText = startDateIso?.let { JalaliCalendar.formatDateForDisplay(it, usePersianDigits) }
                ?: stringResource(R.string.sales_filter_all)
            val toText = endDateIso?.let { JalaliCalendar.formatDateForDisplay(it, usePersianDigits) }
                ?: stringResource(R.string.sales_filter_all)

            FrostedBentoContainer(
                cornerRadius = MockupRadii.FeatureCard,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("transactions_date_range_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(R.string.dashboard_from_to_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isDateFiltered) {
                            TextButton(
                                onClick = {
                                    startDateIso = null
                                    endDateIso = null
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("transactions_date_clear")
                            ) {
                                Text(
                                    text = stringResource(R.string.transactions_filter_date_clear),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TransactionDateBox(
                            label = stringResource(R.string.dashboard_from_date_label),
                            value = fromText,
                            highlighted = startDateIso != null,
                            onClick = { pickingStartDate = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("transactions_date_from")
                        )
                        TransactionDateBox(
                            label = stringResource(R.string.dashboard_to_date_label),
                            value = toText,
                            highlighted = endDateIso != null,
                            onClick = { pickingEndDate = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("transactions_date_to")
                        )
                    }
                }
            }
        }

        // 3. Cash & Installment Filter (Segmented Capsule Strip matching Screen 3)
        item(key = "transactions_sale_type_filter") {
            val filters = listOf(
                SaleTypeFilter.ALL to stringResource(R.string.sales_filter_all),
                SaleTypeFilter.CASH to stringResource(R.string.sales_filter_cash),
                SaleTypeFilter.INSTALLMENT to stringResource(R.string.sales_filter_installment)
            )
            MockupSegmentedTabStrip(
                items = filters,
                selectedItem = activeSaleTypeFilter,
                onSelect = { activeSaleTypeFilter = it },
                obsidianSelected = true,
                itemTagPrefix = "transactions_filter",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            )
        }

        // 4. Payment Gateways Filter
        if (availableGatewayNames.isNotEmpty()) {
            item(key = "transactions_gateway_filter") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("transactions_gateway_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "gw_all") {
                        RadioDotCapsuleChip(
                            label = stringResource(R.string.transactions_filter_gateway_all),
                            selected = selectedGatewayName == null,
                            onClick = { selectedGatewayName = null },
                            modifier = Modifier.testTag("transactions_gateway_filter_all")
                        )
                    }

                    items(items = availableGatewayNames, key = { "gw_$it" }) { gatewayName ->
                        val selected = selectedGatewayName == gatewayName
                        RadioDotCapsuleChip(
                            label = gatewayName,
                            selected = selected,
                            onClick = {
                                selectedGatewayName = if (selected) null else gatewayName
                            },
                            modifier = Modifier.testTag("transactions_gateway_filter_$gatewayName")
                        )
                    }
                }
            }
        }

        // 5. Invoice-Level Transaction Cards (1 Invoice = 1 Transaction with Transaction Number + Expandable Items)
        if (filteredGroups.isEmpty()) {
            item(key = "transactions_empty_filter") {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.Card,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.empty_filter_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.empty_filter_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (hasAnyFilter) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    startDateIso = null
                                    endDateIso = null
                                    activeSaleTypeFilter = SaleTypeFilter.ALL
                                    selectedGatewayName = null
                                }
                            ) {
                                Text(stringResource(R.string.action_clear_filters))
                            }
                        }
                    }
                }
            }
        } else {
            items(items = filteredGroups, key = { it.groupKey }) { group ->
                InvoiceTransactionCard(
                    group = group,
                    usePersianDigits = usePersianDigits,
                    onExportPdf = { onExportInvoicePdf(group) },
                    onShare = { onShareInvoice(group) },
                    onDelete = { pendingDeleteGroup = group },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                )
            }
        }
    }

    if (pickingStartDate) {
        JalaliDatePickerDialog(
            initialDateIso = startDateIso ?: JalaliCalendar.today().toIsoLikeString(),
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingStartDate = false },
            onDateSelected = { picked ->
                startDateIso = picked
                if (endDateIso != null && picked > endDateIso!!) {
                    endDateIso = picked
                }
            }
        )
    }

    if (pickingEndDate) {
        JalaliDatePickerDialog(
            initialDateIso = endDateIso ?: startDateIso ?: JalaliCalendar.today().toIsoLikeString(),
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingEndDate = false },
            onDateSelected = { picked ->
                endDateIso = picked
                if (startDateIso != null && picked < startDateIso!!) {
                    startDateIso = picked
                }
            }
        )
    }

    pendingDeleteGroup?.let { groupToDelete ->
        val txNumDisplay = if (usePersianDigits) {
            PricingEngine.toPersianDigits(groupToDelete.transactionNumber)
        } else {
            groupToDelete.transactionNumber
        }
        AlertDialog(
            onDismissRequest = { pendingDeleteGroup = null },
            title = { Text(stringResource(R.string.confirm_delete_title), fontWeight = FontWeight.Bold) },
            text = {
                Text(stringResource(R.string.confirm_delete_invoice_tx_body, txNumDisplay))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInvoice(groupToDelete)
                        pendingDeleteGroup = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteGroup = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TransactionDateBox(
    label: String,
    value: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MockupRadii.InputPill),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (highlighted) 1.3.dp else 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FintechIconTile(
                icon = Icons.Rounded.CalendarMonth,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                size = 30.dp,
                cornerRadius = 10.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InvoiceTransactionCard(
    group: InvoiceTransactionGroup,
    usePersianDigits: Boolean,
    onExportPdf: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val currencyLabel = stringResource(group.currency.labelRes)
    val allowDecimals = group.currency == CurrencyUnit.USD
    val totalStr = PricingEngine.formatMoney(group.totalSalePrice, usePersianDigits, allowDecimals)
    val costStr = PricingEngine.formatMoney(group.totalCost, usePersianDigits, allowDecimals)
    val profitStr = PricingEngine.formatMoney(group.totalProfit, usePersianDigits, allowDecimals)
    val itemCountStr = PricingEngine.formatCount(group.itemCount, usePersianDigits)
    val totalQtyStr = PricingEngine.formatCount(group.totalQuantity, usePersianDigits)
    val dateStr = JalaliCalendar.formatDateForDisplay(group.saleDate, usePersianDigits)
    val timeStr = JalaliCalendar.formatTimeForDisplay(group.saleTime, usePersianDigits)
    val txNumberDisplay = if (usePersianDigits) {
        PricingEngine.toPersianDigits(group.transactionNumber)
    } else {
        group.transactionNumber
    }
    val isInstallment = group.saleType == SaleType.INSTALLMENT

    var expanded by rememberSaveable(group.groupKey) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "transaction_card_chevron"
    )

    FintechSurfaceCard(
        modifier = modifier.testTag("transaction_record_card_${group.groupKey}"),
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Collapsed Header: Transaction Number + Item Count + Total Amount + Details Expand Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 15.dp, vertical = 13.dp)
                    .testTag("transaction_record_header_${group.groupKey}"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pastelBg = if (hero.isDark) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    when ((group.groupKey.hashCode() and 0x7fffffff) % 4) {
                        0 -> MockupPastelYellow
                        1 -> MockupPastelPink
                        2 -> MockupPastelApricot
                        else -> MockupPeriwinkleSoft
                    }
                }
                val pastelTint = if (hero.isDark) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF1A1C22)
                FintechIconTile(
                    icon = Icons.Rounded.Receipt,
                    tint = pastelTint,
                    containerColor = pastelBg,
                    size = 40.dp,
                    cornerRadius = MockupRadii.IconTile
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.tx_number_label, txNumberDisplay),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("transaction_number_${group.groupKey}")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPillBadge(
                            text = stringResource(R.string.tx_items_count_format, itemCountStr),
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val subtitle = group.customerName.ifBlank { "$dateStr • $timeStr" }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "$totalStr $currencyLabel",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tx_details_button),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = stringResource(R.string.cd_expand_details),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }
            }

            // Expanded Invoice Details: Line Items List + Metadata + Actions + Totals
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 15.dp, end = 15.dp, bottom = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Metadata & Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$dateStr • $timeStr",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("transaction_datetime_${group.groupKey}")
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                StatusPillBadge(
                                    text = stringResource(group.saleType.labelRes),
                                    backgroundColor = if (isInstallment) hero.shade2BadgeBg else hero.mintBadgeBg,
                                    contentColor = if (isInstallment) hero.shade2BadgeInk else hero.mintBadgeInk
                                )

                                StatusPillBadge(
                                    text = stringResource(group.paymentMethod.labelRes),
                                    backgroundColor = when {
                                        group.totalDebt > 0.0 -> hero.coralBadgeBg
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    contentColor = when {
                                        group.totalDebt > 0.0 -> hero.coralBadgeInk
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )

                                if (group.paymentGatewayName.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CreditCard,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = group.paymentGatewayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            val displayCustomer = group.customerName.ifBlank { group.customerNote }
                            if (displayCustomer.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = displayCustomer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onExportPdf,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pdf_tx_${group.groupKey}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = stringResource(R.string.cd_export_pdf),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = onShare,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("share_tx_${group.groupKey}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.cd_share_quote),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_tx_${group.groupKey}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Invoice Line Items Box (اقلام فاکتور)
                    Surface(
                        shape = RoundedCornerShape(MockupRadii.InputPill),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transaction_items_list_${group.groupKey}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.tx_invoice_items_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.purchase_lines_count_format, itemCountStr, totalQtyStr),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            group.items.forEachIndexed { idx, item ->
                                val itemName = item.productName.ifBlank { stringResource(R.string.sales_item_unnamed) }
                                val qtyText = PricingEngine.formatCount(item.quantity, usePersianDigits)
                                val unitPriceText = PricingEngine.formatMoney(item.unitFinalSalePrice, usePersianDigits, allowDecimals)
                                val lineTotalText = PricingEngine.formatMoney(item.totalSalePrice, usePersianDigits, allowDecimals)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = itemName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$qtyText × $unitPriceText $currencyLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "$lineTotalText $currencyLabel",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }

                                if (idx < group.items.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                                    )
                                }
                            }
                        }
                    }

                    // Red Gateway Commission Fee Row
                    if (group.totalGatewayFee > 0.0) {
                        val feeAmountStr = PricingEngine.formatMoney(
                            group.totalGatewayFee,
                            usePersianDigits,
                            allowDecimals
                        )
                        val feePctStr = PricingEngine.formatPercent(group.gatewayFeePercent, usePersianDigits)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.tx_gateway_fee_with_pct_format, feePctStr),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "-$feeAmountStr $currencyLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("tx_gateway_fee_${group.groupKey}")
                                )
                            }
                        }
                    }

                    if (group.totalDiscount > 0.0 || group.totalNonCashPaid > 0.0 || group.totalDebt > 0.0) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (group.totalDiscount > 0.0) {
                                Text(
                                    text = "تخفیف: ${PricingEngine.formatMoney(group.totalDiscount, usePersianDigits, allowDecimals)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (group.totalCashPaid > 0.0 && group.totalNonCashPaid > 0.0) {
                                Text(
                                    text = "نقدی: ${PricingEngine.formatMoney(group.totalCashPaid, usePersianDigits, allowDecimals)} • غیرنقدی: ${
                                        PricingEngine.formatMoney(group.totalNonCashPaid, usePersianDigits, allowDecimals)
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (group.totalDebt > 0.0) {
                                Text(
                                    text = "بدهی: ${PricingEngine.formatMoney(group.totalDebt, usePersianDigits, allowDecimals)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.label_invoice_total),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalStr $currencyLabel",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.label_invoice_profit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${if (group.totalProfit >= 0.0) "+" else ""}$profitStr $currencyLabel",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (group.totalProfit < 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${stringResource(R.string.label_total_cost)}: $costStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
