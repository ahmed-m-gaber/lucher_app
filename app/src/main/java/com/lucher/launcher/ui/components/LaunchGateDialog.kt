package com.lucher.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lucher.launcher.ui.LaunchChallenge
import com.lucher.launcher.ui.theme.LucherColors
import kotlinx.coroutines.delay

@Composable
fun LaunchGateDialog(
    challenge: LaunchChallenge,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    var input by remember(challenge) { mutableStateOf("") }
    var hasError by remember(challenge) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(challenge) {
        delay(80)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Dialog(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(LucherColors.SurfaceDark)
                .border(1.dp, LucherColors.BorderSubtle, RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Open ${challenge.appName}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = LucherColors.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Type the 4 digits below to continue",
                fontSize = 13.sp,
                color = LucherColors.TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = challenge.code.toCharArray().joinToString("  "),
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                color = LucherColors.TextPrimary,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = input,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }.take(4)
                    input = digitsOnly
                    hasError = false
                    if (digitsOnly.length == 4) {
                        if (digitsOnly == challenge.code) {
                            keyboardController?.hide()
                            onVerified()
                        } else {
                            hasError = true
                            input = ""
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 24.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    color = LucherColors.TextPrimary,
                    letterSpacing = 6.sp
                ),
                placeholder = {
                    Text(
                        text = "0000",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = LucherColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 24.sp,
                        letterSpacing = 6.sp
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = hasError,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LucherColors.TextPrimary,
                    unfocusedBorderColor = LucherColors.BorderSubtle,
                    errorBorderColor = LucherColors.Danger,
                    cursorColor = LucherColors.TextPrimary,
                    focusedContainerColor = LucherColors.Black,
                    unfocusedContainerColor = LucherColors.Black,
                    errorContainerColor = LucherColors.Black
                )
            )

            if (hasError) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Code did not match. Try again.",
                    fontSize = 12.sp,
                    color = LucherColors.Danger
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.End
            ) {
                TextButton(
                    onClick = {
                        keyboardController?.hide()
                        onDismiss()
                    }
                ) {
                    Text(
                        text = "Cancel",
                        color = LucherColors.TextSecondary
                    )
                }
            }
        }
    }
}
