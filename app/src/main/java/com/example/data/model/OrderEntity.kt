package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerName: String,
    val restaurantName: String,
    val status: String, // PENDING, PREPARING, READY, PICKED_UP, DELIVERED
    val itemsSummary: String,
    val totalPrice: Double,
    val driverName: String? = null,
    val driverLatitude: Double = 24.7136, // Simulated Riyadh latitude center
    val driverLongitude: Double = 46.6753, // Simulated Riyadh longitude center
    val deliveryAddress: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
