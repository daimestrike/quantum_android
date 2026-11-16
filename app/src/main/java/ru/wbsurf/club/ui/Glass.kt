package ru.wbsurf.club.ui

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import ru.wbsurf.club.ui.theme.Brand

/*
 * Жидкое стекло (Liquid Glass): кнопки и панели поверх содержимого
 * преломляют и размывают то, что под ними, с бликом по грани.
 *
 * Настоящее стекло — там, где экран отдал «подложку» (LocalGlass): фото на
 * главной и в мероприятии, список под шапкой и под панелью вкладок.
 * Преломление — Android 13+, размытие — 12+; ниже и там, где подложки нет,
 * — стекло нарисованное: полупрозрачная заливка, светлая грань, блик сверху.
 */

/** Что лежит под стеклом: подложка и тёмная ли она (фото) — от этого цвет текста */
class GlassBackdrop(val backdrop: Backdrop, val dark: Boolean)

val LocalGlass = staticCompositionLocalOf<GlassBackdrop?> { null }

/** Фон экрана как подложка для крупных стеклянных поверхностей — карточек, списков, пузырей */
val LocalSurfaceGlass = staticCompositionLocalOf<GlassBackdrop?> { null }

enum class GlassTint { Clear, Orange, Ink }

private val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Цвет текста и иконок на стекле */
@Composable
fun glassContent(tint: GlassTint): Color = when (tint) {
    GlassTint.Clear -> if (LocalGlass.current?.dark == true) Color.White else Brand.Ink
    else -> Color.White
}

/**
 * Поверхность из стекла. interaction — чтобы стекло «вспыхивало» светом
 * в точке касания, как в iOS 26.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    tint: GlassTint = GlassTint.Clear,
    interaction: MutableInteractionSource? = null,
    elevated: Boolean = true,
    surface: Color? = null,
    glass: GlassBackdrop? = LocalGlass.current ?: LocalSurfaceGlass.current,
    /** Крупная поверхность: матовее, тень мягче, преломление у края скромнее */
    frosted: Boolean = false,
): Modifier {
    var pressAt by remember { mutableStateOf<Offset?>(null) }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(interaction) {
        interaction?.interactions?.collect {
            when (it) {
                is PressInteraction.Press -> { pressAt = it.pressPosition; pressed = true }
                is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
            }
        }
    }
    val glow by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 90 else 520), label = "glow")

    val surface = if (glass != null) {
        val fill = when (tint) {
            GlassTint.Clear -> if (glass.dark) Color.Black.copy(alpha = if (canBlur) 0.10f else 0.38f)
            else Color.White.copy(alpha = if (canBlur) 0.42f else 0.82f)
            GlassTint.Orange -> Brand.Orange.copy(alpha = if (canBlur) 0.80f else 0.95f)
            GlassTint.Ink -> Brand.Ink.copy(alpha = if (canBlur) 0.62f else 0.9f)
        }.let { surface ?: it }
        drawBackdrop(
            backdrop = glass.backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                if (frosted) {
                    // Буквы фона видны сквозь карточку и заметно изгибаются у краёв
                    blur(2.5.dp.toPx())
                    lens(20.dp.toPx(), 40.dp.toPx(), chromaticAberration = true)
                } else {
                    blur((if (tint == GlassTint.Clear) 5 else 3).dp.toPx())
                    lens(14.dp.toPx(), 28.dp.toPx(), chromaticAberration = true)
                }
            },
            highlight = { if (frosted) Highlight(width = 1.dp, alpha = 0.9f) else Highlight.Default },
            shadow = if (!elevated) null
            else if (frosted) ({ Shadow(radius = 16.dp, color = Color.Black.copy(alpha = 0.06f)) })
            else ({ Shadow(radius = 18.dp, color = Color.Black.copy(alpha = 0.14f)) }),
            onDrawSurface = { drawRect(fill) },
        ).clip(shape)
    } else {
        val fill = when (tint) {
            GlassTint.Clear -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.98f), Color(0xF2FBF9F7)))
            GlassTint.Orange -> Brush.verticalGradient(listOf(Color(0xFFF4A47C), Brand.Orange, Brand.OrangeDeep))
            GlassTint.Ink -> Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF1E1E1E), Brand.Ink))
        }
        val shadowColor = when (tint) {
            GlassTint.Orange -> Brand.Orange
            else -> Color.Black
        }
        (if (elevated) shadow(if (frosted) 2.dp else if (tint == GlassTint.Clear) 6.dp else 10.dp, shape, ambientColor = shadowColor.copy(alpha = 0.25f), spotColor = shadowColor.copy(alpha = 0.35f)) else this)
            .clip(shape)
            .then(if (surface != null) Modifier.background(surface) else Modifier.background(fill))
            .glassRim(shape, tint)
    }
    // Свет из точки касания
    return surface.drawWithCache {
        onDrawWithContent {
            drawContent()
            val at = pressAt
            if (glow > 0f && at != null) {
                val c = if (tint == GlassTint.Clear && glass?.dark != true) Color(0xFFFFE4D2) else Color.White
                drawRect(Brush.radialGradient(listOf(c.copy(alpha = 0.55f * glow), c.copy(alpha = 0f)), at, size.maxDimension * 0.75f))
            }
        }
    }
}

/** Нарисованная грань стекла: светлая сверху-слева, отблеск снизу-справа, блик в верхней половине */
private fun Modifier.glassRim(shape: Shape, tint: GlassTint): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val rim = when (tint) {
        GlassTint.Clear -> Brush.linearGradient(listOf(Color.White, Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.9f)), Offset.Zero, Offset(size.width, size.height))
        GlassTint.Orange -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.4f)), Offset.Zero, Offset(size.width, size.height))
        GlassTint.Ink -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.22f)), Offset.Zero, Offset(size.width, size.height))
    }
    val gloss = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (tint == GlassTint.Clear) 0f else 0.28f),
        0.5f to Color.Transparent,
        1f to Color.Black.copy(alpha = if (tint == GlassTint.Clear) 0.025f else 0.08f),
    )
    val hairline = Color.Black.copy(alpha = if (tint == GlassTint.Clear) 0.08f else 0f)
    onDrawWithContent {
        drawOutline(outline, gloss)
        drawContent()
        // Обводка рисуется по краю, половина уходит за обрезку — остаётся тонкая грань
        drawOutline(outline, rim, style = Stroke(2.4.dp.toPx()))
        if (hairline.alpha > 0f) drawOutline(outline, hairline, style = Stroke(1.dp.toPx()))
    }
}
