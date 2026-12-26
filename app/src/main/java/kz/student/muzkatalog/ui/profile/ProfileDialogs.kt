package kz.student.muzkatalog.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.AppTheme
import kz.student.muzkatalog.ui.auth.AuthTextField
import kz.student.muzkatalog.ui.auth.NAME_MAX
import kz.student.muzkatalog.ui.auth.validateName
import kz.student.muzkatalog.ui.theme.Spacing

@Composable
fun RenameDialog(currentName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(NAME_MAX) },
                label = { Text(stringResource(R.string.auth_name)) },
                singleLine = true,
                supportingText = { Text(stringResource(R.string.playlist_name_counter, name.length, NAME_MAX)) }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(name)
                    onDismiss()
                },
                enabled = validateName(name) == null
            ) { Text(stringResource(R.string.profile_save)) }
        },
        dismissButton = { CancelButton(onDismiss) }
    )
}

/** Таңдау бірден қолданылады, сондықтан бөлек «Сақтау» жоқ. */
@Composable
fun ThemeDialog(selected: AppTheme, onSelect: (AppTheme) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_theme)) },
        text = {
            Column {
                AppTheme.entries.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Spacing.iconLarge)
                            .selectable(
                                selected = theme == selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(theme)
                                    onDismiss()
                                }
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
                    ) {
                        // onClick = null: басуды бүкіл жол қабылдайды
                        RadioButton(selected = theme == selected, onClick = null)
                        Text(stringResource(theme.label()), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { CancelButton(onDismiss) }
    )
}

@Composable
fun ConfirmDialog(
    @StringRes title: Int,
    @StringRes body: Int,
    @StringRes confirm: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) { Text(stringResource(confirm), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { CancelButton(onDismiss) }
    )
}

/** Қайтарылмайтын әрекет, сондықтан құпия сөзбен расталады. */
@Composable
fun DeleteAccountDialog(
    @StringRes error: Int?,
    isDeleting: Boolean,
    onPasswordChange: () -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    // remember: құпия сөз экран күйімен бірге дискіге сақталмауы керек
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_delete_account_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(stringResource(R.string.profile_delete_account_body))
                AuthTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onPasswordChange()
                    },
                    label = R.string.auth_password,
                    error = error,
                    isPassword = true,
                    onDone = { if (password.isNotEmpty()) onConfirm(password) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }, enabled = password.isNotEmpty() && !isDeleting) {
                Text(
                    text = stringResource(R.string.profile_delete_account_confirm),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = { CancelButton(onDismiss) }
    )
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.cancel)) }
}
