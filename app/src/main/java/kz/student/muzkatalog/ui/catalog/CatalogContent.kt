package kz.student.muzkatalog.ui.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.BuildConfig
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toThumbnail
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.CatalogProgress
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.WaveMode
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.Sleeve
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.components.brandColors
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers
import java.time.LocalDate

/** Іздеу өрісі бос кездегі басты бет: каталогтың мұқабалары, жанр бойынша сүзгі. */
@Composable
fun CatalogRoute(
    playerState: PlayerState,
    waveMode: WaveMode?,
    onWave: (WaveMode) -> Unit,
    onOpenOffline: () -> Unit,
    onKuiHistory: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onArtistClick: (Artist) -> Unit,
    viewModel: CatalogViewModel = viewModel(factory = CatalogViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    CatalogContent(
        state, sections, playerState, waveMode, onWave, onOpenOffline, onKuiHistory, viewModel::turnOnYoutube.takeIf { !settings.usesYoutube },
        viewModel::onSectionChange, onPlay, onArtistClick
    )
}

@Composable
fun CatalogContent(
    state: CatalogUiState,
    sections: List<CatalogSection>,
    playerState: PlayerState,
    waveMode: WaveMode?,
    onWave: (WaveMode) -> Unit,
    onOpenOffline: () -> Unit,
    onKuiHistory: () -> Unit,
    /** null – белгілі әндер қосулы, ұсынатын ештеңе жоқ. */
    onTurnOnYoutube: (() -> Unit)?,
    onSectionChange: (CatalogSection?) -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onArtistClick: (Artist) -> Unit
) {
    val tracks = state.tracks
    // Екі түрлі бөлу бар: жанр және орындаушы
    var showsArtists by rememberSaveable { mutableStateOf(false) }
    // Бөлім ауысса, тізім басынан ашылады; артқа қайтқанда орны сақталады
    val gridState = rememberSaveable(state.section, saver = LazyGridState.Saver) { LazyGridState() }
    Column(Modifier.fillMaxSize()) {
        SectionChips(
            sections = sections,
            selected = state.section,
            showsArtists = showsArtists,
            onArtists = { showsArtists = true }
        ) {
            showsArtists = false
            onSectionChange(it)
        }
        when {
            showsArtists && state.artists.isNotEmpty() -> ArtistGrid(state.artists, onArtistClick)
            tracks == null -> FullScreenLoading()
            tracks.isEmpty() -> StateMessage(
                icon = Icons.Outlined.CloudDownload,
                title = stringResource(R.string.catalog_empty_title),
                body = stringResource(R.string.catalog_empty_body)
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(Spacing.catalogCellMin),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.l)
            ) {
                // Сөрелер тек «Барлығы» бөлімінде: жанр таңдалса, бірден тректер
                if (state.section == null) {
                    homeShelves(
                        state, tracks, sections, playerState, waveMode, onWave, onOpenOffline, onKuiHistory, onTurnOnYoutube,
                        onPlay, onArtistClick, onSectionChange
                    )
                }
                if (state.section == CatalogSection.KUI) {
                    item(key = "kui", span = { GridItemSpan(maxLineSpan) }) { KuiHistoryCard(onKuiHistory) }
                }
                item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                    CatalogHeader(
                        count = tracks.size,
                        progress = state.progress,
                        previewsNote = when {
                            // YouTube кілті болса, бәрі толық ойнайды: ескертудің керегі жоқ
                            BuildConfig.YOUTUBE_API_KEY.isNotBlank() -> null
                            tracks.any { it.isFullTrack } -> null
                            else -> R.string.catalog_previews_note
                        }
                    )
                }
                items(tracks, key = { it.id }) { track ->
                    TrackCard(
                        track = track,
                        playerState = playerState.takeIf { it.track?.id == track.id },
                        onClick = { onPlay(track, tracks) }
                    )
                }
            }
        }
    }
}

/** Басты бет: әр сөренің пішіні бөлек, сондықтан бет бірсарынды болмайды. */
private fun LazyGridScope.homeShelves(
    state: CatalogUiState,
    tracks: List<Track>,
    sections: List<CatalogSection>,
    playerState: PlayerState,
    waveMode: WaveMode?,
    onWave: (WaveMode) -> Unit,
    onOpenOffline: () -> Unit,
    onKuiHistory: () -> Unit,
    /** null – белгілі әндер қосулы, ұсынатын ештеңе жоқ. */
    onTurnOnYoutube: (() -> Unit)?,
    onPlay: (Track, List<Track>) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onSectionChange: (CatalogSection) -> Unit
) {
    val home = state.home
    fun shelf(key: String, isShown: Boolean, content: @Composable () -> Unit) {
        if (isShown) item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
    }
    shelf("greeting", true) { Greeting() }
    shelf("wave", true) { WaveHero(playerState, waveMode, onWave) }
    shelf("offline", true) {
        OfflineCard(home.offline.size, onOpenOffline) {
            val queue = home.offline.shuffled()
            onPlay(queue.first(), queue)
        }
    }
    shelf("youtube", onTurnOnYoutube != null) { YoutubeOffCard { onTurnOnYoutube?.invoke() } }
    shelf("recent", home.recent.isNotEmpty()) { RecentGrid(home.recent, playerState, onPlay) }
    shelf("trending", state.trending.isNotEmpty()) { TrendingShelf(state.trending, playerState, onPlay) }
    shelf("artists", state.artists.isNotEmpty()) { ArtistCarousel(state.artists, onArtistClick) }
    shelf("kui", CatalogSection.KUI in sections) { KuiHistoryCard(onKuiHistory) }
    val trackOfDay = state.trackOfDay(LocalDate.now().toEpochDay())
    home.genres.forEachIndexed { index, (genre, genreTracks) ->
        shelf("genre-$genre", true) {
            CoverShelf(
                title = genre.label(),
                tracks = genreTracks,
                playerState = playerState,
                // Күй мен терме дөңгелек: тізімді көзбен тез ажыратуға көмектеседі
                shape = if (genre == CatalogSection.KUI || genre == CatalogSection.TERME) CircleShape else Radius.medium,
                onPlay = onPlay
            )
        }
        if (index == 1) {
            shelf("day", trackOfDay != null) {
                trackOfDay?.let { track ->
                    TrackOfDay(track, playerState.isPlaying && playerState.track?.id == track.id) { onPlay(track, tracks) }
                }
            }
        }
    }
    shelf("genres", sections.isNotEmpty()) { GenreGrid(sections, onSectionChange) }
}

