from pathlib import Path
from datetime import datetime
import shutil
import sys

p = Path("app/src/main/java/com/gopakpak/learn/CocokkanKataActivity.kt")
if not p.exists():
    sys.exit("GAGAL: file CocokkanKataActivity.kt tidak ditemukan.")

s = p.read_text()
original = s

def rep(old, new, label):
    global s
    n = s.count(old)
    if n != 1:
        raise ValueError(f"{label}: pola ditemukan {n} kali, seharusnya 1.")
    s = s.replace(old, new, 1)

try:
    rep(
        "    private val matched = mutableSetOf<Int>()\n"
        "    private var selected: Int? = null",
        "    private val matched = mutableSetOf<Int>()\n"
        "    private var selected: Int? = null\n"
        "    private var hintedPairIndex: Int? = null\n"
        "    private var hintHelpButton: Button? = null\n"
        "    private var autoMatchHelpButton: Button? = null",
        "variabel bantuan"
    )

    rep(
        "        matched.clear()\n        selected = null",
        "        matched.clear()\n        selected = null\n        hintedPairIndex = null",
        "reset ronde"
    )

    rep(
        "card(toDisplayTitleCase(deck[i].pakpak), selected == i) {",
        "card(toDisplayTitleCase(deck[i].pakpak), selected == i || hintedPairIndex == i) {",
        "sorotan Pakpak"
    )

    rep(
        "card(toDisplayTitleCase(deck[i].indonesia), false) { choose(i) }",
        "card(toDisplayTitleCase(deck[i].indonesia), hintedPairIndex == i) { choose(i) }",
        "sorotan arti"
    )

    rep(
        '        text("Pilih kata Pakpak di kiri, lalu artinya di kanan.", 12f, globalColors.textSecondary, false, 8)\n'
        '        button("Batalkan Pilihan", false) { selected = null; showRound() }',
        '        text("Pilih kata Pakpak di kiri, lalu artinya di kanan.", 12f, globalColors.textSecondary, false, 8)\n'
        '        hintHelpButton = button("Petunjuk Pasangan • 20 Koin", false) { usePairHint() }\n'
        '        autoMatchHelpButton = button("Cocokkan Otomatis • 30 Koin", false) { autoMatchPair() }\n'
        '        updateCoinHelpButtonStates()\n'
        '        button("Batalkan Pilihan", false) { selected = null; showRound() }',
        "tombol bantuan"
    )

    rep(
        "        if (leftIndex == rightIndex) {\n            matched.add(leftIndex)",
        "        if (leftIndex == rightIndex) {\n"
        "            matched.add(leftIndex)\n"
        "            if (hintedPairIndex == leftIndex) hintedPairIndex = null",
        "pembersihan petunjuk"
    )

    methods = '''    private fun usePairHint() {
        if (hintedPairIndex != null) {
            toast("Petunjuk sebelumnya masih aktif.")
            return
        }

        val index = deck.indices.firstOrNull { it !in matched } ?: return

        if (!GPLCoinManager.spendCoins(this, 20, "Petunjuk Pasangan Cocokkan Kata")) {
            toast("Koin tidak cukup. Butuh 20 Koin.")
            updateCoinHelpButtonStates()
            return
        }

        hintedPairIndex = index
        refreshCoinHelpBalance()
        showRound()
        toast("Petunjuk pasangan ditampilkan.")
    }

    private fun autoMatchPair() {
        val index = deck.indices.firstOrNull { it !in matched } ?: return

        if (!GPLCoinManager.spendCoins(this, 30, "Cocokkan Otomatis Cocokkan Kata")) {
            toast("Koin tidak cukup. Butuh 30 Koin.")
            updateCoinHelpButtonStates()
            return
        }

        matched.add(index)
        score += 100 + combo * 10
        combo++
        selected = null
        if (hintedPairIndex == index) hintedPairIndex = null

        refreshCoinHelpBalance()
        toast("Satu pasangan berhasil dicocokkan otomatis.")

        if (matched.size == deck.size) {
            finishRound()
        } else {
            showRound()
        }
    }

    private fun refreshCoinHelpBalance() {
        if (::homeBalanceView.isInitialized) {
            homeBalanceView.text = "🪙${GPLCoinManager.getBalance(this)}"
        }
        updateCoinHelpButtonStates()
    }

    private fun updateCoinHelpButtonStates() {
        val balance = GPLCoinManager.getBalance(this)

        hintHelpButton?.apply {
            isEnabled = balance >= 20 && hintedPairIndex == null
            alpha = if (isEnabled) 1f else 0.40f
        }

        autoMatchHelpButton?.apply {
            isEnabled = balance >= 30
            alpha = if (isEnabled) 1f else 0.40f
        }
    }

'''
    rep(
        "    private fun choose(rightIndex: Int) {",
        methods + "    private fun choose(rightIndex: Int) {",
        "fungsi bantuan"
    )

except Exception as e:
    sys.exit(f"GAGAL VALIDASI: {e}\nFile sumber belum ditulis.")

backup_dir = Path("backups/global_coin_header_20261109")
backup_dir.mkdir(parents=True, exist_ok=True)
backup = backup_dir / (
    "CocokkanKataActivity.kt.before_coin_assists_" +
    datetime.now().strftime("%H%M%S")
)

shutil.copy2(p, backup)
try:
    p.write_text(s)
except Exception as e:
    shutil.copy2(backup, p)
    sys.exit(f"GAGAL MENULIS: {e}. File dipulihkan.")

required = [
    "private fun usePairHint()",
    "private fun autoMatchPair()",
    "private fun refreshCoinHelpBalance()",
    "private fun updateCoinHelpButtonStates()",
    "Petunjuk Pasangan • 20 Koin",
    "Cocokkan Otomatis • 30 Koin",
    'GPLCoinManager.spendCoins(this, 20',
    'GPLCoinManager.spendCoins(this, 30'
]
written = p.read_text()
missing = [x for x in required if x not in written]

if missing:
    shutil.copy2(backup, p)
    sys.exit("Verifikasi gagal; file dipulihkan. " + ", ".join(missing))

print("BERHASIL: bantuan koin Cocokkan Kata terpasang.")
print("Backup:", backup)
print("Petunjuk Pasangan: 20 Koin")
print("Cocokkan Otomatis: 30 Koin")
print("Build belum dijalankan.")
