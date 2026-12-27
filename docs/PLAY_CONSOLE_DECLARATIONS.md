# Panduan Pengisian Formulir Google Play Console - Panduan Haji 2027

**Aplikasi:** Panduan Haji 2027 (`com.petunjukhaji.app`)  
**Pengembang:** aismu  
**Email Dukungan:** aismu.developer@gmail.com  
**Alamat Pengembang:** Jl. Dr. Susilo no. 60 Bandar Lampung  
**URL Kebijakan Privasi (Aktif):** https://hadis.aismu.my.id/privacy-policy  
**Pembaruan Dokumen:** 26 Desember 2026

Dokumen ini berisi panduan siap salin untuk mengisi formulir **Data Safety**, **Content Rating (IARC)**, **Deklarasi Foreground Service (`location`)**, dan **App Access / Review Notes** di Google Play Console sesuai perilaku aktual aplikasi pada kode sumber.

---

## 1. Data Safety (Keamanan Data)

### 1.1 Ringkasan Formulir Utama

| Pertanyaan di Play Console | Jawaban yang Dipilih | Dasar Teknis di Kode |
| :--- | :--- | :--- |
| Apakah aplikasi mengumpulkan atau membagikan data pengguna yang diperlukan? | **Ya** | Fitur Lacak Keluarga mengunggah koordinat GPS, UID anonim, dan label hubungan ke Firebase; ML Kit Barcode Scanning mengirim diagnostik internal SDK. |
| Apakah semua data pengguna yang dikumpulkan dienkripsi saat dikirim (in transit)? | **Ya** | `android:usesCleartextTraffic="false"` dan `network_security_config.xml` menolak semua trafik HTTP non-TLS. |
| Metode pembuatan akun apa yang didukung aplikasi? | **Aplikasi tidak mengizinkan pengguna membuat akun** | Aplikasi memakai Firebase Anonymous Authentication (`UID` sesi acak perangkat) tanpa registrasi email, nomor telepon, atau kata sandi. |
| Apakah Anda menyediakan cara agar pengguna dapat meminta penghapusan data? | **Ya** | Tersedia langsung di dalam aplikasi (**Pengaturan -> Hapus Seluruh Data Saya**) serta permintaan manual ke `aismu.developer@gmail.com` pada Kebijakan Privasi (`https://hadis.aismu.my.id/privacy-policy`). |
| Apakah aplikasi sudah menjalani audit keamanan independen (MASA)? | **Tidak** | Tidak dilakukan audit MASA eksternal (opsional untuk kategori aplikasi ini). |
| Apakah aplikasi berpartisipasi dalam program Kebijakan Keluarga (Families Policy)? | **Tidak** | Target audiens ditetapkan **18 tahun ke atas**. |

### 1.2 Matriks Tipe Data yang Dideklarasikan

Pilih kategori dan atribut berikut pada bagian **Tipe Data (Data Types)** di Play Console:

| Kategori & Tipe Data | Dikumpulkan | Dibagikan ke Pihak Ketiga | Pemrosesan Opsional / Diwajibkan | Ephemeral | Tujuan Penggunaan | Penjelasan Teknis |
| :--- | :---: | :---: | :--- | :---: | :--- | :--- |
| **Lokasi -> Lokasi presisi (Precise location)** | **Ya** | **Tidak** | **Opsional** (pengguna dapat memilih untuk mengaktifkan atau menonaktifkan pengumpulan) | **Tidak** | Fungsi aplikasi (`App functionality`) | Diambil melalui `FusedLocationProviderClient` dan `LocationTrackingService` (`ACCESS_FINE_LOCATION`) dan disimpan sementara di Cloud Firestore hanya saat fitur Lacak Keluarga diaktifkan. Penanda **Tempat Saya** hanya tersimpan di Room lokal. |
| **Lokasi -> Lokasi perkiraan (Approximate location)** | **Ya** | **Tidak** | **Opsional** | **Tidak** | Fungsi aplikasi (`App functionality`) | Fallback `ACCESS_COARSE_LOCATION` saat sinyal GPS presisi belum tersedia ketika fitur Lacak Keluarga aktif. |
| **Info pribadi -> Nama (Name)** | **Ya** | **Tidak** | **Opsional** | **Tidak** | Fungsi aplikasi (`App functionality`) | Hanya mencakup label nama panggilan singkat (`tracker_label`, misalnya "Anak" atau "Ibu") yang diketik pemindai saat menautkan kode QR keluarga. Nama lengkap jemaah dan kontak kloter di Profil tetap tersimpan lokal dan tidak pernah diunggah. |
| **Info pribadi -> ID Pengguna (User IDs)** | **Ya** | **Tidak** | **Opsional** | **Tidak** | Fungsi aplikasi (`App functionality`), Manajemen akun (`Account management`) | `UID` acak dari Firebase Anonymous Authentication dan Firebase Installation ID yang dibuat saat fitur Lacak Keluarga diaktifkan. |
| **Info dan performa aplikasi -> Diagnostik (Diagnostics)** | **Ya** | **Tidak** | **Diwajibkan** (otomatis oleh SDK saat pemindai QR dipakai) | **Tidak** | Analitik (`Analytics`), Fungsi aplikasi (`App functionality`) | Telemetri teknis internal dari `com.google.mlkit:barcode-scanning:17.3.0` melalui `datatransport` berupa metrik penggunaan API, latensi, dan kode kesalahan tanpa gambar kamera ataupun isi teks QR. |

