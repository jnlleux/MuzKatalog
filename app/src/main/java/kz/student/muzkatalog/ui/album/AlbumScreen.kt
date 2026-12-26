package kz.student.muzkatalog.ui.album

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kz.student.muzkatalog.ui.components.listDuration
import kz.student.muzkatalog.ui.reviews.ratingLabel
import kz.student.muzkatalog.ui.reviews.RatingStars
import kz.student.muzkatalog.ui.reviews.RatingInput
import kz.student.muzkatalog.domain.model.Review
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toClockText
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.playable
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.OfflineBanner
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.components.body
import kz.student.muzkatalog.ui.components.brandColors
import kz.student.muzkatalog.ui.components.title
import kz.student.muzkatalog.ui.playlists.AddToPlaylistSheet
import kz.student.muzkatalog.ui.playlists.AddToPlaylistViewModel
import kz.student.muzkatalog.ui.theme.CoverColors
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

/** Stateful: альбом күйін ViewModel-ден, ойнату күйін сырттан (PlayerViewModel) алады. */
@Composable
fun AlbumRoute(
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onTogglePause: () -> Unit,
    onBack: () -> Unit,
    /** Рецензия бетін ашу: (альбом id, альдын ала таңдалған баға, 0 – таңдалмаған). */
    onWriteReview: (Long, Int) -> Unit,
    viewModel: AlbumViewModel = viewModel(factory = AlbumViewModel.Factory),
    addViewModel: AddToPlaylistViewModel = viewModel(factory = AddToPlaylistViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val addState by addViewModel.uiState.collectAsStateWithLifecycle()
    AlbumScreen(
        state = state,
        playerState = playerState,
        // Кезек – альбомның өзі: трек біткенде келесісі басталады
        onPlayTrack = { onPlay(it, (state as? AlbumUiState.Content)?.tracks.orEmpty().playable()) },
        onTogglePause = onTogglePause,
        onAddToPlaylist = addViewModel::open,
        onWriteReview = { rating -> (state as? AlbumUiState.Content)?.let { onWriteReview(it.album.id, rating) } },
        onRetry = viewModel::retry,
        onBack = onBack
    )
    AddToPlaylistSheet(
        state = addState,
        onToggle = addViewModel::toggle,
        onCreate = addViewModel::createAndAdd,
        onDismiss = addViewModel::close
    )
}

@Composable
fun AlbumScreen(
    state: AlbumUiState,
    playerState: PlayerState,
    onPlayTrack: (Track) -> Unit,
    onTogglePause: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onWriteReview: (Int) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    when (state) {
        AlbumUiState.Loading -> WithBackButton(onBack) { FullScreenLoading() }

        AlbumUiState.NotFound -> WithBackButton(onBack) {
            StateMessage(
                icon = Icons.Outlined.Album,
                title = stringResource(R.string.album_not_found_title),
                body = stringResource(R.string.album_not_found_body)
            )
        }

        is AlbumUiState.Error -> WithBackButton(onBack) {
            StateMessage(
                icon = Icons.Outlined.CloudOff,
                title = state.error.title(),
                body = state.error.body(),
                actionLabel = stringResource(R.string.retry),
                onAction = onRetry
            )
        }

        is AlbumUiState.Content -> AlbumContent(
            state, playerState, onPlayTrack, onTogglePause, onAddToPlaylist, onWriteReview, onRetry, onBack
        )
    }
}

/** Жүктелу мен қате күйлерінде де артқа қайтуға болады. */
@Composable
private fun WithBackButton(onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        BackButton(onBack, Modifier.padding(Spacing.xs))
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onBack, modifier = modifier) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
    }
}

