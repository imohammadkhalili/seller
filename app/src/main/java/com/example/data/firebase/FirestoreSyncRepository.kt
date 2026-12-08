package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.firebase.FirestoreMappers.toCreateMap
import com.example.data.firebase.FirestoreMappers.toCustomerOrNull
import com.example.data.firebase.FirestoreMappers.toFundingRecordOrNull
import com.example.data.firebase.FirestoreMappers.toProfilePreferencesOrNull
import com.example.data.firebase.FirestoreMappers.toPurchaseInvoiceOrNull
import com.example.data.firebase.FirestoreMappers.toSaleRecordOrNull
import com.example.data.firebase.FirestoreMappers.toStoreExpenseOrNull
import com.example.data.firebase.FirestoreMappers.toSupplierOrNull
import com.example.data.firebase.FirestoreMappers.toUpdateMap
import com.example.data.firebase.FirestoreMappers.toWarehouseItemOrNull
import com.example.model.CurrencyUnit
import com.example.model.Customer
import com.example.model.FundingRecord
import com.example.model.PaymentGateway
import com.example.model.PurchaseInvoice
import com.example.model.SaleRecord
import com.example.model.StoreExpense
import com.example.model.Supplier
import com.example.model.UserPreferences
import com.example.model.WarehouseItem
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await

sealed interface FirestoreRealtimeEvent<out T> {
    data class Data<T>(val items: List<T>, val isFromCache: Boolean) : FirestoreRealtimeEvent<T>
    data class Error(val message: String, val cause: Throwable) : FirestoreRealtimeEvent<Nothing>
}

