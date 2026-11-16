package ru.wbsurf.club.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.data.Card
import ru.wbsurf.club.data.ClubGroup
import ru.wbsurf.club.data.FoundResident
import ru.wbsurf.club.data.IntroBody
import ru.wbsurf.club.data.KindBody
import ru.wbsurf.club.data.Meeting
import ru.wbsurf.club.data.SearchBody
import ru.wbsurf.club.data.SearchResponse
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.ClubField
import ru.wbsurf.club.ui.DateBadge
import ru.wbsurf.club.ui.EmptyState
import ru.wbsurf.club.ui.GroupRow
import ru.wbsurf.club.ui.InsetGroup
import ru.wbsurf.club.ui.LoadingBlock
import ru.wbsurf.club.ui.Page
import ru.wbsurf.club.ui.Panel
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.SectionTitle
import ru.wbsurf.club.ui.formatDay
import ru.wbsurf.club.ui.formatEventDate
import ru.wbsurf.club.ui.loaded
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle

// ─── Моя группа ──────────────────────────────────────────────────────────────

/**
 * Группа резидента — мастермайнд или городская: кто в ней, когда следующая
 * встреча и какие уже прошли. Список участников встреч ведёт менеджер;
 * резидент может только сказать «не смогу» или «хочу» — это уходит в чат.
 */
