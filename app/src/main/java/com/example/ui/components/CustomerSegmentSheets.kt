package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.CustomerStats
import com.example.ui.theme.LocalHeroGradientColors

private enum class TopCustomerSortMode {
    BY_AMOUNT,
    BY_COUNT
}

private val MedalGoldColor = Color(0xFFF59E0B)
private val MedalGoldBg = Color(0xFFFEF3C7)
private val MedalSilverColor = Color(0xFF64748B)
private val MedalSilverBg = Color(0xFFE2E8F0)
private val MedalBronzeColor = Color(0xFFB45309)
private val MedalBronzeBg = Color(0xFFFED7AA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VipCustomersBottomSheet(
    vipStats: List<CustomerStats>,
    usePersianDigits: Boolean,
    onSelectCustomer: (Long) -> Unit,
    onToggleVip: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hero = LocalHeroGradientColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = hero.sheetScrim,
        shape = RoundedCornerShape(topStart = MockupRadii.SheetTop, topEnd = MockupRadii.SheetTop),
        dragHandle = { MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("vip_customers_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FintechIconTile(
                    icon = Icons.Rounded.Star,
                    tint = MedalGoldColor,
                    containerColor = MedalGoldBg,
                    size = 40.dp,
                    cornerRadius = MockupRadii.IconTile
                )
                Text(
                    text = stringResource(R.string.customers_vip_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (vipStats.isEmpty()) {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.Card,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.customers_vip_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                vipStats.forEach { stats ->
                    val curLabel = stringResource(stats.currency.labelRes)
                    val allowDec = stats.currency == CurrencyUnit.USD
                    val countStr = PricingEngine.formatCount(stats.purchaseCount, usePersianDigits)
                    val totalStr = PricingEngine.formatMoney(stats.totalPurchases, usePersianDigits, allowDec)

                    Surface(
                        shape = RoundedCornerShape(MockupRadii.InputPill),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(MockupRadii.InputPill))
                            .clickable {
                                onDismiss()
                                onSelectCustomer(stats.customer.id)
                            }
                            .testTag("vip_customer_row_${stats.customer.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = { onToggleVip(stats.customer.id, false) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = stringResource(R.string.customers_vip_toggle_title),
                                    tint = MedalGoldColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stats.customer.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stringResource(R.string.customer_purchase_count_format, countStr)} • $totalStr $curLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopCustomersBottomSheet(
    allStats: List<CustomerStats>,
    usePersianDigits: Boolean,
    onSelectCustomer: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hero = LocalHeroGradientColors.current
    var sortMode by remember { mutableStateOf(TopCustomerSortMode.BY_AMOUNT) }

    val topTen = remember(allStats, sortMode) {
        val sorted = when (sortMode) {
            TopCustomerSortMode.BY_AMOUNT -> allStats
                .filter { it.totalPurchases > 0.0 || it.purchaseCount > 0 }
                .sortedWith(
                    compareByDescending<CustomerStats> { it.totalPurchases }
                        .thenByDescending { it.purchaseCount }
                )

            TopCustomerSortMode.BY_COUNT -> allStats
                .filter { it.purchaseCount > 0 || it.totalPurchases > 0.0 }
                .sortedWith(
                    compareByDescending<CustomerStats> { it.purchaseCount }
                        .thenByDescending { it.totalPurchases }
                )
        }
        sorted.take(10)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = hero.sheetScrim,
        shape = RoundedCornerShape(topStart = MockupRadii.SheetTop, topEnd = MockupRadii.SheetTop),
        dragHandle = { MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("top_customers_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FintechIconTile(
                    icon = Icons.Rounded.EmojiEvents,
                    tint = Color(0xFF545CEB),
                    containerColor = Color(0xFFEEF0FF),
                    size = 40.dp,
                    cornerRadius = MockupRadii.IconTile
                )
                Text(
                    text = stringResource(R.string.customers_top_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Toggle between Purchase Amount & Purchase Count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadioDotCapsuleChip(
                    label = stringResource(R.string.customers_top_sort_amount),
                    selected = sortMode == TopCustomerSortMode.BY_AMOUNT,
                    onClick = { sortMode = TopCustomerSortMode.BY_AMOUNT },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("top_customers_sort_amount")
                )
                RadioDotCapsuleChip(
                    label = stringResource(R.string.customers_top_sort_count),
                    selected = sortMode == TopCustomerSortMode.BY_COUNT,
                    onClick = { sortMode = TopCustomerSortMode.BY_COUNT },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("top_customers_sort_count")
                )
            }

            if (topTen.isEmpty()) {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.Card,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.customers_top_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                topTen.forEachIndexed { index, stats ->
                    val rank = index + 1
                    val rankStr = PricingEngine.formatCount(rank, usePersianDigits)
                    val curLabel = stringResource(stats.currency.labelRes)
                    val allowDec = stats.currency == CurrencyUnit.USD
                    val totalStr = PricingEngine.formatMoney(stats.totalPurchases, usePersianDigits, allowDec)
                    val countStr = PricingEngine.formatCount(stats.purchaseCount, usePersianDigits)

                    val (badgeBg, badgeTint, hasMedal) = when (rank) {
                        1 -> Triple(MedalGoldBg, MedalGoldColor, true)
                        2 -> Triple(MedalSilverBg, MedalSilverColor, true)
                        3 -> Triple(MedalBronzeBg, MedalBronzeColor, true)
                        else -> Triple(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            false
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(MockupRadii.InputPill),
                        color = if (hasMedal) badgeBg.copy(alpha = if (hero.isDark) 0.14f else 0.35f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (hasMedal) 1.2.dp else 1.dp,
                            color = if (hasMedal) badgeTint.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(MockupRadii.InputPill))
                            .clickable {
                                onDismiss()
                                onSelectCustomer(stats.customer.id)
                            }
                            .testTag("top_customer_rank_$rank")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Medal for #1, #2, #3; clean circular rank for #4..#10
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(badgeBg)
                            ) {
                                if (hasMedal) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Rounded.WorkspacePremium,
                                            contentDescription = null,
                                            tint = badgeTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = rankStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = badgeTint
                                        )
                                    }
                                } else {
                                    Text(
                                        text = rankStr,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeTint
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = stats.customer.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (stats.customer.isVip) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = MedalGoldColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.customer_purchase_count_format, countStr),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = "$totalStr $curLabel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (hasMedal) badgeTint else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCustomersBottomSheet(
    newestStats: List<CustomerStats>,
    usePersianDigits: Boolean,
    onSelectCustomer: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hero = LocalHeroGradientColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = hero.sheetScrim,
        shape = RoundedCornerShape(topStart = MockupRadii.SheetTop, topEnd = MockupRadii.SheetTop),
        dragHandle = { MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("new_customers_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FintechIconTile(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = Color(0xFF10B981),
                    containerColor = Color(0xFFD1FAE5),
                    size = 40.dp,
                    cornerRadius = MockupRadii.IconTile
                )
                Text(
                    text = stringResource(R.string.customers_new_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (newestStats.isEmpty()) {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.Card,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.customers_new_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                newestStats.forEachIndexed { idx, stats ->
                    val numStr = PricingEngine.formatCount(idx + 1, usePersianDigits)
                    val countStr = PricingEngine.formatCount(stats.purchaseCount, usePersianDigits)

                    Surface(
                        shape = RoundedCornerShape(MockupRadii.InputPill),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(MockupRadii.InputPill))
                            .clickable {
                                onDismiss()
                                onSelectCustomer(stats.customer.id)
                            }
                            .testTag("new_customer_row_${stats.customer.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD1FAE5))
                            ) {
                                Text(
                                    text = numStr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF047857)
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = stats.customer.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (stats.customer.isVip) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = MedalGoldColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                if (stats.customer.phone.isNotBlank()) {
                                    Text(
                                        text = if (usePersianDigits) PricingEngine.toPersianDigits(stats.customer.phone) else stats.customer.phone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            StatusPillBadge(
                                text = stringResource(R.string.customer_purchase_count_format, countStr),
                                backgroundColor = hero.mintBadgeBg,
                                contentColor = hero.mintBadgeInk
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
