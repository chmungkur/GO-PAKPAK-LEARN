from pathlib import Path
from datetime import datetime
import shutil
import re
import sys

ROOT = Path("app/src/main/java/com/gopakpak/learn")

paths = {
    "umpama": ROOT / "UmpamaActivity.kt",
    "activity": ROOT / "GPLHubActivity.kt",
    "fragment": ROOT / "GPLHubFragment.kt",
}
repo = ROOT / "UmpamaRepository.kt"

for p in paths.values():
    if not p.is_file():
        sys.exit(f"File tidak ditemukan: {p}")

if repo.exists():
    sys.exit("UmpamaRepository.kt sudah ada. Berhenti agar tidak menimpa file.")

original = {k: p.read_text(encoding="utf-8") for k, p in paths.items()}
updated = dict(original)

def once(s, old, new, label):
    n = s.count(old)
    if n != 1:
        raise ValueError(f"{label}: pola ditemukan {n} kali, seharusnya 1")
    return s.replace(old, new, 1)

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
            val item = array.optJSONObject(index)
                ?: return@mapNotNull null

            val id = item.optString("id").trim()
            val pakpak = item.optString("pakpak").trim()
            val arti = item.optString("arti_indonesia").trim()

            if (id.isBlank() || pakpak.isBlank() || arti.isBlank()) {
                null
            } else {
                UmpamaItem(id, pakpak, arti)
            }
        }
    }
}
'''

try:
    # ==================================================
    # 1. UM PAMA ACTIVITY
    # ==================================================
    s = updated["umpama"]

    s = once(
        s,
        '''    private data class Umpama(
        val id: String,
        val pakpak: String,
        val artiIndonesia: String
    )
