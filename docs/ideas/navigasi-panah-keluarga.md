# Navigasi Panah Jarak Dekat untuk Pelacakan Keluarga

## Problem Statement
Bagaimana kita dapat membantu jemaah dalam satu regu saling mendekat dan berkumpul kembali secara cepat di kerumunan haji tanpa harus membaca peta rute yang rumit?

## Recommended Direction
Fitur navigasi panah spasial jarak dekat terintegrasi pada layar pelacakan keluarga (`TrackedFamilyScreen`).

1. **Status Tombol Bersyarat (Distance Gating):**
   Tombol navigasi panah pada kartu keluarga tetap tampil namun berstatus nonaktif (warna abu-abu) dengan label jarak jika posisi target berada di atas 500 meter. Tombol aktif otomatis saat jarak terhitung 500 meter atau lebih dekat.
2. **Tampilan Layar Belah (Split-Screen Navigation):**
   Saat tombol ditekan, aplikasi membuka antarmuka khusus:
   - Separuh atas: Jarum kompas berputar (`RotatingCompassArrow`) penunjuk arah langsung dan jarak meter waktu nyata.
   - Separuh bawah: Peta mini terfokus yang menampilkan posisi kedua jemaah.
3. **Pembaruan Data Cepat:**
   Frekuensi sinkronisasi lokasi meningkat otomatis menjadi tiap 5 detik hanya selama layar navigasi ini aktif, lalu kembali ke interval normal (15 detik) saat layar ditutup.

## Key Assumptions to Validate
- [ ] Akurasi GPS di area padat cukup stabil untuk menjaga arah panah tetap konsisten (validasi: gunakan filter perata titik `GpsAveragingEngine`).
- [ ] Jaringan seluler mampu melayani polling 5 detik tanpa pemutusan sambungan berulang (validasi: pasang penanda batas waktu 10 detik dengan pesan peringatan jika data usang).
- [ ] Antarmuka layar belah tidak membebani memori ponsel berspesifikasi rendah (validasi: uji performa rendering peta pada perangkat kelas entri).

## MVP Scope
- Tombol navigasi panah bersyarat (< 500 meter) pada kartu anggota keluarga di `TrackedFamilyScreen`.
- Layar navigasi keluarga dengan jarum kompas panah di separuh atas dan Google Maps mini di separuh bawah.
- Peningkatan frekuensi polling menjadi 5 detik khusus saat layar navigasi aktif.
- Penanda status data: waktu pembaruan terakhir (misal: "Posisi 8 dtk lalu") dan peringatan kalibrasi kompas.

## Not Doing (and Why)
- **Navigasi belokan demi belokan (Turn-by-turn routing):** Dihindari karena trotoar kerumunan jemaah haji dan sekat tenda Mina tidak terpetakan oleh rute jalan raya resmi Google Maps.
- **Mode panduan AR kamera:** Ditinggalkan untuk menjaga konsumsi baterai dan mencegah perangkat menjadi terlalu panas di lapangan.
- **Kompas aktif untuk jarak > 500 meter:** Garis lurus pada jarak jauh tidak efektif dan berisiko membimbing jemaah menabrak blok pemondokan atau jalur jalan yang ditutup.

## Open Questions
- Apakah perlu tombol pintas panggil darurat (telepon/WhatsApp) langsung di dalam layar navigasi belah tersebut jika kedua pihak saling tidak menemukan?
