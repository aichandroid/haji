// Generator sekali pakai: audio TTS untuk Katalog Doa & Zikir (spec docs/SPEC-TTS-DOA.md).
// Jalankan: cd scripts && npm i && GOOGLE_APPLICATION_CREDENTIALS=/path/key.json node generate_doa_audio.mjs
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import textToSpeech from "@google-cloud/text-to-speech";

const root = dirname(dirname(fileURLToPath(import.meta.url)));
const source = join(root, "app/src/main/assets/doa_hajj_umrah.json");
const outDir = join(root, "app/src/main/assets/audio/doa");

const client = new textToSpeech.TextToSpeechClient();
const doaList = JSON.parse(readFileSync(source, "utf8"));
mkdirSync(outDir, { recursive: true });

for (const doa of doaList) {
  const out = join(outDir, `${doa.id}.mp3`);
  const [res] = await client.synthesizeSpeech({
    input: { text: doa.arabic_text },
    voice: { languageCode: "ar-XA", name: "ar-XA-Neural2-A" },
    audioConfig: { audioEncoding: "MP3", speakingRate: 0.9, pitch: 0 }
  });
  writeFileSync(out, res.audioContent);
  console.log(`ok ${doa.id}`);
}
console.log(`selesai: ${doaList.length} doa -> ${outDir}`);