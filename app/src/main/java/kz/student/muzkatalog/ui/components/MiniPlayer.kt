package kz.student.muzkatalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toClockText
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

/**
 * Экранның төменгі жағындағы мини-плеер. Мұқаба түсіне боялады (фирмалық ход).
 * Басса – тректің альбомы ашылады.
 */
@Composable
fun MiniPlayer(
    state: PlayerState,
    onTogglePause: () -> Unit,
    onRepeat: () -> Unit,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.track ?: return
    val colors = rememberCoverColors(track.artworkUrl)

    Surface(
        onClick = onOpen,
        shape = Radius.miniPlayer,
        color = colors.container,
        contentColor = colors.onContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s, vertical = Spacing.xs)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .heightIn(min = Spacing.miniPlayerHeight)
                    .padding(start = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Artwork(url = track.artworkUrl, modifier = Modifier.size(Spacing.artworkMini))
                Column(Modifier.weight(1f).padding(start = Spacing.s)) {
                    Text(
                        text = track.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.statusText(),
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                        color = colors.onContainerMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.player_close))
                }
            }
            val toggleColors = IconButtonDefaults.iconToggleButtonColors(
                contentColor = colors.onContainer,
                checkedContainerColor = colors.onContainer,
                checkedContentColor = colors.container
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (state.hasPrevious || state.hasNext) {
                    IconToggleButton(
                        checked = state.shuffled,
                        onCheckedChange = { onShuffle() },
                        colors = toggleColors
                    ) {
                        Icon(Icons.Filled.Shuffle, stringResource(R.string.player_shuffle))
                    }
                }
                if (state.hasPrevious || state.hasNext) {
                    IconButton(onClick = onPrevious, enabled = state.hasPrevious) {
                        Icon(Icons.Filled.SkipPrevious, stringResource(R.string.player_previous))
                    }
                }
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Spacing.previewRing),
                            color = colors.onContainer,
                            strokeWidth = Spacing.ringStroke
                        )
                    } else {
                        IconButton(onClick = onTogglePause, enabled = !state.hasError) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (state.isPlaying) R.string.player_pause else R.string.player_play
                                )
                            )
                        }
                    }
                }
                if (state.hasPrevious || state.hasNext) {
                    IconButton(onClick = onNext, enabled = state.hasNext) {
                        Icon(Icons.Filled.SkipNext, stringResource(R.string.player_next))
                    }
                }
                IconToggleButton(
                    checked = state.repeatOne,
                    onCheckedChange = { onRepeat() },
                    colors = toggleColors
                ) {
                    Icon(Icons.Filled.RepeatOne, stringResource(R.string.player_repeat_one))
                }
            }
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth(),
                color = colors.onContainer,
                trackColor = colors.onContainer.copy(alpha = 0.25f),
                drawStopIndicator = {}
            )
        }
    }
}

@Composable
private fun PlayerState.statusText(): String = when {
    hasError -> stringResource(R.string.player_error)
    isLoading -> stringResource(R.string.player_loading)
    else -> stringResource(R.string.player_time, positionMs.toClockText(), durationMs.toClockText())
}
