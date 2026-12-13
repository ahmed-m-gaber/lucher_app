package com.lucher.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lucher.launcher.data.repository.AppItem
import com.lucher.launcher.ui.theme.LucherColors

@Composable
fun SheetActionRow(
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LucherColors.Black)
            .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = if (isDestructive) LucherColors.Danger else LucherColors.TextPrimary
        )
    }
}

@Composable
fun RenameAppDialog(
    app: AppItem,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit
) {
    var text by remember(app.packageName) { mutableStateOf(app.displayName) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(LucherColors.SurfaceDark)
                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(18.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "Rename ${app.originalLabel}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(app.originalLabel, color = LucherColors.TextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LucherColors.TextPrimary,
                    unfocusedBorderColor = LucherColors.BorderSubtle,
                    cursorColor = LucherColors.TextPrimary,
                    focusedTextColor = LucherColors.TextPrimary,
                    unfocusedTextColor = LucherColors.TextPrimary,
                    focusedContainerColor = LucherColors.Black,
                    unfocusedContainerColor = LucherColors.Black
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { onSave(null) }) {
                    Text("Reset", color = LucherColors.TextSecondary)
                }
                Row {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = LucherColors.TextSecondary)
                    }
                    TextButton(onClick = { onSave(text) }) {
                        Text("Save", color = LucherColors.TextPrimary)
                    }
                }
            }
        }
    }
}
