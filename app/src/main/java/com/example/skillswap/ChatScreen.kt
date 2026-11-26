package com.example.skillswap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

data class Message(
    val senderId: String = "",
    val text: String = ""
)

@Composable
fun ChatScreen(
    requestId: String,
    otherPersonName: String,
    onBack: () -> Unit
) {
    var messageText by remember { mutableStateOf("") }
    var messagesList by remember { mutableStateOf<List<Message>>(emptyList()) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    LaunchedEffect(requestId) {
        db.collection("requests").document(requestId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val fetchedMessages = mutableListOf<Message>()
                    for (doc in snapshot.documents) {
                        val msg = doc.toObject(Message::class.java)
                        if (msg != null) {
                            fetchedMessages.add(msg)
                        }
                    }
                    messagesList = fetchedMessages
                }
            }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // The main column fills the screen
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {

        // --- TOP BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = Color.White, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Chat with $otherPersonName",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- MESSAGES LIST ---
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messagesList) { message ->
                val isMine = message.senderId == currentUser?.uid

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMine) Color.White else Color(0xFFE1BEE7)
                        ),
                        modifier = Modifier.widthIn(max = 250.dp)
                    ) {
                        Text(
                            text = message.text,
                            modifier = Modifier.padding(12.dp),
                            color = if (isMine) Color(0xFF673AB7) else Color.Black
                        )
                    }
                }
            }
        }

        // --- INPUT FIELD & SEND BUTTON ---
        // We remove the global bottom padding here and let the imePadding handle the spacing
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 8.dp) // Only 8dp vertical padding for a tight fit
                .imePadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = { Text("Type a message...") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = {
                    if (messageText.isNotBlank() && currentUser != null) {
                        val newMessage = hashMapOf(
                            "senderId" to currentUser.uid,
                            "text" to messageText,
                            "timestamp" to System.currentTimeMillis()
                        )

                        db.collection("requests").document(requestId)
                            .collection("messages")
                            .add(newMessage)
                            .addOnSuccessListener {
                                messageText = ""
                            }
                    }
                },
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(50))
                    .size(48.dp)
            ) {
                Icon(Icons.Filled.Send, contentDescription = "Send", tint = Color(0xFF673AB7))
            }
        }
    }
}