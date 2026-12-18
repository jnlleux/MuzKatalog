package kz.student.muzkatalog.ui.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.Playlist
import kz.student.muzkatalog.ui.theme.Spacing

/**
 * «Плейлистке қосу» төменгі терезесі. Әр жолда белгі (✓): басса – трек қосылады
 * немесе алынады, өзгеріс Room-ға бірден жазылады. Сондықтан «Сақтау» батырмасы керек емес.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    state: AddToPlaylistUiState,
    onToggle: (Long) -> Unit,
    onCreate: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val track = state.track ?: return
    var showCreate by rememberSaveable { mutableStateOf(false) }

    // Фон пен көлеңкені өзіміз береміз: әйтпесе Material күлгін реңк қосады
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Text(
                text = stringResource(R.string.add_to_playlist),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = Spacing.l)
            )
            Text(
                text = track.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = Spacing.l)
            )
            if (state.playlists.isEmpty()) {
                Text(
                    text = stringResource(R.string.add_sheet_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(Spacing.l)
                )
            }
            LazyColumn(Modifier.padding(top = Spacing.s)) {
                items(state.playlists, key = { it.id }) { playlist ->
                    PlaylistCheckRow(
                        playlist = playlist,
                        checked = playlist.id in state.selectedIds,
                        onToggle = { onToggle(playlist.id) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.s, vertical = Spacing.s),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { showCreate = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text(stringResource(R.string.playlist_new), Modifier.padding(start = Spacing.s))
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.add_sheet_done)) }
            }
        }
    }

    if (showCreate) {
        PlaylistNameDialog(onConfirm = onCreate, onDismiss = { showCreate = false })
    }
}

/** Бүкіл жол – бір чекбокс: басу аймағы үлкен, TalkBack «белгіленген» деп оқиды. */
@Composable
private fun PlaylistCheckRow(playlist: Playlist, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        CoverMosaic(playlist.coverUrls, Spacing.artworkRow)
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.album_meta_tracks, playlist.trackCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // onCheckedChange = null: басуды жолдың өзі өңдейді
        Checkbox(checked = checked, onCheckedChange = null)
    }
}
