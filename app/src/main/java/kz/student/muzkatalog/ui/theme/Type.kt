package kz.student.muzkatalog.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kz.student.muzkatalog.R

/**
 * Тақырыптар: Onest Bold. Қазақ әріптерінің бәрі бар (Ә Ғ Қ Ң Ө Ұ Ү Һ І).
 * Лицензиясы: docs/OFL-Onest.txt.
 */
val HeadingFont = FontFamily(Font(R.font.onest_bold, FontWeight.Bold))

/** Қалған барлық мәтінге арналған шрифт. */
val GolosText = FontFamily(
    Font(R.font.golos_text_regular, FontWeight.Normal),
    Font(R.font.golos_text_medium, FontWeight.Medium),
    Font(R.font.golos_text_semibold, FontWeight.SemiBold),
)

/** Сандар бағанда тураланып тұруы үшін (ұзақтық, жыл). */
val TabularNumbers = TextStyle(fontFeatureSettings = "tnum")

/** Ән мәтіні: алыстан оқылатындай ірі. */
val LyricsStyle = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 32.sp)

/** Шкала: DESIGN.md, «Типографика» кестесі. */
val AppTypography = Typography(
    displayMedium = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = GolosText, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)
