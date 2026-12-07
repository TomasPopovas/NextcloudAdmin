package ru.tomas.ncadmin.ui.nav

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.LaunchOptions
import ru.tomas.ncadmin.R
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.tomas.ncadmin.NcAdminApp
import ru.tomas.ncadmin.data.AppContainer
import ru.tomas.ncadmin.ui.groups.GroupDetailScreen
import ru.tomas.ncadmin.ui.groups.GroupsScreen
import ru.tomas.ncadmin.ui.home.HomeScreen
import ru.tomas.ncadmin.ui.login.LoginScreen
import ru.tomas.ncadmin.ui.settings.AppsScreen
import ru.tomas.ncadmin.ui.settings.SectionScreen
import ru.tomas.ncadmin.ui.settings.SettingsHubScreen
import ru.tomas.ncadmin.ui.settings.SystemConfigScreen
import ru.tomas.ncadmin.ui.servers.ServersScreen
import ru.tomas.ncadmin.ui.theme.OrbitMark
import ru.tomas.ncadmin.ui.theme.FloatingNavBar
import ru.tomas.ncadmin.ui.theme.Glass
import ru.tomas.ncadmin.ui.theme.GlassBackground
import ru.tomas.ncadmin.ui.theme.GlassEmpty
import ru.tomas.ncadmin.ui.theme.GlassIconButton
import ru.tomas.ncadmin.ui.theme.GlassLevel
import ru.tomas.ncadmin.ui.theme.GlassSidebar
import ru.tomas.ncadmin.ui.theme.LocalBottomReserve
import ru.tomas.ncadmin.ui.theme.LocalThemeState
import ru.tomas.ncadmin.ui.theme.NavItem
import ru.tomas.ncadmin.ui.theme.ThemeMode
import ru.tomas.ncadmin.ui.theme.glass
import ru.tomas.ncadmin.ui.users.CreateUserScreen
import ru.tomas.ncadmin.ui.users.UserDetailScreen
import ru.tomas.ncadmin.ui.users.UsersScreen

object Routes {
    const val LOGIN = "login"
    const val LOGIN_ADD = "login/add"
    const val SERVERS = "servers"
    const val HOME = "home"
    const val USERS = "users"
    const val USER_NEW = "users/new"
    const val USER_DETAIL = "users/detail/{userId}"
    const val GROUPS = "groups"
    const val GROUP_DETAIL = "groups/detail/{groupId}"
    const val SETTINGS = "settings"
    const val SETTINGS_SECTION = "settings/section/{sectionId}"
    const val SETTINGS_SYSTEM = "settings/system"
    const val SETTINGS_APPS = "settings/apps"

    fun userDetail(id: String) = "users/detail/${Uri.encode(id)}"
    fun groupDetail(id: String) = "groups/detail/${Uri.encode(id)}"
    fun section(id: String) = "settings/section/$id"
}

private val TOP_ROUTES = listOf(Routes.HOME, Routes.USERS, Routes.GROUPS, Routes.SETTINGS)

private val TOP_ITEMS = listOf(
    NavItem(L.s(R.string.nav_overview), Icons.Rounded.Dashboard),
    NavItem(L.s(R.string.nav_people), Icons.Rounded.People),
    NavItem(L.s(R.string.nav_groups), Icons.Rounded.Groups),
    NavItem(L.s(R.string.nav_server), Icons.Rounded.Tune),
)

/** Ширина, начиная с которой включается боковая панель и режим «список + карточка» (планшет, раскрытый Fold). */
private const val WIDE_DP = 600

/** Выбор для двухпанельного режима, заданный при запуске (LaunchOptions). */
private var pendingSelection: String? = null

