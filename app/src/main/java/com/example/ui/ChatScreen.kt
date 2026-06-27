package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.ChatMessage
import com.example.data.ChatSession
import kotlinx.coroutines.launch

// Color Definitions for a Premium Cosmic Slate Theme
val CosmicBg = Color(0xFF090A12)
val SpaceSlate = Color(0xFF141624)
val SlateCard = Color(0xFF1D2138)
val BorderColor = Color(0xFF2C3254)
val NeonPurple = Color(0xFF8B5CF6)
val NeonTeal = Color(0xFF14B8A6)
val GhostText = Color(0xFF94A3B8)
val PureWhite = Color(0xFFF8FAFC)

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val sessions by viewModel.sessions.collectAsState()
    val currentSession by viewModel.currentSession.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            // Tablet/Landscape Mode: Side-by-Side Permanent Split Screen
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                        .background(SpaceSlate)
                        .border(width = 1.dp, color = BorderColor, shape = RoundedCornerShape(0.dp))
                ) {
                    SidebarContent(
                        sessions = sessions,
                        currentSession = currentSession,
                        onSelectSession = { viewModel.selectSession(it) },
                        onNewSession = { viewModel.createNewSession(it.title, it.systemRole, it.temperature) },
                        onDeleteSession = { viewModel.deleteSession(it) }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    MainConsole(
                        currentSession = currentSession,
                        messages = messages,
                        isLoading = isLoading,
                        onSendMessage = { viewModel.sendMessage(it) },
                        onClearMessages = { currentSession?.let { s -> viewModel.clearMessages(s.id) } },
                        onMenuClick = null // No side drawer needed on wide screens
                    )
                }
            }
        } else {
            // Mobile Mode: DrawerLayout with sliding sessions drawer
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = SpaceSlate,
                        modifier = Modifier.width(300.dp)
                    ) {
                        SidebarContent(
                            sessions = sessions,
                            currentSession = currentSession,
                            onSelectSession = {
                                viewModel.selectSession(it)
                                scope.launch { drawerState.close() }
                            },
                            onNewSession = {
                                viewModel.createNewSession(it.title, it.systemRole, it.temperature)
                                scope.launch { drawerState.close() }
                            },
                            onDeleteSession = { viewModel.deleteSession(it) }
                        )
                    }
                }
            ) {
                MainConsole(
                    currentSession = currentSession,
                    messages = messages,
                    isLoading = isLoading,
                    onSendMessage = { viewModel.sendMessage(it) },
                    onClearMessages = { currentSession?.let { s -> viewModel.clearMessages(s.id) } },
                    onMenuClick = { scope.launch { drawerState.open() } }
                )
            }
        }
    }
}

// Sidebar View of Active Chat Sessions & Settings Customizer
@Composable
fun SidebarContent(
    sessions: List<ChatSession>,
    currentSession: ChatSession?,
    onSelectSession: (Int) -> Unit,
    onNewSession: (NewSessionParams) -> Unit,
    onDeleteSession: (Int) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // App Title Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(NeonPurple, NeonTeal))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "G",
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "GEMINI",
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "STUDIO PORTAL",
                    color = NeonTeal,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        // New Sandbox Session Button
        Button(
            onClick = { showCreateDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("new_session_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Sandbox")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Create Sandbox", color = PureWhite, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "ACTIVE WORKSPACES",
            color = GhostText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // List of Active Chat Sessions
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sessions) { session ->
                val isSelected = session.id == currentSession?.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) SlateCard else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) NeonTeal else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectSession(session.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚡",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.title,
                            color = PureWhite,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "Temp: ${session.temperature}",
                            color = GhostText,
                            fontSize = 11.sp
                        )
                    }
                    if (sessions.size > 1) {
                        IconButton(
                            onClick = { onDeleteSession(session.id) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("delete_session_button_${session.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Sandbox",
                                tint = Color.Red.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Platform Key Status indicator
        val keyConfigured = BuildConfig.GEMINI_API_KEY.isNotEmpty() && BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (keyConfigured) Color(0xFF143026) else Color(0xFF33141E))
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (keyConfigured) Color.Green else Color.Red)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (keyConfigured) "API Live Session" else "No API Key (Ready for Settings)",
                    color = if (keyConfigured) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateSessionDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { params ->
                onNewSession(params)
                showCreateDialog = false
            }
        )
    }
}

