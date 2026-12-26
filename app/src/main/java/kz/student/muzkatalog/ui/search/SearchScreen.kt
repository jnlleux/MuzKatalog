package kz.student.muzkatalog.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.LayoutButton
import kz.student.muzkatalog.ui.components.OfflineBanner
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.components.ThemeButton
import kz.student.muzkatalog.ui.components.body
import kz.student.muzkatalog.ui.components.brandColors
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.components.listDuration
import kz.student.muzkatalog.ui.components.rememberKazakhLayout
import kz.student.muzkatalog.ui.components.rememberThemeToggle
import kz.student.muzkatalog.ui.components.title
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

/** «Барлығы» сүзгісінде көрсетілетін ең көп элемент саны. */
private const val PREVIEW_ALBUMS = 6
private const val PREVIEW_TRACKS = 5

/** Stateful: ViewModel-ді алып, күйді төмендегі stateless экранға береді (state hoisting). */
@Composable
fun SearchRoute(
    onAlbumClick: (Long) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onProfileClick: () -> Unit,
    /** Іздеу өрісі бос кездегі мазмұн (каталог). */
    idleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SearchScreen(
        query = query,
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onRetry = viewModel::retry,
        onAlbumClick = onAlbumClick,
        onPlayTrack = onPlayTrack,
        onProfileClick = onProfileClick,
        onToggleTheme = rememberThemeToggle(),
        idleContent = idleContent,
        modifier = modifier
    )
}

/** Stateless: тек көрсетеді және оқиғаны жоғары жібереді. Preview-та оңай тексеріледі. */
@Composable
fun SearchScreen(
    query: String,
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onRetry: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onProfileClick: () -> Unit,
    onToggleTheme: () -> Unit,
    idleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    // Тректі басқанда: превью болса – тыңдаймыз, болмаса – альбомын ашамыз
    val onTrackClick: (Track) -> Unit = { track ->
        if (track.canPlay) onPlayTrack(track) else track.albumId?.let(onAlbumClick)
    }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Реті маңызды: алдымен енді шектейміз, содан кейін қалған орынды толтырамыз
        Column(
            Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.padding(start = Spacing.l, end = Spacing.xs, top = Spacing.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchField(query, onQueryChange, Modifier.weight(1f))
                ThemeButton(onToggleTheme)
                IconButton(onClick = onProfileClick) {
                    Icon(Icons.Outlined.AccountCircle, contentDescription = stringResource(R.string.profile_title))
                }
            }
            if (state.result == SearchResultState.Idle) {
                idleContent()
            } else {
                FilterRow(state.filter, onFilterChange)
                SearchResult(state.result, state.filter, onRetry, onFilterChange, onAlbumClick, onTrackClick)
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val layout = rememberKazakhLayout()
    // Сызығы жоқ, толық дөңгелек өріс (DESIGN.md: pill)
    TextField(
        value = query,
        onValueChange = { onQueryChange(layout.convert(it)) },
        modifier = modifier,
        placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.search_clear))
                    }
                }
                LayoutButton(layout)
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = glass(),
            unfocusedContainerColor = glass(),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Search,
            // Телефон пернетақтасына кеңес: қазақша не орысша ашылсын
            hintLocales = LocaleList("kk,ru")
        ),
        // «Іздеу» пернесі пернетақтаны жасырады (іздеу debounce арқылы өзі жүреді)
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
    )
}

