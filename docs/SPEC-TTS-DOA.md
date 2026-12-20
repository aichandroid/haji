# Spec: TTS Katalog Doa & Zikir (Audio Bundel Offline)

ASSUMPTIONS I'M MAKING:
1. "Kumpulan doa dan zikir" = `:feature:guide` doa katalog (`DoaCatalogScreen`, layar baca `DoaScreen`), 27 doa di `app/src/main/assets/doa_hajj_umrah.json`. Mode Fokus Wukuf (`UserDoa*`) eksplisit di luar scope.
2. Audio dibundel di APK (pre-generated), bukan cloud runtime — keputusan dari interview 2026-12-19 karena tidak ada TTS online gratis-unlimited yang layak.
3. Hanya teks Arab yang dibacakan; transliterasi/terjemah tidak.
4. Generator sekali pakai: script Node + Google Cloud TTS (project GCP yang sama dengan Firebase); hasil commit ke repo sebagai asset.
5. Playback pakai `android.media.MediaPlayer` bawaan — tanpa dependensi baru.
→ Koreksi sekarang atau saya lanjut dengan asumsi ini.

## Objective
Jemaah lansia bisa menekan tombol play pada doa Arab dan mendengarnya tanpa internet, tanpa download, tanpa kuota. Success = semua 27 doa punya audio, putar jalan di mode pesawat, APK naik ≤ 5 MB.

## Tech Stack
- Kotlin 2.0.21, Compose (sudah ada di `:feature:guide`).
- Audio: `assets/audio/doa/*.m4a` (AAC-LC mono 32 kbps, hasil TTS `ar-XA` WaveNet/Neural2).
- Playback: `android.media.MediaPlayer` (stdlib).
- Generator: Node 20 + `@google-cloud/text-to-speech` (dev-only, bukan dependensi app).

## Commands
- Build app: `./gradlew :app:assembleDebug`
- Unit test: `./gradlew test`
- Regenerate audio (saat teks Arab berubah): `GOOGLE_APPLICATION_CREDENTIALS=... node scripts/generate_doa_audio.mjs`

## Project Structure
- `app/src/main/assets/doa_hajj_umrah.json` → sumber teks Arab (id doa = nama file audio).
- `app/src/main/assets/audio/doa/<doaId>.m4a` → audio bundel (baru).
- `scripts/generate_doa_audio.mjs` → generator audio (baru, dev-only).
- `feature/guide/src/main/java/com/haji2027/feature/guide/doa/` → UI play/stop + player helper (ubah).
- `feature/guide/src/test/.../doa/` → test pemetaan id→asset (baru).

## Code Style
Player helper kecil, satu tanggung jawab:
```kotlin
class DoaAudioPlayer(context: Context) {
    private var mp: MediaPlayer? = null
    fun play(assetName: String) { stop(); mp = MediaPlayer.create(context, Uri.parse("asset://audio/doa/$assetName.m4a")).apply { start() } }
    fun stop() { mp?.release(); mp = null }
}
```
Konvensi: nama file audio = `id` doa persis; tombol senduh 56 dp; tanpa state network.

## Testing Strategy
- Unit: pemetaan `DoaItem.id → asset` dan guard "semua 27 doa punya file audio" (cek listing assets di test JVM).
- Manual: mode pesawat, play tiap kategori; haptic/klik sekali per tombol.
- Ukuran: `du -sh app/src/main/assets/audio` ≤ 5 MB.

## Boundaries
- Always: teks Arab dari JSON yang sama dengan generator (satu sumber); tombol 56 dp; tidak ada dependensi runtime baru.
- Ask first: ganti format/voice TTS, tambah doa baru ke bundel, ubah layar lain (wukuf).
- Never: panggil TTS cloud dari device; simpan cache runtime; commit credential GCP.

## Success Criteria
1. Play doa Arab jalan offline (mode pesawat) di seluruh 27 doa.
2. Tidak ada request network saat play.
3. APK increase ≤ 5 MB.
4. Test "semua doa punya audio" hijau.
5. Teks Indonesia tidak pernah dibacakan.

## Open Questions
1. Voice final: `ar-XA` WaveNet ($4/1M, gratis 4M/bln) atau Neural2 ($16/1M, gratis 1M/bln)? WaveNet cukup untuk doa; Neural2 hanya jika ingin lebih halus.
2. Auto-stop saat pindah doa/kartu collapse: ya (default saya) atau biarkan lanjut?
3. Tombol juga di layar baca `DoaScreen` atau cukup di kartu katalog? Default: keduanya.