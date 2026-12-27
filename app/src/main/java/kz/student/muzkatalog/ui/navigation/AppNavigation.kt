package kz.student.muzkatalog.ui.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.R
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.player.PlayerViewModel
import kz.student.muzkatalog.player.WaveMode
import kz.student.muzkatalog.ui.album.AlbumRoute
import kz.student.muzkatalog.ui.album.AlbumViewModel
import kz.student.muzkatalog.ui.artist.ArtistRoute
import kz.student.muzkatalog.ui.artist.ArtistViewModel
import kz.student.muzkatalog.ui.auth.CodeRoute
import kz.student.muzkatalog.ui.auth.CodeViewModel
import kz.student.muzkatalog.ui.auth.LoginRoute
import kz.student.muzkatalog.ui.auth.RegisterRoute
import kz.student.muzkatalog.ui.catalog.CatalogRoute
import kz.student.muzkatalog.ui.components.FloatingVideo
import kz.student.muzkatalog.ui.components.MiniPlayer
import kz.student.muzkatalog.ui.components.dawnBackdrop
import kz.student.muzkatalog.ui.kui.KuiHistoryScreen
import kz.student.muzkatalog.ui.library.LibraryRoute
import kz.student.muzkatalog.ui.player.FullSongStatus
import kz.student.muzkatalog.ui.player.PlayerRoute
import kz.student.muzkatalog.ui.player.VideoHost
import kz.student.muzkatalog.ui.player.VideoPlace
import kz.student.muzkatalog.ui.player.VideoSlots
import kz.student.muzkatalog.ui.player.VideoViewModel
import kz.student.muzkatalog.ui.player.withVideo
import kz.student.muzkatalog.ui.playlists.PlaylistDetailRoute
import kz.student.muzkatalog.ui.playlists.PlaylistDetailViewModel
import kz.student.muzkatalog.ui.playlists.PlaylistsRoute
import kz.student.muzkatalog.ui.profile.AboutScreen
import kz.student.muzkatalog.ui.profile.ChangePasswordRoute
import kz.student.muzkatalog.ui.profile.ProfileRoute
import kz.student.muzkatalog.ui.reviews.ReviewEditorRoute
import kz.student.muzkatalog.ui.reviews.ReviewEditorViewModel
import kz.student.muzkatalog.ui.reviews.ReviewsRoute
import kz.student.muzkatalog.ui.search.SearchRoute
import kz.student.muzkatalog.ui.stats.StatsRoute
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing

private const val MAX_SKIPS = 3
private const val SKIP_DELAY_MS = 1_500L

/** Экран мекенжайлары. Альбомға id аргумент ретінде беріледі. */
object Routes {
    const val SEARCH = "search"
    const val PLAYLISTS = "playlists"
    const val REVIEWS = "reviews"
    const val LIBRARY = "library"
    const val PLAYER = "player"
    const val ARTIST = "artist/{${ArtistViewModel.ARG_NAME}}"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CODE = "code/{${CodeViewModel.ARG_EMAIL}}"
    const val PROFILE = "profile"
    const val PROFILE_PASSWORD = "profile/password"
    const val PROFILE_ABOUT = "profile/about"
    const val STATS = "stats"
    const val KUI_HISTORY = "kui"
    const val ALBUM = "album/{${AlbumViewModel.ARG_ALBUM_ID}}"
    const val PLAYLIST = "playlist/{${PlaylistDetailViewModel.ARG_PLAYLIST_ID}}"
    /** Баға міндетті емес аргумент: альбом бетінде басылған жұлдыз (әдепкі 0). */
    const val REVIEW_EDITOR =
        "review/{${ReviewEditorViewModel.ARG_ALBUM_ID}}?${ReviewEditorViewModel.ARG_RATING}={${ReviewEditorViewModel.ARG_RATING}}"
    fun artist(name: String) = "artist/${Uri.encode(name)}"
    fun code(email: String) = "code/${Uri.encode(email)}"
    fun album(albumId: Long) = "album/$albumId"
    fun playlist(playlistId: Long) = "playlist/$playlistId"
    fun reviewEditor(albumId: Long, rating: Int = 0) = "review/$albumId?rating=$rating"
}

/** Төменгі панельдің төрт бөлімі. */
private enum class TopLevel(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    SEARCH(Routes.SEARCH, R.string.nav_home, Icons.Outlined.Home),
    LIBRARY(Routes.LIBRARY, R.string.nav_library, Icons.Outlined.LibraryMusic),
    PLAYLISTS(Routes.PLAYLISTS, R.string.nav_playlists_short, Icons.AutoMirrored.Outlined.QueueMusic),
    REVIEWS(Routes.REVIEWS, R.string.nav_reviews_short, Icons.Outlined.RateReview)
}

