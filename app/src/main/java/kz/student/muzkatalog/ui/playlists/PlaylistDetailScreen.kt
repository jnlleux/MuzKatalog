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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toClockText
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.playable
import kz.student.muzkatalog.ui.components.listDuration
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

@Composable
fun PlaylistDetailRoute(
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onTogglePause: () -> Unit,
    onGoToSearch: () -> Unit,
    onBack: () -> Unit,
    viewModel: PlaylistDetailViewModel = viewModel(factory = PlaylistDetailViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            Modifier.padding(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Spacer(Modifier.weight(1f))
            if (state is PlaylistDetailUiState.Content) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.playlist_delete))
                }
            }
        }
        when (val s = state) {
            PlaylistDetailUiState.Loading -> FullScreenLoading()
            PlaylistDetailUiState.NotFound -> StateMessage(
                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                title = stringResource(R.string.playlist_not_found_title),
                body = stringResource(R.string.playlist_not_found_body),
                actionLabel = stringResource(R.string.back),
                onAction = onBack
            )
            is PlaylistDetailUiState.Content -> {
                PlaylistContent(
                    state = s,
                    playerState = playerState,
                    onPlayTrack = { onPlay(it, s.tracks.playable()) },
                    onTogglePause = onTogglePause,
                    onRemove = viewModel::removeTrack,
                    onGoToSearch = onGoToSearch
                )
                if (confirmDelete) {
                    DeletePlaylistDialog(
                        name = s.name,
                        onConfirm = {
                            viewModel.deletePlaylist()
                            onBack()
                        },
                        onDismiss = { confirmDelete = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistContent(
    state: PlaylistDetailUiState.Content,
    playerState: PlayerState,
    onPlayTrack: (Track) -> Unit,
    onTogglePause: () -> Unit,
    onRemove: (Long) -> Unit,
    onGoToSearch: () -> Unit
) {
    val currentId = playerState.track?.id
    val playlistIsCurrent = state.tracks.any { it.id == currentId }
    val isPlaying = playlistIsCurrent && playerState.isPlaying

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = Spacing.xl)
        ) {
            item(key = "header") {
                Column(Modifier.padding(horizontal = Spacing.l)) {
                    CoverMosaic(state.tracks.mapNotNull { it.artworkUrl }.distinct().take(4), Spacing.artworkAlbum)
                    Spacer(Modifier.height(Spacing.l))
                    Text(
                        text = state.name,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.album_meta_tracks, state.tracks.size),
                        style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(Spacing.l))
                    if (state.tracks.isNotEmpty()) {
                        Button(
                            onClick = {
                                if (playlistIsCurrent && !playerState.hasError) onTogglePause()
                                else state.tracks.firstOrNull { it.canPlay }?.let(onPlayTrack)
                            },
                            enabled = state.tracks.any { it.canPlay },
                            modifier = Modifier.heightIn(min = Spacing.iconLarge)
                        ) {
                            Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(Spacing.s))
                            Text(stringResource(if (isPlaying) R.string.album_pause else R.string.album_play))
                        }
                        Spacer(Modifier.height(Spacing.s))
                    }
                }
            }
            if (state.tracks.isEmpty()) {
                item(key = "empty") {
                    StateMessage(
                        icon = Icons.AutoMirrored.Outlined.QueueMusic,
                        title = stringResource(R.string.playlist_empty_title),
                        body = stringResource(R.string.playlist_empty_body),
                        actionLabel = stringResource(R.string.go_to_search),
                        onAction = onGoToSearch
                    )
                }
            }
            items(state.tracks, key = { it.id }) { track ->
                PlaylistTrackRow(
                    track = track,
                    playerState = playerState.takeIf { track.id == currentId },
                    onClick = { onPlayTrack(track) },
                    onRemove = { onRemove(track.id) }
                )
            }
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    track: Track,
    playerState: PlayerState?,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .clickable(
                enabled = track.canPlay,
                onClickLabel = stringResource(R.string.track_play_action),
                onClick = onClick
            )
            .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Artwork(url = track.artworkUrl, modifier = Modifier.size(Spacing.artworkRow))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = when {
                playerState?.hasError == true -> stringResource(R.string.player_error)
                playerState?.isPlaying == true -> stringResource(R.string.track_now_playing)
                !track.canPlay -> stringResource(R.string.track_no_preview)
                else -> track.artistName
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val trailing = if (playerState != null && playerState.durationMs > 0) {
            (playerState.durationMs - playerState.positionMs).toClockText()
        } else {
            track.listDuration()
        }
        Text(trailing, style = MaterialTheme.typography.bodySmall.merge(TabularNumbers), color = muted)
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = stringResource(R.string.playlist_remove_track, track.name),
                tint = muted
            )
        }
    }
}
