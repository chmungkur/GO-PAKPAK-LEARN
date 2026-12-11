package com.gopakpak.learn

import android.content.Context
import org.json.JSONObject

data class SusunKalimatQuestion(
    val sentence: String,
    val meaning: String
)

object SusunKalimatData {

    fun load(context: Context): List<SusunKalimatQuestion> {
        val json = context.assets.open("susun_kalimat.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val root = JSONObject(json)
        val array = root.getJSONArray("sentences")

        require(array.length() == 114) {
            "Jumlah data Susun Kalimat harus 114, ditemukan ${array.length()}."
        }

        return buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                require(item.length() == 2 &&
                    item.has("pakpak") &&
                    item.has("indonesia")
                ) {
                    "Struktur data kalimat nomor ${i + 1} tidak sesuai."
                }

                val pakpak = item.getString("pakpak").trim()
                val indonesia = item.getString("indonesia").trim()

                require(pakpak.isNotEmpty() && indonesia.isNotEmpty()) {
                    "Data kalimat nomor ${i + 1} kosong."
                }

                add(
                    SusunKalimatQuestion(
                        sentence = pakpak,
                        meaning = indonesia
                    )
                )
            }
        }
    }
}
