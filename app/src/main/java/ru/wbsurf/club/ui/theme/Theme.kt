package ru.wbsurf.club.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ru.wbsurf.club.R

/*
 * Бренд — с логотипа «К | КЛУБ»: приглушённый оранжевый #EE8A5B (мягче
 * логотипного #EA5F1C — не режет глаз на светлом фоне), белый и почти чёрный,
 * широкий гротеск Montserrat. Интерфейс светлый: тёплый белый фон, белые
 * карточки, оранжевые акценты. Тёмными остаются фото под затемнением
 * и визитка — там тёмное работает на бренд, а не прячет содержимое.
 *
 * Поверх — устройство iOS: крупные заголовки, сгруппированные списки,
 * плавающая панель вкладок. От Android — системная кнопка «назад»,
 * рипл на нажатиях, edge-to-edge, pull-to-refresh.
 */
object Brand {
    val Orange = Color(0xFFEE8A5B)
    val OrangeDeep = Color(0xFFDB7346)
    /** Оранжевый для надписей и мелких значков на светлом: тот же тон, но читается */
    val OrangeInk = Color(0xFFCC6534)
    /** Светлый оранжевый — подложки и мягкое свечение на светлом фоне */
    val Ember = Color(0xFFFCE1D1)
    /** Почти чёрный — текст, тёмные кнопки, визитка */
    val Ink = Color(0xFF141414)
    /** Фон экранов — тёплый белый, чтобы белые карточки читались */
    val Bg = Color(0xFFF5F5F7)

    /** Плашки: белые на тёплом фоне */
    val Card = Color(0xFFFFFFFF)
    /** Поля ввода, чипы, второстепенные кнопки */
    val CardHigh = Color(0xFFE9E5E0)
    /** Круглые кнопки поверх фото */
    val Glass = Color(0xF2FFFFFF)
    val Hairline = Color(0x1F141414)

    val Text = Ink
    val Text2 = Color(0xA6141414)
    val Text3 = Color(0x6B141414)

    val Green = Color(0xFF1F9D4D)
    val Amber = Color(0xFFD48806)
    val Red = Color(0xFFE0372B)

    /** Фирменная плашка: оранжевый с уходом в глубокий — белый текст читается */
    val glow = Brush.linearGradient(listOf(Orange, OrangeDeep))

    /** Фото обложки: сверху чуть темнее (под часами), внизу растворяется в фон экрана */
    val scrim = Brush.verticalGradient(0f to Color(0x66000000), 0.3f to Color.Transparent, 0.62f to Color.Transparent, 1f to Bg)

    /** Затемнение фото под белым текстом */
    val photoShade = Brush.verticalGradient(0f to Color(0x59000000), 0.3f to Color(0x26000000), 0.6f to Color(0x8C000000), 1f to Color(0xE6000000))
}

val Positive = Brand.Green
val Warning = Brand.Amber

/** Montserrat — шрифт логотипа: широкий геометрический гротеск с кириллицей */
val Display = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

/**
 * Заголовок: Montserrat плотно. Шрифт заметно шире прежнего узкого, поэтому
 * кегль ужат на четверть — вызовы displayStyle(…) по экранам остаются прежними
 */
fun displayStyle(size: Int, weight: FontWeight = FontWeight.Bold) = TextStyle(
    fontFamily = Display, fontWeight = weight, fontSize = (size * 0.76).sp,
    lineHeight = (size * 0.76 * 1.12).sp, letterSpacing = (-0.02).em,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Display, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val Scheme = lightColorScheme(
    primary = Brand.Orange,
    onPrimary = Color.White,
    primaryContainer = Brand.Ember,
    onPrimaryContainer = Brand.Orange,
    secondary = Brand.Ink,
    onSecondary = Color.White,
    secondaryContainer = Brand.CardHigh,
    onSecondaryContainer = Brand.Ink,
    tertiary = Brand.Orange,
    background = Brand.Bg,
    onBackground = Brand.Text,
    surface = Brand.Bg,
    onSurface = Brand.Text,
    surfaceVariant = Brand.CardHigh,
    onSurfaceVariant = Brand.Text2,
    surfaceContainerLowest = Brand.Card,
    surfaceContainerLow = Brand.Card,
    surfaceContainer = Brand.Card,
    surfaceContainerHigh = Brand.CardHigh,
    surfaceContainerHighest = Color(0xFFDDD8D2),
    outline = Brand.Text3,
    outlineVariant = Brand.Hairline,
    error = Brand.Red,
    onError = Color.White,
)

/** Размеры текста — по шкале iOS, чуть мельче: Montserrat крупнее на глаз */
private val Type = Typography(
    displayLarge = displayStyle(48),
    displayMedium = displayStyle(40),
    displaySmall = displayStyle(34),
    headlineLarge = displayStyle(30),
    headlineMedium = displayStyle(26),
    headlineSmall = displayStyle(24, FontWeight.Bold),
    titleLarge = body(19, 24, FontWeight.SemiBold),
    titleMedium = body(16, 21, FontWeight.SemiBold),
    titleSmall = body(14, 19, FontWeight.SemiBold),
    bodyLarge = body(16, 23),
    bodyMedium = body(14, 20),
    bodySmall = body(12, 17),
    labelLarge = body(14, 19, FontWeight.SemiBold),
    labelMedium = body(12, 17, FontWeight.Medium),
    labelSmall = body(11, 13, FontWeight.SemiBold).copy(letterSpacing = 0.08.em),
)

@Composable
fun ClubTheme(content: @Composable () -> Unit) {
    // Крупный шрифт в настройках телефона уважаем, но в разумных пределах: при
    // ×1.6–2 капсулы, вкладки и карточки рассыпаются. Плюс узкие экраны (меньше
    // ~390 dp) получают текст чуть мельче, широкие — как задумано
    val density = LocalDensity.current
    val width = LocalConfiguration.current.screenWidthDp
    val widthFactor = (width / 392f).coerceIn(0.88f, 1f)
    val fontScale = density.fontScale.coerceIn(0.85f, 1.3f) * widthFactor
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
    MaterialTheme(
        colorScheme = Scheme,
        typography = Type,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(32.dp),
        ),
        content = content,
    )
    }
}

/** Высота элемента с текстом: растёт вместе с крупным шрифтом, чтобы текст не обрезался */
@Composable
fun Dp.scaled(): Dp = this * LocalDensity.current.fontScale.coerceAtLeast(1f)

/**
 * Текст внутри «предмета» фиксированных пропорций (карта, плитка) — растёт
 * вместе с самим предметом, а не с настройкой шрифта: так надписи на карте
 * никогда не вылезут за её край. reference — ширина, под которую рисовали
 */
@Composable
fun ScaleTextWith(widthDp: Float, referenceDp: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, (widthDp / referenceDp).coerceIn(0.75f, 1.2f))) { content() }
}
