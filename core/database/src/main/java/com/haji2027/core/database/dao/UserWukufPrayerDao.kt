package com.haji2027.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.haji2027.core.database.entity.UserWukufPrayerEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) untuk tabel `user_wukuf_prayers`.
 */
@Dao
interface UserWukufPrayerDao {

    @Query("SELECT * FROM user_wukuf_prayers ORDER BY sort_order ASC, id ASC")
    fun getAllPrayersFlow(): Flow<List<UserWukufPrayerEntity>>

    @Query("SELECT * FROM user_wukuf_prayers ORDER BY sort_order ASC, id ASC")
    suspend fun getAllPrayers(): List<UserWukufPrayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayer(prayer: UserWukufPrayerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayers(prayers: List<UserWukufPrayerEntity>): List<Long>

    @Update
    suspend fun updatePrayer(prayer: UserWukufPrayerEntity)

    @Delete
    suspend fun deletePrayer(prayer: UserWukufPrayerEntity)

    @Query("DELETE FROM user_wukuf_prayers WHERE id = :id")
    suspend fun deletePrayerById(id: Long)

    @Query("DELETE FROM user_wukuf_prayers")
    suspend fun clearAll()

    @Update
    suspend fun updateOrder(prayers: List<UserWukufPrayerEntity>)
}
