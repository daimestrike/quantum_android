package ru.wbsurf.club.ui

import ru.wbsurf.club.ui.theme.scaled
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import ru.wbsurf.club.ui.screens.JoinScreen
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.compose.animation.SharedTransitionLayout
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.ui.screens.ArticleScreen
import ru.wbsurf.club.ui.screens.ChatScreen
import ru.wbsurf.club.ui.screens.CoffeeScreen
import ru.wbsurf.club.ui.screens.EventScreen
import ru.wbsurf.club.ui.screens.EventsScreen
import ru.wbsurf.club.ui.screens.FeedScreen
import ru.wbsurf.club.ui.screens.HomeScreen
import ru.wbsurf.club.ui.screens.KnowledgeScreen
import ru.wbsurf.club.ui.screens.LoginScreen
import ru.wbsurf.club.ui.screens.PhotosScreen
import ru.wbsurf.club.ui.screens.ProfileScreen
import ru.wbsurf.club.ui.screens.CardScreen
import ru.wbsurf.club.ui.screens.GroupsScreen
import ru.wbsurf.club.ui.screens.MembershipScreen
import ru.wbsurf.club.ui.screens.ResidentSearchScreen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.WorkspacePremium
import ru.wbsurf.club.ui.screens.ContactsScreen
import ru.wbsurf.club.ui.screens.EditProfileScreen
import ru.wbsurf.club.ui.screens.MyCardScreen
import ru.wbsurf.club.ui.screens.SurveyScreen
import ru.wbsurf.club.ui.screens.SurveysScreen
import androidx.compose.material.icons.rounded.Ballot
import androidx.compose.material.icons.rounded.People
import androidx.compose.runtime.LaunchedEffect
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.notify.AskNotificationsOnce
import ru.wbsurf.club.notify.openNoticeLink

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab("home", "Главная", Icons.Outlined.Home, Icons.Rounded.Home),
    Tab("events", "Мероприятия", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
    Tab("chat", "Чат", Icons.AutoMirrored.Outlined.Chat, Icons.AutoMirrored.Rounded.Chat),
    Tab("profile", "Профиль", Icons.Outlined.Person, Icons.Rounded.Person),
)
private val tabRoutes = tabs.map { it.route }.toSet()

/**
 * Корень: приложение сразу открывает клуб — гостем, без входа. Войти можно
 * из профиля, чата или с любой кнопки, которой нужен аккаунт.
 */
@Composable
fun ClubRoot(container: AppContainer) = Club(container)

/** Переход на раздел главного экрана по ключу из настроек меню панели. zoom — раскрыть из карточки */
fun NavHostController.openSection(key: String, zoom: Boolean = false) {
    when (key) {
        "events" -> switchTab("events")
        "manager" -> switchTab("chat")
        else -> sectionRoute(key)?.let { if (zoom) zoomTo(it) else navigate(it) }
    }
}

/** Экран раздела по ключу; null — раздел открывается вкладкой */
fun sectionRoute(key: String): String? = when (key) {
    "coffee", "photos", "knowledge", "feed", "contacts", "surveys", "groups" -> key
    "search" -> "residents"
    else -> null
}

/** Открыть экран, раскрыв его из карточки с тем же ключом (zoomSource) */
fun NavHostController.zoomTo(route: String) {
    ZoomNav.pending = route
    navigate(route)
}

/** Ключ перехода «из карточки» для записи стека: совпадает с ключом zoomSource */
private fun zoomKeyOf(e: NavBackStackEntry): String? {
    val a = e.arguments
    return when (val r = e.destination.route) {
        "event/{id}" -> "event/" + a?.getString("id")
        "survey/{id}" -> "survey/" + a?.getString("id")
        "card/{code}?add={add}" -> "card/" + a?.getString("code")
        "knowledge?cat={cat}" -> if (a?.getString("cat") == null) "knowledge" else null
        in zoomRoutes -> r
        else -> null
    }
}
private val zoomRoutes = setOf("coffee", "photos", "feed", "contacts", "surveys", "groups", "residents", "mycard", "profile/edit", "membership")

