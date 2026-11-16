package ru.wbsurf.club.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.wbsurf.club.R
import ru.wbsurf.club.ui.theme.Brand

/*
 * Заставка приложения — как первый экран главной: фото клуба с медленным
 * отдалением, логотип «К | КЛУБ» и шутливые фразы, пока всё загружается.
 * Системная заставка (тёмная, с белой «К») сменяется ею без шва.
 */

private val splashPhotos = listOf(R.drawable.hero_1, R.drawable.hero_2, R.drawable.hero_3, R.drawable.hero_4, R.drawable.hero_5)

private val phrases = listOf(
    "Собираем резидентов в зале…",
    "Варим кофе для нетворкинга…",
    "Расставляем стулья…",
    "Сверяем расписание встреч…",
    "Готовим бизнес-завтрак…",
    "Ищем, с кем вас познакомить…",
    "Проверяем микрофон спикера…",
    "Раскладываем визитки…",
)

@Composable
fun SplashOverlay(onDone: () -> Unit) {
    val photo = remember { splashPhotos.random() }
    val lines = remember { phrases.shuffled().take(3) }
    var step by remember { mutableIntStateOf(0) }
    val zoom = remember { Animatable(1.16f) }
    val shown = remember { Animatable(0f) }
    val logo = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    // Под часами фото — значки системы светлые
    val bar = LocalStatusBar.current
    DisposableEffect(Unit) { bar.photoScreens++; onDispose { bar.photoScreens-- } }

    LaunchedEffect(Unit) {
        launch { zoom.animateTo(1f, tween(2_800, easing = LinearOutSlowInEasing)) }
        launch { shown.animateTo(1f, tween(600)) }
        launch { delay(150); logo.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 120f)) }
        launch { progress.animateTo(1f, tween(2_300, easing = FastOutSlowInEasing)) }
        repeat(lines.size - 1) { delay(820); step++ }
        delay(700)
        onDone()
    }

    Box(Modifier.fillMaxSize().background(Brand.Ink)) {
        Image(
            painterResource(photo), null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = shown.value; scaleX = zoom.value; scaleY = zoom.value },
        )
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(Brush.verticalGradient(0f to Color(0x80000000), 0.45f to Color(0x66000000), 1f to Color(0xF0000000)))
                // Тёплый фирменный отсвет из угла, как на сайте
                drawCircle(
                    Brush.radialGradient(listOf(Brand.Orange.copy(alpha = 0.35f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(size.width, 0f), radius = size.width),
                    radius = size.width, center = androidx.compose.ui.geometry.Offset(size.width, 0f),
                )
            }
        )

        Column(
            Modifier.align(Alignment.Center).graphicsLayer {
                alpha = logo.value.coerceIn(0f, 1f)
                translationY = (1f - logo.value) * 28.dp.toPx()
                val sc = 0.92f + 0.08f * logo.value
                scaleX = sc; scaleY = sc
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Wordmark(size = 44, color = Color.White)
            Spacer(Modifier.height(14.dp))
            Text(
                "БИЗНЕС-КЛУБ ПРЕДПРИНИМАТЕЛЕЙ КРАСНОДАРА",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.16.em),
                color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center,
            )
        }

        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                lines[step],
                transitionSpec = {
                    (slideInVertically(tween(380)) { it / 2 } + fadeIn(tween(380)))
                        .togetherWith(slideOutVertically(tween(300)) { -it / 2 } + fadeOut(tween(240)))
                },
                label = "phrase",
            ) { Text(it, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.88f)) }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.width(150.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxHeight().width(150.dp * progress.value).clip(CircleShape).background(Brand.Orange))
            }
        }
    }
}
