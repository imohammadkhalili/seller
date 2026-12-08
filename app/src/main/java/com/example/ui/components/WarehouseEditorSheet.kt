package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.MarginMode
import com.example.model.PricingInput
import com.example.model.PricingValidationError
import com.example.model.UserPreferences
import com.example.model.WarehouseItem
import com.example.ui.theme.LocalHeroGradientColors
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WarehouseEditorBottomSheet(
    initialItem: WarehouseItem?,
    existingCategories: List<String>,
    existingSuppliers: List<String>,
    currency: CurrencyUnit,
    installmentEnabled: Boolean,
    installmentRatePercent: Double,
    usePersianDigits: Boolean,
    roundingEnabled: Boolean = false,
    roundingMultiple: Long = UserPreferences.DEFAULT_ROUNDING_MULTIPLE,
    onAddCategory: (String) -> Unit = {},
    onQuickAddSupplier: (name: String, phone: String) -> Boolean = { _, _ -> true },
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        productCode: String,
        category: String,
        supplierName: String,
        purchaseDate: String,
        purchasePriceText: String,
        freightPercentText: String,
        marginText: String,
        marginMode: MarginMode,
        stockText: String,
        note: String,
        isDirectCashPrice: Boolean,
        directCashPriceText: String,
        isManualInstallmentPrice: Boolean,
        manualInstallmentPriceText: String
    ) -> Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currencyLabel = stringResource(currency.labelRes)
    val allowDecimals = currency == CurrencyUnit.USD
    val numberTransformation = remember(usePersianDigits) {
        ThousandsSeparatorTransformation(usePersianDigits)
    }

    var name by remember(initialItem) { mutableStateOf(initialItem?.name ?: "") }
    var productCode by remember(initialItem) { mutableStateOf(initialItem?.productCode ?: "") }
    var category by remember(initialItem) { mutableStateOf(initialItem?.category ?: "") }
    var supplierName by remember(initialItem) { mutableStateOf(initialItem?.supplierName ?: "") }
    var purchaseDate by remember(initialItem) {
        mutableStateOf(initialItem?.purchaseDate ?: JalaliCalendar.today().toIsoLikeString())
    }
    var showCalendarDialog by remember { mutableStateOf(false) }

    var localExtraCategories by remember { mutableStateOf<List<String>>(emptyList()) }
    val allCategories = remember(existingCategories, localExtraCategories, category) {
        (existingCategories + localExtraCategories + listOf(category))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    var localExtraSuppliers by remember { mutableStateOf<List<String>>(emptyList()) }
    val allSuppliers = remember(existingSuppliers, localExtraSuppliers, supplierName) {
        (existingSuppliers + localExtraSuppliers + listOf(supplierName))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    var supplierDropdownExpanded by remember { mutableStateOf(false) }
    var showAddSupplierDialog by remember { mutableStateOf(false) }
    var newSupplierNameInput by remember { mutableStateOf("") }
    var newSupplierPhoneInput by remember { mutableStateOf("") }

    var purchasePriceText by remember(initialItem) {
        mutableStateOf(
            if (initialItem != null) formatEditableNumber(initialItem.purchasePrice, allowDecimals)
            else ""
        )
    }
    var freightPercentText by remember(initialItem) {
        mutableStateOf(
            if (initialItem != null && initialItem.freightPercent > 0.0) {
                formatEditableNumber(initialItem.freightPercent, allowDecimals = true)
            } else ""
        )
    }
    var isDirectCashPrice by remember(initialItem) { mutableStateOf(false) }
    var directCashPriceText by remember(initialItem) {
        mutableStateOf(
            if (initialItem != null && initialItem.cashPrice > 0.0) {
                formatEditableNumber(initialItem.cashPrice, allowDecimals)
            } else ""
        )
    }
    var marginMode by remember(initialItem) {
        mutableStateOf(initialItem?.marginMode ?: MarginMode.FIXED_AMOUNT)
    }
    var marginText by remember(initialItem) {
        mutableStateOf(
            when {
                initialItem == null -> ""
                initialItem.marginInputText.isNotBlank() -> initialItem.marginInputText
                initialItem.unitMarginAmount > 0.0 -> formatEditableNumber(
                    initialItem.unitMarginAmount,
                    allowDecimals
                )
                else -> ""
            }
        )
    }

    var isManualInstallmentPrice by remember(initialItem) {
        mutableStateOf(initialItem?.isManualInstallmentPrice ?: false)
    }
    var manualInstallmentPriceText by remember(initialItem) {
        mutableStateOf(
            if (initialItem != null && initialItem.isManualInstallmentPrice && initialItem.installmentPrice > 0.0) {
                formatEditableNumber(initialItem.installmentPrice, allowDecimals)
            } else ""
        )
    }

    var stockText by remember(initialItem) {
        mutableStateOf(
            if (initialItem != null && initialItem.stockQuantity > 0) {
                initialItem.stockQuantity.toString()
            } else ""
        )
    }
    var note by remember(initialItem) { mutableStateOf(initialItem?.note ?: "") }
    var showError by remember { mutableStateOf(false) }

    val calcResult = remember(
        purchasePriceText,
        freightPercentText,
        marginText,
        marginMode,
        installmentRatePercent,
        roundingEnabled,
        roundingMultiple
    ) {
        PricingEngine.calculate(
            PricingInput(
                productName = name,
                purchasePriceText = purchasePriceText,
                freightPercentText = freightPercentText,
                marginText = marginText,
                marginMode = marginMode,
                installmentRatePercent = installmentRatePercent,
                roundingEnabled = roundingEnabled,
                roundingMultiple = roundingMultiple
            )
        )
    }

    val directCashValue = remember(directCashPriceText) {
        PricingEngine.parseAmount(directCashPriceText)
    }
    val directAnalysis = remember(calcResult.totalCost, directCashValue) {
        PricingEngine.analyzeDirectCashPrice(calcResult.totalCost, directCashValue)
    }

    val effectiveCashPrice = if (isDirectCashPrice) directCashValue else calcResult.cashPrice
    val effectiveMarginAmount = if (isDirectCashPrice) {
        directAnalysis.marginAmount
    } else {
        calcResult.marginAmount
    }

    val autoInstallmentPrice = remember(
        effectiveCashPrice,
        installmentRatePercent,
        roundingEnabled,
        roundingMultiple
    ) {
        val raw = effectiveCashPrice * (1.0 + installmentRatePercent.coerceAtLeast(0.0) / 100.0)
        PricingEngine.roundAmount(raw, roundingEnabled, roundingMultiple)
    }
    val parsedManualInst = remember(manualInstallmentPriceText) {
        PricingEngine.parseAmount(manualInstallmentPriceText)
    }
    val useManualInst = isManualInstallmentPrice && parsedManualInst > 0.0
    val manualInstAnalysis = remember(effectiveCashPrice, calcResult.totalCost, parsedManualInst) {
        PricingEngine.analyzeManualInstallmentPrice(
            cashPrice = effectiveCashPrice,
            totalCost = calcResult.totalCost,
            targetInstallmentPrice = parsedManualInst
        )
    }
    val effectiveInstallmentPrice = if (useManualInst) parsedManualInst else autoInstallmentPrice
    val effectiveInstRateDisplay = if (useManualInst && effectiveCashPrice > 0.0) {
        manualInstAnalysis.markupOverCashPercent
    } else {
        installmentRatePercent
    }

    val canShowPreview = calcResult.purchasePrice > 0.0 &&
        effectiveCashPrice > 0.0 &&
        (isDirectCashPrice || calcResult.isValid)

    val fieldShape = MaterialTheme.shapes.small // Fluent 8.dp
    val sectionCardShape = MaterialTheme.shapes.medium // Fluent 12.dp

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialItem == null) {
                    stringResource(R.string.warehouse_add_product)
                } else {
                    stringResource(R.string.warehouse_edit_product)
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 1. Single Row: Product Name (70%) + Stock Quantity (30%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(60)
                        showError = false
                    },
                    label = { Text(stringResource(R.string.label_product_name)) },
                    placeholder = { Text(stringResource(R.string.placeholder_product_name)) },
                    leadingIcon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .weight(0.7f)
                        .testTag("warehouse_editor_name_input")
                )

                OutlinedTextField(
                    value = stockText,
                    onValueChange = { raw ->
                        stockText = PricingEngine.sanitizeNumericInput(
                            raw = raw,
                            allowDecimal = false,
                            maxLength = 6
                        )
                    },
                    label = { Text(stringResource(R.string.warehouse_label_stock)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Numbers,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .weight(0.3f)
                        .testTag("warehouse_editor_stock_input")
                )
            }

            // 2. Product Code (کد کالا)
            OutlinedTextField(
                value = productCode,
                onValueChange = { productCode = it.take(32) },
                label = { Text(stringResource(R.string.warehouse_label_product_code)) },
                placeholder = { Text(stringResource(R.string.warehouse_placeholder_product_code)) },
                leadingIcon = { Icon(Icons.Outlined.QrCode2, contentDescription = null) },
                singleLine = true,
                shape = fieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("warehouse_editor_code_input")
            )

            // 3. Category Dropdown (ONLY pre-added categories + "+ Add new category" in menu)
            ExposedDropdownMenuBox(
                expanded = categoryDropdownExpanded,
                onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = category.ifBlank { stringResource(R.string.warehouse_category_none) },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_product_category)) },
                    leadingIcon = { Icon(Icons.Outlined.Category, contentDescription = null) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                    },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("warehouse_editor_category_dropdown")
                )

                ExposedDropdownMenu(
                    expanded = categoryDropdownExpanded,
                    onDismissRequest = { categoryDropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.warehouse_category_none),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = {
                            category = ""
                            categoryDropdownExpanded = false
                        }
                    )

                    allCategories.forEach { catItem ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = catItem,
                                    fontWeight = if (category == catItem) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                category = catItem
                                categoryDropdownExpanded = false
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.warehouse_category_add_menu),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            categoryDropdownExpanded = false
                            newCategoryInput = ""
                            showAddCategoryDialog = true
                        },
                        modifier = Modifier.testTag("warehouse_add_category_menu_item")
                    )
                }
            }

            // 4. Supplier Dropdown (from saved suppliers + "+ Add new supplier" in menu)
            ExposedDropdownMenuBox(
                expanded = supplierDropdownExpanded,
                onExpandedChange = { supplierDropdownExpanded = !supplierDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = supplierName.ifBlank { stringResource(R.string.warehouse_supplier_none) },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.warehouse_label_supplier)) },
                    leadingIcon = { Icon(Icons.Outlined.Storefront, contentDescription = null) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = supplierDropdownExpanded)
                    },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("warehouse_editor_supplier_dropdown")
                )

                ExposedDropdownMenu(
                    expanded = supplierDropdownExpanded,
                    onDismissRequest = { supplierDropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.warehouse_supplier_none),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = {
                            supplierName = ""
                            supplierDropdownExpanded = false
                        }
                    )

                    allSuppliers.forEach { supItem ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = supItem,
                                    fontWeight = if (supplierName == supItem) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                supplierName = supItem
                                supplierDropdownExpanded = false
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.warehouse_supplier_add_menu),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            supplierDropdownExpanded = false
                            newSupplierNameInput = ""
                            newSupplierPhoneInput = ""
                            showAddSupplierDialog = true
                        },
                        modifier = Modifier.testTag("warehouse_add_supplier_menu_item")
                    )
                }
            }

            // 5. Purchase Date — Calendar Picker ONLY (no Today/Yesterday quick chips)
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = JalaliCalendar.formatDateForDisplay(purchaseDate, usePersianDigits),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.warehouse_label_purchase_date)) },
                    leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showCalendarDialog = true },
                            modifier = Modifier.testTag("warehouse_open_calendar_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = stringResource(R.string.cd_open_calendar),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warehouse_editor_date_input")
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { showCalendarDialog = true }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 6. Pricing Section (Purchase Cost + Freight + Cash Mode + Installment Mode)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.warehouse_calc_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = purchasePriceText,
                onValueChange = { raw ->
                    purchasePriceText = PricingEngine.sanitizeNumericInput(
                        raw = raw,
                        allowDecimal = allowDecimals
                    )
                    showError = false
                },
                label = { Text(stringResource(R.string.label_purchase_price)) },
                placeholder = { Text(stringResource(R.string.placeholder_purchase_price)) },
                leadingIcon = { Icon(Icons.Outlined.ShoppingBag, contentDescription = null) },
                trailingIcon = {
                    Text(
                        text = currencyLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                visualTransformation = numberTransformation,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                ),
                singleLine = true,
                shape = fieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("warehouse_editor_price_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = freightPercentText,
                    onValueChange = { raw ->
                        freightPercentText = PricingEngine.sanitizeNumericInput(
                            raw = raw,
                            allowDecimal = true,
                            maxLength = 6
                        )
                    },
                    label = { Text(stringResource(R.string.label_freight_percent)) },
                    placeholder = { Text(stringResource(R.string.placeholder_freight_percent)) },
                    leadingIcon = { Icon(Icons.Outlined.LocalShipping, contentDescription = null) },
                    trailingIcon = {
                        Text(
                            text = "٪",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 14.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warehouse_editor_freight_input")
                )

                if (calcResult.freightCost > 0.0) {
                    Text(
                        text = stringResource(
                            R.string.label_freight_equivalent_format,
                            PricingEngine.formatMoney(calcResult.freightCost, usePersianDigits, allowDecimals),
                            currencyLabel
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // Compact 2-Mode Cash Sale Pricing: Direct Price Entry vs Calculator
            Surface(
                shape = sectionCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.warehouse_cash_price_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isDirectCashPrice,
                            onClick = { isDirectCashPrice = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("warehouse_cash_mode_calculator")
                        ) {
                            Text(
                                text = stringResource(R.string.warehouse_cash_mode_calculator),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = isDirectCashPrice,
                            onClick = {
                                if (!isDirectCashPrice) {
                                    isDirectCashPrice = true
                                    if (directCashPriceText.isBlank() && calcResult.cashPrice > 0.0) {
                                        directCashPriceText = formatEditableNumber(
                                            calcResult.cashPrice,
                                            allowDecimals
                                        )
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("warehouse_cash_mode_direct")
                        ) {
                            Text(
                                text = stringResource(R.string.warehouse_cash_mode_direct),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isDirectCashPrice) {
                        val marginModes = MarginMode.entries
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("warehouse_editor_margin_mode")
                        ) {
                            marginModes.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = marginMode == mode,
                                    onClick = {
                                        if (marginMode != mode) {
                                            marginMode = mode
                                            marginText = ""
                                        }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index, marginModes.size),
                                    modifier = Modifier.testTag("warehouse_margin_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = stringResource(mode.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val isPercentMargin = marginMode != MarginMode.FIXED_AMOUNT
                        val marginLabelRes = when (marginMode) {
                            MarginMode.FIXED_AMOUNT -> R.string.label_margin_value
                            MarginMode.MARKUP_PERCENT -> R.string.label_margin_percent_markup
                            MarginMode.GROSS_MARGIN_PERCENT -> R.string.label_margin_percent_gross
                        }
                        val isMarginError =
                            calcResult.validationError == PricingValidationError.GROSS_MARGIN_TOO_HIGH

                        OutlinedTextField(
                            value = marginText,
                            onValueChange = { raw ->
                                marginText = PricingEngine.sanitizeNumericInput(
                                    raw = raw,
                                    allowDecimal = isPercentMargin || allowDecimals,
                                    maxLength = if (isPercentMargin) 6 else 14
                                )
                                showError = false
                            },
                            label = { Text(stringResource(marginLabelRes)) },
                            placeholder = {
                                Text(
                                    stringResource(
                                        if (isPercentMargin) R.string.placeholder_margin_percent
                                        else R.string.placeholder_margin_amount
                                    )
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.TrendingUp, contentDescription = null) },
                            trailingIcon = {
                                Text(
                                    text = if (isPercentMargin) "٪" else currencyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isPercentMargin) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            isError = isMarginError,
                            supportingText = if (isMarginError) {
                                { Text(stringResource(R.string.error_gross_margin_limit)) }
                            } else null,
                            visualTransformation = if (isPercentMargin) VisualTransformation.None else numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (isPercentMargin || allowDecimals) {
                                    KeyboardType.Decimal
                                } else {
                                    KeyboardType.Number
                                }
                            ),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("warehouse_editor_margin_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = directCashPriceText,
                            onValueChange = { raw ->
                                directCashPriceText = PricingEngine.sanitizeNumericInput(
                                    raw = raw,
                                    allowDecimal = allowDecimals
                                )
                                showError = false
                            },
                            label = { Text(stringResource(R.string.warehouse_direct_cash_price_label)) },
                            placeholder = { Text(stringResource(R.string.warehouse_direct_cash_price_placeholder)) },
                            leadingIcon = { Icon(Icons.Outlined.Sell, contentDescription = null) },
                            trailingIcon = {
                                Text(
                                    text = currencyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("warehouse_editor_direct_cash_input")
                        )

                        if (directCashValue > 0.0 && calcResult.totalCost > 0.0) {
                            val isProfit = directAnalysis.marginAmount >= 0.0
                            val badgeBg = if (isProfit) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            }
                            val badgeInk = if (isProfit) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                            Surface(
                                shape = fieldShape,
                                color = badgeBg,
                                border = BorderStroke(1.dp, badgeInk.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val profitFormatted = PricingEngine.formatMoney(
                                    abs(directAnalysis.marginAmount),
                                    usePersianDigits,
                                    allowDecimals
                                )
                                val markupStr = PricingEngine.formatPercent(
                                    directAnalysis.markupPercentOnCost,
                                    usePersianDigits
                                )
                                val grossStr = PricingEngine.formatPercent(
                                    directAnalysis.grossMarginPercentOnSale,
                                    usePersianDigits
                                )
                                val summaryText = if (isProfit) {
                                    stringResource(
                                        R.string.warehouse_direct_margin_summary_format,
                                        profitFormatted,
                                        currencyLabel,
                                        markupStr,
                                        grossStr
                                    )
                                } else {
                                    stringResource(
                                        R.string.warehouse_direct_loss_summary_format,
                                        profitFormatted,
                                        currencyLabel,
                                        markupStr
                                    )
                                }
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeInk,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("warehouse_direct_margin_summary")
                                )
                            }
                        }
                    }
                }
            }

            // Installment Pricing Mode: Auto vs Manual Installment Price + Live Margin
            if (installmentEnabled) {
                Surface(
                    shape = sectionCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.warehouse_installment_section_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val rateStr = PricingEngine.formatPercent(installmentRatePercent, usePersianDigits)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !isManualInstallmentPrice,
                                onClick = { isManualInstallmentPrice = false },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                modifier = Modifier.testTag("warehouse_installment_mode_auto")
                            ) {
                                Text(
                                    text = stringResource(R.string.warehouse_installment_mode_auto, rateStr),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            SegmentedButton(
                                selected = isManualInstallmentPrice,
                                onClick = {
                                    if (!isManualInstallmentPrice) {
                                        isManualInstallmentPrice = true
                                        if (manualInstallmentPriceText.isBlank() && autoInstallmentPrice > 0.0) {
                                            manualInstallmentPriceText = formatEditableNumber(
                                                autoInstallmentPrice,
                                                allowDecimals
                                            )
                                        }
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                modifier = Modifier.testTag("warehouse_installment_mode_manual")
                            ) {
                                Text(
                                    text = stringResource(R.string.warehouse_installment_mode_manual),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (!isManualInstallmentPrice && autoInstallmentPrice > 0.0) {
                            val autoStr = PricingEngine.formatMoney(
                                autoInstallmentPrice,
                                usePersianDigits,
                                allowDecimals
                            )
                            Text(
                                text = "${stringResource(R.string.label_installment_price)}: $autoStr $currencyLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        if (isManualInstallmentPrice) {
                            OutlinedTextField(
                                value = manualInstallmentPriceText,
                                onValueChange = { raw ->
                                    manualInstallmentPriceText = PricingEngine.sanitizeNumericInput(
                                        raw = raw,
                                        allowDecimal = allowDecimals
                                    )
                                },
                                label = { Text(stringResource(R.string.warehouse_manual_installment_label)) },
                                placeholder = { Text(stringResource(R.string.warehouse_manual_installment_placeholder)) },
                                leadingIcon = { Icon(Icons.Outlined.TrendingUp, contentDescription = null) },
                                trailingIcon = {
                                    Text(
                                        text = currencyLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                },
                                visualTransformation = numberTransformation,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
                                ),
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("warehouse_editor_manual_inst_input")
                            )

                            if (parsedManualInst > 0.0 && effectiveCashPrice > 0.0) {
                                val overCashStr = PricingEngine.formatPercent(
                                    manualInstAnalysis.markupOverCashPercent,
                                    usePersianDigits
                                )
                                val overCostStr = PricingEngine.formatPercent(
                                    manualInstAnalysis.markupOverCostPercent,
                                    usePersianDigits
                                )
                                val totalProfitInstStr = PricingEngine.formatMoney(
                                    manualInstAnalysis.profitOverCostAmount,
                                    usePersianDigits,
                                    allowDecimals
                                )
                                Surface(
                                    shape = fieldShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.warehouse_manual_inst_summary_format,
                                            overCashStr,
                                            overCostStr,
                                            totalProfitInstStr,
                                            currencyLabel
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("warehouse_manual_inst_summary")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = canShowPreview) {
                LiveWarehousePricingPreviewCard(
                    totalCost = calcResult.totalCost,
                    cashPrice = effectiveCashPrice,
                    marginAmount = effectiveMarginAmount,
                    installmentPrice = effectiveInstallmentPrice,
                    effectiveInstRatePercent = effectiveInstRateDisplay,
                    isManualInstallment = useManualInst,
                    currencyLabel = currencyLabel,
                    allowDecimals = allowDecimals,
                    installmentEnabled = installmentEnabled,
                    usePersianDigits = usePersianDigits
                )
            }

            // 9. Notes (توضیحات) at the bottom before Save button
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                label = { Text(stringResource(R.string.warehouse_label_note)) },
                leadingIcon = { Icon(Icons.Outlined.Label, contentDescription = null) },
                maxLines = 2,
                shape = fieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("warehouse_editor_note_input")
            )

            if (showError) {
                Text(
                    text = stringResource(R.string.error_warehouse_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val saved = onSave(
                        name,
                        productCode,
                        category,
                        supplierName,
                        purchaseDate,
                        purchasePriceText,
                        freightPercentText,
                        marginText,
                        marginMode,
                        stockText,
                        note,
                        isDirectCashPrice,
                        directCashPriceText,
                        isManualInstallmentPrice,
                        manualInstallmentPriceText
                    )
                    if (!saved) showError = true
                },
                shape = fieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("warehouse_editor_save_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_save_product),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showCalendarDialog) {
        JalaliDatePickerDialog(
            initialDateIso = purchaseDate,
            usePersianDigits = usePersianDigits,
            onDismiss = { showCalendarDialog = false },
            onDateSelected = { pickedIso ->
                purchaseDate = pickedIso
            }
        )
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = {
                Text(
                    text = stringResource(R.string.warehouse_category_dialog_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = newCategoryInput,
                    onValueChange = { newCategoryInput = it.take(30) },
                    label = { Text(stringResource(R.string.warehouse_category_dialog_label)) },
                    leadingIcon = { Icon(Icons.Outlined.Category, contentDescription = null) },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warehouse_new_category_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newCategoryInput.trim()
                        if (clean.isNotEmpty()) {
                            onAddCategory(clean)
                            localExtraCategories = (localExtraCategories + clean).distinct()
                            category = clean
                            showAddCategoryDialog = false
                        }
                    },
                    enabled = newCategoryInput.trim().isNotEmpty(),
                    shape = fieldShape,
                    modifier = Modifier.testTag("warehouse_save_new_category_btn")
                ) {
                    Text(stringResource(R.string.warehouse_action_add_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAddSupplierDialog) {
        AlertDialog(
            onDismissRequest = { showAddSupplierDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = {
                Text(
                    text = stringResource(R.string.warehouse_supplier_dialog_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newSupplierNameInput,
                        onValueChange = { newSupplierNameInput = it.take(50) },
                        label = { Text(stringResource(R.string.suppliers_label_name)) },
                        leadingIcon = { Icon(Icons.Outlined.Storefront, contentDescription = null) },
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("warehouse_new_supplier_name_input")
                    )
                    OutlinedTextField(
                        value = newSupplierPhoneInput,
                        onValueChange = { newSupplierPhoneInput = it.take(20) },
                        label = { Text(stringResource(R.string.suppliers_label_phone)) },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("warehouse_new_supplier_phone_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newSupplierNameInput.trim()
                        if (clean.isNotEmpty() && onQuickAddSupplier(clean, newSupplierPhoneInput.trim())) {
                            localExtraSuppliers = (localExtraSuppliers + clean).distinct()
                            supplierName = clean
                            showAddSupplierDialog = false
                        }
                    },
                    enabled = newSupplierNameInput.trim().isNotEmpty(),
                    shape = fieldShape,
                    modifier = Modifier.testTag("warehouse_save_new_supplier_btn")
                ) {
                    Text(stringResource(R.string.warehouse_action_add_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSupplierDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun LiveWarehousePricingPreviewCard(
    totalCost: Double,
    cashPrice: Double,
    marginAmount: Double,
    installmentPrice: Double,
    effectiveInstRatePercent: Double,
    isManualInstallment: Boolean,
    currencyLabel: String,
    allowDecimals: Boolean,
    installmentEnabled: Boolean,
    usePersianDigits: Boolean
) {
    val heroColors = LocalHeroGradientColors.current
    val cashStr = PricingEngine.formatMoney(cashPrice, usePersianDigits, allowDecimals)
    val instStr = PricingEngine.formatMoney(installmentPrice, usePersianDigits, allowDecimals)
    val totalCostStr = PricingEngine.formatMoney(totalCost, usePersianDigits, allowDecimals)
    val profitSign = if (marginAmount >= 0.0) "+" else "-"
    val profitStr = PricingEngine.formatMoney(abs(marginAmount), usePersianDigits, allowDecimals)
    val rateStr = PricingEngine.formatPercent(effectiveInstRatePercent, usePersianDigits)
    val m4Str = PricingEngine.formatMoney(installmentPrice / 4.0, usePersianDigits, allowDecimals)
    val m6Str = PricingEngine.formatMoney(installmentPrice / 6.0, usePersianDigits, allowDecimals)
    val fourStr = PricingEngine.formatCount(4, usePersianDigits)
    val sixStr = PricingEngine.formatCount(6, usePersianDigits)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("warehouse_live_pricing_preview"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = heroColors.end),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroColors.start)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_cash_price),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        text = "$cashStr $currencyLabel",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.testTag("warehouse_preview_cash_price")
                    )
                }

                if (installmentEnabled) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_installment_price),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.White.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = if (isManualInstallment) {
                                                "${stringResource(R.string.warehouse_manual_inst_badge)} (+${rateStr}٪)"
                                            } else {
                                                stringResource(R.string.label_installment_badge_format, rateStr)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "$instStr $currencyLabel",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.testTag("warehouse_preview_installment_price")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${stringResource(R.string.label_installments_count_format, fourStr)}: $m4Str",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Text(
                                    text = "${stringResource(R.string.label_installments_count_format, sixStr)}: $m6Str",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.label_total_cost),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalCostStr $currencyLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.label_net_profit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$profitSign$profitStr $currencyLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (marginAmount >= 0.0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatEditableNumber(value: Double, allowDecimals: Boolean): String {
    if (value <= 0.0) return ""
    return if (allowDecimals && abs(value - value.roundToLong()) > 0.005) {
        PricingEngine.formatMoney(value, usePersianDigits = false, allowDecimals = true).replace(",", "")
    } else {
        value.roundToLong().toString()
    }
}
