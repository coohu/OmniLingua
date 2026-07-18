package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.localization.LocaleStrings
import com.example.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val prefs = viewModel.preferences
    val context = LocalContext.current

    val uiLanguage by viewModel.uiLanguage.collectAsState()
    val strings = LocaleStrings.get(uiLanguage)

    // Local mutable state for credentials inputs
    var googleKey by remember { mutableStateOf(prefs.googleApiKey) }
    var openaiKey by remember { mutableStateOf(prefs.openaiApiKey) }
    var openaiUrl by remember { mutableStateOf(prefs.openaiBaseUrl) }
    var anthropicKey by remember { mutableStateOf(prefs.anthropicApiKey) }
    var anthropicUrl by remember { mutableStateOf(prefs.anthropicBaseUrl) }
    var ollamaUrl by remember { mutableStateOf(prefs.ollamaBaseUrl) }

    var currentProvider by remember { mutableStateOf(prefs.currentProvider) }
    var currentModel by remember { mutableStateOf(prefs.currentModel) }
    var fallbackProvider by remember { mutableStateOf(prefs.fallbackProvider) }
    var fallbackModel by remember { mutableStateOf(prefs.fallbackModel) }

    var ttsSpeed by remember { mutableStateOf(prefs.ttsSpeed) }
    var ttsPitch by remember { mutableStateOf(prefs.ttsPitch) }
    var showTranslation by remember { mutableStateOf(prefs.showTranslationByDefault) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Header Banner ---
        Text(
            text = strings.settingsTitle,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        // --- UI Language Settings ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.testTag("ui_language_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.uiLanguageLabel,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.uiLanguageDesc,
                    color = Color(0xFF64748B),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val languages = listOf("en" to "English", "zh" to "中文")
                    languages.forEach { (code, label) ->
                        Button(
                            onClick = {
                                viewModel.setUiLanguage(code)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiLanguage == code) Color(0xFF3B82F6) else Color(0xFF334155)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lang_btn_$code")
                        ) {
                            Text(text = label, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // --- Active Node Configuration ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = strings.activeLlmNode,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Selector
                Text(text = strings.activeProvider, color = Color(0xFF94A3B8), fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val providers = listOf("google", "openai", "anthropic", "ollama")
                    providers.forEach { provider ->
                        Button(
                            onClick = {
                                currentProvider = provider
                                // Provide sensible model default
                                currentModel = when (provider) {
                                    "google" -> "gemini-3.5-flash"
                                    "openai" -> "gpt-4o-mini"
                                    "anthropic" -> "claude-3-5-sonnet-20241022"
                                    "ollama" -> "llama3"
                                    else -> ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (currentProvider == provider) Color(0xFF3B82F6) else Color(0xFF334155)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            val displayName = provider.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            Text(text = displayName, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = currentModel,
                    onValueChange = { currentModel = it },
                    label = { Text(strings.modelIdentifier) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("active_model_input")
                )
            }
        }

        // --- Multi-Provider Credentials Settings ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.apiKeyManagement,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.apiKeyDesc,
                    color = Color(0xFF64748B),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                HorizontalDivider(color = Color(0xFF334155))

                // --- Google ---
                Text(text = "Google Gemini", color = Color(0xFF60A5FA), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = googleKey,
                    onValueChange = { googleKey = it },
                    label = { Text(strings.geminiApiKey) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("google_key_input")
                )

                // --- OpenAI ---
                Text(text = "OpenAI", color = Color(0xFF10B981), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = openaiKey,
                    onValueChange = { openaiKey = it },
                    label = { Text(strings.openaiApiKey) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("openai_key_input")
                )
                OutlinedTextField(
                    value = openaiUrl,
                    onValueChange = { openaiUrl = it },
                    label = { Text(strings.openaiBaseUrl) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("openai_url_input")
                )

                // --- Anthropic ---
                Text(text = "Anthropic Claude", color = Color(0xFFF59E0B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = anthropicKey,
                    onValueChange = { anthropicKey = it },
                    label = { Text(strings.claudeApiKey) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("anthropic_key_input")
                )
                OutlinedTextField(
                    value = anthropicUrl,
                    onValueChange = { anthropicUrl = it },
                    label = { Text(strings.claudeBaseUrl) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("anthropic_url_input")
                )

                // --- Ollama ---
                Text(text = "Ollama Local Node", color = Color(0xFFEC4899), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = ollamaUrl,
                    onValueChange = { ollamaUrl = it },
                    label = { Text(strings.ollamaUrl) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF3B82F6),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("ollama_url_input")
                )
            }
        }

        // --- High-Availability Fallback Settings ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = strings.fallbackTitle,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(text = strings.fallbackProvider, color = Color(0xFF94A3B8), fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val fallbacks = listOf("none", "google", "openai", "ollama")
                    fallbacks.forEach { fProvider ->
                        Button(
                            onClick = { fallbackProvider = fProvider },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (fallbackProvider == fProvider) Color(0xFFEF4444) else Color(0xFF334155) // Red fallback indication
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            val displayName = fProvider.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            Text(text = displayName, color = Color.White, fontSize = 11.sp)
                        }
                    }
                }

                if (fallbackProvider != "none") {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = fallbackModel,
                        onValueChange = { fallbackModel = it },
                        label = { Text(strings.fallbackModel) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color(0xFF3B82F6),
                            unfocusedLabelColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // --- Audio & TTS Configurations ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.ttsSettingsTitle,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                // Speed Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = strings.ttsRate, color = Color(0xFF94A3B8), fontSize = 13.sp)
                        Text(text = String.format("%.2fx", ttsSpeed), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = ttsSpeed,
                        onValueChange = { ttsSpeed = it },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF3B82F6), activeTrackColor = Color(0xFF3B82F6))
                    )
                }

                // Pitch Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = strings.ttsPitch, color = Color(0xFF94A3B8), fontSize = 13.sp)
                        Text(text = String.format("%.2fx", ttsPitch), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = ttsPitch,
                        onValueChange = { ttsPitch = it },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF3B82F6), activeTrackColor = Color(0xFF3B82F6))
                    )
                }

                // Translation switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = strings.defaultTranslator, color = Color.White, fontSize = 14.sp)
                        Text(text = strings.defaultTranslatorDesc, color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                    Switch(
                        checked = showTranslation,
                        onCheckedChange = { showTranslation = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF3B82F6), checkedTrackColor = Color(0xFF2563EB).copy(alpha = 0.5f))
                    )
                }
            }
        }

        // --- Save Buttons ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    // Apply back to preferences persistence
                    prefs.googleApiKey = googleKey
                    prefs.openaiApiKey = openaiKey
                    prefs.openaiBaseUrl = openaiUrl
                    prefs.anthropicApiKey = anthropicKey
                    prefs.anthropicBaseUrl = anthropicUrl
                    prefs.ollamaBaseUrl = ollamaUrl

                    prefs.currentProvider = currentProvider
                    prefs.currentModel = currentModel
                    prefs.fallbackProvider = fallbackProvider
                    prefs.fallbackModel = fallbackModel

                    prefs.ttsSpeed = ttsSpeed
                    prefs.ttsPitch = ttsPitch
                    prefs.showTranslationByDefault = showTranslation

                    Toast.makeText(context, strings.saveSuccess, Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), // emerald green
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_settings_button")
            ) {
                Icon(imageVector = Icons.Default.Save, contentDescription = strings.saveConfig)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.saveConfig, color = Color.White)
            }
        }
    }
}
