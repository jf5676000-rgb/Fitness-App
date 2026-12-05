@file:OptIn(ExperimentalMaterial3Api::class)

package io.pulsefit.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfType

/** Confirmation dialog in the product's own dress (destructive actions). */
@Composable
fun PfConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PfColors.SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = { Text(title, style = PfType.title, color = PfColors.TextPrimary) },
        text = { Text(message, style = PfType.body, color = PfColors.TextSecondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirmLabel,
                    style = PfType.label,
                    color = if (destructive) PfColors.Danger else PfColors.Accent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, style = PfType.label, color = PfColors.TextSecondary)
            }
        },
    )
}

/** Bottom sheet container used by "Modifier les objectifs" and filters. */
@Composable
fun PfBottomSheet(
    sheetState: SheetState,
    onDismiss: () -> Unit,
    title: String,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PfColors.Surface,
        scrimColor = PfColors.Scrim,
        dragHandle = { PfSheetHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(title, style = PfType.title, color = PfColors.TextPrimary)
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun PfSheetHandle() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Box(
            Modifier
                .width(36.dp)
                .height(4.dp)
                .background(PfColors.Outline, RoundedCornerShape(999.dp)),
        )
    }
}

/** Numeric field used in the goals sheet, themed to the product. */
@Composable
fun PfNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    isError: Boolean = false,
    supportingText: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { new ->
            if (new.length <= 6 && new.all { it.isDigit() }) onValueChange(new)
        },
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = PfType.caption, color = PfColors.TextSecondary) },
        suffix = suffix?.let { { Text(it, style = PfType.caption, color = PfColors.TextDisabled) } },
        isError = isError,
        supportingText = supportingText?.let {
            { Text(it, style = PfType.caption, color = if (isError) PfColors.Danger else PfColors.TextDisabled) }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = PfColors.SurfaceElevated,
            unfocusedContainerColor = PfColors.SurfaceElevated,
            errorContainerColor = PfColors.SurfaceElevated,
            focusedBorderColor = PfColors.Accent,
            unfocusedBorderColor = PfColors.Outline,
            errorBorderColor = PfColors.Danger,
            cursorColor = PfColors.Accent,
            focusedTextColor = PfColors.TextPrimary,
            unfocusedTextColor = PfColors.TextPrimary,
            errorTextColor = PfColors.TextPrimary,
            focusedLabelColor = PfColors.TextSecondary,
            unfocusedLabelColor = PfColors.TextSecondary,
        ),
    )
}

/** Vertical spacing helper used between sheet fields. */
@Composable
fun FieldGap() = Spacer(Modifier.height(12.dp))