### 1.3 Data yang Tidak Dikumpulkan (Hanya Diproses Lokal di Perangkat)

Pastikan item berikut **tidak dicentang** saat mengisi Data Safety karena seluruhnya hanya berada di ruang penyimpanan privat (`allowBackup="false"`):
- **Foto dan Video (`CAMERA`)**: Kamera hanya memproses deteksi kode QR di perangkat melalui Google ML Kit Barcode Scanning dan tidak pernah merekam atau mengunggah gambar.
- **Kontak, SMS, Log Panggilan**: Tidak ada izin membaca kontak buku telepon, SMS, ataupun riwayat panggilan.
- **Data Ibadah dan Profil Pribadi**: Progres ceklis manasik, daftar Doa Saya, daftar Tempat Saya, serta nomor petugas kloter hanya disimpan di database Room dan `SharedPreferences` lokal.
- **Info Keuangan dan Audio**: Tidak ada transaksi pembayaran, iklan, ataupun izin mikrofon (`RECORD_AUDIO` tidak ada). Audio bacaan 27 doa diputar dari berkas MP3 bawaan aplikasi (`assets/audio/doa/`) secara lokal tanpa internet dan tanpa merekam suara pengguna.

### 1.4 Catatan Pembaruan 1.1.0 (26 Desember 2026)

Pembaruan `1.1.0 (2)` menambahkan audio bacaan 27 doa offline (`assets/audio/doa/*.mp3`) dan optimasi kuota Lacak Keluarga (agregasi unggah lokasi 5 menit, permintaan posisi on-demand, serta endpoint batch `getFamilyPositions`). Tidak ada izin Android baru, tidak ada data pribadi tambahan yang dikumpulkan, dan formulir Data Safety di atas tetap berlaku tanpa perubahan. Panduan lengkap unggah rilis ada di `docs/PLAY_CONSOLE_UPDATE_1.1.0.md`.

---

## 2. Content Rating (IARC) dan Deklarasi Konten Aplikasi

Gunakan data berikut saat mengisi menu **App Content (Konten Aplikasi)** dan **Content Rating**:

- **Email Kontak IARC:** `aismu.developer@gmail.com`
- **Kategori Aplikasi:** Semua Jenis Aplikasi Lainnya (`Utility, Productivity, Communication, or Other`)

### 2.1 Tabel Jawaban Kuesioner IARC

| Topik Pertanyaan IARC | Jawaban | Penjelasan |
| :--- | :---: | :--- |
| Kekerasan, pertumpahan darah, atau kekejaman | **Tidak** | Tidak ada konten atau penggambaran kekerasan. |
| Konten seksual, ketelanjangan, atau romansa dewasa | **Tidak** | Materi murni panduan manasik ibadah haji dan doa. |
| Bahasa kasar, umpatan, atau hujatan | **Tidak** | Bahasa Indonesia santun, teks Arab berharakat, dan transliterasi Latin. |
| Narkoba, alkohol, atau produk tembakau | **Tidak** | Tidak ada referensi atau promosi zat terlarang. |
| Humor kasar atau menjijikkan | **Tidak** | Tidak ada konten humor dewasa/kasar. |
| Simulasi perjudian atau taruhan uang sungguhan | **Tidak** | Tidak ada unsur perjudian. |
| Interaksi pengguna publik (chat terbuka, forum, komentar UGC) | **Tidak** | Tidak ada fitur kirim pesan antar-pengguna atau forum publik. |
| Pembelian barang digital dalam aplikasi (IAP / langganan) | **Tidak** | Aplikasi 100% gratis tanpa pembelian dalam aplikasi. |
| Peramban web bebas atau mesin pencari internet | **Tidak** | Hanya tautan eksternal terarah (WhatsApp, Google Maps, Telepon, Kebijakan Privasi). |
| Konten kebencian, ekstremisme, atau terorisme | **Tidak** | Seluruh konten doa dan manasik bersumber pada panduan ibadah resmi dan hadis sahih. |
| **Apakah aplikasi membagikan lokasi fisik pengguna saat ini kepada pengguna lain?** | **Ya** | **Wajib dijawab Ya** karena fitur Lacak Keluarga membagikan koordinat GPS perangkat target ke perangkat keluarga yang terhubung melalui kode QR. |

