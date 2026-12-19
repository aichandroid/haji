package com.haji2027.core.database.repository

import com.haji2027.core.database.dao.UserWukufPrayerDao
import com.haji2027.core.database.entity.UserWukufPrayerEntity
import com.haji2027.core.model.UserWukufPrayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementasi default [UserWukufPrayerRepository] menggunakan Room DAO [UserWukufPrayerDao].
 */
class DefaultUserWukufPrayerRepository(
    private val prayerDao: UserWukufPrayerDao
) : UserWukufPrayerRepository {

    override fun observePrayers(): Flow<List<UserWukufPrayer>> {
        return prayerDao.getAllPrayersFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getPrayers(): List<UserWukufPrayer> {
        return prayerDao.getAllPrayers().map { it.toDomain() }
    }

    override suspend fun addPrayer(title: String, content: String): Long {
        val current = prayerDao.getAllPrayers()
        val nextSortOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val entity = UserWukufPrayerEntity(
            title = title,
            content = content,
            sortOrder = nextSortOrder
        )
        return prayerDao.insertPrayer(entity)
    }

    override suspend fun updatePrayer(prayer: UserWukufPrayer) {
        prayerDao.updatePrayer(UserWukufPrayerEntity.fromDomain(prayer))
    }

    override suspend fun deletePrayer(id: Long) {
        prayerDao.deletePrayerById(id)
        val remaining = prayerDao.getAllPrayers()
        val reordered = remaining.mapIndexedNotNull { index, entity ->
            if (entity.sortOrder != index) entity.copy(sortOrder = index) else null
        }
        if (reordered.isNotEmpty()) {
            prayerDao.updateOrder(reordered)
        }
    }

    override suspend fun movePrayerUp(id: Long) {
        val current = prayerDao.getAllPrayers()
        val index = current.indexOfFirst { it.id == id }
        if (index > 0) {
            val updated = current.toMutableList()
            val item = updated.removeAt(index)
            updated.add(index - 1, item)
            val changed = updated.mapIndexedNotNull { idx, entity ->
                if (entity.sortOrder != idx) entity.copy(sortOrder = idx) else null
            }
            if (changed.isNotEmpty()) {
                prayerDao.updateOrder(changed)
            }
        }
    }

    override suspend fun movePrayerDown(id: Long) {
        val current = prayerDao.getAllPrayers()
        val index = current.indexOfFirst { it.id == id }
        if (index in 0 until current.lastIndex) {
            val updated = current.toMutableList()
            val item = updated.removeAt(index)
            updated.add(index + 1, item)
            val changed = updated.mapIndexedNotNull { idx, entity ->
                if (entity.sortOrder != idx) entity.copy(sortOrder = idx) else null
            }
            if (changed.isNotEmpty()) {
                prayerDao.updateOrder(changed)
            }
        }
    }

    override suspend fun loadSunnahRecommendations() {
        val current = prayerDao.getAllPrayers()
        val existingTitles = current.map { it.title.trim().lowercase() }.toSet()
        var nextOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1

        val newPrayers = mutableListOf<UserWukufPrayerEntity>()
        for (recommendation in SUNNAH_RECOMMENDATIONS) {
            if (!existingTitles.contains(recommendation.title.trim().lowercase())) {
                newPrayers.add(
                    UserWukufPrayerEntity(
                        title = recommendation.title,
                        content = recommendation.content,
                        sortOrder = nextOrder++
                    )
                )
            }
        }
        if (newPrayers.isNotEmpty()) {
            prayerDao.insertPrayers(newPrayers)
        }
    }

    companion object {
        val SUNNAH_RECOMMENDATIONS = listOf(
            UserWukufPrayer(
                title = "Tahlil Arafah",
                content = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ\n\n" +
                    "Laa ilaaha illallaahu wahdahu laa syariika lah, lahul mulku wa lahul hamdu, wa huwa 'alaa kulli syai-in qadiir.\n\n" +
                    "Artinya: \"Tidak ada sesembahan yang berhak disembah selain Allah semata, tidak ada sekutu bagi-Nya. Bagi-Nya segala kerajaan dan bagi-Nya segala puji, dan Dia Mahakuasa atas segala sesuatu.\" (HR. Tirmidzi no. 3585)",
                sortOrder = 0
            ),
            UserWukufPrayer(
                title = "Sayyidul Istighfar",
                content = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ\n\n" +
                    "Allahumma anta rabbi laa ilaaha illa anta, khalaqtanii wa ana 'abduka, wa ana 'alaa 'ahdika wa wa'dika mastatha'tu, a'uudzu bika min syarri maa shana'tu, abuu-u laka bini'matika 'alayya, wa abuu-u laka bidzanbii faghfir lii fainnahu laa yaghfirudz-dzunuuba illa anta.\n\n" +
                    "Artinya: \"Ya Allah, Engkau adalah Rabbku, tidak ada sesembahan yang berhak disembah kecuali Engkau. Engkaulah yang menciptakan aku dan aku adalah hamba-Mu. Aku akan setia pada perjanjianku dengan-Mu semampuku. Aku berlindung kepada-Mu dari keburukan apa yang kuperbuat. Aku mengakui nikmat-Mu kepadaku dan aku mengakui dosaku. Maka ampunilah aku, sesungguhnya tidak ada yang mengampuni dosa-dosa selain Engkau.\" (HR. Bukhari no. 6306)",
                sortOrder = 1
            ),
            UserWukufPrayer(
                title = "Doa Sapu Jagad",
                content = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ\n\n" +
                    "Rabbanaa aatinaa fid-dunyaa hasanah wa fil-aakhirati hasanah wa qinaa 'adzaaban-naar.\n\n" +
                    "Artinya: \"Ya Tuhan kami, berilah kami kebaikan di dunia dan kebaikan di akhirat, dan lindungilah kami dari azab neraka.\" (QS. Al-Baqarah: 201, HR. Abu Dawud no. 1892)",
                sortOrder = 2
            )
        )
    }
}
