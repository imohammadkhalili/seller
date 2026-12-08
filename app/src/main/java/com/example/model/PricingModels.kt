package com.example.model

import androidx.annotation.StringRes
import com.example.R
import com.example.domain.JalaliCalendar

enum class MarginMode(@param:StringRes val labelRes: Int) {
    FIXED_AMOUNT(R.string.margin_mode_amount),
    MARKUP_PERCENT(R.string.margin_mode_markup),
    GROSS_MARGIN_PERCENT(R.string.margin_mode_gross)
}

enum class DiscountMode(@param:StringRes val labelRes: Int) {
    FIXED_AMOUNT(R.string.pos_discount_amount),
    PERCENT(R.string.pos_discount_percent)
}

enum class PaymentMethod(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    CASH(R.string.payment_method_cash, "CASH"),
    NON_CASH(R.string.payment_method_non_cash, "NON_CASH"),
    SPLIT(R.string.payment_method_split, "SPLIT");

    companion object {
        fun fromCode(code: String?): PaymentMethod =
            entries.firstOrNull { it.code == code } ?: CASH
    }
}

data class PaymentGateway(
    val id: String,
    val name: String,
    val feePercent: Double = 0.0,
    val isEnabled: Boolean = true,
    val isCustom: Boolean = false
) {
    companion object {
        val DEFAULT_GATEWAYS: List<PaymentGateway> = listOf(
            PaymentGateway(id = "gw_pos", name = "پوز فروشگاه", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_cash", name = "نقدی", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_bon_card", name = "بن کارت", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_card_to_card", name = "کارت به کارت", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_zibal", name = "زیبال", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_zarinpal", name = "زرین پال", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_torobpay", name = "ترب پی", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_digipay", name = "دیجی پی", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_snapppay", name = "اسنپ پی", feePercent = 0.0, isEnabled = true),
            PaymentGateway(id = "gw_aqayepardakht", name = "آقای پرداخت", feePercent = 0.0, isEnabled = true)
        )
    }
}

enum class CurrencyUnit(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    TOMAN(R.string.currency_toman, "TOMAN"),
    RIAL(R.string.currency_rial, "RIAL"),
    USD(R.string.currency_usd, "USD");

    companion object {
        fun fromCode(code: String?): CurrencyUnit =
            entries.firstOrNull { it.code == code } ?: TOMAN
    }
}

enum class ThemeMode(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    LIGHT(R.string.theme_mode_light, "LIGHT"),
    DARK(R.string.theme_mode_dark, "DARK"),
    AMOLED_DARK(R.string.theme_mode_amoled, "AMOLED_DARK");

    companion object {
        fun fromCode(code: String?): ThemeMode = when (code) {
            "DARK" -> DARK
            "AMOLED_DARK" -> AMOLED_DARK
            else -> LIGHT
        }
    }
}

enum class AccentColor(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    OBSIDIAN_BLACK(R.string.accent_black, "OBSIDIAN_BLACK"),
    PURE_WHITE(R.string.accent_white, "PURE_WHITE"),
    ROYAL_BLUE(R.string.accent_royal_blue, "ROYAL_BLUE"),
    EMERALD(R.string.accent_emerald, "EMERALD"),
    TURQUOISE(R.string.accent_turquoise, "TURQUOISE"),
    VIOLET(R.string.accent_violet, "VIOLET"),
    ROSE(R.string.accent_rose, "ROSE"),
    CORAL(R.string.accent_coral, "CORAL"),
    AMBER(R.string.accent_amber, "AMBER");

    companion object {
        fun fromCode(code: String?): AccentColor = when (code) {
            "OBSIDIAN_BLACK" -> OBSIDIAN_BLACK
            "PURE_WHITE" -> PURE_WHITE
            "ROYAL_BLUE", "INDIGO" -> ROYAL_BLUE
            "EMERALD", "MINT", "LIME" -> EMERALD
            "TURQUOISE", "OCEAN_SKY" -> TURQUOISE
            "VIOLET", "BERRY" -> VIOLET
            "ROSE" -> ROSE
            "CORAL" -> CORAL
            "AMBER" -> AMBER
            else -> OBSIDIAN_BLACK
        }
    }
}

