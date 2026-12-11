package com.gopakpak.learn.data.content

data class ChatLine(
    val speaker: String,
    val pakpak: String,
    val indonesia: String,
    val isLeft: Boolean
)

data class Conversation(
    val title: String,
    val lines: List<ChatLine>
)

object ConversationData {

    fun getAllConversations(): List<Pair<String, List<Conversation>>> = listOf(
        "Perkenalan" to introductionConversations(),
        "Percakapan Keluarga" to familyConversations(),
        "Percakapan di Rumah" to homeConversations(),
        "Percakapan di Pasar" to marketConversations(),
        "Aktivitas Sehari-hari" to dailyConversations()
    )

    private fun introductionConversations() = listOf(
        Conversation(
            "Berkenalan dengan orang baru",
            listOf(
                ChatLine("Daberu/Cewek", "Hay Bang", "Hay Bang", true),
                ChatLine("Daholi/Cowok", "Hay Ma Dek", "Hay Juga Dek", false),
                ChatLine("Daberu/Cewek", "Boi kenalen ?", "Boleh kenalan ?", true),
                ChatLine("Daholi/Cowok", "Boi Kalon Pe Dek😁", "Bisa sekali Pun Dek😁", false),
                ChatLine("Daberu/Cewek", "Perdike Ko Bang", "Orang Mana Bang", true),
                ChatLine("Daholi/Cowok", "Per Dike Nola Mo Dek, Per Sen Ngo!", "Orang mana Lagi Dek, Asli Orang Sini Kok.", false),
                ChatLine("Daberu/Cewek", "isen,dikena ngo i Bang", "Disini Dimana Tuh Bang", true),
                ChatLine("Daholi/Cowok", "isen pe lolo,i sade pe lolo, idike pe tong lolo😁", "Disini Pun Senang, Disana Pun Senang, Dimana-mana Hatiku Senang😁", false)
            )
        ),
        Conversation(
            "Menanyakan nama",
            listOf(
                ChatLine("Perempuan", "Sori da,Ise gelarmu?", "Maaf ya, siapa nama kamu?", true),
                ChatLine("Laki-laki", "Gelarku Rudi. Mella Ko?", "Nama saya Rudi. Kalau kamu?", false),
                ChatLine("Perempuan", "Gelarku Sari.", "Nama saya Sari.", true),
                ChatLine("Laki-laki", "Lolo kalon kap kenalen Rebakmu, Sari.", "Senang berkenalan denganmu, Sari.", false),
                ChatLine("Perempuan", "Aku pe loloma Kenalen rebakmu.", "Saya juga senang berkenalan denganmu.", true)
            )
        ),
        Conversation(
            "Menanyakan asal daerah",
            listOf(
                ChatLine("Perempuan", "Idike nai ngo asalmu?", "Kamu berasal dari mana?", true),
                ChatLine("Laki-laki", "asal ku i daerah afrika nai. mella ko?", "Saya berasal dari daerah Afrika. Kalau kamu?", false),
                ChatLine("Perempuan", "Asal ku i desa sadenang.", "Saya berasal dari desa sana.", true),
                ChatLine("Laki-laki", "Ooo, kepeken mertetangga ngo kita.", "Oh, ternyata kita bertetangga.", false),
                ChatLine("Perempuan", "ue, jolmit ngo keppe.", "Iya, ternyata dekat.", true)
            )
        ),
        Conversation(
            "Menanyakan tempat tinggal",
            listOf(
                ChatLine("Laki-laki", "Bagendari tading idike ngo ko?", "Sekarang kamu tinggal di mana?", false),
                ChatLine("Perempuan", "aku tading i gembar pasar. mella ko?", "Saya tinggal di dekat pasar. Kamu?", true),
                ChatLine("Laki-laki", "aku tading nda ngo ndaoh isen nai.", "Saya tinggal tidak jauh dari sini.", false),
                ChatLine("Perempuan", "Ooo, berarti sapo kita nda ngo pella ndaoh.", "Oh, berarti rumah kita tidak terlalu jauh.", true),
                ChatLine("Laki-laki", "Tuhu kalon pe.", "Benar sekali.", false)
            )
        ),
        Conversation(
            "Menanyakan kabar dan kegiatan",
            listOf(
                ChatLine("Perempuan", "Njuah-njuah. Kune kabarmu gendari?", "Njuah-njuah. Apa kabarmu sekarang?", true),
                ChatLine("Laki-laki", "Merkini njuah, lias ate.", "Baik, terima kasih.", false),
                ChatLine("Perempuan", "Akupe merkini njuah.", "Saya juga baik.", true),
                ChatLine("Laki-laki", "bagendari ko naing laus mike?", "Sekarang kamu mau pergi ke mana?", false),
                ChatLine("Perempuan", "aku naing laus krejo.", "Saya mau pergi bekerja.", true),
                ChatLine("Laki-laki", "Oke, sai lancar mo krejomu.", "Baik, semoga pekerjaanmu lancar.", false)
            )
        )
    )

