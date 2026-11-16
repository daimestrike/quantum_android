package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.theme.scaled
import ru.wbsurf.club.data.ApiException
import android.os.Build
import androidx.compose.ui.layout.layout
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ru.wbsurf.club.R
import ru.wbsurf.club.ui.PhotoTopBand
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import ru.wbsurf.club.ui.GlassBackdrop
import ru.wbsurf.club.ui.GlassTint
import ru.wbsurf.club.ui.LocalGlass
import ru.wbsurf.club.ui.liquidGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.BuildConfig
import ru.wbsurf.club.data.PhoneBody
import ru.wbsurf.club.data.VerifyBody
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.CircleButton
import ru.wbsurf.club.ui.ClubField
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.Wordmark
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle

/**
 * Вход: номер из карточки резидента → код от бота клуба в Telegram.
 * Тот же номер, по которому бот узнаёт человека кнопкой «Поделиться номером».
 * Открывается листом поверх приложения; onClose — вернуться туда, откуда пришли.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(container: AppContainer, onClose: () -> Unit, onJoin: (phone: String) -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var phone by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var step by rememberSaveable { mutableStateOf("phone") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var hint by rememberSaveable { mutableStateOf<String?>(null) }
    // Номера нет среди резидентов — предлагаем заявку с этим же номером
    var notMember by rememberSaveable { mutableStateOf(false) }
    var resendIn by rememberSaveable { mutableIntStateOf(0) }
    val codeFocus = remember { FocusRequester() }

    LaunchedEffect(resendIn) { if (resendIn > 0) { delay(1000); resendIn-- } }
    // Клавиатуру телефона закрываем и открываем заново уже цифровую — иначе
    // система оставляет прежнюю раскладку
    LaunchedEffect(step) {
        if (step == "code") { delay(150); runCatching { codeFocus.requestFocus() }; keyboard?.show() }
    }

    val phoneOk = phone.count(Char::isDigit) >= 10

    fun requestCode() {
        if (busy || !phoneOk) return
        busy = true; error = null; notMember = false
        scope.launch {
            apiCall { container.api.requestOtp(PhoneBody(phone)) }
                .onSuccess {
                    keyboard?.hide(); focus.clearFocus()
                    step = "code"; code = ""
                    resendIn = it.resendIn
                    hint = if (it.devCode != null) "Тестовый режим сервера: код ${it.devCode}"
                    else "Код отправил бот клуба в Telegram."
                }
                .onFailure { error = it.toUserMessage(); notMember = (it as? ApiException)?.code == "not_found" }
            busy = false
        }
    }

    fun verify() {
        if (busy || code.length != 6) return
        busy = true; error = null
        scope.launch {
            apiCall { container.api.verify(VerifyBody(phone, code, "${Build.MANUFACTURER} ${Build.MODEL}", BuildConfig.VERSION_NAME)) }
                .onSuccess {
                    // Клавиатура не должна переехать на главный экран
                    keyboard?.hide(); focus.clearFocus()
                    container.session.save(it)
                    onClose()
                }
                .onFailure { error = it.toUserMessage(); code = "" }
            busy = false
        }
    }

    // Фото клуба — подложка: стекло листа и кнопок преломляет кадр
    val photo = rememberLayerBackdrop()
    val imeOpen = WindowInsets.isImeVisible
    // С клавиатурой карта уменьшается целиком, а не перекладывается — надписи не переносятся
    val cardScale by animateFloatAsState(if (imeOpen) 0.68f else 1f, spring(dampingRatio = 0.8f, stiffness = 260f), label = "cardScale")

    Box(Modifier.fillMaxSize().background(Brand.Bg)) {
        PhotoBackground(Modifier.fillMaxSize().layerBackdrop(photo))
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(if (imeOpen) 10.dp else 18.dp))
            // Логотип клуба, как на сайте: «К | КЛУБ» с разрядкой
            Wordmark(size = if (imeOpen) 20 else 30, color = Color.White)
            AnimatedVisibility(!imeOpen, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Text(
                    "БИЗНЕС-КЛУБ ПРЕДПРИНИМАТЕЛЕЙ КРАСНОДАРА",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.16.em),
                    color = Color.White.copy(alpha = 0.78f), modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            // Карта резидента, как Arc Member Card: номер вписывается в неё по мере ввода
            LoginPass(
                phone, step, code,
                Modifier.fillMaxWidth(0.86f).layout { m, c ->
                    val p = m.measure(c)
                    val h = (p.height * cardScale).toInt()
                    layout(p.width, h) {
                        p.placeRelativeWithLayer(0, (h - p.height) / 2) { scaleX = cardScale; scaleY = cardScale }
                    }
                },
            )
            Spacer(Modifier.weight(1f))

            // Лист из стекла: шаги сменяют друг друга, лист плавно меняет высоту
            CompositionLocalProvider(LocalGlass provides remember(photo) { GlassBackdrop(photo, dark = false) }) {
                Column(
                    Modifier.fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(32.dp), GlassTint.Clear, surface = Color.White.copy(alpha = 0.88f))
                        .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 380f))
                        .padding(20.dp),
                ) {
                    StepBars(if (step == "phone") 0 else 1)
                    Spacer(Modifier.height(14.dp))
                    AnimatedContent(
                        step,
                        transitionSpec = {
                            val dir = if (targetState == "code") 1 else -1
                            (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 320f)) { it / 3 * dir } + fadeIn(tween(220)))
                                .togetherWith(slideOutHorizontally(tween(220)) { -it / 3 * dir } + fadeOut(tween(160)))
                        },
                        label = "step",
                    ) { st ->
                        Column {
                            if (st == "phone") {
                                Text("Добро пожаловать", style = displayStyle(30, FontWeight.Bold).copy(letterSpacing = (-0.02).em), color = Brand.Text)
                                Text("Войдите по номеру, который вы давали клубу.", style = MaterialTheme.typography.bodyMedium, color = Brand.Text2)
                                Spacer(Modifier.height(14.dp))
                                GlowField(
                                    value = phone, onValueChange = { phone = it.take(20) },
                                    placeholder = "+7 900 123-45-67",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                                    keyboardActions = KeyboardActions(onGo = { requestCode() }),
                                )
                                Spacer(Modifier.height(14.dp))
                                PillButton("Получить код", ::requestCode, Modifier.fillMaxWidth(), enabled = phoneOk, loading = busy, icon = Icons.AutoMirrored.Rounded.Send)
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextLink(if (notMember) "Оставить заявку с этим номером" else "Ещё не в клубе? Оставить заявку", onClick = { onJoin(phone) })
                                }
                            } else {
                                Text("Код из Telegram", style = displayStyle(30, FontWeight.Bold).copy(letterSpacing = (-0.02).em), color = Brand.Text)
                                Text(hint ?: "", style = MaterialTheme.typography.bodyMedium, color = Brand.Text2)
                                Spacer(Modifier.height(14.dp))
                                CodeCells(
                                    code = code,
                                    onChange = { v -> code = v.filter(Char::isDigit).take(6); if (code.length == 6) verify() },
                                    onDone = ::verify,
                                    modifier = Modifier.focusRequester(codeFocus),
                                )
                                Spacer(Modifier.height(14.dp))
                                PillButton("Войти", ::verify, Modifier.fillMaxWidth(), enabled = code.length == 6, loading = busy)
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    TextLink(if (resendIn > 0) "Повторно через $resendIn с" else "Прислать ещё раз", enabled = !busy && resendIn == 0, onClick = ::requestCode)
                                    TextLink("Другой номер", onClick = { step = "phone"; code = ""; error = null })
                                }
                            }
                        }
                    }
                    error?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = Brand.Red)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        CompositionLocalProvider(LocalGlass provides remember(photo) { GlassBackdrop(photo, dark = true) }) {
            CircleButton(Icons.Rounded.Close, "Закрыть", onClose, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp))
        }
        // Под часами фото — значки системы светлые
        PhotoTopBand(scrolled = false)
    }
}

// ─── Оформление в духе Arc ───────────────────────────────────────────────────

private val loginPhotos = listOf(R.drawable.hero_2, R.drawable.hero_1, R.drawable.hero_4, R.drawable.hero_3, R.drawable.hero_5)

/**
 * Фон — фото клуба сменяют друг друга с медленным приближением, тёплое
 * свечение бренда и зерно; к низу фото тает в светлый фон под листом.
 */
