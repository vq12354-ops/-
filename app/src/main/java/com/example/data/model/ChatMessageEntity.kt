package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val senderRole: String, // CUSTOMER, RESTAURANT, DRIVER
    val senderName: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
