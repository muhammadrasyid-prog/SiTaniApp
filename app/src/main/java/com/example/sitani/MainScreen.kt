package com.example.sitani

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.example.sitani.ui.theme.BorderDefault
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.SuccessBg
import com.example.sitani.ui.theme.SurfaceWhite

data class NavItem(
    val route: String,
    val label: String,
    val title: String,
    @DrawableRes val icon: Int
)

val navItems = listOf(
    NavItem("dasbor", "Dasbor", "Dasbor", R.drawable.ic_tab_dasbor),
    NavItem("panen", "Penjualan", "Penjualan Hasil Panen", R.drawable.ic_tab_penjualan),
    NavItem("lahan", "Perawatan", "Perawatan Lahan", R.drawable.ic_tab_perawatan),
    NavItem("kepentingan", "Kepentingan Umum", "Kepentingan Umum", R.drawable.ic_tab_kepentingan),
    NavItem("pupuk", "Pupuk", "Pupuk", R.drawable.ic_tab_pupuk)
)

val tabRoutes = mapOf(
    "panen" to setOf("panen", "panen/form", "panen/form/{id}"),
    "lahan" to setOf("lahan", "lahan/form", "lahan/form/{id}"),
    "kepentingan" to setOf(
        "kepentingan",
        "kepentingan/form",
        "kepentingan/form/{id}"
    ),
    "pupuk" to setOf(
        "pupuk",
        "pupuk/masuk/form",
        "pupuk/masuk/form/{id}",
        "pupuk/terpakai/form",
        "pupuk/terpakai/form/{id}"
    )
)

private fun isFormRoute(route: String?, prefix: String): Boolean =
    route == "$prefix/form" || route?.startsWith("$prefix/form/") == true

private fun isChildRoute(route: String?): Boolean =
    route in setOf("menu/export", "menu/sinkronisasi", "menu/kelola-user", "menu/profil") ||
        isFormRoute(route, "panen") ||
        isFormRoute(route, "lahan") ||
        isFormRoute(route, "kepentingan") ||
        isFormRoute(route, "pupuk/masuk") ||
        isFormRoute(route, "pupuk/terpakai")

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
        if (route == "dasbor") {
            val popped = navController.popBackStack("dasbor", inclusive = false)
            if (!popped) {
                navController.navigate("dasbor") {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } else {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    val topBarTitle = when {
        currentRoute == "menu/export" -> "Export Data"
        currentRoute == "menu/sinkronisasi" -> "Pengaturan"
        currentRoute == "menu/kelola-user" -> "Kelola User"
        currentRoute == "menu/profil" -> "Profil Saya"
        isFormRoute(currentRoute, "panen") ->
            if (currentRoute == "panen/form") "Tambah Penjualan Panen" else "Edit Penjualan Panen"
        isFormRoute(currentRoute, "lahan") ->
            if (currentRoute == "lahan/form") "Tambah Perawatan Lahan" else "Edit Perawatan Lahan"
        isFormRoute(currentRoute, "kepentingan") ->
            if (currentRoute == "kepentingan/form") "Tambah Kepentingan Umum" else "Edit Kepentingan Umum"
        isFormRoute(currentRoute, "pupuk/masuk") ->
            if (currentRoute == "pupuk/masuk/form") "Tambah Pupuk Masuk" else "Edit Pupuk Masuk"
        isFormRoute(currentRoute, "pupuk/terpakai") ->
            if (currentRoute == "pupuk/terpakai/form") "Tambah Pupuk Terpakai" else "Edit Pupuk Terpakai"
        else -> navItems.firstOrNull { item ->
            currentRoute == item.route || currentRoute in tabRoutes[item.route].orEmpty()
        }?.title ?: "SITANI"
    }

    val topBarController = remember { SitaniTopBarController() }
    val topBarConfig = topBarController.config?.takeIf { it.key == currentRoute }
    val onBack: (() -> Unit)? = if (isChildRoute(currentRoute)) {
        topBarConfig?.onBack ?: { navController.popBackStack(); Unit }
    } else {
        null
    }

    CompositionLocalProvider(LocalSitaniTopBarController provides topBarController) {
    Scaffold(
        topBar = {
            SitaniTopBar(
                title = topBarTitle,
                profile = profile,
                onBack = onBack,
                actions = topBarConfig?.actions ?: {},
                onLogout = onLogout,
                onNavigateToProfile = {
                    navController.navigate("menu/profil") { launchSingleTop = true }
                },
                onNavigateToSettings = {
                    navController.navigate("menu/sinkronisasi") { launchSingleTop = true }
                },
                onNavigateToUserManagement = {
                    navController.navigate("menu/kelola-user") { launchSingleTop = true }
                }
            )
        },
        bottomBar = {
            if (!isChildRoute(currentRoute)) {
                Column {
                    HorizontalDivider(color = BorderDefault)
                    NavigationBar(
                        containerColor = SurfaceWhite,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentRoute == item.route ||
                                    (currentRoute != null && currentRoute in tabRoutes[item.route].orEmpty()),
                                onClick = {
                                    navigateToTab(item.route)
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(item.icon),
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrandPrimary,
                                    selectedTextColor = BrandPrimary,
                                    indicatorColor = SuccessBg
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dasbor",
            modifier = Modifier.padding(padding)
        ) {
            composable("dasbor") {
                DasborScreen(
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
                    }
                )
            }

            composable("panen") {
                val penjualanViewModel: PenjualanViewModel = viewModel()
                PenjualanScreen(
                    viewModel = penjualanViewModel,
                    onNavigateToAdd = { navController.navigate("panen/form") },
                    onNavigateToEdit = { id -> navController.navigate("panen/form/$id") }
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
                    viewModel = perawatanViewModel,
                    onNavigateToAdd = { navController.navigate("lahan/form") },
                    onNavigateToEdit = { id -> navController.navigate("lahan/form/$id") }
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
                    viewModel = pupukMasukViewModel,
                    viewModelTerpakai = pupukTerpakaiViewModel,
                    selectedTab = pupukTab,
                    onTabSelected = { pupukTab = it },
                    onNavigateToAdd = { navController.navigate("pupuk/masuk/form") },
                    onNavigateToAddTerpakai = { navController.navigate("pupuk/terpakai/form") },
                    onNavigateToEdit = { id -> navController.navigate("pupuk/masuk/form/$id") },
                    onNavigateToEditTerpakai = { id -> navController.navigate("pupuk/terpakai/form/$id") }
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
                    viewModel = kepentinganViewModel,
                    onNavigateToAdd = { navController.navigate("kepentingan/form") },
                    onNavigateToEdit = { id -> navController.navigate("kepentingan/form/$id") }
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
                ExportScreen()
            }

            composable("menu/sinkronisasi") {
                SyncSettingsScreen()
            }

            composable("menu/kelola-user") {
                if (profile?.isSuperadmin == true) {
                    UserManagementScreen(profile = profile)
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable("menu/profil") {
                ProfileScreen(profile = profile, onProfileUpdated = onProfileUpdated)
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
