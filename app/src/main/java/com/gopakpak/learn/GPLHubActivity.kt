  package com.gopakpak.learn

import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.util.TypedValue

/** Search, favorites, learning history, progress, profile, settings and app information. */
class GPLHubActivity : GPLBaseActivity() {
    private val globalPalette get() = GPLTheme.colors(this)
    private val darkMode get() = globalPalette.isDark
    private val navy get() = globalPalette.navy
    private val gold get() = globalPalette.gold
    private val cream get() = globalPalette.background
    private val ink get() = globalPalette.textPrimary
    private val surface get() = globalPalette.surface
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private var page = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page = intent.getStringExtra("hub_page") ?: "search"
        buildShell()
        when (page) {
            "search" -> showSearch()
            "favorite" -> showFavorites()
            "history" -> showHistory()
            "progress" -> showProgress()
            "profile" -> showProfile()
            "settings" -> showSettings()
            "about" -> showAbout()
            "privacy" -> showPrivacyPolicy()
            else -> showSearch()
        }
    }

    private fun buildShell() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cream)
        }

        val pageTitle = when (page) {
            "search" -> "Pencarian"
            "favorite" -> "Favorite"
            "history" -> "Riwayat Belajar"
            "progress" -> "Progres Belajar"
            "profile" -> "Profil Saya"
            "settings" -> "Pengaturan"
            "privacy" -> "Privacy Policy"
            else -> "Tentang GPL"
        }

        val header = GPLHeader.create(
            activity = this,
            title = pageTitle,
            darkMode = darkMode,
            fontScale = GPLTypography.scale(this)
        )
        root.addView(header)

        val scroll = ScrollView(this).apply {
            setFillViewport(true)
        }

        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }

        val contentFrame = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }

        val maxContentWidth = dp(600)

        contentFrame.addView(
            body,
            FrameLayout.LayoutParams(
                maxContentWidth,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            )
        )

        fun updateResponsiveContentWidth() {
            val availableWidth = scroll.width
            if (availableWidth <= 0) return

            val targetWidth = minOf(maxContentWidth, availableWidth)
            val params = body.layoutParams as FrameLayout.LayoutParams

            if (params.width != targetWidth) {
                params.width = targetWidth
                body.layoutParams = params
            }
        }

        scroll.addView(
            contentFrame,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        scroll.addOnLayoutChangeListener {
            _, _, _, _, _, _, _, _, _ ->
            updateResponsiveContentWidth()
        }

        scroll.post {
            updateResponsiveContentWidth()
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun showSearch() {
// HEADER PREMIUM GLOBAL SEARCH
val searchHeader = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    setPadding(dp(18), dp(18), dp(18), dp(18))
    background = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(
            Color.rgb(10, 27, 61),
            Color.rgb(24, 43, 78)
        )
    ).apply {
        cornerRadius = dp(18).toFloat()
        setStroke(dp(1), gold)
    }
    elevation = dp(3).toFloat()
}

val headerRow = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
}

val headerTitle = TextView(this).apply {
    text = TextFormat.titleCase("PENCARIAN GLOBAL")
    textSize = GPLTypography.textSize(this@GPLHubActivity, 17f)
    setTextColor(Color.WHITE)
    setTypeface(null, Typeface.BOLD)
    letterSpacing = 0.06f
}

headerRow.addView(
    headerTitle,
    LinearLayout.LayoutParams(0, -2, 1f)
)

val ornament = TextView(this).apply {
    text = "◇  ◆  ◇"
    textSize = 15f
    setTextColor(gold)
    alpha = 0.55f
}

headerRow.addView(ornament)
searchHeader.addView(headerRow)

val subtitle = TextView(this).apply {
    text = "Temukan kosakata, ungkapan, percakapan, dan materi Bahasa Pakpak."
    textSize = GPLTypography.textSize(this@GPLHubActivity, 13f)
    setTextColor(Color.rgb(224, 225, 231))
    setPadding(0, dp(8), 0, 0)
setLineSpacing(dp(2).toFloat(), 1f)
}

searchHeader.addView(subtitle)
body.addView(searchHeader, match(-2, 4))

// KOLOM PENCARIAN - FIXED
val field = GPLSearchField(this).apply {
    setSearchLabel("Cari kata Pakpak atau Indonesia...")
    setSearchColors(
        fill = surface,
        border = globalPalette.border,
        active = gold,
        text = ink,
        secondary = globalPalette.textSecondary
    )
    minHeight = dp(48)
}

