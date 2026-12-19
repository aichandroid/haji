# Konsep Teknis Fitur Pelacakan Lokasi dan Pembagian Kode QR (Haji 2027)

Dokumen ini memuat spesifikasi arsitektur, mekanisme kerja, serta alur data teknis untuk fitur Pelacakan Lokasi (*Tracking*) dan Bagikan Kode QR (*Share QR Code*) pada aplikasi Haji 2027. Fitur ini dirancang untuk memantau keberadaan jemaah (khususnya lansia) secara aman, hemat baterai, dan tahan terhadap gangguan konektivitas di lapangan.

---

## 1. Ringkasan Eksekutif & Prinsip Desain

Fitur pelacakan lokasi dan penyambungan keluarga dibangun di atas empat prinsip utama:

1. **Persetujuan Eksplisit (*Consent-First*)**  
   Pelacakan hanya dapat terjadi jika target pemantauan secara sadar membagikan kode QR fisik miliknya kepada kerabat. Tidak ada mekanisme pemantauan diam-diam atau penambahan akun tanpa pemindaian langsung antar-perangkat. Target dapat mencabut izin pemantauan setiap saat.
2. **Konservasi Baterai Adaptif (*Adaptive Battery Conservation*)**  
   Pengambilan koordinat GPS menyesuaikan kecepatan dan status gerak fisik pengguna. Polling diperlambat saat pengguna beristirahat (misalnya di tenda Mina) dan dipercepat saat jemaah aktif berpindah tempat.
3. **Ketahanan Jaringan & Minimisasi Data (*Offline-First & Data Minimization*)**  
   Saat sinyal seluler terputus di area padat (Muzdalifah atau terowongan Mina), koordinat disimpan sementara di basis data lokal. Ketika koneksi internet pulih, sistem hanya mengirimkan satu sampel koordinat paling mutakhir ke peladen (*server*) dan menghapus antrean lama untuk menghemat kuota internet dan daya komputasi.
4. **Antarmuka Ramah Jemaah Lansia (*Elderly-Centric UI/UX*)**  
   Komponen visual dirancang dengan ukuran target sentuh minimal 56 dp, tipografi berukuran besar, kode QR berkontras tinggi, hitung mundur waktu yang jelas, serta status indikator layanan lokasi yang transparan.

---

## 2. Arsitektur Pelacakan Lokasi Latar Belakang

Sistem pelacakan bekerja secara kontinu melalui layanan latar belakang Android yang terintegrasi dengan Google Play Services Location API dan modul evaluasi pergerakan.

### 2.1 Layanan Latar Belakang (*Android Foreground Service*)
Komponen utama pelacakan di sisi klien diimplementasikan pada kelas `LocationTrackingService`. Layanan ini berjalan sebagai *Foreground Service* dengan spesifikasi:

- **Deklarasi Tipe Layanan:** Dideklarasikan dengan tipe `location` (`FOREGROUND_SERVICE_TYPE_LOCATION`) sesuai standar Android 14+ (API Level 34+).
- **Saluran Notifikasi Persisten:** Berjalan bersama notifikasi status bar tidak dapat dihapus (*ongoing*) dengan ID saluran `channel_hajj_tracking` berkategori `IMPORTANCE_LOW` agar tidak memicu getaran atau bunyi berulang pada setiap pembaruan koordinat.
- **Penyedia Lokasi:** Menggunakan `FusedLocationProviderClient` dengan konfigurasi prioritas `Priority.PRIORITY_HIGH_ACCURACY` guna menjamin akurasi titik lintang dan bujur.
- **Pemeriksaan Izin Runtime Bertahap:** Memeriksa kepemilikan izin `ACCESS_FINE_LOCATION` dan `ACCESS_COARSE_LOCATION` sebelum memulai pengambilan koordinat. Jika izin dicabut oleh sistem operasi atau pengguna, layanan menghentikan diri secara otomatis (`stopSelf()`).
- **Siklus Hidup:** Dikendalikan melalui *Intent* dengan aksi `ACTION_START_TRACKING` dan `ACTION_STOP_TRACKING`. Status operasional dipublikasikan secara reaktif melalui Kotlin `StateFlow<TrackingServiceStatus>`.

