package ru.wbsurf.club.notify

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavHostController
import ru.wbsurf.club.ui.switchTab

/** После входа на Android 13+ один раз спрашиваем разрешение на уведомления */
@Composable
fun AskNotificationsOnce(loggedIn: Boolean) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(loggedIn) {
        if (!loggedIn || Build.VERSION.SDK_INT < 33 || Notifier.allowed(context) || Notifier.askedPermission(context)) return@LaunchedEffect
        Notifier.markAsked(context)
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/** Разрешены ли уведомления — обновляется, когда человек возвращается из настроек */
@Composable
fun rememberNotificationsAllowed(): Boolean {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(Notifier.allowed(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = Notifier.allowed(context) }
    return allowed
}

/** Настройки уведомлений приложения в системе */
fun notificationSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** Открыть экран из уведомления */
fun NavHostController.openNoticeLink(link: String) {
    val (what, id) = link.split(':', limit = 2).let { it[0] to it.getOrNull(1).orEmpty() }
    when (what) {
        "chat" -> switchTab("chat")
        "event" -> if (id.isNotBlank()) navigate("event/$id") else switchTab("events")
        "events" -> switchTab("events")
        "survey" -> if (id.isNotBlank()) navigate("survey/$id") else navigate("surveys")
        "surveys" -> navigate("surveys")
        "feed" -> navigate("feed")
        "coffee" -> navigate("coffee")
        "membership" -> navigate("membership")
        else -> switchTab("home")
    }
}
