package kz.student.muzkatalog.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kz.student.muzkatalog.ui.components.FullPlayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import kz.student.muzkatalog.R
import kz.student.muzkatalog.player.PlayerViewModel
import kz.student.muzkatalog.ui.album.AlbumRoute
import kz.student.muzkatalog.ui.album.AlbumViewModel
import kz.student.muzkatalog.ui.components.MiniPlayer
import kz.student.muzkatalog.ui.playlists.PlaylistDetailRoute
import kz.student.muzkatalog.ui.playlists.PlaylistDetailViewModel
import kz.student.muzkatalog.ui.playlists.PlaylistsRoute
import kz.student.muzkatalog.ui.reviews.ReviewEditorRoute
import kz.student.muzkatalog.ui.reviews.ReviewEditorViewModel
import kz.student.muzkatalog.ui.reviews.ReviewsRoute
import kz.student.muzkatalog.ui.search.SearchRoute

/** Экран мекенжайлары. Альбомға id аргумент ретінде беріледі. */
object Routes {
    const val SEARCH = "search"
    const val PLAYLISTS = "playlists"
    const val REVIEWS = "reviews"
    const val ALBUM = "album/{${AlbumViewModel.ARG_ALBUM_ID}}"
    const val PLAYLIST = "playlist/{${PlaylistDetailViewModel.ARG_PLAYLIST_ID}}"
    /** Баға міндетті емес аргумент: альбом бетінде басылған жұлдыз (әдепкі 0). */
    const val REVIEW_EDITOR =
        "review/{${ReviewEditorViewModel.ARG_ALBUM_ID}}?${ReviewEditorViewModel.ARG_RATING}={${ReviewEditorViewModel.ARG_RATING}}"
    fun album(albumId: Long) = "album/$albumId"
    fun playlist(playlistId: Long) = "playlist/$playlistId"
    fun reviewEditor(albumId: Long, rating: Int = 0) = "review/$albumId?rating=$rating"
}

/** Төменгі панельдің үш бөлімі. */
private enum class TopLevel(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    SEARCH(Routes.SEARCH, R.string.nav_search, Icons.Outlined.Search),
    PLAYLISTS(Routes.PLAYLISTS, R.string.nav_playlists, Icons.AutoMirrored.Outlined.QueueMusic),
    REVIEWS(Routes.REVIEWS, R.string.nav_reviews, Icons.Outlined.RateReview)
}

/** Мини-плеер пайда болуы: 200 мс, тек әрекетке жауап (DESIGN.md, «Қозғалыс»). */
private const val MINI_PLAYER_ANIM_MS = 200

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    // Панель тек үш негізгі бөлімде көрінеді, альбом бетінде жасырылады
    val showBottomBar = TopLevel.entries.any { it.route == destination?.route }

    // Activity деңгейіндегі бір плеер: барлық экран бір күйді көреді
    val playerViewModel: PlayerViewModel = viewModel(factory = PlayerViewModel.Factory)
    val playerState by playerViewModel.state.collectAsStateWithLifecycle()
    val hasMiniPlayer = playerState.track != null
    var expanded by rememberSaveable { mutableStateOf(false) }
    if (expanded && hasMiniPlayer) {
        FullPlayer(
            state = playerState,
            onDismiss = { expanded = false },
            onAlbum = {
                expanded = false
                playerState.track?.albumId?.let { navController.navigate(Routes.album(it)) }
            },
            onSeek = playerViewModel::seekTo,
            onTogglePause = playerViewModel::togglePause,
            onRepeat = playerViewModel::toggleRepeat,
            onShuffle = playerViewModel::toggleShuffle,
            onPrevious = playerViewModel::previous,
            onNext = playerViewModel::next
        )
    }

    Scaffold(
        // Жоғарғы жақты әр экран өзі шешеді: альбом түсі статус-бардың астына дейін жетеді
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            Column {
                AnimatedVisibility(
                    visible = hasMiniPlayer,
                    enter = fadeIn(tween(MINI_PLAYER_ANIM_MS)) + slideInVertically(tween(MINI_PLAYER_ANIM_MS)) { it / 2 },
                    exit = fadeOut(tween(MINI_PLAYER_ANIM_MS)) + slideOutVertically(tween(MINI_PLAYER_ANIM_MS)) { it / 2 }
                ) {
                    MiniPlayer(
                        state = playerState,
                        onTogglePause = playerViewModel::togglePause,
                        onRepeat = playerViewModel::toggleRepeat,
                        onShuffle = playerViewModel::toggleShuffle,
                        onPrevious = playerViewModel::previous,
                        onNext = playerViewModel::next,
                        onClose = playerViewModel::stop,
                        onOpen = { expanded = true },
                        // Панель жоқ болса, мини-плеер жүйелік жолақтың үстінде тұруы керек
                        modifier = if (showBottomBar) Modifier else Modifier.navigationBarsPadding()
                    )
                }
                if (showBottomBar) {
                    AppBottomBar(destination, navController)
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SEARCH,
            modifier = Modifier
                .padding(innerPadding)
                .then(if (!showBottomBar && !hasMiniPlayer) Modifier.navigationBarsPadding() else Modifier)
        ) {
            composable(Routes.SEARCH) {
                SearchRoute(
                    onAlbumClick = { navController.navigate(Routes.album(it)) },
                    onPlayTrack = playerViewModel::play,
                    modifier = Modifier.statusBarsPadding()
                )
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
                    onPlayTrack = playerViewModel::play,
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
                    onPlayTrack = playerViewModel::play,
                    onTogglePause = playerViewModel::togglePause,
                    onBack = { navController.popBackStack() },
                    onWriteReview = { albumId, rating -> navController.navigate(Routes.reviewEditor(albumId, rating)) }
                )
            }
        }
    }
}

@Composable
private fun AppBottomBar(destination: NavDestination?, navController: NavHostController) {
    // Белсенді бөлім – қара «таблетка» (DESIGN.md)
    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
        TopLevel.entries.forEach { item ->
            NavigationBarItem(
                selected = destination?.hierarchy?.any { it.route == item.route } == true,
                onClick = { navController.navigateToTopLevel(item.route) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResource(item.label)) },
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
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
