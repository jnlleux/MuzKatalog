package kz.student.muzkatalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toClockText
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

/**
 * Экранның төменгі жағындағы мини-плеер.
 * Басса – толық экранды плеер ашылады.
 */
@Composable
fun MiniPlayer(
    state: PlayerState,
    onTogglePause: () -> Unit,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.track ?: return
    val ink = MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onOpen,
        shape = Radius.panel,
        color = Color.Transparent,
        contentColor = ink,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .heightIn(min = Spacing.miniPlayerHeight)
                    .padding(start = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                Vinyl(track.artworkUrl, track.name, spinning = state.isPlaying, modifier = Modifier.size(Spacing.artworkRow))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.statusText(),
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PlayPauseButton(state, onTogglePause)
                IconButton(onClick = onNext, enabled = state.hasNext) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.player_next))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.player_close))
                }
            }
            LinearProgressIndicator(
                progress = { state.progress },
                // Екі шеті дөңгелек, сондықтан сызық ішке шегінеді
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xl),
                color = ink,
                trackColor = ink.copy(alpha = 0.25f),
                drawStopIndicator = {}
            )
        }
    }
}

/**
 * Басқа беттерде бұрышта тұратын шағын видео. Беттің енін алмайды, астындағы тізім көрініп тұрады.
 * YouTube ережесі: видео 200×200-ден кіші болмайды және бетін ештеңе жаппайды, сондықтан батырмалар жанында.
 */
@Composable
fun FloatingVideo(
    state: PlayerState,
    onTogglePause: () -> Unit,
    onMinimize: () -> Unit,
    onOpen: () -> Unit,
    onNext: () -> Unit,
    videoSlot: Modifier,
    modifier: Modifier = Modifier
) {
    val track = state.track ?: return
    Surface(
        shape = Radius.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = Spacing.s,
        modifier = modifier
    ) {
        Row(Modifier.padding(start = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs)) {
            Box(
                Modifier
                    .size(Spacing.miniVideo)
                    .then(videoSlot)
            ) {
                // Видео дайын болғанша мұқабасы тұрады
                Artwork(track.artworkUrl, Modifier.fillMaxSize(), Radius.none, track.name)
            }
            Column(
                modifier = Modifier
                    .width(Spacing.miniVideoButtons)
                    .height(Spacing.miniVideo),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onMinimize) {
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = stringResource(R.string.video_minimize))
                }
                PlayPauseButton(state, onTogglePause)
                IconButton(onClick = onNext, enabled = state.hasNext) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.player_next))
                }
                IconButton(onClick = onOpen) {
                    Icon(Icons.Outlined.OpenInFull, contentDescription = stringResource(R.string.player_open))
                }
            }
        }
    }
}

@Composable
private fun PlayPauseButton(state: PlayerState, onClick: () -> Unit) {
    Box(Modifier.size(Spacing.iconLarge), contentAlignment = Alignment.Center) {
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(Spacing.previewRing),
                color = MaterialTheme.colorScheme.onSurface,
                strokeWidth = Spacing.ringStroke
            )
        } else {
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play)
                )
            }
        }
    }
}

@Composable
private fun PlayerState.statusText(): String = when {
    isVideo && hasError -> stringResource(R.string.player_full_failed)
    hasError -> stringResource(if (track?.isFullTrack == true) R.string.library_play_error else R.string.player_error)
    isLoading -> stringResource(if (track?.isFullTrack == true) R.string.loading else R.string.player_loading)
    else -> stringResource(
        if (track?.isFullTrack == true) R.string.player_time_full else R.string.player_time,
        positionMs.toClockText(),
        durationMs.toClockText()
    )
}
