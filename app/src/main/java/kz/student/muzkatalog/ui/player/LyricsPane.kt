package kz.student.muzkatalog.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.KuiHistory
import kz.student.muzkatalog.domain.model.Lyrics
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.ui.kui.StoryText
import kz.student.muzkatalog.ui.theme.LyricsStyle
import kz.student.muzkatalog.ui.theme.Spacing

/** Саусақпен жылжытқаннан кейін тізім осынша уақыт өзі қозғалмайды. */
private const val FOLLOW_AGAIN_MS = 4_000L
private const val DIM = 0.45f

/** Табақтың орнындағы ән мәтіні. Уақыты белгілі болса, айтылып жатқан жол жарқырап, тізім өзі жылжиды. */
@Composable
fun LyricsPane(
    lyrics: Lyrics?,
    isLoading: Boolean,
    state: PlayerState,
    onSeek: (Long) -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val story = state.track?.let(KuiHistory::story)
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(if (lyrics == null && story != null) R.string.kui_history else R.string.lyrics_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            if (lyrics != null) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.lyrics_edit))
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.lyrics_close))
            }
        }
        when {
            lyrics != null -> LyricsLines(lyrics, state, onSeek)
            // Күйдің сөзі болмайды: орнына тарихын көрсетеміз
            story != null -> StoryText(story)
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.lyrics_missing),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                TextButton(onClick = onEdit) { Text(stringResource(R.string.lyrics_add)) }
            }
        }
    }
}

@Composable
private fun LyricsLines(lyrics: Lyrics, state: PlayerState, onSeek: (Long) -> Unit) {
    val isSynced = lyrics.isSyncedWith(state.durationMs)
    val current = if (isSynced) lyrics.lineAt(state.positionMs) else -1
    val list = rememberLazyListState()
    val isDragged by list.interactionSource.collectIsDraggedAsState()
    var follows by remember { mutableStateOf(true) }
    LaunchedEffect(isDragged) {
        if (isDragged) {
            follows = false
        } else {
            delay(FOLLOW_AGAIN_MS)
            follows = true
        }
    }
    // Басқа әннің мәтіні басынан ашылады
    LaunchedEffect(lyrics) { list.scrollToItem(0) }
    LaunchedEffect(current, follows) {
        // Айтылып жатқан жолдың үстінде екі жол көрініп тұрады
        if (follows && current >= 0) list.animateScrollToItem((current - 2).coerceAtLeast(0))
    }
    LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xxl)) {
        itemsIndexed(lyrics.lines) { index, line ->
            val ink = MaterialTheme.colorScheme.onSurface
            Text(
                text = line.text,
                style = LyricsStyle,
                color = if (!isSynced || index == current) ink else ink.copy(alpha = DIM),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = isSynced && line.timeMs != null) { line.timeMs?.let(onSeek) }
                    .padding(vertical = Spacing.xs)
            )
        }
        item {
            Text(
                text = stringResource(R.string.lyrics_source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.l)
            )
        }
    }
}
