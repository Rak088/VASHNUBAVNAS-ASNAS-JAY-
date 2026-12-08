package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoticeDao {
    @Query("SELECT * FROM saved_notices ORDER BY updatedAt DESC")
    fun getAllNotices(): Flow<List<NoticeEntity>>

    @Query("SELECT * FROM saved_notices WHERE id = :id LIMIT 1")
    suspend fun getNoticeById(id: Long): NoticeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotice(entity: NoticeEntity): Long

    @Query("DELETE FROM saved_notices WHERE id = :id")
    suspend fun deleteNoticeById(id: Long)
}
