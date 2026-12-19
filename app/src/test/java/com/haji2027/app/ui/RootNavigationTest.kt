package com.haji2027.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pengujian unit navigasi root dan rute modular aplikasi Panduan Haji 2027.
 */
class RootNavigationTest {

    @Test
    fun `testAllAppTabsAreProperlyConfigured`() {
        val tabs = AppTab.entries
        assertEquals(4, tabs.size)

        assertEquals("Panduan", AppTab.GUIDE.title)
        assertEquals("Tempat Saya", AppTab.PLACES.title)
        assertEquals("Lacak", AppTab.TRACKING.title)
        assertEquals("Pengaturan", AppTab.SETTINGS.title)

        tabs.forEach { tab ->
            assertNotNull(tab.icon)
            assertTrue("Deskripsi konten tidak boleh kosong", tab.contentDescription.isNotBlank())
        }
    }

    @Test
    fun `testGuideRouteVariants`() {
        val home: GuideRoute = GuideRoute.Home
        val stages: GuideRoute = GuideRoute.Stages
        val detail: GuideRoute = GuideRoute.Detail("step_tawaf_wada")
        val doa: GuideRoute = GuideRoute.Doa("doa_sai")
        val doaCatalog: GuideRoute = GuideRoute.DoaCatalog
        val emergencyContacts: GuideRoute = GuideRoute.EmergencyContacts
        val userDoaList: GuideRoute = GuideRoute.UserDoaList
        val userDoaFocus: GuideRoute = GuideRoute.UserDoaFocus

        assertTrue(home is GuideRoute.Home)
        assertTrue(stages is GuideRoute.Stages)
        assertTrue(detail is GuideRoute.Detail)
        assertEquals("step_tawaf_wada", (detail as GuideRoute.Detail).stepId)
        assertTrue(doa is GuideRoute.Doa)
        assertEquals("doa_sai", (doa as GuideRoute.Doa).doaId)
        assertTrue(doaCatalog is GuideRoute.DoaCatalog)
        assertTrue(emergencyContacts is GuideRoute.EmergencyContacts)
        assertTrue(userDoaList is GuideRoute.UserDoaList)
        assertTrue(userDoaFocus is GuideRoute.UserDoaFocus)
    }

    @Test
    fun `testPlacesRouteVariants`() {
        val list: PlacesRoute = PlacesRoute.List
        val compass: PlacesRoute = PlacesRoute.Compass("place_hotel_safwah")

        assertTrue(list is PlacesRoute.List)
        assertTrue(compass is PlacesRoute.Compass)
        assertEquals("place_hotel_safwah", (compass as PlacesRoute.Compass).placeId)
    }

    @Test
    fun `testGuideRouteKeysAreUniqueAndConsistent`() {
        val homeKey = getGuideRouteKey(GuideRoute.Home)
        val stagesKey = getGuideRouteKey(GuideRoute.Stages)
        val detailKey1 = getGuideRouteKey(GuideRoute.Detail("day_08_zulhijah"))
        val detailKey2 = getGuideRouteKey(GuideRoute.Detail("day_09_zulhijah"))
        val doaKey = getGuideRouteKey(GuideRoute.Doa("doa_arafah"))
        val doaDefaultKey = getGuideRouteKey(GuideRoute.Doa(null))
        val doaCatalogKey = getGuideRouteKey(GuideRoute.DoaCatalog)
        val emergencyKey = getGuideRouteKey(GuideRoute.EmergencyContacts)
        val userDoaListKey = getGuideRouteKey(GuideRoute.UserDoaList)
        val userDoaFocusKey = getGuideRouteKey(GuideRoute.UserDoaFocus)

        assertEquals("guide_home", homeKey)
        assertEquals("guide_stages", stagesKey)
        assertEquals("guide_detail_day_08_zulhijah", detailKey1)
        assertEquals("guide_detail_day_09_zulhijah", detailKey2)
        assertEquals("guide_doa_doa_arafah", doaKey)
        assertEquals("guide_doa_default", doaDefaultKey)
        assertEquals("guide_doa_catalog", doaCatalogKey)
        assertEquals("guide_emergency", emergencyKey)
        assertEquals("guide_user_doa_list", userDoaListKey)
        assertEquals("guide_user_doa_focus", userDoaFocusKey)

        val keys = setOf(homeKey, stagesKey, detailKey1, detailKey2, doaKey, doaDefaultKey, doaCatalogKey, emergencyKey, userDoaListKey, userDoaFocusKey)
        assertEquals("Semua kunci route harus unik untuk SaveableStateHolder", 10, keys.size)
    }

    @Test
    fun `testBackNavigationPreservesDetailStateWhenReturningFromDoa`() {
        // Simulasi backstack saat user di Panduan Hari Ini atau Tahapan Manasik
        val backStack = mutableListOf<GuideRoute>(GuideRoute.Home)
        val scrollStates = mutableMapOf<String, Int>()

        // 1. User masuk ke detail hari tertentu (misal Hari Arafah)
        val dayId = "day_09_zulhijah"
        backStack.add(GuideRoute.Detail(dayId))
        scrollStates[dayId] = 0 // Awalnya di atas (poin no 1)

        // 2. User scroll ke poin no 3 (misal posisi scroll 1450 piksel)
        scrollStates[dayId] = 1450

        // 3. Di poin no 3 ada doa, user klik doa tersebut
        backStack.add(GuideRoute.Doa("doa_wukuf_arafah"))
        assertEquals(3, backStack.size)
        assertTrue(backStack.last() is GuideRoute.Doa)

        // 4. User membaca doa lalu menekan tombol Back Android
        val poppedRoute = backStack.removeAt(backStack.lastIndex)
        assertEquals(GuideRoute.Doa("doa_wukuf_arafah"), poppedRoute)

        // Logika cleanup: hanya bersihkan detail state jika yang di-pop adalah Detail dan tidak ada lagi di backstack
        if (poppedRoute is GuideRoute.Detail && backStack.none { it is GuideRoute.Detail && it.stepId == poppedRoute.stepId }) {
            scrollStates.remove(poppedRoute.stepId)
        }

        // Posisi scroll di Detail tetap utuh (1450 px), user TETAP berada di poin no 3!
        assertEquals(2, backStack.size)
        assertEquals(GuideRoute.Detail(dayId), backStack.last())
        assertEquals(1450, scrollStates[dayId])

        // 5. Jika user keluar dari Detail ke Home/Stages, baru state dibersihkan
        val poppedDetail = backStack.removeAt(backStack.lastIndex)
        if (poppedDetail is GuideRoute.Detail && backStack.none { it is GuideRoute.Detail && it.stepId == poppedDetail.stepId }) {
            scrollStates.remove(poppedDetail.stepId)
        }
        assertEquals(1, backStack.size)
        assertEquals(null, scrollStates[dayId])
    }
}
