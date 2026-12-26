package kz.student.muzkatalog.ui.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Dp
import kz.student.muzkatalog.R
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.LayoutButton
import kz.student.muzkatalog.ui.components.rememberKazakhLayout
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.TabularNumbers

/**
 * Плейлист мұқабасы: 4 мұқаба болса – 2×2 мозаика, аз болса – біріншісі,
 * мүлде жоқ болса – белгіше. Безендіру, сондықтан TalkBack оқымайды.
 */
@Composable
fun CoverMosaic(urls: List<String>, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(Radius.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        when {
            urls.size >= 4 -> Column(Modifier.fillMaxSize()) {
                urls.chunked(2).take(2).forEach { row ->
                    Row(Modifier.weight(1f)) {
                        row.forEach { url ->
                            Artwork(url, Modifier.weight(1f).fillMaxSize(), shape = Radius.none)
                        }
                    }
                }
            }
            urls.isNotEmpty() -> Artwork(urls.first(), Modifier.fillMaxSize(), shape = Radius.none)
            else -> Icon(
                imageVector = Icons.AutoMirrored.Outlined.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Жаңа плейлист атауын сұрайтын диалог. Қате өріс астында жазылады,
 * ал «Жасау» батырмасы атау дұрыс болғанда ғана белсенді.
 * onConfirm true қайтарса – диалог жабылады.
 */
@Composable
fun PlaylistNameDialog(
    onConfirm: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    // Пайдаланушы жаза бастағанға дейін «Атауын жазыңыз» қатесін көрсетпейміз
    var touched by rememberSaveable { mutableStateOf(false) }
    val error = validatePlaylistName(name)
    val layout = rememberKazakhLayout()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playlist_new)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = layout.convert(it)
                    touched = true
                },
                label = { Text(stringResource(R.string.playlist_name_label)) },
                trailingIcon = { LayoutButton(layout) },
                keyboardOptions = KeyboardOptions(hintLocales = LocaleList("kk,ru")),
                singleLine = true,
                isError = touched && error != null,
                supportingText = {
                    val text = when {
                        error == PlaylistNameError.TOO_LONG ->
                            stringResource(R.string.playlist_name_too_long, PLAYLIST_NAME_MAX)
                        touched && error == PlaylistNameError.EMPTY ->
                            stringResource(R.string.playlist_name_empty)
                        else -> stringResource(R.string.playlist_name_counter, name.trim().length, PLAYLIST_NAME_MAX)
                    }
                    Text(text, style = MaterialTheme.typography.bodySmall.merge(TabularNumbers))
                },
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (onConfirm(name)) onDismiss() },
                enabled = error == null
            ) { Text(stringResource(R.string.playlist_create)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** Өшіруді растау: қайтарылмайтын әрекет, сондықтан міндетті түрде сұраймыз. */
@Composable
fun DeletePlaylistDialog(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playlist_delete_title, name)) },
        text = { Text(stringResource(R.string.playlist_delete_body)) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
