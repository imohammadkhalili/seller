package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SocialPlatform
import com.example.model.StoreProfile
import com.example.model.StoreSocialLink
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private enum class StoreSheetMode {
    OVERVIEW,
    EDIT_ACTIVE,
    ADD_NEW
}

/**
 * Circular store profile avatar rendered next to the store name in the header.
 * Displays the store's logo if set, or a refined circular Storefront monogram.
 */
@Composable
fun StoreAvatarCircle(
    storeName: String,
    logoPath: String,
    onClick: () -> Unit,
    onGradientBackground: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val logoBitmap = remember(logoPath) { decodeLogoBitmap(logoPath) }
    val bgColor = if (onGradientBackground) {
        Color.White.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val borderColor = if (onGradientBackground) {
        Color.White.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    }
    val iconTint = if (onGradientBackground) {
        Color.White
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .size(size)
            .minimumInteractiveComponentSize()
            .testTag("header_store_profile_avatar")
    ) {
        if (logoBitmap != null) {
            Image(
                bitmap = logoBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_store_profile_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initial = storeName.trim().firstOrNull()?.toString()
            Box(contentAlignment = Alignment.Center) {
                if (!initial.isNullOrBlank()) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = iconTint
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = stringResource(R.string.cd_store_profile_avatar),
                        tint = iconTint,
                        modifier = Modifier.size(size * 0.50f)
                    )
                }
            }
        }
    }
}