### 2.2 Hasil Rating dan Deklarasi Kebijakan Lain

| Menu Play Console | Pilihan yang Direkomendasikan | Keterangan |
| :--- | :--- | :--- |
| **Ekspektasi Rating Konten** | **3+ / Everyone** | Disertai label elemen interaktif **Shares Location (Berbagi Lokasi)**. |
| **Target Audiens (Target Audience)** | **18 tahun ke atas (`18 and over`)** | Selaras dengan bagian 6 `PRIVACY_POLICY.md`, UU PDP No. 27/2022, dan PP TUNAS No. 17/2025, sekaligus menghindari persyaratan Families Policy untuk fitur lokasi. |
| **Iklan (Ads)** | **Tidak, aplikasi ini tidak berisi iklan** | Tidak ada AdMob atau SDK iklan pihak ketiga. |
| **Aplikasi Pemerintah (Government Apps)** | **Tidak** | Aplikasi independen milik pengembang `aismu`, bukan aplikasi resmi kementerian atau lembaga pemerintah. |
| **Fitur Kesehatan / Keuangan / Berita** | **Tidak** | Tidak memberikan diagnosis medis, layanan finansial, ataupun portal berita berkala. |

---

## 3. Deklarasi Foreground Service (`FOREGROUND_SERVICE_LOCATION`)

Play Console mewajibkan deklarasi izin **Foreground service permissions** karena aplikasi mendeklarasikan `FOREGROUND_SERVICE` dan `FOREGROUND_SERVICE_LOCATION` untuk layanan `com.haji2027.feature.tracking.service.LocationTrackingService`.

- **Use-case Play Console yang dipilih:** `Location sharing` (Berbagi lokasi untuk keselamatan keluarga atas inisiatif pengguna)
- **Tipe Layanan di Manifest:** `location` (`android:exported="false"`)

### 3.1 Teks Justifikasi Bahasa Inggris (Siap Tempel ke Play Console)

```text
Service: com.haji2027.feature.tracking.service.LocationTrackingService (foregroundServiceType="location", exported="false").

1. Core Safety Purpose:
Panduan Haji 2027 serves Indonesian Hajj pilgrims (primarily elderly travelers) in high-density zones such as Masjidil Haram, Mina, and Arafah. Family members paired with the pilgrim need reliable, user-initiated location visibility while the pilgrim walks with the phone locked in a pocket or bag. The service uses an adaptive interval (30 seconds while moving, 5 minutes while stationary) and buffers up to 50 points locally when cellular coverage drops.

2. User-Initiated Start & Prominent Disclosure:
The foreground service never starts automatically on app launch. It only starts after the user explicitly opens the Tracking ("Lacak") tab, taps the action to enable location sharing or scan/share a QR code, reviews and accepts the Prominent Disclosure dialog ("Pengungkapan Akses Lokasi"), grants OS location permission, and pairs with an authorized family device using a single-use 5-minute QR pairing token.

3. Persistent User Control & Transparency:
While active, the app displays an ongoing low-importance status bar notification ("Berbagi Lokasi Keluarga Aktif" on channel "Pelacakan Lokasi Keluarga Haji") showing the current update interval and an immediate "Hentikan" (Stop) action button directly on the notification. Inside the app, the pilgrim can revoke individual trackers ("Cabut Izin") or stop all sharing at any time ("Hentikan Semua Pelacakan").
```

### 3.2 Teks Justifikasi Bahasa Indonesia (Referensi)

```text
Layanan: com.haji2027.feature.tracking.service.LocationTrackingService (foregroundServiceType="location", exported="false").

Aplikasi ini membantu keluarga memantau posisi jemaah haji lansia di area padat Masjidil Haram, Mina, dan Arafah saat ponsel terkunci di saku dengan pembaruan adaptif (30 detik saat bergerak, 5 menit saat diam) serta antrean offline maksimal 50 titik. Layanan latar depan tidak pernah berjalan saat aplikasi dibuka dan baru aktif setelah pengguna membuka tab Lacak, menyetujui dialog Pengungkapan Akses Lokasi, memberikan izin lokasi OS, dan menautkan perangkat lewat kode QR sekali pakai berlaku 5 menit. Selama aktif, notifikasi status bar persisten "Berbagi Lokasi Keluarga Aktif" selalu tampil dengan tombol "Hentikan" langsung di notifikasi serta tombol "Cabut Izin" dan "Hentikan Semua Pelacakan" di dalam aplikasi.
```