@Composable
private fun AlbumContent(
    state: AlbumUiState.Content,
    playerState: PlayerState,
    onPlayTrack: (Track) -> Unit,
    onTogglePause: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onWriteReview: (Int) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val colors = brandColors()
    // Ойнап тұрған трек осы альбомдікі ме?
    val currentId = playerState.track?.id
    val albumIsCurrent = state.tracks.any { it.id == currentId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = Spacing.xl)
    ) {
        item(key = "header") {
            AlbumHeader(
                album = state.album,
                colors = colors,
                isPlaying = albumIsCurrent && playerState.isPlaying,
                canPlay = state.tracks.any { it.canPlay },
                onPlay = {
                    if (albumIsCurrent && !playerState.hasError) {
                        onTogglePause()
                    } else {
                        state.tracks.firstOrNull { it.canPlay }?.let(onPlayTrack)
                    }
                },
                onBack = onBack
            )
        }
        item(key = "progress") {
            // Биіктігі тұрақты: сызық пайда болғанда тізім секірмейді
            Box(Modifier.height(Spacing.xs).fillMaxWidth()) {
                if (state.isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        if (state.error != null) {
            item(key = "error") {
                if (state.tracks.isEmpty()) {
                    TracksUnavailable(onRetry)
                } else {
                    OfflineBanner(
                        onRetry,
                        Modifier
                            .widthIn(max = Spacing.contentMaxWidth)
                            .padding(horizontal = Spacing.l, vertical = Spacing.s)
                    )
                }
            }
        }
        item(key = "review") {
            AlbumReviewSection(
                review = state.review,
                onWriteReview = onWriteReview,
                modifier = Modifier
                    .widthIn(max = Spacing.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l, vertical = Spacing.s)
            )
        }
        itemsIndexed(state.tracks, key = { _, track -> track.id }) { index, track ->
            TrackItem(
                number = index + 1,
                track = track,
                albumArtist = state.album.artistName,
                playerState = playerState.takeIf { track.id == currentId },
                accent = colors.accentText,
                onClick = { onPlayTrack(track) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                modifier = Modifier.widthIn(max = Spacing.contentMaxWidth)
            )
        }
    }
}

/**
 * Рецензия блогы. Рецензия жоқ болса – бос жұлдыздар: басқан жұлдыз бағасымен
 * жазу беті ашылады (бір басумен баға қойылады). Бар болса – карточка және «Өзгерту».
 */
@Composable
private fun AlbumReviewSection(
    review: Review?,
    onWriteReview: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (review == null) {
        // Баға блогы экран ортасында тұрады (Figma: AlbumReviewSection, Has review=false)
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.review_your_rating),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() }
            )
            RatingInput(rating = 0, onRatingChange = onWriteReview)
            Text(
                text = stringResource(R.string.review_album_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = Radius.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(Modifier.padding(start = Spacing.l, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.m)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.review_your_review),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )
                    TextButton(onClick = { onWriteReview(0) }) {
                        Text(stringResource(R.string.review_edit))
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s)
                ) {
                    RatingStars(review.rating)
                    ratingLabel(review.rating)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (review.text.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        text = review.text,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = Spacing.m)
                    )
                }
            }
        }
    }
}

/** Беттің жоғарғы бөлігі мұқаба түсінің ашық реңкіне боялады (фирмалық ход). */
@Composable
private fun AlbumHeader(
    album: Album,
    colors: CoverColors,
    isPlaying: Boolean,
    canPlay: Boolean,
    onPlay: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(colors.soft),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(bottom = Spacing.xl)
        ) {
            BackButton(onBack, Modifier.padding(Spacing.xs))
            Row(
                modifier = Modifier.padding(horizontal = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.l)
            ) {
                Artwork(
                    url = album.artworkUrl,
                    shape = Radius.medium,
                    modifier = Modifier.size(Spacing.artworkAlbum)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = album.name,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        text = album.artistName,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = album.metaLine(),
                        style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(Spacing.l))
            Button(
                onClick = onPlay,
                enabled = canPlay,
                modifier = Modifier
                    .padding(horizontal = Spacing.l)
                    .heightIn(min = Spacing.iconLarge)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null
                )
                Spacer(Modifier.width(Spacing.s))
                Text(stringResource(if (isPlaying) R.string.album_pause else R.string.album_play))
            }
        }
    }
}

