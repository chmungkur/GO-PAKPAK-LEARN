package com.gopakpak.learn

import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.text.TextWatcher
import android.text.Editable

class LessonDetailActivity : GPLBaseActivity() {

    private lateinit var title: TextView
    private lateinit var description: TextView
    private lateinit var container: LinearLayout
    private lateinit var completeButton: Button
    private lateinit var previousButton: Button
    private lateinit var nextButton: Button

    private val categories = listOf(
        "Kosakata Dasar",
        "Salam dan Sapaan",
        "Nama Hewan",
        "Angka dan Bilangan",
        "Keluarga",
        "Tata Bahasa",
        "Kalimat Sederhana"
    )

    private var currentIndex = 0

    private val preferences by lazy {
        getSharedPreferences("learning_progress", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lesson_detail)
        val pageRoot = findViewById<android.view.ViewGroup>(android.R.id.content)
            .getChildAt(0) as LinearLayout

        pageRoot.removeViewAt(0)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = dp(20)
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


        title = findViewById(R.id.tvJudulDetail)
        description = findViewById(R.id.tvDeskripsiDetail)
        container = findViewById(R.id.containerDetail)
        completeButton = findViewById(R.id.btnSelesaiBelajar)
        pageRoot.setBackgroundColor(globalColors.background)

        title.setTextColor(globalColors.textPrimary)
        title.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(this, 24f)
        )
        description.setTextColor(globalColors.textSecondary)
        description.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(this, 14f)
        )




        currentIndex = intent.getIntExtra("lesson_index", 0)
            .coerceIn(0, categories.lastIndex)
        GPLStore.addHistory(this, "Materi", categories[currentIndex])

        previousButton = createNavigationButton("Sebelumnya")
        nextButton = createNavigationButton("Berikutnya")

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        previousButton.minimumHeight = dp(48)
        val previousParams = LinearLayout.LayoutParams(
            0, -2, 1f
        ).apply {
            marginEnd = dp(6)
        }

        nextButton.minimumHeight = dp(48)
        val nextParams = LinearLayout.LayoutParams(
            0, -2, 1f
        ).apply {
            marginStart = dp(6)
        }

        navigation.addView(previousButton, previousParams)
        navigation.addView(nextButton, nextParams)

        previousButton.setOnClickListener {
            if (currentIndex > 0) {
                currentIndex--
                showLesson()
            }
        }

        nextButton.setOnClickListener {
            if (currentIndex < categories.lastIndex) {
                currentIndex++
                showLesson()
            }
        }

        completeButton.setOnClickListener {
            val key = progressKey()
            val completed = preferences.getBoolean(key, false)

            preferences.edit()
                .putBoolean(key, !completed)
                .apply()

            updateCompleteButton()
        }

        val scrollView = container.parent as? android.widget.ScrollView
        val outer = scrollView?.parent as? LinearLayout

        outer?.addView(navigation, outer.childCount - 1)

        showLesson()
    }


    private fun setupResponsiveContentWidth(
        parent: LinearLayout,
        content: LinearLayout
    ) {
        val maxWidth = dp(720)

        fun updateWidth() {
            val availableWidth = parent.width
            if (availableWidth <= 0) return

            val targetWidth = minOf(maxWidth, availableWidth)
            val params = content.layoutParams as? LinearLayout.LayoutParams
                ?: return

            if (
                params.width != targetWidth ||
                params.gravity != Gravity.CENTER_HORIZONTAL
            ) {
                params.width = targetWidth
                params.gravity = Gravity.CENTER_HORIZONTAL
                content.layoutParams = params
            }
        }

        parent.addOnLayoutChangeListener {
                _, _, _, _, _, _, _, _, _ ->
            updateWidth()
        }

        parent.post { updateWidth() }
    }

    private fun createNavigationButton(label: String): Button {
        return Button(this).apply {
            text = TextFormat.titleCase(label)
            textSize = GPLTypography.textSize(this@LessonDetailActivity, 13f)
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (globalColors.isDark) globalColors.gold else globalColors.navy)
            background = themedBackground(14)
            backgroundTintList = null
            elevation = dp(1).toFloat()
        }
    }

    private fun progressKey(): String {
        return when (currentIndex) {
            2 -> "completed_animals"
            else -> "completed_${if (currentIndex > 2) currentIndex - 1 else currentIndex}"
        }
    }

    private fun showLesson() {
        val category = categories[currentIndex]

        title.text = TextFormat.titleCase(category)
description.text = TextFormat.titleCase(when (currentIndex) {
    0 -> "Pelajari kosakata dasar Bahasa Pakpak."
    1 -> "Kenali salam dan sapaan Bahasa Pakpak."
    2 -> "Kenali nama-nama hewan dalam Bahasa Pakpak."
    3 -> "Pelajari angka dalam Bahasa Pakpak."
    4 -> "Kenali sebutan anggota keluarga."
    5 -> "Pelajari tata bahasa Pakpak."
    6 -> "Belajar menyusun kalimat sederhana."
    else -> ""
        })
        container.removeAllViews()
val divider = android.view.View(this).apply {
    setBackgroundColor(
        if (globalColors.isDark) globalColors.gold else globalColors.navy
    )
}

val dividerParams = LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.MATCH_PARENT,
    dp(1)
).apply {
    bottomMargin = dp(16)
}

