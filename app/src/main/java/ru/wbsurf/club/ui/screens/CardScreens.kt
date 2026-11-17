package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.zoomSource
import ru.wbsurf.club.ui.liquidGlass
import ru.wbsurf.club.ui.GlassTint
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.interaction.MutableInteractionSource
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.data.ApiException
import ru.wbsurf.club.data.Card
import ru.wbsurf.club.data.CardUpdate
import ru.wbsurf.club.data.CodeBody
import ru.wbsurf.club.data.absoluteUrl
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.ClubField
import ru.wbsurf.club.ui.EmptyState
import ru.wbsurf.club.ui.GroupRow
import ru.wbsurf.club.ui.InsetGroup
import ru.wbsurf.club.ui.Load
import ru.wbsurf.club.ui.LocalAuth
import ru.wbsurf.club.ui.Page
import ru.wbsurf.club.ui.Panel
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.Wordmark
import ru.wbsurf.club.ui.loaded
import ru.wbsurf.club.ui.openUrl
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle

// ─── Оформление визитки ──────────────────────────────────────────────────────

/** Визитка зависит от статуса в клубе — сервер присылает tier */
private fun tierBrush(tier: String): Brush = when (tier) {
    // Год и больше в клубе — бронза с золотом
    "veteran" -> Brush.linearGradient(listOf(Color(0xFFD9A55B), Color(0xFF7A4E1C), Color(0xFF241505), Brand.Ink))
    // Команда клуба — чёрная, с оранжевой гранью
    "staff" -> Brush.linearGradient(listOf(Color(0xFF2A2A2A), Brand.Ink))
    // Членство не активно — графит
    "member" -> Brush.linearGradient(listOf(Color(0xFF3A3A3A), Color(0xFF1A1A1A), Brand.Ink))
    else -> Brush.linearGradient(listOf(Brand.Orange, Brand.OrangeDeep, Color(0xFF3A1606)))
}

private fun tierAccent(tier: String): Color = when (tier) {
    "veteran" -> Color(0xFFB07A26)
    "member" -> Brand.Text2
    else -> Brand.Orange
}

/** Фото или первая буква имени — в круге */
@Composable
fun Avatar(card: Card, size: Int, modifier: Modifier = Modifier) {
    val url = absoluteUrl(card.avatarUrl)
    Box(
        modifier.size(size.dp).clip(CircleShape).background(Color(0x40000000)).border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Text(card.firstName.take(1).uppercase(), style = displayStyle(size * 2 / 5), color = Color.White)
    }
}

// ─── QR, «поделиться», сканер ────────────────────────────────────────────────

