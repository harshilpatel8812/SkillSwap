package com.example.skillswap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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

// A data class to hold the details of a scheduled session.
data class Session(
    val id: String = "",
    val dateTime: String = "",
    val skill: String = "",
    val senderName: String = "",
    val receiverName: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val status: String = ""
)

@Composable
@Suppress("UNUSED_PARAMETER")
fun HomeScreen(
    isNewUser: Boolean,
    onLogout: () -> Unit,
    onEditProfile: () -> Unit,
    onEditSkills: () -> Unit
) {
    // 1. UI STATE VARIABLES
    // Holds the user's name to display in the greeting
    var userName by remember { mutableStateOf("Student") }

    // Holds the list of upcoming sessions
    var upcomingSessions by remember { mutableStateOf<List<Session>>(emptyList()) }

    // Holds the list of completed sessions (learning progress)
    var completedSessions by remember { mutableStateOf<List<Session>>(emptyList()) }

    // State to control the visibility of the Rating Dialog
    var showRatingDialog by remember { mutableStateOf(false) }

    // Holds the session that the user is currently completing
    var selectedSession by remember { mutableStateOf<Session?>(null) }

    // Holds the user's selected star rating (default is 5)
    var rating by remember { mutableIntStateOf(5) }

    // Holds the user's written review text
    var reviewText by remember { mutableStateOf("") }

    // Firebase instances
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUserUid = auth.currentUser?.uid

    // 2. FETCH USER DATA & SESSIONS IN REAL-TIME
    // This block runs once when the screen opens. It fetches the user's name,
    // and then sets up a live listener for the sessions.
    LaunchedEffect(currentUserUid) {
        if (currentUserUid != null) {

            // Fetch the user's name
            db.collection("users").document(currentUserUid).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        userName = document.getString("name") ?: "Student"
                    }
                }

            // Listen to sessions in real-time
            // Whenever a new session is booked or updated, this code automatically
            // re-runs and updates the UI.
            db.collection("sessions")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        val upcoming = mutableListOf<Session>()
                        val completed = mutableListOf<Session>()

                        for (doc in snapshot) {
                            val senderId = doc.getString("senderId") ?: ""
                            val receiverId = doc.getString("receiverId") ?: ""

                            // Check if the current user is involved in this session
                            if (senderId == currentUserUid || receiverId == currentUserUid) {
                                val session = Session(
                                    id = doc.id,
                                    dateTime = doc.getString("dateTime") ?: "",
                                    skill = doc.getString("skill") ?: "Skill Swap",
                                    senderName = doc.getString("senderName") ?: "Student",
                                    receiverName = doc.getString("receiverName") ?: "Student",
                                    senderId = senderId,
                                    receiverId = receiverId,
                                    status = doc.getString("status") ?: ""
                                )

                                // Sort into two separate lists based on status
                                if (session.status == "upcoming") upcoming.add(session)
                                else if (session.status == "completed") completed.add(session)
                            }
                        }
                        // Update the state variables so the UI redraws
                        upcomingSessions = upcoming
                        completedSessions = completed
                    }
                }
        }
    }

    // 3. RATING DIALOG
    // This popup appears when the user clicks "Complete & Review".
    if (showRatingDialog && selectedSession != null) {
        AlertDialog(
            onDismissRequest = { showRatingDialog = false },
            title = { Text("Complete Session") },
            text = {
                Column {
                    Text("How was your skill swap experience?")
                    Spacer(modifier = Modifier.height(16.dp))

                    // Interactive 5-star rating row
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        for (i in 1..5) {
                            IconButton(onClick = { rating = i }) {
                                Icon(
                                    imageVector = if (i <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                    contentDescription = "Star",
                                    tint = Color(0xFFFFA000)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Text input for the written review
                    OutlinedTextField(
                        value = reviewText,
                        onValueChange = { reviewText = it },
                        label = { Text("Leave a short review...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Find out the ID of the OTHER person
                        val otherPersonId = if (selectedSession!!.senderId == currentUserUid)
                            selectedSession!!.receiverId else selectedSession!!.senderId

                        if (currentUserUid != null) {
                            // Fetch my real name before saving the review
                            db.collection("users").document(currentUserUid).get().addOnSuccessListener { myDoc ->
                                val myRealName = myDoc.getString("name") ?: "A Student"

                                // 1. Save the review to the OTHER person's profile
                                val reviewData = hashMapOf(
                                    "rating" to rating,
                                    "reviewText" to reviewText,
                                    "reviewerName" to myRealName,
                                    "timestamp" to System.currentTimeMillis()
                                )
                                db.collection("users").document(otherPersonId)
                                    .collection("reviews").add(reviewData)
                            }
                        }

                        // 2. Mark the session as completed
                        db.collection("sessions").document(selectedSession!!.id)
                            .update("status", "completed")

                        // 3. Close the dialog and reset the fields
                        showRatingDialog = false
                        reviewText = ""
                        rating = 5
                    }
                ) {
                    Text("Submit & Complete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRatingDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // 4. MAIN UI LAYOUT
    // The main scrollable column that holds everything on the Dashboard.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Dashboard Header
        Text(text = "Dashboard", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text(
            text = if (isNewUser) "Welcome to SkillSwap, $userName!" else "Welcome back, $userName!",
            fontSize = 18.sp,
            color = Color.White.copy(alpha = 0.8f)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // UPCOMING SESSIONS SECTION
        Text(text = "Upcoming Sessions", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 12.dp))

        if (upcomingSessions.isEmpty()) {
            // Empty state
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
            ) {
                Text("No upcoming sessions.\nStart a chat and book a session!", modifier = Modifier.padding(16.dp), color = Color.DarkGray)
            }
        } else {
            // List of upcoming sessions
            upcomingSessions.forEach { session ->
                // Determine who the session is with
                val otherPerson = if (session.senderId == currentUserUid) session.receiverName else session.senderName

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = "Session", tint = Color(0xFF2196F3))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Session with $otherPerson", fontWeight = FontWeight.Bold, color = Color(0xFF673AB7))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Learning: ${session.skill}", fontWeight = FontWeight.Medium, color = Color(0xFF4CAF50))
                        Text("Time: ${session.dateTime}", fontSize = 14.sp, color = Color.DarkGray)

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                // Open the rating dialog to complete the session
                                selectedSession = session
                                showRatingDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                        ) {
                            Text("Complete & Review")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // LEARNING PROGRESS SECTION
        Text(text = "Learning Progress", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 12.dp))

        if (completedSessions.isEmpty()) {
            // Empty state
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
            ) {
                Text("You haven't completed any sessions yet.", modifier = Modifier.padding(16.dp), color = Color.DarkGray)
            }
        } else {
            // List of completed sessions
            completedSessions.forEach { session ->
                val otherPerson = if (session.senderId == currentUserUid) session.receiverName else session.senderName

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = Color(0xFF4CAF50))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Learned ${session.skill}", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                            Text("From: $otherPerson", fontSize = 14.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(48.dp))
    }
}