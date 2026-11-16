package ru.wbsurf.club.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.graphicsLayer
import ru.wbsurf.club.data.ChatSuggestion
import ru.wbsurf.club.ui.GlassScene
import ru.wbsurf.club.ui.GlassTint
import ru.wbsurf.club.ui.LocalSurfaceGlass
import ru.wbsurf.club.ui.liquidGlass
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.RequestBody.Companion.toRequestBody
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.data.ChatMessage
import ru.wbsurf.club.data.DialogResponse
import ru.wbsurf.club.data.TextBody
import ru.wbsurf.club.data.absoluteUrl
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.CircleButton
import ru.wbsurf.club.ui.ClubField
import ru.wbsurf.club.ui.LocalBottomBar
import ru.wbsurf.club.ui.formatTime
import ru.wbsurf.club.ui.openUrl
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle

/** Пока сервер не прислал свои — то, о чём спрашивают чаще всего */
private val starter = listOf(
    ChatSuggestion("Что на этой неделе?"),
    ChatSuggestion("Как оплатить участие?"),
    ChatSuggestion("Квантум Кофе", "section", "coffee"),
)

/**
 * Чат с клубом: отвечает ИИ, по просьбе — менеджер. Правила те же, что в
 * боте: пока диалог у менеджера, ИИ молчит. Пока экран открыт, раз в 5 секунд
 * подтягиваем новые сообщения — ответ менеджера из панели появится сам.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(container: AppContainer, onOpenEvent: (String) -> Unit, onOpenKnowledge: () -> Unit, onOpenSection: (String) -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var loaded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("bot") }
    var notice by remember { mutableStateOf<String?>(null) }
    var eventIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var suggestions by remember { mutableStateOf(starter) }
    var text by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()

    // Пока чат открыт, ответ менеджера всплывает здесь же — уведомление не нужно
    androidx.compose.runtime.DisposableEffect(Unit) {
        ru.wbsurf.club.notify.Notifier.chatOpen = true
        onDispose { ru.wbsurf.club.notify.Notifier.chatOpen = false }
    }

    fun apply(r: DialogResponse, replace: Boolean) {
        if (replace) { messages.clear(); messages.addAll(r.messages) }
        else r.messages.filter { m -> messages.none { it.id == m.id } }.let(messages::addAll)
        status = r.status
        r.notice?.let { notice = it }
        if (replace) eventIds = r.eventIds
        r.suggestions?.let { suggestions = it }
        if (r.openKnowledge) onOpenKnowledge()
    }

    LaunchedEffect(Unit) {
        apiCall { container.api.dialog() }.onSuccess { apply(it, true) }.onFailure { error = it.toUserMessage() }
        loaded = true
        while (true) {
            delay(5_000)
            if (sending) continue
            apiCall { container.api.dialog(after = messages.lastOrNull()?.createdAt) }.onSuccess { apply(it, false) }
        }
    }
    LaunchedEffect(messages.size, sending) { if (messages.isNotEmpty()) list.animateScrollToItem(list.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1) }

    fun send(raw: String) {
        val t = raw.trim()
        if (t.isEmpty() || sending) return
        text = ""; sending = true; error = null; eventIds = emptyList(); suggestions = emptyList()
        scope.launch {
            apiCall { container.api.send(TextBody(t)) }
                .onSuccess { apply(it, true) }
                .onFailure { error = it.toUserMessage(); text = t }
            sending = false
        }
    }

    fun callManager() {
        if (sending) return
        sending = true
        scope.launch {
            apiCall { container.api.callManager() }.onSuccess { apply(it, true) }.onFailure { error = it.toUserMessage() }
            sending = false
        }
    }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        sending = true
        scope.launch {
            val part = filePart(context, uri)
            if (part != null) {
                apiCall { container.api.sendFile(part, text.trim().toRequestBody()) }
                    .onSuccess { text = ""; apply(it, true) }
                    .onFailure { error = it.toUserMessage() }
            } else error = "Не удалось прочитать файл"
            sending = false
        }
    }

    // Поле ввода держим над клавиатурой, а без неё — над плавающей панелью вкладок
    val ime = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottom = maxOf(ime, LocalBottomBar.current)

    fun pick(sg: ChatSuggestion) {
        when (sg.kind) {
            "event" -> onOpenEvent(sg.value)
            "section" -> if (sg.value == "knowledge") onOpenKnowledge() else onOpenSection(sg.value)
            "manager" -> callManager()
            else -> send(sg.value.ifBlank { sg.label })
        }
    }

    GlassScene(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Header(status, onManager = ::callManager)

        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (loaded && messages.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top = 48.dp, start = 12.dp, end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Monogram(64)
                    Spacer(Modifier.height(16.dp))
                    Text("ЧЕМ ПОМОЧЬ?", style = MaterialTheme.typography.headlineMedium, color = Brand.Text)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Ассистент клуба ответит про мероприятия и оплату. Нужен человек — нажмите на значок менеджера сверху.",
                        style = MaterialTheme.typography.bodyMedium, color = Brand.Text2, textAlign = TextAlign.Center,
                    )
                }
            }
            items(messages, key = { it.id }) { Bubble(it) }
            if (eventIds.isNotEmpty() && suggestions.none { it.kind == "event" }) item {
                Chip(if (eventIds.size == 1) "Открыть мероприятие" else "Открыть первое", accent = true) { onOpenEvent(eventIds.first()) }
            }
            if (sending) item { Typing() }
        }

        (error ?: notice)?.let {
            Text(it, color = if (error != null) Brand.Red else Brand.Text2, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }
        // Подсказки — сразу над полем; меняются после каждого ответа
        SuggestionBar(if (!sending && text.isBlank() && status != "manager") suggestions else emptyList(), ::pick)
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = bottom + 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            CircleButton(Icons.Rounded.Add, "Прикрепить файл", { if (!sending) pickFile.launch(arrayOf("image/*", "application/pdf")) }, size = 46.dp)
            Spacer(Modifier.width(8.dp))
            ClubField(
                value = text, onValueChange = { text = it }, placeholder = "Сообщение",
                singleLine = false, maxLines = 5, shape = RoundedCornerShape(23.dp), color = Color.Transparent,
                modifier = Modifier.weight(1f).liquidGlass(RoundedCornerShape(23.dp), GlassTint.Clear, glass = LocalSurfaceGlass.current, surface = Color.White.copy(alpha = 0.55f)),
            )
            Spacer(Modifier.width(8.dp))
            val canSend = !sending && text.isNotBlank()
            val sendTap = remember { MutableInteractionSource() }
            Box(
                Modifier.size(46.dp)
                    .liquidGlass(CircleShape, if (canSend) GlassTint.Orange else GlassTint.Clear, sendTap, glass = LocalSurfaceGlass.current,
                        surface = if (canSend) Brand.Orange.copy(alpha = 0.85f) else null)
                    .clickable(sendTap, null, enabled = canSend) { send(text) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.ArrowUpward, "Отправить", tint = if (canSend) Color.White else Brand.Text3) }
        }
    }
    }
}

/**
 * Кнопки-подсказки: стеклянные капсулы в ленте, появляются по очереди.
 * Действия (открыть мероприятие, раздел) — со стрелкой и оранжевым текстом
 */