/** Экран открывают из карточки — запоминаем запись, чтобы и «назад» свернул его в карточку */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.zoomIn(): Boolean {
    ZoomNav.pending?.let { p -> if (zoomKeyOf(targetState) == p) { ZoomNav.entries += targetState.id; ZoomNav.pending = null } }
    return targetState.id in ZoomNav.entries
}
private fun AnimatedContentTransitionScope<NavBackStackEntry>.zoomOut() = initialState.id in ZoomNav.entries
private const val ZOOM_MS = 380

fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/*
 * Переходы: вкладки сменяются растворением, вложенные экраны въезжают справа,
 * а предыдущий уходит чуть влево — как push в iOS. Жест «назад» Android
 * (в том числе предиктивный) проигрывает ту же анимацию в обратную сторону.
 */
private const val PUSH_MS = 340
private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs() =
    initialState.destination.route in tabRoutes && targetState.destination.route in tabRoutes

/** Вход открывается листом снизу, а экран под ним остаётся на месте и чуть темнеет */
private const val LOGIN = "login"
private const val JOIN = "join?phone={phone}"
private val sheets = setOf(LOGIN, JOIN)
private fun AnimatedContentTransitionScope<NavBackStackEntry>.toLogin() = targetState.destination.route in sheets
private fun AnimatedContentTransitionScope<NavBackStackEntry>.fromLogin() = initialState.destination.route in sheets

private val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    if (zoomIn()) fadeIn(tween(ZOOM_MS))
    else if (betweenTabs()) fadeIn(tween(220)) else slideInHorizontally(tween(PUSH_MS)) { it }
}
private val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    if (zoomIn()) fadeOut(tween(ZOOM_MS))
    else if (toLogin()) fadeOut(tween(PUSH_MS), 0.4f)
    else if (betweenTabs()) fadeOut(tween(180)) else slideOutHorizontally(tween(PUSH_MS)) { -it / 4 } + fadeOut(tween(PUSH_MS), 0.5f)
}
private val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    if (zoomOut()) fadeIn(tween(ZOOM_MS))
    else if (fromLogin()) fadeIn(tween(PUSH_MS), 0.4f)
    else if (betweenTabs()) fadeIn(tween(220)) else slideInHorizontally(tween(PUSH_MS)) { -it / 4 } + fadeIn(tween(PUSH_MS), 0.5f)
}
private val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    if (zoomOut()) fadeOut(tween(ZOOM_MS))
    else if (betweenTabs()) fadeOut(tween(180)) else slideOutHorizontally(tween(PUSH_MS)) { it }
}

