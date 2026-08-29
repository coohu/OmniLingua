package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.Message
import com.example.ui.speech.SpeechManager
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager

@Composable
private fun VoiceWaveVisualizer(audioLevel: Float, isCancel: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(40.dp)
    ) {
        val barMultipliers = listOf(0.4f, 0.7f, 1.0f, 0.8f, 0.5f)
        barMultipliers.forEach { multiplier ->
            val computedDpValue = (8f + (audioLevel * 28f * multiplier)).coerceIn(8f, 36f)
            val animatedHeight by animateDpAsState(
                targetValue = computedDpValue.dp,
                animationSpec = spring(stiffness = Spring.StiffnessHigh),
                label = "bar"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(animatedHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isCancel) Color(0xFFEF4444) else Color(0xFF10B981))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(viewModel: MainViewModel) {
    val activeSession by viewModel.activeSession.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val sttState by viewModel.sttState.collectAsState()
    val audioLevel by viewModel.audioLevel.collectAsState()
    val expandedMessageIds by viewModel.expandedMessageIds.collectAsState()
    val cuiAnnouncement by viewModel.cuiAnnouncement.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val uiLanguage by viewModel.uiLanguage.collectAsState()
    val strings = com.example.ui.localization.LocaleStrings.get(uiLanguage)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    var textInput by remember { mutableStateOf("") }
    var isPressingMic by remember { mutableStateOf(false) }
    var isDragToCancel by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startListening()
        } else {
            Toast.makeText(
                context,
                if (uiLanguage == "zh") "需要麦克风权限以使用语音功能" else "Microphone permission required for voice recording",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    // Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A), // Slate 900
                        Color(0xFF020617)  // Slate 950
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // --- Screen Header / Target Pill Bar ---
            Card(
                onClick = { viewModel.navigateTo(AppScreen.SESSION_HISTORY) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("chat_pill_bar"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = activeSession?.title ?: strings.chatLab,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Sessions",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981)) // Emerald green dot
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${activeSession?.targetLanguage ?: "English"} • ${activeSession?.difficultyLevel ?: "Beginner"}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { viewModel.stopSpeaking() },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSpeaking) Color(0xFFE2E8F0) else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                                contentDescription = strings.ttsStatus,
                                tint = if (isSpeaking) Color(0xFF0F172A) else Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }

            // --- Chat Message Feed ---
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { message ->
                    val isUser = message.role == "user"
                    val isExpanded = expandedMessageIds.contains(message.id)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        if (!isUser) {
                            // Avatar for AI (Click to replay speech)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3B82F6))
                                    .clickable {
                                        viewModel.speakTts(
                                            message.text,
                                            activeSession?.targetLanguage ?: "English"
                                        )
                                    }
                                    .align(Alignment.Top)
                                    .testTag("avatar_ai_${message.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "AI",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        // Message Box
                        Card(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .combinedClickable(
                                    onClick = { viewModel.toggleTranslation(message.id) },
                                    onLongClick = {
                                        viewModel.speakTts(
                                            message.text,
                                            activeSession?.targetLanguage ?: "English"
                                        )
                                    }
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) Color(0xFF3B82F6) else Color(0xFF1E293B)
                            ),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isUser) 16.dp else 0.dp,
                                bottomEnd = if (isUser) 0.dp else 16.dp
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = message.text,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp
                                )

                                // Phonetic Pronunciation Guide if available
                                if (!isUser && !message.phonetic.isNullOrEmpty()) {
                                    Text(
                                        text = message.phonetic,
                                        color = Color(0xFF60A5FA),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Light,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                 // Interactive translation box (expandable /旁白模式)
                                AnimatedVisibility(
                                    visible = isExpanded || viewModel.preferences.showTranslationByDefault,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    if (!message.translation.isNullOrEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .fillMaxWidth()
                                        ) {
                                            HorizontalDivider(color = Color(0xFF334155))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = message.translation,
                                                color = if (isUser) Color(0xFFDBEAFE) else Color(0xFF94A3B8),
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }

                                // Hint metadata footer
                                if (!isUser && !message.translation.isNullOrEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Translate,
                                            contentDescription = strings.tapForTranslation,
                                            tint = Color(0xFF64748B),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (isExpanded) strings.hideTranslation else strings.tapForTranslation,
                                            color = Color(0xFF64748B),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (isUser) {
                            Spacer(modifier = Modifier.width(8.dp))
                            // User Avatar (Click to replay speech)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                                    .clickable {
                                        viewModel.speakTts(
                                            message.text,
                                            activeSession?.targetLanguage ?: "English"
                                        )
                                    }
                                    .align(Alignment.Top)
                                    .testTag("avatar_user_${message.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "User Avatar",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3B82F6)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                            ) {
                                 Text(
                                    text = viewModel.preferences.characterName +" "+ strings.thinking,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (errorMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)) // deep dark red
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.clearErrorMessage() }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Dismiss", tint = Color.White)
                        }
                    }
                }
            }

            // --- Input Field and voice recording bar ---
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // --- Voice/Mic input triggers ---
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(56.dp)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED

                                    if (!hasPermission) {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        return@awaitEachGesture
                                    }

                                    isPressingMic = true
                                    isDragToCancel = false
                                    viewModel.startListening()

                                    val startY = down.position.y
                                    do {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull()
                                        if (change != null) {
                                            val offsetY = change.position.y - startY
                                            isDragToCancel = offsetY < -100f
                                        }
                                    } while (event.changes.any { it.pressed })

                                    isPressingMic = false
                                    if (isDragToCancel) {
                                        viewModel.cancelListening()
                                    } else {
                                        viewModel.stopListening()
                                    }
                                    isDragToCancel = false
                                }
                            }
                    ) {
                        val isListening = sttState == SpeechManager.SttState.LISTENING || isPressingMic
                        val pulseScale by animateFloatAsState(
                            targetValue = if (isListening) 1.3f else 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ), label = "pulse"
                        )

                        if (isListening) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDragToCancel) Color(0xFFEF4444).copy(alpha = 0.4f)
                                        else Color(0xFF10B981).copy(alpha = 0.3f)
                                    )
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isDragToCancel -> Color(0xFFEF4444)
                                        isListening -> Color(0xFF10B981)
                                        sttState == SpeechManager.SttState.PROCESSING -> Color(0xFFF59E0B)
                                        else -> Color(0xFF3B82F6)
                                    }
                                )
                                .testTag("record_audio_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    isDragToCancel -> Icons.Default.Delete
                                    sttState == SpeechManager.SttState.PROCESSING -> Icons.Default.HourglassEmpty
                                    else -> Icons.Default.Mic
                                },
                                contentDescription = strings.voiceInput,
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    TextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = {
                            Text(
                                text = when (sttState) {
                                    SpeechManager.SttState.LISTENING -> strings.listening
                                    SpeechManager.SttState.PROCESSING -> strings.analyzing
                                    else -> {
                                        val lang = activeSession?.targetLanguage ?: "language"
                                        if (uiLanguage == "zh") "用 $lang 回复..." else "Reply in $lang..."
                                    }
                                },
                                color = Color(0xFF64748B),
                                fontSize = 14.sp
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,

                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            disabledTextColor = Color.Gray,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field"),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            if (textInput.trim().isNotEmpty()) {
                                viewModel.sendMessage(textInput)
                                textInput = ""
                                focusManager.clearFocus()
                            }
                        },
                        enabled = textInput.trim().isNotEmpty() && !isLoading,
                        modifier = Modifier
                            .testTag("submit_button")
                            .clip(CircleShape)
                            .background(
                                if (textInput.trim().isNotEmpty()) Color(0xFF10B981) else Color.Transparent
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.send,
                            tint = if (textInput.trim().isNotEmpty()) Color.White else Color(0xFF475569)
                        )
                    }
                }
            }
        }
        // --- Floating Voice Recording Modal Overlay ---
        if (isPressingMic || sttState == SpeechManager.SttState.LISTENING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDragToCancel) Color(0xFF7F1D1D) else Color(0xFF1E293B)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                    modifier = Modifier
                        .padding(32.dp)
                        .width(220.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(if (isDragToCancel) Color(0xFFEF4444) else Color(0xFF10B981)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDragToCancel) Icons.Default.Delete else Icons.Default.Mic,
                                contentDescription = "Recording",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        VoiceWaveVisualizer(audioLevel = audioLevel, isCancel = isDragToCancel)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isDragToCancel) strings.releaseToCancel else strings.slideUpToCancel,
                            color = if (isDragToCancel) Color(0xFFFCA5A5) else Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = cuiAnnouncement != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp, start = 16.dp, end = 16.dp)
        ) {
            cuiAnnouncement?.let { announcement ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981)), // Emerald Green CUI success
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.OfflineBolt, contentDescription = "CUI", tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = announcement,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = { viewModel.clearCuiAnnouncement() }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = strings.cancelBtn, tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
