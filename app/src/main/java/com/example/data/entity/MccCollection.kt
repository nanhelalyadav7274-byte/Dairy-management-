package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mcc_collections")
data class MccCollection(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val mccName: String,
    val milkType: String, // "Cow" or "Buffalo"
    val quantityLiters: Double,
    val fatPercentage: Double,
    val snfPercentage: Double,
    val clrReading: Double,
    val temperature: Double,
    val ratePerLiter: Double,
    val totalAmount: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val supervisorNotes: String = "",
    // New fields for producer wise tracking
    val producerCode: String = "",
    val producerName: String = "",
    val village: String = "",
    val dateString: String = "" // formatted date e.g. "03-07-2026"
)