/** Экран в навигации: знает свою сцену перехода и раскрывается из карточки, если его так открыли */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    CompositionLocalProvider(LocalNavScope provides this) {
        val key = zoomKeyOf(entry)
        if (key != null) Box(Modifier.fillMaxSize().zoomTarget(key)) { content(entry) } else content(entry)
    }
}

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
private fun Club(container: AppContainer) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val showBar = current == null || current in tabRoutes
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val loggedIn by container.session.loggedIn.collectAsStateWithLifecycle()
    val auth = remember(loggedIn) {
        Auth(
            loggedIn,
            askLogin = { if (nav.currentDestination?.route != LOGIN) nav.navigate(LOGIN) { launchSingleTop = true } },
            askJoin = { phone -> nav.navigate("join?phone=${android.net.Uri.encode(phone)}") { launchSingleTop = true } },
        )
    }

    // QR со сканера: человек показал свой код — знакомство состоялось, добавляем сразу
    val openScanned: (String) -> Unit = { code -> nav.navigate("card/$code?add=true") }

    // Визитка по ссылке снаружи (QR камерой телефона, мессенджер)
    val pendingCard by container.pendingCard.collectAsStateWithLifecycle()
    LaunchedEffect(pendingCard) {
        pendingCard?.let { code ->
            container.pendingCard.value = null
            nav.navigate("card/$code?add=$loggedIn")
        }
    }
    // Нажали на уведомление — открываем, о чём оно
    val pendingLink by container.pendingLink.collectAsStateWithLifecycle()
    LaunchedEffect(pendingLink) {
        pendingLink?.let { link ->
            container.pendingLink.value = null
            nav.openNoticeLink(link)
        }
    }
    AskNotificationsOnce(loggedIn)

    // Календарь телефона — свежий при каждом запуске и после входа
    LaunchedEffect(loggedIn) { if (loggedIn) container.syncCalendar() }

    val statusBar = remember { StatusBarState() }
    StatusBarIcons(darkIcons = statusBar.photoScreens <= 0)
    CompositionLocalProvider(LocalBottomBar provides if (showBar) navInset + 92.dp else navInset, LocalAuth provides auth, LocalStatusBar provides statusBar) {
        // Всё содержимое — подложка для стеклянной панели вкладок
        val tabsBackdrop = rememberLayerBackdrop()
        Box(Modifier.fillMaxSize().background(Brand.Bg)) {
            // Слой общих переходов: разделы раскрываются из карточек
            SharedTransitionLayout(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalSharedScope provides this) {
            NavHost(
                nav, startDestination = "home", modifier = Modifier.fillMaxSize().layerBackdrop(tabsBackdrop),
                enterTransition = enter, exitTransition = exit, popEnterTransition = popEnter, popExitTransition = popExit,
            ) {
                screen("home") { HomeScreen(container, nav) }
                screen("events") { EventsScreen(container, onOpen = { nav.zoomTo("event/$it") }) }
                screen("chat") {
                    if (loggedIn) ChatScreen(container, onOpenEvent = { nav.navigate("event/$it") }, onOpenKnowledge = { nav.navigate("knowledge") }, onOpenSection = { nav.openSection(it) })
                    else GuestGate("Чат с клубом", "Спросите о мероприятиях, оплате или позовите менеджера — ответят здесь же.", Icons.AutoMirrored.Rounded.Chat)
                }
                screen("profile") {
                    if (loggedIn) ProfileScreen(
                        container,
                        onOpenFeed = { nav.navigate("feed") },
                        onMyCard = { nav.zoomTo("mycard") },
                        onEdit = { nav.zoomTo("profile/edit") },
                        onContacts = { nav.navigate("contacts") },
                        onSurveys = { nav.navigate("surveys") },
                        onGroups = { nav.navigate("groups") },
                        onSearch = { nav.navigate("residents") },
                        onMembership = { nav.navigate("membership") },
                        onScanned = openScanned,
                    )
                    else GuestGate("Ваш профиль", "Членство в клубе, ваши записи на мероприятия, новости и напоминания.", Icons.Rounded.Person)
                }
                screen("event/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                    EventScreen(container, it.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() }, onChat = { nav.switchTab("chat") })
                }
                screen("knowledge?cat={cat}", arguments = listOf(navArgument("cat") { type = NavType.StringType; nullable = true; defaultValue = null })) {
                    if (!loggedIn) GuestGate("База знаний", "Материалы клуба для резидентов.", Icons.AutoMirrored.Rounded.MenuBook, onBack = { nav.popBackStack() })
                    else KnowledgeScreen(
                        container, it.arguments?.getString("cat"),
                        onBack = { nav.popBackStack() },
                        onCategory = { id -> nav.navigate("knowledge?cat=${android.net.Uri.encode(id)}") },
                        onArticle = { id -> nav.navigate("article/${android.net.Uri.encode(id)}") },
                    )
                }
                screen("article/{id}") {
                    if (!loggedIn) GuestGate("База знаний", "Материалы клуба для резидентов.", Icons.AutoMirrored.Rounded.MenuBook, onBack = { nav.popBackStack() })
                    else ArticleScreen(container, it.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                }
                screen("photos") { PhotosScreen(container, onBack = { nav.popBackStack() }) }
                screen("coffee") {
                    if (!loggedIn) GuestGate("Квантум кофе", "Клуб подберёт вам собеседника из резидентов для встречи за кофе.", Icons.Rounded.Coffee, onBack = { nav.popBackStack() })
                    else CoffeeScreen(
                        container, onBack = { nav.popBackStack() },
                        onOpenCard = { code -> nav.navigate("card/$code") },
                        onEditProfile = { nav.navigate("profile/edit") },
                    )
                }
                screen("feed") {
                    if (!loggedIn) GuestGate("Новости клуба", "Рассылки клуба для резидентов — в одной ленте.", Icons.Rounded.Newspaper, onBack = { nav.popBackStack() })
                    else FeedScreen(container, onBack = { nav.popBackStack() })
                }
                screen("mycard") {
                    if (!loggedIn) GuestGate("Визитка", "Своя визитка с QR-кодом — у каждого резидента клуба.", Icons.Rounded.People, onBack = { nav.popBackStack() })
                    else MyCardScreen(container, onBack = { nav.popBackStack() }, onEdit = { nav.navigate("profile/edit") }, onScanned = openScanned)
                }
                screen(
                    "card/{code}?add={add}",
                    arguments = listOf(navArgument("code") { type = NavType.StringType }, navArgument("add") { type = NavType.BoolType; defaultValue = false }),
                ) {
                    CardScreen(
                        container, it.arguments?.getString("code").orEmpty(), it.arguments?.getBoolean("add") == true,
                        onBack = { nav.popBackStack() }, onEditMine = { nav.navigate("profile/edit") },
                    )
                }
                screen("contacts") {
                    if (!loggedIn) GuestGate("Знакомства", "Визитки резидентов, с которыми вы познакомились в клубе и за Квантум Кофе.", Icons.Rounded.People, onBack = { nav.popBackStack() })
                    else ContactsScreen(
                        container, onBack = { nav.popBackStack() },
                        onOpen = { code -> nav.zoomTo("card/$code") },
                        onMyCard = { nav.navigate("mycard") },
                        onScanned = openScanned,
                    )
                }
                screen("profile/edit") {
                    if (!loggedIn) GuestGate("Профиль", "Расскажите о себе резидентам клуба.", Icons.Rounded.Person, onBack = { nav.popBackStack() })
                    else EditProfileScreen(container, onBack = { nav.popBackStack() })
                }
                screen("groups") {
                    if (!loggedIn) GuestGate("Моя группа", "Мастермайнд-группа резидента: участники и встречи.", Icons.Rounded.Groups, onBack = { nav.popBackStack() })
                    else GroupsScreen(container, onBack = { nav.popBackStack() }, onOpenCard = { code -> nav.navigate("card/$code") }, onChat = { nav.switchTab("chat") })
                }
                screen("membership") {
                    if (!loggedIn) GuestGate("Членство", "Срок членства и продление.", Icons.Rounded.WorkspacePremium, onBack = { nav.popBackStack() })
                    else MembershipScreen(container, onBack = { nav.popBackStack() }, onChat = { nav.switchTab("chat") })
                }
                screen("residents") {
                    if (!loggedIn) GuestGate("Найти резидента", "Подберём, к кому из резидентов обратиться с задачей, — и познакомим.", Icons.Rounded.PersonSearch, onBack = { nav.popBackStack() })
                    else ResidentSearchScreen(container, onBack = { nav.popBackStack() }, onOpenCard = { code -> nav.navigate("card/$code") })
                }
                screen("surveys") {
                    if (!loggedIn) GuestGate("Опросы", "Клуб спрашивает мнение резидентов — о встречах, темах и формате.", Icons.Rounded.Ballot, onBack = { nav.popBackStack() })
                    else SurveysScreen(container, onBack = { nav.popBackStack() }, onOpen = { id -> nav.zoomTo("survey/$id") })
                }
                screen("survey/{id}") {
                    if (!loggedIn) GuestGate("Опросы", "Клуб спрашивает мнение резидентов — о встречах, темах и формате.", Icons.Rounded.Ballot, onBack = { nav.popBackStack() })
                    else SurveyScreen(container, it.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                }
                composable(
                    LOGIN,
                    enterTransition = { slideInVertically(tween(PUSH_MS)) { it } },
                    popExitTransition = { slideOutVertically(tween(PUSH_MS)) { it } },
                ) {
                    LoginScreen(container, onClose = { nav.popBackStack() }, onJoin = { phone ->
                        // Заявка встаёт на место входа: «назад» с неё ведёт туда, откуда пришли
                        nav.navigate("join?phone=${android.net.Uri.encode(phone)}") { popUpTo(LOGIN) { inclusive = true } }
                    })
                }
                composable(
                    JOIN,
                    arguments = listOf(navArgument("phone") { type = NavType.StringType; defaultValue = "" }),
                    enterTransition = { slideInVertically(tween(PUSH_MS)) { it } },
                    popExitTransition = { slideOutVertically(tween(PUSH_MS)) { it } },
                ) {
                    JoinScreen(
                        container, it.arguments?.getString("phone").orEmpty(),
                        onClose = { nav.popBackStack() },
                        onLogin = { nav.navigate(LOGIN) { popUpTo(JOIN) { inclusive = true } } },
                    )
                }
            }
            }
            }

            // Полоса под часами: содержимое уезжает под неё, а не под значки системы.
            // На главной и в мероприятии наверху фото — там полосу и значки ведёт экран
            val photoTop = current == null || current == "home" || current == "event/{id}"
            if (!photoTop) Box(
                Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Brand.Bg.copy(alpha = 0.9f), Brand.Bg.copy(alpha = 0.7f), Color.Transparent)))
            )

            AnimatedVisibility(
                visible = showBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                FloatingTabBar(current, tabsBackdrop, onSelect = { nav.switchTab(it) })
            }

            // Заставка при запуске — один раз, поверх всего; уходит, растворяясь
            var splash by rememberSaveable { mutableStateOf(true) }
            AnimatedVisibility(
                visible = splash,
                enter = androidx.compose.animation.EnterTransition.None,
                exit = fadeOut(tween(450)) + androidx.compose.animation.scaleOut(tween(450), targetScale = 1.06f),
            ) { SplashOverlay { splash = false } }
        }
    }
}

