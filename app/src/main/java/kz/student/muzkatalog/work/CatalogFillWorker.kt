package kz.student.muzkatalog.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.RefreshResult

/**
 * Каталогты (~3000 трек) фонда базаға толтырады. Интернет үзілсе, WorkManager
 * байланыс қалпына келгенде қалған жерінен өзі жалғастырады.
 */
class CatalogFillWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as MuzKatalogApp).container.catalogRepository
        return if (repository.fill() is RefreshResult.Error) Result.retry() else Result.success()
    }

    companion object {
        private const val WORK_NAME = "catalog_fill"

        /** KEEP: жұмыс жүріп жатса, екіншісі қосылмайды. Каталог толық болса, бірден аяқталады. */
        fun schedule(context: Context) {
            val request = OneTimeWorkRequestBuilder<CatalogFillWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
