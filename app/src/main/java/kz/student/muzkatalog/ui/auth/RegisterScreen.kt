package kz.student.muzkatalog.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.ui.components.ScreenTopBar
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Spacing

@Composable
fun RegisterRoute(
    onBack: () -> Unit,
    onCodeSent: (String) -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = RegisterViewModel.Factory)
) {
    val needsCode = viewModel.state.needsCode
    LaunchedEffect(needsCode) {
        if (needsCode) {
            onCodeSent(viewModel.state.value(RegisterField.EMAIL))
            viewModel.onCodeScreenOpened()
        }
    }
    RegisterScreen(
        state = viewModel.state,
        onChange = viewModel::onChange,
        onBlur = viewModel::onBlur,
        onSubmit = viewModel::submit,
        onBack = onBack
    )
}

@Composable
fun RegisterScreen(
    state: RegisterUiState,
    onChange: (RegisterField, String) -> Unit,
    onBlur: (RegisterField) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .dawn(MaterialTheme.colorScheme.background)
                .systemBarsPadding()
                .imePadding()
        ) {
            ScreenTopBar(title = stringResource(R.string.auth_register), onBack = onBack)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = Spacing.contentMaxWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.l, vertical = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s)
                ) {
                    Text(
                        text = stringResource(R.string.auth_register_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AuthTextField(
                        value = state.value(RegisterField.NAME),
                        onValueChange = { onChange(RegisterField.NAME, it) },
                        label = R.string.auth_name,
                        error = state.visibleError(RegisterField.NAME),
                        onBlur = { onBlur(RegisterField.NAME) }
                    )
                    AuthTextField(
                        value = state.value(RegisterField.EMAIL),
                        onValueChange = { onChange(RegisterField.EMAIL, it) },
                        label = R.string.auth_email,
                        error = state.visibleError(RegisterField.EMAIL),
                        keyboardType = KeyboardType.Email,
                        onBlur = { onBlur(RegisterField.EMAIL) }
                    )
                    AuthTextField(
                        value = state.value(RegisterField.PASSWORD),
                        onValueChange = { onChange(RegisterField.PASSWORD, it) },
                        label = R.string.auth_password,
                        error = state.visibleError(RegisterField.PASSWORD),
                        hint = R.string.auth_password_hint,
                        isPassword = true,
                        onBlur = { onBlur(RegisterField.PASSWORD) }
                    )
                    AuthTextField(
                        value = state.value(RegisterField.REPEAT),
                        onValueChange = { onChange(RegisterField.REPEAT, it) },
                        label = R.string.auth_password_repeat,
                        error = state.visibleError(RegisterField.REPEAT),
                        isPassword = true,
                        onBlur = { onBlur(RegisterField.REPEAT) },
                        onDone = onSubmit
                    )
                    Spacer(Modifier.height(Spacing.s))
                    state.failure?.let {
                        Text(
                            text = stringResource(it),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = onSubmit,
                        enabled = state.canSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Spacing.iconLarge)
                    ) {
                        Text(
                            stringResource(if (state.isLoading) R.string.auth_creating else R.string.auth_create_account)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.auth_have_account),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onBack) { Text(stringResource(R.string.auth_login)) }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Тіркелу")
@Composable
private fun RegisterPreview() {
    MuzKatalogTheme {
        RegisterScreen(RegisterUiState(), onChange = { _, _ -> }, onBlur = {}, onSubmit = {}, onBack = {})
    }
}
