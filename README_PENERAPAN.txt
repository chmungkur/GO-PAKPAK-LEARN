PATCH GO PAKPAK LEARN - GAME 2 FOUNDATION
Tanggal: 22 November 2026

Isi patch:
1. app/src/main/java/com/gopakpak/learn/CocokkanKataActivity.kt
   - Start ronde kini memakai pemilih deck anti-pengulangan persisten.
2. app/src/main/java/com/gopakpak/learn/CocokkanKataDeckManager.kt
   - File baru untuk memilih pasangan tanpa mengulang sebelum pool eligible habis.
3. backups/game2_foundation_20261122/CocokkanKataActivity.kt.before_antirepeat
   - Salinan file Activity tepat sebelum perubahan.

Penerapan di Termux:
1. Buat salinan proyek terlebih dahulu.
2. Letakkan ZIP patch di lokasi yang mudah diakses.
3. Masuk ke folder proyek GPL.
4. Jalankan:
   unzip -o /lokasi/GPL_GAME2_ANTI_REPEAT_FOUNDATION_PATCH.zip
5. Jalankan build dari root proyek menggunakan wrapper jika SDK/Gradle tersedia:
   ./gradlew :app:assembleDebug

Catatan:
- Patch hanya menambahkan riwayat pasangan yang sudah dipakai pada SharedPreferences game yang sama.
- Kunci progres lama tidak dihapus atau diubah.
- Tombol reset game yang sudah ada membersihkan file preferensi game tersebut, termasuk riwayat anti-pengulangan.
- Data LearningData/QuizData/PakpakVocabulary tidak diubah.
- Belum termasuk migrasi 20 level x 5 ronde, empat mode tantangan, akurasi/bintang baru, maupun pembaruan UI penuh. Itu tahap berikutnya.
