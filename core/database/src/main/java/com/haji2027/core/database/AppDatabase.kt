package com.haji2027.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.haji2027.core.database.dao.ChecklistDao
import com.haji2027.core.database.dao.GuideSearchDao
import com.haji2027.core.database.dao.LocationSyncQueueDao
import com.haji2027.core.database.dao.PlacesDao
import com.haji2027.core.database.dao.UserWukufPrayerDao
import com.haji2027.core.database.entity.ChecklistEntity
import com.haji2027.core.database.entity.GuideSearchEntity
import com.haji2027.core.database.entity.LocationSyncQueueEntity
import com.haji2027.core.database.entity.SavedPlaceEntity
import com.haji2027.core.database.entity.UserWukufPrayerEntity

/**
 * Basis data SQLite lokal aplikasi Panduan Haji 2027 berbasis Jetpack Room.
 * Berjalan 100% offline tanpa membutuhkan akses jaringan.
 */
@Database(
    entities = [
        ChecklistEntity::class,
        GuideSearchEntity::class,
        SavedPlaceEntity::class,
        LocationSyncQueueEntity::class,
        UserWukufPrayerEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun checklistDao(): ChecklistDao
    abstract fun guideSearchDao(): GuideSearchDao
    abstract fun placesDao(): PlacesDao
    abstract fun locationSyncQueueDao(): LocationSyncQueueDao
    abstract fun userWukufPrayerDao(): UserWukufPrayerDao

    companion object {
        const val DATABASE_NAME = "haji_2027.db"
    }
}
