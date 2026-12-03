package com.example.skillswap

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// A simple data class to hold the data for each review we receive.
data class MyReview(
    val rating: Int = 0,
    val reviewText: String = "",
    val reviewerName: String = "Student"
)

@Composable
fun MyProfileScreen(
    onEditProfile: () -> Unit,
    onEditSkills: () -> Unit,
    onLogout: () -> Unit
) {
    // 1. UI STATE VARIABLES
    // These variables hold the data we fetch from Firestore.
    // When they change, Compose automatically redraws the screen.
    var userName by remember { mutableStateOf("Student") }
    var userBio by remember { mutableStateOf("No bio added yet.") }
    var profileImageString by remember { mutableStateOf("") }
    var teachSkills by remember { mutableStateOf<List<String>>(emptyList()) }
    var learnSkills by remember { mutableStateOf<List<String>>(emptyList()) }

    // A mutable list to hold the user's available time slots.
    // We use mutableStateListOf so the UI updates immediately when we add/remove a slot.
    val availableSlots = remember { mutableStateListOf<String>() }
    var newSlotInput by remember { mutableStateOf("") }

    // A list to hold the reviews the user has received.
    var myReviews by remember { mutableStateOf<List<MyReview>>(emptyList()) }

    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUserUid = auth.currentUser?.uid

    // 2. FETCHING DATA FROM FIRESTORE
    // This LaunchedEffect runs once when the screen opens.
    // It fetches the user's profile and sets up a real-time listener for reviews.
    LaunchedEffect(currentUserUid) {
        if (currentUserUid != null) {

            // Fetch the user's main profile data
            db.collection("users").document(currentUserUid).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        userName = document.getString("name") ?: "Student"
                        userBio = document.getString("bio") ?: "No bio added yet."
                        profileImageString = document.getString("profileImage") ?: ""

                        // Fetch the saved time slots and update the list
                        val slots = document.get("availableSlots") as? List<*>
                        availableSlots.clear()
                        slots?.filterIsInstance<String>()?.let { availableSlots.addAll(it) }

                        // Fetch the skills
                        val teaches = document.get("skillsToTeach") as? List<*>
                        val learns = document.get("skillsToLearn") as? List<*>
                        teachSkills = teaches?.filterIsInstance<String>() ?: emptyList()
                        learnSkills = learns?.filterIsInstance<String>() ?: emptyList()
                    }
                }

            // Real-time listener for reviews
            // This keeps the reviews list updated if someone leaves a new review while we are on this screen.
            db.collection("users").document(currentUserUid).collection("reviews")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        val fetchedReviews = mutableListOf<MyReview>()
                        for (doc in snapshot) {
                            fetchedReviews.add(
                                MyReview(
                                    rating = doc.getLong("rating")?.toInt() ?: 5,
                                    reviewText = doc.getString("reviewText") ?: "",
                                    reviewerName = doc.getString("reviewerName") ?: "Student"
                                )
                            )
                        }
                        myReviews = fetchedReviews
                    }
                }
        }
    }

    // 3. HELPER FUNCTIONS
    // This function is called whenever we add or remove a slot.
    // It updates the 'availableSlots' array in Firestore.
    fun saveSlots() {
        if (currentUserUid != null) {
            db.collection("users").document(currentUserUid)
                .update("availableSlots", availableSlots.toList())
        }
    }

    // The signature gradient background
    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // 4. MAIN UI LAYOUT
    // The main scrollable container for the entire screen.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Screen Header
        Text(
            text = "My Profile",
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(24.dp))

        // 5. PROFILE CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Display the profile picture (decoded from Base64)
                if (profileImageString.isNotEmpty()) {
                    val imageBytes = Base64.decode(profileImageString, Base64.DEFAULT)
                    val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                    Image(
                        bitmap = decodedImage.asImageBitmap(),
                        contentDescription = "Profile Picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(100.dp).clip(CircleShape)
                    )
                } else {
                    // Fallback icon if no picture is uploaded
                    Box(
                        modifier = Modifier.size(100.dp)
                            .background(Color(0xFF673AB7).copy(alpha = 0.1f), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Profile",
                            tint = Color(0xFF673AB7),
                            modifier = Modifier.size(60.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = userName,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF673AB7)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = userBio,
                    fontSize = 15.sp,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onEditProfile,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Edit Profile Details")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 6. TIME SLOTS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    "My Available Time Slots",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF673AB7)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Add 30-min or 1-hour slots (e.g., 'Mon 5:00 PM')",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Input row to add a new time slot
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newSlotInput,
                        onValueChange = { newSlotInput = it },
                        placeholder = { Text("e.g., Mon 5:00 PM") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (newSlotInput.isNotBlank() && !availableSlots.contains(newSlotInput)) {
                                availableSlots.add(newSlotInput)
                                newSlotInput = ""
                                saveSlots()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Display the saved slots as clickable chips
                if (availableSlots.isEmpty()) {
                    Text("No time slots added yet.", color = Color.Gray, fontSize = 14.sp)
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableSlots.forEach { slot ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    // Clicking a chip removes that slot
                                    availableSlots.remove(slot)
                                    saveSlots()
                                },
                                label = { Text(slot, color = Color(0xFF673AB7)) },
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = Color(
                                        0xFFE1BEE7
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 7. SKILLS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    "My Skills",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF673AB7)
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text("I can teach:", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                Text(
                    text = if (teachSkills.isEmpty()) "None added yet." else teachSkills.joinToString(
                        ", "
                    ),
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text("I want to learn:", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                Text(
                    text = if (learnSkills.isEmpty()) "None added yet." else learnSkills.joinToString(
                        ", "
                    ),
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onEditSkills,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Update My Skills")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 8. MY REVIEWS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    "My Reviews",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF673AB7)
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (myReviews.isEmpty()) {
                    Text("You haven't received any reviews yet.", color = Color.Gray)
                } else {
                    myReviews.forEach { review ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(review.rating) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "Star",
                                            tint = Color(0xFFFFA000),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(review.reviewText, fontSize = 14.sp)
                                    Text(
                                        "- ${review.reviewerName}",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 9. LOGOUT BUTTON
            Button(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

