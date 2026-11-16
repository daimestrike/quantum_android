package ru.wbsurf.club

import android.app.Application
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import io.appmetrica.analytics.AppMetrica
import io.appmetrica.analytics.AppMetricaConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import ru.wbsurf.club.notify.Notifier
import ru.wbsurf.club.notify.NotifySync
import ru.wbsurf.club.notify.Push
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import kotlinx.coroutines.flow.MutableStateFlow
import ru.wbsurf.club.data.CalendarSync
import ru.wbsurf.club.data.Network
import ru.wbsurf.club.data.SessionStore
import ru.wbsurf.club.data.apiCall

/** Зависимости приложения — один экземпляр на процесс */
class AppContainer(app: Application) {
    val session = SessionStore(app)
    val network = Network(session)
    val api get() = network.api
    val calendar = CalendarSync(app)

    /** Визитка, открытая ссылкой или QR снаружи приложения, — ждёт, пока её покажут */
    val pendingCard = MutableStateFlow<String?>(null)

    /** Куда вести после нажатия на уведомление: chat, event:<id>, feed, survey:<id>… */
    val pendingLink = MutableStateFlow<String?>(null)

    /**
     * Обновить календарь «Квантум» на телефоне, если человек его включил.
     * Сбой сети или календаря не мешает остальному — попробуем в следующий раз.
     */
    suspend fun syncCalendar(): Result<Int> {
        if (!calendar.enabled || !calendar.hasPermission()) return Result.success(0)
        return apiCall { calendar.sync(api.myEvents().events) }
    }
}

class ClubApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        // Аналитика AppMetrica — только в сборке для магазина; рекламный идентификатор не собираем
        if (BuildConfig.APPMETRICA_KEY.isNotEmpty()) {
            AppMetrica.activate(
                this,
                AppMetricaConfig.newConfigBuilder(BuildConfig.APPMETRICA_KEY)
                    .withAdvIdentifiersTracking(false)
                    .build(),
            )
        }
        // AppMetrica держит свой процесс — приложению в нём делать нечего
        if (!isMainProcess()) return

        container = AppContainer(this)
        initFirebase()
        Push.initRuStore(this)
        Notifier.createChannels(this)

        // Вошёл — проверяем уведомления в фоне и сообщаем серверу push-токен; вышел — всё снимаем
        val session = container.session
        if (session.loggedIn.value) startNotifications()
        scope.launch {
            session.loggedIn.drop(1).collect { on ->
                if (on) startNotifications() else {
                    NotifySync.cancel(this@ClubApp)
                    Notifier.reset(this@ClubApp)
                }
            }
        }
    }

    private fun startNotifications() {
        NotifySync.schedule(this)
        Push.register(this)
        Push.launch { NotifySync.pull(this) }
    }

    /** Firebase без google-services.json: настройки — в BuildConfig; пустые — push выключен */
    private fun initFirebase() {
        if (BuildConfig.FIREBASE_APP_ID.isEmpty() || FirebaseApp.getApps(this).isNotEmpty()) return
        runCatching {
            FirebaseApp.initializeApp(
                this,
                FirebaseOptions.Builder()
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                    .build(),
            )
        }.onFailure { android.util.Log.w("ClubApp", "Firebase не запустился", it) }
    }

    private fun isMainProcess(): Boolean {
        val name = if (Build.VERSION.SDK_INT >= 28) getProcessName()
        else runCatching { java.io.File("/proc/self/cmdline").readText().trim('\u0000', ' ') }.getOrNull()
        return name == null || name == packageName
    }

    /** Картинки грузим тем же клиентом: файлы клуба отдаются только с токеном */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.network.okHttp })) }
            .build()
}
