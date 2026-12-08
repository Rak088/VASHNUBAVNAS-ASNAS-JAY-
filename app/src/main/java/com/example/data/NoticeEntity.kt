package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_notices")
data class NoticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val categoryName: String,
    val deceasedName: String,
    val languageName: String,
    val photoPath: String?,
    val payloadJson: String,
    val createdAt: Long,
    val updatedAt: Long
)
