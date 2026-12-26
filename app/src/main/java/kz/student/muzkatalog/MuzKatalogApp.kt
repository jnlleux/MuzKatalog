package kz.student.muzkatalog

import android.app.Application
import kz.student.muzkatalog.di.AppContainer
import kz.student.muzkatalog.work.CacheCleanupWorker
import kz.student.muzkatalog.work.CatalogFillWorker

/**
 * Қолданбаның бір ғана данасы. AppContainer осында бір рет жасалады
 * және applicationContext-ті ұстайды (Activity-ді емес, жад ағуы болмайды).
 */
class MuzKatalogApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CacheCleanupWorker.schedule(this)
        CatalogFillWorker.schedule(this)
    }
}
