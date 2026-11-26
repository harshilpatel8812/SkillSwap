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
    // This local nav controller handles navigating between the bottom navigation tabs
    val bottomNavController = rememberNavController()

    // UI State
    var showLogoutDialog by remember { mutableStateOf(false) }
    var pendingRequestsCount by remember { mutableIntStateOf(0) }
    var unreadMessagesCount by remember { mutableIntStateOf(0) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // LISTEN FOR PENDING REQUESTS
    // This updates the red badge on the Requests tab in real-time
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

    // LISTEN FOR UNREAD MESSAGES
    // This loops through all accepted requests and checks the sub-collection for unread messages
    // to update the red badge on the Chats tab.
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

                                // Make sure we only count chats that belong to us
                                if (senderId == currentUser.uid || receiverId == currentUser.uid) {
                                    db.collection("requests").document(requestId).collection("messages")
                                        .whereEqualTo("isRead", false)
                                        .get()
                                        .addOnSuccessListener { messagesSnapshot ->
                                            for (message in messagesSnapshot.documents) {
                                                // Don't count our own sent messages as unread
                                                if (message.getString("senderId") != currentUser.uid) {
                                                    totalUnread++
                                                }
                                            }
                                            requestsProcessed++
                                            // Once all requests have been checked, update the badge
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

    // LOGOUT CONFIRMATION DIALOG
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out") },
            text = { Text("Are you sure you want to log out of SkillSwap?") },
            confirmButton = {
                TextButton(onClick = { showLogoutDialog = false; onLogout() }) {
                    Text("Yes, Log Out", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel", color = Color.Gray) }
            }
        )
    }

    // MAIN APP SCAFFOLD
    Scaffold(
        bottomBar = {
            val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            // We hide the bottom navigation bar on the Chat, Edit Profile, and Edit Skills screens
            // to give the user more screen space and a cleaner typing experience.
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

                    // REQUESTS TAB (With Badge)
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

                    // CHATS TAB (With Badge)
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

                    // LOGOUT TAB
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Person, contentDescription = "Logout") },
                        label = { Text("Logout") },
                        selected = false,
                        onClick = { showLogoutDialog = true }
                    )
                }
            }
        }
    ) { innerPadding ->
        // This NavHost handles the screens inside the tabs
        NavHost(
            navController = bottomNavController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            // Home Dashboard
            composable("home") {
                HomeScreen(
                    isNewUser = isNewUser,
                    onLogout = onLogout,
                    onEditProfile = { bottomNavController.navigate("edit_profile") },
                    onEditSkills = { bottomNavController.navigate("edit_skills") }
                )
            }

            // Edit Profile
            composable("edit_profile") {
                ProfileScreen(
                    isEditing = true,
                    onProfileSaved = {
                        // If the user deleted their account, log them out
                        if (FirebaseAuth.getInstance().currentUser == null) onLogout()
                        else bottomNavController.popBackStack()
                    }
                )
            }

            // Edit Skills
            composable("edit_skills") {
                SkillsScreen(isEditing = true, onSkillsSaved = { bottomNavController.popBackStack() })
            }

            // Discover Students
            composable("matches") { MatchesScreen() }

            // Received & Sent Requests
            composable("requests") {
                RequestsScreen(
                    onOpenChat = { requestId, senderName ->
                        bottomNavController.navigate("chat/$requestId/$senderName")
                    }
                )
            }

            // Active Chats List
            composable("chats") {
                ChatsScreen(
                    onOpenChat = { requestId, senderName ->
                        bottomNavController.navigate("chat/$requestId/$senderName")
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
                    onMessageSeen = { unreadMessagesCount = 0 } // Instantly clear the badge when a chat is opened
                )
            }
        }
    }
}