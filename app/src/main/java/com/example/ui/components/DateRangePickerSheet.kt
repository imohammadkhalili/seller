package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DateRangePickerSheet(
    initialStartDate: String,
    initialEndDate: String,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onApply: (startDate: String, endDate: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isSingleDay by remember(initialStartDate, initialEndDate) {
        mutableStateOf(
            JalaliCalendar.normalizeDateString(initialStartDate) ==
                JalaliCalendar.normalizeDateString(initialEndDate)
        )
    }
    var startDate by remember(initialStartDate) {
        mutableStateOf(JalaliCalendar.normalizeDateString(initialStartDate))
    }
    var endDate by remember(initialEndDate) {
        mutableStateOf(JalaliCalendar.normalizeDateString(initialEndDate))
    }
    // In range mode, alternating clicks pick start then end seamlessly
    var pickingEndNext by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = com.example.ui.theme.LocalHeroGradientColors.current.sheetScrim,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(
            topStart = MockupRadii.SheetTop,
            topEnd = MockupRadii.SheetTop
        ),
        dragHandle = { MinimalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.date_range_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Mode toggle: Single Specific Day vs Date Range
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = isSingleDay,
                    onClick = {
                        isSingleDay = true
                        endDate = startDate
                        pickingEndNext = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("date_range_mode_single")
                ) {
                    Text(stringResource(R.string.date_range_mode_single))
                }
                SegmentedButton(
                    selected = !isSingleDay,
                    onClick = {
                        isSingleDay = false
                        pickingEndNext = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("date_range_mode_between")
                ) {
                    Text(stringResource(R.string.date_range_mode_between))
                }
            }

            // Quick Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AssistChip(
                    onClick = {
                        val t = JalaliCalendar.today().toIsoLikeString()
                        isSingleDay = true
                        startDate = t
                        endDate = t
                        pickingEndNext = false
                    },
                    label = { Text(stringResource(R.string.date_preset_today)) },
                    modifier = Modifier.testTag("date_preset_today")
                )
                AssistChip(
                    onClick = {
                        val y = JalaliCalendar.daysAgo(1).toIsoLikeString()
                        isSingleDay = true
                        startDate = y
                        endDate = y
                        pickingEndNext = false
                    },
                    label = { Text(stringResource(R.string.date_preset_yesterday)) },
                    modifier = Modifier.testTag("date_preset_yesterday")
                )
                AssistChip(
                    onClick = {
                        isSingleDay = false
                        startDate = JalaliCalendar.daysAgo(2).toIsoLikeString()
                        endDate = JalaliCalendar.today().toIsoLikeString()
                        pickingEndNext = false
                    },
                    label = { Text(stringResource(R.string.date_preset_last_3)) },
                    modifier = Modifier.testTag("date_preset_last_3")
                )
                AssistChip(
                    onClick = {
                        isSingleDay = false
                        startDate = JalaliCalendar.daysAgo(6).toIsoLikeString()
                        endDate = JalaliCalendar.today().toIsoLikeString()
                        pickingEndNext = false
                    },
                    label = { Text(stringResource(R.string.date_preset_last_7)) },
                    modifier = Modifier.testTag("date_preset_last_7")
                )
                AssistChip(
                    onClick = {
                        isSingleDay = false
                        startDate = JalaliCalendar.daysAgo(29).toIsoLikeString()
                        endDate = JalaliCalendar.today().toIsoLikeString()
                        pickingEndNext = false
                    },
                    label = { Text(stringResource(R.string.date_preset_last_30)) },
                    modifier = Modifier.testTag("date_preset_last_30")
                )
            }

            // Selected Date / Range Summary Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val startDisplay = JalaliCalendar.formatDateForDisplay(startDate, usePersianDigits)
                val endDisplay = JalaliCalendar.formatDateForDisplay(endDate, usePersianDigits)

                Surface(
                    onClick = { pickingEndNext = false },
                    shape = MaterialTheme.shapes.medium,
                    color = if (!pickingEndNext) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (!pickingEndNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isSingleDay) {
                                stringResource(R.string.date_range_day_label)
                            } else {
                                stringResource(R.string.date_range_start_label)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = startDisplay,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!isSingleDay) {
                    Surface(
                        onClick = { pickingEndNext = true },
                        shape = MaterialTheme.shapes.medium,
                        color = if (pickingEndNext) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (pickingEndNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.date_range_end_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = endDisplay,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Interactive Visual Shamsi Calendar Grid
            JalaliCalendarGrid(
                selectedStartIso = startDate,
                selectedEndIso = if (isSingleDay) startDate else endDate,
                usePersianDigits = usePersianDigits,
                onDayClicked = { pickedIso ->
                    if (isSingleDay) {
                        startDate = pickedIso
                        endDate = pickedIso
                    } else if (!pickingEndNext) {
                        startDate = pickedIso
                        if (pickedIso > endDate) endDate = pickedIso
                        pickingEndNext = true
                    } else {
                        if (pickedIso < startDate) {
                            endDate = startDate
                            startDate = pickedIso
                        } else {
                            endDate = pickedIso
                        }
                        pickingEndNext = false
                    }
                }
            )

            Button(
                onClick = {
                    val finalStart = JalaliCalendar.normalizeDateString(startDate)
                    val finalEnd = if (isSingleDay) {
                        finalStart
                    } else {
                        JalaliCalendar.normalizeDateString(endDate)
                    }
                    onApply(finalStart, finalEnd)
                    onDismiss()
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("date_range_apply_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_apply_range),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
