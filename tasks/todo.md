# Daftar Tugas: Navigasi Panah Jarak Dekat untuk Pelacakan Keluarga

## Tugas 1: Tombol Navigasi Panah Bersyarat di Kartu Keluarga

**Description:** Menambahkan tombol "Navigasi Panah Spasial" pada komponen kartu keluarga (`TrackedPersonCard`) di dalam `TrackedFamilyScreen.kt`. Tombol diberi logika kondisional: berstatus aktif jika `person.distanceMeters != null && person.distanceMeters <= 500f`, dan berstatus nonaktif (berwarna abu-abu) dengan pesan informasi jika jarak lebih dari 500 meter atau koordinat GPS belum tersedia. Menghubungkan klik tombol ke callback `onNavigateToCompass(person)`.

**Acceptance criteria:**
- [x] Tombol "Navigasi Panah Spasial" tampil di setiap kartu anggota keluarga pada `TrackedFamilyScreen`.
- [x] Tombol dalam keadaan aktif (bisa diklik) jika dan hanya jika `distanceMeters <= 500f`.
- [x] Tombol dalam keadaan nonaktif (disabled) jika `distanceMeters > 500f` atau `distanceMeters == null`, disertai teks info: "Hanya aktif jika jarak < 500 m".
- [x] Parameter callback `onNavigateToCompass: (TrackedPersonItem) -> Unit` diteruskan dari `TrackedFamilyScreen` ke `TrackedPersonCard`.

**Verification:**
- [x] Tests pass: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Build succeeds: `./gradlew :feature:tracking:assembleDebug`
- [x] Manual check: Pastikan tampilan kartu keluarga merender tombol secara rapi sesuai standar aksesibilitas lansia (tinggi tombol minimal 48dp).

**Dependencies:** None

