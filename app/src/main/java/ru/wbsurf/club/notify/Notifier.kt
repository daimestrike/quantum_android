package ru.wbsurf.club.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import ru.wbsurf.club.MainActivity
import ru.wbsurf.club.R
import ru.wbsurf.club.data.AppNotice

/**
 * Показ уведомлений клуба на телефоне.
 *
 * Одно и то же уведомление может прийти дважды — push от Firebase и фоновая
 * проверка сервера. Показываем его один раз: помним id последних показанных.
 */
object Notifier {
    const val EXTRA_LINK = "ru.wbsurf.club.LINK"
    const val ACTION_OPEN = "ru.wbsurf.club.OPEN_NOTICE"

    private const val PREFS = "notify"
    private const val KEY_SHOWN = "shown"
    private const val KEY_CURSOR = "cursor"
    private const val KEY_ASKED = "asked_permission"
    private const val KEEP_IDS = 200

    private data class Channel(val id: String, val name: String, val about: String, val importance: Int)

    private val channels = listOf(
        Channel("chat", "Сообщения клуба", "Ответы менеджера в чате", NotificationManager.IMPORTANCE_HIGH),
        Channel("event", "Мероприятия", "Напоминания о встречах, запись и оплата, перенос и отмена", NotificationManager.IMPORTANCE_HIGH),
        Channel("news", "Новости и анонсы", "Новые мероприятия, рассылки, опросы, Квантум Кофе", NotificationManager.IMPORTANCE_DEFAULT),
    )

    /** Приложение на экране — ставит MainActivity */
    @Volatile var appVisible = false
    /** Открыт чат с клубом — ответ менеджера человек и так видит */
    @Volatile var chatOpen = false

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(channels.map { c ->
            NotificationChannel(c.id, c.name, c.importance).apply { description = c.about }
        })
    }

    /** Можно ли сейчас показывать уведомления (разрешение и общий переключатель) */
    fun allowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Показать уведомление, если его ещё не показывали */
    fun show(context: Context, n: AppNotice) {
        if (n.id.isBlank() || !markShown(context, n.id)) return
        if (n.kind == "chat" && chatOpen && appVisible) return
        if (!allowed(context)) return

        val open = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN
            putExtra(EXTRA_LINK, n.link)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val tap = PendingIntent.getActivity(
            context, n.id.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val channel = channels.firstOrNull { it.id == n.kind }?.id ?: "news"
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.orange))
            .setContentTitle(n.title)
            .apply { if (n.body.isNotBlank()) setContentText(n.body).setStyle(NotificationCompat.BigTextStyle().bigText(n.body)) }
            .setContentIntent(tap)
            .setAutoCancel(true)
            .setCategory(if (n.kind == "chat") NotificationCompat.CATEGORY_MESSAGE else NotificationCompat.CATEGORY_EVENT)
            .setPriority(if (channel == "news") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(n.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Разрешение отозвали между проверкой и показом
        }
    }

    /** true — id новый и теперь запомнен */
    @Synchronized
    private fun markShown(context: Context, id: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ids = prefs.getString(KEY_SHOWN, "").orEmpty().split(',').filter { it.isNotBlank() }
        if (id in ids) return false
        prefs.edit { putString(KEY_SHOWN, (ids + id).takeLast(KEEP_IDS).joinToString(",")) }
        return true
    }

    fun cursor(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CURSOR, null)

    fun saveCursor(context: Context, cursor: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY_CURSOR, cursor) }

    /** Разрешение на Android 13+ спрашиваем сами один раз; дальше — переключатель в профиле */
    fun askedPermission(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ASKED, false)

    fun markAsked(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_ASKED, true) }

    /** Выход из аккаунта: чужие уведомления не остаются, следующий вход начнёт с чистого листа */
    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { remove(KEY_CURSOR); remove(KEY_SHOWN) }
        NotificationManagerCompat.from(context).cancelAll()
    }
}
