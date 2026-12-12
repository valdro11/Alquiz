package com.alkostream.alquiz.ui.nickname

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkostream.alquiz.R
import com.alkostream.alquiz.data.model.NicknameError
import com.alkostream.alquiz.ui.theme.*

@StringRes
private fun NicknameError.messageRes(): Int = when (this) {
    NicknameError.TOO_SHORT -> R.string.nickname_error_too_short
    NicknameError.TOO_LONG -> R.string.nickname_error_too_long
    NicknameError.INVALID_CHARS -> R.string.nickname_error_invalid_chars
    NicknameError.NOT_ALLOWED -> R.string.nickname_error_not_allowed
}

@Composable
fun NicknameScreen(vm: NicknameViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgDeep)))
            .systemBarsPadding()
            .imePadding()
    ) {
        Column(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("👤", fontSize = 56.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.nickname_title),
                color = TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.nickname_subtitle),
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = state.input,
                onValueChange = vm::onInput,
                singleLine = true,
                label = { Text(stringResource(R.string.nickname_hint)) },
                isError = state.error != null,
                supportingText = {
                    state.error?.let { Text(stringResource(it.messageRes())) }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.submit() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = NeonPurple,
                    unfocusedBorderColor = TextSecondary,
                    focusedLabelColor = NeonPurple,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = NeonPurple,
                    errorBorderColor = WrongRed,
                    errorLabelColor = WrongRed,
                    errorSupportingTextColor = WrongRed,
                    errorTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            TextButton(onClick = vm::suggest) {
                Text(stringResource(R.string.nickname_suggest), color = ElectricBlue)
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = vm::submit,
                enabled = !state.saving,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    stringResource(R.string.nickname_start),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}