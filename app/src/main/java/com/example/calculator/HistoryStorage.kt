package com.example.calculator

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * SharedPreferences की मदद से History फोन में सेव रहती है
 * (app बंद करके दोबारा खोलने पर भी पुराने हिसाब बने रहेंगे)।
 */
object HistoryStorage {
    private const val PREFS_NAME = "bsb_calculator_prefs"
    private const val KEY_HISTORY = "history_entries"

    fun load(context: Context): List<HistoryEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, null)
            ?: return emptyList()

        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val expr = obj.optString("expression")
                    val result = obj.optString("result")
                    if (expr.isNotEmpty() && result.isNotEmpty()) {
                        add(HistoryEntry(expression = expr, result = result))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, entries: List<HistoryEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject()
                .put("expression", entry.expression)
                .put("result", entry.result)
            array.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY, array.toString())
            .apply()
    }
}
