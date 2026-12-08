package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PricingEngine
import com.example.model.CartItem
import com.example.model.CurrencyUnit
import com.example.model.Customer
import com.example.model.DiscountMode
import com.example.model.InvoicePdfData
import com.example.model.PaymentGateway
import com.example.model.PaymentMethod
import com.example.model.SaleType
import com.example.model.UserPreferences
import com.example.model.WarehouseItem
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedGradientHeroCard
import com.example.ui.components.MockupRadii
import com.example.ui.components.PosCheckoutSheet
import com.example.ui.components.RadioDotCapsuleChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalHeroGradientColors

@Composable
fun PosScreen(
    warehouseItems: List<WarehouseItem>,
    customers: List<Customer>,
    enabledGateways: List<PaymentGateway>,
    cartItems: List<CartItem>,
    currency: CurrencyUnit,
    installmentEnabled: Boolean,
    installmentRatePercent: Double,
    lowStockThreshold: Int,
    usePersianDigits: Boolean,
    roundingEnabled: Boolean = false,
    roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    gridColumns: Int = 2,
    lastCompletedInvoice: InvoicePdfData?,
    onAddToCart: (WarehouseItem) -> Unit,
    onDecrementCartItem: (Long) -> Unit,
    onClearCart: () -> Unit,
    onCheckoutCart: (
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
    ) -> Boolean,
    onExportInvoicePdf: (InvoicePdfData) -> Unit,
    onDismissCompletedInvoice: () -> Unit,
    onNavigateToWarehouse: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    val categories = remember(warehouseItems) {
        warehouseItems.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val activeSelectedCategory = selectedCategory?.takeIf { it in categories }
    val cartQtyById = remember(cartItems) {
        cartItems.associate { it.item.id to it.quantity }
    }
    val filteredItems = remember(warehouseItems, activeSelectedCategory, searchQuery) {
        val q = searchQuery.trim()
        val qNorm = PricingEngine.normalizeDigits(q)
        warehouseItems.filter { item ->
            val catMatch = activeSelectedCategory == null || item.category.trim() == activeSelectedCategory
            val qMatch = q.isEmpty() ||
                item.name.contains(q, ignoreCase = true) ||
                item.productCode.contains(q, ignoreCase = true) ||
                item.productCode.contains(qNorm, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true)
            catMatch && qMatch
        }
    }

    val totalCartUnits = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val totalCartCashPrice = remember(cartItems) {
        cartItems.sumOf { it.item.cashPrice * it.quantity }
    }
    val activeCurrency = cartItems.firstOrNull()?.item?.currency ?: currency
    val currencyLabel = stringResource(activeCurrency.labelRes)
    val allowDec = activeCurrency == CurrencyUnit.USD

    Box(modifier = modifier.fillMaxSize()) {
        if (warehouseItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("pos_empty_warehouse_state"),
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
                        text = stringResource(R.string.dashboard_no_warehouse_items_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.dashboard_no_warehouse_items_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onNavigateToWarehouse,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.testTag("pos_go_to_warehouse_btn")
                    ) {
                        Text(stringResource(R.string.dashboard_go_to_warehouse))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pos_product_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (cartItems.isNotEmpty()) 196.dp else 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Search Bar
                item(key = "pos_search") {
                    val hero = LocalHeroGradientColors.current
                    val fieldFill = if (hero.isDark) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.pos_search_hint_with_code)) },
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
                            .testTag("pos_search_input")
                    )
                }

                // Category Chips Row (only shown when user has created categories)
                if (categories.isNotEmpty()) {
                    item(key = "pos_categories") {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .testTag("pos_category_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "cat_all") {
                                RadioDotCapsuleChip(
                                    label = stringResource(R.string.pos_category_all),
                                    selected = activeSelectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    modifier = Modifier.testTag("pos_category_all")
                                )
                            }
                            items(items = categories, key = { "cat_$it" }) { cat ->
                                RadioDotCapsuleChip(
                                    label = cat,
                                    selected = activeSelectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    modifier = Modifier.testTag("pos_category_$cat")
                                )
                            }
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    item(key = "pos_empty_filter") {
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
                    val safeColumns = gridColumns.coerceIn(1, 3)
                    if (safeColumns == 1) {
                        // Single-column wide product cards
                        items(items = filteredItems, key = { "pos_prod_${it.id}" }) { item ->
                            val inCartQty = cartQtyById[item.id] ?: 0
                            PosProductCard(
                                item = item,
                                inCartQuantity = inCartQty,
                                installmentEnabled = installmentEnabled,
                                installmentRatePercent = installmentRatePercent,
                                lowStockThreshold = lowStockThreshold,
                                usePersianDigits = usePersianDigits,
                                roundingEnabled = roundingEnabled,
                                roundingMultiple = roundingMultiple,
                                onAdd = { onAddToCart(item) },
                                onDecrement = { onDecrementCartItem(item.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                            )
                        }
                    } else {
                        // 2-column (default) or 3-column responsive grid rows
                        val chunkedRows = filteredItems.chunked(safeColumns)
                        items(
                            items = chunkedRows,
                            key = { row ->
                                "pos_row_${safeColumns}_${row.joinToString("_") { it.id.toString() }}"
                            }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (safeColumns == 3) 8.dp else 10.dp)
                            ) {
                                rowItems.forEach { item ->
                                    val inCartQty = cartQtyById[item.id] ?: 0
                                    PosGridProductCard(
                                        item = item,
                                        inCartQuantity = inCartQty,
                                        isThreeColumn = safeColumns == 3,
                                        installmentEnabled = installmentEnabled,
                                        installmentRatePercent = installmentRatePercent,
                                        lowStockThreshold = lowStockThreshold,
                                        usePersianDigits = usePersianDigits,
                                        roundingEnabled = roundingEnabled,
                                        roundingMultiple = roundingMultiple,
                                        onAdd = { onAddToCart(item) },
                                        onDecrement = { onDecrementCartItem(item.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(safeColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Shopping Cart Checkout Bar (floating cleanly above pill nav dock)
        if (cartItems.isNotEmpty()) {
            val heroColors = LocalHeroGradientColors.current
            val unitsStr = PricingEngine.formatCount(totalCartUnits, usePersianDigits)
            val totalStr = PricingEngine.formatMoney(totalCartCashPrice, usePersianDigits, allowDec)

            FrostedGradientHeroCard(
                cornerRadius = 22.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                    .testTag("pos_cart_checkout_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pos_cart_bar_format, unitsStr, totalStr, currencyLabel),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { showCheckoutSheet = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White,
                            contentColor = heroColors.end
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("pos_open_checkout_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCartCheckout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pos_checkout_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        PosCheckoutSheet(
            cartItems = cartItems,
            customers = customers,
            enabledGateways = enabledGateways,
            currency = currency,
            installmentEnabled = installmentEnabled,
            installmentRatePercent = installmentRatePercent,
            usePersianDigits = usePersianDigits,
            roundingEnabled = roundingEnabled,
            roundingMultiple = roundingMultiple,
            onAddCartItem = onAddToCart,
            onDecrementCartItem = onDecrementCartItem,
            onClearCart = onClearCart,
            onDismiss = { showCheckoutSheet = false },
            onConfirmCheckout = onCheckoutCart
        )
    }

    // Post-Checkout Success Dialog with Instant PDF Invoice Export
    if (lastCompletedInvoice != null) {
        val invCur = stringResource(lastCompletedInvoice.currency.labelRes)
        val invAllowDec = lastCompletedInvoice.currency == CurrencyUnit.USD
        val invTotal = PricingEngine.formatMoney(
            lastCompletedInvoice.finalTotal,
            usePersianDigits,
            invAllowDec
        )
        AlertDialog(
            onDismissRequest = onDismissCompletedInvoice,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.pos_sale_success_title),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$invTotal $invCur",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (lastCompletedInvoice.customerName.isNotBlank()) {
                        Text(
                            text = lastCompletedInvoice.customerName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExportInvoicePdf(lastCompletedInvoice)
                        onDismissCompletedInvoice()
                    },
                    modifier = Modifier.testTag("pos_success_export_pdf_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.pos_export_pdf_button))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissCompletedInvoice) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun PosProductCard(
    item: WarehouseItem,
    inCartQuantity: Int,
    installmentEnabled: Boolean,
    installmentRatePercent: Double,
    lowStockThreshold: Int,
    usePersianDigits: Boolean,
    roundingEnabled: Boolean = false,
    roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(item.currency.labelRes)
    val allowDec = item.currency == CurrencyUnit.USD
    val cashStr = PricingEngine.formatMoney(item.cashPrice, usePersianDigits, allowDec)
    val resolvedInst = PricingEngine.resolveInstallmentPrice(
        item = item,
        defaultRatePercent = installmentRatePercent,
        roundingEnabled = roundingEnabled,
        roundingMultiple = roundingMultiple
    )
    val instStr = PricingEngine.formatMoney(resolvedInst, usePersianDigits, allowDec)
    val stockStr = PricingEngine.formatCount(item.stockQuantity, usePersianDigits)
    val isLowStock = item.stockQuantity in 1 until lowStockThreshold
    val isOut = item.stockQuantity <= 0
    val atStockLimit = inCartQuantity >= item.stockQuantity

    FintechSurfaceCard(
        modifier = modifier.testTag("pos_product_card_${item.id}"),
        cornerRadius = MockupRadii.Card,
        containerColor = if (inCartQuantity > 0) {
            hero.peachTileStart.copy(alpha = if (hero.isDark) 0.55f else 0.72f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.productCode.isNotBlank()) {
                        StatusPillBadge(
                            text = item.productCode,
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
                    StatusPillBadge(
                        text = if (isOut) {
                            stringResource(R.string.warehouse_out_of_stock)
                        } else {
                            stringResource(R.string.warehouse_stock_badge_format, stockStr)
                        },
                        backgroundColor = if (isOut || isLowStock) hero.coralBadgeBg else hero.mintBadgeBg,
                        contentColor = if (isOut || isLowStock) hero.coralBadgeInk else hero.mintBadgeInk
                    )
                }

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "$cashStr $curLabel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (installmentEnabled) {
                    Text(
                        text = "${stringResource(R.string.sale_type_installment)}: $instStr $curLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (inCartQuantity == 0) {
                FilledTonalButton(
                    onClick = onAdd,
                    enabled = !isOut,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pos_add_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (isOut) R.string.warehouse_out_of_stock else R.string.pos_add_to_cart),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onDecrement,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pos_dec_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_qty),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = PricingEngine.formatCount(inCartQuantity, usePersianDigits),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("pos_qty_${item.id}")
                    )
                    FilledTonalIconButton(
                        onClick = onAdd,
                        enabled = !atStockLimit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pos_inc_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_increase_qty),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosGridProductCard(
    item: WarehouseItem,
    inCartQuantity: Int,
    isThreeColumn: Boolean,
    installmentEnabled: Boolean,
    installmentRatePercent: Double,
    lowStockThreshold: Int,
    usePersianDigits: Boolean,
    roundingEnabled: Boolean = false,
    roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(item.currency.labelRes)
    val allowDec = item.currency == CurrencyUnit.USD
    val cashStr = PricingEngine.formatMoney(item.cashPrice, usePersianDigits, allowDec)
    val resolvedInst = PricingEngine.resolveInstallmentPrice(
        item = item,
        defaultRatePercent = installmentRatePercent,
        roundingEnabled = roundingEnabled,
        roundingMultiple = roundingMultiple
    )
    val instStr = PricingEngine.formatMoney(resolvedInst, usePersianDigits, allowDec)
    val stockStr = PricingEngine.formatCount(item.stockQuantity, usePersianDigits)
    val isLowStock = item.stockQuantity in 1 until lowStockThreshold
    val isOut = item.stockQuantity <= 0
    val atStockLimit = inCartQuantity >= item.stockQuantity

    FintechSurfaceCard(
        onClick = if (!isOut && !atStockLimit) onAdd else null,
        modifier = modifier.testTag("pos_product_card_${item.id}"),
        cornerRadius = MockupRadii.Card,
        containerColor = if (inCartQuantity > 0) {
            hero.peachTileStart.copy(alpha = if (hero.isDark) 0.55f else 0.72f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentPadding = PaddingValues(if (isThreeColumn) 9.dp else 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isThreeColumn) 6.dp else 8.dp)
        ) {
            // Top badges: stock status (+ category pill in 2-col mode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPillBadge(
                    text = if (isOut) {
                        stringResource(R.string.warehouse_out_of_stock)
                    } else if (isThreeColumn) {
                        stockStr
                    } else {
                        stringResource(R.string.warehouse_stock_badge_format, stockStr)
                    },
                    backgroundColor = if (isOut || isLowStock) hero.coralBadgeBg else hero.mintBadgeBg,
                    contentColor = if (isOut || isLowStock) hero.coralBadgeInk else hero.mintBadgeInk
                )
                if (!isThreeColumn && item.category.isNotBlank()) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(start = 4.dp)
                    )
                }
            }

            // Product title (consistent 2-line height so grid rows stay balanced)
            Text(
                text = item.name,
                style = if (isThreeColumn) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Cash price (and installment hint in 2-column mode)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isThreeColumn) cashStr else "$cashStr $curLabel",
                    style = if (isThreeColumn) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isThreeColumn) {
                    Text(
                        text = curLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                } else if (installmentEnabled) {
                    Text(
                        text = "${stringResource(R.string.sale_type_installment)}: $instStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom action: Add button or compact - qty + stepper
            if (inCartQuantity == 0) {
                FilledTonalButton(
                    onClick = onAdd,
                    enabled = !isOut,
                    shape = RoundedCornerShape(if (isThreeColumn) 10.dp else 12.dp),
                    contentPadding = PaddingValues(
                        horizontal = if (isThreeColumn) 6.dp else 10.dp,
                        vertical = if (isThreeColumn) 6.dp else 8.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isThreeColumn) 36.dp else 40.dp)
                        .testTag("pos_add_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddShoppingCart,
                        contentDescription = stringResource(
                            if (isOut) R.string.warehouse_out_of_stock else R.string.pos_add_to_cart
                        ),
                        modifier = Modifier.size(if (isThreeColumn) 15.dp else 17.dp)
                    )
                    if (!isThreeColumn) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(
                                if (isOut) R.string.warehouse_out_of_stock else R.string.pos_add_to_cart
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isThreeColumn) 36.dp else 40.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onDecrement,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(if (isThreeColumn) 30.dp else 36.dp)
                            .testTag("pos_dec_btn_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_decrease_qty),
                                modifier = Modifier.size(if (isThreeColumn) 15.dp else 18.dp)
                            )
                        }
                    }

                    Text(
                        text = PricingEngine.formatCount(inCartQuantity, usePersianDigits),
                        style = if (isThreeColumn) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pos_qty_${item.id}")
                    )

                    Surface(
                        onClick = onAdd,
                        enabled = !atStockLimit,
                        shape = CircleShape,
                        color = if (!atStockLimit) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (!atStockLimit) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(if (isThreeColumn) 30.dp else 36.dp)
                            .testTag("pos_inc_btn_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_increase_qty),
                                modifier = Modifier.size(if (isThreeColumn) 15.dp else 18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
