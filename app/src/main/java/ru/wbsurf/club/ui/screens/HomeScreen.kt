package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.sectionRoute
import ru.wbsurf.club.ui.zoomTo
import ru.wbsurf.club.ui.zoomSource
import ru.wbsurf.club.ui.theme.scaled
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import ru.wbsurf.club.ui.GlassScene
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import ru.wbsurf.club.ui.GlassBackdrop
import ru.wbsurf.club.ui.GlassTint
import ru.wbsurf.club.ui.LocalGlass
import ru.wbsurf.club.ui.liquidGlass
import androidx.compose.foundation.background
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay
import ru.wbsurf.club.R
import ru.wbsurf.club.ui.GroupRow
import ru.wbsurf.club.ui.InsetGroup
import ru.wbsurf.club.ui.PhotoTopBand
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Groups
import ru.wbsurf.club.data.SurveySummary
import androidx.compose.material.icons.rounded.Ballot
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import ru.wbsurf.club.AppContainer
import androidx.compose.ui.draw.shadow
import ru.wbsurf.club.ui.cascade
import ru.wbsurf.club.data.AppConfig
import ru.wbsurf.club.data.EventSummary
import ru.wbsurf.club.data.Profile
import ru.wbsurf.club.data.Section
import ru.wbsurf.club.ui.Badge
import ru.wbsurf.club.ui.LoadContent
import ru.wbsurf.club.ui.LocalAuth
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.needsLogin
import ru.wbsurf.club.ui.LocalBottomBar
import ru.wbsurf.club.ui.Panel
import ru.wbsurf.club.ui.SectionTitle
import ru.wbsurf.club.ui.Wordmark
import ru.wbsurf.club.ui.openSection
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.switchTab
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle

/** profile = null — гость */
private data class HomeData(val profile: Profile?, val config: AppConfig, val next: EventSummary?, val survey: SurveySummary? = null)

/** Иконка раздела по ключу меню бота */
private fun iconOf(key: String): ImageVector = when (key) {
    "events" -> Icons.Rounded.CalendarMonth
    "coffee" -> Icons.Rounded.Coffee
    "photos" -> Icons.Rounded.PhotoLibrary
    "knowledge" -> Icons.AutoMirrored.Rounded.MenuBook
    "manager" -> Icons.Rounded.SupportAgent
    "contacts" -> Icons.Rounded.People
    "surveys" -> Icons.Rounded.Ballot
    "groups" -> Icons.Rounded.Groups
    "search" -> Icons.Rounded.PersonSearch
    else -> Icons.Rounded.Newspaper
}

/** Подпись без эмодзи из начала: в боте они заменяют иконки, здесь иконки свои */
private fun cleanLabel(label: String) = label.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim()

@Composable
fun membershipColor(membership: String): Color = when (membership) {
    "active", "staff" -> Brand.Green
    "expiring" -> Brand.Amber
    "expired" -> Brand.Red
    else -> Brand.Text2
}

