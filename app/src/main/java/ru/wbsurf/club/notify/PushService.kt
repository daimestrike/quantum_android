package ru.wbsurf.club.notify

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import ru.rustore.sdk.core.feature.model.FeatureAvailabilityResult
import ru.rustore.sdk.pushclient.RuStorePushClient
import ru.wbsurf.club.BuildConfig
import ru.wbsurf.club.ClubApp
import ru.wbsurf.club.data.AppNotice
import ru.wbsurf.club.data.PushTokenBody
import ru.wbsurf.club.data.apiCall

/**
 * Мгновенные уведомления: Firebase (сервисы Google) и RuStore (телефоны без них).
 * Есть оба — регистрируем оба: уведомление всё равно покажется один раз, по id.
 */
object Push {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var rustoreReady = false

    fun firebaseEnabled(context: Context): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    /** Запуск RuStore push — из Application.onCreate, только в основном процессе */
    fun initRuStore(app: android.app.Application) {
        if (BuildConfig.RUSTORE_PUSH_PROJECT_ID.isEmpty()) return
        runCatching { RuStorePushClient.init(application = app, projectId = BuildConfig.RUSTORE_PUSH_PROJECT_ID) }
            .onSuccess { rustoreReady = true }
            .onFailure { Log.w("Push", "RuStore push не запустился", it) }
    }

    /** Сообщить серверу токены этого телефона (после входа и при каждом запуске) */
    fun register(context: Context) {
        if (firebaseEnabled(context)) scope.launch {
            val token = runCatching { FirebaseMessaging.getInstance().token.await() }
                .onFailure { Log.w("Push", "нет токена Firebase (нет сервисов Google?)", it) }
                .getOrNull() ?: return@launch
            send(context, token, "fcm")
        }
        if (rustoreReady) {
            // Без приложения RuStore push недоступен — молча остаёмся на фоновой проверке
            RuStorePushClient.checkPushAvailability()
                .addOnSuccessListener { result ->
                    if (result !is FeatureAvailabilityResult.Available) return@addOnSuccessListener
                    RuStorePushClient.getToken()
                        .addOnSuccessListener { token -> scope.launch { send(context, token, "rustore") } }
                        .addOnFailureListener { Log.w("Push", "нет токена RuStore", it) }
                }
                .addOnFailureListener { Log.w("Push", "RuStore push недоступен", it) }
        }
    }

    suspend fun send(context: Context, token: String, provider: String) {
        val container = (context.applicationContext as ClubApp).container
        if (!container.session.loggedIn.value) return
        apiCall { container.api.registerPush(PushTokenBody(token, provider)) }
    }

    fun launch(block: suspend () -> Unit) = scope.launch { block() }
}

class PushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        Push.launch { Push.send(applicationContext, token, "fcm") }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        showPushData(applicationContext, message.data)
    }
}

/** Данные толчка — одинаковые у Firebase и RuStore */
internal fun showPushData(context: Context, d: Map<String, String>) {
    val id = d["id"].orEmpty()
    if (id.isBlank()) {
        Push.launch { NotifySync.pull(context) }
        return
    }
    Notifier.show(context, AppNotice(id = id, kind = d["kind"] ?: "news", title = d["title"].orEmpty(), body = d["body"].orEmpty(), link = d["link"].orEmpty()))
}

class RuStorePushService : ru.rustore.sdk.pushclient.messaging.service.RuStoreMessagingService() {
    override fun onNewToken(token: String) {
        Push.launch { Push.send(applicationContext, token, "rustore") }
    }

    override fun onMessageReceived(message: ru.rustore.sdk.pushclient.messaging.model.RemoteMessage) {
        showPushData(applicationContext, message.data)
    }

    /** Часть толчков не дошла (истёк срок) — спросим сервер сами */
    override fun onDeletedMessages() {
        Push.launch { NotifySync.pull(applicationContext) }
    }

    override fun onError(errors: List<ru.rustore.sdk.pushclient.messaging.exception.RuStorePushClientException>) {
        errors.forEach { Log.w("Push", "RuStore: ${it.message}") }
    }
}
