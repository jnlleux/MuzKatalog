package kz.student.muzkatalog.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
fun CodeRoute(
    onBack: () -> Unit,
    viewModel: CodeViewModel = viewModel(factory = CodeViewModel.Factory)
) {
    CodeScreen(
        state = viewModel.state,
        onCodeChange = viewModel::onCodeChange,
        onSubmit = viewModel::submit,
        onResend = viewModel::resend,
        onBack = onBack
    )
}

/** Поштаға келген кодты енгізу беті. */
@Composable
fun CodeScreen(
    state: CodeUiState,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onResend: () -> Unit,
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
            ScreenTopBar(title = stringResource(R.string.auth_code_title), onBack = onBack)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = Spacing.contentMaxWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.l, vertical = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m)
                ) {
                    Text(
                        text = stringResource(R.string.auth_code_body, state.email.trim()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AuthTextField(
                        value = state.code,
                        onValueChange = onCodeChange,
                        label = R.string.auth_code_label,
                        error = state.error,
                        keyboardType = KeyboardType.Number,
                        onDone = onSubmit
                    )
                    Button(
                        onClick = onSubmit,
                        enabled = state.canSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Spacing.iconLarge)
                    ) {
                        Text(
                            stringResource(if (state.isLoading) R.string.auth_code_checking else R.string.auth_code_confirm)
                        )
                    }
                    TextButton(
                        onClick = onResend,
                        enabled = state.canResend,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (state.secondsLeft > 0) {
                                stringResource(R.string.auth_code_resend_wait, state.secondsLeft)
                            } else {
                                stringResource(R.string.auth_code_resend)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Код, қате")
@Composable
private fun CodePreview() {
    MuzKatalogTheme {
        CodeScreen(
            state = CodeUiState("aigerim@example.com", "123456", R.string.auth_error_code, secondsLeft = 42),
            onCodeChange = {}, onSubmit = {}, onResend = {}, onBack = {}
        )
    }
}