@Composable
fun HomeScreen(container: AppContainer, nav: NavHostController) {
    val auth = LocalAuth.current
    // После входа или выхода главная собирается заново
    val loader = rememberLoad(auth.loggedIn) {
        coroutineScope {
            val p = async { if (auth.loggedIn) container.api.me() else null }
            val c = async { container.api.config() }
            // Без ближайшего события главная всё равно должна открыться
            val e = async { runCatching { container.api.events("all").events.firstOrNull() }.getOrNull() }
            // Непройденный опрос — плашкой на главной, чтобы его заметили
            val sv = async { if (auth.loggedIn) runCatching { container.api.surveys().surveys.firstOrNull { it.state != "completed" } }.getOrNull() else null }
            HomeData(p.await(), c.await(), e.await(), sv.await())
        }
    }
    val bottom = LocalBottomBar.current
    val list = rememberLazyListState()

    GlassScene(Modifier.fillMaxSize()) {
        LoadContent(loader) { data ->
            // «Мероприятия» уже есть карточкой «Ближайшее» и вкладкой — в блоках клуба остальное
            val sections = data.config.sections.filter { it.key != "events" } +
                listOf(Section("groups", "Моя группа"), Section("search", "Найти резидента"), Section("contacts", "Знакомства"),
                    Section("feed", "Новости клуба"), Section("surveys", "Опросы"))
            LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = bottom + 24.dp)) {
                item {
                    Hero(
                        data, onProfile = { nav.switchTab("profile") }, onLogin = auth.askLogin, onJoin = { auth.askJoin("") },
                        scrolled = { if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset else 0 },
                    )
                }

                cascade {
                data.survey?.let { sv ->
                    item {
                        Panel(Modifier.padding(horizontal = 16.dp).zoomSource("survey/${sv.id}"), onClick = { nav.zoomTo("survey/${sv.id}") }, brush = Brand.glow) {
                            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Ballot, null, tint = Color.White, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("КЛУБ СПРАШИВАЕТ", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                    Text(sv.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2)
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White)
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }

                data.next?.let { e ->
                    item {
                        SectionTitle("Ближайшее", Modifier.padding(horizontal = 20.dp), action = "Все", onAction = { nav.switchTab("events") })
                        Spacer(Modifier.height(12.dp))
                        EventCard(e, Modifier.padding(horizontal = 16.dp).zoomSource("event/${e.id}")) { nav.zoomTo("event/${e.id}") }
                        Spacer(Modifier.height(28.dp))
                    }
                }

                item {
                    SectionTitle("Клуб", Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(12.dp))
                    ClubBlocks(sections, locked = { !auth.loggedIn && needsLogin(it) }, onOpen = { nav.openSection(it, zoom = true) })
                }
                }
            }
            // Пока под часами фото — значки светлые; дальше — светлая полоса
            Box(Modifier.fillMaxSize()) { PhotoTopBand(scrolled = list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 900) }
        }
    }
}

// ─── Первый экран ────────────────────────────────────────────────────────────

/** Фото с сайта клуба: встречи, ужины, падел, экскурсии */
private val heroPhotos = listOf(R.drawable.hero_1, R.drawable.hero_2, R.drawable.hero_3, R.drawable.hero_4, R.drawable.hero_5)

