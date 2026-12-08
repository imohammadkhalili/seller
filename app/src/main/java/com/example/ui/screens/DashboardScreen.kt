package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.model.Customer
import com.example.model.DashboardPeriod
import com.example.model.DashboardReport
import com.example.model.PurchaseInvoice
import com.example.model.SaleRecord
import com.example.model.WarehouseItem
import com.example.ui.components.BentoKpiTile
import com.example.ui.components.DashboardDebtOverviewCard
import com.example.ui.components.DiagonalHatchedCard
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.MinimalChartSeries
import com.example.ui.components.MockupCapsuleBarChart
import com.example.ui.components.MockupDeltaPill
import com.example.ui.components.MockupRadii
import com.example.ui.components.PayableFilterTab
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.SupplierPayablesSheet
import com.example.ui.theme.LocalHeroGradientColors

private enum class DashboardChartSeriesKey(val tag: String) {
    TOTAL_SALES("total_sales"),
    CASH("cash"),
    INSTALLMENT("installment"),
    PROFIT("profit"),
    FEES("fees"),
    TX_COUNT("tx_count")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    report: DashboardReport,
    warehouseItems: List<WarehouseItem>,
    customers: List<Customer>,
    sales: List<SaleRecord>,
    purchaseInvoices: List<PurchaseInvoice>,
    defaultCurrency: CurrencyUnit,
    storeName: String,
    todayDisplay: String,
    lowStockThreshold: Int,
    usePersianDigits: Boolean,
    onOpenMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectPeriod: (DashboardPeriod) -> Unit,
    onApplyCustomRange: (startDate: String, endDate: String) -> Unit,
    onSetSupplierSettled: (Long, Boolean) -> Unit,
    onNavigateToWarehouse: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }
    var payablesSheetFilter by remember { mutableStateOf<PayableFilterTab?>(null) }

    val lowStockItems = remember(warehouseItems, lowStockThreshold) {
        warehouseItems.filter { it.stockQuantity < lowStockThreshold }
            .sortedBy { it.stockQuantity }
    }
    val debtSummary = remember(warehouseItems, customers, sales, purchaseInvoices, defaultCurrency) {
        PricingEngine.computeDashboardDebtSummary(
            warehouseItems = warehouseItems,
            customers = customers,
            sales = sales,
            defaultCurrency = defaultCurrency,
            purchaseInvoices = purchaseInvoices
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 0.dp,
                end = 0.dp,
                top = 6.dp,
                bottom = 122.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Unified Period Pills + Start/End Date Box
            item(key = "period_selector") {
                val hero = LocalHeroGradientColors.current
                val startDisplay = JalaliCalendar.formatDateForDisplay(report.startDate, usePersianDigits)
                val endDisplay = JalaliCalendar.formatDateForDisplay(report.endDate, usePersianDigits)
                val isCustomRangeActive = report.period == DashboardPeriod.CUSTOM

                FrostedBentoContainer(
                    cornerRadius = MockupRadii.FeatureCard,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .widthIn(max = 680.dp)
                        .testTag("dashboard_from_to_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardPeriodStrip(
                            selectedPeriod = report.period,
                            onSelectPeriod = onSelectPeriod,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_period_selector")
                        )

                        HorizontalDivider(color = hero.glassBorder.copy(alpha = 0.65f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DateEndpointBox(
                                label = stringResource(R.string.dashboard_from_date_label),
                                dateValue = startDisplay,
                                highlighted = isCustomRangeActive,
                                onClick = { pickingStartDate = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_start_date_box")
                            )
                            DateEndpointBox(
                                label = stringResource(R.string.dashboard_to_date_label),
                                dateValue = endDisplay,
                                highlighted = isCustomRangeActive,
                                onClick = { pickingEndDate = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_end_date_box")
                            )
                        }
                    }
                }
            }

            // 2. Signature 2x2 Frosted Bento Analytics Card (Mockup Screen 1 & 3)
            item(key = "analytics_bento") {
                DashboardAnalyticsBentoCard(
                    report = report,
                    usePersianDigits = usePersianDigits,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .widthIn(max = 680.dp)
                )
            }

            // 3. Signature Capsule Bar Analytics Card (Mockup Screen 2)
            item(key = "sales_chart") {
                SalesSplineReportCard(
                    report = report,
                    usePersianDigits = usePersianDigits,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .widthIn(max = 680.dp)
                )
            }

            // 4. Payables & Receivables + Comparison Progress Card
            item(key = "debt_overview") {
                DashboardDebtOverviewCard(
                    summary = debtSummary,
                    usePersianDigits = usePersianDigits,
                    onOpenReceivables = onNavigateToCustomers,
                    onOpenPayables = { filterTab -> payablesSheetFilter = filterTab },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .widthIn(max = 680.dp)
                )
            }

            // 5. Low-Stock Alert Card when items are below threshold
            if (lowStockItems.isNotEmpty()) {
                item(key = "low_stock_alert") {
                    val countStr = PricingEngine.formatCount(lowStockItems.size, usePersianDigits)
                    val threshStr = PricingEngine.formatCount(lowStockThreshold, usePersianDigits)
                    val hero = LocalHeroGradientColors.current

                    FintechSurfaceCard(
                        onClick = onNavigateToWarehouse,
                        cornerRadius = MockupRadii.FeatureCard,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .widthIn(max = 680.dp)
                            .testTag("dashboard_low_stock_banner")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FintechIconTile(
                                    icon = Icons.Rounded.WarningAmber,
                                    tint = hero.coralBadgeInk,
                                    containerColor = hero.coralBadgeBg,
                                    size = 42.dp,
                                    cornerRadius = MockupRadii.IconTile
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.dashboard_low_stock_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = hero.coralBadgeInk
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.dashboard_low_stock_alert_format,
                                            countStr,
                                            threshStr
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                lowStockItems.take(6).forEach { lowItem ->
                                    val qtyStr = PricingEngine.formatCount(lowItem.stockQuantity, usePersianDigits)
                                    StatusPillBadge(
                                        text = stringResource(
                                            R.string.dashboard_low_stock_item_format,
                                            lowItem.name,
                                            qtyStr
                                        ),
                                        backgroundColor = hero.coralBadgeBg,
                                        contentColor = hero.coralBadgeInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickingStartDate) {
        JalaliDatePickerDialog(
            initialDateIso = report.startDate,
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingStartDate = false },
            onDateSelected = { pickedStart ->
                val adjustedEnd = if (pickedStart > report.endDate) pickedStart else report.endDate
                onApplyCustomRange(pickedStart, adjustedEnd)
            }
        )
    }

    if (pickingEndDate) {
        JalaliDatePickerDialog(
            initialDateIso = report.endDate,
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingEndDate = false },
            onDateSelected = { pickedEnd ->
                val adjustedStart = if (pickedEnd < report.startDate) pickedEnd else report.startDate
                onApplyCustomRange(adjustedStart, pickedEnd)
            }
        )
    }

    payablesSheetFilter?.let { filter ->
        SupplierPayablesSheet(
            summary = debtSummary,
            initialFilter = filter,
            usePersianDigits = usePersianDigits,
            onSettleItem = { itemId -> onSetSupplierSettled(itemId, true) },
            onNavigateToWarehouse = onNavigateToWarehouse,
            onDismiss = { payablesSheetFilter = null }
        )
    }
}

@Composable
private fun DashboardAnalyticsBentoCard(
    report: DashboardReport,
    usePersianDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val summary = report.summary
    val currencyLabel = stringResource(report.currency.labelRes)
    val allowDec = report.currency == CurrencyUnit.USD

    val salesStr = PricingEngine.formatMoney(summary.totalRevenue, usePersianDigits, allowDec)
    val cashStr = PricingEngine.formatMoney(summary.totalCashSalesRevenue, usePersianDigits, allowDec)
    val instStr = PricingEngine.formatMoney(summary.totalInstallmentSalesRevenue, usePersianDigits, allowDec)
    val profitStr = PricingEngine.formatMoney(summary.totalProfit, usePersianDigits, allowDec)
    val feesStr = PricingEngine.formatMoney(summary.totalGatewayFees, usePersianDigits, allowDec)
    val txCountStr = PricingEngine.formatCount(summary.saleCount, usePersianDigits)
    val unitsStr = PricingEngine.formatCount(summary.totalUnitsSold, usePersianDigits)

    val marginPercent = if (summary.totalRevenue > 0.0) {
        (summary.totalProfit / summary.totalRevenue) * 100.0
    } else 0.0
    val marginStr = PricingEngine.formatPercent(marginPercent.coerceIn(-999.0, 999.0), usePersianDigits)

    val startDisplay = JalaliCalendar.formatDateForDisplay(report.startDate, usePersianDigits)
    val endDisplay = JalaliCalendar.formatDateForDisplay(report.endDate, usePersianDigits)
    val periodLabel = if (report.startDate == report.endDate) {
        startDisplay
    } else {
        "$startDisplay تا $endDisplay"
    }

    FrostedBentoContainer(
        cornerRadius = MockupRadii.FeatureCard,
        warmCornerGlow = true,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        text = stringResource(R.string.dashboard_overview_insights),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                MockupDeltaPill(
                    text = "↗ $marginStr٪ ${stringResource(R.string.dashboard_profit_margin_ring_label)}",
                    cobaltStyle = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoKpiTile(
                    title = stringResource(R.string.sales_total_revenue),
                    value = "$salesStr $currencyLabel",
                    subtitle = stringResource(R.string.dashboard_cash_ratio_subtitle, cashStr, instStr),
                    icon = Icons.Rounded.Payments,
                    highlightedPeach = true,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    valueTestTag = "dashboard_sales_value",
                    modifier = Modifier.weight(1f)
                )
                BentoKpiTile(
                    title = stringResource(R.string.dashboard_profit_label),
                    value = "$profitStr $currencyLabel",
                    subtitle = "$marginStr٪ ${stringResource(R.string.dashboard_profit_margin_ring_label)}",
                    icon = Icons.Rounded.TrendingUp,
                    highlightedPeach = false,
                    valueColor = if (summary.totalProfit < 0.0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        hero.growthMintInk
                    },
                    valueTestTag = "dashboard_profit_value",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoKpiTile(
                    title = stringResource(R.string.nav_transactions),
                    value = stringResource(R.string.dashboard_transactions_count_format, txCountStr),
                    subtitle = stringResource(R.string.sales_qty_badge_format, unitsStr),
                    icon = Icons.Rounded.ReceiptLong,
                    highlightedPeach = false,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                BentoKpiTile(
                    title = stringResource(R.string.dashboard_gateway_fees_label),
                    value = if (summary.totalGatewayFees > 0.0) {
                        "-$feesStr $currencyLabel"
                    } else {
                        "$feesStr $currencyLabel"
                    },
                    subtitle = stringResource(R.string.tx_gateway_label),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    highlightedPeach = false,
                    valueColor = if (summary.totalGatewayFees > 0.0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    valueTestTag = "dashboard_gateway_fees_value",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Obsidian-pill / frosted pill selector matching the top period filter pills in Screen 2.
 */
@Composable
private fun DashboardPeriodStrip(
    selectedPeriod: DashboardPeriod,
    onSelectPeriod: (DashboardPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val periods = listOf(
        DashboardPeriod.DAILY,
        DashboardPeriod.WEEKLY,
        DashboardPeriod.MONTHLY
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        periods.forEach { period ->
            val selected = selectedPeriod == period
            val pillShape = RoundedCornerShape(50)
            val primaryColor = MaterialTheme.colorScheme.primary
            val inactiveColor = when {
                hero.isAmoled -> MaterialTheme.colorScheme.surfaceContainerLow
                hero.isDark -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
                else -> Color.White.copy(alpha = 0.88f)
            }
            val bgColor by animateColorAsState(
                targetValue = if (selected) primaryColor else inactiveColor,
                label = "period_pill_bg"
            )
            val shadowMod = if (selected && !hero.isAmoled) {
                Modifier.shadow(
                    elevation = if (hero.isDark) 5.dp else 10.dp,
                    shape = pillShape,
                    ambientColor = primaryColor.copy(alpha = 0.24f),
                    spotColor = primaryColor.copy(alpha = 0.36f)
                )
            } else Modifier

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .then(shadowMod)
                    .clip(pillShape)
                    .background(bgColor)
                    .then(
                        if (!selected) {
                            Modifier.border(1.dp, hero.glassBorder, pillShape)
                        } else Modifier
                    )
                    .clickable { onSelectPeriod(period) }
                    .padding(vertical = 10.dp, horizontal = 8.dp)
                    .testTag("period_${period.name.lowercase()}")
            ) {
                Text(
                    text = stringResource(period.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DateEndpointBox(
    label: String,
    dateValue: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MockupRadii.InputPill),
        color = if (highlighted) {
            hero.peachTileStart.copy(alpha = if (hero.isDark) 0.42f else 0.72f)
        } else {
            if (hero.isDark) MaterialTheme.colorScheme.surfaceContainerLow else Color.White.copy(alpha = 0.86f)
        },
        border = BorderStroke(
            width = if (highlighted) 1.4.dp else 1.dp,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                hero.glassBorder
            }
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FintechIconTile(
                icon = Icons.Rounded.CalendarMonth,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                size = 32.dp,
                cornerRadius = 11.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = dateValue,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SalesSplineReportCard(
    report: DashboardReport,
    usePersianDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val points = report.chartPoints
    val currencyLabel = stringResource(report.currency.labelRes)
    val allowDec = report.currency == CurrencyUnit.USD

    var activeSeries by remember {
        mutableStateOf(
            setOf(
                DashboardChartSeriesKey.TOTAL_SALES,
                DashboardChartSeriesKey.PROFIT
            )
        )
    }

    val totalSalesColor = hero.periwinkleBar
    val cashColor = Color(0xFF0EA5E9)
    val installmentColor = Color(0xFF545CEB)
    val profitColor = Color(0xFF10B981)
    val feesColor = MaterialTheme.colorScheme.error
    val txCountColor = Color(0xFFF59E0B)

    val seriesList = remember(
        points,
        activeSeries,
        totalSalesColor,
        cashColor,
        installmentColor,
        profitColor,
        feesColor,
        txCountColor
    ) {
        buildList {
            if (DashboardChartSeriesKey.TOTAL_SALES in activeSeries) {
                add(
                    MinimalChartSeries(
                        id = DashboardChartSeriesKey.TOTAL_SALES.tag,
                        values = points.map { it.revenue },
                        color = totalSalesColor,
                        strokeWidthDp = 2.6f
                    )
                )
            }
            if (DashboardChartSeriesKey.CASH in activeSeries) {
                add(
                    MinimalChartSeries(
                        id = DashboardChartSeriesKey.CASH.tag,
                        values = points.map { it.cashRevenue },
                        color = cashColor,
                        strokeWidthDp = 2.4f
                    )
                )
            }
            if (DashboardChartSeriesKey.INSTALLMENT in activeSeries) {
                add(
                    MinimalChartSeries(
                        id = DashboardChartSeriesKey.INSTALLMENT.tag,
                        values = points.map { it.installmentRevenue },
                        color = installmentColor,
                        strokeWidthDp = 2.4f
                    )
                )
            }
            if (DashboardChartSeriesKey.PROFIT in activeSeries) {
                add(
                    MinimalChartSeries(
                        id = DashboardChartSeriesKey.PROFIT.tag,
                        values = points.map { it.profit.coerceAtLeast(0.0) },
                        color = profitColor,
                        strokeWidthDp = 2.4f
                    )
                )
            }
            if (DashboardChartSeriesKey.FEES in activeSeries) {
                add(
                    MinimalChartSeries(
                        id = DashboardChartSeriesKey.FEES.tag,
                        values = points.map { it.gatewayFees },
                        color = feesColor,
                        strokeWidthDp = 2.1f
                    )
                )
            }
            if (DashboardChartSeriesKey.TX_COUNT in activeSeries) {
                add(
                    MinimalChartSeries(
                        id = DashboardChartSeriesKey.TX_COUNT.tag,
                        values = points.map { it.transactionCount.toDouble() },
                        color = txCountColor,
                        strokeWidthDp = 2.1f,
                        normalizeIndependently = true
                    )
                )
            }
        }
    }

    val primaryBarSeries = remember(seriesList) { seriesList.firstOrNull() }
    val overlaySeriesList = remember(seriesList, primaryBarSeries) {
        if (primaryBarSeries == null) emptyList() else seriesList.drop(1)
    }

    val hasAnyReportData = remember(points) {
        points.any { it.revenue > 0.0 || it.transactionCount > 0 || it.gatewayFees > 0.0 }
    }
    val hasActiveSeriesValues = remember(seriesList) {
        seriesList.any { s -> s.values.any { it > 0.0 } }
    }

    val defaultIndex = remember(points) {
        val peakIdx = points.indices.maxByOrNull { points[it].revenue } ?: 0
        if (points.isNotEmpty() && points[peakIdx].revenue > 0.0) peakIdx else points.lastIndex.coerceAtLeast(0)
    }
    var selectedIndex by remember(points) { mutableIntStateOf(defaultIndex) }

    val periodBadgeText = if (report.period == DashboardPeriod.CUSTOM) {
        stringResource(R.string.dashboard_from_to_title)
    } else {
        stringResource(report.period.labelRes)
    }

    FrostedBentoContainer(
        modifier = modifier.testTag("dashboard_sales_chart_card"),
        cornerRadius = MockupRadii.FeatureCard,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        icon = Icons.Rounded.TrendingUp,
                        tint = MaterialTheme.colorScheme.onSurface,
                        containerColor = if (hero.isDark) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            Color.White.copy(alpha = 0.88f)
                        },
                        size = 36.dp,
                        cornerRadius = MockupRadii.IconTile
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.dashboard_chart_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.dashboard_chart_tap_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                MockupDeltaPill(
                    text = periodBadgeText,
                    cobaltStyle = false
                )
            }

            // All 6 Series Toggle Pills in ONE compact horizontal row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_chart_series_toggles"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "series_total_sales") {
                    ChartSeriesTogglePill(
                        label = stringResource(R.string.chart_series_total_sales),
                        color = MaterialTheme.colorScheme.primary,
                        selected = DashboardChartSeriesKey.TOTAL_SALES in activeSeries,
                        onClick = {
                            activeSeries = activeSeries.toggleKey(DashboardChartSeriesKey.TOTAL_SALES)
                        },
                        modifier = Modifier.testTag("chart_toggle_total_sales")
                    )
                }
                item(key = "series_cash") {
                    ChartSeriesTogglePill(
                        label = stringResource(R.string.chart_series_cash),
                        color = cashColor,
                        selected = DashboardChartSeriesKey.CASH in activeSeries,
                        onClick = {
                            activeSeries = activeSeries.toggleKey(DashboardChartSeriesKey.CASH)
                        },
                        modifier = Modifier.testTag("chart_toggle_cash")
                    )
                }
                item(key = "series_installment") {
                    ChartSeriesTogglePill(
                        label = stringResource(R.string.chart_series_installment),
                        color = installmentColor,
                        selected = DashboardChartSeriesKey.INSTALLMENT in activeSeries,
                        onClick = {
                            activeSeries = activeSeries.toggleKey(DashboardChartSeriesKey.INSTALLMENT)
                        },
                        modifier = Modifier.testTag("chart_toggle_installment")
                    )
                }
                item(key = "series_profit") {
                    ChartSeriesTogglePill(
                        label = stringResource(R.string.chart_series_profit),
                        color = profitColor,
                        selected = DashboardChartSeriesKey.PROFIT in activeSeries,
                        onClick = {
                            activeSeries = activeSeries.toggleKey(DashboardChartSeriesKey.PROFIT)
                        },
                        modifier = Modifier.testTag("chart_toggle_profit")
                    )
                }
                item(key = "series_fees") {
                    ChartSeriesTogglePill(
                        label = stringResource(R.string.chart_series_fees),
                        color = feesColor,
                        selected = DashboardChartSeriesKey.FEES in activeSeries,
                        onClick = {
                            activeSeries = activeSeries.toggleKey(DashboardChartSeriesKey.FEES)
                        },
                        modifier = Modifier.testTag("chart_toggle_fees")
                    )
                }
                item(key = "series_tx_count") {
                    ChartSeriesTogglePill(
                        label = stringResource(R.string.chart_series_tx_count),
                        color = txCountColor,
                        selected = DashboardChartSeriesKey.TX_COUNT in activeSeries,
                        onClick = {
                            activeSeries = activeSeries.toggleKey(DashboardChartSeriesKey.TX_COUNT)
                        },
                        modifier = Modifier.testTag("chart_toggle_tx_count")
                    )
                }
            }

            if (!hasAnyReportData || points.isEmpty()) {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.InputPill,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_chart_empty),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (seriesList.isEmpty()) {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.InputPill,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_chart_select_hint),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val inspected = points.getOrNull(selectedIndex)
                val tooltipPrimary = if (inspected != null) {
                    when {
                        activeSeries.size == 1 && DashboardChartSeriesKey.TX_COUNT in activeSeries ->
                            stringResource(
                                R.string.dashboard_transactions_count_format,
                                PricingEngine.formatCount(inspected.transactionCount, usePersianDigits)
                            )
                        activeSeries.size == 1 && DashboardChartSeriesKey.CASH in activeSeries ->
                            "${PricingEngine.formatMoney(inspected.cashRevenue, usePersianDigits, allowDec)} $currencyLabel"
                        activeSeries.size == 1 && DashboardChartSeriesKey.INSTALLMENT in activeSeries ->
                            "${PricingEngine.formatMoney(inspected.installmentRevenue, usePersianDigits, allowDec)} $currencyLabel"
                        activeSeries.size == 1 && DashboardChartSeriesKey.PROFIT in activeSeries ->
                            "${PricingEngine.formatMoney(inspected.profit, usePersianDigits, allowDec)} $currencyLabel"
                        activeSeries.size == 1 && DashboardChartSeriesKey.FEES in activeSeries ->
                            "${PricingEngine.formatMoney(inspected.gatewayFees, usePersianDigits, allowDec)} $currencyLabel"
                        else ->
                            "${PricingEngine.formatMoney(inspected.revenue, usePersianDigits, allowDec)} $currencyLabel"
                    }
                } else ""

                val tooltipSecondary = if (inspected != null) {
                    val extras = buildList {
                        if (DashboardChartSeriesKey.TX_COUNT in activeSeries && activeSeries.size > 1) {
                            add(
                                stringResource(
                                    R.string.dashboard_transactions_count_format,
                                    PricingEngine.formatCount(inspected.transactionCount, usePersianDigits)
                                )
                            )
                        }
                        if (DashboardChartSeriesKey.FEES in activeSeries && activeSeries.size > 1 && inspected.gatewayFees > 0.0) {
                            add("${stringResource(R.string.chart_series_fees)}: ${PricingEngine.formatMoney(inspected.gatewayFees, usePersianDigits, allowDec)}")
                        }
                    }
                    if (extras.isEmpty()) inspected.detailLabel
                    else "${inspected.detailLabel} • ${extras.joinToString(" • ")}"
                } else ""

                MockupCapsuleBarChart(
                    pointCount = points.size,
                    barValues = primaryBarSeries?.values ?: emptyList(),
                    overlaySeriesList = overlaySeriesList,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { selectedIndex = it },
                    floatingBadgeText = if (hasActiveSeriesValues) tooltipPrimary else "",
                    tooltipSecondaryText = if (hasActiveSeriesValues) tooltipSecondary else "",
                    totalHeight = 148.dp,
                    modifier = Modifier.testTag("dashboard_sales_chart_canvas")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.asReversed().forEachIndexed { revIdx, pt ->
                        val actualIdx = points.lastIndex - revIdx
                        val isSelected = actualIdx == selectedIndex
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedIndex = actualIdx }
                        )
                    }
                }
            }
        }
    }
}

private fun Set<DashboardChartSeriesKey>.toggleKey(key: DashboardChartSeriesKey): Set<DashboardChartSeriesKey> {
    return if (key in this) this - key else this + key
}

@Composable
private fun ChartSeriesTogglePill(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(50)
    val contentOnSelected = if (color == MaterialTheme.colorScheme.primary) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        Color.White
    }
    val shadowMod = if (selected && !hero.isAmoled) {
        Modifier.shadow(
            elevation = if (hero.isDark) 3.dp else 8.dp,
            shape = shape,
            ambientColor = color.copy(alpha = 0.22f),
            spotColor = color.copy(alpha = 0.34f)
        )
    } else Modifier

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) color else {
            if (hero.isDark) MaterialTheme.colorScheme.surface else Color.White.copy(alpha = 0.85f)
        },
        border = if (selected) null else BorderStroke(
            width = 1.dp,
            color = hero.glassBorder
        ),
        modifier = modifier.then(shadowMod)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(10.dp)
                    .border(
                        width = 1.4.dp,
                        color = if (selected) contentOnSelected else color.copy(alpha = 0.72f),
                        shape = CircleShape
                    )
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(contentOnSelected)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) contentOnSelected else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