container.addView(divider, dividerParams)
when (currentIndex) {
    0 -> showVocabulary()

    1 -> {
        addText("SALAM DAN SAPAAN")
        addText("Njuah-njuah")
        addText("Arti: semoga sehat selalu.")
        addText("Salam khas Pakpak untuk membuka atau mengakhiri percakapan.")
    }

    2 -> showAnimals()

    3 -> showNumbers()

    4 -> showFamily()

    5 -> showGrammar()

    6 -> showSimpleSentences()
}
        previousButton.isEnabled = currentIndex > 0
        nextButton.isEnabled = currentIndex < categories.lastIndex

        updateCompleteButton()
    }



private fun showAnimals() {
    addText("Jumlah nama hewan: ${PakpakAnimalVocabulary.jumlahData}")

    val searchInput = GPLSearchField(this).apply {
        setSearchLabel("Cari kata Pakpak atau Indonesia...")
        setSearchColors(
            fill = globalColors.surfaceAlt,
            border = globalColors.border,
            active = globalColors.gold,
            text = globalColors.textPrimary,
            secondary = globalColors.textSecondary
        )
        
    }

    container.addView(
        searchInput,
        LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        }
    )

    val resultContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    container.addView(resultContainer)

    fun displayAnimalResults(keyword: String) {
        resultContainer.removeAllViews()
        val results = PakpakAnimalVocabulary.data.filter {
            it.indonesia.contains(keyword, true) ||
                (it.pakpak != "—" && it.pakpak.contains(keyword, true))
        }

        if (results.isEmpty()) {
            addResultText(resultContainer, "Nama hewan tidak ditemukan.")
            return
        }

        results.forEach { animal ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(7), dp(12), dp(7))
                background = themedBackground(18)
                elevation = dp(2).toFloat()
            }

            val pakpakText = TextView(this).apply {
                text = if (animal.pakpak == "—") "Belum diverifikasi"
                    else TextFormat.titleCase(animal.pakpak)
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 19f)
                setTextColor(if (globalColors.isDark) globalColors.gold else globalColors.navy)
                setTypeface(null, Typeface.BOLD)
            }

            val indonesiaText = TextView(this).apply {
                text = TextFormat.titleCase("Artinya: ${animal.indonesia}")
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 14f)
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(3), 0, 0)
            }


            card.addView(pakpakText)
            card.addView(indonesiaText)
            resultContainer.addView(
                card,
                LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            )
        }
    }

    searchInput.setOnDebouncedQueryListener { query ->
        displayAnimalResults(query)
    }

    displayAnimalResults("")
}

