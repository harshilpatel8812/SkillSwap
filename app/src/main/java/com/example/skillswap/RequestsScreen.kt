package com.example.skillswap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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

// Data class representing a request received from another user
data class SwapRequest(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val status: String = ""
)

// Data class to display sent requests nicely with the receiver's name
data class SentRequestDisplay(
    val id: String = "",
    val receiverName: String = "",
    val status: String = ""
)

@Composable
fun RequestsScreen(
    onOpenChat: (String, String) -> Unit
) {
    // 1. UI STATE VARIABLES
    // We use mutableStateListOf so the UI automatically updates when we add/remove items.
    val receivedRequests = remember { mutableStateListOf<SwapRequest>() }
    val sentRequests = remember { mutableStateListOf<SentRequestDisplay>() }

    var isLoading by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Received Tab, 1 = Sent Tab

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // 2. REAL-TIME DATA LISTENERS
    // This block runs once when the screen opens and sets up two live listeners.
    LaunchedEffect(Unit) {
        if (currentUser != null) {

            // Listener 1: Requests I received
            db.collection("requests")
                .whereEqualTo("receiverId", currentUser.uid)
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null) {
                        receivedRequests.clear()
                        for (document in snapshot) {
                            val req = document.toObject(SwapRequest::class.java)
                            receivedRequests.add(req.copy(id = document.id))
                        }
                    }
                }

            // Listener 2: Requests I sent
            db.collection("requests")
                .whereEqualTo("senderId", currentUser.uid)
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null) {
                        sentRequests.clear()
                        for (document in snapshot) {
                            val receiverId = document.getString("receiverId") ?: ""
                            val status = document.getString("status") ?: "pending"
                            val docId = document.id

                            // We need to fetch the receiver's name to display it nicely
                            db.collection("users").document(receiverId).get().addOnSuccessListener { userDoc ->
                                val receiverName = userDoc.getString("name") ?: "Unknown User"
                                // Prevent duplicates in the list
                                if (sentRequests.none { it.id == docId }) {
                                    sentRequests.add(SentRequestDisplay(docId, receiverName, status))
                                }
                            }
                        }
                        isLoading = false
                    }
                }
        }
    }

    // 3. HELPER FUNCTIONS
    // This updates the status of a request (e.g., from "pending" to "accepted")
    fun updateRequestStatus(requestId: String, newStatus: String) {
        db.collection("requests").document(requestId)
            .update("status", newStatus)
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // 4. MAIN UI LAYOUT
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Screen Header
                Text(
                    text = "Requests",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // CUSTOM TAB SWITCHER
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Received Tab Button
                    Button(
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == 0) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    ) {
                        Text("Received", color = if (selectedTab == 0) Color(0xFF673AB7) else Color.White)
                    }
                    // Sent Tab Button
                    Button(
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == 1) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    ) {
                        Text("Sent", color = if (selectedTab == 1) Color(0xFF673AB7) else Color.White)
                    }
                }

                // TAB 1: RECEIVED REQUESTS
                if (selectedTab == 0) {
                    if (receivedRequests.isEmpty()) {
                        Text("You have no new requests.", color = Color.White)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(receivedRequests) { request ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "Request from: ${request.senderName}",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF673AB7)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Status: ${request.status.uppercase()}", color = Color.Gray)

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // If the request is pending, show Accept/Decline buttons
                                        if (request.status == "pending") {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { updateRequestStatus(request.id, "accepted") },
                                                    modifier = Modifier.weight(1f),
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                                                ) { Text("Accept") }

                                                Button(
                                                    onClick = { updateRequestStatus(request.id, "declined") },
                                                    modifier = Modifier.weight(1f),
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                                                ) { Text("Decline") }
                                            }
                                        }
                                        // If it's already accepted, show the Open Chat button
                                        else if (request.status == "accepted") {
                                            Button(
                                                onClick = { onOpenChat(request.id, request.senderName) },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                                            ) {
                                                Text("Open Chat")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // TAB 2: SENT REQUESTS
                else {
                    if (sentRequests.isEmpty()) {
                        Text("You haven't sent any requests yet.", color = Color.White)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(sentRequests) { request ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "Sent to: ${request.receiverName}",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF673AB7)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Color-code the status text for quick reading
                                        val statusColor = when (request.status) {
                                            "accepted" -> Color(0xFF4CAF50) // Green
                                            "declined" -> Color(0xFFF44336) // Red
                                            else -> Color(0xFFFFA000) // Orange (pending)
                                        }

                                        Text(
                                            text = "Status: ${request.status.uppercase()}",
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // If pending, allow the sender to withdraw the request
                                        if (request.status == "pending") {
                                            TextButton(
                                                onClick = {
                                                    db.collection("requests").document(request.id).delete()
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                                            ) {
                                                Text("Withdraw Request", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        // If accepted, allow the sender to open the chat
                                        else if (request.status == "accepted") {
                                            Button(
                                                onClick = { onOpenChat(request.id, request.receiverName) },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                                            ) {
                                                Text("Open Chat")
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
}