@Composable
private fun FilterRow(selected: SearchFilter, onFilterChange: (SearchFilter) -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        SearchFilter.entries.forEach { filter ->
            val isSelected = filter == selected
            FilterChip(
                selected = isSelected,
                onClick = { onFilterChange(filter) },
                label = { Text(filter.label()) },
                shape = CircleShape,
                // Таңдалған чип – қара, қалғандары – сұр (DESIGN.md)
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = glass(),
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = Color.Transparent,
                    selectedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
private fun SearchFilter.label(): String = when (this) {
    SearchFilter.ALL -> stringResource(R.string.filter_all)
    SearchFilter.TRACKS -> stringResource(R.string.tab_tracks)
    SearchFilter.ALBUMS -> stringResource(R.string.tab_albums)
}

@Composable
private fun SearchResult(
    result: SearchResultState,
    filter: SearchFilter,
    onRetry: () -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onTrackClick: (Track) -> Unit
) {
    when (result) {
        SearchResultState.Idle -> Unit // бұл күйде idleContent көрсетіледі

        SearchResultState.Loading -> FullScreenLoading()

        SearchResultState.Empty -> StateMessage(
            icon = Icons.Outlined.SearchOff,
            title = stringResource(R.string.search_empty_title),
            body = stringResource(R.string.search_empty_body)
        )

        is SearchResultState.Error -> StateMessage(
            icon = Icons.Outlined.CloudOff,
            title = result.error.title(),
            body = result.error.body(),
            actionLabel = stringResource(R.string.retry),
            onAction = onRetry
        )

        is SearchResultState.Results -> Column(Modifier.fillMaxSize()) {
            // Биіктігі тұрақты: сызық пайда болғанда тізім секірмейді
            Box(Modifier.height(Spacing.xs).fillMaxWidth()) {
                if (result.isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            ResultGrid(result, filter, onRetry, onFilterChange, onAlbumClick, onTrackClick)
        }
    }
}

/**
 * Бір тор: альбомдар ұяшық болып, қалғаны (hero, тақырып, трек) толық жолды алады.
 * GridCells.Adaptive телефонда 3, планшетте 6 баған береді.
 */
@Composable
private fun ResultGrid(
    result: SearchResultState.Results,
    filter: SearchFilter,
    onRetry: () -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onTrackClick: (Track) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(Spacing.gridCellMin),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        if (result.offlineError != null) {
            fullLine("offline") {
                OfflineBanner(onRetry, Modifier.padding(vertical = Spacing.s))
            }
        }
        when (filter) {
            SearchFilter.ALL -> allSections(result, onFilterChange, onAlbumClick, onTrackClick)
            SearchFilter.TRACKS -> trackItems(result.tracks, onTrackClick)
            SearchFilter.ALBUMS -> albumItems(result.albums, onAlbumClick)
        }
    }
}

/** «Барлығы»: ең жақсы сәйкестік + альбомдардың бір бөлігі + тректердің бір бөлігі. */
private fun LazyGridScope.allSections(
    result: SearchResultState.Results,
    onFilterChange: (SearchFilter) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onTrackClick: (Track) -> Unit
) {
    // Альбом табылса – ол басты нәтиже, әйтпесе бірінші трек
    val topAlbum = result.albums.firstOrNull()
    val topTrack = result.tracks.firstOrNull()
    fullLine("top") {
        when {
            topAlbum != null -> TopResultCard(
                artworkUrl = topAlbum.artworkUrl,
                kind = stringResource(R.string.kind_album),
                title = topAlbum.name,
                artist = topAlbum.artistName,
                meta = topAlbum.metaText(),
                onClick = { onAlbumClick(topAlbum.id) }
            )
            topTrack != null -> TopResultCard(
                artworkUrl = topTrack.artworkUrl,
                kind = stringResource(R.string.kind_track),
                title = topTrack.name,
                artist = topTrack.artistName,
                meta = topTrack.listDuration(),
                onClick = { onTrackClick(topTrack) }
            )
        }
    }

    val albums = result.albums.drop(1)
    if (albums.isNotEmpty()) {
        fullLine("albums_header") {
            SectionHeader(
                title = stringResource(R.string.tab_albums),
                showAll = albums.size > PREVIEW_ALBUMS,
                onShowAll = { onFilterChange(SearchFilter.ALBUMS) }
            )
        }
        albumItems(albums.take(PREVIEW_ALBUMS), onAlbumClick)
    }

    val tracks = if (topAlbum == null) result.tracks.drop(1) else result.tracks
    if (tracks.isNotEmpty()) {
        fullLine("tracks_header") {
            SectionHeader(
                title = stringResource(R.string.tab_tracks),
                showAll = tracks.size > PREVIEW_TRACKS,
                onShowAll = { onFilterChange(SearchFilter.TRACKS) }
            )
        }
        trackItems(tracks.take(PREVIEW_TRACKS), onTrackClick)
    }
}

private fun LazyGridScope.trackItems(tracks: List<Track>, onTrackClick: (Track) -> Unit) {
    items(tracks, key = { "t${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { track ->
        TrackRow(track, onClick = { onTrackClick(track) })
    }
}

private fun LazyGridScope.albumItems(albums: List<Album>, onAlbumClick: (Long) -> Unit) {
    items(albums, key = { "a${it.id}" }) { album ->
        AlbumCell(album, onClick = { onAlbumClick(album.id) })
    }
}

/** Тордағы толық жолды алатын элемент. */
private fun LazyGridScope.fullLine(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

/**
 * Фирмалық ход: карточка мұқабаның өз түсіне боялады.
 * Түс жүктелгенше бейтарап түс тұрады, мәтін контрасты әрқашан ≥ 4.5:1 (CoverColorsTest).
 */
@Composable
private fun TopResultCard(
    artworkUrl: String?,
    kind: String,
    title: String,
    artist: String,
    meta: String?,
    onClick: () -> Unit
) {
    val colors = brandColors()
    Surface(
        onClick = onClick,
        shape = Radius.large,
        color = colors.container,
        contentColor = colors.onContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.s)
    ) {
        Row(
            modifier = Modifier.padding(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.l)
        ) {
            Artwork(
                url = artworkUrl,
                shape = Radius.medium,
                modifier = Modifier.size(Spacing.artworkHero)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.top_result),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onContainerMuted
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onContainerMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(kind, meta).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                    color = colors.onContainerMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, showAll: Boolean, onShowAll: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.iconLarge)
            .padding(top = Spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (showAll) {
            TextButton(onClick = onShowAll) {
                Text(
                    text = stringResource(R.string.see_all),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AlbumCell(album: Album, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(bottom = Spacing.m)
    ) {
        Artwork(
            url = album.artworkUrl,
            shape = Radius.medium,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Spacer(Modifier.height(Spacing.s))
        Text(
            text = album.name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        album.releaseYear?.let { year ->
            Text(
                text = year.toString(),
                style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TrackRow(track: Track, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s),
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
            Text(
                text = track.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = track.listDuration(),
            style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** «2018, 14 трек»: жыл не трек саны белгісіз болса, барын ғана көрсетеміз. */
@Composable
private fun Album.metaText(): String? {
    val year = releaseYear
    val count = trackCount
    return when {
        year != null && count != null -> stringResource(R.string.album_meta, year, count)
        count != null -> stringResource(R.string.album_meta_tracks, count)
        year != null -> year.toString()
        else -> null
    }
}

// ---------- Preview ----------

private val previewTracks = listOf(
    Track(1, "Өте ұзын ән атауы бір жолға сыймай, көп нүктемен қысқарады", "Dimash Qudaibergen", 10, "Альбом", null, null, "3:05"),
    Track(2, "Screaming", "Dimash Qudaibergen", 11, "Screaming", null, null, "3:51")
)

private val previewAlbums = listOf(
    Album(10, "BASTAU Live", "Dimash Qudaibergen", null, 2018, "Pop", 14),
    Album(11, "iD", "Dimash Qudaibergen", null, 2019, "Pop", 1),
    Album(12, "When I've Got You", "Dimash Qudaibergen", null, 2024, "Pop", 1)
)

@Preview(showBackground = true, name = "Барлығы, офлайн")
@Composable
private fun SearchAllPreview() {
    MuzKatalogTheme {
        SearchScreen(
            query = "dimash",
            state = SearchUiState(
                result = SearchResultState.Results(previewTracks, previewAlbums, false, AppError.NoInternet)
            ),
            onQueryChange = {}, onFilterChange = {}, onRetry = {}, onAlbumClick = {}, onPlayTrack = {}, onProfileClick = {}, onToggleTheme = {}, idleContent = {}
        )
    }
}

@Preview(showBackground = true, name = "Қате")
@Composable
private fun SearchErrorPreview() {
    MuzKatalogTheme {
        SearchScreen(
            query = "dimash",
            state = SearchUiState(result = SearchResultState.Error(AppError.NoInternet)),
            onQueryChange = {}, onFilterChange = {}, onRetry = {}, onAlbumClick = {}, onPlayTrack = {}, onProfileClick = {}, onToggleTheme = {}, idleContent = {}
        )
    }
}