/** Первый экран: фото клуба сменяют друг друга с медленным приближением, текст поверх */
@Composable
private fun Hero(data: HomeData, onProfile: () -> Unit, onLogin: () -> Unit, onJoin: () -> Unit, scrolled: () -> Int) {
    val profile = data.profile
    // Карусель листается пальцем; сама перелистывает, пока её не трогают.
    // Страниц «бесконечно много» — с последнего кадра листается на первый
    val start = (Int.MAX_VALUE / 2).let { it - it % heroPhotos.size }
    val pager = rememberPagerState(initialPage = start) { Int.MAX_VALUE }
    val index = pager.currentPage % heroPhotos.size
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) {
        if (!dragged) while (true) {
            delay(5_500)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(900, easing = FastOutSlowInEasing))
        }
    }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxWidth().height((if (profile == null) 600.dp else 500.dp).scaled()).clipToBounds().background(Brand.Ink)) {
        // При прокрутке фото почти стоит на месте: светлый лист снизу наезжает на него
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = scrolled() * 0.72f }) {
        // Фото — подложка: кнопки поверх него из жидкого стекла и преломляют кадр
        val photo = rememberLayerBackdrop()
        Box(Modifier.fillMaxSize().layerBackdrop(photo)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                // Медленное приближение — у кадра, на котором карусель остановилась
                val zoom = remember { Animatable(1f) }
                val settled = pager.settledPage == page
                LaunchedEffect(settled) { if (settled) zoom.animateTo(1.08f, tween(7_000, easing = LinearEasing)) else zoom.snapTo(1f) }
                Box(Modifier.fillMaxSize().clipToBounds()) {
                    Image(
                        painterResource(heroPhotos[page % heroPhotos.size]), null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            // Параллакс: фото отстаёт от листа и выглядит глубже
                            val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                            translationX = offset * size.width * 0.45f
                            scaleX = zoom.value; scaleY = zoom.value
                        },
                    )
                }
            }
            Box(Modifier.fillMaxSize().background(Brand.photoShade))
        }
        CompositionLocalProvider(LocalGlass provides remember(photo) { GlassBackdrop(photo, dark = true) }) {

        Row(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Wordmark(Modifier.weight(1f), size = 22, color = Color.White)
            if (profile != null) {
                val tap = remember { MutableInteractionSource() }
                Box(
                    Modifier.size(44.dp).liquidGlass(CircleShape, GlassTint.Orange, tap).clickable(tap, null, onClick = onProfile),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(profile.firstName.take(1).uppercase(), style = displayStyle(22), color = Color.White)
                }
            } else {
                PillButton("Войти", onLogin, style = PillStyle.Glass, height = 40.dp)
            }
        }

        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 48.dp)) {
            // Какой кадр сейчас — короткие штрихи, текущий длиннее и оранжевый
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                heroPhotos.indices.forEach { i ->
                    val w by animateDpAsState(if (i == index) 22.dp else 8.dp, label = "dot")
                    // Штрих можно нажать — перейти к кадру
                    Box(
                        Modifier.clip(CircleShape).clickable {
                            scope.launch { pager.animateScrollToPage(pager.currentPage - index + i, animationSpec = tween(700, easing = FastOutSlowInEasing)) }
                        }.padding(vertical = 8.dp)
                    ) {
                        Box(Modifier.width(w).height(4.dp).clip(CircleShape).background(if (i == index) Brand.Orange else Color.White.copy(alpha = 0.5f)))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (profile != null) {
                Text("Здравствуйте,", style = MaterialTheme.typography.titleLarge, color = Color.White.copy(alpha = 0.85f))
                Text(profile.firstName, style = displayStyle(46), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                Badge(profile.membershipLabel.ifBlank { "Нет данных об оплате" }, membershipColor(profile.membership), onImage = true)
            } else {
                Text("БИЗНЕС-КЛУБ ПРЕДПРИНИМАТЕЛЕЙ КРАСНОДАРА", style = MaterialTheme.typography.labelSmall, color = Brand.Orange)
                Spacer(Modifier.height(6.dp))
                Text("Квантум", style = displayStyle(54), color = Color.White)
                Spacer(Modifier.height(8.dp))
                Text("Мероприятия, знакомства и нетворкинг для предпринимателей.", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(18.dp))
                PillButton("Войти в клуб", onLogin, Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                PillButton("Хочу в клуб", onJoin, Modifier.fillMaxWidth(), style = PillStyle.Glass)
            }
        }
        }

        }
        // Уезжающее фото темнеет
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = (scrolled() / size.height).coerceIn(0f, 1f) * 0.6f }.background(Color.Black))

        // Светлый лист наезжает на фото скруглённым краем
        val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp).shadow(18.dp, sheet, ambientColor = Color.Black, spotColor = Color.Black).clip(sheet).background(Brand.Bg))
    }
}

// ─── Блоки клуба ─────────────────────────────────────────────────────────────

/** Как раздел выглядит на главной: фото с сайта и подпись, или фирменная оранжевая плашка */
private data class Block(val title: String, val subtitle: String, val photo: Int? = null, val wide: Boolean = false)

private val blocks = linkedMapOf(
    "coffee" to Block("Квантум Кофе", "Знакомства один на один каждую неделю", R.drawable.club_coffee, wide = true),
    "groups" to Block("Моя группа", "Мастермайнд и встречи", R.drawable.club_group),
    "search" to Block("Найти резидента", "Подберём, к кому обратиться", R.drawable.club_search),
    "manager" to Block("Связаться с клубом", "Менеджер ответит в чате"),
    "knowledge" to Block("База знаний", "Записи и материалы", R.drawable.club_knowledge),
    "contacts" to Block("Знакомства", "Визитки резидентов", R.drawable.club_contacts),
    "photos" to Block("Фотографии", "С мероприятий клуба", R.drawable.club_photos),
)