enum class SocialPlatform(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    INSTAGRAM(R.string.social_platform_instagram, "INSTAGRAM"),
    TELEGRAM(R.string.social_platform_telegram, "TELEGRAM"),
    WHATSAPP(R.string.social_platform_whatsapp, "WHATSAPP"),
    BALE(R.string.social_platform_bale, "BALE");

    companion object {
        fun fromCode(code: String?): SocialPlatform =
            entries.firstOrNull { it.code == code } ?: INSTAGRAM
    }
}

data class StoreSocialLink(
    val id: String,
    val platform: SocialPlatform,
    val handle: String
)

enum class FundingSourceType(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    INDIVIDUAL(R.string.funding_source_individual, "INDIVIDUAL"),
    LEGAL_ENTITY(R.string.funding_source_legal, "LEGAL_ENTITY");

    companion object {
        fun fromCode(code: String?): FundingSourceType =
            entries.firstOrNull { it.code == code } ?: INDIVIDUAL
    }
}

data class FundingRecord(
    val id: Long = 0L,
    val title: String,
    val sourceType: FundingSourceType = FundingSourceType.INDIVIDUAL,
    val principalAmount: Double,
    val installmentMonths: Int = 12,
    val interestRatePercent: Double = 0.0,
    val paidInstallments: Int = 0,
    val receivedDate: String = JalaliCalendar.today().toIsoLikeString(),
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val safeMonths: Int get() = installmentMonths.coerceAtLeast(1)
    val interestAmount: Double get() = principalAmount * (interestRatePercent.coerceAtLeast(0.0) / 100.0)
    val totalRepaymentAmount: Double get() = principalAmount + interestAmount
    val monthlyInstallmentAmount: Double get() = totalRepaymentAmount / safeMonths.toDouble()
    val safePaidInstallments: Int get() = paidInstallments.coerceIn(0, safeMonths)
    val remainingInstallments: Int get() = (safeMonths - safePaidInstallments).coerceAtLeast(0)
    val paidAmount: Double get() = monthlyInstallmentAmount * safePaidInstallments
    val remainingAmount: Double get() = (totalRepaymentAmount - paidAmount).coerceAtLeast(0.0)
    val isFullyPaid: Boolean get() = safePaidInstallments >= safeMonths
}

