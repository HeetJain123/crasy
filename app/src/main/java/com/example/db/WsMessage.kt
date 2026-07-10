package com.example.db

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WsMessage(
    val sender: String,
    val recipient: String,
    val encryptedAesKey: String,
    val iv: String,
    val cipherText: String,
    val timestamp: Long,
    val isAttachment: Boolean = false,
    val fileName: String? = null,
    val fileChecksum: String? = null,
    val isDownloaded: Boolean = false
)
