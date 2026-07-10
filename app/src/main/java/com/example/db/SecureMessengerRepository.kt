package com.example.db

import kotlinx.coroutines.flow.Flow

class SecureMessengerRepository(private val messageDao: MessageDao) {
    val allMessages: Flow<List<MessageEntity>> = messageDao.getAllMessages()

    suspend fun insertMessage(message: MessageEntity) {
        messageDao.insertMessage(message)
    }

    suspend fun existsByCipherText(cipherText: String): Boolean {
        return messageDao.existsByCipherText(cipherText)
    }

    suspend fun setDownloaded(id: Int, isDownloaded: Boolean) {
        messageDao.updateDownloadStatus(id, isDownloaded)
    }

    suspend fun clearVault() {
        messageDao.clearVault()
    }
}
