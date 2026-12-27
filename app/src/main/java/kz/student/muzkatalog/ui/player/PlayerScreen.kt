package kz.student.muzkatalog.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toClockText
import kz.student.muzkatalog.data.mapper.toThumbnail
import kz.student.muzkatalog.domain.model.PlayerSettings
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.WaveMode
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.Vinyl
import kz.student.muzkatalog.ui.components.dawnBackdrop
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.components.listDuration
import kz.student.muzkatalog.ui.playlists.AddToPlaylistSheet
import kz.student.muzkatalog.ui.playlists.AddToPlaylistViewModel
import kz.student.muzkatalog.ui.theme.Apricot
import kz.student.muzkatalog.ui.theme.OnApricot
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

@Composable
fun PlayerRoute(
    state: PlayerState,
    waveMode: WaveMode?,
    onOpenOffline: () -> Unit,
    /** Видео өшірілді: орнына видеосыз музыка қосылады. */
    onVideoOff: () -> Unit,
    onTogglePause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onClose: () -> Unit,
    onPlayNext: (Track) -> Unit,
    onRetry: () -> Unit,
    videoSlot: Modifier,
    viewModel: PlayerActionsViewModel = viewModel(factory = PlayerActionsViewModel.Factory),
    addViewModel: AddToPlaylistViewModel = viewModel(factory = AddToPlaylistViewModel.Factory)
) {
    val actions by viewModel.actions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var editingLyrics by remember { mutableStateOf(false) }
    var showsLyrics by rememberSaveable { mutableStateOf(false) }
    val isLoadingLyrics by viewModel.isLoadingLyrics.collectAsStateWithLifecycle()
    var explainsOffline by remember { mutableStateOf(false) }
    val addState by addViewModel.uiState.collectAsStateWithLifecycle()
    val track = state.track
    val context = LocalContext.current
    var asksVideoOff by remember { mutableStateOf(false) }
    LaunchedEffect(track?.id) { track?.let(viewModel::onTrackChange) }
    val lyricsPane: @Composable (Modifier) -> Unit = { modifier ->
        LyricsPane(
            lyrics = actions.lyrics,
            isLoading = isLoadingLyrics,
            state = state,
            onSeek = onSeek,
            onEdit = { editingLyrics = true },
            onClose = { showsLyrics = false },
            modifier = modifier
        )
    }
    PlayerScreen(
        state = state,
        waveMode = waveMode,
        actions = actions,
        settings = settings,
        lyricsPane = lyricsPane.takeIf { showsLyrics },
        videoSlot = videoSlot,
        onVideoOff = { asksVideoOff = true },
        onRetry = onRetry,
        onOpenYoutube = { track?.let(context::openInYoutube) },
        onPlayNext = onPlayNext,
        onTogglePause = onTogglePause,
        onSeek = onSeek,
        onNext = onNext,
        onPrevious = onPrevious,
        onDownload = {
            if (actions.download == PlayerDownload.NOT_ALLOWED) explainsOffline = true else viewModel.download()
        },
        onAddToPlaylist = { track?.let(addViewModel::open) },
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onReaction = { reaction ->
            // Ұнамаған тректі соңына дейін тыңдатпаймыз
            if (reaction == Reaction.DISLIKE && actions.reaction != Reaction.DISLIKE) onNext()
            viewModel.toggleReaction(reaction)
        },
        onToggleShuffle = viewModel::toggleShuffle,
        onToggleRepeat = viewModel::toggleRepeat,
        onToggleAutoplay = viewModel::toggleAutoplay,
        onSpeed = viewModel::setSpeed,
        onToggleLyrics = { showsLyrics = !showsLyrics },
        onClose = onClose
    )
    BackHandler(enabled = showsLyrics) { showsLyrics = false }
    if (asksVideoOff) {
        AlertDialog(
            onDismissRequest = { asksVideoOff = false },
            title = { Text(stringResource(R.string.video_off_title)) },
            text = { Text(stringResource(R.string.video_off_body)) },
            confirmButton = {
                TextButton(onClick = {
                    asksVideoOff = false
                    viewModel.turnOffYoutube()
                    onVideoOff()
                }) { Text(stringResource(R.string.video_off_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { asksVideoOff = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
    if (explainsOffline) {
        AlertDialog(
            onDismissRequest = { explainsOffline = false },
            title = { Text(stringResource(R.string.offline_title)) },
            text = { Text(stringResource(R.string.offline_own_file)) },
            confirmButton = {
                TextButton(onClick = {
                    explainsOffline = false
                    onOpenOffline()
                }) { Text(stringResource(R.string.library_import)) }
            },
            dismissButton = {
                TextButton(onClick = { explainsOffline = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
    if (editingLyrics) {
        LyricsDialog(
            initial = actions.lyrics?.text.orEmpty(),
            onSave = viewModel::saveLyrics,
            onDismiss = { editingLyrics = false }
        )
    }
    AddToPlaylistSheet(
        state = addState,
        onToggle = addViewModel::toggle,
        onCreate = addViewModel::createAndAdd,
        onDismiss = addViewModel::close
    )
}

/** Плеер беті: фоны басты беттікіндей, жоғарыда айналатын табақ, астында басқару мен кезек. */
@Composable
fun PlayerScreen(
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    state: PlayerState,
    waveMode: WaveMode?,
    actions: PlayerActions,
    settings: PlayerSettings,
    /** null – табақ көрініп тұр, әйтпесе орнында ән мәтіні. */
    lyricsPane: (@Composable (Modifier) -> Unit)?,
    videoSlot: Modifier,
    onVideoOff: () -> Unit,
    onRetry: () -> Unit,
    onOpenYoutube: () -> Unit,
    onPlayNext: (Track) -> Unit,
    onTogglePause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReaction: (Reaction) -> Unit,
    onToggleAutoplay: () -> Unit,
    onSpeed: (Float) -> Unit,
    onToggleLyrics: () -> Unit,
    onClose: () -> Unit
) {
    // Плеер тоқтаса (мысалы, аккаунттан шықса), көрсететін ештеңе жоқ
    LaunchedEffect(state.track == null) {
        if (state.track == null) onClose()
    }
    val track = state.track ?: return
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hasVideo = state.isVideo && !state.hasError

    Surface(color = MaterialTheme.colorScheme.background, contentColor = ink, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .dawnBackdrop(MaterialTheme.colorScheme.background)
                .systemBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Кіші экранда бәрі сыюы керек: ойнату батырмалары видеоның жанына көшеді, табақ ән атының қасына түседі
            val isCompact = hasVideo && maxHeight < Spacing.playerCompactHeight
            val vinylSize = when {
                !hasVideo -> Spacing.playerVinylLarge
                isCompact -> (maxHeight - Spacing.playerFixedCompact).coerceIn(Spacing.playerVinylMin, Spacing.playerVinylCompact)
                else -> (maxHeight - Spacing.playerFixedVideo).coerceIn(Spacing.playerVinylMin, Spacing.playerVinyl)
            }
            Column(
                modifier = Modifier
                    .widthIn(max = Spacing.playerMaxWidth)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerTopBar(track, waveMode != null, onClose, onOpenArtist)
                lyricsPane?.invoke(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.xl)
                )
                // Видео мен мәтін қатар тұрса, орын тар: басқару видеоның жанына көшеді
                if (!hasVideo || lyricsPane == null) {
                    Column(
                        modifier = Modifier
                            .then(if (lyricsPane == null) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier)
                            .fillMaxWidth()
                            .padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.l),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.l)
                    ) {
                        if (lyricsPane == null && !isCompact) {
                            // Беттің негізгі суреті – мұқабасы айналып тұрған табақ
                            Vinyl(
                                coverUrl = track.artworkUrl,
                                name = track.name,
                                spinning = state.isPlaying && !state.isLoading,
                                modifier = Modifier.size(vinylSize),
                                labelFraction = 0.66f
                            )
                        }
                        GlassCard {
                            if (isCompact) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Vinyl(
                                        coverUrl = track.artworkUrl,
                                        name = track.name,
                                        spinning = state.isPlaying && !state.isLoading,
                                        modifier = Modifier.size(vinylSize),
                                        labelFraction = 0.66f
                                    )
                                    Column(Modifier.weight(1f)) {
                                        TrackTitle(track, false, muted, onOpenArtist, maxLines = 1)
                                        Row {
                                            ReactionButton(Reaction.LIKE, actions.reaction, onReaction)
                                            ReactionButton(Reaction.DISLIKE, actions.reaction, onReaction)
                                        }
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TrackTitle(track, state.hasError && !state.isVideo, muted, onOpenArtist, Modifier.weight(1f))
                                    ReactionButton(Reaction.LIKE, actions.reaction, onReaction)
                                    ReactionButton(Reaction.DISLIKE, actions.reaction, onReaction)
                                }
                            }
                            if (state.isVideo && state.hasError) FailedNote(muted, onRetry, onOpenYoutube)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconToggleButton(settings.shuffle, { onToggleShuffle() }) {
                                    Icon(Icons.Filled.Shuffle, stringResource(R.string.player_shuffle),
                                        tint = if (settings.shuffle) MaterialTheme.colorScheme.primary else muted)
                                }
                                Box(Modifier.weight(1f)) { SeekBar(state, ink, muted, onSeek) }
                                IconToggleButton(settings.repeatOne, { onToggleRepeat() }) {
                                    Icon(Icons.Filled.RepeatOne, stringResource(R.string.player_repeat_one),
                                        tint = if (settings.repeatOne) MaterialTheme.colorScheme.primary else muted)
                                }
                            }
                            Controls(state, onPrevious, onTogglePause, onNext, onSeek, isCompact)
                            Spacer(Modifier.height(Spacing.s))
                            PlayerActionBar(
                                actions = actions,
                                settings = settings,
                                onToggleAutoplay = onToggleAutoplay,
                                onSpeed = onSpeed,
                                onDownload = onDownload,
                                onAddToPlaylist = onAddToPlaylist,
                                onOpenAlbum = track.albumId?.let { albumId -> { onOpenAlbum(albumId) } },
                                isLyricsShown = lyricsPane != null,
                                onToggleLyrics = onToggleLyrics
                            )
                        }
                        if (lyricsPane == null && !hasVideo && state.upNext.isNotEmpty()) UpNext(state.upNext, muted, onPlayNext)
                    }
                }
                if (hasVideo) {
                    // YouTube ережесі: видео жасырылмайды және 200×200-ден кіші болмайды
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.l)
                            .background(glass(), Radius.panel)
                            .padding(Spacing.m)
                            .height(Spacing.miniVideo),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s)
                    ) {
                        Box(
                            Modifier
                                .size(Spacing.miniVideo)
                                .background(Color.Black)
                                .then(videoSlot)
                        )
                        when {
                            lyricsPane != null -> VideoControls(track, state, muted, onTogglePause, onNext, Modifier.weight(1f))
                            isCompact -> CompactControls(state, onPrevious, onTogglePause, onNext, onVideoOff, Modifier.weight(1f))
                            else -> VideoSide(state.upNext, muted, onPlayNext, onVideoOff, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** Видеоның жанындағы тар орын: келесі үш ән және видеоны өшіру. */
@Composable
private fun VideoSide(
    tracks: List<Track>,
    muted: Color,
    onPlay: (Track) -> Unit,
    onVideoOff: () -> Unit,
    modifier: Modifier
) {
    Column(modifier) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (tracks.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.player_up_next),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
            }
            tracks.forEach { track ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPlay(track) }
                        .padding(vertical = Spacing.s)
                ) {
                    Text(track.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        TextButton(onClick = onVideoOff) { Text(stringResource(R.string.video_off)) }
    }
}

/** Кіші экран: ойнату батырмалары видеоның жанында, әрқашан көрініп тұрады. */
@Composable
private fun CompactControls(
    state: PlayerState,
    onPrevious: () -> Unit,
    onTogglePause: () -> Unit,
    onNext: () -> Unit,
    onVideoOff: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PlayButton(state, onTogglePause)
        Row {
            IconButton(onClick = onPrevious, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.player_previous))
            }
            IconButton(onClick = onNext, enabled = state.hasNext, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.player_next))
            }
        }
        TextButton(onClick = onVideoOff) {
            Text(
                text = stringResource(R.string.video_off),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Ән мәтіні ашық тұрғанда видеоның жанында тек ең керегі қалады. */
@Composable
private fun VideoControls(
    track: Track,
    state: PlayerState,
    muted: Color,
    onTogglePause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier
) {
    Column(modifier) {
        Text(track.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayButton(state, onTogglePause)
            IconButton(onClick = onNext, enabled = state.hasNext, modifier = Modifier.size(Spacing.avatar)) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.player_next),
                    modifier = Modifier.size(Spacing.starInput)
                )
            }
        }
    }
}

@Composable
private fun PlayerTopBar(track: Track, isWave: Boolean, onClose: () -> Unit, onOpenArtist: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = stringResource(R.string.back))
        }
        Text(
            text = stringResource(if (isWave) R.string.wave_title else R.string.track_now_playing),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { onOpenArtist(track.artistName) }, enabled = track.artistName.isNotEmpty()) {
            Icon(Icons.Outlined.Person, contentDescription = stringResource(R.string.player_open_artist))
        }
    }
}

@Composable
private fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = glass(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = Radius.panel,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(Spacing.l), content = content)
    }
}

@Composable
private fun Controls(
    state: PlayerState,
    onPrevious: () -> Unit,
    onTogglePause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    compact: Boolean
) {
    val canSeek = !state.hasError && !state.isLoading && state.durationMs > 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!compact) IconButton(onClick = onPrevious, modifier = Modifier.size(Spacing.avatar)) {
            Icon(
                Icons.Filled.SkipPrevious,
                contentDescription = stringResource(R.string.player_previous),
                modifier = Modifier.size(Spacing.starInput)
            )
        }
        IconButton(
            onClick = { onSeek((state.positionMs - 5_000L).coerceAtLeast(0L)) },
            enabled = canSeek && state.positionMs > 0
        ) {
            Icon(Icons.Filled.Replay5, stringResource(R.string.player_back_five))
        }
        if (!compact) PlayButton(state, onTogglePause)
        IconButton(
            onClick = { onSeek((state.positionMs + 5_000L).coerceAtMost(state.durationMs)) },
            enabled = canSeek && state.positionMs < state.durationMs
        ) {
            Icon(Icons.Filled.Forward5, stringResource(R.string.player_forward_five))
        }
        if (!compact) IconButton(onClick = onNext, enabled = state.hasNext, modifier = Modifier.size(Spacing.avatar)) {
            Icon(
                Icons.Filled.SkipNext,
                contentDescription = stringResource(R.string.player_next),
                modifier = Modifier.size(Spacing.starInput)
            )
        }
    }
}