### 2.2 Klasifikasi Pergerakan Adaptif (*MovementClassifier*)
Untuk menghemat pemakaian daya baterai perangkat, kelas `MovementClassifier` mengevaluasi sampel lokasi setiap kali koordinat baru diterima dari sistem GPS.

#### Aturan Evaluasi Mobilitas:
1. **Ambang Batas Kecepatan (*Speed Threshold*):** Kecepatan gerak di atas 0,5 m/s (~1,8 km/jam) dikategorikan sebagai kondisi bergerak aktif.
2. **Ambang Batas Jarak (*Distance Threshold*):** Pergeseran posisi lebih dari 10 meter yang dihitung menggunakan formula Haversine dianggap sebagai perpindahan lokasi nyata.
3. **Ambang Batas Diam (*Stationary Threshold*):** Jika kecepatan perangkat kurang dari atau sama dengan 0,5 m/s dan pergeseran jarak tidak melampaui 10 meter selama lebih dari 3 menit (180.000 ms), perangkat beralih ke mode diam.

#### Mode dan Interval Polling:
- **Mode Bergerak (`MovementMode.MOVING`):**
  - Interval permintaan lokasi: 30 detik (30.000 ms).
  - Interval tercepat (*min update interval*): 15 detik (15.000 ms).
  - Jarak pergeseran minimal: 0 meter pada tingkat FusedLocationProvider (guna mempertahankan denyut heartbeat) dengan evaluasi perpindahan 10 meter dikendalikan oleh `MovementClassifier`.
- **Mode Diam (`MovementMode.STATIONARY`):**
  - Interval permintaan lokasi: 5 menit (300.000 ms).
  - Interval tercepat (*min update interval*): 2,5 menit (150.000 ms).
  - Jarak pergeseran minimal: 0 meter.

Ketika terjadi transisi status (misalnya jemaah mulai berjalan kaki setelah duduk lama di dalam tenda), `LocationTrackingService` membatalkan permintaan lokasi lama dan mendaftarkan permintaan baru dengan parameter interval yang sesuai.

### 2.3 Telemetri Offline & Sinkronisasi (*DefaultSyncManager*)
Komponen `DefaultSyncManager` menghubungkan layanan pelacakan dengan penyimpanan lokal dan transmisi jaringan.

1. **Penerimaan Koordinat:** Setiap sampel yang valid dari `LocationTrackingService` diteruskan ke fungsi `locationListener`, lalu dimasukkan ke dalam antrean lokal SQLite melalui `LocationQueueRepository`.
2. **Deteksi Konektivitas:** Menggunakan `NetworkConnectivityProvider` yang memantau aliran konektivitas secara berkala.
3. **Penerapan *Data Minimization*:**
   - Saat status jaringan offline, koordinat ditampung di antrean lokal dengan status `SyncState.Offline(pendingCount)`.
   - Saat koneksi internet kembali aktif, sistem memicu fungsi `syncPendingLocations()`.
   - Berbeda dari sistem pelacakan rute historis biasa, sistem ini hanya mengambil satu sampel titik lokasi paling baru (`getLatestPendingLocation()`) untuk dikirim ke peladen melalui `TrackingApiClient.syncLocations()`.
   - Setelah peladen mengonfirmasi penerimaan koordinat mutakhir, sampel koordinat yang berhasil diproses dihapus secara presisi dari antrean SQLite (`queueRepository.removeItems(processedIds)`). Pola ini mencegah hilangnya koordinat baru yang tiba saat proses transmisi jaringan sedang berlangsung.
4. **Keamanan Konkurensi:** Seluruh operasi sinkronisasi dilindungi oleh pengunci `kotlinx.coroutines.sync.Mutex` untuk mencegah pengiriman data ganda secara simultan.

### 2.4 Pemantauan Waktu Nyata (*Real-Time Observer & Polling*)
Sisi pemantau (*tracker*) mengamati pergerakan jemaah target melalui dua lapis mekanisme pembaruan:
1. **Firestore Real-time Listener (`observeTrackedLocation`):** Klien pemantau memasang pendengar `addSnapshotListener` langsung ke dokumen `locations/{targetUserId}`. Setiap kali jemaah bergerak dan memicu sinkronisasi, pemantau menerima koordinat baru secara instan tanpa jeda HTTP.
2. **Polling Periodik Cadangan (`startPollingTrackedLocations`):** Sebagai pelindung ketika koneksi real-time terputus atau tidak stabil, layar pemantau menjalankan polling berkala saat layar aktif (`DisposableEffect`) untuk menyegarkan alamat terbalik (*reverse geocoding*) dan status keterhubungan target.
3. **Validasi Akun Bersih:** Sistem membedakan secara ketat antara akun pengguna sendiri dan target pemantauan, menjamin bahwa posisi pemantau tidak akan pernah tertukar atau menimpa posisi kerabat yang sedang dipantau.

