package com.example.sitani

import androidx.annotation.DrawableRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import com.example.sitani.ui.motion.LocalSitaniReduceMotion
import com.example.sitani.ui.motion.SitaniMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.sitani.data.PenjualanViewModel
import com.example.sitani.data.KepentinganUmumViewModel
import com.example.sitani.data.PerawatanViewModel
import com.example.sitani.data.PupukMasukViewModel
import com.example.sitani.data.PupukTerpakaiViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.sitani.ui.layout.AdaptiveStatusBarEffect
import com.example.sitani.ui.layout.LocalSitaniTopBarController
import com.example.sitani.ui.layout.SitaniBottomNav
import com.example.sitani.ui.layout.SitaniTopBarController
import com.example.sitani.ui.layout.defaultNavItems
import com.example.sitani.ui.layout.defaultTabRoutes
import com.example.sitani.ui.theme.BorderDefault
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.SuccessBg
import com.example.sitani.ui.theme.SurfaceWhite

val navItems = defaultNavItems
val tabRoutes = defaultTabRoutes

private fun isFormRoute(route: String?, prefix: String): Boolean =
    route == "$prefix/form" || route?.startsWith("$prefix/form/") == true

private fun isChildRoute(route: String?): Boolean =
    route in setOf("menu/export", "menu/sinkronisasi", "menu/kelola-user", "menu/profil", "menu/sinkronisasi/antrean") ||
        isFormRoute(route, "panen") ||
        route?.startsWith("panen/detail/") == true ||
        isFormRoute(route, "lahan") ||
        route?.startsWith("lahan/detail/") == true ||
        isFormRoute(route, "kepentingan") ||
        route?.startsWith("kepentingan/detail/") == true ||
        isFormRoute(route, "pupuk/masuk") ||
        route?.startsWith("pupuk/masuk/detail/") == true ||
        isFormRoute(route, "pupuk/terpakai") ||
        route?.startsWith("pupuk/terpakai/detail/") == true

