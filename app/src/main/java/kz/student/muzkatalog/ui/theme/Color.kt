package kz.student.muzkatalog.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Түс токендері (DESIGN.md, 2-бөлім). Бір палитра – даладағы таң: іңір күлгіні, таң шапағы, ақшыл тұман.
 * Қалған түсті әншілердің фотосы мен мұқабалар береді.
 */

/** Негізгі түс: батырма, мини-плеер, плеер. */
val Dusk = Color(0xFF473C78)

/** Таң шапағы: ойнату батырмасы, белсенді белгі. */
val Apricot = Color(0xFFF3B78F)
val OnApricot = Color(0xFF2A1B2E)

val Mist = Color(0xFFF7F4FB)

/** «Менің толқыным»: түнгі аспан және алыстан жақынға қарай қоюланатын дала төбелері. */
val WaveNight = listOf(Color(0xFF231C48), Color(0xFF6A4474), Color(0xFFDD9379))
val WaveHills = listOf(Color(0xFFB06F86), Color(0xFF7D4F7C), Color(0xFF55437B), Color(0xFF372F63))

/** Барлық беттің фонындағы жұмсақ дақтар (Backdrop.kt). */
val BackdropLight = listOf(Color(0xCCC9D9F2), Color(0xCCF6D0D8), Color(0xB3FBE0BD), Color(0xCCD9D1F1))
val BackdropDark = listOf(Color(0x99473C78), Color(0x7A8A4A66), Color(0x5CB5704F), Color(0x7A2B3F70))

val Moon = Color(0xFFFFD9A0)
val MoonCrater = Color(0x33B9803F)

/** Жанр тақталары: бір палитраның реңктері, ақ жазу оқылады. */
val GenreGradients = listOf(
    listOf(Color(0xFF473C78), Color(0xFF7D4F7C)), listOf(Color(0xFF7A4870), Color(0xFFA8606A)),
    listOf(Color(0xFF35406F), Color(0xFF5B5490)), listOf(Color(0xFF8A5060), Color(0xFFAD664F)),
    listOf(Color(0xFF55457C), Color(0xFF875A84))
)

/** Кіру беттерінің аспаны. */
val DawnSkyLight = listOf(Color(0xFFD8E3F6), Color(0xFFF5DFE6), Color(0xFFFBEBD9))
val DawnSkyDark = listOf(Color(0xFF15122C), Color(0xFF2C2349), Color(0xFF46314F))

// Ашық тема
private val BgLight = Mist
private val FieldLight = Color(0xFFEAE4F3)
private val LineLight = Color(0xFFD9D0E6)
private val InkLight = Color(0xFF2A2440)
private val MutedLight = Color(0xFF5F5876)

// Қараңғы тема
private val BgDark = Color(0xFF15122A)
private val FieldDark = Color(0xFF241F3F)
private val LineDark = Color(0xFF352F56)
private val InkDark = Color(0xFFF2EFFA)
private val MutedDark = Color(0xFFBBB4D3)

/** Күйтабақ пен оның инесі. */
val VinylBlack = Color(0xFF15131F)
val TonearmGrey = Color(0xFFE6E0F0)

/** «Интернет жоқ» жолағы. */
val WarnContainerLight = Color(0xFFEFE0BC)
val OnWarnContainerLight = Color(0xFF45360F)
val WarnContainerDark = Color(0xFF332D18)
val OnWarnContainerDark = Color(0xFFE8D59A)

val LightColors = lightColorScheme(
    primary = Dusk,
    onPrimary = Mist,
    secondaryContainer = FieldLight,
    onSecondaryContainer = InkLight,
    background = BgLight,
    onBackground = InkLight,
    surface = BgLight,
    onSurface = InkLight,
    surfaceVariant = FieldLight,
    onSurfaceVariant = MutedLight,
    surfaceContainer = BgLight,
    surfaceContainerHigh = FieldLight,
    surfaceContainerHighest = FieldLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    // Төменгі терезе (bottom sheet) фоны: Material-дың күлгін реңкінің орнына
    surfaceContainerLow = Color(0xFFFFFFFF),
    outline = MutedLight,
    outlineVariant = LineLight,
    error = Color(0xFF8C2F2B),
)

val DarkColors = darkColorScheme(
    primary = Apricot,
    onPrimary = OnApricot,
    secondaryContainer = FieldDark,
    onSecondaryContainer = InkDark,
    background = BgDark,
    onBackground = InkDark,
    surface = BgDark,
    onSurface = InkDark,
    surfaceVariant = FieldDark,
    onSurfaceVariant = MutedDark,
    surfaceContainer = BgDark,
    surfaceContainerHigh = FieldDark,
    surfaceContainerHighest = FieldDark,
    surfaceContainerLowest = Color(0xFF1D1936),
    surfaceContainerLow = Color(0xFF1D1936),
    outline = MutedDark,
    outlineVariant = LineDark,
    error = Color(0xFFF2B8B5),
)

/** Мұқабасы жоқ тректердің фоны: бір палитраның қою реңктері. Ақ белгімен контрасты ≥ 4.5:1. */
val PlaceholderColors = listOf(
    Dusk, Color(0xFF5B4A7E), Color(0xFF35305E), Color(0xFF7A4F72), Color(0xFF54406B), Color(0xFF6A4560)
)

/** Бір атауға әрқашан бір түс. */
fun placeholderColor(name: String): Color = PlaceholderColors[Math.floorMod(name.hashCode(), PlaceholderColors.size)]
