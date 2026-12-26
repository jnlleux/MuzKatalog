package kz.student.muzkatalog.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Worker-ді кестесін күтпей, тікелей іске қосып тексереміз. */
@RunWith(AndroidJUnit4::class)
class CacheCleanupWorkerTest {

    @Test
    fun workerFinishesSuccessfully() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<CacheCleanupWorker>(context).build()

        val result = worker.doWork()

        assertTrue(result is ListenableWorker.Result.Success)
        assertTrue(result.outputData.getInt(CacheCleanupWorker.KEY_DELETED, -1) >= 0)
    }
}
