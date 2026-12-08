package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine

/**
 * Reusable interactive Persian (Shamsi / Jalali) calendar month grid.
 * Supports single-day selection and optional start..end range highlighting.
 */
@Composable
fun JalaliCalendarGrid(
    selectedStartIso: String,
    selectedEndIso: String = selectedStartIso,
    usePersianDigits: Boolean,
    onDayClicked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { JalaliCalendar.today() }
    val todayIso = remember(today) { today.toIsoLikeString() }
    val initialDate = remember(selectedStartIso) {
        JalaliCalendar.parseIso(selectedStartIso) ?: today
    }

    var displayedYear by remember(initialDate.year) { mutableIntStateOf(initialDate.year) }
    var displayedMonth by remember(initialDate.month) { mutableIntStateOf(initialDate.month) }

    val normStart = remember(selectedStartIso) { JalaliCalendar.normalizeDateString(selectedStartIso) }
    val normEnd = remember(selectedEndIso) { JalaliCalendar.normalizeDateString(selectedEndIso) }
    val rangeFirst = if (normStart <= normEnd) normStart else normEnd
    val rangeLast = if (normStart <= normEnd) normEnd else normStart

    val daysCount = remember(displayedYear, displayedMonth) {
        JalaliCalendar.daysInJalaliMonth(displayedYear, displayedMonth)
    }
    val leadingBlanks = remember(displayedYear, displayedMonth) {
        JalaliCalendar.firstDayOfWeekPersian(displayedYear, displayedMonth)
    }

    val monthTitle = remember(displayedYear, displayedMonth, usePersianDigits) {
        val yearStr = PricingEngine.formatCount(displayedYear, usePersianDigits)
        "${JalaliCalendar.monthName(displayedMonth)} $yearStr"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Month Navigation Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val (ny, nm) = JalaliCalendar.addMonths(displayedYear, displayedMonth, -1)
                        displayedYear = ny
                        displayedMonth = nm
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_prev_month_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.calendar_prev_month)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("calendar_month_title")
                    )
                    Text(
                        text = stringResource(R.string.date_preset_today),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                displayedYear = today.year
                                displayedMonth = today.month
                                onDayClicked(todayIso)
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("calendar_jump_today")
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        val (ny, nm) = JalaliCalendar.addMonths(displayedYear, displayedMonth, 1)
                        displayedYear = ny
                        displayedMonth = nm
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_next_month_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.calendar_next_month)
                    )
                }
            }

            // Weekday Headers (ش ی د س چ پ ج)
            Row(modifier = Modifier.fillMaxWidth()) {
                JalaliCalendar.persianWeekdayShortNames.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar Weeks Grid (7 columns)
            val totalCells = leadingBlanks + daysCount
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - leadingBlanks + 1
                            if (dayNum in 1..daysCount) {
                                val cellIso = JalaliCalendar.JalaliDate(
                                    displayedYear,
                                    displayedMonth,
                                    dayNum
                                ).toIsoLikeString()
                                val isEndpoint = cellIso == rangeFirst || cellIso == rangeLast
                                val isInRange = cellIso > rangeFirst && cellIso < rangeLast
                                val isToday = cellIso == todayIso
                                val dayLabel = PricingEngine.formatCount(dayNum, usePersianDigits)

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isEndpoint -> MaterialTheme.colorScheme.primary
                                                isInRange -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                        )
                                        .then(
                                            if (isToday && !isEndpoint) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { onDayClicked(cellIso) }
                                        .testTag("calendar_day_$dayNum")
                                ) {
                                    Text(
                                        text = dayLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isEndpoint || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isEndpoint -> MaterialTheme.colorScheme.onPrimary
                                            isInRange -> MaterialTheme.colorScheme.onPrimaryContainer
                                            col == 6 -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal dialog wrapping [JalaliCalendarGrid] for single Shamsi date selection (e.g., purchase date).
 */
@Composable
fun JalaliDatePickerDialog(
    initialDateIso: String,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.calendar_picker_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                JalaliCalendarGrid(
                    selectedStartIso = initialDateIso,
                    selectedEndIso = initialDateIso,
                    usePersianDigits = usePersianDigits,
                    onDayClicked = { pickedIso ->
                        onDateSelected(pickedIso)
                        onDismiss()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
