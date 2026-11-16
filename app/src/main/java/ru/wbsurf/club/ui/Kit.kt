package ru.wbsurf.club.ui

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import ru.wbsurf.club.ui.theme.scaled
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle

/** Сколько места снизу занимает плавающая панель вкладок — экраны отступают на него */
val LocalBottomBar = compositionLocalOf { 0.dp }

// ─── Фото клуба ──────────────────────────────────────────────────────────────

/**
 * Мероприятие без обложки: фирменная оранжевая плашка с крупной «К».
 * Чужие фото не подставляем — обложку команда добавляет в панели сама
 */
@Composable
fun NoCover(modifier: Modifier = Modifier) {
    Box(modifier.background(Brand.glow)) {
        Text(
            "К", style = displayStyle(320), color = Color.White.copy(alpha = 0.14f),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 20.dp, y = 40.dp),
        )
    }
}

// ─── Строка состояния ────────────────────────────────────────────────────────

/** Цвет значков под часами: тёмные на светлом фоне, светлые поверх фото */
@Composable
fun StatusBarIcons(darkIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
    }
}

/**
 * Сколько экранов сейчас держат фото под часами. Значки ставит один Root:
 * при переходах старый и новый экран живут одновременно, и если бы каждый
 * переключал значки сам, последним побеждал бы уходящий
 */
class StatusBarState { var photoScreens by androidx.compose.runtime.mutableIntStateOf(0) }
val LocalStatusBar = compositionLocalOf { StatusBarState() }

/**
 * Экран с фото наверху: пока фото под часами — значки светлые и без подложки,
 * после прокрутки — светлая полоса фона и тёмные значки
 */
@Composable
fun BoxScope.PhotoTopBand(scrolled: Boolean) {
    val bar = LocalStatusBar.current
    val photoUnder = !scrolled
    androidx.compose.runtime.DisposableEffect(photoUnder) {
        if (photoUnder) bar.photoScreens++
        onDispose { if (photoUnder) bar.photoScreens-- }
    }
    val a by animateFloatAsState(if (scrolled) 1f else 0f, label = "band")
    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).alpha(a).background(Brand.Bg))
}

// ─── Заголовки ───────────────────────────────────────────────────────────────

/** Логотип «К | КЛУБ»: Montserrat с разрядкой, буквы и черта одним цветом */
@Composable
fun Wordmark(modifier: Modifier = Modifier, size: Int = 28, color: Color = Brand.Orange) {
    val style = TextStyle(fontFamily = ru.wbsurf.club.ui.theme.Display, fontWeight = FontWeight.Medium, fontSize = (size * 0.8f).sp, letterSpacing = 0.14.em)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text("К", style = style, color = color)
        Box(Modifier.padding(horizontal = (size * 0.32f).dp).width(1.5.dp).height((size * 0.78f).dp).background(color))
        Text("КЛУБ", style = style, color = color)
    }
}

/**
 * Крупный заголовок экрана (large title из iOS), но шрифтом и капслоком сайта.
 * `accent` — первое слово оранжевым, как «КВАНТУМ» в заголовке сайта.
 */
@Composable
fun LargeTitle(text: String, modifier: Modifier = Modifier, accent: Boolean = false, style: TextStyle = MaterialTheme.typography.displaySmall) {
    val upper = text.uppercase()
    val annotated = buildAnnotatedString {
        val cut = upper.indexOf(' ')
        if (accent && cut > 0) {
            withStyle(SpanStyle(color = Brand.Orange)) { append(upper.substring(0, cut)) }
            append(upper.substring(cut))
        } else if (accent) {
            withStyle(SpanStyle(color = Brand.Orange)) { append(upper) }
        } else append(upper)
    }
    Text(annotated, style = style, color = Brand.Text, modifier = modifier)
}

/** Подзаголовок секции со ссылкой справа («Все →») */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = MaterialTheme.typography.headlineSmall, color = Brand.Text, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, style = MaterialTheme.typography.labelLarge, color = Brand.OrangeInk,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onAction).padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

// ─── Плашки и кнопки ─────────────────────────────────────────────────────────