class FirestoreSyncRepository(
    context: Context,
    private val authRepository: FirebaseAuthRepository
) {
    private val appContext: Context = context.applicationContext

    private val db: FirebaseFirestore? by lazy {
        runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            val databaseId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(databaseId).apply {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            }
        }.getOrNull()
    }

    private fun requireDbAndUid(): Pair<FirebaseFirestore, String>? {
        val firestore = db ?: return null
        val uid = authRepository.currentUserId()?.takeIf { it.isNotBlank() } ?: return null
        return firestore to uid
    }

    private fun userDocRef(firestore: FirebaseFirestore, uid: String): DocumentReference =
        firestore.collection(COL_USERS).document(uid)

    private fun subcollection(firestore: FirebaseFirestore, uid: String, name: String): CollectionReference =
        userDocRef(firestore, uid).collection(name)

    // --- User Profile ---

    suspend fun upsertUserProfile(
        user: FirebaseAuthenticatedUser,
        preferences: UserPreferences
    ): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore در دسترس نیست"))
        val path = "$COL_USERS/${user.uid}"
        return try {
            val docRef = userDocRef(firestore, user.uid)
            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(docRef, FirestoreMappers.userProfileUpdateMap(user, preferences))
                } else {
                    tx.set(docRef, FirestoreMappers.userProfileCreateMap(user, preferences))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Single-Entity Upsert / Delete Helpers ---

    private suspend fun upsertDocument(
        subColName: String,
        docId: String,
        createMap: (String) -> Map<String, Any>,
        updateMap: () -> Map<String, Any>
    ): Result<Unit> {
        val (firestore, uid) = requireDbAndUid()
            ?: return Result.failure(IllegalStateException("کاربر وارد حساب گوگل نشده است"))
        val path = "$COL_USERS/$uid/$subColName/$docId"
        return try {
            val docRef = subcollection(firestore, uid, subColName).document(docId)
            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(docRef, updateMap())
                } else {
                    tx.set(docRef, createMap(uid))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDocument(subColName: String, docId: String): Result<Unit> {
        val (firestore, uid) = requireDbAndUid()
            ?: return Result.failure(IllegalStateException("کاربر وارد حساب گوگل نشده است"))
        val path = "$COL_USERS/$uid/$subColName/$docId"
        return try {
            subcollection(firestore, uid, subColName).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertWarehouseItem(item: WarehouseItem): Result<Unit> {
        if (item.id <= 0L) return Result.success(Unit)
        return upsertDocument(
            subColName = COL_WAREHOUSE_ITEMS,
            docId = item.id.toString(),
            createMap = { uid -> item.toCreateMap(uid) },
            updateMap = { item.toUpdateMap() }
        )
    }

    suspend fun deleteWarehouseItem(id: Long): Result<Unit> {
        if (id <= 0L) return Result.success(Unit)
        return deleteDocument(COL_WAREHOUSE_ITEMS, id.toString())
    }

    suspend fun upsertCustomer(customer: Customer): Result<Unit> {
        if (customer.id <= 0L) return Result.success(Unit)
        return upsertDocument(
            subColName = COL_CUSTOMERS,
            docId = customer.id.toString(),
            createMap = { uid -> customer.toCreateMap(uid) },
            updateMap = { customer.toUpdateMap() }
        )
    }

    suspend fun deleteCustomer(id: Long): Result<Unit> {
        if (id <= 0L) return Result.success(Unit)
        return deleteDocument(COL_CUSTOMERS, id.toString())
    }

    suspend fun upsertSupplier(supplier: Supplier): Result<Unit> {
        if (supplier.id <= 0L) return Result.success(Unit)
        return upsertDocument(
            subColName = COL_SUPPLIERS,
            docId = supplier.id.toString(),
            createMap = { uid -> supplier.toCreateMap(uid) },
            updateMap = { supplier.toUpdateMap() }
        )
    }

    suspend fun deleteSupplier(id: Long): Result<Unit> {
        if (id <= 0L) return Result.success(Unit)
        return deleteDocument(COL_SUPPLIERS, id.toString())
    }

    suspend fun upsertPurchaseInvoice(invoice: PurchaseInvoice): Result<Unit> {
        if (invoice.id <= 0L) return Result.success(Unit)
        return upsertDocument(
            subColName = COL_PURCHASE_INVOICES,
            docId = invoice.id.toString(),
            createMap = { uid -> invoice.toCreateMap(uid) },
            updateMap = { invoice.toUpdateMap() }
        )
    }

    suspend fun deletePurchaseInvoice(id: Long): Result<Unit> {
        if (id <= 0L) return Result.success(Unit)
        return deleteDocument(COL_PURCHASE_INVOICES, id.toString())
    }

    suspend fun upsertSaleRecord(sale: SaleRecord): Result<Unit> {
        if (sale.id <= 0L) return Result.success(Unit)
        return upsertDocument(
            subColName = COL_SALES,
            docId = sale.id.toString(),
            createMap = { uid -> sale.toCreateMap(uid) },
            updateMap = { sale.toUpdateMap() }
        )
    }

    suspend fun deleteSaleRecord(id: Long): Result<Unit> {
        if (id <= 0L) return Result.success(Unit)
        return deleteDocument(COL_SALES, id.toString())
    }

    suspend fun clearAllSales(): Result<Unit> {
        val (firestore, uid) = requireDbAndUid()
            ?: return Result.failure(IllegalStateException("کاربر وارد حساب گوگل نشده است"))
        val path = "$COL_USERS/$uid/$COL_SALES"
        return try {
            val docs = subcollection(firestore, uid, COL_SALES).get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertFundingRecord(record: FundingRecord): Result<Unit> {
        if (record.id <= 0L) return Result.success(Unit)
        return upsertDocument(
            subColName = COL_FUNDING_RECORDS,
            docId = record.id.toString(),
            createMap = { uid -> record.toCreateMap(uid) },
            updateMap = { record.toUpdateMap() }
        )
    }

    suspend fun deleteFundingRecord(id: Long): Result<Unit> {
        if (id <= 0L) return Result.success(Unit)
        return deleteDocument(COL_FUNDING_RECORDS, id.toString())
    }

    suspend fun upsertStoreExpense(expense: StoreExpense): Result<Unit> {
        if (expense.id <= 0L) return Result.success(Unit)
        return upsertDocument(
            subColName = COL_STORE_EXPENSES,
            docId = expense.id.toString(),
            createMap = { uid -> expense.toCreateMap(uid) },
            updateMap = { expense.toUpdateMap() }
        )
    }

    suspend fun deleteStoreExpense(id: Long): Result<Unit> {
        if (id <= 0L) return Result.success(Unit)
        return deleteDocument(COL_STORE_EXPENSES, id.toString())
    }

    // --- Full Push & Full Pull ---

    suspend fun pushFullStoreToFirestore(
        user: FirebaseAuthenticatedUser,
        preferences: UserPreferences,
        warehouseItems: List<WarehouseItem>,
        customers: List<Customer>,
        suppliers: List<Supplier>,
        purchaseInvoices: List<PurchaseInvoice>,
        sales: List<SaleRecord>,
        fundingRecords: List<FundingRecord>,
        storeExpenses: List<StoreExpense>
    ): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore در دسترس نیست"))
        val uid = user.uid
        if (uid.isBlank() || authRepository.currentUserId() != uid) {
            return Result.failure(IllegalStateException("کاربر وارد حساب گوگل نشده است"))
        }

        val profileRes = upsertUserProfile(user, preferences)
        if (profileRes.isFailure) return profileRes

        return try {
            syncCollectionDiff(
                firestore = firestore,
                uid = uid,
                subColName = COL_WAREHOUSE_ITEMS,
                items = warehouseItems.filter { it.id > 0L },
                idSelector = { it.id.toString() },
                createMapper = { it.toCreateMap(uid) },
                updateMapper = { it.toUpdateMap() }
            )
            syncCollectionDiff(
                firestore = firestore,
                uid = uid,
                subColName = COL_CUSTOMERS,
                items = customers.filter { it.id > 0L },
                idSelector = { it.id.toString() },
                createMapper = { it.toCreateMap(uid) },
                updateMapper = { it.toUpdateMap() }
            )
            syncCollectionDiff(
                firestore = firestore,
                uid = uid,
                subColName = COL_SUPPLIERS,
                items = suppliers.filter { it.id > 0L },
                idSelector = { it.id.toString() },
                createMapper = { it.toCreateMap(uid) },
                updateMapper = { it.toUpdateMap() }
            )
            syncCollectionDiff(
                firestore = firestore,
                uid = uid,
                subColName = COL_PURCHASE_INVOICES,
                items = purchaseInvoices.filter { it.id > 0L },
                idSelector = { it.id.toString() },
                createMapper = { it.toCreateMap(uid) },
                updateMapper = { it.toUpdateMap() }
            )
            syncCollectionDiff(
                firestore = firestore,
                uid = uid,
                subColName = COL_SALES,
                items = sales.filter { it.id > 0L },
                idSelector = { it.id.toString() },
                createMapper = { it.toCreateMap(uid) },
                updateMapper = { it.toUpdateMap() }
            )
            syncCollectionDiff(
                firestore = firestore,
                uid = uid,
                subColName = COL_FUNDING_RECORDS,
                items = fundingRecords.filter { it.id > 0L },
                idSelector = { it.id.toString() },
                createMapper = { it.toCreateMap(uid) },
                updateMapper = { it.toUpdateMap() }
            )
            syncCollectionDiff(
                firestore = firestore,
                uid = uid,
                subColName = COL_STORE_EXPENSES,
                items = storeExpenses.filter { it.id > 0L },
                idSelector = { it.id.toString() },
                createMapper = { it.toCreateMap(uid) },
                updateMapper = { it.toUpdateMap() }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COL_USERS/$uid")
            Result.failure(e)
        }
    }

    private suspend fun <T> syncCollectionDiff(
        firestore: FirebaseFirestore,
        uid: String,
        subColName: String,
        items: List<T>,
        idSelector: (T) -> String,
        createMapper: (T) -> Map<String, Any>,
        updateMapper: (T) -> Map<String, Any>
    ) {
        val col = subcollection(firestore, uid, subColName)
        val existingIds = col.get().await().documents.map { it.id }.toSet()
        val desiredIds = items.map(idSelector).toSet()

        val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
        items.forEach { item ->
            val docId = idSelector(item)
            val docRef = col.document(docId)
            if (docId in existingIds) {
                val uMap = updateMapper(item)
                ops.add { batch -> batch.update(docRef, uMap) }
            } else {
                val cMap = createMapper(item)
                ops.add { batch -> batch.set(docRef, cMap) }
            }
        }
        (existingIds - desiredIds).forEach { staleId ->
            val docRef = col.document(staleId)
            ops.add { batch -> batch.delete(docRef) }
        }

        ops.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { it(batch) }
            batch.commit().await()
        }
    }

    suspend fun pullFullStoreFromFirestore(uid: String): Result<FirestoreCloudSnapshot?> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore در دسترس نیست"))
        if (uid.isBlank() || authRepository.currentUserId() != uid) {
            return Result.failure(IllegalStateException("کاربر وارد حساب گوگل نشده است"))
        }
        val basePath = "$COL_USERS/$uid"
        return try {
            val profileSnap = userDocRef(firestore, uid).get().await()
            val profile = profileSnap.toProfilePreferencesOrNull()

            val warehouse = subcollection(firestore, uid, COL_WAREHOUSE_ITEMS).get().await()
                .documents.mapNotNull { it.toWarehouseItemOrNull() }
            val customers = subcollection(firestore, uid, COL_CUSTOMERS).get().await()
                .documents.mapNotNull { it.toCustomerOrNull() }
            val suppliers = subcollection(firestore, uid, COL_SUPPLIERS).get().await()
                .documents.mapNotNull { it.toSupplierOrNull() }
            val invoices = subcollection(firestore, uid, COL_PURCHASE_INVOICES).get().await()
                .documents.mapNotNull { it.toPurchaseInvoiceOrNull() }
            val sales = subcollection(firestore, uid, COL_SALES).get().await()
                .documents.mapNotNull { it.toSaleRecordOrNull() }
            val funding = subcollection(firestore, uid, COL_FUNDING_RECORDS).get().await()
                .documents.mapNotNull { it.toFundingRecordOrNull() }
            val expenses = subcollection(firestore, uid, COL_STORE_EXPENSES).get().await()
                .documents.mapNotNull { it.toStoreExpenseOrNull() }

            if (profile == null &&
                warehouse.isEmpty() && customers.isEmpty() && suppliers.isEmpty() &&
                invoices.isEmpty() && sales.isEmpty() && funding.isEmpty() && expenses.isEmpty()
            ) {
                return Result.success(null)
            }

            val parsedStores = FirestoreMappers.parseStoresJson(profile?.storesJson)
            val parsedGateways = FirestoreMappers.parseGatewaysJson(profile?.paymentGatewaysJson)

            Result.success(
                FirestoreCloudSnapshot(
                    currency = CurrencyUnit.fromCode(profile?.currencyCode),
                    installmentRatePercent = profile?.installmentRatePercent ?: 17.0,
                    installmentEnabled = profile?.installmentEnabled ?: true,
                    lowStockThreshold = profile?.lowStockThreshold ?: UserPreferences.DEFAULT_LOW_STOCK_THRESHOLD,
                    posGridColumns = profile?.posGridColumns ?: UserPreferences.DEFAULT_POS_GRID_COLUMNS,
                    roundingEnabled = profile?.roundingEnabled ?: false,
                    roundingMultiple = profile?.roundingMultiple ?: UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
                    stores = parsedStores,
                    activeStoreId = profile?.activeStoreId ?: UserPreferences.DEFAULT_STORE_ID,
                    paymentGateways = parsedGateways.ifEmpty { PaymentGateway.DEFAULT_GATEWAYS },
                    customCategories = profile?.customCategories.orEmpty(),
                    warehouseItems = warehouse,
                    customers = customers,
                    suppliers = suppliers,
                    purchaseInvoices = invoices,
                    sales = sales,
                    fundingRecords = funding,
                    storeExpenses = expenses
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, basePath)
            Result.failure(e)
        }
    }

    // --- Realtime Snapshot Listeners ---

    fun observeWarehouseItems(uid: String): Flow<FirestoreRealtimeEvent<WarehouseItem>> =
        observeSubcollection(uid, COL_WAREHOUSE_ITEMS) { it.toWarehouseItemOrNull() }

    fun observeCustomers(uid: String): Flow<FirestoreRealtimeEvent<Customer>> =
        observeSubcollection(uid, COL_CUSTOMERS) { it.toCustomerOrNull() }

    fun observeSuppliers(uid: String): Flow<FirestoreRealtimeEvent<Supplier>> =
        observeSubcollection(uid, COL_SUPPLIERS) { it.toSupplierOrNull() }

    fun observePurchaseInvoices(uid: String): Flow<FirestoreRealtimeEvent<PurchaseInvoice>> =
        observeSubcollection(uid, COL_PURCHASE_INVOICES) { it.toPurchaseInvoiceOrNull() }

    fun observeSales(uid: String): Flow<FirestoreRealtimeEvent<SaleRecord>> =
        observeSubcollection(uid, COL_SALES) { it.toSaleRecordOrNull() }

    fun observeFundingRecords(uid: String): Flow<FirestoreRealtimeEvent<FundingRecord>> =
        observeSubcollection(uid, COL_FUNDING_RECORDS) { it.toFundingRecordOrNull() }

    fun observeStoreExpenses(uid: String): Flow<FirestoreRealtimeEvent<StoreExpense>> =
        observeSubcollection(uid, COL_STORE_EXPENSES) { it.toStoreExpenseOrNull() }

    private fun <T> observeSubcollection(
        uid: String,
        subColName: String,
        mapper: (com.google.firebase.firestore.DocumentSnapshot) -> T?
    ): Flow<FirestoreRealtimeEvent<T>> = callbackFlow {
        val firestore = db
        if (firestore == null || uid.isBlank() || authRepository.currentUserId() != uid) {
            close()
            awaitClose {}
            return@callbackFlow
        }
        val path = "$COL_USERS/$uid/$subColName"
        val registration = subcollection(firestore, uid, subColName)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(
                        FirestoreRealtimeEvent.Error(
                            message = friendlyFirestoreMessage(error),
                            cause = error
                        )
                    )
                    return@addSnapshotListener
                }
                if (snapshot != null && !snapshot.metadata.hasPendingWrites()) {
                    val items = snapshot.documents.mapNotNull(mapper)
                    trySend(
                        FirestoreRealtimeEvent.Data(
                            items = items,
                            isFromCache = snapshot.metadata.isFromCache
                        )
                    )
                }
            }
        awaitClose {
            registration.remove()
        }
    }.catch { error ->
        if (error is CancellationException) throw error
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        handleFirestoreError(fsError ?: error, OperationType.LIST, "$COL_USERS/$uid/$subColName")
        emit(
            FirestoreRealtimeEvent.Error(
                message = friendlyFirestoreMessage(fsError ?: error),
                cause = fsError ?: error
            )
        )
    }

    companion object {
        const val COL_USERS = "users"
        const val COL_WAREHOUSE_ITEMS = "warehouseItems"
        const val COL_CUSTOMERS = "customers"
        const val COL_SUPPLIERS = "suppliers"
        const val COL_PURCHASE_INVOICES = "purchaseInvoices"
        const val COL_SALES = "sales"
        const val COL_FUNDING_RECORDS = "fundingRecords"
        const val COL_STORE_EXPENSES = "storeExpenses"
    }
}