/** Кезектегі әндер: басса, сол әнге секіреді. */
@Composable
private fun UpNext(tracks: List<Track>, muted: Color, onPlay: (Track) -> Unit) {
    GlassCard {
        Text(
            text = stringResource(R.string.player_up_next),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(Spacing.s))
        tracks.forEach { track ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Radius.medium)
                    .clickable { onPlay(track) }
                    .padding(vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                Artwork(track.artworkUrl?.toThumbnail(), Modifier.size(Spacing.artworkRow), Radius.medium, track.name)
                Column(Modifier.weight(1f)) {
                    Text(track.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(track.listDuration(), style = MaterialTheme.typography.bodySmall.merge(TabularNumbers), color = muted)
            }
        }
    }
}

/** Ән аты мен орындаушысы. Орындаушыны басса, оның беті ашылады. */
@Composable
private fun TrackTitle(
    track: Track,
    hasError: Boolean,
    muted: Color,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 2
) {
    Column(modifier) {
        Text(
            text = track.name,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = if (hasError) stringResource(R.string.library_play_error) else track.artistName,
            style = MaterialTheme.typography.bodyLarge,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clickable(
                    enabled = track.artistName.isNotEmpty(),
                    onClickLabel = stringResource(R.string.player_open_artist)
                ) { onOpenArtist(track.artistName) }
                .padding(vertical = Spacing.xs)
        )
    }
}

/** Ән ашылмаса ғана көрінеді. */
@Composable
private fun FailedNote(muted: Color, onRetry: () -> Unit, onOpenYoutube: () -> Unit) {
    Text(stringResource(R.string.player_full_failed), style = MaterialTheme.typography.bodyMedium, color = muted)
    Row {
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        TextButton(onClick = onOpenYoutube) { Text(stringResource(R.string.player_full_youtube)) }
    }
}

/** Ұнады не ұнамады. Таңдалғаны толтырылған белгішемен көрінеді. */
@Composable
private fun ReactionButton(kind: Reaction, selected: Reaction?, onReaction: (Reaction) -> Unit) {
    val isSelected = selected == kind
    val isLike = kind == Reaction.LIKE
    IconToggleButton(checked = isSelected, onCheckedChange = { onReaction(kind) }) {
        Icon(
            imageVector = when {
                isLike -> if (isSelected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                else -> if (isSelected) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown
            },
            contentDescription = stringResource(if (isLike) R.string.player_like else R.string.player_dislike),
            tint = if (isSelected) MaterialTheme.colorScheme.primary else LocalContentColor.current
        )
    }
}

/** Барлық қосымша әрекет бір қатарда: белгіше, астында қысқа атауы. */
@Composable
private fun PlayerActionBar(
    actions: PlayerActions,
    settings: PlayerSettings,
    onToggleAutoplay: () -> Unit,
    onSpeed: (Float) -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    isLyricsShown: Boolean,
    onToggleLyrics: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        ActionItem(
            label = stringResource(R.string.player_action_autoplay),
            description = stringResource(if (settings.autoplay) R.string.player_autoplay_on else R.string.player_autoplay_off),
            isActive = settings.autoplay,
            onClick = onToggleAutoplay
        ) { Icon(Icons.Outlined.AllInclusive, contentDescription = null) }
        SpeedItem(settings.speed, onSpeed)
        val isDone = actions.download == PlayerDownload.DONE
        val label = stringResource(
            when (actions.download) {
                PlayerDownload.IN_PROGRESS -> R.string.player_downloading
                PlayerDownload.DONE -> R.string.player_downloaded
                PlayerDownload.FAILED -> R.string.player_download_retry
                else -> R.string.player_download
            }
        )
        ActionItem(
            label = label,
            description = label,
            isActive = isDone,
            enabled = !isDone && actions.download != PlayerDownload.IN_PROGRESS,
            onClick = onDownload
        ) { Icon(if (isDone) Icons.Outlined.DownloadDone else Icons.Outlined.Download, contentDescription = null) }
        if (actions.canAddToPlaylist) {
            ActionItem(
                label = stringResource(R.string.player_action_playlist),
                description = stringResource(R.string.add_to_playlist),
                onClick = onAddToPlaylist
            ) { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = null) }
        }
        if (onOpenAlbum != null) {
            ActionItem(
                label = stringResource(R.string.player_action_album),
                description = stringResource(R.string.player_open_album),
                onClick = onOpenAlbum
            ) { Icon(Icons.Outlined.Album, contentDescription = null) }
        }
        ActionItem(
            label = stringResource(R.string.player_action_lyrics),
            description = stringResource(if (isLyricsShown) R.string.lyrics_close else R.string.lyrics_title),
            isActive = isLyricsShown,
            onClick = onToggleLyrics
        ) { Icon(Icons.Outlined.Lyrics, contentDescription = null) }
    }
}

