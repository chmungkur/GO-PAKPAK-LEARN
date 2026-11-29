package com.gopakpak.learn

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
