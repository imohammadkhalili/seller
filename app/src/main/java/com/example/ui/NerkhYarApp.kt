package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DriveAuthOutcome
import com.example.data.DriveIntentResult
import com.example.data.GoogleDriveBackupService
import com.example.data.GoogleSignInOutcome
import com.example.data.firebase.GoogleSignInCancelledException
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.domain.InvoicePdfGenerator
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.InvoicePdfData
import com.example.model.WarehouseItem
import com.example.ui.components.AppNavigationDrawerSheet
import com.example.ui.components.AtmosphericCanvasBackdrop
import com.example.ui.components.CircularGlassIconButton
import com.example.ui.components.FluidMotion
import com.example.ui.components.FramelessHeaderIconButton
import com.example.ui.components.FrostedGlassCapsule
import com.example.ui.components.MinimalMenuGlyph
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.StoreAvatarCircle
import com.example.ui.components.StoreProfileSheet
import com.example.ui.components.fluidPressScale
import com.example.ui.components.frostedBackdropBlur
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FundingScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProPricingCalculatorScreen
import com.example.ui.screens.PurchaseInvoicesScreen
import com.example.ui.screens.StoreExpensesScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.WarehouseScreen
import com.example.ui.theme.LocalHeroGradientColors
import kotlinx.coroutines.launch

private enum class PendingDriveAction {
    CONNECT_ONLY,
    BACKUP,
    RESTORE
}

private enum class AppTab {
    DASHBOARD,
    POS,
    WAREHOUSE,
    PURCHASE_INVOICES,
    CUSTOMERS,
    SUPPLIERS,
    FUNDING,
    EXPENSES,
    PRO_CALCULATOR,
    TRANSACTIONS
}

private data class NavTabSpec(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val railTestTag: String
)