/**
 * Store Profile & Multi-Store Switcher Bottom Sheet:
 * - Displays active store information (logo, name, phone, address)
 * - Lets user edit the active store
 * - Lists all saved stores for 1-tap switching
 * - Provides "+ افزودن فروشگاه جدید" to enter a brand-new store's information
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreProfileSheet(
    stores: List<StoreProfile>,
    activeStore: StoreProfile,
    onDismiss: () -> Unit,
    onSelectStore: (String) -> Unit,
    onSaveActiveStore: (
        name: String,
        phone: String,
        address: String,
        website: String,
        socialLinks: List<StoreSocialLink>
    ) -> Unit,
    onUpdateActiveStoreLogo: (String) -> Unit,
    onAddNewStore: (
        name: String,
        phone: String,
        address: String,
        logoPath: String,
        website: String,
        socialLinks: List<StoreSocialLink>
    ) -> Boolean,
    onDeleteStore: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(StoreSheetMode.OVERVIEW) }
    var storePendingDelete by remember { mutableStateOf<StoreProfile?>(null) }
    var showSavedBanner by remember { mutableStateOf(false) }

    LaunchedEffect(showSavedBanner) {
        if (showSavedBanner) {
            delay(3000L)
            showSavedBanner = false
        }
    }

    // Form fields (used for both Edit Active and Add New Store)
    var formName by remember(activeStore.id, mode) {
        mutableStateOf(if (mode == StoreSheetMode.ADD_NEW) "" else activeStore.name)
    }
    var formPhone by remember(activeStore.id, mode) {
        mutableStateOf(if (mode == StoreSheetMode.ADD_NEW) "" else activeStore.phone)
    }
    var formAddress by remember(activeStore.id, mode) {
        mutableStateOf(if (mode == StoreSheetMode.ADD_NEW) "" else activeStore.address)
    }
    var formWebsite by remember(activeStore.id, mode) {
        mutableStateOf(if (mode == StoreSheetMode.ADD_NEW) "" else activeStore.website)
    }
    var formSocials by remember(activeStore.id, mode) {
        mutableStateOf(if (mode == StoreSheetMode.ADD_NEW) emptyList() else activeStore.socialLinks)
    }
    var selectedPlatform by remember(mode) { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var socialDropdownExpanded by remember { mutableStateOf(false) }
    var newSocialHandle by remember(mode) { mutableStateOf("") }
    var newStoreLogoPath by remember(mode) { mutableStateOf("") }
    var nameError by remember(mode) { mutableStateOf(false) }

    val activeLogoPath = if (mode == StoreSheetMode.ADD_NEW) newStoreLogoPath else activeStore.logoPath
    val formLogoBitmap = remember(activeLogoPath) { decodeLogoBitmap(activeLogoPath) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = saveStoreLogoImage(context, uri)
            if (savedPath != null) {
                if (mode == StoreSheetMode.ADD_NEW) {
                    newStoreLogoPath = savedPath
                } else {
                    onUpdateActiveStoreLogo(savedPath)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = com.example.ui.theme.LocalHeroGradientColors.current.sheetScrim,
        shape = RoundedCornerShape(topStart = MockupRadii.SheetTop, topEnd = MockupRadii.SheetTop),
        dragHandle = { MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (mode) {
                StoreSheetMode.OVERVIEW -> {
                    Text(
                        text = stringResource(R.string.store_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Active Store Profile Card
                    FintechSurfaceCard(
                        cornerRadius = MockupRadii.Card,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_profile_active_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StoreAvatarCircle(
                                    storeName = activeStore.name,
                                    logoPath = activeStore.logoPath,
                                    onClick = { mode = StoreSheetMode.EDIT_ACTIVE },
                                    onGradientBackground = false,
                                    size = 56.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = activeStore.name.ifBlank { stringResource(R.string.store_profile_unnamed) },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    StatusPillBadge(
                                        text = stringResource(R.string.store_active_badge),
                                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { mode = StoreSheetMode.EDIT_ACTIVE },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("store_edit_active_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.store_edit_button),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            StoreInfoLine(
                                icon = Icons.Outlined.Phone,
                                label = stringResource(R.string.settings_store_phone_label),
                                value = activeStore.phone.ifBlank { stringResource(R.string.store_info_not_set) }
                            )
                            StoreInfoLine(
                                icon = Icons.Outlined.LocationOn,
                                label = stringResource(R.string.settings_store_address_label),
                                value = activeStore.address.ifBlank { stringResource(R.string.store_info_not_set) }
                            )
                            if (activeStore.website.isNotBlank()) {
                                StoreInfoLine(
                                    icon = Icons.Outlined.Language,
                                    label = stringResource(R.string.settings_store_website_label),
                                    value = activeStore.website
                                )
                            }
                            if (activeStore.socialLinks.isNotEmpty()) {
                                activeStore.socialLinks.forEach { link ->
                                    StoreInfoLine(
                                        icon = Icons.Rounded.AlternateEmail,
                                        label = stringResource(link.platform.labelRes),
                                        value = link.handle
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showSavedBanner,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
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

                    // Saved Stores Switcher (when 2+ stores exist)
                    if (stores.size > 1) {
                        Text(
                            text = stringResource(R.string.store_list_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stores.forEach { store ->
                                val isActive = store.id == activeStore.id
                                Surface(
                                    onClick = {
                                        if (!isActive) onSelectStore(store.id)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("store_item_${store.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StoreAvatarCircle(
                                            storeName = store.name,
                                            logoPath = store.logoPath,
                                            onClick = { if (!isActive) onSelectStore(store.id) },
                                            onGradientBackground = false,
                                            size = 38.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = store.name.ifBlank { stringResource(R.string.store_profile_unnamed) },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (store.phone.isNotBlank()) {
                                                Text(
                                                    text = store.phone,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (isActive) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            IconButton(
                                                onClick = { storePendingDelete = store },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.cd_delete_item),
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Prominent "+ افزودن فروشگاه جدید" button
                    Button(
                        onClick = {
                            nameError = false
                            mode = StoreSheetMode.ADD_NEW
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("store_add_new_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.store_add_new_button),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                StoreSheetMode.EDIT_ACTIVE, StoreSheetMode.ADD_NEW -> {
                    val isAdding = mode == StoreSheetMode.ADD_NEW
                    Text(
                        text = stringResource(
                            if (isAdding) R.string.store_add_new_title else R.string.store_edit_title
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(62.dp)
                                .clickable {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            if (formLogoBitmap != null) {
                                Image(
                                    bitmap = formLogoBitmap.asImageBitmap(),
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
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("store_sheet_pick_logo")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (formLogoBitmap != null) R.string.settings_store_change_logo
                                        else R.string.settings_store_pick_logo
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            if (formLogoBitmap != null) {
                                TextButton(
                                    onClick = {
                                        if (isAdding) {
                                            newStoreLogoPath = ""
                                        } else {
                                            onUpdateActiveStoreLogo("")
                                        }
                                    }
                                ) {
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
                        value = formName,
                        onValueChange = {
                            formName = it
                            if (nameError && it.isNotBlank()) nameError = false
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
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text(stringResource(R.string.store_error_name_required)) }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_sheet_name_input")
                    )

                    OutlinedTextField(
                        value = formPhone,
                        onValueChange = { formPhone = it },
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
                            .testTag("store_sheet_phone_input")
                    )

                    OutlinedTextField(
                        value = formAddress,
                        onValueChange = { formAddress = it },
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
                            .testTag("store_sheet_address_input")
                    )

                    OutlinedTextField(
                        value = formWebsite,
                        onValueChange = { formWebsite = it },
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
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Social Links section
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.settings_store_socials_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        formSocials.forEach { link ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { formSocials = formSocials.filterNot { it.id == link.id } },
                                        modifier = Modifier.size(34.dp)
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

                        ExposedDropdownMenuBox(
                            expanded = socialDropdownExpanded,
                            onExpandedChange = { socialDropdownExpanded = !socialDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = stringResource(selectedPlatform.labelRes),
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
                            )
                            ExposedDropdownMenu(
                                expanded = socialDropdownExpanded,
                                onDismissRequest = { socialDropdownExpanded = false }
                            ) {
                                SocialPlatform.entries.forEach { platform ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(platform.labelRes)) },
                                        onClick = {
                                            selectedPlatform = platform
                                            socialDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = newSocialHandle,
                            onValueChange = { newSocialHandle = it },
                            label = { Text(stringResource(R.string.settings_store_social_handle_label)) },
                            placeholder = { Text(stringResource(R.string.settings_store_social_handle_placeholder)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        FilledTonalButton(
                            onClick = {
                                val clean = newSocialHandle.trim()
                                if (clean.isNotEmpty()) {
                                    formSocials = formSocials + StoreSocialLink(
                                        id = "social_${UUID.randomUUID().toString().take(8)}",
                                        platform = selectedPlatform,
                                        handle = clean
                                    )
                                    newSocialHandle = ""
                                }
                            },
                            enabled = newSocialHandle.trim().isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_store_social_add_button))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { mode = StoreSheetMode.OVERVIEW },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Button(
                            onClick = {
                                val pending = newSocialHandle.trim()
                                val finalSocials = if (pending.isNotEmpty()) {
                                    newSocialHandle = ""
                                    formSocials + StoreSocialLink(
                                        id = "social_${UUID.randomUUID().toString().take(8)}",
                                        platform = selectedPlatform,
                                        handle = pending
                                    )
                                } else formSocials

                                if (isAdding) {
                                    if (formName.trim().isEmpty()) {
                                        nameError = true
                                    } else {
                                        val created = onAddNewStore(
                                            formName,
                                            formPhone,
                                            formAddress,
                                            newStoreLogoPath,
                                            formWebsite,
                                            finalSocials
                                        )
                                        if (created) {
                                            showSavedBanner = true
                                            mode = StoreSheetMode.OVERVIEW
                                        }
                                    }
                                } else {
                                    onSaveActiveStore(
                                        formName,
                                        formPhone,
                                        formAddress,
                                        formWebsite,
                                        finalSocials
                                    )
                                    showSavedBanner = true
                                    mode = StoreSheetMode.OVERVIEW
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("store_sheet_save_button")
                        ) {
                            Text(
                                text = stringResource(
                                    if (isAdding) R.string.store_create_save_button
                                    else R.string.settings_store_save_button
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    storePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { storePendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.confirm_delete_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.confirm_delete_store_body,
                        target.name.ifBlank { stringResource(R.string.store_profile_unnamed) }
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStore(target.id)
                        storePendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { storePendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun StoreInfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintechIconTile(
            icon = icon,
            size = 34.dp,
            cornerRadius = 10.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun decodeLogoBitmap(path: String): Bitmap? {
    if (path.isBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
}

private fun saveStoreLogoImage(context: Context, uri: Uri): String? {
    return runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null
        val maxSide = 320
        val scale = minOf(1f, maxSide.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
        val targetW = (raw.width * scale).toInt().coerceAtLeast(1)
        val targetH = (raw.height * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(raw, targetW, targetH, true) else raw
        val dir = File(context.filesDir, "store_assets").apply { mkdirs() }
        val outFile = File(dir, "store_logo_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            resized.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        if (resized !== raw) raw.recycle()
        resized.recycle()
        outFile.absolutePath
    }.getOrNull()
}
