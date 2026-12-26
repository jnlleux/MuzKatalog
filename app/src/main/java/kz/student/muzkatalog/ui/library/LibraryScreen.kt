package kz.student.muzkatalog.ui.library

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.localTrackId
import kz.student.muzkatalog.data.mapper.toTrack
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.DownloadStatus
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.SavedTrack
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.playable
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.LayoutButton
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.components.body
import kz.student.muzkatalog.ui.components.listDuration
import kz.student.muzkatalog.ui.components.rememberKazakhLayout
import kz.student.muzkatalog.ui.components.title
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

private enum class LibraryTab(@StringRes val label: Int) {
    OFFLINE(R.string.library_offline),
    LIKED(R.string.library_liked),
    HISTORY(R.string.library_history),
    FOLLOWED(R.string.library_followed),
    FREE(R.string.library_free)
}

/** Музыкам: офлайн тректер, ұнағандары, тарих, жазылымдар және тегін музыка. */
@Composable
fun LibraryRoute(
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onArtistClick: (Artist) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory)
) {
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val freeMusic by viewModel.freeMusic.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(LibraryTab.OFFLINE) }
    var deleting by remember { mutableStateOf<SavedTrack?>(null) }

    val context = LocalContext.current
    // Жүйенің файл таңдағышы: қолданбаға жадқа рұқсат берудің керегі жоқ
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.import(uris.map { it.toString() }) { added, failed ->
            val text = if (failed > 0) {
                context.getString(R.string.library_import_failed, failed)
            } else {
                context.getString(R.string.library_import_done, added)
            }
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        }
    }
    val pickFiles = { picker.launch(arrayOf("audio/*")) }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxSize()
        ) {
            Header(onImport = pickFiles)
            TabRow(selected = tab, onSelect = { tab = it })
            when (tab) {
                LibraryTab.OFFLINE -> SavedList(
                    tracks = saved,
                    playerState = playerState,
                    onPlay = onPlay,
                    onDelete = { deleting = it },
                    onGoToFree = { tab = LibraryTab.FREE }
                )
                LibraryTab.LIKED -> {
                    val liked by viewModel.liked.collectAsStateWithLifecycle()
                    TrackList(
                        tracks = liked,
                        playerState = playerState,
                        emptyIcon = Icons.Outlined.FavoriteBorder,
                        emptyTitle = R.string.library_liked_empty_title,
                        emptyBody = R.string.library_liked_empty_body,
                        onPlay = onPlay
                    ) { track ->
                        IconButton(onClick = { viewModel.unlike(track) }) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = stringResource(R.string.library_unlike, track.name),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                LibraryTab.HISTORY -> {
                    val history by viewModel.history.collectAsStateWithLifecycle()
                    if (!history.isNullOrEmpty()) {
                        TextButton(onClick = viewModel::clearHistory, modifier = Modifier.padding(horizontal = Spacing.s)) {
                            Text(stringResource(R.string.library_history_clear))
                        }
                    }
                    TrackList(
                        tracks = history,
                        playerState = playerState,
                        emptyIcon = Icons.Outlined.History,
                        emptyTitle = R.string.library_history_empty_title,
                        emptyBody = R.string.library_history_empty_body,
                        onPlay = onPlay
                    ) {}
                }
                LibraryTab.FOLLOWED -> {
                    val followed by viewModel.followed.collectAsStateWithLifecycle()
                    ArtistList(followed, onArtistClick)
                }
                LibraryTab.FREE -> {
                    LaunchedEffect(Unit) { viewModel.loadPopularOnce() }
                    FreeSearchField(viewModel.query, viewModel::onQueryChange, viewModel::search)
                    FreeMusicList(
                        state = freeMusic,
                        savedIds = saved.orEmpty().map { it.remoteId }.toSet(),
                        downloads = downloads,
                        playerState = playerState,
                        onPlay = onPlay,
                        onDownload = viewModel::download,
                        onRetry = viewModel::search,
                        onLoadMore = viewModel::loadMore
                    )
                }
            }
        }
    }

    deleting?.let { track ->
        DeleteTrackDialog(
            name = track.track.name,
            onConfirm = { viewModel.delete(track.id) },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun Header(onImport: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.s)
            .heightIn(min = Spacing.iconLarge),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.nav_library),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        Button(onClick = onImport) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(Spacing.s))
            Text(stringResource(R.string.library_import))
        }
    }
}

