package com.example.data.repository

import com.example.data.dao.DairyDao
import com.example.data.entity.MccCollection
import com.example.data.entity.BoothInspection
import kotlinx.coroutines.flow.Flow

class DairyRepository(private val dairyDao: DairyDao) {
    val allMccCollections: Flow<List<MccCollection>> = dairyDao.getAllMccCollections()
    val allBoothInspections: Flow<List<BoothInspection>> = dairyDao.getAllBoothInspections()

    suspend fun insertMccCollection(collection: MccCollection) {
        dairyDao.insertMccCollection(collection)
    }

    suspend fun deleteMccCollection(id: Int) {
        dairyDao.deleteMccCollection(id)
    }

    suspend fun insertBoothInspection(inspection: BoothInspection) {
        dairyDao.insertBoothInspection(inspection)
    }

    suspend fun deleteBoothInspection(id: Int) {
        dairyDao.deleteBoothInspection(id)
    }
}
