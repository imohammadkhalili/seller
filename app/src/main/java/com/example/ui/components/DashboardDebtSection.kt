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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.DashboardDebtSummary
import com.example.model.WarehouseItem
import com.example.ui.theme.LocalHeroGradientColors
import kotlin.math.abs

enum class PayableFilterTab {
    ALL,
    OVERDUE,
    UPCOMING
}

@Composable
fun DashboardDebtOverviewCard(
    summary: DashboardDebtSummary,
    usePersianDigits: Boolean,
    onOpenReceivables: () -> Unit,
    onOpenPayables: (PayableFilterTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(summary.currency.labelRes)
    val allowDec = summary.currency == CurrencyUnit.USD

    val receivablesStr = PricingEngine.formatMoney(summary.totalReceivables, usePersianDigits, allowDec)
    val payablesStr = PricingEngine.formatMoney(summary.totalPayables, usePersianDigits, allowDec)
    val overdueStr = PricingEngine.formatMoney(summary.overduePayables, usePersianDigits, allowDec)
    val upcomingStr = PricingEngine.formatMoney(summary.upcomingPayables, usePersianDigits, allowDec)

    val recCountStr = PricingEngine.formatCount(summary.receivableCustomerCount, usePersianDigits)
    val payCountStr = PricingEngine.formatCount(summary.payableCount, usePersianDigits)
    val overdueCountStr = PricingEngine.formatCount(summary.overdueCount, usePersianDigits)
    val upcomingCountStr = PricingEngine.formatCount(summary.upcomingCount, usePersianDigits)
    val nextDueDate = summary.upcomingItems.firstOrNull()?.dueDate.orEmpty()

    val totalBalanceVolume = (summary.totalReceivables + summary.totalPayables).coerceAtLeast(1.0)
    val recProgress = (summary.totalReceivables / totalBalanceVolume).toFloat().coerceIn(0f, 1f)
    val payProgress = (summary.totalPayables / totalBalanceVolume).toFloat().coerceIn(0f, 1f)

    FrostedBentoContainer(
        modifier = modifier.testTag("dashboard_debt_overview_card"),
        cornerRadius = MockupRadii.FeatureCard,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FintechIconTile(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        tint = MaterialTheme.colorScheme.onSurface,
                        containerColor = if (hero.isDark) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            Color.White.copy(alpha = 0.88f)
                        },
                        size = 36.dp,
                        cornerRadius = MockupRadii.IconTile
                    )
                    Text(
                        text = stringResource(R.string.dashboard_debt_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (summary.overdueCount > 0) {
                    StatusPillBadge(
                        text = "${stringResource(R.string.dashboard_overdue_debt_title)}: $overdueCountStr",
                        backgroundColor = hero.coralBadgeBg,
                        contentColor = hero.coralBadgeInk
                    )
                } else {
                    MockupDeltaPill(
                        text = stringResource(R.string.customer_debt_zero),
                        cobaltStyle = false
                    )
                }
            }

            // Comparison Progress Bars (Mockup Screen 2 bottom summary style)
            if (summary.totalReceivables > 0.0 || summary.totalPayables > 0.0) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (hero.isDark) MaterialTheme.colorScheme.surfaceContainerLow
                            else Color.White.copy(alpha = 0.72f)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_receivables_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$receivablesStr $curLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    MiniGradientProgressBar(
                        progress = recProgress,
                        startColor = hero.periwinkleBar,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        height = 6.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_payables_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$payablesStr $curLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    MiniGradientProgressBar(
                        progress = payProgress,
                        startColor = hero.peachBar,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        height = 6.dp
                    )
                }
            }

            // Primary Row: بستانکاری (Receivables) & بدهکاری (Payables)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DebtMetricTile(
                    title = stringResource(R.string.dashboard_receivables_title),
                    amountText = "$receivablesStr $curLabel",
                    subtitle = if (summary.receivableCustomerCount > 0) {
                        stringResource(R.string.dashboard_receivables_subtitle, recCountStr)
                    } else {
                        stringResource(R.string.dashboard_receivables_none)
                    },
                    icon = Icons.Rounded.ArrowDownward,
                    iconBg = hero.growthMintBg,
                    iconTint = hero.growthMintInk,
                    valueColor = hero.growthMintInk,
                    onClick = onOpenReceivables,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_receivables_tile")
                )

                DebtMetricTile(
                    title = stringResource(R.string.dashboard_payables_title),
                    amountText = "$payablesStr $curLabel",
                    subtitle = if (summary.payableCount > 0) {
                        stringResource(R.string.dashboard_payables_subtitle, payCountStr)
                    } else {
                        stringResource(R.string.dashboard_payables_none)
                    },
                    icon = Icons.Rounded.ArrowUpward,
                    iconBg = hero.peachTileStart,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    onClick = { onOpenPayables(PayableFilterTab.ALL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_payables_tile")
                )
            }

            // Secondary Row: بدهی سررسید شده (Overdue) & بدهی در راه (Upcoming)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val hasOverdue = summary.overdueCount > 0
                DueStatusMiniTile(
                    title = stringResource(R.string.dashboard_overdue_debt_title),
                    amountText = "$overdueStr $curLabel",
                    metaText = stringResource(R.string.dashboard_debt_items_count_format, overdueCountStr),
                    icon = Icons.Rounded.WarningAmber,
                    containerColor = if (hasOverdue) {
                        hero.coralBadgeBg
                    } else {
                        if (hero.isDark) MaterialTheme.colorScheme.surfaceContainerLow else Color.White.copy(alpha = 0.78f)
                    },
                    borderColor = if (hasOverdue) hero.coralBadgeInk.copy(alpha = 0.28f) else hero.glassBorder,
                    accentColor = if (hasOverdue) hero.coralBadgeInk else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { onOpenPayables(PayableFilterTab.OVERDUE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_overdue_debt_tile")
                )

                val hasUpcoming = summary.upcomingCount > 0
                val upcomingMeta = if (hasUpcoming && nextDueDate.isNotBlank()) {
                    stringResource(
                        R.string.dashboard_debt_next_due_format,
                        JalaliCalendar.formatDateForDisplay(nextDueDate, usePersianDigits)
                    )
                } else {
                    stringResource(R.string.dashboard_debt_items_count_format, upcomingCountStr)
                }
                DueStatusMiniTile(
                    title = stringResource(R.string.dashboard_upcoming_debt_title),
                    amountText = "$upcomingStr $curLabel",
                    metaText = upcomingMeta,
                    icon = Icons.Rounded.Schedule,
                    containerColor = if (hasUpcoming) {
                        hero.peachTileEnd
                    } else {
                        if (hero.isDark) MaterialTheme.colorScheme.surfaceContainerLow else Color.White.copy(alpha = 0.78f)
                    },
                    borderColor = if (hasUpcoming) hero.peachBar.copy(alpha = 0.65f) else hero.glassBorder,
                    accentColor = if (hasUpcoming) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { onOpenPayables(PayableFilterTab.UPCOMING) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_upcoming_debt_tile")
                )
            }
        }
    }
}

@Composable
private fun DebtMetricTile(
    title: String,
    amountText: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MockupRadii.Card),
        color = if (hero.isDark) MaterialTheme.colorScheme.surfaceContainerLow else Color.White.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, hero.glassBorder),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                FintechIconTile(
                    icon = icon,
                    tint = iconTint,
                    containerColor = iconBg,
                    size = 28.dp,
                    cornerRadius = 10.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DueStatusMiniTile(
    title: String,
    amountText: String,
    metaText: String,
    icon: ImageVector,
    containerColor: Color,
    borderColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MockupRadii.Card),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metaText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierPayablesSheet(
    summary: DashboardDebtSummary,
    initialFilter: PayableFilterTab,
    usePersianDigits: Boolean,
    onSettleItem: (Long) -> Unit,
    onNavigateToWarehouse: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val todayIso = remember { JalaliCalendar.today().toIsoLikeString() }
    val hero = LocalHeroGradientColors.current

    val displayedItems = remember(summary, activeFilter) {
        when (activeFilter) {
            PayableFilterTab.ALL -> summary.overdueItems + summary.upcomingItems
            PayableFilterTab.OVERDUE -> summary.overdueItems
            PayableFilterTab.UPCOMING -> summary.upcomingItems
        }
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.dashboard_payables_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 3-pill filter row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        PayableFilterTab.ALL to R.string.dashboard_payables_filter_all,
                        PayableFilterTab.OVERDUE to R.string.dashboard_payables_filter_overdue,
                        PayableFilterTab.UPCOMING to R.string.dashboard_payables_filter_upcoming
                    )
                    tabs.forEach { (tab, labelRes) ->
                        val selected = activeFilter == tab
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { activeFilter = tab }
                                .padding(vertical = 9.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (displayedItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FintechIconTile(
                            icon = Icons.Rounded.EventAvailable,
                            tint = hero.mintBadgeInk,
                            containerColor = hero.mintBadgeBg,
                            size = 48.dp,
                            cornerRadius = 15.dp
                        )
                        Text(
                            text = stringResource(R.string.dashboard_payables_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onNavigateToWarehouse()
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.dashboard_go_to_warehouse))
                        }
                    }
                }
            } else {
                displayedItems.forEach { item ->
                    SupplierPayableRow(
                        item = item,
                        todayIso = todayIso,
                        usePersianDigits = usePersianDigits,
                        onSettle = { onSettleItem(item.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SupplierPayableRow(
    item: WarehouseItem,
    todayIso: String,
    usePersianDigits: Boolean,
    onSettle: () -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(item.currency.labelRes)
    val allowDec = item.currency == CurrencyUnit.USD
    val amountStr = PricingEngine.formatMoney(item.effectiveCreditAmount, usePersianDigits, allowDec)
    val dueDisplay = if (item.dueDate.isNotBlank()) {
        JalaliCalendar.formatDateForDisplay(item.dueDate, usePersianDigits)
    } else "—"

    val dayDiff = if (item.dueDate.isNotBlank()) {
        JalaliCalendar.daysBetween(todayIso, item.dueDate)
    } else 1
    val isOverdue = item.dueDate.isNotBlank() && dayDiff <= 0
    val timingBadge = when {
        item.dueDate.isBlank() -> stringResource(R.string.purchase_type_credit)
        dayDiff == 0 -> stringResource(R.string.dashboard_due_today_label)
        dayDiff < 0 -> stringResource(
            R.string.dashboard_days_overdue_format,
            PricingEngine.formatCount(abs(dayDiff), usePersianDigits)
        )
        else -> stringResource(
            R.string.dashboard_days_remaining_format,
            PricingEngine.formatCount(dayDiff, usePersianDigits)
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverdue) hero.coralBadgeInk.copy(alpha = 0.30f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = item.supplierName.ifBlank { stringResource(R.string.dashboard_supplier_unknown) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                StatusPillBadge(
                    text = timingBadge,
                    backgroundColor = if (isOverdue) hero.coralBadgeBg else hero.shade2BadgeBg,
                    contentColor = if (isOverdue) hero.coralBadgeInk else hero.shade2BadgeInk
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$amountStr $curLabel",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isOverdue) hero.coralBadgeInk else MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.warehouse_badge_credit_due_format, dueDisplay),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onSettle,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.warehouse_settle_supplier_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
