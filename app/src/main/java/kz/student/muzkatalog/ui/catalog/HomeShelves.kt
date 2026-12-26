package kz.student.muzkatalog.ui.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toThumbnail
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.theme.GenreGradients
import kz.student.muzkatalog.ui.theme.Mist
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers
import java.time.LocalTime
import kotlin.math.absoluteValue

private const val CHART_ROWS = 4
private const val CAROUSEL_PAUSE_MS = 2_500L

/** Шексіз айналатын карусель болу үшін бет саны өте үлкен, ал орындаушы қалдық (mod) арқылы табылады. */
private const val ENDLESS_PAGES = 1_000_000

@Composable
fun ShelfTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier
            .padding(bottom = Spacing.s)
            .semantics { heading() }
    )
}

/** Әншілердің фотосы өзі айналып тұрады; саусақпен ұстаса, тоқтайды. */
@Composable
fun ArtistCarousel(artists: List<Artist>, onClick: (Artist) -> Unit) {
    val middle = ENDLESS_PAGES / 2
    val pager = rememberPagerState(initialPage = middle - middle % artists.size) { ENDLESS_PAGES }
    val isDragged by pager.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(isDragged) {
        // Телефонда анимация өшірулі болса, карусель өзі қозғалмайды, бірақ қолмен айналады
        val animationsOff = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        while (!isDragged && !animationsOff && isActive) {
            delay(CAROUSEL_PAUSE_MS)
            pager.animateScrollToPage(pager.currentPage + 1)
        }
    }

    Column {
        ShelfTitle(stringResource(R.string.home_artists))
        HorizontalPager(
            state = pager,
            pageSize = PageSize.Fixed(Spacing.carouselPhoto),
            snapPosition = SnapPosition.Center,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val artist = artists[page % artists.size]
            Column(
                modifier = Modifier
                    .width(Spacing.carouselPhoto)
                    .graphicsLayer {
                        // Ортадағысы үлкен, шеттегілері кішірейіп, бозарады
                        val offset = (page - pager.currentPage) - pager.currentPageOffsetFraction
                        val distance = offset.absoluteValue.coerceAtMost(2f)
                        val size = 1f - 0.2f * distance
                        scaleX = size
                        scaleY = size
                        alpha = 1f - 0.3f * distance
                    }
                    .clickable { onClick(artist) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Artwork(
                    url = artist.imageUrl?.toThumbnail(),
                    name = artist.name,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** «Трендте»: чарт сияқты нөмірленген тізім, төрт қатардан бағанға бөлінген. */
@Composable
fun TrendingShelf(tracks: List<Track>, playerState: PlayerState, onPlay: (Track, List<Track>) -> Unit) {
    Column {
        ShelfTitle(stringResource(R.string.home_trending))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            itemsIndexed(tracks.chunked(CHART_ROWS), key = { _, column -> column.first().id }) { index, column ->
                Column(Modifier.width(Spacing.chartColumn)) {
                    column.forEachIndexed { row, track ->
                        val isPlaying = playerState.isPlaying && playerState.track?.id == track.id
                        ChartRow(index * CHART_ROWS + row + 1, track, isPlaying) { onPlay(track, tracks) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartRow(place: Int, track: Track, isPlaying: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.medium)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$place",
            style = MaterialTheme.typography.titleMedium.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(Spacing.trackNumberWidth)
        )
        Artwork(track.artworkUrl?.toThumbnail(), Modifier.size(Spacing.artworkRow), Radius.small, track.name)
        Column(Modifier.padding(start = Spacing.m)) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
    }
}

/** Офлайн тыңдау: атын басса – тізім, ойнату батырмасын басса – сақталған әндер араласып ойнайды. */
@Composable
fun OfflineCard(count: Int, onOpen: () -> Unit, onPlay: () -> Unit) {
    Surface(onClick = onOpen, shape = Radius.large, color = glass(), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            Icon(
                Icons.Outlined.DownloadForOffline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Spacing.xxl)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.offline_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (count == 0) stringResource(R.string.offline_empty) else stringResource(R.string.offline_count, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (count > 0) {
                FilledIconButton(onClick = onPlay, modifier = Modifier.size(Spacing.iconLarge)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.offline_play))
                }
            }
        }
    }
}

/** «Күй тарихы» бетіне апарады. */
@Composable
fun KuiHistoryCard(onOpen: () -> Unit) {
    Surface(onClick = onOpen, shape = Radius.large, color = glass(), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            Icon(
                Icons.Outlined.AutoStories,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Spacing.xxl)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.kui_history), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.kui_history_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Видео өшірілген соң ғана шығады: белгілі әншілерді бір басып қайтарады. */
@Composable
fun YoutubeOffCard(onTurnOn: () -> Unit) {
    Surface(shape = Radius.large, color = glass(), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.youtube_off_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.youtube_off_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onTurnOn) { Text(stringResource(R.string.youtube_turn_on)) }
        }
    }
}

/** Соңғы алты ән: екі бағанды шағын тақталар. */
@Composable
fun RecentGrid(tracks: List<Track>, playerState: PlayerState, onPlay: (Track, List<Track>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        ShelfTitle(stringResource(R.string.home_recent))
        tracks.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                pair.forEach { track ->
                    val isPlaying = playerState.isPlaying && playerState.track?.id == track.id
                    Surface(
                        onClick = { onPlay(track, tracks) },
                        shape = Radius.medium,
                        color = glass(),
                        modifier = Modifier
                            .weight(1f)
                            .height(Spacing.quickTile)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Artwork(track.artworkUrl?.toThumbnail(), Modifier.size(Spacing.quickTile), Radius.none, track.name)
                            Text(
                                text = track.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = Spacing.s)
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Көлденең сөре. shape – сөрелерді ажырататын пішін: ән – шаршы, күй – дөңгелек. */
@Composable
fun CoverShelf(
    @StringRes title: Int,
    tracks: List<Track>,
    playerState: PlayerState,
    shape: Shape,
    onPlay: (Track, List<Track>) -> Unit
) {
    Column {
        ShelfTitle(stringResource(title))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            items(tracks, key = { it.id }) { track ->
                val isPlaying = playerState.isPlaying && playerState.track?.id == track.id
                Column(
                    Modifier
                        .width(Spacing.shelfCell)
                        .clickable { onPlay(track, tracks) },
                    horizontalAlignment = if (shape == CircleShape) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Artwork(
                        url = track.artworkUrl?.toThumbnail(),
                        name = track.name,
                        shape = shape,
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
                        text = track.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting() {
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> R.string.greeting_morning
        in 12..17 -> R.string.greeting_day
        else -> R.string.greeting_evening
    }
    Text(
        text = stringResource(greeting),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() }
    )
}

/** Барлық жанр: екі бағанды түсті тақталар. */
@Composable
fun GenreGrid(genres: List<CatalogSection>, onClick: (CatalogSection) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        ShelfTitle(stringResource(R.string.home_genres))
        genres.withIndex().chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                pair.forEach { (index, genre) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(Spacing.genreTile)
                            .clip(Radius.medium)
                            .background(Brush.horizontalGradient(GenreGradients[index % GenreGradients.size]))
                            .clickable { onClick(genre) }
                            .padding(Spacing.m)
                    ) {
                        Text(stringResource(genre.label()), style = MaterialTheme.typography.titleMedium, color = Mist)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** «Орындаушылар» бөлімі: бәрі әліпби ретімен. */
@Composable
fun ArtistGrid(artists: List<Artist>, onClick: (Artist) -> Unit) {
    val sorted = remember(artists) { artists.sortedBy { it.name.lowercase() } }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(Spacing.gridCellMin),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.l)
    ) {
        items(sorted, key = { it.name }) { artist ->
            Column(
                modifier = Modifier.clickable { onClick(artist) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Artwork(
                    url = artist.imageUrl?.toThumbnail(),
                    name = artist.name,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
