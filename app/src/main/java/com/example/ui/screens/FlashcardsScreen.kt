package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.Flashcard
import com.example.ui.localization.LocaleStrings
import com.example.ui.viewmodel.MainViewModel

@Composable
fun FlashcardsScreen(viewModel: MainViewModel) {
    val flashcards by viewModel.flashcards.collectAsState()
    var isAddingCard by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(0) } // 0: Study/Leitner Review, 1: Vocabulary Book List

    val uiLanguage by viewModel.uiLanguage.collectAsState()
    val strings = LocaleStrings.get(uiLanguage)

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
            // --- Custom Tab Headers ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                TabButton(
                    text = strings.leitnerStudy,
                    isActive = activeTab == 0,
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = 0 }
                )
                TabButton(
                    text = "${strings.myDictionary} (${flashcards.size})",
                    isActive = activeTab == 1,
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = 1 }
                )
            }

            if (flashcards.isEmpty()) {
                EmptyStateView(strings)
            } else {
                when (activeTab) {
                    0 -> LeitnerStudyTab(flashcards, viewModel, strings)
                    1 -> VocabularyBookTab(flashcards, viewModel, strings)
                }
            }
        }

        // --- Floating Action Button to Add word manually ---
        FloatingActionButton(
            onClick = { isAddingCard = true },
            containerColor = Color(0xFF3B82F6),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("add_word_fab")
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = strings.addWordFab)
        }

        // --- Manual Addition Dialog ---
        if (isAddingCard) {
            AddFlashcardDialog(
                strings = strings,
                onDismiss = { isAddingCard = false },
                onAdd = { word, definition, translation, context ->
                    viewModel.addManualFlashcard(word, definition, translation, context)
                    isAddingCard = false
                }
            )
        }
    }
}

@Composable
fun TabButton(text: String, isActive: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) Color(0xFF3B82F6) else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isActive) Color.White else Color(0xFF94A3B8),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// --- Leitner Study Tab ---
@Composable
fun LeitnerStudyTab(flashcards: List<Flashcard>, viewModel: MainViewModel, strings: LocaleStrings.Dictionary) {
    // Standard Leitner review schedules: only show cards whose review time is in the past
    val now = System.currentTimeMillis()
    val dueCards = flashcards.filter { it.nextReviewTime <= now }

    var currentCardIndex by remember { mutableStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    // Reset card flip whenever the active card changes
    LaunchedEffect(currentCardIndex) {
        isFlipped = false
    }

    if (dueCards.isEmpty()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = strings.allCaughtUp,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.allCaughtUp,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.noDueCardsDesc,
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }
        }
    } else {
        val activeCardIndex = currentCardIndex.coerceAtMost(dueCards.size - 1)
        val activeCard = dueCards[activeCardIndex]

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Stats indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.dueReview}: ${activeCardIndex + 1} / ${dueCards.size}",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2563EB).copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Leitner Box ${activeCard.boxNumber}",
                        color = Color(0xFF60A5FA),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // --- Flippable Card Body with rotation animation ---
            val rotationState by animateFloatAsState(
                targetValue = if (isFlipped) 180f else 0f,
                animationSpec = tween(durationMillis = 400), label = "rotation"
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer {
                        rotationY = rotationState
                        cameraDistance = 8 * density
                    }
                    .clickable { isFlipped = !isFlipped }
                    .testTag("flip_flashcard"),
                colors = CardDefaults.cardColors(
                    containerColor = if (isFlipped) Color(0xFF1E293B) else Color(0xFF334155)
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (rotationState <= 90f) {
                        // Front side
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Word",
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = activeCard.word,
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            if (!activeCard.phonetic.isNullOrEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = activeCard.phonetic,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 16.sp
                               )
                            }
                            if (!activeCard.contextSentence.isNullOrEmpty()) {
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = "\"${activeCard.contextSentence}\"",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Light,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 20.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(32.dp))
                            Text(
                                text = strings.revealDefinition,
                                color = Color(0xFF94A3B8).copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        // Back side (flipped 180 deg)
                        Column(
                            modifier = Modifier.graphicsLayer { rotationY = 180f },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = activeCard.word,
                                color = Color(0xFF60A5FA),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = activeCard.translation,
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = activeCard.definition,
                                color = Color(0xFFCBD5E1),
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 21.sp,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            Spacer(modifier = Modifier.height(32.dp))
                            Text(
                                text = strings.flipBack,
                                color = Color(0xFF94A3B8).copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Leitner review actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Forgot/Box 1
                Button(
                    onClick = {
                        viewModel.markFlashcardResult(activeCard, remembered = false)
                        isFlipped = false
                        if (currentCardIndex < dueCards.size - 1) {
                            currentCardIndex++
                        } else {
                            currentCardIndex = 0
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("forgot_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = strings.forgot, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.forgot, color = Color.White)
                }

                // Remembered/Box Up
                Button(
                    onClick = {
                        viewModel.markFlashcardResult(activeCard, remembered = true)
                        isFlipped = false
                        if (currentCardIndex < dueCards.size - 1) {
                            currentCardIndex++
                        } else {
                            currentCardIndex = 0
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("remembered_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = strings.remembered, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.remembered, color = Color.White)
                }
            }
        }
    }
}

// --- Dictionary Book List Tab ---
@Composable
fun VocabularyBookTab(flashcards: List<Flashcard>, viewModel: MainViewModel, strings: LocaleStrings.Dictionary) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(flashcards) { card ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.word,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!card.phonetic.isNullOrEmpty()) {
                            Text(
                                text = card.phonetic,
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Text(
                            text = "${card.translation} — ${card.definition}",
                            color = Color(0xFFCBD5E1),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF334155)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Box ${card.boxNumber}",
                                    color = Color(0xFF60A5FA),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Lang: ${card.language}",
                                color = Color(0xFF64748B),
                                fontSize = 10.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.deleteFlashcard(card.id) },
                        modifier = Modifier
                            .testTag("delete_flashcard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Flashcard",
                            tint = Color(0xFFEF4444)
                        )
                    }
                }
            }
        }
    }
}

// --- Empty State ---
@Composable
fun EmptyStateView(strings: LocaleStrings.Dictionary) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Book,
            contentDescription = strings.noVocabTitle,
            tint = Color(0xFF475569),
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = strings.noVocabTitle,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = strings.noVocabDesc,
            color = Color(0xFF64748B),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
    }
}

// --- Add Manual Card Dialog ---
@Composable
fun AddFlashcardDialog(
    strings: LocaleStrings.Dictionary,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String) -> Unit
) {
    var word by remember { mutableStateOf("") }
    var definition by remember { mutableStateOf("") }
    var translation by remember { mutableStateOf("") }
    var contextSentence by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.addWordTitle,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        containerColor = Color(0xFF1E293B),
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text(strings.wordLabel) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_input")
                )

                OutlinedTextField(
                    value = translation,
                    onValueChange = { translation = it },
                    label = { Text(strings.translationLabel) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translation_input")
                )

                OutlinedTextField(
                    value = definition,
                    onValueChange = { definition = it },
                    label = { Text(strings.definitionLabel) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("definition_input")
                )

                OutlinedTextField(
                    value = contextSentence,
                    onValueChange = { contextSentence = it },
                    label = { Text(strings.exampleLabel) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("context_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (word.isNotEmpty() && translation.isNotEmpty()) {
                        onAdd(word, definition, translation, contextSentence)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                enabled = word.isNotEmpty() && translation.isNotEmpty()
            ) {
                Text(strings.addBtn, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn, color = Color(0xFF94A3B8))
            }
        }
    )
}