/**
 * Разделы клуба мозаикой: главное — карточками с фото с сайта, по два в ряд,
 * остальное — коротким списком ниже. Набор разделов приходит с сервера
 */
@Composable
private fun ClubBlocks(sections: List<Section>, locked: (String) -> Boolean, onOpen: (String) -> Unit) {
    val keys = sections.map { it.key }.toSet()
    val featured = blocks.keys.filter { it in keys }
    val rest = sections.filter { it.key !in blocks.keys }

    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Широкие — отдельной строкой, остальные парами; непарный последний растягивается
        val rows = mutableListOf<List<String>>()
        var pending: String? = null
        featured.forEach { k ->
            when {
                blocks.getValue(k).wide -> rows += listOf(k)
                pending == null -> pending = k
                else -> { rows += listOf(pending!!, k); pending = null }
            }
        }
        pending?.let { rows += listOf(it) }

        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k ->
                    val b = blocks.getValue(k)
                    val m = Modifier.weight(1f).height((if (row.size == 1) 176.dp else 204.dp).scaled())
                        .let { base -> sectionRoute(k)?.let { base.zoomSource(it) } ?: base }
                    if (b.photo != null) PhotoBlock(b, iconOf(k), locked(k), m) { onOpen(k) }
                    else BrandBlock(b, iconOf(k), locked(k), m) { onOpen(k) }
                }
            }
        }

        if (rest.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            InsetGroup(rows = rest.map { s ->
                @Composable {
                    GroupRow(
                        cleanLabel(s.label), iconOf(s.key),
                        subtitle = restSubtitle(s.key),
                        onClick = { onOpen(s.key) },
                        trailing = if (locked(s.key)) ({ Icon(Icons.Rounded.Lock, null, tint = Brand.Text3, modifier = Modifier.size(18.dp)) }) else null,
                    )
                }
            })
        }
    }
}

private fun restSubtitle(key: String) = when (key) {
    "feed" -> "Анонсы и итоги встреч"
    "surveys" -> "Клуб спрашивает ваше мнение"
    else -> null
}

/** Карточка с фото: затемнение снизу, подпись белым, значок раздела в белом кружке */
@Composable
private fun PhotoBlock(b: Block, icon: ImageVector, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Panel(modifier, onClick = onClick, color = Brand.Ink) {
        Box(Modifier.fillMaxSize()) {
            Image(painterResource(b.photo!!), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.25f to Color.Transparent, 1f to Color(0xE6000000))))
            BlockIcon(icon, Modifier.padding(12.dp))
            if (locked) LockMark(Modifier.align(Alignment.TopEnd).padding(12.dp))
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Text(b.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2)
                Text(b.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 2)
            }
        }
    }
}

/** Плашка без фото — фирменный оранжевый с крупной иконкой на фоне */
@Composable
private fun BrandBlock(b: Block, icon: ImageVector, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Panel(modifier, onClick = onClick, brush = Brand.glow) {
        Box(Modifier.fillMaxSize()) {
            Icon(icon, null, tint = Color.White.copy(alpha = 0.16f), modifier = Modifier.align(Alignment.BottomEnd).offset(x = 22.dp, y = 22.dp).size(130.dp))
            BlockIcon(icon, Modifier.padding(12.dp))
            if (locked) LockMark(Modifier.align(Alignment.TopEnd).padding(12.dp))
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Text(b.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2)
                Text(b.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 2)
            }
        }
    }
}

@Composable
private fun BlockIcon(icon: ImageVector, modifier: Modifier) {
    Box(modifier.size(38.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Brand.Orange, modifier = Modifier.size(20.dp))
    }
}

/** Замок — раздел откроется после входа */
@Composable
private fun LockMark(modifier: Modifier) {
    Box(modifier.size(30.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}
