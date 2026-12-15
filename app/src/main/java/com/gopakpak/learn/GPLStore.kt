package com.gopakpak.learn

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** Local, additive storage for new GPL features. Existing learning_progress and quiz keys remain untouched. */
object GPLStore {
    private const val PREFS = "gpl_features_v1"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favorites(context: Context): MutableSet<String> =
        prefs(context).getStringSet("favorites", emptySet<String>())?.toMutableSet() ?: mutableSetOf<String>()

    fun toggleFavorite(context: Context, key: String): Boolean {
        val values = favorites(context)
        val added = if (values.contains(key)) { values.remove(key); false } else { values.add(key); true }
        prefs(context).edit { putStringSet("favorites", values) }
        return added
    }

    fun isFavorite(context: Context, key: String) = favorites(context).contains(key)

    fun addHistory(context: Context, type: String, title: String, detail: String = "") {
        val p = prefs(context)
        val old = try { JSONArray(p.getString("history", "[]")) } catch (_: Exception) { JSONArray() }
        val item = JSONObject().put("type", type).put("title", title).put("detail", detail)
            .put("time", System.currentTimeMillis())
        val next = JSONArray().put(item)
        for (i in 0 until minOf(old.length(), 39)) next.put(old.getJSONObject(i))
        p.edit { putString("history", next.toString()) }
    }

    fun history(context: Context): List<JSONObject> {
        val array = try { JSONArray(prefs(context).getString("history", "[]")) } catch (_: Exception) { JSONArray() }
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    fun clearHistory(context: Context) { prefs(context).edit { remove("history") } }
    fun learnedWord(context: Context, word: String) {
        val p = prefs(context)
        val set = p.getStringSet("learned_words", emptySet<String>())?.toMutableSet() ?: mutableSetOf<String>()
        set.add(word.trim().lowercase())
        p.edit { putStringSet("learned_words", set) }
    }
    fun learnedCount(context: Context) = prefs(context).getStringSet("learned_words", emptySet<String>())?.size ?: 0
    fun saveProfile(context: Context, name: String, avatar: String) {
        prefs(context).edit {
            putString("profile_name", name)
            putString("profile_avatar", avatar)
        }
    }
    fun profileName(context: Context) = prefs(context).getString("profile_name", "Sahabat Pakpak") ?: "Sahabat Pakpak"
    fun avatar(context: Context) = prefs(context).getString("profile_avatar", "🌿") ?: "🌿"
    fun settings(context: Context) = context.getSharedPreferences("gpl_settings", Context.MODE_PRIVATE)
}
