package kz.student.muzkatalog.ui.reviews

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewDraftTest {

    @Test
    fun `баға қойылмаса – сақтауға болмайды`() {
        assertEquals(ReviewError.NO_RATING, validateReview(0, "Жақсы"))
        assertEquals(ReviewError.NO_RATING, validateReview(6, "Жақсы"))
    }

    @Test
    fun `мәтінсіз баға – жарамды`() {
        assertNull(validateReview(3, ""))
    }

    @Test
    fun `мәтін 500 таңбадан ұзын болса – қате, шеткі бос орын есептелмейді`() {
        assertEquals(ReviewError.TEXT_TOO_LONG, validateReview(5, "а".repeat(REVIEW_TEXT_MAX + 1)))
        assertNull(validateReview(5, "  " + "а".repeat(REVIEW_TEXT_MAX) + "  "))
    }
}
