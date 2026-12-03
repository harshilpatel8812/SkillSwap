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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import com.google.firebase.firestore.Query
import java.io.ByteArrayOutputStream
import androidx.core.graphics.scale

// A simple blueprint to hold the data for each message in the chat.
// Using a data class makes it easy to convert to/from Firestore documents.
data class Message(
    val senderId: String = "",
    val text: String = "",
    val imageBase64: String = "",
    val isRead: Boolean = false,
    val isSeen: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    requestId: String,        // The ID of the accepted swap request (acts as the Chat Room ID)
    otherPersonName: String,  // The name of the person we are chatting with
    onBack: () -> Unit,
    onMessageSeen: () -> Unit // A callback to clear the red notification badge in the main container
) {
    // 1. UI STATE VARIABLES

    // Holds the current text being typed in the input box
    var messageText by remember { mutableStateOf("") }

    // Holds the full list of messages fetched from Firestore
    var messagesList by remember { mutableStateOf<List<Message>>(emptyList()) }

    // Controls the visibility of the bottom sheet (Camera/Gallery menu)
    var showBottomSheet by remember { mutableStateOf(false) }

    // Tracks if the OTHER person is currently typing
    var isOtherPersonTyping by remember { mutableStateOf(false) }

    // Session Booking States
    var showSessionDialog by remember { mutableStateOf(false) }
    var sessionSkill by remember { mutableStateOf("") }
    var isBooking by remember { mutableStateOf(false) }
    var showSuccessMessage by remember { mutableStateOf(false) }

    // Holds the available time slots of the other person
    var otherPersonSlots by remember { mutableStateOf<List<String>>(emptyList()) }

    // Review States
    var showReviewDialog by remember { mutableStateOf(false) }
    var rating by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }
    var showReviewSuccess by remember { mutableStateOf(false) }

    // 2. FIREBASE & CONTEXT SETUP
    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser
    val context = LocalContext.current

    // We don't know the other person's ID immediately, so we store it in a state variable
    var otherPersonId by remember { mutableStateOf("") }

    // We also need our own name to attach to reviews. We default it to "A Student" just in case.
    var myName by remember { mutableStateOf("A Student") }

    // 3. FETCHING CHAT DETAILS ON LOAD
    // LaunchedEffect runs once when the screen loads.
    // We fetch the request document to figure out who the other person is.
    LaunchedEffect(requestId) {
        db.collection("requests").document(requestId).get().addOnSuccessListener { doc ->
            val senderId = doc.getString("senderId") ?: ""
            val receiverId = doc.getString("receiverId") ?: ""

            // If I am the sender, the other person is the receiver. If not, the other person is the sender.
            otherPersonId = if (senderId == currentUser?.uid) receiverId else senderId

            // Once we have their ID, fetch their available time slots
            if (otherPersonId.isNotEmpty()) {
                db.collection("users").document(otherPersonId).get().addOnSuccessListener { userDoc ->
                    val slots = userDoc.get("availableSlots") as? List<*>
                    otherPersonSlots = slots?.filterIsInstance<String>() ?: emptyList()
                }
            }
        }
        // Fetch our own name from Firestore
        if (currentUser != null) {
            db.collection("users").document(currentUser.uid).get().addOnSuccessListener { doc ->
                myName = doc.getString("name") ?: "A Student"
            }
        }
    }

    // 4. MARKING MESSAGES AS SEEN
    // When the user opens the chat, we find all unread messages sent by the OTHER person
    // and update them to 'isSeen = true'. This triggers the "Seen" text on their screen.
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
                            doc.reference.update("isRead", true, "isSeen", true)
                        }
                    }
                    // Tell the MainContainer to clear the red badge
                    onMessageSeen()
                }
            // Remove our typing status when we leave the screen
            db.collection("requests").document(requestId).update("typing_status", false)
        }
    }

    // 5. LIVE TYPING INDICATOR
    // We listen to the 'typing_status' field on the request document in real-time.
    // If the other person starts typing, it instantly updates our UI.
    LaunchedEffect(requestId, currentUser?.uid) {
        db.collection("requests").document(requestId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    isOtherPersonTyping = snapshot.getBoolean("typing_status") ?: false
                }
            }
    }

    // 6. IMAGE HANDLING (Base64 Conversion)
    // Helper function to convert a Bitmap to Base64 and send it as a message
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
            db.collection("requests").document(requestId).collection("messages").add(newMessage)
        }
    }

    // Launcher for taking a new photo with the camera
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            // Resize and compress the image to avoid hitting Firestore's 1MB document limit
            val resizedBitmap = it.scale(400, 400)
            val outputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val bytes = outputStream.toByteArray()
            sendImageMessage(Base64.encodeToString(bytes, Base64.DEFAULT))
        }
    }

    // Launcher for choosing an existing photo from the phone's gallery
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val resizedBitmap = Bitmap.createScaledBitmap(bitmap, 400, 400, true)
            val outputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val bytes = outputStream.toByteArray()
            sendImageMessage(Base64.encodeToString(bytes, Base64.DEFAULT))
        }
    }

    // Permission launcher for the camera
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) cameraLauncher.launch(null)
    }

    // 7. LIVE MESSAGES LISTENER
    // This listens to the 'messages' sub-collection and updates the UI whenever
    // a new message is sent or received.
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
                        if (msg != null) fetchedMessages.add(msg)
                    }
                    messagesList = fetchedMessages
                }
            }
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF673AB7), Color(0xFF2196F3))
    )

    // 8. UI MODALS (Bottom Sheet, Dialogs)

    // IMAGE SOURCE BOTTOM SHEET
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

    // BOOK SESSION DIALOG
    if (showSessionDialog) {
        AlertDialog(
            onDismissRequest = { if (!showSuccessMessage) showSessionDialog = false },
            title = { Text("Book a Session") },
            text = {
                Column {
                    if (showSuccessMessage) {
                        Text("Session booked successfully!", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                    } else {
                        // Ask what skill they are learning
                        OutlinedTextField(
                            value = sessionSkill,
                            onValueChange = { sessionSkill = it },
                            label = { Text("What are you learning?") },
                            placeholder = { Text("e.g., Python") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Available Slots from $otherPersonName:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        // Display their available slots as clickable Chips
                        if (otherPersonSlots.isEmpty()) {
                            Text("They haven't added any time slots yet.", color = Color.Red, fontSize = 12.sp)
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                otherPersonSlots.forEach { slot ->
                                    InputChip(
                                        selected = false,
                                        onClick = {
                                            if (sessionSkill.isNotBlank() && currentUser != null) {
                                                isBooking = true

                                                // 1. Create the session in Firestore
                                                val sessionData = hashMapOf(
                                                    "requestId" to requestId,
                                                    "dateTime" to slot,
                                                    "skill" to sessionSkill,
                                                    "senderId" to currentUser.uid,
                                                    "senderName" to myName,
                                                    "receiverId" to otherPersonId,
                                                    "receiverName" to otherPersonName,
                                                    "status" to "upcoming",
                                                    "timestamp" to System.currentTimeMillis()
                                                )
                                                db.collection("sessions").add(sessionData)

                                                // 2. Remove this slot from the other person's availability
                                                // so no one else can book the same time.
                                                val updatedSlots = otherPersonSlots.filter { it != slot }
                                                db.collection("users").document(otherPersonId).update("availableSlots", updatedSlots)

                                                isBooking = false
                                                showSuccessMessage = true
                                            }
                                        },
                                        label = { Text(slot) }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (showSuccessMessage) {
                    Button(onClick = {
                        showSessionDialog = false
                        showSuccessMessage = false
                        sessionSkill = ""
                    }) {
                        Text("OK")
                    }
                }
            },
            dismissButton = {
                if (!showSuccessMessage) {
                    TextButton(onClick = { showSessionDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    // LEAVE REVIEW DIALOG
    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { if (!showReviewSuccess) showReviewDialog = false },
            title = { Text("Leave a Review") },
            text = {
                Column {
                    if (showReviewSuccess) {
                        Text(" Review submitted! Thank you.", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                    } else {
                        Text("How was your experience with $otherPersonName?")
                        Spacer(modifier = Modifier.height(16.dp))

                        // Interactive 5-Star Rating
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
                        OutlinedTextField(
                            value = reviewText,
                            onValueChange = { reviewText = it },
                            label = { Text("Write a short review...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (showReviewSuccess) {
                    Button(onClick = { showReviewDialog = false; showReviewSuccess = false; reviewText = ""; rating = 5 }) {
                        Text("OK")
                    }
                } else {
                    Button(
                        onClick = {
                            if (otherPersonId.isNotEmpty() && currentUser != null) {
                                // Save the review inside a sub-collection of the other person's profile
                                val reviewData = hashMapOf(
                                    "rating" to rating,
                                    "reviewText" to reviewText,
                                    "reviewerName" to myName,
                                    "timestamp" to System.currentTimeMillis()
                                )
                                db.collection("users").document(otherPersonId)
                                    .collection("reviews").add(reviewData)
                                    .addOnSuccessListener {
                                        showReviewSuccess = true
                                    }
                            }
                        }
                    ) {
                        Text("Submit")
                    }
                }
            }
        )
    }

    // 9. MAIN UI LAYOUT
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

            // Name and Typing Indicator
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Chat with $otherPersonName",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isOtherPersonTyping) {
                    Text("Typing...", color = Color(0xFFA5D6A7), fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.weight(1f))

            // Book Session Button
            IconButton(onClick = { showSessionDialog = true }) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = "Book Session", tint = Color.White)
            }

            // Leave Review Button
            IconButton(onClick = { showReviewDialog = true }) {
                Icon(Icons.Filled.Star, contentDescription = "Leave Review", tint = Color(0xFFFFD54F))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CHAT MESSAGES LIST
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
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMine) Color.White else Color(0xFFE1BEE7)
                        ),
                        modifier = Modifier.widthIn(max = 250.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            // Show text if the message contains it
                            if (message.text.isNotEmpty()) {
                                Text(
                                    text = message.text,
                                    modifier = Modifier.padding(4.dp),
                                    color = if (isMine) Color(0xFF673AB7) else Color.Black
                                )
                            }
                            // Show image if the message contains it
                            if (message.imageBase64.isNotEmpty()) {
                                val imageBytes = Base64.decode(message.imageBase64, Base64.DEFAULT)
                                val decodedImage = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                Image(
                                    bitmap = decodedImage.asImageBitmap(),
                                    contentDescription = "Chat Image",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().padding(4.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                    // Show "Seen" text under my message if the other person read it
                    if (isMine && message.isSeen) {
                        Text(text = "Seen", color = Color(0xFFA5D6A7), fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp, end = 4.dp))
                    }
                }
            }
        }

        // INPUT BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .imePadding(), // Pushes the row up when the keyboard opens
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Camera/Gallery Button
            IconButton(
                onClick = { showBottomSheet = true },
                modifier = Modifier.background(Color.White, RoundedCornerShape(50)).size(48.dp)
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = "Camera", tint = Color(0xFF673AB7))
            }
            Spacer(modifier = Modifier.width(8.dp))

            // Text Field
            OutlinedTextField(
                value = messageText,
                onValueChange = {
                    messageText = it
                    // Update the typing status in the database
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
                        val newMessage = hashMapOf(
                            "senderId" to currentUser.uid,
                            "text" to messageText,
                            "imageBase64" to "",
                            "timestamp" to System.currentTimeMillis(),
                            "isRead" to false,
                            "isSeen" to false
                        )
                        db.collection("requests").document(requestId).collection("messages")
                            .add(newMessage)
                            .addOnSuccessListener {
                                messageText = ""
                                db.collection("requests").document(requestId).update("typing_status", false)
                            }
                    }
                },
                modifier = Modifier.background(Color.White, RoundedCornerShape(50)).size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color(0xFF673AB7))
            }
        }
    }
}