body.addView(
    field,
    LinearLayout.LayoutParams(
        -1,
        dp(48)
    ).apply {
        topMargin = dp(16)
    }
)


    val results = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    body.addView(results, match(-2, 14))

    // Data Umpama dimuat sekali untuk Pencarian Global.
    val umpamaItems = UmpamaRepository.load(this)

    val run: (Boolean) -> Unit = { hideKeyboard ->
        val q = field.text.toString().trim()
        results.removeAllViews()

        if (q.isBlank()) {
            results.addView(
                textView("Masukkan kata yang ingin dicari.", 14f, ink, false),
                match(-2, 8)
            )
        } else {
            val seen = mutableSetOf<String>()
            var found = false

            // KOSAKATA
            val vocab = PakpakVocabulary.kosakataDasar.filter {
                it.pakpak.contains(q, true) ||
                it.indonesia.contains(q, true)
            }

            if (vocab.isNotEmpty()) {
                addSearchSection(results, "KOSAKATA")
                vocab.forEach { v ->
                    val key = "v:${v.pakpak.lowercase()}"
                    if (seen.add(key)) {
                        addResult(results, v.pakpak, v.indonesia, key, premium = true)
                        found = true
                    }
                }
            }

                        // UMPAMA
            val matchedUmpama = umpamaItems.filter {
                it.pakpak.contains(q, true) ||
                    it.artiIndonesia.contains(q, true)
            }

            if (matchedUmpama.isNotEmpty()) {
                addSearchSection(results, "UMPAMA")
                matchedUmpama.forEach { item ->
                    val key = "u:${item.id}"
                    if (seen.add(key)) {
                        addUmpamaFavoriteResult(results, item, key)
                        found = true
                    }
                }
            }

            // NAMA HEWAN
            val animals = PakpakAnimalVocabulary.data.filter {
                it.indonesia.contains(q, true) ||
                    (it.pakpak != "—" && it.pakpak.contains(q, true))
            }
            if (animals.isNotEmpty()) {
                addSearchSection(results, "NAMA HEWAN")
                animals.forEach { animal ->
                    val key = "a:${animal.indonesia.lowercase()}"
                    if (seen.add(key)) {
                        val label = if (animal.pakpak == "—") "Belum diverifikasi" else animal.pakpak
                        val meaning = if (animal.pakpak == "—") {
                            "${animal.indonesia} · nama Pakpak perlu verifikasi"
                        } else animal.indonesia
                        addResult(results, label, meaning, key, premium = true)
                        found = true
                    }
                }
            }

// UNGKAPAN DAN LATIHAN
            val pairs = LearningData.pairs.filter {
                it.pakpak.contains(q, true) ||
                it.indonesia.contains(q, true)
            }.take(30)

            if (pairs.isNotEmpty()) {
                addSearchSection(results, "UNGKAPAN & LATIHAN")
                pairs.forEach { p ->
                    val key = "p:${p.pakpak.lowercase()}"
                    if (seen.add(key)) {
                        addResult(results, p.pakpak, p.indonesia, key)
                        found = true
                    }
                }
            }

            // MATERI BELAJAR
            val materials = listOf(
                "Kosakata Dasar",
                "Salam dan Sapaan",
                "Nama Hewan",
                "Angka dan Bilangan",
                "Keluarga",
                "Tata Bahasa",
                "Kalimat Sederhana"
            )

            val matchedMaterials = materials.filter {
                it.contains(q, true)
            }

            if (matchedMaterials.isNotEmpty()) {
                addSearchSection(results, "MATERI BELAJAR")
                matchedMaterials.forEach { material ->
                    val key = "m:${material.lowercase()}"
                    if (seen.add(key)) {
                        addMaterialResult(results, material, key, premium = true)
                        found = true
                    }
                }
            }

            // PERCAKAPAN
            val groups = SubmenuDetailActivity.getAllConversations()

            groups.forEach { group ->
                val category = group.first

                val matched = group.second.mapNotNull { conversation ->
                    val matchingLines = conversation.lines.filter { line ->
                        line.pakpak.contains(q, true) ||
                        line.indonesia.contains(q, true)
                    }

                    val categoryMatch = category.contains(q, true)
                    val titleMatch = conversation.title.contains(q, true)

                    if (categoryMatch || titleMatch || matchingLines.isNotEmpty()) {
                        val displayLines = (
                            if (matchingLines.isNotEmpty()) matchingLines
                            else conversation.lines
                        ).take(3)

                        val preview = displayLines.joinToString("\n") {
                            "${it.pakpak}\n${it.indonesia}"
                        }

                        Triple(
                            conversation.title,
                            preview,
                            "c:${category.lowercase()}:${conversation.title.lowercase()}"
                        )
                    } else {
                        null
                    }
                }

                if (matched.isNotEmpty()) {
                    addSearchSection(results, category.uppercase())

                    matched.forEach { item ->
                        if (seen.add(item.third)) {
                            addConversationResult(
                                results,
                                category,
                                item.first,
                                item.second,
                                item.third,
                              premium = true
                            )
                            found = true
                        }
                    }
                }
            }

            if (!found) {
                results.addView(
                    textView(
                        "Belum ada hasil yang cocok. Coba kata lain.",
                        14f, ink, false
                    ),
                    match(-2, 8)
                )
            }
        }

        if (hideKeyboard) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(field.windowToken, 0)
        }
    }

    field.setOnDebouncedQueryListener(160L) {
        run(false)
    }

    field.setOnEditorActionListener { _, _, _ ->
        run(true)
        true
    }

}

private fun addSearchSection(parent: LinearLayout, title: String) {

    val section = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(2), dp(8), dp(2), dp(6))
    }

    // Garis emas pendek
    val accent = View(this).apply {
        setBackgroundColor(gold)
    }

    section.addView(
        accent,
        LinearLayout.LayoutParams(dp(24), dp(2))
    )

    // Judul kategori
    val label = TextView(this).apply {
        text = TextFormat.titleCase(title)
        textSize = GPLTypography.textSize(this@GPLHubActivity, 12f)
        setTextColor(gold)
        setTypeface(null, Typeface.BOLD)
        letterSpacing = 0.08f
        setPadding(dp(9), 0, dp(10), 0)
    }

    section.addView(label)

    // Garis pemisah
    val divider = View(this).apply {
        setBackgroundColor(gold)
        alpha = 0.35f
    }

    section.addView(
        divider,
        LinearLayout.LayoutParams(0, dp(1), 1f)
    )

    parent.addView(section, match(-2, 16))
}

