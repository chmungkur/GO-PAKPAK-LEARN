package com.gopakpak.learn

/**
 * Contoh kalimat disalin dari LessonDetailActivity.showSimpleSentences().
 * Kalimat dan terjemahan dipertahankan apa adanya.
 * Dokumentasi sumber menyatakan contoh perlu divalidasi.
 */
data class SusunKalimatQuestion(
    val sentence: String,
    val meaning: String,
    val blankIndex: Int
)

object SusunKalimatData {

    val questions = listOf(
        SusunKalimatQuestion("Bapa melaga.", "Ayah marah.", 1),
        SusunKalimatQuestion("Ia happu.", "Dia bingung.", 1),
        SusunKalimatQuestion("Inang leja.", "Ibu letih.", 1),
        SusunKalimatQuestion("Ia laus.", "Dia berangkat.", 1),
        SusunKalimatQuestion("Ahmat merdea.", "Ahmad berjualan.", 1),
        SusunKalimatQuestion("Anggi meddem.", "Adik tidur.", 1),
        SusunKalimatQuestion("Namberru meridi.", "Bibi mandi.", 1),
        SusunKalimatQuestion("Manuk kabang.", "Ayam terbang.", 1),
        SusunKalimatQuestion("Ia mangan.", "Dia makan.", 1),
        SusunKalimatQuestion("Aku mangan nakan.", "Saya makan nasi.", 2),
        SusunKalimatQuestion("Bapa menurat buku.", "Ayah membaca buku.", 2),
        SusunKalimatQuestion("Dedahen mangan nakan.", "Adik makan nasi.", 1),
        SusunKalimatQuestion("Ali merdea isap.", "Ali berjualan rokok.", 2),
        SusunKalimatQuestion("Inang mardakan nakan.", "Ibu memasak nasi.", 2),
        SusunKalimatQuestion("Ia laus mi sabah.", "Dia pergi ke sawah.", 3),
        SusunKalimatQuestion("Kalak i main bola.", "Mereka bermain bola.", 2),
        SusunKalimatQuestion(
            "Inang medem i datas pedemen.",
            "Ibu tidur di atas tempat tidur.",
            2
        ),
        SusunKalimatQuestion("Kalak i mangani i sapo.", "Mereka makan di rumah.", 2),
        SusunKalimatQuestion("Kaka merdakan i dapur.", "Kakak memasak di dapur.", 1),
        SusunKalimatQuestion(
            "Bapa meridi mi lae mbelen.",
            "Ayah mandi ke sungai.",
            3
        ),
        SusunKalimatQuestion("Bapa ndungo ceggen.", "Ayah bangun pagi.", 2),
        SusunKalimatQuestion("Opung mulak cibon.", "Nenek pulang sore.", 2),
        SusunKalimatQuestion("Ia laus barinang.", "Dia pergi semalam.", 2),
        SusunKalimatQuestion("Empung laus mi Jakarta.", "Kakek pergi ke Jakarta.", 3)
    )
}
