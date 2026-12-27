package kz.student.muzkatalog.di

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.student.muzkatalog.BuildConfig
import kz.student.muzkatalog.data.audio.DeviceAudioStorage
import kz.student.muzkatalog.data.auth.PrefsSessionStore
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.local.AppDatabase
import kz.student.muzkatalog.data.mapper.isSameSong
import kz.student.muzkatalog.data.remote.NetworkModule
import kz.student.muzkatalog.data.repository.AuthRepository
import kz.student.muzkatalog.data.repository.CatalogRepository
import kz.student.muzkatalog.data.repository.CatalogRepositoryImpl
import kz.student.muzkatalog.data.repository.CloudAuthRepository
import kz.student.muzkatalog.data.repository.CombinedCatalogSource
import kz.student.muzkatalog.data.repository.FullTrackRepository
import kz.student.muzkatalog.data.repository.HeritageCatalogSource
import kz.student.muzkatalog.data.repository.ItunesCatalogSource
import kz.student.muzkatalog.data.repository.JamendoCatalogSource
import kz.student.muzkatalog.data.repository.LibraryRepository
import kz.student.muzkatalog.data.repository.LibraryRepositoryImpl
import kz.student.muzkatalog.data.repository.LocalAuthRepository
import kz.student.muzkatalog.data.repository.MusicRepository
import kz.student.muzkatalog.data.repository.MusicRepositoryImpl
import kz.student.muzkatalog.data.repository.PlaylistRepository
import kz.student.muzkatalog.data.repository.PlaylistRepositoryImpl
import kz.student.muzkatalog.data.repository.PrefsVideoIdStore
import kz.student.muzkatalog.data.repository.ReviewRepository
import kz.student.muzkatalog.data.repository.ReviewRepositoryImpl
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.data.repository.UserMusicRepositoryImpl
import kz.student.muzkatalog.data.repository.drainPendingFileDeletions
import kz.student.muzkatalog.data.repository.YoutubeFullTrackRepository
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.MediaPreviewPlayer
import kz.student.muzkatalog.player.PlayerSettingsStore
import kz.student.muzkatalog.player.PrefsPlayerSettingsStore
import kz.student.muzkatalog.player.PreviewPlayer
import kz.student.muzkatalog.player.WaveStation

/**
 * Қолмен DI (15-дәріс): тәуелділіктер бір жерде, бір рет жасалады.
 * ViewModel-дер репозиторийді осы жерден Factory арқылы алады.
 */
class AppContainer(context: Context) {

    private val database = AppDatabase.create(context)
    private val httpClient = NetworkModule.createClient()
    private val audioStorage = DeviceAudioStorage(context, httpClient)

    /** Қолданба өмір сүрген кезде тірі scope: экран жабылса да плеер мен жүктеу тоқтамайды. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val sessionStore: SessionStore = PrefsSessionStore(context)

    /** Supabase бапталса – поштаға код келетін серверлік аккаунт, әйтпесе жергілікті. */
    val authRepository: AuthRepository =
        if (BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_KEY.isNotBlank()) {
            CloudAuthRepository(
                api = NetworkModule.createSupabaseApi(httpClient, BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY),
                dao = database.userDao(),
                storage = audioStorage,
                session = sessionStore
            )
        } else {
            LocalAuthRepository(database.userDao(), audioStorage, sessionStore)
        }
    private val jamendoApi = NetworkModule.createJamendoApi(httpClient)
    private val itunesApi = NetworkModule.createItunesApi(httpClient)
    val musicRepository: MusicRepository = MusicRepositoryImpl(itunesApi, database.musicDao())
    val playerSettings: PlayerSettingsStore = PrefsPlayerSettingsStore(context)
    private val playsFull = BuildConfig.YOUTUBE_API_KEY.isNotBlank()
    val catalogRepository: CatalogRepository = CatalogRepositoryImpl(
        // Кілт бар болса – толық тректер, жоқ болса – 30 секундтық превьюлер
        source = if (BuildConfig.JAMENDO_CLIENT_ID.isNotBlank()) {
            CombinedCatalogSource(
                main = JamendoCatalogSource(jamendoApi, BuildConfig.JAMENDO_CLIENT_ID),
                extra = ItunesCatalogSource(itunesApi),
                // Күй мен терме YouTube-та ғана бар: кілтсіз ойнамайтын тізімді көрсетпейміз
                heritage = HeritageCatalogSource().takeIf { playsFull }
            )
        } else {
            ItunesCatalogSource(itunesApi)
        },
        dao = database.catalogDao(),
        showsYoutube = playerSettings.settings.map { it.usesYoutube }.distinctUntilChanged()
    )
    val userMusicRepository: UserMusicRepository = UserMusicRepositoryImpl(
        database.userMusicDao(), sessionStore, jamendoApi, BuildConfig.JAMENDO_CLIENT_ID,
        NetworkModule.createLrclibApi(httpClient)
    )
    val playlistRepository: PlaylistRepository = PlaylistRepositoryImpl(database.playlistDao(), sessionStore)
    val reviewRepository: ReviewRepository = ReviewRepositoryImpl(database.reviewDao(), sessionStore)
    val libraryRepository: LibraryRepository = LibraryRepositoryImpl(
        api = jamendoApi,
        clientId = BuildConfig.JAMENDO_CLIENT_ID,
        dao = database.savedTrackDao(),
        storage = audioStorage,
        session = sessionStore,
        scope = appScope
    )

    /** Кілт жоқ болса – null: «Толық тыңдау» батырмасы YouTube-тың өзін ашады. */
    val fullTrackRepository: FullTrackRepository? =
        if (BuildConfig.YOUTUBE_API_KEY.isNotBlank()) {
            YoutubeFullTrackRepository(
                api = NetworkModule.createYoutubeApi(httpClient),
                apiKey = BuildConfig.YOUTUBE_API_KEY,
                store = PrefsVideoIdStore(context)
            )
        } else {
            null
        }

    /** Телефондағы файлдар. Плеер қай беттен басылса да, алдымен осы жерден іздейді. */
    private val savedTracks: StateFlow<List<Track>> = libraryRepository.observeSaved()
        .map { saved -> saved.map { it.track } }
        .stateIn(appScope, SharingStarted.Eagerly, emptyList())

    /** Сол әннің өз mp3 файлы болса, 30 секундтық үзіндінің орнына сол толық ойнайды. */
    val previewPlayer: PreviewPlayer = MediaPreviewPlayer(context, appScope, playerSettings.settings, playsFull) { track ->
        val saved = savedTracks.value
        (saved.firstOrNull { it.id == track.id } ?: saved.takeIf { !track.isFullTrack }?.firstOrNull { it.isSameSong(track) })?.previewUrl
    }

    val waveStation = WaveStation(previewPlayer, catalogRepository, userMusicRepository, appScope) { savedTracks.value }

    init {
        // Аккаунт өшкеннен кейін процесс тоқтаса, қалған файлдарды қайта тазалаймыз.
        appScope.launch(Dispatchers.IO) {
            drainPendingFileDeletions(database.userDao(), audioStorage)
        }
        // Тарих: трек қай беттен қосылса да, осы бір жерде жазылады
        appScope.launch {
            previewPlayer.state
                .mapNotNull { state -> state.track.takeIf { state.isPlaying || state.isVideo } }
                .distinctUntilChangedBy { it.id }
                .collect { userMusicRepository.recordPlay(it) }
        }
    }
}