/**
 * Карточка. На нажатие — и рипл (Android), и лёгкое сжатие (iOS):
 * поверхность отзывается так, как ждут пользователи обеих платформ.
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    color: Color = Brand.Card,
    brush: Brush? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "press")
    // Белая карточка на фирменном фоне — матовое стекло, сквозь которое видны буквы
    val surfaceGlass = LocalSurfaceGlass.current
    val glassy = brush == null && color == Brand.Card && surfaceGlass != null
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(
                if (glassy) Modifier.liquidGlass(shape, GlassTint.Clear, interaction, surface = Color.White.copy(alpha = 0.42f), glass = surfaceGlass, frosted = true)
                else Modifier.clip(shape).then(if (brush != null) Modifier.background(brush) else Modifier.background(color))
            )
            .then(if (onClick != null) Modifier.clickable(interaction, ripple(), onClick = onClick) else Modifier),
        content = content,
    )
}

enum class PillStyle { Primary, Light, Glass, Danger }

/** Кнопка-капсула. Главная — оранжевая с узким капслоком, как «ВСТУПИТЬ В КЛУБ» на сайте */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 54.dp,
) {
    val tint = when (style) {
        PillStyle.Primary -> GlassTint.Orange
        PillStyle.Light -> GlassTint.Ink
        else -> GlassTint.Clear
    }
    val fg = if (style == PillStyle.Danger) Brand.Red else glassContent(tint)
    val textStyle = if (style == PillStyle.Primary) displayStyle(19, FontWeight.Medium).copy(letterSpacing = 0.02.em)
    else MaterialTheme.typography.titleMedium
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Стекло под пальцем чуть набухает и пружинит обратно
    val scale by animateFloatAsState(if (pressed) 1.035f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "pill")
    Row(
        modifier
            .height(height.scaled())
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.4f)
            .liquidGlass(CircleShape, tint, interaction)
            .clickable(interaction, null, enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = fg, strokeWidth = 2.dp)
        } else {
            icon?.let { Icon(it, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
            // В узкой кнопке (две в ряд, крупный шрифт) надпись чуть уменьшается, а не обрезается
            BasicText(
                if (style == PillStyle.Primary) text.uppercase() else text,
                modifier = Modifier.weight(1f, fill = false),
                style = textStyle.copy(color = fg),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = textStyle.fontSize, stepSize = 0.5.sp),
            )
        }
    }
}

/** Круглая кнопка из стекла — на фото преломляет картинку под собой */
@Composable
fun CircleButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, light: Boolean = false, size: Dp = 44.dp) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 1.12f else 1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow), label = "circle")
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .liquidGlass(CircleShape, GlassTint.Clear, interaction, elevated = !light)
            .clickable(interaction, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = glassContent(GlassTint.Clear), modifier = Modifier.size(22.dp))
    }
}

/** Иконка в цветном квадратике — как в настройках iOS */
@Composable
fun IconTile(icon: ImageVector, tint: Color = Brand.Orange, size: Dp = 34.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.56f)) }
}

/** Статус-капсула с точкой. На фото — тёмная подложка, иначе цвет не читается */
@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier, onImage: Boolean = false) {
    Row(
        modifier
            .clip(CircleShape)
            .background(if (onImage) Color(0xB3000000) else color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = if (onImage) Color.White else color)
    }
}

/** Дата плиткой: число крупно, месяц оранжевым */
@Composable
fun DateBadge(iso: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xCC0A0A0A))
            .border(0.5.dp, Brand.Hairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(formatDayNumber(iso), style = displayStyle(24), color = Color.White)
        Text(formatMonthShort(iso), style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk)
    }
}

/**
 * Переключатель сегментов: стеклянная дорожка и оранжевая капля, которая
 * перетекает к выбранному — передний край быстрее, задний догоняет.
 */
@Composable
fun Segmented(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxWidth().height(44.dp.scaled()).liquidGlass(CircleShape, GlassTint.Clear, elevated = false).padding(4.dp)
    ) {
        val w = maxWidth / options.size
        val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
        JellyThumb(index, w) { Modifier.liquidGlass(CircleShape, GlassTint.Orange) }
        Row(Modifier.fillMaxSize()) {
            options.forEach { (key, label) ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .clickable(remember { MutableInteractionSource() }, null) { onSelect(key) },
                    contentAlignment = Alignment.Center,
                ) {
                    val fg by animateColorAsState(if (key == selected) Color.White else Brand.Text2, label = "segFg")
                    Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
                }
            }
        }
    }
}

/**
 * Бегунок-капля для сегментов и вкладок: края движутся с разной упругостью,
 * поэтому в пути капля вытягивается и потом собирается.
 */
@Composable
fun JellyThumb(index: Int, cell: Dp, surface: @Composable () -> Modifier) {
    var prev by remember { mutableIntStateOf(index) }
    var right by remember { mutableStateOf(true) }
    if (index != prev) { right = index > prev; prev = index }
    val fast = spring<Dp>(dampingRatio = 0.62f, stiffness = 520f)
    val slow = spring<Dp>(dampingRatio = 0.72f, stiffness = 170f)
    val left by animateDpAsState(cell * index, if (right) slow else fast, label = "jellyL")
    val rightEdge by animateDpAsState(cell * (index + 1), if (right) fast else slow, label = "jellyR")
    Box(Modifier.offset(x = left).width((rightEdge - left).coerceAtLeast(cell * 0.6f)).fillMaxHeight().then(surface()))
}

