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

data class SwapRequest(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val status: String = ""
)

@Composable
fun RequestsScreen(
    onOpenChat: (String, String) -> Unit // Passes requestId and senderName to the Chat screen
) {
    var requestList by remember { mutableStateOf<List<SwapRequest>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    LaunchedEffect(Unit) {
        if (currentUser != null) {
            db.collection("requests")
                .whereEqualTo("receiverId", currentUser.uid)
                .get()
                .addOnSuccessListener { result ->
                    val fetchedRequests = mutableListOf<SwapRequest>()
                    for (document in result) {
                        val req = document.toObject(SwapRequest::class.java)
                        fetchedRequests.add(req.copy(id = document.id))
                    }
                    requestList = fetchedRequests
                    isLoading = false
                }
        }
    }

    fun updateRequestStatus(requestId: String, newStatus: String) {
        db.collection("requests").document(requestId)
            .update("status", newStatus)
            .addOnSuccessListener {
                requestList = requestList.map {
                    if (it.id == requestId) it.copy(status = newStatus) else it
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Your Requests",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (requestList.isEmpty()) {
                    Text("You have no new requests.", color = Color.White)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(requestList) { request ->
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
                                    } else if (request.status == "accepted") {
                                        // Show Chat button if accepted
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
        }
    }
}