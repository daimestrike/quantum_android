package ru.wbsurf.club.notify

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.wbsurf.club.ClubApp
import ru.wbsurf.club.data.apiCall
import java.util.concurrent.TimeUnit

/**
 * Запасной путь уведомлений: приложение само спрашивает сервер.
 * Работает и без сервисов Google (телефоны из RuStore), и если push потерялся.
 */
object NotifySync {
    private const val WORK = "club-notifications"
    private val lock = Mutex()

    /** Забрать новые уведомления и показать. true — сервер ответил */
    suspend fun pull(context: Context): Boolean = lock.withLock {
        val container = (context.applicationContext as ClubApp).container
        if (!container.session.loggedIn.value) return false
        val after = Notifier.cursor(context)
        // Первый раз — только отметка «с этого места»: старые уведомления не сыплем
        var cursor = after
        var guard = 0
        do {
            val page = apiCall { container.api.notifications(cursor) }.getOrElse { return false }
            if (cursor != null) page.items.forEach { Notifier.show(context, it) }
            val moved = page.cursor.isNotBlank() && page.cursor != cursor
            if (page.cursor.isNotBlank()) {
                cursor = page.cursor
                Notifier.saveCursor(context, page.cursor)
            }
        } while (moved && page.items.size >= 30 && ++guard < 5)
        true
    }

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<NotifyWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }
}

class NotifyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (NotifySync.pull(applicationContext)) Result.success() else Result.retry()
}
