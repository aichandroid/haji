package com.haji2027.feature.guide.doa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class DoaCatalogRepositoryTest {

    private lateinit var repository: AssetDoaCatalogRepository
    private lateinit var assetFile: File

    @Before
    fun setup() {
        assetFile = File("../../app/src/main/assets/doa_hajj_umrah.json")
            .takeIf { it.exists() }
            ?: File("app/src/main/assets/doa_hajj_umrah.json")

        repository = AssetDoaCatalogRepository {
            assetFile.readText()
        }
    }

    @Test
    fun `getDoaList loads complete collection of doa and dzikir`() {
        val list = repository.getDoaList()
        assertTrue("Total doa harus minimal 20 doa", list.size >= 20)

        list.forEach { item ->
            assertFalse("ID tidak boleh kosong", item.id.isBlank())
            assertFalse("Judul tidak boleh kosong", item.title.isBlank())
            assertFalse("Kategori tidak boleh kosong", item.category.isBlank())
            assertFalse("Teks Arab tidak boleh kosong", item.arabicText.isBlank())
            assertFalse("Transliterasi Latin tidak boleh kosong", item.latinTransliteration.isBlank())
            assertFalse("Terjemahan Indonesia tidak boleh kosong", item.translationId.isBlank())
            assertFalse("Rujukan sumber tidak boleh kosong", item.sourceRef.isBlank())

            // Verifikasi bahwa sumber rujukan bersih dari domain web
            val sourceLower = item.sourceRef.lowercase()
            assertFalse(
                "Rujukan pada ${item.id} (${item.sourceRef}) tidak boleh memuat almanhaj.or.id, muslim.or.id, atau rumaysho.com",
                sourceLower.contains("almanhaj.or.id") ||
                sourceLower.contains("muslim.or.id") ||
                sourceLower.contains("rumaysho.com")
            )
        }
    }

    @Test
    fun `getDoaList contains all required key doa and dzikir items`() {
        val requiredIds = listOf(
            "doa_keluar_rumah",
            "doa_safar",
            "doa_naik_kendaraan",
            "doa_niat_umrah",
            "doa_niat_haji",
            "doa_isytirat",
            "doa_talbiyah",
            "doa_setelah_talbiyah",
            "doa_masuk_masjidil_haram",
            "doa_melihat_kabah",
            "doa_hajar_aswad",
            "doa_rukun_yamani",
            "doa_maqam_ibrahim",
            "doa_zamzam",
            "doa_mendekati_shafa",
            "doa_shafa_marwah",
            "doa_lampu_hijau_sai",
            "doa_tahallul",
            "doa_arafah",
            "doa_masyaril_haram",
            "doa_lempar_jumrah",
            "doa_sesudah_jumrah",
            "doa_thawaf_wada",
            "doa_masuk_masjid_nabawi",
            "doa_salam_rasulullah",
            "doa_salam_sahabat",
            "doa_raudhah"
        )

        val list = repository.getDoaList()
        val idsInRepo = list.map { it.id }.toSet()

        requiredIds.forEach { requiredId ->
            assertTrue("Repositori harus memuat $requiredId", idsInRepo.contains(requiredId))
        }
    }

    @Test
    fun `getDoaById returns correct doa item`() {
        val arafah = repository.getDoaById("doa_arafah")
        assertNotNull(arafah)
        assertEquals("doa_arafah", arafah!!.id)
        assertTrue(arafah.title.contains("Arafah"))
        assertTrue(arafah.arabicText.contains("لَا إِلَهَ إِلَّا اللَّهُ"))

        val notFound = repository.getDoaById("doa_tidak_dikenal_xyz")
        assertNull(notFound)
    }

    @Test
    fun `searchDoa filters by text query across title, transliteration, and translation`() {
        val talbiyahResults = repository.searchDoa("talbiyah")
        assertFalse(talbiyahResults.isEmpty())
        assertTrue(talbiyahResults.any { it.id == "doa_talbiyah" })

        val zamzamResults = repository.searchDoa("zamzam")
        assertFalse(zamzamResults.isEmpty())
        assertTrue(zamzamResults.any { it.id == "doa_zamzam" })

        val latinResults = repository.searchDoa("labbaika")
        assertFalse(latinResults.isEmpty())
    }

    @Test
    fun `searchDoa filters by category correctly`() {
        val thawafResults = repository.searchDoa("", "Thawaf")
        assertFalse(thawafResults.isEmpty())
        assertTrue(thawafResults.all { it.category == "Thawaf" })

        val combinedThawafSaiResults = repository.searchDoa("", "Thawaf & Sa'i")
        assertFalse(combinedThawafSaiResults.isEmpty())
        assertTrue(combinedThawafSaiResults.any { it.category == "Thawaf" })
        assertTrue(combinedThawafSaiResults.any { it.category == "Sa'i" })

        val allResults = repository.searchDoa("", "Semua")
        assertEquals(repository.getDoaList().size, allResults.size)
    }

    @Test
    fun `malformed json returns empty list safely without crash`() {
        val brokenRepo = AssetDoaCatalogRepository { "{ format json salah }" }
        val list = brokenRepo.getDoaList()
        assertTrue(list.isEmpty())
        assertNull(brokenRepo.getDoaById("doa_arafah"))
        assertTrue(brokenRepo.searchDoa("haji").isEmpty())
    }
}
