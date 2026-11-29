from pathlib import Path
from datetime import datetime
import shutil
import re
import sys

base = Path("app/src/main/java/com/gopakpak/learn")
paths = {
    "umpama": base / "UmpamaActivity.kt",
    "activity": base / "GPLHubActivity.kt",
    "fragment": base / "GPLHubFragment.kt",
}
repo = base / "UmpamaRepository.kt"

def replace_once(src, old, new, label):
    n = src.count(old)
    if n != 1:
        raise RuntimeError(f"{label}: ditemukan {n} pola, seharusnya 1.")
    return src.replace(old, new, 1)

def regex_once(src, pattern, replacement, label):
    result, n = re.subn(pattern, replacement, src, count=1, flags=re.S)
    if n != 1:
        raise RuntimeError(f"{label}: pola tidak ditemukan tepat satu kali.")
    return result

for p in paths.values():
    if not p.is_file():
        sys.exit(f"File tidak ditemukan: {p}")

if repo.exists():
    sys.exit("UmpamaRepository.kt sudah ada. Skrip dihentikan.")

original = {k: p.read_text(encoding="utf-8") for k, p in paths.items()}
updated = dict(original)

try:
    # Repository bersama
    repository_code = '''package com.gopakpak.learn

import android.content.Context
import org.json.JSONObject

data class UmpamaItem(
    val id: String,
    val pakpak: String,
    val artiIndonesia: String
)

object UmpamaRepository {
    fun load(context: Context): List<UmpamaItem> {
        val jsonText = context.assets.open("umpama.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val array = JSONObject(jsonText).getJSONArray("umpama")

        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").trim()
            val pakpak = item.optString("pakpak").trim()
            val arti = item.optString("arti_indonesia").trim()

            if (id.isBlank() || pakpak.isBlank() || arti.isBlank()) null
            else UmpamaItem(id, pakpak, arti)
        }
    }
}
'''

    # UmpamaActivity: gunakan repository bersama
    s = updated["umpama"]
    s = replace_once(s, "import org.json.JSONObject", "import android.widget.Toast",
                     "Import UmpamaActivity")

    s = regex_once(
        s,
        r'    private data class Umpama\(\s*val id: String,\s*'
        r'val pakpak: String,\s*val artiIndonesia: String\s*\)\s*',
        "",
        "Data class lama"
    )
    s = replace_once(s, "List<Umpama> = emptyList()",
                     "List<UmpamaItem> = emptyList()", "Tipe daftar Umpama")
    s = replace_once(s, "List<Umpama>)", "List<UmpamaItem>)",
                     "Parameter daftar Umpama")
    s = replace_once(s, "item: Umpama)", "item: UmpamaItem)",
                     "Parameter detail Umpama")

    s = regex_once(
        s,
        r'    private fun loadUmpama\(\) \{.*?(?=    private fun setupSearch\(\))',
        '    private fun loadUmpama() {\n'
        '        allUmpama = UmpamaRepository.load(this)\n'
        '    }\n\n',
        "Fungsi loadUmpama"
    )

    # Tambahkan baris judul dan bintang ke setiap kartu
    s = regex_once(
        s,
        r'            val pakpakText = TextView\(this\)\.apply \{.*?'
        r'            card\.setOnClickListener \{',
        '''            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val pakpakText = TextView(this).apply {
                text = item.pakpak
                setTextColor(if (globalColors.isDark) globalColors.gold else globalColors.navy)
                textSize = GPLTypography.textSize(this@UmpamaActivity, 16f)
                typeface = Typeface.DEFAULT_BOLD
            }

            val favoriteKey = "u:${item.id}"
            val star = TextView(this).apply {
                text = if (GPLStore.isFavorite(this@UmpamaActivity, favoriteKey)) "★" else "☆"
                textSize = 26f
                setTextColor(globalColors.gold)
                gravity = Gravity.CENTER
                setPadding(dp(12), 0, 0, 0)
            }

            star.setOnClickListener {
                val added = GPLStore.toggleFavorite(this@UmpamaActivity, favoriteKey)
                star.text = if (added) "★" else "☆"
                Toast.makeText(
                    this@UmpamaActivity,
                    if (added) "Ditambahkan ke Favorite" else "Dihapus dari Favorite",
                    Toast.LENGTH_SHORT
                ).show()
            }

            headerRow.addView(pakpakText, LinearLayout.LayoutParams(0, -2, 1f))
            headerRow.addView(star)
            card.addView(headerRow)

            val meaningText = TextView(this).apply {
                text = item.artiIndonesia
                setTextColor(globalColors.textSecondary)
                textSize = GPLTypography.textSize(this@UmpamaActivity, 13f)
                setLineSpacing(dp(2).toFloat(), 1f)
            }

            card.addView(
                meaningText,
                LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(5)
                }
            )

            card.setOnClickListener {''',
        "Bintang kartu Umpama"
    )
    updated["umpama"] = s

    # Favorite Activity
    s = updated["activity"]
    s = replace_once(
        s, '        "Percakapan"\n    )',
        '        "Percakapan",\n        "Umpama"\n    )',
        "Filter Activity"
    )
    s = replace_once(
        s, '"Percakapan" -> key.startsWith("c:")',
        '"Percakapan" -> key.startsWith("c:")\n'
        '                "Umpama" -> key.startsWith("u:")',
        "Pemetaan filter Activity"
    )
    s = replace_once(
        s, "GPLStore.favorites(this).sorted().forEach { key ->",
        "val umpamaById = UmpamaRepository.load(this).associateBy { it.id }\n\n"
        "        GPLStore.favorites(this).sorted().forEach { key ->",
        "Data Umpama Activity"
    )
    s = replace_once(
        s, '            when {\n                key.startsWith("c:") -> {',
        '''            when {
                key.startsWith("u:") -> {
                    val item = umpamaById[key.substringAfter("u:")]
                    if (item != null) {
                        addUmpamaFavoriteResult(list, item, key)
                    }
                }

                key.startsWith("c:") -> {''',
        "Cabang Umpama Activity"
    )

    helper = '''
    private fun addUmpamaFavoriteResult(
        parent: LinearLayout,
        item: UmpamaItem,
        key: String
    ) {
        val c = premiumSearchCard()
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
        row.addView(searchOrnament())

        val star = TextView(this).apply {
            text = if (GPLStore.isFavorite(this@GPLHubActivity, key)) "★" else "☆"
            textSize = 26f
            setTextColor(gold)
            setPadding(dp(12), 0, 0, 0)
        }
        star.setOnClickListener {
            val added = GPLStore.toggleFavorite(this@GPLHubActivity, key)
            star.text = if (added) "★" else "☆"
            Toast.makeText(
                this,
                if (added) "Ditambahkan ke Favorite" else "Dihapus dari Favorite",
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

'''
    s = replace_once(
        s, "    private fun showDetail(word: String, meaning: String, key: String) {",
        helper + "    private fun showDetail(word: String, meaning: String, key: String) {",
        "Helper kartu Activity"
    )
    updated["activity"] = s

    # Favorite Fragment
    s = updated["fragment"]
    s = replace_once(
        s, '"Ungkapan", "Materi", "Percakapan"',
        '"Ungkapan", "Materi", "Percakapan", "Umpama"',
        "Filter Fragment"
    )
    s = replace_once(
        s, '"Percakapan" -> key.startsWith("c:")',
        '"Percakapan" -> key.startsWith("c:")\n'
        '                    "Umpama" -> key.startsWith("u:")',
        "Pemetaan filter Fragment"
    )
    s = replace_once(
        s, "GPLStore.favorites(requireContext()).sorted().forEach { key ->",
        "val umpamaById = UmpamaRepository.load(requireContext()).associateBy { it.id }\n\n"
        "        GPLStore.favorites(requireContext()).sorted().forEach { key ->",
        "Data Umpama Fragment"
    )
    s = replace_once(
        s, '            when {\n                key.startsWith("c:") -> {',
        '''            when {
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
                                    requireContext(), "Umpama", item.pakpak
                                )
                                showWordDetail(
                                    item.pakpak, item.artiIndonesia, key
                                )
                            },
                            refresh = { render(kind) }
                        )
                    }
                }

                key.startsWith("c:") -> {''',
        "Cabang Umpama Fragment"
    )
    updated["fragment"] = s

except Exception as e:
    sys.exit(f"VALIDASI GAGAL. Belum ada file yang diubah:\n{e}")

# Backup semua file yang akan disentuh
backup = Path("backups") / (
    "umpama_favorite_" + datetime.now().strftime("%Y%m%d_%H%M%S")
)
backup.mkdir(parents=True, exist_ok=False)

for p in paths.values():
    target = backup / p.name
    shutil.copy2(p, target)
    if target.read_bytes() != p.read_bytes():
        sys.exit(f"Backup gagal diverifikasi: {p}")

print("Backup terverifikasi:", backup)

# Tulis file yang sudah divalidasi
try:
    for key, p in paths.items():
        temp = p.with_name(p.name + ".tmp")
        temp.write_text(updated[key], encoding="utf-8")
        temp.replace(p)

    repo.write_text(repository_code, encoding="utf-8")

except Exception as e:
    for p in paths.values():
        shutil.copy2(backup / p.name, p)
    if repo.exists():
        repo.unlink()
    sys.exit(f"Penulisan gagal. File lama dipulihkan: {e}")

print("\nINTEGRASI BERHASIL")
print("File baru:", repo)
for p in paths.values():
    print("Diperbarui:", p)
print("Backup:", backup)
