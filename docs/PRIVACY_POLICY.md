# Kebijakan Privasi - Panduan Haji 2027

**Terakhir diperbarui:** 26 Desember 2026

Kebijakan Privasi ini menjelaskan cara aplikasi **Panduan Haji 2027** (`com.petunjukhaji.app`) mengelola informasi saat Anda menggunakan fitur panduan ibadah, penanda tempat, maupun pelacakan lokasi keluarga. Aplikasi ini gratis sepenuhnya, bebas iklan, bebas SDK analitik pelacakan iklan, dan tidak menyediakan pembelian dalam aplikasi.

## 1. Informasi yang Kami Kelola

### 1.1 Data yang Disimpan Secara Lokal di Perangkat Anda
Secara bawaan, aplikasi dapat digunakan secara penuh tanpa pendaftaran akun, email, nomor ponsel, maupun NIK. Data berikut disimpan hanya di ruang penyimpanan privat aplikasi pada perangkat Anda (`MODE_PRIVATE` dengan pencadangan Android dinonaktifkan / `allowBackup="false"`) dan tidak diunggah ke server pengembang:

- **Progres Ceklis Manasik:** Status penyelesaian langkah-langkah ibadah pada 10 tahapan manasik (basis data Room lokal).
- **Daftar Doa Saya:** Judul dan isi doa pribadi maupun doa sunah pilihan untuk wukuf di Arafah (basis data Room lokal).
- **Tempat Saya:** Nama lokasi, kategori (Pintu, Hotel, Tenda, Bus), catatan singkat, serta koordinat yang Anda tandai secara manual (basis data Room lokal).
- **Profil Jemaah dan Kontak Kloter:** Nama lengkap jemaah, nomor maktab, serta nomor telepon petugas kloter (TPHI, TPIHI, TKHI, Karom, Karu, dan Maktab) yang Anda isi sendiri untuk mempermudah panggilan dan pembuatan pesan bantuan darurat via WhatsApp.
- **Daftar Keluarga Terpantau dan Antrean Lokasi Offline:** Daftar anggota keluarga yang terhubung melalui kode QR serta antrean sementara koordinat (maksimal 50 titik) saat sinyal internet terputus.

### 1.2 Data yang Diproses Saat Anda Mengaktifkan Fitur Lacak Keluarga
Jika Anda secara sukarela mengetuk dan mengaktifkan fitur **Lacak Keluarga**:

- **Identitas Perangkat Anonim (Firebase Anonymous Authentication):** Aplikasi membuat pengenal sesi acak (`UID`) tanpa meminta nama asli, email, kata sandi, ataupun nomor telepon.
- **Lokasi GPS Latar Depan dan Latar Belakang (`ACCESS_FINE_LOCATION` dan `ACCESS_COARSE_LOCATION`):** Ketika Layanan Lokasi Anda aktifkan setelah menyetujui dialog Pengungkapan Akses Lokasi, layanan latar depan (`FOREGROUND_SERVICE_LOCATION` dengan notifikasi status yang selalu terlihat) memperbarui koordinat dan tingkat akurasi GPS Anda secara berkala, termasuk saat layar ponsel mati atau aplikasi berjalan di latar belakang, lalu mengirimkannya melalui sambungan terenkripsi HTTPS ke server Firebase.
- **Token Pasangan QR dan Label Hubungan:** Kode token sementara (berlaku 5 menit, sekali pakai) serta nama panggilan yang diketik oleh pemindai QR (misalnya "Budi (Anak)") disimpan sementara untuk menautkan hak pantau lokasi antar-perangkat.

### 1.3 Izin Kamera (`CAMERA`)
Izin kamera hanya diminta saat Anda memilih tab **Pindai Kamera** di menu Pindai QR Keluarga untuk membaca kode QR di layar ponsel anggota keluarga menggunakan **Google ML Kit Barcode Scanning** secara langsung di perangkat. Foto atau video kamera tidak pernah direkam, disimpan, maupun diunggah ke server.

### 1.4 Informasi yang Tidak Kami Kumpulkan
Aplikasi ini **tidak** mengakses, membaca, maupun mengumpulkan kontak buku telepon Anda, riwayat panggilan, SMS, berkas foto/galeri, daftar aplikasi terpasang lain, maupun data keuangan atau kartu pembayaran. Aplikasi juga tidak meminta izin mikrofon; audio bacaan doa diputar dari berkas MP3 bawaan aplikasi secara lokal tanpa mengunggah atau merekam apa pun.

## 2. Tujuan Penggunaan Data

Data yang diproses hanya digunakan untuk fungsi utama aplikasi:

1. Menampilkan panduan tahapan manasik, penanda waktu kalender Hijriah, dan progres amalan Anda secara offline.
2. Menyimpan tempat penting dan menghitung arah serta jarak kompas di perangkat tanpa peta online.
3. Menghubungkan perangkat jemaah dan anggota keluarga lewat kode QR sekali pakai agar posisi jemaah dapat dipantau selama di Tanah Suci.
4. Menyiapkan pesan bantuan darurat ke petugas kloter atau keluarga melalui aplikasi WhatsApp/Telepon yang Anda pilih sendiri.

## 3. Layanan Pihak Ketiga dan Tautan Eksternal

