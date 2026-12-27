# Panduan Unggah Update Google Play Console — Panduan Haji 2027 1.1.0

**Tanggal persiapan:** 26 Desember 2026  
**Aplikasi:** Panduan Haji 2027 (`com.petunjukhaji.app`)  
**Versi:** `1.1.0`  
**Version code:** `2` (naik dari `1.0.0 (1)`)  
**Berkas unggah:** `distribution/play/panduan-haji-2027-v1.1.0-code2.aab`  
**SHA-256 AAB:** `b847e6fd9d4b269474f6a3fa3dedaa3745e550fa2d50c16170e9dd23de54941f`  
**Ukuran AAB:** `15.081.234` byte  
**Sertifikat upload (SHA-256):** `29:1E:EE:41:37:A5:90:B9:CB:F1:9B:AF:B7:91:8E:FF:F6:D3:A1:F5:B2:2E:25:4A:EA:92:4F:97:9C:D8:EC:1F`

AAB sudah ditandatangani dengan `app/release.keystore` (alias `haji2027`), sertifikat yang sama dengan rilis `1.0.0`. Jangan unggah APK ke Play Console; gunakan berkas `.aab` di atas.

---

## 1. Release Notes (siap tempel di Play Console)

Batas Play Console: 500 karakter.

```text
Pembaruan 1.1.0:
• Audio bacaan 27 doa kini tersedia offline — bisa diputar dari katalog maupun layar doa tanpa kuota.
• Lacak Keluarga lebih hemat kuota: pembaruan lokasi diagregasi setiap 5 menit dan posisi keluarga dimuat sesuai permintaan.
• Peningkatan stabilitas aplikasi dan pembaruan konten manasik.
```

Nama rilis yang disarankan: `1.1.0 (2)` atau `Pembaruan Audio Doa Offline & Hemat Kuota`.

---

## 2. Langkah Upload di Play Console

1. Buka Play Console → aplikasi **Panduan Haji 2027** → **Production** (atau **Testing → Internal testing** bila ingin uji dulu).
2. Pilih **Create new release** / **New release**.
3. Unggah `distribution/play/panduan-haji-2027-v1.1.0-code2.aab`.
4. Pastikan Play Console membaca **versionCode 2** dan **versionName 1.1.0**.
5. Tempel **Release notes** dari bagian 1.
6. Periksa bagian **App bundle explorer** / peringatan pre-launch; tidak ada izin baru pada pembaruan ini.
7. Pastikan formulir **App content** sudah lengkap sebelum rollout:
   - **Data Safety** sesuai `docs/PLAY_CONSOLE_DECLARATIONS.md` bagian 1 (tidak berubah).
   - **Foreground Service (`location`)** sesuai bagian 3, termasuk 1 video demo YouTube **Unlisted** yang menampilkan dialog Pengungkapan Akses Lokasi, izin lokasi, notifikasi persisten, dan tombol Hentikan/Cabut Izin.
   - **App access / Review Notes** sesuai bagian 4.
   - **Content Rating (IARC)** dan target audiens 18+ sesuai bagian 2.
8. Simpan, tinjau ringkasan rilis, lalu **Start rollout to Production** (atau kirim ke Internal testing dulu).
9. Setelah disetujui, perbarui teks listing bila perlu dengan `docs/PLAY_STORE_DESCRIPTION.md`.

---

## 3. Yang Berubah di 1.1.0

- Audio bacaan 27 doa dibundel di APK/AAB (`assets/audio/doa/*.mp3`, total ±3 MB) dan dapat diputar offline dari katalog doa maupun layar baca doa.
- Fitur Lacak Keluarga lebih hemat kuota Firestore: upload lokasi diagregasi 5 menit sekali, permintaan posisi on-demand, dan pembacaan batch `getFamilyPositions`.
- Tidak ada izin Android baru; `RECORD_AUDIO` tetap tidak ada. Audio hanya diputar lokal dengan `MediaPlayer`, tanpa internet dan tanpa mikrofon.
- Tidak ada perubahan pada Data Safety: data yang dikumpulkan tetap sama (lokasi presisi/perkiraan, nama panggilan, ID pengguna anonim, diagnostik ML Kit).

---

## 4. Prasyarat Backend & Operasional (Wajib Sebelum Rollout)

1. **Deploy Cloud Functions terbaru** ke proyek Firebase `haji-c19a0` agar endpoint `getFamilyPositions` dan guard agregasi `syncLocations` aktif:
   ```bash
   npm --prefix backend/functions run build
   npx firebase-tools deploy --only functions --project haji-c19a0
   ```
   Tanpa langkah ini, aplikasi 1.1.0 masih dapat memakai fallback `getTrackedLocation`, tetapi optimasi batch posisi keluarga tidak berjalan.
2. **Sinkronkan Kebijakan Privasi** yang sudah diperbarui (`docs/PRIVACY_POLICY.md`, tanggal 26 Desember 2026) ke URL publik `https://hadis.aismu.my.id/privacy-policy`.
3. **Uji di perangkat build rilis 1.1.0**:
   - Mode pesawat: putar audio doa dari katalog dan layar baca untuk beberapa doa.
   - Lacak Keluarga: pairing QR 2 perangkat, minta lokasi manual, cabut izin, dan hentikan layanan dari notifikasi.
   - Pengaturan → **Hapus Seluruh Data Saya** (konfirmasi 2 langkah) berhasil menghapus data lokal dan server.
   - Pastikan screenshot Play Store lama masih cocok; opsional perbarui screenshot katalog doa agar tombol audio terlihat di `store_assets/screenshots/`.

---

## 5. Verifikasi Artefak

```bash
sha256sum -c distribution/play/panduan-haji-2027-v1.1.0-code2.aab.sha256
jarsigner -verify distribution/play/panduan-haji-2027-v1.1.0-code2.aab
```

Hasil yang diharapkan:
- Checksum cocok dengan SHA-256 di atas.
- `jarsigner` mencetak `jar verified.` dengan sertifikat SHA-256 yang sama.
- Di dalam AAB terdapat 27 berkas `base/assets/audio/doa/*.mp3`.
- Manifest AAB berisi `versionCode=2` dan `versionName=1.1.0`.

Catatan: `app/release.keystore` dan kata sandinya tidak boleh di-commit. File tersebut sudah diabaikan oleh `.gitignore` (`*.keystore`, `*.jks`).
