package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WarehouseItemEntity::class,
        CustomerEntity::class,
        SaleRecordEntity::class,
        SupplierEntity::class,
        PurchaseInvoiceEntity::class,
        FundingRecordEntity::class,
        StoreExpenseEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class NerkhYarDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao

    companion object {
        @Volatile
        private var INSTANCE: NerkhYarDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN freightPercent REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN unitFreightCost REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN unitTotalCost REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN unitMarginAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN cashPrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN installmentPrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN installmentRatePercent REAL NOT NULL DEFAULT 17.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN marginModeName TEXT NOT NULL DEFAULT 'FIXED_AMOUNT'")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN marginInputText TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE warehouse_items SET unitTotalCost = purchasePrice, cashPrice = purchasePrice, installmentPrice = purchasePrice * 1.17 WHERE cashPrice = 0.0")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN saleTime TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN category TEXT NOT NULL DEFAULT 'عمومی'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS customers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        phone TEXT NOT NULL DEFAULT '',
                        address TEXT NOT NULL DEFAULT '',
                        note TEXT NOT NULL DEFAULT '',
                        manualDebtPaid REAL NOT NULL DEFAULT 0.0,
                        createdAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE sale_records ADD COLUMN invoiceId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN customerId INTEGER")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN customerName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN discountModeName TEXT NOT NULL DEFAULT 'FIXED_AMOUNT'")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN discountInputValue REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN discountAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN paymentMethodCode TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN cashPaidAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN nonCashPaidAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN debtAmount REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN supplierName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN purchasePaymentTypeCode TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN creditDurationDays INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN dueDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN creditAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN isSupplierSettled INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sale_records ADD COLUMN paymentGatewayId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN paymentGatewayName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN gatewayFeePercent REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sale_records ADD COLUMN gatewayFeeAmount REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS suppliers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        phone TEXT NOT NULL DEFAULT '',
                        address TEXT NOT NULL DEFAULT '',
                        note TEXT NOT NULL DEFAULT '',
                        manualDebtPaid REAL NOT NULL DEFAULT 0.0,
                        createdAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS purchase_invoices (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        invoiceNumber TEXT NOT NULL DEFAULT '',
                        supplierId INTEGER,
                        supplierName TEXT NOT NULL DEFAULT '',
                        purchaseDate TEXT NOT NULL,
                        purchaseTime TEXT NOT NULL DEFAULT '',
                        currencyCode TEXT NOT NULL DEFAULT 'TOMAN',
                        paymentTypeCode TEXT NOT NULL DEFAULT 'CASH',
                        creditDurationDays INTEGER NOT NULL DEFAULT 0,
                        dueDate TEXT NOT NULL DEFAULT '',
                        isSettled INTEGER NOT NULL DEFAULT 0,
                        note TEXT NOT NULL DEFAULT '',
                        itemsJson TEXT NOT NULL DEFAULT '[]',
                        createdAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS funding_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        sourceTypeCode TEXT NOT NULL DEFAULT 'INDIVIDUAL',
                        principalAmount REAL NOT NULL,
                        installmentMonths INTEGER NOT NULL DEFAULT 12,
                        interestRatePercent REAL NOT NULL DEFAULT 0.0,
                        paidInstallments INTEGER NOT NULL DEFAULT 0,
                        receivedDate TEXT NOT NULL DEFAULT '',
                        currencyCode TEXT NOT NULL DEFAULT 'TOMAN',
                        note TEXT NOT NULL DEFAULT '',
                        createdAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS store_expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT '',
                        amount REAL NOT NULL,
                        expenseDate TEXT NOT NULL DEFAULT '',
                        paymentGatewayName TEXT NOT NULL DEFAULT '',
                        currencyCode TEXT NOT NULL DEFAULT 'TOMAN',
                        note TEXT NOT NULL DEFAULT '',
                        createdAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN isVip INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN productCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE warehouse_items ADD COLUMN isManualInstallmentPrice INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): NerkhYarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NerkhYarDatabase::class.java,
                    "nerkhyar_store.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
