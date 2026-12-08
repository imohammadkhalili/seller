package com.example.domain

import com.example.model.CurrencyUnit
import com.example.model.DailySalesGroup
import com.example.model.DashboardChartPoint
import com.example.model.DashboardPeriod
import com.example.model.DashboardReport
import com.example.model.DirectCashPriceAnalysis
import com.example.model.ManualInstallmentAnalysis
import com.example.model.MarginMode
import com.example.model.PricingInput
import com.example.model.PricingResult
import com.example.model.PricingValidationError
import com.example.model.SaleRecord
import com.example.model.SaleType
import com.example.model.SalesCurrencySummary
import com.example.model.WarehouseItem
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object PricingEngine {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun normalizeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                '٫' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun sanitizeNumericInput(
        raw: String,
        allowDecimal: Boolean = false,
        maxLength: Int = 14
    ): String {
        val normalized = normalizeDigits(raw).replace('/', '.')
        val sb = StringBuilder()
        var hasDecimal = false
        for (ch in normalized) {
            if (sb.length >= maxLength) break
            when {
                ch in '0'..'9' -> sb.append(ch)
                allowDecimal && ch == '.' && !hasDecimal -> {
                    if (sb.isEmpty()) sb.append('0')
                    sb.append('.')
                    hasDecimal = true
                }
            }
        }
        return sb.toString()
    }

    fun parseAmount(raw: String): Double {
        val cleaned = normalizeDigits(raw)
            .replace("/", ".")
            .replace(",", "")
            .replace("٬", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty() || cleaned == ".") return 0.0
        return cleaned.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }

    fun roundAmount(
        value: Double,
        enabled: Boolean,
        multiple: Long
    ): Double {
        if (!enabled || multiple <= 1L || value <= 0.0) return value
        val step = multiple.toDouble()
        return ((value / step).roundToLong() * step).coerceAtLeast(0.0)
    }

    fun resolveInstallmentPrice(
        item: WarehouseItem,
        defaultRatePercent: Double = item.installmentRatePercent,
        roundingEnabled: Boolean = false,
        roundingMultiple: Long = 1000L
    ): Double {
        if (item.isManualInstallmentPrice && item.installmentPrice > 0.0) {
            return item.installmentPrice
        }
        val effectiveRate = defaultRatePercent.coerceAtLeast(0.0)
        val raw = item.cashPrice * (1.0 + effectiveRate / 100.0)
        return roundAmount(raw, roundingEnabled, roundingMultiple)
    }

    fun analyzeDirectCashPrice(
        totalCost: Double,
        targetCashPrice: Double
    ): DirectCashPriceAnalysis {
        val safeCost = totalCost.coerceAtLeast(0.0)
        val safeCash = targetCashPrice.coerceAtLeast(0.0)
        val marginAmount = safeCash - safeCost
        val markupOnCost = if (safeCost > 0.0) (marginAmount / safeCost) * 100.0 else 0.0
        val grossOnSale = if (safeCash > 0.0) (marginAmount / safeCash) * 100.0 else 0.0
        return DirectCashPriceAnalysis(
            totalCost = safeCost,
            cashPrice = safeCash,
            marginAmount = marginAmount,
            markupPercentOnCost = markupOnCost,
            grossMarginPercentOnSale = grossOnSale
        )
    }

    fun analyzeManualInstallmentPrice(
        cashPrice: Double,
        totalCost: Double,
        targetInstallmentPrice: Double
    ): ManualInstallmentAnalysis {
        val safeCash = cashPrice.coerceAtLeast(0.0)
        val safeCost = totalCost.coerceAtLeast(0.0)
        val safeInst = targetInstallmentPrice.coerceAtLeast(0.0)
        val profitOverCash = safeInst - safeCash
        val markupOverCash = if (safeCash > 0.0) (profitOverCash / safeCash) * 100.0 else 0.0
        val profitOverCost = safeInst - safeCost
        val markupOverCost = if (safeCost > 0.0) (profitOverCost / safeCost) * 100.0 else 0.0
        return ManualInstallmentAnalysis(
            cashPrice = safeCash,
            totalCost = safeCost,
            installmentPrice = safeInst,
            profitOverCashAmount = profitOverCash,
            markupOverCashPercent = markupOverCash,
            profitOverCostAmount = profitOverCost,
            markupOverCostPercent = markupOverCost
        )
    }

    fun calculate(input: PricingInput): PricingResult {
        val purchase = parseAmount(input.purchasePriceText)
        val freightPercent = parseAmount(input.freightPercentText)
        val freightCost = purchase * (freightPercent / 100.0)
        val marginInput = parseAmount(input.marginText)
        val downPayment = parseAmount(input.downPaymentText)
        val totalCost = purchase + freightCost
        val hasInput = purchase > 0.0 || freightPercent > 0.0 || marginInput > 0.0

        val rawMarginAmount: Double
        val rawCashPrice: Double

        when (input.marginMode) {
            MarginMode.FIXED_AMOUNT -> {
                rawMarginAmount = marginInput
                rawCashPrice = totalCost + rawMarginAmount
            }

            MarginMode.MARKUP_PERCENT -> {
                rawMarginAmount = totalCost * (marginInput / 100.0)
                rawCashPrice = totalCost + rawMarginAmount
            }

            MarginMode.GROSS_MARGIN_PERCENT -> {
                if (marginInput >= 100.0) {
                    return PricingResult(
                        purchasePrice = purchase,
                        freightPercent = freightPercent,
                        freightCost = freightCost,
                        totalCost = totalCost,
                        hasInput = hasInput,
                        validationError = PricingValidationError.GROSS_MARGIN_TOO_HIGH
                    )
                }
                rawCashPrice = if (totalCost > 0.0) {
                    totalCost / (1.0 - (marginInput / 100.0))
                } else {
                    0.0
                }
                rawMarginAmount = (rawCashPrice - totalCost).coerceAtLeast(0.0)
            }
        }

        val cashPrice = roundAmount(rawCashPrice, input.roundingEnabled, input.roundingMultiple)
        val marginAmount = if (input.roundingEnabled && abs(cashPrice - rawCashPrice) > 0.001) {
            cashPrice - totalCost
        } else {
            rawMarginAmount
        }

        val safeRate = input.installmentRatePercent.coerceAtLeast(0.0)
        val rawInstallmentMarkup = cashPrice * (safeRate / 100.0)
        val rawInstallmentPrice = cashPrice + rawInstallmentMarkup
        val installmentPrice = roundAmount(rawInstallmentPrice, input.roundingEnabled, input.roundingMultiple)
        val installmentMarkupAmount = if (input.roundingEnabled && abs(installmentPrice - rawInstallmentPrice) > 0.001) {
            installmentPrice - cashPrice
        } else {
            rawInstallmentMarkup
        }

        val markupPercentOnCost = if (totalCost > 0.0) {
            (marginAmount / totalCost) * 100.0
        } else {
            0.0
        }

        val grossMarginPercentOnSale = if (cashPrice > 0.0) {
            (marginAmount / cashPrice) * 100.0
        } else {
            0.0
        }

        val safeMonths = if (input.installmentMonths in PricingInput.ALLOWED_INSTALLMENT_MONTHS) {
            input.installmentMonths
        } else {
            PricingInput.DEFAULT_INSTALLMENT_MONTHS
        }
        val effectiveDownPayment = downPayment.coerceAtMost(installmentPrice)
        val remainingInstallment = (installmentPrice - effectiveDownPayment).coerceAtLeast(0.0)
        val monthlyInstallment = remainingInstallment / safeMonths

        return PricingResult(
            purchasePrice = purchase,
            freightPercent = freightPercent,
            freightCost = freightCost,
            totalCost = totalCost,
            marginAmount = marginAmount,
            cashPrice = cashPrice,
            installmentMarkupAmount = installmentMarkupAmount,
            installmentPrice = installmentPrice,
            markupPercentOnCost = markupPercentOnCost,
            grossMarginPercentOnSale = grossMarginPercentOnSale,
            downPayment = effectiveDownPayment,
            remainingInstallmentAmount = remainingInstallment,
            monthlyInstallment = monthlyInstallment,
            hasInput = hasInput,
            validationError = null
        )
    }

    fun formatMoney(
        value: Double,
        usePersianDigits: Boolean,
        allowDecimals: Boolean = false
    ): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = if (usePersianDigits) '٬' else ','
            decimalSeparator = if (usePersianDigits) '٫' else '.'
        }
        val formatted = if (allowDecimals && abs(value - value.roundToLong()) > 0.005) {
            DecimalFormat("#,##0.##", symbols).format(value)
        } else {
            DecimalFormat("#,##0", symbols).format(value.roundToLong())
        }
        return if (usePersianDigits) toPersianDigits(formatted) else formatted
    }

    fun formatPercent(value: Double, usePersianDigits: Boolean): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            decimalSeparator = if (usePersianDigits) '٫' else '.'
        }
        val pattern = if (abs(value - value.roundToLong()) < 0.05) "#,##0" else "#,##0.#"
        val formatted = DecimalFormat(pattern, symbols).format(value)
        return if (usePersianDigits) toPersianDigits(formatted) else formatted
    }

    fun formatCount(value: Int, usePersianDigits: Boolean): String {
        val raw = value.toString()
        return if (usePersianDigits) toPersianDigits(raw) else raw
    }

    fun summarizeSalesByCurrency(sales: List<SaleRecord>): List<SalesCurrencySummary> {
        if (sales.isEmpty()) return emptyList()
        return sales.groupBy { it.currency }.map { (currency, group) ->
            summarizeGroup(currency, group)
        }
    }

    private fun summarizeGroup(
        currency: CurrencyUnit,
        group: List<SaleRecord>
    ): SalesCurrencySummary {
        val totalUnits = group.sumOf { it.quantity }
        val totalCost = group.sumOf { it.totalCost }
        val totalRevenue = group.sumOf { it.totalSalePrice }
        val totalCashRevenue = group.sumOf { it.effectiveCashPaid }
        val totalInstallmentRevenue = group.sumOf { it.effectiveNonCashPaid }
        val totalGatewayFees = group.sumOf { it.gatewayFeeAmount }
        val totalProfit = group.sumOf { it.totalProfit }
        val profitPercentOnCost = if (totalCost > 0.0) {
            (totalProfit / totalCost) * 100.0
        } else {
            0.0
        }
        val grossMarginPercent = if (totalRevenue > 0.0) {
            (totalProfit / totalRevenue) * 100.0
        } else {
            0.0
        }

        val distinctInvoiceCount = group
            .map { it.invoiceId.ifBlank { "id_${it.id}" } }
            .distinct()
            .size

        return SalesCurrencySummary(
            currency = currency,
            saleCount = distinctInvoiceCount,
            totalUnitsSold = totalUnits,
            totalCost = totalCost,
            totalRevenue = totalRevenue,
            totalCashSalesRevenue = totalCashRevenue,
            totalInstallmentSalesRevenue = totalInstallmentRevenue,
            totalProfit = totalProfit,
            overallProfitPercentOnCost = profitPercentOnCost,
            overallGrossMarginPercent = grossMarginPercent,
            totalGatewayFees = totalGatewayFees
        )
    }

    fun computeDiscountAmount(
        subtotal: Double,
        mode: com.example.model.DiscountMode,
        rawInput: Double
    ): Double {
        if (subtotal <= 0.0 || rawInput <= 0.0) return 0.0
        return when (mode) {
            com.example.model.DiscountMode.FIXED_AMOUNT -> rawInput.coerceIn(0.0, subtotal)
            com.example.model.DiscountMode.PERCENT -> {
                val pct = rawInput.coerceIn(0.0, 100.0)
                (subtotal * (pct / 100.0)).coerceIn(0.0, subtotal)
            }
        }
    }

    fun computeWarehouseValuation(
        items: List<com.example.model.WarehouseItem>,
        defaultCurrency: CurrencyUnit
    ): com.example.model.WarehouseValuation {
        val primaryCurrency = items.firstOrNull { it.currency == defaultCurrency }?.currency
            ?: items.firstOrNull()?.currency
            ?: defaultCurrency
        val sameCur = items.filter { it.currency == primaryCurrency }
        val totalUnits = sameCur.sumOf { it.stockQuantity.coerceAtLeast(0) }
        val totalBuy = sameCur.sumOf { it.stockBuyValue }
        val totalCost = sameCur.sumOf { it.stockTotalCostValue }
        val totalSell = sameCur.sumOf { it.stockSellValue }
        val potentialProfit = (totalSell - totalCost).coerceAtLeast(0.0)
        return com.example.model.WarehouseValuation(
            currency = primaryCurrency,
            productCount = sameCur.size,
            totalUnits = totalUnits,
            totalBuyValue = totalBuy,
            totalCostValue = totalCost,
            totalSellValue = totalSell,
            potentialProfit = potentialProfit
        )
    }

    fun buildCustomerStats(
        customers: List<com.example.model.Customer>,
        sales: List<SaleRecord>,
        defaultCurrency: CurrencyUnit
    ): List<com.example.model.CustomerStats> {
        val salesByCustomer = sales.filter { it.customerId != null }.groupBy { it.customerId!! }
        return customers.map { customer ->
            val customerSales = salesByCustomer[customer.id].orEmpty()
                .sortedByDescending { it.createdAtMillis }
            val activeCurrency = customerSales.firstOrNull { it.currency == defaultCurrency }?.currency
                ?: customerSales.firstOrNull()?.currency
                ?: defaultCurrency
            val currencySales = customerSales.filter { it.currency == activeCurrency }
            val totalPurchases = currencySales.sumOf { it.totalSalePrice }
            val totalDiscounts = currencySales.sumOf { it.discountAmount }
            val rawDebt = currencySales.sumOf { it.debtAmount }
            val remainingDebt = (rawDebt - customer.manualDebtPaid).coerceAtLeast(0.0)
            val distinctInvoices = customerSales
                .map { it.invoiceId.ifBlank { "id_${it.id}" } }
                .distinct()
                .size
            com.example.model.CustomerStats(
                customer = customer,
                purchaseCount = distinctInvoices,
                totalPurchases = totalPurchases,
                totalDiscounts = totalDiscounts,
                totalDebt = remainingDebt,
                currency = activeCurrency,
                sales = customerSales
            )
        }
    }

    fun computeDashboardDebtSummary(
        warehouseItems: List<com.example.model.WarehouseItem>,
        customers: List<com.example.model.Customer>,
        sales: List<SaleRecord>,
        defaultCurrency: CurrencyUnit,
        referenceTodayIso: String = JalaliCalendar.today().toIsoLikeString(),
        purchaseInvoices: List<com.example.model.PurchaseInvoice> = emptyList()
    ): com.example.model.DashboardDebtSummary {
        val todayNorm = JalaliCalendar.normalizeDateString(referenceTodayIso)
        val customerStats = buildCustomerStats(customers, sales, defaultCurrency)

        val openCreditItemsAll = warehouseItems.filter {
            it.purchasePaymentType == com.example.model.PurchasePaymentType.CREDIT &&
                !it.isSupplierSettled &&
                it.effectiveCreditAmount > 0.0
        }
        val openCreditInvoicesAll = purchaseInvoices.filter {
            it.paymentType == com.example.model.PurchasePaymentType.CREDIT &&
                !it.isSettled &&
                it.openCreditAmount > 0.0
        }

        val activeCurrency = openCreditItemsAll.firstOrNull { it.currency == defaultCurrency }?.currency
            ?: openCreditInvoicesAll.firstOrNull { it.currency == defaultCurrency }?.currency
            ?: customerStats.firstOrNull { it.totalDebt > 0.0 && it.currency == defaultCurrency }?.currency
            ?: openCreditItemsAll.firstOrNull()?.currency
            ?: openCreditInvoicesAll.firstOrNull()?.currency
            ?: customerStats.firstOrNull { it.totalDebt > 0.0 }?.currency
            ?: defaultCurrency

        val debtorsInCurrency = customerStats.filter { it.currency == activeCurrency && it.totalDebt > 0.0 }
        val totalReceivables = debtorsInCurrency.sumOf { it.totalDebt }

        val openCreditInCurrency = openCreditItemsAll.filter { it.currency == activeCurrency }
        val overdueItems = openCreditInCurrency
            .filter { item ->
                val due = item.dueDate.trim()
                due.isNotBlank() && JalaliCalendar.normalizeDateString(due) <= todayNorm
            }
            .sortedBy { JalaliCalendar.normalizeDateString(it.dueDate) }

        val upcomingItems = openCreditInCurrency
            .filter { item ->
                val due = item.dueDate.trim()
                due.isBlank() || JalaliCalendar.normalizeDateString(due) > todayNorm
            }
            .sortedBy { item ->
                item.dueDate.trim().ifBlank { "9999/12/29" }.let { JalaliCalendar.normalizeDateString(it) }
            }

        val openInvoicesInCurrency = openCreditInvoicesAll.filter { it.currency == activeCurrency }
        val overdueInvoices = openInvoicesInCurrency.filter { inv ->
            val due = inv.dueDate.trim()
            due.isNotBlank() && JalaliCalendar.normalizeDateString(due) <= todayNorm
        }
        val upcomingInvoices = openInvoicesInCurrency.filter { inv ->
            val due = inv.dueDate.trim()
            due.isBlank() || JalaliCalendar.normalizeDateString(due) > todayNorm
        }

        val overdueTotal = overdueItems.sumOf { it.effectiveCreditAmount } +
            overdueInvoices.sumOf { it.openCreditAmount }
        val upcomingTotal = upcomingItems.sumOf { it.effectiveCreditAmount } +
            upcomingInvoices.sumOf { it.openCreditAmount }

        return com.example.model.DashboardDebtSummary(
            currency = activeCurrency,
            totalReceivables = totalReceivables,
            receivableCustomerCount = debtorsInCurrency.size,
            totalPayables = overdueTotal + upcomingTotal,
            payableCount = openCreditInCurrency.size + openInvoicesInCurrency.size,
            overduePayables = overdueTotal,
            overdueCount = overdueItems.size + overdueInvoices.size,
            upcomingPayables = upcomingTotal,
            upcomingCount = upcomingItems.size + upcomingInvoices.size,
            overdueItems = overdueItems,
            upcomingItems = upcomingItems
        )
    }

    fun buildSupplierStats(
        suppliers: List<com.example.model.Supplier>,
        purchaseInvoices: List<com.example.model.PurchaseInvoice>,
        warehouseItems: List<com.example.model.WarehouseItem>,
        defaultCurrency: CurrencyUnit,
        referenceTodayIso: String = JalaliCalendar.today().toIsoLikeString()
    ): List<com.example.model.SupplierStats> {
        val todayNorm = JalaliCalendar.normalizeDateString(referenceTodayIso)
        val savedByNormalizedName = suppliers.associateBy { it.name.trim().lowercase() }

        // Discover any supplier names referenced in warehouse items or purchase invoices not yet in saved directory
        val virtualNames = buildSet {
            warehouseItems.map { it.supplierName.trim() }
                .filter { it.isNotBlank() }
                .forEach { name ->
                    if (name.lowercase() !in savedByNormalizedName) add(name)
                }
            purchaseInvoices.map { it.supplierName.trim() }
                .filter { it.isNotBlank() }
                .forEach { name ->
                    if (name.lowercase() !in savedByNormalizedName) add(name)
                }
        }

        val allEntries: List<Pair<com.example.model.Supplier, Boolean>> =
            suppliers.map { it to false } +
                virtualNames.mapIndexed { idx, name ->
                    com.example.model.Supplier(
                        id = -(idx + 1L),
                        name = name
                    ) to true
                }

        return allEntries.map { (supplier, isVirtual) ->
            val normName = supplier.name.trim().lowercase()
            val linkedInvoices = purchaseInvoices.filter { inv ->
                (!isVirtual && inv.supplierId == supplier.id) ||
                    (inv.supplierName.trim().lowercase() == normName && normName.isNotEmpty())
            }.sortedByDescending { it.createdAtMillis }

            val linkedWarehouseItems = warehouseItems.filter { item ->
                item.supplierName.trim().lowercase() == normName && normName.isNotEmpty()
            }.sortedByDescending { it.createdAtMillis }

            val activeCurrency = linkedInvoices.firstOrNull()?.currency
                ?: linkedWarehouseItems.firstOrNull()?.currency
                ?: defaultCurrency

            val invoicesTotal = linkedInvoices.sumOf { it.totalAmount }
            // Direct warehouse items (those with creditAmount or purchase history not already represented by invoices)
            val directItemsTotal = if (linkedInvoices.isEmpty()) {
                linkedWarehouseItems.sumOf {
                    if (it.creditAmount > 0.0) it.creditAmount else it.purchasePrice * it.stockQuantity.coerceAtLeast(1)
                }
            } else {
                linkedWarehouseItems
                    .filter { it.purchasePaymentType == com.example.model.PurchasePaymentType.CREDIT }
                    .sumOf { it.effectiveCreditAmount }
            }

            val openInvoiceDebt = linkedInvoices.sumOf { it.openCreditAmount }
            val openWarehouseDebt = linkedWarehouseItems
                .filter { it.purchasePaymentType == com.example.model.PurchasePaymentType.CREDIT && !it.isSupplierSettled }
                .sumOf { it.effectiveCreditAmount }

            val grossDebt = openInvoiceDebt + openWarehouseDebt
            val netDebt = (grossDebt - supplier.manualDebtPaid).coerceAtLeast(0.0)

            val overdueInvoiceDebt = linkedInvoices
                .filter {
                    it.openCreditAmount > 0.0 &&
                        it.dueDate.trim().isNotBlank() &&
                        JalaliCalendar.normalizeDateString(it.dueDate) <= todayNorm
                }
                .sumOf { it.openCreditAmount }
            val overdueWarehouseDebt = linkedWarehouseItems
                .filter {
                    it.purchasePaymentType == com.example.model.PurchasePaymentType.CREDIT &&
                        !it.isSupplierSettled &&
                        it.dueDate.trim().isNotBlank() &&
                        JalaliCalendar.normalizeDateString(it.dueDate) <= todayNorm
                }
                .sumOf { it.effectiveCreditAmount }
            val netOverdueDebt = (overdueInvoiceDebt + overdueWarehouseDebt - supplier.manualDebtPaid)
                .coerceAtLeast(0.0)
                .coerceAtMost(netDebt)

            com.example.model.SupplierStats(
                supplier = supplier,
                isVirtual = isVirtual,
                purchaseCount = linkedInvoices.size + linkedWarehouseItems.size,
                totalPurchases = invoicesTotal + directItemsTotal,
                totalDebt = netDebt,
                overdueDebt = netOverdueDebt,
                currency = activeCurrency,
                invoices = linkedInvoices,
                warehouseItems = linkedWarehouseItems
            )
        }.sortedWith(
            compareByDescending<com.example.model.SupplierStats> { it.totalDebt }
                .thenByDescending { it.totalPurchases }
                .thenBy { it.supplier.name }
        )
    }

    fun buildInvoicePdfData(
        invoiceRecords: List<SaleRecord>,
        customer: com.example.model.Customer?
    ): com.example.model.InvoicePdfData {
        val first = invoiceRecords.first()
        val grossSubtotal = invoiceRecords.sumOf { it.grossSalePrice }
        val totalDiscount = invoiceRecords.sumOf { it.discountAmount }
        val finalTotal = invoiceRecords.sumOf { it.totalSalePrice }
        val cashPaid = invoiceRecords.sumOf { it.effectiveCashPaid }
        val nonCashPaid = invoiceRecords.sumOf { it.effectiveNonCashPaid }
        val debtAmount = invoiceRecords.sumOf { it.debtAmount }
        return com.example.model.InvoicePdfData(
            invoiceId = first.invoiceId.ifBlank { "SL-${first.id}" },
            saleDate = first.saleDate,
            saleTime = first.saleTime,
            customerName = customer?.name ?: first.customerName,
            customerPhone = customer?.phone.orEmpty(),
            customerAddress = customer?.address.orEmpty(),
            customerNote = first.customerNote,
            currency = first.currency,
            items = invoiceRecords,
            grossSubtotal = grossSubtotal,
            totalDiscount = totalDiscount,
            finalTotal = finalTotal,
            cashPaid = cashPaid,
            nonCashPaid = nonCashPaid,
            debtAmount = debtAmount
        )
    }

    fun groupSalesByInvoice(sales: List<SaleRecord>): List<com.example.model.InvoiceTransactionGroup> {
        if (sales.isEmpty()) return emptyList()
        return sales
            .groupBy { it.invoiceId.ifBlank { "id_${it.id}" } }
            .entries
            .map { (groupKey, records) ->
                val sortedItems = records.sortedBy { it.id }
                val first = sortedItems.first()
                val txNumber = first.invoiceId.trim().ifBlank { "SL-${first.id}" }
                com.example.model.InvoiceTransactionGroup(
                    groupKey = groupKey,
                    transactionNumber = txNumber,
                    items = sortedItems
                )
            }
            .sortedByDescending { it.createdAtMillis }
    }

    fun groupSalesByDate(sales: List<SaleRecord>): List<DailySalesGroup> {
        if (sales.isEmpty()) return emptyList()
        return sales
            .groupBy { JalaliCalendar.normalizeDateString(it.saleDate) }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, daySales) ->
                DailySalesGroup(
                    saleDate = dateKey,
                    sales = daySales.sortedByDescending { it.createdAtMillis },
                    summariesByCurrency = summarizeSalesByCurrency(daySales),
                    totalUnitsSold = daySales.sumOf { it.quantity }
                )
            }
    }

    fun buildDashboardReport(
        sales: List<SaleRecord>,
        period: DashboardPeriod,
        customStartDate: String,
        customEndDate: String,
        preferredCurrency: CurrencyUnit,
        usePersianDigits: Boolean,
        referenceTodayIso: String = JalaliCalendar.today().toIsoLikeString()
    ): DashboardReport {
        val (startDate, endDate) = when (period) {
            DashboardPeriod.DAILY -> referenceTodayIso to referenceTodayIso
            DashboardPeriod.WEEKLY -> JalaliCalendar.shiftDays(referenceTodayIso, -6) to referenceTodayIso
            DashboardPeriod.MONTHLY -> JalaliCalendar.shiftDays(referenceTodayIso, -29) to referenceTodayIso
            DashboardPeriod.CUSTOM -> {
                val s = JalaliCalendar.normalizeDateString(customStartDate)
                val e = JalaliCalendar.normalizeDateString(customEndDate)
                if (s <= e) s to e else e to s
            }
        }

        val matchingSales = sales.filter { sale ->
            val d = JalaliCalendar.normalizeDateString(sale.saleDate)
            d >= startDate && d <= endDate
        }.sortedByDescending { it.createdAtMillis }

        val activeCurrency = matchingSales.firstOrNull { it.currency == preferredCurrency }?.currency
            ?: matchingSales.firstOrNull()?.currency
            ?: preferredCurrency

        val currencySales = matchingSales.filter { it.currency == activeCurrency }
        val summary = summarizeGroup(activeCurrency, currencySales)

        val chartPoints = buildChartPoints(
            sales = currencySales,
            startDate = startDate,
            endDate = endDate,
            usePersianDigits = usePersianDigits
        )

        return DashboardReport(
            period = period,
            startDate = startDate,
            endDate = endDate,
            currency = activeCurrency,
            summary = summary,
            chartPoints = chartPoints,
            recentSales = matchingSales.take(5)
        )
    }

    private fun buildChartPoints(
        sales: List<SaleRecord>,
        startDate: String,
        endDate: String,
        usePersianDigits: Boolean
    ): List<DashboardChartPoint> {
        fun makePoint(
            label: String,
            detailLabel: String,
            bucketSales: List<SaleRecord>
        ): DashboardChartPoint {
            val cashRev = bucketSales
                .filter { it.saleType == SaleType.CASH }
                .sumOf { it.totalSalePrice }
            val installmentRev = bucketSales
                .filter { it.saleType == SaleType.INSTALLMENT }
                .sumOf { it.totalSalePrice }
            val distinctInvoices = bucketSales
                .map { it.invoiceId.ifBlank { "id_${it.id}" } }
                .distinct()
                .size
            return DashboardChartPoint(
                label = label,
                detailLabel = detailLabel,
                revenue = bucketSales.sumOf { it.totalSalePrice },
                profit = bucketSales.sumOf { it.totalProfit },
                units = bucketSales.sumOf { it.quantity },
                cashRevenue = cashRev,
                installmentRevenue = installmentRev,
                gatewayFees = bucketSales.sumOf { it.gatewayFeeAmount },
                transactionCount = distinctInvoices
            )
        }

        if (startDate == endDate) {
            val timeSlots = listOf(
                0..7 to "۰-۸",
                8..11 to "۸-۱۲",
                12..15 to "۱۲-۱۶",
                16..19 to "۱۶-۲۰",
                20..23 to "۲۰-۲۴"
            )
            val latinSlots = listOf("0-8", "8-12", "12-16", "16-20", "20-24")
            return timeSlots.mapIndexed { idx, (hourRange, persianLabel) ->
                val slotSales = sales.filter { sale ->
                    val hour = parseHour(sale.saleTime)
                    hour in hourRange
                }
                val label = if (usePersianDigits) persianLabel else latinSlots[idx]
                makePoint(
                    label = label,
                    detailLabel = "${JalaliCalendar.formatDateForDisplay(startDate, usePersianDigits)} • $label",
                    bucketSales = slotSales
                )
            }
        }

        val allDays = JalaliCalendar.dateRangeDaysIso(startDate, endDate, maxDays = 60)
        val salesByDay = sales.groupBy { JalaliCalendar.normalizeDateString(it.saleDate) }

        if (allDays.size <= 10) {
            return allDays.map { dayIso ->
                val daySales = salesByDay[dayIso].orEmpty()
                makePoint(
                    label = JalaliCalendar.formatShortMonthDay(dayIso, usePersianDigits),
                    detailLabel = JalaliCalendar.formatDateForDisplay(dayIso, usePersianDigits),
                    bucketSales = daySales
                )
            }
        }

        // For 11..60 days (like 30-day monthly), group cleanly into ~6-7 evenly-sized buckets
        val bucketSize = ((allDays.size + 6) / 7).coerceAtLeast(2)
        return allDays.chunked(bucketSize).map { bucketDays ->
            val firstDay = bucketDays.first()
            val lastDay = bucketDays.last()
            val bucketSales = bucketDays.flatMap { salesByDay[it].orEmpty() }
            val shortLabel = JalaliCalendar.formatShortMonthDay(lastDay, usePersianDigits)
            val detail = if (firstDay == lastDay) {
                JalaliCalendar.formatDateForDisplay(firstDay, usePersianDigits)
            } else {
                "${JalaliCalendar.formatShortMonthDay(firstDay, usePersianDigits)} تا ${JalaliCalendar.formatShortMonthDay(lastDay, usePersianDigits)}"
            }
            makePoint(
                label = shortLabel,
                detailLabel = detail,
                bucketSales = bucketSales
            )
        }
    }

    private fun parseHour(timeStr: String): Int {
        val clean = normalizeDigits(timeStr).trim()
        val hourPart = clean.substringBefore(':').toIntOrNull()
        return (hourPart ?: 12).coerceIn(0, 23)
    }

    fun buildDailySalesShareReport(
        group: DailySalesGroup,
        currencyLabelProvider: (CurrencyUnit) -> String,
        usePersianDigits: Boolean
    ): String {
        val dateText = JalaliCalendar.formatDateForDisplay(group.saleDate, usePersianDigits)
        val unitsText = formatCount(group.totalUnitsSold, usePersianDigits)
        return buildString {
            appendLine("📅 گزارش تراکنش‌های روزانه — $dateText")
            appendLine("تعداد کل کالاهای فروخته‌شده: $unitsText عدد")
            appendLine("──────────────")
            group.sales.forEachIndexed { idx, sale ->
                val num = formatCount(idx + 1, usePersianDigits)
                val qty = formatCount(sale.quantity, usePersianDigits)
                val cur = currencyLabelProvider(sale.currency)
                val allowDec = sale.currency == CurrencyUnit.USD
                val totalStr = formatMoney(sale.totalSalePrice, usePersianDigits, allowDec)
                val typeLabel = if (sale.saleType == SaleType.INSTALLMENT) "اقساطی" else "نقدی"
                val gwPart = if (sale.paymentGatewayName.isNotBlank()) " • ${sale.paymentGatewayName}" else ""
                val timePart = if (sale.saleTime.isNotBlank()) {
                    " [${JalaliCalendar.formatTimeForDisplay(sale.saleTime, usePersianDigits)}]"
                } else ""
                appendLine("$num. ${sale.productName.ifBlank { "کالا" }}$timePart ($qty عدد • $typeLabel$gwPart): $totalStr $cur")
            }
            appendLine("──────────────")
            group.summariesByCurrency.forEach { summary ->
                val cur = currencyLabelProvider(summary.currency)
                val allowDec = summary.currency == CurrencyUnit.USD
                val revStr = formatMoney(summary.totalRevenue, usePersianDigits, allowDec)
                val profitStr = formatMoney(summary.totalProfit, usePersianDigits, allowDec)
                appendLine("💰 جمع فروش روز: $revStr $cur")
                if (summary.totalGatewayFees > 0.0) {
                    val feeStr = formatMoney(summary.totalGatewayFees, usePersianDigits, allowDec)
                    appendLine("🔻 کارمزد درگاه‌ها: -$feeStr $cur")
                }
                appendLine("📈 سود خالص روز: $profitStr $cur")
            }
        }.trimEnd()
    }

    fun buildSalesLedgerShareSummary(
        summary: SalesCurrencySummary,
        currencyLabel: String,
        usePersianDigits: Boolean
    ): String {
        val allowDecimals = summary.currency == CurrencyUnit.USD
        val salesCount = formatCount(summary.saleCount, usePersianDigits)
        val unitsCount = formatCount(summary.totalUnitsSold, usePersianDigits)
        val revStr = formatMoney(summary.totalRevenue, usePersianDigits, allowDecimals)
        val cashStr = formatMoney(summary.totalCashSalesRevenue, usePersianDigits, allowDecimals)
        val instStr = formatMoney(summary.totalInstallmentSalesRevenue, usePersianDigits, allowDecimals)
        val costStr = formatMoney(summary.totalCost, usePersianDigits, allowDecimals)
        val profitStr = formatMoney(summary.totalProfit, usePersianDigits, allowDecimals)

        return buildString {
            appendLine("📊 خلاصه کل تراکنش‌ها ($salesCount تراکنش • $unitsCount عدد)")
            appendLine("──────────────")
            appendLine("💰 جمع کل فروش: $revStr $currencyLabel")
            if (summary.totalCashSalesRevenue > 0.0) {
                appendLine("💵 فروش نقدی: $cashStr $currencyLabel")
            }
            if (summary.totalInstallmentSalesRevenue > 0.0) {
                appendLine("💳 فروش اقساطی: $instStr $currencyLabel")
            }
            appendLine("📦 جمع بهای تمام‌شده: $costStr $currencyLabel")
            if (summary.totalGatewayFees > 0.0) {
                val feeStr = formatMoney(summary.totalGatewayFees, usePersianDigits, allowDecimals)
                appendLine("🔻 کارمزد درگاه‌ها: -$feeStr $currencyLabel")
            }
            appendLine("📈 جمع کل سود: $profitStr $currencyLabel")
        }.trimEnd()
    }
}
