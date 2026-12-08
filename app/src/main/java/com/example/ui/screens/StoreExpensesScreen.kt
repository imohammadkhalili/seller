package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.PaymentGateway
import com.example.model.StoreExpense
import com.example.ui.components.DiagonalHatchedCard
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.GlowingSquircleFab
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.MockupRadii
import com.example.ui.components.RadioDotCapsuleChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.ThousandsSeparatorTransformation
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.MockupPastelApricot
import com.example.ui.theme.MockupPastelPink
import com.example.ui.theme.MockupPastelYellow
import com.example.ui.theme.MockupPeriwinkleSoft
import kotlin.math.roundToInt

private data class ExpenseCategorySlice(
    val categoryKey: String?,
    val label: String,
    val amount: Double,
    val percent: Float,
    val color: Color
)

@Composable
fun StoreExpensesScreen(
    expenses: List<StoreExpense>,
    paymentGateways: List<PaymentGateway>,
    defaultCurrency: CurrencyUnit,
    usePersianDigits: Boolean,
    onSaveExpense: (
        id: Long,
        title: String,
        category: String,
        amountText: String,
        expenseDate: String,
        paymentGatewayName: String,
        note: String
    ) -> Boolean,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var startDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var endDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<StoreExpense?>(null) }
    var pendingDeleteExpense by remember { mutableStateOf<StoreExpense?>(null) }

    val existingCategories = remember(expenses) {
        expenses.map { it.category.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    // Filter by date range first so the Donut Chart reflects the chosen date window
    val dateFilteredExpenses = remember(expenses, startDateIso, endDateIso) {
        expenses.filter { exp ->
            val normDate = JalaliCalendar.normalizeDateString(exp.expenseDate)
            val matchesStart = startDateIso == null || (normDate.isNotEmpty() && normDate >= startDateIso!!)
            val matchesEnd = endDateIso == null || (normDate.isNotEmpty() && normDate <= endDateIso!!)
            matchesStart && matchesEnd
        }
    }

    val filteredExpenses = remember(dateFilteredExpenses, searchQuery, selectedCategory) {
        dateFilteredExpenses.filter { exp ->
            val matchesCat = selectedCategory == null ||
                exp.category.trim().equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim()
            val normQ = PricingEngine.normalizeDigits(q)
            val matchesSearch = q.isEmpty() ||
                exp.title.contains(q, ignoreCase = true) ||
                exp.category.contains(q, ignoreCase = true) ||
                exp.note.contains(q, ignoreCase = true) ||
                exp.expenseDate.contains(normQ)
            matchesCat && matchesSearch
        }
    }

    val uncategorizedLabel = stringResource(R.string.expenses_uncategorized)
    val currencyLabel = stringResource(defaultCurrency.labelRes)
    val allowDec = defaultCurrency == CurrencyUnit.USD

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("store_expenses_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 172.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Expense Percentage Share Donut Chart + Date Range Filter (Hero summary card removed)
            item(key = "expenses_share_donut") {
                ExpenseShareDonutCard(
                    expenses = dateFilteredExpenses,
                    uncategorizedLabel = uncategorizedLabel,
                    currencyLabel = currencyLabel,
                    allowDecimals = allowDec,
                    usePersianDigits = usePersianDigits,
                    startDateIso = startDateIso,
                    endDateIso = endDateIso,
                    selectedCategory = selectedCategory,
                    onPickStartDate = { pickingStartDate = true },
                    onPickEndDate = { pickingEndDate = true },
                    onClearDates = {
                        startDateIso = null
                        endDateIso = null
                    },
                    onToggleCategory = { catKey ->
                        if (catKey != null) {
                            selectedCategory = if (selectedCategory == catKey) null else catKey
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                )
            }

            // 2. Search & Category Filters
            if (expenses.isNotEmpty()) {
                item(key = "expenses_search") {
                    val hero = LocalHeroGradientColors.current
                    val fieldFill = if (hero.isDark) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.expenses_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.action_reset),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = fieldFill,
                            unfocusedContainerColor = fieldFill,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = hero.glassBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .testTag("expenses_search_input")
                    )
                }

                if (existingCategories.isNotEmpty()) {
                    item(key = "expenses_categories") {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "cat_all") {
                                RadioDotCapsuleChip(
                                    label = stringResource(R.string.pos_category_all),
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null }
                                )
                            }
                            items(items = existingCategories, key = { "cat_$it" }) { cat ->
                                val selected = selectedCategory == cat
                                RadioDotCapsuleChip(
                                    label = cat,
                                    selected = selected,
                                    onClick = { selectedCategory = if (selected) null else cat }
                                )
                            }
                        }
                    }
                }
            }

            if (expenses.isEmpty()) {
                item(key = "expenses_empty") {
                    FintechSurfaceCard(
                        cornerRadius = MockupRadii.FeatureCard,
                        contentPadding = PaddingValues(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .testTag("expenses_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FintechIconTile(
                                icon = Icons.Rounded.RequestQuote,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                size = 56.dp,
                                cornerRadius = 12.dp
                            )
                            Text(
                                text = stringResource(R.string.expenses_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.expenses_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (filteredExpenses.isEmpty()) {
                item(key = "expenses_empty_filter") {
                    FintechSurfaceCard(
                        cornerRadius = MockupRadii.FeatureCard,
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.empty_filter_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = null
                                    startDateIso = null
                                    endDateIso = null
                                }
                            ) {
                                Text(stringResource(R.string.action_clear_filters))
                            }
                        }
                    }
                }
            } else {
                items(items = filteredExpenses, key = { it.id }) { expense ->
                    StoreExpenseCard(
                        expense = expense,
                        usePersianDigits = usePersianDigits,
                        onEdit = { editingExpense = expense },
                        onDelete = { pendingDeleteExpense = expense },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    )
                }
            }
        }

        // Bottom-right Add Expense FAB (visually pinned to bottom-right regardless of RTL)
        GlowingSquircleFab(
            onClick = { showCreateSheet = true },
            contentDescription = stringResource(R.string.expenses_add_button),
            label = stringResource(R.string.expenses_add_fab_label),
            icon = Icons.Rounded.Add,
            modifier = Modifier
                .align(AbsoluteAlignment.BottomRight)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .testTag("expenses_add_button")
        )
    }

    if (pickingStartDate) {
        JalaliDatePickerDialog(
            initialDateIso = startDateIso ?: JalaliCalendar.today().toIsoLikeString(),
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingStartDate = false },
            onDateSelected = { picked ->
                startDateIso = picked
                if (endDateIso != null && endDateIso!! < picked) {
                    endDateIso = picked
                }
            }
        )
    }

    if (pickingEndDate) {
        JalaliDatePickerDialog(
            initialDateIso = endDateIso ?: startDateIso ?: JalaliCalendar.today().toIsoLikeString(),
            usePersianDigits = usePersianDigits,
            onDismiss = { pickingEndDate = false },
            onDateSelected = { picked ->
                endDateIso = picked
                if (startDateIso != null && startDateIso!! > picked) {
                    startDateIso = picked
                }
            }
        )
    }

    if (showCreateSheet || editingExpense != null) {
        StoreExpenseEditorSheet(
            initialExpense = editingExpense,
            existingCategories = existingCategories,
            currency = editingExpense?.currency ?: defaultCurrency,
            usePersianDigits = usePersianDigits,
            onDismiss = {
                showCreateSheet = false
                editingExpense = null
            },
            onSave = { id, title, category, amountText, date, note ->
                val ok = onSaveExpense(id, title, category, amountText, date, "", note)
                if (ok) {
                    showCreateSheet = false
                    editingExpense = null
                }
                ok
            }
        )
    }

    pendingDeleteExpense?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteExpense = null },
            title = { Text(stringResource(R.string.confirm_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.confirm_delete_expense_body, target.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(target.id)
                        pendingDeleteExpense = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteExpense = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ExpenseShareDonutCard(
    expenses: List<StoreExpense>,
    uncategorizedLabel: String,
    currencyLabel: String,
    allowDecimals: Boolean,
    usePersianDigits: Boolean,
    startDateIso: String?,
    endDateIso: String?,
    selectedCategory: String?,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit,
    onClearDates: () -> Unit,
    onToggleCategory: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val palette = remember(hero.isDark, primaryColor, secondaryColor, tertiaryColor, errorColor) {
        if (hero.isDark) {
            listOf(
                Color(0xFFF4F4F5),
                Color(0xFF60A5FA),
                Color(0xFF34D399),
                Color(0xFFFBBF24),
                Color(0xFFF87171),
                Color(0xFFA78BFA),
                Color(0xFF38BDF8),
                Color(0xFFFB923C)
            )
        } else {
            listOf(
                Color(0xFF18181B),
                Color(0xFF2563EB),
                Color(0xFF059669),
                Color(0xFFD97706),
                Color(0xFFDC2626),
                Color(0xFF7C3AED),
                Color(0xFF0284C7),
                Color(0xFFEA580C)
            )
        }
    }

    val totalAmount = remember(expenses) { expenses.sumOf { it.amount } }
    val slices = remember(expenses, totalAmount, uncategorizedLabel, palette) {
        if (totalAmount <= 0.0) {
            emptyList()
        } else {
            expenses
                .groupBy { it.category.trim().ifEmpty { "" } }
                .entries
                .map { (rawKey, list) ->
                    val sum = list.sumOf { it.amount }
                    Triple(
                        rawKey.ifEmpty { null },
                        rawKey.ifEmpty { uncategorizedLabel },
                        sum
                    )
                }
                .filter { it.third > 0.0 }
                .sortedByDescending { it.third }
                .mapIndexed { index, (catKey, label, amount) ->
                    ExpenseCategorySlice(
                        categoryKey = catKey,
                        label = label,
                        amount = amount,
                        percent = ((amount / totalAmount) * 100.0).toFloat(),
                        color = palette[index % palette.size]
                    )
                }
        }
    }

    val hasDateFilter = startDateIso != null || endDateIso != null

    FrostedBentoContainer(
        cornerRadius = MockupRadii.FeatureCard,
        warmCornerGlow = true,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag("expenses_share_donut_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FintechIconTile(
                        icon = Icons.Rounded.DonutLarge,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 38.dp,
                        cornerRadius = MockupRadii.IconTile
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.expenses_share_chart_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.expenses_count_format,
                                PricingEngine.formatCount(expenses.size, usePersianDigits)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (hasDateFilter) {
                    Surface(
                        onClick = onClearDates,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("expenses_clear_date_filter")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear_filters),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_clear_filters),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Date Range Filter Row (From / To)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseDatePill(
                    label = stringResource(R.string.dashboard_from_date_label),
                    value = startDateIso?.let { JalaliCalendar.formatDateForDisplay(it, usePersianDigits) },
                    onClick = onPickStartDate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expenses_date_from_button")
                )
                ExpenseDatePill(
                    label = stringResource(R.string.dashboard_to_date_label),
                    value = endDateIso?.let { JalaliCalendar.formatDateForDisplay(it, usePersianDigits) },
                    onClick = onPickEndDate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expenses_date_to_button")
                )
            }

            if (slices.isEmpty()) {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.Card,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expenses_donut_empty")
                ) {
                    Text(
                        text = stringResource(R.string.expenses_share_empty),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Circular Donut Chart
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("expenses_donut_canvas")
                ) {
                    Canvas(modifier = Modifier.size(176.dp)) {
                        val strokeWidthPx = 24.dp.toPx()
                        val inset = strokeWidthPx / 2f
                        val arcSize = Size(
                            width = (size.width - strokeWidthPx).coerceAtLeast(1f),
                            height = (size.height - strokeWidthPx).coerceAtLeast(1f)
                        )
                        val topLeft = Offset(inset, inset)

                        // Subtle background ring
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidthPx)
                        )

                        val gapDeg = if (slices.size > 1) 2.5f else 0f
                        var currentStart = -90f
                        slices.forEach { slice ->
                            val rawSweep = (slice.percent / 100f) * 360f
                            val sweep = (rawSweep - gapDeg).coerceAtLeast(1.2f)
                            val isDimmed = selectedCategory != null && slice.categoryKey != selectedCategory
                            drawArc(
                                color = if (isDimmed) slice.color.copy(alpha = 0.25f) else slice.color,
                                startAngle = currentStart + gapDeg / 2f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                            )
                            currentStart += rawSweep
                        }
                    }

                    // Center Total Amount
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.widthIn(max = 112.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.expenses_total_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = PricingEngine.formatMoney(totalAmount, usePersianDigits, allowDecimals),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currencyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Category Share Legend Rows
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slices.forEach { slice ->
                        val isSelected = selectedCategory != null && slice.categoryKey == selectedCategory
                        val pctInt = slice.percent.roundToInt().coerceIn(0, 100)
                        val pctText = "${PricingEngine.formatCount(pctInt, usePersianDigits)}٪"
                        val amtText = "${PricingEngine.formatMoney(slice.amount, usePersianDigits, allowDecimals)} $currencyLabel"

                        Surface(
                            onClick = { onToggleCategory(slice.categoryKey) },
                            enabled = slice.categoryKey != null,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = amtText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = slice.color.copy(alpha = if (hero.isDark) 0.22f else 0.12f)
                                ) {
                                    Text(
                                        text = pctText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (hero.isDark) slice.color else slice.color,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseDatePill(
    label: String,
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = !value.isNullOrBlank()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MockupRadii.InputPill),
        color = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (active) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = stringResource(R.string.cd_open_calendar),
                tint = if (active) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (active) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StoreExpenseCard(
    expense: StoreExpense,
    usePersianDigits: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(expense.currency.labelRes)
    val allowDec = expense.currency == CurrencyUnit.USD
    val amountStr = PricingEngine.formatMoney(expense.amount, usePersianDigits, allowDec)
    val dateStr = if (expense.expenseDate.isNotBlank()) {
        JalaliCalendar.formatDateForDisplay(expense.expenseDate, usePersianDigits)
    } else ""

    var expanded by rememberSaveable(expense.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "expense_chevron"
    )

    val tilePalette = listOf(MockupPastelPink, MockupPastelApricot, MockupPastelYellow, MockupPeriwinkleSoft)
    val tileBg = if (hero.isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        tilePalette[((expense.id % tilePalette.size).toInt()).coerceAtLeast(0)]
    }
    val tileInk = if (hero.isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF1F2430)

    FintechSurfaceCard(
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("expense_card_${expense.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintechIconTile(
                    icon = Icons.Rounded.RequestQuote,
                    tint = tileInk,
                    containerColor = tileBg,
                    size = 40.dp,
                    cornerRadius = MockupRadii.IconTile
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (expense.category.isNotBlank()) {
                        StatusPillBadge(
                            text = expense.category,
                            backgroundColor = hero.growthMintBg,
                            contentColor = hero.growthMintInk
                        )
                    }
                }

                Text(
                    text = "$amountStr $curLabel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1
                )

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(R.string.cd_expand_details),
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
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (dateStr.isNotBlank()) {
                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_item),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (expense.note.isNotBlank()) {
                        Text(
                            text = expense.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StoreExpenseEditorSheet(
    initialExpense: StoreExpense?,
    existingCategories: List<String>,
    currency: CurrencyUnit,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        title: String,
        category: String,
        amountText: String,
        expenseDate: String,
        note: String
    ) -> Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialExpense?.title.orEmpty()) }
    var category by remember { mutableStateOf(initialExpense?.category.orEmpty()) }
    var amountText by remember {
        mutableStateOf(
            initialExpense?.amount?.takeIf { it > 0.0 }?.toLong()?.toString().orEmpty()
        )
    }
    var expenseDate by remember {
        mutableStateOf(
            initialExpense?.expenseDate?.takeIf { it.isNotBlank() }
                ?: JalaliCalendar.today().toIsoLikeString()
        )
    }
    var note by remember { mutableStateOf(initialExpense?.note.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    val curLabel = stringResource(currency.labelRes)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = com.example.ui.theme.LocalHeroGradientColors.current.sheetScrim,
        shape = RoundedCornerShape(
            topStart = com.example.ui.components.MockupRadii.SheetTop,
            topEnd = com.example.ui.components.MockupRadii.SheetTop
        ),
        dragHandle = { com.example.ui.components.MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialExpense == null) {
                    stringResource(R.string.expenses_add_button)
                } else {
                    stringResource(R.string.expenses_edit_title)
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    showError = false
                },
                label = { Text(stringResource(R.string.expenses_title_label)) },
                placeholder = { Text(stringResource(R.string.expenses_title_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    showError = false
                },
                label = { Text("${stringResource(R.string.expenses_amount_label)} ($curLabel)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = remember(usePersianDigits) {
                    ThousandsSeparatorTransformation(usePersianDigits)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text(stringResource(R.string.expenses_category_label)) },
                placeholder = { Text(stringResource(R.string.expenses_category_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_category_input")
            )

            if (existingCategories.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    existingCategories.take(8).forEach { cat ->
                        FilterChip(
                            selected = category.trim().equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            shape = RoundedCornerShape(50),
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.expenses_date_label)}: ${JalaliCalendar.formatDateForDisplay(expenseDate, usePersianDigits)}"
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.expenses_note_label)) },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (showError) {
                Text(
                    text = stringResource(R.string.expenses_error_required),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val saved = onSave(
                        initialExpense?.id ?: 0L,
                        title,
                        category,
                        amountText,
                        expenseDate,
                        note
                    )
                    if (!saved) showError = true
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("expense_save_button")
            ) {
                Text(
                    text = stringResource(R.string.expenses_save_button),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDateIso = expenseDate,
            usePersianDigits = usePersianDigits,
            onDismiss = { showDatePicker = false },
            onDateSelected = { expenseDate = it }
        )
    }
}
