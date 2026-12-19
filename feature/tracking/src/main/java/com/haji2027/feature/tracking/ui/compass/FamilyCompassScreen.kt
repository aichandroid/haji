package com.haji2027.feature.tracking.ui.compass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.CompassAccuracyGood
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.designsystem.theme.TypographyButton
import com.haji2027.core.designsystem.theme.TypographyElderlyBody
import com.haji2027.core.designsystem.theme.TypographyElderlyTitle
import com.haji2027.core.model.UserLocation
import com.haji2027.feature.tracking.ui.TrackedPersonItem
import com.haji2027.feature.tracking.ui.util.GoogleMapsNavigationHelper

/**
 * Layar navigasi kompas dan radar spasial keluarga (Family Compass).
 * Menggunakan tata letak layar terbagi:
 * - Zona Atas: Kartu informasi target, jarum panah berputar, jarak besar, dan indikator GPS.
 * - Zona Bawah: Kanvas radar spasial konsentris dan tombol aksi Google Maps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyCompassScreen(
    target: TrackedPersonItem,
    currentLocation: UserLocation? = null,
    headingAzimuth: Float? = null,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var sensorHeading by remember { mutableFloatStateOf(0f) }

    // Memantau orientasi heading perangkat secara reaktif melalui Sensor Hardware
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magneticSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        var lastGravity = FloatArray(3)
        var lastGeomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val orientationValues = FloatArray(3)
                    SensorManager.getOrientation(rotationMatrix, orientationValues)
                    val azimuthDegrees = Math.toDegrees(orientationValues[0].toDouble()).toFloat()
                    sensorHeading = SpatialMath.normalizeDegrees(azimuthDegrees)
                } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    System.arraycopy(event.values, 0, lastGravity, 0, event.values.size)
                    hasGravity = true
                } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    System.arraycopy(event.values, 0, lastGeomagnetic, 0, event.values.size)
                    hasGeomagnetic = true
                }

                if (rotationSensor == null && hasGravity && hasGeomagnetic) {
                    val r = FloatArray(9)
                    val i = FloatArray(9)
                    if (SensorManager.getRotationMatrix(r, i, lastGravity, lastGeomagnetic)) {
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(r, orientation)
                        val azimuthDegrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        sensorHeading = SpatialMath.normalizeDegrees(azimuthDegrees)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            gravitySensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magneticSensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val currentHeading = headingAzimuth ?: sensorHeading

    // Perhitungan jarak garis lurus dan bantalan sudut arah ke target
    val (distanceMeters, targetBearing) = remember(currentLocation, target) {
        if (currentLocation != null && currentLocation.latitude != 0.0 && currentLocation.longitude != 0.0) {
            val dist = SpatialMath.calculateDistanceMeters(
                currentLocation.latitude,
                currentLocation.longitude,
                target.latitude,
                target.longitude
            )
            val bearing = SpatialMath.calculateTargetBearing(
                currentLocation.latitude,
                currentLocation.longitude,
                target.latitude,
                target.longitude
            )
            dist to bearing
        } else {
            (target.distanceMeters ?: 0f) to 0f
        }
    }

    val relativeAngle = SpatialMath.calculateRelativeAngle(targetBearing, currentHeading)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Navigasi Keluarga: ${target.name}",
                        style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                        color = PrimaryDarkNavy,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Daftar Keluarga",
                            tint = PrimaryDarkNavy
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        containerColor = BackgroundSoftSky,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HajjDimens.SpaceMedium, vertical = HajjDimens.SpaceSmall),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ==================== ZONA ATAS: KOMPAS & INFO UTAMA ====================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HajjDimens.SpaceMedium),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Kartu: Nama & Hubungan Keluarga
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = target.name,
                                style = TypographyElderlyTitle.copy(fontSize = 20.sp),
                                color = PrimaryDarkNavy,
                                maxLines = 1
                            )
                            if (target.locationName != null) {
                                Text(
                                    text = target.locationName,
                                    style = TypographyElderlyBody.copy(fontSize = 13.sp),
                                    color = MutedTextSlate,
                                    maxLines = 1
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryTrustBlue.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = target.relationship.ifBlank { "Keluarga" },
                                style = TypographyElderlyBody.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = PrimaryTrustBlue
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Jarum Kompas Spasial Putar
                    RotatingFamilyCompassArrow(
                        targetRelativeAngle = relativeAngle,
                        size = 180.dp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Jarak Garis Lurus Ukuran Besar Ramah Lansia
                    Text(
                        text = SpatialMath.formatDistance(distanceMeters),
                        style = TypographyElderlyTitle.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PrimaryDarkNavy
                    )
                    Text(
                        text = "Jarak Garis Lurus",
                        style = TypographyElderlyBody.copy(fontSize = 13.sp),
                        color = MutedTextSlate
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Indikator Akurasi GPS & Stempel Waktu Pembaruan
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BackgroundSoftSky)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = CompassAccuracyGood,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Akurasi: ±${target.accuracyMeters.toInt()}m",
                            style = TypographyElderlyBody.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = PrimaryDarkNavy
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MutedTextSlate,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatRelativeTime(target.lastUpdatedEpochMs),
                            style = TypographyElderlyBody.copy(fontSize = 12.sp),
                            color = MutedTextSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

            // ==================== ZONA BAWAH: RADAR SPASIAL & AKSI ====================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HajjDimens.SpaceMedium),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Radar Posisi Spasial (Maksimal 500m)",
                        style = TypographyElderlyTitle.copy(fontSize = 15.sp),
                        color = PrimaryDarkNavy,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SpatialRadarCanvas(
                        relativeAngle = relativeAngle,
                        distanceMeters = distanceMeters,
                        targetName = target.name,
                        size = 220.dp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Tombol Aksi Satu Sentuhan Google Maps
                    Button(
                        onClick = {
                            GoogleMapsNavigationHelper.openWalkingNavigation(
                                context = context,
                                latitude = target.latitude,
                                longitude = target.longitude,
                                personName = target.name
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HajjDimens.MinTouchTargetSize),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentHajjGreen,
                            contentColor = SurfaceWhite
                        ),
                        shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Buka Rute di Google Maps",
                            style = TypographyButton
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))
        }
    }
}

private fun formatRelativeTime(epochMs: Long): String {
    val now = System.currentTimeMillis()
    val diffSeconds = ((now - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSeconds < 5 -> "Baru saja"
        diffSeconds < 60 -> "$diffSeconds dtk lalu"
        diffSeconds < 3600 -> "${diffSeconds / 60} mnt lalu"
        else -> "${diffSeconds / 3600} jam lalu"
    }
}
