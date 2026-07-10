package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "secure_messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String,
    val recipient: String,
    val encryptedAesKey: String,
    val iv: String,
    val cipherText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isAttachment: Boolean = false,
    val fileName: String? = null,
    val fileChecksum: String? = null,
    val isDownloaded: Boolean = false
)
