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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.PurchaseInvoice
import com.example.model.PurchasePaymentType
import com.example.model.Supplier
import com.example.model.SupplierStats
import com.example.model.WarehouseItem
import com.example.ui.components.BentoKpiTile
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.MockupDeltaPill
import com.example.ui.components.MockupRadii
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.MockupPastelApricot
import com.example.ui.theme.MockupPastelPink
import com.example.ui.theme.MockupPeriwinkleSoft

@Composable
fun SuppliersScreen(
    suppliers: List<Supplier>,
    purchaseInvoices: List<PurchaseInvoice>,
    warehouseItems: List<WarehouseItem>,
    defaultCurrency: CurrencyUnit,
    usePersianDigits: Boolean,
    onSaveSupplier: (id: Long, name: String, phone: String, address: String, note: String, previousName: String?) -> Boolean,
    onRecordSupplierDebtPayment: (supplierId: Long, amountText: String) -> Boolean,
    onSetPurchaseInvoiceSettled: (Long, Boolean) -> Unit,
    onSetWarehouseSupplierSettled: (Long, Boolean) -> Unit,
    onDeleteSupplier: (id: Long, supplierName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var selectedSupplierKey by remember { mutableStateOf<String?>(null) }
    var pendingDeleteSupplier by remember { mutableStateOf<SupplierStats?>(null) }

    val statsList = remember(suppliers, purchaseInvoices, warehouseItems, defaultCurrency) {
        PricingEngine.buildSupplierStats(
            suppliers = suppliers,
            purchaseInvoices = purchaseInvoices,
            warehouseItems = warehouseItems,
            defaultCurrency = defaultCurrency
        )
    }

    val filteredStats = remember(statsList, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) statsList
        else statsList.filter { s ->
            s.supplier.name.contains(q, ignoreCase = true) ||
                s.supplier.phone.contains(q, ignoreCase = true) ||
                s.supplier.address.contains(q, ignoreCase = true)
        }
    }

    val selectedStats = remember(statsList, selectedSupplierKey) {
        selectedSupplierKey?.let { key ->
            statsList.firstOrNull { "${it.supplier.id}_${it.supplier.name}" == key }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (statsList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("suppliers_empty_state"),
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
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.suppliers_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.suppliers_empty_subtitle),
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
                    .testTag("suppliers_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 172.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item(key = "suppliers_summary") {
                    SuppliersSummaryCard(
                        statsList = statsList,
                        defaultCurrency = defaultCurrency,
                        usePersianDigits = usePersianDigits,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    )
                }

                item(key = "suppliers_search") {
                    val hero = LocalHeroGradientColors.current
                    val fieldFill = if (hero.isDark) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.suppliers_search_hint)) },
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
                            .testTag("suppliers_search_input")
                    )
                }

                if (filteredStats.isEmpty()) {
                    item(key = "suppliers_no_match") {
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
                    items(
                        items = filteredStats,
                        key = { "sup_${it.supplier.id}_${it.supplier.name}" }
                    ) { stats ->
                        SupplierCompactCard(
                            stats = stats,
                            usePersianDigits = usePersianDigits,
                            onOpenDetail = {
                                selectedSupplierKey = "${stats.supplier.id}_${stats.supplier.name}"
                            },
                            onEdit = {
                                editingSupplier = stats.supplier
                                showEditorSheet = true
                            },
                            onDelete = {
                                pendingDeleteSupplier = stats
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }
                }
            }
        }

        com.example.ui.components.GlowingSquircleFab(
            onClick = {
                editingSupplier = null
                showEditorSheet = true
            },
            icon = Icons.Rounded.AddBusiness,
            label = stringResource(R.string.suppliers_add_button),
            contentDescription = stringResource(R.string.suppliers_add_button),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .testTag("suppliers_add_fab")
        )
    }

    if (showEditorSheet) {
        SupplierEditorBottomSheet(
            initialSupplier = editingSupplier,
            onDismiss = { showEditorSheet = false },
            onSave = { name, phone, address, note ->
                val targetId = editingSupplier?.id?.takeIf { it > 0L } ?: 0L
                onSaveSupplier(targetId, name, phone, address, note, editingSupplier?.name)
            }
        )
    }

    if (selectedStats != null) {
        SupplierDetailBottomSheet(
            stats = selectedStats,
            usePersianDigits = usePersianDigits,
            onEdit = {
                editingSupplier = selectedStats.supplier
                selectedSupplierKey = null
                showEditorSheet = true
            },
            onDelete = {
                onDeleteSupplier(selectedStats.supplier.id, selectedStats.supplier.name)
                selectedSupplierKey = null
            },
            onPayDebt = { amountText ->
                onRecordSupplierDebtPayment(selectedStats.supplier.id, amountText)
            },
            onSettleInvoice = { invId -> onSetPurchaseInvoiceSettled(invId, true) },
            onSettleWarehouseItem = { itemId -> onSetWarehouseSupplierSettled(itemId, true) },
            onDismiss = { selectedSupplierKey = null }
        )
    }

    pendingDeleteSupplier?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSupplier = null },
            title = { Text(stringResource(R.string.confirm_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(target.supplier.name) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSupplier(target.supplier.id, target.supplier.name)
                        pendingDeleteSupplier = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSupplier = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SuppliersSummaryCard(
    statsList: List<SupplierStats>,
    defaultCurrency: CurrencyUnit,
    usePersianDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val activeCurrency = statsList.firstOrNull { it.currency == defaultCurrency }?.currency
        ?: statsList.firstOrNull()?.currency
        ?: defaultCurrency
    val sameCurrency = statsList.filter { it.currency == activeCurrency }
    val curLabel = stringResource(activeCurrency.labelRes)
    val allowDec = activeCurrency == CurrencyUnit.USD
    val countStr = PricingEngine.formatCount(statsList.size, usePersianDigits)
    val totalPurchases = sameCurrency.sumOf { it.totalPurchases }
    val totalDebt = sameCurrency.sumOf { it.totalDebt }
    val overdueDebt = sameCurrency.sumOf { it.overdueDebt }

    val purchasesStr = "${PricingEngine.formatMoney(totalPurchases, usePersianDigits, allowDec)} $curLabel"
    val debtStr = "${PricingEngine.formatMoney(totalDebt, usePersianDigits, allowDec)} $curLabel"
    val overdueStr = "${PricingEngine.formatMoney(overdueDebt, usePersianDigits, allowDec)} $curLabel"

    FrostedBentoContainer(
        modifier = modifier.testTag("suppliers_summary_card"),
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
                        icon = Icons.Rounded.LocalShipping,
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
                        text = stringResource(R.string.suppliers_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                MockupDeltaPill(
                    text = stringResource(R.string.suppliers_total_count_format, countStr),
                    cobaltStyle = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoKpiTile(
                    title = stringResource(R.string.suppliers_total_purchases),
                    value = purchasesStr,
                    subtitle = stringResource(R.string.suppliers_total_count_format, countStr),
                    icon = Icons.Rounded.LocalShipping,
                    highlightedPeach = true,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                BentoKpiTile(
                    title = stringResource(R.string.suppliers_total_debt),
                    value = debtStr,
                    subtitle = "${stringResource(R.string.suppliers_overdue_debt)}: $overdueStr",
                    icon = Icons.Rounded.Payments,
                    highlightedPeach = false,
                    valueColor = if (totalDebt > 0.0) MaterialTheme.colorScheme.error else hero.growthMintInk,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SupplierCompactCard(
    stats: SupplierStats,
    usePersianDigits: Boolean,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(stats.supplier.id, stats.supplier.name) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "supplier_chevron"
    )

    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(stats.currency.labelRes)
    val allowDec = stats.currency == CurrencyUnit.USD
    val countStr = PricingEngine.formatCount(stats.purchaseCount, usePersianDigits)
    val hasDebt = stats.totalDebt > 0.0
    val tileBg = when {
        hero.isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
        hasDebt -> MockupPastelPink
        else -> MockupPastelApricot
    }
    val tileInk = if (hero.isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF1F2430)

    FintechSurfaceCard(
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("supplier_card_${stats.supplier.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact collapsed header: Icon Squircle + Supplier Name + Debt/Purchase Pill + Expand Chevron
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
                        icon = Icons.Rounded.LocalShipping,
                        tint = tileInk,
                        containerColor = tileBg,
                        size = 40.dp,
                        cornerRadius = MockupRadii.IconTile
                    )
                    Text(
                        text = stats.supplier.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasDebt) {
                        StatusPillBadge(
                            text = "${PricingEngine.formatMoney(stats.totalDebt, usePersianDigits, allowDec)} $curLabel",
                            backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    } else {
                        StatusPillBadge(
                            text = stringResource(R.string.customer_purchase_count_format, countStr),
                            backgroundColor = hero.growthMintBg,
                            contentColor = hero.growthMintInk
                        )
                    }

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

                    if (stats.supplier.phone.isNotBlank() || stats.supplier.address.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (stats.supplier.phone.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Phone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (usePersianDigits) PricingEngine.toPersianDigits(stats.supplier.phone) else stats.supplier.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (stats.supplier.address.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = stats.supplier.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.suppliers_total_purchases),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${PricingEngine.formatMoney(stats.totalPurchases, usePersianDigits, allowDec)} $curLabel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = stringResource(R.string.suppliers_total_debt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (hasDebt) {
                                    "${PricingEngine.formatMoney(stats.totalDebt, usePersianDigits, allowDec)} $curLabel"
                                } else {
                                    stringResource(R.string.customer_debt_zero)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (hasDebt) MaterialTheme.colorScheme.error else hero.mintBadgeInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onOpenDetail,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("supplier_open_detail_${stats.supplier.id}")
                        ) {
                            Text(
                                text = stringResource(R.string.supplier_open_details_button),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onEdit,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("supplier_card_edit_${stats.supplier.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_item),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("supplier_card_delete_${stats.supplier.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierEditorBottomSheet(
    initialSupplier: Supplier?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, address: String, note: String) -> Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialSupplier) { mutableStateOf(initialSupplier?.name.orEmpty()) }
    var phone by remember(initialSupplier) { mutableStateOf(initialSupplier?.phone.orEmpty()) }
    var address by remember(initialSupplier) { mutableStateOf(initialSupplier?.address.orEmpty()) }
    var note by remember(initialSupplier) { mutableStateOf(initialSupplier?.note.orEmpty()) }
    var showError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = com.example.ui.theme.LocalHeroGradientColors.current.sheetScrim,
        shape = RoundedCornerShape(
            topStart = com.example.ui.components.MockupRadii.SheetTop,
            topEnd = com.example.ui.components.MockupRadii.SheetTop
        ),
        dragHandle = { com.example.ui.components.MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(
                    if (initialSupplier != null && initialSupplier.id > 0L) R.string.suppliers_edit_title
                    else R.string.suppliers_add_button
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showError = false
                },
                label = { Text(stringResource(R.string.suppliers_label_name)) },
                isError = showError,
                supportingText = if (showError) {
                    { Text(stringResource(R.string.suppliers_error_name)) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supplier_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(stringResource(R.string.suppliers_label_phone)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supplier_phone_input")
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(stringResource(R.string.suppliers_label_address)) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supplier_address_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.suppliers_label_note)) },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supplier_note_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    if (onSave(name, phone, address, note)) {
                        onDismiss()
                    } else {
                        showError = true
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("supplier_save_button")
            ) {
                Text(
                    text = stringResource(R.string.suppliers_save_button),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierDetailBottomSheet(
    stats: SupplierStats,
    usePersianDigits: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPayDebt: (String) -> Boolean,
    onSettleInvoice: (Long) -> Unit,
    onSettleWarehouseItem: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var debtPayText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val curLabel = stringResource(stats.currency.labelRes)
    val allowDec = stats.currency == CurrencyUnit.USD

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = com.example.ui.theme.LocalHeroGradientColors.current.sheetScrim,
        shape = RoundedCornerShape(
            topStart = com.example.ui.components.MockupRadii.SheetTop,
            topEnd = com.example.ui.components.MockupRadii.SheetTop
        ),
        dragHandle = { com.example.ui.components.MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stats.supplier.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (stats.supplier.phone.isNotBlank()) {
                        Text(
                            text = if (usePersianDigits) PricingEngine.toPersianDigits(stats.supplier.phone) else stats.supplier.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (stats.supplier.address.isNotBlank()) {
                        Text(
                            text = stats.supplier.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("supplier_edit_btn")) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("supplier_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (stats.isVirtual) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.supplier_save_profile_first))
                }
            }

            // Debt payment card (for saved suppliers with open debt)
            if (!stats.isVirtual && stats.totalDebt > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.40f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.suppliers_total_debt),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "${PricingEngine.formatMoney(stats.totalDebt, usePersianDigits, allowDec)} $curLabel",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = debtPayText,
                                onValueChange = { debtPayText = it },
                                placeholder = { Text(stringResource(R.string.supplier_settle_debt_hint)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("supplier_debt_payment_input")
                            )
                            Button(
                                onClick = {
                                    if (onPayDebt(debtPayText)) {
                                        debtPayText = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("supplier_debt_payment_submit")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.supplier_settle_debt))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Text(
                text = stringResource(R.string.supplier_history_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (stats.invoices.isEmpty() && stats.warehouseItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.supplier_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    stats.invoices.forEach { inv ->
                        val invDate = JalaliCalendar.formatDateForDisplay(inv.purchaseDate, usePersianDigits)
                        val invTotal = PricingEngine.formatMoney(inv.totalAmount, usePersianDigits, inv.currency == CurrencyUnit.USD)
                        val invCur = stringResource(inv.currency.labelRes)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${inv.invoiceNumber.ifBlank { "فاکتور خرید" }} • $invDate",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$invTotal $invCur (${PricingEngine.formatCount(inv.totalUnits, usePersianDigits)} عدد)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (inv.paymentType == PurchasePaymentType.CREDIT && !inv.isSettled) {
                                    TextButton(onClick = { onSettleInvoice(inv.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.warehouse_settle_supplier_btn))
                                    }
                                }
                            }
                        }
                    }

                    stats.warehouseItems.forEach { item ->
                        val itemDate = JalaliCalendar.formatDateForDisplay(item.purchaseDate, usePersianDigits)
                        val isOpenCredit = item.purchasePaymentType == PurchasePaymentType.CREDIT && !item.isSupplierSettled
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$itemDate • ${PricingEngine.formatMoney(item.purchasePrice, usePersianDigits, item.currency == CurrencyUnit.USD)} ${stringResource(item.currency.labelRes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isOpenCredit) {
                                    TextButton(onClick = { onSettleWarehouseItem(item.id) }) {
                                        Text(stringResource(R.string.warehouse_settle_supplier_btn))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stats.supplier.name) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
