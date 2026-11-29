package com.gopakpak.learn

import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GPLHubFragment : Fragment() {

    companion object {
        fun newInstance(page: String) = GPLHubFragment().apply {
            arguments = Bundle().apply { putString("hub_page", page) }
        }
    }

    private val page get() = arguments?.getString("hub_page") ?: "favorite"
    private val palette get() = GPLTheme.colors(requireContext())
    private val ink get() = palette.textPrimary
    private val gold get() = palette.gold
    private val navy get() = palette.navy
    private val surface get() = palette.surface
    private lateinit var body: LinearLayout

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
        }

        val title = when (page) {
            "favorite" -> "Favorite"
            "history" -> "Riwayat Belajar"
            else -> "Pengaturan"
        }

        root.addView(
            GPLHeader.create(
                activity = requireActivity(),
                title = title,
                darkMode = palette.isDark,
                fontScale = GPLTypography.scale(requireContext())
            )
        )

        val scroll = ScrollView(requireContext()).apply {
            setFillViewport(true)
        }

        body = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }

        val contentFrame = FrameLayout(requireContext()).apply {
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

        when (page) {
            "favorite" -> showFavorites()
            "history" -> showHistory()
            else -> showSettings()
        }

        return root
    }

    private fun showFavorites() {
        addText(
            "Kumpulan kata, ungkapan, materi, dan percakapan yang kamu simpan.",
            14f, ink
        )

        if (GPLStore.favorites(requireContext()).isEmpty()) {
            addText(
                "Belum ada Favorite. Gunakan ikon bintang pada hasil pencarian untuk menyimpan.",
                14f, ink, top = 18
            )
            return
        }

        val filters = listOf(
            "Semua", "Kosakata", "Nama Hewan",
            "Ungkapan", "Materi", "Percakapan", "Umpama"
        )

        val filterScroll = HorizontalScrollView(requireContext()).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            minimumHeight = dp(54)
        }

        val filterRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }

        filterScroll.addView(
            filterRow,
            android.widget.FrameLayout.LayoutParams(-2, -1)
        )
        body.addView(
            filterScroll,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            }
        )

        val list = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        body.addView(list, match(-2, 8))

        val umpamaById = UmpamaRepository.load(
            requireContext()
        ).associateBy { it.id }

        fun render(kind: String) {
            list.removeAllViews()

            GPLStore.favorites(requireContext()).sorted().forEach { key ->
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
                            addFavoriteItem(
                                list,
                                item.pakpak,
                                item.artiIndonesia,
                                key,
                                open = {
                                    GPLStore.addHistory(
                                        requireContext(),
                                        "Umpama",
                                        item.pakpak
                                    )
                                    showWordDetail(
                                        item.pakpak,
                                        item.artiIndonesia,
                                        key
                                    )
                                },
                                refresh = { render(kind) }
                            )
                        }
                    }

                    key.startsWith("c:") -> {
                        val parts = key.split(":", limit = 3)

                        if (parts.size == 3) {
                            val category = parts[1]
                            val conversation =
                                SubmenuDetailActivity.getAllConversations()
                                    .firstOrNull {
                                        it.first.equals(category, true)
                                    }?.second?.firstOrNull {
                                        it.title.equals(parts[2], true)
                                    }

                            if (conversation != null) {
                                val preview = conversation.lines
                                    .take(3)
                                    .joinToString("\n") {
                                        "${it.pakpak}\n${it.indonesia}"
                                    }

                                addFavoriteItem(
                                    list, conversation.title, preview, key,
                                    open = {
                                        GPLStore.addHistory(
                                            requireContext(),
                                            "Percakapan",
                                            conversation.title,
                                            category
                                        )

                                        startActivity(
                                            Intent(
                                                requireContext(),
                                                SubmenuDetailActivity::class.java
                                            ).apply {
                                                putExtra("parent_title", "Percakapan")
                                                putExtra("submenu_title", category)
                                                putExtra("menu_key", "percakapan")
                                            }
                                        )
                                    },
                                    refresh = { render(kind) }
                                )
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
                        ).firstOrNull { it.equals(raw, true) } ?: raw

                        addFavoriteItem(
                            list, "📘  $material", "Materi belajar", key,
                            open = {
                                val index = listOf(
                                    "Kosakata Dasar",
                                    "Salam dan Sapaan",
                                    "Nama Hewan",
                                    "Angka dan Bilangan",
                                    "Keluarga",
                                    "Tata Bahasa",
                                    "Kalimat Sederhana"
                                ).indexOf(material).coerceAtLeast(0)

                                GPLStore.addHistory(
                                    requireContext(), "Materi", material
                                )

                                startActivity(
                                    Intent(
                                        requireContext(),
                                        LessonDetailActivity::class.java
                                    ).putExtra("lesson_index", index)
                                        .putExtra("lesson_category", material)
                                )
                            },
                            refresh = { render(kind) }
                        )
                    }

                    key.startsWith("a:") -> {
                        val raw = key.substringAfter("a:")
                        val animal = PakpakAnimalVocabulary.data
                            .firstOrNull { it.indonesia.equals(raw, true) }

                        if (animal != null) {
                            val label =
                                if (animal.pakpak == "—") "Belum diverifikasi"
                                else animal.pakpak

                            val meaning =
                                if (animal.pakpak == "—")
                                    "${animal.indonesia} · nama Pakpak perlu verifikasi"
                                else animal.indonesia

                            addFavoriteItem(
                                list, label, meaning, key,
                                open = {
                                    showWordDetail(label, meaning, key)
                                },
                                refresh = { render(kind) }
                            )
                        }
                    }

                    key.startsWith("v:") || key.startsWith("p:") -> {
                        val raw = key.substringAfter(":")

                        val pair =
                            if (key.startsWith("v:")) {
                                PakpakVocabulary.kosakataDasar
                                    .firstOrNull {
                                        it.pakpak.equals(raw, true)
                                    }?.let { it.pakpak to it.indonesia }
                            } else {
                                LearningData.pairs
                                    .firstOrNull {
                                        it.pakpak.equals(raw, true)
                                    }?.let { it.pakpak to it.indonesia }
                            }

                        if (pair != null) {
                            addFavoriteItem(
                                list, pair.first, pair.second, key,
                                open = {
                                    GPLStore.learnedWord(
                                        requireContext(), pair.first
                                    )
                                    GPLStore.addHistory(
                                        requireContext(),
                                        "Kosakata",
                                        pair.first,
                                        pair.second
                                    )
                                    showWordDetail(
                                        pair.first, pair.second, key
                                    )
                                },
                                refresh = { render(kind) }
                            )
                        }
                    }
                }
            }
        }

        filters.forEach { kind ->
            val chip = TextView(requireContext()).apply {
                text = kind
                textSize = GPLTypography.textSize(requireContext(), 12.5f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                includeFontPadding = false
                minWidth = dp(74)
                minHeight = dp(48)
                setPadding(dp(16), 0, dp(16), 0)
            }

            fun style(selected: Boolean) {
                chip.background = rounded(
                    if (selected) navy else surface,
                    20,
                    if (selected) gold else palette.border
                )
                chip.setTextColor(
                    if (selected) Color.WHITE else ink
                )
            }

            style(kind == "Semua")

            chip.setOnClickListener {
                for (i in 0 until filterRow.childCount) {
                    val item = filterRow.getChildAt(i) as TextView
                    val active = item.text.toString() == kind
                    item.background = rounded(
                        if (active) navy else surface,
                        20,
                        if (active) gold else palette.border
                    )
                    item.setTextColor(
                        if (active) Color.WHITE else ink
                    )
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

    private fun addFavoriteItem(
        parent: LinearLayout,
        title: String,
        detail: String,
        key: String,
        open: () -> Unit,
        refresh: () -> Unit
    ) {
        val c = card()
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val labels = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }

        labels.addView(textView(title, 16f, ink, true))
        labels.addView(textView(detail, 13f, ink, false))
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))

        val star = TextView(requireContext()).apply {
            text = "★"
            textSize = 26f
            setTextColor(gold)
            gravity = Gravity.CENTER
            minimumWidth = dp(48)
            minimumHeight = dp(48)
            setPadding(dp(10), 0, 0, 0)
        }

        star.setOnClickListener {
            GPLStore.toggleFavorite(requireContext(), key)
            Toast.makeText(
                requireContext(),
                "Favorite diperbarui",
                Toast.LENGTH_SHORT
            ).show()
            refresh()
        }

        row.addView(star)
        c.addView(row)
        c.setOnClickListener { open() }
        parent.addView(c, match(-2, 8))
    }

    private fun showWordDetail(
        word: String,
        meaning: String,
        key: String
    ) {
        AlertDialog.Builder(requireContext())
            .setTitle(word)
            .setMessage("Arti Bahasa Indonesia: $meaning")
            .setPositiveButton(
                if (GPLStore.isFavorite(requireContext(), key))
                    "Hapus Favorite"
                else "Tambah Favorite"
            ) { _, _ ->
                GPLStore.toggleFavorite(requireContext(), key)
                Toast.makeText(
                    requireContext(),
                    "Favorite diperbarui",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showHistory() {
        addText(
            "Aktivitas belajar terbaru tersimpan di perangkat ini.",
            14f, ink
        )

        val entries = GPLStore.history(requireContext())

        if (entries.isEmpty()) {
            addText(
                "Belum ada riwayat. Aktivitas belajar akan muncul di sini.",
                14f, ink, top = 18
            )
        }

        entries.forEach { item ->
            val date = SimpleDateFormat(
                "dd MMM yyyy • HH:mm",
                Locale("id", "ID")
            ).format(Date(item.optLong("time")))

            val c = card()
            c.elevation = dp(2).toFloat()
            c.addView(textView(item.optString("title"), 16f, ink, true))
            c.addView(
                textView(
                    "${item.optString("type")} • $date",
                    12f, ink, false
                )
            )

            if (item.optString("detail").isNotBlank()) {
                c.addView(
                    textView(item.optString("detail"), 13f, ink, false)
                )
            }

            body.addView(c, match(-2, 10))
        }

        if (entries.isNotEmpty()) {
            addButton("Hapus Riwayat", navy, Color.WHITE) {
                AlertDialog.Builder(requireContext())
                    .setMessage("Hapus seluruh riwayat belajar?")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus") { _, _ ->
                        GPLStore.clearHistory(requireContext())
                        body.removeAllViews()
                        showHistory()
                    }
                    .show()
            }
        }
    }

    private fun showSettings() {
        addText(
            "Sesuaikan tampilan dan kenyamanan belajar.",
            14f, ink, top = 2
        )

        val prefs = GPLStore.settings(requireContext())

        if (!prefs.getBoolean("font_size_v2_migrated", false)) {
            val oldSize = prefs.getInt("font_size", 0)
            prefs.edit()
                .putInt("font_size", if (oldSize == 1) 2 else 1)
                .putBoolean("font_size_v2_migrated", true)
                .apply()
        }

        val appearance = card().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            elevation = dp(2).toFloat()
        }

        appearance.addView(
            textView("PREFERENSI APLIKASI", 12f, gold, true)
        )

        val sound = CheckBox(requireContext()).apply {
            text = "Efek suara"
            textSize = GPLTypography.textSize(requireContext(), 14f)
            setTextColor(ink)
            buttonTintList = ColorStateList.valueOf(gold)
            isChecked = prefs.getBoolean("sound", true)
            setPadding(0, dp(8), 0, dp(4))
            minHeight = dp(48)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("sound", checked).apply()
            }
        }

        appearance.addView(sound, match(-2, 8))
        body.addView(appearance, match(-2, 16))

        val reading = card().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            elevation = dp(2).toFloat()
        }

        reading.addView(
            textView("KENYAMANAN MEMBACA", 12f, gold, true)
        )
        reading.addView(
            textView("Ukuran teks", 16f, ink, true).apply {
                setPadding(0, dp(10), 0, dp(2))
            }
        )
        reading.addView(
            textView(
                "Atur ukuran tulisan pada halaman pendukung.",
                12f, ink, false
            )
        )
        reading.addView(
            textView(
                "Ketuk salah satu pilihan untuk mengubah ukuran teks.",
                11f, ink, false
            )
        )

        reading.addView(
            segmentedChoice(
                listOf("Kecil", "Normal", "Besar"),
                prefs.getInt("font_size", 1).coerceIn(0, 2)
            ) { position ->
                prefs.edit().putInt("font_size", position).apply()
                requireActivity().recreate()
            },
            match(dp(62), 12)
        )

        body.addView(reading, match(-2, 12))

        val about = card().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            isClickable = true
            isFocusable = true
        }

        val labels = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }

        labels.addView(
            textView("Tentang GO PAKPAK LEARN", 15f, ink, true)
        )
        labels.addView(
            textView(
                "Identitas, visi, misi, dan informasi aplikasi",
                12f, ink, false
            )
        )

        about.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        about.addView(textView("›", 28f, gold, true))
        about.setOnClickListener {
            startActivity(
                Intent(requireContext(), GPLHubActivity::class.java)
                    .putExtra("hub_page", "about")
            )
        }

        body.addView(about, match(-2, 12))
        addText(
            "Pengaturan disimpan di perangkat ini.",
            12f, ink, top = 14
        )
    }

    private fun segmentedChoice(
        options: List<String>,
        initial: Int,
        onSelected: (Int) -> Unit
    ): LinearLayout {
        val context = requireContext()
        val previewSizes = listOf(12f, 15f, 18f)
        val group = LinearLayout(context).apply {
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
                    if (active) navy else palette.surface,
                    10,
                    if (active) gold else palette.border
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
            val button = LinearLayout(context).apply {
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

            val sample = TextView(context).apply {
                text = "Aa"
                textSize = GPLTypography.textSize(context, previewSizes[index])
                gravity = Gravity.CENTER
            }

            val label = TextView(context).apply {
                text = TextFormat.titleCase(option)
                textSize = GPLTypography.textSize(context, 10f)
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

    private fun addText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 0
    ) {
        body.addView(textView(value, size, color, bold), match(-2, top))
    }

    private fun textView(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ) = TextView(requireContext()).apply {
        text = TextFormat.titleCase(value)
        textSize = GPLTypography.textSize(requireContext(), size)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(3), 0, dp(3))
    }

    private fun card() = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = rounded(surface, 14, palette.border)
    }

    private fun addButton(
        label: String,
        bg: Int,
        fg: Int,
        action: () -> Unit
    ) {
        val button = TextView(requireContext()).apply {
            text = label
            textSize = GPLTypography.textSize(requireContext(), 16f)
            setTextColor(fg)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            minHeight = dp(56)
            minimumWidth = dp(180)
            isClickable = true
            isFocusable = true
            background = rounded(bg, 14, bg)
            elevation = dp(3).toFloat()
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setOnClickListener { action() }
        }

        body.addView(
            button,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(14)
            }
        )
    }

    private fun rounded(
        color: Int,
        radius: Int,
        stroke: Int
    ) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun match(
        height: Int,
        top: Int = 0
    ) = LinearLayout.LayoutParams(-1, height).apply {
        topMargin = dp(top)
    }

    private fun dp(value: Int) =
        (value * resources.displayMetrics.density).toInt()
}
