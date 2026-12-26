package kz.student.muzkatalog.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.ListeningStats
import kz.student.muzkatalog.ui.catalog.label
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.ScreenTopBar
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

@Composable
fun StatsRoute(onBack: () -> Unit, viewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory)) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    StatsScreen(stats, onBack)
}

/** «Менің статистикам». stats null – Room әлі жауап бермеді. */
@Composable
fun StatsScreen(stats: ListeningStats?, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ScreenTopBar(title = stringResource(R.string.stats_title), onBack = onBack)
        when {
            stats == null -> FullScreenLoading()
            stats.plays == 0 -> StateMessage(
                icon = Icons.Outlined.BarChart,
                title = stringResource(R.string.stats_empty_title),
                body = stringResource(R.string.stats_empty_body)
            )
            else -> StatsContent(stats)
        }
    }
}

@Composable
private fun StatsContent(stats: ListeningStats) {
    val genres = stats.topGenres.map { stringResource(it.section.label()) to it.plays }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.l)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Total(stats.plays, stringResource(R.string.stats_plays), Modifier.weight(1f))
            Total(stats.tracks, stringResource(R.string.stats_tracks), Modifier.weight(1f))
            Total(stats.artists, stringResource(R.string.stats_artists), Modifier.weight(1f))
        }
        BarCard(stringResource(R.string.stats_top_artists), stats.topArtists.map { it.name to it.plays })
        BarCard(stringResource(R.string.stats_top_tracks), stats.topTracks.map { "${it.track.name} · ${it.track.artistName}" to it.plays })
        if (genres.isNotEmpty()) BarCard(stringResource(R.string.stats_top_genres), genres)
    }
}

@Composable
private fun Total(value: Int, label: String, modifier: Modifier) {
    Surface(shape = Radius.large, color = glass(), modifier = modifier) {
        Column(Modifier.padding(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$value", style = MaterialTheme.typography.headlineMedium.merge(TabularNumbers))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** Көлденең бағандар: ең үлкен мән – толық ен, қалғаны соған қатысты. Саны қасында жазулы, осьтің керегі жоқ. */
@Composable
private fun BarCard(title: String, rows: List<Pair<String, Int>>) {
    val max = rows.maxOf { it.second }
    Surface(shape = Radius.large, color = glass(), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            rows.forEach { (label, plays) ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.stats_times, plays),
                            style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth(plays.toFloat() / max)
                            .height(Spacing.s)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
        }
    }
}
