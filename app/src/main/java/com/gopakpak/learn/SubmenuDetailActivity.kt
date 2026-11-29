package com.gopakpak.learn

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.widget.EditText
import android.widget.CheckBox

class SubmenuDetailActivity : GPLBaseActivity() {

    private lateinit var container: LinearLayout

private var currentConversationContainer: LinearLayout? = null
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_submenu_detail)

        val parentTitle = intent.getStringExtra("parent_title")
            ?: "GO PAKPAK LEARN"

        val submenuTitle = intent.getStringExtra("submenu_title")
            ?: "Materi"

        val menuKey = intent.getStringExtra("menu_key") ?: ""
        GPLStore.addHistory(this, "Aktivitas", submenuTitle, parentTitle)
        if (menuKey == "kuis" || menuKey == "tebak") {
            val target = if (menuKey == "kuis") QuizActivity::class.java else WordGameActivity::class.java
            startActivity(android.content.Intent(this, target).apply {
                if (menuKey == "kuis") putExtra("quiz_type", submenuTitle)
                else putExtra("game_type", submenuTitle)
            })
            finish()
            return
        }

        val pageRoot = findViewById<android.view.ViewGroup>(android.R.id.content)
            .getChildAt(0) as LinearLayout
        pageRoot.setBackgroundColor(globalColors.background)

        pageRoot.removeViewAt(0)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (20 * resources.displayMetrics.density + 0.5f).toInt()
            setPadding(padding, padding, padding, padding)
        }

        while (pageRoot.childCount > 0) {
            val child = pageRoot.getChildAt(0)
            pageRoot.removeViewAt(0)
            content.addView(child, child.layoutParams)
        }

        pageRoot.setPadding(0, 0, 0, 0)
        pageRoot.addView(GPLHeader.create(this, "GO PAKPAK LEARN"))
        pageRoot.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setupResponsiveContentWidth(pageRoot, content)

        container = findViewById(R.id.containerIsiSubmenu)





findViewById<TextView>(R.id.tvJudulSubmenu).apply {
    text = TextFormat.titleCase(submenuTitle)
    if (globalColors.isDark) setTextColor(android.graphics.Color.WHITE)
}

findViewById<TextView>(R.id.tvDeskripsiSubmenu).apply {
    text = TextFormat.titleCase(parentTitle)
    if (globalColors.isDark) setTextColor(android.graphics.Color.WHITE)
}