private fun showFamily() {
    addText("KELUARGA DAN KEKERABATAN PAKPAK")

    val familyData = listOf(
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

    addText("Jumlah data: ${familyData.size} istilah")

    val searchBar = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(4), dp(12), dp(4))
        background = themedBackground(16)
    }

    val searchInput = GPLSearchField(this).apply {
        setSearchLabel("Cari istilah atau artinya...")
        setSearchColors(
            fill = globalColors.surface,
            border = globalColors.border,
            active = globalColors.gold,
            text = globalColors.textPrimary,
            secondary = globalColors.textSecondary
        )
        setSearchBackgroundEnabled(false)
    }

    val clearButton = TextView(this).apply {
        text = "×"
        textSize = GPLTypography.textSize(this@LessonDetailActivity, 25f)
        gravity = Gravity.CENTER
        visibility = android.view.View.GONE
        setTextColor(globalColors.textSecondary)
        setPadding(dp(10), 0, dp(4), 0)
        setOnClickListener { searchInput.text.clear() }
    }

    searchBar.addView(
        searchInput,
        LinearLayout.LayoutParams(0, -2, 1f)
    )
    searchBar.addView(
        clearButton,
        LinearLayout.LayoutParams(dp(36), dp(48))
    )

    container.addView(
        searchBar,
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(16)
        }
    )

    val resultsContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    container.addView(resultsContainer)

    fun displayFamilyResults(keyword: String) {
        resultsContainer.removeAllViews()

        val results = familyData.filter {
            it.first.contains(keyword, ignoreCase = true) ||
            it.second.contains(keyword, ignoreCase = true)
        }

        if (results.isEmpty()) {
            addResultText(
                resultsContainer,
                "Istilah keluarga tidak ditemukan."
            )
            return
        }

        results.forEach { (term, meaning) ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(9), dp(14), dp(9))
                background = themedBackground(18)
            }

            val termText = TextView(this).apply {
                text = TextFormat.titleCase(term)
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 18f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (globalColors.isDark) globalColors.gold else globalColors.navy)
            }

            val meaningText = TextView(this).apply {
text = TextFormat.titleCase("Artinya: $meaning")                
              textSize = GPLTypography.textSize(this@LessonDetailActivity, 14f)
              setTextColor(globalColors.textSecondary)
                setPadding(0, dp(3), 0, 0)
            }

            card.addView(termText)
            card.addView(meaningText)

            resultsContainer.addView(
                card,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(7)
                }
            )
        }
    }

    searchInput.addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(
            s: CharSequence?, start: Int, count: Int, after: Int
        ) = Unit

        override fun onTextChanged(
            s: CharSequence?, start: Int, before: Int, count: Int
        ) {
            clearButton.visibility =
                if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        override fun afterTextChanged(s: Editable?) = Unit
    })

    searchInput.setOnDebouncedQueryListener { query ->
        displayFamilyResults(query)
    }

    displayFamilyResults("")
    
    addText("SULANG SILIMA")
    addText("1. Sinina situan (permangmang)")
    addText("2. Sinina penengah (persinabul)")
    addText("3. Sinina sikedeken (sikuraja)")
    addText("4. Puang (kula-kula)")
    addText("5. Berru")
}

private fun showGrammar() {
    addText("TATA BAHASA PAKPAK")

    addText("1. Fonologi")
    addText(
        "Mempelajari bunyi bahasa, pengucapan vokal, " +
        "konsonan, dan perbedaan bunyi."
    )

    addText("2. Morfologi")
    addText(
        "Mempelajari pembentukan kata, kata dasar, " +
        "imbuhan, pengulangan, dan gabungan kata."
    )

    addText("3. Sintaksis")
    addText(
        "Mempelajari susunan kata menjadi frasa, klausa, " +
        "dan kalimat."
    )

    addText("4. Unsur Kalimat")
    addText(
        "Subjek (S): hal atau orang yang dibicarakan.\n" +
        "Predikat (P): tindakan atau keadaan.\n" +
        "Objek (O): unsur yang dikenai tindakan.\n" +
        "Keterangan (K): informasi tambahan."
    )

    addText("5. Variasi Bahasa")
    addText(
        "Penggunaan bahasa dapat memiliki variasi " +
        "menurut suak, daerah, dan konteks percakapan."
    )
}