@Composable
fun MainScreen(
    profile: com.example.sitani.data.Profile? = null,
    onLogout: () -> Unit = {},
    onProfileUpdated: (com.example.sitani.data.Profile) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var pupukTab by rememberSaveable { mutableStateOf(0) }
    val topLevelRoutes = remember { navItems.map { it.route }.toSet() }

    fun navigateToTab(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val topBarController = remember { SitaniTopBarController() }
    val isDarkHeader = currentRoute == "dasbor"
    AdaptiveStatusBarEffect(isDarkHeader = isDarkHeader)

    CompositionLocalProvider(LocalSitaniTopBarController provides topBarController) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!isChildRoute(currentRoute)) {
                SitaniBottomNav(
                    currentRoute = currentRoute,
                    navItems = navItems,
                    tabRoutes = tabRoutes,
                    onNavigateToTab = { route -> navigateToTab(route) }
                )
            }
        }
    ) { padding ->
        val isReduceMotion = LocalSitaniReduceMotion.current
        val tabFadeSpec = tween<Float>(
            durationMillis = if (isReduceMotion) 0 else 180,
            easing = SitaniMotion.EasingEmphasized
        )
        val childAnimSpec = tween<Float>(
            durationMillis = if (isReduceMotion) 0 else 220,
            easing = SitaniMotion.EasingEmphasized
        )
        val childAnimIntSpec = tween<IntOffset>(
            durationMillis = if (isReduceMotion) 0 else 220,
            easing = SitaniMotion.EasingEmphasized
        )

        NavHost(
            navController = navController,
            startDestination = "dasbor",
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
            enterTransition = {
                val isTabSwitch = targetState.destination.route in topLevelRoutes && initialState.destination.route in topLevelRoutes
                if (isReduceMotion || isTabSwitch) fadeIn(tabFadeSpec)
                else slideInHorizontally(childAnimIntSpec) { it / 5 } + fadeIn(childAnimSpec)
            },
            exitTransition = {
                val isTabSwitch = targetState.destination.route in topLevelRoutes && initialState.destination.route in topLevelRoutes
                if (isReduceMotion || isTabSwitch) fadeOut(tabFadeSpec)
                else slideOutHorizontally(childAnimIntSpec) { -it / 5 } + fadeOut(childAnimSpec)
            },
            popEnterTransition = {
                val isTabSwitch = targetState.destination.route in topLevelRoutes && initialState.destination.route in topLevelRoutes
                if (isReduceMotion || isTabSwitch) fadeIn(tabFadeSpec)
                else slideInHorizontally(childAnimIntSpec) { -it / 5 } + fadeIn(childAnimSpec)
            },
            popExitTransition = {
                val isTabSwitch = targetState.destination.route in topLevelRoutes && initialState.destination.route in topLevelRoutes
                if (isReduceMotion || isTabSwitch) fadeOut(tabFadeSpec)
                else slideOutHorizontally(childAnimIntSpec) { it / 5 } + fadeOut(childAnimSpec)
            }
        ) {
            composable("dasbor") {
                DasborScreen(
                    profile = profile,
                    onNavigate = { route ->
                        if (route in topLevelRoutes) {
                            navigateToTab(route)
                        } else {
                            navController.navigate(route) { launchSingleTop = true }
                        }
                    },
                    onNavigateToPupuk = { tab ->
                        pupukTab = tab
                        navigateToTab("pupuk")
                    },
                    onNavigateToProfile = { navController.navigate("menu/profil") { launchSingleTop = true } },
                    onNavigateToSettings = { navController.navigate("menu/sinkronisasi") { launchSingleTop = true } },
                    onNavigateToExport = { navController.navigate("menu/export") { launchSingleTop = true } },
                    onNavigateToUserManagement = { navController.navigate("menu/kelola-user") { launchSingleTop = true } },
                    onLogout = onLogout
                )
            }

            composable("panen") {
                val penjualanViewModel: PenjualanViewModel = viewModel()
                PenjualanScreen(
                    profile = profile,
                    viewModel = penjualanViewModel,
                    onNavigateToAdd = { navController.navigate("panen/form") },
                    onNavigateToEdit = { id -> navController.navigate("panen/detail/$id") },
                    onNavigateToProfile = { navController.navigate("menu/profil") { launchSingleTop = true } },
                    onNavigateToSettings = { navController.navigate("menu/sinkronisasi") { launchSingleTop = true } },
                    onNavigateToExport = { navController.navigate("menu/export") { launchSingleTop = true } },
                    onNavigateToUserManagement = { navController.navigate("menu/kelola-user") { launchSingleTop = true } },
                    onLogout = onLogout
                )
            }

            composable(
                route = "panen/detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id").orEmpty()
                val penjualanViewModel: PenjualanViewModel = viewModel()
                PenjualanDetailScreen(
                    itemId = id,
                    viewModel = penjualanViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToEdit = { editId -> navController.navigate("panen/form/$editId") }
                )
            }

            composable("panen/form") {
                val penjualanViewModel: PenjualanViewModel = viewModel()
                PenjualanFormScreen(itemId = null, viewModel = penjualanViewModel, onBack = { navController.popBackStack() })
            }

            composable(
                route = "panen/form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val penjualanViewModel: PenjualanViewModel = viewModel()
                PenjualanFormScreen(itemId = id, viewModel = penjualanViewModel, onBack = { navController.popBackStack() })
            }

            composable("lahan") {
                val perawatanViewModel: PerawatanViewModel = viewModel()
                PerawatanScreen(
                    profile = profile,
                    viewModel = perawatanViewModel,
                    onNavigateToAdd = { navController.navigate("lahan/form") },
                    onNavigateToEdit = { id -> navController.navigate("lahan/detail/$id") },
                    onNavigateToProfile = { navController.navigate("menu/profil") { launchSingleTop = true } },
                    onNavigateToSettings = { navController.navigate("menu/sinkronisasi") { launchSingleTop = true } },
                    onNavigateToExport = { navController.navigate("menu/export") { launchSingleTop = true } },
                    onNavigateToUserManagement = { navController.navigate("menu/kelola-user") { launchSingleTop = true } },
                    onLogout = onLogout
                )
            }

            composable(
                route = "lahan/detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id").orEmpty()
                val perawatanViewModel: PerawatanViewModel = viewModel()
                PerawatanDetailScreen(
                    itemId = id,
                    viewModel = perawatanViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToEdit = { editId -> navController.navigate("lahan/form/$editId") }
                )
            }

            composable("lahan/form") {
                val perawatanViewModel: PerawatanViewModel = viewModel()
                PerawatanFormScreen(itemId = null, viewModel = perawatanViewModel, onBack = { navController.popBackStack() })
            }

            composable(
                route = "lahan/form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val perawatanViewModel: PerawatanViewModel = viewModel()
                PerawatanFormScreen(itemId = id, viewModel = perawatanViewModel, onBack = { navController.popBackStack() })
            }

            composable("pupuk") {
                val pupukMasukViewModel: PupukMasukViewModel = viewModel()
                val pupukTerpakaiViewModel: PupukTerpakaiViewModel = viewModel()
                PupukScreen(
                    profile = profile,
                    viewModel = pupukMasukViewModel,
                    viewModelTerpakai = pupukTerpakaiViewModel,
                    selectedTab = pupukTab,
                    onTabSelected = { pupukTab = it },
                    onNavigateToAdd = { navController.navigate("pupuk/masuk/form") },
                    onNavigateToAddTerpakai = { navController.navigate("pupuk/terpakai/form") },
                    onNavigateToEdit = { id -> navController.navigate("pupuk/masuk/detail/$id") },
                    onNavigateToEditTerpakai = { id -> navController.navigate("pupuk/terpakai/detail/$id") },
                    onNavigateToProfile = { navController.navigate("menu/profil") { launchSingleTop = true } },
                    onNavigateToSettings = { navController.navigate("menu/sinkronisasi") { launchSingleTop = true } },
                    onNavigateToExport = { navController.navigate("menu/export") { launchSingleTop = true } },
                    onNavigateToUserManagement = { navController.navigate("menu/kelola-user") { launchSingleTop = true } },
                    onLogout = onLogout
                )
            }

            composable(
                route = "pupuk/masuk/detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id").orEmpty()
                val pupukMasukViewModel: PupukMasukViewModel = viewModel()
                PupukMasukDetailScreen(
                    itemId = id,
                    viewModel = pupukMasukViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToEdit = { editId -> navController.navigate("pupuk/masuk/form/$editId") }
                )
            }

            composable("pupuk/masuk/form") {
                val pupukMasukViewModel: PupukMasukViewModel = viewModel()
                PupukMasukFormScreen(itemId = null, viewModel = pupukMasukViewModel, onBack = { navController.popBackStack() })
            }

            composable(
                route = "pupuk/masuk/form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val pupukMasukViewModel: PupukMasukViewModel = viewModel()
                PupukMasukFormScreen(itemId = id, viewModel = pupukMasukViewModel, onBack = { navController.popBackStack() })
            }

            composable(
                route = "pupuk/terpakai/detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id").orEmpty()
                val pupukTerpakaiViewModel: PupukTerpakaiViewModel = viewModel()
                PupukTerpakaiDetailScreen(
                    itemId = id,
                    viewModel = pupukTerpakaiViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToEdit = { editId -> navController.navigate("pupuk/terpakai/form/$editId") }
                )
            }

            composable("pupuk/terpakai/form") {
                val pupukTerpakaiViewModel: PupukTerpakaiViewModel = viewModel()
                PupukTerpakaiFormScreen(itemId = null, viewModel = pupukTerpakaiViewModel, onBack = { navController.popBackStack() })
            }

            composable(
                route = "pupuk/terpakai/form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val pupukTerpakaiViewModel: PupukTerpakaiViewModel = viewModel()
                PupukTerpakaiFormScreen(itemId = id, viewModel = pupukTerpakaiViewModel, onBack = { navController.popBackStack() })
            }

            composable("kepentingan") {
                val kepentinganViewModel: KepentinganUmumViewModel = viewModel()
                KepentinganUmumScreen(
                    profile = profile,
                    viewModel = kepentinganViewModel,
                    onNavigateToAdd = { navController.navigate("kepentingan/form") },
                    onNavigateToEdit = { id -> navController.navigate("kepentingan/detail/$id") },
                    onNavigateToProfile = { navController.navigate("menu/profil") { launchSingleTop = true } },
                    onNavigateToSettings = { navController.navigate("menu/sinkronisasi") { launchSingleTop = true } },
                    onNavigateToExport = { navController.navigate("menu/export") { launchSingleTop = true } },
                    onNavigateToUserManagement = { navController.navigate("menu/kelola-user") { launchSingleTop = true } },
                    onLogout = onLogout
                )
            }

            composable(
                route = "kepentingan/detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id").orEmpty()
                val kepentinganViewModel: KepentinganUmumViewModel = viewModel()
                KepentinganUmumDetailScreen(
                    itemId = id,
                    viewModel = kepentinganViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToEdit = { editId -> navController.navigate("kepentingan/form/$editId") }
                )
            }

            composable("kepentingan/form") {
                val kepentinganViewModel: KepentinganUmumViewModel = viewModel()
                KepentinganUmumFormScreen(itemId = null, viewModel = kepentinganViewModel, onBack = { navController.popBackStack() })
            }

            composable(
                route = "kepentingan/form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val kepentinganViewModel: KepentinganUmumViewModel = viewModel()
                KepentinganUmumFormScreen(itemId = id, viewModel = kepentinganViewModel, onBack = { navController.popBackStack() })
            }

            composable("menu/export") {
                ExportScreen(onBack = { navController.popBackStack() })
            }

            composable("menu/sinkronisasi") {
                SyncSettingsScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToQueue = { navController.navigate("menu/sinkronisasi/antrean") }
                )
            }

            composable("menu/sinkronisasi/antrean") {
                SyncQueueScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToDetail = { route -> navController.navigate(route) }
                )
            }

            composable("menu/kelola-user") {
                if (profile?.isSuperadmin == true) {
                    UserManagementScreen(profile = profile, onBack = { navController.popBackStack() })
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable("menu/profil") {
                ProfileScreen(profile = profile, onProfileUpdated = onProfileUpdated, onBack = { navController.popBackStack() })
            }
        }
    }
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}
