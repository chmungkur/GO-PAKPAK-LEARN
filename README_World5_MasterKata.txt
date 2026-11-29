PATCH WORLD 5 — MASTER KATA (GO PAKPAK LEARN)

File yang berubah:
1. PakpakWordQuestEngine.kt
   - Membuat 5 soal pilihan ganda per level.
   - Empat opsi unik: satu jawaban benar dan tiga pengecoh dari data GPL.
   - Menggabungkan sumber kosakata dasar, hewan, dan data Budaya Pakpak.
   - Arah Pakpak→Indonesia dan Indonesia→Pakpak berimbang 2:3 atau 3:2.
   - ID pasangan kata dipakai untuk anti-repeat persisten, termasuk ketika arah berubah.
2. PakpakWordQuestProgress.kt
   - Penyimpanan riwayat ID soal World 5 lokal.
   - Deskripsi World 5 diperbarui.
3. GPLWordQuestActivity.kt
   - Arena pilihan ganda khusus World 5, Level 1–10.
   - Timer menurun 15–8 detik per level.
   - 3 nyawa, combo, skor, bonus kecepatan, feedback dan reveal jawaban.
   - Level gagal (nyawa habis) tidak ditandai selesai/unlock.
   - Arena satu layar saat ruang cukup; ScrollView sebagai fallback untuk layar pendek.

Theme, Typography, Responsive, GPLBaseActivity, dan mekanisme World 1–4/Master Challenge tidak diubah.

CARA MENERAPKAN:
1. Backup 3 file target.
2. Ekstrak ZIP ke ROOT proyek GPL (path app/src/... menimpa file target).
3. Build debug dan kirim output jika ada error.

BUILD Termux:
"$HOME/.gradle/manual/gradle-8.13/bin/gradle" :app:assembleDebug

VALIDASI YANG SUDAH DILAKUKAN:
- Engine + Progress dikompilasi dengan stub Android/data.
- Tes generator: 5 soal, tiap soal 4 opsi berbeda, pasangan kata tidak berulang di level, distribusi arah 3:2.
- Pemeriksaan sintaks dasar Activity tidak menemukan parser error.
- Build Android penuh belum dilakukan: upload hanya berisi 7 file Kotlin, bukan keseluruhan proyek dan sesi ini tidak memiliki Android SDK.