@Composable
fun NerkhYarApp(
    viewModel: PricingViewModel,
    isDarkTheme: Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showStoreProfileSheet by rememberSaveable { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && currentTab != AppTab.DASHBOARD) {
        currentTab = AppTab.DASHBOARD
    }

    val recordedTxMsg = stringResource(R.string.snackbar_recorded_tx)
    val savedWarehouseMsg = stringResource(R.string.snackbar_saved_warehouse)
    val savedCustomerMsg = stringResource(R.string.snackbar_saved_customer)
    val savedSupplierMsg = stringResource(R.string.snackbar_saved_supplier)
    val supplierPaymentRecordedMsg = stringResource(R.string.snackbar_supplier_payment_recorded)
    val purchaseInvoiceSavedMsg = stringResource(R.string.snackbar_purchase_invoice_saved)
    val purchaseInvoiceDeletedMsg = stringResource(R.string.snackbar_purchase_invoice_deleted)
    val purchaseInvoiceSettledMsg = stringResource(R.string.snackbar_purchase_invoice_settled)
    val debtPaidMsg = stringResource(R.string.snackbar_debt_paid)
    val supplierSettledMsg = stringResource(R.string.snackbar_supplier_settled)
    val addedToCartMsg = stringResource(R.string.snackbar_added_to_cart)
    val outOfStockMsg = stringResource(R.string.snackbar_out_of_stock)
    val stockLimitMsg = stringResource(R.string.snackbar_stock_limit_reached)
    val txDeletedRestoredMsg = stringResource(R.string.snackbar_tx_deleted_restored)
    val pdfReadyMsg = stringResource(R.string.snackbar_pdf_ready)
    val pdfErrorMsg = stringResource(R.string.snackbar_pdf_error)
    val deletedMsg = stringResource(R.string.snackbar_deleted_item)
    val storeSavedMsg = stringResource(R.string.snackbar_store_saved)
    val storeAddedMsg = stringResource(R.string.snackbar_store_added)
    val storeSwitchedMsg = stringResource(R.string.snackbar_store_switched)
    val gatewayAddedMsg = stringResource(R.string.snackbar_gateway_added)
    val gatewayFeeSavedMsg = stringResource(R.string.snackbar_gateway_fee_saved)
    val googleWebClientId = stringResource(R.string.default_web_client_id)
    val googleSignedInMsg = stringResource(R.string.snackbar_google_signed_in)
    val googleSignedOutMsg = stringResource(R.string.snackbar_google_signed_out)
    val firestoreSyncSuccessMsg = stringResource(R.string.snackbar_firestore_sync_success)
    val firestoreRestoreSuccessMsg = stringResource(R.string.snackbar_firestore_restore_success)
    val firestoreEmptyMsg = stringResource(R.string.snackbar_firestore_empty)
    val cloudBackupSuccessMsg = stringResource(R.string.snackbar_cloud_backup_success)
    val cloudRestoreSuccessMsg = stringResource(R.string.snackbar_cloud_restore_success)
    val cloudNoBackupMsg = stringResource(R.string.snackbar_cloud_no_backup)
    val cloudAuthCancelledMsg = stringResource(R.string.snackbar_cloud_auth_cancelled)
    val fundingSavedMsg = stringResource(R.string.snackbar_funding_saved)
    val fundingInstallmentPaidMsg = stringResource(R.string.snackbar_funding_installment_paid)
    val fundingDeletedMsg = stringResource(R.string.snackbar_funding_deleted)
    val expenseSavedMsg = stringResource(R.string.snackbar_expense_saved)
    val expenseDeletedMsg = stringResource(R.string.snackbar_expense_deleted)

    var pendingDriveAction by remember { mutableStateOf<PendingDriveAction?>(null) }

    fun showFeedback(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun handleAddToCart(item: WarehouseItem, navigateToPosOnSuccess: Boolean = false) {
        when (viewModel.onAddToCart(item)) {
            CartAddResult.ADDED -> {
                if (navigateToPosOnSuccess) {
                    currentTab = AppTab.POS
                    showFeedback(addedToCartMsg)
                }
            }
            CartAddResult.OUT_OF_STOCK -> showFeedback(outOfStockMsg)
            CartAddResult.STOCK_LIMIT_REACHED -> showFeedback(stockLimitMsg)
        }
    }

    fun runAuthorizedDriveAction(action: PendingDriveAction, token: String) {
        coroutineScope.launch {
            GoogleDriveBackupService.cacheAccessToken(token)
            val info = runCatching { GoogleDriveBackupService.fetchUserInfo(token) }.getOrNull()
            if (info != null) {
                viewModel.onGoogleAccountConnected(info.email, info.displayName)
            } else if (!uiState.preferences.isGoogleSignedIn) {
                viewModel.onGoogleAccountConnected(
                    email = "Google Drive",
                    displayName = context.getString(R.string.cloud_connected_badge)
                )
            }

            when (action) {
                PendingDriveAction.CONNECT_ONLY -> {
                    viewModel.onCloudStatusMessage(googleSignedInMsg, isError = false)
                    showFeedback(googleSignedInMsg)
                }

                PendingDriveAction.BACKUP -> {
                    viewModel.onPerformDriveBackup(token) { res ->
                        res.onSuccess {
                            viewModel.onCloudStatusMessage(cloudBackupSuccessMsg, isError = false)
                            showFeedback(cloudBackupSuccessMsg)
                        }.onFailure { err ->
                            if (err.message?.contains("401") == true) {
                                GoogleDriveBackupService.clearCachedAccessToken()
                            }
                            val msg = context.getString(
                                R.string.snackbar_cloud_error_format,
                                err.localizedMessage ?: "خطای شبکه"
                            )
                            viewModel.onCloudStatusMessage(msg, isError = true)
                            showFeedback(msg)
                        }
                    }
                }

                PendingDriveAction.RESTORE -> {
                    viewModel.onPerformDriveRestore(token) { res ->
                        res.onSuccess { restored ->
                            if (restored) {
                                viewModel.onCloudStatusMessage(cloudRestoreSuccessMsg, isError = false)
                                showFeedback(cloudRestoreSuccessMsg)
                            } else {
                                viewModel.onCloudStatusMessage(cloudNoBackupMsg, isError = true)
                                showFeedback(cloudNoBackupMsg)
                            }
                        }.onFailure { err ->
                            if (err.message?.contains("401") == true) {
                                GoogleDriveBackupService.clearCachedAccessToken()
                            }
                            val msg = context.getString(
                                R.string.snackbar_cloud_error_format,
                                err.localizedMessage ?: "خطای شبکه"
                            )
                            viewModel.onCloudStatusMessage(msg, isError = true)
                            showFeedback(msg)
                        }
                    }
                }
            }
        }
    }

    fun fallbackSignInWithCredentialManager(priorError: String? = null) {
        coroutineScope.launch {
            viewModel.setCloudSyncing(true)
            when (val res = GoogleDriveBackupService.signInWithGoogleCredential(context, googleWebClientId)) {
                is GoogleSignInOutcome.SignedIn -> {
                    viewModel.onGoogleAccountConnected(
                        email = res.profile.email,
                        displayName = res.profile.displayName
                    )
                    viewModel.onCloudStatusMessage(googleSignedInMsg, isError = false)
                    showFeedback(googleSignedInMsg)
                }

                is GoogleSignInOutcome.Cancelled -> {
                    viewModel.onCloudStatusMessage(cloudAuthCancelledMsg, isError = true)
                    showFeedback(cloudAuthCancelledMsg)
                }

                is GoogleSignInOutcome.Failed -> {
                    val detail = priorError?.takeIf { it.isNotBlank() } ?: res.reason
                    val msg = context.getString(R.string.snackbar_cloud_error_format, detail)
                    viewModel.onCloudStatusMessage(msg, isError = true)
                    showFeedback(msg)
                }
            }
        }
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val action = pendingDriveAction ?: PendingDriveAction.CONNECT_ONLY
        pendingDriveAction = null
        when (val outcome = GoogleDriveBackupService.extractAuthorizationResult(
            context = context,
            resultCode = activityResult.resultCode,
            intent = activityResult.data
        )) {
            is DriveIntentResult.Authorized -> {
                runAuthorizedDriveAction(action, outcome.accessToken)
            }

            is DriveIntentResult.Cancelled -> {
                viewModel.onCloudStatusMessage(cloudAuthCancelledMsg, isError = true)
                showFeedback(cloudAuthCancelledMsg)
            }

            is DriveIntentResult.Failed -> {
                if (action == PendingDriveAction.CONNECT_ONLY) {
                    fallbackSignInWithCredentialManager(priorError = outcome.message)
                } else {
                    val msg = context.getString(R.string.snackbar_cloud_error_format, outcome.message)
                    viewModel.onCloudStatusMessage(msg, isError = true)
                    showFeedback(msg)
                }
            }
        }
    }

    fun requestDriveTokenAndRun(
        action: PendingDriveAction,
        includeProfileScopes: Boolean = (action == PendingDriveAction.CONNECT_ONLY)
    ) {
        val cached = GoogleDriveBackupService.getCachedAccessToken()
        if (!cached.isNullOrBlank()) {
            runAuthorizedDriveAction(action, cached)
            return
        }

        coroutineScope.launch {
            viewModel.setCloudSyncing(true)
            runCatching {
                GoogleDriveBackupService.requestDriveAuthorization(
                    context = context,
                    includeProfileScopes = includeProfileScopes
                )
            }.onSuccess { outcome ->
                when (outcome) {
                    is DriveAuthOutcome.Authorized -> {
                        runAuthorizedDriveAction(action, outcome.accessToken)
                    }

                    is DriveAuthOutcome.NeedsConsent -> {
                        pendingDriveAction = action
                        val senderReq = IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                        driveConsentLauncher.launch(senderReq)
                    }
                }
            }.onFailure { err ->
                if (action == PendingDriveAction.CONNECT_ONLY && includeProfileScopes) {
                    // Retry with minimal drive.file scope or Credential Manager fallback
                    fallbackSignInWithCredentialManager(priorError = err.localizedMessage)
                } else {
                    val msg = context.getString(
                        R.string.snackbar_cloud_error_format,
                        err.localizedMessage ?: "سرویس گوگل در دسترس نیست"
                    )
                    viewModel.onCloudStatusMessage(msg, isError = true)
                    showFeedback(msg)
                }
            }
        }
    }

    fun startGoogleSignIn() {
        viewModel.signInWithGoogleFirebase(context) { res ->
            res.onSuccess {
                viewModel.onCloudStatusMessage(googleSignedInMsg, isError = false)
                showFeedback(googleSignedInMsg)
            }.onFailure { err ->
                val msg = if (err is GoogleSignInCancelledException) {
                    cloudAuthCancelledMsg
                } else {
                    context.getString(
                        R.string.snackbar_cloud_error_format,
                        friendlyFirestoreMessage(err)
                    )
                }
                viewModel.onCloudStatusMessage(msg, isError = true)
                showFeedback(msg)
            }
        }
    }

    fun signOutGoogle() {
        pendingDriveAction = null
        viewModel.signOutFirebaseAndGoogle(context) {
            showFeedback(googleSignedOutMsg)
        }
    }

    fun shareText(summary: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, summary)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.action_share_quote))
        )
    }

    fun exportInvoicePdf(invoiceData: InvoicePdfData) {
        runCatching {
            val curLabel = context.getString(invoiceData.currency.labelRes)
            val prefs = uiState.preferences
            val uri = InvoicePdfGenerator.generateAndGetUri(
                context = context,
                invoice = invoiceData,
                currencyLabel = curLabel,
                usePersianDigits = prefs.usePersianDigits,
                storeName = prefs.storeName,
                storePhone = prefs.storePhone,
                storeAddress = prefs.storeAddress,
                storeLogoPath = prefs.storeLogoPath
            )
            val storeTitle = prefs.storeName.ifBlank { "Seller" }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "فاکتور فروش $storeTitle - ${invoiceData.invoiceId}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, context.getString(R.string.pos_export_pdf_button))
            )
            showFeedback(pdfReadyMsg)
        }.onFailure {
            showFeedback(pdfErrorMsg)
        }
    }

    val lowStockCount = remember(uiState.warehouseItems, uiState.preferences.lowStockThreshold) {
        uiState.warehouseItems.count { it.stockQuantity < uiState.preferences.lowStockThreshold }
    }
    val hasLowStockAlert = lowStockCount > 0
    val todayDisplay = remember(uiState.preferences.usePersianDigits) {
        JalaliCalendar.today().toVerbosePersian(uiState.preferences.usePersianDigits)
    }

    // Floating pill dock matches the 4 circular buttons in the uploaded mockup:
    // Dashboard, Transactions, Register Order (peach highlight circle), and Warehouse
    val bottomNavTabs = listOf(
        NavTabSpec(
            tab = AppTab.DASHBOARD,
            labelRes = R.string.nav_dashboard,
            selectedIcon = Icons.Rounded.Dashboard,
            unselectedIcon = Icons.Outlined.Dashboard,
            testTag = "nav_dashboard_tab",
            railTestTag = "rail_dashboard_tab"
        ),
        NavTabSpec(
            tab = AppTab.TRANSACTIONS,
            labelRes = R.string.nav_transactions,
            selectedIcon = Icons.Rounded.ReceiptLong,
            unselectedIcon = Icons.Outlined.ReceiptLong,
            testTag = "nav_transactions_tab",
            railTestTag = "rail_transactions_tab"
        ),
        NavTabSpec(
            tab = AppTab.POS,
            labelRes = R.string.nav_pos,
            selectedIcon = Icons.Rounded.Add,
            unselectedIcon = Icons.Rounded.Add,
            testTag = "nav_pos_tab",
            railTestTag = "rail_pos_tab"
        ),
        NavTabSpec(
            tab = AppTab.WAREHOUSE,
            labelRes = R.string.nav_warehouse,
            selectedIcon = Icons.Rounded.Inventory2,
            unselectedIcon = Icons.Outlined.Inventory2,
            testTag = "nav_warehouse_tab",
            railTestTag = "rail_warehouse_tab"
        )
    )

    val supplierDirectoryCount = remember(uiState.suppliers, uiState.purchaseInvoices, uiState.warehouseItems, uiState.preferences.currency) {
        PricingEngine.buildSupplierStats(
            suppliers = uiState.suppliers,
            purchaseInvoices = uiState.purchaseInvoices,
            warehouseItems = uiState.warehouseItems,
            defaultCurrency = uiState.preferences.currency
        ).size
    }

    // Tablet NavigationRail includes all sections + Settings
    val railNavTabs = listOf(
        bottomNavTabs[0],
        bottomNavTabs[1],
        NavTabSpec(
            tab = AppTab.WAREHOUSE,
            labelRes = R.string.nav_warehouse,
            selectedIcon = Icons.Rounded.Inventory2,
            unselectedIcon = Icons.Outlined.Inventory2,
            testTag = "nav_warehouse_tab",
            railTestTag = "rail_warehouse_tab"
        ),
        NavTabSpec(
            tab = AppTab.PURCHASE_INVOICES,
            labelRes = R.string.nav_purchase_invoices,
            selectedIcon = Icons.Rounded.PostAdd,
            unselectedIcon = Icons.Outlined.PostAdd,
            testTag = "nav_purchase_invoices_tab",
            railTestTag = "rail_purchase_invoices_tab"
        ),
        NavTabSpec(
            tab = AppTab.CUSTOMERS,
            labelRes = R.string.nav_customers,
            selectedIcon = Icons.Rounded.Groups,
            unselectedIcon = Icons.Outlined.Groups,
            testTag = "nav_customers_tab",
            railTestTag = "rail_customers_tab"
        ),
        NavTabSpec(
            tab = AppTab.SUPPLIERS,
            labelRes = R.string.nav_suppliers,
            selectedIcon = Icons.Rounded.LocalShipping,
            unselectedIcon = Icons.Outlined.LocalShipping,
            testTag = "nav_suppliers_tab",
            railTestTag = "rail_suppliers_tab"
        ),
        NavTabSpec(
            tab = AppTab.FUNDING,
            labelRes = R.string.nav_funding,
            selectedIcon = Icons.Rounded.AccountBalance,
            unselectedIcon = Icons.Outlined.AccountBalance,
            testTag = "nav_funding_tab",
            railTestTag = "rail_funding_tab"
        ),
        NavTabSpec(
            tab = AppTab.EXPENSES,
            labelRes = R.string.nav_expenses,
            selectedIcon = Icons.Rounded.RequestQuote,
            unselectedIcon = Icons.Outlined.RequestQuote,
            testTag = "nav_expenses_tab",
            railTestTag = "rail_expenses_tab"
        ),
        NavTabSpec(
            tab = AppTab.PRO_CALCULATOR,
            labelRes = R.string.nav_pro_calculator,
            selectedIcon = Icons.Rounded.Calculate,
            unselectedIcon = Icons.Outlined.Calculate,
            testTag = "nav_pro_calculator_tab",
            railTestTag = "rail_pro_calculator_tab"
        ),
        bottomNavTabs[2]
    )

    val isDrawerEngaged = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    val drawerBackdropBlur by animateDpAsState(
        targetValue = if (isDrawerEngaged) 11.dp else 0.dp,
        animationSpec = FluidMotion.gentleSpring(),
        label = "drawer_backdrop_blur"
    )
    val drawerBackdropScale by animateFloatAsState(
        targetValue = if (isDrawerEngaged) 0.985f else 1f,
        animationSpec = FluidMotion.gentleSpring(),
        label = "drawer_backdrop_scale"
    )

    // Root uses RTL so ModalNavigationDrawer opens natively from the right edge (3-line button on top-right)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = if (isDarkTheme) 0.30f else 0.16f),
            drawerContent = {
                AppNavigationDrawerSheet(
                    storeName = uiState.preferences.storeName,
                    storeLogoPath = uiState.preferences.storeLogoPath,
                    themeMode = uiState.preferences.themeMode,
                    accentColor = uiState.preferences.accentColor,
                    lowStockCount = lowStockCount,
                    customerCount = uiState.customers.size,
                    supplierCount = supplierDirectoryCount,
                    purchaseInvoiceCount = uiState.purchaseInvoices.size,
                    fundingCount = uiState.fundingRecords.size,
                    expensesCount = uiState.storeExpenses.size,
                    usePersianDigits = uiState.preferences.usePersianDigits,
                    isWarehouseSelected = currentTab == AppTab.WAREHOUSE,
                    isPurchaseInvoicesSelected = currentTab == AppTab.PURCHASE_INVOICES,
                    isCustomersSelected = currentTab == AppTab.CUSTOMERS,
                    isSuppliersSelected = currentTab == AppTab.SUPPLIERS,
                    isFundingSelected = currentTab == AppTab.FUNDING,
                    isExpensesSelected = currentTab == AppTab.EXPENSES,
                    isCalculatorSelected = currentTab == AppTab.PRO_CALCULATOR,
                    onSelectWarehouse = {
                        currentTab = AppTab.WAREHOUSE
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectPurchaseInvoices = {
                        currentTab = AppTab.PURCHASE_INVOICES
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectCustomers = {
                        currentTab = AppTab.CUSTOMERS
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectSuppliers = {
                        currentTab = AppTab.SUPPLIERS
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectFunding = {
                        currentTab = AppTab.FUNDING
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectExpenses = {
                        currentTab = AppTab.EXPENSES
                        coroutineScope.launch { drawerState.close() }
                    },
                    onSelectCalculator = {
                        currentTab = AppTab.PRO_CALCULATOR
                        coroutineScope.launch { drawerState.close() }
                    },
                    onOpenSettings = {
                        coroutineScope.launch {
                            drawerState.close()
                            showSettingsSheet = true
                        }
                    },
                    onOpenStoreProfile = {
                        coroutineScope.launch {
                            drawerState.close()
                            showStoreProfileSheet = true
                        }
                    }
                )
            }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .frostedBackdropBlur(drawerBackdropBlur)
                    .graphicsLayer {
                        scaleX = drawerBackdropScale
                        scaleY = drawerBackdropScale
                    }
            ) {
                val isExpanded = maxWidth >= 720.dp

                AtmosphericCanvasBackdrop(modifier = Modifier.fillMaxSize())

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (isExpanded) 12.dp else 90.dp)
                        )
                    },
                    topBar = {
                        FloatingGlassHeaderCapsule(
                            currentTab = currentTab,
                            storeName = uiState.preferences.storeName,
                            storeLogoPath = uiState.preferences.storeLogoPath,
                            todayDisplay = todayDisplay,
                            hasAlert = hasLowStockAlert,
                            onOpenMenu = { coroutineScope.launch { drawerState.open() } },
                            onOpenStoreProfile = { showStoreProfileSheet = true },
                            onOpenSettings = { showSettingsSheet = true }
                        )
                    }
                ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = innerPadding.calculateTopPadding())
                            ) {
                                if (isExpanded) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        railNavTabs.forEach { spec ->
                                            NavigationRailItem(
                                                selected = currentTab == spec.tab,
                                                onClick = { currentTab = spec.tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (currentTab == spec.tab) spec.selectedIcon else spec.unselectedIcon,
                                                        contentDescription = stringResource(spec.labelRes)
                                                    )
                                                },
                                                label = { Text(stringResource(spec.labelRes)) },
                                                modifier = Modifier.testTag(spec.railTestTag)
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        NavigationRailItem(
                                            selected = false,
                                            onClick = { showSettingsSheet = true },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Settings,
                                                    contentDescription = stringResource(R.string.settings_title)
                                                )
                                            },
                                            label = { Text(stringResource(R.string.settings_title)) },
                                            modifier = Modifier.testTag("rail_settings_tab")
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    AnimatedContent(
                                        targetState = currentTab,
                                        transitionSpec = {
                                            (fadeIn(
                                                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                                            ) + scaleIn(
                                                initialScale = 0.978f,
                                                animationSpec = FluidMotion.gentleSpring()
                                            )).togetherWith(
                                                fadeOut(
                                                    animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
                                                ) + scaleOut(
                                                    targetScale = 0.992f,
                                                    animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
                                                )
                                            )
                                        },
                                        label = "page_fade_transition"
                                    ) { activeTab ->
                                        when (activeTab) {
                                        AppTab.DASHBOARD -> DashboardScreen(
                                            report = uiState.dashboardReport,
                                            warehouseItems = uiState.warehouseItems,
                                            customers = uiState.customers,
                                            sales = uiState.sales,
                                            purchaseInvoices = uiState.purchaseInvoices,
                                            defaultCurrency = uiState.preferences.currency,
                                            storeName = uiState.preferences.storeName,
                                            todayDisplay = todayDisplay,
                                            lowStockThreshold = uiState.preferences.lowStockThreshold,
                                            usePersianDigits = uiState.preferences.usePersianDigits,
                                            onOpenMenu = { coroutineScope.launch { drawerState.open() } },
                                            onOpenSettings = { showSettingsSheet = true },
                                            onSelectPeriod = viewModel::onSelectDashboardPeriod,
                                            onApplyCustomRange = viewModel::onSetCustomDateRange,
                                            onSetSupplierSettled = { id, settled ->
                                                viewModel.onSetSupplierSettled(id, settled)
                                                if (settled) showFeedback(supplierSettledMsg)
                                            },
                                            onNavigateToWarehouse = { currentTab = AppTab.WAREHOUSE },
                                            onNavigateToCustomers = { currentTab = AppTab.CUSTOMERS }
                                        )

                                AppTab.POS -> PosScreen(
                                    warehouseItems = uiState.warehouseItems,
                                    customers = uiState.customers,
                                    enabledGateways = uiState.preferences.enabledPaymentGateways,
                                    cartItems = uiState.cartItems,
                                    currency = uiState.preferences.currency,
                                    installmentEnabled = uiState.preferences.installmentEnabled,
                                    installmentRatePercent = uiState.preferences.installmentRatePercent,
                                    lowStockThreshold = uiState.preferences.lowStockThreshold,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    roundingEnabled = uiState.preferences.roundingEnabled,
                                    roundingMultiple = uiState.preferences.roundingMultiple,
                                    gridColumns = uiState.preferences.posGridColumns,
                                    lastCompletedInvoice = uiState.lastCompletedInvoice,
                                    onAddToCart = { item -> handleAddToCart(item) },
                                    onDecrementCartItem = viewModel::onDecrementCartItem,
                                    onClearCart = viewModel::onClearCart,
                                    onCheckoutCart = { customer, saleType, months, discMode, discText, payMethod, selectedGateway, cashText, nonCashText, asDebt, note ->
                                        val ok = viewModel.onCheckoutCart(
                                            customer = customer,
                                            saleType = saleType,
                                            installmentMonths = months,
                                            discountMode = discMode,
                                            discountText = discText,
                                            paymentMethod = payMethod,
                                            selectedGateway = selectedGateway,
                                            cashPaidText = cashText,
                                            nonCashPaidText = nonCashText,
                                            recordNonCashAsDebt = asDebt,
                                            invoiceNote = note
                                        )
                                        if (ok) showFeedback(recordedTxMsg)
                                        ok
                                    },
                                    onExportInvoicePdf = ::exportInvoicePdf,
                                    onDismissCompletedInvoice = viewModel::onDismissCompletedInvoice,
                                    onNavigateToWarehouse = { currentTab = AppTab.WAREHOUSE }
                                )

                                AppTab.WAREHOUSE -> WarehouseScreen(
                                    items = uiState.warehouseItems,
                                    suppliers = uiState.suppliers,
                                    customCategories = uiState.preferences.customCategories,
                                    currency = uiState.preferences.currency,
                                    installmentEnabled = uiState.preferences.installmentEnabled,
                                    installmentRatePercent = uiState.preferences.installmentRatePercent,
                                    lowStockThreshold = uiState.preferences.lowStockThreshold,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    roundingEnabled = uiState.preferences.roundingEnabled,
                                    roundingMultiple = uiState.preferences.roundingMultiple,
                                    onAddCategory = viewModel::onAddCustomCategory,
                                    onQuickAddSupplier = { supName, supPhone ->
                                        viewModel.onSaveSupplier(
                                            name = supName,
                                            phone = supPhone,
                                            address = "",
                                            note = ""
                                        )
                                    },
                                    onSaveItemWithPricing = { id, name, productCode, category, supplier, date, price, freightPct, margin, mode, stock, note, isDirectCash, directCashText, isManualInst, manualInstText ->
                                        val saved = viewModel.onSaveWarehouseItemWithPricing(
                                            id = id,
                                            name = name,
                                            productCode = productCode,
                                            category = category,
                                            supplierName = supplier,
                                            purchaseDate = date,
                                            purchasePriceText = price,
                                            freightPercentText = freightPct,
                                            marginText = margin,
                                            marginMode = mode,
                                            stockText = stock,
                                            note = note,
                                            isDirectCashPrice = isDirectCash,
                                            directCashPriceText = directCashText,
                                            isManualInstallmentPrice = isManualInst,
                                            manualInstallmentPriceText = manualInstText
                                        )
                                        if (saved) showFeedback(savedWarehouseMsg)
                                        saved
                                    },
                                    onSetSupplierSettled = { id, settled ->
                                        viewModel.onSetSupplierSettled(id, settled)
                                        if (settled) showFeedback(supplierSettledMsg)
                                    },
                                    onQuickAdjustStock = viewModel::onQuickAdjustStock,
                                    onDeleteItem = { id ->
                                        viewModel.onDeleteWarehouseItem(id)
                                        showFeedback(deletedMsg)
                                    },
                                    onAddToCartAndGoPos = { item ->
                                        handleAddToCart(item, navigateToPosOnSuccess = true)
                                    }
                                )

                                AppTab.PURCHASE_INVOICES -> PurchaseInvoicesScreen(
                                    invoices = uiState.purchaseInvoices,
                                    warehouseItems = uiState.warehouseItems,
                                    suppliers = uiState.suppliers,
                                    currency = uiState.preferences.currency,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    onRecordPurchaseInvoice = { selectedSupplier, supplierNameText, purchaseDate, paymentType, durationText, dueDate, note, lines, updatePrices ->
                                        val ok = viewModel.onRecordPurchaseInvoice(
                                            selectedSupplier = selectedSupplier,
                                            supplierNameText = supplierNameText,
                                            purchaseDate = purchaseDate,
                                            paymentType = paymentType,
                                            creditDurationDaysText = durationText,
                                            dueDate = dueDate,
                                            note = note,
                                            lines = lines,
                                            updateExistingPurchasePrices = updatePrices
                                        )
                                        if (ok) showFeedback(purchaseInvoiceSavedMsg)
                                        ok
                                    },
                                    onSetSettled = { id, settled ->
                                        viewModel.onSetPurchaseInvoiceSettled(id, settled)
                                        if (settled) showFeedback(purchaseInvoiceSettledMsg)
                                    },
                                    onDeleteInvoice = { invoice ->
                                        viewModel.onDeletePurchaseInvoice(invoice, rollbackStock = true)
                                        showFeedback(purchaseInvoiceDeletedMsg)
                                    }
                                )

                                AppTab.CUSTOMERS -> CustomersScreen(
                                    customers = uiState.customers,
                                    sales = uiState.sales,
                                    defaultCurrency = uiState.preferences.currency,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    onSaveCustomer = { id, name, phone, address, note, isVip ->
                                        val ok = viewModel.onSaveCustomer(id, name, phone, address, note, isVip)
                                        if (ok) showFeedback(savedCustomerMsg)
                                        ok
                                    },
                                    onToggleCustomerVip = viewModel::onToggleCustomerVip,
                                    onRecordDebtPayment = { custId, amountText ->
                                        val ok = viewModel.onRecordCustomerDebtPayment(custId, amountText)
                                        if (ok) showFeedback(debtPaidMsg)
                                        ok
                                    },
                                    onDeleteCustomer = { id ->
                                        viewModel.onDeleteCustomer(id)
                                        showFeedback(deletedMsg)
                                    },
                                    onExportInvoicePdf = ::exportInvoicePdf
                                )

                                AppTab.SUPPLIERS -> SuppliersScreen(
                                    suppliers = uiState.suppliers,
                                    purchaseInvoices = uiState.purchaseInvoices,
                                    warehouseItems = uiState.warehouseItems,
                                    defaultCurrency = uiState.preferences.currency,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    onSaveSupplier = { id, name, phone, address, note, previousName ->
                                        val ok = viewModel.onSaveSupplier(id, name, phone, address, note, previousName)
                                        if (ok) showFeedback(savedSupplierMsg)
                                        ok
                                    },
                                    onRecordSupplierDebtPayment = { supplierId, amountText ->
                                        val ok = viewModel.onRecordSupplierDebtPayment(supplierId, amountText)
                                        if (ok) showFeedback(supplierPaymentRecordedMsg)
                                        ok
                                    },
                                    onSetPurchaseInvoiceSettled = { invoiceId, settled ->
                                        viewModel.onSetPurchaseInvoiceSettled(invoiceId, settled)
                                        if (settled) showFeedback(purchaseInvoiceSettledMsg)
                                    },
                                    onSetWarehouseSupplierSettled = { itemId, settled ->
                                        viewModel.onSetSupplierSettled(itemId, settled)
                                        if (settled) showFeedback(supplierSettledMsg)
                                    },
                                    onDeleteSupplier = { id, supplierName ->
                                        viewModel.onDeleteSupplier(id, supplierName)
                                        showFeedback(deletedMsg)
                                    }
                                )

                                AppTab.FUNDING -> FundingScreen(
                                    records = uiState.fundingRecords,
                                    defaultCurrency = uiState.preferences.currency,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    onSaveFunding = { id, title, sourceType, principalText, monthsText, interestRateText, paidInstallmentsText, receivedDate, note ->
                                        val ok = viewModel.onSaveFundingRecord(
                                            id = id,
                                            title = title,
                                            sourceType = sourceType,
                                            principalText = principalText,
                                            monthsText = monthsText,
                                            interestRateText = interestRateText,
                                            paidInstallmentsText = paidInstallmentsText,
                                            receivedDate = receivedDate,
                                            note = note
                                        )
                                        if (ok) showFeedback(fundingSavedMsg)
                                        ok
                                    },
                                    onPayInstallment = { id ->
                                        viewModel.onPayFundingInstallment(id)
                                        showFeedback(fundingInstallmentPaidMsg)
                                    },
                                    onDeleteFunding = { id ->
                                        viewModel.onDeleteFundingRecord(id)
                                        showFeedback(fundingDeletedMsg)
                                    }
                                )

                                AppTab.EXPENSES -> StoreExpensesScreen(
                                    expenses = uiState.storeExpenses,
                                    paymentGateways = uiState.preferences.enabledPaymentGateways,
                                    defaultCurrency = uiState.preferences.currency,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    onSaveExpense = { id, title, category, amountText, expenseDate, paymentGatewayName, note ->
                                        val ok = viewModel.onSaveStoreExpense(
                                            id = id,
                                            title = title,
                                            category = category,
                                            amountText = amountText,
                                            expenseDate = expenseDate,
                                            paymentGatewayName = paymentGatewayName,
                                            note = note
                                        )
                                        if (ok) showFeedback(expenseSavedMsg)
                                        ok
                                    },
                                    onDeleteExpense = { id ->
                                        viewModel.onDeleteStoreExpense(id)
                                        showFeedback(expenseDeletedMsg)
                                    }
                                )

                                AppTab.PRO_CALCULATOR -> ProPricingCalculatorScreen(
                                    currency = uiState.preferences.currency,
                                    defaultInstallmentRatePercent = uiState.preferences.installmentRatePercent,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    defaultRoundingEnabled = uiState.preferences.roundingEnabled,
                                    defaultRoundingMultiple = uiState.preferences.roundingMultiple,
                                    onShareQuote = ::shareText
                                )

                                AppTab.TRANSACTIONS -> TransactionsScreen(
                                    sales = uiState.sales,
                                    paymentGateways = uiState.preferences.paymentGateways,
                                    usePersianDigits = uiState.preferences.usePersianDigits,
                                    onExportInvoicePdf = { group ->
                                        val linkedCust = uiState.customers.firstOrNull { it.id == group.customerId }
                                        val pdfData = PricingEngine.buildInvoicePdfData(group.items, linkedCust)
                                        exportInvoicePdf(pdfData)
                                    },
                                    onShareInvoice = { group ->
                                        val itemCur = context.getString(group.currency.labelRes)
                                        val allowDec = group.currency == CurrencyUnit.USD
                                        val useFa = uiState.preferences.usePersianDigits
                                        val totalStr = PricingEngine.formatMoney(group.totalSalePrice, useFa, allowDec)
                                        val txNum = if (useFa) PricingEngine.toPersianDigits(group.transactionNumber) else group.transactionNumber
                                        val dateStr = JalaliCalendar.formatDateForDisplay(group.saleDate, useFa)
                                        val timeStr = JalaliCalendar.formatTimeForDisplay(group.saleTime, useFa)
                                        val msg = buildString {
                                            appendLine("🧾 رسید فاکتور — شماره تراکنش $txNum")
                                            appendLine("📅 تاریخ و ساعت: $dateStr • $timeStr")
                                            if (group.customerName.isNotBlank()) {
                                                appendLine("👤 مشتری: ${group.customerName}")
                                            }
                                            appendLine("📦 اقلام فاکتور:")
                                            group.items.forEach { item ->
                                                val qty = PricingEngine.formatCount(item.quantity, useFa)
                                                val lineTotal = PricingEngine.formatMoney(item.totalSalePrice, useFa, allowDec)
                                                appendLine("  • ${item.productName.ifBlank { "کالا" }} ($qty عدد): $lineTotal $itemCur")
                                            }
                                            if (group.paymentGatewayName.isNotBlank()) {
                                                appendLine("💳 درگاه پرداخت: ${group.paymentGatewayName}")
                                            }
                                            if (group.totalDiscount > 0.0) {
                                                appendLine("🏷️ تخفیف: ${PricingEngine.formatMoney(group.totalDiscount, useFa, allowDec)} $itemCur")
                                            }
                                            if (group.totalGatewayFee > 0.0) {
                                                appendLine("🔻 کارمزد درگاه: -${PricingEngine.formatMoney(group.totalGatewayFee, useFa, allowDec)} $itemCur")
                                            }
                                            appendLine("💰 مبلغ نهایی: $totalStr $itemCur")
                                        }.trimEnd()
                                        shareText(msg)
                                    },
                                    onDeleteInvoice = { group ->
                                        viewModel.onDeleteInvoiceSales(group.items, restoreStock = true)
                                        val hasWarehouseItem = group.items.any { it.warehouseItemId != null }
                                        showFeedback(if (hasWarehouseItem) txDeletedRestoredMsg else deletedMsg)
                                    }
                                )
                                    }
                                }
                            }
                        }

                            if (!isExpanded) {
                                FloatingGlassBottomNavBar(
                                    tabs = bottomNavTabs,
                                    currentTab = currentTab,
                                    onSelectTab = { currentTab = it },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }

            if (showStoreProfileSheet) {
                StoreProfileSheet(
                    stores = uiState.preferences.stores,
                    activeStore = uiState.preferences.activeStore,
                    onDismiss = { showStoreProfileSheet = false },
                    onSelectStore = { storeId ->
                        viewModel.onSelectStore(storeId)
                        showFeedback(storeSwitchedMsg)
                    },
                    onSaveActiveStore = { name, phone, address, website, socialLinks ->
                        viewModel.onSaveStoreProfile(name, phone, address, website, socialLinks)
                        showFeedback(storeSavedMsg)
                    },
                    onUpdateActiveStoreLogo = { path ->
                        viewModel.onUpdateStoreLogoPath(path)
                        showFeedback(storeSavedMsg)
                    },
                    onAddNewStore = { name, phone, address, logoPath, website, socialLinks ->
                        val ok = viewModel.onAddNewStore(name, phone, address, logoPath, website, socialLinks)
                        if (ok) showFeedback(storeAddedMsg)
                        ok
                    },
                    onDeleteStore = { storeId ->
                        viewModel.onDeleteStore(storeId)
                        showFeedback(deletedMsg)
                    }
                )
            }

            if (showSettingsSheet) {
                key(uiState.cloudSync.firebaseUid) {
                    SettingsBottomSheet(
                        preferences = uiState.preferences,
                        cloudSync = uiState.cloudSync,
                        onDismiss = { showSettingsSheet = false },
                        onSignInGoogle = { startGoogleSignIn() },
                        onSignOutGoogle = { signOutGoogle() },
                        onSyncFirestoreNow = {
                            viewModel.onSyncNowToFirestore { res ->
                                res.onSuccess {
                                    viewModel.onCloudStatusMessage(firestoreSyncSuccessMsg, isError = false)
                                    showFeedback(firestoreSyncSuccessMsg)
                                }.onFailure { err ->
                                    val msg = context.getString(
                                        R.string.snackbar_cloud_error_format,
                                        friendlyFirestoreMessage(err)
                                    )
                                    viewModel.onCloudStatusMessage(msg, isError = true)
                                    showFeedback(msg)
                                }
                            }
                        },
                        onRestoreFromFirestore = {
                            viewModel.onRestoreFromFirestore { res ->
                                res.onSuccess { restored ->
                                    if (restored) {
                                        viewModel.onCloudStatusMessage(firestoreRestoreSuccessMsg, isError = false)
                                        showFeedback(firestoreRestoreSuccessMsg)
                                    } else {
                                        viewModel.onCloudStatusMessage(firestoreEmptyMsg, isError = true)
                                        showFeedback(firestoreEmptyMsg)
                                    }
                                }.onFailure { err ->
                                    val msg = context.getString(
                                        R.string.snackbar_cloud_error_format,
                                        friendlyFirestoreMessage(err)
                                    )
                                    viewModel.onCloudStatusMessage(msg, isError = true)
                                    showFeedback(msg)
                                }
                            }
                        },
                        onBackupToDrive = {
                            requestDriveTokenAndRun(
                                action = PendingDriveAction.BACKUP,
                                includeProfileScopes = false
                            )
                        },
                        onRestoreFromDrive = {
                            requestDriveTokenAndRun(
                                action = PendingDriveAction.RESTORE,
                                includeProfileScopes = false
                            )
                        },
                    onThemeModeChange = viewModel::onThemeModeChange,
                    onAccentColorChange = viewModel::onAccentColorChange,
                    onPosGridColumnsChange = viewModel::onPosGridColumnsChange,
                    onLowStockThresholdChange = viewModel::onLowStockThresholdChange,
                    onToggleInstallmentEnabled = viewModel::onToggleInstallmentEnabled,
                    onCurrencyChange = viewModel::onCurrencyChange,
                    onInstallmentRateChange = viewModel::onInstallmentRateChange,
                    onResetInstallmentRate = viewModel::onResetInstallmentRate,
                    onTogglePersianDigits = viewModel::onTogglePersianDigits,
                    onRoundingConfigChange = viewModel::onRoundingConfigChange,
                    onSaveStoreProfile = { name, phone, address, website, socialLinks ->
                        viewModel.onSaveStoreProfile(name, phone, address, website, socialLinks)
                        showFeedback(storeSavedMsg)
                    },
                    onUpdateStoreLogoPath = { path ->
                        viewModel.onUpdateStoreLogoPath(path)
                        showFeedback(storeSavedMsg)
                    },
                    onTogglePaymentGateway = viewModel::onTogglePaymentGateway,
                    onUpdatePaymentGatewayFee = { id, fee ->
                        viewModel.onUpdatePaymentGatewayFee(id, fee)
                        showFeedback(gatewayFeeSavedMsg)
                    },
                    onAddCustomPaymentGateway = { name, fee ->
                        val ok = viewModel.onAddCustomPaymentGateway(name, fee)
                        if (ok) showFeedback(gatewayAddedMsg)
                        ok
                    },
                    onDeleteCustomPaymentGateway = { id ->
                        viewModel.onDeleteCustomPaymentGateway(id)
                        showFeedback(deletedMsg)
                    }
                    )
                }
            }
            }
        }
    }
}

