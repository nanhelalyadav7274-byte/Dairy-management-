package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "booth_inspections")
data class BoothInspection(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val boothId: String,
    val location: String,
    val ownerName: String,
    val shift: String, // "Morning" or "Evening"
    val cleanlinessRating: Int, // 1 to 5
    val chillerWorking: Boolean,
    val temperatureC: Double,
    val cratesReceived: Int,
    val cratesReturned: Int,
    val cratesShortage: Int,
    val deliveryStatus: String, // "On-Time", "Delayed", "Severely Delayed"
    val timestamp: Long = System.currentTimeMillis()
)
