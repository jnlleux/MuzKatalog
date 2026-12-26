package kz.student.muzkatalog.data.mapper

import kz.student.muzkatalog.domain.model.Track
import java.text.Normalizer

/*
 * Қазақша іздеу. Орындаушылардың көбі каталогта латынша жазылған (Dimash, Kairat Nurtas),
 * сондықтан кирилл сөзді латыншаға да айналдырып іздейміз.
 */

private val latin = mapOf(
    'а' to "a", 'ә' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'ғ' to "g", 'д' to "d",
    'е' to "e", 'ё' to "yo", 'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "i", 'к' to "k",
    'қ' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'ң' to "n", 'о' to "o", 'ө' to "o",
    'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ұ' to "u", 'ү' to "u",
    'ф' to "f", 'х' to "h", 'һ' to "h", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "sh",
    'ъ' to "", 'ы' to "y", 'і' to "i", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya"
)

/**
 * Сөздің латынша нұсқалары: «қайрат» → [kairat, qairat].
 * «Қ» екі түрлі жазылады: үйреншікті K және жаңа әліпбидегі Q.
 * Кирилл әрпі жоқ болса, тізім бос.
 */
fun String.latinVariants(): List<String> {
    val text = lowercase()
    if (text.none { it in latin }) return emptyList()
    fun convert(q: String) = buildString {
        text.forEach { char -> append(if (char == 'қ') q else latin[char] ?: char) }
    }
    return listOf(convert("k"), convert("q")).distinct()
}

/** Jamendo тегтері ағылшынша, сондықтан жиі сұралатын қазақша сөздерді аударамыз. */
private val genres = mapOf(
    "джаз" to "jazz", "рок" to "rock", "поп" to "pop", "рэп" to "rap", "хип-хоп" to "hiphop",
    "классика" to "classical", "классикалық" to "classical", "электронды" to "electronic",
    "би" to "dance", "тыныш" to "calm", "көңілді" to "happy", "мұңды" to "sad",
    "романтика" to "romantic", "махаббат" to "love", "фортепиано" to "piano", "пианино" to "piano",
    "гитара" to "guitar", "скрипка" to "violin", "домбыра" to "dombra", "халық" to "folk"
)

/** «тыныш фортепиано» → «calm piano»; сөздікте жоқ сөз латыншаға айналады. */
fun String.toJamendoQuery(): String =
    normalizeQuery().split(" ").joinToString(" ") { word ->
        genres[word] ?: word.latinVariants().firstOrNull() ?: word
    }

/** Салыстыруға арналған түрі: тек әріп пен сан, латынша, екпінсіз; «q» мен «k» бірдей. «Өкініш» = «Okinish». */
fun String.matchKey(): String {
    val latin = latinVariants().firstOrNull() ?: lowercase()
    return Normalizer.normalize(latin, Normalizer.Form.NFD).filter { it.isLetterOrDigit() }.replace('q', 'k')
}

/**
 * Телефондағы файл осы әндікі ме. Файлдың дерегі толық болмауы мүмкін: «Kairat Nurtas - Okinish.mp3»
 * атауынан да танимыз.
 */
fun Track.isSameSong(other: Track): Boolean {
    val title = other.name.substringBefore('(').matchKey()
    val artist = other.artistName.split(",", "&", " feat").first().matchKey()
    return title.isNotEmpty() && name.matchKey().contains(title) && (artistName + name).matchKey().contains(artist)
}
