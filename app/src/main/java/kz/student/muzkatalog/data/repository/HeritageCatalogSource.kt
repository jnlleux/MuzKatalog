package kz.student.muzkatalog.data.repository

import kz.student.muzkatalog.data.local.entity.CatalogTrackEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.VIDEO_ONLY_ID_BASE

/**
 * Күй мен терме. Тізімі қолмен жазылған, ал өзі ойнағанда YouTube-тан ізделеді («автор + атауы»).
 * Желі керек емес, сондықтан каталогқа бірден түседі.
 */
class HeritageCatalogSource : CatalogSource {

    override val batches = listOf(CatalogSection.KUI, CatalogSection.TERME).map { section ->
        CatalogBatch("heritage:$section:$VERSION", section, term = section.name, pauseMs = 0)
    }

    override suspend fun load(batch: CatalogBatch, now: Long): ApiResult<List<CatalogItem>> {
        val (works, firstId) = when (batch.section) {
            CatalogSection.KUI -> KUI to VIDEO_ONLY_ID_BASE
            else -> TERME to VIDEO_ONLY_ID_BASE + TERME_OFFSET
        }
        val items = works.flatMap { (author, titles) -> titles.map { author to it } }.mapIndexed { index, (author, title) ->
            val id = firstId + index
            CatalogItem(
                track = TrackEntity(
                    trackId = id,
                    name = title,
                    artistName = author,
                    albumId = null,
                    albumName = null,
                    artworkUrl = null,
                    previewUrl = null,
                    durationMs = null,
                    trackNumber = null,
                    cachedAt = now
                ),
                info = CatalogTrackEntity(id, batch.section, position = index)
            )
        }
        return ApiResult.Success(items)
    }

    companion object {
        /** Id тізімдегі орнына байланысты: жаңа туындыны соңына қосып, осы санды арттырыңыз. */
        private const val VERSION = 1
        private const val TERME_OFFSET = 10_000L

        val KUI = listOf(
            "Құрманғазы" to listOf(
                "Адай", "Сарыарқа", "Балбырауын", "Серпер", "Төремұрат", "Қызыл қайың", "Ақсақ киік", "Ақбай", "Кішкентай"
            ),
            "Дина Нұрпейісова" to listOf("Бұлбұл", "Байжұма", "Әсем қоңыр", "Той бастар"),
            "Тәттімбет" to listOf("Саржайлау", "Сылқылдақ", "Былқылдақ", "Бес төре", "Көкейкесті"),
            "Дәулеткерей" to listOf("Жігер", "Қосалқа", "Топан", "Көрұғлы", "Құдаша"),
            "Қазанғап" to listOf("Домалатпай", "Ақжелең", "Көкіл"),
            "Сүгір" to listOf("Қаратау шертпесі", "Бозінген", "Телқоңыр"),
            "Ықылас" to listOf("Жезкиік", "Ерден", "Қасқыр"),
            "Қорқыт ата" to listOf("Қоңыр", "Желмая"),
            "Нұрғиса Тілендиев" to listOf("Аққу", "Әлқисса", "Ата толғауы", "Махамбет"),
            "Халық күйі" to listOf("Ақсақ құлан", "Нар идірген", "Боз айғыр")
        )

        /** Терме көбіне жеке атаусыз, орындаушысының не ақынының атымен белгілі. */
        val TERME = listOf(
            "Нұртуған" to listOf("Қанеки, тілім, сөйлеші"),
            "Алмас Алматов" to listOf("Терме"),
            "Бекболат Тілеуханов" to listOf("Терме"),
            "Елмұра Жаңабергенова" to listOf("Терме"),
            "Ұлжан Байбосынова" to listOf("Терме"),
            "Майлықожа" to listOf("Терме"),
            "Құлыншақ" to listOf("Терме"),
            "Шораяқтың Омары" to listOf("Терме"),
            "Нартай Бекежанов" to listOf("Терме"),
            "Балқы Базар" to listOf("Терме"),
            "Тұрмағамбет Ізтілеуов" to listOf("Терме"),
            "Кете Жүсіп" to listOf("Терме")
        )
    }
}
