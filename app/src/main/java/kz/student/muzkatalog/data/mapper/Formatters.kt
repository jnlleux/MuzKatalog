package kz.student.muzkatalog.data.mapper

import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Кіші кеңейту функциялары (2-дәріс). Әрқайсысына FormattersTest-те тест бар.
 */

/** 185000 мс → "3:05". Ұзақтығы белгісіз болса → "–". */
fun Long?.toDurationText(): String {
    if (this == null || this <= 0) return "–"
    val totalSeconds = this / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

/** "2017-01-21T12:00:00Z" → 2017. Пішімі қате болса → null. */
fun String?.toReleaseYear(): Int? = this?.take(4)?.toIntOrNull()

/** iTunes 100x100 мұқаба береді; URL-дегі өлшемді ауыстырып, үлкенін аламыз. */
fun String.toLargeArtwork(size: Int = 600): String =
    replace("100x100bb", "${size}x${size}bb")

/** Тордағы карточкаға 600 px артық: кішірегі тез жүктеледі әрі кэште аз орын алады. */
fun String.toThumbnail(): String = replace("600x600bb", "300x300bb").replace("width=600", "width=300")

/** Іздеу сөзін бір қалыпқа келтіреміз: " Dimash  " мен "dimash" – бір кэш. */
fun String.normalizeQuery(): String = trim().lowercase().replace(Regex("\\s+"), " ")

/** Плеер уақыты: 0 болса да «0:00» көрсетеді (toDurationText-тен айырмашылығы осы). */
fun Long.toClockText(): String {
    val totalSeconds = coerceAtLeast(0) / 1000
    return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
}

/** Қолданба тілі қазақша, сондықтан күн де қазақша жазылады (телефон тіліне қарамай). */
val KazakhLocale: Locale = Locale.forLanguageTag("kk-KZ")

/**
 * Рецензия күні: 1765972800000 → «2025 ж. 17 жел.».
 * Пішімді өзіміз құрастырмаймыз, тілдің стандартты пішімін аламыз (DateFormat).
 */
fun Long.toDateText(locale: Locale = KazakhLocale): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(this))