@Composable
fun NcAdminNavHost() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val container = remember { (context.applicationContext as NcAdminApp).container }
    // Нет серверов — вход; один — сразу «Обзор»; несколько — выбор сервера.
    val launchScreen = remember { LaunchOptions.consumeScreen() }
    val start = remember {
        val list = container.accounts.accounts.value
        when {
            launchScreen == "login" -> Routes.LOGIN
            launchScreen == "servers" && list.isNotEmpty() -> Routes.SERVERS
            launchScreen != null && list.isNotEmpty() -> Routes.HOME
            list.isEmpty() -> Routes.LOGIN
            list.size == 1 -> {
                if (container.accounts.current == null) container.accounts.setCurrent(list.first().id)
                Routes.HOME
            }
            else -> Routes.SERVERS
        }
    }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val widthDp = LocalConfiguration.current.screenWidthDp
    val wide = widthDp >= WIDE_DP
    // Узкая «рельса» вместо полной панели, пока экран уже 1000 dp (раскрытый Fold, планшет в портрете).
    val rail = widthDp < 1000
    // «Список + карточка» только если на обе колонки остаётся не меньше ~320 dp.
    val twoPane = wide && (widthDp - (if (rail) 84 else 232) - 36) >= 640
    val inApp = route != null && route !in setOf(Routes.LOGIN, Routes.LOGIN_ADD, Routes.SERVERS)
    val topIndex = TOP_ROUTES.indexOf(route)
    val section = when {
        route == null || !inApp -> -1
        route == Routes.HOME -> 0
        route.startsWith("users") -> 1
        route.startsWith("groups") -> 2
        route.startsWith("settings") -> 3
        else -> -1
    }
    val goTop: (Int) -> Unit = { i ->
        if (i == 0) {
            // «Обзор» — корень стека: просто возвращаемся к нему. restoreState здесь вернул бы
            // сохранённую вкладку, с которой ушли, и переход «не срабатывал».
            if (!nav.popBackStack(Routes.HOME, inclusive = false)) {
                nav.navigate(Routes.HOME) { launchSingleTop = true }
            }
        } else {
            nav.navigate(TOP_ROUTES[i]) {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val switchAccount: () -> Unit = {
        nav.navigate(Routes.SERVERS) { launchSingleTop = true }
    }
    // Переход на экран из LaunchOptions (скриншоты, демо).
    LaunchedEffect(launchScreen) {
        val target = launchScreen ?: return@LaunchedEffect
        val arg = target.substringAfter(':', "")
        when (target.substringBefore(':')) {
            "users" -> goTop(1)
            "groups" -> goTop(2)
            "settings" -> goTop(3)
            "user" -> if (twoPane) { pendingSelection = arg; goTop(1) } else { goTop(1); nav.navigate(Routes.userDetail(arg)) }
            "group" -> if (twoPane) { pendingSelection = arg; goTop(2) } else { goTop(2); nav.navigate(Routes.groupDetail(arg)) }
            "section" -> { goTop(3); nav.navigate(Routes.section(arg)) }
            "system" -> { goTop(3); nav.navigate(Routes.SETTINGS_SYSTEM) }
            "apps" -> { goTop(3); nav.navigate(Routes.SETTINGS_APPS) }
        }
    }

    GlassBackground {
        if (wide && inApp) {
            Row(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassSidebar(
                    items = TOP_ITEMS,
                    selected = section,
                    onSelect = goTop,
                    compact = rail,
                    header = { SidebarHeader(container, compact = rail) },
                    footer = { SidebarFooter(onSwitchAccount = switchAccount, compact = rail) },
                )
                CompositionLocalProvider(LocalBottomReserve provides 16.dp) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        AppNavHost(nav, start, sidebar = true, twoPane = twoPane, switchAccount = switchAccount)
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalBottomReserve provides if (topIndex >= 0) 104.dp else 24.dp) {
                    AppNavHost(nav, start, sidebar = false, twoPane = false, switchAccount = switchAccount)
                }
                AnimatedVisibility(
                    visible = topIndex >= 0,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(tween(320)) { it } + fadeIn(tween(320)),
                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(220)),
                ) {
                    FloatingNavBar(TOP_ITEMS, topIndex, goTop)
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(nav: NavHostController, start: String, sidebar: Boolean, twoPane: Boolean, switchAccount: () -> Unit) {
    NavHost(
        navController = nav,
        startDestination = start,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { fadeIn(tween(280)) + scaleIn(tween(280), initialScale = 0.97f) },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(280)) },
        popExitTransition = { fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.97f) },
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(onLoggedIn = {
                nav.navigate(Routes.HOME) { popUpTo(nav.graph.id) { inclusive = true } }
            })
        }
        composable(Routes.LOGIN_ADD) {
            LoginScreen(
                onLoggedIn = { nav.navigate(Routes.HOME) { popUpTo(nav.graph.id) { inclusive = true } } },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.SERVERS) {
            val canGoBack = remember { nav.previousBackStackEntry != null }
            val back: (() -> Unit)? = if (canGoBack) { { nav.popBackStack(); Unit } } else null
            ServersScreen(
                onOpen = { nav.navigate(Routes.HOME) { popUpTo(nav.graph.id) { inclusive = true } } },
                onAdd = { nav.navigate(Routes.LOGIN_ADD) },
                onEmpty = { nav.navigate(Routes.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } } },
                onBack = back,
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                onUsers = { nav.navigate(Routes.USERS) { launchSingleTop = true } },
                onGroups = { nav.navigate(Routes.GROUPS) { launchSingleTop = true } },
                onSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                onApps = { nav.navigate(Routes.SETTINGS_APPS) },
                onSystem = { nav.navigate(Routes.SETTINGS_SYSTEM) },
                onOpenUser = { nav.navigate(Routes.userDetail(it)) },
                onSwitchAccount = switchAccount,
                showThemeToggle = !sidebar,
            )
        }
        composable(Routes.USERS) {
            if (twoPane) {
                UsersTwoPane(onCreateUser = { nav.navigate(Routes.USER_NEW) })
            } else {
                UsersScreen(
                    onOpenUser = { nav.navigate(Routes.userDetail(it)) },
                    onCreateUser = { nav.navigate(Routes.USER_NEW) },
                )
            }
        }
        composable(Routes.USER_NEW) {
            CreateUserScreen(
                onBack = { nav.popBackStack() },
                onCreated = { id -> nav.navigate(Routes.userDetail(id)) { popUpTo(Routes.USERS) } },
            )
        }
        composable(Routes.USER_DETAIL, arguments = listOf(navArgument("userId") { type = NavType.StringType })) { e ->
            UserDetailScreen(userId = e.arguments?.getString("userId").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable(Routes.GROUPS) {
            if (twoPane) {
                GroupsTwoPane(onOpenUser = { nav.navigate(Routes.userDetail(it)) })
            } else {
                GroupsScreen(onOpenGroup = { nav.navigate(Routes.groupDetail(it)) })
            }
        }
        composable(Routes.GROUP_DETAIL, arguments = listOf(navArgument("groupId") { type = NavType.StringType })) { e ->
            GroupDetailScreen(
                groupId = e.arguments?.getString("groupId").orEmpty(),
                onBack = { nav.popBackStack() },
                onOpenUser = { nav.navigate(Routes.userDetail(it)) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsHubScreen(
                onServers = switchAccount,
                onOpenSection = { nav.navigate(Routes.section(it)) },
                onOpenSystem = { nav.navigate(Routes.SETTINGS_SYSTEM) },
                onOpenApps = { nav.navigate(Routes.SETTINGS_APPS) },
            )
        }
        composable(Routes.SETTINGS_SECTION, arguments = listOf(navArgument("sectionId") { type = NavType.StringType })) { e ->
            SectionScreen(sectionId = e.arguments?.getString("sectionId").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable(Routes.SETTINGS_SYSTEM) { SystemConfigScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SETTINGS_APPS) { AppsScreen(onBack = { nav.popBackStack() }) }
    }
}

/** Раскрытый Fold / планшет: список пользователей и карточка рядом. */
@Composable
private fun UsersTwoPane(onCreateUser: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(pendingSelection.also { pendingSelection = null }) }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(0.5f).fillMaxHeight()) {
            UsersScreen(onOpenUser = { selected = it }, onCreateUser = onCreateUser, selectedId = selected)
        }
        DetailPane(Modifier.weight(0.5f)) {
            val id = selected
            if (id == null) {
                GlassEmpty(L.s(R.string.pane_pick_user), Modifier.align(Alignment.Center), icon = Icons.Rounded.Person)
            } else {
                key(id) { UserDetailScreen(userId = id, onBack = { selected = null }) }
            }
        }
    }
}

@Composable
private fun GroupsTwoPane(onOpenUser: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(pendingSelection.also { pendingSelection = null }) }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(0.5f).fillMaxHeight()) {
            GroupsScreen(onOpenGroup = { selected = it }, selectedId = selected)
        }
        DetailPane(Modifier.weight(0.5f)) {
            val id = selected
            if (id == null) {
                GlassEmpty(L.s(R.string.pane_pick_group), Modifier.align(Alignment.Center), icon = Icons.Rounded.Groups)
            } else {
                key(id) { GroupDetailScreen(groupId = id, onBack = { selected = null }, onOpenUser = onOpenUser) }
            }
        }
    }
}

@Composable
private fun DetailPane(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Box(
        modifier.fillMaxHeight().glass(RoundedCornerShape(28.dp), GlassLevel.L1),
        content = content,
    )
}

@Composable
private fun SidebarHeader(container: AppContainer, compact: Boolean) {
    val p = Glass.colors
    val acc = container.accounts.current
    if (compact) {
        Box(
            Modifier.padding(bottom = 10.dp).size(48.dp).glass(RoundedCornerShape(16.dp), GlassLevel.L2),
            contentAlignment = Alignment.Center,
        ) {
            OrbitMark(Modifier.size(38.dp))
        }
        return
    }
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 16.dp)) {
        Text(
            acc?.host ?: "",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = p.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OrbitMark(Modifier.size(30.dp))
            Spacer(Modifier.width(8.dp))
            Text("Orbit", style = MaterialTheme.typography.titleLarge, color = p.text)
        }
    }
}

@Composable
private fun SidebarFooter(onSwitchAccount: () -> Unit, compact: Boolean) {
    val theme = LocalThemeState.current
    val toggle: () -> Unit = { theme.set(if (theme.isDark) ThemeMode.LIGHT else ThemeMode.DARK) }
    val themeIcon = if (theme.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode
    if (compact) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassIconButton(themeIcon, L.s(R.string.action_toggle_theme), onClick = toggle)
            GlassIconButton(Icons.Rounded.SwapHoriz, L.s(R.string.action_switch_server), onClick = onSwitchAccount)
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GlassIconButton(themeIcon, L.s(R.string.action_toggle_theme), onClick = toggle)
        GlassIconButton(Icons.Rounded.SwapHoriz, L.s(R.string.action_switch_server), onClick = onSwitchAccount)
    }
    Spacer(Modifier.height(4.dp))
}