**Files likely touched:**
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/family/TrackedFamilyScreen.kt`

**Estimated scope:** Small (1 file)

---

## Tugas 2: Unit Test Validasi Jarak dan Status Tombol

**Description:** Menulis unit test untuk memverifikasi logika ambang batas 500 meter, pemformatan jarak, dan penentuan status aktif/nonaktif tombol navigasi panah pada berbagai variasi data lokasi (jarak 0m, 250m, 500m, 501m, 1200m, serta kondisi lokasi kosong/null).

**Acceptance criteria:**
- [x] Pengujian memastikan kondisi jarak <= 500 meter menghasilkan status aktif.
- [x] Pengujian memastikan kondisi jarak > 500 meter atau null menghasilkan status nonaktif.
- [x] Pengujian memastikan teks keterangan jarak dan peringatan terformat dengan benar.

**Verification:**
- [x] Tests pass: `./gradlew :feature:tracking:testDebugUnitTest --tests "*DistanceGatingTest*"`
- [x] Build succeeds: `./gradlew :feature:tracking:assembleDebug`

**Dependencies:** Tugas 1

**Files likely touched:**
- `feature/tracking/src/test/java/com/haji2027/feature/tracking/ui/family/TrackedFamilyScreenTest.kt`

**Estimated scope:** Small (1 file)

---

## Checkpoint: Fase 1 (Fondasi dan Validasi Tombol)
- [x] Seluruh unit test kartu dan ambang batas jarak lulus: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Build modul tracking bersih tanpa error kompilasi.

---

## Tugas 3: State Navigasi Kompas Keluarga dan Pengatur Polling Cepat

**Description:** Menambahkan tab navigasi `FAMILY_COMPASS` pada `TrackingTab` di `TrackingUiState.kt` beserta field penampung target yang sedang dipandu (`activeCompassTarget: TrackedPersonItem?`). Menambahkan fungsi di `TrackingViewModel.kt` untuk berpindah ke mode kompas keluarga, memulai siklus polling cepat tiap 5 detik untuk target tersebut, dan mengembalikan interval polling ke 15 detik saat keluar dari mode kompas.

**Acceptance criteria:**
- [x] `TrackingTab.FAMILY_COMPASS` terdaftar di `TrackingUiState.kt`.
- [x] `TrackingViewModel` menyediakan fungsi `openFamilyCompass(person: TrackedPersonItem)` dan `closeFamilyCompass()`.
- [x] Siklus polling berpindah menjadi tiap 5 detik khusus saat `currentTab == TrackingTab.FAMILY_COMPASS`, lalu kembali ke 15 detik saat kembali ke `TRACKED_FAMILY`.
- [x] Koordinat target dan jarak terus diperbarui secara dinamis saat polling menerima koordinat baru.

**Verification:**
- [x] Tests pass: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Build succeeds: `./gradlew :feature:tracking:assembleDebug`

**Dependencies:** Tugas 1

**Files likely touched:**
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/TrackingUiState.kt`
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/TrackingViewModel.kt`

**Estimated scope:** Small (2 files)

---

## Tugas 4: Unit Test Siklus Polling dan State ViewModel

**Description:** Membuat unit test untuk `TrackingViewModel` guna memvalidasi perubahan state saat membuka dan menutup mode kompas keluarga, serta memastikan interval polling dipercepat dan dikembalikan ke kondisi normal sesuai alur navigasi.

**Acceptance criteria:**
- [x] Pengujian memverifikasi `openFamilyCompass` memperbarui `currentTab` dan `activeCompassTarget`.
- [x] Pengujian memverifikasi `closeFamilyCompass` mengembalikan tab ke `TRACKED_FAMILY` dan mengosongkan target aktif.
- [x] Pengujian memverifikasi pembaruan lokasi target tetap memperbarui jarak dan koordinat di `activeCompassTarget`.

**Verification:**
- [x] Tests pass: `./gradlew :feature:tracking:testDebugUnitTest --tests "*TrackingViewModelTest*"`
- [x] Build succeeds: `./gradlew :feature:tracking:assembleDebug`

**Dependencies:** Tugas 3

**Files likely touched:**
- `feature/tracking/src/test/java/com/haji2027/feature/tracking/ui/TrackingViewModelTest.kt`

**Estimated scope:** Small (1 file)

---

## Checkpoint: Fase 2 (State dan Logika Polling)
- [x] Unit test ViewModel lulus pengujian penuh.
- [x] Pengaturan waktu polling 5 detik terbukti terisolasi pada mode kompas.

---

## Tugas 5: Komponen Antarmuka Layar Belah (FamilyCompassScreen)

**Description:** Membangun antarmuka layar belah `FamilyCompassScreen.kt` di dalam `feature/tracking/ui/compass/`. Separuh atas merender jarum panah kompas berputar (`RotatingCompassArrow`), pembacaan jarak meter ukuran besar, indikator akurasi sinyal, dan waktu pembaruan terakhir. Separuh bawah merender radar spasial visual (lingkaran konsentris 100m, 250m, 500m yang memetakan posisi pelacak dan target secara proporsional) serta tombol aksi langsung "Buka Rute di Google Maps".

**Acceptance criteria:**
- [x] `FamilyCompassScreen` terbagi rapi menjadi dua zona proporsional (separuh atas untuk jarum kompas arah, separuh bawah untuk radar jarak spasial).
- [x] Separuh atas menampilkan arah panah dinamis, nama anggota keluarga, jarak meter besar, dan status akurasi.
- [x] Separuh bawah menampilkan kanvas radar jarak dan tombol aksi "Buka Rute di Google Maps" yang memanggil `GoogleMapsNavigationHelper`.
- [x] Dilengkapi bilah judul (*TopAppBar*) dengan tombol kembali yang ramah lansia.

**Verification:**
- [x] Tests pass: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Build succeeds: `./gradlew :feature:tracking:assembleDebug`
- [x] Manual check: Periksa keterbacaan tipografi dan kontras warna (WCAG AAA) pada kedua bagian layar.

**Dependencies:** Tugas 3

**Files likely touched:**
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/compass/FamilyCompassScreen.kt`
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/compass/SpatialRadarCanvas.kt`
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/compass/SpatialMath.kt`
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/compass/RotatingFamilyCompassArrow.kt`
- `feature/tracking/src/test/java/com/haji2027/feature/tracking/ui/compass/SpatialMathTest.kt`

**Estimated scope:** Medium (4 files)

---

## Tugas 6: Integrasi Sensor Orientasi dan Rute di TrackingMainScreen

**Description:** Mengintegrasikan `FamilyCompassScreen` ke dalam alur antarmuka `TrackingMainScreen.kt`. Mengaktifkan sensor orientasi perangkat saat layar kompas keluarga dibuka untuk memutar panah penunjuk arah secara akurat sesuai hadap fisik pengguna. Menangani interaksi `BackHandler` agar kembali ke `TrackingTab.TRACKED_FAMILY`.

**Acceptance criteria:**
- [x] Saat `uiState.currentTab == TrackingTab.FAMILY_COMPASS`, `TrackingMainScreen` menampilkan `FamilyCompassScreen`.
- [x] Sensor orientasi perangkat aktif saat layar dibuka dan dihentikan saat layar ditutup.
- [x] Menekan tombol kembali fisik maupun tombol di antarmuka berhasil menutup mode kompas dan kembali ke daftar keluarga.
- [x] Panggilan dari `TrackedFamilyScreen` (ketika tombol ditekan) memicu perpindahan ke layar kompas keluarga ini.

**Verification:**
- [x] Tests pass: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Build succeeds: `./gradlew :app:assembleDebug`

**Dependencies:** Tugas 1, Tugas 3, Tugas 5

**Files likely touched:**
- `feature/tracking/src/main/java/com/haji2027/feature/tracking/ui/main/TrackingMainScreen.kt`

**Estimated scope:** Small (1 file)

---

## Checkpoint: Fase 3 & Final
- [x] Seluruh unit test proyek berhasil dijalankan: `./gradlew :feature:tracking:testDebugUnitTest`
- [x] Seluruh artefak APK debug berhasil dikompilasi: `./gradlew :app:assembleDebug`
- [x] Alur navigasi panah dari daftar keluarga hingga layar belah terverifikasi berfungsi menyeluruh.
