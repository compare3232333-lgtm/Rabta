package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.entities.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RabitaApp(viewModel: RabitaViewModel, isDarkTheme: Boolean, onThemeToggle: () -> Unit) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val languageCode by viewModel.languageCode.collectAsState()
    val activeChatId by viewModel.activeChatId.collectAsState()
    val activeChat by viewModel.activeChat.collectAsState()
    val isE2EActivated by viewModel.isE2EActivated.collectAsState()
    val isAiThinking by viewModel.isAiThinking.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    // Screen classification for responsiveness
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp > 600

    // Force RTL layouts for Urdu and other regional platforms
    val isRtl = languageCode == "ur" || languageCode == "pa_shah" || languageCode == "sd" || 
                languageCode == "bal" || languageCode == "skr" || languageCode == "ps_pk" || 
                languageCode == "ps_af" || languageCode == "ks"

    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Dialog state controllers
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCallDialog by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // Name, isVideo

    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            topBar = {
                if (activeChatId == null) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = LanguageManager.getString("app_title", languageCode),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                // Decorative Rabita AI Core Badge
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = "AI",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            // Quick E2E toggler and feedback and lock indicator
                            IconButton(onClick = { viewModel.toggleE2E() }) {
                                Icon(
                                    imageVector = if (isE2EActivated) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = "Encryption Mode Status",
                                    tint = if (isE2EActivated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            // Quick Theme switch
                            IconButton(onClick = onThemeToggle) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Toggle Dark Mode"
                                )
                            }
                            // Language Settings button
                            IconButton(onClick = { showLanguageDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = "Switch Languages"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                        )
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen && activeChatId == null) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        listOf(
                            Triple("chats", Icons.Outlined.Chat, "tab_chats"),
                            Triple("groups", Icons.Outlined.Group, "tab_groups"),
                            Triple("status", Icons.Outlined.CameraAlt, "tab_status"),
                            Triple("channels", Icons.Outlined.RssFeed, "tab_channels"),
                            Triple("contacts", Icons.Outlined.ContactPage, "tab_contacts"),
                            Triple("calls", Icons.Outlined.Call, "tab_calls"),
                            Triple("settings", Icons.Outlined.Settings, "tab_settings")
                        ).forEach { (tabId, icon, labelKey) ->
                            val isSelected = selectedTab == tabId
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(tabId) },
                                icon = { Icon(icon, contentDescription = tabId) },
                                label = { 
                                    Text(
                                        text = LanguageManager.getString(labelKey, languageCode),
                                        maxLines = 1,
                                        fontSize = 10.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_$tabId")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Large screen Side Navigation Rail
                if (isWideScreen && activeChatId == null) {
                    NavigationRail(
                        header = {
                            Icon(
                                imageVector = Icons.Filled.TagFaces,
                                contentDescription = "Logo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp).padding(vertical = 8.dp)
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                    ) {
                        listOf(
                            Triple("chats", Icons.Filled.Chat, "tab_chats"),
                            Triple("groups", Icons.Filled.Group, "tab_groups"),
                            Triple("status", Icons.Filled.CameraAlt, "tab_status"),
                            Triple("channels", Icons.Filled.RssFeed, "tab_channels"),
                            Triple("contacts", Icons.Filled.ContactPage, "tab_contacts"),
                            Triple("calls", Icons.Filled.Call, "tab_calls"),
                            Triple("settings", Icons.Filled.Settings, "tab_settings")
                        ).forEach { (tabId, icon, labelKey) ->
                            val isSelected = selectedTab == tabId
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(tabId) },
                                icon = { Icon(icon, contentDescription = tabId) },
                                label = { Text(LanguageManager.getString(labelKey, languageCode), fontSize = 11.sp) },
                                modifier = Modifier.testTag("rail_tab_$tabId")
                            )
                        }
                    }
                }

                // Primary workspace screen switcher
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    if (activeChatId != null) {
                        // Opened Chat Screen (overlay details)
                        ChatDetailScreen(
                            viewModel = viewModel,
                            chatId = activeChatId!!,
                            onBack = { viewModel.openChat(null) },
                            languageCode = languageCode,
                            isDarkTheme = isDarkTheme,
                            onTriggerCall = { name, isVideo -> showCallDialog = Pair(name, isVideo) }
                        )
                    } else {
                        // Normal tab feed views
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                            },
                            label = "tab_transition"
                        ) { targetTab ->
                            when (targetTab) {
                                "chats" -> ChatsFeedScreen(viewModel, languageCode)
                                "groups" -> GroupsFeedScreen(viewModel, languageCode)
                                "status" -> StatusFeedScreen(viewModel, languageCode)
                                "channels" -> ChannelsFeedScreen(viewModel, languageCode)
                                "contacts" -> ContactsFeedScreen(viewModel, languageCode, onTriggerCall = { name, isVideo -> showCallDialog = Pair(name, isVideo) })
                                "calls" -> CallsFeedScreen(viewModel, languageCode)
                                "settings" -> SettingsScreen(viewModel, languageCode, isDarkTheme, onThemeToggle)
                            }
                        }
                    }
                }
            }
        }

        // --- Dialogs & Sheets Immersive Mockups ---

        // Multiple Languages selector dialog (Lists all 34 supported options)
        if (showLanguageDialog) {
            Dialog(onDismissRequest = { showLanguageDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.85f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = LanguageManager.getString("language_settings", languageCode),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Divider()
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            items(LanguageManager.languages) { lang ->
                                val isSelected = languageCode == lang.code
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.setLanguage(lang.code)
                                            showLanguageDialog = false
                                        }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = lang.nativeName, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                        Text(text = lang.englishName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                        Button(
                            onClick = { showLanguageDialog = false },
                            modifier = Modifier.align(Alignment.End).padding(top = 8.dp)
                        ) {
                            Text(LanguageManager.getString("close", languageCode))
                        }
                    }
                }
            }
        }

        // Secure Call Overlay layout (Simulation)
        showCallDialog?.let { (contactName, isVideo) ->
            Dialog(onDismissRequest = { showCallDialog = null }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isVideo) Icons.Default.VideoCall else Icons.Default.Call,
                                contentDescription = "Active Call",
                                tint = TealAccent,
                                modifier = Modifier.size(50.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = contactName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isVideo) LanguageManager.getString("active_call_video", languageCode) else LanguageManager.getString("active_call_audio", languageCode),
                            fontSize = 11.sp,
                            color = TealAccent,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(40.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    // Complete and LOG call history in database
                                    viewModel.sendMessage(
                                        chatId = "ali_reza", // Default simulation chat index
                                        text = if (isVideo) {
                                            if (languageCode.startsWith("ur")) "ویڈیو کال مکمل ہوئی۔ دورانیہ: 1 منٹ 25 سیکنڈ۔" else "Video call completed. Duration: 1 min 25 sec."
                                        } else {
                                            if (languageCode.startsWith("ur")) "آڈیو کال مکمل ہوئی۔ دورانیہ: 1 منٹ 25 سیکنڈ۔" else "Audio call completed. Duration: 1 min 25 sec."
                                        },
                                        callDurationSec = 85
                                    )
                                    showCallDialog = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = "Accept")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(LanguageManager.getString("accept", languageCode), color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = { showCallDialog = null },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.CallEnd, contentDescription = "Decline")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(LanguageManager.getString("decline", languageCode), color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Screen 1: Chats Feed ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsFeedScreen(viewModel: RabitaViewModel, languageCode: String) {
    val chats by viewModel.chats.collectAsState()
    var searchTxt by remember { mutableStateOf("") }

    val filteredChats = chats.filter {
        !it.isChannel && !it.isGroup && (searchTxt.isEmpty() || it.name.contains(searchTxt) || it.lastMessageText.contains(searchTxt))
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        // Quick M3 Search Container
        OutlinedTextField(
            value = searchTxt,
            onValueChange = { searchTxt = it },
            placeholder = { Text(LanguageManager.getString("search_chats_hint", languageCode)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        )

        if (filteredChats.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Empty", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(LanguageManager.getString("no_chats_found", languageCode), color = MaterialTheme.colorScheme.outline)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredChats) { chat ->
                    ChatFeedItem(chat = chat, onClick = { viewModel.openChat(chat.id) }, languageCode = languageCode)
                }
            }
        }
    }
}

// --- Screen 2: Groups Feed ---
@Composable
fun GroupsFeedScreen(viewModel: RabitaViewModel, languageCode: String) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val chats by viewModel.chats.collectAsState()
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var groupName by remember { mutableStateOf("") }

    val groupList = chats.filter { it.isGroup }

    Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LanguageManager.getString("communities_groups", languageCode),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Card(
                    modifier = Modifier.clickable { showNewGroupDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = "Create Group", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(LanguageManager.getString("new_group", languageCode), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (groupList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    Text(LanguageManager.getString("no_groups_found", languageCode), color = MaterialTheme.colorScheme.outline)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().weight(1f)) {
                    items(groupList) { chat ->
                        ChatFeedItem(chat = chat, onClick = { viewModel.openChat(chat.id) }, languageCode = languageCode)
                    }
                }
            }
        }

        if (showNewGroupDialog) {
            Dialog(onDismissRequest = { showNewGroupDialog = false }) {
                Card(modifier = Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(LanguageManager.getString("create_new_group", languageCode), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = groupName,
                            onValueChange = { groupName = it },
                            placeholder = { Text(LanguageManager.getString("group_name_placeholder", languageCode)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showNewGroupDialog = false }) { Text(LanguageManager.getString("cancel", languageCode)) }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = {
                                if (groupName.isNotBlank()) {
                                    val gId = "g_" + UUID.randomUUID().toString().take(5)
                                    viewModel.sendMessage(
                                        chatId = gId,
                                        text = "گروپ '$groupName' تخلیق کیا گیا۔ اینڈ ٹو اینڈ انکرپشن فعال ہے۔"
                                    )
                                    // Inject custom group model
                                    coroutineScope.launch {
                                        com.example.data.database.RabitaDatabase.getDatabase(context)
                                            .chatDao().insertChat(
                                                Chat(id = gId, name = groupName, avatar = "https://images.unsplash.com/photo-1522071820081-009f0129c71c", isGroup = true)
                                            )
                                    }
                                    groupName = ""
                                    showNewGroupDialog = false
                                }
                            }) { Text(LanguageManager.getString("create", languageCode)) }
                        }
                    }
                }
            }
        }
    }
}