/**
 * Панель вкладок — плавающая капсула, как меню на сайте и таб-бар в iOS.
 * Выбранная вкладка — оранжевым, с мягкой подложкой.
 */
@Composable
private fun FloatingTabBar(current: String?, backdrop: com.kyant.backdrop.backdrops.LayerBackdrop, onSelect: (String) -> Unit) {
    val index = tabs.indexOfFirst { it.route == (current ?: "home") }.coerceAtLeast(0)
    CompositionLocalProvider(LocalGlass provides remember(backdrop) { GlassBackdrop(backdrop, dark = false) }) {
        BoxWithConstraints(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .fillMaxWidth()
                .height(68.dp.scaled())
                .liquidGlass(CircleShape, GlassTint.Clear)
                .padding(6.dp),
        ) {
            // Выбранная вкладка — капля, которая перетекает между вкладками
            JellyThumb(index, maxWidth / tabs.size) {
                Modifier.clip(CircleShape).background(Brand.Orange.copy(alpha = 0.13f)).border(0.5.dp, Brand.Orange.copy(alpha = 0.18f), CircleShape)
            }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { t ->
                    val selected = (current ?: "home") == t.route
                    val fg by animateColorAsState(if (selected) Brand.Orange else Brand.Text2, label = "tabFg")
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(if (pressed) 1.18f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "tabPress")
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(interaction, indication = null) { onSelect(t.route) }
                            .graphicsLayer { scaleX = scale; scaleY = scale },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(if (selected) t.selectedIcon else t.icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
                        Text(t.label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = fg, maxLines = 1)
                    }
                }
            }
        }
    }
}
