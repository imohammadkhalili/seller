package com.example.domain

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
import com.example.model.StoreSocialLink
import com.example.model.Supplier
import com.example.model.UserPreferences
import com.example.model.WarehouseItem
import org.json.JSONArray
import org.json.JSONObject

data class StoreBackupSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val storeName: String = "",
    val storePhone: String = "",
    val storeAddress: String = "",
    val storeWebsite: String = "",
    val storeSocialLinks: List<StoreSocialLink> = emptyList(),
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val installmentRatePercent: Double = PricingInput.DEFAULT_INSTALLMENT_RATE,
    val installmentEnabled: Boolean = true,
    val lowStockThreshold: Int = UserPreferences.DEFAULT_LOW_STOCK_THRESHOLD,
    val posGridColumns: Int = UserPreferences.DEFAULT_POS_GRID_COLUMNS,
    val roundingEnabled: Boolean = false,
    val roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    val customCategories: List<String> = emptyList(),
    val paymentGateways: List<PaymentGateway> = PaymentGateway.DEFAULT_GATEWAYS,
    val warehouseItems: List<WarehouseItem> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val purchaseInvoices: List<PurchaseInvoice> = emptyList(),
    val sales: List<SaleRecord> = emptyList(),
    val fundingRecords: List<FundingRecord> = emptyList(),
    val storeExpenses: List<StoreExpense> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object StoreBackupSerializer {

    private const val MAX_RECORDS_PER_TABLE = 20_000

    fun toJson(snapshot: StoreBackupSnapshot): String {
        val root = JSONObject().apply {
            put("app", "Seller")
            put("schemaVersion", snapshot.schemaVersion)
            put("exportedAtMillis", snapshot.exportedAtMillis)
            put("settings", JSONObject().apply {
                put("storeName", snapshot.storeName)
                put("storePhone", snapshot.storePhone)
                put("storeAddress", snapshot.storeAddress)
                put("storeWebsite", snapshot.storeWebsite)
                put("storeSocialLinks", JSONArray().apply {
                    snapshot.storeSocialLinks.forEach { link ->
                        put(JSONObject().apply {
                            put("id", link.id)
                            put("platform", link.platform.code)
                            put("handle", link.handle)
                        })
                    }
                })
                put("currency", snapshot.currency.code)
                put("installmentRatePercent", snapshot.installmentRatePercent)
                put("installmentEnabled", snapshot.installmentEnabled)
                put("lowStockThreshold", snapshot.lowStockThreshold)
                put("posGridColumns", snapshot.posGridColumns.coerceIn(1, 3))
                put("roundingEnabled", snapshot.roundingEnabled)
                put("roundingMultiple", snapshot.roundingMultiple.coerceAtLeast(1L))
                put("customCategories", JSONArray().apply {
                    snapshot.customCategories.forEach { cat ->
                        val clean = cat.trim()
                        if (clean.isNotEmpty()) put(clean)
                    }
                })
                put("paymentGateways", JSONArray().apply {
                    snapshot.paymentGateways.forEach { gw ->
                        put(JSONObject().apply {
                            put("id", gw.id)
                            put("name", gw.name)
                            put("feePercent", gw.feePercent)
                            put("isEnabled", gw.isEnabled)
                            put("isCustom", gw.isCustom)
                        })
                    }
                })
            })
            put("warehouseItems", JSONArray().apply {
                snapshot.warehouseItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("productCode", item.productCode)
                        put("category", item.category)
                        put("supplierName", item.supplierName)
                        put("purchaseDate", item.purchaseDate)
                        put("purchasePrice", item.purchasePrice)
                        put("freightPercent", item.freightPercent)
                        put("unitFreightCost", item.unitFreightCost)
                        put("unitTotalCost", item.unitTotalCost)
                        put("unitMarginAmount", item.unitMarginAmount)
                        put("cashPrice", item.cashPrice)
                        put("installmentPrice", item.installmentPrice)
                        put("isManualInstallmentPrice", item.isManualInstallmentPrice)
                        put("installmentRatePercent", item.installmentRatePercent)
                        put("marginMode", item.marginMode.name)
                        put("marginInputText", item.marginInputText)
                        put("stockQuantity", item.stockQuantity)
                        put("note", item.note)
                        put("currency", item.currency.code)
                        put("purchasePaymentType", item.purchasePaymentType.code)
                        put("creditDurationDays", item.creditDurationDays)
                        put("dueDate", item.dueDate)
                        put("creditAmount", item.creditAmount)
                        put("isSupplierSettled", item.isSupplierSettled)
                        put("createdAtMillis", item.createdAtMillis)
                    })
                }
            })
            put("customers", JSONArray().apply {
                snapshot.customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("address", c.address)
                        put("note", c.note)
                        put("manualDebtPaid", c.manualDebtPaid)
                        put("isVip", c.isVip)
                        put("createdAtMillis", c.createdAtMillis)
                    })
                }
            })
            put("sales", JSONArray().apply {
                snapshot.sales.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("invoiceId", s.invoiceId)
                        if (s.warehouseItemId != null) put("warehouseItemId", s.warehouseItemId)
                        if (s.customerId != null) put("customerId", s.customerId)
                        put("customerName", s.customerName)
                        put("productName", s.productName)
                        put("saleDate", s.saleDate)
                        put("saleTime", s.saleTime)
                        put("quantity", s.quantity)
                        put("saleType", s.saleType.code)
                        put("currency", s.currency.code)
                        put("unitPurchasePrice", s.unitPurchasePrice)
                        put("freightPercent", s.freightPercent)
                        put("unitFreightCost", s.unitFreightCost)
                        put("unitTotalCost", s.unitTotalCost)
                        put("unitMarginAmount", s.unitMarginAmount)
                        put("unitCashPrice", s.unitCashPrice)
                        put("unitInstallmentPrice", s.unitInstallmentPrice)
                        put("installmentRatePercent", s.installmentRatePercent)
                        put("installmentMonths", s.installmentMonths)
                        put("downPayment", s.downPayment)
                        put("marginMode", s.marginMode.name)
                        put("marginInputText", s.marginInputText)
                        put("discountMode", s.discountMode.name)
                        put("discountInputValue", s.discountInputValue)
                        put("discountAmount", s.discountAmount)
                        put("paymentMethod", s.paymentMethod.code)
                        put("cashPaidAmount", s.cashPaidAmount)
                        put("nonCashPaidAmount", s.nonCashPaidAmount)
                        put("debtAmount", s.debtAmount)
                        put("paymentGatewayId", s.paymentGatewayId)
                        put("paymentGatewayName", s.paymentGatewayName)
                        put("gatewayFeePercent", s.gatewayFeePercent)
                        put("gatewayFeeAmount", s.gatewayFeeAmount)
                        put("customerNote", s.customerNote)
                        put("createdAtMillis", s.createdAtMillis)
                    })
                }
            })
            put("suppliers", JSONArray().apply {
                snapshot.suppliers.forEach { sup ->
                    put(JSONObject().apply {
                        put("id", sup.id)
                        put("name", sup.name)
                        put("phone", sup.phone)
                        put("address", sup.address)
                        put("note", sup.note)
                        put("manualDebtPaid", sup.manualDebtPaid)
                        put("createdAtMillis", sup.createdAtMillis)
                    })
                }
            })
            put("purchaseInvoices", JSONArray().apply {
                snapshot.purchaseInvoices.forEach { inv ->
                    put(JSONObject().apply {
                        put("id", inv.id)
                        put("invoiceNumber", inv.invoiceNumber)
                        if (inv.supplierId != null) put("supplierId", inv.supplierId)
                        put("supplierName", inv.supplierName)
                        put("purchaseDate", inv.purchaseDate)
                        put("purchaseTime", inv.purchaseTime)
                        put("currency", inv.currency.code)
                        put("paymentType", inv.paymentType.code)
                        put("creditDurationDays", inv.creditDurationDays)
                        put("dueDate", inv.dueDate)
                        put("isSettled", inv.isSettled)
                        put("note", inv.note)
                        put("createdAtMillis", inv.createdAtMillis)
                        put("items", JSONArray().apply {
                            inv.items.forEach { line ->
                                put(JSONObject().apply {
                                    if (line.warehouseItemId != null) put("warehouseItemId", line.warehouseItemId)
                                    put("productName", line.productName)
                                    put("category", line.category)
                                    put("quantity", line.quantity)
                                    put("unitPurchasePrice", line.unitPurchasePrice)
                                    put("unitSellPrice", line.unitSellPrice)
                                })
                            }
                        })
                    })
                }
            })
            put("fundingRecords", JSONArray().apply {
                snapshot.fundingRecords.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("title", f.title)
                        put("sourceType", f.sourceType.code)
                        put("principalAmount", f.principalAmount)
                        put("installmentMonths", f.installmentMonths)
                        put("interestRatePercent", f.interestRatePercent)
                        put("paidInstallments", f.paidInstallments)
                        put("receivedDate", f.receivedDate)
                        put("currency", f.currency.code)
                        put("note", f.note)
                        put("createdAtMillis", f.createdAtMillis)
                    })
                }
            })
            put("storeExpenses", JSONArray().apply {
                snapshot.storeExpenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("category", e.category)
                        put("amount", e.amount)
                        put("expenseDate", e.expenseDate)
                        put("paymentGatewayName", e.paymentGatewayName)
                        put("currency", e.currency.code)
                        put("note", e.note)
                        put("createdAtMillis", e.createdAtMillis)
                    })
                }
            })
        }
        return root.toString()
    }

    fun fromJson(rawJson: String): StoreBackupSnapshot {
        val root = JSONObject(rawJson)
        val version = root.optInt("schemaVersion", 0)
        require(version >= 1) { "Invalid backup schema version" }

        val settings = root.optJSONObject("settings") ?: JSONObject()
        val warehouseArr = root.optJSONArray("warehouseItems") ?: JSONArray()
        val customerArr = root.optJSONArray("customers") ?: JSONArray()
        val salesArr = root.optJSONArray("sales") ?: JSONArray()

        val warehouseItems = buildList {
            val count = warehouseArr.length().coerceAtMost(MAX_RECORDS_PER_TABLE)
            for (i in 0 until count) {
                val obj = warehouseArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                add(
                    WarehouseItem(
                        id = obj.optLong("id", 0L).coerceAtLeast(0L),
                        name = name.take(200),
                        productCode = obj.optString("productCode", "").trim().take(80),
                        category = obj.optString("category", "").trim().take(100),
                        supplierName = obj.optString("supplierName", "").trim().take(120),
                        purchaseDate = JalaliCalendar.normalizeDateString(obj.optString("purchaseDate", "")),
                        purchasePrice = obj.optDouble("purchasePrice", 0.0).safeNonNeg(),
                        freightPercent = obj.optDouble("freightPercent", 0.0).safeNonNeg(),
                        unitFreightCost = obj.optDouble("unitFreightCost", 0.0).safeNonNeg(),
                        unitTotalCost = obj.optDouble("unitTotalCost", 0.0).safeNonNeg(),
                        unitMarginAmount = obj.optDouble("unitMarginAmount", 0.0).safeFinite(),
                        cashPrice = obj.optDouble("cashPrice", 0.0).safeNonNeg(),
                        installmentPrice = obj.optDouble("installmentPrice", 0.0).safeNonNeg(),
                        isManualInstallmentPrice = obj.optBoolean("isManualInstallmentPrice", false),
                        installmentRatePercent = obj.optDouble(
                            "installmentRatePercent",
                            PricingInput.DEFAULT_INSTALLMENT_RATE
                        ).coerceIn(0.0, 200.0),
                        marginMode = MarginMode.entries.firstOrNull {
                            it.name == obj.optString("marginMode")
                        } ?: MarginMode.FIXED_AMOUNT,
                        marginInputText = obj.optString("marginInputText", "").take(40),
                        stockQuantity = obj.optInt("stockQuantity", 0).coerceIn(0, 1_000_000),
                        note = obj.optString("note", "").take(500),
                        currency = CurrencyUnit.fromCode(obj.optString("currency")),
                        purchasePaymentType = PurchasePaymentType.fromCode(obj.optString("purchasePaymentType")),
                        creditDurationDays = obj.optInt("creditDurationDays", 0).coerceIn(0, 3650),
                        dueDate = obj.optString("dueDate", "").trim().let {
                            if (it.isBlank()) "" else JalaliCalendar.normalizeDateString(it)
                        },
                        creditAmount = obj.optDouble("creditAmount", 0.0).safeNonNeg(),
                        isSupplierSettled = obj.optBoolean("isSupplierSettled", false),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val customers = buildList {
            val count = customerArr.length().coerceAtMost(MAX_RECORDS_PER_TABLE)
            for (i in 0 until count) {
                val obj = customerArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                add(
                    Customer(
                        id = obj.optLong("id", 0L).coerceAtLeast(0L),
                        name = name.take(200),
                        phone = obj.optString("phone", "").take(40),
                        address = obj.optString("address", "").take(400),
                        note = obj.optString("note", "").take(500),
                        manualDebtPaid = obj.optDouble("manualDebtPaid", 0.0).safeNonNeg(),
                        isVip = obj.optBoolean("isVip", false),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val sales = buildList {
            val count = salesArr.length().coerceAtMost(MAX_RECORDS_PER_TABLE)
            for (i in 0 until count) {
                val obj = salesArr.optJSONObject(i) ?: continue
                add(
                    SaleRecord(
                        id = obj.optLong("id", 0L).coerceAtLeast(0L),
                        invoiceId = obj.optString("invoiceId", "").take(64),
                        warehouseItemId = if (obj.has("warehouseItemId") && !obj.isNull("warehouseItemId")) {
                            obj.optLong("warehouseItemId", 0L).takeIf { it > 0L }
                        } else null,
                        customerId = if (obj.has("customerId") && !obj.isNull("customerId")) {
                            obj.optLong("customerId", 0L).takeIf { it > 0L }
                        } else null,
                        customerName = obj.optString("customerName", "").take(200),
                        productName = obj.optString("productName", "").take(200),
                        saleDate = JalaliCalendar.normalizeDateString(obj.optString("saleDate", "")),
                        saleTime = obj.optString("saleTime", "").take(16),
                        quantity = obj.optInt("quantity", 1).coerceIn(1, 100_000),
                        saleType = SaleType.fromCode(obj.optString("saleType")),
                        currency = CurrencyUnit.fromCode(obj.optString("currency")),
                        unitPurchasePrice = obj.optDouble("unitPurchasePrice", 0.0).safeNonNeg(),
                        freightPercent = obj.optDouble("freightPercent", 0.0).safeNonNeg(),
                        unitFreightCost = obj.optDouble("unitFreightCost", 0.0).safeNonNeg(),
                        unitTotalCost = obj.optDouble("unitTotalCost", 0.0).safeNonNeg(),
                        unitMarginAmount = obj.optDouble("unitMarginAmount", 0.0).safeFinite(),
                        unitCashPrice = obj.optDouble("unitCashPrice", 0.0).safeNonNeg(),
                        unitInstallmentPrice = obj.optDouble("unitInstallmentPrice", 0.0).safeNonNeg(),
                        installmentRatePercent = obj.optDouble(
                            "installmentRatePercent",
                            PricingInput.DEFAULT_INSTALLMENT_RATE
                        ).coerceIn(0.0, 200.0),
                        installmentMonths = obj.optInt(
                            "installmentMonths",
                            PricingInput.DEFAULT_INSTALLMENT_MONTHS
                        ).coerceIn(1, 60),
                        downPayment = obj.optDouble("downPayment", 0.0).safeNonNeg(),
                        marginMode = MarginMode.entries.firstOrNull {
                            it.name == obj.optString("marginMode")
                        } ?: MarginMode.FIXED_AMOUNT,
                        marginInputText = obj.optString("marginInputText", "").take(40),
                        discountMode = DiscountMode.entries.firstOrNull {
                            it.name == obj.optString("discountMode")
                        } ?: DiscountMode.FIXED_AMOUNT,
                        discountInputValue = obj.optDouble("discountInputValue", 0.0).safeNonNeg(),
                        discountAmount = obj.optDouble("discountAmount", 0.0).safeNonNeg(),
                        paymentMethod = PaymentMethod.fromCode(obj.optString("paymentMethod")),
                        cashPaidAmount = obj.optDouble("cashPaidAmount", 0.0).safeNonNeg(),
                        nonCashPaidAmount = obj.optDouble("nonCashPaidAmount", 0.0).safeNonNeg(),
                        debtAmount = obj.optDouble("debtAmount", 0.0).safeNonNeg(),
                        paymentGatewayId = obj.optString("paymentGatewayId", "").take(80),
                        paymentGatewayName = obj.optString("paymentGatewayName", "").take(80),
                        gatewayFeePercent = obj.optDouble("gatewayFeePercent", 0.0).coerceIn(0.0, 100.0).safeNonNeg(),
                        gatewayFeeAmount = obj.optDouble("gatewayFeeAmount", 0.0).safeNonNeg(),
                        customerNote = obj.optString("customerNote", "").take(500),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val gatewaysArr = settings.optJSONArray("paymentGateways")
        val restoredGateways = if (gatewaysArr != null && gatewaysArr.length() > 0) {
            buildList {
                for (i in 0 until gatewaysArr.length().coerceAtMost(100)) {
                    val obj = gatewaysArr.optJSONObject(i) ?: continue
                    val gwName = obj.optString("name", "").trim()
                    if (gwName.isEmpty()) continue
                    add(
                        PaymentGateway(
                            id = obj.optString("id", "").ifBlank { "gw_$i" }.take(80),
                            name = gwName.take(60),
                            feePercent = obj.optDouble("feePercent", 0.0).safeNonNeg().coerceIn(0.0, 100.0),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            isCustom = obj.optBoolean("isCustom", false)
                        )
                    )
                }
            }
        } else {
            emptyList()
        }

        val suppliersArr = root.optJSONArray("suppliers") ?: JSONArray()
        val suppliers = buildList {
            val count = suppliersArr.length().coerceAtMost(MAX_RECORDS_PER_TABLE)
            for (i in 0 until count) {
                val obj = suppliersArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                add(
                    Supplier(
                        id = obj.optLong("id", 0L).coerceAtLeast(0L),
                        name = name.take(200),
                        phone = obj.optString("phone", "").take(40),
                        address = obj.optString("address", "").take(400),
                        note = obj.optString("note", "").take(500),
                        manualDebtPaid = obj.optDouble("manualDebtPaid", 0.0).safeNonNeg(),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val purchaseInvoicesArr = root.optJSONArray("purchaseInvoices") ?: JSONArray()
        val purchaseInvoices = buildList {
            val count = purchaseInvoicesArr.length().coerceAtMost(MAX_RECORDS_PER_TABLE)
            for (i in 0 until count) {
                val obj = purchaseInvoicesArr.optJSONObject(i) ?: continue
                val linesArr = obj.optJSONArray("items") ?: JSONArray()
                val lines = buildList {
                    for (j in 0 until linesArr.length().coerceAtMost(500)) {
                        val lineObj = linesArr.optJSONObject(j) ?: continue
                        val pName = lineObj.optString("productName", "").trim()
                        if (pName.isEmpty()) continue
                        add(
                            PurchaseInvoiceLine(
                                warehouseItemId = if (lineObj.has("warehouseItemId") && !lineObj.isNull("warehouseItemId")) {
                                    lineObj.optLong("warehouseItemId", 0L).takeIf { it > 0L }
                                } else null,
                                productName = pName.take(200),
                                category = lineObj.optString("category", "").take(100),
                                quantity = lineObj.optInt("quantity", 1).coerceIn(1, 1_000_000),
                                unitPurchasePrice = lineObj.optDouble("unitPurchasePrice", 0.0).safeNonNeg(),
                                unitSellPrice = lineObj.optDouble("unitSellPrice", 0.0).safeNonNeg()
                            )
                        )
                    }
                }
                add(
                    PurchaseInvoice(
                        id = obj.optLong("id", 0L).coerceAtLeast(0L),
                        invoiceNumber = obj.optString("invoiceNumber", "").take(64),
                        supplierId = if (obj.has("supplierId") && !obj.isNull("supplierId")) {
                            obj.optLong("supplierId", 0L).takeIf { it > 0L }
                        } else null,
                        supplierName = obj.optString("supplierName", "").take(200),
                        purchaseDate = JalaliCalendar.normalizeDateString(obj.optString("purchaseDate", "")),
                        purchaseTime = obj.optString("purchaseTime", "").take(16),
                        currency = CurrencyUnit.fromCode(obj.optString("currency")),
                        paymentType = PurchasePaymentType.fromCode(obj.optString("paymentType")),
                        creditDurationDays = obj.optInt("creditDurationDays", 0).coerceIn(0, 3650),
                        dueDate = obj.optString("dueDate", "").trim().let {
                            if (it.isBlank()) "" else JalaliCalendar.normalizeDateString(it)
                        },
                        isSettled = obj.optBoolean("isSettled", false),
                        note = obj.optString("note", "").take(500),
                        items = lines,
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val socialsArr = settings.optJSONArray("storeSocialLinks")
        val restoredSocials = if (socialsArr != null) {
            buildList {
                for (i in 0 until socialsArr.length().coerceAtMost(50)) {
                    val sObj = socialsArr.optJSONObject(i) ?: continue
                    val handle = sObj.optString("handle", "").trim()
                    if (handle.isEmpty()) continue
                    add(
                        StoreSocialLink(
                            id = sObj.optString("id", "").ifBlank { "social_$i" }.take(64),
                            platform = SocialPlatform.fromCode(sObj.optString("platform")),
                            handle = handle.take(200)
                        )
                    )
                }
            }
        } else emptyList()

        val fundingArr = root.optJSONArray("fundingRecords") ?: JSONArray()
        val fundingRecords = buildList {
            val count = fundingArr.length().coerceAtMost(MAX_RECORDS_PER_TABLE)
            for (i in 0 until count) {
                val obj = fundingArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isEmpty()) continue
                val months = obj.optInt("installmentMonths", 12).coerceIn(1, 360)
                add(
                    FundingRecord(
                        id = obj.optLong("id", 0L).coerceAtLeast(0L),
                        title = title.take(200),
                        sourceType = FundingSourceType.fromCode(obj.optString("sourceType")),
                        principalAmount = obj.optDouble("principalAmount", 0.0).safeNonNeg(),
                        installmentMonths = months,
                        interestRatePercent = obj.optDouble("interestRatePercent", 0.0).safeNonNeg().coerceIn(0.0, 500.0),
                        paidInstallments = obj.optInt("paidInstallments", 0).coerceIn(0, months),
                        receivedDate = obj.optString("receivedDate", "").trim().let {
                            if (it.isBlank()) JalaliCalendar.today().toIsoLikeString() else JalaliCalendar.normalizeDateString(it)
                        },
                        currency = CurrencyUnit.fromCode(obj.optString("currency")),
                        note = obj.optString("note", "").take(500),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val expensesArr = root.optJSONArray("storeExpenses") ?: JSONArray()
        val storeExpenses = buildList {
            val count = expensesArr.length().coerceAtMost(MAX_RECORDS_PER_TABLE)
            for (i in 0 until count) {
                val obj = expensesArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isEmpty()) continue
                add(
                    StoreExpense(
                        id = obj.optLong("id", 0L).coerceAtLeast(0L),
                        title = title.take(200),
                        category = obj.optString("category", "").trim().take(100),
                        amount = obj.optDouble("amount", 0.0).safeNonNeg(),
                        expenseDate = obj.optString("expenseDate", "").trim().let {
                            if (it.isBlank()) JalaliCalendar.today().toIsoLikeString() else JalaliCalendar.normalizeDateString(it)
                        },
                        paymentGatewayName = obj.optString("paymentGatewayName", "").take(80),
                        currency = CurrencyUnit.fromCode(obj.optString("currency")),
                        note = obj.optString("note", "").take(500),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val customCategoriesArr = settings.optJSONArray("customCategories")
        val restoredCategories = if (customCategoriesArr != null) {
            buildList<String> {
                for (i in 0 until customCategoriesArr.length().coerceAtMost(200)) {
                    val cat = customCategoriesArr.optString(i, "").trim().take(100)
                    if (cat.isNotEmpty() && none { it.equals(cat, ignoreCase = true) }) {
                        add(cat)
                    }
                }
            }
        } else emptyList()

        return StoreBackupSnapshot(
            schemaVersion = version,
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            storeName = settings.optString("storeName", "").take(160),
            storePhone = settings.optString("storePhone", "").take(40),
            storeAddress = settings.optString("storeAddress", "").take(400),
            storeWebsite = settings.optString("storeWebsite", "").take(240),
            storeSocialLinks = restoredSocials,
            currency = CurrencyUnit.fromCode(settings.optString("currency")),
            installmentRatePercent = settings.optDouble(
                "installmentRatePercent",
                PricingInput.DEFAULT_INSTALLMENT_RATE
            ).coerceIn(0.0, 200.0),
            installmentEnabled = settings.optBoolean("installmentEnabled", true),
            lowStockThreshold = settings.optInt(
                "lowStockThreshold",
                UserPreferences.DEFAULT_LOW_STOCK_THRESHOLD
            ).coerceIn(1, 500),
            posGridColumns = settings.optInt(
                "posGridColumns",
                UserPreferences.DEFAULT_POS_GRID_COLUMNS
            ).coerceIn(1, 3),
            roundingEnabled = settings.optBoolean("roundingEnabled", false),
            roundingMultiple = settings.optLong(
                "roundingMultiple",
                UserPreferences.DEFAULT_ROUNDING_MULTIPLE
            ).coerceAtLeast(1L),
            customCategories = restoredCategories,
            paymentGateways = restoredGateways.ifEmpty { PaymentGateway.DEFAULT_GATEWAYS },
            warehouseItems = warehouseItems,
            customers = customers,
            suppliers = suppliers,
            purchaseInvoices = purchaseInvoices,
            sales = sales,
            fundingRecords = fundingRecords,
            storeExpenses = storeExpenses
        )
    }

    private fun Double.safeFinite(): Double = if (isNaN() || isInfinite()) 0.0 else this
    private fun Double.safeNonNeg(): Double = safeFinite().coerceAtLeast(0.0)
}
