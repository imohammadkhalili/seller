package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PricingEngine
import com.example.model.AccentColor
import com.example.model.ThemeMode
import com.example.ui.theme.LocalHeroGradientColors

@Composable
fun AppNavigationDrawerSheet(
    storeName: String,
    storeLogoPath: String,
    themeMode: ThemeMode,
    accentColor: AccentColor,
    lowStockCount: Int,
    customerCount: Int,
    supplierCount: Int,
    purchaseInvoiceCount: Int,
    fundingCount: Int,
    expensesCount: Int,
    usePersianDigits: Boolean,
    isWarehouseSelected: Boolean,
    isPurchaseInvoicesSelected: Boolean,
    isCustomersSelected: Boolean,
    isSuppliersSelected: Boolean,
    isFundingSelected: Boolean,
    isExpensesSelected: Boolean,
    isCalculatorSelected: Boolean = false,
    onSelectWarehouse: () -> Unit,
    onSelectPurchaseInvoices: () -> Unit,
    onSelectCustomers: () -> Unit,
    onSelectSuppliers: () -> Unit,
    onSelectFunding: () -> Unit,
    onSelectExpenses: () -> Unit,
    onSelectCalculator: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenStoreProfile: () -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val brandLabel = storeName.trim().ifBlank { stringResource(R.string.app_name) }
    val themeSummary = "${stringResource(themeMode.labelRes)} • ${stringResource(accentColor.labelRes)}"
    val drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)

    // Mockup Frosted Glass translucent navigation drawer
    val frostedDrawerBg = when {
        hero.isAmoled -> Color(0xFF0C0E12).copy(alpha = 0.88f)
        hero.isDark -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f)
        else -> Color(0xFFF6F8FC).copy(alpha = 0.88f)
    }
    val glassBorderColor = hero.glassBorder

    ModalDrawerSheet(
        drawerContainerColor = frostedDrawerBg,
        drawerShape = drawerShape,
        modifier = Modifier
            .widthIn(min = 264.dp, max = 304.dp)
            .border(width = 1.dp, color = glassBorderColor, shape = drawerShape)
            .testTag("app_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Frosted Glass Store Header Card
            val headerInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (hero.isDark) {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.80f)
                } else {
                    Color.White.copy(alpha = 0.88f)
                },
                border = BorderStroke(1.dp, hero.glassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .fluidPressScale(headerInteraction, pressedScale = 0.975f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(
                        interactionSource = headerInteraction,
                        indication = ripple(bounded = true),
                        onClick = onOpenStoreProfile
                    )
                    .testTag("drawer_store_header")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StoreAvatarCircle(
                        storeName = storeName,
                        logoPath = storeLogoPath,
                        onClick = onOpenStoreProfile,
                        onGradientBackground = false,
                        size = 40.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = brandLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.drawer_menu_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.drawer_stores_chip),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Section 1: Store & Financial Management
            Text(
                text = stringResource(R.string.drawer_section_management),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DrawerNavTile(
                    title = stringResource(R.string.nav_warehouse),
                    subtitle = stringResource(R.string.drawer_warehouse_subtitle),
                    icon = Icons.Rounded.Inventory2,
                    selected = isWarehouseSelected,
                    badgeText = if (lowStockCount > 0) {
                        stringResource(
                            R.string.drawer_low_stock_badge_format,
                            PricingEngine.formatCount(lowStockCount, usePersianDigits)
                        )
                    } else null,
                    badgeIsAlert = lowStockCount > 0,
                    onClick = onSelectWarehouse,
                    testTag = "drawer_warehouse_item"
                )

                DrawerNavTile(
                    title = stringResource(R.string.nav_purchase_invoices),
                    subtitle = stringResource(R.string.drawer_purchase_invoice_subtitle),
                    icon = Icons.Rounded.PostAdd,
                    selected = isPurchaseInvoicesSelected,
                    badgeText = if (purchaseInvoiceCount > 0) {
                        PricingEngine.formatCount(purchaseInvoiceCount, usePersianDigits)
                    } else null,
                    badgeIsAlert = false,
                    onClick = onSelectPurchaseInvoices,
                    testTag = "drawer_purchase_invoices_item"
                )

                DrawerNavTile(
                    title = stringResource(R.string.nav_customers),
                    subtitle = stringResource(R.string.drawer_customers_subtitle),
                    icon = Icons.Rounded.Groups,
                    selected = isCustomersSelected,
                    badgeText = if (customerCount > 0) {
                        PricingEngine.formatCount(customerCount, usePersianDigits)
                    } else null,
                    badgeIsAlert = false,
                    onClick = onSelectCustomers,
                    testTag = "drawer_customers_item"
                )

                DrawerNavTile(
                    title = stringResource(R.string.nav_suppliers),
                    subtitle = stringResource(R.string.drawer_suppliers_subtitle),
                    icon = Icons.Rounded.LocalShipping,
                    selected = isSuppliersSelected,
                    badgeText = if (supplierCount > 0) {
                        PricingEngine.formatCount(supplierCount, usePersianDigits)
                    } else null,
                    badgeIsAlert = false,
                    onClick = onSelectSuppliers,
                    testTag = "drawer_suppliers_item"
                )

                DrawerNavTile(
                    title = stringResource(R.string.nav_funding),
                    subtitle = stringResource(R.string.drawer_funding_subtitle),
                    icon = Icons.Rounded.AccountBalance,
                    selected = isFundingSelected,
                    badgeText = if (fundingCount > 0) {
                        PricingEngine.formatCount(fundingCount, usePersianDigits)
                    } else null,
                    badgeIsAlert = false,
                    onClick = onSelectFunding,
                    testTag = "drawer_funding_item"
                )

                DrawerNavTile(
                    title = stringResource(R.string.nav_expenses),
                    subtitle = stringResource(R.string.drawer_expenses_subtitle),
                    icon = Icons.Rounded.RequestQuote,
                    selected = isExpensesSelected,
                    badgeText = if (expensesCount > 0) {
                        PricingEngine.formatCount(expensesCount, usePersianDigits)
                    } else null,
                    badgeIsAlert = false,
                    onClick = onSelectExpenses,
                    testTag = "drawer_expenses_item"
                )

                DrawerNavTile(
                    title = stringResource(R.string.nav_pro_calculator),
                    subtitle = stringResource(R.string.drawer_pro_calculator_subtitle),
                    icon = Icons.Rounded.Calculate,
                    selected = isCalculatorSelected,
                    badgeText = null,
                    badgeIsAlert = false,
                    onClick = onSelectCalculator,
                    testTag = "drawer_pro_calculator_item"
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )

            // Section 2: System & Preferences
            Text(
                text = stringResource(R.string.drawer_section_system),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            DrawerNavTile(
                title = stringResource(R.string.settings_title),
                subtitle = "$themeSummary • ${stringResource(R.string.drawer_settings_subtitle)}",
                icon = Icons.Rounded.Settings,
                selected = false,
                badgeText = null,
                badgeIsAlert = false,
                onClick = onOpenSettings,
                testTag = "drawer_settings_item"
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun DrawerNavTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    badgeText: String?,
    badgeIsAlert: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val hero = LocalHeroGradientColors.current
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = if (hero.isDark) 0.22f else 0.10f)
            hero.isDark -> Color.White.copy(alpha = 0.04f)
            else -> Color.White.copy(alpha = 0.72f)
        },
        animationSpec = FluidMotion.colorSpring(),
        label = "drawer_tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            hero.isDark -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        },
        animationSpec = FluidMotion.colorSpring(),
        label = "drawer_tile_border"
    )
    val tileShape = RoundedCornerShape(16.dp)

    Surface(
        shape = tileShape,
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .fluidPressScale(interactionSource, pressedScale = 0.98f)
            .clip(tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Fluent 2 3dp vertical accent indicator pill for selected item
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
            )

            FintechIconTile(
                icon = icon,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
                },
                size = 32.dp,
                cornerRadius = 8.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!badgeText.isNullOrBlank()) {
                StatusPillBadge(
                    text = badgeText,
                    backgroundColor = if (badgeIsAlert) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (badgeIsAlert) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }
    }
}
