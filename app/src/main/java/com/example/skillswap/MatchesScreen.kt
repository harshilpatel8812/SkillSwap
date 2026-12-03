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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.material.icons.automirrored.filled.Chat

// Data classes for Firestore mapping
data class Student(
    val id: String = "",
    val name: String = "",
    val bio: String = "",
    val profileImage: String = "",
    val skillsToTeach: List<String> = emptyList(),
    val skillsToLearn: List<String> = emptyList()
)

data class Review(
    val rating: Int = 0,
    val reviewText: String = "",
    val reviewerName: String = "Student"
)

// Data class to hold the ID and Status of a request we sent
data class SentRequestInfo(
    val requestId: String = "",
    val status: String = ""
)

@Composable
fun MatchesScreen(
    onOpenChat: (String, String) -> Unit // Callback to open chat directly from Matches
) {
    // 1. UI STATE VARIABLES
    var studentsList by remember { mutableStateOf<List<Student>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    // Map to store request IDs and their statuses (pending, accepted, declined)
    var sentRequestsMap by remember { mutableStateOf<Map<String, SentRequestInfo>>(emptyMap()) }
    var isRefreshing by remember { mutableStateOf(false) }

    // State for the Profile Popup Dialog
    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var studentReviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // 2. FETCHING DATA
    fun loadData() {
        // 1. Fetch all students from Firestore
        db.collection("users").get().addOnSuccessListener { result ->
            val fetchedStudents = mutableListOf<Student>()
            for (document in result) {
                val student = document.toObject(Student::class.java)
                // Don't show the current user in the list
                if (student.id != currentUser?.uid) {
                    fetchedStudents.add(student.copy(id = document.id))
                }
            }
            studentsList = fetchedStudents
            isLoading = false
            isRefreshing = false
        }

        // 2. Listen for our SENT requests in real-time
        // This allows the button to instantly update if the other person accepts the request.
        if (currentUser != null) {
            db.collection("requests")
                .whereEqualTo("senderId", currentUser.uid)
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null) {
                        val newMap = mutableMapOf<String, SentRequestInfo>()
                        for (document in snapshot) {
                            val receiverId = document.getString("receiverId") ?: ""
                            val status = document.getString("status") ?: "pending"
                            newMap[receiverId] = SentRequestInfo(document.id, status)
                        }
                        sentRequestsMap = newMap
                    }
                }
        }
    }

    LaunchedEffect(Unit) { loadData() }

    // 3. SEARCH FILTERING
    val filteredStudents = studentsList.filter { student ->
        searchQuery.isBlank() ||
                student.name.contains(searchQuery, ignoreCase = true) ||
                student.skillsToTeach.any { it.contains(searchQuery, ignoreCase = true) } ||
                student.skillsToLearn.any { it.contains(searchQuery, ignoreCase = true) }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // 4. PROFILE & REVIEWS DIALOG
    if (showProfileDialog && selectedStudent != null) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(selectedStudent!!.name) },
            text = {
                Column {
                    Text(selectedStudent!!.bio, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Reviews:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (studentReviews.isEmpty()) {
                        Text("No reviews yet.", color = Color.Gray)
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                            items(studentReviews) { review ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        // Display stars
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            repeat(review.rating) {
                                                Icon(Icons.Filled.Star, contentDescription = "Star", tint = Color(0xFFFFA000), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(review.reviewText, fontSize = 14.sp)
                                        Text("- ${review.reviewerName}", fontSize = 12.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showProfileDialog = false }) { Text("Close") }
            }
        )
    }

    // 5. MAIN UI LAYOUT
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { isRefreshing = true; loadData() },
            modifier = Modifier.fillMaxSize()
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
                        text = "Discover Students",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search by name or skill...", color = Color.DarkGray) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.DarkGray) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White
                        ),
                        singleLine = true
                    )

                    if (filteredStudents.isEmpty()) {
                        // Empty State
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.People, contentDescription = "No Students", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(100.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("No students found.\nPull down to refresh or try a different search.", color = Color.White, textAlign = TextAlign.Center, fontSize = 16.sp)
                        }
                    } else {
                        // List of Students
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(filteredStudents) { student ->
                                // Look up if we sent a request to this student
                                val requestInfo = sentRequestsMap[student.id]

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            // Fetch reviews when a student is clicked
                                            selectedStudent = student
                                            showProfileDialog = true
                                            db.collection("users").document(student.id).collection("reviews").get()
                                                .addOnSuccessListener { reviewDocs ->
                                                    val reviews = mutableListOf<Review>()
                                                    for (doc in reviewDocs) {
                                                        reviews.add(
                                                            Review(
                                                                rating = doc.getLong("rating")?.toInt() ?: 5,
                                                                reviewText = doc.getString("reviewText") ?: "",
                                                                reviewerName = doc.getString("reviewerName") ?: "Student"
                                                            )
                                                        )
                                                    }
                                                    studentReviews = reviews
                                                }
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        // Profile Picture and Name
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (student.profileImage.isNotEmpty()) {
                                                val imageBytes = Base64.decode(student.profileImage, Base64.DEFAULT)
                                                val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                                Image(
                                                    bitmap = decodedImage.asImageBitmap(),
                                                    contentDescription = "Profile Picture",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(50.dp).clip(CircleShape)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(50.dp).background(Color(0xFF673AB7).copy(alpha = 0.1f), shape = CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF673AB7))
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(16.dp))

                                            Text(
                                                text = student.name,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF673AB7)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(text = student.bio, fontSize = 14.sp, color = Color.DarkGray)
                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Skills
                                        if (student.skillsToTeach.isNotEmpty()) {
                                            Text(
                                                text = "Teaches: ${student.skillsToTeach.joinToString(", ")}",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF4CAF50)
                                            )
                                        }

                                        if (student.skillsToLearn.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Wants to learn: ${student.skillsToLearn.joinToString(", ")}",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF2196F3)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        // DYNAMIC BUTTON LOGIC
                                        if (requestInfo == null) {
                                            // 1. No request sent yet
                                            Button(
                                                onClick = {
                                                    if (currentUser != null) {
                                                        db.collection("users").document(currentUser.uid).get()
                                                            .addOnSuccessListener { document ->
                                                                val senderName = document.getString("name") ?: "Unknown Student"
                                                                val requestData = hashMapOf(
                                                                    "senderId" to currentUser.uid,
                                                                    "senderName" to senderName,
                                                                    "receiverId" to student.id,
                                                                    "status" to "pending"
                                                                )
                                                                db.collection("requests").add(requestData)
                                                            }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7)),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Request Swap", color = Color.White)
                                            }
                                        } else if (requestInfo.status == "pending") {
                                            // 2. Request sent, waiting for acceptance
                                            Button(
                                                onClick = { },
                                                modifier = Modifier.fillMaxWidth(),
                                                enabled = false,
                                                colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = "Sent", modifier = Modifier.size(18.dp), tint = Color.DarkGray)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Request Sent", color = Color.DarkGray)
                                            }
                                        } else if (requestInfo.status == "accepted") {
                                            // 3. Request accepted! Show Open Chat button.
                                            Button(
                                                onClick = { onOpenChat(requestInfo.requestId, student.name) },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Chat", modifier = Modifier.size(18.dp), tint = Color.White)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Request Accepted - Open Chat", color = Color.White)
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