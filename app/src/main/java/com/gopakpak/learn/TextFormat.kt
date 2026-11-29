package com.gopakpak.learn

import java.util.Locale

object TextFormat {

    fun titleCase(text: String): String {
        val brandPattern = Regex("(?i)GO(?:-|\\s+)PAKPAK(?:-|\\s+)LEARN")
        val brands = mutableListOf<String>()

        val protectedText = brandPattern.replace(text) { match ->
            brands.add(match.value)
            "\uE000${brands.lastIndex}\uE001"
        }

        val formatted = Regex("[\\p{L}\\p{N}]+").replace(protectedText) { match ->
            val word = match.value

            if (word.equals("GPL", ignoreCase = true)) {
                "GPL"
            } else {
                word.lowercase(Locale.ROOT).replaceFirstChar {
                    it.titlecase(Locale.ROOT)
                }
            }
        }

        return Regex("\uE000(\\d+)\uE001").replace(formatted) { match ->
            brands[match.groupValues[1].toInt()]
        }
    }
}
