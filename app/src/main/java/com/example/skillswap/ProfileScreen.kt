package com.example.skillswap

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import androidx.core.graphics.scale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onProfileSaved: () -> Unit,
    isEditing: Boolean = false // Determines if we are setting up or editing a profile
) {
    // 1. UI STATE VARIABLES
    var fullName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Holds the Base64 string of the selected image and a preview bitmap
    var selectedImageBase64 by remember { mutableStateOf<String?>(null) }
    var bitmapPreview by remember { mutableStateOf<Bitmap?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUserUid = auth.currentUser?.uid
    val context = LocalContext.current

    // 2. FETCH EXISTING DATA ON LOAD
    LaunchedEffect(currentUserUid) {
        if (currentUserUid != null) {
            db.collection("users").document(currentUserUid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        fullName = document.getString("name") ?: ""
                        bio = document.getString("bio") ?: ""
                        val existingImageString = document.getString("profileImage") ?: ""
                        if (existingImageString.isNotEmpty()) {
                            selectedImageBase64 = existingImageString
                            val imageBytes = Base64.decode(existingImageString, Base64.DEFAULT)
                            bitmapPreview = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                        }
                    }
                    isLoading = false
                }
        }
    }

    // 3. IMAGE HANDLING FUNCTIONS
    // Helper to convert a URI to a resized Base64 string
    fun processImageUri(uri: Uri) {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        bitmapPreview = bitmap
        // Resize to 300x300 to avoid hitting Firestore document limits
        val resizedBitmap = Bitmap.createScaledBitmap(bitmap, 300, 300, true)
        val outputStream = ByteArrayOutputStream()
        resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
        val bytes = outputStream.toByteArray()
        selectedImageBase64 = Base64.encodeToString(bytes, Base64.DEFAULT)
    }

    // Launcher to open the phone's gallery
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? -> uri?.let { processImageUri(it) } }

    // Launcher to take a new photo
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            bitmapPreview = it
            val resizedBitmap = it.scale(300, 300)
            val outputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val bytes = outputStream.toByteArray()
            selectedImageBase64 = Base64.encodeToString(bytes, Base64.DEFAULT)
        }
    }

    // Request camera permissions
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) cameraLauncher.launch(null) else errorMessage = "Camera permission denied."
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF3F51B5), Color(0xFF2196F3))
    )

    // 4. BOTTOM SHEET FOR IMAGE SOURCE
    if (showBottomSheet) {
        ModalBottomSheet(onDismissRequest = { showBottomSheet = false }, containerColor = Color.White) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Profile Picture", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                ListItem(
                    headlineContent = { Text("Choose from Gallery") },
                    leadingContent = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Color(0xFF673AB7)) },
                    modifier = Modifier.clickable { showBottomSheet = false; galleryLauncher.launch("image/*") }
                )
                ListItem(
                    headlineContent = { Text("Take a Photo") },
                    leadingContent = { Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color(0xFF673AB7)) },
                    modifier = Modifier.clickable { showBottomSheet = false; cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA) }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // 5. DELETE ACCOUNT DIALOG
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account") },
            text = { Text("Are you absolutely sure you want to delete your account? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        isLoading = true
                        if (currentUserUid != null) {
                            // 1. Delete user document from Firestore
                            db.collection("users").document(currentUserUid).delete()
                                .addOnSuccessListener {
                                    // 2. Delete the user authentication credentials
                                    auth.currentUser?.delete()?.addOnSuccessListener {
                                        onProfileSaved() // Trigger navigation back to log in
                                    }
                                }
                        }
                    }
                ) {
                    Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    // 6. MAIN UI LAYOUT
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
                    .imePadding() // Pushes content up when keyboard opens
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Back button (only shows if we are editing)
                if (isEditing) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        IconButton(onClick = onProfileSaved) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Clickable Profile Image area
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable { showBottomSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmapPreview != null) {
                        androidx.compose.foundation.Image(
                            bitmap = bitmapPreview!!.asImageBitmap(),
                            contentDescription = "Selected Profile Image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = "Add Photo", tint = Color.White, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Add Photo", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Screen Title
                Text(
                    text = if (isEditing) "Edit Profile" else "Complete Your Profile",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Full Name Input
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name", color = Color.White) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White, unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Short Bio Input
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Short Bio", color = Color.White) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White, unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                    )
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = errorMessage!!, color = Color(0xFFFFCDD2), fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Save Button
                Button(
                    onClick = {
                        if (fullName.isBlank() || bio.isBlank()) {
                            errorMessage = "Please fill in all fields."
                            return@Button
                        }

                        if (currentUserUid == null) return@Button

                        isLoading = true
                        errorMessage = null

                        // Bundle the data into a map to save to Firestore
                        val userProfile = hashMapOf(
                            "name" to fullName,
                            "bio" to bio,
                            "email" to (auth.currentUser?.email ?: ""),
                            "profileImage" to (selectedImageBase64 ?: "")
                        )

                        db.collection("users").document(currentUserUid)
                            .set(userProfile)
                            .addOnSuccessListener {
                                isLoading = false
                                onProfileSaved()
                            }
                            .addOnFailureListener { e ->
                                isLoading = false
                                errorMessage = e.message ?: "Failed to save profile."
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
                        Text(if (isEditing) "Update Profile" else "Save Profile", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF673AB7))
                    }
                }

                // Delete Account Button (Only visible when editing)
                if (isEditing) {
                    Spacer(modifier = Modifier.height(24.dp))
                    TextButton(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFFCDD2))
                    ) {
                        Text("Delete Account", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}