private fun showSimpleSentences() {

    addText(
      "KALIMAT SEDERHANA BAHASA PAKPAK" +
        "Pelajari contoh kalimat bahasa Pakpak beserta " +
        "arti dan susunannya dalam bahasa Indonesia."
    )

    addText("1. KALIMAT TENTANG KEADAAN")
    addText("Bapa melaga. — Ayah marah.")
    addText("Ia happu. — Dia bingung.")
    addText("Inang leja. — Ibu letih.")
    addText("Ani Kasah. — Ani rajin.")
    addText("Ia jengeng. — Dia nakal.")

    addText("2. KALIMAT TENTANG KEGIATAN")
    addText("Ia laus. — Dia berangkat.")
    addText("Ahmat merdea. — Ahmad berjualan.")
    addText("dedahen meddem. — Adik tidur.")
    addText("Namberru meridi. — Bibi mandi.")
    addText("Manuk kabang. — Ayam terbang.")
    addText("Bapa laus. — Ayah pergi.")
    addText("Ia mangan. — Dia makan.")
    addText("Inang merdaken. — Ibu memasak.")

    addText("3. KALIMAT DENGAN OBJEK")
    addText("Aku mangan nakan. — Saya makan nasi.")
    addText("Bapa menurat buku. — Ayah menulis buku.")
    addText("Dedahen mangan nakan. — Adik makan nasi.")
    addText("Ali merdea isap. — Ali berjualan rokok.")
    addText("Inang mardakan nakan. — Ibu memasak nasi.")

    addText("4. KALIMAT DENGAN KETERANGAN TEMPAT")
    addText("Ia laus mi sabah. — Dia pergi ke sawah.")
    addText("Kalak i main bola. — Mereka bermain bola.")
    addText(
        "Inang medem i datas pedemen. — " +
        "Ibu tidur di atas tempat tidur."
    )
    addText("Kalak i mangani i sapo. — Mereka makan di rumah.")
    addText("Kaka merdakan i dapur. — Kakak memasak di dapur.")
    addText("Bapa meridi mi lae mbelen. — Ayah mandi ke sungai.")

    addText("5. KALIMAT DENGAN KETERANGAN WAKTU")
    addText("Bapa ndungo ceggen. — Ayah bangun pagi.")
    addText("Opung mulak cibon. — Nenek pulang sore.")
    addText("Ia laus barinang. — Dia pergi semalam.")

    addText("6. KALIMAT TENTANG PERGI DAN PERJALANAN")
    addText("Bapa laus. — Ayah pergi.")
    addText("Empung laus mi Jakarta. — Kakek pergi ke Jakarta.")
    addText("Ia laus mi sabah. — Dia pergi ke sawah.")

    addText("7. KALIMAT TANYA")
    addText("Ise laus mi sadonang? — Siapa pergi ke sana?")
    addText(
        "Sadike mbue tamu karina? — " +
        "Berapa jumlah tamu semuanya?"
    )

    addText("8. KALIMAT PERINTAH DAN LARANGAN")
    addText("Dor ko roh misen! — Cepat kalian datang kemari!")
    addText("Garar ma utangmu i! — Bayarlah utangmu itu!")
    addText("Laus mo ko bagendari! — Pergilah kamu sekarang!")
    addText(
        "Oda ndorok ko mulak bagendadari! — " +
        "Tidak boleh kamu pulang sekarang!"
    )

    addText("MENGENAL SUSUNAN KALIMAT")

    addText("1. Subjek + Predikat (S-P)")
    addText("Bapa melaga. — Ayah marah.")
    addText("Ia mangan. — Dia makan.")

    addText("2. Subjek + Predikat + Objek (S-P-O)")
    addText("Aku mangan nakan. — Saya makan nasi.")
    addText("Inang mardakan nakan. — Ibu memasak nasi.")

    addText("3. Subjek + Predikat + Keterangan (S-P-K)")
    addText("Ia laus mi sabah. — Dia pergi ke sawah.")
    addText("Empung laus mi Jakarta. — Kakek pergi ke Jakarta.")

    addText("CATATAN PEMBELAJARAN")
    addText(
        "Contoh diambil dari dokumentasi ")
    addText(
        "Pola susunan di atas merupakan pengenalan awal. " +
        "Susunan dan makna setiap contoh perlu divalidasi "
    )
}


private fun showNumbers() {

    val numbers = listOf(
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

    val searchInput = GPLSearchField(this).apply {
        setSearchLabel("Cari angka atau nama Pakpak...")
        setSearchColors(
            fill = globalColors.surfaceAlt,
            border = globalColors.border,
            active = globalColors.gold,
            text = globalColors.textPrimary,
            secondary = globalColors.textSecondary
        )
        
    }

    container.addView(
        searchInput,
        LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        }
    )

    val resultsContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    container.addView(resultsContainer)

    fun showResults(query: String) {
        resultsContainer.removeAllViews()

        val filteredNumbers = numbers.filter { (number, pakpak) ->
            number.contains(query, ignoreCase = true) ||
            pakpak.contains(query, ignoreCase = true)
        }

        if (filteredNumbers.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = TextFormat.titleCase("Angka atau nama Pakpak tidak ditemukan.")
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 14f)
                setTextColor(
                    globalColors.textSecondary
                )
                setPadding(dp(8), dp(16), dp(8), dp(16))
            }
            resultsContainer.addView(emptyText)
            return
        }

        filteredNumbers.forEach { (number, pakpak) ->

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(7), dp(12), dp(7))
                background = themedBackground(18)
            }

            val numberText = TextView(this).apply {
                text = TextFormat.titleCase("Angka $number")
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 13f)
                setTextColor(
                    globalColors.textSecondary
                )
            }

            val pakpakText = TextView(this).apply {
                text = TextFormat.titleCase(pakpak)
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 18f)
                setTextColor(
                    if (globalColors.isDark) globalColors.gold else globalColors.navy
                )
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(3), 0, 0)
            }

            card.addView(numberText)
            card.addView(pakpakText)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(6)
            }

            resultsContainer.addView(card, params)
        }
    }

    searchInput.setOnDebouncedQueryListener { query ->
        showResults(query)
    }

    showResults("")
}