''',
        "",
        "Hapus data class lokal Umpama"
    )

    old_type = "List<Umpama>"
    type_count = s.count(old_type)

    if type_count != 2:
        raise ValueError(
            f"Tipe daftar Umpama: ditemukan {type_count}, seharusnya 2"
        )

    s = s.replace(old_type, "List<UmpamaItem>")

    s = once(s, "Umpama(id, pakpak, arti)",
             "UmpamaItem(id, pakpak, arti)",
             "Konstruktor Umpama")

    s = once(s, "private fun showDetail(item: Umpama)",
             "private fun showDetail(item: UmpamaItem)",
             "Parameter detail Umpama")

    pattern = re.compile(
        r'    private fun loadUmpama\(\) \{.*?\n    \}\n\n'
        r'    private fun setupSearch\(\)',
        re.S
    )
    replacement = '''    private fun loadUmpama() {
        allUmpama = UmpamaRepository.load(this)
    }

    private fun setupSearch()'''

    s, n = pattern.subn(replacement, s, count=1)
    if n != 1:
        raise ValueError("Penggantian loadUmpama gagal")

    header = '''            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val favoriteKey = "u:${item.id}"

            val star = TextView(this).apply {
                text = if (GPLStore.isFavorite(this@UmpamaActivity, favoriteKey))
                    "★" else "☆"
                textSize = 25f
                gravity = Gravity.CENTER
                setTextColor(globalColors.gold)
                setPadding(dp(10), 0, 0, 0)
                contentDescription = "Simpan Umpama ke Favorite"
            }

            star.setOnClickListener {
                val added = GPLStore.toggleFavorite(
                    this@UmpamaActivity, favoriteKey
                )
                star.text = if (added) "★" else "☆"
                android.widget.Toast.makeText(
                    this@UmpamaActivity,
                    if (added) "Ditambahkan ke Favorite"
                    else "Dihapus dari Favorite",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }

            header.addView(
                pakpakText,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
            header.addView(star)
            card.addView(header)'''

    s = once(s, "            card.addView(pakpakText)", header,
             "Bintang Favorite pada kartu Umpama")

    updated["umpama"] = s

    # ==================================================
    # 2. FAVORITE ACTIVITY
    # ==================================================
    s = updated["activity"]

    s = once(
        s,
        '''        "Percakapan"
    )''',
        '''        "Percakapan",
        "Umpama"
    )''',
        "Filter Umpama Activity"
    )

    s = once(
        s,
        '''                "Percakapan" -> key.startsWith("c:")
                else -> false''',
        '''                "Percakapan" -> key.startsWith("c:")
                "Umpama" -> key.startsWith("u:")
                else -> false''',
        "Pemetaan filter Activity"
    )

    marker = "    fun render(kind: String) {"
    s = once(
        s,
        marker,
        '''    val umpamaById = UmpamaRepository.load(this).associateBy { it.id }

    fun render(kind: String) {''',
        "Repository Favorite Activity"
    )

    branch = '''            key.startsWith("u:") -> {
                val item = umpamaById[key.substringAfter("u:")]
                if (item != null) {
                    addUmpamaFavoriteResult(list, item, key)
                }
            }
'''

    pos = s.find("            key.startsWith(\"c:\") -> {",
                s.find("private fun showFavorites()"))
    if pos < 0:
        raise ValueError("Cabang percakapan Activity tidak ditemukan")

    s = s[:pos] + branch + s[pos:]

    helper = '''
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

'''

    s = once(
        s,
        "private fun addMaterialResult(",
        helper + "private fun addMaterialResult(",
        "Helper kartu Umpama Activity"
    )

    updated["activity"] = s

    # ==================================================
    # 3. FAVORITE FRAGMENT
    # ==================================================
    s = updated["fragment"]

    s = once(
        s,
        '''            "Ungkapan", "Materi", "Percakapan"
        )''',
        '''            "Ungkapan", "Materi", "Percakapan", "Umpama"
        )''',
        "Filter Umpama Fragment"
    )

    s = once(
        s,
        '''                    "Percakapan" -> key.startsWith("c:")
                    else -> false''',
        '''                    "Percakapan" -> key.startsWith("c:")
                    "Umpama" -> key.startsWith("u:")
                    else -> false''',
        "Pemetaan filter Fragment"
    )

    s = once(
        s,
        "        fun render(kind: String) {",
        '''        val umpamaById = UmpamaRepository.load(
            requireContext()
        ).associateBy { it.id }

        fun render(kind: String) {''',
        "Repository Favorite Fragment"
    )

    branch = '''                    key.startsWith("u:") -> {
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

'''

    pos = s.find(
        '                    key.startsWith("c:") -> {',
        s.find("        fun render(kind: String)")
    )
    if pos < 0:
        raise ValueError("Cabang percakapan Fragment tidak ditemukan")

    s = s[:pos] + branch + s[pos:]
    updated["fragment"] = s

except Exception as e:
    sys.exit(f"VALIDASI GAGAL. Tidak ada file aplikasi diubah:\n{e}")

# ======================================================
# 4. BACKUP SEBELUM PERUBAHAN
# ======================================================
backup = Path("backups") / (
    "umpama_favorite_" + datetime.now().strftime("%Y%m%d_%H%M%S")
)

backup.mkdir(parents=True, exist_ok=False)

try:
    for key, p in paths.items():
        target = backup / p.name
        shutil.copy2(p, target)
        if target.read_bytes() != p.read_bytes():
            raise RuntimeError(f"Verifikasi backup gagal: {p}")

    print("Backup terverifikasi:", backup)

    # Tulis seluruh file setelah validasi dan backup berhasil.
    for key, p in paths.items():
        temp = p.with_name(p.name + ".tmp")
        temp.write_text(updated[key], encoding="utf-8")
        temp.replace(p)

    repo.write_text(repository_code, encoding="utf-8")

except Exception as e:
    for key, p in paths.items():
        saved = backup / p.name
        if saved.exists():
            shutil.copy2(saved, p)

    if repo.exists():
        repo.unlink()

    sys.exit(f"Penulisan gagal. Pemulihan dilakukan: {e}")

print()
print("INTEGRASI UM PAMA FAVORITE BERHASIL")
print("File diperbarui:")
for p in paths.values():
    print("-", p)
print("-", repo)
print("Backup:", backup)
print("GPLStore tidak diubah.")
