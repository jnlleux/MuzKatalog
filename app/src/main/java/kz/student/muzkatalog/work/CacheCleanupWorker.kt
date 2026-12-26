package kz.student.muzkatalog.work

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kz.student.muzkatalog.MuzKatalogApp
import java.util.concurrent.TimeUnit

/**
 * Ескі іздеу кэшін фонда тазалайды: дерекқор шексіз өспейді.
 * Плейлисттегі тректер мен рецензия жазылған альбомдар өшпейді (шарты MusicDao-да).
 */
class CacheCleanupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // WorkManager worker-ді өзі жасайды, сондықтан репозиторийді AppContainer-ден аламыз
        val repository = (applicationContext as MuzKatalogApp).container.musicRepository
        return try {
            val deleted = repository.clearOldCache(cacheCutoff(System.currentTimeMillis()))
            Result.success(workDataOf(KEY_DELETED to deleted))
        } catch (e: SQLiteException) {
            // База уақытша бос болмауы мүмкін: бірнеше рет қайталап көреміз
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_DELETED = "deleted"
        private const val WORK_NAME = "cache_cleanup"
        private const val MAX_RETRIES = 3

        /**
         * Күніне бір рет іске қосылады. KEEP: қолданба қайта ашылғанда
         * бұрынғы кесте сақталады, екінші жұмыс қосылмайды.
         */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<CacheCleanupWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
