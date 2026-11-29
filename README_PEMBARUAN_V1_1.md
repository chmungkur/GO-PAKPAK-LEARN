# GO PAKPAK LEARN — Pembaruan 1.1

## Dasar pengembangan
Pembaruan ini dilanjutkan dari arsip `GO-PAKPAK-LEARN-GPL-LAUNCHER-FIX.zip` (4 November 2026). Source lima menu utama, materi, kosakata Pakpak, percakapan, kuis, dan kunci jawaban dipertahankan. Fitur baru menggunakan penyimpanan lokal terpisah (`gpl_features_v1`) sehingga tidak menimpa preferensi belajar lama (`learning_progress`) atau hasil kuis (`quiz_results`).

## Perubahan utama
- Beranda satu layar dengan tema navy, gold, dan cream; lima menu utama tetap tersedia dalam grid dua kolom, menu kelima di tengah.
- Identitas visual launcher/adaptive icon dan splash diselaraskan dengan palet navy-gold-cream; slogan splash: “Melestarikan Bahasa, Membangun Generasi.”
- Pencarian terpadu untuk kosakata, arti, ungkapan, dan kategori materi.
- Favorite untuk kosakata, ungkapan, dan kategori materi; data tersimpan lokal.
- Riwayat aktivitas belajar terbaru dengan waktu dan opsi hapus riwayat.
- Statistik progres berdasarkan data yang benar-benar tercatat: materi selesai, kosakata yang dibuka, percobaan kuis, dan nilai terbaik.
- Lencana pencapaian berdasarkan aktivitas nyata.
- Profil lokal: nama panggilan dan avatar emoji.
- Pengaturan tema (ikuti sistem/terang/gelap), ukuran teks, dan efek suara. Tema gelap diterapkan pada halaman fitur baru; beberapa halaman materi lama tetap memakai tata warna bawaan untuk menjaga struktur dan keterbacaan konten lama.
- Halaman Tentang berisi visi, misi, dan keterangan aplikasi.

## Data dan kompatibilitas
- `PakpakVocabulary.kt` dan `QuizData.kt` tidak diubah.
- Penyimpanan progres lama `learning_progress` dan hasil kuis `quiz_results` tetap dipakai.
- Data fitur baru ditulis ke preferensi terpisah `gpl_features_v1`.
- Tidak ada penghapusan konten, kategori, atau alur kuis lama.

## Cara membuka proyek
1. Ekstrak ZIP ini.
2. Buka folder `GO-PAKPAK-LEARN` melalui Android Studio.
3. Gunakan JDK 17 dan Android SDK Platform 35.
4. Sinkronkan Gradle, lalu jalankan konfigurasi `app` pada emulator/perangkat.
5. Untuk membuat APK debug, jalankan `gradle assembleDebug` dari folder proyek atau gunakan **Build > Build Bundle(s) / APK(s) > Build APK(s)** di Android Studio.

## Status pemeriksaan
- Semua 27 file XML di `app/src/main` lolos parsing XML.
- Referensi aktivitas baru telah ditambahkan ke AndroidManifest.
- APK belum dikompilasi atau diuji di perangkat pada lingkungan penyusunan ini karena Android SDK dan Gradle tidak tersedia. Lakukan build dan uji navigasi di Android Studio sebelum distribusi.
