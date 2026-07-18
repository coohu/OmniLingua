package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CorrectionReport
import com.example.ui.localization.LocaleStrings
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ReportsScreen(viewModel: MainViewModel) {
    val reports by viewModel.reports.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val activeSession by viewModel.activeSession.collectAsState()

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
        if (reports.isEmpty()) {
            EmptyReportsState(strings)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // --- Dashboard Header & Competency Radar ---
                item {
                    CompetencyScoreDashboard(reports.size, messages.filter { it.role == "user" }.size, strings)
                }

                item {
                    Text(
                        text = strings.reportsTitle,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                // --- Corrections list ---
                items(reports) { report ->
                    CorrectionItemCard(report, viewModel, activeSession?.targetLanguage ?: "English", strings)
                }
            }
        }
    }
}

// --- Skill Level Evaluation Board ---
@Composable
fun CompetencyScoreDashboard(correctionCount: Int, totalTurns: Int, strings: LocaleStrings.Dictionary) {
    // Dynamically calculate approximate competencies
    val baseAccuracy = if (totalTurns > 0) {
        (100 - (correctionCount.toFloat() / totalTurns.toFloat() * 100f)).coerceIn(50f, 98f)
    } else {
        90f
    }
    
    val baseFluency = (65f + (totalTurns * 2f)).coerceAtMost(95f)
    val baseVocab = (55f + (totalTurns * 1.5f)).coerceAtMost(90f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = strings.competencyTitle,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Progress Indicators
            CompetencyProgressBar(label = strings.grammarAccuracy, score = baseAccuracy, color = Color(0xFF10B981))
            Spacer(modifier = Modifier.height(12.dp))
            CompetencyProgressBar(label = strings.fluency, score = baseFluency, color = Color(0xFF3B82F6))
            Spacer(modifier = Modifier.height(12.dp))
            CompetencyProgressBar(label = strings.vocabComplexity, score = baseVocab, color = Color(0xFFF59E0B))

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(12.dp))

            // Small counter labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                StatPill(count = totalTurns.toString(), label = strings.sentences)
                StatPill(count = correctionCount.toString(), label = strings.grammarFixes)
                StatPill(count = if (correctionCount == 0) "A+" else "Active", label = strings.grade)
            }
        }
    }
}

@Composable
fun CompetencyProgressBar(label: String, score: Float, color: Color) {
    val progressAnimation by animateFloatAsState(
        targetValue = score / 100f,
        animationSpec = tween(durationMillis = 800), label = "progress"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = Color(0xFF94A3B8), fontSize = 13.sp)
            Text(text = "${score.toInt()}%", color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = progressAnimation,
            color = color,
            trackColor = Color(0xFF334155),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun StatPill(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(text = label, color = Color(0xFF64748B), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

// --- Correction Item Component ---
@Composable
fun CorrectionItemCard(
    report: CorrectionReport,
    viewModel: MainViewModel,
    language: String,
    strings: LocaleStrings.Dictionary
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = strings.grammarWarning,
                        color = Color(0xFFFCA5A5),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.speakTts(report.correctedText, language) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = strings.listenCorrection,
                        tint = Color(0xFF3B82F6),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Original (Incorrect) Text
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.RemoveCircleOutline,
                    contentDescription = strings.originalError,
                    tint = Color(0xFFEF4444),
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = report.originalText,
                    color = Color(0xFFFCA5A5),
                    fontSize = 14.sp,
                    textDecoration = TextDecoration.LineThrough,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Corrected Text
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = strings.correctedExpression,
                    tint = Color(0xFF10B981),
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = report.correctedText,
                    color = Color(0xFFA7F3D0),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(10.dp))

            // Explanation / Hint
            Text(
                text = strings.tutorExplanation,
                color = Color(0xFF60A5FA),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = report.explanation,
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

// --- Empty Reports view ---
@Composable
fun EmptyReportsState(strings: LocaleStrings.Dictionary) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = strings.grammarPerfectTitle,
            tint = Color(0xFF475569),
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = strings.grammarPerfectTitle,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = strings.grammarPerfectDesc,
            color = Color(0xFF64748B),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
    }
}
