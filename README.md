# Panduan Haji 2027 (Haji2027)

Aplikasi Android pendamping jemaah haji Indonesia berbasis *native* (Kotlin, Jetpack Compose) yang dirancang dengan filosofi **offline-first**, **aksesibilitas lansia (WCAG AAA)**, dan **privasi ketat (Zero-Knowledge, UU PDP No. 27/2022)**.

Aplikasi ini mendampingi jemaah dari persiapan di tanah air, perjalanan safar, pelaksanaan umrah tamattu', hari-hari puncak manasik (8–13 Zulhijah di Mina, Arafah, Muzdalifah), hingga kepulangan.

---

## Daftar Isi

1. [Fitur Utama](#fitur-utama)
   - [1. Panduan Manasik Berbasis Tanggal Hijriah (*Smart Timeline*)](#1-panduan-manasik-berbasis-tanggal-hijriah-smart-timeline)
   - [2. Kumpulan Doa & Zikir Sahih Haji & Umrah (*Katalog Doa*)](#2-kumpulan-doa--zikir-sahih-haji--umrah-katalog-doa)
   - [3. Daftar Doa Saya & Doa Wukuf Arafah (*Mode Fokus Anti-Kantuk*)](#3-daftar-doa-saya--doa-wukuf-arafah-mode-fokus-anti-kantuk)
   - [4. Penghitung Putaran Tawaf & Lintasan Sa'i (*Manasik Counter*)](#4-penghitung-putaran-tawaf--lintasan-sai-manasik-counter)
   - [5. Penanda Lokasi & Navigasi Panah Arah (*Offline Compass & Places*)](#5-penanda-lokasi--navigasi-panah-arah-offline-compass--places)
   - [6. Pelacakan Keluarga Berbasis Izin Saling Setuju (*Consent-Based Tracking*)](#6-pelacakan-keluarga-berbasis-izin-saling-setuju-consent-based-tracking)
   - [7. Kontak & Bantuan Darurat Lapangan (*Emergency Hub*)](#7-kontak--bantuan-darurat-lapangan-emergency-hub)
2. [Prinsip Desain & Aksesibilitas Lansia](#prinsip-desain--aksesibilitas-lansia)
3. [Arsitektur Sistem](#arsitektur-sistem)
4. [Struktur Modul Proyek](#struktur-modul-proyek)
5. [Teknologi & Dependensi](#teknologi--dependensi)
6. [Persyaratan Sistem](#persyaratan-sistem)
7. [Panduan Instalasi & Menjalankan Proyek](#panduan-instalasi--menjalankan-proyek)
   - [Aplikasi Android](#aplikasi-android)
   - [Backend (Cloud Functions & Firestore)](#backend-cloud-functions--firestore)
8. [Pengujian (Testing)](#pengujian-testing)
9. [Build & Distribusi APK (Sideloading)](#build--distribusi-apk-sideloading)
10. [Kebijakan Privasi & Keamanan Data](#kebijakan-privasi--keamanan-data)
11. [Tata Kelola Konten Manasik](#tata-kelola-konten-manasik)
12. [Dokumentasi Terkait](#dokumentasi-terkait)
13. [Lisensi](#lisensi)

---

## Fitur Utama

Aplikasi Haji2027 menyediakan fitur ibadah, navigasi spasial, dan keamanan keluarga yang terintegrasi secara offline:

### 1. Panduan Manasik Berbasis Tanggal Hijriah (*Smart Timeline*)
* **Beranda Otomatis**: Menampilkan kegiatan ibadah hari ini sesuai kalender Hijriah Umm al-Qura waktu Arab Saudi (`Asia/Riyadh` / UTC+3).
* **Penyesuaian Manual (*Date Offset*)**: Pengaturan koreksi tanggal (-3 sampai +3 hari) di menu Pengaturan untuk mengantisipasi perbedaan pengumuman rukyatul hilal resmi Kerajaan Arab Saudi.
* **Ceklis Langkah Manasik**: Melacak tahapan rukun, wajib, dan sunah secara mandiri tanpa membutuhkan internet (data tersimpan di Room SQLite).
* **Mode Penjelajahan Semua Tahapan (*Simulasi*)**: Fitur penjelajahan bebas 8 fase manasik lengkap (dari Hari Tarwiyah 8 Zulhijah hingga Hari Tasyrik 13 Zulhijah dan Tawaf Wada) untuk pembelajaran manasik sebelum hari H.
* **Pencarian Cepat Offline (FTS4)**: Mesin pencari SQLite Full-Text Search untuk menemukan panduan, hukum, rukun, atau doa dalam hitungan milidetik.
* **Catatan Perbedaan Fikih (*Ikhtilaf*)**: Penjelasan objektif mengenai 10 titik perbedaan fikih manasik (misalnya: mabit di Mina, waktu melontar jumrah bagi yang uzur, dan jenis dam).

### 2. Kumpulan Doa & Zikir Sahih Haji & Umrah (*Katalog Doa*)
* **27 Doa Sahih Terverifikasi**: Koleksi doa lengkap yang dikelompokkan ke dalam 7 kategori ibadah utama:
  1. *Safar & Perjalanan* (Doa keluar rumah, doa safar, doa naik kendaraan).
  2. *Ihram & Niat* (Lafaz niat umrah, niat haji, talbiah, doa masuk kota Makkah).
  3. *Thawaf* (Doa saat sejajar Hajar Aswad, doa antara Rukun Yamani dan Hajar Aswad / Doa Sapu Jagad).
  4. *Sa'i* (Doa mendaki Bukit Shafa & Marwah, doa di atas bukit, doa di antara dua pilar hijau).
  5. *Arafah & Mina* (Tahlil Arafah, zikir petang wukuf, talbiah di Mina).
  6. *Tahallul* (Doa bercukur dan memotong rambut).
  7. *Ziarah Madinah* (Doa masuk Masjid Nabawi, salam di makam Rasulullah ﷺ dan Abu Bakar serta Umar).
* **Struktur Teks Tiga Lapis**: Setiap doa menyajikan teks Arab berharakat besar (*Amiri Quran*), transliterasi fonetik Latin bahasa Indonesia, terjemahan resmi, serta takhrij sanad rujukan hadis sahih (HR. Bukhari, Muslim, Abu Dawud, Tirmidzi, dll.).
* **Pencarian & Filter Kategori Interaktif**: Memudahkan jemaah mencari doa berdasarkan judul, teks arti, atau menyaring doa per kategori ibadah tertentu dengan fitur *expand/collapse* instan.
* **Pengatur Skala Huruf Cepat (A- / A+)**: Mengubah ukuran teks doa langsung di layar bacaan agar nyaman bagi mata lansia.

### 3. Daftar Doa Saya & Doa Wukuf Arafah (*Mode Fokus Anti-Kantuk*)
Fitur khusus untuk mendampingi jemaah pada momen paling mustajab: **Wukuf di Padang Arafah (9 Zulhijah)**.
* **Katalog Doa Pribadi (CRUD & Reorder)**: Jemaah dapat mencatat daftar hajat dan doa titipan keluarga dari tanah air, mengedit teks, menghapus, serta menyusun urutan prioritas doa (naik/turun).
* **Rekomendasi Doa Sunnah Wukuf Bawaan**:
  * *Tahlil Arafah* (Sebaik-baik doa di hari Arafah: *Laa ilaaha illallaahu wahdahu laa syariika lah...* - HR. Tirmidzi).
  * *Sayyidul Istighfar* (Doa permohonan ampunan agung - HR. Bukhari).
  * *Doa Sapu Jagad* (*Rabbanaa aatinaa fid-dunyaa hasanah...* - QS. Al-Baqarah: 201).
  Jemaah dapat memuat doa sunah ini ke dalam daftar pribadinya hanya dengan satu ketukan tombol.
* **Mode Fokus Baca Doa Wukuf (*Focus Reader*)**:
  * **Layar Tetap Menyala (*Keep-Screen-On*)**: Mencegah layar ponsel mati atau terkunci secara otomatis selama jemaah khusyuk bermunajat di tenda atau Jabal Rahmah.
  * **Kartu Doa Per Halaman (*Slide-by-Slide*)**: Menampilkan satu doa dalam ukuran besar di setiap kartu untuk menjaga konsentrasi dan mencegah kelelahan mata.
  * **Umpan Balik Haptik (*Haptic Feedback*)**: Getaran taktil lembut saat beralih antar-doa atau menandai doa selesai dibaca.
  * **Indikator Progres Doa**: Pelacak visual doa yang telah dibaca dan sisa doa yang belum dibaca selama waktu wukuf (antara zawal hingga magrib).

### 4. Penghitung Putaran Tawaf & Lintasan Sa'i (*Manasik Counter*)
* **Pencatat Putaran Tawaf (1 sampai 7 Putaran)**:
  * Tombol hitung raksasa dengan umpan balik getaran sentuh.
  * Peringatan titik awal garis Hajar Aswad dan petunjuk doa setelah putaran ke-7 selesai (salat sunah di belakang Maqam Ibrahim).
* **Pemandu Lintasan Sa'i Dinamis (1 sampai 7 Lintasan)**:
  * Menampilkan lokasi awal dan akhir setiap lintasan secara otomatis (Lintasan 1: Shafa ke Marwah, Lintasan 2: Marwah ke Shafa, hingga Lintasan 7 yang berakhir di Marwah).
  * Lencana penanda lokasi selesai (warna hijau untuk Marwah, warna biru untuk Shafa) dan petunjuk tahalul setelah lintasan ke-7.
* **Dual Manasik Counter**: Tab terintegrasi untuk aktivitas ibadah yang menggabungkan Tawaf dan Sa'i berturutan (seperti Tawaf Ifadah & Sa'i Haji).

### 5. Penanda Lokasi & Navigasi Panah Arah (*Offline Compass & Places*)
* **Simpan Titik Kritis**: Menyimpan lokasi hotel/pemondokan, pintu gerbang masjid (Masjidil Haram & Masjid Nabawi), posko tenda maktab di Mina/Arafah, serta terminal bus.
* **GPS Multi-Sampling Averaging**: Algoritma perataan koordinat GPS median dari 5 sampel terbaik dengan penyaringan galat akurasi (> 25 m) untuk menjaga presisi lokasi di tengah kepadatan gedung tinggi.
* **Navigasi Panah Arah (*Bearing & Azimuth*)**: Menunjukkan arah dan jarak garis lurus (*great-circle distance*) ke titik tujuan tanpa memerlukan peta internet (bebas kuota dan anti-tersesat saat jaringan padat).
* **Kompensasi Deklinasi Magnetik**: Koreksi sudut deklinasi magnetik otomatis khusus wilayah Makkah (+2.8°) serta filter penghalus Exponential Moving Average (EMA) agar jarum tidak bergetar (*jitter-free*).
* **Lampu Sinyal Akurasi & Kalibrasi Sensor**: Indikator akurasi GPS (Hijau $\le 10\text{ m}$, Kuning $11\text{--}30\text{ m}$, Merah $> 30\text{ m}$) serta panduan gerakan angka 8 di udara untuk kalibrasi magnetometer saat terdistorsi struktur baja masjid/tenda.

### 6. Pelacakan Keluarga Berbasis Izin Saling Setuju (*Consent-Based Tracking*)
* **Pairing Aman Barcode / Kode QR**: Jemaah dan pendamping saling menautkan perangkat secara langsung via QR Code token sekali pakai (TTL 5 menit). Tidak ada nomor ponsel, nama lengkap, atau data pribadi KTP yang dikumpulkan.
* **Autentikasi Anonim**: Menggunakan Firebase Anonymous Authentication (`uid` acak kriptografis).
* **Foreground Service Hemat Daya**: Pelacakan lokasi latar belakang menggunakan `LocationTrackingService` adaptif (interval 30 detik saat bergerak aktif, melambat ke 300 detik saat stasioner) untuk menghemat daya baterai jemaah.
* **Antrean Offline & Sinkronisasi**: Jika jaringan internet hilang di Masy'aril Haram, koordinat disimpan di antrean lokal FIFO (maksimal 50 titik) dan otomatis dikirim saat sinyal pulih.
* **Retensi Singkat & Pembersihan Otomatis**: Data lokasi hanya disimpan dengan Time-to-Live (TTL) 24 jam di Firestore. Seluruh data pelacakan dihapus permanen oleh Cloud Functions setelah musim haji berakhir (*Post-Hajj Cleanup*).

### 7. Kontak & Bantuan Darurat Lapangan (*Emergency Hub*)
* **Daftar Nomor Darurat Resmi Arab Saudi**: Ambulans (997), Polisi (999), Darurat Umum (911), dan Pertahanan Sipil (998) yang dapat dipanggil langsung dari aplikasi.
* **Hotline PPIH & Petugas Kloter**: Nomor kontak Pusat Bantuan Haji Kemenag Indonesia, nomor darurat Konsulat Jenderal RI (KJRI) Jeddah, serta kontak Petugas Kloter / KBIHU yang dapat disesuaikan.
* **Panggilan Cepat & Pesan Darurat**: Tombol panggilan telepon langsung dan template pesan teks bantuan posisi kepada ketua rombongan.

---

## Prinsip Desain & Aksesibilitas Lansia

Aplikasi dirancang khusus agar mudah digunakan oleh jemaah lanjut usia dan pengguna yang belum terbiasa dengan gawai pintar:

* **Standar Aksesibilitas WCAG AAA**: Kontras warna tinggi dan teks terbaca jelas di bawah terik matahari Arab Saudi (*anti-glare*).
* **Target Sentuh Ramah Lansia**: Ukuran tombol dan area sentuh minimal **56 dp** (melebihi standar umum 48 dp) dengan jarak antar tombol minimal 12 dp untuk mencegah salah tekan.
* **Tipografi Jelas**:
  * Bahasa Latin: Menggunakan font **Atkinson Hyperlegible** (ukuran dasar 18 sp) yang membedakan bentuk karakter serupa (seperti 'I', 'l', '1', '0', 'O').
  * Bahasa Arab: Menggunakan font **Amiri Quran** (24–28 sp) dengan harakat yang renggang dan jelas.
* **Antarmuka Minimal Langkah**: Beranda ringkas dengan tombol tindakan raksasa yang langsung membuka fungsi inti tanpa menu bertingkat yang membingungkan.

---

## Arsitektur Sistem

Aplikasi menerapkan kaidah **Clean Architecture** dan pola **MVI / MVVM modern berbasis Unidirectional Data Flow (UDF)** dalam struktur *modularized codebase*.

```
                      +-----------------------------+
                      |          :app (UI)          |
                      +--------------+--------------+
                                     |
         +---------------------------+---------------------------+
         |                           |                           |
+--------v--------+         +--------v--------+         +--------v--------+
| :feature:guide  |         | :feature:places |         |:feature:tracking|
+--------+--------+         +--------+--------+         +--------+--------+
         |                           |                           |
         +---------------------------+---------------------------+
                                     |
+------------------------------------+------------------------------------+
|                                    |                                    |
|   +-------------------+  +---------v---------+  +-------------------+   |
|   |   :core:common    |  |  :core:database   |  |   :core:network   |   |
|   +---------+---------+  +---------+---------+  +---------+---------+   |
|             |                      |                      |             |
|             +----------------------+----------------------+             |
|                                    |                                    |
|                          +---------v---------+                          |
|                          |    :core:model    |                          |
|                          +-------------------+                          |
|                                                                         |
|                          +-------------------+                          |
|                          |:core:designsystem |                          |
|                          +-------------------+                          |
+-------------------------------------------------------------------------+
```

---

## Struktur Modul Proyek

Proyek ini terdiri dari 9 modul Gradle Android dan 1 direktori backend TypeScript:

| Modul | Peran & Tanggung Jawab |
| :--- | :--- |
| `:app` | Entry point aplikasi Android, konfigurasi navigasi global, Application class, dan dependency injection root (Hilt). |
| `:core:designsystem` | Komponen UI dasar, token tema, warna kontras tinggi, tipografi lansia, dan dimensi sentuh 56 dp. |
| `:core:common` | Utilitas umum, mesin kalender Hijriah (`HijriCalendarEngine`), parser JSON manasik, dan extension helper. |
| `:core:database` | Penyimpanan lokal Room SQLite (`AppDatabase`), tabel progres ceklis, indeks FTS4 pencarian, repositori doa wukuf pribadi (`UserWukufPrayerDao`), dan antrean sinkronisasi lokasi. |
| `:core:model` | Entitas domain data murni (`HajjContent`, `DoaItem`, `UserWukufPrayer`, `SavedPlace`, `TrackingModels`, `ChecklistProgress`, `EmergencyContact`). Bebas dependensi Android framework. |
| `:core:network` | Klien jaringan, Firebase Auth Anonymous manager, integrasi Firestore, dan DTO token pertukaran. |
| `:feature:guide` | Layar panduan per tanggal Hijriah, daftar aktivitas rukun/wajib/sunah, katalog doa (`DoaCatalogScreen`), doa wukuf Arafah (`UserDoaListScreen`, `UserDoaFocusScreen`), penghitung tawaf/sa'i, simulasi tahapan, dan kontak darurat. |
| `:feature:places` | Layar penanda lokasi, kompas panah arah, kalkulator azimuth, sensor fusion kompas, dan dialog kalibrasi. |
| `:feature:tracking`| Antarmuka pelacakan keluarga, pemindai/penampil QR code pairing, foreground service GPS, dan visualisasi arah relatif kerabat. |
| `:feature:settings`| Layar pengaturan kalender (offset Hijriah), ukuran font, panduan optimasi baterai OEM, dan manajemen penghapusan data. |
| `backend/` | Firebase Cloud Functions (TypeScript), aturan keamanan `firestore.rules`, pengujian emulasi, dan skrip *Post-Hajj Cleanup*. |

---

## Teknologi & Dependensi

* **Bahasa & Platform**: Kotlin 2.0.21, Android SDK (Min SDK: 26 / Android 8.0 Oreo, Target SDK: 35 / Android 15).
* **UI Toolkit**: Jetpack Compose (Compose BOM 2024.10.00), Material 3.
* **Injeksi Dependensi**: Google Dagger Hilt 2.52.
* **Basis Data Lokal**: Android Jetpack Room 2.6.1 (SQLite + FTS4 full-text search).
* **Konkurensi & Aliran Data**: Kotlin Coroutines & Flow (StateFlow, SharedFlow, callbackFlow).
* **Lokasi & Sensor**: Google Play Services Location (`FusedLocationProviderClient`), Android Sensor API (`SensorManager`, `Sensor.TYPE_ROTATION_VECTOR`, `Sensor.TYPE_MAGNETIC_FIELD`).
* **Serialisasi**: `kotlinx.serialization` (JSON).
* **Barcode / QR Code**: ZXing Android Embedded untuk pemindaian dan pembuatan QR pairing offline.
* **Backend Cloud**: Firebase Firestore, Firebase Anonymous Auth, Google Cloud Functions (Node.js 20 & TypeScript).

---

## Persyaratan Sistem

Untuk mengompilasi dan mengembangkan proyek ini di lingkungan lokal:

* **Java Development Kit (JDK)**: Versi 17 atau 21 (direkomendasikan OpenJDK 17).
* **Android Studio**: Android Studio Koala / Ladybug (2024.1+) atau versi lebih baru.
* **Android SDK Build-Tools**: 34.0.0 atau 35.0.0.
* **Node.js**: Versi 20 LTS atau lebih tinggi (khusus untuk pengujian dan deploy backend).
* **Firebase CLI**: Versi 13.x ke atas (opsional, untuk emulator backend).

---

## Panduan Instalasi & Menjalankan Proyek

### Aplikasi Android

1. **Klon Repositori**:
   ```bash
   git clone https://github.com/aichandroid/haji.git
   cd haji
   ```

2. **Periksa Konfigurasi Firebase**:
   Pastikan berkas `app/google-services.json` tersedia. Proyek sudah menyediakan konfigurasi default untuk pengujian lokal.

3. **Kompilasi Proyek Menggunakan Gradle**:
   Gunakan Gradle wrapper yang tersedia:
   ```bash
   ./gradlew clean assembleDebug
   ```

4. **Menjalankan Unit Test**:
   ```bash
   ./gradlew testDebugUnitTest
   ```

5. **Memasang ke Perangkat Android / Emulator**:
   Hubungkan ponsel Android via USB (dengan USB Debugging aktif) atau jalankan Android Emulator:
   ```bash
   ./gradlew installDebug
   ```

---

### Backend (Cloud Functions & Firestore)

Pengembangan dan pengujian backend berada di direktori `backend/functions`:

1. **Masuk ke Direktori Backend**:
   ```bash
   cd backend/functions
   ```

2. **Instalasi Dependensi Node.js**:
   ```bash
   npm install
   ```

3. **Kompilasi TypeScript**:
   ```bash
   npm run build
   ```

4. **Menjalankan Unit Test Backend**:
   Unit test backend memverifikasi logika pertukaran token, rate limiting, anti-replay, dan pembersihan data:
   ```bash
   npm test
   ```

5. **Menjalankan Firebase Emulator Lokal (Opsional)**:
   Dari direktori `backend/`:
   ```bash
   firebase emulators:start --only functions,firestore
   ```

---

## Pengujian (Testing)

Proyek ini menerapkan piramida pengujian ketat (*Test-Driven Development*):

* **Unit Test Android**: Menguji model, parser JSON, mesin kalender Hijriah, Room DAO, repositori doa wukuf, perataan GPS median, penghitung tawaf/sa'i, dan kalkulasi azimuth.
  ```bash
  ./gradlew :core:common:testDebugUnitTest
  ./gradlew :core:database:testDebugUnitTest
  ./gradlew :feature:guide:testDebugUnitTest
  ./gradlew :feature:places:testDebugUnitTest
  ./gradlew :feature:tracking:testDebugUnitTest
  ```
* **Unit Test Backend**: Menguji Cloud Functions, transaksi pertukaran token QR, dan aturan Firestore Rules.
  ```bash
  npm --prefix backend/functions test
  ```
* **Audit Kesiapan Rilis**:
  Skrip otomasi verifikasi APK dan integritas metadata dapat dijalankan dengan:
  ```bash
  ./gradlew lintVitalRelease
  ```

---

## Build & Distribusi APK (Sideloading)

Aplikasi dirancang untuk didistribusikan secara mandiri tanpa ketergantungan wajib pada Google Play Store. Jemaah atau panitia KBIHU dapat memasang APK langsung (*sideloading*) via portal web GitHub Pages, kode QR, WhatsApp, atau media penyimpanan USB.

### Membuat APK Rilis Tertandatangani (Signed Release APK)

1. Pastikan keystore telah dikonfigurasi di `app/release.keystore` (atau melalui environment variable CI/CD).
2. Jalankan perintah pembuatan build release:
   ```bash
   ./gradlew assembleRelease
   ```
3. Berkas APK hasil build akan berlokasi di:
   ```
   app/build/outputs/apk/release/app-release.apk
   ```

### Verifikasi Integritas APK (Checksum)
Sebelum dibagikan kepada jemaah, periksa nilai hash SHA-256 berkas APK:
```bash
sha256sum app/build/outputs/apk/release/app-release.apk
```

### Membuat Android App Bundle (AAB) untuk Google Play Console

1. Siapkan keystore upload dan variabel lingkungan berikut (jangan commit nilai sandi ke repositori):
   ```bash
   export HAJI_KEYSTORE_PATH=/path/ke/app/release.keystore
   export HAJI_KEYSTORE_PASSWORD='...'
   export HAJI_KEY_ALIAS='...'
   export HAJI_KEY_PASSWORD='...'
   ```
2. Jalankan build AAB rilis:
   ```bash
   ./gradlew :app:bundleRelease
   ```
3. Berkas AAB berada di:
   ```
   app/build/outputs/bundle/release/app-release.aab
   ```
4. Verifikasi tanda tangan dan checksum:
   ```bash
   jarsigner -verify app/build/outputs/bundle/release/app-release.aab
   sha256sum app/build/outputs/bundle/release/app-release.aab
   ```
   Salin ke `distribution/play/` dengan nama versi lalu unggah ke Play Console. Panduan lengkap per rilis ada di `docs/PLAY_CONSOLE_UPDATE_1.1.0.md`.

---

## Kebijakan Privasi & Keamanan Data

Keamanan jemaah dan kepatuhan regulasi perlindungan data pribadi (UU PDP Indonesia No. 27/2022) menjadi prioritas utama arsitektur ini:

1. **Zero-Knowledge User Identity**:
   Aplikasi tidak mewajibkan registrasi nomor ponsel, email pribadi, nama lengkap, atau NIK. Autentikasi sepenuhnya anonim menggunakan ID kriptografis acak.
2. **Penyimpanan Doa Pribadi Sepenuhnya Offline**:
   Seluruh catatan doa pribadi yang ditambahkan jemaah pada menu *Daftar Doa Saya* disimpan secara lokal di basis data SQLite Room perangkat dan **tidak pernah diunggah ke server cloud mana pun**.
3. **Prinsip Izin Bersama (*Mutual Consent*)**:
   Pelacakan posisi hanya dapat terjadi jika jemaah secara sadar menyetujui pemindaian QR code pairing dengan keluarga pendamping.
4. **Data Minimization & Short TTL**:
   Koordinat lokasi yang dikirim ke server Firestore secara berkala ditimpa (*overwrite*) dan otomatis kedaluwarsa setelah 24 jam.
5. **Pembersihan Pasca-Musim Haji (*Post-Hajj Automatic Purge*)**:
   Cloud Function terjadwal akan menghapus seluruh data relasi dan lokasi setelah seluruh rangkaian haji 1448 H selesai.
6. **Hak untuk Dihapus (*Right to be Forgotten*)**:
   Tersedia tombol satu-kali klik di menu pengaturan untuk memutus hubungan pelacakan dan menghapus seluruh jejak data lokal maupun server seketika.

---

## Tata Kelola Konten Manasik

Seluruh materi teks panduan, langkah manasik, dan doa mengacu pada fatwa resmi dan rujukan tepercaya:

* **Sumber Baseline**: Disusun dari 8 rujukan manasik Ahlussunnah wal Jama'ah yang umum digunakan jemaah Indonesia.
* **Penyajian Titik Ikhtilaf**: Pada langkah-langkah yang memiliki perbedaan pendapat ulama (contoh: mabit di Mina, melontar jumrah sebelum zawal bagi lansia/uzur), aplikasi menyajikan pilihan pendapat dengan adab ilmiah tanpa memaksakan satu mazhab tertentu.
* **Integritas Teks Doa**: Seluruh teks Arab disertai tanda baca harakat lengkap dan telah diverifikasi dari hadis-hadis sahih (Rasulullah ﷺ).

---

## Dokumentasi Terkait

Untuk pemahaman teknis dan operasional yang lebih mendalam, pelajari dokumen pendukung di dalam repositori:

* [SYSTEM_DESIGN_DOCUMENT.md](file:///mnt/data/haji/SYSTEM_DESIGN_DOCUMENT.md): Dokumen desain arsitektur induk (44 bagian lengkap).
* [PROGRESS.md](file:///mnt/data/haji/PROGRESS.md): Log perkembangan implementasi fitur dan riwayat task.
* [Konsep2.md](file:///mnt/data/haji/Konsep2.md): Dokumen konsep dasar produk dan antarmuka ramah lansia.
* [FIRESTORE_RULES.md](file:///mnt/data/haji/FIRESTORE_RULES.md): Spesifikasi aturan keamanan basis data Firestore.
* [OPERATIONAL_RUNBOOK_2027.md](file:///mnt/data/haji/OPERATIONAL_RUNBOOK_2027.md): Prosedur operasional lapangan selama musim haji 2027.
* [FIELD_VALIDATION_PROTOCOL.md](file:///mnt/data/haji/FIELD_VALIDATION_PROTOCOL.md): Protokol pengujian sensor, GPS, dan daya baterai di lapangan.
* [FIELD_VALIDATION_REPORT.md](file:///mnt/data/haji/FIELD_VALIDATION_REPORT.md): Laporan hasil uji lapangan dan benchmark baterai pada perangkat OEM populer.
* [docs/PRIVACY_POLICY.md](file:///mnt/data/haji/docs/PRIVACY_POLICY.md): Kebijakan privasi lengkap perlindungan data jemaah.

---

## Lisensi

Proyek ini dilisensikan di bawah [MIT License](file:///mnt/data/haji/LICENSE).