---

## 3. Konsep & Alur Kerja Bagikan Kode QR

Penyambungan antara jemaah yang dilacak (*target*) dan kerabat yang memantau (*tracker*) dilakukan secara tatap muka menggunakan kode QR berumur pendek.

### 3.1 Mekanisme Pembuatan Token di Peladen (*Backend Token Generation*)
Pembuatan token diatur oleh fungsi `generatePairingToken` pada `tokenService.ts`:

- **Pembatasan Laju Permintaan (*Rate Limiting*):** Pengguna dibatasi maksimal membuat 3 token per periode 15 menit. Permintaan di atas batas ini akan ditolak dengan galat HTTP 429 (`RATE_LIMITED`).
- **Entropi Kriptografis:** Token dibuat menggunakan generator acak berkekuatan 128-bit (`crypto.randomBytes(8).toString("hex")`) dengan format `tok_<16 digit hex>`.
- **Masa Berlaku Ketat:** Token memiliki masa aktif tepat 300 detik (5 menit) sejak waktu pencatatan di peladen (`expires_at = now + 300.000 ms`).
- **Penyimpanan Status:** Token disimpan pada koleksi Firestore `pairing_tokens` dengan nilai status awal `PENDING`.

### 3.2 Format Payload URI (*QrPayload*)
Data yang dikodekan ke dalam matriks QR mengikuti format URI standar aplikasi:

```text
hajj2027://pair?t={tokenId}&u={targetUid}&lat={latitude}&lng={longitude}&acc={accuracy}
```

Rincian parameter kueri:
- `t` (Wajib): Pengenal token unik (contoh: `tok_a1b2c3d4e5f67890`).
- `u` (Wajib): Firebase UID jemaah yang hendak dilacak.
- `lat` (Opsional): Lintang koordinat terkini jemaah saat kode dibuat.
- `lng` (Opsional): Bujur koordinat terkini jemaah saat kode dibuat.
- `acc` (Opsional): Radius akurasi koordinat dalam satuan meter.

Parser `QrPayload.parse()` melakukan validasi ketat terhadap skema `hajj2027://pair` serta memastikan keberadaan parameter `t` dan `u` sebelum memproses data lebih lanjut.

### 3.3 Siklus Hidup Antarmuka & Hitung Mundur (*QrShareScreen & ViewModel*)
Antarmuka pembagian kode QR pada `QrShareScreen` mengelola status tampilan melalui kelas tertutup `ShareQrState`:

- **`ShareQrState.Idle`:** Tampilan awal sebelum kode dibuat.
- **`ShareQrState.Loading`:** Indikator proses pembuatan token ke peladen backend.
- **`ShareQrState.Ready`:** Menampilkan kode QR aktif dan waktu hitung mundur.
  - **Render QR Canvas:** Matriks QR digambar menggunakan pustaka ZXing (`QRCodeWriter`) dengan standar ISO/IEC 18004, tingkat koreksi galat (*Error Correction*) Level M, pengodean karakter UTF-8, dan margin 1.
  - **Warna Kontras Tinggi:** Modul QR digambar dengan warna Dark Navy (`#0C4A6E`) di atas latar putih bersih untuk memudahkan pembacaan kamera di bawah terik matahari.
  - **Hitung Mundur (*Countdown Ticker*):** ViewModel menjalankan coroutine ticker berfrekuensi 1 detik dengan format `MM : SS`. Jika sisa waktu berada di bawah atau sama dengan 60 detik, warna teks hitung mundur otomatis berubah dari biru (`PrimaryTrustBlue`) menjadi merah (`StatusRedError`).
- **`ShareQrState.Expired`:** Terpicu otomatis saat penghitung waktu mencapai 0 detik. Tampilan berganti menjadi kartu peringatan merah yang menginstruksikan jemaah untuk menekan tombol "Buat Kode Baru".
- **`ShareQrState.Error`:** Menampilkan pesan kesalahan jika terjadi kendala jaringan atau pembatasan laju permintaan (*rate limit*).

