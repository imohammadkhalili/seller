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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.model.PurchaseInvoice
import com.example.model.PurchaseInvoiceLine
import com.example.model.PurchasePaymentType
import com.example.model.Supplier
import com.example.model.WarehouseItem
import com.example.ui.components.BentoKpiTile
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.MockupDeltaPill
import com.example.ui.components.MockupRadii
import com.example.ui.components.PurchaseInvoiceEditorSheet
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.MockupPastelPink
import com.example.ui.theme.MockupPastelYellow
import com.example.ui.theme.MockupPeriwinkleSoft
import androidx.compose.material.icons.rounded.Payments

@Composable
fun PurchaseInvoicesScreen(
    invoices: List<PurchaseInvoice>,
    warehouseItems: List<WarehouseItem>,
    suppliers: List<Supplier>,
    currency: CurrencyUnit,
    usePersianDigits: Boolean,
    onRecordPurchaseInvoice: (
        selectedSupplier: Supplier?,
        supplierNameText: String,
        purchaseDate: String,
        paymentType: PurchasePaymentType,
        creditDurationDaysText: String,
        dueDate: String,
        note: String,
        lines: List<PurchaseInvoiceLine>,
        updateExistingPurchasePrices: Boolean
    ) -> Boolean,
    onSetSettled: (Long, Boolean) -> Unit,
    onDeleteInvoice: (PurchaseInvoice) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PurchaseInvoice?>(null) }

    val todayIso = remember { JalaliCalendar.today().toIsoLikeString() }

    val filteredInvoices = remember(invoices, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) invoices
        else invoices.filter { inv ->
            inv.invoiceNumber.contains(q, ignoreCase = true) ||
                inv.supplierName.contains(q, ignoreCase = true) ||
                inv.purchaseDate.contains(q, ignoreCase = true) ||
                inv.items.any { it.productName.contains(q, ignoreCase = true) }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (invoices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("purchase_invoices_empty_state"),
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
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.purchase_invoices_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.purchase_invoices_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("purchase_invoices_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 172.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item(key = "purchase_summary") {
                    PurchaseInvoicesSummaryCard(
                        invoices = invoices,
                        defaultCurrency = currency,
                        usePersianDigits = usePersianDigits,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    )
                }

                item(key = "purchase_search") {
                    val hero = LocalHeroGradientColors.current
                    val fieldFill = if (hero.isDark) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.purchase_invoices_search_hint)) },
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
                            .testTag("purchase_invoices_search_input")
                    )
                }

                if (filteredInvoices.isEmpty()) {
                    item(key = "purchase_no_match") {
                        FintechSurfaceCard(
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
                                TextButton(onClick = { searchQuery = "" }) {
                                    Text(stringResource(R.string.action_clear_filters))
                                }
                            }
                        }
                    }
                } else {
                    items(items = filteredInvoices, key = { "pinv_${it.id}" }) { inv ->
                        PurchaseInvoiceCompactCard(
                            invoice = inv,
                            todayIso = todayIso,
                            usePersianDigits = usePersianDigits,
                            onSettle = { onSetSettled(inv.id, true) },
                            onDelete = { pendingDelete = inv },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }
                }
            }
        }

        com.example.ui.components.GlowingSquircleFab(
            onClick = { showCreateSheet = true },
            icon = Icons.Rounded.Add,
            label = stringResource(R.string.purchase_invoices_add_button),
            contentDescription = stringResource(R.string.purchase_invoices_add_button),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .testTag("purchase_invoices_add_fab")
        )
    }

    if (showCreateSheet) {
        PurchaseInvoiceEditorSheet(
            warehouseItems = warehouseItems,
            suppliers = suppliers,
            currency = currency,
            usePersianDigits = usePersianDigits,
            onDismiss = { showCreateSheet = false },
            onSaveInvoice = onRecordPurchaseInvoice
        )
    }

    pendingDelete?.let { inv ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.confirm_delete_purchase_invoice_body,
                        inv.invoiceNumber.ifBlank { inv.supplierName.ifBlank { "#${inv.id}" } }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteInvoice(inv)
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PurchaseInvoicesSummaryCard(
    invoices: List<PurchaseInvoice>,
    defaultCurrency: CurrencyUnit,
    usePersianDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val activeCurrency = invoices.firstOrNull { it.currency == defaultCurrency }?.currency
        ?: invoices.firstOrNull()?.currency
        ?: defaultCurrency
    val sameCur = invoices.filter { it.currency == activeCurrency }
    val curLabel = stringResource(activeCurrency.labelRes)
    val allowDec = activeCurrency == CurrencyUnit.USD
    val countStr = PricingEngine.formatCount(invoices.size, usePersianDigits)
    val totalAmount = sameCur.sumOf { it.totalAmount }
    val openCredit = sameCur.sumOf { it.openCreditAmount }

    val totalStr = "${PricingEngine.formatMoney(totalAmount, usePersianDigits, allowDec)} $curLabel"
    val creditStr = "${PricingEngine.formatMoney(openCredit, usePersianDigits, allowDec)} $curLabel"

    FrostedBentoContainer(
        modifier = modifier.testTag("purchase_invoices_summary_card"),
        cornerRadius = MockupRadii.FeatureCard,
        warmCornerGlow = true,
        contentPadding = PaddingValues(14.dp)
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
                        icon = Icons.Rounded.ReceiptLong,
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
                        text = stringResource(R.string.purchase_invoices_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                MockupDeltaPill(
                    text = stringResource(R.string.purchase_invoices_count_format, countStr),
                    cobaltStyle = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoKpiTile(
                    title = stringResource(R.string.purchase_invoices_total_amount),
                    value = totalStr,
                    subtitle = stringResource(R.string.purchase_invoices_count_format, countStr),
                    icon = Icons.Rounded.ReceiptLong,
                    highlightedPeach = true,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                BentoKpiTile(
                    title = stringResource(R.string.purchase_invoices_open_credit),
                    value = creditStr,
                    subtitle = if (openCredit > 0.0) stringResource(R.string.purchase_type_credit) else stringResource(R.string.purchase_settled_badge),
                    icon = Icons.Rounded.Payments,
                    highlightedPeach = false,
                    valueColor = if (openCredit > 0.0) MaterialTheme.colorScheme.error else hero.growthMintInk,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PurchaseInvoiceCompactCard(
    invoice: PurchaseInvoice,
    todayIso: String,
    usePersianDigits: Boolean,
    onSettle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(invoice.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "purchase_inv_chevron"
    )
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(invoice.currency.labelRes)
    val allowDec = invoice.currency == CurrencyUnit.USD
    val dateStr = JalaliCalendar.formatDateForDisplay(invoice.purchaseDate, usePersianDigits)
    val totalStr = PricingEngine.formatMoney(invoice.totalAmount, usePersianDigits, allowDec)
    val isOpenCredit = invoice.paymentType == PurchasePaymentType.CREDIT && !invoice.isSettled
    val isOverdue = isOpenCredit && invoice.dueDate.isNotBlank() &&
        JalaliCalendar.normalizeDateString(invoice.dueDate) <= todayIso

    val tileBg = when {
        hero.isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
        isOverdue -> MockupPastelPink
        isOpenCredit -> MockupPastelYellow
        else -> MockupPeriwinkleSoft
    }
    val tileInk = if (hero.isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF1F2430)

    FintechSurfaceCard(
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("purchase_invoice_card_${invoice.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact collapsed header: Icon Squircle + Supplier/Invoice + Total Amount + Expand Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FintechIconTile(
                        icon = Icons.Rounded.ReceiptLong,
                        tint = tileInk,
                        containerColor = tileBg,
                        size = 40.dp,
                        cornerRadius = MockupRadii.IconTile
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = invoice.supplierName.ifBlank { invoice.invoiceNumber.ifBlank { "فاکتور خرید" } },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$dateStr • ${
                                stringResource(
                                    R.string.purchase_lines_count_format,
                                    PricingEngine.formatCount(invoice.items.size, usePersianDigits),
                                    PricingEngine.formatCount(invoice.totalUnits, usePersianDigits)
                                )
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$totalStr $curLabel",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(R.string.cd_expand_details),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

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
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = invoice.invoiceNumber.ifBlank { "#${invoice.id}" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val statusText = when {
                            invoice.paymentType == PurchasePaymentType.CASH -> stringResource(R.string.purchase_type_cash)
                            invoice.isSettled -> stringResource(R.string.purchase_settled_badge)
                            isOverdue -> stringResource(
                                R.string.warehouse_badge_credit_overdue_format,
                                JalaliCalendar.formatDateForDisplay(invoice.dueDate, usePersianDigits)
                            )
                            else -> stringResource(
                                R.string.warehouse_badge_credit_due_format,
                                JalaliCalendar.formatDateForDisplay(invoice.dueDate.ifBlank { invoice.purchaseDate }, usePersianDigits)
                            )
                        }
                        StatusPillBadge(
                            text = statusText,
                            backgroundColor = if (isOverdue) {
                                MaterialTheme.colorScheme.errorContainer
                            } else if (isOpenCredit) {
                                hero.shade2BadgeBg
                            } else {
                                hero.mintBadgeBg
                            },
                            contentColor = if (isOverdue) {
                                MaterialTheme.colorScheme.error
                            } else if (isOpenCredit) {
                                hero.shade2BadgeInk
                            } else {
                                hero.mintBadgeInk
                            }
                        )
                    }

                    // Line items breakdown
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            invoice.items.forEach { line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${line.productName} × ${PricingEngine.formatCount(line.quantity, usePersianDigits)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${PricingEngine.formatMoney(line.lineTotal, usePersianDigits, allowDec)} $curLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (invoice.note.isNotBlank()) {
                        Text(
                            text = invoice.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isOpenCredit) {
                            FilledTonalButton(
                                onClick = onSettle,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("purchase_settle_${invoice.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.purchase_settle_invoice_btn))
                            }
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(if (isOpenCredit) 0.7f else 1f)
                                .minimumInteractiveComponentSize()
                                .testTag("purchase_delete_${invoice.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.cd_delete_item),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