/** Мини-плеер пайда болуы: 200 мс, тек әрекетке жауап (DESIGN.md, «Қозғалыс»). */
private const val MINI_PLAYER_ANIM_MS = 200

/**
 * Сессия бар болса – қолданба, жоқ болса – кіру беттері.
 * Екеуінің навигациясы бөлек, сондықтан кірген соң «Артқа» login-ге қайтармайды,
 * ал key(userId) аккаунт ауысқанда алдыңғы адамның беттерін ұмыттырады.
 */
@Composable
fun AppNavigation() {
    val app = LocalContext.current.applicationContext as MuzKatalogApp
    val userId by app.container.sessionStore.currentUserId.collectAsStateWithLifecycle()
    if (userId == null) {
        AuthNavigation()
    } else {
        key(userId) { MainNavigation() }
    }
}

@Composable
private fun AuthNavigation(navController: NavHostController = rememberNavController()) {
    val playerViewModel: PlayerViewModel = viewModel(factory = PlayerViewModel.Factory)
    // Аккаунттан шыққанда музыка тоқтайды
    LaunchedEffect(Unit) { playerViewModel.stop() }
    val openCode: (String) -> Unit = { navController.navigate(Routes.code(it)) { launchSingleTop = true } }
    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginRoute(
                onRegister = { navController.navigate(Routes.REGISTER) { launchSingleTop = true } },
                onCodeSent = openCode
            )
        }
        composable(Routes.REGISTER) {
            RegisterRoute(onBack = { navController.popBackStack() }, onCodeSent = openCode)
        }
        composable(
            route = Routes.CODE,
            arguments = listOf(navArgument(CodeViewModel.ARG_EMAIL) { type = NavType.StringType })
        ) {
            CodeRoute(onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun MainNavigation(navController: NavHostController = rememberNavController()) {
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    // Панель тек төрт негізгі бөлімде көрінеді, альбом бетінде жасырылады
    val showBottomBar = TopLevel.entries.any { it.route == destination?.route }

    // Activity деңгейіндегі бір плеер: барлық экран бір күйді көреді
    val playerViewModel: PlayerViewModel = viewModel(factory = PlayerViewModel.Factory)
    val videoViewModel: VideoViewModel = viewModel(factory = VideoViewModel.Factory)
    val waveMode by playerViewModel.waveMode.collectAsStateWithLifecycle()
    val rawState by playerViewModel.state.collectAsStateWithLifecycle()
    val song by videoViewModel.song.collectAsStateWithLifecycle()
    val progress by videoViewModel.progress.collectAsStateWithLifecycle()
    val playerState = rawState.withVideo(song, progress)
    LaunchedEffect(rawState.videoRequests, rawState.isVideo) { videoViewModel.onPlayerState(rawState) }
    // Толқын табылмаған әнде тұрып қалмайды. Интернет жоқ болса, қатарынан үш әннен кейін тоқтайды
    var skipped by remember { mutableStateOf(0) }
    LaunchedEffect(song.status, rawState.videoRequests) {
        if (song.status == FullSongStatus.PLAYING) skipped = 0
        if (song.status == FullSongStatus.FAILED && waveMode != null && skipped < MAX_SKIPS) {
            delay(SKIP_DELAY_MS)
            skipped++
            playerViewModel.next()
        }
    }
    // Толық плеер ашық тұрғанда мини-плеер артық
    val isPlayerOpen = destination?.route == Routes.PLAYER
    val hasMiniPlayer = playerState.track != null && !isPlayerOpen
    val slots = remember { VideoSlots() }
    var isVideoMinimized by rememberSaveable { mutableStateOf(false) }
    // Ойнату басылса не басқа ән қосылса, видео қайта ашылады
    LaunchedEffect(rawState.videoRequests) { isVideoMinimized = false }
    // Видео бұрышта қалқып тұрады, ал жіңішке жолақ тек видеосыз әнге немесе жиналған видеоға керек
    val hasFloatingVideo = hasMiniPlayer && playerState.isVideo && !playerState.hasError && !isVideoMinimized
    val hasMiniBar = hasMiniPlayer && !hasFloatingVideo
    val app = LocalContext.current.applicationContext as MuzKatalogApp
    val playerSettings by app.container.playerSettings.settings.collectAsStateWithLifecycle()

    val background = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.dawnBackdrop(background),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            // Жоғарғы жақты әр экран өзі шешеді: альбом түсі статус-бардың астына дейін жетеді
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                BottomPanel(
                    playerState = playerState,
                    hasMiniPlayer = hasMiniBar,
                    hasMenu = showBottomBar,
                    playerViewModel = playerViewModel,
                    onOpenPlayer = { navController.navigate(Routes.PLAYER) { launchSingleTop = true } }
                ) { AppBottomBar(destination, navController) }
            },
            floatingActionButton = {
                if (hasFloatingVideo) {
                    FloatingVideo(
                        state = playerState,
                        onTogglePause = playerViewModel::togglePause,
                        onMinimize = { isVideoMinimized = true },
                        onOpen = { navController.navigate(Routes.PLAYER) { launchSingleTop = true } },
                        onNext = playerViewModel::next,
                        videoSlot = slots.modifier(VideoPlace.MINI),
                        modifier = if (showBottomBar) Modifier else Modifier.navigationBarsPadding()
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.SEARCH,
                modifier = Modifier
                    .padding(innerPadding)
                    .then(if (!showBottomBar && !hasMiniBar && destination?.route != Routes.PLAYER) Modifier.navigationBarsPadding() else Modifier)
            ) {
                composable(Routes.SEARCH) {
                    SearchRoute(
                        onAlbumClick = { navController.navigate(Routes.album(it)) },
                        onPlayTrack = playerViewModel::play,
                        onProfileClick = { navController.navigate(Routes.PROFILE) { launchSingleTop = true } },
                        idleContent = {
                            CatalogRoute(
                                playerState = playerState,
                                waveMode = waveMode,
                                onWave = playerViewModel::playWave,
                                onOpenOffline = { navController.openOffline() },
                                onKuiHistory = { navController.navigate(Routes.KUI_HISTORY) { launchSingleTop = true } },
                                onPlay = playerViewModel::playQueue,
                                onArtistClick = { navController.navigate(Routes.artist(it.name)) }
                            )
                        },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
                composable(Routes.PLAYER) {
                    PlayerRoute(
                        state = playerState,
                        waveMode = waveMode,
                        onOpenOffline = { navController.openOffline() },
                        onVideoOff = { playerViewModel.playWave(WaveMode.FOR_YOU) },
                        onTogglePause = playerViewModel::togglePause,
                        onSeek = { if (rawState.isVideo) videoViewModel.seekTo(it) else playerViewModel.seekTo(it) },
                        onPlayNext = playerViewModel::jumpTo,
                        onRetry = videoViewModel::retry,
                        videoSlot = slots.modifier(VideoPlace.PLAYER),
                        onNext = playerViewModel::next,
                        onPrevious = playerViewModel::previous,
                        onOpenAlbum = { albumId ->
                            // Плеердің орнына альбом ашылады: «Артқа» басқанда екі рет қайтпайды
                            navController.navigate(Routes.album(albumId)) {
                                popUpTo(Routes.PLAYER) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenArtist = { name ->
                            navController.navigate(Routes.artist(name)) {
                                popUpTo(Routes.PLAYER) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onClose = { navController.popBackStack(Routes.PLAYER, inclusive = true) }
                    )
                }
                composable(
                    route = Routes.ARTIST,
                    arguments = listOf(navArgument(ArtistViewModel.ARG_NAME) { type = NavType.StringType })
                ) {
                    ArtistRoute(
                        playerState = playerState,
                        onPlay = playerViewModel::playQueue,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.LIBRARY) {
                    LibraryRoute(
                        playerState = playerState,
                        onPlay = playerViewModel::playQueue,
                        onArtistClick = { navController.navigate(Routes.artist(it.name)) },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
                composable(Routes.PROFILE) {
                    ProfileRoute(
                        onBack = { navController.popBackStack() },
                        onPlaylists = { navController.navigateToTopLevel(Routes.PLAYLISTS) },
                        onReviews = { navController.navigateToTopLevel(Routes.REVIEWS) },
                        onStats = { navController.navigate(Routes.STATS) { launchSingleTop = true } },
                        onChangePassword = { navController.navigate(Routes.PROFILE_PASSWORD) { launchSingleTop = true } },
                        onAbout = { navController.navigate(Routes.PROFILE_ABOUT) { launchSingleTop = true } }
                    )
                }
                composable(Routes.PROFILE_PASSWORD) {
                    ChangePasswordRoute(onClose = { navController.popBackStack() })
                }
                composable(Routes.STATS) {
                    StatsRoute(onBack = { navController.popBackStack() })
                }
                composable(Routes.KUI_HISTORY) {
                    KuiHistoryScreen(
                        onBack = { navController.popBackStack() },
                        onKuishiClick = { navController.navigate(Routes.artist(it)) }
                    )
                }
                composable(Routes.PROFILE_ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.PLAYLISTS) {
                    PlaylistsRoute(
                        onPlaylistClick = { navController.navigate(Routes.playlist(it)) },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
                composable(
                    route = Routes.PLAYLIST,
                    arguments = listOf(navArgument(PlaylistDetailViewModel.ARG_PLAYLIST_ID) { type = NavType.LongType })
                ) {
                    PlaylistDetailRoute(
                        playerState = playerState,
                        onPlay = playerViewModel::playQueue,
                        onTogglePause = playerViewModel::togglePause,
                        onGoToSearch = { navController.navigateToTopLevel(Routes.SEARCH) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.REVIEWS) {
                    ReviewsRoute(
                        onAlbumClick = { navController.navigate(Routes.album(it)) },
                        onGoToSearch = { navController.navigateToTopLevel(Routes.SEARCH) },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
                composable(
                    route = Routes.REVIEW_EDITOR,
                    arguments = listOf(
                        navArgument(ReviewEditorViewModel.ARG_ALBUM_ID) { type = NavType.LongType },
                        navArgument(ReviewEditorViewModel.ARG_RATING) {
                            type = NavType.IntType
                            defaultValue = 0
                        }
                    )
                ) {
                    ReviewEditorRoute(onClose = { navController.popBackStack() })
                }
                composable(
                    route = Routes.ALBUM,
                    arguments = listOf(navArgument(AlbumViewModel.ARG_ALBUM_ID) { type = NavType.LongType })
                ) {
                    AlbumRoute(
                        playerState = playerState,
                        onPlay = playerViewModel::playQueue,
                        onTogglePause = playerViewModel::togglePause,
                        onBack = { navController.popBackStack() },
                        onWriteReview = { albumId, rating -> navController.navigate(Routes.reviewEditor(albumId, rating)) }
                    )
                }
            }
        }
        VideoHost(
            video = videoViewModel,
            song = song,
            speed = playerSettings.speed,
            bounds = slots[if (isPlayerOpen) VideoPlace.PLAYER else VideoPlace.MINI],
            isMinimized = isVideoMinimized && !isPlayerOpen,
            onEnded = {
                if (rawState.isVideo) {
                    if (playerSettings.repeatOne) {
                        videoViewModel.seekTo(0L)
                        videoViewModel.controller.play()
                    } else if (playerSettings.autoplay) playerViewModel.next()
                }
            }
        )
    }
}

/** Мини-плеер мен мәзір бір панельде: төменгі жақ екі бөлек жолаққа бөлінбейді. */
@Composable
private fun BottomPanel(
    playerState: PlayerState,
    hasMiniPlayer: Boolean,
    hasMenu: Boolean,
    playerViewModel: PlayerViewModel,
    onOpenPlayer: () -> Unit,
    menu: @Composable () -> Unit
) {
    if (!hasMiniPlayer && !hasMenu) return
    Surface(
        shape = Radius.panel,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = Spacing.m, vertical = Spacing.s)
    ) {
        Column {
            AnimatedVisibility(
                visible = hasMiniPlayer,
                enter = fadeIn(tween(MINI_PLAYER_ANIM_MS)) + slideInVertically(tween(MINI_PLAYER_ANIM_MS)) { it / 2 },
                exit = fadeOut(tween(MINI_PLAYER_ANIM_MS)) + slideOutVertically(tween(MINI_PLAYER_ANIM_MS)) { it / 2 }
            ) {
                MiniPlayer(
                    state = playerState,
                    onTogglePause = playerViewModel::togglePause,
                    onClose = playerViewModel::stop,
                    onOpen = onOpenPlayer,
                    onNext = playerViewModel::next
                )
            }
            if (hasMenu) menu()
        }
    }
}

@Composable
private fun AppBottomBar(destination: NavDestination?, navController: NavHostController) {
    // Жүйелік жолақтың орнын панельдің өзі қалдырады
    NavigationBar(
        modifier = Modifier.height(Spacing.navBar),
        containerColor = Color.Transparent,
        windowInsets = WindowInsets(0)
    ) {
        TopLevel.entries.forEach { item ->
            NavigationBarItem(
                selected = destination?.hierarchy?.any { it.route == item.route } == true,
                onClick = { navController.navigateToTopLevel(item.route) },
                icon = { Icon(item.icon, contentDescription = null) },
                // Ұзын сөз екі жолға бөлінбейді
                label = { Text(stringResource(item.label), maxLines = 1, softWrap = false) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

/**
 * Бөлімдер арасында ауысқанда әр бөлімнің күйі сақталады:
 * іздеу мәтіні мен тізім орны жоғалмайды.
 */
private fun NavHostController.navigateToTopLevel(route: String) {
    // Басты бет әрқашан стектің түбінде тұр: соған қайтамыз. navigate + restoreState оның орнына
    // «Музыкамның» сақталған күйін қайтарып жіберуі мүмкін
    if (route == Routes.SEARCH && popBackStack(route, inclusive = false, saveState = true)) return
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** «Музыкам» әрқашан «Офлайн» бөлімінен ашылады, сондықтан бұрынғы күйін қайтармаймыз. */
private fun NavHostController.openOffline() = navigate(Routes.LIBRARY) {
    popUpTo(Routes.SEARCH)
    launchSingleTop = true
}
