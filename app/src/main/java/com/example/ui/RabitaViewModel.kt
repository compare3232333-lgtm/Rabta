package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.entities.*
import com.example.data.repository.RabitaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class RabitaViewModel(private val repository: RabitaRepository) : ViewModel() {

    // Main Navigation Tab: "chats", "groups", "status", "channels", "contacts", "calls", "settings"
    private val _selectedTab = MutableStateFlow("chats")
    val selectedTab: StateFlow<String> = _selectedTab.asStateFlow()

    // Current app language code
    private val _languageCode = MutableStateFlow("ur")
    val languageCode: StateFlow<String> = _languageCode.asStateFlow()

    // Currently selected conversation Chat ID (can be direct chat, group, or channel)
    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    // Security Features
    private val _isTwoFactorEnabled = MutableStateFlow(false)
    val isTwoFactorEnabled: StateFlow<Boolean> = _isTwoFactorEnabled.asStateFlow()

    private val _isE2EActivated = MutableStateFlow(true)
    val isE2EActivated: StateFlow<Boolean> = _isE2EActivated.asStateFlow()

    // ViewModel UI states collected from Repository
    val contacts = repository.allContacts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val chats = repository.allChats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val archivedChats = repository.archivedChats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val statuses = repository.activeStatuses.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val channels = repository.allChannels.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val callLogs = repository.callHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Reactive messages list for the currently active chat
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<List<Message>> = _activeChatId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getMessagesForChat(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current active chat meta
    private val _activeChat = MutableStateFlow<Chat?>(null)
    val activeChat: StateFlow<Chat?> = _activeChat.asStateFlow()

    // AI Assist states
    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _aiTextResult = MutableStateFlow("")
    val aiTextResult: StateFlow<String> = _aiTextResult.asStateFlow()

    // Dynamic smart replies options for the opened chat
    private val _smartReplies = MutableStateFlow<List<String>>(emptyList())
    val smartReplies: StateFlow<List<String>> = _smartReplies.asStateFlow()

    init {
        viewModelScope.launch {
            // First launch database seed and prepopulation
            repository.prepopulateIfNeeded()
        }
    }

    fun selectTab(tab: String) {
        _selectedTab.value = tab
    }

    fun setLanguage(code: String) {
        _languageCode.value = code
    }

    fun toggleTwoFactor() {
        _isTwoFactorEnabled.value = !_isTwoFactorEnabled.value
    }

    fun toggleE2E() {
        _isE2EActivated.value = !_isE2EActivated.value
    }

    fun openChat(chatId: String?) {
        _activeChatId.value = chatId
        if (chatId != null) {
            viewModelScope.launch {
                val chat = repository.getChatById(chatId)
                _activeChat.value = chat
                // Reset unread count
                if (chat != null && chat.unreadCount > 0) {
                    chats.value.find { it.id == chatId }?.let {
                        repository.insertMessage(
                            Message(
                                id = UUID.randomUUID().toString(),
                                chatId = chatId,
                                senderId = "system",
                                senderName = "System",
                                text = "میکانزم انلاک اور پیغامات پڑھے گئے۔",
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }
                // Generate dynamic smart replies if opening a contact chat
                val lastMsg = chat?.lastMessageText ?: ""
                if (lastMsg.isNotEmpty() && chatId != "rabita_ai") {
                    _smartReplies.value = repository.getSmartReplies(lastMsg)
                } else {
                    _smartReplies.value = emptyList()
                }
            }
        } else {
            _activeChat.value = null
            _smartReplies.value = emptyList()
        }
    }

    // --- Message Management Actions ---

    fun sendMessage(chatId: String, text: String, mediaUri: String? = null, mediaType: String? = null, lat: Double? = null, lng: Double? = null, pollOptions: List<String>? = null, callDurationSec: Int = 0) {
        if (text.trim().isEmpty() && mediaUri == null && lat == null && pollOptions == null) return

        viewModelScope.launch {
            val messageId = UUID.randomUUID().toString()
            val message = Message(
                id = messageId,
                chatId = chatId,
                senderId = "me_user", // simulated current user
                senderName = "میں", // 'Me' in Urdu
                senderAvatar = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e",
                text = text,
                timestamp = System.currentTimeMillis(),
                mediaUri = mediaUri,
                mediaType = mediaType,
                lat = lat,
                lng = lng,
                pollOptionsJson = pollOptions?.let { "[" + it.joinToString(",") { "\"$it\"" } + "]" },
                pollVotesJson = pollOptions?.let { "{" + it.joinToString(",") { "\"$it\":0" } + "}" },
                isEncrypted = _isE2EActivated.value
            )
            repository.insertMessage(message)

            // Auto-reply simulation from Rabita AI Assist
            if (chatId == "rabita_ai") {
                simulateAiResponse(text)
            } else {
                // Occasional dummy recipient auto replies to make the chat feel real and responsive
                simulateUserAutoReply(chatId, text)
            }
        }
    }

    fun editMessage(messageId: String, chatId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessage(messageId, chatId, newText)
        }
    }

    fun deleteMessage(messageId: String, chatId: String) {
        viewModelScope.launch {
            repository.deleteMessage(messageId, chatId)
        }
    }

    fun togglePinChat(chatId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.updatePinned(chatId, pinned)
        }
    }

    fun toggleArchiveChat(chatId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.updateArchived(chatId, archived)
        }
    }

    fun addReaction(messageId: String, currentReactions: String, user: String, emoji: String) {
        viewModelScope.launch {
            // Very simple JSON modifier representation
            val updatedJson = if (currentReactions == "{}") {
                "{\"$user\": \"$emoji\"}"
            } else {
                "{\"$user\": \"$emoji\"}" // Simplification: replace reaction state
            }
            repository.updateReactions(messageId, updatedJson)
        }
    }

    fun castPollVote(messageId: String, option: String, votesJson: String) {
        viewModelScope.launch {
            // Simple parsing to simulate vote registration
            // Format: {"Yes": 0}
            val cleanJson = votesJson.removeSurrounding("{", "}").trim()
            val votesMap = if (cleanJson.isEmpty()) mutableMapOf() else {
                cleanJson.split(",").associate {
                    val parts = it.split(":")
                    val optName = parts[0].trim().removeSurrounding("\"")
                    val optVotes = parts[1].trim().toIntOrNull() ?: 0
                    optName to optVotes
                }.toMutableMap()
            }
            val currentVotes = votesMap[option] ?: 0
            votesMap[option] = currentVotes + 1

            val newJson = "{" + votesMap.map { "\"${it.key}\":${it.value}" }.joinToString(",") + "}"
            repository.updatePollVotes(messageId, newJson)
        }
    }

    // --- AI Assist Integrations ---

    fun triggerTranslation(messageId: String, originalText: String, targetLang: String) {
        viewModelScope.launch {
            _isAiThinking.value = true
            repository.translateMessage(messageId, targetLang, originalText)
            _isAiThinking.value = false
        }
    }

    fun triggerGrammarCorrection(text: String, onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            _isAiThinking.value = true
            val response = repository.getGrammarCorrection(text)
            _aiTextResult.value = response
            _isAiThinking.value = false
            onCompleted(response)
        }
    }

    fun triggerSmartWrite(promptText: String, tone: String, onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            _isAiThinking.value = true
            val response = repository.getSmartMessageWriting(promptText, tone)
            _aiTextResult.value = response
            _isAiThinking.value = false
            onCompleted(response)
        }
    }

    fun triggerSummarization(text: String, onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            _isAiThinking.value = true
            val response = repository.getTextSummarization(text)
            _aiTextResult.value = response
            _isAiThinking.value = false
            onCompleted(response)
        }
    }

    fun triggerStatusCaptionSuggestion(topic: String, onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            _isAiThinking.value = true
            val response = repository.getAiSuggestedStatus(topic)
            _aiTextResult.value = response
            _isAiThinking.value = false
            onCompleted(response)
        }
    }

    fun postStatus(text: String, mediaUri: String? = null, mediaType: String? = null, captionIdea: String? = null) {
        viewModelScope.launch {
            val status = Status(
                id = UUID.randomUUID().toString(),
                senderName = "میں (You)",
                senderAvatar = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e",
                text = text,
                mediaUri = mediaUri,
                mediaType = mediaType,
                timestamp = System.currentTimeMillis(),
                aiSuggestedCaption = captionIdea
            )
            repository.insertStatus(status)
        }
    }

    fun joinChannelSelected(channelId: String, subscribe: Boolean) {
        viewModelScope.launch {
            repository.joinChannel(channelId, subscribe)
        }
    }

    fun createChannel(name: String, description: String) {
        viewModelScope.launch {
            val ch = Channel(
                id = "ch_" + UUID.randomUUID().toString().take(6),
                name = name,
                avatar = "https://images.unsplash.com/photo-1451187580459-43490279c0fa",
                description = description,
                subscribersCount = 1,
                isSubscribed = true,
                lastUpdateTime = System.currentTimeMillis()
            )
            repository.insertChannel(ch)
        }
    }

    fun performCall(contactName: String, contactAvatar: String, isVideo: Boolean) {
        viewModelScope.launch {
            val call = CallHistory(
                name = contactName,
                avatar = contactAvatar,
                isVideo = isVideo,
                isIncoming = false,
                isMissed = false,
                timestamp = System.currentTimeMillis(),
                durationSec = (15..300).random()
            )
            repository.addCall(call)
        }
    }

    fun clearCallLogs() {
        viewModelScope.launch {
            repository.clearCallLogs()
        }
    }

    // --- Private Helper Simulations ---

    private suspend fun simulateAiResponse(userMessage: String) {
        _isAiThinking.value = true
        val response = repository.generateAiChatResponse(userMessage)
        val aiMessage = Message(
            id = UUID.randomUUID().toString(),
            chatId = "rabita_ai",
            senderId = "rabita_ai",
            senderName = "رابطہ اے آئی اسسٹنٹ (AI)",
            senderAvatar = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe",
            text = response,
            timestamp = System.currentTimeMillis(),
            isEncrypted = _isE2EActivated.value
        )
        repository.insertMessage(aiMessage)
        _isAiThinking.value = false
    }

    private suspend fun simulateUserAutoReply(chatId: String, text: String) {
        // Mocking user reaction replies or simple automatic acknowledgment
        val sender = chats.value.find { it.id == chatId }
        if (sender == null || sender.isChannel) return

        kotlinx.coroutines.delay(1800) // Realistic delay

        val quickAnswers = listOf(
            "بہت بہتر! ٹھیک ہے۔ 👍",
            "جی ضرور، انشاء اللہ!",
            "میں اس وقت مصروف ہوں، بعد میں بات کرتا ہوں۔",
            "یہ سن کر بہت خوشی ہوئی! 😊",
            "کیا آپ ابھی آ رہے ہیں؟"
        )
        val randomReply = quickAnswers.random()

        val replyMsg = Message(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            senderId = chatId,
            senderName = sender.name,
            senderAvatar = sender.avatar,
            text = randomReply,
            timestamp = System.currentTimeMillis(),
            isEncrypted = _isE2EActivated.value
        )
        repository.insertMessage(replyMsg)
    }
}
