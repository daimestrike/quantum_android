package ru.wbsurf.club.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import ru.wbsurf.club.ui.theme.Brand

/*
 * Фон приложения: светлый #F5F5F7 и крупные буквы «К» фирменного шрифта,
 * срезанные краями экрана, — как в айдентике клуба. Фон — подложка для
 * стеклянных карточек: сквозь них мягко проступают и преломляются буквы.
 */

/** Буквы «К» в координатах исходного макета 1295×2000: вертикальная мачта и «шеврон» */
private val PatternW = 1295f
private val PatternH = 2000f
private val Letters: List<List<Offset>> = listOf(
    listOf(Offset(0f, 0f), Offset(118f, 0f), Offset(118f, 648f), Offset(0f, 648f)),
    listOf(Offset(418f, 0f), Offset(546f, 0f), Offset(325f, 314f), Offset(554f, 648f), Offset(418f, 648f), Offset(202f, 314f)),
    listOf(Offset(540f, 1118f), Offset(701f, 1118f), Offset(701f, 2000f), Offset(540f, 2000f)),
    listOf(Offset(1110f, 1118f), Offset(1283f, 1118f), Offset(983f, 1545f), Offset(1295f, 2000f), Offset(1110f, 2000f), Offset(815f, 1545f)),
)

val LetterTint = Color(0xFFE3E3E8)

fun DrawScope.drawClubPattern(letter: Color = LetterTint) {
    drawRect(Brand.Bg)
    val k = size.width / PatternW
    val tile = PatternH * k
    val path = Path().apply {
        Letters.forEach { poly ->
            moveTo(poly[0].x * k, poly[0].y * k)
            poly.drop(1).forEach { lineTo(it.x * k, it.y * k) }
            close()
        }
    }
    var y = 0f
    while (y < size.height) {
        translate(top = y) { drawPath(path, letter) }
        y += tile
    }
}

/** Только фон, без стекла — для мест, где карточек нет */
@Composable
fun ClubBackground(modifier: Modifier = Modifier) = Canvas(modifier) { drawClubPattern() }

/**
 * Экран на фирменном фоне: фон записывается в подложку, и все карточки
 * внутри (Panel, InsetGroup, пузыри чата) становятся матовым стеклом над ним.
 */
@Composable
fun GlassScene(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val bg = rememberLayerBackdrop()
    Box(modifier) {
        ClubBackground(Modifier.fillMaxSize().layerBackdrop(bg))
        CompositionLocalProvider(LocalSurfaceGlass provides remember(bg) { GlassBackdrop(bg, dark = false) }) {
            content()
        }
    }
}
