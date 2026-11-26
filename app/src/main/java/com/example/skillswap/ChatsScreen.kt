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

// Data class representing a chat in the list (not a single message, but the whole conversation)
data class ActiveChat(
    val requestId: String = "", // The ID of the accepted swap request
    val otherPersonName: String = "",
    val otherPersonImage: String = "", // Base64 string for the profile picture
    val unreadCount: Int = 0, // Number of unread messages in this chat
    val isTyping: Boolean = false // True if the other person is currently typing
)

@Composable
fun ChatsScreen(
    onOpenChat: (String, String) -> Unit // Callback to navigate to the specific Chat Screen
) {
    // We use mutableStateListOf so the UI updates automatically when we add/remove chats
    val chatList = remember { mutableStateListOf<ActiveChat>() }
    var isLoading by remember { mutableStateOf(true) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // REAL-TIME LISTENER FOR ACTIVE CHATS
    LaunchedEffect(Unit) {
        if (currentUser != null) {
            // Listen for any request where the status is "accepted"
            db.collection("requests")
                .whereEqualTo("status", "accepted")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        chatList.clear()
                        for (document in snapshot) {
                            val senderId = document.getString("senderId") ?: ""
                            val receiverId = document.getString("receiverId") ?: ""

                            // Make sure the current user is either the sender or receiver of this request
                            if (senderId == currentUser.uid || receiverId == currentUser.uid) {
                                val otherId = if (senderId == currentUser.uid) receiverId else senderId

                                // Fetch the other person's profile details (Name and Picture)
                                db.collection("users").document(otherId).get().addOnSuccessListener { userDoc ->
                                    val name = userDoc.getString("name") ?: "Unknown User"
                                    val imageString = userDoc.getString("profileImage") ?: ""
                                    val isTyping = document.getBoolean("typing_status") ?: false

                                    // Count how many messages in this chat are unread
                                    db.collection("requests").document(document.id).collection("messages")
                                        .whereEqualTo("isRead", false).get().addOnSuccessListener { msgSnapshot ->
                                            var unread = 0
                                            for (msg in msgSnapshot) {
                                                // Don't count our own messages as unread
                                                if (msg.getString("senderId") != currentUser.uid) unread++
                                            }

                                            // Prevent duplicates in the list
                                            if (chatList.none { it.requestId == document.id }) {
                                                chatList.add(ActiveChat(document.id, name, imageString, unread, isTyping))
                                            } else {
                                                // If the chat is already in the list, update its data (like typing status or unread count)
                                                val index = chatList.indexOfFirst { it.requestId == document.id }
                                                chatList[index] = ActiveChat(document.id, name, imageString, unread, isTyping)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text(
                    text = "My Chats",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (chatList.isEmpty()) {
                    Text("No active chats yet. Accept a request to start chatting!", color = Color.White)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chatList) { chat ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(chat.requestId, chat.otherPersonName) }, // Opens the chat when tapped
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Display the profile image (decoding Base64 back to an image)
                                    if (chat.otherPersonImage.isNotEmpty()) {
                                        val imageBytes = Base64.decode(chat.otherPersonImage, Base64.DEFAULT)
                                        val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                        Image(
                                            bitmap = decodedImage.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(50.dp).clip(CircleShape)
                                        )
                                    } else {
                                        // Fallback if they don't have a profile picture
                                        Box(
                                            modifier = Modifier.size(50.dp).background(Color(0xFF673AB7).copy(alpha = 0.1f), shape = CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF673AB7))
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(chat.otherPersonName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF673AB7))
                                        // Display "Typing..." if the other user is currently typing
                                        if (chat.isTyping) {
                                            Text("Typing...", color = Color(0xFF4CAF50), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Show a red unread message badge if there are new messages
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