/** QR-код картинкой: чёрный по белому, с запасом на ошибки при плохом свете */
fun qrBitmap(text: String, size: Int = 720): Bitmap {
    val matrix = QRCodeWriter().encode(
        text, BarcodeFormat.QR_CODE, size, size,
        mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
    )
    val pixels = IntArray(size * size) { i -> if (matrix[i % size, i / size]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

/** Код визитки из того, что прочитал сканер или пришло ссылкой */
fun parseCardCode(raw: String): String? {
    val text = raw.trim()
    Regex("(?:/c/|quantum://card/)([a-z0-9]{6,32})", RegexOption.IGNORE_CASE).find(text)?.let { return it.groupValues[1].lowercase() }
    return if (Regex("^[a-z0-9]{8,32}$", RegexOption.IGNORE_CASE).matches(text)) text.lowercase() else null
}

fun shareCard(context: Context, card: Card) {
    val text = buildString {
        append(card.fullName)
        if (card.work.isNotBlank()) append(" — ").append(card.work)
        append("\nВизитка в бизнес-клубе «Квантум»: ").append(card.shareUrl)
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Поделиться визиткой"))
}

/** Сканер QR визиток. Камеру и разрешение на неё берёт на себя библиотека */
@Composable
fun rememberCardScanner(onCode: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents ?: return@rememberLauncherForActivityResult
        val code = parseCardCode(raw)
        if (code != null) onCode(code)
        else Toast.makeText(context, "Это не визитка клуба «Квантум»", Toast.LENGTH_SHORT).show()
    }
    return {
        launcher.launch(
            ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Наведите камеру на QR-код визитки")
                .setBeepEnabled(false)
                .setOrientationLocked(false)
        )
    }
}

// ─── Моя визитка ─────────────────────────────────────────────────────────────

@Composable
fun MyCardScreen(container: AppContainer, onBack: () -> Unit, onEdit: () -> Unit, onScanned: (String) -> Unit) {
    val loader = rememberLoad { container.api.myCard() }
    val context = LocalContext.current
    val scan = rememberCardScanner(onScanned)
    Page("Моя визитка", onBack = onBack, accent = true) {
        loaded(loader) { card ->
            item {
                val flip = remember { CardFlip() }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BusinessCard(card, flip = flip)
                    CardHint("Наклоните телефон или коснитесь карты — на обороте QR")
                    PillButton(
                        if (flip.flipped) "Показать карту" else "Показать QR", { flip.flipped = !flip.flipped },
                        Modifier.fillMaxWidth(), style = PillStyle.Glass, icon = Icons.Rounded.QrCode2,
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Поделиться", { shareCard(context, card) }, Modifier.weight(1f), style = PillStyle.Light, icon = Icons.Rounded.Share)
                    PillButton("Сканировать", scan, Modifier.weight(1f), style = PillStyle.Glass, icon = Icons.Rounded.QrCodeScanner)
                }
            }
            item { PillButton("Изменить визитку", onEdit, Modifier.fillMaxWidth(), style = PillStyle.Glass, icon = Icons.Rounded.Edit) }
            if (card.about.isBlank() && card.canHelp.isBlank() && card.lookingFor.isBlank()) item {
                Text(
                    "Расскажите о себе и о том, кого ищете: визитка станет полезнее, а Квантум Кофе подберёт пару точнее.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.Text3, modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

// ─── Чужая визитка ───────────────────────────────────────────────────────────

/**
 * Визитка по коду. add = true — пришли со сканера или по ссылке: человек
 * показал свой код, значит знакомство состоялось, добавляем сразу.
 */
@Composable
fun CardScreen(container: AppContainer, code: String, add: Boolean, onBack: () -> Unit, onEditMine: () -> Unit) {
    val auth = LocalAuth.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var justAdded by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    val loader = rememberLoad(code to auth.loggedIn) {
        if (add && auth.loggedIn) {
            try { container.api.addContact(CodeBody(code)).also { justAdded = true } }
            catch (e: retrofit2.HttpException) { if (e.code() == 400) container.api.card(code) else throw e }
        } else container.api.card(code)
    }
    val title = (loader.state as? Load.Ready<Card>)?.data?.let { if (it.isMe) "Моя визитка" else "Визитка" } ?: "Визитка"

    Page(title, onBack = onBack) {
        loaded(loader) { card ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BusinessCard(card)
                    if (card.shareUrl.isNotBlank()) CardHint("Коснитесь карты — на обороте QR")
                }
            }
            if (justAdded && !card.isMe) item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Green.copy(alpha = 0.14f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Brand.Green)
                    Spacer(Modifier.width(10.dp))
                    Text("Вы теперь знакомы — визитка сохранена у вас обоих", style = MaterialTheme.typography.bodyMedium, color = Brand.Text)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        card.isMe -> PillButton("Изменить визитку", onEditMine, Modifier.fillMaxWidth(), style = PillStyle.Glass, icon = Icons.Rounded.Edit)
                        !card.isContact -> PillButton(
                            if (auth.loggedIn) "Добавить в знакомые" else "Войти, чтобы добавить",
                            {
                                if (!auth.loggedIn) auth.askLogin()
                                else {
                                    busy = true
                                    scope.launch {
                                        apiCall { container.api.addContact(CodeBody(card.code)) }
                                            .onSuccess { loader.set(it); justAdded = true }
                                            .onFailure { Toast.makeText(context, it.toUserMessage(), Toast.LENGTH_SHORT).show() }
                                        busy = false
                                    }
                                }
                            },
                            Modifier.fillMaxWidth(), icon = Icons.Rounded.PersonAdd, loading = busy,
                        )
                    }
                    // Контакты открываются знакомым: телефон — если человек разрешил
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        card.phone?.takeIf { !card.isMe }?.let { phone ->
                            PillButton("Позвонить", { context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$phone"))) },
                                Modifier.weight(1f), style = PillStyle.Light, icon = Icons.Rounded.Call)
                        }
                        card.telegram?.takeIf { !card.isMe }?.let { tg ->
                            PillButton("Telegram", { openUrl(context, "https://t.me/$tg") }, Modifier.weight(1f), style = PillStyle.Glass, icon = Icons.AutoMirrored.Rounded.Send)
                        }
                    }
                }
            }
            item {
                val rows = buildList<@Composable () -> Unit> {
                    if (card.bizField.isNotBlank()) add { InfoRow("Сфера", card.bizField) }
                    if (card.bizDescription.isNotBlank()) add { InfoRow("О бизнесе", card.bizDescription) }
                    if (card.about.isNotBlank()) add { InfoRow("О себе", card.about) }
                    if (card.canHelp.isNotBlank()) add { InfoRow("Чем могу помочь", card.canHelp) }
                    if (card.lookingFor.isNotBlank()) add { InfoRow("Кого ищу", card.lookingFor) }
                    if (card.city.isNotBlank()) add { InfoRow("Город", card.city) }
                }
                if (rows.isNotEmpty()) InsetGroup(dividerInset = 16.dp, rows = rows)
                else if (!card.isMe) Text("Человек пока не рассказал о себе подробнее.", style = MaterialTheme.typography.bodyMedium, color = Brand.Text3, modifier = Modifier.padding(8.dp))
            }
            if (card.website.isNotBlank()) item {
                InsetGroup(rows = listOf { GroupRow(card.website.removePrefix("https://").removePrefix("http://"), Icons.Rounded.Language, onClick = { openUrl(context, card.website) }) })
            }
            if (card.isContact) item {
                TextButton(onClick = { confirmRemove = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Убрать из знакомых", color = Brand.Red)
                }
            }
            if (card.isContact && confirmRemove) item {
                AlertDialog(
                    onDismissRequest = { confirmRemove = false },
                    title = { Text("Убрать ${card.firstName} из знакомых?") },
                    text = { Text("Визитка пропадёт из вашего списка. У второго человека ваша визитка останется.") },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmRemove = false
                            scope.launch { apiCall { container.api.removeContact(card.userId) }.onSuccess { onBack() } }
                        }) { Text("Убрать", color = Brand.Red) }
                    },
                    dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Отмена", color = Brand.Text) } },
                    containerColor = Brand.Card,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.Text3)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = Brand.Text)
    }
}

// ─── Знакомства ──────────────────────────────────────────────────────────────

@Composable
fun ContactsScreen(container: AppContainer, onBack: () -> Unit, onOpen: (String) -> Unit, onMyCard: () -> Unit, onScanned: (String) -> Unit) {
    val loader = rememberLoad { container.api.contacts() }
    val scan = rememberCardScanner(onScanned)
    Page("Знакомства", onBack = onBack, refreshing = loader.refreshing, onRefresh = loader.reload) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Сканировать", scan, Modifier.weight(1f), style = PillStyle.Light, icon = Icons.Rounded.QrCodeScanner)
                PillButton("Мой QR", onMyCard, Modifier.weight(1f), style = PillStyle.Glass, icon = Icons.Rounded.QrCode2)
            }
        }
        loaded(loader) { data ->
            if (data.contacts.isEmpty()) item {
                EmptyState("Покажите свой QR на встрече клуба или отсканируйте чужой — визитки появятся здесь. Пары Квантум Кофе добавятся сами.", Icons.Rounded.People)
            }
            items(data.contacts, key = { it.userId }) { c ->
                Panel(Modifier.zoomSource("card/${c.code}"), onClick = { onOpen(c.code) }) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.clip(CircleShape).background(tierBrush(c.tier))) { Avatar(c, 52) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.fullName, style = MaterialTheme.typography.titleMedium, color = Brand.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(c.work.ifBlank { c.bizField.ifBlank { c.tierLabel } }, style = MaterialTheme.typography.bodySmall, color = Brand.Text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (c.contactSource == "coffee") {
                            Text("КОФЕ", style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Brand.Orange.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

// ─── Редактор профиля ────────────────────────────────────────────────────────

@Composable
fun EditProfileScreen(container: AppContainer, onBack: () -> Unit) {
    val loader = rememberLoad { container.api.myCard() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var confirmDeletePhoto by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Черновик — отдельно от загруженного: правки не теряются при обновлении фото
    var draft by remember { mutableStateOf<CardUpdate?>(null) }
    var showPhone by remember { mutableStateOf<Boolean?>(null) }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        uploading = true
        scope.launch {
            val part = filePart(context, uri)
            if (part == null) { error = "Не удалось прочитать фото"; uploading = false; return@launch }
            apiCall { container.api.uploadAvatar(part) }.onSuccess { loader.set(it) }.onFailure { error = it.toUserMessage() }
            uploading = false
        }
    }

    Page("Профиль", onBack = onBack, accent = true) {
        loaded(loader) { card ->
            val d = draft ?: CardUpdate(
                company = card.company, position = card.position, city = card.city, bizField = card.bizField,
                bizDescription = card.bizDescription, about = card.about, lookingFor = card.lookingFor,
                canHelp = card.canHelp, website = card.website,
            )
            val phoneOn = showPhone ?: card.showPhone ?: false

            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        Box(Modifier.clip(CircleShape).background(tierBrush(card.tier)).clickable { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Avatar(card, 84)
                        }
                        // Убрать фото — крестик на углу, как в iOS; перед удалением спрашиваем
                        if (card.avatarUrl != null && !uploading) {
                            val tap = remember { MutableInteractionSource() }
                            Box(
                                Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(30.dp)
                                    .liquidGlass(CircleShape, GlassTint.Clear, tap)
                                    .clickable(tap, null) { confirmDeletePhoto = true },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.Close, "Удалить фото", tint = Brand.Red, modifier = Modifier.size(18.dp)) }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(card.fullName, style = MaterialTheme.typography.titleLarge, color = Brand.Text)
                        Text(card.tierLabel, style = MaterialTheme.typography.bodySmall, color = tierAccent(card.tier))
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillButton(if (card.avatarUrl == null) "Добавить фото" else "Сменить фото",
                                { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                style = PillStyle.Glass, height = 38.dp, icon = Icons.Rounded.PhotoCamera, loading = uploading)
                        }
                    }
                }
            }
            if (confirmDeletePhoto) item {
                AlertDialog(
                    onDismissRequest = { confirmDeletePhoto = false },
                    title = { Text("Удалить фото?") },
                    text = { Text("На визитке снова будет первая буква имени. Новое фото можно добавить в любой момент.") },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmDeletePhoto = false
                            uploading = true
                            scope.launch {
                                apiCall { container.api.deleteAvatar() }.onSuccess { loader.set(it) }.onFailure { error = it.toUserMessage() }
                                uploading = false
                            }
                        }) { Text("Удалить", color = Brand.Red) }
                    },
                    dismissButton = { TextButton(onClick = { confirmDeletePhoto = false }) { Text("Отмена", color = Brand.Text) } },
                    containerColor = Brand.Card,
                )
            }
            item {
                Text("Имя и телефон меняет менеджер клуба — напишите ему в чат.", style = MaterialTheme.typography.bodySmall, color = Brand.Text3, modifier = Modifier.padding(horizontal = 8.dp))
            }
            item { Section("Работа") }
            item { Field("Компания", d.company.orEmpty(), "ООО «Ромашка»") { draft = d.copy(company = it) } }
            item { Field("Должность", d.position.orEmpty(), "Основатель") { draft = d.copy(position = it) } }
            item { Field("Город", d.city.orEmpty(), "Краснодар") { draft = d.copy(city = it) } }
            item { Field("Сайт", d.website.orEmpty(), "example.ru", keyboard = KeyboardType.Uri) { draft = d.copy(website = it) } }

            item { Section("Для знакомств", "Это видят другие резиденты на вашей визитке, и по этим ответам Квантум Кофе подбирает пару.") }
            item { Field("Сфера бизнеса", d.bizField.orEmpty(), "Девелопмент, общепит, IT…") { draft = d.copy(bizField = it) } }
            item { Field("О бизнесе", d.bizDescription.orEmpty(), "Чем занимается компания", multi = true) { draft = d.copy(bizDescription = it) } }
            item { Field("О себе", d.about.orEmpty(), "Опыт, увлечения, чем гордитесь", multi = true) { draft = d.copy(about = it) } }
            item { Field("Чем могу помочь", d.canHelp.orEmpty(), "Знакомства, экспертиза, ресурсы", multi = true) { draft = d.copy(canHelp = it) } }
            item { Field("Кого ищу", d.lookingFor.orEmpty(), "Партнёров, подрядчиков, клиентов", multi = true) { draft = d.copy(lookingFor = it) } }

            item {
                InsetGroup(
                    header = "Контакты",
                    footer = "Номер увидят только те, кто добавил вас в знакомые. Telegram — всегда только знакомые.",
                    rows = listOf {
                        GroupRow("Показывать телефон знакомым", Icons.Rounded.Call, trailing = {
                            Switch(
                                checked = phoneOn, onCheckedChange = { showPhone = it },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Brand.Orange, checkedThumbColor = Color.White,
                                    uncheckedTrackColor = Brand.CardHigh, uncheckedThumbColor = Brand.Text2, uncheckedBorderColor = Color.Transparent,
                                ),
                            )
                        })
                    },
                )
            }
            error?.let { item { Text(it, color = Brand.Red, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp)) } }
            item {
                PillButton("Сохранить", {
                    saving = true; error = null
                    scope.launch {
                        apiCall { container.api.updateCard(d.copy(showPhone = phoneOn)) }
                            .onSuccess { Toast.makeText(context, "Визитка обновлена", Toast.LENGTH_SHORT).show(); onBack() }
                            .onFailure { error = (it as? ApiException)?.message ?: it.toUserMessage() }
                        saving = false
                    }
                }, Modifier.fillMaxWidth().padding(top = 8.dp), loading = saving)
            }
        }
    }
}

@Composable
private fun Section(title: String, hint: String? = null) {
    Column(Modifier.padding(start = 8.dp, top = 12.dp)) {
        Text(title.uppercase(), style = MaterialTheme.typography.headlineSmall, color = Brand.Text)
        hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Brand.Text3, modifier = Modifier.padding(top = 4.dp, end = 8.dp)) }
    }
}

@Composable
private fun Field(label: String, value: String, placeholder: String, multi: Boolean = false, keyboard: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    Column {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.Text3, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
        ClubField(
            value, { onChange(it.take(if (multi) 1000 else 200)) }, placeholder, Modifier.fillMaxWidth(),
            singleLine = !multi, minLines = if (multi) 2 else 1, color = Brand.Card,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboard,
                capitalization = if (keyboard == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            ),
        )
    }
}