@Composable
private fun SuggestionBar(items: List<ChatSuggestion>, onPick: (ChatSuggestion) -> Unit) {
    AnimatedVisibility(items.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(items, key = { i, it -> "$i-${it.kind}-${it.label}" }) { i, sg ->
                val shown = remember(sg) { Animatable(0f) }
                LaunchedEffect(sg) { delay(i * 70L); shown.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f)) }
                val action = sg.kind != "reply"
                val tap = remember { MutableInteractionSource() }
                val pressed by tap.collectIsPressedAsState()
                val press by animateFloatAsState(if (pressed) 1.06f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "chipPress")
                Row(
                    Modifier
                        .graphicsLayer {
                            alpha = shown.value.coerceIn(0f, 1f)
                            translationY = (1f - shown.value) * 16.dp.toPx()
                            scaleX = (0.85f + 0.15f * shown.value) * press; scaleY = (0.85f + 0.15f * shown.value) * press
                        }
                        .liquidGlass(CircleShape, GlassTint.Clear, tap, glass = LocalSurfaceGlass.current, surface = Color.White.copy(alpha = 0.5f))
                        .clickable(tap, null) { onPick(sg) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(sg.label, style = MaterialTheme.typography.labelLarge, color = if (action) Brand.OrangeInk else Brand.Text, maxLines = 1)
                    if (action) { Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Brand.Orange, modifier = Modifier.size(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun Header(status: String, onManager: () -> Unit) {
    val (label, dot) = when (status) {
        "manager" -> "Отвечает менеджер" to Brand.Orange
        "needs_manager" -> "Ждём менеджера" to Brand.Amber
        else -> "Ассистент на связи" to Brand.Green
    }
    Column(Modifier.background(Brand.Bg.copy(alpha = 0.55f)).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Monogram(42)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("КВАНТУМ", style = MaterialTheme.typography.headlineSmall, color = Brand.Text)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                    Spacer(Modifier.width(6.dp))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Text2)
                }
            }
            CircleButton(Icons.Rounded.SupportAgent, "Позвать менеджера", onManager)
        }
        HorizontalDivider(thickness = 0.5.dp, color = Brand.Hairline)
    }
}

/** Знак клуба — «К» в оранжевом круге */
@Composable
private fun Monogram(size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Brand.Orange), contentAlignment = Alignment.Center) {
        Text("К", style = displayStyle((size * 0.5).toInt()), color = Color.White)
    }
}

