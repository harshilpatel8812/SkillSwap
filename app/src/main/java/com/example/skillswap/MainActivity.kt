package com.example.skillswap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.skillswap.ui.theme.SkillSwapTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // Draws the app behind the status bar for a modern look

        setContent {
            // SkillSwapTheme applies your app's global colors, typography, and shape styles
            SkillSwapTheme {
                // Scaffold provides a basic layout structure (handles top/bottom screen bounds)
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->

                    // navController is the "brain" that manages moving between screens
                    val navController = rememberNavController()

                    // NAVIGATION GRAPH (NavHost)
                    // We always start at "splash" so the app can check login state.
                    NavHost(
                        navController = navController,
                        startDestination = "splash",
                        modifier = Modifier.padding(innerPadding)
                    ) {

                        // 1. SPLASH SCREEN
                        composable("splash") {
                            SplashScreen(
                                onNavigateNext = {
                                    // After 1.5 seconds, check if someone is already logged in.
                                    if (FirebaseAuth.getInstance().currentUser != null) {
                                        // User is already logged in. Send them straight to the Dashboard.
                                        navController.navigate("home?isNewUser=false") {
                                            popUpTo("splash") { inclusive = true } // Remove splash from backstack
                                            launchSingleTop = true // Prevents duplicate screens
                                        }
                                    } else {
                                        // No user found. Send to the Welcome screen.
                                        navController.navigate("welcome") {
                                            popUpTo("splash") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }

                        // 2. WELCOME SCREEN
                        composable("welcome") {
                            WelcomeScreen(
                                onNavigateToLogin = {
                                    navController.navigate("login") { launchSingleTop = true }
                                },
                                onNavigateToRegister = {
                                    navController.navigate("register") { launchSingleTop = true }
                                }
                            )
                        }

                        // 3. LOGIN SCREEN
                        composable("login") {
                            LoginScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToRegister = {
                                    navController.navigate("register") { launchSingleTop = true }
                                },
                                onLoginSuccess = {
                                    // Returning user: Send to Dashboard and clear the back stack
                                    // so they can't press the back button to return to Log in.
                                    navController.navigate("home?isNewUser=false") {
                                        popUpTo("welcome") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // 4. REGISTER SCREEN
                        composable("register") {
                            RegisterScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onRegisterSuccess = {
                                    // New user: Send to Profile Setup first
                                    navController.navigate("profile") {
                                        popUpTo("welcome") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // 5. PROFILE SETUP SCREEN
                        composable("profile") {
                            ProfileScreen(
                                onProfileSaved = {
                                    // After saving profile, move to Skills Setup
                                    navController.navigate("skills") {
                                        popUpTo("profile") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // 6. SKILLS SETUP SCREEN
                        composable("skills") {
                            SkillsScreen(
                                onSkillsSaved = {
                                    // After saving skills, move to Dashboard as a NEW user
                                    navController.navigate("home?isNewUser=true") {
                                        popUpTo("skills") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // 7. HOME SCREEN (Main Container with Bottom Nav)
                        // We pass a boolean 'isNewUser' to change the welcome message on the dashboard.
                        // (e.g., "Welcome to SkillSwap!" vs "Welcome back!")
                        composable(
                            route = "home?isNewUser={isNewUser}",
                            arguments = listOf(navArgument("isNewUser") { type = NavType.BoolType })
                        ) { backStackEntry ->
                            val isNewUser = backStackEntry.arguments?.getBoolean("isNewUser") ?: false

                            MainContainer(
                                isNewUser = isNewUser,
                                onLogout = {
                                    // When logging out, clear the entire backstack (popUpTo(0))
                                    // and send the user back to the Welcome screen.
                                    navController.navigate("welcome") {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}