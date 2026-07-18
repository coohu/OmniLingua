package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.Session
import com.example.ui.localization.LocaleStrings
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: MainViewModel) {
    val sessions by viewModel.sessions.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()

    val uiLanguage by viewModel.uiLanguage.collectAsState()
    val strings = LocaleStrings.get(uiLanguage)

    var isCreatingSession by remember { mutableStateOf(false) }

    var newTitle by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf("English") }
    var selectedDifficulty by remember { mutableStateOf("Beginner") }

    val languages = listOf("English", "Japanese", "French", "Spanish")
    val difficulties = listOf("Beginner", "Intermediate", "Advanced")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF020617))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // --- Custom generated hero banner image ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = strings.convLabs,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xFF0F172A))
                            )
                        )
                )
                Text(
                    text = strings.convLabs,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                )
            }

            // --- Primary Action: Create New Session Banner ---
            if (!isCreatingSession) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clickable { isCreatingSession = true }
                        .testTag("new_session_trigger"),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2563EB)), // bright blue
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AddComment, contentDescription = "New chat", tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(strings.newSessionTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(strings.newSessionDesc, color = Color(0xFFBFDBFE), fontSize = 12.sp)
                            }
                        }
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Go", tint = Color.White)
                    }
                }
            } else {
                // --- Session Customization Form ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.initSession, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            IconButton(onClick = { isCreatingSession = false }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = strings.cancelBtn, tint = Color(0xFF94A3B8))
                            }
                        }

                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text(strings.sessionNamePlaceholder) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedLabelColor = Color(0xFF3B82F6),
                                unfocusedLabelColor = Color(0xFF94A3B8)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("session_name_input")
                        )

                        // Target Language Selector
                        Text(strings.targetLanguage, color = Color(0xFF94A3B8), fontSize = 12.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            languages.forEach { lang ->
                                Button(
                                    onClick = { selectedLanguage = lang },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedLanguage == lang) Color(0xFF3B82F6) else Color(0xFF334155)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Text(lang, color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }

                        // Difficulty Selector
                        Text(strings.difficultyLevel, color = Color(0xFF94A3B8), fontSize = 12.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            difficulties.forEach { diff ->
                                Button(
                                    onClick = { selectedDifficulty = diff },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedDifficulty == diff) Color(0xFF3B82F6) else Color(0xFF334155)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Text(diff, color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val finalTitle = if (newTitle.trim().isEmpty()) "${strings.practicePrefix} $selectedLanguage" else newTitle
                                viewModel.createNewSession(finalTitle, selectedLanguage, selectedDifficulty)
                                isCreatingSession = false
                                newTitle = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("initialize_session_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(strings.beginBtn, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text(
                text = strings.sessionHistoryLogs,
                color = Color(0xFF94A3B8),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
            )

            // --- History Sessions List ---
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sessions) { session ->
                    val isActive = activeSessionId == session.id

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setActiveSession(session.id)
                                viewModel.navigateTo(AppScreen.CHAT)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) Color(0xFF1E293B) else Color(0xFF0F172A)
                        ),
                        border = if (isActive) CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(Color(0xFF3B82F6), Color(0xFF10B981)))) else null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Default.Forum else Icons.Default.ChatBubbleOutline,
                                    contentDescription = "Session",
                                    tint = if (isActive) Color(0xFF3B82F6) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = session.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Text(
                                            text = session.targetLanguage,
                                            color = Color(0xFF60A5FA),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "•",
                                            color = Color(0xFF475569),
                                            fontSize = 11.sp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = session.difficultyLevel,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { viewModel.deleteSession(session.id) },
                                modifier = Modifier.testTag("delete_session_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Session",
                                    tint = Color(0xFFEF4444).copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
