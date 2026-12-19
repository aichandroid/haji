package com.haji2027.app.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.haji2027.app.di.AppContainer
import com.haji2027.core.network.auth.AuthState
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.feature.guide.detail.GuideDetailScreen
import com.haji2027.feature.guide.detail.GuideDetailViewModel
import com.haji2027.feature.guide.doa.DoaCatalogScreen
import com.haji2027.feature.guide.doa.DoaCatalogViewModel
import com.haji2027.feature.guide.doa.DoaReadingViewModel
import com.haji2027.feature.guide.doa.DoaScreen
import com.haji2027.feature.guide.emergency.EmergencyContactsScreen
import com.haji2027.feature.guide.emergency.EmergencyContactsViewModel
import com.haji2027.feature.guide.home.HomeScreen
import com.haji2027.feature.guide.home.HomeViewModel
import com.haji2027.feature.guide.stages.StagesScreen
import com.haji2027.feature.places.ui.compass.CompassScreen
import com.haji2027.feature.places.ui.compass.CompassViewModel
import com.haji2027.feature.places.ui.list.PlacesListScreen
import com.haji2027.feature.places.ui.list.PlacesListViewModel
import com.haji2027.feature.settings.purge.PurgeViewModel
import com.haji2027.feature.settings.ui.OtaViewModel
import com.haji2027.feature.settings.ui.SettingsScreen
import com.haji2027.feature.tracking.domain.AndroidReverseGeocoder
import com.haji2027.feature.tracking.storage.TrackedFamilyStorage
import com.haji2027.feature.tracking.ui.TrackingViewModel
import com.haji2027.feature.tracking.ui.main.TrackingMainScreen
import java.io.File

/**
 * Layar utama (App Shell) yang mengintegrasikan seluruh fitur aplikasi dengan
 * Bilah Navigasi Bawah Ramah Lansia (WCAG AAA, target sentuh >= 56dp).
 */