### 3.3 Catatan Penting Video Demo Foreground Service (YouTube URL)

Play Console meminta **1 tautan video YouTube (Unlisted atau Public)** untuk memverifikasi perilaku `FOREGROUND_SERVICE_LOCATION`.

1. Klip rekaman kemarin di `recordings_narrated/` yang berkaitan dengan fitur ini saat ini masih terpisah menjadi tiga berkas:
   - `07a_lacak_bagikan_qr_jemaah.mp4`
   - `07b_lacak_pindai_dan_radar_keluarga.mp4`
   - `07c_lacak_kelola_izin_jemaah.mp4`
2. **Peringatan sebelum submit:** Ketiga video tersebut direkam sebelum dialog **Pengungkapan Akses Lokasi** ditambahkan di aplikasi dan masing-masing berdiri sendiri. Agar tidak ditolak oleh tim peninjau Foreground Service Play Store:
   - Unggah **1 video gabungan** (atau rekam ulang 1 klip singkat berdurasi 45 sampai 60 detik dari build rilis `com.petunjukhaji.app`) sebagai YouTube **Unlisted**.
   - Pastikan 1 video tersebut memperlihatkan secara berurutan: mengetuk tab **Lacak**, munculnya dialog **Pengungkapan Akses Lokasi**, dialog izin lokasi Android, munculnya notifikasi persisten `"Berbagi Lokasi Keluarga Aktif"` di status bar saat aplikasi diminimize ke latar belakang, peta/radar keluarga menerima koordinat, dan menekan tombol **Hentikan** atau **Cabut Izin** untuk membuktikan layanan langsung berhenti.

---

## 4. App Access dan Review Notes

### 4.1 Pilihan App Access di Play Console
Pilih: **All functionality in my app is available without any access restrictions** (Seluruh fitur tersedia tanpa batasan login akun).

### 4.2 Review Notes Bahasa Inggris (Siap Tempel ke Play Console)

```text
1. DEMO VIDEO URL (Unlisted YouTube)
<Tempel 1 link YouTube Unlisted video demo FGS Location di sini>

2. APP ACCESS & NO LOGIN REQUIRED
Panduan Haji 2027 works completely offline for manasik guides, prayers (doa) with bundled offline audio playback, tawaf/sai counters, saved places, and emergency contacts with no sign-up, password, or email required.
The Family Tracking ("Lacak") feature uses Firebase Anonymous Authentication (device session UID) automatically only when the user opts in to pair with a family device.

3. HOW TO TEST FAMILY TRACKING (2 DEVICES OR EMULATOR + PHONE)
- On Device A (Pilgrim): Open the "Lacak" tab -> read and accept the Prominent Disclosure ("Pengungkapan Akses Lokasi") -> grant Location permission -> tap to generate a single-use 5-minute QR pairing code ("Bagikan Kode QR Saya").
- On Device B (Family Tracker): Open the "Lacak" tab -> choose to track a family member -> grant Camera permission (or paste QR token text in the manual input tab) -> scan Device A's QR code and enter a short nickname -> Device B can view Device A's shared coordinates and request an update.
- To verify immediate consent revocation & data deletion: On Device A, tap "Cabut Izin" / "Hentikan" on the ongoing notification, or open "Pengaturan" -> "Hapus Seluruh Data Saya" -> confirm permanent purge of local Room data, Firestore records, and the Firebase Anonymous Auth session.

4. EXTERNAL SERVICES USED
- Firebase Anonymous Auth & Cloud Firestore (project: haji-c19a0): anonymous device session, 5-minute QR pairing tokens, consent relations, and live location coordinates when opted in.
- Google ML Kit Barcode Scanning: on-device QR detection.
- Static HTTPS OTA endpoint (https://unduh.panduanhaji2027.org/content/manifest.json): optional SHA-256 verified manasik JSON updates (no personal data sent).

5. REGIONAL AVAILABILITY & MONETIZATION
The app is 100% free, contains no ads, no in-app purchases, and works identically across all regions (designed for Indonesian Hajj pilgrims in Indonesia and Saudi Arabia).
```
