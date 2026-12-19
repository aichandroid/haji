# Rencana Penambahan Fitur Aplikasi Panduan Haji 2027

Dokumen ini memuat spesifikasi rencana penambahan fitur pelengkap berdasarkan kebutuhan nyata jemaah haji Indonesia di lapangan. Seluruh fitur dirancang dengan prinsip utama: **offline-first**, **ramah lansia (kontras tinggi, teks besar, alur singkat)**, dan **tanpa dependensi eksternal yang membebani perangkat**.

---

## 1. Daftar Kontak Darurat Kloter & Maktab (Offline)

### Latar Belakang Masalah
Jemaah lansia sering kebingungan atau panik ketika terpisah dari rombongan dan tidak mengingat nomor telepon petugas kloter. Buku saku fisik sering tertinggal di pemondokan atau rusak terkena air.

### Spesifikasi Kebutuhan Fungsional
1. **Penyimpanan Lokal Mandiri:**
   - Menyimpan data kontak penting tingkat rombongan:
     - Ketua Kloter (TPHI)
     - Pembimbing Ibadah (TPIHI)
     - Dokter / Paramedis Kloter (TKHI)
     - Ketua Rombongan (Karom) dan Ketua Regu (Karu)
     - Nomor Maktab / Sektor Pemondokan
   - Menyediakan nomor darurat bawaan (*preloaded*):
     - Hotline Perlindungan Jemaah (PPIH Arab Saudi)
     - Pos Kesehatan Indonesia di Makkah dan Madinah
     - Layanan Darurat Ambulans Arab Saudi (997) dan Polisi (999)
2. **Aksi Panggilan & Pesan Cepat:**
   - Tombol panggil telepon langsung (`Intent.ACTION_DIAL`) dengan nomor terisi otomatis.
   - Tombol kirim pesan WhatsApp lokal (`Intent.ACTION_VIEW` ke tautan `https://wa.me/...`) yang memuat format pesan darurat siap kirim (menyertakan nama jemaah dan nomor maktab).
3. **Penyusunan Formulir Sederhana:**
   - Input nomor dapat dibantu oleh keluarga atau pembimbing saat masa persiapan keberangkatan.
   - Tersimpan persisten di penyimpanan lokal (Room Database atau SharedPreferences).

---

## 2. Rujukan Cepat Larangan Ihram & Tabel Dam/Fidyah

### Latar Belakang Masalah
Di tengah pelaksanaan ibadah di Tanah Suci, jemaah kerap dilanda keraguan hukum fiqih secara mendadak (misalnya: memakai minyak angin beraroma, kuku patah yang terpotong, atau memakai masker/penutup wajah). Jemaah membutuhkan jawaban cepat dan praktis mengenai status pelanggaran serta konsekuensi tebusannya.

### Spesifikasi Kebutuhan Fungsional
1. **Katalog Larangan Ihram Berdasarkan Kategori:**
   - Khusus Laki-laki (menutup kepala menempel, pakaian berjahit/membentuk lekuk tubuh).
   - Khusus Perempuan (menutup wajah/cadar, sarung tangan).
   - Berlaku untuk Keduanya (memotong kuku, mencukur rambut/bulu, memakai wewangian, membunuh hewan buruan, akad nikah, hubungan suami-istri).
2. **Tabel Ringkas Konsekuensi Dam & Fidyah:**
   - Menjelaskan jenis tebusan secara berurutan dan realistis:
     - Fidyah pilihan (*Takhyir & Taqdir*): Puasa 3 hari, memberi makan 6 orang miskin, atau menyembelih seekor kambing.
     - Dam tertib (*Tartib & Ta'dil*): Tingkatan dam untuk pelanggaran berat haji tamattu'/qiran atau meninggalkan wajib haji.
3. **Pencarian Cepat & Desain Visual:**
   - Terintegrasi dengan mesin pencarian lokal (`GuideSearchDao`).
   - Kartu panduan ringkas dengan tag status warna jelas untuk membedakan antara larangan yang disengaja vs tidak disengaja/lupa.

---

## 3. Kumpulan Doa & Zikir Mandiri (Katalog Doa Terpadu)

### Latar Belakang Masalah
Saat ini bacaan doa dan zikir tersebar di dalam sub-poin kegiatan per hari. Saat jemaah berada di luar jadwal hari H (misalnya saat iktikaf di Masjidil Haram, perjalanan bus antarkota, atau ziarah Madinah), jemaah kesulitan mencari teks doa yang dibutuhkan.

### Spesifikasi Kebutuhan Fungsional
1. **Katalog Doa Tematik:**
   - Menghimpun seluruh doa dari berkas data utama (`content_v1.0.0.json`) ke dalam satu layar daftar doa mandiri:
     - Doa Safar & Perjalanan (keluar rumah, naik kendaraan, niat di miqat).
     - Doa Thawaf & Sa'i (bacaan talbiah, zikir tiap putaran, doa di antara Rukun Yamani dan Hajar Aswad, doa bukit Safa-Marwah).
     - Doa Minum Air Zamzam.
     - Kumpulan Zikir Hari Arafah (doa wukuf terbaik).
     - Zikir Melontar Jumrah.
     - Doa Ziarah Kota Madinah dan Raudhah.
2. **Tampilan Teks Aksesibel Lansia:**
   - Huruf Arab berharakat jelas dengan font khusus (Amiri Quran ukuran 24-28sp).
   - Transliterasi Latin untuk jemaah yang belum lancar membaca huruf Arab.
   - Terjemahan bahasa Indonesia resmi Kementerian Agama RI.
3. **Fitur Mode Bacaan:**
   - Tombol pengatur ukuran huruf (sedang, besar, sangat besar).
   - Fitur simpan doa favorit / penanda bacaan terakhir untuk akses cepat dengan satu ketukan.

---

## 4. Prioritas & Rencana Implementasi Bertahap

| Fitur | Prioritas | Dampak Pengguna | Kompleksitas Teknis | Modul Terdampak |
| --- | --- | --- | --- | --- |
| **Kumpulan Doa & Zikir Mandiri** | Tinggi | Mengurangi kerepotan membawa buku doa fisik | Rendah (Data JSON sudah tersedia di aplikasi) | `:feature:guide`, `:core:model` |
| **Daftar Kontak Darurat Kloter** | Tinggi | Penyelamat darurat saat terpisah dari rombongan | Rendah-Sedang (Room Table + Android Intent) | `:feature:settings` / `:feature:guide` |
| **Rujukan Larangan Ihram & Dam** | Sedang | Kepastian hukum fiqih instan | Rendah-Sedang (Struktur data konten JSON baru) | `:feature:guide`, `:core:model` |

---
*Catatan Perancangan: Seluruh fitur di atas tidak memerlukan koneksi internet, tidak membutuhkan akun login tambahan, dan bebas dari iklan atau pelacak analitik pihak ketiga.*