/** Поле ввода: плашка без рамки, курсор оранжевый */
@Composable
fun ClubField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    shape: Shape = RoundedCornerShape(16.dp),
    color: Color = Brand.CardHigh,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = textStyle.copy(color = Brand.Text),
        cursorBrush = SolidColor(Brand.Orange),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Box(Modifier.clip(shape).background(color).padding(horizontal = 16.dp, vertical = 14.dp)) {
                if (value.isEmpty()) Text(placeholder, style = textStyle, color = Brand.Text3)
                inner()
            }
        },
    )
}

// ─── Сгруппированный список (iOS inset grouped) ─────────────────────────────

@Composable
fun InsetGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    dividerInset: Dp = 62.dp,
    rows: List<@Composable () -> Unit>,
) {
    Column(modifier.fillMaxWidth()) {
        header?.let {
            Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.Text3, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
        }
        val surfaceGlass = LocalSurfaceGlass.current
        Column(
            Modifier.fillMaxWidth().then(
                if (surfaceGlass != null) Modifier.liquidGlass(RoundedCornerShape(20.dp), GlassTint.Clear, surface = Color.White.copy(alpha = 0.42f), glass = surfaceGlass, frosted = true)
                else Modifier.clip(RoundedCornerShape(20.dp)).background(Brand.Card)
            )
        ) {
            rows.forEachIndexed { i, row ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = dividerInset), thickness = 0.5.dp, color = Brand.Hairline)
                row()
            }
        }
        footer?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = Brand.Text3, modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp))
        }
    }
}

@Composable
fun GroupRow(
    title: String,
    icon: ImageVector? = null,
    tint: Color = Brand.Orange,
    subtitle: String? = null,
    value: String? = null,
    titleColor: Color = Brand.Text,
    onClick: (() -> Unit)? = null,
    chevron: Boolean = onClick != null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { IconTile(it, tint); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Brand.Text2) }
        }
        value?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Brand.Text2, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End, modifier = Modifier.padding(start = 12.dp).weight(1f, fill = false))
        }
        trailing?.invoke()
        if (chevron) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Brand.Text3, modifier = Modifier.padding(start = 4.dp).size(22.dp))
    }
}

// ─── Каркас экрана ───────────────────────────────────────────────────────────

/**
 * Экран-список с крупным заголовком. Заголовок уезжает вместе с содержимым,
 * а сверху проявляется узкая шапка с названием — как large title в iOS.
 * Кнопка «назад» круглая; системный жест «назад» Android работает как обычно.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    accent: Boolean = false,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    state: LazyListState = rememberLazyListState(),
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = LocalBottomBar.current
    val collapsed by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 80 } }
    val barAlpha by animateFloatAsState(if (collapsed) 1f else 0f, label = "bar")

    // Список — подложка для стеклянных кнопок шапки: они преломляют то, что уезжает под них
    val backdrop = rememberLayerBackdrop()
    GlassScene(Modifier.fillMaxSize()) {
        val list: @Composable () -> Unit = {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize().layerBackdrop(backdrop),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 60.dp, bottom = bottom + 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "__title") { LargeTitle(title, accent = accent, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)) }
                content()
            }
        }
        if (onRefresh != null) PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) { list() }
        else list()

        // Шапка без плашки: край списка мягко тает, кнопки — капли стекла
        Box(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Brand.Bg.copy(alpha = 0.96f * barAlpha), Brand.Bg.copy(alpha = 0.8f * barAlpha), Brand.Bg.copy(alpha = 0f))))
                .statusBarsPadding().height(64.dp)
        ) {
            CompositionLocalProvider(LocalGlass provides remember(backdrop) { GlassBackdrop(backdrop, dark = false) }) {
                if (onBack != null) CircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", onBack, Modifier.align(Alignment.CenterStart).padding(start = 12.dp, bottom = 8.dp), size = 42.dp)
                Text(
                    title, style = MaterialTheme.typography.titleMedium, color = Brand.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(start = 64.dp, end = 64.dp, bottom = 8.dp).alpha(barAlpha),
                )
                Row(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp, bottom = 8.dp), content = actions)
            }
        }
    }
}

/** Содержимое списка по состоянию загрузки */
fun <T> LazyListScope.loaded(loader: Loader<T>, body: LazyListScope.(T) -> Unit) {
    when (val s = loader.state) {
        is Load.Loading -> item(key = "__loading") { LoadingBlock() }
        is Load.Failed -> item(key = "__error") { ErrorState(s.message, loader.reload) }
        is Load.Ready -> body(s.data)
    }
}

@Composable
fun LoadingBlock(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 96.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(30.dp), color = Brand.Orange, strokeWidth = 2.5.dp)
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 72.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, color = Brand.Text2)
        Spacer(Modifier.height(20.dp))
        PillButton("Повторить", onRetry, style = PillStyle.Glass, height = 46.dp)
    }
}

@Composable
fun EmptyState(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 72.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        icon?.let { IconTile(it, size = 64.dp); Spacer(Modifier.height(16.dp)) }
        Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, color = Brand.Text2)
    }
}