    private fun familyConversations() = listOf(
        Conversation(
            "Ayah baru pulang",
            listOf(
                ChatLine("Inang", "Enggo mulak ko pak?", "Ayah sudah pulang?", true),
                ChatLine("Bapa", "Enggo, bapa ideng pas mulak.", "Sudah, Ayah baru saja pulang.", false),
                ChatLine("Inang", "Enggo ma mangan pak", "Apakah Ayah sudah makan?", true),
                ChatLine("Bapa", "Madeng, en mo Bapak ning mangan gendari.", "Belum, Ayah mau makan sekarang.", false)
            )
        ),
        Conversation(
            "Ibu menyiapkan makanan",
            listOf(
                ChatLine("Inang", "Bapa, enggo mangan ko?", "Ayah, apakah sudah makan?", true),
                ChatLine("Bapa", "Madeng, Inang.", "Belum, Ibu.", false),
                ChatLine("Inang", "En mo mangan kita.", "Mari kita makan.", true),
                ChatLine("Bapa", "Oke, Inang.", "Baik, Ibu.", false),
                ChatLine("Inang", "Enggo hantar panganen.", "Makanan sudah tersedia.", true)
            )
        ),
        Conversation(
            "Anak meminta izin",
            listOf(
                ChatLine("Anak laki-laki", "Inang, boi aku luas mermeam?", "Ibu, boleh saya pergi bermain?", false),
                ChatLine("Inang", "naing laus mike ko?", "Kamu mau pergi ke mana?", true),
                ChatLine("Anak laki-laki", "laus mermeam rebak dengan-dengan.", "Pergi bermain bersama teman-teman.", false),
                ChatLine("Inang", "Oke, tapi ulang mulak bernginsu.", "Baik, tetapi jangan pulang terlalu malam.", true),
                ChatLine("Anak laki-laki", "Oke, Inang.", "Baik, Ibu.", false)
            )
        ),
        Conversation(
            "Ibu menanyakan kegiatan anak",
            listOf(
                ChatLine("Inang", "Anak, kade ngo i krejoken ko i?", "Nak, apa yang sedang kamu kerjakan?", true),
                ChatLine("Anak perempuan", "enmo aku belajar, Inang.", "Aku sedang belajar, Ibu.", false),
                ChatLine("Inang", "Belajar Deng?", "Masih belajar?", true),
                ChatLine("Anak perempuan", "Iya, Inang. Aku ki krejoken tugas sekola.", "Iya, Ibu. Aku mengerjakan tugas sekolah.", false),
                ChatLine("Inang", "Oke, kasah-kasah belajar.", "Baik, rajin-rajin belajar.", true)
            )
        ),
        Conversation(
            "Berpamitan kepada orang tua",
            listOf(
                ChatLine("Anak laki-laki", "Bapa, Inang, aku laus sekola.", "Ayah, Ibu, saya berangkat sekolah.", false),
                ChatLine("Bapa", "Oke, dukakku.", "Baik, anakku.", true),
                ChatLine("Inang", "Hanjar-hanjar i dalan.", "Hati-hati di jalan.", true),
                ChatLine("Anak laki-laki", "Oke, Inang.", "Baik, Ibu.", false),
                ChatLine("Bapa", "sai lancar mo sekolamu.", "Semoga sekolahmu lancar.", true)
            )
        )
    )

