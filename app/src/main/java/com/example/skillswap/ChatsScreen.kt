package com.example.skillswap

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// A simple blueprint to hold the data for each active chat conversation in the list.
data class ActiveChat(
    val requestId: String = "", // The ID of the accepted swap request (used as Chat Room ID)
    val otherPersonName: String = "",
    val otherPersonImage: String = "", // Base64 string for their profile picture
    val unreadCount: Int = 0, // Number of unread messages
    val isTyping: Boolean = false // True if they are currently typing
)

@Composable
fun ChatsScreen(
    onOpenChat: (String, String) -> Unit // Callback to navigate to the individual Chat Screen
) {
    // We use mutableStateListOf so that if we add/remove a chat, the UI updates automatically.
    val chatList = remember { mutableStateListOf<ActiveChat>() }
    var isLoading by remember { mutableStateOf(true) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // REAL-TIME LISTENER FOR ACTIVE CHATS
    LaunchedEffect(Unit) {
        if (currentUser != null) {
            // Listen to any request where the status has been accepted
            db.collection("requests")
                .whereEqualTo("status", "accepted")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        chatList.clear()

                        for (document in snapshot) {
                            val senderId = document.getString("senderId") ?: ""
                            val receiverId = document.getString("receiverId") ?: ""

                            // Only show chats that belong to the current user
                            if (senderId == currentUser.uid || receiverId == currentUser.uid) {
                                val otherId = if (senderId == currentUser.uid) receiverId else senderId
                                val requestId = document.id

                                // Fetch the other person's details from the 'users' collection
                                db.collection("users").document(otherId).get().addOnSuccessListener { userDoc ->
                                    val name = userDoc.getString("name") ?: "Unknown User"
                                    val imageString = userDoc.getString("profileImage") ?: ""

                                    // Count how many unread messages we have from them
                                    db.collection("requests").document(requestId).collection("messages")
                                        .whereEqualTo("isRead", false).get().addOnSuccessListener { msgSnapshot ->
                                            var unread = 0
                                            for (msg in msgSnapshot) {
                                                if (msg.getString("senderId") != currentUser.uid) unread++
                                            }

                                            // We also add a live listener to the REQUEST DOCUMENT itself.
                                            // This allows the "Typing..." text to update in real-time without
                                            // having to leave and re-enter the screen.
                                            db.collection("requests").document(requestId)
                                                .addSnapshotListener { reqSnapshot, _ ->
                                                    if (reqSnapshot != null) {
                                                        val isTyping = reqSnapshot.getBoolean("typing_status") ?: false

                                                        val newChat = ActiveChat(requestId, name, imageString, unread, isTyping)

                                                        // Update the list. If it exists, replace it. If not, add it.
                                                        val index = chatList.indexOfFirst { it.requestId == requestId }
                                                        if (index != -1) {
                                                            chatList[index] = newChat
                                                        } else {
                                                            chatList.add(newChat)
                                                        }

                                                        // Optional: Sort so chats with unread messages appear at the top
                                                        chatList.sortByDescending { it.unreadCount }
                                                    }
                                                }
                                        }
                                }
                            }
                        }
                        isLoading = false
                    }
                }
        }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // MAIN UI LAYOUT
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {

                // Screen Header
                Text(
                    text = "My Chats",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Empty State
                if (chatList.isEmpty()) {
                    Text("No active chats yet. Accept a request to start chatting!", color = Color.White)
                } else {
                    // List of active chats
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chatList) { chat ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(chat.requestId, chat.otherPersonName) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Profile Picture (Decoded from Base64)
                                    if (chat.otherPersonImage.isNotEmpty()) {
                                        val imageBytes = Base64.decode(chat.otherPersonImage, Base64.DEFAULT)
                                        val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                        Image(
                                            bitmap = decodedImage.asImageBitmap(),
                                            contentDescription = "Profile Picture",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(50.dp).clip(CircleShape)
                                        )
                                    } else {
                                        // Fallback icon if no image was uploaded
                                        Box(
                                            modifier = Modifier.size(50.dp).background(Color(0xFF673AB7).copy(alpha = 0.1f), shape = CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF673AB7))
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    // Name and Typing Status
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(chat.otherPersonName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF673AB7))

                                        if (chat.isTyping) {
                                            Text("Typing...", color = Color(0xFF4CAF50), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Unread Message Badge
                                    if (chat.unreadCount > 0) {
                                        Badge(containerColor = Color.Red) {
                                            Text(chat.unreadCount.toString(), color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}