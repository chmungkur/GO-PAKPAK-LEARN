# GO PAKPAK LEARN — Status Pengembangan 1.1

Pembaruan UI dan fitur tambahan telah diterapkan pada source project.

## Dipertahankan
- Lima menu utama: Pelajaran Dasar, Percakapan Sehari-hari, Kuis, Tebak Arti, Membaca dan Menulis.
- Materi pelajaran dan navigasi lama.
- Data kosakata, terjemahan, percakapan, soal, dan kunci jawaban.
- Penyimpanan progres `learning_progress` dan hasil kuis `quiz_results`.

## Ditambahkan
- Beranda ringkas satu layar.
- Pencarian terpadu.
- Favorite untuk kosakata, ungkapan, dan kategori materi.
- Riwayat belajar.
- Statistik progres dan lencana pencapaian.
- Profil lokal.
- Pengaturan tema/ukuran teks/efek suara.
- Halaman Tentang.

## Penyimpanan
Fitur tambahan memakai SharedPreferences `gpl_features_v1`, terpisah dari penyimpanan lama. Tidak ada migrasi destruktif.

## Verifikasi
- 27 file XML berhasil diparse.
- Source kosakata dan kuis dipertahankan tanpa perubahan.
- APK belum dibangun dan belum diuji di perangkat karena Android SDK/Gradle tidak tersedia di lingkungan penyusunan ini.