/** Жылдамдық: басса, тізім ашылады, керегін таңдайсыз. */
@Composable
private fun SpeedItem(speed: Float, onSpeed: (Float) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    // 1.0 → «1x», 1.25 → «1.25x»
    fun Float.label() = toString().removeSuffix(".0") + "x"
    ActionItem(
        label = stringResource(R.string.player_action_speed),
        description = stringResource(R.string.player_speed, speed.label()),
        isActive = speed != 1f,
        onClick = { isOpen = true }
    ) {
        Text(speed.label(), style = MaterialTheme.typography.titleSmall)
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            PlayerSettings.SPEEDS.forEach { value ->
                DropdownMenuItem(
                    text = { Text(value.label()) },
                    leadingIcon = { if (value == speed) Icon(Icons.Outlined.Check, contentDescription = null) },
                    onClick = {
                        onSpeed(value)
                        isOpen = false
                    }
                )
            }
        }
    }
}

/** description – TalkBack-ке толық мағынасы, label – экрандағы қысқа атауы. */
@Composable
private fun ActionItem(
    label: String,
    description: String,
    onClick: () -> Unit,
    isActive: Boolean = false,
    enabled: Boolean = true,
    icon: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalContentColor provides if (isActive) MaterialTheme.colorScheme.primary else LocalContentColor.current) {
        Column(
            modifier = Modifier
                .widthIn(min = Spacing.iconLarge)
                .clip(Radius.medium)
                .clickable(enabled = enabled, onClickLabel = description, onClick = onClick)
                .padding(vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.height(Spacing.xl), contentAlignment = Alignment.Center) { icon() }
            Spacer(Modifier.height(Spacing.xs))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LyricsDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lyrics_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.lyrics_field)) },
                minLines = 6,
                modifier = Modifier.heightIn(max = Spacing.lyricsFieldMax)
            )
        },
        confirmButton = {
            TextButton(onClick = {
                // Өзгермесе, сақтамаймыз: жолдардың уақыты жоғалып кетпейді
                if (text != initial) onSave(text)
                onDismiss()
            }) { Text(stringResource(R.string.profile_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun PlayButton(state: PlayerState, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = !state.isLoading && !state.hasError,
        shape = CircleShape,
        color = Apricot,
        contentColor = OnApricot,
        modifier = Modifier.size(Spacing.playerButton)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (state.isLoading) {
                CircularProgressIndicator(color = OnApricot)
            } else {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play),
                    modifier = Modifier.size(Spacing.starInput)
                )
            }
        }
    }
}

@Composable
private fun SeekBar(
    state: PlayerState,
    color: Color,
    muted: Color,
    onSeek: (Long) -> Unit
) {
    // Саусақ сырғытып тұрғанда плеердің өз позициясы кедергі жасамауы керек
    var dragging by remember(state.track?.id) { mutableStateOf<Float?>(null) }
    val shown = dragging ?: state.progress
    val label = stringResource(R.string.player_seek)
    Column(Modifier.fillMaxWidth()) {
        Slider(
            value = shown,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek((it * state.durationMs).toLong()) }
                dragging = null
            },
            enabled = state.durationMs > 0 && !state.hasError,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = color.copy(alpha = 0.25f)
            ),
            modifier = Modifier.semantics { contentDescription = label }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val style = MaterialTheme.typography.bodySmall.merge(TabularNumbers)
            Text((shown * state.durationMs).toLong().toClockText(), style = style, color = muted)
            Text(state.durationMs.toClockText(), style = style, color = muted)
        }
    }
}
