package com.example.skillswap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.google.firebase.firestore.FieldValue

@Composable
fun SkillsScreen(
    onSkillsSaved: () -> Unit
) {
    // --- TEACH SKILLS STATE ---
    var teachSkillInput by remember { mutableStateOf("") }
    val teachSkillsList = remember { mutableStateListOf<String>() }

    // --- LEARN SKILLS STATE ---
    var learnSkillInput by remember { mutableStateOf("") }
    val learnSkillsList = remember { mutableStateListOf<String>() }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUserUid = auth.currentUser?.uid

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF3F51B5), Color(0xFF2196F3))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        // FIX: Added imePadding and verticalScroll to handle the keyboard perfectly
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Your Skills",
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

            // ==========================================
            // SECTION 1: SKILLS TO TEACH
            // ==========================================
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

                Button(
                    onClick = {
                        if (teachSkillInput.isNotBlank() && !teachSkillsList.contains(teachSkillInput)) {
                            teachSkillsList.add(teachSkillInput)
                            teachSkillInput = ""
                        }
                    },
                    modifier = Modifier.height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Add", color = Color(0xFF673AB7), fontWeight = FontWeight.Bold)
                }
            }

            // Display teach skills as chips
            if (teachSkillsList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    teachSkillsList.forEach { skill ->
                        InputChip(
                            selected = true,
                            onClick = { teachSkillsList.remove(skill) },
                            label = { Text(skill, color = Color(0xFF673AB7)) },
                            colors = InputChipDefaults.inputChipColors(selectedContainerColor = Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // ==========================================
            // SECTION 2: SKILLS TO LEARN
            // ==========================================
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

            // Display learn skills as chips
            if (learnSkillsList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                androidx.compose.foundation.layout.FlowRow(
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

            // --- SAVE BUTTON ---
            Button(
                onClick = {
                    if (teachSkillsList.isEmpty() && learnSkillsList.isEmpty()) {
                        errorMessage = "Please add at least one skill to teach or learn."
                        return@Button
                    }

                    if (currentUserUid == null) return@Button

                    isLoading = true
                    errorMessage = null

                    val updates = mutableMapOf<String, Any>()

                    if (teachSkillsList.isNotEmpty()) {
                        updates["skillsToTeach"] = FieldValue.arrayUnion(*teachSkillsList.toTypedArray())
                    }
                    if (learnSkillsList.isNotEmpty()) {
                        updates["skillsToLearn"] = FieldValue.arrayUnion(*learnSkillsList.toTypedArray())
                    }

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
                    Text("Save & Continue", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF673AB7))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}