### 3.4 Transaksi Atomik Klaim Token (*Atomic Claim Transaction*)
Ketika kerabat memindai kode QR melalui layar `QrScanScreen`, fungsi `claimPairingToken` mengeksekusi transaksi Firestore atomik (`claimTokenTransaction`):

1. **Pengecekan Keberadaan Dokumen:** Mengambil dokumen token dari koleksi `pairing_tokens`. Jika tidak ditemukan, transaksi dibatalkan dengan kode HTTP 410 (`TOKEN_EXPIRED`).
2. **Pencegahan Pemakaian Ulang (*Anti-Replay*):** Jika dokumen token memiliki atribut `status === "CLAIMED"`, peladen menolak permintaan dengan kode HTTP 409 (`TOKEN_ALREADY_USED`).
3. **Pengecekan Waktu Kedaluwarsa:** Jika waktu transaksi melampaui `expires_at` atau status tidak bernilai `PENDING`, peladen mengubah status token menjadi `EXPIRED` dan menolak transaksi dengan kode HTTP 410 (`TOKEN_EXPIRED`).
4. **Pencegahan Pelacakan Diri Sendiri:** Jika `target_uid` sama dengan `tracker_uid`, permintaan digagalkan dengan kode HTTP 400 (`INVALID_ARGUMENT`).
5. **Perubahan Status Atomik:** Status dokumen token diubah menjadi `CLAIMED`.
6. **Pembuatan Relasi Pelacakan:** Membuat dokumen relasi baru pada koleksi `tracking_relations` dengan ID `rel_{targetUid}_{trackerUid}`. Dokumen ini menyimpan label pemantau (misalnya "Anak", "Suami", "Istri"), status `ACTIVE`, serta masa berlaku hingga akhir musim operasional haji 2027.

---

## 4. Diagram Alur Kerja

### 4.1 Alur Pelacakan Adaptif (Foreground Service & MovementClassifier)

```mermaid
flowchart TD
    Start([Mulai Layanan Lokasi]) --> CheckPerm{Izin Lokasi Diberikan?}
    CheckPerm -- Tidak --> StopService[Hentikan Layanan / stopSelf]
    CheckPerm -- Ya --> InitFGS[Inisialisasi Foreground Service & Notifikasi Saluran]
    InitFGS --> RequestGPS[Daftarkan Polling GPS Awal: Interval 30 Detik]
    
    RequestGPS --> ReceiveLocation[Sampel Koordinat Baru Diterima]
    ReceiveLocation --> EvalMovement[Evaluasi MovementClassifier]
    
    EvalMovement --> CheckMoving{Kecepatan > 0.5 m/s ATAU Jarak > 10m?}
    CheckMoving -- Ya --> SetMoving[Tetapkan Mode: MOVING<br/>Reset Timer Diam]
    SetMoving --> SetIntervalMoving[Interval: 30 Detik, Min Distance: 10m]
    
    CheckMoving -- Tidak --> CheckTime{Durasi Diam >= 3 Menit?}
    CheckTime -- Tidak --> KeepMoving[Tetap Mode MOVING<br/>Toleransi Waktu Berjalan]
    KeepMoving --> SetIntervalMoving
    CheckTime -- Ya --> SetStationary[Tetapkan Mode: STATIONARY]
    SetStationary --> SetIntervalStat[Interval: 300 Detik / 5 Menit, Min Distance: 0m]
    
    SetIntervalMoving --> CheckIntervalChange{Interval Berubah?}
    SetIntervalStat --> CheckIntervalChange
    CheckIntervalChange -- Ya --> UpdateGPS[Perbarui Konfigurasi FusedLocationProviderClient]
    CheckIntervalChange -- Tidak --> PassToSync
    UpdateGPS --> PassToSync[Kirim Titik ke DefaultSyncManager]
    
    PassToSync --> QueueSQLite[(Simpan di Antrean SQLite)]
    QueueSQLite --> CheckNetwork{Koneksi Internet Aktif?}
    CheckNetwork -- Tidak --> StateOffline[Perbarui State: Offline]
    CheckNetwork -- Ya --> SyncProcess[Ambil 1 Sampel Paling Mutakhir]
    SyncProcess --> SendServer[Kirim Koordinat ke Peladen]
    SendServer --> ClearQueue[Hapus Seluruh Antrean SQLite]
    ClearQueue --> StateSuccess[Perbarui State: Success / Idle]
```

