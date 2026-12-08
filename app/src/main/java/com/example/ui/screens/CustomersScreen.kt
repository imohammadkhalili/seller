package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.Customer
import com.example.model.CustomerStats
import com.example.model.InvoicePdfData
import com.example.model.SaleRecord
import com.example.ui.components.CustomerDetailBottomSheet
import com.example.ui.components.CustomerEditorBottomSheet
import com.example.ui.components.DiagonalHatchedCard
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.GlowingSquircleFab
import com.example.ui.components.MockupRadii
import com.example.ui.components.NewCustomersBottomSheet
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TopCustomersBottomSheet
import com.example.ui.components.VipCustomersBottomSheet
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.MockupMintPillBg
import com.example.ui.theme.MockupMintPillInk
import com.example.ui.theme.MockupPastelApricot
import com.example.ui.theme.MockupPastelPink
import com.example.ui.theme.MockupPastelYellow
import com.example.ui.theme.MockupPeriwinkleSoft

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    sales: List<SaleRecord>,
    defaultCurrency: CurrencyUnit,
    usePersianDigits: Boolean,
    onSaveCustomer: (id: Long, name: String, phone: String, address: String, note: String, isVip: Boolean) -> Boolean,
    onToggleCustomerVip: (customerId: Long, isVip: Boolean) -> Unit,
    onRecordDebtPayment: (customerId: Long, amountText: String) -> Boolean,
    onDeleteCustomer: (Long) -> Unit,
    onExportInvoicePdf: (InvoicePdfData) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteCustomer by remember { mutableStateOf<Customer?>(null) }

    var showVipSheet by remember { mutableStateOf(false) }
    var showTopSheet by remember { mutableStateOf(false) }
    var showNewSheet by remember { mutableStateOf(false) }

    val customerStatsList = remember(customers, sales, defaultCurrency) {
        PricingEngine.buildCustomerStats(customers, sales, defaultCurrency)
    }

    val vipStats = remember(customerStatsList) {
        customerStatsList.filter { it.customer.isVip }
    }

    val newestTenStats = remember(customerStatsList) {
        customerStatsList
            .sortedByDescending { it.customer.createdAtMillis }
            .take(10)
    }

    val topBuyerCount = remember(customerStatsList) {
        customerStatsList.count { it.purchaseCount > 0 || it.totalPurchases > 0.0 }.coerceAtMost(10)
    }

    val filteredStats = remember(customerStatsList, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) customerStatsList
        else customerStatsList.filter { st ->
            st.customer.name.contains(q, ignoreCase = true) ||
                st.customer.phone.contains(PricingEngine.normalizeDigits(q)) ||
                st.customer.address.contains(q, ignoreCase = true)
        }
    }

    val selectedStats = remember(customerStatsList, selectedCustomerId) {
        customerStatsList.firstOrNull { it.customer.id == selectedCustomerId }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (customers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("customers_empty_state"),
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
                                imageVector = Icons.Outlined.PeopleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.customers_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.customers_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            editingCustomer = null
                            showEditorSheet = true
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("customers_empty_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.customers_add_button))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("customers_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 180.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Search Box FIRST at the very top of the Customers tab
                item(key = "customers_search") {
                    val hero = LocalHeroGradientColors.current
                    val fieldFill = if (hero.isDark) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.customers_search_hint)) },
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
                            .testTag("customers_search_input")
                    )
                }

                // 2. Three Side-by-Side Customer Segment Blocks inside a Frosted Bento Container
                item(key = "customers_three_blocks") {
                    FrostedBentoContainer(
                        cornerRadius = MockupRadii.FeatureCard,
                        warmCornerGlow = true,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customers_segment_blocks_row"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CustomerSegmentBlock(
                                title = stringResource(R.string.customers_block_vip_title),
                                countText = PricingEngine.formatCount(vipStats.size, usePersianDigits),
                                icon = Icons.Rounded.Star,
                                iconTint = Color(0xFFB45309),
                                iconBg = MockupPastelYellow,
                                onClick = { showVipSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("customers_block_vip")
                            )
                            CustomerSegmentBlock(
                                title = stringResource(R.string.customers_block_top_title),
                                countText = PricingEngine.formatCount(topBuyerCount, usePersianDigits),
                                icon = Icons.Rounded.EmojiEvents,
                                iconTint = Color(0xFF3F65FF),
                                iconBg = MockupPeriwinkleSoft,
                                onClick = { showTopSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("customers_block_top")
                            )
                            CustomerSegmentBlock(
                                title = stringResource(R.string.customers_block_new_title),
                                countText = PricingEngine.formatCount(newestTenStats.size, usePersianDigits),
                                icon = Icons.Rounded.AutoAwesome,
                                iconTint = MockupMintPillInk,
                                iconBg = MockupMintPillBg,
                                onClick = { showNewSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("customers_block_new")
                            )
                        }
                    }
                }

                // 3. Customer List
                if (filteredStats.isEmpty()) {
                    item(key = "customers_empty_search") {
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
                                TextButton(onClick = { searchQuery = "" }) {
                                    Text(stringResource(R.string.action_clear_filters))
                                }
                            }
                        }
                    }
                } else {
                    items(items = filteredStats, key = { "cust_${it.customer.id}" }) { stats ->
                        CustomerCard(
                            stats = stats,
                            usePersianDigits = usePersianDigits,
                            onClick = { selectedCustomerId = stats.customer.id },
                            onToggleVip = { onToggleCustomerVip(stats.customer.id, !stats.customer.isVip) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }
                }
            }
        }

        GlowingSquircleFab(
            onClick = {
                editingCustomer = null
                showEditorSheet = true
            },
            icon = Icons.Rounded.PersonAdd,
            label = stringResource(R.string.customers_add_button),
            contentDescription = stringResource(R.string.customers_add_button),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .testTag("customers_add_fab")
        )
    }

    if (showEditorSheet) {
        CustomerEditorBottomSheet(
            initialCustomer = editingCustomer,
            onDismiss = { showEditorSheet = false },
            onSave = { name, phone, address, note, isVip ->
                onSaveCustomer(editingCustomer?.id ?: 0L, name, phone, address, note, isVip)
            }
        )
    }

    if (showVipSheet) {
        VipCustomersBottomSheet(
            vipStats = vipStats,
            usePersianDigits = usePersianDigits,
            onSelectCustomer = { id -> selectedCustomerId = id },
            onToggleVip = onToggleCustomerVip,
            onDismiss = { showVipSheet = false }
        )
    }

    if (showTopSheet) {
        TopCustomersBottomSheet(
            allStats = customerStatsList,
            usePersianDigits = usePersianDigits,
            onSelectCustomer = { id -> selectedCustomerId = id },
            onDismiss = { showTopSheet = false }
        )
    }

    if (showNewSheet) {
        NewCustomersBottomSheet(
            newestStats = newestTenStats,
            usePersianDigits = usePersianDigits,
            onSelectCustomer = { id -> selectedCustomerId = id },
            onDismiss = { showNewSheet = false }
        )
    }

    if (selectedStats != null) {
        CustomerDetailBottomSheet(
            stats = selectedStats,
            usePersianDigits = usePersianDigits,
            onEdit = {
                editingCustomer = selectedStats.customer
                selectedCustomerId = null
                showEditorSheet = true
            },
            onDelete = {
                pendingDeleteCustomer = selectedStats.customer
                selectedCustomerId = null
            },
            onPayDebt = { amountText ->
                onRecordDebtPayment(selectedStats.customer.id, amountText)
            },
            onExportInvoicePdf = onExportInvoicePdf,
            onDismiss = { selectedCustomerId = null }
        )
    }

    pendingDeleteCustomer?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCustomer = null },
            title = {
                Text(
                    text = stringResource(R.string.confirm_delete_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.confirm_delete_customer_body, target.name))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer(target.id)
                        pendingDeleteCustomer = null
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
                TextButton(onClick = { pendingDeleteCustomer = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun CustomerSegmentBlock(
    title: String,
    countText: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FintechSurfaceCard(
        onClick = onClick,
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 13.dp),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FintechIconTile(
                icon = icon,
                tint = iconTint,
                containerColor = iconBg,
                size = 38.dp,
                cornerRadius = 13.dp
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CustomerCard(
    stats: CustomerStats,
    usePersianDigits: Boolean,
    onClick: () -> Unit,
    onToggleVip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customer = stats.customer
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(stats.currency.labelRes)
    val allowDec = stats.currency == CurrencyUnit.USD
    val purchaseCountStr = PricingEngine.formatCount(stats.purchaseCount, usePersianDigits)

    var expanded by rememberSaveable(customer.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "customer_card_chevron"
    )

    FintechSurfaceCard(
        modifier = modifier.testTag("customer_card_${customer.id}"),
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Collapsed Header: Icon + Name + Purchase/Debt Pill + Expand Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 13.dp, vertical = 10.dp)
                    .testTag("customer_card_header_${customer.id}"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pastelTileBg = if (customer.isVip) {
                    MockupPastelYellow
                } else if (hero.isDark) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    when ((customer.id % 3L).toInt()) {
                        0 -> MockupPeriwinkleSoft
                        1 -> MockupPastelPink
                        else -> MockupPastelApricot
                    }
                }
                FintechIconTile(
                    icon = if (customer.isVip) Icons.Rounded.Star else Icons.Rounded.Groups,
                    tint = if (customer.isVip) Color(0xFFB45309) else Color(0xFF1A1C22),
                    containerColor = pastelTileBg,
                    size = 40.dp,
                    cornerRadius = MockupRadii.IconTile
                )
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (stats.totalDebt > 0.0) {
                    StatusPillBadge(
                        text = "${PricingEngine.formatMoney(stats.totalDebt, usePersianDigits, allowDec)} $curLabel",
                        backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                        contentColor = MaterialTheme.colorScheme.error
                    )
                } else {
                    StatusPillBadge(
                        text = stringResource(R.string.customer_purchase_count_format, purchaseCountStr),
                        backgroundColor = hero.mintBadgeBg,
                        contentColor = hero.mintBadgeInk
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

            // Expanded Contact Info, Stats, VIP Star & Full Details / Delete Actions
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    if (customer.phone.isNotBlank() || customer.address.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (customer.phone.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Phone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (usePersianDigits) PricingEngine.toPersianDigits(customer.phone) else customer.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (customer.address.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = customer.address,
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.customers_total_purchases),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${PricingEngine.formatMoney(stats.totalPurchases, usePersianDigits, allowDec)} $curLabel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.customers_total_discounts),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = PricingEngine.formatMoney(stats.totalDiscounts, usePersianDigits, allowDec),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.customers_total_debts),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (stats.totalDebt > 0.0) {
                                    PricingEngine.formatMoney(stats.totalDebt, usePersianDigits, allowDec)
                                } else {
                                    stringResource(R.string.customer_debt_zero)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (stats.totalDebt > 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onClick,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("customer_open_detail_${customer.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.customer_open_details_button),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onToggleVip,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("customer_toggle_vip_${customer.id}")
                        ) {
                            Icon(
                                imageVector = if (customer.isVip) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = stringResource(R.string.customers_vip_toggle_title),
                                tint = if (customer.isVip) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