    private fun homeConversations() = listOf(
        Conversation(
            "Membersihkan rumah",
            listOf(
                ChatLine("Kakak perempuan", "Dek, lagi merkade ko?", "Adik, kamu sedang apa?", true),
                ChatLine("Adik laki-laki", "Aku lagi ki pebersih sapo, Kak.", "Aku sedang membersihkan rumah, Kak.", false),
                ChatLine("Kakak perempuan", "Enggoma isapu ko lantai?", "Apakah lantai sudah disapu?", true),
                ChatLine("Adik laki-laki", "Enggo, Kak. tading kipel lantai nai ngo.", "Sudah, Kak. Tinggal mengepel lantai.", false)
            )
        ),
        Conversation(
            "Memasak di dapur",
            listOf(
                ChatLine("Ibu", "Anak, Mertasak kade ngo ko?", "Nak, apa yang sedang kamu masak?", true),
                ChatLine("Anak perempuan", "enmo aku kitasak nakan, Inang.", "Aku sedang memasak nasi, Ibu.", false),
                ChatLine("Ibu", "Enggoma i siapken ko sayurna?", "Apakah sayurnya sudah kamu siapkan?", true),
                ChatLine("Anak perempuan", "Madeng, Inang.", "Belum, Ibu.", false),
                ChatLine("Ibu", "Oke, siapken mo sayur na.", "Baik, siapkan sayurnya.", true)
            )
        ),
        Conversation(
            "Mencari barang",
            listOf(
                ChatLine("Adik perempuan", "Kak, lot i tengen ko konci?", "Kak, apakah kamu melihat kunci?", true),
                ChatLine("Kakak perempuan", "Konci bakune?", "Kunci yang mana?", false),
                ChatLine("Adik perempuan", "Kunci sapo, Kak.", "Kunci rumah, Kak.", true),
                ChatLine("Kakak perempuan", "coba tulusi i babo meja.", "Coba cari di atas meja.", false),
                ChatLine("Adik perempuan", "Ooo, enggo dapetku.", "Oh, sudah kutemukan.", true)
            )
        ),
        Conversation(
            "Menonton televisi",
            listOf(
                ChatLine("Ayah", "Anak, kadengo i tonton ko?", "Nak, apa yang sedang kamu tonton?", true),
                ChatLine("Anak laki-laki", "enmo Aku menonton televisi, Bapa.", "Aku sedang menonton televisi, Ayah.", false),
                ChatLine("Ayah", "acara kade ma i?", "Acara apa itu?", true),
                ChatLine("Anak laki-laki", "Acara berita, Bapa.", "Acara berita, Ayah.", false),
                ChatLine("Ayah", "Oke, lanjutmo menonton i.", "Baik, lanjutkan menonton.", true)
            )
        ),
        Conversation(
            "Sebelum tidur",
            listOf(
                ChatLine("Ibu", "anak, madeng meddem?", "Nak, belum tidur?", true),
                ChatLine("Anak perempuan", "Madeng, Inang.", "Belum, Ibu.", false),
                ChatLine("Ibu", "Jam piga gendari?", "Sekarang jam berapa?", true),
                ChatLine("Anak perempuan", "Enggo berngin, Inang.", "Sudah malam, Ibu.", false),
                ChatLine("Ibu", "Oke, meddem mo ko.", "Baik, tidurlah.", true),
                ChatLine("Anak perempuan", "Selamat berngin, Inang.", "Selamat malam, Ibu.", false)
            )
        )
    )