@Composable
fun RootScreen(
    container: AppContainer,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    suspend fun startLocationTrackingSuspend() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            val authResult = container.authManager.ensureAuthenticated()
            val uid = authResult.getOrNull()?.uid ?: container.authManager.getCurrentUserId()
            if (!uid.isNullOrBlank()) {
                com.haji2027.feature.tracking.service.LocationTrackingService.updateActiveUserId(uid)
                container.syncManager.startListeningToTrackingService()
                container.trackingController.startTracking(context, uid)
            }
        }
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            startLocationTrackingSuspend()
        }
    }

    var currentTab by remember { mutableStateOf(AppTab.GUIDE) }
    val guideBackStack = remember { mutableStateListOf<GuideRoute>(GuideRoute.Home) }
    var placesRoute by remember { mutableStateOf<PlacesRoute>(PlacesRoute.List) }

    val guideSaveableStateHolder = rememberSaveableStateHolder()
    val detailViewModels = remember { mutableMapOf<String, GuideDetailViewModel>() }
    val detailScrollStates = remember { mutableMapOf<String, ScrollState>() }
    val stagesScrollState = remember { ScrollState(initial = 0) }
    val homeScrollState = remember { ScrollState(initial = 0) }

    fun navigateBackGuide() {
        if (guideBackStack.size > 1) {
            val removed = guideBackStack.removeAt(guideBackStack.lastIndex)
            val removedKey = getGuideRouteKey(removed)
            guideSaveableStateHolder.removeState(removedKey)
            if (removed is GuideRoute.Detail && guideBackStack.none { it is GuideRoute.Detail && it.stepId == removed.stepId }) {
                detailScrollStates.remove(removed.stepId)
                detailViewModels.remove(removed.stepId)
            }
        } else {
            activity?.moveTaskToBack(true)
        }
    }

    // Intersepsi tombol/gesture navigasi Back Android untuk UX hirarkis dan minimize di Beranda
    BackHandler {
        when (currentTab) {
            AppTab.GUIDE -> {
                navigateBackGuide()
            }
            AppTab.PLACES -> {
                when (placesRoute) {
                    is PlacesRoute.Compass -> placesRoute = PlacesRoute.List
                    is PlacesRoute.List -> currentTab = AppTab.GUIDE
                }
            }
            AppTab.TRACKING -> {
                currentTab = AppTab.GUIDE
            }
            AppTab.SETTINGS -> {
                currentTab = AppTab.GUIDE
            }
        }
    }

    // Inisialisasi ViewModels secara terisolasi (Lazy) agar kesalahan satu modul tidak merusak beranda
    val homeViewModel = remember {
        com.haji2027.app.logging.AppLogger.i("RootScreen", "Membuat HomeViewModel")
        HomeViewModel(
            guideRepository = container.guideRepository,
            checklistRepository = container.checklistRepository,
            calendarEngine = container.hijriCalendarEngine
        )
    }

    val userWukufPrayerViewModel = remember {
        com.haji2027.app.logging.AppLogger.i("RootScreen", "Membuat UserWukufPrayerViewModel")
        com.haji2027.feature.guide.doa.user.UserWukufPrayerViewModel(
            repository = container.userWukufPrayerRepository
        )
    }

    val trackingViewModel = remember {
        com.haji2027.app.logging.AppLogger.i("RootScreen", "Membuat TrackingViewModel")
        TrackingViewModel(
            apiClient = container.trackingApiClient,
            authManager = container.authManager,
            trackingController = container.trackingController,
            syncManager = container.syncManager,
            reverseGeocoder = AndroidReverseGeocoder(context),
            storage = TrackedFamilyStorage(context)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSoftSky,
        bottomBar = {
            ElderlyBottomNavigationBar(
                currentTab = currentTab,
                onTabSelected = { tab ->
                    currentTab = tab
                    // Reset internal routes when tab switches
                    if (tab == AppTab.GUIDE) {
                        guideBackStack.clear()
                        guideBackStack.add(GuideRoute.Home)
                        detailViewModels.clear()
                        detailScrollStates.clear()
                    }
                    if (tab == AppTab.PLACES) placesRoute = PlacesRoute.List
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentTab) {
                AppTab.GUIDE -> {
                    val currentGuideRoute = guideBackStack.lastOrNull() ?: GuideRoute.Home
                    val currentRouteKey = getGuideRouteKey(currentGuideRoute)
                    guideSaveableStateHolder.SaveableStateProvider(currentRouteKey) {
                        when (currentGuideRoute) {
                            is GuideRoute.Home -> {
                                HomeScreen(
                                    viewModel = homeViewModel,
                                    scrollState = homeScrollState,
                                    onNavigateToGuide = { stepId ->
                                        guideBackStack.add(GuideRoute.Detail(stepId))
                                    },
                                    onNavigateToStages = {
                                        guideBackStack.add(GuideRoute.Stages)
                                    },
                                    onNavigateToDoaCatalog = {
                                        guideBackStack.add(GuideRoute.DoaCatalog)
                                    },
                                    onNavigateToUserDoaList = {
                                        guideBackStack.add(GuideRoute.UserDoaList)
                                    },
                                    onNavigateToPlaces = {
                                        currentTab = AppTab.PLACES
                                        placesRoute = PlacesRoute.List
                                    },
                                    onNavigateToTracking = {
                                        currentTab = AppTab.TRACKING
                                    },
                                    onNavigateToSettings = {
                                        currentTab = AppTab.SETTINGS
                                    },
                                    onNavigateToEmergency = {
                                        guideBackStack.add(GuideRoute.EmergencyContacts)
                                    },
                                    onExitApp = {
                                        try {
                                            com.haji2027.feature.tracking.service.LocationTrackingService.stop(context)
                                        } catch (_: Throwable) {}
                                        activity?.finishAffinity()
                                    }
                                )
                            }

                            is GuideRoute.Stages -> {
                                val homeUiState by homeViewModel.uiState.collectAsState()
                                StagesScreen(
                                    allDays = homeUiState.allDays,
                                    currentActiveDayId = homeUiState.activeDay?.dayId,
                                    completedStepIds = homeUiState.completedStepIds,
                                    scrollState = stagesScrollState,
                                    onSelectDay = { dayId ->
                                        guideBackStack.add(GuideRoute.Detail(dayId))
                                    },
                                    onNavigateBack = { navigateBackGuide() }
                                )
                            }

                            is GuideRoute.Detail -> {
                                val detailViewModel = detailViewModels.getOrPut(currentGuideRoute.stepId) {
                                    GuideDetailViewModel(
                                        dayId = currentGuideRoute.stepId,
                                        guideRepository = container.guideRepository,
                                        checklistRepository = container.checklistRepository
                                    )
                                }
                                val scrollState = detailScrollStates.getOrPut(currentGuideRoute.stepId) {
                                    ScrollState(initial = 0)
                                }
                                GuideDetailScreen(
                                    viewModel = detailViewModel,
                                    scrollState = scrollState,
                                    onNavigateBack = { navigateBackGuide() },
                                    onNavigateToDoa = { doaId ->
                                        guideBackStack.add(GuideRoute.Doa(doaId))
                                    },
                                    onNavigateToUserDoaList = {
                                        guideBackStack.add(GuideRoute.UserDoaList)
                                    }
                                )
                            }

                            is GuideRoute.Doa -> {
                                val readingId = currentGuideRoute.doaId ?: "doa_arafah_wukuf"
                                val doaViewModel = remember(readingId) {
                                    DoaReadingViewModel(
                                        readingId = readingId,
                                        guideRepository = container.guideRepository
                                    )
                                }
                                DoaScreen(
                                    viewModel = doaViewModel,
                                    onNavigateBack = { navigateBackGuide() }
                                )
                            }

                            is GuideRoute.DoaCatalog -> {
                                val doaCatalogViewModel = remember {
                                    DoaCatalogViewModel(
                                        repository = container.doaCatalogRepository
                                    )
                                }
                                DoaCatalogScreen(
                                    viewModel = doaCatalogViewModel,
                                    onNavigateBack = { navigateBackGuide() }
                                )
                            }

                            is GuideRoute.EmergencyContacts -> {
                                val emergencyViewModel = remember {
                                    EmergencyContactsViewModel(
                                        repository = container.emergencyContactsRepository
                                    )
                                }
                                EmergencyContactsScreen(
                                    viewModel = emergencyViewModel,
                                    onNavigateBack = { navigateBackGuide() }
                                )
                            }

                            is GuideRoute.UserDoaList -> {
                                com.haji2027.feature.guide.doa.user.UserDoaListScreen(
                                    viewModel = userWukufPrayerViewModel,
                                    onNavigateBack = { navigateBackGuide() },
                                    onNavigateToFocus = {
                                        userWukufPrayerViewModel.resetLoopCount()
                                        guideBackStack.add(GuideRoute.UserDoaFocus)
                                    }
                                )
                            }

                            is GuideRoute.UserDoaFocus -> {
                                com.haji2027.feature.guide.doa.user.UserDoaFocusScreen(
                                    viewModel = userWukufPrayerViewModel,
                                    onNavigateBack = { navigateBackGuide() }
                                )
                            }
                        }
                    }
                }

                AppTab.PLACES -> {
                    val placesListViewModel = remember {
                        com.haji2027.app.logging.AppLogger.i("RootScreen", "Membuat PlacesListViewModel")
                        PlacesListViewModel(
                            placesRepository = container.placesRepository,
                            averagingEngine = container.gpsAveragingEngine,
                            locationProvider = container.locationSampleProvider
                        )
                    }

                    when (val route = placesRoute) {
                        is PlacesRoute.List -> {
                            PlacesListScreen(
                                viewModel = placesListViewModel,
                                onNavigateToCompass = { placeId ->
                                    placesRoute = PlacesRoute.Compass(placeId)
                                },
                                onBackClick = { currentTab = AppTab.GUIDE }
                            )
                        }

                        is PlacesRoute.Compass -> {
                            val compassViewModel = remember(route.placeId) {
                                CompassViewModel(
                                    targetPlaceId = route.placeId,
                                    placesRepository = container.placesRepository,
                                    navigationEngine = container.compassNavigationEngine,
                                    locationProvider = container.locationSampleProvider,
                                    sensorProvider = container.orientationSensorProvider
                                )
                            }
                            CompassScreen(
                                viewModel = compassViewModel,
                                onBackClick = { placesRoute = PlacesRoute.List }
                            )
                        }
                    }
                }

                AppTab.TRACKING -> {
                    TrackingMainScreen(viewModel = trackingViewModel)
                }

                AppTab.SETTINGS -> {
                    val otaViewModel = remember {
                        com.haji2027.app.logging.AppLogger.i("RootScreen", "Membuat OtaViewModel")
                        OtaViewModel(
                            otaEngine = container.otaEngine,
                            dualLayerManager = container.dualLayerContentManager,
                            contentDir = File(context.filesDir, "content")
                        )
                    }
                    val purgeViewModel = remember {
                        com.haji2027.app.logging.AppLogger.i("RootScreen", "Membuat PurgeViewModel")
                        PurgeViewModel(dataPurgeManager = container.dataPurgeManager)
                    }
                    SettingsScreen(
                        viewModel = otaViewModel,
                        purgeViewModel = purgeViewModel,
                        onNavigateToEmergency = {
                            currentTab = AppTab.GUIDE
                            guideBackStack.clear()
                            guideBackStack.add(GuideRoute.Home)
                            guideBackStack.add(GuideRoute.EmergencyContacts)
                            detailViewModels.clear()
                            detailScrollStates.clear()
                        }
                    )
                }
            }
        }
    }
}

/**
 * Bilah navigasi bawah khusus lansia dengan target sentuh >= 56dp
 * dan pembedaan warna kontras tinggi (WCAG AAA).
 */
@Composable
private fun ElderlyBottomNavigationBar(
    currentTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp),
        color = SurfaceWhite
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = BorderSubtle
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val isSelected = currentTab == tab
                    val tabColor = if (isSelected) PrimaryDarkNavy else MutedTextSlate

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(HajjDimens.MinTouchTargetSize)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) PrimaryTrustBlue.copy(alpha = 0.12f)
                                else SurfaceWhite
                            )
                            .clickable { onTabSelected(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.contentDescription,
                                tint = tabColor,
                                modifier = Modifier.size(26.dp)
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = tab.title,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tabColor
                            )
                        }
                    }
                }
            }
        }
    }
}