// --- Screen 3: Status / Stories System ---
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatusFeedScreen(viewModel: RabitaViewModel, languageCode: String) {
    val statuses by viewModel.statuses.collectAsState()
    var topicOfStatusText by remember { mutableStateOf("") }
    var aiSuggestedCaptionsState by remember { mutableStateOf<String?>(null) }
    var inProgressSuggestedStatus by remember { mutableStateOf(false) }
    var textStatusInput by remember { mutableStateOf("") }

    // Immersive display stories states
    var activeStoryViewData by remember { mutableStateOf<Status?>(null) }

    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = LanguageManager.getString("status_stories", languageCode),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = LanguageManager.getString("status_hint", languageCode),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Status List horizontal view
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    // Quick add status bubble
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add Status", tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(LanguageManager.getString("my_status", languageCode), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                items(statuses) { status ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { activeStoryViewData = status }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                                .padding(2.dp)
                                .background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = status.senderAvatar,
                                contentDescription = status.senderName,
                                modifier = Modifier.size(58.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Text(LanguageManager.translate(status.senderName, languageCode), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp))

            // Text status posting block
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(LanguageManager.getString("post_text_status", languageCode), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = textStatusInput,
                        onValueChange = { textStatusInput = it },
                        placeholder = { Text(LanguageManager.getString("create_status", languageCode)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (textStatusInput.isNotBlank()) {
                                viewModel.postStatus(textTextStatus = textStatusInput)
                                textStatusInput = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(LanguageManager.getString("post", languageCode))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // AI Status caption generator card (Gold background / highlights)
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = SoftGoldBg),
                border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(GoldAccent, TealAccent)))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = GoldAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = LanguageManager.getString("status_suggest", languageCode),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = GoldAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = topicOfStatusText,
                        onValueChange = { topicOfStatusText = it },
                        placeholder = { Text(LanguageManager.getString("status_topic_placeholder", languageCode), color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (topicOfStatusText.isNotBlank()) {
                                inProgressSuggestedStatus = true
                                viewModel.triggerStatusCaptionSuggestion(topicOfStatusText) { response ->
                                    aiSuggestedCaptionsState = response
                                    inProgressSuggestedStatus = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(if (inProgressSuggestedStatus) LanguageManager.getString("ai_thinking_short", languageCode) else LanguageManager.getString("get_ai_status", languageCode))
                    }

                    aiSuggestedCaptionsState?.let { captions ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(LanguageManager.getString("ai_suggested_ideas", languageCode), fontWeight = FontWeight.Bold, color = GoldAccent, fontSize = 12.sp)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Text(captions, modifier = Modifier.padding(8.dp), fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = {
                                    viewModel.postStatus(text = captions, captionIdea = topicOfStatusText)
                                    aiSuggestedCaptionsState = null
                                    topicOfStatusText = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Text(LanguageManager.getString("post", languageCode))
                            }
                        }
                    }
                }
            }
        }

        // Immersive story full-screen viewer dialog
        activeStoryViewData?.let { story ->
            Dialog(onDismissRequest = { activeStoryViewData = null }) {
                Card(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f),
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top loading progress ticker bar
                        Row(
                            modifier = Modifier.fillMaxWidth().height(4.dp).background(Color.DarkGray, RoundedCornerShape(2.dp))
                        ) {
                            Box(modifier = Modifier.fillMaxWidth(0.6f).fillMaxHeight().background(TealAccent, RoundedCornerShape(2.dp)))
                        }

                        // Header with sender identity and metadata
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = story.senderAvatar,
                                contentDescription = "",
                                modifier = Modifier.size(40.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(LanguageManager.translate(story.senderName, languageCode), color = Color.White, fontWeight = FontWeight.Bold)
                                Text(LanguageManager.translate("آج (Today) - 24 گھنٹے فعال", languageCode), color = Color.LightGray, fontSize = 10.sp)
                            }
                        }

                        // Story Body/Content
                        Spacer(modifier = Modifier.height(20.dp))
                        if (story.mediaUri != null && story.mediaType == "image") {
                            AsyncImage(
                                model = story.mediaUri,
                                contentDescription = "",
                                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        Text(
                            text = LanguageManager.translate(story.text, languageCode),
                            color = Color.White,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp),
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Interaction: reply block + dynamic reaction row
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            listOf("❤️", "😂", "😮", "😢", "👍").forEach { emoji ->
                                Text(
                                    emoji,
                                    fontSize = 24.sp,
                                    modifier = Modifier.clickable {
                                        // Trigger custom quick status reaction
                                        viewModel.sendMessage(
                                            chatId = "ali_reza",
                                            text = "میں نے آپ کے اسٹیٹس پر ری ایکٹ کیا: $emoji"
                                        )
                                        activeStoryViewData = null
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { activeStoryViewData = null },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(LanguageManager.getString("close", languageCode), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// Helper block inside status
fun RabitaViewModel.postStatus(textTextStatus: String) {
    postStatus(text = textTextStatus, mediaUri = null)
}

// --- Screen 4: Channels Feed System ---
@Composable
fun ChannelsFeedScreen(viewModel: RabitaViewModel, languageCode: String) {
    val channels by viewModel.channels.collectAsState()
    var showCreateChannelDialog by remember { mutableStateOf(false) }
    var newChannelName by remember { mutableStateOf("") }
    var newChannelDesc by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = LanguageManager.getString("broadcast_channels", languageCode),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Card(
                modifier = Modifier.clickable { showCreateChannelDialog = true },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = "", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(LanguageManager.getString("new_channel", languageCode), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(channels) { channel ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = channel.avatar,
                            contentDescription = "",
                            modifier = Modifier.size(52.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(LanguageManager.translate(channel.name, languageCode), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.Verified, contentDescription = "Verified Seal", tint = TealAccent, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = "${channel.subscribersCount} ${LanguageManager.getString("subscribers", languageCode)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(LanguageManager.translate(channel.description, languageCode), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.joinChannelSelected(channel.id, !channel.isSubscribed) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (channel.isSubscribed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = if (channel.isSubscribed) LanguageManager.getString("leave", languageCode) else LanguageManager.getString("join", languageCode),
                                fontSize = 11.sp,
                                color = if (channel.isSubscribed) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                            )
                        }
                    }
                }
            }
        }

        if (showCreateChannelDialog) {
            Dialog(onDismissRequest = { showCreateChannelDialog = false }) {
                Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(LanguageManager.getString("create_official_channel", languageCode), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = newChannelName,
                            onValueChange = { newChannelName = it },
                            placeholder = { Text(LanguageManager.getString("channel_name_placeholder", languageCode)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newChannelDesc,
                            onValueChange = { newChannelDesc = it },
                            placeholder = { Text(LanguageManager.getString("channel_desc_placeholder", languageCode)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showCreateChannelDialog = false }) { Text(LanguageManager.getString("cancel_short", languageCode)) }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = {
                                if (newChannelName.isNotBlank() && newChannelDesc.isNotBlank()) {
                                    viewModel.createChannel(newChannelName, newChannelDesc)
                                    newChannelName = ""
                                    newChannelDesc = ""
                                    showCreateChannelDialog = false
                                }
                            }) { Text(LanguageManager.getString("create_short", languageCode)) }
                        }
                    }
                }
            }
        }
    }
}

// --- Screen 5: Contacts Screen (shows security and presence metrics) ---
@Composable
fun ContactsFeedScreen(viewModel: RabitaViewModel, languageCode: String, onTriggerCall: (String, Boolean) -> Unit) {
    val contacts by viewModel.contacts.collectAsState()
    var searchContactTxt by remember { mutableStateOf("") }
    var inShowQrScanDialog by remember { mutableStateOf(false) }

    val filteredContacts = contacts.filter {
        searchContactTxt.isEmpty() || it.displayName.contains(searchContactTxt) || it.username.contains(searchContactTxt)
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        // Multi-device prompt login scan
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { inShowQrScanDialog = true },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(LanguageManager.getString("qr_login_title", languageCode), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(LanguageManager.getString("qr_login_subtitle", languageCode), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = searchContactTxt,
            onValueChange = { searchContactTxt = it },
            placeholder = { Text(LanguageManager.getString("search_contacts_placeholder", languageCode)) },
            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = "") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(filteredContacts) { contact ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AsyncImage(
                                model = contact.avatar,
                                contentDescription = "",
                                modifier = Modifier.size(46.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(if (contact.isOnline) Color(0xFF25D366) else Color.Gray, CircleShape)
                                    .background(Color.White, CircleShape)
                                    .padding(2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(LanguageManager.translate(contact.displayName, languageCode), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("@${contact.username}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            Text(LanguageManager.translate(contact.statusText, languageCode), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // Secure conversation initialization actions
                        IconButton(onClick = {
                            // Open Chat directly
                            val cId = contact.id
                            viewModel.openChat(cId)
                        }) {
                            Icon(Icons.Default.Message, contentDescription = "Message", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onTriggerCall(contact.displayName, false) }) {
                            Icon(Icons.Default.Call, contentDescription = "Voice Call", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        if (inShowQrScanDialog) {
            Dialog(onDismissRequest = { inShowQrScanDialog = false }) {
                Card(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(LanguageManager.getString("qr_scan_title", languageCode), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Icon(Icons.Default.QrCode2, contentDescription = "", modifier = Modifier.size(180.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "https://web.rabita.pk/login/auth=session-mock-2026",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { inShowQrScanDialog = false }) {
                            Text(LanguageManager.getString("cancel_en", languageCode))
                        }
                    }
                }
            }
        }
    }
}

// --- Screen 6: Call History Screen ---
@Composable
fun CallsFeedScreen(viewModel: RabitaViewModel, languageCode: String) {
    val callLogs by viewModel.callLogs.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = LanguageManager.getString("call_history_header", languageCode),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = { viewModel.clearCallLogs() }) {
                Text(LanguageManager.getString("clear_logs", languageCode), color = ErrorRed)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (callLogs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(LanguageManager.getString("no_calls_found", languageCode), color = MaterialTheme.colorScheme.outline)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(callLogs) { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = log.avatar,
                            contentDescription = "",
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(LanguageManager.translate(log.name, languageCode), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (log.isMissed) Icons.Default.CallMissed else Icons.Default.CallReceived,
                                    contentDescription = "",
                                    tint = if (log.isMissed) ErrorRed else Color(0xFF25D366),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (log.isMissed) {
                                        LanguageManager.getString("missed_call", languageCode)
                                    } else {
                                        "${LanguageManager.getString("incoming_call", languageCode)} (${log.durationSec} ${LanguageManager.getString("seconds_suffix", languageCode)})"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        Icon(
                            imageVector = if (log.isVideo) Icons.Default.VideoCall else Icons.Default.Call,
                            contentDescription = "Call Type Icon",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

// --- Screen 7: Settings System Settings ---
@Composable
fun SettingsScreen(viewModel: RabitaViewModel, languageCode: String, isDarkTheme: Boolean, onThemeToggle: () -> Unit) {
    val isTwoFactorEnabled by viewModel.isTwoFactorEnabled.collectAsState()
    val isE2EActivated by viewModel.isE2EActivated.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Current User Identity Display
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e",
                    contentDescription = "User Avatar",
                    modifier = Modifier.size(64.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(LanguageManager.translate("محمد عمران (User)", languageCode), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("@imran.rabita.pk", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(LanguageManager.translate("ہیلو! میں رابطہ اسسٹنٹ استعمال کر رہا ہوں۔", languageCode), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                }
                Icon(Icons.Default.QrCode2, contentDescription = "View My QR Code", modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(LanguageManager.getString("security_controls", languageCode), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)

        Spacer(modifier = Modifier.height(6.dp))

        // Privacy E2E Control Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(LanguageManager.getString("e2e_encryption_title", languageCode), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(LanguageManager.getString("e2e_encryption_subtitle", languageCode), fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = isE2EActivated,
                onCheckedChange = { viewModel.toggleE2E() }
            )
        }

        Divider()

        // 2-Factor Authentication Secure Box Toggle
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(LanguageManager.getString("two_factor", languageCode), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(LanguageManager.getString("two_factor_subtitle", languageCode), fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = isTwoFactorEnabled,
                onCheckedChange = { viewModel.toggleTwoFactor() }
            )
        }

        Divider()

        // Theme Toggle Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(LanguageManager.getString("dark_mode_title", languageCode), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(LanguageManager.getString("dark_mode_subtitle", languageCode), fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = isDarkTheme,
                onCheckedChange = { onThemeToggle() }
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Security Cloud Backup indicators
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.05f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudQueue, contentDescription = "", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Text(LanguageManager.getString("cloud_backup", languageCode), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// --- Feed Item Helpers ---
@Composable
fun ChatFeedItem(chat: Chat, onClick: () -> Unit, languageCode: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = chat.avatar,
                contentDescription = chat.name,
                modifier = Modifier.size(50.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(LanguageManager.translate(chat.name, languageCode), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (chat.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(12.dp))
                    }
                }
                Text(LanguageManager.translate(chat.lastMessageText, languageCode), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                Text(timeFormat.format(Date(chat.lastMessageTime)), fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                if (chat.unreadCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(chat.unreadCount.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- FULL CHAT DETAIL SCREEN OVERLAY ---
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    viewModel: RabitaViewModel,
    chatId: String,
    onBack: () -> Unit,
    languageCode: String,
    isDarkTheme: Boolean,
    onTriggerCall: (String, Boolean) -> Unit
) {
    val activeChat by viewModel.activeChat.collectAsState()
    val messages by viewModel.activeChatMessages.collectAsState()
    val smartReplies by viewModel.smartReplies.collectAsState()
    val isAiThinking by viewModel.isAiThinking.collectAsState()

    var inputTxt by remember { mutableStateOf("") }
    var expandedMenuMsgId by remember { mutableStateOf<String?>(null) }

    // Writing Assistant Sheet State representation
    var showAiWritingAssistant by remember { mutableStateOf(false) }
    var aiWritePrompt by remember { mutableStateOf("") }
    var aiToneSelection by remember { mutableStateOf("Formal") }

    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFECE5DD)) // Classic slate / elegant paper shade
    ) {
        // Chat Window Header panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Return", tint = Color.White)
            }
            AsyncImage(
                model = activeChat?.avatar ?: "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe",
                contentDescription = "",
                modifier = Modifier.size(40.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = activeChat?.name ?: "گفتگو",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    if (activeChat?.isChannel == true) {
                        Icon(Icons.Default.Verified, contentDescription = "", tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
                Text(
                    text = if (chatId == "rabita_ai") "رابطہ آرٹیفیشل انٹیلیجنس اسسٹنٹ" else "اینڈ ٹو اینڈ انکرپٹڈ (E2E Secured)",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            // Direct call triggers
            IconButton(onClick = { onTriggerCall(activeChat?.name ?: "رابطہ صارف", false) }) {
                Icon(Icons.Default.Call, contentDescription = "Call Recipient", tint = Color.White)
            }
            IconButton(onClick = { onTriggerCall(activeChat?.name ?: "رابطہ صارف", true) }) {
                Icon(Icons.Default.VideoCall, contentDescription = "Video Call Recipient", tint = Color.White)
            }
        }

        // Messages column wrapper
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                // Info Badge
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                    ) {
                        Text(
                            text = "🔐 پیغامات اور کالز اینڈ ٹو اینڈ انکرپٹڈ ہیں۔ رابطہ ان کو نہیں پڑھ سکتا۔",
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            items(messages) { msg ->
                val isMe = msg.senderId == "me_user"
                val alignment = if (isMe) Alignment.End else Alignment.Start

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = alignment
                ) {
                    // Chat bubble card with combinedClickable for translations/actions
                    Card(
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .widthIn(max = 280.dp)
                            .combinedClickable(
                                onClick = { },
                                onLongClick = { expandedMenuMsgId = msg.id }
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMe) {
                                if (isDarkTheme) ChatBubbleMeDark else ChatBubbleMe
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        shape = RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp,
                            bottomStart = if (isMe) 12.dp else 0.dp,
                            bottomEnd = if (isMe) 0.dp else 12.dp
                        )
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            // If channel metadata
                            if (activeChat?.isGroup == true && !isMe) {
                                Text(
                                    msg.senderName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            Text(
                                text = msg.text,
                                fontSize = 14.sp,
                                color = if (isMe && isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                            )

                            // Translated trace indicator if any
                            if (msg.isTranslated && msg.originalText != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Translate, contentDescription = "", tint = TealAccent, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "اصل: \"${msg.originalText}\"",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            // Rendering customized reaction strings
                            if (msg.reactionsJson != "{}") {
                                val cleanReactions = msg.reactionsJson.removeSurrounding("{", "}").removeSurrounding("\"")
                                val parts = cleanReactions.split(":")
                                val reactorReaction = parts.getOrNull(1) ?: "❤️"
                                Spacer(modifier = Modifier.height(3.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(reactorReaction, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                }
                            }
                        }
                    }

                    // Bottom message info row (Edited, timestamp, status symbols)
                    val timeSub = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(msg.timestamp))
                    Text(
                        text = "$timeSub ${if (msg.isEdited) "• ترمیم شدہ" else ""}",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                // Inline contextual click popup menu
                if (expandedMenuMsgId == msg.id) {
                    Dialog(onDismissRequest = { expandedMenuMsgId = null }) {
                        Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(LanguageManager.getString("msg_actions_title", languageCode), fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
                                Divider()

                                // Emoji fast triggers rows
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    listOf("❤️", "👍", "🔥", "😂", "😢", "🙏").forEach { emoji ->
                                        Text(
                                            emoji,
                                            fontSize = 24.sp,
                                            modifier = Modifier.clickable {
                                                viewModel.addReaction(msg.id, msg.reactionsJson, "me_user", emoji)
                                                expandedMenuMsgId = null
                                            }
                                        )
                                    }
                                }
                                Divider()

                                // Option 1: AI Instant Translation inside dialogue
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.triggerTranslation(msg.id, msg.text, "English")
                                        expandedMenuMsgId = null
                                    }.padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Translate, contentDescription = "", tint = TealAccent)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(LanguageManager.getString("msg_translate_en", languageCode))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.triggerTranslation(msg.id, msg.text, "Urdu")
                                        expandedMenuMsgId = null
                                    }.padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Translate, contentDescription = "", tint = TealAccent)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(LanguageManager.getString("msg_translate_ur", languageCode))
                                }

                                // Option 2: Delete
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.deleteMessage(msg.id, chatId)
                                        expandedMenuMsgId = null
                                    }.padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "", tint = ErrorRed)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(LanguageManager.getString("msg_delete_title", languageCode), color = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }

            if (isAiThinking) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = GoldAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(LanguageManager.getString("ai_thinking", languageCode), fontSize = 12.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Typing space layout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                .padding(8.dp)
        ) {
            // Smart Replies Options row
            if (smartReplies.isNotEmpty() && !isAiThinking) {
                Text(
                    text = LanguageManager.getString("smart_replies", languageCode),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(smartReplies) { reply ->
                        Card(
                            modifier = Modifier.clickable {
                                viewModel.sendMessage(chatId, reply)
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder()
                        ) {
                            Text(
                                reply,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Keyboard/Action rows
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rabita AI specialized action trigger (Golden icon!)
                IconButton(onClick = { showAiWritingAssistant = true }) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Writing Assistant",
                        tint = GoldAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Secondary Location attachments
                IconButton(onClick = {
                    viewModel.sendMessage(
                        chatId = chatId,
                        text = "📍 میری لائیو لوکیشن (Rabita Live Location Shared)",
                        lat = 31.5204,
                        lng = 74.3587
                    )
                }) {
                    Icon(Icons.Filled.MyLocation, contentDescription = "", tint = MaterialTheme.colorScheme.primary)
                }

                // Poll Creator option
                IconButton(onClick = {
                    viewModel.sendMessage(
                        chatId = chatId,
                        text = "📊 رائے شماری: رابطہ اپلی کیشن کیسی لگی؟",
                        pollOptions = listOf("بہت زبردست (Amazing)", "اچھی ہے (Good)", "عام سی (Average)")
                    )
                }) {
                    Icon(Icons.Default.Poll, contentDescription = "", tint = MaterialTheme.colorScheme.secondary)
                }

                // Dynamic Input Text Field
                OutlinedTextField(
                    value = inputTxt,
                    onValueChange = { inputTxt = it },
                    placeholder = { Text(LanguageManager.getString("type_message", languageCode), fontSize = 13.sp) },
                    modifier = Modifier.weight(1f).testTag("chat_input_field"),
                    maxLines = 3,
                    shape = RoundedCornerShape(20.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (inputTxt.isNotBlank()) {
                            viewModel.sendMessage(chatId, inputTxt)
                            inputTxt = ""
                        }
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Spacer(modifier = Modifier.width(4.dp))

                // Send Button
                FloatingActionButton(
                    onClick = {
                        if (inputTxt.isNotBlank()) {
                            viewModel.sendMessage(chatId, inputTxt)
                            inputTxt = ""
                        }
                    },
                    modifier = Modifier.size(44.dp).testTag("send_msg_button"),
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }

        // AI Writing Assistant dialogue dialog
        if (showAiWritingAssistant) {
            Dialog(onDismissRequest = { showAiWritingAssistant = false }) {
                Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "", tint = GoldAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LanguageManager.getString("ai_assistant", languageCode), fontWeight = FontWeight.Bold, color = GoldAccent)
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(LanguageManager.getString("ai_assistant_desc", languageCode), fontSize = 11.sp)

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = aiWritePrompt,
                            onValueChange = { aiWritePrompt = it },
                            placeholder = { Text(LanguageManager.getString("ai_prompt_placeholder", languageCode)) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Tone Selector Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Formal", "Casual", "Urdu Poetry").forEach { tone ->
                                val toneLabel = when (tone) {
                                    "Formal" -> LanguageManager.getString("formal", languageCode)
                                    "Casual" -> LanguageManager.getString("informal", languageCode)
                                    else -> LanguageManager.getString("poetic", languageCode)
                                }
                                FilterChip(
                                    selected = aiToneSelection == tone,
                                    onClick = { aiToneSelection = tone },
                                    label = { Text(toneLabel, fontSize = 11.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { showAiWritingAssistant = false }) { Text(LanguageManager.getString("cancel", languageCode)) }

                            Row {
                                // Grammar action trigger
                                Button(
                                    onClick = {
                                        if (aiWritePrompt.isNotBlank()) {
                                            viewModel.triggerGrammarCorrection(aiWritePrompt) { result ->
                                                inputTxt = result
                                                showAiWritingAssistant = false
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    Text(LanguageManager.getString("grammar_correct_btn", languageCode), fontSize = 11.sp, color = Color.White)
                                }

                                // Smart Write Action trigger
                                Button(
                                    onClick = {
                                        if (aiWritePrompt.isNotBlank()) {
                                            viewModel.triggerSmartWrite(aiWritePrompt, aiToneSelection) { result ->
                                                inputTxt = result
                                                showAiWritingAssistant = false
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                                ) {
                                    Text(LanguageManager.getString("smart_write_btn", languageCode), fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
