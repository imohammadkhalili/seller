package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GoogleDriveBackupService
import com.example.data.PreferencesRepository
import com.example.data.StoreRepository
import com.example.data.firebase.AuthState
import com.example.data.firebase.FirebaseAuthRepository
import com.example.data.firebase.FirebaseAuthenticatedUser
import com.example.data.firebase.FirestoreCloudSnapshot
import com.example.data.firebase.FirestoreRealtimeEvent
import com.example.data.firebase.FirestoreSyncRepository
import com.example.data.firebase.GoogleSignInCancelledException
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.domain.StoreBackupSerializer
import com.example.domain.StoreBackupSnapshot
import com.example.model.AccentColor
import com.example.model.CartItem
import com.example.model.CloudSyncState
import com.example.model.CurrencyUnit
import com.example.model.Customer
import com.example.model.DashboardPeriod
import com.example.model.DiscountMode
import com.example.model.FundingRecord
import com.example.model.FundingSourceType
import com.example.model.MarginMode
import com.example.model.PaymentGateway
import com.example.model.PaymentMethod
import com.example.model.PricingInput
import com.example.model.PricingUiState
import com.example.model.PurchaseInvoice
import com.example.model.PurchaseInvoiceLine
import com.example.model.PurchasePaymentType
import com.example.model.SaleRecord
import com.example.model.SaleType
import com.example.model.StoreExpense
import com.example.model.StoreSocialLink
import com.example.model.Supplier
import com.example.model.ThemeMode
import com.example.model.WarehouseItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

enum class CartAddResult {
    ADDED,
    OUT_OF_STOCK,
    STOCK_LIMIT_REACHED
}

class PricingViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val storeRepository: StoreRepository,
    private val firebaseAuthRepository: FirebaseAuthRepository? = null,
    private val firestoreSyncRepository: FirestoreSyncRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(PricingUiState())
    val uiState: StateFlow<PricingUiState> = _uiState.asStateFlow()

    private var firestoreSyncJob: Job? = null
    private var bootstrappedUid: String? = null

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    recomputeDashboard(state.copy(preferences = prefs))
                }
            }
        }

        viewModelScope.launch {
            storeRepository.warehouseItems.collect { items ->
                _uiState.update { state ->
                    val byId = items.associateBy { it.id }
                    val refreshedCart = state.cartItems.mapNotNull { cartItem ->
                        val latest = byId[cartItem.item.id] ?: return@mapNotNull null
                        if (latest.stockQuantity <= 0) return@mapNotNull null
                        cartItem.copy(
                            item = latest,
                            quantity = cartItem.quantity.coerceAtMost(latest.stockQuantity)
                        )
                    }
                    state.copy(warehouseItems = items, cartItems = refreshedCart)
                }
            }
        }

        viewModelScope.launch {
            storeRepository.customers.collect { customers ->
                _uiState.update { it.copy(customers = customers) }
            }
        }

        viewModelScope.launch {
            storeRepository.suppliers.collect { suppliers ->
                _uiState.update { it.copy(suppliers = suppliers) }
            }
        }

        viewModelScope.launch {
            storeRepository.purchaseInvoices.collect { invoices ->
                _uiState.update { it.copy(purchaseInvoices = invoices) }
            }
        }

        viewModelScope.launch {
            storeRepository.sales.collect { sales ->
                _uiState.update { state ->
                    recomputeDashboard(state.copy(sales = sales))
                }
            }
        }

        viewModelScope.launch {
            storeRepository.fundingRecords.collect { records ->
                _uiState.update { it.copy(fundingRecords = records) }
            }
        }

        viewModelScope.launch {
            storeRepository.storeExpenses.collect { expenses ->
                _uiState.update { it.copy(storeExpenses = expenses) }
            }
        }

        if (firebaseAuthRepository != null && firestoreSyncRepository != null) {
            viewModelScope.launch {
                firebaseAuthRepository.authState.collect { authState ->
                    when (authState) {
                        AuthState.Loading -> Unit
                        AuthState.Unauthenticated -> {
                            firestoreSyncJob?.cancel()
                            firestoreSyncJob = null
                            bootstrappedUid = null
                            _uiState.update { state ->
                                state.copy(
                                    cloudSync = state.cloudSync.copy(
                                        isFirebaseAuthenticated = false,
                                        firebaseUid = "",
                                        isRealtimeActive = false
                                    )
                                )
                            }
                        }

                        is AuthState.Authenticated -> {
                            val user = authState.user
                            _uiState.update { state ->
                                state.copy(
                                    cloudSync = state.cloudSync.copy(
                                        isFirebaseAuthenticated = true,
                                        firebaseUid = user.uid
                                    )
                                )
                            }
                            if (bootstrappedUid != user.uid) {
                                startAuthenticatedFirestoreSync(user)
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Dashboard Period & Date Range ---

    fun onSelectDashboardPeriod(period: DashboardPeriod) {
        _uiState.update { state ->
            recomputeDashboard(state.copy(dashboardPeriod = period))
        }
    }

    fun onSetCustomDateRange(startDate: String, endDate: String) {
        val normStart = JalaliCalendar.normalizeDateString(startDate)
        val normEnd = JalaliCalendar.normalizeDateString(endDate)
        val (first, last) = if (normStart <= normEnd) normStart to normEnd else normEnd to normStart
        _uiState.update { state ->
            recomputeDashboard(
                state.copy(
                    dashboardPeriod = DashboardPeriod.CUSTOM,
                    customStartDate = first,
                    customEndDate = last
                )
            )
        }
    }

    // --- Warehouse CRUD with Integrated Pricing Calculator ---

    fun onSaveWarehouseItemWithPricing(
        id: Long = 0L,
        name: String,
        productCode: String = "",
        category: String,
        supplierName: String,
        purchaseDate: String,
        purchasePriceText: String,
        freightPercentText: String,
        marginText: String,
        marginMode: MarginMode,
        stockText: String,
        note: String,
        isDirectCashPrice: Boolean = false,
        directCashPriceText: String = "",
        isManualInstallmentPrice: Boolean = false,
        manualInstallmentPriceText: String = "",
        purchasePaymentType: PurchasePaymentType = PurchasePaymentType.CASH,
        creditDurationDaysText: String = "",
        dueDate: String = "",
        isSupplierSettled: Boolean = false
    ): Boolean {
        val cleanName = name.trim()
        val prefs = _uiState.value.preferences
        val calcInput = PricingInput(
            productName = cleanName,
            purchasePriceText = purchasePriceText,
            freightPercentText = freightPercentText,
            marginText = marginText,
            marginMode = marginMode,
            installmentRatePercent = prefs.installmentRatePercent,
            roundingEnabled = prefs.roundingEnabled,
            roundingMultiple = prefs.roundingMultiple
        )
        val calcResult = PricingEngine.calculate(calcInput)
        if (cleanName.isEmpty() || calcResult.purchasePrice <= 0.0) {
            return false
        }
        if (!isDirectCashPrice && !calcResult.isValid) {
            return false
        }

        val effectiveCashPrice = if (isDirectCashPrice) {
            PricingEngine.parseAmount(directCashPriceText)
        } else {
            calcResult.cashPrice
        }
        if (effectiveCashPrice <= 0.0) {
            return false
        }
        val effectiveMarginAmount = if (isDirectCashPrice) {
            effectiveCashPrice - calcResult.totalCost
        } else {
            calcResult.marginAmount
        }
        val effectiveMarginMode = if (isDirectCashPrice) MarginMode.FIXED_AMOUNT else marginMode
        val effectiveMarginText = if (isDirectCashPrice) {
            if (effectiveMarginAmount > 0.0) effectiveMarginAmount.toLong().toString() else "0"
        } else {
            marginText
        }

        val parsedManualInst = if (isManualInstallmentPrice) {
            PricingEngine.parseAmount(manualInstallmentPriceText)
        } else {
            0.0
        }
        val useManualInst = isManualInstallmentPrice && parsedManualInst > 0.0
        val effectiveInstallmentPrice = if (useManualInst) {
            parsedManualInst
        } else {
            val rawInst = effectiveCashPrice * (1.0 + prefs.installmentRatePercent.coerceAtLeast(0.0) / 100.0)
            PricingEngine.roundAmount(rawInst, prefs.roundingEnabled, prefs.roundingMultiple)
        }

        val stock = PricingEngine.parseAmount(stockText).toInt().coerceAtLeast(0)
        val normalizedDate = JalaliCalendar.normalizeDateString(purchaseDate)
        val cleanCode = productCode.trim()
        val cleanCategory = category.trim()
        val cleanSupplier = supplierName.trim()

        val existingItem = if (id != 0L) {
            _uiState.value.warehouseItems.firstOrNull { it.id == id }
        } else null

        val preservedPaymentType = existingItem?.purchasePaymentType ?: purchasePaymentType
        val isCredit = preservedPaymentType == PurchasePaymentType.CREDIT
        val parsedDuration = if (existingItem != null && creditDurationDaysText.isBlank()) {
            existingItem.creditDurationDays
        } else {
            PricingEngine.parseAmount(creditDurationDaysText).toInt().coerceIn(0, 3650)
        }
        val normalizedDueDate = if (isCredit) {
            val candidateDue = dueDate.ifBlank { existingItem?.dueDate.orEmpty() }
            if (candidateDue.isNotBlank()) {
                JalaliCalendar.normalizeDateString(candidateDue)
            } else {
                JalaliCalendar.shiftDays(normalizedDate, parsedDuration.coerceAtLeast(0))
            }
        } else ""
        val effectiveDuration = if (isCredit) {
            if (parsedDuration > 0) parsedDuration
            else JalaliCalendar.daysBetween(normalizedDate, normalizedDueDate).coerceAtLeast(0)
        } else 0
        val computedCreditAmount = if (isCredit) {
            val samePriceAndStock = existingItem != null &&
                existingItem.purchasePaymentType == PurchasePaymentType.CREDIT &&
                existingItem.creditAmount > 0.0 &&
                abs(existingItem.purchasePrice - calcResult.purchasePrice) < 0.01 &&
                existingItem.stockQuantity == stock
            if (samePriceAndStock) {
                existingItem!!.creditAmount
            } else {
                calcResult.purchasePrice * stock.coerceAtLeast(1)
            }
        } else 0.0
        val preservedSettled = if (isCredit) {
            existingItem?.isSupplierSettled ?: isSupplierSettled
        } else false

        val item = WarehouseItem(
            id = id,
            name = cleanName,
            productCode = cleanCode,
            category = cleanCategory,
            supplierName = cleanSupplier,
            purchaseDate = normalizedDate,
            purchasePrice = calcResult.purchasePrice,
            freightPercent = calcResult.freightPercent,
            unitFreightCost = calcResult.freightCost,
            unitTotalCost = calcResult.totalCost,
            unitMarginAmount = effectiveMarginAmount,
            cashPrice = effectiveCashPrice,
            installmentPrice = effectiveInstallmentPrice,
            isManualInstallmentPrice = useManualInst,
            installmentRatePercent = prefs.installmentRatePercent,
            marginMode = effectiveMarginMode,
            marginInputText = effectiveMarginText,
            stockQuantity = stock,
            note = note.trim(),
            currency = existingItem?.currency ?: prefs.currency,
            purchasePaymentType = preservedPaymentType,
            creditDurationDays = effectiveDuration,
            dueDate = normalizedDueDate,
            creditAmount = computedCreditAmount,
            isSupplierSettled = preservedSettled,
            createdAtMillis = existingItem?.createdAtMillis ?: System.currentTimeMillis()
        )
        viewModelScope.launch {
            val savedId = storeRepository.saveWarehouseItem(item)
            syncWarehouseItemById(savedId)
            if (cleanCategory.isNotEmpty()) {
                preferencesRepository.addCustomCategory(cleanCategory)
                syncUserProfilePrefs()
            }
        }
        return true
    }

    fun onSetSupplierSettled(id: Long, settled: Boolean) {
        viewModelScope.launch {
            storeRepository.setSupplierSettled(id, settled)
            syncWarehouseItemById(id)
        }
    }

    fun onDeleteWarehouseItem(id: Long) {
        viewModelScope.launch {
            storeRepository.deleteWarehouseItem(id)
            firestoreSyncRepository?.deleteWarehouseItem(id)
        }
    }

    fun onQuickAdjustStock(id: Long, delta: Int) {
        viewModelScope.launch {
            storeRepository.adjustWarehouseStock(id, delta)
            syncWarehouseItemById(id)
        }
    }

    // --- POS Shopping Cart ---

    fun onAddToCart(item: WarehouseItem): CartAddResult {
        val liveItem = _uiState.value.warehouseItems.firstOrNull { it.id == item.id } ?: item
        if (liveItem.stockQuantity <= 0) {
            return CartAddResult.OUT_OF_STOCK
        }
        val existingQty = _uiState.value.cartItems.firstOrNull { it.item.id == liveItem.id }?.quantity ?: 0
        if (existingQty >= liveItem.stockQuantity) {
            return CartAddResult.STOCK_LIMIT_REACHED
        }
        _uiState.update { state ->
            val existing = state.cartItems.indexOfFirst { it.item.id == liveItem.id }
            val updated = if (existing >= 0) {
                state.cartItems.toMutableList().apply {
                    val cur = this[existing]
                    val nextQty = (cur.quantity + 1).coerceAtMost(liveItem.stockQuantity)
                    this[existing] = cur.copy(item = liveItem, quantity = nextQty)
                }
            } else {
                state.cartItems + CartItem(item = liveItem, quantity = 1)
            }
            state.copy(cartItems = updated)
        }
        return CartAddResult.ADDED
    }

    fun onDecrementCartItem(itemId: Long) {
        _uiState.update { state ->
            val updated = state.cartItems.mapNotNull { cartItem ->
                if (cartItem.item.id != itemId) {
                    cartItem
                } else if (cartItem.quantity > 1) {
                    cartItem.copy(quantity = cartItem.quantity - 1)
                } else {
                    null
                }
            }
            state.copy(cartItems = updated)
        }
    }

    fun onRemoveFromCart(itemId: Long) {
        _uiState.update { state ->
            state.copy(cartItems = state.cartItems.filterNot { it.item.id == itemId })
        }
    }

    fun onClearCart() {
        _uiState.update { it.copy(cartItems = emptyList()) }
    }

    /**
     * Completes a POS cart checkout:
     * - Automatically stamps current Shamsi date & exact HH:mm time
     * - Applies percentage or fixed discount across the invoice
     * - Records exact Cash vs Non-Cash split & optional Customer Debt
     * - Deducts every cart item from Warehouse stock
     * - Populates lastCompletedInvoice for instant PDF export
     */
    fun onCheckoutCart(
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
    ): Boolean {
        val state = _uiState.value
        val cart = state.cartItems
        if (cart.isEmpty()) return false

        val prefs = state.preferences
        val effectiveType = if (prefs.installmentEnabled) saleType else SaleType.CASH
        val safeMonths = if (installmentMonths in PricingInput.ALLOWED_INSTALLMENT_MONTHS) {
            installmentMonths
        } else {
            PricingInput.DEFAULT_INSTALLMENT_MONTHS
        }

        val nowMillis = System.currentTimeMillis()
        val nowDate = JalaliCalendar.today().toIsoLikeString()
        val nowTime = JalaliCalendar.currentTimeHHmm()
        val invoiceId = "SL-${abs(nowMillis % 1_000_000L).toString().padStart(6, '0')}"

        // Compute gross subtotal across all cart line items
        val lineUnitPrices = cart.map { cartItem ->
            val instPrice = PricingEngine.resolveInstallmentPrice(
                item = cartItem.item,
                defaultRatePercent = prefs.installmentRatePercent,
                roundingEnabled = prefs.roundingEnabled,
                roundingMultiple = prefs.roundingMultiple
            )
            val unitPrice = if (effectiveType == SaleType.INSTALLMENT) instPrice else cartItem.item.cashPrice
            Triple(cartItem, instPrice, unitPrice)
        }
        val grossSubtotal = lineUnitPrices.sumOf { (c, _, unitPrice) -> unitPrice * c.quantity }

        val rawDiscount = PricingEngine.parseAmount(discountText)
        val totalDiscount = PricingEngine.computeDiscountAmount(grossSubtotal, discountMode, rawDiscount)
        val finalPayable = (grossSubtotal - totalDiscount).coerceAtLeast(0.0)

        val (totalCashPaid, totalNonCashPaid) = when (paymentMethod) {
            PaymentMethod.CASH -> finalPayable to 0.0
            PaymentMethod.NON_CASH -> 0.0 to finalPayable
            PaymentMethod.SPLIT -> {
                val cPaid = PricingEngine.parseAmount(cashPaidText).coerceIn(0.0, finalPayable)
                val ncParsed = PricingEngine.parseAmount(nonCashPaidText)
                val ncPaid = if (ncParsed > 0.0) {
                    ncParsed.coerceIn(0.0, (finalPayable - cPaid).coerceAtLeast(0.0))
                } else {
                    (finalPayable - cPaid).coerceAtLeast(0.0)
                }
                cPaid to ncPaid
            }
        }
        val totalDebt = if (recordNonCashAsDebt && customer != null) totalNonCashPaid else 0.0

        val effectiveFeePercent = (selectedGateway?.feePercent ?: 0.0).coerceIn(0.0, 100.0)
        val paidThroughGateway = (finalPayable - totalDebt).coerceAtLeast(0.0)
        val totalGatewayFee = paidThroughGateway * (effectiveFeePercent / 100.0)

        val records = lineUnitPrices.map { (cartItem, instPrice, unitPrice) ->
            val lineGross = unitPrice * cartItem.quantity
            val ratio = if (grossSubtotal > 0.0) lineGross / grossSubtotal else 1.0 / cart.size
            val lineDiscount = totalDiscount * ratio
            val lineCashPaid = totalCashPaid * ratio
            val lineNonCashPaid = totalNonCashPaid * ratio
            val lineDebt = totalDebt * ratio
            val lineGatewayFee = totalGatewayFee * ratio

            SaleRecord(
                invoiceId = invoiceId,
                warehouseItemId = cartItem.item.id,
                customerId = customer?.id,
                customerName = customer?.name.orEmpty(),
                productName = cartItem.item.name,
                saleDate = nowDate,
                saleTime = nowTime,
                quantity = cartItem.quantity,
                saleType = effectiveType,
                currency = cartItem.item.currency,
                unitPurchasePrice = cartItem.item.purchasePrice,
                freightPercent = cartItem.item.freightPercent,
                unitFreightCost = cartItem.item.unitFreightCost,
                unitTotalCost = cartItem.item.unitTotalCost,
                unitMarginAmount = cartItem.item.unitMarginAmount,
                unitCashPrice = cartItem.item.cashPrice,
                unitInstallmentPrice = instPrice,
                installmentRatePercent = if (cartItem.item.isManualInstallmentPrice && cartItem.item.cashPrice > 0.0) {
                    (((instPrice - cartItem.item.cashPrice) / cartItem.item.cashPrice) * 100.0).coerceAtLeast(0.0)
                } else {
                    prefs.installmentRatePercent
                },
                installmentMonths = safeMonths,
                downPayment = if (effectiveType == SaleType.INSTALLMENT) lineCashPaid else 0.0,
                marginMode = cartItem.item.marginMode,
                marginInputText = cartItem.item.marginInputText,
                discountMode = discountMode,
                discountInputValue = rawDiscount,
                discountAmount = lineDiscount,
                paymentMethod = paymentMethod,
                cashPaidAmount = lineCashPaid,
                nonCashPaidAmount = lineNonCashPaid,
                debtAmount = lineDebt,
                paymentGatewayId = selectedGateway?.id.orEmpty(),
                paymentGatewayName = selectedGateway?.name.orEmpty(),
                gatewayFeePercent = effectiveFeePercent,
                gatewayFeeAmount = lineGatewayFee,
                customerNote = invoiceNote.trim(),
                createdAtMillis = nowMillis
            )
        }

        val invoicePdfData = PricingEngine.buildInvoicePdfData(records, customer)
        viewModelScope.launch {
            val savedSales = storeRepository.recordInvoiceSales(records)
            if (firestoreSyncRepository != null && firebaseAuthRepository?.currentUserId() != null) {
                savedSales.forEach { firestoreSyncRepository.upsertSaleRecord(it) }
                savedSales.mapNotNull { it.warehouseItemId }.distinct().forEach {
                    syncWarehouseItemById(it)
                }
            }
        }
        _uiState.update {
            it.copy(
                cartItems = emptyList(),
                lastCompletedInvoice = invoicePdfData
            )
        }
        return true
    }

    fun onDismissCompletedInvoice() {
        _uiState.update { it.copy(lastCompletedInvoice = null) }
    }

    // --- Customers CRUD & Debt Settlement ---

    fun onSaveCustomer(
        id: Long = 0L,
        name: String,
        phone: String,
        address: String,
        note: String,
        isVip: Boolean = false
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false
        val existing = if (id > 0L) _uiState.value.customers.firstOrNull { it.id == id } else null
        val customer = Customer(
            id = id,
            name = cleanName,
            phone = phone.trim(),
            address = address.trim(),
            note = note.trim(),
            manualDebtPaid = existing?.manualDebtPaid ?: 0.0,
            isVip = isVip,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        viewModelScope.launch {
            val savedId = storeRepository.saveCustomer(customer)
            syncCustomerById(savedId)
        }
        return true
    }

    fun onToggleCustomerVip(customerId: Long, isVip: Boolean) {
        if (customerId <= 0L) return
        viewModelScope.launch {
            storeRepository.setCustomerVip(customerId, isVip)
            syncCustomerById(customerId)
        }
    }

    fun onRecordCustomerDebtPayment(customerId: Long, amountText: String): Boolean {
        val amount = PricingEngine.parseAmount(amountText)
        if (amount <= 0.0) return false
        viewModelScope.launch {
            storeRepository.recordCustomerDebtPayment(customerId, amount)
            syncCustomerById(customerId)
        }
        return true
    }

    fun onDeleteCustomer(id: Long) {
        viewModelScope.launch {
            storeRepository.deleteCustomer(id)
            firestoreSyncRepository?.deleteCustomer(id)
        }
    }

    // --- Transactions Delete ---

    fun onDeleteSale(sale: SaleRecord, restoreStock: Boolean = true) {
        viewModelScope.launch {
            storeRepository.deleteSale(sale, restoreStock)
            firestoreSyncRepository?.deleteSaleRecord(sale.id)
            if (restoreStock && sale.warehouseItemId != null) {
                syncWarehouseItemById(sale.warehouseItemId)
            }
        }
    }

    fun onDeleteInvoiceSales(records: List<SaleRecord>, restoreStock: Boolean = true) {
        if (records.isEmpty()) return
        viewModelScope.launch {
            storeRepository.deleteInvoiceSales(records, restoreStock)
            if (firestoreSyncRepository != null && firebaseAuthRepository?.currentUserId() != null) {
                records.forEach { firestoreSyncRepository.deleteSaleRecord(it.id) }
                if (restoreStock) {
                    records.mapNotNull { it.warehouseItemId }.distinct().forEach {
                        syncWarehouseItemById(it)
                    }
                }
            }
        }
    }

    fun onClearAllSales() {
        viewModelScope.launch {
            storeRepository.clearAllSales()
            firestoreSyncRepository?.clearAllSales()
        }
    }

    // --- Settings / Preferences ---

    fun onCurrencyChange(currency: CurrencyUnit) {
        viewModelScope.launch {
            preferencesRepository.setCurrency(currency)
            syncUserProfilePrefs()
        }
    }

    fun onInstallmentRateChange(ratePercent: Double) {
        val clamped = ratePercent.coerceIn(0.0, 200.0)
        viewModelScope.launch {
            preferencesRepository.setInstallmentRate(clamped)
            syncUserProfilePrefs()
        }
    }

    fun onResetInstallmentRate() {
        onInstallmentRateChange(PricingInput.DEFAULT_INSTALLMENT_RATE)
    }

    fun onToggleInstallmentEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setInstallmentEnabled(enabled)
            syncUserProfilePrefs()
        }
    }

    fun onTogglePersianDigits(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUsePersianDigits(enabled)
        }
    }

    fun onThemeModeChange(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    fun onCycleThemeMode() {
        val current = _uiState.value.preferences.themeMode
        val next = when (current) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.AMOLED_DARK
            ThemeMode.AMOLED_DARK -> ThemeMode.LIGHT
        }
        onThemeModeChange(next)
    }

    fun onToggleDarkTheme(currentlyDark: Boolean) {
        onCycleThemeMode()
    }

    fun onAccentColorChange(accentColor: AccentColor) {
        viewModelScope.launch {
            preferencesRepository.setAccentColor(accentColor)
        }
    }

    fun onLowStockThresholdChange(threshold: Int) {
        viewModelScope.launch {
            preferencesRepository.setLowStockThreshold(threshold.coerceIn(1, 500))
            syncUserProfilePrefs()
        }
    }

    fun onSaveStoreProfile(
        name: String,
        phone: String,
        address: String,
        website: String = "",
        socialLinks: List<StoreSocialLink>? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.setStoreProfile(name, phone, address, website, socialLinks)
            syncUserProfilePrefs()
        }
    }

    fun onUpdateStoreLogoPath(path: String) {
        viewModelScope.launch {
            preferencesRepository.setStoreLogoPath(path)
            syncUserProfilePrefs()
        }
    }

    fun onAddNewStore(
        name: String,
        phone: String,
        address: String,
        logoPath: String,
        website: String = "",
        socialLinks: List<StoreSocialLink> = emptyList()
    ): Boolean {
        if (name.trim().isEmpty()) return false
        viewModelScope.launch {
            preferencesRepository.addNewStore(name, phone, address, logoPath, website, socialLinks)
            syncUserProfilePrefs()
        }
        return true
    }

    fun onSelectStore(storeId: String) {
        viewModelScope.launch {
            preferencesRepository.selectActiveStore(storeId)
            syncUserProfilePrefs()
        }
    }

    fun onDeleteStore(storeId: String) {
        viewModelScope.launch {
            preferencesRepository.deleteStore(storeId)
            syncUserProfilePrefs()
        }
    }

    // --- Payment Gateways & Commission Fees ---

    fun onTogglePaymentGateway(id: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.togglePaymentGateway(id, enabled)
            syncUserProfilePrefs()
        }
    }

    fun onUpdatePaymentGatewayFee(id: String, feePercent: Double) {
        viewModelScope.launch {
            preferencesRepository.updatePaymentGatewayFee(id, feePercent.coerceIn(0.0, 100.0))
            syncUserProfilePrefs()
        }
    }

    fun onAddCustomPaymentGateway(name: String, feePercent: Double): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        viewModelScope.launch {
            preferencesRepository.addCustomPaymentGateway(clean, feePercent.coerceIn(0.0, 100.0))
            syncUserProfilePrefs()
        }
        return true
    }

    fun onDeleteCustomPaymentGateway(id: String) {
        viewModelScope.launch {
            preferencesRepository.deleteCustomPaymentGateway(id)
            syncUserProfilePrefs()
        }
    }

    fun onPosGridColumnsChange(columns: Int) {
        viewModelScope.launch {
            preferencesRepository.setPosGridColumns(columns.coerceIn(1, 3))
            syncUserProfilePrefs()
        }
    }

    fun onRoundingConfigChange(enabled: Boolean, multiple: Long) {
        viewModelScope.launch {
            preferencesRepository.setRoundingConfig(enabled, multiple)
            syncUserProfilePrefs()
        }
    }

    fun onAddCustomCategory(category: String) {
        val clean = category.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            preferencesRepository.addCustomCategory(clean)
            syncUserProfilePrefs()
        }
    }

    // --- Suppliers CRUD & Debt Payment ---

    fun onSaveSupplier(
        id: Long = 0L,
        name: String,
        phone: String,
        address: String,
        note: String,
        previousName: String? = null
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false
        val existing = if (id > 0L) _uiState.value.suppliers.firstOrNull { it.id == id } else null
        val oldName = previousName?.trim()?.takeIf { it.isNotEmpty() } ?: existing?.name
        val supplier = Supplier(
            id = if (id > 0L) id else 0L,
            name = cleanName,
            phone = phone.trim(),
            address = address.trim(),
            note = note.trim(),
            manualDebtPaid = existing?.manualDebtPaid ?: 0.0,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        viewModelScope.launch {
            val savedId = storeRepository.saveSupplier(supplier, previousName = oldName)
            syncSupplierById(savedId)
            if (!oldName.isNullOrBlank() && !oldName.equals(cleanName, ignoreCase = true)) {
                resyncWarehouseAndInvoicesForSupplier()
            }
        }
        return true
    }

    fun onRecordSupplierDebtPayment(supplierId: Long, amountText: String): Boolean {
        val amount = PricingEngine.parseAmount(amountText)
        if (amount <= 0.0 || supplierId <= 0L) return false
        viewModelScope.launch {
            storeRepository.recordSupplierDebtPayment(supplierId, amount)
            syncSupplierById(supplierId)
        }
        return true
    }

    fun onDeleteSupplier(id: Long, supplierName: String = "") {
        val existingName = supplierName.trim().ifEmpty {
            _uiState.value.suppliers.firstOrNull { it.id == id }?.name.orEmpty()
        }
        if (id <= 0L && existingName.isEmpty()) return
        viewModelScope.launch {
            storeRepository.deleteSupplier(id, existingName)
            if (id > 0L) {
                firestoreSyncRepository?.deleteSupplier(id)
            }
            resyncWarehouseAndInvoicesForSupplier()
        }
    }

    // --- Purchase Invoices (Automatically Updates Warehouse Stock) ---

    fun onRecordPurchaseInvoice(
        selectedSupplier: Supplier?,
        supplierNameText: String,
        purchaseDate: String,
        paymentType: PurchasePaymentType,
        creditDurationDaysText: String,
        dueDate: String,
        note: String,
        lines: List<PurchaseInvoiceLine>,
        updateExistingPurchasePrices: Boolean = true
    ): Boolean {
        val validLines = lines.filter { it.productName.trim().isNotEmpty() && it.quantity > 0 }
        if (validLines.isEmpty()) return false

        val state = _uiState.value
        val prefs = state.preferences
        val nowMillis = System.currentTimeMillis()
        val normalizedDate = JalaliCalendar.normalizeDateString(purchaseDate)
        val nowTime = JalaliCalendar.currentTimeHHmm()
        val invoiceNumber = "PR-${abs(nowMillis % 1_000_000L).toString().padStart(6, '0')}"

        val resolvedSupplierName = (selectedSupplier?.name ?: supplierNameText).trim()
        val existingMatchedSupplier = selectedSupplier
            ?: state.suppliers.firstOrNull {
                resolvedSupplierName.isNotEmpty() &&
                    it.name.trim().equals(resolvedSupplierName, ignoreCase = true)
            }

        val isCredit = paymentType == PurchasePaymentType.CREDIT
        val parsedDuration = PricingEngine.parseAmount(creditDurationDaysText).toInt().coerceIn(0, 3650)
        val normalizedDueDate = if (isCredit) {
            if (dueDate.isNotBlank()) {
                JalaliCalendar.normalizeDateString(dueDate)
            } else {
                JalaliCalendar.shiftDays(normalizedDate, parsedDuration.coerceAtLeast(0))
            }
        } else ""
        val effectiveDuration = if (isCredit) {
            if (parsedDuration > 0) parsedDuration
            else JalaliCalendar.daysBetween(normalizedDate, normalizedDueDate).coerceAtLeast(0)
        } else 0

        val warehouseById = state.warehouseItems.associateBy { it.id }

        viewModelScope.launch {
            val supplierId = existingMatchedSupplier?.id ?: if (resolvedSupplierName.isNotEmpty()) {
                val newSupId = storeRepository.saveSupplier(Supplier(name = resolvedSupplierName))
                syncSupplierById(newSupId)
                newSupId
            } else null

            val invoice = PurchaseInvoice(
                invoiceNumber = invoiceNumber,
                supplierId = supplierId,
                supplierName = resolvedSupplierName,
                purchaseDate = normalizedDate,
                purchaseTime = nowTime,
                currency = prefs.currency,
                paymentType = paymentType,
                creditDurationDays = effectiveDuration,
                dueDate = normalizedDueDate,
                isSettled = !isCredit,
                note = note.trim(),
                items = validLines,
                createdAtMillis = nowMillis
            )

            val savedInvoice = storeRepository.recordPurchaseInvoice(
                invoice = invoice,
                existingWarehouseById = warehouseById,
                defaultInstallmentRatePercent = prefs.installmentRatePercent,
                updateExistingPurchasePrices = updateExistingPurchasePrices
            )
            if (firestoreSyncRepository != null && firebaseAuthRepository?.currentUserId() != null) {
                firestoreSyncRepository.upsertPurchaseInvoice(savedInvoice)
                savedInvoice.items.mapNotNull { it.warehouseItemId }.distinct().forEach {
                    syncWarehouseItemById(it)
                }
            }
        }
        return true
    }

    fun onSetPurchaseInvoiceSettled(id: Long, settled: Boolean) {
        viewModelScope.launch {
            storeRepository.setPurchaseInvoiceSettled(id, settled)
            syncPurchaseInvoiceById(id)
        }
    }

    fun onDeletePurchaseInvoice(invoice: PurchaseInvoice, rollbackStock: Boolean = true) {
        viewModelScope.launch {
            storeRepository.deletePurchaseInvoice(invoice, rollbackStock)
            firestoreSyncRepository?.deletePurchaseInvoice(invoice.id)
            if (rollbackStock) {
                invoice.items.mapNotNull { it.warehouseItemId }.distinct().forEach {
                    syncWarehouseItemById(it)
                }
            }
        }
    }

    // --- Received Funding (فاند دریافتی) CRUD ---

    fun onSaveFundingRecord(
        id: Long = 0L,
        title: String,
        sourceType: FundingSourceType,
        principalText: String,
        monthsText: String,
        interestRateText: String,
        paidInstallmentsText: String,
        receivedDate: String,
        note: String
    ): Boolean {
        val cleanTitle = title.trim()
        val principal = PricingEngine.parseAmount(principalText)
        val months = PricingEngine.parseAmount(monthsText).toInt().coerceIn(1, 360)
        val interestRate = PricingEngine.parseAmount(interestRateText).coerceIn(0.0, 500.0)
        val paid = PricingEngine.parseAmount(paidInstallmentsText).toInt().coerceIn(0, months)
        if (cleanTitle.isEmpty() || principal <= 0.0) return false

        val existing = if (id > 0L) _uiState.value.fundingRecords.firstOrNull { it.id == id } else null
        val prefs = _uiState.value.preferences
        val normalizedDate = JalaliCalendar.normalizeDateString(
            receivedDate.ifBlank { JalaliCalendar.today().toIsoLikeString() }
        )

        val record = FundingRecord(
            id = if (id > 0L) id else 0L,
            title = cleanTitle,
            sourceType = sourceType,
            principalAmount = principal,
            installmentMonths = months,
            interestRatePercent = interestRate,
            paidInstallments = paid,
            receivedDate = normalizedDate,
            currency = existing?.currency ?: prefs.currency,
            note = note.trim(),
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        viewModelScope.launch {
            val savedId = storeRepository.saveFundingRecord(record)
            syncFundingRecordById(savedId)
        }
        return true
    }

    fun onPayFundingInstallment(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch {
            storeRepository.payFundingInstallment(id)
            syncFundingRecordById(id)
        }
    }

    fun onDeleteFundingRecord(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch {
            storeRepository.deleteFundingRecord(id)
            firestoreSyncRepository?.deleteFundingRecord(id)
        }
    }

    // --- Store Expenses (ثبت هزینه‌های فروشگاه) CRUD ---

    fun onSaveStoreExpense(
        id: Long = 0L,
        title: String,
        category: String,
        amountText: String,
        expenseDate: String,
        paymentGatewayName: String,
        note: String
    ): Boolean {
        val cleanTitle = title.trim()
        val amount = PricingEngine.parseAmount(amountText)
        if (cleanTitle.isEmpty() || amount <= 0.0) return false

        val existing = if (id > 0L) _uiState.value.storeExpenses.firstOrNull { it.id == id } else null
        val prefs = _uiState.value.preferences
        val normalizedDate = JalaliCalendar.normalizeDateString(
            expenseDate.ifBlank { JalaliCalendar.today().toIsoLikeString() }
        )

        val expense = StoreExpense(
            id = if (id > 0L) id else 0L,
            title = cleanTitle,
            category = category.trim().ifBlank { "عمومی" },
            amount = amount,
            expenseDate = normalizedDate,
            currency = existing?.currency ?: prefs.currency,
            paymentGatewayName = paymentGatewayName.trim(),
            note = note.trim(),
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        viewModelScope.launch {
            val savedId = storeRepository.saveStoreExpense(expense)
            syncStoreExpenseById(savedId)
        }
        return true
    }

    fun onDeleteStoreExpense(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch {
            storeRepository.deleteStoreExpense(id)
            firestoreSyncRepository?.deleteStoreExpense(id)
        }
    }

    // --- Google Account & Google Drive Cloud Backup ---

    fun setCloudSyncing(syncing: Boolean) {
        _uiState.update { state ->
            state.copy(
                cloudSync = state.cloudSync.copy(
                    isSyncing = syncing,
                    statusMessage = if (syncing) null else state.cloudSync.statusMessage,
                    isError = false
                )
            )
        }
    }

    fun onCloudStatusMessage(message: String, isError: Boolean) {
        _uiState.update { state ->
            state.copy(
                cloudSync = state.cloudSync.copy(
                    isSyncing = false,
                    statusMessage = message,
                    isError = isError
                )
            )
        }
    }

    fun onGoogleAccountConnected(email: String, displayName: String) {
        viewModelScope.launch {
            preferencesRepository.setGoogleAccount(email = email, name = displayName)
        }
    }

    fun onGoogleSignedOut() {
        viewModelScope.launch {
            preferencesRepository.clearGoogleAccount()
            _uiState.update { it.copy(cloudSync = CloudSyncState()) }
        }
    }

    // --- Firebase Auth (Google Sign-In via Credential Manager) & Firestore Realtime Sync ---

    fun signInWithGoogleFirebase(
        activityContext: Context,
        onComplete: (Result<FirebaseAuthenticatedUser>) -> Unit
    ) {
        val authRepo = firebaseAuthRepository
        if (authRepo == null) {
            onComplete(Result.failure(IllegalStateException("سرویس احراز هویت فایربیس در دسترس نیست")))
            return
        }
        viewModelScope.launch {
            setCloudSyncing(true)
            val result = authRepo.signInWithGoogle(activityContext)
            result.onSuccess { user ->
                preferencesRepository.setGoogleAccount(
                    email = user.email,
                    name = user.displayName
                )
                _uiState.update { state ->
                    state.copy(
                        cloudSync = state.cloudSync.copy(
                            isSyncing = false,
                            isFirebaseAuthenticated = true,
                            firebaseUid = user.uid,
                            isError = false
                        )
                    )
                }
            }.onFailure { err ->
                val message = if (err is GoogleSignInCancelledException) {
                    err.message ?: "ورود به حساب گوگل لغو شد"
                } else {
                    friendlyFirestoreMessage(err)
                }
                onCloudStatusMessage(message, isError = true)
            }
            onComplete(result)
        }
    }

    fun signOutFirebaseAndGoogle(
        activityContext: Context,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                firestoreSyncJob?.cancel()
                firestoreSyncJob = null
                bootstrappedUid = null
                if (firebaseAuthRepository != null) {
                    firebaseAuthRepository.signOut(
                        contextForClear = activityContext,
                        onBeforeAuthSignOut = {
                            firestoreSyncJob?.cancel()
                            firestoreSyncJob = null
                        }
                    )
                } else {
                    GoogleDriveBackupService.signOut(activityContext)
                }
                preferencesRepository.clearGoogleAccount()
                _uiState.update { it.copy(cloudSync = CloudSyncState()) }
            }
            onComplete()
        }
    }

    fun onSyncNowToFirestore(onComplete: (Result<Unit>) -> Unit) {
        val user = firebaseAuthRepository?.currentUser()
        val fsRepo = firestoreSyncRepository
        if (user == null || fsRepo == null) {
            val err = IllegalStateException("ابتدا با حساب گوگل وارد شوید")
            onComplete(Result.failure(err))
            return
        }
        viewModelScope.launch {
            setCloudSyncing(true)
            val prefs = preferencesRepository.preferencesFlow.first()
            val warehouse = storeRepository.warehouseItems.first()
            val customers = storeRepository.customers.first()
            val suppliers = storeRepository.suppliers.first()
            val invoices = storeRepository.purchaseInvoices.first()
            val sales = storeRepository.sales.first()
            val funding = storeRepository.fundingRecords.first()
            val expenses = storeRepository.storeExpenses.first()

            val result = fsRepo.pushFullStoreToFirestore(
                user = user,
                preferences = prefs,
                warehouseItems = warehouse,
                customers = customers,
                suppliers = suppliers,
                purchaseInvoices = invoices,
                sales = sales,
                fundingRecords = funding,
                storeExpenses = expenses
            )
            result.onSuccess {
                val stamp = "${JalaliCalendar.today().toIsoLikeString()} • ${JalaliCalendar.currentTimeHHmm()}"
                preferencesRepository.setLastCloudBackupTime(stamp)
                _uiState.update { state ->
                    state.copy(
                        cloudSync = state.cloudSync.copy(
                            isSyncing = false,
                            isFirebaseAuthenticated = true,
                            firebaseUid = user.uid,
                            isRealtimeActive = true,
                            isError = false
                        )
                    )
                }
            }.onFailure { err ->
                onCloudStatusMessage(friendlyFirestoreMessage(err), isError = true)
            }
            onComplete(result)
        }
    }

    fun onRestoreFromFirestore(onComplete: (Result<Boolean>) -> Unit) {
        val user = firebaseAuthRepository?.currentUser()
        val fsRepo = firestoreSyncRepository
        if (user == null || fsRepo == null) {
            onComplete(Result.failure(IllegalStateException("ابتدا با حساب گوگل وارد شوید")))
            return
        }
        viewModelScope.launch {
            setCloudSyncing(true)
            val pullResult = fsRepo.pullFullStoreFromFirestore(user.uid)
            val finalResult = pullResult.mapCatching { snapshot ->
                if (snapshot == null) {
                    false
                } else {
                    applyCloudSnapshotToLocal(snapshot)
                    val stamp = "${JalaliCalendar.today().toIsoLikeString()} • ${JalaliCalendar.currentTimeHHmm()}"
                    preferencesRepository.setLastCloudBackupTime(stamp)
                    true
                }
            }
            finalResult.onSuccess {
                _uiState.update { state ->
                    state.copy(
                        cloudSync = state.cloudSync.copy(
                            isSyncing = false,
                            isFirebaseAuthenticated = true,
                            firebaseUid = user.uid,
                            isRealtimeActive = true,
                            isError = false
                        )
                    )
                }
            }.onFailure { err ->
                onCloudStatusMessage(friendlyFirestoreMessage(err), isError = true)
            }
            onComplete(finalResult)
        }
    }

    private fun startAuthenticatedFirestoreSync(user: FirebaseAuthenticatedUser) {
        val fsRepo = firestoreSyncRepository ?: return
        firestoreSyncJob?.cancel()
        firestoreSyncJob = viewModelScope.launch {
            try {
                val localPrefs = preferencesRepository.preferencesFlow.first()
                if (localPrefs.googleAccountEmail != user.email ||
                    localPrefs.googleAccountName != user.displayName
                ) {
                    preferencesRepository.setGoogleAccount(user.email, user.displayName)
                }

                val localWarehouse = storeRepository.warehouseItems.first()
                val localCustomers = storeRepository.customers.first()
                val localSuppliers = storeRepository.suppliers.first()
                val localInvoices = storeRepository.purchaseInvoices.first()
                val localSales = storeRepository.sales.first()
                val localFunding = storeRepository.fundingRecords.first()
                val localExpenses = storeRepository.storeExpenses.first()
                val isLocalEmpty = localWarehouse.isEmpty() &&
                    localCustomers.isEmpty() &&
                    localSuppliers.isEmpty() &&
                    localInvoices.isEmpty() &&
                    localSales.isEmpty() &&
                    localFunding.isEmpty() &&
                    localExpenses.isEmpty()

                val pullRes = fsRepo.pullFullStoreFromFirestore(user.uid)
                val remoteSnapshot = pullRes.getOrNull()
                if (pullRes.isSuccess) {
                    if (remoteSnapshot == null) {
                        fsRepo.pushFullStoreToFirestore(
                            user = user,
                            preferences = preferencesRepository.preferencesFlow.first(),
                            warehouseItems = localWarehouse,
                            customers = localCustomers,
                            suppliers = localSuppliers,
                            purchaseInvoices = localInvoices,
                            sales = localSales,
                            fundingRecords = localFunding,
                            storeExpenses = localExpenses
                        )
                    } else if (isLocalEmpty) {
                        applyCloudSnapshotToLocal(remoteSnapshot)
                        fsRepo.upsertUserProfile(user, preferencesRepository.preferencesFlow.first())
                    } else {
                        fsRepo.upsertUserProfile(user, preferencesRepository.preferencesFlow.first())
                    }
                    bootstrappedUid = user.uid
                    _uiState.update { state ->
                        state.copy(
                            cloudSync = state.cloudSync.copy(
                                isFirebaseAuthenticated = true,
                                firebaseUid = user.uid,
                                isRealtimeActive = true
                            )
                        )
                    }
                } else {
                    val err = pullRes.exceptionOrNull()
                    if (err != null) {
                        onCloudStatusMessage(friendlyFirestoreMessage(err), isError = true)
                    }
                }

                // Launch live collection listeners for cross-device updates
                launch {
                    fsRepo.observeWarehouseItems(user.uid).collect { event ->
                        when (event) {
                            is FirestoreRealtimeEvent.Data -> {
                                if (!event.isFromCache &&
                                    event.items.toSet() != storeRepository.warehouseItems.first().toSet()
                                ) {
                                    storeRepository.replaceWarehouseItems(event.items)
                                }
                            }
                            is FirestoreRealtimeEvent.Error -> onCloudStatusMessage(event.message, isError = true)
                        }
                    }
                }
                launch {
                    fsRepo.observeCustomers(user.uid).collect { event ->
                        when (event) {
                            is FirestoreRealtimeEvent.Data -> {
                                if (!event.isFromCache &&
                                    event.items.toSet() != storeRepository.customers.first().toSet()
                                ) {
                                    storeRepository.replaceCustomers(event.items)
                                }
                            }
                            is FirestoreRealtimeEvent.Error -> onCloudStatusMessage(event.message, isError = true)
                        }
                    }
                }
                launch {
                    fsRepo.observeSuppliers(user.uid).collect { event ->
                        when (event) {
                            is FirestoreRealtimeEvent.Data -> {
                                if (!event.isFromCache &&
                                    event.items.toSet() != storeRepository.suppliers.first().toSet()
                                ) {
                                    storeRepository.replaceSuppliers(event.items)
                                }
                            }
                            is FirestoreRealtimeEvent.Error -> onCloudStatusMessage(event.message, isError = true)
                        }
                    }
                }
                launch {
                    fsRepo.observePurchaseInvoices(user.uid).collect { event ->
                        when (event) {
                            is FirestoreRealtimeEvent.Data -> {
                                if (!event.isFromCache &&
                                    event.items.toSet() != storeRepository.purchaseInvoices.first().toSet()
                                ) {
                                    storeRepository.replacePurchaseInvoices(event.items)
                                }
                            }
                            is FirestoreRealtimeEvent.Error -> onCloudStatusMessage(event.message, isError = true)
                        }
                    }
                }
                launch {
                    fsRepo.observeSales(user.uid).collect { event ->
                        when (event) {
                            is FirestoreRealtimeEvent.Data -> {
                                if (!event.isFromCache &&
                                    event.items.toSet() != storeRepository.sales.first().toSet()
                                ) {
                                    storeRepository.replaceSales(event.items)
                                }
                            }
                            is FirestoreRealtimeEvent.Error -> onCloudStatusMessage(event.message, isError = true)
                        }
                    }
                }
                launch {
                    fsRepo.observeFundingRecords(user.uid).collect { event ->
                        when (event) {
                            is FirestoreRealtimeEvent.Data -> {
                                if (!event.isFromCache &&
                                    event.items.toSet() != storeRepository.fundingRecords.first().toSet()
                                ) {
                                    storeRepository.replaceFundingRecords(event.items)
                                }
                            }
                            is FirestoreRealtimeEvent.Error -> onCloudStatusMessage(event.message, isError = true)
                        }
                    }
                }
                launch {
                    fsRepo.observeStoreExpenses(user.uid).collect { event ->
                        when (event) {
                            is FirestoreRealtimeEvent.Data -> {
                                if (!event.isFromCache &&
                                    event.items.toSet() != storeRepository.storeExpenses.first().toSet()
                                ) {
                                    storeRepository.replaceStoreExpenses(event.items)
                                }
                            }
                            is FirestoreRealtimeEvent.Error -> onCloudStatusMessage(event.message, isError = true)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onCloudStatusMessage(friendlyFirestoreMessage(e), isError = true)
            }
        }
    }

    private suspend fun applyCloudSnapshotToLocal(snapshot: FirestoreCloudSnapshot) {
        storeRepository.restoreAllData(
            warehouseItems = snapshot.warehouseItems,
            customers = snapshot.customers,
            sales = snapshot.sales,
            suppliers = snapshot.suppliers,
            purchaseInvoices = snapshot.purchaseInvoices,
            fundingRecords = snapshot.fundingRecords,
            storeExpenses = snapshot.storeExpenses
        )
        val activeStore = snapshot.stores.firstOrNull { it.id == snapshot.activeStoreId }
            ?: snapshot.stores.firstOrNull()
        preferencesRepository.applyRestoredSettings(
            currency = snapshot.currency,
            installmentRatePercent = snapshot.installmentRatePercent,
            installmentEnabled = snapshot.installmentEnabled,
            lowStockThreshold = snapshot.lowStockThreshold,
            storeName = activeStore?.name.orEmpty(),
            storePhone = activeStore?.phone.orEmpty(),
            storeAddress = activeStore?.address.orEmpty(),
            storeWebsite = activeStore?.website.orEmpty(),
            storeSocialLinks = activeStore?.socialLinks.orEmpty(),
            paymentGateways = snapshot.paymentGateways,
            posGridColumns = snapshot.posGridColumns,
            roundingEnabled = snapshot.roundingEnabled,
            roundingMultiple = snapshot.roundingMultiple,
            customCategories = snapshot.customCategories
        )
        if (snapshot.stores.isNotEmpty()) {
            preferencesRepository.applyRestoredCloudStores(
                stores = snapshot.stores,
                activeStoreId = snapshot.activeStoreId
            )
        }
    }

    private suspend fun syncUserProfilePrefs() {
        val user = firebaseAuthRepository?.currentUser() ?: return
        val fsRepo = firestoreSyncRepository ?: return
        val latestPrefs = preferencesRepository.preferencesFlow.first()
        fsRepo.upsertUserProfile(user, latestPrefs)
    }

    private suspend fun syncWarehouseItemById(id: Long) {
        if (firestoreSyncRepository == null || firebaseAuthRepository?.currentUserId() == null) return
        storeRepository.getWarehouseItemById(id)?.let {
            firestoreSyncRepository.upsertWarehouseItem(it)
        }
    }

    private suspend fun syncCustomerById(id: Long) {
        if (firestoreSyncRepository == null || firebaseAuthRepository?.currentUserId() == null) return
        storeRepository.getCustomerById(id)?.let {
            firestoreSyncRepository.upsertCustomer(it)
        }
    }

    private suspend fun syncSupplierById(id: Long) {
        if (firestoreSyncRepository == null || firebaseAuthRepository?.currentUserId() == null) return
        storeRepository.getSupplierById(id)?.let {
            firestoreSyncRepository.upsertSupplier(it)
        }
    }

    private suspend fun syncPurchaseInvoiceById(id: Long) {
        if (firestoreSyncRepository == null || firebaseAuthRepository?.currentUserId() == null) return
        storeRepository.getPurchaseInvoiceById(id)?.let {
            firestoreSyncRepository.upsertPurchaseInvoice(it)
        }
    }

    private suspend fun syncFundingRecordById(id: Long) {
        if (firestoreSyncRepository == null || firebaseAuthRepository?.currentUserId() == null) return
        storeRepository.getFundingRecordById(id)?.let {
            firestoreSyncRepository.upsertFundingRecord(it)
        }
    }

    private suspend fun syncStoreExpenseById(id: Long) {
        if (firestoreSyncRepository == null || firebaseAuthRepository?.currentUserId() == null) return
        storeRepository.getStoreExpenseById(id)?.let {
            firestoreSyncRepository.upsertStoreExpense(it)
        }
    }

    private suspend fun resyncWarehouseAndInvoicesForSupplier() {
        if (firestoreSyncRepository == null || firebaseAuthRepository?.currentUserId() == null) return
        storeRepository.warehouseItems.first().forEach {
            firestoreSyncRepository.upsertWarehouseItem(it)
        }
        storeRepository.purchaseInvoices.first().forEach {
            firestoreSyncRepository.upsertPurchaseInvoice(it)
        }
    }

    override fun onCleared() {
        firestoreSyncJob?.cancel()
        firebaseAuthRepository?.release()
        super.onCleared()
    }

    fun onPerformDriveBackup(
        accessToken: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            setCloudSyncing(true)
            val result = runCatching {
                val state = _uiState.value
                val prefs = state.preferences
                val snapshot = StoreBackupSnapshot(
                    storeName = prefs.storeName,
                    storePhone = prefs.storePhone,
                    storeAddress = prefs.storeAddress,
                    storeWebsite = prefs.storeWebsite,
                    storeSocialLinks = prefs.storeSocialLinks,
                    currency = prefs.currency,
                    installmentRatePercent = prefs.installmentRatePercent,
                    installmentEnabled = prefs.installmentEnabled,
                    lowStockThreshold = prefs.lowStockThreshold,
                    posGridColumns = prefs.posGridColumns,
                    roundingEnabled = prefs.roundingEnabled,
                    roundingMultiple = prefs.roundingMultiple,
                    customCategories = prefs.customCategories,
                    paymentGateways = prefs.paymentGateways,
                    warehouseItems = state.warehouseItems,
                    customers = state.customers,
                    suppliers = state.suppliers,
                    purchaseInvoices = state.purchaseInvoices,
                    sales = state.sales,
                    fundingRecords = state.fundingRecords,
                    storeExpenses = state.storeExpenses
                )
                val jsonPayload = StoreBackupSerializer.toJson(snapshot)
                GoogleDriveBackupService.uploadBackup(accessToken, jsonPayload)

                val dateStr = JalaliCalendar.today().toIsoLikeString()
                val timeStr = JalaliCalendar.currentTimeHHmm()
                preferencesRepository.setLastCloudBackupTime("$dateStr • $timeStr")
            }
            _uiState.update { it.copy(cloudSync = it.cloudSync.copy(isSyncing = false)) }
            onComplete(result)
        }
    }

    fun onPerformDriveRestore(
        accessToken: String,
        onComplete: (Result<Boolean>) -> Unit
    ) {
        viewModelScope.launch {
            setCloudSyncing(true)
            val result = runCatching {
                val jsonPayload = GoogleDriveBackupService.downloadBackup(accessToken)
                    ?: return@runCatching false
                val snapshot = StoreBackupSerializer.fromJson(jsonPayload)
                storeRepository.restoreAllData(
                    warehouseItems = snapshot.warehouseItems,
                    customers = snapshot.customers,
                    sales = snapshot.sales,
                    suppliers = snapshot.suppliers,
                    purchaseInvoices = snapshot.purchaseInvoices,
                    fundingRecords = snapshot.fundingRecords,
                    storeExpenses = snapshot.storeExpenses
                )
                preferencesRepository.applyRestoredSettings(
                    currency = snapshot.currency,
                    installmentRatePercent = snapshot.installmentRatePercent,
                    installmentEnabled = snapshot.installmentEnabled,
                    lowStockThreshold = snapshot.lowStockThreshold,
                    storeName = snapshot.storeName,
                    storePhone = snapshot.storePhone,
                    storeAddress = snapshot.storeAddress,
                    storeWebsite = snapshot.storeWebsite,
                    storeSocialLinks = snapshot.storeSocialLinks,
                    paymentGateways = snapshot.paymentGateways,
                    posGridColumns = snapshot.posGridColumns,
                    roundingEnabled = snapshot.roundingEnabled,
                    roundingMultiple = snapshot.roundingMultiple,
                    customCategories = snapshot.customCategories
                )
                true
            }
            _uiState.update { it.copy(cloudSync = it.cloudSync.copy(isSyncing = false)) }
            onComplete(result)
        }
    }

    private fun recomputeDashboard(state: PricingUiState): PricingUiState {
        val report = PricingEngine.buildDashboardReport(
            sales = state.sales,
            period = state.dashboardPeriod,
            customStartDate = state.customStartDate,
            customEndDate = state.customEndDate,
            preferredCurrency = state.preferences.currency,
            usePersianDigits = state.preferences.usePersianDigits
        )
        return state.copy(dashboardReport = report)
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val storeRepository: StoreRepository,
        private val firebaseAuthRepository: FirebaseAuthRepository? = null,
        private val firestoreSyncRepository: FirestoreSyncRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PricingViewModel::class.java)) {
                return PricingViewModel(
                    preferencesRepository = preferencesRepository,
                    storeRepository = storeRepository,
                    firebaseAuthRepository = firebaseAuthRepository,
                    firestoreSyncRepository = firestoreSyncRepository
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