    private fun marketConversations() = listOf(
        Conversation(
            "Membeli cabai",
            listOf(
                ChatLine("Pembeli perempuan", "Njuah-njuah, Inang. sadike harga cina en?", "Selamat pagi, Bu. Berapa harga cabai ini?", true),
                ChatLine("Penjual perempuan", "Njuah-njuah. hargana Dua puluh ribu rupiah sakilo.", "Selamat pagi. Harganya dua puluh ribu rupiah sekilo.", false),
                ChatLine("Pembeli perempuan", "Boi i kurangi situk, Inang?", "Bisa kurang sedikit, Bu?", true),
                ChatLine("Penjual perempuan", "Boi, kubere waluh belas ribu.", "Boleh, saya kasih delapan belas ribu.", false),
                ChatLine("Pembeli perempuan", "Oke, kutokor sada kilo.", "Baik, saya beli satu kilo.", true)
            )
        ),
        Conversation(
            "Membeli sayuran",
            listOf(
                ChatLine("Pembeli laki-laki", "Inang, sayur kade ngo en?", "Bu, sayuran apa ini?", true),
                ChatLine("Penjual perempuan", "Sayur bayam ngo en.", "Ini sayur bayam.", false),
                ChatLine("Pembeli laki-laki", "Piga hargana sada ikkat?", "Berapa harga satu ikat?", true),
                ChatLine("Penjual perempuan", "Lima ribu rupiah sada ikkat.", "Lima ribu rupiah satu ikat.", false),
                ChatLine("Pembeli laki-laki", "Kutokor dua ikkat.", "Saya beli dua ikat.", true)
            )
        ),
        Conversation(
            "Membeli ikan",
            listOf(
                ChatLine("Pembeli perempuan", "Pak, ikan kade ngo en?", "Pak, ikan apa ini?", true),
                ChatLine("Penjual laki-laki", "Ikan nila ngo en.", "Ini ikan nila.", false),
                ChatLine("Pembeli perempuan", "Segar ngo ikan na?", "Apakah ikannya segar?", true),
                ChatLine("Penjual laki-laki", "Segar ngo, baru roh ari en.", "Segar, baru datang hari ini.", false),
                ChatLine("Pembeli perempuan", "Oke, kutokor sada kilo.", "Baik, saya beli satu kilo.", true)
            )
        ),
        Conversation(
            "Menanyakan lokasi barang",
            listOf(
                ChatLine("Pembeli perempuan", "Inang, idike bekas beras?", "Bu, di mana tempat beras?", true),
                ChatLine("Penjual perempuan", "I sebelah kamuhen.", "Di sebelah kanan.", false),
                ChatLine("Pembeli perempuan", "idike bekas minak goreng?", "Di mana tempat minyak goreng?", true),
                ChatLine("Penjual perempuan", "i gembar beras ngo bekas na.", "Tempatnya dekat beras.", false),
                ChatLine("Pembeli perempuan", "lias ate, Inang.", "Terima kasih, Bu.", true)
            )
        ),
        Conversation(
            "Membayar belanjaan",
            listOf(
                ChatLine("Pembeli laki-laki", "sadike jumlah belanjaku, Inang?", "Berapa jumlah belanjaan saya, Bu?", true),
                ChatLine("Penjual perempuan", "Jumlah na tellu puluh ribu rupiah.", "Jumlahnya tiga puluh ribu rupiah.", false),
                ChatLine("Pembeli laki-laki", "En kepeng na, Inang.", "Ini uangnya, Bu.", true),
                ChatLine("Penjual perempuan", "En sibalikna.", "Ini kembaliannya.", false),
                ChatLine("Pembeli laki-laki", "lias ate, Inang.", "Terima kasih, Bu.", true)
            )
        )
    )