/**
 * Mockup-inspired Frosted Glass Top Header Bar:
 * - Start (RTL Right): Circular frosted glass menu button + red stock alert dot
 * - Center: Soft frosted pill capsule with Store Name + Shamsi Date / Screen Title
 * - End (RTL Left): Circular Settings button + Circular Store Profile Avatar
 */
@Composable
private fun FloatingGlassHeaderCapsule(
    currentTab: AppTab,
    storeName: String,
    storeLogoPath: String,
    todayDisplay: String,
    hasAlert: Boolean,
    onOpenMenu: () -> Unit,
    onOpenStoreProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val brandLabel = storeName.trim().ifBlank { stringResource(R.string.app_name) }
    val screenTitle = when (currentTab) {
        AppTab.DASHBOARD -> brandLabel
        AppTab.POS -> stringResource(R.string.nav_pos)
        AppTab.WAREHOUSE -> stringResource(R.string.nav_warehouse)
        AppTab.PURCHASE_INVOICES -> stringResource(R.string.nav_purchase_invoices)
        AppTab.CUSTOMERS -> stringResource(R.string.nav_customers)
        AppTab.SUPPLIERS -> stringResource(R.string.nav_suppliers)
        AppTab.FUNDING -> stringResource(R.string.nav_funding)
        AppTab.EXPENSES -> stringResource(R.string.nav_expenses)
        AppTab.PRO_CALCULATOR -> stringResource(R.string.nav_pro_calculator)
        AppTab.TRANSACTIONS -> stringResource(R.string.nav_transactions)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .testTag("floating_glass_header_capsule"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // RTL Start: Circular frosted glass menu trigger
            val menuInteraction = remember { MutableInteractionSource() }
            Box {
                Surface(
                    shape = CircleShape,
                    color = if (hero.isAmoled) {
                        MaterialTheme.colorScheme.surfaceContainer
                    } else if (hero.isDark) {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    },
                    border = BorderStroke(1.dp, hero.glassBorder),
                    shadowElevation = if (hero.isAmoled) 0.dp else 6.dp,
                    modifier = Modifier
                        .fluidPressScale(menuInteraction, pressedScale = 0.92f)
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = menuInteraction,
                            indication = ripple(bounded = true),
                            onClick = onOpenMenu
                        )
                        .minimumInteractiveComponentSize()
                        .testTag("nav_menu_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MinimalMenuGlyph(tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                if (hasAlert) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 2.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
            }

            // Center: Wide frosted glass pill capsule (Title + Subtitle)
            FrostedGlassCapsule(
                shape = RoundedCornerShape(50),
                glassAlpha = 0.82f,
                shadowElevation = 8.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_header_center_pill")
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 })
                            .togetherWith(
                                fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(tween(140, easing = FastOutSlowInEasing)) { -it / 4 }
                            )
                    },
                    label = "header_title_crossfade"
                ) { tab ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = if (tab == AppTab.DASHBOARD) brandLabel else screenTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (tab == AppTab.DASHBOARD) todayDisplay else brandLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // RTL End: Circular Settings + Circular Store Avatar (like Screen 1's top-right cluster)
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularGlassIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    onClick = onOpenSettings,
                    size = 40.dp,
                    modifier = Modifier.testTag("settings_button")
                )
                StoreAvatarCircle(
                    storeName = storeName,
                    logoPath = storeLogoPath,
                    onClick = onOpenStoreProfile,
                    onGradientBackground = false,
                    size = 40.dp
                )
            }
        }
    }
}

