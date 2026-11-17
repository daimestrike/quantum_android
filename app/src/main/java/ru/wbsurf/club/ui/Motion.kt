package ru.wbsurf.club.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.wbsurf.club.ui.theme.Brand

// ─── Появление ───────────────────────────────────────────────────────────────

/**
 * Плавное появление: блок всплывает снизу и проявляется. index — место в
 * очереди каскада, чтобы карточки выходили одна за другой, а не разом.
 * Срабатывает один раз: вернулись к блоку прокруткой — он уже на месте.
 */
fun Modifier.reveal(index: Int = 0): Modifier = composed {
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    val lift = with(LocalDensity.current) { 24.dp.toPx() }
    LaunchedEffect(Unit) {
        if (shown) return@LaunchedEffect
        delay(index.coerceAtMost(8) * 60L)
        shown = true
        progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * lift
        val s = 0.97f + 0.03f * p
        scaleX = s; scaleY = s
    }
}

/**
 * Список, где каждый пункт выходит каскадом. Оборачивает пункты LazyColumn
 * и раздаёт им очередь появления по порядку.
 */
private class RevealScope(private val inner: LazyListScope) : LazyListScope {
    private var next = 0

    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        val index = next++
        inner.item(key, contentType) {
            val scope = this
            Column(Modifier.reveal(index)) { scope.content() }
        }
    }

    override fun items(
        count: Int,
        key: ((index: Int) -> Any)?,
        contentType: (index: Int) -> Any?,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    ) {
        val first = next
        next += count.coerceAtMost(8)
        inner.items(count, key, contentType) { i ->
            val scope = this
            // Пункты ниже экрана появляются без задержки — когда до них долистали
            Column(Modifier.reveal(if (i < 8) first + i else 0)) { scope.itemContent(i) }
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun stickyHeader(key: Any?, contentType: Any?, content: @Composable LazyItemScope.(Int) -> Unit) {
        inner.stickyHeader(key, contentType, content)
    }
}

/** Пункты списка выходят каскадом */
fun LazyListScope.cascade(body: LazyListScope.() -> Unit) = RevealScope(this).body()

/** Подпрыгнуть при появлении: значок «готово», пустой список */
fun Modifier.popIn(delayMs: Long = 200): Modifier = composed {
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer { scaleX = scale.value; scaleY = scale.value; alpha = ((scale.value - 0.4f) / 0.6f).coerceIn(0f, 1f) }
}

/** Мягкое покачивание, пока виден, — живая заглушка закрытого раздела */
fun Modifier.breathing(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "breath")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "breathP")
    graphicsLayer {
        translationY = (-4f + 6f * (1f - p)) * density
        rotationZ = -3f + 5f * (1f - p)
    }
}

// ─── Загрузка ────────────────────────────────────────────────────────────────

/** Блик, пробегающий по заготовкам, пока грузятся данные */
fun Modifier.shimmer(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "shimmerX")
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val band = size.width * 0.6f
            val start = x * size.width - band / 2
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.7f), Color.Transparent),
                    start = Offset(start, 0f), end = Offset(start + band, size.height * 0.2f),
                ),
                blendMode = BlendMode.SrcAtop,
            )
        }
}

/** Пока грузится — заготовки карточек с бликом */
@Composable
fun SkeletonCards(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().shimmer(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(168, 84, 84).forEach { h ->
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().height(h.dp).clip(RoundedCornerShape(24.dp)).background(Brand.Text.copy(alpha = 0.06f))
            )
        }
    }
}

// ─── Переходы в разделы ──────────────────────────────────────────────────────

/** Слой общих переходов и сцена текущего экрана: раздел раскрывается из карточки */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
private val zoomBounds = BoundsTransform { _, _ -> spring(dampingRatio = 0.9f, stiffness = 380f) }

/**
 * Карточка, из которой раскрывается экран. key — маршрут экрана
 * («event/<id>», «coffee»…), тот же, что у zoomTarget на экране.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.zoomSource(key: String, shape: Shape = RoundedCornerShape(24.dp)): Modifier = composed {
    val shared = LocalSharedScope.current
    val anim = LocalNavScope.current
    if (shared == null || anim == null) this
    else with(shared) {
        sharedBounds(
            rememberSharedContentState(key), anim,
            boundsTransform = zoomBounds,
            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(ContentScale.FillWidth),
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

/** Экран, который раскрывается из карточки и сворачивается в неё на «назад» */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.zoomTarget(key: String): Modifier = composed {
    val shared = LocalSharedScope.current
    val anim = LocalNavScope.current
    if (shared == null || anim == null) this
    else with(shared) {
        sharedBounds(
            rememberSharedContentState(key), anim,
            boundsTransform = zoomBounds,
            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(ContentScale.FillWidth),
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(24.dp)),
        )
    }
}

/** Экраны, открытые из карточки: на них переход — раскрытие, а не сдвиг вбок */
object ZoomNav {
    /** Маршрут, который сейчас откроется из карточки */
    var pending: String? = null
    /** Записи стека, открытые из карточки (id записи навигации) */
    val entries = mutableSetOf<String>()
}
