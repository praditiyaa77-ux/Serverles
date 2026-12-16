package com.emy.botserver.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.emy.botserver.AppContainer
import com.emy.botserver.R
import com.emy.botserver.ui.screens.*
import com.emy.botserver.ui.theme.EmyColors

private enum class Tab(val route: String, val label: String, val icon: Int) {
    Dashboard("dashboard", "Beranda", R.drawable.ic_dashboard),
    Bots("bots", "Bot", R.drawable.ic_bot),
    Terminal("terminal", "Terminal", R.drawable.ic_terminal),
    Files("files", "Files", R.drawable.ic_folder),
    Settings("settings", "Pengaturan", R.drawable.ic_settings),
}

private val settingsSubRoutes = setOf("monitoring", "backup", "about")

@Composable
fun EmyRoot(container: AppContainer) {
    val nav = rememberNavController()
    val factory = remember { VmFactory(container) }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { t ->
                    val selected = route == t.route || (t == Tab.Bots && route == "wa/{id}") || (t == Tab.Settings && route in settingsSubRoutes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { nav.goTab(t.route) },
                        icon = { Ic(t.icon, t.label) },
                        label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmyColors.Cyan, selectedTextColor = EmyColors.Cyan,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = Tab.Dashboard.route, modifier = Modifier.padding(pad)) {
            composable("dashboard") {
                DashboardScreen(viewModel(factory = factory), onOpenBots = { nav.goTab("bots") })
            }
            composable("bots") { BotsScreen(viewModel(factory = factory), onPair = { nav.navigate("wa/$it") }) }
            composable("wa/{id}") { e ->
                e.arguments?.getString("id")?.toLongOrNull()?.let { WaScreen(container.wa, it) { nav.popBackStack() } }
            }
            composable("terminal") {
                PendingFeature("Terminal", "tahap 7", detail = "Terminal per bot dengan input perintah, riwayat, dan output real-time belum dibuat. Eksekusi perintah akan dibatasi pada direktori bot dan sandbox aplikasi.")
            }
            composable("files") {
                PendingFeature("File Manager", "tahap 7", detail = "Navigasi direktori, rename, copy/move, import/export, dan editor teks belum dibuat. Akses akan dibatasi ke direktori aplikasi dengan proteksi path traversal.")
            }
            composable("settings") { SettingsScreen(onNavigate = { nav.navigate(it) }) }
            composable("monitoring") {
                PendingFeature("Monitoring", "tahap 8", onBack = { nav.popBackStack() }, detail = "Grafik riwayat CPU/RAM dan riwayat error belum dibuat. Nilai langsung sudah tampil di Beranda.")
            }
            composable("backup") {
                PendingFeature("Backup & Restore", "tahap 8", onBack = { nav.popBackStack() }, detail = "Backup/restore konfigurasi dan manajemen ZIP belum dibuat.")
            }
            composable("about") { AboutScreen(onBack = { nav.popBackStack() }) }
        }
    }
}

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
