package com.haji2027.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.haji2027.core.model.UserWukufPrayer

/**
 * Entitas Room untuk tabel `user_wukuf_prayers`.
 * Menyimpan daftar doa pribadi dan sunnah jemaah untuk Wukuf Arafah secara lokal dan offline.
 */
@Entity(tableName = "user_wukuf_prayers")
data class UserWukufPrayerEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "content")
    val content: String,

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    /**
     * Konversi entitas Room ke domain model [UserWukufPrayer].
     */
    fun toDomain(): UserWukufPrayer = UserWukufPrayer(
        id = id,
        title = title,
        content = content,
        sortOrder = sortOrder,
        createdAtEpochMs = createdAtEpochMs
    )

    companion object {
        /**
         * Konversi domain model [UserWukufPrayer] ke entitas Room [UserWukufPrayerEntity].
         */
        fun fromDomain(domain: UserWukufPrayer): UserWukufPrayerEntity = UserWukufPrayerEntity(
            id = domain.id,
            title = domain.title,
            content = domain.content,
            sortOrder = domain.sortOrder,
            createdAtEpochMs = domain.createdAtEpochMs
        )
    }
}
