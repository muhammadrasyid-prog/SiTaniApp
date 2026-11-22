package com.example.sitani

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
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
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.SuccessBg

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

    val topBarTitle = navItems.firstOrNull { item ->
        currentRoute == item.route || currentRoute in tabRoutes[item.route].orEmpty()
    }?.title ?: when (currentRoute) {
        "menu/export" -> "Export Data"
        "menu/sinkronisasi" -> "Pengaturan"
        "menu/kelola-user" -> "Kelola User"
        "menu/profil" -> "Profil Saya"
        else -> "SITANI"
    }

    Scaffold(
        topBar = {
            SitaniTopBar(
                title = topBarTitle,
                profile = profile,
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
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                navItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route ||
                            (currentRoute != null && currentRoute in tabRoutes[item.route].orEmpty()),
                        onClick = {
                            if (currentRoute == item.route) return@NavigationBarItem
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(item.icon),
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandPrimary,
                            selectedTextColor = BrandPrimary,
                            indicatorColor = SuccessBg
                        )
                    )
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
                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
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
                ExportScreen(onBack = { navController.popBackStack() })
            }

            composable("menu/sinkronisasi") {
                SyncSettingsScreen(onBack = { navController.popBackStack() })
            }

            composable("menu/kelola-user") {
                if (profile?.isSuperadmin == true) {
                    UserManagementScreen(
                        profile = profile,
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable("menu/profil") {
                ProfileScreen(
                    profile = profile,
                    onProfileUpdated = onProfileUpdated,
                    onBack = { navController.popBackStack() }
                )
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
