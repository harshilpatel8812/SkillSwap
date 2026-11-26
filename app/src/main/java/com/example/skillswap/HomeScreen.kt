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
import androidx.compose.ui.text.style.TextAlign // Imported TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun HomeScreen(
    isNewUser: Boolean, // Used to show "Welcome" vs "Welcome Back"
    onLogout: () -> Unit,
    onEditProfile: () -> Unit,
    onEditSkills: () -> Unit
) {
    // UI STATE VARIABLES
    // These hold the user's data fetched from the database
    var userName by remember { mutableStateOf("Student") }
    var userBio by remember { mutableStateOf("No bio added yet.") }
    var profileImageString by remember { mutableStateOf("") }
    var teachSkills by remember { mutableStateOf<List<String>>(emptyList()) }
    var learnSkills by remember { mutableStateOf<List<String>>(emptyList()) }

    // Firebase instances
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUserUid = auth.currentUser?.uid

    // FETCH USER DATA ON LOAD
    // When this screen opens, it fetches the current user's profile and skills from Firestore.
    LaunchedEffect(currentUserUid) {
        if (currentUserUid != null) {
            db.collection("users").document(currentUserUid).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        userName = document.getString("name") ?: "Student"
                        userBio = document.getString("bio") ?: "No bio added yet."
                        profileImageString = document.getString("profileImage") ?: ""

                        // FIXED: Safely extracting the list of skills without yellow warnings
                        val teaches = document.get("skillsToTeach") as? List<*>
                        val learns = document.get("skillsToLearn") as? List<*>

                        teachSkills = teaches?.filterIsInstance<String>() ?: emptyList()
                        learnSkills = learns?.filterIsInstance<String>() ?: emptyList()
                    }
                }
        }
    }

    // The beautiful Purple-to-Blue background gradient
    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // Scrollable column so the UI doesn't break on smaller screens
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Dashboard Header
        Text(
            text = "Dashboard",
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )

        // Dynamic Welcome Message
        Text(
            text = if (isNewUser) "Welcome to SkillSwap, $userName!" else "Welcome back, $userName!",
            fontSize = 18.sp,
            color = Color.White.copy(alpha = 0.8f)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // PROFILE CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // "Edit Profile" Button placed at the top right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onEditProfile) {
                        Text("Edit", color = Color(0xFF673AB7), fontWeight = FontWeight.Bold)
                    }
                }

                // Profile Image (Decoded from Base64 String)
                if (profileImageString.isNotEmpty()) {
                    val imageBytes = Base64.decode(profileImageString, Base64.DEFAULT)
                    val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

                    Image(
                        bitmap = decodedImage.asImageBitmap(),
                        contentDescription = "Profile Picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape) // Makes the image a perfect circle
                    )
                } else {
                    // Fallback if the user hasn't uploaded a photo yet
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(Color(0xFF673AB7).copy(alpha = 0.1f), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Profile",
                            tint = Color(0xFF673AB7),
                            modifier = Modifier.size(50.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Name and Bio
                Text(
                    text = userName,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF673AB7)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = userBio,
                    fontSize = 14.sp,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center // FIXED: Using imported TextAlign
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SKILLS SECTION HEADER
        Text(
            text = "Your Skills at a Glance",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // TEACH SKILLS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Star, contentDescription = "Teach", tint = Color(0xFF4CAF50))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("You Teach", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text(
                        text = if (teachSkills.isEmpty()) "No skills added yet." else teachSkills.joinToString(", "),
                        fontSize = 14.sp,
                        color = Color.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- LEARN SKILLS CARD ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Star, contentDescription = "Learn", tint = Color(0xFF2196F3))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("You Want to Learn", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text(
                        text = if (learnSkills.isEmpty()) "No skills added yet." else learnSkills.joinToString(", "),
                        fontSize = 14.sp,
                        color = Color.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // EDIT SKILLS BUTTON
        Button(
            onClick = onEditSkills,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Edit Skills", color = Color(0xFF673AB7), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}