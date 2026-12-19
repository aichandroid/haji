package com.haji2027.core.database.repository

import com.haji2027.core.model.UserWukufPrayer
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repositori untuk mengelola doa Wukuf pribadi dan sunnah jemaah.
 */
interface UserWukufPrayerRepository {
    fun observePrayers(): Flow<List<UserWukufPrayer>>
    suspend fun getPrayers(): List<UserWukufPrayer>
    suspend fun addPrayer(title: String, content: String): Long
    suspend fun updatePrayer(prayer: UserWukufPrayer)
    suspend fun deletePrayer(id: Long)
    suspend fun movePrayerUp(id: Long)
    suspend fun movePrayerDown(id: Long)
    suspend fun loadSunnahRecommendations()
}