private fun addConversationResult(
    parent: LinearLayout,
    category: String,
    title: String,
    preview: String,
    key: String,
    premium: Boolean = false
) {
    val c = if (premium) premiumSearchCard() else card()

    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    val content = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    content.addView(textView(title, 16f, ink, true))
    content.addView(textView(preview, 13f, ink, false))

    row.addView(
        content,
        LinearLayout.LayoutParams(0, -2, 1f)
    )

    if (premium) {
        row.addView(searchOrnament())
    }

    val fav = TextView(this).apply {
        text = if (GPLStore.isFavorite(this@GPLHubActivity, key)) "★" else "☆"
        textSize = 26f
        setTextColor(gold)
        gravity = Gravity.CENTER
        minimumWidth = dp(48)
        minimumHeight = dp(48)
        setPadding(dp(10), 0, 0, 0)
    }

    fav.setOnClickListener {
        val on = GPLStore.toggleFavorite(this@GPLHubActivity, key)
        fav.text = if (on) "★" else "☆"

        Toast.makeText(
            this,
            if (on) "Percakapan ditambahkan ke Favorite"
            else "Percakapan dihapus dari Favorite",
            Toast.LENGTH_SHORT
        ).show()
    }

    row.addView(fav)
    c.addView(row)

    c.setOnClickListener {
        GPLStore.addHistory(this, "Percakapan", title, category)

        startActivity(
            Intent(this, SubmenuDetailActivity::class.java).apply {
                putExtra("parent_title", "Percakapan")
                putExtra("submenu_title", category)
                putExtra("menu_key", "percakapan")
            }
        )
    }

    parent.addView(c, match(-2, 8))
}

private fun addResult(
    parent: LinearLayout,
    pakpak: String,
    meaning: String,
    key: String,
    premium: Boolean = false
) {
    val c = if (premium) premiumSearchCard() else card()

    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    val labels = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    labels.addView(textView(pakpak, 16f, ink, true))
    labels.addView(textView(meaning, 14f, ink, false))

    row.addView(
        labels,
        LinearLayout.LayoutParams(0, -2, 1f)
    )

    if (premium) {
        row.addView(searchOrnament())
    }

    val fav = TextView(this).apply {
        text = if (GPLStore.isFavorite(this@GPLHubActivity, key)) "★" else "☆"
        textSize = 26f
        setTextColor(gold)
        gravity = Gravity.CENTER
        minimumWidth = dp(48)
        minimumHeight = dp(48)
        setPadding(dp(12), 0, 0, 0)
    }

    fav.setOnClickListener {
        val on = GPLStore.toggleFavorite(this@GPLHubActivity, key)
        fav.text = if (on) "★" else "☆"

        Toast.makeText(
            this,
            if (on) "Ditambahkan ke Favorite" else "Dihapus dari Favorite",
            Toast.LENGTH_SHORT
        ).show()
    }

    row.addView(fav)
    c.addView(row)

    c.setOnClickListener {
        GPLStore.learnedWord(this, pakpak)
        GPLStore.addHistory(this, "Kosakata", pakpak, meaning)
        showDetail(pakpak, meaning, key)
    }

    parent.addView(c, match(-2, 8))
}

private fun addUmpamaFavoriteResult(
    parent: LinearLayout,
    item: UmpamaItem,
    key: String
) {
    val c = card()
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    val labels = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    labels.addView(textView(item.pakpak, 16f, ink, true))
    labels.addView(textView(item.artiIndonesia, 14f, ink, false))

    row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))

    val star = TextView(this).apply {
        text = if (GPLStore.isFavorite(this@GPLHubActivity, key))
            "★" else "☆"
        textSize = 26f
        setTextColor(gold)
        gravity = Gravity.CENTER
        minimumWidth = dp(48)
        minimumHeight = dp(48)
        setPadding(dp(12), 0, 0, 0)
    }

    star.setOnClickListener {
        val on = GPLStore.toggleFavorite(this@GPLHubActivity, key)
        star.text = if (on) "★" else "☆"
        Toast.makeText(
            this,
            if (on) "Ditambahkan ke Favorite"
            else "Dihapus dari Favorite",
            Toast.LENGTH_SHORT
        ).show()
    }

    row.addView(star)
    c.addView(row)

    c.setOnClickListener {
        GPLStore.addHistory(this, "Umpama", item.pakpak)
        showDetail(item.pakpak, item.artiIndonesia, key)
    }

    parent.addView(c, match(-2, 8))
}

