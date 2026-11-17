package ru.wbsurf.club.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.wbsurf.club.ui.theme.Brand

/**
 * Кто смотрит приложение. Без входа открыты афиша, карточки мероприятий
 * и фото; остальное просит войти — askLogin открывает экран входа поверх.
 */
class Auth(val loggedIn: Boolean, val askLogin: () -> Unit, val askJoin: (phone: String) -> Unit = {})

val LocalAuth = compositionLocalOf { Auth(loggedIn = false, askLogin = {}) }

/** Разделы, которым нужен вход: личные данные и переписка резидента */
fun needsLogin(sectionKey: String) = sectionKey in setOf("coffee", "knowledge", "manager", "feed", "chat", "profile", "contacts", "surveys", "groups", "search")

/**
 * Заглушка закрытого раздела: что здесь будет и кнопка «Войти».
 * onBack — для экранов, открытых поверх вкладок.
 */
@Composable
fun GuestGate(title: String, text: String, icon: ImageVector, onBack: (() -> Unit)? = null) {
    val auth = LocalAuth.current
    val bottom = LocalBottomBar.current
    GlassScene(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    0f to Brand.OrangeDeep.copy(alpha = 0.42f), 0.5f to Brand.Ember.copy(alpha = 0.35f), 1f to Color.Transparent,
                    center = Offset(950f, 0f), radius = 1400f,
                )
            )
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp).padding(bottom = bottom + 24.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(Modifier.reveal(0).breathing().size(64.dp).clip(RoundedCornerShape(20.dp)).background(Brand.Orange.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Brand.Orange, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(20.dp))
            LargeTitle(title, accent = true, modifier = Modifier.reveal(1))
            Spacer(Modifier.height(10.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = Brand.Text2, modifier = Modifier.reveal(2))
            Spacer(Modifier.height(28.dp))
            PillButton("Войти", auth.askLogin, Modifier.fillMaxWidth().reveal(3), icon = Icons.AutoMirrored.Rounded.Login)
            Spacer(Modifier.height(10.dp))
            PillButton("Хочу в клуб", { auth.askJoin("") }, Modifier.fillMaxWidth().reveal(4), style = PillStyle.Glass)
            Spacer(Modifier.height(12.dp))
            Text(
                "Вход — по номеру телефона, который вы давали клубу. Ещё не в клубе — оставьте заявку, менеджер позвонит.",
                style = MaterialTheme.typography.bodySmall, color = Brand.Text3,
            )
        }
        onBack?.let { CircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", it, Modifier.statusBarsPadding().padding(12.dp)) }
    }
}
