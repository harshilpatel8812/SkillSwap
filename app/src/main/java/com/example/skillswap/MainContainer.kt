package com.example.skillswap

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@Composable
fun MainContainer(
    onLogout: () -> Unit
) {
    // A local NavController specifically for switching between the bottom tabs and screens
    val bottomNavController = rememberNavController()

    // Scaffold positions the bottom navigation bar at the bottom of the screen
    Scaffold(
        bottomBar = {
            // Observe the current route to highlight the active tab icon
            val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            // THE FIX: Hide the bottom bar if the current screen is the Chat screen.
            // This gives the keyboard full space to slide up smoothly.
            val showBottomBar = currentDestination?.route?.startsWith("chat") != true

            if (showBottomBar) {
                NavigationBar(
                    containerColor = Color.White
                ) {
                    // --- HOME TAB ---
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        selected = currentDestination?.hierarchy?.any { it.route == "home" } == true,
                        onClick = {
                            bottomNavController.navigate("home") {
                                popUpTo(bottomNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )

                    // --- MATCHES TAB ---
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Search, contentDescription = "Matches") },
                        label = { Text("Matches") },
                        selected = currentDestination?.hierarchy?.any { it.route == "matches" } == true,
                        onClick = {
                            bottomNavController.navigate("matches") {
                                popUpTo(bottomNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )

                    // --- REQUESTS TAB ---
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Mail, contentDescription = "Requests") },
                        label = { Text("Requests") },
                        selected = currentDestination?.hierarchy?.any { it.route == "requests" } == true,
                        onClick = {
                            bottomNavController.navigate("requests") {
                                popUpTo(bottomNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )

                    // --- LOGOUT BUTTON ---
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Person, contentDescription = "Logout") },
                        label = { Text("Logout") },
                        selected = false,
                        onClick = { onLogout() } // Triggers the logout callback passed from MainActivity
                    )
                }
            }
        }
    ) { innerPadding ->
        // The NavHost for the tabs and screens inside this container
        NavHost(
                navController = bottomNavController,
        startDestination = "home",
        // Instead of innerPadding, let's just pass the top padding to avoid the bottom gap
        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
        ) {
            composable("home") {
                HomeScreen(onLogout = onLogout)
            }

            composable("matches") {
                MatchesScreen()
            }

            // Requests Screen, with the Chat navigation attached
            composable("requests") {
                RequestsScreen(
                    onOpenChat = { requestId, senderName ->
                        bottomNavController.navigate("chat/$requestId/$senderName")
                    }
                )
            }

            // --- CHAT SCREEN ROUTE ---
            composable("chat/{requestId}/{senderName}") { backStackEntry ->
                val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
                val senderName = backStackEntry.arguments?.getString("senderName") ?: ""

                ChatScreen(
                    requestId = requestId,
                    otherPersonName = senderName,
                    onBack = { bottomNavController.popBackStack() }
                )
            }
        }
    }
}