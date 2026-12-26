package kz.student.muzkatalog.ui.auth

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.ui.components.SunOrMoon
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.components.isDarkTheme
import kz.student.muzkatalog.ui.components.rememberThemeToggle
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing

@Composable
fun LoginRoute(
    onRegister: () -> Unit,
    onCodeSent: (String) -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)
) {
    val needsCode = viewModel.state.needsCode
    LaunchedEffect(needsCode) {
        if (needsCode) {
            onCodeSent(viewModel.state.email)
            viewModel.onCodeScreenOpened()
        }
    }
    LoginScreen(
        state = viewModel.state,
        onEmailChange = viewModel::onEmailChange,
        onEmailBlur = viewModel::onEmailBlur,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onRegister = onRegister,
        onToggleTheme = rememberThemeToggle()
    )
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onEmailBlur: () -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onRegister: () -> Unit,
    onToggleTheme: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .dawn(MaterialTheme.colorScheme.background, hasScene = true)
                .systemBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Spacing.contentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthScene(onToggleTheme)
                Surface(
                    color = glass(),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = Radius.panel,
                    modifier = Modifier.padding(Spacing.l)
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuthTextField(
                            value = state.email,
                            onValueChange = onEmailChange,
                            label = R.string.auth_email,
                            error = state.emailError,
                            keyboardType = KeyboardType.Email,
                            onBlur = onEmailBlur
                        )
                        Spacer(Modifier.height(Spacing.s))
                        AuthTextField(
                            value = state.password,
                            onValueChange = onPasswordChange,
                            label = R.string.auth_password,
                            error = state.passwordError,
                            isPassword = true,
                            onDone = onSubmit
                        )
                        Spacer(Modifier.height(Spacing.l))
                        Button(
                            onClick = onSubmit,
                            enabled = state.canSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(Spacing.iconLarge)
                        ) {
                            Text(stringResource(if (state.isLoading) R.string.auth_logging_in else R.string.auth_login))
                        }
                        Spacer(Modifier.height(Spacing.s))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.auth_no_account),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = onRegister) { Text(stringResource(R.string.auth_register)) }
                        }
                    }
                }
            }
        }
    }
}

/** Беттің жоғарғы жағы: логотип, ұран және күн не ай. */
@Composable
private fun AuthScene(onToggleTheme: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(Spacing.authScene)
            .padding(horizontal = Spacing.xl, vertical = Spacing.l)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                AppIcon(Modifier.size(Spacing.artworkRow))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(Spacing.l))
            Text(
                text = stringResource(if (isDarkTheme()) R.string.auth_slogan_night else R.string.auth_slogan_day),
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.semantics { heading() }
            )
        }
        SunOrMoon(
            size = Spacing.sun,
            onToggle = onToggleTheme,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = Spacing.s)
        )
    }
}

/**
 * Қолданба иконкасы. painterResource адаптивті mipmap-ты аша алмайды,
 * сондықтан оның екі қабатын (фоны мен белгісін) өзіміз қабаттаймыз.
 */
@Composable
fun AppIcon(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(Spacing.avatar)
            .clip(Radius.appIcon)
    ) {
        Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, Modifier.fillMaxSize())
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, Modifier.fillMaxSize())
    }
}

@Preview(showBackground = true, name = "Кіру, қате")
@Composable
private fun LoginPreview() {
    MuzKatalogTheme {
        LoginScreen(
            state = LoginUiState("aigerim@example.com", "12345678", passwordError = R.string.auth_error_credentials),
            onEmailChange = {}, onEmailBlur = {}, onPasswordChange = {}, onSubmit = {}, onRegister = {}, onToggleTheme = {}
        )
    }
}
