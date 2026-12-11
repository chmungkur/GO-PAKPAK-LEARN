package com.gopakpak.learn.data.content

import android.content.Context
import com.gopakpak.learn.LearningData
import com.gopakpak.learn.PakpakAnimalVocabulary
import com.gopakpak.learn.PakpakVocabulary
import com.gopakpak.learn.QuizData
import com.gopakpak.learn.QuizPair
import com.gopakpak.learn.UmpamaItem
import com.gopakpak.learn.UmpamaRepository
import java.util.Calendar

data class LessonTopicMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val itemCountLabel: String
)

data class VocabEntry(
    val pakpak: String,
    val indonesia: String,
    val favoriteKey: String
)

data class SentenceEntry(
    val category: String,
    val pakpak: String,
    val indonesia: String,
    val patternTag: String
)

data class GrammarSection(
    val title: String,
    val summary: String,
    val rules: List<String>,
    val examples: List<Pair<String, String>>
)

object PakpakContentRepository {

    val lessonTopics: List<LessonTopicMeta> = listOf(
        LessonTopicMeta(
            id = "kosakata",
            title = "Kosakata Dasar",
            subtitle = "Perbendaharaan kata sehari-hari bahasa Pakpak.",
            emoji = "📖",
            itemCountLabel = "${PakpakVocabulary.jumlahData} Kata"
        ),
        LessonTopicMeta(
            id = "salam",
            title = "Salam dan Sapaan",
            subtitle = "Ungkapan ramah tamah khas masyarakat Pakpak.",
            emoji = "🙏",
            itemCountLabel = "8 Ungkapan"
        ),
        LessonTopicMeta(
            id = "hewan",
            title = "Nama Hewan",
            subtitle = "Mengenal nama-nama satwa dalam bahasa Pakpak.",
            emoji = "🐾",
            itemCountLabel = "${PakpakAnimalVocabulary.jumlahData} Hewan"
        ),
        LessonTopicMeta(
            id = "angka",
            title = "Angka dan Bilangan",
            subtitle = "Berhitung dari satuan hingga ribuan dalam bahasa Pakpak.",
            emoji = "🔢",
            itemCountLabel = "52 Bilangan"
        ),
        LessonTopicMeta(
            id = "keluarga",
            title = "Keluarga & Sulang Silima",
            subtitle = "Panggilan kekerabatan dan struktur adat Pakpak.",
            emoji = "👨‍👩‍👧‍👦",
            itemCountLabel = "28 Istilah + 5 Unsur"
        ),
        LessonTopicMeta(
            id = "tatabahasa",
            title = "Tata Bahasa Pakpak",
            subtitle = "Fonologi, morfologi, sintaksis, dan pola kalimat dasar.",
            emoji = "🧩",
            itemCountLabel = "5 Bab Terstruktur"
        ),
        LessonTopicMeta(
            id = "kalimat",
            title = "Kalimat Sederhana",
            subtitle = "Penerapan kosakata menjadi kalimat lengkap berpola.",
            emoji = "✍️",
            itemCountLabel = "34 Kalimat"
        )
    )

    val basicVocabulary: List<VocabEntry> by lazy {
        PakpakVocabulary.kosakataDasar.map { item ->
            VocabEntry(
                pakpak = item.pakpak,
                indonesia = item.indonesia,
                favoriteKey = "v:${item.pakpak.trim()}|${item.indonesia.trim()}"
            )
        }
    }

    val animalVocabulary: List<VocabEntry> by lazy {
        PakpakAnimalVocabulary.data.map {
            VocabEntry(
                pakpak = it.pakpak,
                indonesia = it.indonesia,
                favoriteKey = "a:${it.pakpak.trim()}|${it.indonesia.trim()}"
            )
        }
    }

    val greetings: List<VocabEntry> = listOf(
        VocabEntry("Njuah-njuah", "Semoga sehat selalu (salam khas Pakpak)", "salam:njuah-njuah"),
        VocabEntry("Njuah-njuah. kune kabarmu gendari?", "Apa kabar hari ini?", "salam:kabar"),
        VocabEntry("Merkini njuah, lias ate", "Baik, terima kasih", "salam:merkini"),
        VocabEntry("Lias ate", "Terima kasih", "salam:lias-ate"),
        VocabEntry("Sori da, Ise gelarmu?", "Maaf ya, siapa nama kamu?", "salam:gelarmu"),
        VocabEntry("Silih", "Sapaan untuk laki-laki yang sebaya", "salam:silih"),
        VocabEntry("Eda", "Sapaan untuk perempuan yang sebaya", "salam:eda"),
        VocabEntry("Hanjar-hanjar i dalan", "Hati-hati di jalan", "salam:hanjar")
    )