### 4.2 Diagram Sekuens Pembuatan dan Pemindaian Kode QR

```mermaid
sequenceDiagram
    autonumber
    actor Target as Jemaah (Target)
    participant UI_Target as QrShareScreen & VM
    participant Server as Cloud Functions (tokenService)
    participant DB as Cloud Firestore
    actor Tracker as Kerabat (Tracker)
    participant UI_Tracker as QrScanScreen & VM

    Target->>UI_Target: Buka Menu "Bagikan Lokasi Saya"
    UI_Target->>Server: generatePairingToken(targetUid, lastKnownLocation)
    Server->>DB: Periksa Batas Permintaan (Maks 3 per 15 Menit)
    Server->>DB: Simpan pairing_tokens (Token 128-bit, Status PENDING, Exp 300s)
    Server-->>UI_Target: Respon Token (tokenId, payload URI, validity 300s)
    UI_Target->>UI_Target: Render QrCodeCanvas & Mulai Ticker Hitung Mundur

    Tracker->>UI_Tracker: Buka Menu "Pindai Kode Keluarga"
    Tracker->>UI_Tracker: Arahkan Kamera ke Layar Target
    UI_Tracker->>UI_Tracker: Parse URI hajj2027://pair?t=...&u=...
    UI_Tracker->>Server: claimPairingToken(tokenId, trackerUid, labelHubungan)
    
    rect rgb(240, 248, 255)
        Note over Server,DB: Transaksi Database Atomik (Firestore RunTransaction)
        Server->>DB: Baca pairing_tokens(tokenId)
        Server->>Server: Validasi: Token Ada, PENDING, Waktu <= expires_at
        Server->>DB: Ubah Status Token Menjadi CLAIMED
        Server->>DB: Buat Dokumen tracking_relations (Status ACTIVE)
    end
    
    Server-->>UI_Tracker: Konfirmasi Sukses & Kirim Lokasi Terkini Target
    UI_Tracker->>Tracker: Tampilkan Posisi Anggota Keluarga di Peta
    Target->>UI_Target: Tekan "Selesai" untuk Menutup Layar QR
```

### 4.3 State Diagram Siklus Hidup Pembagian QR Code

```mermaid
stateDiagram-v2
    [*] --> Idle: Buka Tab Bagikan QR
    Idle --> Loading: Panggil generateNewQrToken()
    Loading --> Ready: Token Diterbitkan Peladen (200 OK)
    Loading --> Error: Gagal Jaringan / Rate Limit (429)
    
    Ready --> Ready: Ticker 1 Detik Berjalan (Sisa > 60 Detik, Teks Biru)
    Ready --> Ready: Ticker 1 Detik Berjalan (Sisa <= 60 Detik, Teks Merah)
    Ready --> Expired: Sisa Waktu = 0 Detik (5 Menit Terlewati)
    Ready --> Idle: Pengguna Menekan "Selesai" / Kembali
    
    Expired --> Loading: Pengguna Menekan "Buat Kode Baru"
    Error --> Loading: Pengguna Menekan "Coba Lagi"
```

---

## 5. Keamanan, Privasi, dan Kepatuhan Sistem

Fitur pelacakan keluarga dirancang dengan kepatuhan tinggi terhadap regulasi perlindungan data pribadi dan privasi lokasi:

1. **Pencegahan Pemakaian Ulang Kode (*Anti-Replay Guarantee*)**  
   Penyambungan diverifikasi di dalam transaksi basis data terisolasi. Setelah token berstatus `CLAIMED`, token tersebut tidak dapat digunakan kembali oleh perangkat lain. Hal ini mencegah penyadapan kode QR oleh pihak ketiga yang berada di sekitar jemaah.
2. **Pencabutan Izin Mandiri (*Instant Revoke Consent*)**  
   Jemaah pemegang perangkat target dapat melihat daftar siapa saja yang berhak memantau lokasinya melalui menu persetujuan. Jemaah dapat mencabut izin pemantau tertentu kapan saja. Fungsi `revokeTrackingAccess` mengubah status relasi menjadi `REVOKED`, dan peladen langsung memblokir akses pembacaan koordinat bagi pihak tersebut.
