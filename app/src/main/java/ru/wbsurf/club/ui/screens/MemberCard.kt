package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.theme.ScaleTextWith
import androidx.compose.foundation.layout.BoxWithConstraints
import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import ru.wbsurf.club.data.Card
import ru.wbsurf.club.ui.Wordmark
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle
import kotlin.math.abs
import kotlin.random.Random

/*
 * Карта участника в духе Arc Member Card: живой градиент цвета статуса,
 * зерно, блик, который бежит по карте, когда её наклоняешь (пальцем или
 * телефоном), и оборот с QR — карта переворачивается по касанию.
 */

/** Переворот карты, если экран хочет управлять им снаружи (кнопка «Показать QR») */
@Stable
class CardFlip { var flipped by mutableStateOf(false) }

internal class Mesh(val base: Color, val blobs: List<Pair<Offset, Color>>, val ink: Color, val accent: Color, val rainbow: Boolean = false)

internal fun meshOf(tier: String): Mesh = when (tier) {
    // Год и больше в клубе — тёплое золото с перламутром
    "veteran" -> Mesh(
        Color(0xFFC08A35),
        listOf(Offset(0.1f, 0.05f) to Color(0xFFFFE6A8), Offset(0.95f, 1f) to Color(0xFF6E4313), Offset(0.7f, 0.25f) to Color(0xFFF0C46A)),
        Color(0xFF2A1A06), Color(0xFFFFF3D6), rainbow = true,
    )
    // Команда клуба — графит с оранжевым свечением
    "staff" -> Mesh(
        Color(0xFF1C1C1C),
        listOf(Offset(1f, 1f) to Brand.Orange.copy(alpha = 0.85f), Offset(0.05f, 0f) to Color(0xFF3C3C3C), Offset(0.55f, 0.7f) to Color(0xFF7A2E0A)),
        Color.White, Brand.Orange,
    )
    // Членство не активно — серый металл
    "member" -> Mesh(
        Color(0xFF585858),
        listOf(Offset(0.1f, 0f) to Color(0xFF8E8E8E), Offset(1f, 1f) to Color(0xFF262626)),
        Color.White, Color(0xFFDADADA),
    )
    // Резидент — фирменный оранжевый
    else -> Mesh(
        Brand.Orange,
        listOf(Offset(0.08f, 0.02f) to Color(0xFFFFB067), Offset(1f, 1f) to Color(0xFF9E2D04), Offset(0.62f, 0.38f) to Color(0xFFFF7A33)),
        Color.White, Color.White,
    )
}

/** Шум для «бумажной» фактуры — один на всё приложение */
internal var grainCache: ImageBitmap? = null
internal fun grain(): ImageBitmap = grainCache ?: run {
    val n = 160
    val rnd = Random(7)
    val px = IntArray(n * n) {
        val v = rnd.nextInt(256)
        val a = rnd.nextInt(28)
        (a shl 24) or (v shl 16) or (v shl 8) or v
    }
    Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap().also { grainCache = it }
}

/** Наклон телефона: отклонение от того, как его обычно держат, сглаженное */
@Composable
internal fun rememberDeviceTilt(): State<Offset> {
    val context = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var bx = Float.NaN; var by = 0f; var sx = 0f; var sy = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val x = e.values[0]; val y = e.values[1]
                if (bx.isNaN()) { bx = x; by = y; sx = x; sy = y }
                sx += (x - sx) * 0.18f; sy += (y - sy) * 0.18f
                // Опорное положение медленно подстраивается: держишь ровно — карта успокаивается
                bx += (sx - bx) * 0.012f; by += (sy - by) * 0.012f
                tilt.value = Offset(sx - bx, sy - by)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        if (sm != null && sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(listener) }
    }
    return tilt
}

internal const val MaxTilt = 11f

