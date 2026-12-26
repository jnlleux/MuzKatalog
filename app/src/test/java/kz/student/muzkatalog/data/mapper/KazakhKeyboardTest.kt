package kz.student.muzkatalog.data.mapper

import org.junit.Assert.assertEquals
import org.junit.Test

class KazakhKeyboardTest {

    @Test
    fun `компьютер пернелері қазақша әріпке айналады`() {
        // Windows-тағы қазақша орналасуда осы пернелерді басқанда шығатын сөздер
        assertEquals("қайрат нұртас", "0fqhfn y9hnfc".fromKazakhLayout())
        assertEquals("Өкініш", "-r3y3i".fromKazakhLayout().replaceFirstChar { it.uppercase() })
        assertEquals("ән", "2y".fromKazakhLayout())
    }

    @Test
    fun `қазақша жазылған мәтін өзгермейді`() {
        assertEquals("Жанар Дуғалова", "Жанар Дуғалова".fromKazakhLayout())
    }
}
