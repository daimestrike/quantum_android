package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.GlassScene
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import ru.wbsurf.club.ui.GlassBackdrop
import ru.wbsurf.club.ui.LocalGlass
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ru.wbsurf.club.AppContainer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import ru.wbsurf.club.ui.reveal
import ru.wbsurf.club.data.EventDetail
import ru.wbsurf.club.data.absoluteUrl
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.Badge
import ru.wbsurf.club.ui.CircleButton
import ru.wbsurf.club.ui.PhotoTopBand
import ru.wbsurf.club.ui.GroupRow
import ru.wbsurf.club.ui.InsetGroup
import ru.wbsurf.club.ui.LargeTitle
import ru.wbsurf.club.ui.LoadContent
import ru.wbsurf.club.ui.LocalAuth
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.epochMillis
import ru.wbsurf.club.ui.formatDayMonth
import ru.wbsurf.club.ui.formatWeekdayTime
import ru.wbsurf.club.ui.openUrl
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.richText
import ru.wbsurf.club.ui.theme.Brand

/** Файл из системного выбора → часть multipart-запроса */
fun filePart(context: Context, uri: Uri): MultipartBody.Part? {
    val cr = context.contentResolver
    val type = cr.getType(uri) ?: return null
    val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return null
    val ext = when (type) { "application/pdf" -> "pdf"; "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
    return MultipartBody.Part.createFormData("file", "file.$ext", bytes.toRequestBody(type.toMediaType()))
}

private fun addToCalendar(context: Context, e: EventDetail) {
    val start = epochMillis(e.date) ?: return
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 2 * 3600_000)
        .putExtra(CalendarContract.Events.TITLE, e.title)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, e.location ?: "")
    try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { e.calendarLink?.let { openUrl(context, it) } }
}

/**
 * Карточка мероприятия. Что можно сделать, решает сервер (`action`) —
 * то же дерево, что у кнопок карточки в боте.
 */
@Composable
fun EventScreen(container: AppContainer, id: String, onBack: () -> Unit, onChat: () -> Unit) {
    val auth = LocalAuth.current
    val loader = rememberLoad(id to auth.loggedIn) { container.api.event(id) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    var busy by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<Pair<String, String>?>(null) }

    val pickProof = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val part = filePart(context, uri)
            if (part == null) { snack.showSnackbar("Не удалось прочитать файл"); busy = false; return@launch }
            apiCall { container.api.proof(id, part) }
                .onSuccess { loader.set(it.event); result = it.title to it.message }
                .onFailure { snack.showSnackbar(it.toUserMessage()) }
            busy = false
        }
    }

    fun register(thenPay: Boolean) {
        busy = true
        scope.launch {
            apiCall { container.api.register(id) }
                .onSuccess {
                    loader.set(it.event)
                    result = it.title to it.message
                    if (thenPay) it.event.paymentLink?.let { link -> openUrl(context, link) }
                    // Новая запись — сразу в календарь телефона, если он подключён
                    launch { container.syncCalendar() }
                }
                .onFailure { snack.showSnackbar(it.toUserMessage()) }
            busy = false
        }
    }

    GlassScene(Modifier.fillMaxSize()) {
        val scroll = rememberScrollState()
        val page = rememberLayerBackdrop()
        LoadContent(loader) { e ->
            Column(Modifier.fillMaxSize().layerBackdrop(page).verticalScroll(scroll)) {
                // Обложка во всю ширину, заголовок поверх — как первый экран сайта
                Box(Modifier.fillMaxWidth().aspectRatio(0.88f).clipToBounds()) {
                // Обложка отстаёт при прокрутке — описание наезжает на неё листом
                Box(Modifier.fillMaxSize().graphicsLayer { translationY = scroll.value * 0.55f }) {
                    val img = absoluteUrl(e.imageUrl)
                    if (img != null) AsyncImage(img, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else ru.wbsurf.club.ui.NoCover(Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brand.scrim))
                    // Снизу запас под скруглённый край листа
                    Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp)) {
                        if (e.category.isNotBlank()) Text(e.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk)
                        Spacer(Modifier.height(4.dp))
                        LargeTitle(e.title, style = MaterialTheme.typography.displayMedium)
                    }
                }
                    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp).shadow(14.dp, sheet).clip(sheet).background(Brand.Bg))
                }

                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.reveal(0)) { StatusLine(e) }
                    InsetGroup(modifier = Modifier.reveal(1), rows = buildList<@Composable () -> Unit> {
                        add { GroupRow(formatDayMonth(e.date), Icons.Rounded.CalendarMonth, subtitle = "Дата") }
                        add { GroupRow(formatWeekdayTime(e.date).replaceFirstChar { it.uppercase() }, Icons.Rounded.Schedule, subtitle = "Начало") }
                        e.location?.let { add { GroupRow(it, Icons.Rounded.Place, subtitle = "Место") } }
                        add { GroupRow(e.priceLabel, Icons.Rounded.Payments, tint = if (e.isFree) Brand.Green else Brand.Orange, subtitle = "Участие") }
                        if (e.seatsLabel.isNotBlank()) add { GroupRow(e.seatsLabel, Icons.Rounded.EventSeat, subtitle = "Места") }
                    })
                    if (e.description.isNotBlank()) {
                        Text("О МЕРОПРИЯТИИ", style = MaterialTheme.typography.headlineSmall, color = Brand.Text, modifier = Modifier.padding(top = 8.dp))
                        Text(richText(e.description), style = MaterialTheme.typography.bodyLarge, color = Brand.Text.copy(alpha = 0.86f))
                    }
                    // Место под панель с кнопками
                    Spacer(Modifier.navigationBarsPadding().height(180.dp))
                }
            }

            Actions(
                e, busy, Modifier.align(Alignment.BottomCenter), guest = !auth.loggedIn, onLogin = auth.askLogin,
                onRegister = { register(thenPay = false) },
                onRegisterAndPay = { register(thenPay = true) },
                onPay = { e.paymentLink?.let { openUrl(context, it) } },
                onQr = { showQr = absoluteUrl(e.paymentImageUrl) },
                onProof = { pickProof.launch(arrayOf("image/*", "application/pdf")) },
                onCalendar = { addToCalendar(context, e) },
                onChat = onChat,
            )
        }

        PhotoTopBand(scrolled = scroll.value > 600)
        // Кнопка «назад» — капля стекла: пока под ней фото, она тёмная, ниже — светлая
        val overPhoto = scroll.value <= 600
        CompositionLocalProvider(LocalGlass provides remember(page, overPhoto) { GlassBackdrop(page, dark = overPhoto) }) {
            CircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", onBack, Modifier.statusBarsPadding().padding(12.dp))
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 120.dp))
    }

    showQr?.let { url ->
        AlertDialog(
            onDismissRequest = { showQr = null },
            confirmButton = { TextButton(onClick = { showQr = null }) { Text("Закрыть", color = Brand.OrangeInk) } },
            title = { Text("Реквизиты для оплаты") },
            containerColor = Brand.Card,
            text = {
                Column {
                    // QR читается только на белом
                    AsyncImage(url, null, modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color.White))
                    Spacer(Modifier.height(12.dp))
                    Text("Оплатите по QR-коду или реквизитам, затем пришлите чек.")
                }
            },
        )
    }
    result?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { result = null },
            confirmButton = { TextButton(onClick = { result = null }) { Text("Понятно", color = Brand.OrangeInk) } },
            title = { Text(title) },
            text = { Text(message) },
            containerColor = Brand.Card,
        )
    }
}

