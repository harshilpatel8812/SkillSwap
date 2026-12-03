package com.example.skillswap

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun MainContainer(
    isNewUser: Boolean,
    onLogout: () -> Unit
) {
    // 1. NAVIGATION & UI STATE
    // This controller manages moving between the bottom tabs
    val bottomNavController = rememberNavController()

    // Tracks if the logout confirmation popup is showing
    var showLogoutDialog by remember { mutableStateOf(false) }

    // Tracks the number of pending swap requests to show a red badge on the Requests tab
    var pendingRequestsCount by remember { mutableIntStateOf(0) }

    // Tracks the number of unread messages to show a red badge on the Chats tab
    var unreadMessagesCount by remember { mutableIntStateOf(0) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // 2. REAL-TIME BADGE: PENDING REQUESTS
    // We listen to Firestore continuously. Whenever a new request is received,
    // this updates the 'pendingRequestsCount' which redraws the badge.
    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            db.collection("requests")
                .whereEqualTo("receiverId", currentUser.uid)
                .whereEqualTo("status", "pending")
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null) {
                        pendingRequestsCount = snapshot.size()
                    }
                }
        }
    }

    // 3. REAL-TIME BADGE: UNREAD MESSAGES
    // This is a bit more complex. We loop through all accepted chats,
    // and check the 'messages' sub-collection for any messages where 'isRead' is false.
    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            db.collection("requests")
                .whereEqualTo("status", "accepted")
                .addSnapshotListener { receivedSnapshot, error ->
                    if (error == null && receivedSnapshot != null) {
                        var totalUnread = 0
                        var requestsProcessed = 0
                        val requests = receivedSnapshot.documents

                        if (requests.isEmpty()) {
                            unreadMessagesCount = 0
                        } else {
                            for (request in requests) {
                                val requestId = request.id
                                val senderId = request.getString("senderId") ?: ""
                                val receiverId = request.getString("receiverId") ?: ""

                                // Ensure this chat actually belongs to the current user
                                if (senderId == currentUser.uid || receiverId == currentUser.uid) {
                                    db.collection("requests").document(requestId).collection("messages")
                                        .whereEqualTo("isRead", false)
                                        .get()
                                        .addOnSuccessListener { messagesSnapshot ->
                                            for (message in messagesSnapshot.documents) {
                                                // Only count messages NOT sent by us
                                                if (message.getString("senderId") != currentUser.uid) {
                                                    totalUnread++
                                                }
                                            }
                                            requestsProcessed++
                                            // Once we've checked all chats, update the state
                                            if (requestsProcessed == requests.size) {
                                                unreadMessagesCount = totalUnread
                                            }
                                        }
                                } else {
                                    requestsProcessed++
                                    if (requestsProcessed == requests.size) unreadMessagesCount = totalUnread
                                }
                            }
                        }
                    }
                }
        }
    }

    // 4. LOGOUT CONFIRMATION DIALOG
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out") },
            text = { Text("Are you sure you want to log out of SkillSwap?") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text("Yes, Log Out", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    // 5. MAIN APP SCAFFOLD & BOTTOM NAVIGATION
    Scaffold(
        bottomBar = {
            // We check the current route to figure out if we should hide the bottom bar.
            // It's hidden on the Chat screen, Edit Profile, and Edit Skills to give more screen space.
            val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            val showBottomBar = currentDestination?.route?.startsWith("chat/") != true &&
                    currentDestination?.route != "edit_profile" &&
                    currentDestination?.route != "edit_skills"

            if (showBottomBar) {
                NavigationBar(containerColor = Color.White) {

                    // HOME TAB
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        selected = currentDestination?.hierarchy?.any { it.route == "home" } == true,
                        onClick = {
                            // Standard navigation setup to prevent the backstack from growing infinitely
                            bottomNavController.navigate("home") {
                                popUpTo(bottomNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )

                    // MATCHES TAB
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

                    // REQUESTS TAB
                    NavigationBarItem(
                        icon = {
                            if (pendingRequestsCount > 0) {
                                BadgedBox(badge = { Badge(containerColor = Color.Red) { Text(pendingRequestsCount.toString(), color = Color.White) } }) {
                                    Icon(Icons.Filled.Mail, contentDescription = "Requests")
                                }
                            } else {
                                Icon(Icons.Filled.Mail, contentDescription = "Requests")
                            }
                        },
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

                    // CHATS TAB
                    NavigationBarItem(
                        icon = {
                            if (unreadMessagesCount > 0) {
                                BadgedBox(badge = { Badge(containerColor = Color.Red) { Text(unreadMessagesCount.toString(), color = Color.White) } }) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Chats")
                                }
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Chats")
                            }
                        },
                        label = { Text("Chats") },
                        selected = currentDestination?.hierarchy?.any { it.route == "chats" } == true,
                        onClick = {
                            bottomNavController.navigate("chats") {
                                popUpTo(bottomNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )

                    // PROFILE TAB
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                        label = { Text("Profile") },
                        selected = currentDestination?.hierarchy?.any { it.route == "my_profile" } == true,
                        onClick = {
                            bottomNavController.navigate("my_profile") {
                                popUpTo(bottomNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        // 6. INNER NAVIGATION GRAPH
        NavHost(
            navController = bottomNavController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            // Dashboard
            composable("home") {
                HomeScreen(
                    isNewUser = isNewUser,
                    onLogout = onLogout,
                    onEditProfile = { bottomNavController.navigate("edit_profile") { launchSingleTop = true } },
                    onEditSkills = { bottomNavController.navigate("edit_skills") { launchSingleTop = true } }
                )
            }

            // Profile Screen (Read-only view)
            composable("my_profile") {
                MyProfileScreen(
                    onEditProfile = { bottomNavController.navigate("edit_profile") { launchSingleTop = true } },
                    onEditSkills = { bottomNavController.navigate("edit_skills") { launchSingleTop = true } },
                    onLogout = onLogout
                )
            }

            // Edit Profile Screen
            composable("edit_profile") {
                ProfileScreen(
                    isEditing = true,
                    onProfileSaved = {
                        // If the user was deleted, log them out. Otherwise, go back.
                        if (FirebaseAuth.getInstance().currentUser == null) onLogout()
                        else bottomNavController.popBackStack()
                    }
                )
            }

            // Edit Skills Screen
            composable("edit_skills") {
                SkillsScreen(isEditing = true, onSkillsSaved = { bottomNavController.popBackStack() })
            }

            // Matches Screen
            composable("matches") {
                MatchesScreen(
                    onOpenChat = { requestId, senderName ->
                        bottomNavController.navigate("chat/$requestId/$senderName") { launchSingleTop = true }
                    }
                )
            }

            // Requests Screen
            composable("requests") {
                RequestsScreen(
                    onOpenChat = { requestId, senderName ->
                        bottomNavController.navigate("chat/$requestId/$senderName") { launchSingleTop = true }
                    }
                )
            }

            // Chats List Screen
            composable("chats") {
                ChatsScreen(
                    onOpenChat = { requestId, senderName ->
                        bottomNavController.navigate("chat/$requestId/$senderName") { launchSingleTop = true }
                    }
                )
            }

            // Individual Chat Screen
            composable("chat/{requestId}/{senderName}") { backStackEntry ->
                val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
                val senderName = backStackEntry.arguments?.getString("senderName") ?: ""
                ChatScreen(
                    requestId = requestId,
                    otherPersonName = senderName,
                    onBack = { bottomNavController.popBackStack() },
                    onMessageSeen = { unreadMessagesCount = 0 } // Clears the red badge instantly
                )
            }
        }
    }
}