when (menuKey) {
    "percakapan" -> showConversations(submenuTitle)
    "menulis" -> showReadingWriting(submenuTitle)
    "pengaturan" -> showSettings(submenuTitle)
    "tentang" -> showAbout(submenuTitle)
    else -> showConversations(submenuTitle)
}
}
private fun showConversations(submenuTitle: String) {
    container.removeAllViews()

        val conversations = SubmenuDetailActivity.getAllConversations()
            .firstOrNull { it.first == submenuTitle }
            ?.second
            ?: emptyList()

    if (conversations.isEmpty()) {
        addText("Materi untuk bagian ini belum tersedia.")
        return
    }

    conversations.forEachIndexed { index, conversation ->

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))

            background = GradientDrawable().apply {
                setColor(globalColors.surface)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), globalColors.border)
            }
            elevation = dp(2).toFloat()
        }

        container.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(20)
            }
        )

        currentConversationContainer = card

        addConversationTitle(
            "Percakapan ${index + 1} — ${conversation.title}"
        )

        conversation.lines.forEach { line ->
            addChat(
                speaker = line.speaker,
                pakpak = line.pakpak,
                indonesia = line.indonesia,
                isLeft = line.isLeft
            )
        }
    }

    currentConversationContainer = null
}
    // =====================================================
    companion object {
        fun getAllConversations(): List<Pair<String, List<Conversation>>> =
            listOf(
                "Perkenalan" to introductionConversations(),
                "Percakapan Keluarga" to familyConversations(),
                "Percakapan di Rumah" to homeConversations(),
                "Percakapan di Pasar" to marketConversations(),
                "Aktivitas Sehari-hari" to dailyConversations()
            )

        // 1. PERKENALAN
        // =====================================================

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

        // =====================================================
        // 2. PERCAKAPAN KELUARGA
        // =====================================================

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

        // =====================================================
        // 3. PERCAKAPAN DI RUMAH
        // =====================================================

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

        // =====================================================
        // 4. PERCAKAPAN DI PASAR
        // =====================================================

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

        // =====================================================
        // 5. AKTIVITAS SEHARI-HARI 
        // =====================================================
        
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


        // =====================================================
        // MEMBACA DAN MENULIS
        // =====================================================
    }

    private fun showReadingWriting(title: String) {
        container.removeAllViews()
        val pairs = LearningData.pairs.shuffled()
        when (title) {
            "Membaca Kosakata" -> {
                addText("Baca Dan Pahami Pasangan Kosakata Berikut.")
                pairs.forEachIndexed { i, pair ->
                    addInfoCard("${i + 1}. ${pair.pakpak}", pair.indonesia)
                }
            }
            "Menyalin Kata" -> runTypingExercise(pairs, askPakpak = true, sentenceMode = false)
            "Melengkapi Kalimat" -> runTypingExercise(pairs, askPakpak = true, sentenceMode = true)
            "Menyusun Kalimat" -> runSentenceOrderExercise()
            else -> addText("Materi Belum Tersedia.")
        }
    }

    private fun runTypingExercise(pairs: List<QuizPair>, askPakpak: Boolean, sentenceMode: Boolean) {
        var index = 0
        var correctCount = 0
        fun render() {
            container.removeAllViews()
            if (index >= 25) {
                addInfoCard("Latihan Selesai", "Jawaban Tepat: $correctCount Dari 25")
                return
            }
            val pair = pairs[index]
            val target = if (askPakpak) pair.pakpak else pair.indonesia
            val prompt = if (sentenceMode) "Lengkapi Dengan Padanan Bahasa Pakpak" else "Salin Kata Pakpak Berikut"
            val shownText = if (sentenceMode) pair.indonesia else pair.pakpak
            addText("Latihan ${index + 1} Dari 25")
            addInfoCard(prompt, shownText)
            val answer = EditText(this).apply {
                hint = "Ketik Jawaban Di Sini"
                textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 16f)
                setSingleLine(true)
                setTextColor(globalColors.textPrimary)
                setHintTextColor(globalColors.textSecondary)
                setPadding(dp(14), dp(4), dp(14), dp(4))
            elevation = dp(1).toFloat()
                background = GradientDrawable().apply {
                    setColor(globalColors.surface)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), globalColors.border)
                }
            }
            answer.minimumHeight = dp(54)
            container.addView(answer, LinearLayout.LayoutParams(-1, -2))
            val feedback = TextView(this).apply {
                textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 14f)
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(8), 0, dp(8))
                setLineSpacing(dp(2).toFloat(), 1f)
            }
            container.addView(feedback)
            val button = Button(this).apply {
                text = TextFormat.titleCase("Periksa Jawaban"); isAllCaps = false
                setTextColor(if (globalColors.isDark) globalColors.textPrimary else android.graphics.Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(globalColors.navy)
                    cornerRadius = dp(12).toFloat()
                }
                elevation = dp(2).toFloat()
            setPadding(dp(16), dp(10), dp(16), dp(10))
            minimumHeight = dp(52)
                setOnClickListener {
                    val expected = target
                    val ok = answer.text.toString().trim().equals(expected.trim(), true)
                    if (ok) correctCount++
                    feedback.text = TextFormat.titleCase(if (ok) "Benar!" else "Jawaban Acuan: $expected")
                    text = TextFormat.titleCase(if (index == 24) "Lihat Hasil" else "Lanjut")
                    setOnClickListener { index++; render() }
                }
            }
            container.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        }
        render()
    }

    private fun runSentenceOrderExercise() {
        val sentences = QuizData.pairs.filter { it.pakpak.trim().split(Regex("\\s+")).size >= 3 }.shuffled().take(25)
        var index = 0
        var score = 0
        fun render() {
            container.removeAllViews()
            if (index >= sentences.size) { addInfoCard("Latihan Selesai", "Susunan Tepat: $score Dari ${sentences.size}"); return }
            val item = sentences[index]
            val words = item.pakpak.trim().split(Regex("\\s+")).shuffled()
            addText("Susun Kalimat ${index + 1} Dari ${sentences.size}")
            addInfoCard("Arti Bahasa Indonesia", item.indonesia)
            addInfoCard("Kata Acak", words.joinToString(" • "))
            val input = EditText(this).apply {
                hint = "Ketik Susunan Kalimat Pakpak"
                textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 16f)
                setTextColor(globalColors.textPrimary)
                setHintTextColor(globalColors.textSecondary)
                setPadding(dp(14), dp(4), dp(14), dp(4))
            elevation = dp(1).toFloat()
                background = GradientDrawable().apply {
                    setColor(globalColors.surface)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), globalColors.border)
                }
            }
            input.minimumHeight = dp(54)
            container.addView(input, LinearLayout.LayoutParams(-1, -2))
            val feedback = TextView(this).apply {
                textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 14f)
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(8), 0, dp(8))
                setLineSpacing(dp(2).toFloat(), 1f)
            }
            container.addView(feedback)
            val btn = Button(this).apply {
                text = TextFormat.titleCase("Periksa"); isAllCaps = false
                setTextColor(if (globalColors.isDark) globalColors.textPrimary else android.graphics.Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(globalColors.navy)
                    cornerRadius = dp(12).toFloat()
                }
                elevation = dp(2).toFloat()
            setPadding(dp(16), dp(10), dp(16), dp(10))
            minimumHeight = dp(52)
                setOnClickListener {
                    val normalize: (String) -> String = { it.trim().lowercase().replace(Regex("\\s+"), " ") }
                    val ok = normalize(input.text.toString()) == normalize(item.pakpak)
                    if (ok) score++
                    feedback.text = TextFormat.titleCase(if (ok) "Susunan Benar" else "Susunan Acuan: ${item.pakpak}")
                    text = TextFormat.titleCase(if (index == sentences.lastIndex) "Selesai" else "Berikutnya")
                    setOnClickListener { index++; render() }
                }
            }
            container.addView(btn, LinearLayout.LayoutParams(-1, -2))
        }
        if (sentences.isEmpty()) addText("Data Kalimat Belum Tersedia.") else render()
    }

    // =====================================================
    // PENGATURAN
    // =====================================================
    private fun showSettings(title: String) {
        container.removeAllViews()
        val prefs = GPLStore.settings(this)

        addText("Preferensi Ini Disimpan Di Perangkat.")

        if (title == "Penyimpanan dan Sinkronisasi") {
            addInfoCard(
                "Penyimpanan Lokal",
                "Hasil Kuis Dan Preferensi Disimpan Di Perangkat. Sinkronisasi Antarperangkat Belum Diaktifkan."
            )
            addInfoCard(
                "Data Belajar",
                "${LearningData.pairs.size} Pasangan Kosakata Dan Kalimat Tersedia Untuk Latihan."
            )
            return
        }


        val settingKey = when (title) {
            "Pengaturan Notifikasi" -> "notifications"
            "Pengaturan Suara" -> "sound"
            else -> "sync_info"
        }

        val check = CheckBox(this).apply {
            text = TextFormat.titleCase(
                when (title) {
                    "Pengaturan Notifikasi" -> "Aktifkan Notifikasi"
                    "Pengaturan Suara" -> "Aktifkan Efek Suara"
                    else -> title
                }
            )
            textSize = GPLTypography.textSize(
                this@SubmenuDetailActivity, 15f
            )
            setTextColor(globalColors.textPrimary)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            isChecked = prefs.getBoolean(settingKey, false)

            setOnCheckedChangeListener { _, value ->
                prefs.edit().putBoolean(settingKey, value).apply()
            }
        }

        check.minimumHeight = dp(60)
        container.addView(
            check,
            LinearLayout.LayoutParams(-1, -2)
        )

        addInfoCard("Status", "Pilihan Disimpan Otomatis Pada Perangkat.")
    }

    // =====================================================
    // TENTANG APLIKASI
    // =====================================================
    private fun showAbout(title: String) {
        container.removeAllViews()
        val details = when (title) {
            "Profil Aplikasi" -> "GO PAKPAK LEARN (GPL) Adalah Aplikasi Pembelajaran Kosakata, Percakapan, Dan Latihan Bahasa Pakpak."
            "Kebijakan Privasi" -> "Data Hasil Belajar Dan Preferensi Disimpan Secara Lokal Di Perangkat. Aplikasi Ini Tidak Mengirim Data Ke Server Dalam Versi Ini."
            "Syarat dan Ketentuan" -> "Gunakan Materi Sebagai Sarana Belajar. Periksa Kembali Ejaan Dan Makna Bahasa Bersama Penutur Pakpak."
            "Penggunaan Data dan Izin" -> "Aplikasi Menggunakan Penyimpanan Preferensi Lokal. Tidak Memerlukan Akun Untuk Mengakses Materi Dasar."
            "Lisensi Sumber Terbuka" -> "Komponen Dan Dependensi Mengikuti Lisensi Masing-Masing. Periksa Berkas Gradle Dan Lisensi Resmi Sebelum Distribusi."
            "Versi Aplikasi" -> "Versi 1.0 — GO PAKPAK LEARN."
            "Kontak Pengembang" -> "Informasi Kontak Pengembang Belum Dicantumkan."
            "Bantuan dan Laporkan Masalah" -> "Jika Menemukan Kesalahan Kosakata, Catat Kata Pakpak, Arti, Dan Konteks Penggunaannya Untuk Proses Koreksi."
            else -> "Informasi GO PAKPAK LEARN."
        }
        addInfoCard(title, details)
        addSpacing(8)
    }

    private fun addInfoCard(heading: String, detail: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(globalColors.surface); cornerRadius = dp(14).toFloat()
                setStroke(dp(1), globalColors.border)
            }
            elevation = dp(2).toFloat()
        }
        val h = TextView(this).apply {
            text = TextFormat.titleCase(heading); textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 16f)
            setTextColor(
                if (globalColors.isDark) android.graphics.Color.WHITE
                else globalColors.textPrimary
            )
            typeface = Typeface.DEFAULT_BOLD
        }
        val d = TextView(this).apply {
            text = TextFormat.titleCase(detail); textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 14f)
            setTextColor(globalColors.textSecondary); setPadding(0, dp(8), 0, 0)
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        card.addView(h); card.addView(d)
        container.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }

    // =====================================================
    // TAMPILAN JUDUL SETIAP PERCAKAPAN
    // =====================================================

    private fun addConversationTitle(title: String) {
    val text = TextView(this).apply {
this.text = TextFormat.titleCase(title)
    textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 16f)
    setTextColor(globalColors.textPrimary)
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(4), dp(4), dp(4), dp(10))
    }

    currentConversationContainer?.addView(text)
}

    // =====================================================
    // TAMPILAN CHAT BUBBLE
    // =====================================================

    private fun addChat(
        speaker: String,
        pakpak: String,
        indonesia: String,
        isLeft: Boolean
    ) {
        val bubbleColor = if (isLeft) {
            if (globalColors.isDark) globalColors.surface else Color.TRANSPARENT
        } else {
            globalColors.navy
        }

        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isLeft) Gravity.START else Gravity.END
        }

        val name = TextView(this).apply {
    text = TextFormat.titleCase(speaker)
    textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 12f)
    setTextColor(globalColors.textSecondary)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(6), 0, dp(6), dp(5))
            gravity = if (isLeft) Gravity.START else Gravity.END
        }

        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))

            background = GradientDrawable().apply {
                setColor(bubbleColor)

                if (isLeft) {
                    setStroke(dp(1), globalColors.gold)
                }
                val small = dp(4).toFloat()
                val round = dp(14).toFloat()

                cornerRadii = if (isLeft) {
                    floatArrayOf(
                        small, small,
                        round, round,
                        round, round,
                        round, round
                    )
                } else {
                    floatArrayOf(
                        round, round,
                        small, small,
                        round, round,
                        round, round
                    )
                }
            }
        }

  val pakpakText = TextView(this).apply {
    text = TextFormat.titleCase(pakpak)
    textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 15f)
    setTextColor(
        if (globalColors.isDark) globalColors.gold
        else if (isLeft) globalColors.navy else globalColors.surface
    )
    typeface = Typeface.DEFAULT_BOLD
    maxWidth = dp(260)
            setLineSpacing(dp(2).toFloat(), 1f)
}

