package kz.student.muzkatalog.domain.model

/** Басты беттегі каталог бөлімдері. Қайсысы көрінетіні дереккөзге байланысты. */
enum class CatalogSection {
    /** Чип емес: тек трендтен келген тректер осы бөлімге жазылады. */
    TRENDING,

    /** Ескі нұсқадағы бөлім: базада қалып қойған жазба оқылуы үшін ғана керек. Енді бөлу тек жанр бойынша. */
    KAZAKHSTAN,
    POP, HIP_HOP, KUI, TERME, ROCK, ELECTRONIC, DANCE, RNB, K_POP, LATIN, INDIE, ACOUSTIC, JAZZ, CLASSICAL,
    CHILL, AMBIENT, FOLK, COUNTRY, REGGAE, METAL, SOUNDTRACK
}

/** Каталогты толтыру барысы: қанша бөлік жүктелді. */
data class CatalogProgress(val loaded: Int, val total: Int) {
    val isComplete: Boolean get() = loaded >= total
}
