package ru.wbsurf.club

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.wbsurf.club.notify.Notifier
import ru.wbsurf.club.ui.ClubRoot
import ru.wbsurf.club.ui.screens.parseCardCode
import ru.wbsurf.club.ui.theme.ClubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Интерфейс светлый — тёмные значки системных панелей; экраны с фото сверху переключают значки сами
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val container = (application as ClubApp).container
        if (savedInstanceState == null) handleLink(intent)
        setContent {
            ClubTheme { ClubRoot(container) }
        }
    }

    /** Приложение уже открыто, а человек перешёл по ссылке на визитку */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLink(intent)
    }

    override fun onStart() {
        super.onStart()
        Notifier.appVisible = true
    }

    override fun onStop() {
        Notifier.appVisible = false
        super.onStop()
    }

    /** quantum://card/<код> или https://…/c/<код> — открыть визитку; нажатие на уведомление — нужный экран */
    private fun handleLink(intent: Intent?) {
        if (intent?.action == Notifier.ACTION_OPEN) {
            intent.getStringExtra(Notifier.EXTRA_LINK)?.let { (application as ClubApp).container.pendingLink.value = it }
            return
        }
        if (intent?.action != Intent.ACTION_VIEW) return
        val code = intent.data?.toString()?.let(::parseCardCode) ?: return
        (application as ClubApp).container.pendingCard.value = code
    }
}
