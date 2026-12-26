package kz.student.muzkatalog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toClockText
import kz.student.muzkatalog.player.PlayerState
import kotlin.math.roundToLong

@Composable
fun FullPlayer(
    state: PlayerState,
    onDismiss: () -> Unit,
    onAlbum: () -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePause: () -> Unit,
    onRepeat: () -> Unit,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val track = state.track ?: return
    val colors = rememberCoverColors(track.artworkUrl)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = colors.container, contentColor = colors.onContainer) {
            Column(
                Modifier.background(Brush.verticalGradient(listOf(
                    colors.onContainer.copy(alpha = 0.09f), colors.container
                ))).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.player_collapse))
                    }
                    Text(stringResource(R.string.player_full), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(16.dp))
                Artwork(track.artworkUrl, Modifier.widthIn(max = 360.dp).fillMaxWidth(0.9f).aspectRatio(1f),
                    shape = RoundedCornerShape(24.dp))
                Spacer(Modifier.height(24.dp))
                Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                    Text(track.name, style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(track.artistName, style = MaterialTheme.typography.bodyLarge,
                        color = colors.onContainerMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (state.hasError || state.isLoading) {
                        Text(stringResource(if (state.hasError) R.string.player_error else R.string.player_loading))
                    }
                    key(track.id) { SeekBar(state, onSeek) }
                    PlaybackControls(state, colors, onTogglePause, onRepeat, onShuffle, onPrevious, onNext)
                }
                if (track.albumId != null) {
                    TextButton(onClick = onAlbum, colors = ButtonDefaults.textButtonColors(
                        contentColor = colors.onContainer
                    )) { Text(stringResource(R.string.player_album)) }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SeekBar(state: PlayerState, onSeek: (Long) -> Unit) {
    var dragging by remember(state.canSeek) { mutableStateOf<Float?>(null) }
    val label = stringResource(R.string.player_seek)
    val position = dragging?.roundToLong() ?: state.positionMs
    val tint = LocalContentColor.current
    Slider(
        modifier = Modifier.semantics { contentDescription = label },
        enabled = state.canSeek,
        value = position.toFloat(),
        valueRange = 0f..state.durationMs.coerceAtLeast(1L).toFloat(),
        onValueChange = { dragging = it },
        onValueChangeFinished = {
            dragging?.let { onSeek(it.roundToLong()) }
            dragging = null
        },
        colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint,
            inactiveTrackColor = tint.copy(alpha = 0.2f))
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(position.toClockText())
        IconButton(onClick = { onSeek(position - 5000L) }, enabled = state.canSeek && position > 0L) {
            Icon(Icons.Filled.Replay5, stringResource(R.string.player_rewind))
        }
        IconButton(onClick = { onSeek(position + 5000L) }, enabled = state.canSeek && position < state.durationMs) {
            Icon(Icons.Filled.Forward5, stringResource(R.string.player_forward))
        }
        Text(state.durationMs.coerceAtLeast(0L).toClockText())
    }
}
