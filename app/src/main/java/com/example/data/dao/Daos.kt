package com.example.data.dao

import androidx.room.*
import com.example.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY displayName ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<Contact>)

    @Query("SELECT * FROM contacts WHERE id = :id LIMIT 1")
    suspend fun getContactById(id: String): Contact?

    @Delete
    suspend fun deleteContact(contact: Contact)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats ORDER BY isPinned DESC, lastMessageTime DESC")
    fun getAllChatsFlow(): Flow<List<Chat>>

    @Query("SELECT * FROM chats WHERE isArchived = :archived ORDER BY isPinned DESC, lastMessageTime DESC")
    fun getChatsByArchiveStatus(archived: Boolean): Flow<List<Chat>>

    @Query("SELECT * FROM chats WHERE id = :id LIMIT 1")
    suspend fun getChatById(id: String): Chat?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: Chat)

    @Update
    suspend fun updateChat(chat: Chat)

    @Query("UPDATE chats SET lastMessageText = :msgText, lastMessageTime = :msgTime WHERE id = :chatId")
    suspend fun updateLastMessage(chatId: String, msgText: String, msgTime: Long)

    @Query("UPDATE chats SET isPinned = :pinned WHERE id = :chatId")
    suspend fun updatePinned(chatId: String, pinned: Boolean)

    @Query("UPDATE chats SET isArchived = :archived WHERE id = :chatId")
    suspend fun updateArchived(chatId: String, archived: Boolean)

    @Delete
    suspend fun deleteChat(chat: Chat)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    fun getMessagesForChatFlow(chatId: String): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): Message?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: Message)

    @Update
    suspend fun updateMessage(message: Message)

    @Query("UPDATE messages SET text = :newText, isEdited = 1 WHERE id = :messageId")
    suspend fun editMessage(messageId: String, newText: String)

    @Query("UPDATE messages SET text = 'یہ پیغام حذف کیا گیا تھا', isDeleted = 1 WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("UPDATE messages SET text = :translatedText, isTranslated = 1, originalText = :originalText WHERE id = :messageId")
    suspend fun saveTranslation(messageId: String, translatedText: String, originalText: String)

    @Query("UPDATE messages SET reactionsJson = :reactionsJson WHERE id = :messageId")
    suspend fun updateReactions(messageId: String, reactionsJson: String)

    @Query("UPDATE messages SET pollVotesJson = :votesJson WHERE id = :messageId")
    suspend fun updatePollVotes(messageId: String, votesJson: String)
}

@Dao
interface StatusDao {
    @Query("SELECT * FROM statuses ORDER BY timestamp DESC")
    fun getAllStatusesFlow(): Flow<List<Status>>

    @Query("SELECT * FROM statuses WHERE timestamp > :expiryTime ORDER BY timestamp DESC")
    fun getActiveStatusesFlow(expiryTime: Long = System.currentTimeMillis() - 24 * 60 * 60 * 1000): Flow<List<Status>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatus(status: Status)

    @Query("DELETE FROM statuses WHERE timestamp <= :expiryTime")
    suspend fun purgeExpiredStatuses(expiryTime: Long = System.currentTimeMillis() - 24 * 60 * 60 * 1000)

    @Delete
    suspend fun deleteStatus(status: Status)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY subscribersCount DESC")
    fun getAllChannelsFlow(): Flow<List<Channel>>

    @Query("SELECT * FROM channels WHERE id = :id LIMIT 1")
    suspend fun getChannelById(id: String): Channel?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: Channel)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<Channel>)

    @Query("UPDATE channels SET isSubscribed = :subscribed, subscribersCount = subscribersCount + :delta WHERE id = :channelId")
    suspend fun updateSubscription(channelId: String, subscribed: Boolean, delta: Int)
}

@Dao
interface CallHistoryDao {
    @Query("SELECT * FROM call_history ORDER BY timestamp DESC")
    fun getAllCallsFlow(): Flow<List<CallHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCall(call: CallHistory)

    @Query("DELETE FROM call_history")
    suspend fun clearCallHistory()
}
