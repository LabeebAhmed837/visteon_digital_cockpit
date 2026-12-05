
package com.example.visteondigitalcockpit.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

import com.example.visteondigitalcockpit.ui.screens.HomeScreen
import com.example.visteondigitalcockpit.ui.screens.NavigationScreen
import com.example.visteondigitalcockpit.ui.screens.MusicScreen
import com.example.visteondigitalcockpit.ui.screens.CallsScreen
import com.example.visteondigitalcockpit.ui.screens.SettingsScreen


sealed class CockpitScreen(
    val route: String,
    val title: String
) {
    data object Home : CockpitScreen("home", "Home")
    data object Navigation : CockpitScreen("navigation", "Navigation")
    data object Music : CockpitScreen("music", "Music")
    data object Calls : CockpitScreen("calls", "Calls")
    data object Settings : CockpitScreen("settings", "Settings")
}

@Composable
fun CockpitNavigation() {

    val navController = rememberNavController()

    val screens = listOf(
        CockpitScreen.Home,
        CockpitScreen.Navigation,
        CockpitScreen.Music,
        CockpitScreen.Calls,
        CockpitScreen.Settings
    )

    val currentRoute =
        navController.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = androidx.compose.ui.graphics.Color(0xFF122235)
            ) {
                screens.forEach { screen ->

                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            when (screen) {
                                CockpitScreen.Home ->
                                    Icon(Icons.Default.Home, contentDescription = "Home")

                                CockpitScreen.Navigation ->
                                    Icon(Icons.Default.Map, contentDescription = "Navigation")

                                CockpitScreen.Music ->
                                    Icon(Icons.Default.MusicNote, contentDescription = "Music")

                                CockpitScreen.Calls ->
                                    Icon(Icons.Default.Call, contentDescription = "Calls")

                                CockpitScreen.Settings ->
                                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                        },
                        label = { Text(screen.title) }
                    )
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = CockpitScreen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {

            composable(CockpitScreen.Home.route) {
                HomeScreen()
            }

            composable(CockpitScreen.Navigation.route) {
                NavigationScreen()
            }

            composable(CockpitScreen.Music.route) {
                MusicScreen()
            }

            composable(CockpitScreen.Calls.route) {
                CallsScreen()
            }

            composable(CockpitScreen.Settings.route) {
                SettingsScreen()
            }
        }
    }
}
