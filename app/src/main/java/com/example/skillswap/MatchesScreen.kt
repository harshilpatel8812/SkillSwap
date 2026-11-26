package com.example.skillswap

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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

// Data class representing a student to display on the Discover screen
data class Student(
    val id: String = "",
    val name: String = "",
    val bio: String = "",
    val profileImage: String = "",
    val skillsToTeach: List<String> = emptyList(),
    val skillsToLearn: List<String> = emptyList()
)

@Composable
fun MatchesScreen() {
    // UI STATE VARIABLES
    var studentsList by remember { mutableStateOf<List<Student>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    // Keeps track of who we have already sent requests to, so we can disable the button
    var sentRequestsList by remember { mutableStateOf<List<String>>(emptyList()) }

    // Used for the Pull-to-Refresh animation
    var isRefreshing by remember { mutableStateOf(false) }

    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser

    // FETCH DATA FUNCTION
    // We pull this out into a separate function so both the initial load and the pull-to-refresh can call it.
    fun loadData() {
        // 1. Fetch all students from the database
        db.collection("users").get().addOnSuccessListener { result ->
            val fetchedStudents = mutableListOf<Student>()
            for (document in result) {
                val student = document.toObject(Student::class.java)
                // Don't show ourselves in the Discover list
                if (student.id != currentUser?.uid) {
                    fetchedStudents.add(student.copy(id = document.id))
                }
            }
            studentsList = fetchedStudents
            isLoading = false
            isRefreshing = false
        }

        // 2. Fetch all requests we have already sent so we can change the button text
        if (currentUser != null) {
            db.collection("requests").whereEqualTo("senderId", currentUser.uid).get()
                .addOnSuccessListener { result ->
                    val sentTo = mutableListOf<String>()
                    for (document in result) {
                        document.getString("receiverId")?.let { sentTo.add(it) }
                    }
                    sentRequestsList = sentTo
                }
        }
    }

    // Load data when the screen first opens
    LaunchedEffect(Unit) { loadData() }

    // SEARCH FILTERING
    // This filters the list based on the search bar. It checks the name, skills to teach, and skills to learn.
    val filteredStudents = studentsList.filter { student ->
        searchQuery.isBlank() ||
                student.name.contains(searchQuery, ignoreCase = true) ||
                student.skillsToTeach.any { it.contains(searchQuery, ignoreCase = true) } ||
                student.skillsToLearn.any { it.contains(searchQuery, ignoreCase = true) }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        // PullToRefreshBox allows the user to swipe down to reload the list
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

                    // Empty State (If no students match the search)
                    if (filteredStudents.isEmpty()) {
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
                                // Check if we already sent a request to this specific person
                                val hasSentRequest = sentRequestsList.contains(student.id)

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {

                                        // Profile Picture and Name Row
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

                                        Text(
                                            text = student.bio,
                                            fontSize = 14.sp,
                                            color = Color.DarkGray
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Display Skills to Teach
                                        if (student.skillsToTeach.isNotEmpty()) {
                                            Text(
                                                text = "Teaches: ${student.skillsToTeach.joinToString(", ")}",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF4CAF50)
                                            )
                                        }

                                        // Display Skills to Learn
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

                                        // Request Swap Button
                                        Button(
                                            onClick = {
                                                if (currentUser != null) {
                                                    // Fetch my own name first to attach to the request
                                                    db.collection("users").document(currentUser.uid).get()
                                                        .addOnSuccessListener { document ->
                                                            val senderName = document.getString("name") ?: "Unknown Student"

                                                            val requestData = hashMapOf(
                                                                "senderId" to currentUser.uid,
                                                                "senderName" to senderName,
                                                                "receiverId" to student.id,
                                                                "status" to "pending"
                                                            )

                                                            // Save the request to Firestore
                                                            db.collection("requests").add(requestData)
                                                                .addOnSuccessListener {
                                                                    // Update the UI instantly to show "Request Sent"
                                                                    sentRequestsList = sentRequestsList + student.id
                                                                }
                                                        }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = !hasSentRequest, // Disable if already sent
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (hasSentRequest) Color.LightGray else Color(0xFF673AB7)
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            if (hasSentRequest) {
                                                Icon(Icons.Filled.Check, contentDescription = "Sent", modifier = Modifier.size(18.dp), tint = Color.DarkGray)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Request Sent", color = Color.DarkGray)
                                            } else {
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
        }
    }
}