/**
 * Signature Mockup Floating Glass Pill Bottom Dock:
 * Centered frosted capsule (`RoundedCornerShape(50)`) housing 4 circular icon buttons
 * with obsidian active circle and warm-peach center POS circle.
 */
@Composable
private fun FloatingGlassBottomNavBar(
    tabs: List<NavTabSpec>,
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        FrostedGlassCapsule(
            shape = RoundedCornerShape(50),
            glassAlpha = 0.90f,
            shadowElevation = 16.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .widthIn(min = 256.dp, max = 330.dp)
                .testTag("floating_glass_bottom_nav")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { spec ->
                    GlassCapsuleNavItem(
                        spec = spec,
                        selected = currentTab == spec.tab,
                        isHighlightPeachAction = spec.tab == AppTab.POS,
                        onClick = { onSelectTab(spec.tab) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassCapsuleNavItem(
    spec: NavTabSpec,
    selected: Boolean,
    isHighlightPeachAction: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val interactionSource = remember { MutableInteractionSource() }

    val circleBg by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            isHighlightPeachAction -> hero.dockPeachCircle
            else -> Color.Transparent
        },
        animationSpec = FluidMotion.colorSpring(),
        label = "glass_nav_circle_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onPrimary
            isHighlightPeachAction -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = FluidMotion.colorSpring(),
        label = "glass_nav_circle_fg"
    )

    Surface(
        shape = CircleShape,
        color = circleBg,
        shadowElevation = if (selected && !hero.isAmoled) 6.dp else 0.dp,
        modifier = modifier
            .fluidPressScale(interactionSource, pressedScale = 0.92f)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
            .testTag(spec.testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                contentDescription = stringResource(spec.labelRes),
                tint = contentColor,
                modifier = Modifier.size(if (isHighlightPeachAction) 24.dp else 21.dp)
            )
        }
    }
}

