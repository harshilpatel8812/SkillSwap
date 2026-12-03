package com.example.skillswap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WelcomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    // 1. BACKGROUND GRADIENT
    // Creates the deep purple to blue vertical gradient background used across the app.
    val gradientBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF673AB7), // Deep Purple
            Color(0xFF3F51B5), // Indigo
            Color(0xFF2196F3)  // Blue
        )
    )

    // 2. MAIN UI LAYOUT
    // Box acts as the main container so the gradient can fill the entire screen.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        // Column stacks all the text and buttons vertically.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp), // Keeps content away from the edges
            horizontalAlignment = Alignment.CenterHorizontally, // Centers everything horizontally
            verticalArrangement = Arrangement.Center // Centers everything vertically
        ) {

            // ICON SECTION
            // We put the star icon inside a subtle, semi-transparent white circle
            // to make it look like a modern app logo.
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(Color.White.copy(alpha = 0.2f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "SkillSwap Star",
                    tint = Color.White, // Makes the star white
                    modifier = Modifier.size(60.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp)) // Adds space below the icon

            // WELCOME TEXT SECTION
            // The smaller "Welcome to" text, slightly faded so "SkillSwap" stands out more.
            Text(
                text = "Welcome to",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.9f),
                letterSpacing = 1.sp // Slightly spaces out the letters
            )

            // The big, bold main app name.
            Text(
                text = "SkillSwap",
                fontSize = 52.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // A motivational quote to make the screen feel more inspiring.
            Text(
                text = "\"The beautiful thing about learning is that no one can take it away from you.\"",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                fontStyle = FontStyle.Italic, // Italic text for the quote
                lineHeight = 24.sp // Gives breathing room if the quote wraps to a second line
            )

            Spacer(modifier = Modifier.height(64.dp)) // Large space to push the buttons down

            // 3. REGISTER BUTTON
            Button(
                onClick = onNavigateToRegister,
                modifier = Modifier
                    .fillMaxWidth() // Stretches the button across the screen
                    .height(56.dp), // Gives the button a nice tall, clickable height
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp), // Rounds the corners
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp) // Adds a cool shadow effect
            ) {
                Text(
                    "Create an Account",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF673AB7) // Purple text to match the background theme
                )
            }

            Spacer(modifier = Modifier.height(16.dp)) // Space between the two buttons

            // 4. LOGIN BUTTON
            OutlinedButton(
                onClick = onNavigateToLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                border = BorderStroke(2.dp, Color.White), // Thick white outline
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    "Log In",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White // White text for the outline button
                )
            }
        }
    }
}