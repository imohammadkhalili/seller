package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import com.example.model.MarginMode
import com.example.model.PurchasePaymentType
import com.example.model.Supplier
import com.example.model.UserPreferences
import com.example.model.WarehouseItem
import com.example.ui.components.BentoKpiTile
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.MiniGradientProgressBar
import com.example.ui.components.MockupDeltaPill
import com.example.ui.components.MockupRadii
import com.example.ui.components.RadioDotCapsuleChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.WarehouseEditorBottomSheet
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.MockupPastelApricot
import com.example.ui.theme.MockupPastelPink
import com.example.ui.theme.MockupPastelYellow
import com.example.ui.theme.MockupPeriwinkleSoft

@Composable
fun WarehouseScreen(
    items: List<WarehouseItem>,
    suppliers: List<Supplier> = emptyList(),
    customCategories: List<String> = emptyList(),
    currency: CurrencyUnit,
    installmentEnabled: Boolean,
    installmentRatePercent: Double,
    lowStockThreshold: Int,
    usePersianDigits: Boolean,
    roundingEnabled: Boolean = false,
    roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    onAddCategory: (String) -> Unit = {},
    onQuickAddSupplier: (name: String, phone: String) -> Boolean = { _, _ -> true },
    onSaveItemWithPricing: (
        id: Long,
        name: String,
        productCode: String,
        category: String,
        supplierName: String,
        purchaseDate: String,
        purchasePriceText: String,
        freightPercentText: String,
        marginText: String,
        marginMode: MarginMode,
        stockText: String,
        note: String,
        isDirectCashPrice: Boolean,
        directCashPriceText: String,
        isManualInstallmentPrice: Boolean,
        manualInstallmentPriceText: String
    ) -> Boolean,
    onSetSupplierSettled: (id: Long, settled: Boolean) -> Unit,
    onQuickAdjustStock: (id: Long, delta: Int) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onAddToCartAndGoPos: (WarehouseItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<WarehouseItem?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<WarehouseItem?>(null) }

    val usedCategories = remember(items, customCategories) {
        (customCategories + items.map { it.category })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    val itemFilterCategories = remember(items) {
        items.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val knownSuppliers = remember(items, suppliers) {
        (suppliers.map { it.name } + items.map { it.supplierName })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    val activeCategoryFilter = selectedCategory?.takeIf { it in itemFilterCategories }
    val todayIso = remember { JalaliCalendar.today().toIsoLikeString() }

    val filteredItems = remember(items, searchQuery, activeCategoryFilter) {
        val q = searchQuery.trim()
        val qNorm = PricingEngine.normalizeDigits(q)
        items.filter { item ->
            val catMatch = activeCategoryFilter == null || item.category.trim() == activeCategoryFilter
            val qMatch = q.isEmpty() ||
                item.name.contains(q, ignoreCase = true) ||
                item.productCode.contains(q, ignoreCase = true) ||
                item.productCode.contains(qNorm, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.supplierName.contains(q, ignoreCase = true) ||
                item.note.contains(q, ignoreCase = true) ||
                item.purchaseDate.contains(qNorm) ||
                item.dueDate.contains(qNorm)
            catMatch && qMatch
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("warehouse_empty_state"),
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
                                imageVector = Icons.Rounded.Warehouse,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.warehouse_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.warehouse_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            editingItem = null
                            showEditorSheet = true
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.testTag("warehouse_empty_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.warehouse_add_product))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("warehouse_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 180.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item(key = "warehouse_summary") {
                    WarehouseValuationCard(
                        items = items,
                        defaultCurrency = currency,
                        usePersianDigits = usePersianDigits,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    )
                }

                item(key = "warehouse_search") {
                    val hero = LocalHeroGradientColors.current
                    val fieldFill = if (hero.isDark) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.warehouse_search_hint_with_code)) },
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
                            .testTag("warehouse_search_input")
                    )
                }

                // Category filter chips — ONLY user-used categories
                if (itemFilterCategories.isNotEmpty()) {
                    item(key = "warehouse_categories") {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .testTag("warehouse_category_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "wh_cat_all") {
                                RadioDotCapsuleChip(
                                    label = stringResource(R.string.pos_category_all),
                                    selected = activeCategoryFilter == null,
                                    onClick = { selectedCategory = null }
                                )
                            }
                            items(items = itemFilterCategories, key = { "wh_cat_$it" }) { cat ->
                                RadioDotCapsuleChip(
                                    label = cat,
                                    selected = activeCategoryFilter == cat,
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    item(key = "warehouse_empty_search") {
                        FintechSurfaceCard(
                            cornerRadius = 12.dp,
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
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategory = null
                                    }
                                ) {
                                    Text(stringResource(R.string.action_clear_filters))
                                }
                            }
                        }
                    }
                } else {
                    items(items = filteredItems, key = { it.id }) { item ->
                        WarehouseProductCard(
                            item = item,
                            todayIso = todayIso,
                            installmentEnabled = installmentEnabled,
                            installmentRatePercent = installmentRatePercent,
                            lowStockThreshold = lowStockThreshold,
                            usePersianDigits = usePersianDigits,
                            roundingEnabled = roundingEnabled,
                            roundingMultiple = roundingMultiple,
                            onAddToCart = { onAddToCartAndGoPos(item) },
                            onAdjustStock = { delta -> onQuickAdjustStock(item.id, delta) },
                            onSettleSupplier = { onSetSupplierSettled(item.id, true) },
                            onEdit = {
                                editingItem = item
                                showEditorSheet = true
                            },
                            onDelete = { pendingDeleteItem = item },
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
                editingItem = null
                showEditorSheet = true
            },
            icon = Icons.Rounded.Add,
            label = stringResource(R.string.warehouse_add_product),
            contentDescription = stringResource(R.string.warehouse_add_product),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .testTag("warehouse_add_fab")
        )
    }

    if (showEditorSheet) {
        WarehouseEditorBottomSheet(
            initialItem = editingItem,
            existingCategories = usedCategories,
            existingSuppliers = knownSuppliers,
            currency = currency,
            installmentEnabled = installmentEnabled,
            installmentRatePercent = installmentRatePercent,
            usePersianDigits = usePersianDigits,
            roundingEnabled = roundingEnabled,
            roundingMultiple = roundingMultiple,
            onAddCategory = onAddCategory,
            onQuickAddSupplier = onQuickAddSupplier,
            onDismiss = { showEditorSheet = false },
            onSave = { name, productCode, category, supplier, date, priceText, freightPctText, marginText, marginMode, stockText, note, isDirectCash, directCashText, isManualInst, manualInstText ->
                val ok = onSaveItemWithPricing(
                    editingItem?.id ?: 0L,
                    name,
                    productCode,
                    category,
                    supplier,
                    date,
                    priceText,
                    freightPctText,
                    marginText,
                    marginMode,
                    stockText,
                    note,
                    isDirectCash,
                    directCashText,
                    isManualInst,
                    manualInstText
                )
                if (ok) showEditorSheet = false
                ok
            }
        )
    }

    pendingDeleteItem?.let { itemToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text(stringResource(R.string.confirm_delete_title), fontWeight = FontWeight.Bold) },
            text = {
                Text(stringResource(R.string.confirm_delete_product_body, itemToDelete.name))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem(itemToDelete.id)
                        pendingDeleteItem = null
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
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun WarehouseValuationCard(
    items: List<WarehouseItem>,
    defaultCurrency: CurrencyUnit,
    usePersianDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val valuation = remember(items, defaultCurrency) {
        PricingEngine.computeWarehouseValuation(items, defaultCurrency)
    }
    val currencyLabel = stringResource(valuation.currency.labelRes)
    val allowDec = valuation.currency == CurrencyUnit.USD

    val totalCountStr = PricingEngine.formatCount(valuation.productCount, usePersianDigits)
    val totalUnitsStr = PricingEngine.formatCount(valuation.totalUnits, usePersianDigits)
    val buyValueStr = PricingEngine.formatMoney(valuation.totalBuyValue, usePersianDigits, allowDec)
    val sellValueStr = PricingEngine.formatMoney(valuation.totalSellValue, usePersianDigits, allowDec)
    val potentialProfitStr = PricingEngine.formatMoney(valuation.potentialProfit, usePersianDigits, allowDec)

    FrostedBentoContainer(
        modifier = modifier.testTag("warehouse_summary_card"),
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
                        icon = Icons.Rounded.Warehouse,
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
                        text = stringResource(R.string.warehouse_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                MockupDeltaPill(
                    text = "${stringResource(R.string.warehouse_total_products_format, totalCountStr)} • $totalUnitsStr",
                    cobaltStyle = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoKpiTile(
                    title = stringResource(R.string.warehouse_total_sell_value),
                    value = "$sellValueStr $currencyLabel",
                    subtitle = stringResource(R.string.warehouse_total_products_format, totalCountStr),
                    icon = Icons.Rounded.Payments,
                    highlightedPeach = true,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    valueTestTag = "warehouse_sell_value_text",
                    modifier = Modifier.weight(1f)
                )
                BentoKpiTile(
                    title = stringResource(R.string.warehouse_potential_profit),
                    value = "+$potentialProfitStr $currencyLabel",
                    subtitle = "$totalUnitsStr عدد",
                    icon = Icons.Rounded.TrendingUp,
                    highlightedPeach = false,
                    valueColor = hero.growthMintInk,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoKpiTile(
                    title = stringResource(R.string.warehouse_total_buy_value),
                    value = "$buyValueStr $currencyLabel",
                    subtitle = currencyLabel,
                    icon = Icons.Rounded.Inventory2,
                    highlightedPeach = false,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    valueTestTag = "warehouse_buy_value_text",
                    modifier = Modifier.weight(1f)
                )
                BentoKpiTile(
                    title = stringResource(R.string.nav_warehouse),
                    value = "$totalUnitsStr عدد",
                    subtitle = stringResource(R.string.warehouse_total_products_format, totalCountStr),
                    icon = Icons.Rounded.Warehouse,
                    highlightedPeach = false,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WarehouseProductCard(
    item: WarehouseItem,
    todayIso: String,
    installmentEnabled: Boolean,
    installmentRatePercent: Double,
    lowStockThreshold: Int,
    usePersianDigits: Boolean,
    roundingEnabled: Boolean = false,
    roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    onAddToCart: () -> Unit,
    onAdjustStock: (Int) -> Unit,
    onSettleSupplier: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val currencyLabel = stringResource(item.currency.labelRes)
    val allowDec = item.currency == CurrencyUnit.USD
    val purchaseText = PricingEngine.formatMoney(item.purchasePrice, usePersianDigits, allowDec)
    val cashText = PricingEngine.formatMoney(item.cashPrice, usePersianDigits, allowDec)
    val dynamicInstPrice = PricingEngine.resolveInstallmentPrice(
        item = item,
        defaultRatePercent = installmentRatePercent,
        roundingEnabled = roundingEnabled,
        roundingMultiple = roundingMultiple
    )
    val instText = PricingEngine.formatMoney(dynamicInstPrice, usePersianDigits, allowDec)
    val stockValueText = PricingEngine.formatMoney(item.stockSellValue, usePersianDigits, allowDec)
    val dateText = JalaliCalendar.formatDateForDisplay(item.purchaseDate, usePersianDigits)
    val stockText = PricingEngine.formatCount(item.stockQuantity, usePersianDigits)
    val isLowStock = item.stockQuantity in 1 until lowStockThreshold
    val isOutOfStock = item.stockQuantity <= 0
    val stockProgress = if (lowStockThreshold > 0) {
        (item.stockQuantity.toFloat() / (lowStockThreshold * 3f)).coerceIn(0f, 1f)
    } else 1f

    val isCredit = item.purchasePaymentType == PurchasePaymentType.CREDIT
    val isOverdueCredit = isCredit && !item.isSupplierSettled &&
        item.dueDate.isNotBlank() && JalaliCalendar.normalizeDateString(item.dueDate) <= todayIso
    val dueDisplay = if (item.dueDate.isNotBlank()) {
        JalaliCalendar.formatDateForDisplay(item.dueDate, usePersianDigits)
    } else ""

    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "warehouse_card_chevron"
    )

    val pastelBg = if (hero.isDark) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        when ((item.id % 4L).toInt()) {
            0 -> MockupPastelYellow
            1 -> MockupPastelPink
            2 -> MockupPastelApricot
            else -> MockupPeriwinkleSoft
        }
    }
    val pastelInk = if (hero.isDark) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF1A1C22)

    FintechSurfaceCard(
        modifier = modifier.testTag("warehouse_item_card_${item.id}"),
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact Collapsed Header: Pastel Squircle Icon + Name + Stock Pill + Expand Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("warehouse_item_header_${item.id}"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintechIconTile(
                    icon = Icons.Rounded.Inventory2,
                    tint = pastelInk,
                    containerColor = pastelBg,
                    size = 40.dp,
                    cornerRadius = MockupRadii.IconTile
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$cashText $currencyLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                StatusPillBadge(
                    text = when {
                        isOutOfStock -> stringResource(R.string.warehouse_out_of_stock)
                        isLowStock -> stringResource(R.string.warehouse_low_stock_badge_format, stockText)
                        else -> stringResource(R.string.warehouse_stock_badge_format, stockText)
                    },
                    backgroundColor = if (isOutOfStock || isLowStock) hero.coralBadgeBg else hero.growthMintBg,
                    contentColor = if (isOutOfStock || isLowStock) hero.coralBadgeInk else hero.growthMintInk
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

            // Expanded Details & Actions
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (item.productCode.isNotBlank() || item.category.isNotBlank() || isCredit) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (item.productCode.isNotBlank()) {
                                        StatusPillBadge(
                                            text = stringResource(
                                                R.string.warehouse_code_badge_format,
                                                item.productCode
                                            ),
                                            backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.category.isNotBlank()) {
                                        StatusPillBadge(
                                            text = item.category,
                                            backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (isCredit) {
                                        val badgeText = when {
                                            item.isSupplierSettled -> stringResource(R.string.warehouse_badge_credit_settled)
                                            isOverdueCredit -> stringResource(R.string.warehouse_badge_credit_overdue_format, dueDisplay)
                                            dueDisplay.isNotBlank() -> stringResource(R.string.warehouse_badge_credit_due_format, dueDisplay)
                                            else -> stringResource(R.string.purchase_type_credit)
                                        }
                                        StatusPillBadge(
                                            text = badgeText,
                                            backgroundColor = when {
                                                isOverdueCredit -> hero.coralBadgeBg
                                                item.isSupplierSettled -> hero.mintBadgeBg
                                                else -> hero.shade2BadgeBg
                                            },
                                            contentColor = when {
                                                isOverdueCredit -> hero.coralBadgeInk
                                                item.isSupplierSettled -> hero.mintBadgeInk
                                                else -> hero.shade2BadgeInk
                                            }
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = dateText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (item.supplierName.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Storefront,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.warehouse_supplier_prefix, item.supplierName),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_warehouse_item_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_item),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_warehouse_item_${item.id}")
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

                    if (isCredit && !item.isSupplierSettled && item.effectiveCreditAmount > 0.0) {
                        val creditStr = PricingEngine.formatMoney(item.effectiveCreditAmount, usePersianDigits, allowDec)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isOverdueCredit) hero.coralBadgeBg else hero.shade2BadgeBg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(
                                            R.string.warehouse_credit_total_format,
                                            creditStr,
                                            currencyLabel
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOverdueCredit) hero.coralBadgeInk else hero.shade2BadgeInk
                                    )
                                }
                                TextButton(
                                    onClick = onSettleSupplier,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("settle_supplier_btn_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isOverdueCredit) hero.coralBadgeInk else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.warehouse_settle_supplier_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOverdueCredit) hero.coralBadgeInk else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Stock Level Bar + 1-Tap Quick Stock Stepper (- / +)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniGradientProgressBar(
                            progress = stockProgress,
                            startColor = if (isOutOfStock || isLowStock) hero.coralBadgeInk else hero.shade1,
                            endColor = if (isOutOfStock || isLowStock) hero.coralBadgeInk else hero.shade2,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = { onAdjustStock(-1) },
                                enabled = item.stockQuantity > 0,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.cd_decrease_qty),
                                    tint = if (item.stockQuantity > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(15.dp)
                                )
                            }
                            Surface(
                                onClick = { onAdjustStock(1) },
                                shape = RoundedCornerShape(10.dp),
                                color = hero.mintBadgeBg
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_increase_qty),
                                    tint = hero.mintBadgeInk,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(15.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.label_cash_price),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$cashText $currencyLabel",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (installmentEnabled) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_installment_price),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$instText $currencyLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${stringResource(R.string.label_purchase_price)}: $purchaseText $currencyLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.warehouse_item_stock_value_format, stockValueText, currencyLabel),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        FilledTonalButton(
                            onClick = onAddToCart,
                            enabled = !isOutOfStock,
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("add_cart_warehouse_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(if (isOutOfStock) R.string.warehouse_out_of_stock else R.string.warehouse_quick_sell),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