data class NewSessionParams(val title: String, val systemRole: String, val temperature: Float)

@Composable
fun CreateSessionDialog(
    onDismiss: () -> Unit,
    onConfirm: (NewSessionParams) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var systemRole by remember { mutableStateOf("You are a helpful and intelligent AI studio assistant.") }
    var temperature by remember { mutableStateOf(0.7f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpaceSlate,
        title = {
            Text("Create Custom Sandbox", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Workspace Title") },
                    placeholder = { Text("e.g. Kotlin Reviewer, Poet") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = NeonTeal,
                        unfocusedBorderColor = BorderColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_title_input")
                )

                OutlinedTextField(
                    value = systemRole,
                    onValueChange = { systemRole = it },
                    label = { Text("System Role / Personality Instruction") },
                    placeholder = { Text("How should Gemini act?") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = NeonTeal,
                        unfocusedBorderColor = BorderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Temperature: ${String.format("%.1f", temperature)}", color = GhostText, fontSize = 13.sp)
                        Text(
                            text = when {
                                temperature < 0.3f -> "Highly Precise"
                                temperature < 0.8f -> "Balanced"
                                else -> "Creative & Random"
                            },
                            color = NeonTeal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = temperature,
                        onValueChange = { temperature = it },
                        valueRange = 0.0f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonTeal,
                            activeTrackColor = NeonTeal,
                            inactiveTrackColor = BorderColor
                        ),
                        modifier = Modifier.testTag("dialog_temperature_slider")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(NewSessionParams(title, systemRole, temperature)) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
            ) {
                Text("Launch", color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = GhostText)
            }
        }
    )
}

// Main Interactive Console view
@Composable
fun MainConsole(
    currentSession: ChatSession?,
    messages: List<ChatMessage>,
    isLoading: Boolean,
    onSendMessage: (String) -> Unit,
    onClearMessages: () -> Unit,
    onMenuClick: (() -> Unit)?
) {
    var inputText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Scroll to bottom when a new message arrives or loading state changes
    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBg)
    ) {
        // App bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpaceSlate)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onMenuClick != null) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("menu_drawer_button")
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Open Workspace List", tint = PureWhite)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentSession?.title ?: "No Selected Workspace",
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = if (currentSession != null) "Direct Mode • Temperature ${currentSession.temperature}" else "Setup dynamic session",
                    color = NeonTeal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearMessages,
                    modifier = Modifier.testTag("clear_history_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Clear History", tint = GhostText)
                }
            }
        }

        // Main body content (Warning, Prompts list, Messages timeline)
        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                // Welcoming landing dashboard with preset prompt cards
                EmptyChatLanding(
                    currentSession = currentSession,
                    onPresetClicked = { presetText ->
                        inputText = presetText
                    }
                )
            } else {
                // Standard Chat timeline
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
                ) {
                    items(messages) { message ->
                        MessageBubble(message)
                    }

                    if (isLoading) {
                        item {
                            AIProcessingBubble()
                        }
                    }
                }
            }

            // Warnings Card floating if key is not configured in the user secrets
            val keyConfigured = BuildConfig.GEMINI_API_KEY.isNotEmpty() && BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY"
            if (!keyConfigured) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF450A0A))
                        .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "⚠️ Live API Key Required",
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Go to the Secrets panel in AI Studio and add GEMINI_API_KEY to interact with Gemini 3.5 Flash.",
                            color = Color(0xFFFECACA),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // Bottom Chat Input Console
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpaceSlate)
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask Gemini...", color = GhostText, fontSize = 14.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = NeonTeal,
                        unfocusedBorderColor = BorderColor,
                        containerColor = CosmicBg
                    ),
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_message_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = {
                        if (inputText.isNotBlank() && !isLoading) {
                            onSendMessage(inputText)
                            inputText = ""
                            focusManager.clearFocus()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (inputText.isNotBlank() && !isLoading) NeonPurple else BorderColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .width(52.dp)
                        .testTag("send_message_button"),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send prompt",
                        tint = if (inputText.isNotBlank() && !isLoading) PureWhite else GhostText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// Landing UI for Empty State
@Composable
fun EmptyChatLanding(
    currentSession: ChatSession?,
    onPresetClicked: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Welcoming Card Hero banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(NeonPurple.copy(alpha = 0.15f), Color.Transparent)
                            )
                        )
                    }
                    .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.radialGradient(listOf(NeonTeal, Color.Transparent))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✨", fontSize = 28.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Gemini Creative Sandbox",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Customize system guidelines, dial up creativity parameters, and run live prompts with the state-of-the-art Gemini 3.5 Flash engine.",
                        color = GhostText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Show Current System Role Configuration details
        if (currentSession != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SpaceSlate)
                        .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("WORKSPACE ARCHITECTURE", color = NeonTeal, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.5.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(NeonPurple.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Temp: ${currentSession.temperature}", color = NeonPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentSession.systemRole.ifBlank { "No custom system personality instructions provided." },
                        color = PureWhite,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Quick Preset Suggestions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp, 2.dp)
                        .background(NeonPurple)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "JUMPSTART PROMPT PRESETS",
                    color = GhostText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        // Prompt Preset List Cards
        val presets = listOf(
            PresetData("💻", "Code Architect", "Build a Kotlin Coroutine helper with robust try-catch blocks and cancellation propagation.", "preset_item_code"),
            PresetData("✍️", "Copywriter", "Formulate a sleek, engaging social post launch announcing a fully-offline mobile client using Material 3.", "preset_item_write"),
            PresetData("📊", "Doc Summarizer", "Condense the fundamental values of a modern architectural applet repository into 3 bullet lists.", "preset_item_summary"),
            PresetData("💡", "Brainstormer", "Deliver 5 innovative tech solutions addressing local community sustainability issues.", "preset_item_ideas")
        )

        items(presets) { preset ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SpaceSlate)
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                    .clickable { onPresetClicked(preset.prompt) }
                    .padding(16.dp)
                    .testTag(preset.testTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(preset.icon, fontSize = 24.sp, modifier = Modifier.padding(end = 16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(preset.title, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(preset.description, color = GhostText, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
        }
    }
}

data class PresetData(val icon: String, val title: String, val description: String, val testTag: String) {
    val prompt: String
        get() = when (testTag) {
            "preset_item_code" -> "Write a clean Kotlin Coroutine helper class with detailed try-catch blocks, cancellation support, and structural concurrency examples."
            "preset_item_write" -> "Draft a catchy and high-conversion Twitter marketing thread introducing an offline-first mobile product designed using Material 3."
            "preset_item_summary" -> "Provide a summary highlighting the three key technical advantages of building serverless, decoupled mobile architectures."
            else -> "Generate 5 creative, practical, and highly scalable technology startups that address waste management and clean energy for metropolitan cities."
        }
}

// Conversation Dialogue Message Bubble component
@Composable
fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    val clipboardManager = LocalClipboardManager.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            // Role and Timestamp line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Text(
                    text = if (isUser) "STUDIO USER" else "GEMINI 3.5 FLASH",
                    color = if (isUser) NeonPurple else NeonTeal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Message content box with tap-to-copy
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .background(if (isUser) NeonPurple.copy(alpha = 0.25f) else SlateCard)
                    .border(
                        width = 1.dp,
                        color = if (isUser) NeonPurple.copy(alpha = 0.5f) else BorderColor,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .clickable {
                        clipboardManager.setText(AnnotatedString(message.text))
                    }
                    .padding(14.dp)
            ) {
                Text(
                    text = message.text,
                    color = PureWhite,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

// Custom animated pulsing/breathing loader for AI generations
@Composable
fun AIProcessingBubble() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Column(modifier = Modifier.fillMaxWidth(0.8f)) {
            Text(
                text = "GEMINI IS DEVISING...",
                color = NeonTeal,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp))
                    .background(SlateCard.copy(alpha = pulseAlpha))
                    .border(1.dp, BorderColor, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonTeal)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonPurple)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonTeal)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Synchronizing neural tokens...",
                        color = GhostText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
