package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StoreDao {

    // Warehouse queries
    @Query("SELECT * FROM warehouse_items ORDER BY createdAtMillis DESC")
    fun observeWarehouseItems(): Flow<List<WarehouseItemEntity>>

    @Query("SELECT * FROM warehouse_items WHERE id = :id LIMIT 1")
    suspend fun getWarehouseItemById(id: Long): WarehouseItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarehouseItem(item: WarehouseItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarehouseItems(items: List<WarehouseItemEntity>)

    @Update
    suspend fun updateWarehouseItem(item: WarehouseItemEntity)

    @Query("DELETE FROM warehouse_items WHERE id = :id")
    suspend fun deleteWarehouseItem(id: Long)

    @Query("DELETE FROM warehouse_items")
    suspend fun clearAllWarehouseItems()

    @Query(
        "UPDATE warehouse_items SET stockQuantity = CASE WHEN stockQuantity >= :qty THEN stockQuantity - :qty ELSE 0 END WHERE id = :id AND stockQuantity > 0"
    )
    suspend fun decrementStockIfTracked(id: Long, qty: Int)

    @Query(
        "UPDATE warehouse_items SET stockQuantity = stockQuantity + :qty WHERE id = :id"
    )
    suspend fun incrementStock(id: Long, qty: Int)

    @Query(
        "UPDATE warehouse_items SET stockQuantity = CASE WHEN stockQuantity + :delta >= 0 THEN stockQuantity + :delta ELSE 0 END WHERE id = :id"
    )
    suspend fun adjustStock(id: Long, delta: Int)

    @Query("UPDATE warehouse_items SET isSupplierSettled = :settled WHERE id = :id")
    suspend fun setSupplierSettled(id: Long, settled: Boolean)

    // Customer queries
    @Query("SELECT * FROM customers ORDER BY createdAtMillis DESC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("UPDATE customers SET manualDebtPaid = manualDebtPaid + :amount WHERE id = :customerId")
    suspend fun addCustomerDebtPayment(customerId: Long, amount: Double)

    @Query("UPDATE customers SET isVip = :isVip WHERE id = :customerId")
    suspend fun setCustomerVip(customerId: Long, isVip: Boolean)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomer(id: Long)

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()

    // Sales / Transactions queries
    @Query("SELECT * FROM sale_records ORDER BY saleDate DESC, createdAtMillis DESC")
    fun observeSales(): Flow<List<SaleRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleRecordEntity>)

    @Query("DELETE FROM sale_records WHERE id = :id")
    suspend fun deleteSale(id: Long)

    @Query("DELETE FROM sale_records")
    suspend fun clearAllSales()

    // Supplier queries
    @Query("SELECT * FROM suppliers ORDER BY createdAtMillis DESC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: Long): SupplierEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuppliers(suppliers: List<SupplierEntity>)

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("UPDATE suppliers SET manualDebtPaid = manualDebtPaid + :amount WHERE id = :supplierId")
    suspend fun addSupplierDebtPayment(supplierId: Long, amount: Double)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplier(id: Long)

    @Query("UPDATE warehouse_items SET supplierName = :newName WHERE LOWER(TRIM(supplierName)) = LOWER(TRIM(:oldName))")
    suspend fun renameSupplierInWarehouse(oldName: String, newName: String)

    @Query("UPDATE purchase_invoices SET supplierName = :newName WHERE LOWER(TRIM(supplierName)) = LOWER(TRIM(:oldName))")
    suspend fun renameSupplierInPurchaseInvoices(oldName: String, newName: String)

    @Query("UPDATE purchase_invoices SET supplierId = NULL, supplierName = '' WHERE supplierId = :supplierId OR (LOWER(TRIM(supplierName)) = LOWER(TRIM(:supplierName)) AND TRIM(:supplierName) != '')")
    suspend fun detachSupplierFromPurchaseInvoices(supplierId: Long, supplierName: String)

    @Query("UPDATE warehouse_items SET supplierName = '' WHERE LOWER(TRIM(supplierName)) = LOWER(TRIM(:supplierName)) AND TRIM(:supplierName) != ''")
    suspend fun detachSupplierFromWarehouse(supplierName: String)

    @Query("DELETE FROM suppliers")
    suspend fun clearAllSuppliers()

    // Purchase Invoice queries
    @Query("SELECT * FROM purchase_invoices ORDER BY purchaseDate DESC, createdAtMillis DESC")
    fun observePurchaseInvoices(): Flow<List<PurchaseInvoiceEntity>>

    @Query("SELECT * FROM purchase_invoices WHERE id = :id LIMIT 1")
    suspend fun getPurchaseInvoiceById(id: Long): PurchaseInvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseInvoice(invoice: PurchaseInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseInvoices(invoices: List<PurchaseInvoiceEntity>)

    @Query("UPDATE purchase_invoices SET isSettled = :settled WHERE id = :id")
    suspend fun setPurchaseInvoiceSettled(id: Long, settled: Boolean)

    @Query("DELETE FROM purchase_invoices WHERE id = :id")
    suspend fun deletePurchaseInvoice(id: Long)

    @Query("DELETE FROM purchase_invoices")
    suspend fun clearAllPurchaseInvoices()

    // Funding Record queries
    @Query("SELECT * FROM funding_records ORDER BY createdAtMillis DESC")
    fun observeFundingRecords(): Flow<List<FundingRecordEntity>>

    @Query("SELECT * FROM funding_records WHERE id = :id LIMIT 1")
    suspend fun getFundingRecordById(id: Long): FundingRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFundingRecord(record: FundingRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFundingRecords(records: List<FundingRecordEntity>)

    @Update
    suspend fun updateFundingRecord(record: FundingRecordEntity)

    @Query(
        "UPDATE funding_records SET paidInstallments = CASE WHEN paidInstallments + 1 <= installmentMonths THEN paidInstallments + 1 ELSE installmentMonths END WHERE id = :id"
    )
    suspend fun incrementFundingPaidInstallment(id: Long)

    @Query("DELETE FROM funding_records WHERE id = :id")
    suspend fun deleteFundingRecord(id: Long)

    @Query("DELETE FROM funding_records")
    suspend fun clearAllFundingRecords()

    // Store Expense queries
    @Query("SELECT * FROM store_expenses ORDER BY expenseDate DESC, createdAtMillis DESC")
    fun observeStoreExpenses(): Flow<List<StoreExpenseEntity>>

    @Query("SELECT * FROM store_expenses WHERE id = :id LIMIT 1")
    suspend fun getStoreExpenseById(id: Long): StoreExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoreExpense(expense: StoreExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoreExpenses(expenses: List<StoreExpenseEntity>)

    @Update
    suspend fun updateStoreExpense(expense: StoreExpenseEntity)

    @Query("DELETE FROM store_expenses WHERE id = :id")
    suspend fun deleteStoreExpense(id: Long)

    @Query("DELETE FROM store_expenses")
    suspend fun clearAllStoreExpenses()

    @Transaction
    suspend fun replaceAllData(
        warehouseItems: List<WarehouseItemEntity>,
        customers: List<CustomerEntity>,
        sales: List<SaleRecordEntity>,
        suppliers: List<SupplierEntity> = emptyList(),
        purchaseInvoices: List<PurchaseInvoiceEntity> = emptyList(),
        fundingRecords: List<FundingRecordEntity> = emptyList(),
        storeExpenses: List<StoreExpenseEntity> = emptyList()
    ) {
        clearAllSales()
        clearAllPurchaseInvoices()
        clearAllFundingRecords()
        clearAllStoreExpenses()
        clearAllCustomers()
        clearAllSuppliers()
        clearAllWarehouseItems()
        if (warehouseItems.isNotEmpty()) insertWarehouseItems(warehouseItems)
        if (customers.isNotEmpty()) insertCustomers(customers)
        if (suppliers.isNotEmpty()) insertSuppliers(suppliers)
        if (sales.isNotEmpty()) insertSales(sales)
        if (purchaseInvoices.isNotEmpty()) insertPurchaseInvoices(purchaseInvoices)
        if (fundingRecords.isNotEmpty()) insertFundingRecords(fundingRecords)
        if (storeExpenses.isNotEmpty()) insertStoreExpenses(storeExpenses)
    }

    @Transaction
    suspend fun replaceWarehouseItems(items: List<WarehouseItemEntity>) {
        clearAllWarehouseItems()
        if (items.isNotEmpty()) insertWarehouseItems(items)
    }

    @Transaction
    suspend fun replaceCustomers(customers: List<CustomerEntity>) {
        clearAllCustomers()
        if (customers.isNotEmpty()) insertCustomers(customers)
    }

    @Transaction
    suspend fun replaceSuppliers(suppliers: List<SupplierEntity>) {
        clearAllSuppliers()
        if (suppliers.isNotEmpty()) insertSuppliers(suppliers)
    }

    @Transaction
    suspend fun replacePurchaseInvoices(invoices: List<PurchaseInvoiceEntity>) {
        clearAllPurchaseInvoices()
        if (invoices.isNotEmpty()) insertPurchaseInvoices(invoices)
    }

    @Transaction
    suspend fun replaceSales(sales: List<SaleRecordEntity>) {
        clearAllSales()
        if (sales.isNotEmpty()) insertSales(sales)
    }

    @Transaction
    suspend fun replaceFundingRecords(records: List<FundingRecordEntity>) {
        clearAllFundingRecords()
        if (records.isNotEmpty()) insertFundingRecords(records)
    }

    @Transaction
    suspend fun replaceStoreExpenses(expenses: List<StoreExpenseEntity>) {
        clearAllStoreExpenses()
        if (expenses.isNotEmpty()) insertStoreExpenses(expenses)
    }
}


