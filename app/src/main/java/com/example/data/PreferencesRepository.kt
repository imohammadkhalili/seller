package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentColor
import com.example.model.CurrencyUnit
import com.example.model.PaymentGateway
import com.example.model.PricingInput
import com.example.model.SocialPlatform
import com.example.model.StoreProfile
import com.example.model.StoreSocialLink
import com.example.model.ThemeMode
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.pricingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nerkhyar_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val CURRENCY = stringPreferencesKey("currency_unit")
        val INSTALLMENT_RATE = doublePreferencesKey("installment_rate_percent")
        val INSTALLMENT_ENABLED = booleanPreferencesKey("installment_enabled")
        val USE_PERSIAN_DIGITS = booleanPreferencesKey("use_persian_digits")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val LOW_STOCK_THRESHOLD = intPreferencesKey("low_stock_threshold")
        val STORE_NAME = stringPreferencesKey("store_name")
        val STORE_PHONE = stringPreferencesKey("store_phone")
        val STORE_ADDRESS = stringPreferencesKey("store_address")
        val STORE_LOGO_PATH = stringPreferencesKey("store_logo_path")
        val STORES_JSON = stringPreferencesKey("stores_profiles_json")
        val ACTIVE_STORE_ID = stringPreferencesKey("active_store_id")
        val GOOGLE_ACCOUNT_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_ACCOUNT_NAME = stringPreferencesKey("google_account_name")
        val LAST_CLOUD_BACKUP_TIME = stringPreferencesKey("last_cloud_backup_time")
        val PAYMENT_GATEWAYS_JSON = stringPreferencesKey("payment_gateways_json")
        val POS_GRID_COLUMNS = intPreferencesKey("pos_grid_columns")
        val ROUNDING_ENABLED = booleanPreferencesKey("rounding_enabled")
        val ROUNDING_MULTIPLE = longPreferencesKey("rounding_multiple")
        val CUSTOM_CATEGORIES_JSON = stringPreferencesKey("custom_categories_json")
    }

    val preferencesFlow: Flow<UserPreferences> = context.pricingDataStore.data.map { prefs ->
        val legacyName = prefs[Keys.STORE_NAME].orEmpty()
        val legacyPhone = prefs[Keys.STORE_PHONE].orEmpty()
        val legacyAddress = prefs[Keys.STORE_ADDRESS].orEmpty()
        val legacyLogo = prefs[Keys.STORE_LOGO_PATH].orEmpty()

        val parsedStores = parseStoresJson(prefs[Keys.STORES_JSON])
        val stores = if (parsedStores.isNotEmpty()) {
            parsedStores
        } else {
            listOf(
                StoreProfile(
                    id = UserPreferences.DEFAULT_STORE_ID,
                    name = legacyName,
                    phone = legacyPhone,
                    address = legacyAddress,
                    logoPath = legacyLogo
                )
            )
        }
        val activeId = prefs[Keys.ACTIVE_STORE_ID]
            ?.takeIf { id -> stores.any { it.id == id } }
            ?: stores.first().id
        val activeStore = stores.first { it.id == activeId }

        UserPreferences(
            currency = CurrencyUnit.fromCode(prefs[Keys.CURRENCY]),
            installmentRatePercent = prefs[Keys.INSTALLMENT_RATE]
                ?: PricingInput.DEFAULT_INSTALLMENT_RATE,
            installmentEnabled = prefs[Keys.INSTALLMENT_ENABLED] ?: true,
            usePersianDigits = prefs[Keys.USE_PERSIAN_DIGITS] ?: true,
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            accentColor = AccentColor.fromCode(prefs[Keys.ACCENT_COLOR]),
            lowStockThreshold = (prefs[Keys.LOW_STOCK_THRESHOLD]
                ?: UserPreferences.DEFAULT_LOW_STOCK_THRESHOLD).coerceIn(1, 500),
            storeName = activeStore.name,
            storePhone = activeStore.phone,
            storeAddress = activeStore.address,
            storeLogoPath = activeStore.logoPath,
            storeWebsite = activeStore.website,
            storeSocialLinks = activeStore.socialLinks,
            stores = stores,
            activeStoreId = activeId,
            googleAccountEmail = prefs[Keys.GOOGLE_ACCOUNT_EMAIL].orEmpty(),
            googleAccountName = prefs[Keys.GOOGLE_ACCOUNT_NAME].orEmpty(),
            lastCloudBackupTime = prefs[Keys.LAST_CLOUD_BACKUP_TIME].orEmpty(),
            paymentGateways = readOrInitGateways(prefs),
            posGridColumns = (prefs[Keys.POS_GRID_COLUMNS]
                ?: UserPreferences.DEFAULT_POS_GRID_COLUMNS).coerceIn(1, 3),
            roundingEnabled = prefs[Keys.ROUNDING_ENABLED] ?: false,
            roundingMultiple = (prefs[Keys.ROUNDING_MULTIPLE]
                ?: UserPreferences.DEFAULT_ROUNDING_MULTIPLE).coerceIn(100L, 10_000_000L),
            customCategories = parseStringListJson(prefs[Keys.CUSTOM_CATEGORIES_JSON])
        )
    }

    suspend fun setCurrency(currency: CurrencyUnit) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.CURRENCY] = currency.code
        }
    }

    suspend fun setInstallmentRate(ratePercent: Double) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.INSTALLMENT_RATE] = ratePercent.coerceIn(0.0, 200.0)
        }
    }

    suspend fun setInstallmentEnabled(enabled: Boolean) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.INSTALLMENT_ENABLED] = enabled
        }
    }

    suspend fun setUsePersianDigits(enabled: Boolean) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.USE_PERSIAN_DIGITS] = enabled
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.code
        }
    }

    suspend fun setAccentColor(accentColor: AccentColor) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.ACCENT_COLOR] = accentColor.code
        }
    }

    suspend fun setLowStockThreshold(threshold: Int) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.LOW_STOCK_THRESHOLD] = threshold.coerceIn(1, 500)
        }
    }

    suspend fun setPosGridColumns(columns: Int) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.POS_GRID_COLUMNS] = columns.coerceIn(1, 3)
        }
    }

    suspend fun setRoundingConfig(enabled: Boolean, multiple: Long) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.ROUNDING_ENABLED] = enabled
            prefs[Keys.ROUNDING_MULTIPLE] = multiple.coerceIn(100L, 10_000_000L)
        }
    }

    suspend fun addCustomCategory(category: String) {
        val clean = category.trim().take(40)
        if (clean.isEmpty()) return
        context.pricingDataStore.edit { prefs ->
            val current = parseStringListJson(prefs[Keys.CUSTOM_CATEGORIES_JSON])
            if (current.none { it.equals(clean, ignoreCase = true) }) {
                prefs[Keys.CUSTOM_CATEGORIES_JSON] = encodeStringListJson(current + clean)
            }
        }
    }

    suspend fun setStoreProfile(
        name: String,
        phone: String,
        address: String,
        website: String = "",
        socialLinks: List<StoreSocialLink>? = null
    ) {
        context.pricingDataStore.edit { prefs ->
            val currentStores = readOrInitStores(prefs)
            val activeId = resolveActiveId(prefs, currentStores)
            val updated = currentStores.map { store ->
                if (store.id == activeId) {
                    store.copy(
                        name = name.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        website = website.trim(),
                        socialLinks = socialLinks ?: store.socialLinks
                    )
                } else store
            }
            writeStores(prefs, updated, activeId)
        }
    }

    suspend fun setStoreLogoPath(path: String) {
        context.pricingDataStore.edit { prefs ->
            val currentStores = readOrInitStores(prefs)
            val activeId = resolveActiveId(prefs, currentStores)
            val updated = currentStores.map { store ->
                if (store.id == activeId) {
                    store.copy(logoPath = path.trim())
                } else store
            }
            writeStores(prefs, updated, activeId)
        }
    }

    suspend fun addNewStore(
        name: String,
        phone: String,
        address: String,
        logoPath: String,
        website: String = "",
        socialLinks: List<StoreSocialLink> = emptyList()
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        context.pricingDataStore.edit { prefs ->
            val existing = readOrInitStores(prefs)
            val newStore = StoreProfile(
                id = "store_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                phone = phone.trim(),
                address = address.trim(),
                logoPath = logoPath.trim(),
                website = website.trim(),
                socialLinks = socialLinks
            )
            // If the only existing store is completely empty placeholder, replace it cleanly; otherwise append
            val isSingleBlankDefault = existing.size == 1 &&
                existing.first().name.isBlank() &&
                existing.first().phone.isBlank() &&
                existing.first().address.isBlank() &&
                existing.first().logoPath.isBlank() &&
                existing.first().website.isBlank() &&
                existing.first().socialLinks.isEmpty()
            val updated = if (isSingleBlankDefault) listOf(newStore) else existing + newStore
            writeStores(prefs, updated, newStore.id)
        }
    }

    suspend fun selectActiveStore(storeId: String) {
        context.pricingDataStore.edit { prefs ->
            val existing = readOrInitStores(prefs)
            if (existing.any { it.id == storeId }) {
                writeStores(prefs, existing, storeId)
            }
        }
    }

    suspend fun deleteStore(storeId: String) {
        context.pricingDataStore.edit { prefs ->
            val existing = readOrInitStores(prefs)
            if (existing.size <= 1) return@edit
            val remaining = existing.filterNot { it.id == storeId }
            if (remaining.isEmpty()) return@edit
            val curActive = prefs[Keys.ACTIVE_STORE_ID]
            val nextActive = if (curActive == null || curActive == storeId || remaining.none { it.id == curActive }) {
                remaining.first().id
            } else {
                curActive
            }
            writeStores(prefs, remaining, nextActive)
        }
    }

    suspend fun setGoogleAccount(email: String, name: String) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_ACCOUNT_EMAIL] = email.trim()
            prefs[Keys.GOOGLE_ACCOUNT_NAME] = name.trim()
        }
    }

    suspend fun clearGoogleAccount() {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_ACCOUNT_EMAIL] = ""
            prefs[Keys.GOOGLE_ACCOUNT_NAME] = ""
        }
    }

    suspend fun setLastCloudBackupTime(displayTime: String) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_BACKUP_TIME] = displayTime.trim()
        }
    }

    suspend fun togglePaymentGateway(id: String, enabled: Boolean) {
        context.pricingDataStore.edit { prefs ->
            val current = readOrInitGateways(prefs)
            val updated = current.map { gw ->
                if (gw.id == id) gw.copy(isEnabled = enabled) else gw
            }
            prefs[Keys.PAYMENT_GATEWAYS_JSON] = encodeGatewaysJson(updated)
        }
    }

    suspend fun updatePaymentGatewayFee(id: String, feePercent: Double) {
        val clamped = feePercent.coerceIn(0.0, 100.0)
        context.pricingDataStore.edit { prefs ->
            val current = readOrInitGateways(prefs)
            val updated = current.map { gw ->
                if (gw.id == id) gw.copy(feePercent = clamped) else gw
            }
            prefs[Keys.PAYMENT_GATEWAYS_JSON] = encodeGatewaysJson(updated)
        }
    }

    suspend fun addCustomPaymentGateway(name: String, feePercent: Double) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val clamped = feePercent.coerceIn(0.0, 100.0)
        context.pricingDataStore.edit { prefs ->
            val current = readOrInitGateways(prefs)
            val newGw = PaymentGateway(
                id = "gw_custom_${UUID.randomUUID().toString().take(8)}",
                name = cleanName.take(60),
                feePercent = clamped,
                isEnabled = true,
                isCustom = true
            )
            prefs[Keys.PAYMENT_GATEWAYS_JSON] = encodeGatewaysJson(current + newGw)
        }
    }

    suspend fun deleteCustomPaymentGateway(id: String) {
        context.pricingDataStore.edit { prefs ->
            val current = readOrInitGateways(prefs)
            val updated = current.filterNot { it.id == id }
            prefs[Keys.PAYMENT_GATEWAYS_JSON] = encodeGatewaysJson(updated)
        }
    }

    suspend fun applyRestoredSettings(
        currency: CurrencyUnit,
        installmentRatePercent: Double,
        installmentEnabled: Boolean,
        lowStockThreshold: Int,
        storeName: String,
        storePhone: String,
        storeAddress: String,
        storeWebsite: String = "",
        storeSocialLinks: List<StoreSocialLink> = emptyList(),
        paymentGateways: List<PaymentGateway> = emptyList(),
        posGridColumns: Int = UserPreferences.DEFAULT_POS_GRID_COLUMNS,
        roundingEnabled: Boolean = false,
        roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
        customCategories: List<String> = emptyList()
    ) {
        context.pricingDataStore.edit { prefs ->
            prefs[Keys.CURRENCY] = currency.code
            prefs[Keys.INSTALLMENT_RATE] = installmentRatePercent.coerceIn(0.0, 200.0)
            prefs[Keys.INSTALLMENT_ENABLED] = installmentEnabled
            prefs[Keys.LOW_STOCK_THRESHOLD] = lowStockThreshold.coerceIn(1, 500)
            prefs[Keys.POS_GRID_COLUMNS] = posGridColumns.coerceIn(1, 3)
            prefs[Keys.ROUNDING_ENABLED] = roundingEnabled
            prefs[Keys.ROUNDING_MULTIPLE] = roundingMultiple.coerceIn(100L, 10_000_000L)
            if (customCategories.isNotEmpty()) {
                prefs[Keys.CUSTOM_CATEGORIES_JSON] = encodeStringListJson(
                    customCategories.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct()
                )
            }
            if (paymentGateways.isNotEmpty()) {
                prefs[Keys.PAYMENT_GATEWAYS_JSON] = encodeGatewaysJson(paymentGateways)
            }
            if (storeName.isNotBlank() || storePhone.isNotBlank() || storeAddress.isNotBlank() ||
                storeWebsite.isNotBlank() || storeSocialLinks.isNotEmpty()
            ) {
                val currentStores = readOrInitStores(prefs)
                val activeId = resolveActiveId(prefs, currentStores)
                val updated = currentStores.map { store ->
                    if (store.id == activeId) {
                        store.copy(
                            name = storeName.trim().ifBlank { store.name },
                            phone = storePhone.trim().ifBlank { store.phone },
                            address = storeAddress.trim().ifBlank { store.address },
                            website = storeWebsite.trim().ifBlank { store.website },
                            socialLinks = storeSocialLinks.ifEmpty { store.socialLinks }
                        )
                    } else store
                }
                writeStores(prefs, updated, activeId)
            }
        }
    }

    suspend fun applyRestoredCloudStores(
        stores: List<StoreProfile>,
        activeStoreId: String
    ) {
        if (stores.isEmpty()) return
        context.pricingDataStore.edit { prefs ->
            val currentById = readOrInitStores(prefs).associateBy { it.id }
            val merged = stores.map { remote ->
                val localLogo = currentById[remote.id]?.logoPath.orEmpty()
                remote.copy(logoPath = localLogo.ifBlank { remote.logoPath })
            }
            val resolvedActive = if (merged.any { it.id == activeStoreId }) {
                activeStoreId
            } else {
                merged.first().id
            }
            writeStores(prefs, merged, resolvedActive)
        }
    }

    private fun readOrInitStores(prefs: Preferences): List<StoreProfile> {
        val parsed = parseStoresJson(prefs[Keys.STORES_JSON])
        if (parsed.isNotEmpty()) return parsed
        return listOf(
            StoreProfile(
                id = UserPreferences.DEFAULT_STORE_ID,
                name = prefs[Keys.STORE_NAME].orEmpty(),
                phone = prefs[Keys.STORE_PHONE].orEmpty(),
                address = prefs[Keys.STORE_ADDRESS].orEmpty(),
                logoPath = prefs[Keys.STORE_LOGO_PATH].orEmpty()
            )
        )
    }

    private fun resolveActiveId(prefs: Preferences, stores: List<StoreProfile>): String {
        val id = prefs[Keys.ACTIVE_STORE_ID]
        return if (id != null && stores.any { it.id == id }) id else stores.first().id
    }

    private fun writeStores(
        prefs: MutablePreferences,
        stores: List<StoreProfile>,
        activeStoreId: String
    ) {
        val active = stores.firstOrNull { it.id == activeStoreId } ?: stores.first()
        prefs[Keys.STORES_JSON] = encodeStoresJson(stores)
        prefs[Keys.ACTIVE_STORE_ID] = active.id
        prefs[Keys.STORE_NAME] = active.name
        prefs[Keys.STORE_PHONE] = active.phone
        prefs[Keys.STORE_ADDRESS] = active.address
        prefs[Keys.STORE_LOGO_PATH] = active.logoPath
    }

    private fun parseStoresJson(raw: String?): List<StoreProfile> {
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
            arr.put(
                JSONObject().apply {
                    put("id", store.id)
                    put("name", store.name)
                    put("phone", store.phone)
                    put("address", store.address)
                    put("logoPath", store.logoPath)
                    put("website", store.website)
                    put("socialLinks", JSONArray().apply {
                        store.socialLinks.forEach { link ->
                            put(
                                JSONObject().apply {
                                    put("id", link.id)
                                    put("platform", link.platform.code)
                                    put("handle", link.handle)
                                }
                            )
                        }
                    })
                }
            )
        }
        return arr.toString()
    }

    private fun readOrInitGateways(prefs: Preferences): List<PaymentGateway> {
        val raw = prefs[Keys.PAYMENT_GATEWAYS_JSON] ?: return PaymentGateway.DEFAULT_GATEWAYS
        return parseGatewaysJson(raw)
    }

    private fun parseGatewaysJson(raw: String?): List<PaymentGateway> {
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
            arr.put(
                JSONObject().apply {
                    put("id", gw.id)
                    put("name", gw.name)
                    put("feePercent", gw.feePercent)
                    put("isEnabled", gw.isEnabled)
                    put("isCustom", gw.isCustom)
                }
            )
        }
        return arr.toString()
    }

    private fun parseStringListJson(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList<String> {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value.isNotEmpty() && none { it.equals(value, ignoreCase = true) }) {
                        add(value)
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringListJson(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val clean = item.trim()
            if (clean.isNotEmpty()) arr.put(clean)
        }
        return arr.toString()
    }
}
