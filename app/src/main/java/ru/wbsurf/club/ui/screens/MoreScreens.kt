package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.zoomSource
import ru.wbsurf.club.ui.GlassScene
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.ContactPage
import androidx.compose.material.icons.rounded.Ballot
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import ru.wbsurf.club.data.CalendarSync
import ru.wbsurf.club.data.Card
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.BuildConfig
import ru.wbsurf.club.data.Coffee
import ru.wbsurf.club.data.CoffeeBody
import ru.wbsurf.club.data.Profile
import ru.wbsurf.club.data.RefreshBody
import ru.wbsurf.club.data.SettingsBody
import ru.wbsurf.club.data.absoluteUrl
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.Badge
import ru.wbsurf.club.ui.ClubField
import ru.wbsurf.club.ui.EmptyState
import ru.wbsurf.club.ui.GroupRow
import ru.wbsurf.club.ui.InsetGroup
import ru.wbsurf.club.ui.LargeTitle
import ru.wbsurf.club.ui.LoadContent
import ru.wbsurf.club.ui.LocalBottomBar
import ru.wbsurf.club.ui.Page
import ru.wbsurf.club.ui.Panel
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.Wordmark
import ru.wbsurf.club.ui.formatDay
import ru.wbsurf.club.ui.formatDayMonth
import ru.wbsurf.club.ui.loaded
import ru.wbsurf.club.ui.openUrl
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.richText
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle
import ru.wbsurf.club.notify.notificationSettingsIntent
import ru.wbsurf.club.notify.rememberNotificationsAllowed
import androidx.compose.material.icons.rounded.NotificationsActive

// ─── Фотоотчёты ──────────────────────────────────────────────────────────────

