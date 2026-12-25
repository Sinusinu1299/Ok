package com.example.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.strings.LocalizedCopy
import com.example.ui.theme.StudioTheme

@Composable
fun HighBoostWarningDialog(
    targetTotalPercent: Int,
    copy: LocalizedCopy,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = StudioTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = palette.cautionAccent
            )
        },
        title = {
            Text(
                text = copy.warningTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = copy.warningBody(targetTotalPercent),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.cautionAccent,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("high_boost_confirm_btn")
            ) {
                Text(text = copy.warningConfirm)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("high_boost_cancel_btn")
            ) {
                Text(text = copy.warningCancel)
            }
        }
    )
}
