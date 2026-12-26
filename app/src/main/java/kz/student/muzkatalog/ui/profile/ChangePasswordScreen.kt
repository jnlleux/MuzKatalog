package kz.student.muzkatalog.ui.profile

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.ui.auth.AuthTextField
import kz.student.muzkatalog.ui.auth.validatePassword
import kz.student.muzkatalog.ui.auth.validateRepeat
import kz.student.muzkatalog.ui.components.ScreenTopBar
import kz.student.muzkatalog.ui.theme.Spacing

@Composable
fun ChangePasswordRoute(
    onClose: () -> Unit,
    viewModel: ChangePasswordViewModel = viewModel(factory = ChangePasswordViewModel.Factory)
) {
    val state = viewModel.state
    val context = LocalContext.current
    val doneText = stringResource(R.string.profile_password_changed)
    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            Toast.makeText(context, doneText, Toast.LENGTH_SHORT).show()
            onClose()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        ScreenTopBar(title = stringResource(R.string.profile_change_password), onBack = onClose)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = Spacing.contentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.l, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.s)
            ) {
                AuthTextField(
                    value = state.current,
                    onValueChange = viewModel::onCurrentChange,
                    label = R.string.profile_current_password,
                    error = state.currentError,
                    isPassword = true
                )
                AuthTextField(
                    value = state.new,
                    onValueChange = viewModel::onNewChange,
                    label = R.string.profile_new_password,
                    // Қайталау өрісіне өткенде ғана қысқа екенін ескертеміз
                    error = state.newError ?: if (state.repeat.isNotEmpty()) validatePassword(state.new) else null,
                    hint = R.string.auth_password_hint,
                    isPassword = true
                )
                AuthTextField(
                    value = state.repeat,
                    onValueChange = viewModel::onRepeatChange,
                    label = R.string.profile_new_password_repeat,
                    // Теріп болғанша (ұзындығы жеткенше) қате көрсетпейміз
                    error = if (state.repeat.length >= state.new.length) validateRepeat(state.new, state.repeat) else null,
                    isPassword = true,
                    onDone = viewModel::submit
                )
                Button(
                    onClick = viewModel::submit,
                    enabled = state.canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Spacing.iconLarge)
                ) { Text(stringResource(R.string.profile_save_password)) }
            }
        }
    }
}