@Composable
private fun PhotoBackground(modifier: Modifier) {
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(6_000); index = (index + 1) % loginPhotos.size } }
    val grainBrush = remember { ShaderBrush(ImageShader(grain(), TileMode.Repeated, TileMode.Repeated)) }
    Box(modifier.background(Brand.Ink).clipToBounds()) {
        Crossfade(index, animationSpec = tween(1_400), label = "loginPhoto") { i ->
            val zoom = remember { Animatable(1.02f) }
            LaunchedEffect(Unit) { zoom.animateTo(1.12f, tween(8_000, easing = LinearEasing)) }
            Image(
                painterResource(loginPhotos[i]), null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value },
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            // Тень сверху под логотип, тёплый оранжевый отсвет, светлый низ под лист
            drawRect(Brush.verticalGradient(0f to Color(0x99000000), 0.22f to Color(0x40000000), 0.45f to Color(0x59000000), 0.62f to Color(0x33000000), 0.8f to Brand.Bg.copy(alpha = 0.9f), 1f to Brand.Bg))
            drawCircle(Brush.radialGradient(listOf(Brand.Orange.copy(alpha = 0.45f), Color.Transparent), Offset(w, h * 0.05f), w * 0.9f), w * 0.9f, Offset(w, h * 0.05f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB27A).copy(alpha = 0.28f), Color.Transparent), Offset(0f, h * 0.5f), w * 0.8f), w * 0.8f, Offset(0f, h * 0.5f))
            drawRect(grainBrush)
        }
    }
}

