package kz.student.muzkatalog.data.mapper

/*
 * Компьютер пернетақтасынан (эмуляторда) тек ағылшын әріптері келеді. Бұл кесте әр пернені
 * Windows-тағы қазақша орналасудағы әрпіне айналдырады: q → й, 0 → қ, 2 → ә.
 */
private val kazakhLayout: Map<Char, Char> = buildMap {
    "qwertyuiop[]".zip("йцукенгшщзхъ").forEach { (key, letter) -> put(key, letter) }
    "asdfghjkl;'".zip("фывапролджэ").forEach { (key, letter) -> put(key, letter) }
    "zxcvbnm,.`".zip("ячсмитьбюё").forEach { (key, letter) -> put(key, letter) }
    "2345890-=".zip("әіңғүұқөһ").forEach { (key, letter) -> put(key, letter) }
}

/** Қазақша әріп сол күйі қалады, сондықтан мәтінді бірнеше рет өткізуге болады. */
fun String.fromKazakhLayout(): String = map { char ->
    val letter = kazakhLayout[char.lowercaseChar()] ?: return@map char
    if (char.isUpperCase()) letter.uppercaseChar() else letter
}.joinToString("")
