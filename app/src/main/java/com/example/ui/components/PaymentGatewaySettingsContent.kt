package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PricingEngine
import com.example.model.PaymentGateway

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentGatewaySettingsContent(
    gateways: List<PaymentGateway>,
    usePersianDigits: Boolean,
    onToggleGateway: (id: String, enabled: Boolean) -> Unit,
    onUpdateFee: (id: String, feePercent: Double) -> Unit,
    onAddCustomGateway: (name: String, feePercent: Double) -> Boolean,
    onDeleteCustomGateway: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingFeeGateway by remember { mutableStateOf<PaymentGateway?>(null) }
    var pendingDeleteGateway by remember { mutableStateOf<PaymentGateway?>(null) }
    var newGatewayName by remember { mutableStateOf("") }
    var newGatewayFeeText by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_gateways_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gateways.forEach { gw ->
                PaymentGatewaySettingsRow(
                    gateway = gw,
                    usePersianDigits = usePersianDigits,
                    onToggle = { enabled -> onToggleGateway(gw.id, enabled) },
                    onEditFee = { editingFeeGateway = gw },
                    onDelete = { pendingDeleteGateway = gw }
                )
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            modifier = Modifier.padding(vertical = 2.dp)
        )

        // Inline Add Custom Payment Gateway Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_gateway_add_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newGatewayName,
                        onValueChange = { newGatewayName = it.take(40) },
                        label = { Text(stringResource(R.string.settings_gateway_name_label)) },
                        placeholder = { Text(stringResource(R.string.settings_gateway_name_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CreditCard,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("settings_new_gateway_name_input")
                    )

                    OutlinedTextField(
                        value = newGatewayFeeText,
                        onValueChange = { raw ->
                            newGatewayFeeText = PricingEngine.sanitizeNumericInput(
                                raw = raw,
                                allowDecimal = true,
                                maxLength = 5
                            )
                        },
                        label = { Text(stringResource(R.string.settings_gateway_fee_label)) },
                        placeholder = { Text(if (usePersianDigits) "۰" else "0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("settings_new_gateway_fee_input")
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val fee = PricingEngine.parseAmount(newGatewayFeeText).coerceIn(0.0, 100.0)
                        if (onAddCustomGateway(newGatewayName, fee)) {
                            newGatewayName = ""
                            newGatewayFeeText = ""
                        }
                    },
                    enabled = newGatewayName.trim().isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_add_gateway_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_gateway_add_button),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    editingFeeGateway?.let { gw ->
        GatewayFeeEditDialog(
            gateway = gw,
            usePersianDigits = usePersianDigits,
            onDismiss = { editingFeeGateway = null },
            onSave = { newFee ->
                onUpdateFee(gw.id, newFee)
                editingFeeGateway = null
            }
        )
    }

    pendingDeleteGateway?.let { gw ->
        AlertDialog(
            onDismissRequest = { pendingDeleteGateway = null },
            title = { Text(stringResource(R.string.confirm_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.confirm_delete_gateway_body, gw.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomGateway(gw.id)
                        pendingDeleteGateway = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.action_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteGateway = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PaymentGatewaySettingsRow(
    gateway: PaymentGateway,
    usePersianDigits: Boolean,
    onToggle: (Boolean) -> Unit,
    onEditFee: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val hasFee = gateway.feePercent > 0.0
    val feeLabel = if (hasFee) {
        stringResource(
            R.string.settings_gateway_fee_badge_format,
            PricingEngine.formatPercent(gateway.feePercent, usePersianDigits)
        )
    } else {
        stringResource(R.string.settings_gateway_fee_free)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (gateway.isEnabled) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_gateway_row_${gateway.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (gateway.isEnabled) 1f else 0.55f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = gateway.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (hasFee) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onEditFee)
                        .testTag("settings_gateway_fee_chip_${gateway.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = if (hasFee) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = feeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasFee) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_gateway_delete_${gateway.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Switch(
                checked = gateway.isEnabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("settings_gateway_switch_${gateway.id}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GatewayFeeEditDialog(
    gateway: PaymentGateway,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val presetFees = remember { listOf(0.0, 0.5, 1.0, 1.5, 2.0, 3.0, 5.0) }
    var feeText by remember(gateway.id) {
        mutableStateOf(
            if (gateway.feePercent > 0.0) {
                PricingEngine.formatPercent(gateway.feePercent, usePersianDigits = false)
            } else {
                ""
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.settings_gateway_edit_fee_title, gateway.name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presetFees.forEach { preset ->
                        val parsedNow = PricingEngine.parseAmount(feeText)
                        val label = "${PricingEngine.formatPercent(preset, usePersianDigits)}٪"
                        FilterChip(
                            selected = parsedNow == preset,
                            onClick = {
                                feeText = if (preset == 0.0) {
                                    "0"
                                } else {
                                    PricingEngine.formatPercent(preset, usePersianDigits = false)
                                }
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (preset > 0.0) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                selectedLabelColor = if (preset > 0.0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = feeText,
                    onValueChange = { raw ->
                        feeText = PricingEngine.sanitizeNumericInput(
                            raw = raw,
                            allowDecimal = true,
                            maxLength = 5
                        )
                    },
                    label = { Text(stringResource(R.string.settings_gateway_fee_label)) },
                    placeholder = { Text(if (usePersianDigits) "مثلاً ۱٫۵" else "e.g. 1.5") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Percent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gateway_fee_dialog_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = PricingEngine.parseAmount(feeText).coerceIn(0.0, 100.0)
                    onSave(parsed)
                },
                modifier = Modifier.testTag("gateway_fee_dialog_save_button")
            ) {
                Text(stringResource(R.string.settings_gateway_save_fee))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
