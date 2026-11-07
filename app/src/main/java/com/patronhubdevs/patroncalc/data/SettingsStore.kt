package com.patronhubdevs.patroncalc.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Everything persisted between launches. Mirrors the desktop settings.json schema. */
data class SavedState(
    val mode: String = "standard",
    val angleMode: String = "DEG",
    val progBase: String = "DEC",
    val progBits: Int = 64,
    val theme: String = "dark",
    val keepScreenOn: Boolean = false,
    val startupMode: String = "last",
    val memory: String = "0",
    val history: List<Pair<String, String>> = emptyList(),
    val engCategory: Int = 0,
    val engFrom: Int = 0,
    val engTo: Int = 1,
    val formulaId: String = "ohm",
)

/** App-private SharedPreferences (not backed up, see data_extraction_rules.xml). */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("patroncalc", Context.MODE_PRIVATE)

    fun load(): SavedState? {
        val raw = prefs.getString(KEY, null) ?: return null
        return try {
            val o = JSONObject(raw)
            val h = o.optJSONArray("history") ?: JSONArray()
            SavedState(
                mode = o.optString("mode", "standard"),
                angleMode = o.optString("angle_mode", "DEG"),
                progBase = o.optString("prog_base", "DEC"),
                progBits = o.optInt("prog_bits", 64),
                theme = o.optString("theme", "dark"),
                keepScreenOn = o.optBoolean("keep_screen_on", false),
                startupMode = o.optString("startup_mode", "last"),
                memory = o.optString("memory", "0"),
                engCategory = o.optInt("eng_category", 0),
                engFrom = o.optInt("eng_from", 0),
                engTo = o.optInt("eng_to", 1),
                formulaId = o.optString("formula", "ohm"),
                history = (0 until h.length()).mapNotNull { i ->
                    val e = h.optJSONObject(i) ?: return@mapNotNull null
                    val a = e.optString("expression", "")
                    val b = e.optString("result", "")
                    if (a.isNotEmpty() && b.isNotEmpty()) a to b else null
                },
            )
        } catch (e: JSONException) {
            null
        }
    }

    fun save(s: SavedState) {
        val o = JSONObject()
            .put("mode", s.mode).put("angle_mode", s.angleMode)
            .put("prog_base", s.progBase).put("prog_bits", s.progBits)
            .put("theme", s.theme).put("keep_screen_on", s.keepScreenOn)
            .put("startup_mode", s.startupMode).put("memory", s.memory)
            .put("eng_category", s.engCategory).put("eng_from", s.engFrom).put("eng_to", s.engTo).put("formula", s.formulaId)
            .put("history", JSONArray().apply {
                s.history.forEach { (a, b) -> put(JSONObject().put("expression", a).put("result", b)) }
            })
        prefs.edit().putString(KEY, o.toString()).apply()
    }

    private companion object { const val KEY = "state_v1" }
}
