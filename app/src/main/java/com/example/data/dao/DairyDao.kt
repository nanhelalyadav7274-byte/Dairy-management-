package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.entity.MccCollection
import com.example.data.entity.BoothInspection
import kotlinx.coroutines.flow.Flow

@Dao
interface DairyDao {
    @Query("SELECT * FROM mcc_collections ORDER BY timestamp DESC")
    fun getAllMccCollections(): Flow<List<MccCollection>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMccCollection(collection: MccCollection)

    @Query("DELETE FROM mcc_collections WHERE id = :id")
    suspend fun deleteMccCollection(id: Int)

    @Query("SELECT * FROM booth_inspections ORDER BY timestamp DESC")
    fun getAllBoothInspections(): Flow<List<BoothInspection>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoothInspection(inspection: BoothInspection)

    @Query("DELETE FROM booth_inspections WHERE id = :id")
    suspend fun deleteBoothInspection(id: Int)
}