@Composable
private fun StatusLine(e: EventDetail) {
    when (e.action) {
        "registered" -> Badge("Вы записаны", Brand.Green)
        "awaiting_payment" -> Badge(if (e.hasProof) "Чек отправлен — менеджер проверит оплату" else "Заявка ждёт оплаты и чека", Brand.Amber)
        "no_seats" -> Badge("Мест нет", Brand.Red)
        "closed" -> Badge("Запись закрыта", Brand.Text2)
    }
}

/** Панель действий внизу: главное — оранжевой капсулой, остальное — светлой и стеклянной */
@Composable
private fun Actions(
    e: EventDetail, busy: Boolean, modifier: Modifier, guest: Boolean, onLogin: () -> Unit,
    onRegister: () -> Unit, onRegisterAndPay: () -> Unit, onPay: () -> Unit, onQr: () -> Unit,
    onProof: () -> Unit, onCalendar: () -> Unit, onChat: () -> Unit,
) {
    if (e.action == "closed") return
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.22f to Brand.Bg))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val wide = Modifier.fillMaxWidth()
        // Гость видит, что запись открыта, но записаться можно только после входа
        if (guest && e.action in setOf("register", "register_and_pay")) {
            PillButton("Войти и записаться", onLogin, wide)
            Text("Запись — для резидентов клуба. Вход по номеру телефона.", style = MaterialTheme.typography.bodySmall, color = Brand.Text3,
                modifier = Modifier.padding(horizontal = 8.dp))
            return@Column
        }
        when (e.action) {
            "register" -> PillButton(if (e.isFree) "Записаться бесплатно" else "Записаться", onRegister, wide, loading = busy)
            "register_and_pay" -> {
                if (e.paymentLink != null) PillButton("Записаться и оплатить", onRegisterAndPay, wide, loading = busy)
                else PillButton("Записаться", onRegister, wide, loading = busy)
                if (e.paymentImageUrl != null) PillButton("Реквизиты для оплаты", onQr, wide, style = PillStyle.Glass, icon = Icons.Rounded.QrCode2)
            }
            "awaiting_payment" -> {
                if (e.paymentLink != null) PillButton("Оплатить", onPay, wide, loading = busy)
                PillButton(if (e.hasProof) "Отправить другой чек" else "Отправить чек", onProof, wide,
                    style = if (e.paymentLink != null) PillStyle.Glass else PillStyle.Light, icon = Icons.Rounded.Receipt, loading = busy && e.paymentLink == null)
                if (e.paymentImageUrl != null) PillButton("Реквизиты для оплаты", onQr, wide, style = PillStyle.Glass, icon = Icons.Rounded.QrCode2)
            }
            "registered" -> PillButton("Добавить в календарь", onCalendar, wide, style = PillStyle.Light, icon = Icons.Rounded.EventAvailable)
            "no_seats" -> PillButton("Написать менеджеру", onChat, wide, style = PillStyle.Light, icon = Icons.Rounded.SupportAgent)
        }
    }
}
