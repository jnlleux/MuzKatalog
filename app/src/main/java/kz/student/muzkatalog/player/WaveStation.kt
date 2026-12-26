package kz.student.muzkatalog.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kz.student.muzkatalog.data.repository.CatalogRepository
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.domain.model.Track
import kotlin.random.Random

/** «Менің толқынымның» көңіл күйі. sections бос болса, бүкіл каталогтан таңдалады. */
enum class WaveMode(val sections: List<CatalogSection> = emptyList()) {
    FOR_YOU,
    LOVED,
    NEW,
    CALM(
        listOf(
            CatalogSection.CHILL, CatalogSection.ACOUSTIC, CatalogSection.AMBIENT, CatalogSection.CLASSICAL,
            CatalogSection.JAZZ, CatalogSection.KUI
        )
    ),
    ENERGY(
        listOf(CatalogSection.DANCE, CatalogSection.ELECTRONIC, CatalogSection.HIP_HOP, CatalogSection.ROCK)
    )
}

/** Тыңдаушының талғамы: бәрі Room-дағы белгілер мен тарихтан алынады. */
data class WaveTaste(
    /** Ұнатқан, жазылған және соңғы тыңдаған орындаушылар. */
    val loved: Set<String> = emptySet(),
    /** Бұрын бір рет болса да естіген орындаушылар. */
    val known: Set<String> = emptySet(),
    val disliked: Set<Long> = emptySet()
)

private const val BATCH_SIZE = 20
private const val REFILL_BELOW = 5
private const val RECENT_SIZE = 10
private const val LOVED_EVERY = 3
private const val SONGS_PER_ARTIST = 2
private const val DISLIKES_TO_HIDE_ARTIST = 2
private const val MAX_SKIPS = 3
private const val SKIP_DELAY_MS = 1_500L

/**
 * Толқынның келесі бөлігі. Әр үшінші ән – сүйікті орындаушыдан, қалғаны – жаңа есімдер.
 * Бір орындаушы қатар келмейді; екі әні ұнамаған орындаушы мүлде шықпайды.
 */
fun waveBatch(
    pool: List<Track>,
    taste: WaveTaste,
    mode: WaveMode,
    exclude: Set<Long> = emptySet(),
    random: Random = Random.Default
): List<Track> {
    val hiddenArtists = pool.filter { it.id in taste.disliked }
        .groupingBy { it.artistName }.eachCount()
        .filterValues { it >= DISLIKES_TO_HIDE_ARTIST }.keys
    val allowed = pool.playable()
        .filter { it.id !in exclude && it.id !in taste.disliked && it.artistName !in hiddenArtists }
        .distinctBy { it.id }
    val suitable = when (mode) {
        WaveMode.LOVED -> allowed.filter { it.artistName in taste.loved }
        WaveMode.NEW -> allowed.filter { it.artistName !in taste.known }
        else -> allowed
    }.ifEmpty { allowed }

    val (loved, others) = suitable.shuffled(random).partition { it.artistName in taste.loved }.let { (a, b) ->
        a.toMutableList() to b.toMutableList()
    }
    val batch = mutableListOf<Track>()
    val songsBy = mutableMapOf<String, Int>()
    while (batch.size < BATCH_SIZE && (loved.isNotEmpty() || others.isNotEmpty())) {
        val source = if (others.isEmpty() || loved.isNotEmpty() && batch.size % LOVED_EVERY == 0) loved else others
        val previous = batch.lastOrNull()?.artistName
        val track = source.firstOrNull { it.artistName != previous && songsBy.getOrDefault(it.artistName, 0) < SONGS_PER_ARTIST }
            ?: source.firstOrNull { it.artistName != previous }
            ?: source.first()
        source.remove(track)
        songsBy[track.artistName] = songsBy.getOrDefault(track.artistName, 0) + 1
        batch += track
    }
    return batch
}

/**
 * «Менің толқыным»: бітпейтін радио. Кезек таусылуға жақындағанда талғамды қайта оқып, жаңа ән қосады,
 * сондықтан тыңдау кезінде басылған «ұнады» мен «ұнамады» бірден әсер етеді.
 */
class WaveStation(
    private val player: PreviewPlayer,
    private val catalog: CatalogRepository,
    private val userMusic: UserMusicRepository,
    private val scope: CoroutineScope,
    private val random: Random = Random.Default,
    /** Телефондағы өз әндері де толқынға кіреді. */
    private val savedTracks: suspend () -> List<Track> = { emptyList() }
) {
    private val _mode = MutableStateFlow<WaveMode?>(null)

    /** null – қазір толқын емес, басқа тізім ойнап тұр. */
    val mode: StateFlow<WaveMode?> = _mode.asStateFlow()

    private var job: Job? = null

    fun start(mode: WaveMode) {
        job?.cancel()
        job = scope.launch {
            val pool = loadPool(mode)
            val given = mutableSetOf<Long>()
            player.state.value.track?.let { given += it.id }
            val first = nextBatch(pool, mode, given)
            if (first.isEmpty()) return@launch
            player.playQueue(first.first(), first)
            _mode.value = mode
            var skipped = 0
            player.state.collect { state ->
                if (state.isPlaying) skipped = 0
                // Ашылмаған әнде тұрып қалмаймыз; интернет жоқ болса, қатарынан үш әннен кейін тоқтаймыз
                if (state.hasError && skipped < MAX_SKIPS) {
                    delay(SKIP_DELAY_MS)
                    if (player.state.value.hasError) {
                        skipped++
                        player.next()
                    }
                }
                if (state.track == null) {
                    stop()
                } else if (state.upNext.size < REFILL_BELOW) {
                    val more = nextBatch(pool, mode, given).ifEmpty {
                        // Каталог түгел тыңдалды: айналым қайта басталады
                        given.clear()
                        given += state.track.id
                        given += state.upNext.map { it.id }
                        nextBatch(pool, mode, given)
                    }
                    if (more.isNotEmpty()) player.addToQueue(more)
                }
            }
        }
    }

    /** Пайдаланушы басқа тізім қосты: оның кезегіне араласпаймыз. */
    fun stop() {
        _mode.value = null
        job?.cancel()
        job = null
    }

    private suspend fun loadPool(mode: WaveMode): List<Track> {
        val tracks = mode.sections.filter { it in catalog.sections }.flatMap { catalog.observeTracks(it).first() }
        val pool = tracks.ifEmpty { catalog.observeTracks(null).first() + savedTracks() }
        // Толқында видео шықпайды: толық аудиосы бар әндер ғана. «Сүйіктілер» – сіз таңдаған әншілер, сондықтан бәрі
        return if (mode == WaveMode.LOVED) pool else pool.filter { it.isFullTrack }.ifEmpty { pool }
    }

    private suspend fun nextBatch(pool: List<Track>, mode: WaveMode, given: MutableSet<Long>): List<Track> {
        val liked = userMusic.observeLiked().first().map { it.artistName }
        val history = userMusic.observeHistory().first().map { it.artistName }
        val followed = userMusic.observeFollowed().first().map { it.name }
        val taste = WaveTaste(
            loved = (liked + followed + history.take(RECENT_SIZE)).toSet(),
            known = (liked + followed + history).toSet(),
            disliked = userMusic.observeReactions().first().filterValues { it == Reaction.DISLIKE }.keys
        )
        return waveBatch(pool, taste, mode, given, random).also { batch -> given += batch.map { it.id } }
    }
}
