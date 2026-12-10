package com.tsitson.dontbait.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tsitson.dontbait.ui.components.DeskBackground
import com.tsitson.dontbait.ui.components.springPress
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.screens.AboutScreen
import com.tsitson.dontbait.ui.screens.AuthScreen
import com.tsitson.dontbait.ui.screens.CheckerScreen
import com.tsitson.dontbait.ui.screens.DeskScreen
import com.tsitson.dontbait.ui.screens.DialogueScreen
import com.tsitson.dontbait.ui.screens.HandbookScreen
import com.tsitson.dontbait.ui.screens.LessonScreen
import com.tsitson.dontbait.ui.screens.OnboardingScreen
import com.tsitson.dontbait.ui.screens.PassportScreen
import com.tsitson.dontbait.ui.screens.ProfileScreen
import com.tsitson.dontbait.ui.screens.RatingScreen
import com.tsitson.dontbait.ui.screens.ReviewScreen
import com.tsitson.dontbait.ui.screens.SettingsScreen
import com.tsitson.dontbait.ui.screens.ShiftScreen
import com.tsitson.dontbait.ui.theme.desk

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Suppress("DEPRECATION")
private val tabs = listOf(
    Tab("desk", "Стол", Icons.Outlined.Work),
    Tab("handbook", "Справочник", Icons.Outlined.MenuBook),
    Tab("rating", "Рейтинг", Icons.Outlined.Leaderboard),
    Tab("profile", "Профиль", Icons.Outlined.Badge),
)

/** Корень: знакомство, вход, затем рабочий стол. */
@Composable
fun AppRoot(main: MainViewModel) {
    val session by main.session.collectAsStateWithLifecycle()
    var onboarding by remember { mutableStateOf(!main.onboardingDone) }
    DeskBackground {
        when {
            onboarding -> OnboardingScreen { main.onboardingDone = true; onboarding = false }
            session == null -> AuthScreen(viewModel(factory = BaitViewModels.Factory))
            else -> MainNav(main)
        }
    }
}

@Composable
private fun MainNav(main: MainViewModel) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }
    val shared by main.shared.collectAsStateWithLifecycle()
    val dk = desk

    LaunchedEffect(Unit) { main.events.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(shared) { if (shared != null && route != "checker") nav.navigate("checker") }
    val jump by main.jump.collectAsStateWithLifecycle()
    LaunchedEffect(jump) {
        val to = jump ?: return@LaunchedEffect
        main.jump.value = null
        if (to != route) nav.navigate(to) { launchSingleTop = true }
    }

    Box(Modifier.fillMaxSize()) {
        val pad = PaddingValues(bottom = if (showBar) 84.dp else 0.dp)
        NavHost(
            nav, startDestination = "desk",
            enterTransition = { fadeIn() + slideInHorizontally { it / 10 } },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() + slideOutHorizontally { it / 10 } },
        ) {
            composable("desk") {
                DeskScreen(
                    main, pad,
                    openShift = { nav.navigate("shift") },
                    openScenario = { nav.navigate("dialogue/$it") },
                    openReview = { nav.navigate("review") },
                    openChecker = { nav.navigate("checker") },
                    openCase = { nav.navigate("case") },
                    openRush = { nav.navigate("rush") },
                    openHelp = { nav.navigate("help") },
                    openFamily = { nav.navigate("family") },
                )
            }
            composable("handbook") { HandbookScreen(main, pad) { nav.navigate("lesson/$it") } }
            composable("rating") { RatingScreen(main, pad) }
            composable("profile") {
                ProfileScreen(main, pad, { nav.navigate("passport") }, { nav.navigate("settings") }, { nav.navigate("about") })
            }
            composable("shift") { ShiftScreen(main) { nav.popBackStack() } }
            composable("dialogue/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                var round by remember { mutableStateOf(0) }
                androidx.compose.runtime.key(round) {
                    DialogueScreen(id, onBack = { nav.popBackStack() }, onAgain = { round++ }, round = round)
                }
            }
            composable("lesson/{id}") { e -> LessonScreen(e.arguments?.getString("id").orEmpty()) { nav.popBackStack() } }
            composable("review") { ReviewScreen { nav.popBackStack() } }
            composable("checker") { CheckerScreen(main) { nav.popBackStack() } }
            composable("passport") { PassportScreen(main) { nav.popBackStack() } }
            composable("settings") { SettingsScreen(main) { nav.popBackStack() } }
            composable("about") { AboutScreen { nav.popBackStack() } }
            composable("case") { com.tsitson.dontbait.ui.screens.CaseScreen(main) { nav.popBackStack() } }
            composable("rush") { com.tsitson.dontbait.ui.screens.RushScreen(main) { nav.popBackStack() } }
            composable("help") { com.tsitson.dontbait.ui.screens.HelpScreen { nav.popBackStack() } }
            composable("family") { com.tsitson.dontbait.ui.screens.FamilyScreen(main) { nav.popBackStack() } }
        }

        AnimatedVisibility(
            showBar, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()
        ) {
            Box(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(dk.paper.copy(alpha = 0f), dk.paper, dk.paper)))) {
                BottomBar(nav, route)
            }
        }

        // полоса под статус-баром, чтобы прокрученный текст не лез под часы
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(androidx.compose.foundation.layout.WindowInsets.statusBars).background(dk.paper))

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = if (showBar) 92.dp else 24.dp)) { data ->
            Snackbar(data, shape = RoundedCornerShape(16.dp), containerColor = dk.ink, contentColor = dk.paper, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Нижняя панель как полоска бумаги, а не стандартная навигация. */
@Composable
private fun BottomBar(nav: NavHostController, current: String?) {
    val dk = desk
    val feel = LocalFeel.current
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(28.dp)).background(dk.sheet).border(1.dp, dk.sheetEdge, RoundedCornerShape(28.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        tabs.forEach { t ->
            val selected = current == t.route
            val bg by animateColorAsState(if (selected) dk.ink else dk.sheet, label = "tab")
            val fg by animateColorAsState(if (selected) dk.sheet else dk.inkSoft, label = "tabfg")
            val source = remember { MutableInteractionSource() }
            Row(
                Modifier.springPress(source).clip(CircleShape).background(bg)
                    .clickable(source, indication = null) { if (!selected) { feel?.play(Feel.Cue.TICK); nav.switchTab(t.route) } }
                    .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(t.icon, t.label, tint = fg, modifier = Modifier.size(22.dp))
                AnimatedVisibility(selected) {
                    Row {
                        Spacer(Modifier.width(8.dp))
                        Text(t.label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
                    }
                }
            }
        }
    }
}