Kami **tidak menjual, menyewakan, atau membagikan** data pengguna untuk keperluan iklan ataupun pemasaran. Layanan pihak ketiga yang terintegrasi secara teknis adalah:

- **Google Firebase (Anonymous Auth, Cloud Firestore, dan Cloud Functions):** Menangani pengenal anonim perangkat, pertukaran token kode QR, relasi izin keluarga, dan koordinat GPS terkini selama fitur pelacakan diaktifkan. Pembacaan lokasi dibatasi pada pemilik `UID` dan perangkat keluarga yang memiliki relasi aktif sah sesuai aturan keamanan Firestore.
- **Google ML Kit Barcode Scanning:** Memproses deteksi kode QR secara lokal di perangkat ketika pemindai kamera dibuka.
- **Layanan Lokasi dan Geocoder Android (`FusedLocationProvider` / `Geocoder`):** Mengambil titik koordinat perangkat dan menerjemahkan koordinat keluarga menjadi alamat jalan agar mudah dibaca jemaah dan kerabat.
- **Tautan Eksternal (Google Maps, WhatsApp, dan Aplikasi Telepon):** Koordinat atau nomor kontak hanya diserahkan ke aplikasi pihak ketiga tersebut ketika Anda menekan tombol buka rute, kirim pesan WhatsApp, atau telepon secara langsung.
- **Pembaruan Materi Manasik (OTA):** Aplikasi dapat memeriksa pembaruan teks materi manasik JSON terverifikasi SHA-256 ke server statis HTTPS `https://unduh.panduanhaji2027.org/content/manifest.json` tanpa menyertakan identitas pribadi Anda.

## 4. Keamanan dan Retensi Data

- **Keamanan Pengiriman dan Penyimpanan:** Seluruh lalu lintas jaringan aplikasi mewajibkan koneksi terenkripsi HTTPS/TLS (`cleartextTrafficPermitted="false"`), fitur pencadangan awan Android otomatis dinonaktifkan (`allowBackup="false"`), dan pencatatan koordinat maupun token pada log aplikasi rilis dinonaktifkan melalui aturan R8/Proguard.
- **Masa Simpan:** Data lokal tetap tersimpan di perangkat Anda hingga Anda menghapusnya. Token QR kedaluwarsa dalam 5 menit. Data pelacakan di server dipertahankan hanya selama relasi aktif berjalan atau sampai musim haji berakhir, dan dapat dihapus seketika oleh Anda kapan saja.

## 5. Pengendalian Izin dan Penghapusan Data

Anda memiliki kendali penuh atas data Anda:

1. **Mencabut Izin Anggota Keluarga Seketika:** Buka tab **Lacak -> Siapa yang Melacak Saya**, lalu ketuk **Cabut Izin** pada nama anggota keluarga tertentu atau **Hentikan Semua Pelacakan**.
2. **Menghapus Seluruh Data Lokal dan Server di Aplikasi:**
   - Buka tab **Pengaturan**.
   - Ketuk tombol **Hapus Seluruh Data Saya** dan ikuti konfirmasi dua langkah (**Lanjutkan ke Konfirmasi** -> **Ya, Hapus Permanen**).
   - Tindakan ini menghapus permanen seluruh tempat tersimpan, ceklis manasik, daftar doa wukuf pribadi, profil dan kontak kloter, daftar keluarga terpantau, antrean koordinat, cache materi OTA, dokumen lokasi, permintaan lokasi, dan relasi di Cloud Firestore, serta akun sesi anonim Firebase Auth.
3. **Permintaan Penghapusan Bila Aplikasi Sudah Dicopot:**
   Jika Anda sudah menghapus pemasangan aplikasi dan ingin meminta verifikasi atau penghapusan sisa dokumen sesi anonim di server, kirim permintaan ke **aismu.developer@gmail.com** dengan menyertakan ID target pelacakan (bila masih tercatat pada perangkat keluarga) dan perkiraan tanggal terakhir fitur Lacak Keluarga digunakan. Permintaan akan diproses paling lambat dalam 7 hari kerja.

## 6. Batasan Usia Pengguna dan Kepatuhan Hukum

Aplikasi ini ditujukan bagi calon dan jemaah haji dewasa (usia 18 tahun ke atas) dan tidak ditujukan untuk mengumpulkan data pribadi anak di bawah umur. Pengelolaan data dalam aplikasi ini disusun untuk memenuhi ketentuan Undang-Undang Nomor 27 Tahun 2022 tentang Pelindungan Data Pribadi (UU PDP) dan Peraturan Pemerintah Nomor 17 Tahun 2025 tentang Tata Kelola Penyelenggaraan Sistem Elektronik dalam Pelindungan Anak (PP TUNAS).

## 7. Perubahan Kebijakan Privasi

Kami dapat memperbarui Kebijakan Privasi ini apabila terdapat penyesuaian fitur atau regulasi. Tanggal **Terakhir diperbarui** di bagian atas halaman menunjukkan versi terbaru yang berlaku.

## 8. Hubungi Kami

Untuk pertanyaan mengenai privasi atau permintaan penghapusan data:

- **Email:** aismu.developer@gmail.com
- **Pengembang:** aismu
- **Alamat:** Jl. Dr. Susilo no. 60 Bandar Lampung
