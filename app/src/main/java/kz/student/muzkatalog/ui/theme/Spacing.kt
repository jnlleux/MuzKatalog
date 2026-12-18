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
    val rowMinHeight = 64.dp
    /** Альбом торындағы ұяшықтың ең кіші ені: телефонда 3, планшетте 6 баған. */
    val gridCellMin = 100.dp
    val miniPlayerHeight = 60.dp
}

/** Радиустар (DESIGN.md). Hero: ішкі 14 + отступ 16 = 30, концентрлі. */
object Radius {
    /** Мозаика ішіндегі мұқабалар: сыртқы контейнер өзі дөңгелектейді. */
    val none = RoundedCornerShape(0.dp)
    val small = RoundedCornerShape(10.dp)
    val medium = RoundedCornerShape(14.dp)
    val large = RoundedCornerShape(30.dp)
    val miniPlayer = RoundedCornerShape(16.dp)
}
