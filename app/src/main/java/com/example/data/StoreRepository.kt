package com.example.data

import com.example.data.local.CustomerEntity
import com.example.data.local.FundingRecordEntity
import com.example.data.local.PurchaseInvoiceEntity
import com.example.data.local.SaleRecordEntity
import com.example.data.local.StoreDao
import com.example.data.local.StoreExpenseEntity
import com.example.data.local.SupplierEntity
import com.example.data.local.WarehouseItemEntity
import com.example.model.CurrencyUnit
import com.example.model.Customer
import com.example.model.DiscountMode
import com.example.model.FundingRecord
import com.example.model.FundingSourceType
import com.example.model.MarginMode
import com.example.model.PaymentMethod
import com.example.model.PurchaseInvoice
import com.example.model.PurchaseInvoiceLine
import com.example.model.PurchasePaymentType
import com.example.model.SaleRecord
import com.example.model.SaleType
import com.example.model.StoreExpense
import com.example.model.Supplier
import com.example.model.WarehouseItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class StoreRepository(private val dao: StoreDao) {

    val warehouseItems: Flow<List<WarehouseItem>> =
        dao.observeWarehouseItems().map { list -> list.map { it.toDomain() } }

    val customers: Flow<List<Customer>> =
        dao.observeCustomers().map { list -> list.map { it.toDomain() } }

    val suppliers: Flow<List<Supplier>> =
        dao.observeSuppliers().map { list -> list.map { it.toDomain() } }

    val purchaseInvoices: Flow<List<PurchaseInvoice>> =
        dao.observePurchaseInvoices().map { list -> list.map { it.toDomain() } }

    val sales: Flow<List<SaleRecord>> =
        dao.observeSales().map { list -> list.map { it.toDomain() } }

    val fundingRecords: Flow<List<FundingRecord>> =
        dao.observeFundingRecords().map { list -> list.map { it.toDomain() } }

    val storeExpenses: Flow<List<StoreExpense>> =
        dao.observeStoreExpenses().map { list -> list.map { it.toDomain() } }

    suspend fun saveWarehouseItem(item: WarehouseItem): Long {
        return if (item.id == 0L) {
            dao.insertWarehouseItem(item.toEntity())
        } else {
            dao.updateWarehouseItem(item.toEntity())
            item.id
        }
    }

    suspend fun deleteWarehouseItem(id: Long) {
        dao.deleteWarehouseItem(id)
    }

    suspend fun adjustWarehouseStock(id: Long, delta: Int) {
        if (delta != 0) {
            dao.adjustStock(id, delta)
        }
    }

    suspend fun setSupplierSettled(id: Long, settled: Boolean) {
        dao.setSupplierSettled(id, settled)
    }

    suspend fun saveCustomer(customer: Customer): Long {
        return if (customer.id == 0L) {
            dao.insertCustomer(customer.toEntity())
        } else {
            dao.updateCustomer(customer.toEntity())
            customer.id
        }
    }

    suspend fun recordCustomerDebtPayment(customerId: Long, amount: Double) {
        if (amount > 0.0) {
            dao.addCustomerDebtPayment(customerId, amount)
        }
    }

    suspend fun setCustomerVip(customerId: Long, isVip: Boolean) {
        dao.setCustomerVip(customerId, isVip)
    }

    suspend fun deleteCustomer(id: Long) {
        dao.deleteCustomer(id)
    }

    suspend fun getWarehouseItemById(id: Long): WarehouseItem? =
        dao.getWarehouseItemById(id)?.toDomain()

    suspend fun getCustomerById(id: Long): Customer? =
        dao.getCustomerById(id)?.toDomain()

    suspend fun getSupplierById(id: Long): Supplier? =
        dao.getSupplierById(id)?.toDomain()

    suspend fun getPurchaseInvoiceById(id: Long): PurchaseInvoice? =
        dao.getPurchaseInvoiceById(id)?.toDomain()

    suspend fun getFundingRecordById(id: Long): FundingRecord? =
        dao.getFundingRecordById(id)?.toDomain()

    suspend fun getStoreExpenseById(id: Long): StoreExpense? =
        dao.getStoreExpenseById(id)?.toDomain()

    suspend fun recordSale(sale: SaleRecord): Long {
        val insertedId = dao.insertSale(sale.toEntity())
        val linkedId = sale.warehouseItemId
        if (linkedId != null && sale.quantity > 0) {
            dao.decrementStockIfTracked(linkedId, sale.quantity)
        }
        return insertedId
    }

    suspend fun recordInvoiceSales(records: List<SaleRecord>): List<SaleRecord> {
        return records.map { sale ->
            val insertedId = recordSale(sale)
            sale.copy(id = insertedId)
        }
    }

    suspend fun deleteSale(sale: SaleRecord, restoreStock: Boolean = true) {
        dao.deleteSale(sale.id)
        val linkedId = sale.warehouseItemId
        if (restoreStock && linkedId != null && sale.quantity > 0) {
            dao.incrementStock(linkedId, sale.quantity)
        }
    }

    suspend fun deleteInvoiceSales(records: List<SaleRecord>, restoreStock: Boolean = true) {
        records.forEach { sale ->
            deleteSale(sale, restoreStock)
        }
    }

    suspend fun clearAllSales() {
        dao.clearAllSales()
    }

    suspend fun saveSupplier(supplier: Supplier, previousName: String? = null): Long {
        val savedId = if (supplier.id == 0L) {
            dao.insertSupplier(supplier.toEntity())
        } else {
            dao.updateSupplier(supplier.toEntity())
            supplier.id
        }
        val oldTrim = previousName?.trim().orEmpty()
        val newTrim = supplier.name.trim()
        if (oldTrim.isNotEmpty() && newTrim.isNotEmpty() && !oldTrim.equals(newTrim, ignoreCase = true)) {
            dao.renameSupplierInWarehouse(oldTrim, newTrim)
            dao.renameSupplierInPurchaseInvoices(oldTrim, newTrim)
        }
        return savedId
    }

    suspend fun recordSupplierDebtPayment(supplierId: Long, amount: Double) {
        if (amount > 0.0) {
            dao.addSupplierDebtPayment(supplierId, amount)
        }
    }

    suspend fun deleteSupplier(id: Long, supplierName: String = "") {
        if (id > 0L) {
            dao.deleteSupplier(id)
        }
        val cleanName = supplierName.trim()
        if (id > 0L || cleanName.isNotEmpty()) {
            dao.detachSupplierFromPurchaseInvoices(id, cleanName)
        }
        if (cleanName.isNotEmpty()) {
            dao.detachSupplierFromWarehouse(cleanName)
        }
    }

    /**
     * Records a purchase invoice and atomically updates warehouse stock:
     * - Existing warehouse items receive stock += line.quantity (and optionally refreshed purchase price)
     * - Brand-new items are inserted directly into the warehouse with their initial stock
     */
    suspend fun recordPurchaseInvoice(
        invoice: PurchaseInvoice,
        existingWarehouseById: Map<Long, WarehouseItem>,
        defaultInstallmentRatePercent: Double,
        updateExistingPurchasePrices: Boolean = true
    ): PurchaseInvoice {
        val resolvedLines = invoice.items.map { line ->
            val existing = line.warehouseItemId?.let { existingWarehouseById[it] }
            if (existing != null) {
                if (updateExistingPurchasePrices && line.unitPurchasePrice > 0.0) {
                    val newFreight = line.unitPurchasePrice * (existing.freightPercent / 100.0)
                    val newTotalCost = line.unitPurchasePrice + newFreight
                    val nextCashPrice = if (line.unitSellPrice > 0.0) {
                        line.unitSellPrice
                    } else if (existing.cashPrice > 0.0) {
                        existing.cashPrice
                    } else {
                        newTotalCost + existing.unitMarginAmount
                    }
                    val nextMargin = nextCashPrice - newTotalCost
                    val nextInstPrice = if (existing.isManualInstallmentPrice && existing.installmentPrice > 0.0) {
                        existing.installmentPrice
                    } else {
                        nextCashPrice * (1.0 + existing.installmentRatePercent / 100.0)
                    }
                    val updatedItem = existing.copy(
                        purchasePrice = line.unitPurchasePrice,
                        unitFreightCost = newFreight,
                        unitTotalCost = newTotalCost,
                        unitMarginAmount = nextMargin,
                        cashPrice = nextCashPrice,
                        installmentPrice = nextInstPrice,
                        stockQuantity = existing.stockQuantity + line.quantity.coerceAtLeast(0),
                        supplierName = invoice.supplierName.ifBlank { existing.supplierName },
                        purchaseDate = invoice.purchaseDate
                    )
                    dao.updateWarehouseItem(updatedItem.toEntity())
                } else if (line.quantity > 0) {
                    dao.incrementStock(existing.id, line.quantity)
                }
                line
            } else {
                val cashPrice = if (line.unitSellPrice > 0.0) line.unitSellPrice else line.unitPurchasePrice
                val margin = (cashPrice - line.unitPurchasePrice).coerceAtLeast(0.0)
                val instPrice = cashPrice * (1.0 + defaultInstallmentRatePercent / 100.0)
                val newItem = WarehouseItem(
                    name = line.productName.trim(),
                    category = line.category.trim(),
                    supplierName = invoice.supplierName.trim(),
                    purchaseDate = invoice.purchaseDate,
                    purchasePrice = line.unitPurchasePrice,
                    freightPercent = 0.0,
                    unitFreightCost = 0.0,
                    unitTotalCost = line.unitPurchasePrice,
                    unitMarginAmount = margin,
                    cashPrice = cashPrice,
                    installmentPrice = instPrice,
                    installmentRatePercent = defaultInstallmentRatePercent,
                    marginMode = MarginMode.FIXED_AMOUNT,
                    marginInputText = if (margin > 0.0) margin.toLong().toString() else "",
                    stockQuantity = line.quantity.coerceAtLeast(0),
                    currency = invoice.currency,
                    purchasePaymentType = PurchasePaymentType.CASH, // Debt tracked on PurchaseInvoice itself to avoid double counting
                    createdAtMillis = System.currentTimeMillis()
                )
                val newId = dao.insertWarehouseItem(newItem.toEntity())
                line.copy(warehouseItemId = newId)
            }
        }
        val finalInvoice = invoice.copy(items = resolvedLines)
        val invoiceId = dao.insertPurchaseInvoice(finalInvoice.toEntity())
        return finalInvoice.copy(id = invoiceId)
    }

    suspend fun setPurchaseInvoiceSettled(id: Long, settled: Boolean) {
        dao.setPurchaseInvoiceSettled(id, settled)
    }

    suspend fun deletePurchaseInvoice(invoice: PurchaseInvoice, rollbackStock: Boolean = true) {
        dao.deletePurchaseInvoice(invoice.id)
        if (rollbackStock) {
            invoice.items.forEach { line ->
                val linkedId = line.warehouseItemId
                if (linkedId != null && line.quantity > 0) {
                    dao.adjustStock(linkedId, -line.quantity)
                }
            }
        }
    }

    suspend fun saveFundingRecord(record: FundingRecord): Long {
        return if (record.id == 0L) {
            dao.insertFundingRecord(record.toEntity())
        } else {
            dao.updateFundingRecord(record.toEntity())
            record.id
        }
    }

    suspend fun payFundingInstallment(id: Long) {
        dao.incrementFundingPaidInstallment(id)
    }

    suspend fun deleteFundingRecord(id: Long) {
        dao.deleteFundingRecord(id)
    }

    suspend fun saveStoreExpense(expense: StoreExpense): Long {
        return if (expense.id == 0L) {
            dao.insertStoreExpense(expense.toEntity())
        } else {
            dao.updateStoreExpense(expense.toEntity())
            expense.id
        }
    }

    suspend fun deleteStoreExpense(id: Long) {
        dao.deleteStoreExpense(id)
    }

    suspend fun restoreAllData(
        warehouseItems: List<WarehouseItem>,
        customers: List<Customer>,
        sales: List<SaleRecord>,
        suppliers: List<Supplier> = emptyList(),
        purchaseInvoices: List<PurchaseInvoice> = emptyList(),
        fundingRecords: List<FundingRecord> = emptyList(),
        storeExpenses: List<StoreExpense> = emptyList()
    ) {
        dao.replaceAllData(
            warehouseItems = warehouseItems.map { it.toEntity() },
            customers = customers.map { it.toEntity() },
            sales = sales.map { it.toEntity() },
            suppliers = suppliers.map { it.toEntity() },
            purchaseInvoices = purchaseInvoices.map { it.toEntity() },
            fundingRecords = fundingRecords.map { it.toEntity() },
            storeExpenses = storeExpenses.map { it.toEntity() }
        )
    }

    suspend fun replaceWarehouseItems(items: List<WarehouseItem>) =
        dao.replaceWarehouseItems(items.map { it.toEntity() })

    suspend fun replaceCustomers(customers: List<Customer>) =
        dao.replaceCustomers(customers.map { it.toEntity() })

    suspend fun replaceSuppliers(suppliers: List<Supplier>) =
        dao.replaceSuppliers(suppliers.map { it.toEntity() })

    suspend fun replacePurchaseInvoices(invoices: List<PurchaseInvoice>) =
        dao.replacePurchaseInvoices(invoices.map { it.toEntity() })

    suspend fun replaceSales(sales: List<SaleRecord>) =
        dao.replaceSales(sales.map { it.toEntity() })

    suspend fun replaceFundingRecords(records: List<FundingRecord>) =
        dao.replaceFundingRecords(records.map { it.toEntity() })

    suspend fun replaceStoreExpenses(expenses: List<StoreExpense>) =
        dao.replaceStoreExpenses(expenses.map { it.toEntity() })

    private fun WarehouseItemEntity.toDomain() = WarehouseItem(
        id = id,
        name = name,
        productCode = productCode.trim(),
        category = category.trim(),
        supplierName = supplierName.trim(),
        purchaseDate = purchaseDate,
        purchasePrice = purchasePrice,
        freightPercent = freightPercent,
        unitFreightCost = unitFreightCost,
        unitTotalCost = if (unitTotalCost > 0.0) unitTotalCost else purchasePrice + unitFreightCost,
        unitMarginAmount = unitMarginAmount,
        cashPrice = if (cashPrice > 0.0) cashPrice else purchasePrice + unitFreightCost + unitMarginAmount,
        installmentPrice = if (installmentPrice > 0.0) {
            installmentPrice
        } else {
            val cash = if (cashPrice > 0.0) cashPrice else purchasePrice + unitFreightCost + unitMarginAmount
            cash * (1.0 + installmentRatePercent / 100.0)
        },
        isManualInstallmentPrice = isManualInstallmentPrice,
        installmentRatePercent = installmentRatePercent,
        marginMode = MarginMode.entries.firstOrNull { it.name == marginModeName }
            ?: MarginMode.FIXED_AMOUNT,
        marginInputText = marginInputText,
        stockQuantity = stockQuantity,
        note = note,
        currency = CurrencyUnit.fromCode(currencyCode),
        purchasePaymentType = PurchasePaymentType.fromCode(purchasePaymentTypeCode),
        creditDurationDays = creditDurationDays,
        dueDate = dueDate,
        creditAmount = creditAmount,
        isSupplierSettled = isSupplierSettled,
        createdAtMillis = createdAtMillis
    )

    private fun WarehouseItem.toEntity() = WarehouseItemEntity(
        id = id,
        name = name,
        productCode = productCode.trim(),
        category = category.trim(),
        supplierName = supplierName.trim(),
        purchaseDate = purchaseDate,
        purchasePrice = purchasePrice,
        freightPercent = freightPercent,
        unitFreightCost = unitFreightCost,
        unitTotalCost = unitTotalCost,
        unitMarginAmount = unitMarginAmount,
        cashPrice = cashPrice,
        installmentPrice = installmentPrice,
        isManualInstallmentPrice = isManualInstallmentPrice,
        installmentRatePercent = installmentRatePercent,
        marginModeName = marginMode.name,
        marginInputText = marginInputText,
        stockQuantity = stockQuantity,
        note = note,
        currencyCode = currency.code,
        purchasePaymentTypeCode = purchasePaymentType.code,
        creditDurationDays = creditDurationDays,
        dueDate = dueDate,
        creditAmount = creditAmount,
        isSupplierSettled = isSupplierSettled,
        createdAtMillis = createdAtMillis
    )

    private fun CustomerEntity.toDomain() = Customer(
        id = id,
        name = name,
        phone = phone,
        address = address,
        note = note,
        manualDebtPaid = manualDebtPaid,
        isVip = isVip,
        createdAtMillis = createdAtMillis
    )

    private fun Customer.toEntity() = CustomerEntity(
        id = id,
        name = name,
        phone = phone,
        address = address,
        note = note,
        manualDebtPaid = manualDebtPaid,
        isVip = isVip,
        createdAtMillis = createdAtMillis
    )

    private fun SaleRecordEntity.toDomain() = SaleRecord(
        id = id,
        invoiceId = invoiceId,
        warehouseItemId = warehouseItemId,
        customerId = customerId,
        customerName = customerName,
        productName = productName,
        saleDate = saleDate,
        saleTime = saleTime,
        quantity = quantity,
        saleType = SaleType.fromCode(saleTypeCode),
        currency = CurrencyUnit.fromCode(currencyCode),
        unitPurchasePrice = unitPurchasePrice,
        freightPercent = freightPercent,
        unitFreightCost = unitFreightCost,
        unitTotalCost = unitTotalCost,
        unitMarginAmount = unitMarginAmount,
        unitCashPrice = unitCashPrice,
        unitInstallmentPrice = unitInstallmentPrice,
        installmentRatePercent = installmentRatePercent,
        installmentMonths = installmentMonths,
        downPayment = downPayment,
        marginMode = MarginMode.entries.firstOrNull { it.name == marginModeName }
            ?: MarginMode.FIXED_AMOUNT,
        marginInputText = marginInputText,
        discountMode = DiscountMode.entries.firstOrNull { it.name == discountModeName }
            ?: DiscountMode.FIXED_AMOUNT,
        discountInputValue = discountInputValue,
        discountAmount = discountAmount,
        paymentMethod = PaymentMethod.fromCode(paymentMethodCode),
        cashPaidAmount = cashPaidAmount,
        nonCashPaidAmount = nonCashPaidAmount,
        debtAmount = debtAmount,
        paymentGatewayId = paymentGatewayId,
        paymentGatewayName = paymentGatewayName,
        gatewayFeePercent = gatewayFeePercent,
        gatewayFeeAmount = gatewayFeeAmount,
        customerNote = customerNote,
        createdAtMillis = createdAtMillis
    )

    private fun SaleRecord.toEntity() = SaleRecordEntity(
        id = id,
        invoiceId = invoiceId,
        warehouseItemId = warehouseItemId,
        customerId = customerId,
        customerName = customerName,
        productName = productName,
        saleDate = saleDate,
        saleTime = saleTime,
        quantity = quantity,
        saleTypeCode = saleType.code,
        currencyCode = currency.code,
        unitPurchasePrice = unitPurchasePrice,
        freightPercent = freightPercent,
        unitFreightCost = unitFreightCost,
        unitTotalCost = unitTotalCost,
        unitMarginAmount = unitMarginAmount,
        unitCashPrice = unitCashPrice,
        unitInstallmentPrice = unitInstallmentPrice,
        installmentRatePercent = installmentRatePercent,
        installmentMonths = installmentMonths,
        downPayment = downPayment,
        marginModeName = marginMode.name,
        marginInputText = marginInputText,
        discountModeName = discountMode.name,
        discountInputValue = discountInputValue,
        discountAmount = discountAmount,
        paymentMethodCode = paymentMethod.code,
        cashPaidAmount = cashPaidAmount,
        nonCashPaidAmount = nonCashPaidAmount,
        debtAmount = debtAmount,
        paymentGatewayId = paymentGatewayId,
        paymentGatewayName = paymentGatewayName,
        gatewayFeePercent = gatewayFeePercent,
        gatewayFeeAmount = gatewayFeeAmount,
        customerNote = customerNote,
        createdAtMillis = createdAtMillis
    )

    private fun SupplierEntity.toDomain() = Supplier(
        id = id,
        name = name,
        phone = phone,
        address = address,
        note = note,
        manualDebtPaid = manualDebtPaid,
        createdAtMillis = createdAtMillis
    )

    private fun Supplier.toEntity() = SupplierEntity(
        id = id,
        name = name,
        phone = phone,
        address = address,
        note = note,
        manualDebtPaid = manualDebtPaid,
        createdAtMillis = createdAtMillis
    )

    private fun PurchaseInvoiceEntity.toDomain() = PurchaseInvoice(
        id = id,
        invoiceNumber = invoiceNumber,
        supplierId = supplierId,
        supplierName = supplierName,
        purchaseDate = purchaseDate,
        purchaseTime = purchaseTime,
        currency = CurrencyUnit.fromCode(currencyCode),
        paymentType = PurchasePaymentType.fromCode(paymentTypeCode),
        creditDurationDays = creditDurationDays,
        dueDate = dueDate,
        isSettled = isSettled,
        note = note,
        items = decodePurchaseLines(itemsJson),
        createdAtMillis = createdAtMillis
    )

    private fun PurchaseInvoice.toEntity() = PurchaseInvoiceEntity(
        id = id,
        invoiceNumber = invoiceNumber,
        supplierId = supplierId,
        supplierName = supplierName,
        purchaseDate = purchaseDate,
        purchaseTime = purchaseTime,
        currencyCode = currency.code,
        paymentTypeCode = paymentType.code,
        creditDurationDays = creditDurationDays,
        dueDate = dueDate,
        isSettled = isSettled,
        note = note,
        itemsJson = encodePurchaseLines(items),
        createdAtMillis = createdAtMillis
    )

    private fun encodePurchaseLines(lines: List<PurchaseInvoiceLine>): String {
        val arr = JSONArray()
        lines.forEach { line ->
            arr.put(
                JSONObject().apply {
                    if (line.warehouseItemId != null) put("warehouseItemId", line.warehouseItemId)
                    put("productName", line.productName)
                    put("category", line.category)
                    put("quantity", line.quantity)
                    put("unitPurchasePrice", line.unitPurchasePrice)
                    put("unitSellPrice", line.unitSellPrice)
                }
            )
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
                            unitPurchasePrice = obj.optDouble("unitPurchasePrice", 0.0).coerceAtLeast(0.0),
                            unitSellPrice = obj.optDouble("unitSellPrice", 0.0).coerceAtLeast(0.0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun FundingRecordEntity.toDomain() = FundingRecord(
        id = id,
        title = title,
        sourceType = FundingSourceType.fromCode(sourceTypeCode),
        principalAmount = principalAmount,
        installmentMonths = installmentMonths.coerceAtLeast(1),
        interestRatePercent = interestRatePercent.coerceAtLeast(0.0),
        paidInstallments = paidInstallments.coerceAtLeast(0),
        receivedDate = receivedDate,
        currency = CurrencyUnit.fromCode(currencyCode),
        note = note,
        createdAtMillis = createdAtMillis
    )

    private fun FundingRecord.toEntity() = FundingRecordEntity(
        id = id,
        title = title.trim(),
        sourceTypeCode = sourceType.code,
        principalAmount = principalAmount.coerceAtLeast(0.0),
        installmentMonths = installmentMonths.coerceAtLeast(1),
        interestRatePercent = interestRatePercent.coerceAtLeast(0.0),
        paidInstallments = paidInstallments.coerceIn(0, installmentMonths.coerceAtLeast(1)),
        receivedDate = receivedDate,
        currencyCode = currency.code,
        note = note.trim(),
        createdAtMillis = createdAtMillis
    )

    private fun StoreExpenseEntity.toDomain() = StoreExpense(
        id = id,
        title = title,
        category = category,
        amount = amount,
        expenseDate = expenseDate,
        paymentGatewayName = paymentGatewayName,
        currency = CurrencyUnit.fromCode(currencyCode),
        note = note,
        createdAtMillis = createdAtMillis
    )

    private fun StoreExpense.toEntity() = StoreExpenseEntity(
        id = id,
        title = title.trim(),
        category = category.trim(),
        amount = amount.coerceAtLeast(0.0),
        expenseDate = expenseDate,
        paymentGatewayName = paymentGatewayName.trim(),
        currencyCode = currency.code,
        note = note.trim(),
        createdAtMillis = createdAtMillis
    )
}


