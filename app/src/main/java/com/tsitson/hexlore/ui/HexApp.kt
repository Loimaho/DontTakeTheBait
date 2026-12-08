package com.tsitson.hexlore.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.ui.components.HexBackground
import com.tsitson.hexlore.ui.screens.AboutScreen
import com.tsitson.hexlore.ui.screens.AchievementsScreen
import com.tsitson.hexlore.ui.screens.AuthScreen
import com.tsitson.hexlore.ui.screens.BookmarksScreen
import com.tsitson.hexlore.ui.screens.CatalogScreen
import com.tsitson.hexlore.ui.screens.CourseDetailScreen
import com.tsitson.hexlore.ui.screens.HomeScreen
import com.tsitson.hexlore.ui.screens.LabScreen
import com.tsitson.hexlore.ui.screens.LeaderboardScreen
import com.tsitson.hexlore.ui.screens.LessonScreen
import com.tsitson.hexlore.ui.screens.OnboardingScreen
import com.tsitson.hexlore.ui.screens.ProfileScreen
import com.tsitson.hexlore.ui.screens.QuizScreen
import com.tsitson.hexlore.ui.screens.SettingsScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

@Suppress("DEPRECATION")
private val tabs = listOf(
    Tab("home", "Главная", Icons.Outlined.Home, Icons.Filled.Home),
    Tab("catalog", "Курсы", Icons.Outlined.MenuBook, Icons.Filled.MenuBook),
    Tab("lab", "Практика", Icons.Outlined.Science, Icons.Filled.Science),
    Tab("rating", "Рейтинг", Icons.Outlined.Leaderboard, Icons.Filled.Leaderboard),
    Tab("profile", "Профиль", Icons.Outlined.Person, Icons.Filled.Person),
)

/** Корневой composable: онбординг → вход → основное приложение. */
@Composable
fun HexApp(main: MainViewModel) {
    val session by main.session.collectAsStateWithLifecycle()
    var onboarding by remember { mutableStateOf(!main.onboardingDone) }

    HexBackground {
        when {
            onboarding -> OnboardingScreen { main.onboardingDone = true; onboarding = false }
            session == null -> AuthScreen(viewModel(factory = HexViewModels.Factory))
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

    LaunchedEffect(Unit) { main.events.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        },
        bottomBar = { if (showBar) BottomBar(nav, route) }
    ) { inner ->
        NavHost(
            nav, startDestination = "home",
            enterTransition = { fadeIn() + slideInHorizontally { it / 12 } },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() + slideOutHorizontally { it / 12 } },
        ) {
            val pad = inner
            composable("home") {
                HomeScreen(
                    main, pad,
                    openCourse = { nav.navigate("course/$it") },
                    openLesson = { nav.navigate("lesson/$it") },
                    openDaily = { nav.navigate("daily") },
                    openAchievements = { nav.navigate("achievements") },
                    openCatalog = { nav.switchTab("catalog") },
                    openProfile = { nav.switchTab("profile") },
                )
            }
            composable("catalog") { CatalogScreen(main, pad) { nav.navigate("course/$it") } }
            composable("lab") { LabScreen(main, pad) }
            composable("rating") { LeaderboardScreen(main, pad) }
            composable("profile") {
                ProfileScreen(
                    main, pad,
                    openAchievements = { nav.navigate("achievements") },
                    openBookmarks = { nav.navigate("bookmarks") },
                    openSettings = { nav.navigate("settings") },
                    openAbout = { nav.navigate("about") },
                )
            }
            composable("course/{id}") { e ->
                CourseDetailScreen(main, e.arguments?.getString("id").orEmpty(), nav::popBackStack) { nav.navigate("lesson/$it") }
            }
            composable("lesson/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                LessonScreen(main, id, nav::popBackStack) { nav.navigate("quiz/$it") }
            }
            composable("quiz/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                val vm: QuizViewModel = viewModel(key = "quiz-$id", factory = HexViewModels.quiz(id))
                QuizScreen(main, vm, CourseCatalog.lesson(id)?.title.orEmpty()) { nav.popBackStack() }
            }
            composable("daily") {
                val vm: QuizViewModel = viewModel(key = "daily", factory = HexViewModels.quiz(null))
                QuizScreen(main, vm, "Задача дня") { nav.popBackStack() }
            }
            composable("achievements") { AchievementsScreen(main, nav::popBackStack) }
            composable("bookmarks") { BookmarksScreen(main, nav::popBackStack) { nav.navigate("lesson/$it") } }
            composable("settings") { SettingsScreen(main, nav::popBackStack) }
            composable("about") { AboutScreen(nav::popBackStack) }
        }
    }
}

private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun BottomBar(nav: NavHostController, current: String?) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        tabs.forEach { t ->
            val selected = current == t.route
            NavigationBarItem(
                selected = selected,
                onClick = { nav.switchTab(t.route) },
                icon = { Icon(if (selected) t.selectedIcon else t.icon, t.label) },
                label = { Text(t.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                )
            )
        }
    }
}

@Suppress("unused")
private val ZeroPadding = PaddingValues()