    private fun dailyConversations() = listOf(
        Conversation(
            "Bangun pagi",
            listOf(
                ChatLine("Kakak perempuan", "jam piga ma ko ndungo ari en?", "Kamu bangun jam berapa pagi ini?", true),
                ChatLine("Adik laki-laki", "Aku ndungo jam lima ceggen.", "Aku bangun jam lima pagi.", false),
                ChatLine("Kakak perempuan", "ndungo kesa, Merkade ko?", "Setelah bangun, kamu melakukan apa?", true),
                ChatLine("Adik laki-laki", "Aku meridi, mangan, baru laus krejo.", "Aku mandi, sarapan, lalu pergi bekerja.", false),
                ChatLine("Kakak perempuan", "sai lancarmo krejomu ari en.", "Semoga pekerjaanmu lancar hari ini.", true),
                ChatLine("Adik laki-laki", "lias ate, Kak.", "Terima kasih, Kak.", false)
            )
        ),
        Conversation(
            "Berangkat bekerja",
            listOf(
                ChatLine("Istri", "Bapa, jam piga laus krejo?", "Ayah, jam berapa berangkat bekerja?", true),
                ChatLine("Suami", "aku laus jam pitu ceggen.", "Saya berangkat jam tujuh pagi.", false),
                ChatLine("Istri", "Enggo ma mangan?", "Apakah sudah makan?", true),
                ChatLine("Suami", "Enggo, Inang.", "Sudah, Ibu.", false),
                ChatLine("Istri", "Hanjar-hanjar i dalan, Bapa.", "Hati-hati di jalan, Ayah.", true)
            )
        ),
        Conversation(
            "Pulang sekolah",
            listOf(
                ChatLine("Ibu", "Anak, enggo mulak i sekolah nai?", "Nak, sudah pulang dari sekolah?", true),
                ChatLine("Anak perempuan", "Enggo, Inang.", "Sudah, Ibu.", false),
                ChatLine("Ibu", "kade ma pelajaranmu ari en?", "Apa pelajaranmu hari ini?", true),
                ChatLine("Anak perempuan", "Matematika ket bahasa Indonesia.", "Matematika dan bahasa Indonesia.", false),
                ChatLine("Ibu", "Oke, istirahat mo ko.", "Baik, istirahatlah.", true)
            )
        ),
        Conversation(
            "Membantu pekerjaan rumah",
            listOf(
                ChatLine("Ibu", "Anak, boi ko kibantu inang?", "Nak, bisakah kamu membantu Ibu?", true),
                ChatLine("Anak laki-laki", "Boi, Inang.kade mo perlu ibantu?", "Bisa, Ibu. Apa yang perlu dibantu?", false),
                ChatLine("Ibu", "Tolong sapu lantai sapo.", "Tolong sapu lantai rumah.", true),
                ChatLine("Anak laki-laki", "Oke, Inang.", "Baik, Ibu.", false),
                ChatLine("Ibu", "lias ate, dukakku.", "Terima kasih, anakku.", true)
            )
        ),
        Conversation(
            "Istirahat malam",
            listOf(
                ChatLine("Kakak perempuan", "Dek, kade kegiatan mu gendari?", "Dik, apa kegiatanmu sekarang?", true),
                ChatLine("Adik laki-laki", "enmo Aku lagi istirahat, Kak.", "Aku sedang istirahat, Kak.", false),
                ChatLine("Kakak perempuan", "Enggoma selesai krejomu?", "Apakah pekerjaanmu sudah selesai?", true),
                ChatLine("Adik laki-laki", "Enggo, Kak.", "Sudah, Kak.", false),
                ChatLine("Kakak perempuan", "Oke, istirahat mo ko.", "Baik, istirahatlah.", true),
                ChatLine("Adik laki-laki", "Oke, Kak.", "Baik, Kak.", false)
            )
        )
    )
}