/** «Поп, 2018, 14 трек»: белгісіз мәндер көрсетілмейді. */
@Composable
private fun Album.metaLine(): String {
    val parts = listOfNotNull(
        genre,
        releaseYear?.toString(),
        trackCount?.let { stringResource(R.string.album_meta_tracks, it) }
    )
    return parts.joinToString(", ")
}

@Composable
private fun TracksUnavailable(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.album_tracks_offline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

/**
 * Трек жолы. Ойнап тұрған тректе нөмірдің орнында превью сақинасы,
 * ал оң жақта қалған уақыт тұрады (C бағытынан алынған идея).
 */
@Composable
private fun TrackItem(
    number: Int,
    track: Track,
    albumArtist: String,
    playerState: PlayerState?,
    accent: Color,
    onClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPreview = track.canPlay
    val isCurrent = playerState != null
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .clickable(
                enabled = hasPreview,
                onClickLabel = stringResource(R.string.track_play_action),
                onClick = onClick
            )
            .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Box(Modifier.width(Spacing.trackNumberWidth), contentAlignment = Alignment.Center) {
            when {
                playerState?.isLoading == true -> CircularProgressIndicator(
                    modifier = Modifier.size(Spacing.previewRing),
                    color = accent,
                    strokeWidth = Spacing.ringStroke
                )
                playerState != null && !playerState.hasError -> CircularProgressIndicator(
                    progress = { playerState.progress },
                    modifier = Modifier.size(Spacing.previewRing),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                    strokeWidth = Spacing.ringStroke
                )
                else -> Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
                    color = muted
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = when {
                playerState?.hasError == true -> stringResource(R.string.player_error)
                playerState != null && playerState.isPlaying -> stringResource(R.string.track_now_playing)
                playerState != null && !playerState.isLoading -> stringResource(R.string.track_paused)
                !hasPreview -> stringResource(R.string.track_no_preview)
                track.artistName != albumArtist -> track.artistName
                else -> null
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // Ойнап тұрса – превьюдің қалған уақыты, әйтпесе толық ұзақтық
        val trailing = if (playerState != null && playerState.durationMs > 0) {
            (playerState.durationMs - playerState.positionMs).toClockText()
        } else {
            track.listDuration()
        }
        Text(
            text = trailing,
            style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
            color = if (isCurrent) accent else muted
        )
        IconButton(onClick = onAddToPlaylist) {
            Icon(
                Icons.AutoMirrored.Outlined.PlaylistAdd,
                contentDescription = stringResource(R.string.add_to_playlist_track, track.name),
                tint = muted
            )
        }
    }
}

// ---------- Preview ----------

private val previewAlbum = Album(1413688060, "BASTAU Live", "Dimash Qudaibergen", null, 2018, "Поп", 14)
private val previewTracks = listOf(
    Track(1, "Salem (Live)", "Dimash Qudaibergen", 1413688060, "BASTAU Live", null, "url", "3:48"),
    Track(2, "Juldyzym (Live)", "Dimash Qudaibergen", 1413688060, "BASTAU Live", null, "url", "2:56"),
    Track(3, "Without You (Live)", "Dimash Qudaibergen & Ұлықпан Жолдасов", 1413688060, "BASTAU Live", null, null, "3:31")
)

@Preview(showBackground = true, name = "Альбом, превью ойнап тұр")
@Composable
private fun AlbumPreview() {
    MuzKatalogTheme {
        AlbumScreen(
            state = AlbumUiState.Content(previewAlbum, previewTracks, false, null),
            playerState = PlayerState(previewTracks[0], isPlaying = true, positionMs = 18_000, durationMs = 30_000),
            onPlayTrack = {}, onTogglePause = {}, onAddToPlaylist = {}, onWriteReview = {}, onRetry = {}, onBack = {}
        )
    }
}