3. **Validasi Otoritas Pengiriman Koordinat**  
   Endpoint pembaruan koordinat (`syncLocations`) memeriksa kesesuaian antara identitas token otentikasi (`callerUid`) dengan `user_id` pada payload koordinat. Setiap upaya memperbarui koordinat atas nama akun lain akan ditolak dengan galat HTTP 403 (`INVALID_ARGUMENT`).
4. **Hak Penghapusan Data Permanen (*Right to be Forgotten*)**  
   Pengguna dapat menghapus seluruh data dirinya dari peladen melalui fungsi `purgeUserData`. Sistem menghapus dokumen lokasi mutakhir, riwayat relasi pelacakan, token pasangan, serta akun autentikasi Firebase milik pengguna secara permanen.
5. **Otentikasi Tanpa Hambatan Administratif**  
   Aplikasi menggunakan Firebase Anonymous Authentication sehingga jemaah lansia tidak dibebani keharusan mendaftarkan akun email atau mengingat kata sandi. Pengikatan identitas keluarga terjalin murni melalui pertemuan fisik dan pemindaian kode QR.

---

## 6. Pemetaan Komponen & Berkas Sumber

Tabel berikut memetakan setiap berkas kode sumber beserta tanggung jawab fungsionalnya dalam sistem pelacakan dan pembagian kode QR:

| Modul | Path Berkas | Peran dan Tanggung Jawab Utama |
| :--- | :--- | :--- |
| **Android Client** | `feature/tracking/.../service/LocationTrackingService.kt` | Foreground Service bertipe lokasi (Android 14+), pengelola FusedLocationProviderClient, pemancar koordinat, dan pengatur notifikasi status bar. |
| **Android Client** | `feature/tracking/.../domain/MovementClassifier.kt` | Klasifikasi kecepatan (> 0,5 m/s) dan jarak Haversine (> 10 m) untuk mengatur interval adaptif 30 detik (bergerak) sampai 5 menit (diam). |
| **Android Client** | `feature/tracking/.../sync/DefaultSyncManager.kt` | Manajer antrean offline SQLite dan transmisi data. Menerapkan pola *Data Minimization* dengan hanya mengirimkan 1 koordinat mutakhir saat jaringan pulih. |
| **Android Client** | `feature/tracking/.../ui/TrackingViewModel.kt` | State holder untuk navigasi tab pelacakan, orkestrasi pembuatan token QR, ticker hitung mundur 1 detik, klaim pemindaian, dan kendali layanan lokasi. |
| **Android Client** | `feature/tracking/.../ui/share/QrShareScreen.kt` | Layar antarmuka pembagian QR Code ramah lansia, menampilkan kanvas QR, hitung mundur dwwarna (biru/merah), dan ketentuan privasi eksplisit. |
| **Android Client** | `feature/tracking/.../ui/components/QrCodeCanvas.kt` | Komponen Compose Canvas untuk menggambar matriks QR berstandar ISO/IEC 18004 dan kontras tinggi menggunakan pustaka ZXing QRCodeWriter. |
| **Android Client** | `feature/tracking/.../ui/main/TrackingMainScreen.kt` | Hub navigasi utama modul pelacakan, memeriksa izin lokasi runtime, dan memicu inisialisasi layanan latar belakang. |
| **Android Client** | `core/network/.../dto/QrPayload.kt` | Objek data model dan parser URI skema `hajj2027://pair?t={tokenId}&u={targetUid}` dengan validasi parameter kueri. |
| **Backend** | `backend/functions/src/tokenService.ts` | Logika bisnis peladen: rate limiting 3 token per 15 menit, pembuatan token 128-bit, klaim token berstatus PENDING, verifikasi relasi, dan pencabutan izin. |
| **Backend** | `backend/functions/src/database.ts` | Operasi basis data Firestore, mengeksekusi transaksi atomik klaim token anti-replay, dan pengelolaan dokumen relasi pelacakan. |
| **Backend** | `backend/functions/src/index.ts` | Definisi endpoint Cloud Functions berbasis HTTPS untuk operasi token, klaim relasi, sinkronisasi lokasi, dan penghapusan data. |
