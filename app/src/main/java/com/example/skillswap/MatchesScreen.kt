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

// Data class to map the Firestore document into a Kotlin object
data class Student(
    val id: String = "",
    val name: String = "",
    val bio: String = ""
)

@Composable
fun MatchesScreen() {
    // State to hold the list of students fetched from the database
    var studentsList by remember { mutableStateOf<List<Student>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // State to show a temporary success message when a request is sent
    var requestSentMessage by remember { mutableStateOf<String?>(null) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // Fetch users from Firestore when the screen loads
    LaunchedEffect(Unit) {
        db.collection("users").get()
            .addOnSuccessListener { result ->
                val fetchedStudents = mutableListOf<Student>()
                for (document in result) {
                    val student = document.toObject(Student::class.java)

                    // Filter out the currently logged-in user so they don't see themselves
                    if (student.id != currentUser?.uid) {
                        fetchedStudents.add(student.copy(id = document.id))
                    }
                }
                studentsList = fetchedStudents
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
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
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Discover Students",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Show success message if a request was sent
                if (requestSentMessage != null) {
                    Text(
                        text = requestSentMessage!!,
                        color = Color(0xFFA5D6A7),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(studentsList) { student ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = student.name,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF673AB7)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = student.bio,
                                    fontSize = 14.sp,
                                    color = Color.DarkGray
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Request Swap Button
                                Button(
                                    onClick = {
                                        if (currentUser != null) {
                                            // Fetch the sender's profile from Firestore to get their real name
                                            db.collection("users").document(currentUser.uid).get()
                                                .addOnSuccessListener { document ->
                                                    // Get the name, or fallback to "Unknown Student" if not found
                                                    val senderName = document.getString("name") ?: "Unknown Student"

                                                    // Create the request object with the correct name
                                                    val requestData = hashMapOf(
                                                        "senderId" to currentUser.uid,
                                                        "senderName" to senderName,
                                                        "receiverId" to student.id,
                                                        "status" to "pending"
                                                    )

                                                    // Save the request to the "requests" collection
                                                    db.collection("requests").add(requestData)
                                                        .addOnSuccessListener {
                                                            requestSentMessage = "Request sent to ${student.name}!"
                                                        }
                                                }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Request Swap", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}