package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.PurchaseInvoiceLine
import com.example.model.PurchasePaymentType
import com.example.model.Supplier
import com.example.model.WarehouseItem

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PurchaseInvoiceEditorSheet(
    warehouseItems: List<WarehouseItem>,
    suppliers: List<Supplier>,
    currency: CurrencyUnit,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onSaveInvoice: (
        selectedSupplier: Supplier?,
        supplierNameText: String,
        purchaseDate: String,
        paymentType: PurchasePaymentType,
        creditDurationDaysText: String,
        dueDate: String,
        note: String,
        lines: List<PurchaseInvoiceLine>,
        updateExistingPurchasePrices: Boolean
    ) -> Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayIso = remember { JalaliCalendar.today().toIsoLikeString() }

    var selectedSupplier by remember { mutableStateOf<Supplier?>(null) }
    var customSupplierName by remember { mutableStateOf("") }
    var purchaseDateIso by remember { mutableStateOf(todayIso) }
    var paymentType by remember { mutableStateOf(PurchasePaymentType.CASH) }
    var creditDurationText by remember { mutableStateOf("30") }
    var dueDateIso by remember { mutableStateOf(JalaliCalendar.shiftDays(todayIso, 30)) }
    var noteText by remember { mutableStateOf("") }
    var updateExistingPrices by remember { mutableStateOf(true) }
    var showError by remember { mutableStateOf(false) }

    var pickingPurchaseDate by remember { mutableStateOf(false) }
    var pickingDueDate by remember { mutableStateOf(false) }
    var showExistingPickerDialog by remember { mutableStateOf(false) }
    var showNewProductDialog by remember { mutableStateOf(false) }

    val lines = remember { mutableStateListOf<PurchaseInvoiceLine>() }
    val curLabel = stringResource(currency.labelRes)
    val allowDec = currency == CurrencyUnit.USD
    val totalInvoiceAmount = lines.sumOf { it.lineTotal }
    val presetDurations = remember { listOf(15, 30, 45, 60, 90) }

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.purchase_editor_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // 1. Supplier Picker + Custom Input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.purchase_supplier_section),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (suppliers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        suppliers.forEach { sup ->
                            val isSel = selectedSupplier?.id == sup.id
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    if (isSel) {
                                        selectedSupplier = null
                                    } else {
                                        selectedSupplier = sup
                                        customSupplierName = sup.name
                                    }
                                },
                                label = { Text(sup.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customSupplierName,
                    onValueChange = {
                        customSupplierName = it
                        if (selectedSupplier != null && selectedSupplier?.name != it) {
                            selectedSupplier = null
                        }
                    },
                    placeholder = { Text(stringResource(R.string.purchase_supplier_custom_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("purchase_supplier_input")
                )
            }

            // 2. Shamsi Date + Cash/Credit Payment Type
            Surface(
                onClick = { pickingPurchaseDate = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.purchase_date_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = JalaliCalendar.formatDateForDisplay(purchaseDateIso, usePersianDigits),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.warehouse_purchase_type_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PurchasePaymentType.entries.forEachIndexed { idx, type ->
                        SegmentedButton(
                            selected = paymentType == type,
                            onClick = { paymentType = type },
                            shape = SegmentedButtonDefaults.itemShape(idx, PurchasePaymentType.entries.size),
                            modifier = Modifier.testTag("purchase_payment_type_${type.code.lowercase()}")
                        ) {
                            Text(stringResource(type.labelRes))
                        }
                    }
                }

                if (paymentType == PurchasePaymentType.CREDIT) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        presetDurations.forEach { days ->
                            val selected = creditDurationText == days.toString()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    creditDurationText = days.toString()
                                    dueDateIso = JalaliCalendar.shiftDays(purchaseDateIso, days)
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.warehouse_credit_days_chip_format,
                                            PricingEngine.formatCount(days, usePersianDigits)
                                        )
                                    )
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = creditDurationText,
                            onValueChange = { raw ->
                                creditDurationText = raw
                                val d = PricingEngine.parseAmount(raw).toInt().coerceIn(0, 3650)
                                dueDateIso = JalaliCalendar.shiftDays(purchaseDateIso, d)
                            },
                            label = { Text(stringResource(R.string.warehouse_credit_duration_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = { pickingDueDate = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.warehouse_due_date_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = JalaliCalendar.formatDateForDisplay(dueDateIso, usePersianDigits),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // 3. Purchase Line Items Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.purchase_items_section),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showExistingPickerDialog = true },
                        enabled = warehouseItems.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("purchase_add_existing_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.purchase_add_existing_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { showNewProductDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("purchase_add_new_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.purchase_add_new_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showError && lines.isEmpty()) {
                    Text(
                        text = stringResource(R.string.purchase_error_no_items),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                lines.forEachIndexed { index, line ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = line.productName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "+${PricingEngine.formatCount(line.quantity, usePersianDigits)} عدد × ${PricingEngine.formatMoney(line.unitPurchasePrice, usePersianDigits, allowDec)} = ${PricingEngine.formatMoney(line.lineTotal, usePersianDigits, allowDec)} $curLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { lines.removeAt(index) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.purchase_update_prices_toggle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = updateExistingPrices,
                        onCheckedChange = { updateExistingPrices = it }
                    )
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(stringResource(R.string.purchase_note_label)) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Summary Total Band
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.purchase_total_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${PricingEngine.formatMoney(totalInvoiceAmount, usePersianDigits, allowDec)} $curLabel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = {
                    if (lines.isEmpty()) {
                        showError = true
                    } else {
                        val saved = onSaveInvoice(
                            selectedSupplier,
                            customSupplierName,
                            purchaseDateIso,
                            paymentType,
                            creditDurationText,
                            dueDateIso,
                            noteText,
                            lines.toList(),
                            updateExistingPrices
                        )
                        if (saved) onDismiss()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("purchase_confirm_save_btn")
            ) {
                Text(
                    text = stringResource(R.string.purchase_confirm_save),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (pickingPurchaseDate) {
        JalaliDatePickerDialog(
            initialDateIso = purchaseDateIso,
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingPurchaseDate = false },
            onDateSelected = { picked ->
                purchaseDateIso = picked
                if (paymentType == PurchasePaymentType.CREDIT) {
                    val d = PricingEngine.parseAmount(creditDurationText).toInt().coerceIn(0, 3650)
                    dueDateIso = JalaliCalendar.shiftDays(picked, d)
                }
            }
        )
    }

    if (pickingDueDate) {
        JalaliDatePickerDialog(
            initialDateIso = dueDateIso.ifBlank { purchaseDateIso },
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingDueDate = false },
            onDateSelected = { picked ->
                dueDateIso = picked
                val diff = JalaliCalendar.daysBetween(purchaseDateIso, picked).coerceAtLeast(0)
                creditDurationText = diff.toString()
            }
        )
    }

    if (showExistingPickerDialog) {
        ExistingWarehouseLineDialog(
            warehouseItems = warehouseItems,
            currency = currency,
            usePersianDigits = usePersianDigits,
            onDismiss = { showExistingPickerDialog = false },
            onAddLine = { line ->
                lines.add(line)
                showError = false
                showExistingPickerDialog = false
            }
        )
    }

    if (showNewProductDialog) {
        NewProductLineDialog(
            onDismiss = { showNewProductDialog = false },
            onAddLine = { line ->
                lines.add(line)
                showError = false
                showNewProductDialog = false
            }
        )
    }
}

@Composable
private fun ExistingWarehouseLineDialog(
    warehouseItems: List<WarehouseItem>,
    currency: CurrencyUnit,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onAddLine: (PurchaseInvoiceLine) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var chosenItem by remember { mutableStateOf<WarehouseItem?>(null) }
    var qtyText by remember { mutableStateOf("1") }
    var buyPriceText by remember { mutableStateOf("") }
    val curLabel = stringResource(currency.labelRes)
    val allowDec = currency == CurrencyUnit.USD

    val filtered = remember(warehouseItems, search) {
        val q = search.trim()
        if (q.isEmpty()) warehouseItems
        else warehouseItems.filter { it.name.contains(q, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.purchase_pick_product_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (chosenItem == null) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(stringResource(R.string.pos_search_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(items = filtered, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        chosenItem = item
                                        buyPriceText = item.purchasePrice.toLong().toString()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${PricingEngine.formatCount(item.stockQuantity, usePersianDigits)} عدد",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val item = chosenItem!!
                    Text(
                        text = "${item.name} (${PricingEngine.formatCount(item.stockQuantity, usePersianDigits)} عدد در انبار)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text(stringResource(R.string.purchase_qty_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = buyPriceText,
                        onValueChange = { buyPriceText = it },
                        label = { Text("${stringResource(R.string.purchase_unit_buy_label)} ($curLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val qty = PricingEngine.parseAmount(qtyText).toInt().coerceAtLeast(0)
                    val price = PricingEngine.parseAmount(buyPriceText).coerceAtLeast(0.0)
                    Text(
                        text = "${PricingEngine.formatMoney(qty * price, usePersianDigits, allowDec)} $curLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            if (chosenItem != null) {
                TextButton(
                    onClick = {
                        val item = chosenItem!!
                        val qty = PricingEngine.parseAmount(qtyText).toInt().coerceAtLeast(1)
                        val buy = PricingEngine.parseAmount(buyPriceText).coerceAtLeast(0.0)
                        onAddLine(
                            PurchaseInvoiceLine(
                                warehouseItemId = item.id,
                                productName = item.name,
                                category = item.category,
                                quantity = qty,
                                unitPurchasePrice = buy,
                                unitSellPrice = item.cashPrice
                            )
                        )
                    }
                ) {
                    Text(stringResource(R.string.purchase_add_line_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun NewProductLineDialog(
    onDismiss: () -> Unit,
    onAddLine: (PurchaseInvoiceLine) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var buyText by remember { mutableStateOf("") }
    var sellText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.purchase_new_product_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_product_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(stringResource(R.string.label_product_category)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(stringResource(R.string.purchase_qty_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = buyText,
                    onValueChange = { buyText = it },
                    label = { Text(stringResource(R.string.purchase_unit_buy_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sellText,
                    onValueChange = { sellText = it },
                    label = { Text(stringResource(R.string.purchase_unit_sell_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = name.trim()
                    val qty = PricingEngine.parseAmount(qtyText).toInt().coerceAtLeast(1)
                    val buy = PricingEngine.parseAmount(buyText).coerceAtLeast(0.0)
                    val sell = PricingEngine.parseAmount(sellText).coerceAtLeast(0.0)
                    if (clean.isNotEmpty() && buy > 0.0) {
                        onAddLine(
                            PurchaseInvoiceLine(
                                warehouseItemId = null,
                                productName = clean,
                                category = category.trim(),
                                quantity = qty,
                                unitPurchasePrice = buy,
                                unitSellPrice = sell
                            )
                        )
                    }
                }
            ) {
                Text(stringResource(R.string.purchase_add_line_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