    val numbers: List<Pair<String, String>> = listOf(
        "1" to "Sada",
        "2" to "Dua",
        "3" to "Tellu / Telu",
        "4" to "Empat",
        "5" to "Lima",
        "6" to "Enem / Ennem",
        "7" to "Pitu",
        "8" to "Waluh / Waloh",
        "9" to "Sibah / Siwah",
        "10" to "Sepuluh",
        "11" to "Sepuluh sada",
        "12" to "Sepuluh dua",
        "13" to "Sepuluh tellu",
        "14" to "Sepuluh empat",
        "15" to "Sepuluh lima",
        "16" to "Sepuluh ennem",
        "17" to "Sepuluh pitu",
        "18" to "Sepuluh waluh",
        "19" to "Sepuluh sibah",
        "20" to "Duapuluh",
        "21" to "Duapuluh sada",
        "22" to "Duapuluh dua",
        "23" to "Duapuluh tellu",
        "24" to "Duapuluh empat",
        "25" to "Duapuluh lima",
        "30" to "Tellupuluh",
        "31" to "Tellupuluh sada",
        "32" to "Tellupuluh dua",
        "33" to "Tellupuluh tellu",
        "34" to "Tellupuluh empat",
        "35" to "Tellupuluh lima",
        "40" to "Empatpuluh",
        "41" to "Empatpuluh sada",
        "42" to "Empatpuluh dua",
        "43" to "Empatpuluh tellu",
        "44" to "Empatpuluh empat",
        "45" to "Empatpuluh lima",
        "50" to "Limapuluh",
        "51" to "Limapuluh Sada",
        "60" to "ennempuluh",
        "61" to "ennempuluh sada",
        "70" to "pitupuluh",
        "80" to "waluhpuluh",
        "90" to "sibahpuluh",
        "100" to "seratus",
        "200" to "duaratus",
        "300" to "telluratus",
        "400" to "empatratus",
        "500" to "limaratus",
        "1000" to "seribu",
        "1001" to "seribu sada",
        "1010" to "seribu sepuluh",
        "1234" to "seribu duaratus tellupuluh empat"
    )

    val familyTerms: List<Pair<String, String>> = listOf(
        "Bapa" to "Ayah",
        "Inang" to "Ibu",
        "Kaka / Abang" to "Abang laki laki atau perempuan",
        "Dedahen / Anggi" to "Adik laki-laki atau perempuan",
        "Turang" to "Kakak atau adik perempuan",
        "Mpung Daholi / Poli" to "Kakek",
        "Mpung Daberru" to "Nenek",
        "Patua" to "Saudara laki-laki ayah paling tua",
        "Nantua" to "Istri saudara laki-laki ayah paling tua",
        "Tonga" to "Saudara laki-laki ayah bagian tengah",
        "Nantonga" to "Istri saudara laki-laki ayah bagian tengah",
        "Papun" to "Saudara laki-laki ayah paling muda",
        "Nangampun" to "Istri saudara laki-laki ayah paling muda",
        "Panguda" to "Suami saudara perempuan ibu paling muda",
        "Nanguda" to "Saudara perempuan ibu paling muda",
        "Silih" to "Suami saudara perempuan",
        "Bebere" to "Anak saudara perempuan",
        "Berru" to "Anak perempuan",
        "Kella / Kela" to "Menantu laki-laki",
        "Namberru" to "Saudara perempuan ayah",
        "Mamberru" to "Suami saudara perempuan ayah",
        "Impal" to "Istilah kekerabatan berdasarkan hubungan keluarga",
        "Puhun" to "Saudara laki-laki ibu",
        "Nampuhun" to "Istri saudara laki-laki ibu",
        "Sini sapo" to "Istri",
        "Bayongku" to "Istri saudara laki-laki istri",
        "Kalak permaen" to "Menantu perempuan",
        "Purmen / Permen" to "Anak saudara laki-laki istri"
    )

    val sulangSilima: List<String> = listOf(
        "1. Sinina situan (permangmang)",
        "2. Sinina penengah (persinabul)",
        "3. Sinina sikedeken (sikuraja)",
        "4. Puang (kula-kula)",
        "5. Berru"
    )

