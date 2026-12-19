package com.haji2027.feature.guide.emergency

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.StatusAmberWarning
import com.haji2027.core.designsystem.theme.StatusRedError
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.designsystem.theme.TypographyButton
import com.haji2027.core.designsystem.theme.TypographyElderlyBody
import com.haji2027.core.designsystem.theme.TypographyElderlyTitle
import com.haji2027.core.model.EmergencyContact

private val WhatsAppTeal = Color(0xFF0F766E)

/**
 * Layar Daftar Kontak Darurat Kloter, Maktab & Nomor Resmi Arab Saudi (Offline).
 * Memenuhi standar aksesibilitas WCAG AAA untuk jemaah lansia (teks 18-22sp+, target sentuh >= 56dp).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyContactsScreen(
    viewModel: EmergencyContactsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedbackMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSoftSky,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Nomor & Kontak Darurat",
                        style = TypographyElderlyTitle.copy(fontSize = 20.sp),
                        color = PrimaryDarkNavy
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Beranda",
                            tint = PrimaryDarkNavy
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Atur Ulang ke Bawaan",
                            tint = PrimaryDarkNavy
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryTrustBlue)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(HajjDimens.SpaceMedium),
                verticalArrangement = Arrangement.spacedBy(HajjDimens.SpaceLarge)
            ) {
                // Kartu Identitas Jemaah (untuk format WhatsApp)
                JemaahProfileBanner(
                    jemaahName = uiState.jemaahName,
                    maktabNo = uiState.maktabNo,
                    onEditClick = { viewModel.startEditingProfile() }
                )

                // Bagian 1: Nomor Darurat Resmi (Bawaan Arab Saudi & PPIH)
                SectionHeader(
                    title = "Nomor Darurat Resmi Arab Saudi & PPIH",
                    subtitle = "Layanan darurat 24 jam bebas pulsa di Arab Saudi."
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(HajjDimens.SpaceMedium)
                ) {
                    uiState.officialContacts.forEach { contact ->
                        OfficialEmergencyContactCard(
                            contact = contact,
                            onDial = { viewModel.dialNumber(context, contact.phoneNumber) }
                        )
                    }
                }

                // Bagian 2: Kontak Kloter, Maktab & Rombongan
                SectionHeader(
                    title = "Kontak Kloter, Maktab & Rombongan",
                    subtitle = "Nomor petugas kloter Anda. Dapat diisi dan disimpan secara offline."
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(HajjDimens.SpaceMedium)
                ) {
                    uiState.kloterContacts.forEach { contact ->
                        KloterContactCard(
                            contact = contact,
                            onDial = { viewModel.dialNumber(context, contact.phoneNumber) },
                            onWhatsApp = {
                                viewModel.sendWhatsAppMessage(
                                    context = context,
                                    phoneNumber = contact.phoneNumber
                                )
                            },
                            onEdit = { viewModel.startEditingContact(contact) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))
            }
        }
    }

    // Dialog Edit Kontak Kloter
    uiState.editingContact?.let { contact ->
        EditContactDialog(
            contact = contact,
            onDismiss = { viewModel.dismissEditContact() },
            onSave = { name, phone, notes ->
                viewModel.saveContactEdit(
                    id = contact.id,
                    name = name,
                    phoneNumber = phone,
                    notes = notes
                )
            }
        )
    }

    // Dialog Edit Profil Jemaah
    if (uiState.isEditingProfile) {
        EditProfileDialog(
            currentName = uiState.jemaahName,
            currentMaktab = uiState.maktabNo,
            onDismiss = { viewModel.dismissEditProfile() },
            onSave = { name, maktab ->
                viewModel.saveProfile(name = name, maktabNo = maktab)
            }
        )
    }

    // Dialog Konfirmasi Atur Ulang
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "Atur Ulang Kontak?",
                    style = TypographyElderlyTitle,
                    color = PrimaryDarkNavy
                )
            },
            text = {
                Text(
                    text = "Semua kontak darurat dan nomor kloter akan dikembalikan ke pengaturan awal aplikasi.",
                    style = TypographyElderlyBody,
                    color = MutedTextSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetToDefault()
                    },
                    modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRedError),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Ya, Atur Ulang",
                        style = TypographyButton.copy(fontSize = 18.sp),
                        color = SurfaceWhite
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Batal",
                        style = TypographyButton.copy(fontSize = 18.sp),
                        color = PrimaryDarkNavy
                    )
                }
            },
            containerColor = SurfaceWhite
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String
) {
    Column {
        Text(
            text = title,
            style = TypographyElderlyTitle.copy(fontSize = 20.sp),
            color = PrimaryDarkNavy
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = TypographyElderlyBody.copy(fontSize = 15.sp),
            color = MutedTextSlate
        )
    }
}

/**
 * Kartu Ringkasan Identitas Jemaah untuk Pesan Darurat WhatsApp
 */
