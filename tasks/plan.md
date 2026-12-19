# Rencana Implementasi: Navigasi Panah Jarak Dekat untuk Pelacakan Keluarga

## Ringkasan Proyek
Menambahkan tombol navigasi panah spasial pada kartu keluarga yang dilacak di `TrackedFamilyScreen`. Tombol hanya aktif jika jarak antara pelacak dengan target berada pada rentang 500 meter ke bawah. Saat tombol ditekan, aplikasi membuka layar navigasi belah (*split-screen*) dengan jarum kompas berputar di separuh atas dan radar posisi spasial di separuh bawah, disertai peningkatan frekuensi sinkronisasi lokasi menjadi tiap 5 detik.

## Keputusan Arsitektur
1. **Evaluasi Jarak Bersyarat (Distance Gating di UI):**
   Evaluasi `distanceMeters <= 500f` dijalankan langsung pada level rendering `TrackedPersonCard`. Jika jarak lebih dari 500 meter atau koordinat belum valid, tombol tetap ditampilkan dalam kondisi nonaktif (*disabled*, warna abu-abu) disertai teks keterangan informatif agar jemaah memahami alasan tombol belum dapat ditekan.
2. **Navigasi Internal Berbasis State (TrackingTab):**
   Memperluas `TrackingTab` dengan menambahkan `FAMILY_COMPASS` dan menyimpan `activeCompassTarget: TrackedPersonItem?` di dalam `TrackingUiState`. Pola ini konsisten dengan arsitektur navigasi state yang sudah berjalan di `TrackingMainScreen`.
3. **Pengelolaan Frekuensi Polling Dinamis:**
   Frekuensi polling ditingkatkan menjadi tiap 5 detik hanya ketika `TrackingTab.FAMILY_COMPASS` sedang aktif melalui `LaunchedEffect` atau coroutine scoped pada ViewModel. Begitu pengguna kembali ke daftar keluarga, siklus polling otomatis turun kembali ke interval standar 15 detik untuk menghemat baterai.
4. **Antarmuka Layar Belah Tanpa Ketergantungan Berat:**
   Menghindari penambahan dependensi Google Maps Compose SDK baru agar aplikasi tetap ringan. Separuh atas menampilkan jarum panah berputar dinamis berbasis Canvas sensor orientasi, sedangkan separuh bawah menampilkan radar jarak spasial interaktif dengan tombol pintas membuka rute navigasi jalan kaki Google Maps eksternal.

---

## Daftar Tugas

### Fase 1: Fondasi dan Tombol Bersyarat di Kartu Keluarga
- [x] **Tugas 1:** Menambahkan tombol navigasi panah bersyarat (< 500 m) pada `TrackedFamilyScreen.kt`.
- [x] **Tugas 2:** Menambahkan unit test logika validasi jarak 500 meter dan formatting status tombol.

### Titik Periksa 1 (Fase 1)
- [x] Seluruh unit test kartu dan logika jarak lulus pengujian: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Tombol nonaktif ketika jarak > 500 m atau null, dan aktif ketika jarak <= 500 m.

### Fase 2: Pengelolaan State dan Polling Cepat (ViewModel)
- [x] **Tugas 3:** Menambahkan `TrackingTab.FAMILY_COMPASS`, target aktif, dan penyesuaian polling 5 detik di `TrackingViewModel.kt`.
- [x] **Tugas 4:** Menambahkan unit test `TrackingViewModel` untuk siklus polling cepat dan navigasi kompas keluarga.

### Titik Periksa 2 (Fase 2)
- [x] Unit test ViewModel lulus: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Polling 5 detik aktif hanya saat berada di tab kompas keluarga.

### Fase 3: Antarmuka Navigasi Layar Belah
- [x] **Tugas 5:** Membangun komponen layar belah `FamilyCompassScreen.kt` (jarum kompas atas dan radar/peta bawah).
- [x] **Tugas 6:** Mengintegrasikan `FamilyCompassScreen` ke dalam `TrackingMainScreen.kt` dengan penanganan sensor orientasi dan tombol kembali.

### Titik Periksa 3 (Fase 3 & Selesai)
- [x] Kompilasi dan seluruh unit test proyek berhasil: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Seluruh artefak APK debug berhasil dikompilasi: `./gradlew :app:assembleDebug`
- [x] Alur navigasi dari daftar keluarga ke layar kompas dan kembali berfungsi mulus.

---

## Tabel Risiko dan Mitigasi
| Risiko | Tingkat | Strategi Mitigasi |
| :--- | :--- | :--- |
| GPS melompat di sekitar gedung tinggi Mekkah | Sedang | Tampilkan nilai akurasi GPS (± meter) dan redam pergerakan sudut panah dengan interpolasi sirkular `shortestAngleDiff`. |
| Peningkatan panas perangkat akibat polling 5 detik | Sedang | Batasi polling 5 detik hanya ketika layar kompas aktif. Turunkan kembali ke 15 detik seketika saat layar ditutup. |
| Koneksi data keluarga terputus di tengah navigasi | Rendah | Beri penanda visual "Posisi X detik lalu" dan peringatan khusus jika data tidak terbarui lebih dari 60 detik. |

## Pertanyaan Terbuka
- Apakah perlu menambahkan getaran haptik singkat saat jarak target melintasi batas 50 meter (tanda jemaah sudah sangat dekat)?
