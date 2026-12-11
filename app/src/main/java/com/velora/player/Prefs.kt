package com.velora.player

import android.content.Context

val DEFAULT_ACCENT: Int = 0xFF2A7DF4.toInt() // the blue used by MX-style players

/** Settings and per-video watch progress. */
class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("velora", Context.MODE_PRIVATE)

    var themeMode: Int // 0 system, 1 light, 2 dark
        get() = sp.getInt("mode", 0)
        set(v) = sp.edit().putInt("mode", v).apply()

    var accent: Int
        get() = sp.getInt("accent", DEFAULT_ACCENT)
        set(v) = sp.edit().putInt("accent", v).apply()

    var iconIdx: Int // 0 play icon, 1 V icon 1 (default), 2 V icon 2
        get() = sp.getInt("icon", 1)
        set(v) = sp.edit().putInt("icon", v).apply()

    var holdSpeed: Float
        get() = sp.getFloat("hold", 2f)
        set(v) = sp.edit().putFloat("hold", v).apply()

    /** Speed of the quick button in the player. 0 = button removed. */
    var quickSpeed: Float
        get() = sp.getFloat("quick", 1.75f)
        set(v) = sp.edit().putFloat("quick", v).apply()

    var seekSec: Int
        get() = sp.getInt("seek", 10)
        set(v) = sp.edit().putInt("seek", v).apply()

    var repeat: Int // 0 off, 1 one, 2 all
        get() = sp.getInt("repeat", 0)
        set(v) = sp.edit().putInt("repeat", v).apply()

    fun save(id: String, pos: Long, dur: Long) {
        sp.edit().putLong("p:$id", pos).putLong("d:$id", dur).putLong("t:$id", System.currentTimeMillis()).apply()
    }

    fun pos(id: String): Long = sp.getLong("p:$id", 0L)
    fun dur(id: String): Long = sp.getLong("d:$id", 0L)

    /** 0 = not watched, 1 = in progress, 2 = finished. */
    fun state(v: Video): Int {
        val id = v.uri.toString()
        val p = pos(id)
        val d = if (v.durationMs > 0) v.durationMs else dur(id)
        return when {
            p < 5000 || d <= 0 -> 0
            p > d * 0.97 -> 2
            else -> 1
        }
    }

    /** Recently watched, unfinished videos with progress 0..1. */
    fun recent(all: List<Video>): List<Pair<Video, Float>> {
        val byUri = all.associateBy { it.uri.toString() }
        return sp.all.keys
            .filter { it.startsWith("t:") }
            .sortedByDescending { sp.getLong(it, 0L) }
            .mapNotNull { k ->
                val id = k.substring(2)
                val v = byUri[id] ?: return@mapNotNull null
                val p = pos(id)
                val d = if (v.durationMs > 0) v.durationMs else dur(id)
                if (p < 5000 || d <= 0 || p > d * 0.97) null else v to (p.toFloat() / d)
            }
            .take(10)
    }

    /** The most recently played video that still exists. */
    fun last(all: List<Video>): Video? {
        val byUri = all.associateBy { it.uri.toString() }
        return sp.all.keys
            .filter { it.startsWith("t:") && byUri.containsKey(it.substring(2)) }
            .maxByOrNull { sp.getLong(it, 0L) }
            ?.let { byUri[it.substring(2)] }
    }
}