@Composable
fun BusinessCard(card: Card, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, flip: CardFlip? = null) {
    val mesh = remember(card.tier) { meshOf(card.tier) }
    val ownFlip = remember { CardFlip() }
    val flipState = flip ?: ownFlip
    val canFlip = onClick == null
    val shape = RoundedCornerShape(24.dp)

    // Касание: карта «проминается» к пальцу и пружинит обратно
    var size by remember { mutableStateOf(IntSize.Zero) }
    var touch by remember { mutableStateOf<Offset?>(null) }
    val tx = touch?.let { ((it.x / size.width.coerceAtLeast(1)) - 0.5f) * 2f * MaxTilt } ?: 0f
    val ty = touch?.let { -((it.y / size.height.coerceAtLeast(1)) - 0.5f) * 2f * MaxTilt } ?: 0f
    val bouncy = spring<Float>(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow)
    val touchY by animateFloatAsState(tx.coerceIn(-MaxTilt, MaxTilt), bouncy, label = "ty")
    val touchX by animateFloatAsState(ty.coerceIn(-MaxTilt, MaxTilt), bouncy, label = "tx")
    val press by animateFloatAsState(if (touch != null) 0.975f else 1f, spring(0.5f, Spring.StiffnessMediumLow), label = "press")
    val turn by animateFloatAsState(if (flipState.flipped) 180f else 0f, spring(dampingRatio = 0.72f, stiffness = 140f), label = "flip")
    val device = rememberDeviceTilt()

    // Итоговый наклон читаем только при отрисовке: датчик не пересобирает экран
    fun rotY() = (touchY + (-device.value.x * 3.2f).coerceIn(-MaxTilt, MaxTilt))
    fun rotX() = (touchX + (device.value.y * 3.2f).coerceIn(-MaxTilt, MaxTilt))

    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .onSizeChanged { size = it }
            .graphicsLayer {
                cameraDistance = 16f * density
                rotationY = rotY() + turn
                rotationX = rotX()
                scaleX = press; scaleY = press
            }
            .shadow(22.dp, shape, ambientColor = mesh.base, spotColor = mesh.base.copy(alpha = 0.9f))
            .clip(shape)
            .pointerInput(canFlip, onClick) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touch = down.position
                    var moved = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) break
                        if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                        // Список начал прокрутку — отпускаем карту
                        if (c.isConsumed) { moved = true; break }
                        touch = c.position
                    }
                    touch = null
                    if (!moved) {
                        if (canFlip) flipState.flipped = !flipState.flipped else onClick?.invoke()
                    }
                }
            },
    ) {
        val showBack = (turn % 360f).let { it > 90f && it < 270f }
        if (!showBack) CardFront(card, mesh, { rotY() }, { rotX() })
        else Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) { CardBack(card, mesh) }
    }
}

/** Живой градиент, зерно, блик и тонкая грань — общее для обеих сторон */
@Composable
internal fun CardSurface(mesh: Mesh, rotY: () -> Float, rotX: () -> Float, reference: Float = 360f, content: @Composable () -> Unit) {
    val grainBrush = remember { ShaderBrush(ImageShader(grain(), TileMode.Repeated, TileMode.Repeated)) }
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                val w = size.width; val h = size.height
                val px = rotY() / MaxTilt; val py = rotX() / MaxTilt
                drawRect(mesh.base)
                // Пятна цвета чуть плывут при наклоне — глубина без 3D
                mesh.blobs.forEachIndexed { i, (pos, color) ->
                    val k = if (i % 2 == 0) 1f else -0.7f
                    val c = Offset(w * pos.x + px * w * 0.06f * k, h * pos.y - py * h * 0.08f * k)
                    drawRect(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), c, w * 0.62f))
                }
                drawRect(grainBrush)
                drawContent()
                // Блик: диагональная полоса света, бежит за наклоном
                val cx = w * (0.5f + px * 0.75f)
                drawRect(
                    Brush.linearGradient(
                        0f to Color.Transparent,
                        0.42f to Color.Transparent,
                        0.5f to Color.White.copy(alpha = 0.10f + abs(px) * 0.16f),
                        0.58f to Color.Transparent,
                        1f to Color.Transparent,
                        start = Offset(cx - w * 0.55f, -h * 0.2f + py * h * 0.3f),
                        end = Offset(cx + w * 0.55f, h * 1.2f + py * h * 0.3f),
                    ),
                )
                // Перламутр у ветеранов: радуга проступает под углом
                if (mesh.rainbow) {
                    val shift = w * (px * 0.5f)
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color(0x00FF7AD9), Color(0x33FF7AD9), Color(0x337AE1FF), Color(0x337CFFB2), Color(0x33FFE27A), Color(0x00FFE27A)),
                            start = Offset(-w * 0.3f + shift, 0f), end = Offset(w * 1.3f + shift, h),
                        ),
                        alpha = 0.35f + abs(px) * 0.65f,
                    )
                }
                // Свет сверху и тень снизу — карта «толстая»
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.14f))))
            }
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.22f))),
                RoundedCornerShape(24.dp),
            ),
    ) {
        // Надписи на карте растут вместе с картой, а не с настройкой шрифта
        BoxWithConstraints(Modifier.fillMaxSize()) { ScaleTextWith(maxWidth.value, reference) { content() } }
    }
}

