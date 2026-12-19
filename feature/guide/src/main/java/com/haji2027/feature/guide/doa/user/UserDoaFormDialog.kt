package com.haji2027.feature.guide.doa.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.model.UserWukufPrayer

/**
 * Dialog input untuk menambah atau mengubah doa wukuf jemaah.
 */
@Composable
fun UserDoaFormDialog(
    initialPrayer: UserWukufPrayer? = null,
    onDismiss: () -> Unit,
    onConfirm: (title: String, content: String) -> Unit
) {
    var title by remember { mutableStateOf(initialPrayer?.title ?: "") }
    var content by remember { mutableStateOf(initialPrayer?.content ?: "") }
    val isEdit = initialPrayer != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Edit Doa Wukuf" else "Tambah Doa Wukuf",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryDarkNavy
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Doa (Opsional)") },
                    placeholder = { Text("Contoh: Doa untuk Orang Tua") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PrimaryDarkNavy,
                        unfocusedTextColor = PrimaryDarkNavy
                    )
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Isi Doa (Wajib)") },
                    placeholder = { Text("Ketik atau tempel (copy-paste) doa di sini...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PrimaryDarkNavy,
                        unfocusedTextColor = PrimaryDarkNavy
                    )
                )

                Text(
                    text = "* Isi doa dapat berupa teks Arab, tulisan Latin, atau bahasa Indonesia.",
                    fontSize = 12.sp,
                    color = MutedTextSlate
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (content.isNotBlank()) {
                        onConfirm(title.trim(), content.trim())
                    }
                },
                enabled = content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Simpan",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Batal",
                    fontSize = 15.sp,
                    color = MutedTextSlate
                )
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
    )
}