data class StoreExpense(
    val id: Long = 0L,
    val title: String,
    val category: String = "",
    val amount: Double,
    val expenseDate: String = JalaliCalendar.today().toIsoLikeString(),
    val paymentGatewayName: String = "",
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class SaleType(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    CASH(R.string.sale_type_cash, "CASH"),
    INSTALLMENT(R.string.sale_type_installment, "INSTALLMENT");

    companion object {
        fun fromCode(code: String?): SaleType =
            entries.firstOrNull { it.code == code } ?: CASH
    }
}

enum class DashboardPeriod(@param:StringRes val labelRes: Int) {
    DAILY(R.string.period_daily),
    WEEKLY(R.string.period_weekly),
    MONTHLY(R.string.period_monthly),
    CUSTOM(R.string.period_custom)
}

enum class PurchasePaymentType(
    @param:StringRes val labelRes: Int,
    val code: String
) {
    CASH(R.string.purchase_type_cash, "CASH"),
    CREDIT(R.string.purchase_type_credit, "CREDIT");

    companion object {
        fun fromCode(code: String?): PurchasePaymentType =
            entries.firstOrNull { it.code == code } ?: CASH
    }
}

enum class PricingValidationError {
    GROSS_MARGIN_TOO_HIGH
}

data class WarehouseItem(
    val id: Long = 0L,
    val name: String,
    val productCode: String = "",
    val category: String = DEFAULT_CATEGORY,
    val supplierName: String = "",
    val purchaseDate: String,
    val purchasePrice: Double,
    val freightPercent: Double = 0.0,
    val unitFreightCost: Double = 0.0,
    val unitTotalCost: Double = purchasePrice,
    val unitMarginAmount: Double = 0.0,
    val cashPrice: Double = purchasePrice,
    val installmentPrice: Double = purchasePrice * 1.17,
    val isManualInstallmentPrice: Boolean = false,
    val installmentRatePercent: Double = PricingInput.DEFAULT_INSTALLMENT_RATE,
    val marginMode: MarginMode = MarginMode.FIXED_AMOUNT,
    val marginInputText: String = "",
    val stockQuantity: Int = 0,
    val note: String = "",
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val purchasePaymentType: PurchasePaymentType = PurchasePaymentType.CASH,
    val creditDurationDays: Int = 0,
    val dueDate: String = "",
    val creditAmount: Double = 0.0,
    val isSupplierSettled: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val stockBuyValue: Double
        get() = purchasePrice * stockQuantity.coerceAtLeast(0)

    val stockTotalCostValue: Double
        get() = unitTotalCost * stockQuantity.coerceAtLeast(0)

    val stockSellValue: Double
        get() = cashPrice * stockQuantity.coerceAtLeast(0)

    val effectiveCreditAmount: Double
        get() = when {
            purchasePaymentType != PurchasePaymentType.CREDIT -> 0.0
            creditAmount > 0.0 -> creditAmount
            else -> purchasePrice * stockQuantity.coerceAtLeast(1)
        }

    companion object {
        const val DEFAULT_CATEGORY = ""
    }
}

data class WarehouseValuation(
    val currency: CurrencyUnit,
    val productCount: Int,
    val totalUnits: Int,
    val totalBuyValue: Double,
    val totalCostValue: Double,
    val totalSellValue: Double,
    val potentialProfit: Double
)

data class DashboardDebtSummary(
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val totalReceivables: Double = 0.0,
    val receivableCustomerCount: Int = 0,
    val totalPayables: Double = 0.0,
    val payableCount: Int = 0,
    val overduePayables: Double = 0.0,
    val overdueCount: Int = 0,
    val upcomingPayables: Double = 0.0,
    val upcomingCount: Int = 0,
    val overdueItems: List<WarehouseItem> = emptyList(),
    val upcomingItems: List<WarehouseItem> = emptyList()
)

data class Customer(
    val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    val manualDebtPaid: Double = 0.0,
    val isVip: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CustomerStats(
    val customer: Customer,
    val purchaseCount: Int,
    val totalPurchases: Double,
    val totalDiscounts: Double,
    val totalDebt: Double,
    val currency: CurrencyUnit,
    val sales: List<SaleRecord>
)

data class Supplier(
    val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    val manualDebtPaid: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class PurchaseInvoiceLine(
    val warehouseItemId: Long? = null,
    val productName: String,
    val category: String = "",
    val quantity: Int = 1,
    val unitPurchasePrice: Double = 0.0,
    val unitSellPrice: Double = 0.0
) {
    val lineTotal: Double
        get() = unitPurchasePrice * quantity.coerceAtLeast(0)
}

data class PurchaseInvoice(
    val id: Long = 0L,
    val invoiceNumber: String = "",
    val supplierId: Long? = null,
    val supplierName: String = "",
    val purchaseDate: String,
    val purchaseTime: String = "",
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val paymentType: PurchasePaymentType = PurchasePaymentType.CASH,
    val creditDurationDays: Int = 0,
    val dueDate: String = "",
    val isSettled: Boolean = false,
    val note: String = "",
    val items: List<PurchaseInvoiceLine> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val totalUnits: Int
        get() = items.sumOf { it.quantity.coerceAtLeast(0) }

    val totalAmount: Double
        get() = items.sumOf { it.lineTotal }

    val openCreditAmount: Double
        get() = if (paymentType == PurchasePaymentType.CREDIT && !isSettled) totalAmount else 0.0
}

data class SupplierStats(
    val supplier: Supplier,
    val isVirtual: Boolean = false,
    val purchaseCount: Int,
    val totalPurchases: Double,
    val totalDebt: Double,
    val overdueDebt: Double,
    val currency: CurrencyUnit,
    val invoices: List<PurchaseInvoice>,
    val warehouseItems: List<WarehouseItem>
)

data class CartItem(
    val item: WarehouseItem,
    val quantity: Int = 1
)

data class InvoicePdfData(
    val invoiceId: String,
    val saleDate: String,
    val saleTime: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val customerNote: String,
    val currency: CurrencyUnit,
    val items: List<SaleRecord>,
    val grossSubtotal: Double,
    val totalDiscount: Double,
    val finalTotal: Double,
    val cashPaid: Double,
    val nonCashPaid: Double,
    val debtAmount: Double
)

data class PricingInput(
    val selectedWarehouseItemId: Long? = null,
    val productName: String = "",
    val purchasePriceText: String = "",
    val freightPercentText: String = "",
    val marginText: String = "",
    val marginMode: MarginMode = MarginMode.FIXED_AMOUNT,
    val installmentRatePercent: Double = DEFAULT_INSTALLMENT_RATE,
    val installmentMonths: Int = DEFAULT_INSTALLMENT_MONTHS,
    val downPaymentText: String = "",
    val saleQuantity: Int = 1,
    val saleType: SaleType = SaleType.CASH,
    val saleDateText: String = JalaliCalendar.today().toIsoLikeString(),
    val customerNote: String = "",
    val roundingEnabled: Boolean = false,
    val roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE
) {
    companion object {
        const val DEFAULT_INSTALLMENT_RATE = 17.0
        const val DEFAULT_INSTALLMENT_MONTHS = 4
        val ALLOWED_INSTALLMENT_MONTHS = listOf(4, 6)
    }
}

data class DirectCashPriceAnalysis(
    val totalCost: Double = 0.0,
    val cashPrice: Double = 0.0,
    val marginAmount: Double = 0.0,
    val markupPercentOnCost: Double = 0.0,
    val grossMarginPercentOnSale: Double = 0.0
)

data class ManualInstallmentAnalysis(
    val cashPrice: Double = 0.0,
    val totalCost: Double = 0.0,
    val installmentPrice: Double = 0.0,
    val profitOverCashAmount: Double = 0.0,
    val markupOverCashPercent: Double = 0.0,
    val profitOverCostAmount: Double = 0.0,
    val markupOverCostPercent: Double = 0.0
)

data class PricingResult(
    val purchasePrice: Double = 0.0,
    val freightPercent: Double = 0.0,
    val freightCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val marginAmount: Double = 0.0,
    val cashPrice: Double = 0.0,
    val installmentMarkupAmount: Double = 0.0,
    val installmentPrice: Double = 0.0,
    val markupPercentOnCost: Double = 0.0,
    val grossMarginPercentOnSale: Double = 0.0,
    val downPayment: Double = 0.0,
    val remainingInstallmentAmount: Double = 0.0,
    val monthlyInstallment: Double = 0.0,
    val hasInput: Boolean = false,
    val validationError: PricingValidationError? = null
) {
    val isValid: Boolean
        get() = validationError == null
}

data class SaleRecord(
    val id: Long = 0L,
    val invoiceId: String = "",
    val warehouseItemId: Long? = null,
    val customerId: Long? = null,
    val customerName: String = "",
    val productName: String,
    val saleDate: String,
    val saleTime: String = "",
    val quantity: Int = 1,
    val saleType: SaleType = SaleType.CASH,
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val unitPurchasePrice: Double,
    val freightPercent: Double,
    val unitFreightCost: Double,
    val unitTotalCost: Double,
    val unitMarginAmount: Double,
    val unitCashPrice: Double,
    val unitInstallmentPrice: Double,
    val installmentRatePercent: Double,
    val installmentMonths: Int,
    val downPayment: Double,
    val marginMode: MarginMode = MarginMode.FIXED_AMOUNT,
    val marginInputText: String = "",
    val discountMode: DiscountMode = DiscountMode.FIXED_AMOUNT,
    val discountInputValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val cashPaidAmount: Double = 0.0,
    val nonCashPaidAmount: Double = 0.0,
    val debtAmount: Double = 0.0,
    val paymentGatewayId: String = "",
    val paymentGatewayName: String = "",
    val gatewayFeePercent: Double = 0.0,
    val gatewayFeeAmount: Double = 0.0,
    val customerNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val unitFinalSalePrice: Double
        get() = if (saleType == SaleType.INSTALLMENT) unitInstallmentPrice else unitCashPrice

    val grossSalePrice: Double
        get() = unitFinalSalePrice * quantity

    val totalSalePrice: Double
        get() = (grossSalePrice - discountAmount).coerceAtLeast(0.0)

    val totalCost: Double
        get() = unitTotalCost * quantity

    val totalProfit: Double
        get() = totalSalePrice - totalCost - gatewayFeeAmount

    val effectiveCashPaid: Double
        get() = if (cashPaidAmount > 0.0 || nonCashPaidAmount > 0.0) {
            cashPaidAmount
        } else if (saleType == SaleType.CASH) {
            totalSalePrice
        } else {
            downPayment
        }

    val effectiveNonCashPaid: Double
        get() = if (cashPaidAmount > 0.0 || nonCashPaidAmount > 0.0) {
            nonCashPaidAmount
        } else if (saleType == SaleType.INSTALLMENT) {
            (totalSalePrice - downPayment).coerceAtLeast(0.0)
        } else {
            0.0
        }
}

data class InvoiceTransactionGroup(
    val groupKey: String,
    val transactionNumber: String,
    val items: List<SaleRecord>
) {
    private val first: SaleRecord get() = items.first()
    val saleDate: String get() = first.saleDate
    val saleTime: String get() = first.saleTime
    val saleType: SaleType get() = first.saleType
    val paymentMethod: PaymentMethod get() = first.paymentMethod
    val paymentGatewayName: String get() = first.paymentGatewayName
    val gatewayFeePercent: Double get() = first.gatewayFeePercent
    val customerId: Long? get() = first.customerId
    val customerName: String get() = first.customerName
    val customerNote: String get() = first.customerNote
    val currency: CurrencyUnit get() = first.currency
    val createdAtMillis: Long get() = items.maxOf { it.createdAtMillis }
    val totalQuantity: Int get() = items.sumOf { it.quantity }
    val itemCount: Int get() = items.size
    val grossSalePrice: Double get() = items.sumOf { it.grossSalePrice }
    val totalDiscount: Double get() = items.sumOf { it.discountAmount }
    val totalSalePrice: Double get() = items.sumOf { it.totalSalePrice }
    val totalCost: Double get() = items.sumOf { it.totalCost }
    val totalGatewayFee: Double get() = items.sumOf { it.gatewayFeeAmount }
    val totalProfit: Double get() = items.sumOf { it.totalProfit }
    val totalCashPaid: Double get() = items.sumOf { it.effectiveCashPaid }
    val totalNonCashPaid: Double get() = items.sumOf { it.effectiveNonCashPaid }
    val totalDebt: Double get() = items.sumOf { it.debtAmount }
}

data class SalesCurrencySummary(
    val currency: CurrencyUnit,
    val saleCount: Int,
    val totalUnitsSold: Int,
    val totalCost: Double,
    val totalRevenue: Double,
    val totalCashSalesRevenue: Double,
    val totalInstallmentSalesRevenue: Double,
    val totalProfit: Double,
    val overallProfitPercentOnCost: Double,
    val overallGrossMarginPercent: Double,
    val totalGatewayFees: Double = 0.0
)

data class DailySalesGroup(
    val saleDate: String,
    val sales: List<SaleRecord>,
    val summariesByCurrency: List<SalesCurrencySummary>,
    val totalUnitsSold: Int
)

data class DashboardChartPoint(
    val label: String,
    val detailLabel: String,
    val revenue: Double,
    val profit: Double,
    val units: Int,
    val cashRevenue: Double = 0.0,
    val installmentRevenue: Double = 0.0,
    val gatewayFees: Double = 0.0,
    val transactionCount: Int = 0
)

data class DashboardReport(
    val period: DashboardPeriod = DashboardPeriod.DAILY,
    val startDate: String = JalaliCalendar.today().toIsoLikeString(),
    val endDate: String = JalaliCalendar.today().toIsoLikeString(),
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val summary: SalesCurrencySummary = SalesCurrencySummary(
        currency = CurrencyUnit.TOMAN,
        saleCount = 0,
        totalUnitsSold = 0,
        totalCost = 0.0,
        totalRevenue = 0.0,
        totalCashSalesRevenue = 0.0,
        totalInstallmentSalesRevenue = 0.0,
        totalProfit = 0.0,
        overallProfitPercentOnCost = 0.0,
        overallGrossMarginPercent = 0.0
    ),
    val chartPoints: List<DashboardChartPoint> = emptyList(),
    val recentSales: List<SaleRecord> = emptyList()
)

data class CloudSyncState(
    val isSyncing: Boolean = false,
    val isFirebaseAuthenticated: Boolean = false,
    val firebaseUid: String = "",
    val isRealtimeActive: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

data class StoreProfile(
    val id: String,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val logoPath: String = "",
    val website: String = "",
    val socialLinks: List<StoreSocialLink> = emptyList()
)

data class UserPreferences(
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val installmentRatePercent: Double = PricingInput.DEFAULT_INSTALLMENT_RATE,
    val installmentEnabled: Boolean = true,
    val usePersianDigits: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentColor: AccentColor = AccentColor.OBSIDIAN_BLACK,
    val lowStockThreshold: Int = DEFAULT_LOW_STOCK_THRESHOLD,
    val storeName: String = "",
    val storePhone: String = "",
    val storeAddress: String = "",
    val storeLogoPath: String = "",
    val storeWebsite: String = "",
    val storeSocialLinks: List<StoreSocialLink> = emptyList(),
    val stores: List<StoreProfile> = emptyList(),
    val activeStoreId: String = DEFAULT_STORE_ID,
    val googleAccountEmail: String = "",
    val googleAccountName: String = "",
    val lastCloudBackupTime: String = "",
    val paymentGateways: List<PaymentGateway> = PaymentGateway.DEFAULT_GATEWAYS,
    val posGridColumns: Int = DEFAULT_POS_GRID_COLUMNS,
    val roundingEnabled: Boolean = false,
    val roundingMultiple: Long = DEFAULT_ROUNDING_MULTIPLE,
    val customCategories: List<String> = emptyList()
) {
    val isGoogleSignedIn: Boolean
        get() = googleAccountEmail.isNotBlank()

    val enabledPaymentGateways: List<PaymentGateway>
        get() = paymentGateways.filter { it.isEnabled }

    val activeStore: StoreProfile
        get() = stores.firstOrNull { it.id == activeStoreId }
            ?: stores.firstOrNull()
            ?: StoreProfile(
                id = DEFAULT_STORE_ID,
                name = storeName,
                phone = storePhone,
                address = storeAddress,
                logoPath = storeLogoPath,
                website = storeWebsite,
                socialLinks = storeSocialLinks
            )

    companion object {
        const val DEFAULT_LOW_STOCK_THRESHOLD = 5
        const val DEFAULT_STORE_ID = "store_default"
        const val DEFAULT_POS_GRID_COLUMNS = 2
        const val DEFAULT_ROUNDING_MULTIPLE = 1000L
    }
}

data class PricingUiState(
    val preferences: UserPreferences = UserPreferences(),
    val warehouseItems: List<WarehouseItem> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val purchaseInvoices: List<PurchaseInvoice> = emptyList(),
    val fundingRecords: List<FundingRecord> = emptyList(),
    val storeExpenses: List<StoreExpense> = emptyList(),
    val sales: List<SaleRecord> = emptyList(),
    val cartItems: List<CartItem> = emptyList(),
    val dashboardPeriod: DashboardPeriod = DashboardPeriod.DAILY,
    val customStartDate: String = JalaliCalendar.today().toIsoLikeString(),
    val customEndDate: String = JalaliCalendar.today().toIsoLikeString(),
    val dashboardReport: DashboardReport = DashboardReport(),
    val lastCompletedInvoice: InvoicePdfData? = null,
    val cloudSync: CloudSyncState = CloudSyncState()
)