    val grammarSections: List<GrammarSection> = listOf(
        GrammarSection(
            title = "1. Fonologi (Bunyi Bahasa)",
            summary = "Mempelajari bunyi bahasa, pengucapan vokal, konsonan ganda, dan intonasi dalam bahasa Pakpak.",
            rules = listOf(
                "Pelafalan konsonan ganda sering membedakan makna kata, seperti 'meddem' (tidur) dan 'ennem' (enam).",
                "Vokal 'e' memiliki variasi bunyi lemah dan jelas sesuai konteks kata."
            ),
            examples = listOf(
                "meddem" to "tidur",
                "mangan" to "makan",
                "delleng" to "bukit atau gunung"
            )
        ),
        GrammarSection(
            title = "2. Morfologi (Bentuk Kata)",
            summary = "Mempelajari kata dasar, imbuhan (awalan mer-/me-/men-/ter-/pe-), pengulangan kata, dan gabungan kata.",
            rules = listOf(
                "Awalan 'mer-' menyatakan melakukan aktivitas (contoh: meridi = mandi, merdalan = berjalan).",
                "Pengulangan kata menunjukkan penekanan atau jamak (contoh: hanjar-hanjar = pelan-pelan, dengan-dengan = teman-teman)."
            ),
            examples = listOf(
                "meridi" to "mandi",
                "tercerem" to "tersenyum (dari kata dasar 'cerem')",
                "hanjar-hanjar" to "pelan-pelan"
            )
        ),
        GrammarSection(
            title = "3. Sintaksis (Susunan Kalimat)",
            summary = "Mempelajari penyusunan kata menjadi frasa, klausa, hingga kalimat utuh.",
            rules = listOf(
                "Susunan kalimat dasar umumnya mengikuti pola Subjek + Predikat (S-P).",
                "Kata tempat diawali preposisi seperti 'i' (di) atau 'mi' (ke)."
            ),
            examples = listOf(
                "Bapa melaga." to "Ayah marah. (S-P)",
                "Ia laus mi sabah." to "Dia pergi ke sawah. (S-P-K)"
            )
        ),
        GrammarSection(
            title = "4. Unsur & Pola Kalimat",
            summary = "Subjek (S), Predikat (P), Objek (O), dan Keterangan (K) membentuk makna kalimat.",
            rules = listOf(
                "S-P: Pelaku + Tindakan/Keadaan.",
                "S-P-O: Pelaku + Tindakan + Sasaran/Objek.",
                "S-P-K: Pelaku + Tindakan + Keterangan Tempat/Waktu."
            ),
            examples = listOf(
                "Aku mangan nakan." to "Saya makan nasi. (S-P-O)",
                "Bapa ndungo ceggen." to "Ayah bangun pagi. (S-P-K)"
            )
        ),
        GrammarSection(
            title = "5. Variasi Suak & Sapaan",
            summary = "Penggunaan bahasa Pakpak memiliki variasi dialek antar suak (Simsim, Keppas, Pegagan, Kelasen, Boang) dan situasi tutur.",
            rules = listOf(
                "Sapaan sebaya menggunakan 'Silih' (laki-laki) dan 'Eda' (perempuan).",
                "Penolakan dapat dijumpai dalam variasi kata seperti 'oda' atau 'mada' tergantung konteks daerah."
            ),
            examples = listOf(
                "Njuah-njuah" to "Salam kesehatan Pakpak",
                "oda / mada" to "tidak"
            )
        )
    )

