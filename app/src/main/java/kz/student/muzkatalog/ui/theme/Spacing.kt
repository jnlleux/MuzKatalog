package kz.student.muzkatalog.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Отступтар шкаласы (4/8): экрандарда тек осы мәндер қолданылады. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Планшетте контент тым созылып кетпеуі үшін ең үлкен ені. */
    val contentMaxWidth = 720.dp
    val messageMaxWidth = 360.dp

    val artworkRow = 48.dp
    val artworkHero = 120.dp
    val artworkAlbum = 148.dp
    val artworkMini = 40.dp
    val artworkPlaylist = 64.dp
    /** Превью сақинасы трек нөмірінің орнында тұрады. */
    val previewRing = 28.dp
    /** Баға қою жұлдызы (басу аймағы iconLarge = 48). */
    val starInput = 36.dp
    /** Тізімдегі шағын жұлдыз. */
    val starSmall = 16.dp
    val ringStroke = 3.dp
    val trackNumberWidth = 32.dp
    val iconLarge = 48.dp
    /** Кіру бетіндегі иконка мен профиль аватары. */
    val avatar = 64.dp
    val rowMinHeight = 64.dp
    /** Альбом торындағы ұяшықтың ең кіші ені: телефонда 3, планшетте 6 баған. */
    val gridCellMin = 100.dp
    /** Каталог карточкасы: телефонда 2, планшетте 4 баған. */
    val catalogCellMin = 150.dp
    val playerMaxWidth = 420.dp
    val shanyraq = 56.dp
    val authScene = 300.dp
    val sun = 96.dp
    val sleeveHero = 156.dp
    val carouselPhoto = 132.dp
    val artistPhoto = 180.dp
    val chartColumn = 300.dp
    val lyricsFieldMax = 320.dp
    val playerButton = 64.dp
    val waveHero = 340.dp
    val waveSun = 96.dp
    val waveSunTop = 50.dp
    val shelfCell = 136.dp
    val genreTile = 72.dp
    val navBar = 72.dp
    val quickTile = 56.dp
    val miniPlayerHeight = 60.dp
    /** YouTube ережесі: плеер 200×200-ден кіші болмайды. */
    val miniVideo = 200.dp
    val miniVideoButtons = 40.dp
    /** Плеердегі айналатын табақ. */
    val playerVinyl = 232.dp
    val playerVinylLarge = 300.dp
    val playerVinylMin = 88.dp
    val playerVinylCompact = 132.dp
    /** Бұдан аласа экранда видеосы бар плеер ықшам түрге ауысады. */
    val playerCompactHeight = 780.dp
    /** Табақтан басқа бөліктердің биіктігі: кәдімгі және ықшам түрінде. */
    val playerFixedVideo = 620.dp
    val playerFixedCompact = 476.dp
}

/** Радиустар (DESIGN.md): мұқаба – картон қап, сондықтан бұрышы өткір; күйтабақ пен мини-плеер – дөңгелек. */
object Radius {
    /** Мозаика ішіндегі мұқабалар: сыртқы контейнер өзі дөңгелектейді. */
    val none = RoundedCornerShape(0.dp)
    val small = RoundedCornerShape(8.dp)
    val medium = RoundedCornerShape(12.dp)
    val large = RoundedCornerShape(22.dp)
    /** Шыны панельдер: кіру формасы, төменгі мәзір. */
    val panel = RoundedCornerShape(28.dp)
    val appIcon = RoundedCornerShape(16.dp)
}