/** «+7 900 123-45-67» по мере ввода; недостающие цифры — точками */
private fun passPhone(raw: String): String {
    var d = raw.filter(Char::isDigit)
    if (d.length == 11 && (d[0] == '7' || d[0] == '8')) d = d.drop(1) else if (d.length > 10 && d[0] == '7') d = d.drop(1)
    if (d.length > 10) return "+" + raw.filter(Char::isDigit)
    val p = d.padEnd(10, '•')
    return "+7 ${p.substring(0, 3)} ${p.substring(3, 6)}-${p.substring(6, 8)}-${p.substring(8, 10)}"
}

/**
 * Карта резидента на экране входа — живая, как Arc Member Card: наклоняется
 * вслед за телефоном и чуть покачивается сама, по ней бежит блик. На лицевой
 * стороне вписывается номер, на шаге кода карта переворачивается.
 */
@Composable
private fun LoginPass(phone: String, step: String, code: String, modifier: Modifier) {
    val mesh = remember { meshOf("resident") }
    val device = rememberDeviceTilt()
    val t = rememberInfiniteTransition(label = "sway")
    val sway by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(4_200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sway")
    val turn by animateFloatAsState(if (step == "code") 180f else 0f, spring(dampingRatio = 0.68f, stiffness = 130f), label = "turn")
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 160f)) }
    fun rotY() = sway * 7f + (-device.value.x * 3.2f).coerceIn(-MaxTilt, MaxTilt)
    fun rotX() = -sway * 2.5f + (device.value.y * 3.2f).coerceIn(-MaxTilt, MaxTilt)
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier
            .aspectRatio(1.586f)
            .graphicsLayer {
                cameraDistance = 16f * density
                rotationY = rotY() + turn
                rotationX = rotX() + (1f - enter.value) * 40f
                translationY = (1f - enter.value) * 120.dp.toPx()
                alpha = enter.value.coerceIn(0f, 1f)
            }
            .shadow(28.dp, shape, ambientColor = mesh.base, spotColor = Color.Black)
            .clip(shape),
    ) {
        if (turn <= 90f) {
            CardSurface(mesh, { rotY() }, { rotX() }, reference = 303f) {
                Box(Modifier.fillMaxSize()) {
                    Text(
                        "К", style = displayStyle(300, FontWeight.Bold), color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).graphicsLayer { translationX = -rotY() * 1.4f },
                    )
                    Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Wordmark(Modifier.weight(1f), size = 14, color = Color.White)
                            PassChip("КАРТА РЕЗИДЕНТА")
                        }
                        Spacer(Modifier.weight(1f))
                        PassLabel("НОМЕР ТЕЛЕФОНА")
                        Text(
                            passPhone(phone), style = displayStyle(28, FontWeight.Bold).copy(letterSpacing = 0.02.em),
                            color = Color.White, maxLines = 1,
                        )
                        Spacer(Modifier.height(6.dp))
                        PassLabel("ВХОД ДЛЯ РЕЗИДЕНТОВ КЛУБА")
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                CardSurface(mesh, { -rotY() }, { rotX() }, reference = 303f) {
                    Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Wordmark(Modifier.weight(1f), size = 14, color = Color.White)
                            PassChip("TELEGRAM")
                        }
                        Spacer(Modifier.weight(1f))
                        PassLabel("КОД ИЗ БОТА КЛУБА")
                        Spacer(Modifier.height(8.dp))
                        // Шесть точек заполняются по мере ввода кода
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(6) { i ->
                                val on by animateFloatAsState(if (i < code.length) 1f else 0f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "dot")
                                Box(
                                    Modifier.size(16.dp).graphicsLayer { scaleX = 0.7f + on * 0.3f; scaleY = 0.7f + on * 0.3f }
                                        .clip(CircleShape).background(Color.White.copy(alpha = 0.3f + on * 0.7f)),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        PassLabel(passPhone(phone))
                    }
                }
            }
        }
    }
}

