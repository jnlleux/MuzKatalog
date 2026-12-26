package kz.student.muzkatalog.ui.artist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.KuiHistory
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.playable
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.ScreenTopBar
import kz.student.muzkatalog.ui.kui.KuishiInfo
import kz.student.muzkatalog.ui.library.MusicRow
import kz.student.muzkatalog.ui.theme.Spacing

@Composable
fun ArtistRoute(
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onBack: () -> Unit,
    viewModel: ArtistViewModel = viewModel(factory = ArtistViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ArtistScreen(state, playerState, onPlay, viewModel::toggleFollow, onBack)
}

/** Орындаушы «арнасы»: фотосы, жазылу батырмасы және базадағы тректері. */
@Composable
fun ArtistScreen(
    state: ArtistUiState,
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFollow: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ScreenTopBar(title = "", onBack = onBack)
        if (state.tracks == null) FullScreenLoading() else ArtistContent(state, state.tracks, playerState, onPlay, onToggleFollow)
    }
}

@Composable
private fun ArtistContent(
    state: ArtistUiState,
    tracks: List<Track>,
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onToggleFollow: () -> Unit
) {
    val queue = remember(tracks) { tracks.playable() }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = Spacing.xl)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Artwork(
                        url = state.artist.imageUrl,
                        name = state.artist.name,
                        shape = CircleShape,
                        modifier = Modifier.size(Spacing.artistPhoto)
                    )
                    Spacer(Modifier.height(Spacing.l))
                    Text(
                        text = state.artist.name,
                        style = MaterialTheme.typography.displayMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = Spacing.l)
                            .semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.album_meta_tracks, tracks.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(Spacing.m))
                    if (state.isFollowed) {
                        FilledTonalButton(onClick = onToggleFollow) { Text(stringResource(R.string.artist_unfollow)) }
                    } else {
                        Button(onClick = onToggleFollow) { Text(stringResource(R.string.artist_follow)) }
                    }
                    Spacer(Modifier.height(Spacing.l))
                    // Тек күйшілерде бар: өмірі және күйлерінің тарихы
                    KuiHistory.of(state.artist.name)?.let { KuishiInfo(it, Modifier.padding(horizontal = Spacing.l)) }
                }
            }
            items(queue, key = { it.id }) { track ->
                MusicRow(
                    track = track,
                    license = null,
                    playerState = playerState.takeIf { it.track?.id == track.id },
                    onClick = { onPlay(track, queue) }
                ) {}
            }
        }
    }
}
