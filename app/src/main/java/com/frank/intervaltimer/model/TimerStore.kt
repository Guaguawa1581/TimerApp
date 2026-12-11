package com.frank.intervaltimer.model

import android.content.Context
import com.frank.intervaltimer.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists the list of timers to SharedPreferences as a JSON string.
 * This is the native equivalent of the web prototype's localStorage.
 */
class TimerStore(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("interval-timers", Context.MODE_PRIVATE)
    private val res = context.resources // the Activity's, so seed names use the app language

    fun load(): List<TimerConfig> {
        val raw = prefs.getString(KEY, null) ?: return seed().also { save(it) }
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<TimerConfig>(arr.length())
            for (i in 0 until arr.length()) list.add(fromJson(arr.getJSONObject(i)))
            if (list.isEmpty()) seed().also { save(it) } else list
        } catch (e: Exception) {
            seed().also { save(it) }
        }
    }

    fun save(list: List<TimerConfig>) {
        val arr = JSONArray()
        list.forEach { arr.put(toJson(it)) }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private fun toJson(t: TimerConfig) = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("work", t.work)
        put("rest", t.rest)
        put("rounds", t.rounds)
        put("prep", t.prep)
        put("volume", t.volume.toDouble())
        put("sample", t.sample)
        put("vibrate", t.vibrate)
    }

    private fun fromJson(o: JSONObject) = TimerConfig.sanitize(
        id = o.optString("id", ""),
        name = o.optString("name", ""),
        work = o.optInt("work", 40),
        rest = o.optInt("rest", 0),
        rounds = o.optInt("rounds", 1),
        prep = o.optInt("prep", 0),
        volume = o.optDouble("volume", 0.8).toFloat(),
        sample = o.optBoolean("sample", false),
        vibrate = o.optBoolean("vibrate", true),
    )

    private fun seed(): List<TimerConfig> = listOf(
        TimerConfig.sanitize(null, "Timer 2", 40, 90, 3, 0, 0.8f, false),
        TimerConfig.sanitize(null, "Tabata", 20, 10, 8, 10, 0.9f, true),
        TimerConfig.sanitize(null, res.getString(R.string.seed_squats), 45, 120, 5, 5, 0.6f, true),
    )

    companion object {
        private const val KEY = "timers-v1"
    }
}
