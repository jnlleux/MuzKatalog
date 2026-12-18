package kz.student.muzkatalog.di

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kz.student.muzkatalog.data.local.AppDatabase
import kz.student.muzkatalog.data.remote.NetworkModule
import kz.student.muzkatalog.data.repository.MusicRepository
import kz.student.muzkatalog.data.repository.MusicRepositoryImpl
import kz.student.muzkatalog.data.repository.PlaylistRepository
import kz.student.muzkatalog.data.repository.PlaylistRepositoryImpl
import kz.student.muzkatalog.data.repository.ReviewRepository
import kz.student.muzkatalog.data.repository.ReviewRepositoryImpl
import kz.student.muzkatalog.player.MediaPreviewPlayer
import kz.student.muzkatalog.player.PreviewPlayer

/**
 * Қолмен DI (15-дәріс): тәуелділіктер бір жерде, бір рет жасалады.
 * ViewModel-дер репозиторийді осы жерден Factory арқылы алады.
 */
class AppContainer(context: Context) {

    private val database = AppDatabase.create(context)
    private val api = NetworkModule.createApi()

    val musicRepository: MusicRepository = MusicRepositoryImpl(api, database.musicDao())
    val playlistRepository: PlaylistRepository = PlaylistRepositoryImpl(database.playlistDao())
    val reviewRepository: ReviewRepository = ReviewRepositoryImpl(database.reviewDao())

    /** Қолданба өмір сүрген кезде тірі scope: экран жабылса да превью тоқтамайды. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val previewPlayer: PreviewPlayer = MediaPreviewPlayer(appScope)
}
