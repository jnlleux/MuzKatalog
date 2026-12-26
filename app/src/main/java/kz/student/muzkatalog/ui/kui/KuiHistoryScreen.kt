package kz.student.muzkatalog.ui.kui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.KuiHistory
import kz.student.muzkatalog.domain.model.KuiStory
import kz.student.muzkatalog.domain.model.Kuishi
import kz.student.muzkatalog.ui.components.ScreenTopBar
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing

/** «Күй тарихы»: күйшілер тізімі. Басса, күйшінің беті ашылады. */
@Composable
fun KuiHistoryScreen(onBack: () -> Unit, onKuishiClick: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ScreenTopBar(title = stringResource(R.string.kui_history), onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            items(KuiHistory.all, key = { it.name }) { kuishi ->
                Surface(
                    onClick = { onKuishiClick(kuishi.name) },
                    shape = Radius.large,
                    color = glass(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(kuishi.fullName, style = MaterialTheme.typography.titleMedium)
                        YearsAndPlace(kuishi)
                        Text(
                            text = kuishi.about,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** Орындаушы бетіндегі күйші туралы бөлім. */
@Composable
fun KuishiInfo(kuishi: Kuishi, modifier: Modifier = Modifier) {
    Surface(shape = Radius.large, color = glass(), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Column {
                Text(kuishi.fullName, style = MaterialTheme.typography.titleMedium)
                YearsAndPlace(kuishi)
            }
            Text(kuishi.about, style = MaterialTheme.typography.bodyMedium)
            kuishi.stories.forEach { StoryText(it) }
            Text(
                text = stringResource(R.string.kui_sources, kuishi.sources.joinToString("; ")),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StoryText(story: KuiStory) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = "«${story.title}»",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
        Text(story.text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun YearsAndPlace(kuishi: Kuishi) {
    Text(
        text = "${kuishi.years} · ${kuishi.place}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