@Composable
private fun TabRow(selected: LibraryTab, onSelect: (LibraryTab) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        LibraryTab.entries.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(stringResource(item.label)) },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = item == selected,
                    borderColor = Color.Transparent,
                    selectedBorderColor = Color.Transparent
                )
            )
        }
    }
}

/** Ұнағандар мен тарихқа ортақ тізім. */
@Composable
private fun TrackList(
    tracks: List<Track>?,
    playerState: PlayerState,
    emptyIcon: ImageVector,
    @StringRes emptyTitle: Int,
    @StringRes emptyBody: Int,
    onPlay: (Track, List<Track>) -> Unit,
    trailing: @Composable (Track) -> Unit
) {
    when {
        tracks == null -> FullScreenLoading()
        tracks.isEmpty() -> StateMessage(emptyIcon, stringResource(emptyTitle), stringResource(emptyBody))
        else -> {
            val queue = remember(tracks) { tracks.playable() }
            LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                items(tracks, key = { it.id }) { track ->
                    MusicRow(
                        track = track,
                        license = null,
                        playerState = playerState.takeIf { it.track?.id == track.id },
                        onClick = { onPlay(track, queue) }
                    ) { trailing(track) }
                }
            }
        }
    }
}

@Composable
private fun ArtistList(artists: List<Artist>?, onClick: (Artist) -> Unit) {
    when {
        artists == null -> FullScreenLoading()
        artists.isEmpty() -> StateMessage(
            icon = Icons.Outlined.PersonAdd,
            title = stringResource(R.string.library_followed_empty_title),
            body = stringResource(R.string.library_followed_empty_body)
        )
        else -> LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
            items(artists, key = { it.name }) { artist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClick(artist) }
                        .padding(horizontal = Spacing.l, vertical = Spacing.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m)
                ) {
                    Artwork(
                        url = artist.imageUrl,
                        name = artist.name,
                        shape = CircleShape,
                        modifier = Modifier.size(Spacing.artworkPlaylist)
                    )
                    Text(artist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SavedList(
    tracks: List<SavedTrack>?,
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onDelete: (SavedTrack) -> Unit,
    onGoToFree: () -> Unit
) {
    when {
        tracks == null -> FullScreenLoading()
        tracks.isEmpty() -> StateMessage(
            icon = Icons.Outlined.LibraryMusic,
            title = stringResource(R.string.library_empty_title),
            body = stringResource(R.string.library_empty_body),
            actionLabel = stringResource(R.string.library_free),
            onAction = onGoToFree
        )
        else -> {
            val queue = remember(tracks) { tracks.map { it.track } }
            LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                items(tracks, key = { it.id }) { item ->
                    MusicRow(
                        track = item.track,
                        license = item.license,
                        playerState = playerState.takeIf { it.track?.id == item.track.id },
                        onClick = { onPlay(item.track, queue) }
                    ) {
                        IconButton(onClick = { onDelete(item) }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.library_delete, item.track.name),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeSearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit) {
    val focusManager = LocalFocusManager.current
    val layout = rememberKazakhLayout()
    TextField(
        value = query,
        onValueChange = { onQueryChange(layout.convert(it)) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l),
        placeholder = { Text(stringResource(R.string.library_search_hint)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        onQueryChange("")
                        onSearch() // бос сөз – танымал тректер
                    }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.search_clear))
                    }
                }
                LayoutButton(layout)
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, hintLocales = LocaleList("kk,ru")),
        keyboardActions = KeyboardActions(onSearch = {
            focusManager.clearFocus()
            onSearch()
        })
    )
}

@Composable
private fun FreeMusicList(
    state: FreeMusicState,
    savedIds: Set<String>,
    downloads: Map<String, DownloadStatus>,
    playerState: PlayerState,
    onPlay: (Track, List<Track>) -> Unit,
    onDownload: (FreeTrack) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit
) {
    when (state) {
        FreeMusicState.NotConfigured -> StateMessage(
            icon = Icons.Outlined.Key,
            title = stringResource(R.string.library_no_key_title),
            body = stringResource(R.string.library_no_key_body)
        )
        FreeMusicState.Loading -> FullScreenLoading()
        FreeMusicState.Empty -> StateMessage(
            icon = Icons.Outlined.SearchOff,
            title = stringResource(R.string.search_empty_title),
            body = stringResource(R.string.library_search_hint)
        )
        is FreeMusicState.Error -> StateMessage(
            icon = Icons.Outlined.CloudOff,
            title = state.error.title(),
            body = state.error.body(),
            actionLabel = stringResource(R.string.retry),
            onAction = onRetry
        )
        is FreeMusicState.Content -> {
            val queue = remember(state.tracks) { state.tracks.map { it.toTrack() } }
            LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                if (state.isPopular) {
                    item(key = "title") {
                        Text(
                            text = stringResource(R.string.library_popular),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .padding(horizontal = Spacing.l, vertical = Spacing.m)
                                .semantics { heading() }
                        )
                    }
                }
                items(state.tracks, key = { it.id }) { item ->
                    val status = downloads[item.id]
                    MusicRow(
                        track = item.toTrack(),
                        license = item.license,
                        playerState = playerState.takeIf { it.track?.id == localTrackId(item.id) },
                        downloadFailed = status == DownloadStatus.FAILED,
                        onClick = { onPlay(item.toTrack(), queue) }
                    ) {
                        DownloadButton(item, isSaved = item.id in savedIds, status = status, onClick = { onDownload(item) })
                    }
                }
                if (state.nextOffset != null) {
                    item(key = "more") { LoadMore(state, onLoadMore) }
                }
            }
        }
    }
}

@Composable
private fun LoadMore(state: FreeMusicState.Content, onLoadMore: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        state.moreError?.let {
            Text(it.title(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (state.isLoadingMore) {
            CircularProgressIndicator()
        } else {
            TextButton(onClick = onLoadMore) { Text(stringResource(R.string.library_more)) }
        }
    }
}

/** Төрт күй: жүктеуге болады, жүктеліп жатыр, жүктелген, қате. Рұқсат жоқ болса, батырма да жоқ. */
@Composable
private fun DownloadButton(track: FreeTrack, isSaved: Boolean, status: DownloadStatus?, onClick: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.size(Spacing.iconLarge), contentAlignment = Alignment.Center) {
        when {
            isSaved -> Icon(
                Icons.Outlined.DownloadDone,
                contentDescription = stringResource(R.string.library_downloaded, track.title)
            )
            status == DownloadStatus.IN_PROGRESS -> {
                val label = stringResource(R.string.loading)
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(Spacing.previewRing)
                        .semantics { contentDescription = label },
                    strokeWidth = Spacing.ringStroke
                )
            }
            track.downloadUrl == null -> Unit
            status == DownloadStatus.FAILED -> IconButton(onClick = onClick) {
                Icon(
                    Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.library_download_retry, track.title),
                    tint = MaterialTheme.colorScheme.error
                )
            }
            else -> IconButton(onClick = onClick) {
                Icon(
                    Icons.Outlined.Download,
                    contentDescription = stringResource(R.string.library_download, track.title),
                    tint = muted
                )
            }
        }
    }
}

@Composable
fun MusicRow(
    track: Track,
    license: String?,
    /** Осы трек плеерде тұрса ғана беріледі. */
    playerState: PlayerState?,
    onClick: () -> Unit,
    downloadFailed: Boolean = false,
    trailing: @Composable () -> Unit
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .clickable(onClick = onClick)
            .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Artwork(url = track.artworkUrl, name = track.name, modifier = Modifier.size(Spacing.artworkRow))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    downloadFailed -> stringResource(R.string.library_download_failed)
                    playerState?.hasError == true -> stringResource(R.string.library_play_error)
                    playerState?.isPlaying == true -> stringResource(R.string.library_now_playing)
                    else -> track.artistName.ifEmpty { stringResource(R.string.library_no_artist) }
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (downloadFailed) MaterialTheme.colorScheme.error else muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Creative Commons лицензияны көрсетуді талап етеді
            if (license != null) {
                Text(license, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
            }
        }
        Text(track.listDuration(), style = MaterialTheme.typography.bodySmall.merge(TabularNumbers), color = muted)
        trailing()
    }
}

@Composable
private fun DeleteTrackDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.library_delete_title, name)) },
        text = { Text(stringResource(R.string.library_delete_body)) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