@Composable
fun GroupsScreen(container: AppContainer, onBack: () -> Unit, onOpenCard: (String) -> Unit, onChat: () -> Unit) {
    val loader = rememberLoad { container.api.groups() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var busy by remember { mutableStateOf<String?>(null) }

    fun ask(meeting: Meeting, kind: String) {
        busy = meeting.id
        scope.launch {
            apiCall { container.api.meetingRequest(meeting.id, KindBody(kind)) }
                .onSuccess { Toast.makeText(context, it.notice, Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(context, it.toUserMessage(), Toast.LENGTH_LONG).show() }
            busy = null
        }
    }

    Page("Моя группа", onBack = onBack, accent = true, refreshing = loader.refreshing, onRefresh = loader.reload) {
        loaded(loader) { data ->
            if (data.groups.isEmpty()) {
                item {
                    EmptyState("Вы пока не состоите в группе. Мастермайнд-группы собирает менеджер клуба — напишите ему, если хотите в группу.", Icons.Rounded.Groups)
                }
                item { PillButton("Написать менеджеру", onChat, Modifier.fillMaxWidth(), style = PillStyle.Glass, icon = Icons.AutoMirrored.Rounded.Chat) }
            }
            data.groups.forEach { g ->
                item(key = "g-${g.id}") { GroupHeader(g) }
                if (g.meetings.isNotEmpty()) {
                    item(key = "gm-${g.id}") { SectionTitle("Ближайшие встречи", Modifier.padding(start = 4.dp, top = 8.dp)) }
                    items(g.meetings, key = { "m-${it.id}" }) { m ->
                        MeetingCard(m, upcoming = true, busy = busy == m.id, onAsk = { kind -> ask(m, kind) })
                    }
                } else {
                    item(key = "gn-${g.id}") {
                        Text("Дату следующей встречи сообщит куратор группы.", style = MaterialTheme.typography.bodyMedium, color = Brand.Text3, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                }
                if (g.members.isNotEmpty()) {
                    item(key = "gu-${g.id}") { SectionTitle("Участники · ${g.members.size}", Modifier.padding(start = 4.dp, top = 8.dp)) }
                    item(key = "gl-${g.id}") { MembersList(g.members, onOpenCard) }
                }
                if (g.past.isNotEmpty()) {
                    item(key = "gp-${g.id}") { SectionTitle("Прошедшие встречи", Modifier.padding(start = 4.dp, top = 8.dp)) }
                    items(g.past, key = { "p-${it.id}" }) { m -> MeetingCard(m, upcoming = false, busy = false, onAsk = {}) }
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(g: ClubGroup) {
    Panel(brush = Brand.glow) {
        Column(Modifier.padding(20.dp)) {
            Text(g.kindLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            Spacer(Modifier.height(6.dp))
            Text(g.name.uppercase(), style = displayStyle(30), color = Color.White)
            val meta = listOfNotNull(g.city.ifBlank { null }, g.curator?.let { "куратор — $it" }).joinToString(" · ")
            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            if (g.description.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(g.description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun MeetingCard(m: Meeting, upcoming: Boolean, busy: Boolean, onAsk: (String) -> Unit) {
    Panel {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateBadge(m.date)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.title, style = MaterialTheme.typography.titleMedium, color = Brand.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(m.period ?: formatEventDate(m.date), style = MaterialTheme.typography.bodySmall, color = Brand.Text2)
                    if (m.location.isNotBlank()) Text(m.location, style = MaterialTheme.typography.bodySmall, color = Brand.Text3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val (chip, color) = when {
                !upcoming && m.attended == true -> "Вы были" to Brand.Green
                !upcoming && m.attended == false -> "Пропустили" to Brand.Text3
                !upcoming -> null to Brand.Text3
                m.participation == "registered" -> "Вы в списке" to Brand.Green
                m.participation == "cancelled" -> "Участие отменено" to Brand.Amber
                else -> null to Brand.Text3
            }
            if (upcoming && m.description.isNotBlank()) {
                Text(m.description, style = MaterialTheme.typography.bodyMedium, color = Brand.Text2, modifier = Modifier.padding(top = 10.dp))
            }
            if (chip != null || upcoming) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    chip?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = color,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    if (upcoming) {
                        if (m.participation == "registered") PillButton("Не смогу", { onAsk("skip") }, style = PillStyle.Glass, height = 40.dp, loading = busy)
                        else PillButton("Хочу участвовать", { onAsk("join") }, style = PillStyle.Light, height = 40.dp, loading = busy)
                    }
                }
            }
        }
    }
}

@Composable
private fun MembersList(members: List<Card>, onOpenCard: (String) -> Unit) {
    InsetGroup(dividerInset = 76.dp, rows = members.map { c ->
        @Composable {
            Row(
                Modifier.fillMaxWidth().clickable { onOpenCard(c.code) }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(c, 48)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.fullName, style = MaterialTheme.typography.bodyLarge, color = Brand.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = c.work.ifBlank { c.bizField }
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = Brand.Text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    })
}

// ─── Членство ────────────────────────────────────────────────────────────────

/** Сколько осталось и «Продлить» — дальше менеджер, как в боте */
@Composable
fun MembershipScreen(container: AppContainer, onBack: () -> Unit, onChat: () -> Unit) {
    val loader = rememberLoad { container.api.membership() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var comment by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sent by rememberSaveable { mutableStateOf<String?>(null) }

    Page("Членство", onBack = onBack, accent = true) {
        loaded(loader) { m ->
            item {
                val color = membershipColor(m.state)
                Panel(brush = if (m.state == "active" || m.state == "staff") Brand.glow else null, color = Brand.Ink) {
                    Column(Modifier.padding(20.dp)) {
                        Text((m.tariff ?: "Членство в клубе").uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Spacer(Modifier.height(8.dp))
                        Text(m.label.ifBlank { "Нет данных об оплате" }, style = displayStyle(28), color = Color.White)
                        m.daysLeft?.takeIf { m.state != "staff" }?.let { d ->
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.foundation.layout.Box(Modifier.padding(end = 8.dp).clip(RoundedCornerShape(50)).background(color).padding(5.dp))
                                Text(
                                    when {
                                        d < 0 -> "Закончилось ${daysWord(-d)} назад"
                                        d == 0 -> "Сегодня последний день"
                                        else -> "Осталось ${daysWord(d)}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
            if (m.state != "staff") {
                if (sent != null) item {
                    Panel {
                        Column(Modifier.padding(18.dp)) {
                            Text(sent!!, style = MaterialTheme.typography.bodyLarge, color = Brand.Text)
                            Spacer(Modifier.height(12.dp))
                            PillButton("Открыть чат", onChat, Modifier.fillMaxWidth(), style = PillStyle.Glass, icon = Icons.AutoMirrored.Rounded.Chat)
                        }
                    }
                } else {
                    item {
                        Text(
                            if (m.state == "expiring" || m.state == "expired" || m.state == "none") "Продлите членство, чтобы оставаться в клубе: мероприятия, группы и Квантум Кофе."
                            else "Продлить можно заранее — менеджер пришлёт условия и счёт в чат.",
                            style = MaterialTheme.typography.bodyMedium, color = Brand.Text2, modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                    item {
                        ClubField(comment, { comment = it.take(500) }, "Комментарий менеджеру (необязательно)", Modifier.fillMaxWidth(), singleLine = false, minLines = 2,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                    }
                    item {
                        PillButton("Продлить членство", {
                            busy = true
                            scope.launch {
                                apiCall { container.api.membershipRequest(KindBody("renew", comment)) }
                                    .onSuccess { sent = it.notice }
                                    .onFailure { Toast.makeText(context, it.toUserMessage(), Toast.LENGTH_LONG).show() }
                                busy = false
                            }
                        }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Autorenew, loading = busy)
                    }
                }
            }
            m.paidUntil?.let { item { InsetGroup(rows = listOf { GroupRow("Оплачено до", value = formatDay(it)) }) } }
        }
    }
}

private fun daysWord(n: Int): String {
    val w = when { n % 10 == 1 && n % 100 != 11 -> "день"; n % 10 in 2..4 && n % 100 !in 12..14 -> "дня"; else -> "дней" }
    return "$n $w"
}

// ─── Поиск резидентов ────────────────────────────────────────────────────────

private val examples = listOf("Кто занимается логистикой", "Опыт выхода на маркетплейсы", "Нужен юрист по договорам", "У кого производство")

/**
 * «Кого вы ищете?» — ИИ подбирает резидентов по открытым анкетам. Контакты
 * не показываем: знакомит менеджер, как в Квантум Кофе.
 */
@Composable
fun ResidentSearchScreen(container: AppContainer, onBack: () -> Unit, onOpenCard: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<SearchResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var introFor by remember { mutableStateOf<FoundResident?>(null) }

    fun search(q: String = query) {
        if (q.trim().length < 2) { error = "Опишите подробнее, кого ищете."; return }
        query = q; searching = true; error = null
        scope.launch {
            apiCall { container.api.findResidents(SearchBody(q)) }
                .onSuccess { result = it }
                .onFailure { error = it.toUserMessage() }
            searching = false
        }
    }

    Page("Найти резидента", onBack = onBack) {
        item {
            Text("Опишите задачу или сферу своими словами — подберём, к кому из резидентов обратиться. Знакомит менеджер клуба.",
                style = MaterialTheme.typography.bodyMedium, color = Brand.Text2, modifier = Modifier.padding(horizontal = 4.dp))
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClubField(
                    query, { query = it.take(300) }, "Кто занимается…", Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { search() }),
                )
                Spacer(Modifier.width(10.dp))
                PillButton("Найти", { search() }, height = 50.dp, icon = Icons.Rounded.Search, loading = searching)
            }
        }
        if (result == null && !searching) item {
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                examples.forEach { ex ->
                    Text(ex, style = MaterialTheme.typography.bodyMedium, color = Brand.Text,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Brand.CardHigh).clickable { search(ex) }.padding(horizontal = 14.dp, vertical = 9.dp))
                }
            }
        }
        error?.let { item { Text(it, color = Brand.Red, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 4.dp)) } }
        if (searching) item { LoadingBlock() }
        result?.takeIf { !searching }?.let { r ->
            if (r.results.isEmpty()) item {
                EmptyState("Подходящих не нашли. Попробуйте сформулировать иначе — или спросите менеджера в чате.", Icons.Rounded.PersonSearch)
            }
            items(r.results, key = { it.card.userId }) { f ->
                FoundCard(f, onOpenCard = { if (f.card.code.isNotBlank()) onOpenCard(f.card.code) }, onIntro = { introFor = f })
            }
        }
    }

    introFor?.let { f ->
        var note by remember(f.card.userId) { mutableStateOf("") }
        var sending by remember(f.card.userId) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { introFor = null },
            title = { Text("Знакомство через менеджера") },
            text = {
                Column {
                    Text("${listOfNotNull(f.card.firstName, f.card.lastName).joinToString(" ")} — менеджер свяжется с вами обоими и представит друг другу.", style = MaterialTheme.typography.bodyMedium, color = Brand.Text2)
                    Spacer(Modifier.height(12.dp))
                    ClubField(note, { note = it.take(500) }, "Зачем знакомство (необязательно)", Modifier.fillMaxWidth(), singleLine = false, minLines = 2,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                }
            },
            confirmButton = {
                TextButton(enabled = !sending, onClick = {
                    sending = true
                    scope.launch {
                        apiCall { container.api.intro(f.card.userId, IntroBody(note)) }
                            .onSuccess { Toast.makeText(context, it.notice, Toast.LENGTH_LONG).show(); introFor = null }
                            .onFailure { Toast.makeText(context, it.toUserMessage(), Toast.LENGTH_LONG).show() }
                        sending = false
                    }
                }) { Text("Познакомьте нас", color = Brand.OrangeInk) }
            },
            dismissButton = { TextButton(onClick = { introFor = null }) { Text("Отмена", color = Brand.Text) } },
            containerColor = Brand.Card,
        )
    }
}

@Composable
private fun FoundCard(f: FoundResident, onOpenCard: () -> Unit, onIntro: () -> Unit) {
    val c = f.card
    Panel(onClick = if (c.code.isNotBlank()) onOpenCard else null) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(c, 52)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.fullName, style = MaterialTheme.typography.titleMedium, color = Brand.Text)
                    val sub = c.work.ifBlank { c.bizField }
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = Brand.Text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (f.why.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(f.why, style = MaterialTheme.typography.bodyMedium, color = Brand.OrangeInk)
            }
            val about = c.bizDescription.ifBlank { c.about }
            if (about.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(about, style = MaterialTheme.typography.bodyMedium, color = Brand.Text2, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(12.dp))
            if (c.isContact) PillButton("Открыть визитку", onOpenCard, Modifier.fillMaxWidth(), style = PillStyle.Glass, height = 44.dp)
            else PillButton("Познакомьте нас", onIntro, Modifier.fillMaxWidth(), style = PillStyle.Light, height = 44.dp, icon = Icons.Rounded.Handshake)
        }
    }
}
