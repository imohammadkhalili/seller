package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "warehouse_items")
data class WarehouseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val productCode: String = "",
    val category: String = "",
    val supplierName: String = "",
    val purchaseDate: String,
    val purchasePrice: Double,
    val freightPercent: Double = 0.0,
    val unitFreightCost: Double = 0.0,
    val unitTotalCost: Double = 0.0,
    val unitMarginAmount: Double = 0.0,
    val cashPrice: Double = 0.0,
    val installmentPrice: Double = 0.0,
    val isManualInstallmentPrice: Boolean = false,
    val installmentRatePercent: Double = 17.0,
    val marginModeName: String = "FIXED_AMOUNT",
    val marginInputText: String = "",
    val stockQuantity: Int = 0,
    val note: String = "",
    val currencyCode: String = "TOMAN",
    val purchasePaymentTypeCode: String = "CASH",
    val creditDurationDays: Int = 0,
    val dueDate: String = "",
    val creditAmount: Double = 0.0,
    val isSupplierSettled: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    val manualDebtPaid: Double = 0.0,
    val isVip: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_records")
data class SaleRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: String = "",
    val warehouseItemId: Long? = null,
    val customerId: Long? = null,
    val customerName: String = "",
    val productName: String,
    val saleDate: String,
    val saleTime: String = "",
    val quantity: Int,
    val saleTypeCode: String, // CASH or INSTALLMENT
    val currencyCode: String,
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
    val marginModeName: String,
    val marginInputText: String,
    val discountModeName: String = "FIXED_AMOUNT",
    val discountInputValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val paymentMethodCode: String = "CASH", // CASH, NON_CASH, SPLIT
    val cashPaidAmount: Double = 0.0,
    val nonCashPaidAmount: Double = 0.0,
    val debtAmount: Double = 0.0,
    val paymentGatewayId: String = "",
    val paymentGatewayName: String = "",
    val gatewayFeePercent: Double = 0.0,
    val gatewayFeeAmount: Double = 0.0,
    val customerNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    val manualDebtPaid: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "purchase_invoices")
data class PurchaseInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String = "",
    val supplierId: Long? = null,
    val supplierName: String = "",
    val purchaseDate: String,
    val purchaseTime: String = "",
    val currencyCode: String = "TOMAN",
    val paymentTypeCode: String = "CASH",
    val creditDurationDays: Int = 0,
    val dueDate: String = "",
    val isSettled: Boolean = false,
    val note: String = "",
    val itemsJson: String = "[]",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "funding_records")
data class FundingRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sourceTypeCode: String = "INDIVIDUAL",
    val principalAmount: Double,
    val installmentMonths: Int = 12,
    val interestRatePercent: Double = 0.0,
    val paidInstallments: Int = 0,
    val receivedDate: String = "",
    val currencyCode: String = "TOMAN",
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "store_expenses")
data class StoreExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String = "",
    val amount: Double,
    val expenseDate: String = "",
    val paymentGatewayName: String = "",
    val currencyCode: String = "TOMAN",
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)