@Composable
private fun Chip(text: String, accent: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(if (accent) Brand.Orange.copy(alpha = 0.16f) else Brand.Card).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (accent) Brand.OrangeInk else Brand.Text)
        if (accent) { Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Brand.Orange, modifier = Modifier.size(16.dp)) }
    }
}

@Composable
private fun Typing() {
    Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Brand.CardHigh).padding(horizontal = 16.dp, vertical = 12.dp)) {
        CircularProgressIndicator(Modifier.size(16.dp), color = Brand.Orange, strokeWidth = 2.dp)
    }
}

@Composable
private fun Bubble(m: ChatMessage) {
    // Файлы диалога отдаются только с токеном — во внешнем браузере не откроются, поэтому без нажатия
    val mine = m.from == "me"
    // Свои сообщения — мягкий персиковый, а не плотный фирменный оранжевый: в длинной переписке не режет глаз
    val bg = if (mine) Brand.Ember else Brand.Card
    val fg = Brand.Text
    // Хвостик пузыря — уголок поменьше со стороны отправителя, как в iMessage
    val shape = if (mine) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        val surfaceGlass = LocalSurfaceGlass.current
        Column(
            Modifier.widthIn(max = 300.dp)
                .then(
                    // Ответы клуба — матовое стекло над фоном, свои — то же стекло с тёплым оттенком
                    if (surfaceGlass != null) Modifier.liquidGlass(shape, GlassTint.Clear, surface = if (mine) Brand.Ember.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.48f), glass = surfaceGlass, frosted = true, elevated = false)
                    else Modifier.clip(shape).background(bg)
                )
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            if (m.from == "manager") Text("МЕНЕДЖЕР", style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk)
            val file = absoluteUrl(m.fileUrl)
            if (file != null && m.fileType == "photo") {
                AsyncImage(file, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x33000000)))
            } else if (file != null) {
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AttachFile, null, tint = fg, modifier = Modifier.size(18.dp))
                    Text("Файл", style = MaterialTheme.typography.labelLarge, color = fg)
                }
            }
            if (m.text.isNotBlank()) Text(m.text, style = MaterialTheme.typography.bodyLarge, color = fg)
            Text(formatTime(m.createdAt), style = MaterialTheme.typography.labelSmall, color = fg,
                modifier = Modifier.align(Alignment.End).alpha(0.6f))
        }
    }
}
