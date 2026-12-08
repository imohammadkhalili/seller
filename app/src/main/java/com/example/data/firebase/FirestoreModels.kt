package com.example.data.firebase

import androidx.annotation.Keep
import com.example.domain.JalaliCalendar
import com.example.model.CurrencyUnit
import com.example.model.Customer
import com.example.model.DiscountMode
import com.example.model.FundingRecord
import com.example.model.FundingSourceType
import com.example.model.MarginMode
import com.example.model.PaymentGateway
import com.example.model.PaymentMethod
import com.example.model.PricingInput
import com.example.model.PurchaseInvoice
import com.example.model.PurchaseInvoiceLine
import com.example.model.PurchasePaymentType
import com.example.model.SaleRecord
import com.example.model.SaleType
import com.example.model.SocialPlatform
import com.example.model.StoreExpense
import com.example.model.StoreProfile
import com.example.model.StoreSocialLink
import com.example.model.Supplier
import com.example.model.UserPreferences
import com.example.model.WarehouseItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfileSummary(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val role: String = "owner",
    val activeStoreId: String = UserPreferences.DEFAULT_STORE_ID,
    val currencyCode: String = CurrencyUnit.TOMAN.code,
    val installmentRatePercent: Double = PricingInput.DEFAULT_INSTALLMENT_RATE,
    val installmentEnabled: Boolean = true,
    val lowStockThreshold: Int = UserPreferences.DEFAULT_LOW_STOCK_THRESHOLD,
    val posGridColumns: Int = UserPreferences.DEFAULT_POS_GRID_COLUMNS,
    val roundingEnabled: Boolean = false,
    val roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    val storesJson: String = "[]",
    val paymentGatewaysJson: String = "[]",
    val customCategories: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class FirestoreCloudSnapshot(
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val installmentRatePercent: Double = PricingInput.DEFAULT_INSTALLMENT_RATE,
    val installmentEnabled: Boolean = true,
    val lowStockThreshold: Int = UserPreferences.DEFAULT_LOW_STOCK_THRESHOLD,
    val posGridColumns: Int = UserPreferences.DEFAULT_POS_GRID_COLUMNS,
    val roundingEnabled: Boolean = false,
    val roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    val stores: List<StoreProfile> = emptyList(),
    val activeStoreId: String = UserPreferences.DEFAULT_STORE_ID,
    val paymentGateways: List<PaymentGateway> = PaymentGateway.DEFAULT_GATEWAYS,
    val customCategories: List<String> = emptyList(),
    val warehouseItems: List<WarehouseItem> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val purchaseInvoices: List<PurchaseInvoice> = emptyList(),
    val sales: List<SaleRecord> = emptyList(),
    val fundingRecords: List<FundingRecord> = emptyList(),
    val storeExpenses: List<StoreExpense> = emptyList()
) {
    val hasAnyRecords: Boolean
        get() = warehouseItems.isNotEmpty() ||
            customers.isNotEmpty() ||
            suppliers.isNotEmpty() ||
            purchaseInvoices.isNotEmpty() ||
            sales.isNotEmpty() ||
            fundingRecords.isNotEmpty() ||
            storeExpenses.isNotEmpty()
}

internal object FirestoreMappers {

    // --- User Profile ---

    fun userProfileCreateMap(
        user: FirebaseAuthenticatedUser,
        prefs: UserPreferences
    ): Map<String, Any> =
        (userProfileMutableFields(user, prefs) + mapOf(
            "uid" to user.uid,
            "role" to "owner",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ))

    fun userProfileUpdateMap(
        user: FirebaseAuthenticatedUser,
        prefs: UserPreferences
    ): Map<String, Any> =
        userProfileMutableFields(user, prefs) + mapOf(
            "updatedAt" to FieldValue.serverTimestamp()
        )

    private fun userProfileMutableFields(
        user: FirebaseAuthenticatedUser,
        prefs: UserPreferences
    ): Map<String, Any> {
        val cleanStoresJson = encodeStoresJson(prefs.stores).take(100_000)
        val cleanGatewaysJson = encodeGatewaysJson(prefs.paymentGateways).take(50_000)
        val cleanCategories = prefs.customCategories
            .map { it.trim().take(100) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(200)
        val map = mutableMapOf<String, Any>(
            "email" to user.email.trim().take(160),
            "displayName" to user.displayName.trim().take(120),
            "activeStoreId" to prefs.activeStoreId.trim().ifEmpty { UserPreferences.DEFAULT_STORE_ID }.take(64),
            "currencyCode" to prefs.currency.code,
            "installmentRatePercent" to prefs.installmentRatePercent.safeFinite().coerceIn(0.0, 200.0),
            "installmentEnabled" to prefs.installmentEnabled,
            "lowStockThreshold" to prefs.lowStockThreshold.coerceIn(1, 500),
            "posGridColumns" to prefs.posGridColumns.coerceIn(1, 3),
            "roundingEnabled" to prefs.roundingEnabled,
            "roundingMultiple" to prefs.roundingMultiple.coerceIn(100L, 10_000_000L),
            "storesJson" to cleanStoresJson,
            "paymentGatewaysJson" to cleanGatewaysJson,
            "customCategories" to cleanCategories
        )
        if (user.photoUrl.isNotBlank()) {
            map["photoUrl"] = user.photoUrl.trim().take(500)
        }
        return map
    }

    fun DocumentSnapshot.toProfilePreferencesOrNull(): FirestoreUserProfileSummary? {
        val data = data ?: return null
        val customCats = (data["customCategories"] as? List<*>)
            ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
            ?: emptyList()
        return FirestoreUserProfileSummary(
            uid = (data["uid"] as? String).orEmpty(),
            email = (data["email"] as? String).orEmpty(),
            displayName = (data["displayName"] as? String).orEmpty(),
            photoUrl = (data["photoUrl"] as? String).orEmpty(),
            role = (data["role"] as? String).orEmpty().ifBlank { "owner" },
            activeStoreId = (data["activeStoreId"] as? String).orEmpty().ifBlank { UserPreferences.DEFAULT_STORE_ID },
            currencyCode = (data["currencyCode"] as? String).orEmpty().ifBlank { CurrencyUnit.TOMAN.code },
            installmentRatePercent = (data["installmentRatePercent"] as? Number)?.toDouble()?.safeFinite()?.coerceIn(0.0, 200.0)
                ?: PricingInput.DEFAULT_INSTALLMENT_RATE,
            installmentEnabled = (data["installmentEnabled"] as? Boolean) ?: true,
            lowStockThreshold = (data["lowStockThreshold"] as? Number)?.toInt()?.coerceIn(1, 500)
                ?: UserPreferences.DEFAULT_LOW_STOCK_THRESHOLD,
            posGridColumns = (data["posGridColumns"] as? Number)?.toInt()?.coerceIn(1, 3)
                ?: UserPreferences.DEFAULT_POS_GRID_COLUMNS,
            roundingEnabled = (data["roundingEnabled"] as? Boolean) ?: false,
            roundingMultiple = (data["roundingMultiple"] as? Number)?.toLong()?.coerceIn(100L, 10_000_000L)
                ?: UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
            storesJson = (data["storesJson"] as? String).orEmpty(),
            paymentGatewaysJson = (data["paymentGatewaysJson"] as? String).orEmpty(),
            customCategories = customCats,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    // --- WarehouseItem ---

    fun WarehouseItem.toCreateMap(userId: String): Map<String, Any> =
        toMutableMap() + mapOf(
            "userId" to userId,
            "localId" to id.coerceAtLeast(0L),
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    fun WarehouseItem.toUpdateMap(): Map<String, Any> =
        toMutableMap() + mapOf("updatedAt" to FieldValue.serverTimestamp())

    private fun WarehouseItem.toMutableMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifEmpty { "کالا" }.take(200),
        "productCode" to productCode.trim().take(80),
        "category" to category.trim().take(100),
        "supplierName" to supplierName.trim().take(120),
        "purchaseDate" to purchaseDate.trim().take(32),
        "purchasePrice" to purchasePrice.safeNonNeg(),
        "freightPercent" to freightPercent.safeNonNeg().coerceIn(0.0, 1000.0),
        "unitFreightCost" to unitFreightCost.safeNonNeg(),
        "unitTotalCost" to unitTotalCost.safeNonNeg(),
        "unitMarginAmount" to unitMarginAmount.safeFinite(),
        "cashPrice" to cashPrice.safeNonNeg(),
        "installmentPrice" to installmentPrice.safeNonNeg(),
        "manualInstallmentPrice" to isManualInstallmentPrice,
        "installmentRatePercent" to installmentRatePercent.safeNonNeg().coerceIn(0.0, 200.0),
        "marginModeName" to marginMode.name,
        "marginInputText" to marginInputText.take(40),
        "stockQuantity" to stockQuantity.coerceIn(0, 1_000_000),
        "note" to note.trim().take(500),
        "currencyCode" to currency.code,
        "purchasePaymentTypeCode" to purchasePaymentType.code,
        "creditDurationDays" to creditDurationDays.coerceIn(0, 3650),
        "dueDate" to dueDate.trim().take(32),
        "creditAmount" to creditAmount.safeNonNeg(),
        "supplierSettled" to isSupplierSettled
    )

    fun DocumentSnapshot.toWarehouseItemOrNull(): WarehouseItem? {
        val data = data ?: return null
        val localId = (data["localId"] as? Number)?.toLong()?.takeIf { it > 0L }
            ?: id.toLongOrNull()?.takeIf { it > 0L }
            ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val rawMode = data["marginModeName"] as? String
        return WarehouseItem(
            id = localId,
            name = name,
            productCode = (data["productCode"] as? String).orEmpty().trim(),
            category = (data["category"] as? String).orEmpty().trim(),
            supplierName = (data["supplierName"] as? String).orEmpty().trim(),
            purchaseDate = JalaliCalendar.normalizeDateString((data["purchaseDate"] as? String).orEmpty()),
            purchasePrice = (data["purchasePrice"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            freightPercent = (data["freightPercent"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            unitFreightCost = (data["unitFreightCost"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            unitTotalCost = (data["unitTotalCost"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            unitMarginAmount = (data["unitMarginAmount"] as? Number)?.toDouble()?.safeFinite() ?: 0.0,
            cashPrice = (data["cashPrice"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            installmentPrice = (data["installmentPrice"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            isManualInstallmentPrice = (data["manualInstallmentPrice"] as? Boolean) ?: false,
            installmentRatePercent = (data["installmentRatePercent"] as? Number)?.toDouble()?.safeNonNeg()?.coerceIn(0.0, 200.0)
                ?: PricingInput.DEFAULT_INSTALLMENT_RATE,
            marginMode = MarginMode.entries.firstOrNull { it.name == rawMode } ?: MarginMode.FIXED_AMOUNT,
            marginInputText = (data["marginInputText"] as? String).orEmpty(),
            stockQuantity = (data["stockQuantity"] as? Number)?.toInt()?.coerceIn(0, 1_000_000) ?: 0,
            note = (data["note"] as? String).orEmpty(),
            currency = CurrencyUnit.fromCode(data["currencyCode"] as? String),
            purchasePaymentType = PurchasePaymentType.fromCode(data["purchasePaymentTypeCode"] as? String),
            creditDurationDays = (data["creditDurationDays"] as? Number)?.toInt()?.coerceIn(0, 3650) ?: 0,
            dueDate = (data["dueDate"] as? String).orEmpty(),
            creditAmount = (data["creditAmount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            isSupplierSettled = (data["supplierSettled"] as? Boolean) ?: false,
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L)
                ?: System.currentTimeMillis()
        )
    }

    // --- Customer ---

    fun Customer.toCreateMap(userId: String): Map<String, Any> =
        toMutableMap() + mapOf(
            "userId" to userId,
            "localId" to id.coerceAtLeast(0L),
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    fun Customer.toUpdateMap(): Map<String, Any> =
        toMutableMap() + mapOf("updatedAt" to FieldValue.serverTimestamp())

    private fun Customer.toMutableMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifEmpty { "مشتری" }.take(200),
        "phone" to phone.trim().take(40),
        "address" to address.trim().take(400),
        "note" to note.trim().take(500),
        "manualDebtPaid" to manualDebtPaid.safeNonNeg(),
        "vip" to isVip
    )

    fun DocumentSnapshot.toCustomerOrNull(): Customer? {
        val data = data ?: return null
        val localId = (data["localId"] as? Number)?.toLong()?.takeIf { it > 0L }
            ?: id.toLongOrNull()?.takeIf { it > 0L }
            ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return Customer(
            id = localId,
            name = name,
            phone = (data["phone"] as? String).orEmpty(),
            address = (data["address"] as? String).orEmpty(),
            note = (data["note"] as? String).orEmpty(),
            manualDebtPaid = (data["manualDebtPaid"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            isVip = (data["vip"] as? Boolean) ?: false,
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L)
                ?: System.currentTimeMillis()
        )
    }

    // --- Supplier ---

    fun Supplier.toCreateMap(userId: String): Map<String, Any> =
        toMutableMap() + mapOf(
            "userId" to userId,
            "localId" to id.coerceAtLeast(0L),
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    fun Supplier.toUpdateMap(): Map<String, Any> =
        toMutableMap() + mapOf("updatedAt" to FieldValue.serverTimestamp())

    private fun Supplier.toMutableMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifEmpty { "تأمین‌کننده" }.take(200),
        "phone" to phone.trim().take(40),
        "address" to address.trim().take(400),
        "note" to note.trim().take(500),
        "manualDebtPaid" to manualDebtPaid.safeNonNeg()
    )

    fun DocumentSnapshot.toSupplierOrNull(): Supplier? {
        val data = data ?: return null
        val localId = (data["localId"] as? Number)?.toLong()?.takeIf { it > 0L }
            ?: id.toLongOrNull()?.takeIf { it > 0L }
            ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return Supplier(
            id = localId,
            name = name,
            phone = (data["phone"] as? String).orEmpty(),
            address = (data["address"] as? String).orEmpty(),
            note = (data["note"] as? String).orEmpty(),
            manualDebtPaid = (data["manualDebtPaid"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L)
                ?: System.currentTimeMillis()
        )
    }

    // --- PurchaseInvoice ---

    fun PurchaseInvoice.toCreateMap(userId: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "localId" to id.coerceAtLeast(0L),
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        map.putAll(toMutableFields(isCreate = true))
        return map
    }

    fun PurchaseInvoice.toUpdateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        map.putAll(toMutableFields(isCreate = false))
        return map
    }

    private fun PurchaseInvoice.toMutableFields(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "invoiceNumber" to invoiceNumber.trim().take(64),
            "supplierName" to supplierName.trim().take(200),
            "purchaseDate" to purchaseDate.trim().take(32),
            "purchaseTime" to purchaseTime.trim().take(16),
            "currencyCode" to currency.code,
            "paymentTypeCode" to paymentType.code,
            "creditDurationDays" to creditDurationDays.coerceIn(0, 3650),
            "dueDate" to dueDate.trim().take(32),
            "settled" to isSettled,
            "note" to note.trim().take(500),
            "itemsJson" to encodePurchaseLines(items).take(100_000)
        )
        val validSupId = supplierId?.takeIf { it >= 0L }
        if (validSupId != null) {
            map["supplierId"] = validSupId
        } else if (!isCreate) {
            map["supplierId"] = FieldValue.delete()
        }
        return map
    }

    fun DocumentSnapshot.toPurchaseInvoiceOrNull(): PurchaseInvoice? {
        val data = data ?: return null
        val localId = (data["localId"] as? Number)?.toLong()?.takeIf { it > 0L }
            ?: id.toLongOrNull()?.takeIf { it > 0L }
            ?: return null
        return PurchaseInvoice(
            id = localId,
            invoiceNumber = (data["invoiceNumber"] as? String).orEmpty(),
            supplierId = (data["supplierId"] as? Number)?.toLong()?.takeIf { it > 0L },
            supplierName = (data["supplierName"] as? String).orEmpty(),
            purchaseDate = JalaliCalendar.normalizeDateString((data["purchaseDate"] as? String).orEmpty()),
            purchaseTime = (data["purchaseTime"] as? String).orEmpty(),
            currency = CurrencyUnit.fromCode(data["currencyCode"] as? String),
            paymentType = PurchasePaymentType.fromCode(data["paymentTypeCode"] as? String),
            creditDurationDays = (data["creditDurationDays"] as? Number)?.toInt()?.coerceIn(0, 3650) ?: 0,
            dueDate = (data["dueDate"] as? String).orEmpty(),
            isSettled = (data["settled"] as? Boolean) ?: false,
            note = (data["note"] as? String).orEmpty(),
            items = decodePurchaseLines((data["itemsJson"] as? String).orEmpty()),
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L)
                ?: System.currentTimeMillis()
        )
    }

    // --- SaleRecord ---

    fun SaleRecord.toCreateMap(userId: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "localId" to id.coerceAtLeast(0L),
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        map.putAll(toMutableFields(isCreate = true))
        return map
    }

    fun SaleRecord.toUpdateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        map.putAll(toMutableFields(isCreate = false))
        return map
    }

    private fun SaleRecord.toMutableFields(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "invoiceId" to invoiceId.trim().take(64),
            "customerName" to customerName.trim().take(200),
            "productName" to productName.trim().take(200),
            "saleDate" to saleDate.trim().take(32),
            "saleTime" to saleTime.trim().take(16),
            "quantity" to quantity.coerceIn(1, 100_000),
            "saleTypeCode" to saleType.code,
            "currencyCode" to currency.code,
            "unitPurchasePrice" to unitPurchasePrice.safeNonNeg(),
            "freightPercent" to freightPercent.safeNonNeg(),
            "unitFreightCost" to unitFreightCost.safeNonNeg(),
            "unitTotalCost" to unitTotalCost.safeNonNeg(),
            "unitMarginAmount" to unitMarginAmount.safeFinite(),
            "unitCashPrice" to unitCashPrice.safeNonNeg(),
            "unitInstallmentPrice" to unitInstallmentPrice.safeNonNeg(),
            "installmentRatePercent" to installmentRatePercent.safeNonNeg().coerceIn(0.0, 200.0),
            "installmentMonths" to installmentMonths.coerceIn(1, 60),
            "downPayment" to downPayment.safeNonNeg(),
            "marginModeName" to marginMode.name,
            "marginInputText" to marginInputText.take(40),
            "discountModeName" to discountMode.name,
            "discountInputValue" to discountInputValue.safeNonNeg(),
            "discountAmount" to discountAmount.safeNonNeg(),
            "paymentMethodCode" to paymentMethod.code,
            "cashPaidAmount" to cashPaidAmount.safeNonNeg(),
            "nonCashPaidAmount" to nonCashPaidAmount.safeNonNeg(),
            "debtAmount" to debtAmount.safeNonNeg(),
            "paymentGatewayId" to paymentGatewayId.take(80),
            "paymentGatewayName" to paymentGatewayName.take(80),
            "gatewayFeePercent" to gatewayFeePercent.safeNonNeg().coerceIn(0.0, 100.0),
            "gatewayFeeAmount" to gatewayFeeAmount.safeNonNeg(),
            "customerNote" to customerNote.trim().take(500)
        )
        val validItemId = warehouseItemId?.takeIf { it >= 0L }
        if (validItemId != null) {
            map["warehouseItemId"] = validItemId
        } else if (!isCreate) {
            map["warehouseItemId"] = FieldValue.delete()
        }
        val validCustId = customerId?.takeIf { it >= 0L }
        if (validCustId != null) {
            map["customerId"] = validCustId
        } else if (!isCreate) {
            map["customerId"] = FieldValue.delete()
        }
        return map
    }

    fun DocumentSnapshot.toSaleRecordOrNull(): SaleRecord? {
        val data = data ?: return null
        val localId = (data["localId"] as? Number)?.toLong()?.takeIf { it > 0L }
            ?: id.toLongOrNull()?.takeIf { it > 0L }
            ?: return null
        val rawMargin = data["marginModeName"] as? String
        val rawDiscount = data["discountModeName"] as? String
        return SaleRecord(
            id = localId,
            invoiceId = (data["invoiceId"] as? String).orEmpty(),
            warehouseItemId = (data["warehouseItemId"] as? Number)?.toLong()?.takeIf { it > 0L },
            customerId = (data["customerId"] as? Number)?.toLong()?.takeIf { it > 0L },
            customerName = (data["customerName"] as? String).orEmpty(),
            productName = (data["productName"] as? String).orEmpty(),
            saleDate = JalaliCalendar.normalizeDateString((data["saleDate"] as? String).orEmpty()),
            saleTime = (data["saleTime"] as? String).orEmpty(),
            quantity = (data["quantity"] as? Number)?.toInt()?.coerceIn(1, 100_000) ?: 1,
            saleType = SaleType.fromCode(data["saleTypeCode"] as? String),
            currency = CurrencyUnit.fromCode(data["currencyCode"] as? String),
            unitPurchasePrice = (data["unitPurchasePrice"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            freightPercent = (data["freightPercent"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            unitFreightCost = (data["unitFreightCost"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            unitTotalCost = (data["unitTotalCost"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            unitMarginAmount = (data["unitMarginAmount"] as? Number)?.toDouble()?.safeFinite() ?: 0.0,
            unitCashPrice = (data["unitCashPrice"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            unitInstallmentPrice = (data["unitInstallmentPrice"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            installmentRatePercent = (data["installmentRatePercent"] as? Number)?.toDouble()?.safeNonNeg()?.coerceIn(0.0, 200.0)
                ?: PricingInput.DEFAULT_INSTALLMENT_RATE,
            installmentMonths = (data["installmentMonths"] as? Number)?.toInt()?.coerceIn(1, 60)
                ?: PricingInput.DEFAULT_INSTALLMENT_MONTHS,
            downPayment = (data["downPayment"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            marginMode = MarginMode.entries.firstOrNull { it.name == rawMargin } ?: MarginMode.FIXED_AMOUNT,
            marginInputText = (data["marginInputText"] as? String).orEmpty(),
            discountMode = DiscountMode.entries.firstOrNull { it.name == rawDiscount } ?: DiscountMode.FIXED_AMOUNT,
            discountInputValue = (data["discountInputValue"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            discountAmount = (data["discountAmount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            paymentMethod = PaymentMethod.fromCode(data["paymentMethodCode"] as? String),
            cashPaidAmount = (data["cashPaidAmount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            nonCashPaidAmount = (data["nonCashPaidAmount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            debtAmount = (data["debtAmount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            paymentGatewayId = (data["paymentGatewayId"] as? String).orEmpty(),
            paymentGatewayName = (data["paymentGatewayName"] as? String).orEmpty(),
            gatewayFeePercent = (data["gatewayFeePercent"] as? Number)?.toDouble()?.safeNonNeg()?.coerceIn(0.0, 100.0) ?: 0.0,
            gatewayFeeAmount = (data["gatewayFeeAmount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            customerNote = (data["customerNote"] as? String).orEmpty(),
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L)
                ?: System.currentTimeMillis()
        )
    }

    // --- FundingRecord ---

    fun FundingRecord.toCreateMap(userId: String): Map<String, Any> =
        toMutableMap() + mapOf(
            "userId" to userId,
            "localId" to id.coerceAtLeast(0L),
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    fun FundingRecord.toUpdateMap(): Map<String, Any> =
        toMutableMap() + mapOf("updatedAt" to FieldValue.serverTimestamp())

    private fun FundingRecord.toMutableMap(): Map<String, Any> {
        val months = installmentMonths.coerceIn(1, 360)
        return mapOf(
            "title" to title.trim().ifEmpty { "فاند" }.take(200),
            "sourceTypeCode" to sourceType.code,
            "principalAmount" to principalAmount.safeNonNeg().coerceAtLeast(1.0),
            "installmentMonths" to months,
            "interestRatePercent" to interestRatePercent.safeNonNeg().coerceIn(0.0, 500.0),
            "paidInstallments" to paidInstallments.coerceIn(0, months),
            "receivedDate" to receivedDate.trim().take(32),
            "currencyCode" to currency.code,
            "note" to note.trim().take(500)
        )
    }

    fun DocumentSnapshot.toFundingRecordOrNull(): FundingRecord? {
        val data = data ?: return null
        val localId = (data["localId"] as? Number)?.toLong()?.takeIf { it > 0L }
            ?: id.toLongOrNull()?.takeIf { it > 0L }
            ?: return null
        val title = (data["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val months = (data["installmentMonths"] as? Number)?.toInt()?.coerceIn(1, 360) ?: 12
        return FundingRecord(
            id = localId,
            title = title,
            sourceType = FundingSourceType.fromCode(data["sourceTypeCode"] as? String),
            principalAmount = (data["principalAmount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            installmentMonths = months,
            interestRatePercent = (data["interestRatePercent"] as? Number)?.toDouble()?.safeNonNeg()?.coerceIn(0.0, 500.0) ?: 0.0,
            paidInstallments = (data["paidInstallments"] as? Number)?.toInt()?.coerceIn(0, months) ?: 0,
            receivedDate = (data["receivedDate"] as? String).orEmpty().ifBlank { JalaliCalendar.today().toIsoLikeString() },
            currency = CurrencyUnit.fromCode(data["currencyCode"] as? String),
            note = (data["note"] as? String).orEmpty(),
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L)
                ?: System.currentTimeMillis()
        )
    }

    // --- StoreExpense ---

    fun StoreExpense.toCreateMap(userId: String): Map<String, Any> =
        toMutableMap() + mapOf(
            "userId" to userId,
            "localId" to id.coerceAtLeast(0L),
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    fun StoreExpense.toUpdateMap(): Map<String, Any> =
        toMutableMap() + mapOf("updatedAt" to FieldValue.serverTimestamp())

    private fun StoreExpense.toMutableMap(): Map<String, Any> = mapOf(
        "title" to title.trim().ifEmpty { "هزینه" }.take(200),
        "category" to category.trim().take(100),
        "amount" to amount.safeNonNeg().coerceAtLeast(1.0),
        "expenseDate" to expenseDate.trim().take(32),
        "paymentGatewayName" to paymentGatewayName.trim().take(80),
        "currencyCode" to currency.code,
        "note" to note.trim().take(500)
    )

    fun DocumentSnapshot.toStoreExpenseOrNull(): StoreExpense? {
        val data = data ?: return null
        val localId = (data["localId"] as? Number)?.toLong()?.takeIf { it > 0L }
            ?: id.toLongOrNull()?.takeIf { it > 0L }
            ?: return null
        val title = (data["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return StoreExpense(
            id = localId,
            title = title,
            category = (data["category"] as? String).orEmpty(),
            amount = (data["amount"] as? Number)?.toDouble()?.safeNonNeg() ?: 0.0,
            expenseDate = (data["expenseDate"] as? String).orEmpty().ifBlank { JalaliCalendar.today().toIsoLikeString() },
            paymentGatewayName = (data["paymentGatewayName"] as? String).orEmpty(),
            currency = CurrencyUnit.fromCode(data["currencyCode"] as? String),
            note = (data["note"] as? String).orEmpty(),
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L)
                ?: System.currentTimeMillis()
        )
    }

    // --- JSON helpers ---

    private fun encodePurchaseLines(lines: List<PurchaseInvoiceLine>): String {
        val arr = JSONArray()
        lines.forEach { line ->
            arr.put(JSONObject().apply {
                if (line.warehouseItemId != null) put("warehouseItemId", line.warehouseItemId)
                put("productName", line.productName)
                put("category", line.category)
                put("quantity", line.quantity)
                put("unitPurchasePrice", line.unitPurchasePrice)
                put("unitSellPrice", line.unitSellPrice)
            })
        }
        return arr.toString()
    }

    private fun decodePurchaseLines(raw: String): List<PurchaseInvoiceLine> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("productName", "").trim()
                    if (name.isEmpty()) continue
                    val wid = if (obj.has("warehouseItemId") && !obj.isNull("warehouseItemId")) {
                        obj.optLong("warehouseItemId", 0L).takeIf { it > 0L }
                    } else null
                    add(
                        PurchaseInvoiceLine(
                            warehouseItemId = wid,
                            productName = name,
                            category = obj.optString("category", ""),
                            quantity = obj.optInt("quantity", 1).coerceAtLeast(1),
                            unitPurchasePrice = obj.optDouble("unitPurchasePrice", 0.0).safeNonNeg(),
                            unitSellPrice = obj.optDouble("unitSellPrice", 0.0).safeNonNeg()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun parseStoresJson(raw: String?): List<StoreProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { "store_$i" }
                    val socialsArr = obj.optJSONArray("socialLinks")
                    val socials = if (socialsArr != null) {
                        buildList {
                            for (j in 0 until socialsArr.length()) {
                                val sObj = socialsArr.optJSONObject(j) ?: continue
                                val handle = sObj.optString("handle", "").trim()
                                if (handle.isEmpty()) continue
                                add(
                                    StoreSocialLink(
                                        id = sObj.optString("id").ifBlank { "social_${i}_$j" },
                                        platform = SocialPlatform.fromCode(sObj.optString("platform")),
                                        handle = handle
                                    )
                                )
                            }
                        }
                    } else emptyList()
                    add(
                        StoreProfile(
                            id = id,
                            name = obj.optString("name", ""),
                            phone = obj.optString("phone", ""),
                            address = obj.optString("address", ""),
                            logoPath = obj.optString("logoPath", ""),
                            website = obj.optString("website", ""),
                            socialLinks = socials
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStoresJson(stores: List<StoreProfile>): String {
        val arr = JSONArray()
        stores.forEach { store ->
            arr.put(JSONObject().apply {
                put("id", store.id)
                put("name", store.name)
                put("phone", store.phone)
                put("address", store.address)
                put("logoPath", "") // Never store local filesystem paths in cloud JSON
                put("website", store.website)
                put("socialLinks", JSONArray().apply {
                    store.socialLinks.forEach { link ->
                        put(JSONObject().apply {
                            put("id", link.id)
                            put("platform", link.platform.code)
                            put("handle", link.handle)
                        })
                    }
                })
            })
        }
        return arr.toString()
    }

    fun parseGatewaysJson(raw: String?): List<PaymentGateway> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isEmpty()) continue
                    val id = obj.optString("id").ifBlank { "gw_$i" }
                    val rawFee = obj.optDouble("feePercent", 0.0)
                    val safeFee = if (rawFee.isNaN() || rawFee.isInfinite()) 0.0 else rawFee.coerceIn(0.0, 100.0)
                    add(
                        PaymentGateway(
                            id = id,
                            name = name,
                            feePercent = safeFee,
                            isEnabled = obj.optBoolean("isEnabled", true),
                            isCustom = obj.optBoolean("isCustom", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeGatewaysJson(gateways: List<PaymentGateway>): String {
        val arr = JSONArray()
        gateways.forEach { gw ->
            arr.put(JSONObject().apply {
                put("id", gw.id)
                put("name", gw.name)
                put("feePercent", gw.feePercent)
                put("isEnabled", gw.isEnabled)
                put("isCustom", gw.isCustom)
            })
        }
        return arr.toString()
    }

    private fun Double.safeFinite(): Double = if (isNaN() || isInfinite()) 0.0 else this
    private fun Double.safeNonNeg(): Double = safeFinite().coerceAtLeast(0.0)
}