    val simpleSentences: List<SentenceEntry> = listOf(
        SentenceEntry("Keadaan", "Bapa melaga.", "Ayah marah.", "S-P"),
        SentenceEntry("Keadaan", "Ia happu.", "Dia bingung.", "S-P"),
        SentenceEntry("Keadaan", "Inang leja.", "Ibu letih.", "S-P"),
        SentenceEntry("Keadaan", "Ani Kasah.", "Ani rajin.", "S-P"),
        SentenceEntry("Keadaan", "Ia jengeng.", "Dia nakal.", "S-P"),

        SentenceEntry("Kegiatan", "Ia laus.", "Dia berangkat.", "S-P"),
        SentenceEntry("Kegiatan", "Ahmat merdea.", "Ahmad berjualan.", "S-P"),
        SentenceEntry("Kegiatan", "dedahen meddem.", "Adik tidur.", "S-P"),
        SentenceEntry("Kegiatan", "Namberru meridi.", "Bibi mandi.", "S-P"),
        SentenceEntry("Kegiatan", "Manuk kabang.", "Ayam terbang.", "S-P"),
        SentenceEntry("Kegiatan", "Bapa laus.", "Ayah pergi.", "S-P"),
        SentenceEntry("Kegiatan", "Ia mangan.", "Dia makan.", "S-P"),
        SentenceEntry("Kegiatan", "Inang merdaken.", "Ibu memasak.", "S-P"),

        SentenceEntry("Dengan Objek", "Aku mangan nakan.", "Saya makan nasi.", "S-P-O"),
        SentenceEntry("Dengan Objek", "Bapa menurat buku.", "Ayah menulis buku.", "S-P-O"),
        SentenceEntry("Dengan Objek", "Dedahen mangan nakan.", "Adik makan nasi.", "S-P-O"),
        SentenceEntry("Dengan Objek", "Ali merdea isap.", "Ali berjualan rokok.", "S-P-O"),
        SentenceEntry("Dengan Objek", "Inang mardakan nakan.", "Ibu memasak nasi.", "S-P-O"),

        SentenceEntry("Keterangan Tempat", "Ia laus mi sabah.", "Dia pergi ke sawah.", "S-P-K"),
        SentenceEntry("Keterangan Tempat", "Kalak i main bola.", "Mereka bermain bola.", "S-P-O"),
        SentenceEntry("Keterangan Tempat", "Inang medem i datas pedemen.", "Ibu tidur di atas tempat tidur.", "S-P-K"),
        SentenceEntry("Keterangan Tempat", "Kalak i mangani i sapo.", "Mereka makan di rumah.", "S-P-K"),
        SentenceEntry("Keterangan Tempat", "Kaka merdakan i dapur.", "Kakak memasak di dapur.", "S-P-K"),
        SentenceEntry("Keterangan Tempat", "Bapa meridi mi lae mbelen.", "Ayah mandi ke sungai.", "S-P-K"),

        SentenceEntry("Keterangan Waktu", "Bapa ndungo ceggen.", "Ayah bangun pagi.", "S-P-K"),
        SentenceEntry("Keterangan Waktu", "Opung mulak cibon.", "Nenek pulang sore.", "S-P-K"),
        SentenceEntry("Keterangan Waktu", "Ia laus barinang.", "Dia pergi semalam.", "S-P-K"),

        SentenceEntry("Perjalanan", "Empung laus mi Jakarta.", "Kakek pergi ke Jakarta.", "S-P-K"),

        SentenceEntry("Kalimat Tanya", "Ise laus mi sadonang?", "Siapa pergi ke sana?", "Tanya"),
        SentenceEntry("Kalimat Tanya", "Sadike mbue tamu karina?", "Berapa jumlah tamu semuanya?", "Tanya"),

        SentenceEntry("Perintah & Larangan", "Dor ko roh misen!", "Cepat kalian datang kemari!", "Perintah"),
        SentenceEntry("Perintah & Larangan", "Garar ma utangmu i!", "Bayarlah utangmu itu!", "Perintah"),
        SentenceEntry("Perintah & Larangan", "Laus mo ko bagendari!", "Pergilah kamu sekarang!", "Perintah"),
        SentenceEntry("Perintah & Larangan", "Oda ndorok ko mulak bagendadari!", "Tidak boleh kamu pulang sekarang!", "Larangan")
    )

    val conversationsByCategory: List<Pair<String, List<Conversation>>> by lazy {
        ConversationData.getAllConversations()
    }

    val allPracticePairs: List<QuizPair> by lazy {
        LearningData.pairs
    }

    @Volatile
    private var cachedUmpama: List<UmpamaItem>? = null

    fun getUmpamaList(context: Context): List<UmpamaItem> {
        return cachedUmpama ?: UmpamaRepository.load(context.applicationContext)
            .also { cachedUmpama = it }
    }

    fun getTodayUmpama(context: Context): UmpamaItem? {
        val list = getUmpamaList(context)
        if (list.isEmpty()) return null
        val calendar = Calendar.getInstance()
        val dateKey = calendar.get(Calendar.YEAR) * 372 +
            calendar.get(Calendar.MONTH) * 31 +
            calendar.get(Calendar.DAY_OF_MONTH)
        return list[Math.floorMod(dateKey, list.size)]
    }

    val quizEligiblePairs: List<QuizPair> by lazy {
        (QuizData.pairs + PakpakVocabulary.kosakataDasar.map { QuizPair(it.pakpak, it.indonesia) })
            .filter {
                it.pakpak.isNotBlank() &&
                    it.indonesia.isNotBlank() &&
                    !it.pakpak.equals(it.indonesia, ignoreCase = true)
            }
            .distinctBy { "${it.pakpak.trim().lowercase()}|${it.indonesia.trim().lowercase()}" }
    }
}