val translationText = TextView(this).apply {
    text = TextFormat.titleCase("Terjemahan: $indonesia")
    textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 12f)
    setTextColor(globalColors.textSecondary)
    typeface = Typeface.create(
        Typeface.DEFAULT,
        Typeface.ITALIC
    )
    maxWidth = dp(260)
    setPadding(0, dp(7), 0, 0)
            setLineSpacing(dp(2).toFloat(), 1f)
}

        bubble.addView(pakpakText)
        bubble.addView(translationText)

        wrapper.addView(name)

        wrapper.addView(
            bubble,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

(currentConversationContainer ?: container).addView(
    wrapper,
    LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply {
        bottomMargin = dp(12)
    }
)        
    }

    private fun addText(message: String) {
        val text = TextView(this).apply {
this.text = TextFormat.titleCase(message)      
          textSize = GPLTypography.textSize(this@SubmenuDetailActivity, 16f)
          setTextColor(globalColors.textPrimary)
            setPadding(dp(8), dp(12), dp(8), dp(12))
            setLineSpacing(dp(3).toFloat(), 1f)
        }

        container.addView(text)
    }

    private fun addSpacing(value: Int) {
        val spacer = TextView(this)
        container.addView(
            spacer,
            LinearLayout.LayoutParams(
                1,
                dp(value)
            )
        )
    }

    private fun setupResponsiveContentWidth(
        parent: LinearLayout,
        content: LinearLayout
    ) {
        val maxWidth = dp(600)

        fun updateWidth() {
            val availableWidth = parent.width
            if (availableWidth <= 0) return

            val targetWidth = minOf(maxWidth, availableWidth)
            val params = content.layoutParams as? LinearLayout.LayoutParams ?: return

            if (params.width != targetWidth ||
                params.gravity != android.view.Gravity.CENTER_HORIZONTAL
            ) {
                params.width = targetWidth
                params.gravity = android.view.Gravity.CENTER_HORIZONTAL
                content.layoutParams = params
            }
        }

        parent.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateWidth()
        }
        parent.post { updateWidth() }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
