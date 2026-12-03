package com.example.skillswap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth

@Composable
fun RegisterScreen(
    onNavigateBack: () -> Unit,
    onRegisterSuccess: () -> Unit
) {
    // 1. UI STATE VARIABLES
    // Holds the text typed into the email and password boxes
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // Tracks if the app is communicating with Firebase (shows a loading spinner)
    var isLoading by remember { mutableStateOf(false) }

    // Holds error messages to display (e.g., "Email already in use" or "Password too weak")
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Controls whether the password is hidden as dots or shown as plain text
    var passwordVisible by remember { mutableStateOf(false) }

    // Firebase Authentication instance
    val auth = FirebaseAuth.getInstance()

    // The signature gradient background for the whole screen
    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF3F51B5), Color(0xFF2196F3))
    )

    // 2. MAIN UI LAYOUT
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .imePadding(), // Pushes the content up when the keyboard appears
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Add Person Icon at the top
            Icon(
                imageVector = Icons.Filled.PersonAdd,
                contentDescription = "Register",
                tint = Color.White,
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Title
            Text(
                text = "Create Account",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )

            // Subtitle
            Text(
                text = "Join the SkillSwap community today",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // 3. EMAIL INPUT
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address", color = Color.White) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4. PASSWORD INPUT (with show/hide icon)
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password", color = Color.White) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                // Shows the password as plain text if 'passwordVisible' is true
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = "Toggle password visibility", tint = Color.White)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                )
            )

            // Display error message if registration fails
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = errorMessage!!, color = Color(0xFFFFCDD2), fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 5. REGISTER BUTTON
            Button(
                onClick = {
                    // Step 1: Simple validation to make sure fields aren't empty
                    if (email.isBlank() || password.isBlank()) {
                        errorMessage = "Please fill in all fields."
                        return@Button
                    }

                    isLoading = true
                    errorMessage = null

                    // Step 2: Call Firebase to create the user
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->
                            isLoading = false
                            if (task.isSuccessful) {
                                onRegisterSuccess() // Navigate to Profile Setup
                            } else {
                                // Show the Firebase error (e.g., email already in use)
                                errorMessage = task.exception?.message ?: "Registration failed."
                            }
                        }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isLoading, // Disable button while loading to prevent double clicks
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color(0xFF673AB7), modifier = Modifier.size(24.dp))
                } else {
                    Text("Register", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF673AB7))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation link back to Log in
            TextButton(onClick = onNavigateBack) {
                Text("Already have an account? Go back.", color = Color.White)
            }
        }
    }
}