@Composable
private fun JemaahProfileBanner(
    jemaahName: String,
    maktabNo: String,
    onEditClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimaryTrustBlue)
    ) {
        Column(modifier = Modifier.padding(HajjDimens.SpaceMedium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PrimaryTrustBlue,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Identitas untuk Pesan Darurat",
                        style = TypographyElderlyTitle.copy(fontSize = 17.sp),
                        color = PrimaryDarkNavy
                    )
                }

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Ubah Identitas Jemaah",
                        tint = PrimaryTrustBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Nama: ${if (jemaahName.isNotBlank()) jemaahName else "(Belum diisi)"}",
                style = TypographyElderlyBody.copy(fontWeight = FontWeight.SemiBold),
                color = PrimaryDarkNavy
            )
            Text(
                text = "Maktab: ${if (maktabNo.isNotBlank()) maktabNo else "(Belum diisi)"}",
                style = TypographyElderlyBody,
                color = MutedTextSlate
            )
        }
    }
}

/**
 * Kartu Nomor Darurat Resmi dengan Tombol Panggil Raksasa Hijau Kontras Tinggi.
 */
@Composable
private fun OfficialEmergencyContactCard(
    contact: EmergencyContact,
    onDial: () -> Unit
) {
    val icon = when {
        contact.phoneNumber == "997" -> Icons.Default.LocalHospital
        contact.phoneNumber == "999" -> Icons.Default.LocalPolice
        contact.phoneNumber == "998" -> Icons.Default.Shield
        contact.id.contains("poskes", ignoreCase = true) -> Icons.Default.MedicalServices
        else -> Icons.Default.Call
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(HajjDimens.SpaceMedium),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BackgroundSoftSky,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = PrimaryTrustBlue,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.name,
                        style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                        color = PrimaryDarkNavy
                    )
                    Text(
                        text = contact.role,
                        style = TypographyElderlyBody.copy(fontSize = 15.sp),
                        color = MutedTextSlate
                    )
                }
            }

            if (contact.notes.isNotBlank()) {
                Text(
                    text = contact.notes,
                    style = TypographyElderlyBody.copy(fontSize = 14.sp),
                    color = MutedTextSlate
                )
            }

            // Tombol Panggil Raksasa Hijau Kontras Tinggi (WCAG AAA)
            Button(
                onClick = onDial,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentHajjGreen,
                    contentColor = SurfaceWhite
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Panggil ${contact.phoneNumber}",
                    style = TypographyButton.copy(fontSize = 18.sp)
                )
            }
        }
    }
}

/**
 * Kartu Kontak Kloter & Rombongan (Dapat Diedit & Memiliki Tombol WhatsApp).
 */
