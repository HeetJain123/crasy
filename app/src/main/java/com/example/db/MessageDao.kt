package com.example.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM secure_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM secure_messages WHERE cipherText = :cipherText LIMIT 1)")
    suspend fun existsByCipherText(cipherText: String): Boolean

    @Query("UPDATE secure_messages SET isDownloaded = :isDownloaded WHERE id = :id")
    suspend fun updateDownloadStatus(id: Int, isDownloaded: Boolean)

    @Query("DELETE FROM secure_messages")
    suspend fun clearVault()
}
