package com.example.data.repository

import com.example.data.dao.*
import com.example.data.entities.*
import com.example.data.api.GeminiClient
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class RabitaRepository(
    private val contactDao: ContactDao,
    private val chatDao: ChatDao,
    private val messageDao: MessageDao,
    private val statusDao: StatusDao,
    private val channelDao: ChannelDao,
    private val callHistoryDao: CallHistoryDao
) {
    val allContacts: Flow<List<Contact>> = contactDao.getAllContacts()
    val allChats: Flow<List<Chat>> = chatDao.getChatsByArchiveStatus(archived = false)
    val archivedChats: Flow<List<Chat>> = chatDao.getChatsByArchiveStatus(archived = true)
    val activeStatuses: Flow<List<Status>> = statusDao.getActiveStatusesFlow()
    val allChannels: Flow<List<Channel>> = channelDao.getAllChannelsFlow()
    val callHistory: Flow<List<CallHistory>> = callHistoryDao.getAllCallsFlow()

    fun getMessagesForChat(chatId: String): Flow<List<Message>> =
        messageDao.getMessagesForChatFlow(chatId)

    suspend fun getContactById(id: String): Contact? = contactDao.getContactById(id)
    suspend fun getChatById(id: String): Chat? = chatDao.getChatById(id)

    suspend fun insertMessage(message: Message) {
        messageDao.insertMessage(message)
        // Update the chat last message and time
        chatDao.updateLastMessage(message.chatId, message.text, message.timestamp)
    }

    suspend fun editMessage(messageId: String, chatId: String, newText: String) {
        messageDao.editMessage(messageId, newText)
        chatDao.updateLastMessage(chatId, "$newText (ترمیم شدہ)", System.currentTimeMillis())
    }

    suspend fun deleteMessage(messageId: String, chatId: String) {
        messageDao.deleteMessage(messageId)
        chatDao.updateLastMessage(chatId, "یہ پیغام حذف کیا گیا تھا", System.currentTimeMillis())
    }

    suspend fun updatePinned(chatId: String, pinned: Boolean) {
        chatDao.updatePinned(chatId, pinned)
    }

    suspend fun updateArchived(chatId: String, archived: Boolean) {
        chatDao.updateArchived(chatId, archived)
    }

    suspend fun updateReactions(messageId: String, reactionsJson: String) {
        messageDao.updateReactions(messageId, reactionsJson)
    }

    suspend fun updatePollVotes(messageId: String, votesJson: String) {
        messageDao.updatePollVotes(messageId, votesJson)
    }

    suspend fun insertChannel(channel: Channel) {
        channelDao.insertChannel(channel)
    }

    suspend fun joinChannel(channelId: String, subscribe: Boolean) {
        channelDao.updateSubscription(channelId, subscribe, if (subscribe) 1 else -1)
    }

    suspend fun insertStatus(status: Status) {
        statusDao.insertStatus(status)
    }

    suspend fun addCall(call: CallHistory) {
        callHistoryDao.insertCall(call)
    }

    suspend fun clearCallLogs() {
        callHistoryDao.clearCallHistory()
    }

    // --- Rabita AI Assistant functions ---

    suspend fun translateMessage(messageId: String, targetLanguage: String, originalText: String) {
        val prompt = "Translate the following message into $targetLanguage. Only return the translated text without any explanation or conversational prefix/suffix: \"$originalText\""
        val systemInstruction = "You are a professional multi-language translator for Rabita App. Maintain localized dialect tones (e.g. standard Urdu or corresponding language spelling rules)."
        val translated = GeminiClient.getAiResponse(prompt, systemInstruction)
        messageDao.saveTranslation(messageId, translated, originalText)
    }

    suspend fun getGrammarCorrection(text: String): String {
        val prompt = "Analyze this Urdu or English message, correct any grammar or spelling mistakes, and list the corrected message first, then a very brief one-sentence bullet point note in Urdu about what was wrong. Message: \"$text\""
        val system = "You are Rabita AI Grammar Assistant. Answer concisely."
        return GeminiClient.getAiResponse(prompt, system)
    }

    suspend fun getSmartMessageWriting(promptText: String, tone: String): String {
        val prompt = "Write a chat message based on this prompt: \"$promptText\" in a \"$tone\" tone. Use Urdu or English depending on raw input context. Keep it brief, natural, and under 3 sentences."
        val system = "You are Rabita AI Writing Assistant. Generate only the direct message."
        return GeminiClient.getAiResponse(prompt, system)
    }

    suspend fun getTextSummarization(text: String): String {
        val prompt = "Summarize the key points of this long chat log or message chain in beautiful Urdu bullet points: \n\"$text\""
        val system = "You are Rabita AI Summary assistant. Summarize shortly and precisely."
        return GeminiClient.getAiResponse(prompt, system)
    }

    suspend fun getAiSuggestedStatus(topic: String): String {
        val prompt = "Generate a highly engaging, creative status update (caption/story text) in Urdu for the topic: \"$topic\". Include some relevant emojis."
        val system = "You are Rabita AI Status Assistant. Provide 2 concise captions option."
        return GeminiClient.getAiResponse(prompt, system)
    }

    suspend fun getSmartReplies(messageText: String): List<String> {
        val prompt = "Based on this incoming chat message: \"$messageText\", generate 3 extremely short smart replies (under 4 words each). List them separated by commas. Format exactly as: Reply 1, Reply 2, Reply 3."
        val system = "You are Rabita smart reply system. Generate only 3 options separated by commas."
        val rawResponse = GeminiClient.getAiResponse(prompt, system)
        return if (rawResponse.contains(",")) {
            rawResponse.split(",").map { it.trim() }
        } else {
            listOf("شکریہ (Thanks)", "ٹھیک ہے (Okay)", "میں بعد میں بات کرتا ہوں (Speak later)")
        }
    }

    suspend fun generateAiChatResponse(prompt: String): String {
        val systemInstruction = """
            You are "Rabita AI Assist", the official built-in artificial intelligence helper embedded inside the modern Rabita (رابطہ) WhatsApp-styled, Urdu-first social platform.
            Your purpose is to assist Urdu speakers and multilingual users with translation, learning, general inquiries, content suggestions, and grammar.
            Ensure you always express warmth, respect (using polite Urdu terms like 'آپ', 'جی', 'تشریف لائیے'), and speak fluidly in beautiful Urdu (رسم الخط/رومن) or English, prioritizing beautiful Urdu.
        """.trimIndent()
        return GeminiClient.getAiResponse(prompt, systemInstruction)
    }

    // --- Database Prepopulation ---

    suspend fun prepopulateIfNeeded() {
        val idList = listOf("rabita_ai", "ali_reza", "zainab_fatima", "usman_tech")
        val chatCheck = chatDao.getChatById("rabita_ai")
        if (chatCheck != null) return // Already populated!

        val mockContacts = listOf(
            Contact(
                id = "rabita_ai",
                username = "rabita.ai",
                displayName = "رابطہ اے آئی اسسٹنٹ (AI)",
                avatar = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe",
                isOnline = true,
                statusText = "میں یہاں سبھی زبانوں میں ترجمہ، پیغام نویسی اور معلومات کے لیے حاضر ہوں!"
            ),
            Contact(
                id = "ali_reza",
                username = "ali.reza",
                displayName = "علی رضا",
                avatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde",
                isOnline = true,
                statusText = "رابطہ ایپ بہت شاندار ہے! ❤️"
            ),
            Contact(
                id = "zainab_fatima",
                username = "zainab.fatima",
                displayName = "زینب فاطمہ",
                avatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330",
                isOnline = true,
                statusText = "مصروف..."
            ),
            Contact(
                id = "usman_tech",
                username = "usman.ahmed",
                displayName = "عثمان احمد",
                avatar = "https://images.unsplash.com/photo-1599566150163-29194dcaad36",
                isOnline = false,
                statusText = "سکول میں... فون بند ہے۔"
            )
        )
        contactDao.insertContacts(mockContacts)

        val mockChats = listOf(
            Chat(
                id = "rabita_ai",
                name = "رابطہ اے آئی اسسٹنٹ (AI)",
                avatar = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe",
                isGroup = false,
                isChannel = false,
                isPinned = true,
                lastMessageText = "السلام علیکم! میں آپ کا ڈیجیٹل رابطہ اسسٹنٹ ہوں۔ میں آپ کی گفتگو کا ترجمہ کر سکتا ہوں، غلطیاں ٹھیک کر سکتا ہوں اور نئے پیغامات لکھنے میں مدد کر سکتا ہوں۔",
                lastMessageTime = System.currentTimeMillis() - 2 * 60 * 1000,
                unreadCount = 1
            ),
            Chat(
                id = "group_family",
                name = "خاندان کا گروپ (Family)",
                avatar = "https://images.unsplash.com/photo-1581579438747-1dc8d1e0ca96",
                isGroup = true,
                isPinned = true,
                lastMessageText = "علی رضا: السلام علیکم! سب کیسے ہیں؟ کھانا کھا لیا؟",
                lastMessageTime = System.currentTimeMillis() - 10 * 60 * 1000,
                unreadCount = 0
            ),
            Chat(
                id = "ali_reza",
                name = "علی رضا",
                avatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde",
                isGroup = false,
                lastMessageText = "کیا آپ شام کو کرکٹ کھیلنے آ رہے ہیں؟",
                lastMessageTime = System.currentTimeMillis() - 1 * 60 * 60 * 1000,
                unreadCount = 2
            ),
            Chat(
                id = "channel_tech",
                name = "رابطہ انفارمیشن ٹیکنالوجی",
                avatar = "https://images.unsplash.com/photo-1451187580459-43490279c0fa",
                isGroup = false,
                isChannel = true,
                lastMessageText = "چراغ تکنیک: رابطہ کا ای ٹو ای انکرپشن اب مکمل طور پر فعال ہے۔",
                lastMessageTime = System.currentTimeMillis() - 3 * 60 * 60 * 1000
            )
        )

        for (chat in mockChats) {
            chatDao.insertChat(chat)
        }

        val aiIntroId = UUID.randomUUID().toString()
        val familyIntroId = UUID.randomUUID().toString()
        val familyMessageId = UUID.randomUUID().toString()
        val aliIntroId = UUID.randomUUID().toString()

        messageDao.insertMessage(
            Message(
                id = aiIntroId,
                chatId = "rabita_ai",
                senderId = "rabita_ai",
                senderName = "رابطہ اے آئی اسسٹنٹ (AI)",
                senderAvatar = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe",
                text = "السلام علیکم! میں آپ کا ڈیجیٹل رابطہ اسسٹنٹ ہوں۔ میں آپ کی گفتگو کا ترجمہ کر سکتا ہوں، غلطیاں ٹھیک کر سکتا ہوں اور نئے پیغامات لکھنے میں مدد کر سکتا ہوں۔",
                timestamp = System.currentTimeMillis() - 2 * 60 * 1000,
                isEncrypted = true
            )
        )

        messageDao.insertMessage(
            Message(
                id = familyIntroId,
                chatId = "group_family",
                senderId = "zainab_fatima",
                senderName = "زینب فاطمہ",
                senderAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330",
                text = "آپ سب کہاں ہیں؟ امی انتظار کر رہی ہیں۔",
                timestamp = System.currentTimeMillis() - 15 * 60 * 1000,
                isEncrypted = true
            )
        )

        messageDao.insertMessage(
            Message(
                id = familyMessageId,
                chatId = "group_family",
                senderId = "ali_reza",
                senderName = "علی رضا",
                senderAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde",
                text = "السلام علیکم! سب کیسے ہیں؟ کھانا کھا لیا؟",
                timestamp = System.currentTimeMillis() - 10 * 60 * 1000,
                isEncrypted = true,
                reactionsJson = "{\"zainab_fatima\": \"👍\"}"
            )
        )

        messageDao.insertMessage(
            Message(
                id = aliIntroId,
                chatId = "ali_reza",
                senderId = "ali_reza",
                senderName = "علی رضا",
                senderAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde",
                text = "کیا آپ شام کو کرکٹ کھیلنے آ رہے ہیں؟",
                timestamp = System.currentTimeMillis() - 1 * 60 * 60 * 1000,
                isEncrypted = true
            )
        )

        // Status
        statusDao.insertStatus(
            Status(
                id = "status_1",
                senderName = "علی رضا",
                senderAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde",
                text = "رابطہ لانچ مبارک ہو! واٹس ایپ آؤٹ اور رابطہ اِن۔ 🥳🚀",
                timestamp = System.currentTimeMillis() - 2 * 60 * 60 * 1000,
                viewsCount = 12,
                repliesCount = 2
            )
        )
        statusDao.insertStatus(
            Status(
                id = "status_2",
                senderName = "زینب فاطمہ",
                senderAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330",
                text = "اج صبح کے خوبصورت بادل لاہور میں! 🌧️🏡",
                mediaUri = "https://images.unsplash.com/photo-1504608524841-42fe6f032b4b",
                mediaType = "image",
                timestamp = System.currentTimeMillis() - 5 * 60 * 60 * 1000,
                viewsCount = 45,
                repliesCount = 6,
                aiSuggestedCaption = "لاہور کا موسم اور صبح کی خوبصورتی!"
            )
        )

        // Channels
        val mockChannels = listOf(
            Channel("ch_tech", "رابطہ انفارمیشن ٹیکنالوجی", "https://images.unsplash.com/photo-1451187580459-43490279c0fa", "ٹیکنالوجی کی دنیا کے روزانہ کے دلچسپ اپڈیٹس اردو زبان میں حاصل کریں۔", 2450, true),
            Channel("ch_poetry", "بزمِ سخن (Urdu Poetry)", "https://images.unsplash.com/photo-1516414447565-b14be0adf13e", "اردو شاعری، غزلیں اور خوبصورت اشعار کا بہترین انتخاب۔", 4321, false),
            Channel("ch_news", "رابطہ تازہ ترین خبریں", "https://images.unsplash.com/photo-1504711434969-e33886168f5c", "آزادانہ اور غیر جانبدارانہ خبریں سب سے پہلے، اردو میں۔", 8940, false),
            Channel("ch_sports", "کھیلوں کی سنسنی خیز دنیا", "https://images.unsplash.com/photo-1461896836934-ffe607ba8211", "کرکٹ، فٹ بال اور دیگر کھیلوں کی لائیو خبریں یہاں دیکھیں۔", 1520, false)
        )
        channelDao.insertChannels(mockChannels)

        // Call history
        callHistoryDao.insertCall(
            CallHistory(
                name = "زینب فاطمہ",
                avatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330",
                isVideo = true,
                isIncoming = true,
                isMissed = true,
                timestamp = System.currentTimeMillis() - 40 * 60 * 1000
            )
        )
        callHistoryDao.insertCall(
            CallHistory(
                name = "علی رضا",
                avatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde",
                isVideo = false,
                isIncoming = true,
                isMissed = false,
                timestamp = System.currentTimeMillis() - 3 * 60 * 60 * 1000,
                durationSec = 245
            )
        )
        callHistoryDao.insertCall(
            CallHistory(
                name = "عثمان احمد",
                avatar = "https://images.unsplash.com/photo-1599566150163-29194dcaad36",
                isVideo = false,
                isIncoming = false,
                isMissed = false,
                timestamp = System.currentTimeMillis() - 24 * 60 * 60 * 1000,
                durationSec = 112
            )
        )
    }
}