@Composable
private fun CardFront(card: Card, mesh: Mesh, rotY: () -> Float, rotX: () -> Float) {
    CardSurface(mesh, rotY, rotX) {
        Box(Modifier.fillMaxSize()) {
            // Монограмма — тиснение на правом краю, сдвигается при наклоне
            Text(
                "К", style = displayStyle(300, FontWeight.Bold), color = mesh.ink.copy(alpha = 0.07f),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)
                    .graphicsLayer { translationX = -rotY() * 1.4f; translationY = rotX() * 1.2f },
            )
            Column(Modifier.fillMaxSize().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wordmark(Modifier.weight(1f), size = 16, color = mesh.ink)
                    Text(
                        card.tierLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.12.em),
                        color = mesh.ink,
                        modifier = Modifier.clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            card.fullName, style = displayStyle(30, FontWeight.Bold), color = mesh.ink,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        if (card.work.isNotBlank()) {
                            Text(card.work, style = MaterialTheme.typography.bodyMedium, color = mesh.ink.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.clip(CircleShape).border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)) { Avatar(card, 54) }
                }
                Spacer(Modifier.height(12.dp))
                // Нижняя строка — как номер на карте: мелкий капслок через точку
                val since = card.memberSince.takeIf { it > 0 }?.let { "В клубе с $it" }
                val line = listOfNotNull(since, card.city.takeIf { it.isNotBlank() }).joinToString("  ·  ")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (card.statusLabel.isNotBlank()) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (card.tier == "member") Color(0xFFBDBDBD) else Color(0xFF5BE38A)))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        line.ifBlank { card.statusLabel }.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.14.em),
                        color = mesh.ink.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Оборот: QR визитки на белой «наклейке», а если кода нет — о себе */
@Composable
private fun CardBack(card: Card, mesh: Mesh) {
    CardSurface(mesh, { 0f }, { 0f }) {
        Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (card.shareUrl.isNotBlank()) {
                val qr = remember(card.shareUrl) { qrBitmap(card.shareUrl, 540).asImageBitmap() }
                Box(
                    Modifier.fillMaxHeight().aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(10.dp),
                ) { Image(qr, "QR-код визитки", Modifier.fillMaxSize()) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Wordmark(size = 14, color = mesh.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(card.fullName, style = displayStyle(20, FontWeight.Bold), color = mesh.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (card.isMe) "Покажите код — вас добавят в знакомые" else "Код визитки",
                        style = MaterialTheme.typography.bodySmall, color = mesh.ink.copy(alpha = 0.78f),
                    )
                }
            } else {
                Column(Modifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Wordmark(size = 14, color = mesh.ink)
                    val about = listOf(card.about, card.canHelp, card.lookingFor).firstOrNull { it.isNotBlank() }
                    Text(
                        about ?: "Познакомиться можно через менеджера клуба",
                        style = MaterialTheme.typography.bodyMedium, color = mesh.ink.copy(alpha = 0.9f),
                        maxLines = 5, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Подсказка под картой: что она умеет */
@Composable
fun CardHint(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodySmall, color = Brand.Text3,
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}
