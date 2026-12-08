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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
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
import com.example.model.FundingRecord
import com.example.model.FundingSourceType
import com.example.ui.components.DiagonalHatchedCard
import com.example.ui.components.FintechIconTile
import com.example.ui.components.FintechSurfaceCard
import com.example.ui.components.FrostedBentoContainer
import com.example.ui.components.GlowingSquircleFab
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.MiniGradientProgressBar
import com.example.ui.components.MockupRadii
import com.example.ui.components.RadioDotCapsuleChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.ThousandsSeparatorTransformation
import com.example.ui.theme.LocalHeroGradientColors
import com.example.ui.theme.MockupPastelApricot
import com.example.ui.theme.MockupPeriwinkleSoft
import kotlin.math.roundToInt

private data class FundingShareSlice(
    val sourceType: FundingSourceType,
    val label: String,
    val amount: Double,
    val percent: Float,
    val color: Color
)

@Composable
fun FundingScreen(
    records: List<FundingRecord>,
    defaultCurrency: CurrencyUnit,
    usePersianDigits: Boolean,
    onSaveFunding: (
        id: Long,
        title: String,
        sourceType: FundingSourceType,
        principalText: String,
        monthsText: String,
        interestRateText: String,
        paidInstallmentsText: String,
        receivedDate: String,
        note: String
    ) -> Boolean,
    onPayInstallment: (Long) -> Unit,
    onDeleteFunding: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSourceType by rememberSaveable { mutableStateOf<FundingSourceType?>(null) }
    var startDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var endDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<FundingRecord?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var pendingDeleteRecord by remember { mutableStateOf<FundingRecord?>(null) }

    // Filter by date range first so the Donut Chart mirrors the chosen date window
    val dateFilteredRecords = remember(records, startDateIso, endDateIso) {
        records.filter { rec ->
            val normDate = JalaliCalendar.normalizeDateString(rec.receivedDate)
            val matchesStart = startDateIso == null || (normDate.isNotEmpty() && normDate >= startDateIso!!)
            val matchesEnd = endDateIso == null || (normDate.isNotEmpty() && normDate <= endDateIso!!)
            matchesStart && matchesEnd
        }
    }

    val filteredRecords = remember(dateFilteredRecords, searchQuery, selectedSourceType) {
        dateFilteredRecords.filter { rec ->
            val matchesSource = selectedSourceType == null || rec.sourceType == selectedSourceType
            val q = searchQuery.trim()
            val normQ = PricingEngine.normalizeDigits(q)
            val matchesSearch = q.isEmpty() ||
                rec.title.contains(q, ignoreCase = true) ||
                rec.note.contains(q, ignoreCase = true) ||
                rec.receivedDate.contains(normQ)
            matchesSource && matchesSearch
        }
    }

    val currencyLabel = stringResource(defaultCurrency.labelRes)
    val allowDec = defaultCurrency == CurrencyUnit.USD

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("funding_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 172.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Funding Percentage Share Donut Chart + Date Range Filter (matching StoreExpensesScreen)
            item(key = "funding_share_donut") {
                FundingShareDonutCard(
                    records = dateFilteredRecords,
                    currencyLabel = currencyLabel,
                    allowDecimals = allowDec,
                    usePersianDigits = usePersianDigits,
                    startDateIso = startDateIso,
                    endDateIso = endDateIso,
                    selectedSourceType = selectedSourceType,
                    onPickStartDate = { pickingStartDate = true },
                    onPickEndDate = { pickingEndDate = true },
                    onClearDates = {
                        startDateIso = null
                        endDateIso = null
                    },
                    onToggleSourceType = { source ->
                        selectedSourceType = if (selectedSourceType == source) null else source
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                )
            }

            // 2. Search & Source Type Filters (همه / حقیقی / حقوقی)
            if (records.isNotEmpty()) {
                item(key = "funding_search") {
                    val hero = LocalHeroGradientColors.current
                    val fieldFill = if (hero.isDark) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.funding_search_hint)) },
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
                            .testTag("funding_search_input")
                    )
                }

                item(key = "funding_source_filters") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "src_all") {
                            RadioDotCapsuleChip(
                                label = stringResource(R.string.pos_category_all),
                                selected = selectedSourceType == null,
                                onClick = { selectedSourceType = null }
                            )
                        }
                        items(items = FundingSourceType.entries, key = { "src_${it.code}" }) { src ->
                            val selected = selectedSourceType == src
                            RadioDotCapsuleChip(
                                label = stringResource(src.labelRes),
                                selected = selected,
                                onClick = { selectedSourceType = if (selected) null else src }
                            )
                        }
                    }
                }
            }

            if (records.isEmpty()) {
                item(key = "funding_empty") {
                    FintechSurfaceCard(
                        cornerRadius = MockupRadii.FeatureCard,
                        contentPadding = PaddingValues(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .testTag("funding_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FintechIconTile(
                                icon = Icons.Rounded.AccountBalance,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                size = 56.dp,
                                cornerRadius = 12.dp
                            )
                            Text(
                                text = stringResource(R.string.funding_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.funding_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (filteredRecords.isEmpty()) {
                item(key = "funding_empty_filter") {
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
                                    selectedSourceType = null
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
                items(items = filteredRecords, key = { it.id }) { record ->
                    FundingRecordCard(
                        record = record,
                        usePersianDigits = usePersianDigits,
                        onPayInstallment = { onPayInstallment(record.id) },
                        onEdit = { editingRecord = record },
                        onDelete = { pendingDeleteRecord = record },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    )
                }
            }
        }

        // Bottom-right Add Funding FAB (visually pinned bottom-right matching StoreExpensesScreen)
        GlowingSquircleFab(
            onClick = { showCreateSheet = true },
            contentDescription = stringResource(R.string.funding_add_button),
            label = stringResource(R.string.funding_add_fab_label),
            icon = Icons.Rounded.Add,
            modifier = Modifier
                .align(AbsoluteAlignment.BottomRight)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .testTag("funding_add_button")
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

    if (showCreateSheet || editingRecord != null) {
        FundingEditorSheet(
            initialRecord = editingRecord,
            currency = editingRecord?.currency ?: defaultCurrency,
            usePersianDigits = usePersianDigits,
            onDismiss = {
                showCreateSheet = false
                editingRecord = null
            },
            onSave = { id, title, sourceType, principalText, monthsText, interestText, paidText, date, note ->
                val ok = onSaveFunding(
                    id,
                    title,
                    sourceType,
                    principalText,
                    monthsText,
                    interestText,
                    paidText,
                    date,
                    note
                )
                if (ok) {
                    showCreateSheet = false
                    editingRecord = null
                }
                ok
            }
        )
    }

    pendingDeleteRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRecord = null },
            title = { Text(stringResource(R.string.confirm_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.confirm_delete_funding_body, target.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFunding(target.id)
                        pendingDeleteRecord = null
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
                TextButton(onClick = { pendingDeleteRecord = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun FundingShareDonutCard(
    records: List<FundingRecord>,
    currencyLabel: String,
    allowDecimals: Boolean,
    usePersianDigits: Boolean,
    startDateIso: String?,
    endDateIso: String?,
    selectedSourceType: FundingSourceType?,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit,
    onClearDates: () -> Unit,
    onToggleSourceType: (FundingSourceType) -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val palette = remember(hero.isDark) {
        if (hero.isDark) {
            listOf(
                Color(0xFFF4F4F5),
                Color(0xFF60A5FA),
                Color(0xFF34D399),
                Color(0xFFFBBF24),
                Color(0xFFA78BFA),
                Color(0xFF38BDF8)
            )
        } else {
            listOf(
                Color(0xFF18181B),
                Color(0xFF2563EB),
                Color(0xFF059669),
                Color(0xFFD97706),
                Color(0xFF7C3AED),
                Color(0xFF0284C7)
            )
        }
    }

    val totalPrincipal = remember(records) { records.sumOf { it.principalAmount } }
    val totalRemaining = remember(records) { records.sumOf { it.remainingAmount } }
    val activeCount = remember(records) { records.count { !it.isFullyPaid } }

    val slices = remember(records, totalPrincipal, palette) {
        if (totalPrincipal <= 0.0) {
            emptyList()
        } else {
            records
                .filter { it.principalAmount > 0.0 }
                .sortedByDescending { it.principalAmount }
                .mapIndexed { index, rec ->
                    FundingShareSlice(
                        sourceType = rec.sourceType,
                        label = rec.title.ifBlank { "فاند ${index + 1}" },
                        amount = rec.principalAmount,
                        percent = ((rec.principalAmount / totalPrincipal) * 100.0).toFloat(),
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
        modifier = modifier.testTag("funding_share_donut_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            text = stringResource(R.string.funding_share_chart_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.funding_active_count_format,
                                PricingEngine.formatCount(activeCount, usePersianDigits)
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
                            .testTag("funding_clear_date_filter")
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
                FundingDatePill(
                    label = stringResource(R.string.dashboard_from_date_label),
                    value = startDateIso?.let { JalaliCalendar.formatDateForDisplay(it, usePersianDigits) },
                    onClick = onPickStartDate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("funding_date_from_button")
                )
                FundingDatePill(
                    label = stringResource(R.string.dashboard_to_date_label),
                    value = endDateIso?.let { JalaliCalendar.formatDateForDisplay(it, usePersianDigits) },
                    onClick = onPickEndDate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("funding_date_to_button")
                )
            }

            if (slices.isEmpty()) {
                DiagonalHatchedCard(
                    cornerRadius = MockupRadii.Card,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("funding_donut_empty")
                ) {
                    Text(
                        text = stringResource(R.string.funding_share_empty),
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
                        .testTag("funding_donut_canvas")
                ) {
                    Canvas(modifier = Modifier.size(176.dp)) {
                        val strokeWidthPx = 24.dp.toPx()
                        val inset = strokeWidthPx / 2f
                        val arcSize = Size(
                            width = (size.width - strokeWidthPx).coerceAtLeast(1f),
                            height = (size.height - strokeWidthPx).coerceAtLeast(1f)
                        )
                        val topLeft = Offset(inset, inset)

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
                            val isDimmed = selectedSourceType != null && slice.sourceType != selectedSourceType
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

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.widthIn(max = 112.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.funding_total_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = PricingEngine.formatMoney(totalPrincipal, usePersianDigits, allowDecimals),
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

                // Remaining repayment caption pill
                Surface(
                    shape = RoundedCornerShape(MockupRadii.InputPill),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.funding_total_remaining),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${PricingEngine.formatMoney(totalRemaining, usePersianDigits, allowDecimals)} $currencyLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Legend rows per funding item
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slices.forEach { slice ->
                        val isSelected = selectedSourceType != null && slice.sourceType == selectedSourceType
                        val pctInt = slice.percent.roundToInt().coerceIn(0, 100)
                        val pctText = "${PricingEngine.formatCount(pctInt, usePersianDigits)}٪"
                        val amtText = "${PricingEngine.formatMoney(slice.amount, usePersianDigits, allowDecimals)} $currencyLabel"

                        Surface(
                            onClick = { onToggleSourceType(slice.sourceType) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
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
                                    text = "${slice.label} (${stringResource(slice.sourceType.labelRes)})",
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
                                        color = slice.color,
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
private fun FundingDatePill(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FundingRecordCard(
    record: FundingRecord,
    usePersianDigits: Boolean,
    onPayInstallment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val curLabel = stringResource(record.currency.labelRes)
    val allowDec = record.currency == CurrencyUnit.USD
    val principalStr = PricingEngine.formatMoney(record.principalAmount, usePersianDigits, allowDec)
    val totalRepayStr = PricingEngine.formatMoney(record.totalRepaymentAmount, usePersianDigits, allowDec)
    val monthlyStr = PricingEngine.formatMoney(record.monthlyInstallmentAmount, usePersianDigits, allowDec)
    val remainingStr = PricingEngine.formatMoney(record.remainingAmount, usePersianDigits, allowDec)
    val monthsStr = PricingEngine.formatCount(record.safeMonths, usePersianDigits)
    val paidStr = PricingEngine.formatCount(record.safePaidInstallments, usePersianDigits)
    val interestStr = PricingEngine.formatPercent(record.interestRatePercent, usePersianDigits)
    val progress = record.safePaidInstallments.toFloat() / record.safeMonths.toFloat()

    var expanded by rememberSaveable(record.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "funding_chevron"
    )

    val tileBg = when {
        hero.isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
        record.sourceType == FundingSourceType.LEGAL_ENTITY -> MockupPeriwinkleSoft
        else -> MockupPastelApricot
    }
    val tileInk = if (hero.isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF1F2430)

    FintechSurfaceCard(
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("funding_card_${record.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintechIconTile(
                    icon = if (record.sourceType == FundingSourceType.LEGAL_ENTITY) {
                        Icons.Rounded.Business
                    } else {
                        Icons.Rounded.Person
                    },
                    tint = tileInk,
                    containerColor = tileBg,
                    size = 42.dp,
                    cornerRadius = MockupRadii.IconTile
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPillBadge(
                            text = stringResource(record.sourceType.labelRes),
                            backgroundColor = hero.mintBadgeBg,
                            contentColor = hero.mintBadgeInk
                        )
                        StatusPillBadge(
                            text = if (record.isFullyPaid) {
                                stringResource(R.string.funding_fully_paid_badge)
                            } else {
                                stringResource(R.string.funding_months_badge_format, monthsStr)
                            },
                            backgroundColor = if (record.isFullyPaid) {
                                Color(0xFF10B981).copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (record.isFullyPaid) {
                                Color(0xFF047857)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$remainingStr $curLabel",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (record.isFullyPaid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "$paidStr / $monthsStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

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
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.funding_paid_progress_format, paidStr, monthsStr),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.funding_interest_badge_format, interestStr),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        MiniGradientProgressBar(
                            progress = progress,
                            startColor = MaterialTheme.colorScheme.primary,
                            height = 7.dp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FundingMetricBox(
                            label = stringResource(R.string.funding_amount_label),
                            value = "$principalStr $curLabel",
                            modifier = Modifier.weight(1f)
                        )
                        FundingMetricBox(
                            label = stringResource(R.string.funding_monthly_label),
                            value = "$monthlyStr $curLabel",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.funding_total_repay_label)}: $totalRepayStr $curLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (record.receivedDate.isNotBlank()) {
                            Text(
                                text = JalaliCalendar.formatDateForDisplay(record.receivedDate, usePersianDigits),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (record.note.isNotBlank()) {
                        Text(
                            text = record.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!record.isFullyPaid) {
                            Button(
                                onClick = onPayInstallment,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("funding_pay_installment_${record.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.funding_pay_one_installment),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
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
                }
            }
        }
    }
}

@Composable
private fun FundingMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FundingEditorSheet(
    initialRecord: FundingRecord?,
    currency: CurrencyUnit,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        title: String,
        sourceType: FundingSourceType,
        principalText: String,
        monthsText: String,
        interestRateText: String,
        paidInstallmentsText: String,
        receivedDate: String,
        note: String
    ) -> Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialRecord?.title.orEmpty()) }
    var sourceType by remember { mutableStateOf(initialRecord?.sourceType ?: FundingSourceType.INDIVIDUAL) }
    var principalText by remember {
        mutableStateOf(
            initialRecord?.principalAmount?.takeIf { it > 0.0 }?.toLong()?.toString().orEmpty()
        )
    }
    var monthsText by remember {
        mutableStateOf((initialRecord?.installmentMonths ?: 12).toString())
    }
    var interestText by remember {
        mutableStateOf(
            initialRecord?.interestRatePercent?.let {
                if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()
            } ?: "0"
        )
    }
    var paidText by remember {
        mutableStateOf((initialRecord?.paidInstallments ?: 0).toString())
    }
    var receivedDate by remember {
        mutableStateOf(
            initialRecord?.receivedDate?.takeIf { it.isNotBlank() }
                ?: JalaliCalendar.today().toIsoLikeString()
        )
    }
    var note by remember { mutableStateOf(initialRecord?.note.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    val previewRecord = remember(principalText, monthsText, interestText) {
        val p = PricingEngine.parseAmount(principalText)
        val m = PricingEngine.parseAmount(monthsText).toInt().coerceAtLeast(1)
        val r = PricingEngine.parseAmount(interestText).coerceAtLeast(0.0)
        FundingRecord(
            title = "",
            principalAmount = p,
            installmentMonths = m,
            interestRatePercent = r,
            currency = currency
        )
    }
    val curLabel = stringResource(currency.labelRes)
    val allowDec = currency == CurrencyUnit.USD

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
                text = if (initialRecord == null) {
                    stringResource(R.string.funding_add_button)
                } else {
                    stringResource(R.string.funding_edit_title)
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
                label = { Text(stringResource(R.string.funding_title_label)) },
                placeholder = { Text(stringResource(R.string.funding_title_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("funding_title_input")
            )

            // Source Type Toggle: حقیقی vs حقوقی
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.funding_source_type_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FundingSourceType.entries.forEach { option ->
                        val selected = sourceType == option
                        FilterChip(
                            selected = selected,
                            onClick = { sourceType = option },
                            shape = RoundedCornerShape(50),
                            leadingIcon = {
                                Icon(
                                    imageVector = if (option == FundingSourceType.LEGAL_ENTITY) {
                                        Icons.Rounded.Business
                                    } else {
                                        Icons.Rounded.Person
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(option.labelRes),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("funding_source_${option.code.lowercase()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = principalText,
                onValueChange = {
                    principalText = it
                    showError = false
                },
                label = { Text("${stringResource(R.string.funding_amount_label)} ($curLabel)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = remember(usePersianDigits) {
                    ThousandsSeparatorTransformation(usePersianDigits)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("funding_amount_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = monthsText,
                    onValueChange = {
                        monthsText = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.funding_months_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("funding_months_input")
                )
                OutlinedTextField(
                    value = interestText,
                    onValueChange = { interestText = it },
                    label = { Text(stringResource(R.string.funding_interest_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("funding_interest_input")
                )
            }

            // Live Calculation Preview Box
            if (previewRecord.principalAmount > 0.0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.funding_monthly_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${PricingEngine.formatMoney(previewRecord.monthlyInstallmentAmount, usePersianDigits, allowDec)} $curLabel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.funding_total_repay_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${PricingEngine.formatMoney(previewRecord.totalRepaymentAmount, usePersianDigits, allowDec)} $curLabel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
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
                    text = "${stringResource(R.string.funding_date_label)}: ${JalaliCalendar.formatDateForDisplay(receivedDate, usePersianDigits)}"
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.funding_note_label)) },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (showError) {
                Text(
                    text = stringResource(R.string.funding_error_required),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val saved = onSave(
                        initialRecord?.id ?: 0L,
                        title,
                        sourceType,
                        principalText,
                        monthsText,
                        interestText,
                        paidText,
                        receivedDate,
                        note
                    )
                    if (!saved) showError = true
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("funding_save_button")
            ) {
                Text(
                    text = stringResource(R.string.funding_save_button),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDateIso = receivedDate,
            usePersianDigits = usePersianDigits,
            onDismiss = { showDatePicker = false },
            onDateSelected = { receivedDate = it }
        )
    }
}