private fun addMaterialResult(
    parent: LinearLayout,
    title: String,
    key: String,
    premium: Boolean = false
) {
    val c = if (premium) premiumSearchCard() else card()

    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    row.addView(
        textView("📘  $title", 15f, ink, true),
        LinearLayout.LayoutParams(0, -2, 1f)
    )

    if (premium) {
        row.addView(searchOrnament())
    }

    val fav = TextView(this).apply {
        text = if (GPLStore.isFavorite(this@GPLHubActivity, key)) "★" else "☆"
        textSize = 26f
        setTextColor(gold)
        gravity = Gravity.CENTER
        minimumWidth = dp(48)
        minimumHeight = dp(48)
        setPadding(dp(10), 0, 0, 0)
    }

    fav.setOnClickListener {
        val on = GPLStore.toggleFavorite(this@GPLHubActivity, key)
        fav.text = if (on) "★" else "☆"
    }

    row.addView(fav)
    c.addView(row)

    c.setOnClickListener {
        val index = listOf(
            "Kosakata Dasar",
            "Salam dan Sapaan",
            "Nama Hewan",
            "Angka dan Bilangan",
            "Keluarga",
            "Tata Bahasa",
            "Kalimat Sederhana"
        ).indexOf(title).coerceAtLeast(0)

        GPLStore.addHistory(this, "Materi", title)

        startActivity(
            Intent(this, LessonDetailActivity::class.java)
                .putExtra("lesson_index", index)
                .putExtra("lesson_category", title)
        )
    }

    parent.addView(c, match(-2, 8))
}
    private fun showDetail(word: String, meaning: String, key: String) {
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle(word).setMessage("Arti Bahasa Indonesia: $meaning")
            .setPositiveButton(if (GPLStore.isFavorite(this, key)) "Hapus Favorite" else "Tambah Favorite") { _, _ ->
                GPLStore.toggleFavorite(this, key)
                Toast.makeText(this, "Favorite diperbarui", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("Tutup", null).create()
        dialog.show()
    }

private fun showFavorites() {
    val values = GPLStore.favorites(this)

    addText(
        "Kumpulan kata, ungkapan, materi, dan percakapan yang kamu simpan.",
        14f, ink
    )

    if (values.isEmpty()) {
        addText(
            "Belum ada Favorite. Gunakan ikon bintang pada hasil pencarian untuk menyimpan.",
            14f, ink, top = 18
        )
        return
    }

    val filters = listOf(
        "Semua",
        "Kosakata",
        "Nama Hewan",
        "Ungkapan",
        "Materi",
        "Percakapan",
        "Umpama"
    )

    val filterScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        clipToPadding = false
    }

    val filterRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(2), dp(2), dp(2), dp(2))
    }

    filterScroll.addView(
        filterRow,
        android.widget.FrameLayout.LayoutParams(-2, -1)
    )

    filterScroll.minimumHeight = dp(54)
    body.addView(
        filterScroll,
        LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(8)
        }
    )

    val list = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    body.addView(list, match(-2, 8))

    val umpamaById = UmpamaRepository.load(this).associateBy { it.id }

    fun render(kind: String) {
        list.removeAllViews()

        GPLStore.favorites(this).sorted().forEach { key ->

            val matches = when (kind) {
                "Semua" -> true
                "Kosakata" -> key.startsWith("v:")
                  "Nama Hewan" -> key.startsWith("a:")
                "Ungkapan" -> key.startsWith("p:")
                "Materi" -> key.startsWith("m:")
                "Percakapan" -> key.startsWith("c:")
                "Umpama" -> key.startsWith("u:")
                else -> false
            }

            if (!matches) return@forEach

            when {
                key.startsWith("u:") -> {
                val item = umpamaById[key.substringAfter("u:")]
                if (item != null) {
                    addUmpamaFavoriteResult(list, item, key)
                }
            }
            key.startsWith("c:") -> {
                    val parts = key.split(":", limit = 3)

                    if (parts.size == 3) {
                        val category = parts[1]
                        val title = parts[2]

                        val conversation = SubmenuDetailActivity
                            .getAllConversations()
                            .firstOrNull {
                                it.first.equals(category, true)
                            }
                            ?.second
                            ?.firstOrNull {
                                it.title.equals(title, true)
                            }

                        if (conversation != null) {
                            val preview = conversation.lines
                                .take(3)
                                .joinToString("\n") {
                                    "${it.pakpak}\n${it.indonesia}"
                                }

                            addConversationResult(list, category, conversation.title, preview, key, premium = true)
                        }
                    }
                }

                key.startsWith("m:") -> {
                    val raw = key.substringAfter("m:")

                    val material = listOf(
                        "Kosakata Dasar",
                        "Salam dan Sapaan",
                        "Nama Hewan",
                        "Angka dan Bilangan",
                        "Keluarga",
                        "Tata Bahasa",
                        "Kalimat Sederhana"
                    ).firstOrNull {
                        it.equals(raw, true)
                    } ?: raw

                    addMaterialResult(list, material, key, premium = true)
                }

                                  key.startsWith("a:") -> {
                      val raw = key.substringAfter("a:")
                      val animal = PakpakAnimalVocabulary.data.firstOrNull {
                          it.indonesia.equals(raw, true)
                      }
                      if (animal != null) {
                          val label = if (animal.pakpak == "—") "Belum diverifikasi" else animal.pakpak
                          val meaning = if (animal.pakpak == "—") {
                              "${animal.indonesia} · nama Pakpak perlu verifikasi"
                          } else animal.indonesia
                          addResult(list, label, meaning, key, premium = true)
                      }
                  }

                  key.startsWith("v:") || key.startsWith("p:") -> {
                    val raw = key.substringAfter(":")

                    val pair = if (key.startsWith("v:")) {
                        PakpakVocabulary.kosakataDasar
                            .firstOrNull {
                                it.pakpak.equals(raw, true)
                            }
                            ?.let { it.pakpak to it.indonesia }
                    } else {
                        LearningData.pairs
                            .firstOrNull {
                                it.pakpak.equals(raw, true)
                            }
                            ?.let { it.pakpak to it.indonesia }
                    }

                    if (pair != null) {
                        addResult(list, pair.first, pair.second, key, premium = true)
                    }
                }
            }
        }
    }

    fun styleFilterChip(chip: TextView, selected: Boolean) {
        chip.background = rounded(
            if (selected) navy else surface,
            20,
            if (selected) gold else
                globalPalette.border
        )
        chip.setTextColor(if (selected) Color.WHITE else ink)
    }

    filters.forEach { kind ->
        val chip = TextView(this).apply {
            text = kind
            textSize = GPLTypography.textSize(this@GPLHubActivity, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            includeFontPadding = false
            minWidth = dp(74)
            setPadding(dp(16), 0, dp(16), 0)
        }

        styleFilterChip(chip, kind == "Semua")
        chip.minimumHeight = dp(48)

        chip.setOnClickListener {
            for (i in 0 until filterRow.childCount) {
                val item = filterRow.getChildAt(i) as TextView
                styleFilterChip(item, item.text.toString() == kind)
            }
            render(kind)
        }

        filterRow.addView(
            chip,
            LinearLayout.LayoutParams(-2, -2).apply {
                marginEnd = dp(8)
            }
        )
    }

    render("Semua")
}
    private fun showHistory() {
        addText("Aktivitas belajar terbaru tersimpan di perangkat ini.", 14f, ink)
        val entries = GPLStore.history(this)
        if (entries.isEmpty()) addText("Belum ada riwayat. Aktivitas belajar akan muncul di sini.", 14f, ink, top = 18)
        entries.forEach { item ->
            val date = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID")).format(Date(item.optLong("time")))
            val c = card()
            c.elevation = dp(2).toFloat()
            c.addView(textView(item.optString("title"), 16f, ink, true))
            c.addView(textView("${item.optString("type")} • $date", 12f, ink, false))
            if (item.optString("detail").isNotBlank()) c.addView(textView(item.optString("detail"), 13f, ink, false))
            body.addView(c, match(-2, 10))
        }
        if (entries.isNotEmpty()) addButton("Hapus Riwayat", navy, Color.WHITE) {
            android.app.AlertDialog.Builder(this).setMessage("Hapus seluruh riwayat belajar?").setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ ->
                    GPLStore.clearHistory(this)
                    body.removeAllViews()
                    showHistory()
                }.show()
        }
    }

    private fun showProgress() {
        val progress = getSharedPreferences("learning_progress", MODE_PRIVATE)
        val completed = (0 until 6).count {
            progress.getBoolean("completed_$it", false)
        } + if (progress.getBoolean("completed_animals", false)) 1 else 0
        val quiz = getSharedPreferences("quiz_results", MODE_PRIVATE)
        val attempts = quiz.getInt("attempts", 0)
        val best = quiz.getInt("best_score", 0)
        val learned = GPLStore.learnedCount(this)
        val historyCount = GPLStore.history(this).size
        statCard("Kosakata dibuka", learned.toString())
        statCard("Materi selesai", "$completed / 7")
        statCard("Percobaan kuis", attempts.toString())
        statCard("Nilai terbaik", "$best / 100")
        statCard("Aktivitas tercatat", historyCount.toString())
        val pct = completed * 100 / 7
        addText("Penyelesaian materi: $pct%", 15f, navy, true, 18)
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        bar.max = 100
        bar.progress = pct
        bar.progressDrawable = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.bg_gpl_progress)
        body.addView(bar, match(14, 10))
        addText("Lencana Pencapaian", 18f, navy, true, 24)
        val badges = listOf(
            "🌱 Langkah Pertama" to (historyCount >= 1),
            "📚 Penjelajah 50 Kata" to (learned >= 50),
            "🏅 Materi Pertama Selesai" to (completed >= 1),
            "🎯 Kuis Pertama" to (attempts >= 1),
            "⭐ Nilai Hebat" to (best >= 80),
            "🏆 Pembelajar Tekun" to (completed == 7 && attempts >= 5)
        )
        badges.forEach { (name, unlocked) ->
            val c = card(); c.elevation = dp(2).toFloat(); c.addView(textView("${if (unlocked) "✓" else "○"}  $name", 15f, if (unlocked) globalPalette.gold else globalPalette.textSecondary, true))
            val status = textView(if (unlocked) "Terbuka" else "Belum terbuka", 12f, ink, false)
            status.setPadding(0, dp(4), 0, 0)
            c.addView(status)
            body.addView(c, match(-2, 9))
        }
    }


