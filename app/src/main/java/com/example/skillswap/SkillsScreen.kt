package com.example.skillswap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun SkillsScreen(
    onSkillsSaved: () -> Unit,
    isEditing: Boolean = false // If true, we are editing an existing profile
) {
    // 1. UI STATE VARIABLES
    // State for the "Teach" skills input and list
    var teachSkillInput by remember { mutableStateOf("") }
    val teachSkillsList = remember { mutableStateListOf<String>() }

    // State for the "Learn" skills input and list
    var learnSkillInput by remember { mutableStateOf("") }
    val learnSkillsList = remember { mutableStateListOf<String>() }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUserUid = auth.currentUser?.uid

    // 2. FETCH EXISTING SKILLS
    // When the screen loads, we fetch the user's existing skills from Firestore.
    // This is very important if they are editing their profile.
    LaunchedEffect(currentUserUid) {
        if (currentUserUid != null) {
            db.collection("users").document(currentUserUid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val teaches = document.get("skillsToTeach") as? List<*>
                        val learns = document.get("skillsToLearn") as? List<*>

                        // Clear the lists before adding to prevent duplication
                        teachSkillsList.clear()
                        learnSkillsList.clear()

                        // Safely filter the lists to ensure they only contain Strings
                        teaches?.filterIsInstance<String>()?.let { teachSkillsList.addAll(it) }
                        learns?.filterIsInstance<String>()?.let { learnSkillsList.addAll(it) }
                    }
                    isLoading = false
                }
        }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF3F51B5), Color(0xFF2196F3))
    )

    // 3. MAIN UI LAYOUT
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
                    .imePadding() // Pushes content up when the keyboard appears
                    .verticalScroll(rememberScrollState()) // Allows scrolling on small screens
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Back button (only shows if we are editing)
                if (isEditing) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        IconButton(onClick = onSkillsSaved) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Screen Title
                Text(
                    text = if (isEditing) "Edit Skills" else "Your Skills",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "What can you share, and what do you want to learn?",
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(40.dp))

                // 4. TEACH SKILLS SECTION
                Text(
                    text = "1. What can you teach?",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Input field
                    OutlinedTextField(
                        value = teachSkillInput,
                        onValueChange = { teachSkillInput = it },
                        placeholder = { Text("e.g., Python, Guitar", color = Color.White.copy(alpha = 0.5f)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Add Button
                    Button(
                        onClick = {
                            // Prevent empty or duplicate skills
                            if (teachSkillInput.isNotBlank() && !teachSkillsList.contains(teachSkillInput)) {
                                teachSkillsList.add(teachSkillInput)
                                teachSkillInput = "" // Clear the input box
                            }
                        },
                        modifier = Modifier.height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Add", color = Color(0xFF673AB7), fontWeight = FontWeight.Bold)
                    }
                }

                // Display added skills as clickable chips
                if (teachSkillsList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        teachSkillsList.forEach { skill ->
                            InputChip(
                                selected = true,
                                onClick = { teachSkillsList.remove(skill) }, // Clicking the chip removes the skill
                                label = { Text(skill, color = Color(0xFF673AB7)) },
                                colors = InputChipDefaults.inputChipColors(selectedContainerColor = Color.White)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 5. LEARN SKILLS SECTION
                Text(
                    text = "2. What do you want to learn?",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Input field
                    OutlinedTextField(
                        value = learnSkillInput,
                        onValueChange = { learnSkillInput = it },
                        placeholder = { Text("e.g., Web Design, Spanish", color = Color.White.copy(alpha = 0.5f)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Add Button
                    Button(
                        onClick = {
                            if (learnSkillInput.isNotBlank() && !learnSkillsList.contains(learnSkillInput)) {
                                learnSkillsList.add(learnSkillInput)
                                learnSkillInput = ""
                            }
                        },
                        modifier = Modifier.height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Add", color = Color(0xFF673AB7), fontWeight = FontWeight.Bold)
                    }
                }

                // Display added skills as clickable chips
                if (learnSkillsList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        learnSkillsList.forEach { skill ->
                            InputChip(
                                selected = true,
                                onClick = { learnSkillsList.remove(skill) },
                                label = { Text(skill, color = Color(0xFF673AB7)) },
                                colors = InputChipDefaults.inputChipColors(selectedContainerColor = Color.White)
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = errorMessage!!, color = Color(0xFFFFCDD2), fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.height(40.dp))

                // 6. SAVE BUTTON
                Button(
                    onClick = {
                        // Validation: The user must add at least one skill (teach OR learn)
                        if (teachSkillsList.isEmpty() && learnSkillsList.isEmpty()) {
                            errorMessage = "Please add at least one skill to teach or learn."
                            return@Button
                        }

                        if (currentUserUid == null) return@Button

                        isLoading = true
                        errorMessage = null

                        // We use a map to build the updates for Firestore
                        val updates = mutableMapOf<String, Any>()

                        // IMPORTANT: We use 'set' (overwriting) instead of 'arrayUnion' so that
                        // when a user removes a skill, it is actually deleted from the database.
                        updates["skillsToTeach"] = teachSkillsList.toList()
                        updates["skillsToLearn"] = learnSkillsList.toList()

                        db.collection("users").document(currentUserUid)
                            .update(updates)
                            .addOnSuccessListener {
                                isLoading = false
                                onSkillsSaved()
                            }
                            .addOnFailureListener { e ->
                                isLoading = false
                                errorMessage = e.message ?: "Failed to save skills."
                            }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color(0xFF673AB7), modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = if (isEditing) "Update Skills" else "Save & Continue",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF673AB7)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}