@Composable
private fun KloterContactCard(
    contact: EmergencyContact,
    onDial: () -> Unit,
    onWhatsApp: () -> Unit,
    onEdit: () -> Unit
) {
    val isFilled = contact.phoneNumber.isNotBlank()
    val icon = when {
        contact.id.contains("tkhi", ignoreCase = true) -> Icons.Default.MedicalServices
        contact.id.contains("maktab", ignoreCase = true) -> Icons.Default.Apartment
        else -> Icons.Default.Person
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(HajjDimens.SpaceMedium),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BackgroundSoftSky,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = PrimaryTrustBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = contact.role,
                            style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                            color = PrimaryDarkNavy
                        )
                        if (contact.name.isNotBlank() && contact.name != contact.role) {
                            Text(
                                text = contact.name,
                                style = TypographyElderlyBody.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = PrimaryTrustBlue
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Ubah Nomor ${contact.role}",
                        tint = PrimaryTrustBlue
                    )
                }
            }

            if (isFilled) {
                Text(
                    text = "Nomor: ${contact.phoneNumber}",
                    style = TypographyElderlyBody.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PrimaryDarkNavy
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = StatusAmberWarning,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Nomor belum diisi",
                        style = TypographyElderlyBody.copy(fontSize = 15.sp),
                        color = StatusAmberWarning
                    )
                }
            }

            if (contact.notes.isNotBlank()) {
                Text(
                    text = contact.notes,
                    style = TypographyElderlyBody.copy(fontSize = 14.sp),
                    color = MutedTextSlate
                )
            }

            if (isFilled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HajjDimens.TouchTargetGap)
                ) {
                    // Tombol Telepon Biasa
                    Button(
                        onClick = onDial,
                        modifier = Modifier
                            .weight(1f)
                            .height(HajjDimens.MinTouchTargetSize),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentHajjGreen,
                            contentColor = SurfaceWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Telepon",
                            style = TypographyButton.copy(fontSize = 16.sp)
                        )
                    }

                    // Tombol WhatsApp Cepat
                    Button(
                        onClick = onWhatsApp,
                        modifier = Modifier
                            .weight(1f)
                            .height(HajjDimens.MinTouchTargetSize),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppTeal,
                            contentColor = SurfaceWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "WhatsApp",
                            style = TypographyButton.copy(fontSize = 16.sp)
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HajjDimens.MinTouchTargetSize),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = PrimaryTrustBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Isi Nomor Kontak",
                        style = TypographyButton.copy(fontSize = 16.sp),
                        color = PrimaryTrustBlue
                    )
                }
            }
        }
    }
}

/**
 * Dialog Pengisian / Pengubahan Kontak Kloter
 */
@Composable
private fun EditContactDialog(
    contact: EmergencyContact,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, notes: String) -> Unit
) {
    var name by remember(contact) { mutableStateOf(contact.name) }
    var phone by remember(contact) { mutableStateOf(contact.phoneNumber) }
    var notes by remember(contact) { mutableStateOf(contact.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ubah Kontak: ${contact.role}",
                style = TypographyElderlyTitle.copy(fontSize = 19.sp),
                color = PrimaryDarkNavy
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kontak / Petugas") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = emergencyTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor Telepon / WhatsApp") },
                    placeholder = { Text("Contoh: +62812... atau 05...") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    colors = emergencyTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (Opsional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = emergencyTextFieldColors(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, notes) },
                modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue)
            ) {
                Text(
                    text = "Simpan",
                    style = TypographyButton.copy(fontSize = 18.sp),
                    color = SurfaceWhite
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Batal",
                    style = TypographyButton.copy(fontSize = 18.sp),
                    color = PrimaryDarkNavy
                )
            }
        },
        containerColor = SurfaceWhite
    )
}

/**
 * Dialog Pengisian Identitas Jemaah untuk Pesan Darurat WhatsApp
 */
@Composable
private fun EditProfileDialog(
    currentName: String,
    currentMaktab: String,
    onDismiss: () -> Unit,
    onSave: (name: String, maktab: String) -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    var maktab by remember(currentMaktab) { mutableStateOf(currentMaktab) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Identitas Jemaah",
                style = TypographyElderlyTitle.copy(fontSize = 19.sp),
                color = PrimaryDarkNavy
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Data ini dicantumkan secara otomatis pada format pesan darurat WhatsApp.",
                    style = TypographyElderlyBody.copy(fontSize = 14.sp),
                    color = MutedTextSlate
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Lengkap Jemaah") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = emergencyTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = maktab,
                    onValueChange = { maktab = it },
                    label = { Text("Nomor Maktab / Sektor") },
                    placeholder = { Text("Contoh: Maktab 42 / Sektor 3 Makkah") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = emergencyTextFieldColors(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, maktab) },
                modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue)
            ) {
                Text(
                    text = "Simpan",
                    style = TypographyButton.copy(fontSize = 18.sp),
                    color = SurfaceWhite
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Batal",
                    style = TypographyButton.copy(fontSize = 18.sp),
                    color = PrimaryDarkNavy
                )
            }
        },
        containerColor = SurfaceWhite
    )
}

@Composable
private fun emergencyTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PrimaryDarkNavy,
    unfocusedTextColor = PrimaryDarkNavy,
    cursorColor = PrimaryTrustBlue,
    focusedBorderColor = PrimaryTrustBlue,
    unfocusedBorderColor = BorderSubtle,
    focusedLabelColor = PrimaryTrustBlue,
    unfocusedLabelColor = MutedTextSlate,
    focusedPlaceholderColor = MutedTextSlate,
    unfocusedPlaceholderColor = MutedTextSlate
)
