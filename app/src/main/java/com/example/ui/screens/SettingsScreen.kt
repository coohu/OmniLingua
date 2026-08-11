package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.localization.LocaleStrings
import com.example.ui.viewmodel.MainViewModel
import com.example.data.pref.LlmNodeConfig
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.db.ModelInfo

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val prefs = viewModel.preferences
    val context = LocalContext.current
    val uiLanguage by viewModel.uiLanguage.collectAsState()
    val strings = LocaleStrings.get(uiLanguage)
    val isZh = uiLanguage == "zh"
    var nodesList by remember { mutableStateOf(prefs.getLlmNodes().toMutableList()) }
    var expandedNodeIds by remember { mutableStateOf(setOf(nodesList.firstOrNull()?.id ?: "")) }
    var ttsSpeed by remember { mutableStateOf(prefs.ttsSpeed) }
    var ttsPitch by remember { mutableStateOf(prefs.ttsPitch) }
    var showTranslation by remember { mutableStateOf(prefs.showTranslationByDefault) }
    var characterName by remember { mutableStateOf(prefs.characterName) }
    var characterDesc by remember { mutableStateOf(prefs.characterDesc) }
    var asrSwitch by remember { mutableStateOf(prefs.asrSwitch) }
    var ttsSwitch by remember { mutableStateOf(prefs.ttsSwitch) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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

                val languages = listOf(
                    "zh" to "中文",
                    "en" to "English",
                    "ja" to "日本語",
                    "fr" to "Français",
                    "es" to "Español",
                    "de" to "Deutsch"
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    languages.chunked(3).forEach { rowLangs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowLangs.forEach { (code, label) ->
                                val isSelected = uiLanguage.equals(code, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        viewModel.setUiLanguage(code)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) Color(0xFF2563EB) else Color(0xFF0F172A),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) Color(0xFF60A5FA) else Color(0xFF334155)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("lang_btn_$code")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = label,
                                            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        nodesList.forEachIndexed { index, node ->
            val isExpanded = expandedNodeIds.contains(node.id)
            LlmNodeCard(
                index = index,
                node = node,
                totalNodes = nodesList.size,
                isExpanded = isExpanded,
                viewModel = viewModel,
                onToggleExpand = {
                    expandedNodeIds = if (isExpanded) {
                        expandedNodeIds - node.id
                    } else {
                        expandedNodeIds + node.id
                    }
                },
                onMoveUp = {
                    if (index > 0) {
                        val updated = nodesList.toMutableList()
                        val temp = updated[index]
                        updated[index] = updated[index - 1]
                        updated[index - 1] = temp
                        nodesList = updated
                    }
                },
                onMoveDown = {
                    if (index < nodesList.size - 1) {
                        val updated = nodesList.toMutableList()
                        val temp = updated[index]
                        updated[index] = updated[index + 1]
                        updated[index + 1] = temp
                        nodesList = updated
                    }
                },
                onDelete = {
                    if (nodesList.size > 1) {
                        val updated = nodesList.toMutableList()
                        updated.removeAt(index)
                        nodesList = updated
                        expandedNodeIds = expandedNodeIds - node.id
                    } else {
                        Toast.makeText(
                            context,
                            if (isZh) "保留至少一个主模型节点，无法全部删除" else "Must keep at least one model node",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onNodeChange = { updatedNode ->
                    val updated = nodesList.toMutableList()
                    updated[index] = updatedNode
                    nodesList = updated
                },
                isZh = isZh
            )
        }

        OutlinedButton(
            onClick = {
                val newNode = LlmNodeConfig(
                    id = java.util.UUID.randomUUID().toString(),
                    provider = "openai",
                    baseUrl = LlmNodeConfig.getDefaultBaseUrl("openai"),
                    apiKey = "",
                    textModelId = "",
                    audioModelId = "",
                    ttsModelId = ""
                )
                val updated = nodesList.toMutableList()
                updated.add(newNode)
                nodesList = updated
                expandedNodeIds = expandedNodeIds + newNode.id
            },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF60A5FA)),
            border = BorderStroke(1.dp, Color(0xFF3B82F6)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("add_fallback_node_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Fallback Node",
                tint = Color(0xFF60A5FA),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isZh) "添加备用节点 (Failback Node)" else "＋ Add Fallback Model Node",
                color = Color(0xFF60A5FA),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = strings.asrEnabled, color = Color.White, fontSize = 14.sp)
                        Text(text = strings.defaultAsrDesc, color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                    Switch(
                        checked = asrSwitch,
                        onCheckedChange = { asrSwitch = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF3B82F6), checkedTrackColor = Color(0xFF2563EB).copy(alpha = 0.5f))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = strings.ttsEnabled, color = Color.White, fontSize = 14.sp)
                        Text(text = strings.defaultTtsDesc, color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                    Switch(
                        checked = ttsSwitch,
                        onCheckedChange = { ttsSwitch = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF3B82F6), checkedTrackColor = Color(0xFF2563EB).copy(alpha = 0.5f))
                    )
                }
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
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = characterName,
                onValueChange = { characterName = it },
                label = { Text(if (isZh) "角色名称" else "Character Name") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedLabelColor = Color(0xFF3B82F6),
                    unfocusedLabelColor = Color(0xFF94A3B8)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = characterDesc,
                onValueChange = { characterDesc = it },
                label = { Text(if (isZh) "角色设定" else "Character Setting") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedLabelColor = Color(0xFF3B82F6),
                    unfocusedLabelColor = Color(0xFF94A3B8)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    prefs.saveLlmNodes(nodesList)
                    prefs.ttsSpeed = ttsSpeed
                    prefs.ttsPitch = ttsPitch
                    prefs.showTranslationByDefault = showTranslation
                    prefs.characterName = characterName
                    prefs.characterDesc = characterDesc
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LlmNodeCard(
    index: Int,
    node: LlmNodeConfig,
    totalNodes: Int,
    isExpanded: Boolean,
    viewModel: MainViewModel,
    onToggleExpand: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onNodeChange: (LlmNodeConfig) -> Unit,
    isZh: Boolean
) {
    val canMoveUp = index > 0
    val canMoveDown = index < totalNodes - 1
    val canDelete = totalNodes > 1

    val providerOptions = listOf(
        "google" to "Google Gemini API",
        "openai" to "OpenAI API",
        "anthropic" to "Anthropic Claude API",
        "ollama" to "Ollama  API"
    )

    val currentProviderLabel = providerOptions.find { it.first == node.provider }?.second ?: node.provider
    val borderStroke = BorderStroke(1.dp, Color(0xFF334155))

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp),
        border = borderStroke,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(0xFF3B82F6), shape = RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (index == 0) {
                                if (isZh) "主节点: $currentProviderLabel" else "Primary: $currentProviderLabel"
                            } else {
                                if (isZh) "备用节点 #${index}: $currentProviderLabel" else "Fallback #${index}: $currentProviderLabel"
                            },
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (node.textModelId.isNotEmpty()) node.textModelId else if (isZh) "未设置模型 ID" else "No Model ID Configured",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (canMoveUp) {
                        IconButton(
                            onClick = onMoveUp,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "Move Up",
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (canMoveDown) {
                        IconButton(
                            onClick = onMoveDown,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "Move Down",
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Node",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = Color(0xFF94A3B8)
                    )
                }
            }

            // Expanded Card Body
            if (isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = Color(0xFF334155))

                    // API 规格选择框
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = currentProviderLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isZh) "API 接口规格" else "API Specification") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF3B82F6),
                                unfocusedBorderColor = Color(0xFF475569),
                                focusedLabelColor = Color(0xFF60A5FA),
                                unfocusedLabelColor = Color(0xFF94A3B8),
                                focusedContainerColor = Color(0xFF0F172A),
                                unfocusedContainerColor = Color(0xFF0F172A)
                            ),
                            modifier = Modifier.fillMaxWidth()
                                .menuAnchor(
                                    type = MenuAnchorType.PrimaryNotEditable,
                                    enabled = true
                                )
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(Color(0xFF1E293B))
                        ) {
                            providerOptions.forEach { (providerKey, label) ->
                                DropdownMenuItem(
                                    text = { Text(label, color = Color.White) },
                                    onClick = {
                                        dropdownExpanded = false
                                        if (node.provider != providerKey) {
                                            val newBaseUrl = LlmNodeConfig.getDefaultBaseUrl(providerKey)
                                            onNodeChange(
                                                node.copy(
                                                    provider = providerKey,
                                                    baseUrl = newBaseUrl,
                                                    textModelId = "",
                                                    audioModelId = "",
                                                    ttsModelId = ""
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Base URL Input
                    OutlinedTextField(
                        value = node.baseUrl,
                        onValueChange = { onNodeChange(node.copy(baseUrl = it)) },
                        label = { Text(if (isZh) "基础 URL (Base URL)" else "Base URL") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF3B82F6),
                            unfocusedBorderColor = Color(0xFF475569),
                            focusedLabelColor = Color(0xFF60A5FA),
                            unfocusedLabelColor = Color(0xFF94A3B8),
                            focusedContainerColor = Color(0xFF0F172A),
                            unfocusedContainerColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // API Key Input
                    OutlinedTextField(
                        value = node.apiKey,
                        onValueChange = { onNodeChange(node.copy(apiKey = it)) },
                        label = { Text(if (isZh) "API 密钥 (API Key)" else "API Key") },
                        placeholder = {
                            if (node.provider == "google") {
                                Text(
                                    if (isZh) "留空默认使用 AI Studio Secrets" else "Defaults to AI Studio Secrets",
                                    color = Color(0xFF64748B)
                                )
                            }
                        },
                        visualTransformation = ApiKeyMaskTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF3B82F6),
                            unfocusedBorderColor = Color(0xFF475569),
                            focusedLabelColor = Color(0xFF60A5FA),
                            unfocusedLabelColor = Color(0xFF94A3B8),
                            focusedContainerColor = Color(0xFF0F172A),
                            unfocusedContainerColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    // 动态模型 ID 区域
                    val cachedModels by viewModel.getModelsForBaseUrl(node.baseUrl).collectAsState(initial = emptyList())

                    val cap1 = remember(node.textModelId, cachedModels) {
                        evaluateModelCapabilities(node.textModelId, cachedModels)
                    }

                    val isBox1Complete = cap1.isComplete
                    val showBox2 = node.textModelId.isNotBlank() && !isBox1Complete

                    val cap2 = remember(node.audioModelId, cachedModels) {
                        evaluateModelCapabilities(node.audioModelId, cachedModels)
                    }

                    val combined12InputText = cap1.hasInputText || cap2.hasInputText
                    val combined12InputAudio = cap1.hasInputAudio || cap2.hasInputAudio
                    val combined12OutputText = cap1.hasOutputText || cap2.hasOutputText
                    val combined12OutputAudio = cap1.hasOutputAudio || cap2.hasOutputAudio

                    val isCombined12Complete = combined12InputText && combined12InputAudio && combined12OutputText && combined12OutputAudio

                    val showBox3 = showBox2 && node.audioModelId.isNotBlank() && !isCombined12Complete

                    val cap3 = remember(node.ttsModelId, cachedModels) {
                        evaluateModelCapabilities(node.ttsModelId, cachedModels)
                    }

                    val totalInputText = combined12InputText || cap3.hasInputText
                    val totalInputAudio = combined12InputAudio || cap3.hasInputAudio
                    val totalOutputText = combined12OutputText || cap3.hasOutputText
                    val totalOutputAudio = combined12OutputAudio || cap3.hasOutputAudio

                    val isTotalComplete = totalInputText && totalInputAudio && totalOutputText && totalOutputAudio

                    // 1. 第一个模型 ID (主模型 / Text Model)
                    ModelAutocompleteTextField(
                        value = node.textModelId,
                        onValueChange = { onNodeChange(node.copy(textModelId = it)) },
                        label = if (isZh) "主模型 ID (Model ID #1)" else "Primary Model ID #1",
                        node = node,
                        viewModel = viewModel,
                        isZh = isZh
                    )

                    if (node.textModelId.isNotBlank()) {
                        if (isBox1Complete) {
                            Surface(
                                color = Color(0xFF065F46).copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFF059669)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isZh) "✓ 该主模型已同时具备【文字与语音】双向输入与输出能力！" else "✓ Primary model fully supports bidirectional Text & Speech input/output!",
                                        color = Color(0xFF34D399),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // 2. 第二个模型 ID (语音 / 辅助模型)
                    if (showBox2) {
                        ModelAutocompleteTextField(
                            value = node.audioModelId,
                            onValueChange = { onNodeChange(node.copy(audioModelId = it)) },
                            label = if (isZh) "语音 / 辅助模型 ID (Model ID #2)" else "Speech / Secondary Model ID #2",
                            node = node,
                            viewModel = viewModel,
                            isZh = isZh
                        )

                        if (node.audioModelId.isNotBlank()) {
                            if (isCombined12Complete) {
                                Surface(
                                    color = Color(0xFF065F46).copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0xFF059669)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isZh) "✓ 已配置的模型组合完全覆盖【文字+语音】双向输入与输出能力！" else "✓ Combined models fully support bidirectional Text & Speech input/output!",
                                            color = Color(0xFF34D399),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. 第三个模型 ID (TTS 语音合成模型)
                    if (showBox3) {
                        ModelAutocompleteTextField(
                            value = node.ttsModelId,
                            onValueChange = { onNodeChange(node.copy(ttsModelId = it)) },
                            label = if (isZh) "TTS 语音合成 / 补齐模型 ID (Model ID #3)" else "TTS / Supplementary Model ID #3",
                            node = node,
                            viewModel = viewModel,
                            isZh = isZh
                        )

                        if (node.ttsModelId.isNotBlank() && isTotalComplete) {
                            Surface(
                                color = Color(0xFF065F46).copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFF059669)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isZh) "✓ 三个模型组合已完整支持【文字+语音】双向输入与输出能力！" else "✓ Three models combined fully support Text & Speech input/output!",
                                        color = Color(0xFF34D399),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // 降级提示（如果没有选齐原生语音模型）
                    if (!isTotalComplete) {
                        Surface(
                            color = Color(0xFF1E293B),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF60A5FA),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(top = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isZh)
                                        "💡 提示：当前节点尚未配置完全涵盖原生语音的模型。缺少的部分将自动使用 Android 系统内置的语音识别 (ASR) 与语音合成 (TTS) 服务补齐，您可以直接保存并顺利对话。"
                                    else
                                        "💡 Note: Native speech models are incomplete. Missing speech capabilities will automatically fall back to Android system ASR and TTS. You can save and chat normally.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelAutocompleteTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    node: LlmNodeConfig,
    viewModel: MainViewModel,
    isZh: Boolean
) {
    val context = LocalContext.current
    val cachedModels by viewModel.getModelsForBaseUrl(node.baseUrl).collectAsState(initial = emptyList())

    var expanded by remember { mutableStateOf(false) }
    var isFetching by remember { mutableStateOf(false) }
    var selectedModelDetails by remember { mutableStateOf<ModelInfo?>(null) }

    val filteredModels = remember(value, cachedModels) {
        if (value.isBlank()) {
            cachedModels
        } else {
            cachedModels.filter {
                it.modelId.contains(value, ignoreCase = true) ||
                        it.name.contains(value, ignoreCase = true) ||
                        (it.company?.contains(value, ignoreCase = true) == true)
            }
        }
    }

    val currentModelInfo = remember(value, cachedModels) {
        cachedModels.find { it.modelId.equals(value.trim(), ignoreCase = true) }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(label) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentModelInfo != null) {
                        IconButton(
                            onClick = { selectedModelDetails = currentModelInfo },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Model Details",
                                tint = Color(0xFF60A5FA)
                            )
                        }
                    }

                    if (isFetching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp).padding(2.dp),
                            color = Color(0xFF3B82F6),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(
                            onClick = {
                                if (node.baseUrl.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        if (isZh) "请先输入 Base URL" else "Please enter Base URL first",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@IconButton
                                }
                                isFetching = true
                                viewModel.fetchModelsForBaseUrl(
                                    baseUrl = node.baseUrl,
                                    apiKey = node.apiKey,
                                    provider = node.provider
                                ) { count ->
                                    isFetching = false
                                    expanded = true
                                    val msg = if (count > 0) {
                                        if (isZh) "已获取并缓存 $count 个模型" else "Downloaded and cached $count models"
                                    } else {
                                        if (isZh) "未获取到模型列表，请检查 Base URL / Key" else "No models found, check Base URL or Key"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Fetch Models",
                                tint = Color(0xFF10B981)
                            )
                        }
                    }

                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF3B82F6),
                unfocusedBorderColor = Color(0xFF475569),
                focusedLabelColor = Color(0xFF60A5FA),
                unfocusedLabelColor = Color(0xFF94A3B8),
                focusedContainerColor = Color(0xFF0F172A),
                unfocusedContainerColor = Color(0xFF0F172A)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    type = MenuAnchorType.PrimaryEditable,
                    enabled = true
                ),
            singleLine = true
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(Color(0xFF1E293B))
                .heightIn(max = 320.dp)
        ) {
            if (filteredModels.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (cachedModels.isEmpty()) {
                                if (isZh) "暂无缓存模型，点击 ↻ 图标在线下载" else "No cached models. Click ↻ to download"
                            } else {
                                if (isZh) "未找到匹配的模型" else "No matching models found"
                            },
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        if (cachedModels.isEmpty() && node.baseUrl.isNotBlank()) {
                            isFetching = true
                            viewModel.fetchModelsForBaseUrl(node.baseUrl, node.apiKey, node.provider) { count ->
                                isFetching = false
                                val msg = if (count > 0) {
                                    if (isZh) "成功获取 $count 个模型" else "Fetched $count models"
                                } else {
                                    if (isZh) "未获取到模型列表，请检查 Base URL" else "Failed to fetch models"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            } else {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isZh) "匹配模型列表 (${filteredModels.size}/${cachedModels.size})" else "Models (${filteredModels.size}/${cachedModels.size})",
                            color = Color(0xFF60A5FA),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    onClick = {},
                    enabled = false
                )
                HorizontalDivider(color = Color(0xFF334155))

                filteredModels.forEach { modelInfo ->
                    DropdownMenuItem(
                        text = {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = modelInfo.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    if (!modelInfo.company.isNullOrBlank()) {
                                        Surface(
                                            color = Color(0xFF334155),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = modelInfo.company,
                                                color = Color(0xFFCBD5E1),
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (modelInfo.supportsPromptCache) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            color = Color(0xFF065F46),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "⚡ Cache",
                                                color = Color(0xFF34D399),
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = modelInfo.modelId,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )

                                Row(
                                    modifier = Modifier.padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (modelInfo.contextWindow > 0) {
                                        Text(
                                            text = "Ctx: ${formatTokenCount(modelInfo.contextWindow)}",
                                            color = Color(0xFF64748B),
                                            fontSize = 10.sp
                                        )
                                    }
                                    if (modelInfo.maxTokens > 0) {
                                        Text(
                                            text = "MaxOut: ${formatTokenCount(modelInfo.maxTokens)}",
                                            color = Color(0xFF64748B),
                                            fontSize = 10.sp
                                        )
                                    }
                                    if (modelInfo.inputModalities.isNotBlank()) {
                                        Text(
                                            text = "${modelInfo.inputModalities} → ${modelInfo.outputModalities}",
                                            color = Color(0xFF64748B),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { selectedModelDetails = modelInfo },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Details",
                                    tint = Color(0xFF60A5FA)
                                )
                            }
                        },
                        onClick = {
                            onValueChange(modelInfo.modelId)
                            expanded = false
                        }
                    )
                }
            }
        }
    }

    if (selectedModelDetails != null) {
        ModelDetailsDialog(
            modelInfo = selectedModelDetails!!,
            isZh = isZh,
            onDismiss = { selectedModelDetails = null },
            onSelect = {
                onValueChange(selectedModelDetails!!.modelId)
                selectedModelDetails = null
                expanded = false
            }
        )
    }
}

@Composable
fun ModelDetailsDialog(
    modelInfo: ModelInfo,
    isZh: Boolean,
    onDismiss: () -> Unit,
    onSelect: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E293B),
        title = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = modelInfo.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!modelInfo.company.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFF3B82F6).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = modelInfo.company,
                                color = Color(0xFF60A5FA),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = modelInfo.modelId,
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!modelInfo.description.isNullOrBlank()) {
                    Text(
                        text = modelInfo.description,
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp
                    )
                    HorizontalDivider(color = Color(0xFF334155))
                }

                DetailRow(
                    label = if (isZh) "上下文窗口 (Context Window)" else "Context Window",
                    value = if (modelInfo.contextWindow > 0) "${formatTokenCount(modelInfo.contextWindow)} tokens (${modelInfo.contextWindow})" else "N/A"
                )
                DetailRow(
                    label = if (isZh) "最大输出 Token (Max Tokens)" else "Max Tokens",
                    value = if (modelInfo.maxTokens > 0) "${formatTokenCount(modelInfo.maxTokens)} tokens (${modelInfo.maxTokens})" else "N/A"
                )
                DetailRow(
                    label = if (isZh) "提示词缓存 (Prompt Cache)" else "Prompt Cache",
                    value = if (modelInfo.supportsPromptCache) (if (isZh) "⚡ 支持缓存" else "⚡ Supported") else (if (isZh) "不支持" else "Not supported")
                )
                DetailRow(
                    label = if (isZh) "输入/输出模态 (Modalities)" else "Modalities",
                    value = "Input: ${modelInfo.inputModalities}  |  Output: ${modelInfo.outputModalities}"
                )

                if (!modelInfo.promptPrice.isNullOrBlank() || !modelInfo.completionPrice.isNullOrBlank()) {
                    DetailRow(
                        label = if (isZh) "价格 (Pricing)" else "Pricing",
                        value = "Input: ${modelInfo.promptPrice ?: "0"}  /  Output: ${modelInfo.completionPrice ?: "0"}" +
                                if (!modelInfo.cachePrice.isNullOrBlank()) "  /  Cache: ${modelInfo.cachePrice}" else ""
                    )
                }

                if (!modelInfo.supportedApis.isNullOrBlank()) {
                    DetailRow(
                        label = if (isZh) "支持接口规格 (APIs)" else "Supported APIs",
                        value = modelInfo.supportedApis
                    )
                }

                DetailRow(
                    label = if (isZh) "Base URL" else "Base URL",
                    value = modelInfo.baseUrl
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSelect,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6))
            ) {
                Text(if (isZh) "填入模型 ID" else "Select Model")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isZh) "关闭" else "Close", color = Color(0xFF94A3B8))
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(text = label, color = Color(0xFF64748B), fontSize = 11.sp)
        Text(text = value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

private fun formatTokenCount(count: Long): String {
    if (count <= 0) return "N/A"
    return when {
        count >= 1_000_000 -> "${count / 1_000_000}M"
        count >= 1_000 -> "${count / 1_000}k"
        else -> "$count"
    }
}
class ApiKeyMaskTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val pn = 12
        val an = 4
        val originalText = text.text
        if (originalText.length <= pn+an) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val prefix = originalText.take(pn)
        val suffix = originalText.takeLast(an)
        val mask = "**********"
        val transformed = prefix + mask + suffix
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return when {
                    offset <= pn -> offset
                    offset >= originalText.length - an -> offset - originalText.length + transformed.length
                    else -> pn + mask.length
                }
            }
            override fun transformedToOriginal(offset: Int): Int {
                return when {
                    offset <= pn -> offset
                    offset >= transformed.length - an -> offset - transformed.length + originalText.length
                    else -> pn
                }
            }
        }
        return TransformedText(AnnotatedString(transformed), offsetMapping)
    }
}

data class NodeModelCapabilities(
    val hasInputText: Boolean = false,
    val hasInputAudio: Boolean = false,
    val hasOutputText: Boolean = false,
    val hasOutputAudio: Boolean = false
) {
    val isComplete: Boolean
        get() = hasInputText && hasInputAudio && hasOutputText && hasOutputAudio
}

private fun evaluateModelCapabilities(
    modelId: String,
    cachedModels: List<ModelInfo>
): NodeModelCapabilities {
    val trimmed = modelId.trim()
    if (trimmed.isBlank()) {
        return NodeModelCapabilities(
            hasInputText = false,
            hasInputAudio = false,
            hasOutputText = false,
            hasOutputAudio = false
        )
    }

    val info = cachedModels.find { it.modelId.equals(trimmed, ignoreCase = true) }
    if (info != null) {
        val inMods = info.inputModalities.lowercase()
        val outMods = info.outputModalities.lowercase()

        val inText = inMods.contains("text") || inMods.isBlank()
        val inAudio = inMods.contains("audio") || inMods.contains("speech")
        val outText = outMods.contains("text") || outMods.isBlank()
        val outAudio = outMods.contains("audio") || outMods.contains("speech")

        return NodeModelCapabilities(
            hasInputText = inText,
            hasInputAudio = inAudio,
            hasOutputText = outText,
            hasOutputAudio = outAudio
        )
    }

    val lower = trimmed.lowercase()
    val isStt = lower.contains("whisper") || lower.contains("stt") || lower.contains("speech-to-text") || lower.contains("asr") || lower.contains("transcrib")
    val isTts = lower.contains("tts") || lower.contains("text-to-speech") || lower.contains("synthesiz") || lower.contains("voice")
    val isOmni = lower.contains("realtime") || lower.contains("omni") || lower.contains("native-audio") || lower.contains("gemini-2.0") || lower.contains("gemini-3.5-flash") || lower.contains("gemini-3.6-flash")

    if (isOmni) {
        return NodeModelCapabilities(
            hasInputText = true,
            hasInputAudio = true,
            hasOutputText = true,
            hasOutputAudio = true
        )
    }

    if (isStt) {
        return NodeModelCapabilities(
            hasInputText = true,
            hasInputAudio = true,
            hasOutputText = true,
            hasOutputAudio = false
        )
    }

    if (isTts) {
        return NodeModelCapabilities(
            hasInputText = true,
            hasInputAudio = false,
            hasOutputText = true,
            hasOutputAudio = true
        )
    }

    return NodeModelCapabilities(
        hasInputText = true,
        hasInputAudio = false,
        hasOutputText = true,
        hasOutputAudio = false
    )
}