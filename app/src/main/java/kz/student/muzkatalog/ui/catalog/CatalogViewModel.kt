package kz.student.muzkatalog.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.CatalogRepository
import kz.student.muzkatalog.data.repository.JamendoCatalogSource
import kz.student.muzkatalog.data.repository.LibraryRepository
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.CatalogProgress
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.PlayerSettings
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerSettingsStore

/** «Барлығы» бөліміндегі сөрелер. Бос сөре көрсетілмейді. */
data class HomeShelves(
    val recent: List<Track> = emptyList(),
    /** Телефонда сақталған әндер: интернетсіз де ойнайды. */
    val offline: List<Track> = emptyList(),
    /** Жанр → сол жанрдың әр орындаушысынан бір-бір ән. */
    val genres: List<Pair<CatalogSection, List<Track>>> = emptyList()
)

private const val SHELF_SIZE = 20
private const val RECENT_SIZE = 6

/** Басты бетте сөресі бар жанрлар, қалғандары – «Жанрлар» торында. */
private val SHELF_GENRES = listOf(
    CatalogSection.POP, CatalogSection.HIP_HOP, CatalogSection.KUI, CatalogSection.ROCK, CatalogSection.TERME,
    CatalogSection.ELECTRONIC
)

data class CatalogUiState(
    /** null – Room әлі жауап бермеді. */
    val tracks: List<Track>? = null,
    /** null – «Барлығы». */
    val section: CatalogSection? = null,
    val progress: CatalogProgress? = null,
    val trending: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val home: HomeShelves = HomeShelves()
) {
    /** Күн сайын басқа трек, бірақ бір күн ішінде өзгермейді. */
    fun trackOfDay(epochDay: Long): Track? {
        // Каталог толып жатқанда тізім өзгере береді, карточка секірмеуі үшін күтеміз
        if (progress?.isComplete != true) return null
        return tracks?.takeIf { it.isNotEmpty() }?.let { it[(epochDay % it.size).toInt()] }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModel(
    private val repository: CatalogRepository,
    userMusic: UserMusicRepository,
    library: LibraryRepository,
    private val settingsStore: PlayerSettingsStore
) : ViewModel() {

    val settings: StateFlow<PlayerSettings> = settingsStore.settings

    /** YouTube өшірулі болса, тек Jamendo-да бар жанрлар қалады. */
    val sections: StateFlow<List<CatalogSection>> = settings.map { it.visibleSections() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, settings.value.visibleSections())

    private fun PlayerSettings.visibleSections() =
        repository.sections.filter { usesYoutube || it in JamendoCatalogSource.SECTIONS }

    private val section = MutableStateFlow<CatalogSection?>(null)

    /** Әр орындаушыдан кезекпен бір ән, белгілілері бірінші: сөреде бір адам қатар тұрып қалмайды. */
    private fun shelf(section: CatalogSection) = repository.observeTracks(section).map { list ->
        section to list.groupBy { it.artistName }.values
            .flatMap { it.withIndex() }
            .sortedWith(compareBy({ it.value.isFullTrack }, { it.index }))
            .take(SHELF_SIZE)
            .map { it.value }
    }

    private val genreShelves = SHELF_GENRES.filter { it in repository.sections }.map(::shelf)
        .let { flows -> if (flows.isEmpty()) flowOf(emptyList()) else combine(flows) { it.toList() } }

    private val home = combine(userMusic.observeHistory(), library.observeSaved(), genreShelves) { history, saved, genres ->
        HomeShelves(
            recent = history.take(RECENT_SIZE),
            offline = saved.map { it.track },
            genres = genres.filter { (_, tracks) -> tracks.isNotEmpty() }
        )
    }

    private val catalog =
        combine(
            section.flatMapLatest { s -> repository.observeTracks(s).map { s to it } },
            repository.observeProgress(),
            repository.observeTrending(),
            repository.observeArtists(),
            userMusic.observeReactions()
        ) { (selected, tracks), progress, trending, artists, reactions ->
            // «Ұнамады» деп белгіленген трек басты бетте енді ұсынылмайды
            fun List<Track>.allowed() = filter { reactions[it.id] != Reaction.DISLIKE }
            CatalogUiState(tracks.allowed(), selected, progress, trending.allowed(), artists)
        }

    val uiState: StateFlow<CatalogUiState> =
        combine(catalog, home) { state, shelves -> state.copy(home = shelves) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogUiState())

    fun turnOnYoutube() = settingsStore.update(settings.value.copy(usesYoutube = true))

    fun onSectionChange(value: CatalogSection?) {
        section.value = value
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                CatalogViewModel(app.container.catalogRepository, app.container.userMusicRepository,
                    app.container.libraryRepository, app.container.playerSettings)
            }
        }
    }
}