private fun showVocabulary() {
    addText("Jumlah kosakata: ${PakpakVocabulary.jumlahData}")

    val searchInput = GPLSearchField(this).apply {
        setSearchLabel("Cari kata Pakpak atau Indonesia...")
        setSearchColors(
            fill = globalColors.surfaceAlt,
            border = globalColors.border,
            active = globalColors.gold,
            text = globalColors.textPrimary,
            secondary = globalColors.textSecondary
        )
        
    }

    container.addView(
        searchInput,
        LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        }
    )

    val resultContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    container.addView(resultContainer)

    fun displayResults(keyword: String) {
        resultContainer.removeAllViews()

        val results = PakpakVocabulary.kosakataDasar.filter {
            it.pakpak.contains(keyword, ignoreCase = true) ||
            it.indonesia.contains(keyword, ignoreCase = true)
        }

        if (results.isEmpty()) {
            addResultText(resultContainer, "Kosakata tidak ditemukan.")
            return
        }

        results.forEach { vocabulary ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(7), dp(12), dp(7))
                background = themedBackground(18)
                elevation = dp(2).toFloat()
            }

            val pakpakText = TextView(this).apply {
                text = TextFormat.titleCase(vocabulary.pakpak)
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 19f)
                setTextColor(if (globalColors.isDark) globalColors.gold else globalColors.navy)
                setTypeface(null, Typeface.BOLD)
            }

            val indonesiaText = TextView(this).apply {
                text = TextFormat.titleCase("Artinya: ${vocabulary.indonesia}")
                textSize = GPLTypography.textSize(this@LessonDetailActivity, 14f)
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(3), 0, 0)
            }

            card.addView(pakpakText)
            card.addView(indonesiaText)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(6)
            }

            resultContainer.addView(card, params)
        }
    }

    searchInput.setOnDebouncedQueryListener { query ->
        displayResults(query)
    }

    displayResults("")
}
    private fun addResultText(
        parent: LinearLayout,
        value: String
    ) {
        val textView = TextView(this).apply {
            text = TextFormat.titleCase(value)
            textSize = GPLTypography.textSize(this@LessonDetailActivity, 15f)
            setTextColor(
                globalColors.textSecondary
            )
            setPadding(dp(16), dp(20), dp(16), dp(20))
        }

        parent.addView(textView)
    }

    private fun addText(value: String) {
        val textView = TextView(this).apply {
            text = value
            textSize = GPLTypography.textSize(this@LessonDetailActivity, 15f)
            setTextColor(
                globalColors.textPrimary
            )
            setPadding(dp(14), dp(9), dp(14), dp(9))
            background = themedBackground(18)
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(12)
        }

        container.addView(textView, params)
    }

    private fun updateCompleteButton() {
        val completed = preferences.getBoolean(progressKey(), false)

        completeButton.text = TextFormat.titleCase(
            if (completed) "Sudah Selesai ✓"
            else "Tandai Selesai"
        )
        completeButton.textSize = GPLTypography.textSize(this, 15f)
        completeButton.setTextColor(
            if (globalColors.isDark) globalColors.navy else android.graphics.Color.WHITE
        )
        completeButton.backgroundTintList = null
        completeButton.background = themedBackground(
            14,
            if (globalColors.isDark) globalColors.gold else globalColors.navy,
            if (globalColors.isDark) globalColors.gold else globalColors.navy
        )
    }

    private fun themedBackground(
        radiusDp: Int,
        fillColor: Int = globalColors.surface,
        strokeColor: Int = globalColors.border
    ): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            setStroke(dp(1), strokeColor)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}