private fun showProfile() {

    addText(
        "Kelola identitas dan aktivitas belajar Anda.",
        14f,
        ink
    )

    addText(
        "INFORMASI PROFIL",
        12f,
        gold,
        true,
        14
    )

    // LABEL AVATAR
    addText("Avatar (Emoji)", 14f, ink, true, 8)

    // KOLOM AVATAR
    val avatar = EditText(this).apply {
        hint = "Contoh: 🌿"
        textSize = GPLTypography.textSize(this@GPLHubActivity, 20f)
        setText(GPLStore.avatar(this@GPLHubActivity))
        setTextColor(ink)
        setHintTextColor(
            globalPalette.textSecondary
        )
        setSingleLine(true)
        gravity = Gravity.CENTER_VERTICAL
        minHeight = dp(56)
        setPadding(dp(18), dp(8), dp(18), dp(8))
        background = rounded(surface, 16, globalPalette.border)
    }

    body.addView(
        avatar,
        LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(6)
        }
    )

    // LABEL NAMA
    addText("Nama panggilan", 14f, ink, true, 14)

    // KOLOM NAMA
    val name = EditText(this).apply {
        hint = "Masukkan nama Anda..."
        textSize = GPLTypography.textSize(this@GPLHubActivity, 15f)
        setText(GPLStore.profileName(this@GPLHubActivity))
        setTextColor(ink)
        setHintTextColor(
            globalPalette.textSecondary
        )
        setSingleLine(true)
        gravity = Gravity.CENTER_VERTICAL
        minHeight = dp(56)
        setPadding(dp(18), dp(8), dp(18), dp(8))
        background = rounded(surface, 16, globalPalette.border)
    }

    body.addView(
        name,
        LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(6)
        }
    )

    // TOMBOL SIMPAN PROFIL
    val saveButton = TextView(this).apply {
        text = TextFormat.titleCase("✓   SIMPAN PROFIL")
        textSize = GPLTypography.textSize(this@GPLHubActivity, 15f)
        setTextColor(navy)
        setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER
        minimumHeight = dp(48)
        letterSpacing = 0.04f
        background = rounded(gold, 14, gold)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        elevation = dp(3).toFloat()
        isClickable = true
        isFocusable = true
    }

    saveButton.setOnClickListener {

        GPLStore.saveProfile(
            this,
            name.text.toString().ifBlank {
                "Sahabat Pakpak"
            },
            avatar.text.toString().ifBlank {
                "🌿"
            }
        )

        Toast.makeText(
            this,
            "Profil berhasil disimpan",
            Toast.LENGTH_SHORT
        ).show()
    }

    body.addView(
        saveButton,
        LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(14)
        }
    )

    // STATISTIK BELAJAR
    addText("STATISTIK BELAJAR", 12f, gold, true, 26)

    val progress = getSharedPreferences(
        "learning_progress",
        MODE_PRIVATE
    )

    val completed = (0 until 6).count {
        progress.getBoolean("completed_$it", false)
    } + if (progress.getBoolean("completed_animals", false)) 1 else 0

    statCard("Materi selesai", "$completed / 7")

    statCard(
        "Kosakata dipelajari",
        GPLStore.learnedCount(this).toString()
    )

    statCard(
        "Lencana terbuka",
        unlockedBadges().toString()
    )
}
      
    private fun unlockedBadges(): Int {
        val progress = getSharedPreferences("learning_progress", MODE_PRIVATE)
        val completed = (0 until 6).count {
            progress.getBoolean("completed_$it", false)
        } + if (progress.getBoolean("completed_animals", false)) 1 else 0
        val quiz = getSharedPreferences("quiz_results", MODE_PRIVATE)
        val attempts = quiz.getInt("attempts", 0); val best = quiz.getInt("best_score", 0)
        val history = GPLStore.history(this).size; val learned = GPLStore.learnedCount(this)
        return listOf(history >= 1, learned >= 50, completed >= 1, attempts >= 1, best >= 80, completed == 7 && attempts >= 5).count { it }
    }

    private fun showSettings() {
        addText("Sesuaikan tampilan dan kenyamanan belajar.", 14f, ink, top = 2)
        val prefs = GPLStore.settings(this)

        // Migrate the previous two-level font setting to the new three-level scale.
        if (!prefs.getBoolean("font_size_v2_migrated", false)) {
            val oldSize = prefs.getInt("font_size", 0)
            prefs.edit().putInt("font_size", if (oldSize == 1) 2 else 1)
                .putBoolean("font_size_v2_migrated", true).apply()
        }

        val appearance = card().apply { setPadding(dp(16), dp(16), dp(16), dp(16)); elevation = dp(2).toFloat() }
        appearance.addView(textView("PREFERENSI APLIKASI", 12f, gold, true))

        val sound = CheckBox(this).apply {
            text = "Efek suara"
            textSize = GPLTypography.textSize(this@GPLHubActivity, 14f)
            setTextColor(ink)
            buttonTintList = android.content.res.ColorStateList.valueOf(gold)
            isChecked = prefs.getBoolean("sound", true)
            setPadding(0, dp(8), 0, dp(4))
            minHeight = dp(48)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("sound", checked).apply() }
        }
        appearance.addView(sound, match(-2, 8))
        body.addView(appearance, match(-2, 16))

        val reading = card().apply { setPadding(dp(16), dp(16), dp(16), dp(16)); elevation = dp(2).toFloat() }
        reading.addView(textView("KENYAMANAN MEMBACA", 12f, gold, true))
        reading.addView(textView("Ukuran teks", 16f, ink, true).apply {
            setPadding(0, dp(10), 0, dp(2))
        })
        reading.addView(textView("Atur ukuran tulisan pada halaman pendukung.", 12f, ink, false))
        reading.addView(textView("Ketuk salah satu pilihan untuk mengubah ukuran teks.", 11f, ink, false))
        val sizeOptions = listOf("Kecil", "Normal", "Besar")
        val size = segmentedChoice(sizeOptions, prefs.getInt("font_size", 1).coerceIn(0, 2)) { position ->
            prefs.edit().putInt("font_size", position).apply()
            recreate()
        }
        reading.addView(size, match(dp(62), 12))
        body.addView(reading, match(-2, 12))

        val about = card().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            isClickable = true
            isFocusable = true
        }
        val aboutLabels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        aboutLabels.addView(textView("Tentang GO PAKPAK LEARN", 15f, ink, true))
        aboutLabels.addView(textView("Identitas, visi, misi, dan informasi aplikasi", 12f, ink, false))
        about.addView(aboutLabels, LinearLayout.LayoutParams(0, -2, 1f))
        about.addView(textView("›", 28f, gold, true))
        about.setOnClickListener {
            startActivity(Intent(this, GPLHubActivity::class.java).putExtra("hub_page", "about"))
        }
        body.addView(about, match(-2, 12))
        addText("Pengaturan disimpan di perangkat ini.", 12f, ink, top = 14)
    }

    /** A visible, equal-width segmented selector with a clear selected state. */
    private fun segmentedChoice(
        options: List<String>,
        initial: Int,
        onSelected: (Int) -> Unit
    ): LinearLayout {
        val previewSizes = listOf(12f, 15f, 18f)
        val group = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val buttons = mutableListOf<LinearLayout>()
        val samples = mutableListOf<TextView>()
        val labels = mutableListOf<TextView>()
        var selected = initial.coerceIn(options.indices)

        fun render() {
            buttons.forEachIndexed { index, button ->
                val active = index == selected
                button.background = rounded(
                    if (active) navy else globalPalette.surface,
                    10,
                    if (active) gold else globalPalette.border
                )
                samples[index].setTextColor(if (active) gold else navy)
                labels[index].setTextColor(if (active) Color.WHITE else ink)
                samples[index].typeface =
                    if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                labels[index].typeface =
                    if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                button.contentDescription =
                    options[index] + if (active) ", dipilih" else ""
            }
        }

        options.forEachIndexed { index, option ->
            val button = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                minimumHeight = dp(52)
                setPadding(dp(2), dp(4), dp(2), dp(4))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (selected != index) {
                        selected = index
                        render()
                        onSelected(index)
                    }
                }
            }

            val sample = TextView(this).apply {
                text = "Aa"
                textSize = GPLTypography.textSize(
                    this@GPLHubActivity, previewSizes[index]
                )
                gravity = Gravity.CENTER
            }

            val label = TextView(this).apply {
                text = TextFormat.titleCase(option)
                textSize = GPLTypography.textSize(this@GPLHubActivity, 10f)
                gravity = Gravity.CENTER
            }

            samples.add(sample)
            labels.add(label)
            buttons.add(button)

            button.addView(sample, LinearLayout.LayoutParams(-2, -2))
            button.addView(label, LinearLayout.LayoutParams(-2, -2))

            group.addView(
                button,
                LinearLayout.LayoutParams(0, dp(50), 1f).apply {
                    if (index > 0) marginStart = dp(6)
                }
            )
        }

        render()
        return group
    }

    private fun showAbout() {
        fun styledText(
            value: String,
            size: Float,
            color: Int,
            bold: Boolean = false,
            lineSpacing: Int = 4
        ) = TextView(this).apply {
            text = value
            textSize = GPLTypography.textSize(this@GPLHubActivity, size)
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setLineSpacing(dp(lineSpacing).toFloat(), 1f)
        }

        fun addAboutCard(title: String, detail: String) {
            val c = card().apply {
                setPadding(dp(16), dp(14), dp(16), dp(14))
                elevation = dp(2).toFloat()
            }
            c.addView(styledText(title, 15f, navy, true))
            c.addView(styledText(detail, 14f, ink), LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(7)
            })
            body.addView(c, match(-2, 10))
        }

        // HEADER
        body.addView(styledText("GO PAKPAK LEARN", 22f, if (darkMode) android.graphics.Color.WHITE else navy, true))
        body.addView(
            styledText("Melestarikan Bahasa, Membangun Generasi.", 14f, gold, true),
            match(-2, 5)
        )

        // DESKRIPSI APLIKASI
        val intro = card().apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            elevation = dp(2).toFloat()
        }
        intro.addView(styledText(
            "GO PAKPAK LEARN merupakan aplikasi pembelajaran yang hadir sebagai salah satu upaya memperkenalkan, mempelajari, dan melestarikan Bahasa Pakpak. Bahasa daerah merupakan bagian penting dari identitas dan warisan budaya yang perlu dijaga. Melalui aplikasi ini, pengguna diajak mengenal kosakata, mempelajari bahasa, serta memahami kekayaan budaya Pakpak dengan cara yang lebih mudah dan menarik.",
            14f, ink
        ))
        body.addView(intro, match(-2, 14))

        // INFORMASI APLIKASI
        addAboutCard(
            "Visi",
            "Menjadi media pembelajaran digital yang mendukung pelestarian dan pengembangan Bahasa Pakpak."
        )
        addAboutCard(
            "Misi",
            "Memperkenalkan Bahasa Pakpak melalui teknologi digital; memudahkan pembelajaran kosakata; menumbuhkan minat generasi muda; dan mendukung pelestarian bahasa serta budaya."
        )
        addAboutCard(
            "Catatan Materi",
            "Kosakata dan ungkapan yang tersedia mengikuti data dalam proyek. Penggunaan dan ejaan bahasa daerah dapat memiliki variasi; verifikasi bersama penutur Pakpak tetap dianjurkan."
        )
        addAboutCard(
            "Versi",
            "GO PAKPAK LEARN 1.1 • Penyimpanan belajar lokal"
        )

        // CATATAN PEMBUAT
        val creatorNote = card().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            elevation = dp(2).toFloat()
        }

        fun addNote(value: String, size: Float, color: Int, bold: Boolean = false, top: Int = 0) {
            creatorNote.addView(
                styledText(value, size, color),
                LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(top)
                }.also {
                    if (bold) {
                        // Penebalan diterapkan pada tampilan teks di bawah.
                    }
                }
            )
            if (bold) {
                (creatorNote.getChildAt(creatorNote.childCount - 1) as TextView)
                    .typeface = Typeface.DEFAULT_BOLD
            }
        }

        addNote("CATATAN RINGKAS PEMBUAT APLIKASI", 15f, navy, true)
        addNote("Njuah-njuah!", 18f, gold, true, 10)
        addNote("Terima kasih sudah mencoba aplikasi ini.", 14f, ink, false, 6)
        addNote(
            "Saya sadar aplikasi ini masih banyak kekurangan dan jauh dari sempurna. Ini adalah langkah awal GPL, dan perjalanannya masih panjang.",
            14f, ink, false, 8
        )
        addNote(
            "Saya sangat membutuhkan bantuan Anda. Segala kritik, saran, maupun ide fitur baru akan menjadi motivasi terbesar bagi GPL untuk terus belajar dan memperbaiki aplikasi ini agar lebih baik ke depannya.",
            14f, ink, false, 8
        )
        addNote(
            "Dukungan dan kesabaran Anda adalah bahan bakar GPL untuk terus berproses. Mari bersama-sama membuat aplikasi ini menjadi lebih hebat di setiap pembaruan!",
            14f, ink, false, 8
        )
        addNote("Salam hangat,", 14f, ink, false, 12)
        addNote("[GO PAKPAK LEARN]", 15f, navy, true, 3)

        body.addView(creatorNote, match(-2, 12))

        // AKSES KEBIJAKAN PRIVASI
        val privacyCard = card().apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            elevation = dp(2).toFloat()
            isClickable = true
            isFocusable = true
        }
        privacyCard.addView(styledText("Privacy Policy", 15f, gold, true))
        privacyCard.addView(
            styledText(
                "Read how GO PAKPAK LEARN handles information and protects user privacy.",
                13f, ink
            ),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) }
        )
        privacyCard.setOnClickListener {
            startActivity(
                Intent(this, GPLHubActivity::class.java)
                    .putExtra("hub_page", "privacy")
            )
        }
        body.addView(privacyCard, match(-2, 12))
    }

    private fun showPrivacyPolicy() {
        fun addSection(title: String, detail: String) {
            val section = card().apply {
                setPadding(dp(16), dp(14), dp(16), dp(14))
                elevation = dp(1).toFloat()
            }

            section.addView(
                TextView(this).apply {
                    text = title
                    textSize = GPLTypography.textSize(this@GPLHubActivity, 15f)
                    setTextColor(gold)
                    typeface = Typeface.DEFAULT_BOLD
                    includeFontPadding = false
                }
            )

            section.addView(
                TextView(this).apply {
                    text = detail.trimIndent()
                    textSize = GPLTypography.textSize(this@GPLHubActivity, 14f)
                    setTextColor(ink)
                    includeFontPadding = false
                    setLineSpacing(dp(4).toFloat(), 1f)
                },
                LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(8)
                }
            )

            body.addView(section, match(-2, 10))
        }

        addSection(
            "Last Updated: November 12, 2026",
            "GO PAKPAK LEARN respects the privacy of all users. This Privacy Policy explains how the GO PAKPAK LEARN application handles user information, including the use of third-party advertising services.\n\nGO PAKPAK LEARN is an educational application intended for general audiences, including children, parents, students, and anyone interested in learning the Pakpak language."
        )

        addSection(
            "1. Information Stored by the Application",
            """GO PAKPAK LEARN stores certain information locally on the user's device to support application features, including:

• Profile name and selected avatar.
• Learning progress and learning history.
• Game scores, achievements, and virtual coin balances.
• Favorite learning materials and vocabulary.
• Application preferences, such as theme, font size, and sound settings.

This information is used to operate the application's features and is stored locally on the user's device."""
        )

        addSection(
            "2. Data Storage and Transmission",
            """Learning data and application preferences are stored locally on the user's device.

GO PAKPAK LEARN does not provide user accounts or cloud synchronization for learning data through the developer's own servers.

However, the application uses third-party services to display advertisements. These services may process certain device information and advertising-related data in accordance with their own privacy policies and service settings."""
        )

        addSection(
            "3. Use of Google AdMob",
            """GO PAKPAK LEARN uses Google AdMob to display advertisements, including:

• Banner advertisements.
• Interstitial advertisements.
• Rewarded advertisements.

Google and related advertising service providers may process certain information, such as IP addresses, device information, advertising identifiers where permitted, diagnostic information, and interactions with advertisements.

The processing of this information is subject to Google's privacy policies and applicable advertising settings."""
        )

        addSection(
            "4. Children's Privacy",
            """GO PAKPAK LEARN is an educational application intended for users of all ages, including children and adults.

We are committed to providing a safe and appropriate experience for all users.

Advertising services used in the application must follow applicable child privacy requirements and Google Play policies. Advertising for children and users of unknown age must be handled in accordance with applicable child protection requirements.

Parents or legal guardians may contact the developer if they have questions or concerns regarding children's privacy when using this application."""
        )

        addSection(
            "5. Sharing Information with Third Parties",
            """The developer does not sell users' locally stored profile information or learning data to other parties.

However, third-party services, such as Google AdMob, may process certain information as necessary to provide their services and in accordance with their respective privacy policies and applicable requirements.

Users are encouraged to review the privacy policies of relevant service providers to better understand how information may be processed."""
        )

        addSection(
            "6. Data Security",
            """We make reasonable efforts to protect information stored by the application using Android's local storage mechanisms.

Users are also encouraged to maintain the security of their own devices."""
        )

        addSection(
            "7. Data Deletion",
            """Information stored locally by the application can be deleted by clearing the application's data through the Android device settings or by uninstalling the application.

Uninstalling the application does not necessarily delete information that may have been processed by third-party services. Users should refer to the relevant service providers' privacy policies and data deletion procedures for further information."""
        )

        addSection(
            "8. Changes to This Privacy Policy",
            """This Privacy Policy may be updated when there are changes to application features, third-party services, or applicable legal requirements.

The latest version of this Privacy Policy will be made available within the application."""
        )

        addSection(
            "9. Application Information",
            """Nama Aplikasi: GO PAKPAK LEARN
Pengembang: [GPL]

GO PAKPAK LEARN
Melestarikan Bahasa, Membangun Generasi."""
        )
    }

    private fun addInfo(title: String, detail: String) { val c = card(); c.addView(textView(title, 16f, ink, true)); c.addView(textView(detail, 14f, ink, false)); body.addView(c, match(-2, 10)) }
    private fun statCard(label: String, value: String) { val c = card(); val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }; row.addView(textView(label, 14f, ink, false), LinearLayout.LayoutParams(0, -2, 1f)); row.addView(textView(value, 19f, globalPalette.gold, true)); c.addView(row); body.addView(c, match(-2, 8)) }
    private fun addText(value: String, size: Float, color: Int, bold: Boolean = false, top: Int = 0) { body.addView(textView(value, size, color, bold), match(-2, top)) }
    private fun textView(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply { text = TextFormat.titleCase(value); textSize = GPLTypography.textSize(this@GPLHubActivity, size); setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(3), 0, dp(3)) }
    private fun card() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); background = rounded(surface, 14, globalPalette.border) }
    private fun addButton(label: String, bg: Int, fg: Int, action: () -> Unit) {
        val b = TextView(this).apply {
            text = label
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, GPLTypography.textSize(this@GPLHubActivity, 16f))
            setTextColor(fg)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            minHeight = dp(56)
            minimumWidth = dp(180)
            includeFontPadding = true
            isClickable = true
            isFocusable = true
            background = rounded(bg, 14, bg)
            elevation = dp(3).toFloat()
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        b.setOnClickListener { action() }
        body.addView(b, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(14)
        })
    }
    private fun rounded(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke) }
    private fun match(height: Int, top: Int = 0) = LinearLayout.LayoutParams(-1, height).apply { topMargin = dp(top) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

// KARTU PREMIUM KHUSUS GLOBAL SEARCH
private fun premiumSearchCard() = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    setPadding(dp(16), dp(14), dp(16), dp(14))
    background = rounded(
        surface,
        16,
        Color.argb(90, 205, 164, 76)
    )
    elevation = dp(2).toFloat()
}

// ORNAMEN GEOMETRIS PAKPAK HALUS
private fun searchOrnament() = TextView(this).apply {
    text = "◇ ◆ ◇"
    textSize = 11f
    setTextColor(gold)
    alpha = 0.35f
    gravity = Gravity.CENTER
    setPadding(dp(4), 0, dp(4), 0)
}
}
