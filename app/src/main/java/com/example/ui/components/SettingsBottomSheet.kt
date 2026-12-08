package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PricingEngine
import com.example.model.AccentColor
import com.example.model.CloudSyncState
import com.example.model.CurrencyUnit
import com.example.model.PricingInput
import com.example.model.SocialPlatform
import com.example.model.StoreSocialLink
import com.example.model.ThemeMode
import com.example.model.UserPreferences
import com.example.ui.theme.AmoledPureBlack
import com.example.ui.theme.AmoledSurfaceContainer
import com.example.ui.theme.FintechDarkBackground
import com.example.ui.theme.FintechDarkSurface
import com.example.ui.theme.FintechLightBackground
import com.example.ui.theme.FintechLightSurface
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.toSpec
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private enum class SettingsSection {
    CLOUD,
    STORE_PROFILE,
    APPEARANCE,
    PAYMENT_GATEWAYS,
    SALES_AND_STOCK,
    CURRENCY_AND_DIGITS
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    preferences: UserPreferences,
    cloudSync: CloudSyncState,
    onDismiss: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onSyncFirestoreNow: () -> Unit = {},
    onRestoreFromFirestore: () -> Unit = {},
    onBackupToDrive: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onPosGridColumnsChange: (Int) -> Unit,
    onLowStockThresholdChange: (Int) -> Unit,
    onToggleInstallmentEnabled: (Boolean) -> Unit,
    onCurrencyChange: (CurrencyUnit) -> Unit,
    onInstallmentRateChange: (Double) -> Unit,
    onResetInstallmentRate: () -> Unit,
    onTogglePersianDigits: (Boolean) -> Unit,
    onRoundingConfigChange: (Boolean, Long) -> Unit = { _, _ -> },
    onSaveStoreProfile: (
        name: String,
        phone: String,
        address: String,
        website: String,
        socialLinks: List<StoreSocialLink>
    ) -> Unit,
    onUpdateStoreLogoPath: (String) -> Unit,
    onTogglePaymentGateway: (id: String, enabled: Boolean) -> Unit,
    onUpdatePaymentGatewayFee: (id: String, feePercent: Double) -> Unit,
    onAddCustomPaymentGateway: (name: String, feePercent: Double) -> Boolean,
    onDeleteCustomPaymentGateway: (id: String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Compact accordion state: all collapsed by default so Settings is clean and uncluttered
    var expandedSection by remember { mutableStateOf<SettingsSection?>(null) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showFirestoreRestoreConfirmDialog by remember { mutableStateOf(false) }

    var rateText by remember(preferences.installmentRatePercent) {
        mutableStateOf(
            PricingEngine.formatPercent(preferences.installmentRatePercent, usePersianDigits = false)
        )
    }
    var storeNameText by remember(preferences.storeName) { mutableStateOf(preferences.storeName) }
    var storePhoneText by remember(preferences.storePhone) { mutableStateOf(preferences.storePhone) }
    var storeAddressText by remember(preferences.storeAddress) { mutableStateOf(preferences.storeAddress) }
    var storeWebsiteText by remember(preferences.storeWebsite) { mutableStateOf(preferences.storeWebsite) }
    var storeSocialLinks by remember(preferences.storeSocialLinks) { mutableStateOf(preferences.storeSocialLinks) }
    var selectedSocialPlatform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var socialDropdownExpanded by remember { mutableStateOf(false) }
    var socialHandleText by remember { mutableStateOf("") }
    var storeProfileSavedVisible by remember { mutableStateOf(false) }

    LaunchedEffect(storeProfileSavedVisible) {
        if (storeProfileSavedVisible) {
            delay(3500L)
            storeProfileSavedVisible = false
        }
    }

    val logoBitmap = remember(preferences.storeLogoPath) {
        if (preferences.storeLogoPath.isNotBlank()) {
            val file = File(preferences.storeLogoPath)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else null
        } else null
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = savePickedStoreLogo(context, uri, preferences.storeLogoPath)
            if (savedPath != null) {
                onUpdateStoreLogoPath(savedPath)
            }
        }
    }

    val presetRates = remember { listOf(12.0, 15.0, 17.0, 20.0, 25.0) }
    val presetStockThresholds = remember { listOf(3, 5, 10, 15, 20) }
    val activeAccentSpec = preferences.accentColor.toSpec()

    val cloudSubtitle = if (preferences.isGoogleSignedIn) {
        stringResource(R.string.settings_section_cloud_connected_format, preferences.googleAccountEmail)
    } else {
        stringResource(R.string.settings_section_cloud_disconnected)
    }
    val storeSubtitle = preferences.storeName.trim().ifBlank {
        stringResource(R.string.settings_section_store_unset)
    }
    val posColumnsLabel = stringResource(
        R.string.settings_pos_column_option_format,
        PricingEngine.formatCount(preferences.posGridColumns.coerceIn(1, 3), preferences.usePersianDigits)
    )
    val appearanceSubtitle = "${stringResource(preferences.themeMode.labelRes)} • ${stringResource(preferences.accentColor.labelRes)} • $posColumnsLabel"
    val salesStockSubtitle = if (preferences.installmentEnabled) {
        stringResource(
            R.string.settings_section_sales_summary_on_format,
            PricingEngine.formatPercent(preferences.installmentRatePercent, preferences.usePersianDigits),
            PricingEngine.formatCount(preferences.lowStockThreshold, preferences.usePersianDigits)
        )
    } else {
        stringResource(
            R.string.settings_section_sales_summary_off_format,
            PricingEngine.formatCount(preferences.lowStockThreshold, preferences.usePersianDigits)
        )
    }
    val roundingSummary = if (preferences.roundingEnabled) {
        val stepStr = PricingEngine.formatMoney(
            preferences.roundingMultiple.toDouble(),
            preferences.usePersianDigits,
            allowDecimals = false
        )
        " • ${stringResource(R.string.settings_rounding_summary_format, stepStr, stringResource(preferences.currency.labelRes))}"
    } else ""
    val currencyDigitsSubtitle = "${stringResource(preferences.currency.labelRes)} • ${
        stringResource(
            if (preferences.usePersianDigits) R.string.settings_digits_persian
            else R.string.settings_digits_latin
        )
    }$roundingSummary"
    val gatewaysSubtitle = stringResource(
        R.string.settings_section_gateways_summary_format,
        PricingEngine.formatCount(preferences.enabledPaymentGateways.size, preferences.usePersianDigits),
        PricingEngine.formatCount(preferences.paymentGateways.size, preferences.usePersianDigits)
    )

    fun toggleSection(section: SettingsSection) {
        expandedSection = if (expandedSection == section) null else section
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = LocalHeroGradientColors.current.sheetScrim,
        shape = RoundedCornerShape(topStart = MockupRadii.SheetTop, topEnd = MockupRadii.SheetTop),
        dragHandle = { MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            // 1. Google Account, Firebase Firestore Live Sync & Google Drive Cloud Backup
            val isAnyCloudConnected = preferences.isGoogleSignedIn || cloudSync.isFirebaseAuthenticated
            CompactAccordionSection(
                title = stringResource(R.string.settings_section_cloud_title),
                subtitle = cloudSubtitle,
                icon = Icons.Rounded.CloudDone,
                expanded = expandedSection == SettingsSection.CLOUD,
                onToggle = { toggleSection(SettingsSection.CLOUD) },
                accentBadge = isAnyCloudConnected,
                testTag = "settings_section_cloud"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!isAnyCloudConnected) {
                        Text(
                            text = stringResource(R.string.cloud_signin_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSignInGoogle,
                            enabled = !cloudSync.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_signin_button")
                        ) {
                            if (cloudSync.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.cloud_working_label))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.cloud_signin_google_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    } else {
                        // Connected Google Account Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FintechIconTile(
                                    icon = Icons.Rounded.CheckCircle,
                                    size = 40.dp,
                                    cornerRadius = 12.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = preferences.googleAccountName.ifBlank { preferences.googleAccountEmail },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (preferences.googleAccountEmail.isNotBlank()) {
                                        Text(
                                            text = preferences.googleAccountEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusPillBadge(
                                        text = stringResource(
                                            if (cloudSync.isFirebaseAuthenticated) {
                                                R.string.cloud_firestore_active_badge
                                            } else {
                                                R.string.cloud_firestore_inactive_badge
                                            }
                                        ),
                                        backgroundColor = if (cloudSync.isFirebaseAuthenticated) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        contentColor = if (cloudSync.isFirebaseAuthenticated) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = if (preferences.lastCloudBackupTime.isNotBlank()) {
                                            val formatted = if (preferences.usePersianDigits) {
                                                PricingEngine.toPersianDigits(preferences.lastCloudBackupTime)
                                            } else {
                                                preferences.lastCloudBackupTime
                                            }
                                            stringResource(R.string.cloud_last_backup_format, formatted)
                                        } else {
                                            stringResource(R.string.cloud_no_backup_yet)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (!cloudSync.isFirebaseAuthenticated) {
                            Button(
                                onClick = onSignInGoogle,
                                enabled = !cloudSync.isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("google_signin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.cloud_signin_google_button))
                            }
                        } else {
                            // Immediate Sync with Firestore Database
                            Button(
                                onClick = onSyncFirestoreNow,
                                enabled = !cloudSync.isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("firestore_sync_now_button")
                            ) {
                                if (cloudSync.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.cloud_working_label))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.cloud_firestore_sync_now_button))
                                }
                            }

                            // Pull / Restore from Firestore Database
                            OutlinedButton(
                                onClick = { showFirestoreRestoreConfirmDialog = true },
                                enabled = !cloudSync.isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("firestore_restore_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.cloud_firestore_restore_button))
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                        // Upload Backup to Google Drive
                        FilledTonalButton(
                            onClick = onBackupToDrive,
                            enabled = !cloudSync.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("drive_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.cloud_backup_now_button))
                        }

                        // Restore Backup from Google Drive
                        OutlinedButton(
                            onClick = { showRestoreConfirmDialog = true },
                            enabled = !cloudSync.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("drive_restore_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.cloud_restore_button))
                        }

                        // Sign Out Button
                        TextButton(
                            onClick = onSignOutGoogle,
                            enabled = !cloudSync.isSyncing,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("google_signout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.cloud_signout_button),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    if (!cloudSync.statusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (cloudSync.isError) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            }
                        ) {
                            Text(
                                text = cloudSync.statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (cloudSync.isError) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 2. Store Profile Settings (Name, Logo, Phone, Address -> Invoice PDF)
            CompactAccordionSection(
                title = stringResource(R.string.settings_section_store_title),
                subtitle = storeSubtitle,
                icon = Icons.Rounded.Storefront,
                expanded = expandedSection == SettingsSection.STORE_PROFILE,
                onToggle = { toggleSection(SettingsSection.STORE_PROFILE) },
                testTag = "settings_section_store"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_store_profile_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(60.dp)
                        ) {
                            if (logoBitmap != null) {
                                Image(
                                    bitmap = logoBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.settings_store_pick_logo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    logoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("store_pick_logo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (logoBitmap != null) R.string.settings_store_change_logo
                                        else R.string.settings_store_pick_logo
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            if (logoBitmap != null) {
                                TextButton(
                                    onClick = {
                                        runCatching { File(preferences.storeLogoPath).delete() }
                                        onUpdateStoreLogoPath("")
                                    },
                                    modifier = Modifier.testTag("store_remove_logo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.settings_store_remove_logo),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = storeNameText,
                        onValueChange = {
                            storeNameText = it
                            storeProfileSavedVisible = false
                        },
                        label = { Text(stringResource(R.string.settings_store_name_label)) },
                        placeholder = { Text(stringResource(R.string.settings_store_name_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_name_input")
                    )

                    OutlinedTextField(
                        value = storePhoneText,
                        onValueChange = {
                            storePhoneText = it
                            storeProfileSavedVisible = false
                        },
                        label = { Text(stringResource(R.string.settings_store_phone_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_phone_input")
                    )

                    OutlinedTextField(
                        value = storeAddressText,
                        onValueChange = {
                            storeAddressText = it
                            storeProfileSavedVisible = false
                        },
                        label = { Text(stringResource(R.string.settings_store_address_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_address_input")
                    )

                    OutlinedTextField(
                        value = storeWebsiteText,
                        onValueChange = {
                            storeWebsiteText = it
                            storeProfileSavedVisible = false
                        },
                        label = { Text(stringResource(R.string.settings_store_website_label)) },
                        placeholder = { Text(stringResource(R.string.settings_store_website_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_website_input")
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    // Social Media Links Editor (Manual add + Dropdown: اینستاگرام / تلگرام / واتساپ / بله)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("store_social_links_editor")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_store_socials_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (storeSocialLinks.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                storeSocialLinks.forEach { link ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusPillBadge(
                                                    text = stringResource(link.platform.labelRes),
                                                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = link.handle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    storeSocialLinks = storeSocialLinks.filterNot { it.id == link.id }
                                                    storeProfileSavedVisible = false
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.cd_delete_item),
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = socialDropdownExpanded,
                            onExpandedChange = { socialDropdownExpanded = !socialDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = stringResource(selectedSocialPlatform.labelRes),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.settings_store_social_platform_label)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = socialDropdownExpanded)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("social_platform_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = socialDropdownExpanded,
                                onDismissRequest = { socialDropdownExpanded = false }
                            ) {
                                SocialPlatform.entries.forEach { platform ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(platform.labelRes)) },
                                        onClick = {
                                            selectedSocialPlatform = platform
                                            socialDropdownExpanded = false
                                        },
                                        modifier = Modifier.testTag("social_platform_option_${platform.code.lowercase()}")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = socialHandleText,
                            onValueChange = { socialHandleText = it },
                            label = { Text(stringResource(R.string.settings_store_social_handle_label)) },
                            placeholder = { Text(stringResource(R.string.settings_store_social_handle_placeholder)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AlternateEmail,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_handle_input")
                        )

                        FilledTonalButton(
                            onClick = {
                                val cleanHandle = socialHandleText.trim()
                                if (cleanHandle.isNotEmpty()) {
                                    storeSocialLinks = storeSocialLinks + StoreSocialLink(
                                        id = "social_${UUID.randomUUID().toString().take(8)}",
                                        platform = selectedSocialPlatform,
                                        handle = cleanHandle
                                    )
                                    socialHandleText = ""
                                    storeProfileSavedVisible = false
                                }
                            },
                            enabled = socialHandleText.trim().isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_social_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_store_social_add_button),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val pendingHandle = socialHandleText.trim()
                            val finalSocials = if (pendingHandle.isNotEmpty()) {
                                socialHandleText = ""
                                storeSocialLinks + StoreSocialLink(
                                    id = "social_${UUID.randomUUID().toString().take(8)}",
                                    platform = selectedSocialPlatform,
                                    handle = pendingHandle
                                )
                            } else {
                                storeSocialLinks
                            }
                            storeSocialLinks = finalSocials
                            onSaveStoreProfile(
                                storeNameText,
                                storePhoneText,
                                storeAddressText,
                                storeWebsiteText,
                                finalSocials
                            )
                            storeProfileSavedVisible = true
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("store_profile_save_button")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_store_save_button),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    AnimatedVisibility(
                        visible = storeProfileSavedVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("store_profile_saved_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_store_saved_banner),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF047857)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Appearance: 3 Theme Modes (Light / Dark / Pure Black) & 9 Flat Accent Colors (3x3)
            CompactAccordionSection(
                title = stringResource(R.string.settings_section_appearance_title),
                subtitle = appearanceSubtitle,
                icon = Icons.Rounded.Palette,
                expanded = expandedSection == SettingsSection.APPEARANCE,
                onToggle = { toggleSection(SettingsSection.APPEARANCE) },
                testTag = "settings_section_appearance"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_mode_selector"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                ThemePreviewTile(
                                    mode = mode,
                                    accentPreview = activeAccentSpec.swatchColor,
                                    selected = preferences.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_mode_${mode.code.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.settings_accent_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val rows = AccentColor.entries.chunked(3)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { rowColors ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowColors.forEach { accent ->
                                        val spec = accent.toSpec()
                                        val selected = preferences.accentColor == accent
                                        val checkTint = if (accent == AccentColor.PURE_WHITE) {
                                            Color(0xFF18181B)
                                        } else {
                                            Color.White
                                        }
                                        val ringBorderColor = when {
                                            selected -> MaterialTheme.colorScheme.onSurface
                                            spec.swatchBorder != Color.Transparent -> spec.swatchBorder
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (selected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                    } else Color.Transparent
                                                )
                                                .clickable { onAccentColorChange(accent) }
                                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                                .testTag("accent_swatch_${accent.code.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(spec.swatchColor)
                                                    .border(
                                                        width = if (selected) 2.2.dp else 1.dp,
                                                        color = ringBorderColor,
                                                        shape = CircleShape
                                                    )
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = checkTint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = stringResource(accent.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // POS Grid Columns selector (1..3 columns, default 2)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.settings_pos_columns_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.settings_pos_columns_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val columnChoices = listOf(1, 2, 3)
                        val activeColumns = preferences.posGridColumns.coerceIn(1, 3)
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .testTag("pos_columns_selector")
                        ) {
                            columnChoices.forEachIndexed { idx, colCount ->
                                val colStr = PricingEngine.formatCount(colCount, preferences.usePersianDigits)
                                SegmentedButton(
                                    selected = activeColumns == colCount,
                                    onClick = { onPosGridColumnsChange(colCount) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = columnChoices.size
                                    ),
                                    modifier = Modifier.testTag("pos_columns_option_$colCount")
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_pos_column_option_format, colStr),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Installments & Low-Stock Threshold
            CompactAccordionSection(
                title = stringResource(R.string.settings_section_sales_stock_title),
                subtitle = salesStockSubtitle,
                icon = Icons.Rounded.Inventory2,
                expanded = expandedSection == SettingsSection.SALES_AND_STOCK,
                onToggle = { toggleSection(SettingsSection.SALES_AND_STOCK) },
                testTag = "settings_section_sales_stock"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Low-Stock Threshold
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_low_stock_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_low_stock_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        if (preferences.lowStockThreshold > 1) {
                                            onLowStockThresholdChange(preferences.lowStockThreshold - 1)
                                        }
                                    },
                                    enabled = preferences.lowStockThreshold > 1,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("low_stock_minus_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.cd_decrease_qty)
                                    )
                                }

                                Text(
                                    text = PricingEngine.formatCount(
                                        preferences.lowStockThreshold,
                                        preferences.usePersianDigits
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("low_stock_threshold_value")
                                )

                                FilledTonalIconButton(
                                    onClick = {
                                        if (preferences.lowStockThreshold < 500) {
                                            onLowStockThresholdChange(preferences.lowStockThreshold + 1)
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("low_stock_plus_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_increase_qty)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            presetStockThresholds.forEach { preset ->
                                val pStr = PricingEngine.formatCount(preset, preferences.usePersianDigits)
                                FilterChip(
                                    selected = preferences.lowStockThreshold == preset,
                                    onClick = { onLowStockThresholdChange(preset) },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.settings_low_stock_unit_format, pStr),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("low_stock_preset_$preset")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Installment Toggle + Rate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_installment_toggle_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_installment_toggle_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.installmentEnabled,
                            onCheckedChange = onToggleInstallmentEnabled,
                            modifier = Modifier.testTag("installment_enabled_switch")
                        )
                    }

                    AnimatedVisibility(visible = preferences.installmentEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_installment_rate_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (preferences.installmentRatePercent != PricingInput.DEFAULT_INSTALLMENT_RATE) {
                                    TextButton(
                                        onClick = {
                                            onResetInstallmentRate()
                                            rateText = "17"
                                        },
                                        modifier = Modifier.testTag("reset_rate_17_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                        Text(stringResource(R.string.action_reset_default_rate))
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                presetRates.forEach { preset ->
                                    val label = "${PricingEngine.formatPercent(preset, preferences.usePersianDigits)}٪"
                                    FilterChip(
                                        selected = preferences.installmentRatePercent == preset,
                                        onClick = {
                                            onInstallmentRateChange(preset)
                                            rateText = PricingEngine.formatPercent(preset, usePersianDigits = false)
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier.testTag("rate_preset_${preset.toInt()}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = rateText,
                                onValueChange = { raw ->
                                    val sanitized = PricingEngine.sanitizeNumericInput(
                                        raw = raw,
                                        allowDecimal = true,
                                        maxLength = 5
                                    )
                                    rateText = sanitized
                                    val parsed = PricingEngine.parseAmount(sanitized)
                                    onInstallmentRateChange(parsed)
                                },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Percent,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_installment_rate_input")
                            )
                        }
                    }
                }
            }

            // 4.5 Payment Gateways & Commission Fees
            CompactAccordionSection(
                title = stringResource(R.string.settings_section_gateways_title),
                subtitle = gatewaysSubtitle,
                icon = Icons.Rounded.CreditCard,
                expanded = expandedSection == SettingsSection.PAYMENT_GATEWAYS,
                onToggle = { toggleSection(SettingsSection.PAYMENT_GATEWAYS) },
                testTag = "settings_section_payment_gateways"
            ) {
                PaymentGatewaySettingsContent(
                    gateways = preferences.paymentGateways,
                    usePersianDigits = preferences.usePersianDigits,
                    onToggleGateway = onTogglePaymentGateway,
                    onUpdateFee = onUpdatePaymentGatewayFee,
                    onAddCustomGateway = onAddCustomPaymentGateway,
                    onDeleteCustomGateway = onDeleteCustomPaymentGateway
                )
            }

            // 5. Currency & Digits Style
            CompactAccordionSection(
                title = stringResource(R.string.settings_section_currency_digits_title),
                subtitle = currencyDigitsSubtitle,
                icon = Icons.Rounded.Payments,
                expanded = expandedSection == SettingsSection.CURRENCY_AND_DIGITS,
                onToggle = { toggleSection(SettingsSection.CURRENCY_AND_DIGITS) },
                testTag = "settings_section_currency_digits"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.settings_currency_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("currency_selector")
                        ) {
                            CurrencyUnit.entries.forEachIndexed { index, unit ->
                                SegmentedButton(
                                    selected = preferences.currency == unit,
                                    onClick = { onCurrencyChange(unit) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = CurrencyUnit.entries.size
                                    ),
                                    modifier = Modifier.testTag("currency_${unit.code.lowercase()}")
                                ) {
                                    Text(
                                        text = stringResource(unit.labelRes),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.settings_digits_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("digits_style_selector")
                        ) {
                            SegmentedButton(
                                selected = preferences.usePersianDigits,
                                onClick = { onTogglePersianDigits(true) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("digits_persian_option")
                            ) {
                                Text(stringResource(R.string.settings_digits_persian))
                            }
                            SegmentedButton(
                                selected = !preferences.usePersianDigits,
                                onClick = { onTogglePersianDigits(false) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("digits_latin_option")
                            ) {
                                Text(stringResource(R.string.settings_digits_latin))
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    var customRoundingText by remember(preferences.roundingMultiple) {
                        mutableStateOf(preferences.roundingMultiple.toString())
                    }
                    val roundingPresets = remember { listOf(1000L, 5000L, 10000L, 50000L, 100000L) }
                    val currencyUnitLabel = stringResource(preferences.currency.labelRes)

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_rounding_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_rounding_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = preferences.roundingEnabled,
                                    onCheckedChange = { checked ->
                                        onRoundingConfigChange(checked, preferences.roundingMultiple)
                                    },
                                    modifier = Modifier.testTag("settings_rounding_switch")
                                )
                            }

                            AnimatedVisibility(visible = preferences.roundingEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_rounding_step_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        roundingPresets.forEach { step ->
                                            val selected = preferences.roundingMultiple == step
                                            val stepFormatted = PricingEngine.formatMoney(
                                                step.toDouble(),
                                                preferences.usePersianDigits,
                                                allowDecimals = false
                                            )
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    customRoundingText = step.toString()
                                                    onRoundingConfigChange(true, step)
                                                },
                                                label = {
                                                    Text(
                                                        text = "$stepFormatted $currencyUnitLabel",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.testTag("settings_rounding_preset_$step")
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customRoundingText,
                                        onValueChange = { raw ->
                                            val clean = PricingEngine.sanitizeNumericInput(
                                                raw = raw,
                                                allowDecimal = false,
                                                maxLength = 9
                                            )
                                            customRoundingText = clean
                                            val parsed = clean.toLongOrNull()
                                            if (parsed != null && parsed >= 10L) {
                                                onRoundingConfigChange(true, parsed)
                                            }
                                        },
                                        placeholder = { Text(stringResource(R.string.settings_rounding_custom_placeholder)) },
                                        trailingIcon = {
                                            Text(
                                                text = currencyUnitLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(end = 10.dp)
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_rounding_custom_input")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("close_settings_button")
            ) {
                Text(
                    text = stringResource(R.string.action_close),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = { Text(stringResource(R.string.cloud_restore_confirm_title)) },
            text = { Text(stringResource(R.string.cloud_restore_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        onRestoreFromDrive()
                    },
                    modifier = Modifier.testTag("confirm_drive_restore_button")
                ) {
                    Text(stringResource(R.string.cloud_restore_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showFirestoreRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showFirestoreRestoreConfirmDialog = false },
            title = { Text(stringResource(R.string.cloud_firestore_restore_confirm_title)) },
            text = { Text(stringResource(R.string.cloud_firestore_restore_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showFirestoreRestoreConfirmDialog = false
                        onRestoreFromFirestore()
                    },
                    modifier = Modifier.testTag("confirm_firestore_restore_button")
                ) {
                    Text(stringResource(R.string.cloud_restore_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFirestoreRestoreConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun CompactAccordionSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    accentBadge: Boolean = false,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "accordion_chevron"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintechIconTile(
                    icon = icon,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = if (expanded || accentBadge) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    },
                    size = 40.dp,
                    cornerRadius = 13.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (accentBadge) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewTile(
    mode: ThemeMode,
    accentPreview: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (mode) {
        ThemeMode.LIGHT -> FintechLightBackground
        ThemeMode.DARK -> FintechDarkBackground
        ThemeMode.AMOLED_DARK -> AmoledPureBlack
    }
    val cardColor = when (mode) {
        ThemeMode.LIGHT -> FintechLightSurface
        ThemeMode.DARK -> FintechDarkSurface
        ThemeMode.AMOLED_DARK -> AmoledSurfaceContainer
    }
    val previewAccent = if (accentPreview == Color.White && mode == ThemeMode.LIGHT) {
        Color(0xFF18181B)
    } else if (accentPreview == Color(0xFF18181B) && mode != ThemeMode.LIGHT) {
        Color(0xFFF4F4F5)
    } else {
        accentPreview
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(0.75.dp, Color.Gray.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                    .padding(5.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(previewAccent)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(cardColor)
                    )
                }
            }
            Text(
                text = stringResource(mode.labelRes),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun savePickedStoreLogo(context: Context, uri: Uri, previousPath: String): String? {
    return runCatching {
        val original = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null

        val maxDim = 320
        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * ratio).toInt().coerceAtLeast(1),
                (original.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            original
        }

        val outFile = File(context.filesDir, "store_logo_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        if (scaled !== original) scaled.recycle()
        original.recycle()

        if (previousPath.isNotBlank() && previousPath != outFile.absolutePath) {
            runCatching { File(previousPath).delete() }
        }
        outFile.absolutePath
    }.getOrNull()
}
