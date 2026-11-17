package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.GlassScene
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.ui.popIn
import ru.wbsurf.club.data.ApiException
import ru.wbsurf.club.data.JoinBody
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.CircleButton
import ru.wbsurf.club.ui.ClubField
import ru.wbsurf.club.ui.LargeTitle
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.theme.Brand

/**
 * «Хочу в клуб»: имя, номер и пара слов о себе. Заявка встаёт в воронку
 * панели новым лидом, менеджер получает уведомление и звонит.
 */
@Composable
fun JoinScreen(container: AppContainer, initialPhone: String, onClose: () -> Unit, onLogin: () -> Unit) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf(initialPhone) }
    var comment by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var alreadyMember by rememberSaveable { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf<String?>(null) }

    val canSend = name.trim().length >= 2 && phone.count(Char::isDigit) >= 10

    fun send() {
        if (busy || !canSend) return
        busy = true; error = null; alreadyMember = false
        scope.launch {
            apiCall { container.api.join(JoinBody(name.trim(), phone.trim(), comment.trim())) }
                .onSuccess { keyboard?.hide(); focus.clearFocus(); done = it.message }
                .onFailure {
                    error = it.toUserMessage()
                    alreadyMember = (it as? ApiException)?.code == "already_member"
                }
            busy = false
        }
    }

    GlassScene(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    0f to Brand.OrangeDeep.copy(alpha = 0.5f), 0.45f to Brand.Ember.copy(alpha = 0.45f), 1f to Color.Transparent,
                    center = Offset(900f, 0f), radius = 1500f,
                )
            )
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(96.dp))
            val sent = done
            if (sent != null) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Brand.Green.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Brand.Green, modifier = Modifier.size(34.dp).popIn(250))
                }
                Spacer(Modifier.height(20.dp))
                LargeTitle("Заявка принята", accent = true)
                Spacer(Modifier.height(10.dp))
                Text(sent, style = MaterialTheme.typography.bodyLarge, color = Brand.Text2)
                Spacer(Modifier.height(28.dp))
                PillButton("Готово", onClose, Modifier.fillMaxWidth())
            } else {
                LargeTitle("Хочу в клуб", accent = true, style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Оставьте контакты — менеджер клуба позвонит, расскажет об условиях и пригласит на ближайшую встречу.",
                    style = MaterialTheme.typography.bodyLarge, color = Brand.Text2,
                )
                Spacer(Modifier.height(28.dp))
                Label("Имя и фамилия")
                ClubField(
                    name, { name = it.take(80) }, "Иван Петров", Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(16.dp))
                Label("Телефон")
                ClubField(
                    phone, { phone = it.take(20) }, "+7 900 123-45-67", Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next, autoCorrectEnabled = false),
                )
                Spacer(Modifier.height(16.dp))
                Label("О себе — по желанию")
                ClubField(
                    comment, { comment = it.take(1000) }, "Чем занимаетесь, что ищете в клубе", Modifier.fillMaxWidth(),
                    singleLine = false, minLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                error?.let {
                    Spacer(Modifier.height(14.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = if (alreadyMember) Brand.Text else Brand.Red)
                }
                Spacer(Modifier.height(24.dp))
                if (alreadyMember) {
                    PillButton("Войти", onLogin, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Rounded.Login)
                } else {
                    PillButton("Отправить заявку", ::send, Modifier.fillMaxWidth(), enabled = canSend, loading = busy)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Нажимая «Отправить», вы соглашаетесь, что клуб свяжется с вами по этому номеру.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.Text3,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
        CircleButton(Icons.Rounded.Close, "Закрыть", onClose, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp))
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.Text3, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
}

/** Кнопка «Хочу в клуб» для гостевых экранов */
@Composable
fun JoinButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillButton("Хочу в клуб", onClick, modifier, style = PillStyle.Glass)
}
