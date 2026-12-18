package kz.student.muzkatalog.ui.playlists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.Playlist
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Spacing

@Composable
fun PlaylistsRoute(
    onPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistsViewModel = viewModel(factory = PlaylistsViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlaylistsScreen(
        state = state,
        onCreate = viewModel::createPlaylist,
        onDelete = viewModel::deletePlaylist,
        onPlaylistClick = onPlaylistClick,
        modifier = modifier
    )
}

@Composable
fun PlaylistsScreen(
    state: PlaylistsUiState,
    onCreate: (String) -> Boolean,
    onDelete: (Long) -> Unit,
    onPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    // Диалог күйі экран бұрылғанда да сақталады (rememberSaveable)
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Playlist?>(null) }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxSize()
        ) {
            // Бос күйде «Жаңа плейлист» ортадағы батырмада тұр, екі рет көрсетпейміз
            Header(showCreate = state is PlaylistsUiState.Content, onCreateClick = { showCreate = true })
            when (state) {
                PlaylistsUiState.Loading -> FullScreenLoading()
                PlaylistsUiState.Empty -> StateMessage(
                    icon = Icons.Outlined.LibraryMusic,
                    title = stringResource(R.string.playlists_empty_title),
                    body = stringResource(R.string.playlists_empty_body),
                    actionLabel = stringResource(R.string.playlist_new),
                    onAction = { showCreate = true }
                )
                is PlaylistsUiState.Content -> LazyColumn(
                    contentPadding = PaddingValues(bottom = Spacing.xl)
                ) {
                    items(state.playlists, key = { it.id }) { playlist ->
                        PlaylistRow(
                            playlist = playlist,
                            onClick = { onPlaylistClick(playlist.id) },
                            onDeleteClick = { deleting = playlist }
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        PlaylistNameDialog(onConfirm = onCreate, onDismiss = { showCreate = false })
    }
    deleting?.let { playlist ->
        DeletePlaylistDialog(
            name = playlist.name,
            onConfirm = { onDelete(playlist.id) },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun Header(showCreate: Boolean, onCreateClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.s)
            .heightIn(min = Spacing.iconLarge),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.nav_playlists),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (showCreate) {
            Button(onClick = onCreateClick) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(Spacing.s))
                Text(stringResource(R.string.playlist_new))
            }
        }
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, onClick: () -> Unit, onDeleteClick: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .clickable(onClick = onClick)
            .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        CoverMosaic(playlist.coverUrls, Spacing.artworkPlaylist)
        Column(Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.album_meta_tracks, playlist.trackCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.playlist_actions, playlist.name)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_delete)) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onDeleteClick()
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Плейлисттер")
@Composable
private fun PlaylistsPreview() {
    MuzKatalogTheme {
        PlaylistsScreen(
            state = PlaylistsUiState.Content(
                listOf(
                    Playlist(1, "Жолға", 12),
                    Playlist(2, "Өте ұзын плейлист атауы бір жолға сыймай қысқарады", 0)
                )
            ),
            onCreate = { true }, onDelete = {}, onPlaylistClick = {}
        )
    }
}
