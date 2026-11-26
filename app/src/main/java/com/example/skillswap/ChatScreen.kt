package com.example.skillswap

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.core.graphics.scale
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.io.ByteArrayOutputStream

// Data class representing a single message in the Firestore database
data class Message(
    val senderId: String = "", // The UID of the person who sent this message
    val text: String = "", // The actual text content of the message
    val imageBase64: String = "", // Stores the image as a string if the user sent a photo
    val isRead: Boolean = false, // Used to calculate unread badges
    val isSeen: Boolean = false // Used to display the "Seen" receipt
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    requestId: String,
    otherPersonName: String,
    onBack: () -> Unit,
    onMessageSeen: () -> Unit // Callback to instantly clear the red badge in the bottom navigation
) {
    // UI State variables
    var messageText by remember { mutableStateOf("") }
    var messagesList by remember { mutableStateOf<List<Message>>(emptyList()) }
    var showBottomSheet by remember { mutableStateOf(false) } // Controls the camera/gallery popup
    var isOtherPersonTyping by remember { mutableStateOf(false) }

    // Firebase instances
    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser
    val context = LocalContext.current

    // MARK MESSAGES AS SEEN
    // When the user enters the chat, we search for any unread messages from the other person.
    // We update them to 'isSeen = true', which triggers the "Seen" text on their screen.
    LaunchedEffect(requestId, currentUser?.uid) {
        if (currentUser != null) {
            db.collection("requests").document(requestId)
                .collection("messages")
                .whereEqualTo("isSeen", false)
                .get()
                .addOnSuccessListener { snapshot ->
                    for (doc in snapshot.documents) {
                        val senderId = doc.getString("senderId")
                        if (senderId != currentUser.uid) {
                            doc.reference.update(
                                "isRead", true,
                                "isSeen", true
                            )
                        }
                    }
                    // Tell the Main Container to remove the red notification dot
                    onMessageSeen()
                }

            // Turn off our typing status when we leave the screen
            db.collection("requests").document(requestId).update("typing_status", false)
        }
    }

    // LISTEN FOR TYPING STATUS
    // This listens in real-time to the Firestore document. If the other user types,
    // it updates 'typing_status' in the database, and we instantly show "Typing..." on our screen.
    LaunchedEffect(requestId, currentUser?.uid) {
        db.collection("requests").document(requestId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    isOtherPersonTyping = snapshot.getBoolean("typing_status") ?: false
                }
            }
    }

    // SEND IMAGE FUNCTION
    // We use Base64 encoding to save images directly inside the Firestore database (instead of Firebase Storage)
    // This keeps the app 100% free and avoids needing a credit card.
    fun sendImageMessage(base64String: String) {
        if (currentUser != null) {
            val newMessage = hashMapOf(
                "senderId" to currentUser.uid,
                "text" to "",
                "imageBase64" to base64String,
                "timestamp" to System.currentTimeMillis(),
                "isRead" to false,
                "isSeen" to false
            )
            db.collection("requests").document(requestId)
                .collection("messages").add(newMessage)
        }
    }

    // CAMERA LAUNCHER
    // Opens the camera, takes a picture, shrinks it to 400x400 to save database space, and converts it to Base64.
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            val resizedBitmap = it.scale(400, 400)
            val outputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val bytes = outputStream.toByteArray()
            sendImageMessage(Base64.encodeToString(bytes, Base64.DEFAULT))
        }
    }

    // GALLERY LAUNCHER
    // Opens the phone's gallery, lets the user pick an image, shrinks it, and converts it to Base64.
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val resizedBitmap = bitmap.scale(400, 400)
            val outputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val bytes = outputStream.toByteArray()
            sendImageMessage(Base64.encodeToString(bytes, Base64.DEFAULT))
        }
    }

    // CAMERA PERMISSION LAUNCHER
    // Asks the user for permission before opening the camera.
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) cameraLauncher.launch(null)
    }

    // REAL-TIME CHAT LISTENER
    // This listens to the database and instantly updates the chat list whenever a new message is sent or received.
    LaunchedEffect(requestId) {
        db.collection("requests").document(requestId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val fetchedMessages = mutableListOf<Message>()
                    for (doc in snapshot.documents) {
                        val msg = doc.toObject(Message::class.java)
                        if (msg != null) {
                            fetchedMessages.add(msg)
                        }
                    }
                    messagesList = fetchedMessages
                }
            }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // IMAGE OPTIONS POPUP (BOTTOM SHEET)
    if (showBottomSheet) {
        ModalBottomSheet(onDismissRequest = { showBottomSheet = false }, containerColor = Color.White) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Send an Image", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        // TOP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = Color.White, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Chat with $otherPersonName",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                // Live typing indicator
                if (isOtherPersonTyping) {
                    Text("Typing...", color = Color(0xFFA5D6A7), fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // MESSAGES LIST
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messagesList) { message ->
                val isMine = message.senderId == currentUser?.uid

                // Align my messages to the right, and their messages to the left
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    // The chat bubble
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMine) Color.White else Color(0xFFE1BEE7)
                        ),
                        modifier = Modifier.widthIn(max = 250.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            // Show text if it exists
                            if (message.text.isNotEmpty()) {
                                Text(
                                    text = message.text,
                                    modifier = Modifier.padding(4.dp),
                                    color = if (isMine) Color(0xFF673AB7) else Color.Black
                                )
                            }

                            // Show image if it exists (decode Base64 back to a picture)
                            if (message.imageBase64.isNotEmpty()) {
                                val imageBytes = Base64.decode(message.imageBase64, Base64.DEFAULT)
                                val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

                                Image(
                                    bitmap = decodedImage.asImageBitmap(),
                                    contentDescription = "Chat Image",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }

                    // "Seen" receipt
                    if (isMine && message.isSeen) {
                        Text(
                            text = "Seen",
                            color = Color(0xFFA5D6A7),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 2.dp, end = 4.dp)
                        )
                    }
                }
            }
        }

        // BOTTOM INPUT BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .imePadding(), // Pushes the bar up when the keyboard opens
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Camera button
            IconButton(
                onClick = { showBottomSheet = true },
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(50))
                    .size(48.dp)
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = "Camera", tint = Color(0xFF673AB7))
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Text Input Field
            OutlinedTextField(
                value = messageText,
                onValueChange = {
                    messageText = it
                    // Update the typing status in the database so the other user sees "Typing..."
                    if (currentUser != null) {
                        db.collection("requests").document(requestId).update("typing_status", it.isNotEmpty())
                    }
                },
                placeholder = { Text("Type a message...") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Send Button
            IconButton(
                onClick = {
                    if (messageText.isNotBlank() && currentUser != null) {
                        // Create the message map to save in Firestore
                        val newMessage = hashMapOf(
                            "senderId" to currentUser.uid,
                            "text" to messageText,
                            "imageBase64" to "",
                            "timestamp" to System.currentTimeMillis(),
                            "isRead" to false,
                            "isSeen" to false
                        )

                        db.collection("requests").document(requestId)
                            .collection("messages")
                            .add(newMessage)
                            .addOnSuccessListener {
                                // Clear the input field and turn off typing status after sending
                                messageText = ""
                                db.collection("requests").document(requestId).update("typing_status", false)
                            }
                    }
                },
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(50))
                    .size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color(0xFF673AB7))
            }
        }
    }
}