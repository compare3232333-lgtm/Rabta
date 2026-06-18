package com.example.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val avatar: String,
    val isOnline: Boolean = false,
    val statusText: String = "ہیلو! میں رابطہ استعمال کر رہا ہوں۔",
    val publicKey: String = "rabita-ecc-pub-key-mock"
)

@Entity(tableName = "chats")
data class Chat(
    @PrimaryKey val id: String,
    val name: String,
    val avatar: String,
    val isGroup: Boolean = false,
    val isChannel: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val lastMessageText: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val isEncrypted: Boolean = true,
    val creatorId: String = ""
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatar: String = "",
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val mediaUri: String? = null,
    val mediaType: String? = null, // "image", "video", "file", "voice", "location", "poll"
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val isEncrypted: Boolean = true,
    val reactionsJson: String = "{}", // e.g. "{"alice": "❤️"}"
    val lat: Double? = null,
    val lng: Double? = null,
    val pollOptionsJson: String? = null, // JSON array of options e.g. ["ہاں", "نا"]
    val pollVotesJson: String? = null, // JSON map of vote counts e.g. {"ہاں": 3}
    val audioDurationSec: Int = 0,
    val isTranslated: Boolean = false,
    val originalText: String? = null
)

@Entity(tableName = "statuses")
data class Status(
    @PrimaryKey val id: String,
    val senderName: String,
    val senderAvatar: String,
    val text: String,
    val mediaUri: String? = null,
    val mediaType: String? = null, // "text", "image", "video", "voice"
    val timestamp: Long = System.currentTimeMillis(),
    val viewsCount: Int = 0,
    val repliesCount: Int = 0,
    val aiSuggestedCaption: String? = null
)

@Entity(tableName = "channels")
data class Channel(
    @PrimaryKey val id: String,
    val name: String,
    val avatar: String,
    val description: String,
    val subscribersCount: Int = 120,
    val isSubscribed: Boolean = false,
    val lastUpdateTime: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_history")
data class CallHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatar: String,
    val isVideo: Boolean = false,
    val isIncoming: Boolean = true,
    val isMissed: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val durationSec: Int = 0
)