@Composable
private fun CatalogHeader(count: Int, progress: CatalogProgress?, @StringRes previewsNote: Int?) {
    Column {
        Text(
            text = stringResource(R.string.catalog_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.album_meta_tracks, count),
            style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (previewsNote != null) {
            Text(
                text = stringResource(previewsNote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (progress != null && !progress.isComplete) {
            Spacer(Modifier.height(Spacing.s))
            Text(
                text = stringResource(R.string.catalog_filling, progress.loaded, progress.total),
                style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spacing.xs))
            LinearProgressIndicator(
                progress = { progress.loaded.toFloat() / progress.total },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SectionChips(
    sections: List<CatalogSection>,
    selected: CatalogSection?,
    showsArtists: Boolean,
    onArtists: () -> Unit,
    onSelect: (CatalogSection?) -> Unit
) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        Chip(R.string.filter_all, isSelected = selected == null && !showsArtists) { onSelect(null) }
        Chip(R.string.home_artists, isSelected = showsArtists, onClick = onArtists)
        // Күй мен терме – қолданбаның ерекшелігі, сондықтан қатар әрі бірінші тұрады
        val heritage = listOf(CatalogSection.KUI, CatalogSection.TERME)
        (heritage.filter { it in sections } + (sections - heritage)).forEach { section ->
            Chip(section.label(), isSelected = section == selected && !showsArtists) { onSelect(section) }
        }
    }
}

@Composable
private fun Chip(@StringRes label: Int, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(stringResource(label)) },
        shape = CircleShape,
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

@StringRes
fun CatalogSection?.label(): Int = when (this) {
    null -> R.string.filter_all
    CatalogSection.TRENDING -> R.string.home_trending
    CatalogSection.KAZAKHSTAN -> R.string.catalog_folk
    CatalogSection.KUI -> R.string.catalog_kui
    CatalogSection.TERME -> R.string.catalog_terme
    CatalogSection.POP -> R.string.catalog_pop
    CatalogSection.ROCK -> R.string.catalog_rock
    CatalogSection.HIP_HOP -> R.string.catalog_hip_hop
    CatalogSection.ELECTRONIC -> R.string.catalog_electronic
    CatalogSection.K_POP -> R.string.catalog_k_pop
    CatalogSection.CLASSICAL -> R.string.catalog_classical
    CatalogSection.JAZZ -> R.string.catalog_jazz
    CatalogSection.CHILL -> R.string.catalog_chill
    CatalogSection.FOLK -> R.string.catalog_folk
    CatalogSection.DANCE -> R.string.catalog_dance
    CatalogSection.RNB -> R.string.catalog_rnb
    CatalogSection.LATIN -> R.string.catalog_latin
    CatalogSection.INDIE -> R.string.catalog_indie
    CatalogSection.ACOUSTIC -> R.string.catalog_acoustic
    CatalogSection.AMBIENT -> R.string.catalog_ambient
    CatalogSection.COUNTRY -> R.string.catalog_country
    CatalogSection.REGGAE -> R.string.catalog_reggae
    CatalogSection.METAL -> R.string.catalog_metal
    CatalogSection.SOUNDTRACK -> R.string.catalog_soundtrack
}

/** Плакат: іңір түсті карточка, ірі атау, қабынан шыққан табақ. */
@Composable
private fun TrackOfDay(track: Track, isPlaying: Boolean, onClick: () -> Unit) {
    val colors = brandColors()
    Surface(
        onClick = onClick,
        shape = Radius.large,
        color = colors.container,
        contentColor = colors.onContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.catalog_of_day),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onContainerMuted
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = track.name,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onContainerMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Sleeve(track.artworkUrl, track.name, isPlaying, Modifier.width(Spacing.sleeveHero))
            }
        }
    }
}

/** Мұқабасы, астында атауы мен орындаушы. Ойнап тұрғанының аты түрлі түсті. */
@Composable
private fun TrackCard(track: Track, playerState: PlayerState?, onClick: () -> Unit) {
    val isPlaying = playerState?.isPlaying == true
    Column(
        Modifier.clickable(onClickLabel = stringResource(R.string.track_play_action), onClick = onClick)
    ) {
        Artwork(
            url = track.artworkUrl?.toThumbnail(),
            name = track.name,
            shape = Radius.medium,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Spacer(Modifier.height(Spacing.s))
        Text(
            text = track.name,
            style = MaterialTheme.typography.titleSmall,
            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (playerState?.hasError == true) stringResource(R.string.player_error) else track.artistName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