@Composable
fun PhotosScreen(container: AppContainer, onBack: () -> Unit) {
    val loader = rememberLoad { container.api.photos() }
    val context = LocalContext.current
    Page("Фотоотчёты", onBack = onBack, refreshing = loader.refreshing, onRefresh = loader.reload) {
        loaded(loader) { data ->
            if (data.albums.isEmpty()) item { EmptyState("Фотоотчёты появятся после ближайших мероприятий.", Icons.Rounded.PhotoLibrary) }
            // Галерея в две колонки, подпись поверх фото — как лента «Атмосфера» на сайте
            items(data.albums.chunked(2), key = { row -> row.first().id }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { a ->
                        Panel(Modifier.weight(1f), onClick = { a.albumUrl?.let { openUrl(context, it) } }, shape = RoundedCornerShape(20.dp)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(0.78f)) {
                                val cover = absoluteUrl(a.coverUrl)
                                if (cover != null) AsyncImage(cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Box(Modifier.fillMaxSize().background(Brand.glow))
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xE6000000))))
                                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                                    Text(formatDayMonth(a.date).uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk)
                                    Text(a.title.uppercase(), style = displayStyle(18), color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ─── Квантум Кофе ────────────────────────────────────────────────────────────

@Composable
fun CoffeeScreen(container: AppContainer, onBack: () -> Unit, onOpenCard: (String) -> Unit = {}, onEditProfile: () -> Unit = {}) {
    val loader = rememberLoad { container.api.coffee() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var interest by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun run(block: suspend () -> Coffee) {
        busy = true; error = null
        scope.launch {
            apiCall { block() }.onSuccess { loader.set(it); interest = null }.onFailure { error = it.toUserMessage() }
            busy = false
        }
    }

    Page("Квантум Кофе", onBack = onBack, accent = true) {
        loaded(loader) { c ->
            item(key = "intro") {
                Panel(brush = Brand.glow) {
                    Column(Modifier.padding(20.dp)) {
                        Text("ЗНАКОМСТВА ОДИН НА ОДИН", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Подбираем собеседника среди резидентов: смотрим на сферу, опыт и на то, кто кому может быть полезен.",
                            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }
            }
            if (c.state != "staff") item(key = "hint") {
                InsetGroup(
                    footer = "Чем подробнее визитка — сфера, чем можете помочь и кого ищете, — тем точнее пара.",
                    rows = listOf { GroupRow("Заполнить визитку", Icons.Rounded.ContactPage, subtitle = "Её увидит ваша пара", onClick = onEditProfile) },
                )
            }
            item(key = "state") {
                when (c.state) {
                    "staff" -> Panel { Text("Кофе — знакомства резидентов между собой, поэтому пару здесь подбирают только им.", Modifier.padding(18.dp), color = Brand.Text2) }
                    "matched" -> Panel {
                        Column(Modifier.padding(20.dp)) {
                            Text("ВАША ПАРА", style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk)
                            Spacer(Modifier.height(4.dp))
                            Text((c.match?.name ?: "—").uppercase(), style = displayStyle(30), color = Brand.Text)
                            c.match?.field?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Brand.Text2) }
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Пара — уже знакомство: визитка с контактами лежит в «Знакомствах»
                                c.match?.cardCode?.let { code ->
                                    PillButton("Визитка", { onOpenCard(code) }, Modifier.weight(1f), style = PillStyle.Light, icon = Icons.Rounded.ContactPage)
                                }
                                c.match?.username?.let { u ->
                                    PillButton("Telegram", { openUrl(context, "https://t.me/$u") }, Modifier.weight(1f), style = PillStyle.Glass, icon = Icons.AutoMirrored.Rounded.Send)
                                }
                            }
                        }
                    }
                    "waiting" -> Badge("Вы в списке — подбираем пару", Brand.Amber)
                }
            }
            if (c.state != "staff") item(key = "form") {
                val text = interest ?: c.interest.orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("КТО ВАМ СЕЙЧАС НУЖЕН", style = MaterialTheme.typography.labelSmall, color = Brand.Text3, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
                    ClubField(
                        value = text, onValueChange = { interest = it.take(500) },
                        placeholder = "Например: ищу подрядчика по маркетингу",
                        singleLine = false, minLines = 3, color = Brand.Card, shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    PillButton(
                        when (c.state) { "waiting" -> "Обновить запрос"; "matched" -> "Участвовать снова"; else -> "Участвовать" },
                        { run { container.api.coffeeJoin(CoffeeBody(text)) } }, Modifier.fillMaxWidth(), loading = busy,
                    )
                    if (c.state == "waiting") PillButton("Выйти из нетворкинга", { run { container.api.coffeeLeave() } }, Modifier.fillMaxWidth(), style = PillStyle.Danger, enabled = !busy)
                    error?.let { Text(it, color = Brand.Red, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

// ─── Новости ─────────────────────────────────────────────────────────────────

@Composable
fun FeedScreen(container: AppContainer, onBack: () -> Unit) {
    val loader = rememberLoad { container.api.feed() }
    Page("Новости клуба", onBack = onBack, refreshing = loader.refreshing, onRefresh = loader.reload) {
        loaded(loader) { data ->
            if (data.items.isEmpty()) item { EmptyState("Здесь появятся рассылки клуба.", Icons.Rounded.Newspaper) }
            items(data.items, key = { it.id }) { f ->
                Panel {
                    f.images.firstOrNull()?.let { absoluteUrl(it) }?.let {
                        AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f))
                    }
                    Column(Modifier.padding(18.dp)) {
                        Text(formatDay(f.sentAt).uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk)
                        Spacer(Modifier.height(8.dp))
                        Text(richText(f.text), style = MaterialTheme.typography.bodyMedium, color = Brand.Text.copy(alpha = 0.88f))
                    }
                }
            }
        }
    }
}

// ─── Профиль ─────────────────────────────────────────────────────────────────

private class ProfileData(val profile: Profile, val card: Card, val newSurveys: Int)

/**
 * Профиль: визитка сверху (её видят другие резиденты), под ней — знакомства,
 * опросы, календарь, членство и настройки.
 */
@Composable
fun ProfileScreen(
    container: AppContainer,
    onOpenFeed: () -> Unit,
    onMyCard: () -> Unit,
    onEdit: () -> Unit,
    onContacts: () -> Unit,
    onSurveys: () -> Unit,
    onGroups: () -> Unit,
    onSearch: () -> Unit,
    onMembership: () -> Unit,
    onScanned: (String) -> Unit,
) {
    val loader = rememberLoad {
        coroutineScope {
            val me = async { container.api.me() }
            val card = async { container.api.myCard() }
            // Опросы — не повод не показать профиль
            val surveys = async { runCatching { container.api.surveys().surveys.count { it.state != "completed" } }.getOrDefault(0) }
            ProfileData(me.await(), card.await(), surveys.await())
        }
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val notificationsAllowed = rememberNotificationsAllowed()
    var confirmLogout by remember { mutableStateOf(false) }
    var calendarOn by remember { mutableStateOf(container.calendar.enabled && container.calendar.hasPermission()) }
    val bottom = LocalBottomBar.current
    val scan = rememberCardScanner(onScanned)

    fun enableCalendar() {
        container.calendar.enabled = true
        calendarOn = true
        scope.launch {
            container.syncCalendar()
                .onSuccess { n -> Toast.makeText(context, if (n == 0) "Календарь «Квантум» подключён — записи появятся в нём" else "В календаре: ${eventsLabel(n)}", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, it.toUserMessage(), Toast.LENGTH_SHORT).show() }
        }
    }
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.all { it }) enableCalendar()
        else Toast.makeText(context, "Без доступа к календарю добавить встречи не получится", Toast.LENGTH_SHORT).show()
    }

    LoadContent(loader) { data ->
        val p = data.profile
        GlassScene(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottom + 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { LargeTitle("Профиль", Modifier.padding(start = 4.dp)) }
            item { BusinessCard(data.card, Modifier.zoomSource("mycard"), onClick = onMyCard) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction("Мой QR", Icons.Rounded.QrCode2, onMyCard, Modifier.weight(1f))
                    QuickAction("Сканировать", Icons.Rounded.QrCodeScanner, scan, Modifier.weight(1f))
                    QuickAction("Изменить", Icons.Rounded.Edit, onEdit, Modifier.weight(1f).zoomSource("profile/edit", RoundedCornerShape(20.dp)))
                }
            }
            val c = data.card
            if (c.about.isBlank() && c.canHelp.isBlank() && c.lookingFor.isBlank() && c.company.isBlank()) item {
                Panel(onClick = onEdit, brush = Brand.glow) {
                    Column(Modifier.padding(18.dp)) {
                        Text("РАССКАЖИТЕ О СЕБЕ", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Text("Компания, чем можете помочь и кого ищете — это увидят резиденты на визитке, а Квантум Кофе подберёт пару точнее.",
                            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
            item {
                InsetGroup(header = "Клуб", rows = buildList<@Composable () -> Unit> {
                    if (p.groups.isNotEmpty()) add { GroupRow("Моя группа", Icons.Rounded.Groups, value = p.groups.joinToString { it.name }, onClick = onGroups) }
                    add { GroupRow("Знакомства", Icons.Rounded.People, subtitle = "Визитки резидентов и пары Квантум Кофе", onClick = onContacts) }
                    add { GroupRow("Найти резидента", Icons.Rounded.PersonSearch, subtitle = "Подберём, к кому обратиться с задачей", onClick = onSearch) }
                    add {
                        GroupRow("Опросы", Icons.Rounded.Ballot, onClick = onSurveys, trailing = {
                            if (data.newSurveys > 0) Text(
                                data.newSurveys.toString(), style = MaterialTheme.typography.labelMedium, color = Color.White,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Brand.Orange).padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        })
                    }
                    add { GroupRow("Новости клуба", Icons.Rounded.Newspaper, onClick = onOpenFeed) }
                })
            }
            item {
                InsetGroup(header = "Резидент", rows = buildList<@Composable () -> Unit> {
                    add { GroupRow("Членство", Icons.Rounded.WorkspacePremium, value = p.membershipLabel.ifBlank { p.tariff ?: "—" }, onClick = onMembership) }
                    p.phone?.let { add { GroupRow("Телефон", Icons.Rounded.Phone, value = it) } }
                })
            }
            item {
                InsetGroup(
                    header = "Календарь и уведомления",
                    footer = "Мероприятия, на которые вы записаны, появятся в отдельном календаре «Квантум» на телефоне — с напоминанием за час. Перенос и отмена записи обновят его сами.",
                    rows = listOf(
                        {
                            GroupRow("Календарь телефона", Icons.Rounded.EventAvailable, trailing = {
                                ClubSwitch(calendarOn) { on ->
                                    if (on) {
                                        if (container.calendar.hasPermission()) enableCalendar() else askCalendar.launch(CalendarSync.PERMISSIONS)
                                    } else {
                                        container.calendar.enabled = false
                                        calendarOn = false
                                        scope.launch { runCatching { container.calendar.remove() } }
                                    }
                                }
                            })
                        },
                        {
                            GroupRow(
                                "Уведомления на телефоне", Icons.Rounded.NotificationsActive,
                                subtitle = if (notificationsAllowed) "Ответы менеджера, встречи, анонсы" else "Выключены — нажмите, чтобы включить",
                                value = if (notificationsAllowed) "Вкл." else "Выкл.",
                                onClick = { context.startActivity(notificationSettingsIntent(context.packageName)) },
                            )
                        },
                        {
                            GroupRow("Напоминания о встречах", Icons.Rounded.Notifications, subtitle = "Накануне и за пару часов — в приложении и в боте", trailing = {
                                ClubSwitch(!p.eventRemindersOff) { on ->
                                    scope.launch {
                                        apiCall { container.api.updateSettings(SettingsBody(eventRemindersOff = !on)) }
                                            .onSuccess { fresh -> loader.set(ProfileData(fresh, data.card, data.newSurveys)) }
                                    }
                                }
                            })
                        },
                    ),
                )
            }
            item {
                InsetGroup(rows = listOf {
                    GroupRow("Выйти", Icons.AutoMirrored.Rounded.Logout, tint = Brand.Red, titleColor = Brand.Red, onClick = { confirmLogout = true }, chevron = false)
                })
            }
            item {
                Text("Версия ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = Brand.Text3,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        }
    }

    if (confirmLogout) AlertDialog(
        onDismissRequest = { confirmLogout = false },
        title = { Text("Выйти из приложения?") },
        text = { Text("Чтобы войти снова, понадобится код подтверждения. Календарь «Квантум» уберём с телефона.") },
        confirmButton = {
            TextButton(onClick = {
                confirmLogout = false
                scope.launch {
                    container.session.refreshToken?.let { rt -> apiCall { container.api.logout(RefreshBody(rt)) } }
                    // Чужой телефон или смена аккаунта — встречи прошлого резидента не остаются
                    runCatching { container.calendar.remove() }
                    container.calendar.enabled = false
                    container.session.clear()
                }
            }) { Text("Выйти", color = Brand.Red) }
        },
        dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Отмена", color = Brand.Text) } },
        containerColor = Brand.Card,
    )
}

private fun eventsLabel(n: Int): String {
    val w = when { n % 10 == 1 && n % 100 != 11 -> "встреча"; n % 10 in 2..4 && n % 100 !in 12..14 -> "встречи"; else -> "встреч" }
    return "$n $w"
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Panel(modifier, onClick = onClick, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Brand.Orange, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Text, maxLines = 1)
        }
    }
}

@Composable
private fun ClubSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Brand.Orange, checkedThumbColor = Color.White,
            uncheckedTrackColor = Brand.CardHigh, uncheckedThumbColor = Brand.Text2, uncheckedBorderColor = Color.Transparent,
        ),
    )
}