@Composable
private fun PassChip(text: String) {
    Text(
        text, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.12.em), color = Color.White,
        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
            .border(0.5.dp, Color.White.copy(alpha = 0.4f), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun PassLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.14.em), color = Color.White.copy(alpha = 0.75f), maxLines = 1)
}

/** Два штриха — где вы в процессе: номер, потом код */
@Composable
private fun StepBars(current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(2) { i ->
            val w by animateDpAsState(if (i == current) 28.dp else 12.dp, spring(dampingRatio = 0.6f, stiffness = 400f), label = "bar")
            val c by animateColorAsState(if (i <= current) Brand.Orange else Brand.Text.copy(alpha = 0.15f), label = "barC")
            Box(Modifier.width(w).height(5.dp).clip(CircleShape).background(c))
        }
        Spacer(Modifier.width(8.dp))
        Text("Шаг ${current + 1} из 2", style = MaterialTheme.typography.labelMedium, color = Brand.Text3)
    }
}

/**
 * Поле как строка Dia: белая капсула, а в фокусе вокруг неё бежит
 * тёплое свечение.
 */
@Composable
private fun GlowField(
    value: String, onValueChange: (String) -> Unit, placeholder: String,
    keyboardOptions: KeyboardOptions, keyboardActions: KeyboardActions,
) {
    var focused by remember { mutableStateOf(false) }
    val glow by animateFloatAsState(if (focused) 1f else 0f, tween(400), label = "glow")
    val t = rememberInfiniteTransition(label = "ring")
    val angle by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(3_200, easing = LinearEasing)), label = "angle")
    val shape = RoundedCornerShape(22.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        textStyle = MaterialTheme.typography.titleLarge.copy(color = Brand.Text),
        cursorBrush = SolidColor(Brand.Orange),
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(62.dp.scaled())
                    .drawBehind {
                        if (glow > 0f) {
                            val r = size.maxDimension
                            val c = Offset(size.width / 2, size.height / 2)
                            val d = Offset(cos(angle) * r / 2, sin(angle) * r / 2)
                            val ring = Brush.linearGradient(
                                listOf(Brand.Orange, Color(0xFFFF8FA3), Color(0xFFFFC46B), Brand.Orange), c - d, c + d,
                            )
                            val outline = shape.createOutline(size, layoutDirection, this)
                            // Мягкий ореол и чёткая цветная грань
                            drawOutline(outline, ring, alpha = 0.22f * glow, style = Stroke(10.dp.toPx()))
                            drawOutline(outline, ring, alpha = glow, style = Stroke(3.dp.toPx()))
                        }
                    }
                    .clip(shape)
                    .background(Color.White)
                    .border(1.dp, Brand.Hairline.copy(alpha = 0.1f * (1f - glow)), shape)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.titleLarge, color = Brand.Text3)
                inner()
            }
        },
    )
}

@Composable
private fun TextLink(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        text, style = MaterialTheme.typography.labelLarge,
        color = if (enabled) Brand.OrangeInk else Brand.Text3,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 6.dp, horizontal = 2.dp),
    )
}

/** Шесть ячеек под код; поле одно, ячейки — только отрисовка */
@Composable
private fun CodeCells(code: String, onChange: (String) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    BasicTextField(
        value = code,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = { inner ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(6) { i ->
                    val active = i == code.length
                    val filled = i < code.length
                    // Цифра «впрыгивает» в ячейку, текущая ячейка подсвечена
                    val pop by animateFloatAsState(if (filled) 1f else 0.6f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "pop")
                    val ring by animateColorAsState(if (active) Brand.Orange else Brand.Text.copy(alpha = 0.08f), label = "cell")
                    Box(
                        Modifier
                            .weight(1f)
                            .height(64.dp.scaled())
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(if (active) 2.dp else 1.dp, ring, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            code.getOrNull(i)?.toString() ?: "", style = displayStyle(32, FontWeight.SemiBold), color = Brand.Text,
                            modifier = Modifier.graphicsLayer { scaleX = pop; scaleY = pop },
                        )
                    }
                }
            }
            // Само поле невидимо, но должно быть в дереве — через него идёт ввод
            Box(Modifier.size(1.dp).alpha(0f)) { inner() }
        },
    )
}
